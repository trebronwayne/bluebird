package io.github.norbertweb.bluebird.store

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * The Store's local "account". Nothing here is ever uploaded: it is a random profile id, the interests
 * the user ticked, and decaying interest counters built from what they view and install.
 *
 * The display name and photo are not stored here — the Store reuses Bluebird's own user profile.
 */
class StoreProfileStore(context: Context) {
    private val prefs: SharedPreferences = context.applicationContext.getSharedPreferences("bluebird_store_profile", Context.MODE_PRIVATE)

    /** Random, local-only. Seeds the daily variety so two people with no history still see different shelves. */
    val profileId: String
        get() = prefs.getString(K_ID, null) ?: UUID.randomUUID().toString().also { prefs.edit().putString(K_ID, it).apply() }

    var personalize: Boolean
        get() = prefs.getBoolean(K_PERSONALIZE, true)
        set(v) { prefs.edit().putBoolean(K_PERSONALIZE, v).apply() }

    var onboarded: Boolean
        get() = prefs.getBoolean(K_ONBOARDED, false)
        set(v) { prefs.edit().putBoolean(K_ONBOARDED, v).apply() }

    var interests: Set<String>
        get() = prefs.getStringSet(K_INTERESTS, emptySet())?.toSet() ?: emptySet()
        set(v) { prefs.edit().putStringSet(K_INTERESTS, v.toSet()).apply() }

    /** Where the catalog comes from. Must be https; anything else falls back to the default. */
    var catalogUrl: String
        get() = prefs.getString(K_URL, null)?.takeIf { StoreUrl.isHttps(it) } ?: DEFAULT_CATALOG_URL
        set(v) { prefs.edit().putString(K_URL, if (StoreUrl.isHttps(v.trim())) v.trim() else DEFAULT_CATALOG_URL).apply() }

    val dismissed: Set<String> get() = prefs.getStringSet(K_DISMISSED, emptySet())?.toSet() ?: emptySet()

    fun signals(installedOpens: Map<String, Int>): StoreSignals = StoreSignals(
        profileId = profileId,
        personalize = personalize,
        categories = readAffinity(K_CATS),
        tags = readAffinity(K_TAGS),
        interests = interests,
        dismissed = dismissed,
        lastShown = readLongs(K_SHOWN),
        installedOpens = installedOpens
    )

    /* ------------------------------ learning (only while personalisation is on) ------------------------------ */

    fun recordView(app: StoreApp, now: Long = System.currentTimeMillis()) = learn(app, 1.0, 0.5, now)
    fun recordInstall(app: StoreApp, now: Long = System.currentTimeMillis()) = learn(app, 3.0, 1.5, now)
    fun recordSearchOpen(app: StoreApp, now: Long = System.currentTimeMillis()) = learn(app, 1.0, 0.5, now)

    fun recordCategoryBrowse(categoryId: String, now: Long = System.currentTimeMillis()) {
        if (!personalize) return
        val cats = readAffinity(K_CATS)
        cats.bump(categoryId, 0.5, now)
        writeAffinity(K_CATS, cats)
    }

    fun dismiss(app: StoreApp, now: Long = System.currentTimeMillis()) {
        prefs.edit().putStringSet(K_DISMISSED, dismissed + app.id).apply()
        if (personalize) learn(app, -2.0, -0.5, now)
    }

    fun clearDismissed() { prefs.edit().remove(K_DISMISSED).apply() }

    /** Remember what was put in front of the user, so the next visit leads with something else. */
    fun markShown(appIds: Collection<String>, now: Long = System.currentTimeMillis()) {
        if (!personalize || appIds.isEmpty()) return
        val shown = readLongs(K_SHOWN).filterValues { now - it < 7 * 86_400_000L }.toMutableMap()
        appIds.forEach { shown[it] = now }
        writeLongs(K_SHOWN, shown)
    }

    /** Forget what the Store learned (interests and history) but keep the profile id and settings. */
    fun clearHistory() {
        prefs.edit().remove(K_CATS).remove(K_TAGS).remove(K_SHOWN).remove(K_INTERESTS).remove(K_ONBOARDED).apply()
    }

    /** Start over completely: new profile id, no history, nothing dismissed. */
    fun resetAll() { prefs.edit().clear().apply() }

    /* ------------------------------ persistence helpers ------------------------------ */

    private fun learn(app: StoreApp, catAmount: Double, tagAmount: Double, now: Long) {
        if (!personalize) return
        val cats = readAffinity(K_CATS); cats.bump(app.category, catAmount, now); writeAffinity(K_CATS, cats)
        val tags = readAffinity(K_TAGS); app.tags.forEach { tags.bump(it, tagAmount, now) }; writeAffinity(K_TAGS, tags)
    }

    private fun readAffinity(key: String): Affinity {
        val a = Affinity()
        val raw = prefs.getString(key, null) ?: return a
        try {
            val o = JSONObject(raw)
            val names = o.keys()
            while (names.hasNext()) {
                val k = names.next()
                val arr = o.optJSONArray(k) ?: continue
                a.restore(k, arr.optDouble(0, 0.0), arr.optLong(1, 0L))
            }
        } catch (e: Exception) { /* corrupt data: start fresh */ }
        return a
    }

    private fun writeAffinity(key: String, a: Affinity) {
        val o = JSONObject()
        a.snapshot().forEach { (k, v) -> o.put(k, JSONArray().put(v.first).put(v.second)) }
        prefs.edit().putString(key, o.toString()).apply()
    }

    private fun readLongs(key: String): Map<String, Long> {
        val raw = prefs.getString(key, null) ?: return emptyMap()
        return try {
            val o = JSONObject(raw); val out = HashMap<String, Long>(); val it = o.keys()
            while (it.hasNext()) { val k = it.next(); out[k] = o.optLong(k, 0L) }
            out
        } catch (e: Exception) { emptyMap() }
    }

    private fun writeLongs(key: String, map: Map<String, Long>) {
        val o = JSONObject(); map.forEach { (k, v) -> o.put(k, v) }
        prefs.edit().putString(key, o.toString()).apply()
    }

    companion object {
        const val DEFAULT_CATALOG_URL = "https://raw.githubusercontent.com/trebronwayne/bluebird/master/bpk_samples/catalog.json"
        private const val K_ID = "profile_id"
        private const val K_PERSONALIZE = "personalize"
        private const val K_ONBOARDED = "onboarded"
        private const val K_INTERESTS = "interests"
        private const val K_URL = "catalog_url"
        private const val K_DISMISSED = "dismissed"
        private const val K_CATS = "aff_categories"
        private const val K_TAGS = "aff_tags"
        private const val K_SHOWN = "shown"
    }
}
