package io.github.norbertweb.bluebird.store

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.pow

/**
 * A decaying interest counter. A bump of +3 today is worth +1.5 three weeks from now, so the Store
 * follows what you like *lately* and old habits fade instead of freezing your front page forever.
 */
class Affinity {
    private val values = HashMap<String, Double>()
    private val stamps = HashMap<String, Long>()

    fun value(key: String, now: Long): Double {
        val v = values[key] ?: return 0.0
        val days = (now - (stamps[key] ?: now)).coerceAtLeast(0L) / 86_400_000.0
        return v * 0.5.pow(days / HALF_LIFE_DAYS)
    }

    fun bump(key: String, amount: Double, now: Long) {
        values[key] = (value(key, now) + amount).coerceIn(-3.0, 12.0)
        stamps[key] = now
    }

    fun snapshot(): Map<String, Pair<Double, Long>> = values.mapValues { (k, v) -> Pair(v, stamps[k] ?: 0L) }
    fun restore(key: String, value: Double, stamp: Long) { values[key] = value; stamps[key] = stamp }
    fun clear() { values.clear(); stamps.clear() }

    companion object { const val HALF_LIFE_DAYS = 21.0 }
}

/** Everything the ranker knows about one person. It never leaves the device. */
class StoreSignals(
    val profileId: String,
    val personalize: Boolean = true,
    val categories: Affinity = Affinity(),
    val tags: Affinity = Affinity(),
    /** Categories the user ticked on the "What do you like?" card. */
    val interests: Set<String> = emptySet(),
    /** "Not interested" apps. */
    val dismissed: Set<String> = emptySet(),
    /** appId -> last time it was put in front of the user (to rotate the shelves). */
    val lastShown: Map<String, Long> = emptyMap(),
    /** Installed app id -> how many times it was opened. */
    val installedOpens: Map<String, Int> = emptyMap()
)

enum class Reason { INTEREST, SIMILAR, NEW, EDITOR, DISCOVERY }

data class Scored(val app: StoreApp, val score: Double, val reason: Reason? = null)

enum class SortMode { RECOMMENDED, NEWEST, NAME }

object StoreRanker {
    private const val DAY_MS = 86_400_000L

    /** Deterministic pseudo-random number in [0,1) from text (FNV-1a). Same seed, same answer, on every device. */
    fun stableNoise(seed: String): Double {
        var h = -3750763034362895579L // FNV offset basis
        for (ch in seed) { h = (h xor ch.code.toLong()) * 1099511628211L }
        h = h xor (h ushr 33); h *= -49064778989728563L; h = h xor (h ushr 29)
        return (h ushr 11).toDouble() / (1L shl 53).toDouble()
    }

    private fun squash(x: Double) = x / (1.0 + abs(x))

    private fun jaccard(a: Collection<String>, b: Collection<String>): Double {
        if (a.isEmpty() || b.isEmpty()) return 0.0
        val sa = a.toSet(); val sb = b.toSet()
        val inter = sa.count { it in sb }
        return inter.toDouble() / (sa.size + sb.size - inter).toDouble()
    }

    private class Parts(val cat: Double, val tag: Double, val sim: Double, val fresh: Double, val editor: Double, val featured: Double, val noise: Double, val penalty: Double) {
        val total get() = 1.10 * cat + 0.90 * tag + 0.80 * sim + 0.45 * fresh + 0.30 * editor + 0.20 * featured + 0.55 * noise - penalty
    }

    private fun parts(app: StoreApp, catalog: StoreCatalog, s: StoreSignals, now: Long): Parts {
        val fresh = exp(-((now / DAY_MS) - app.freshnessEpochDay).coerceAtLeast(0L) / 45.0)
        val editor = if (app.editorsChoice) 1.0 else 0.0
        val featured = if (app.featured) 1.0 else 0.0
        if (!s.personalize) {
            // Same order for everyone: no profile, no history.
            return Parts(0.0, 0.0, 0.0, fresh, editor, featured, stableNoise("generic:" + app.id), 0.0)
        }
        val interest = if (app.category in s.interests) 2.0 else 0.0
        val cat = squash(s.categories.value(app.category, now) + interest)
        val tag = if (app.tags.isEmpty()) 0.0 else app.tags.map { squash(s.tags.value(it, now)) }.average()
        var sim = 0.0
        for ((id, opens) in s.installedOpens) {
            val other = catalog.app(id) ?: continue
            val w = 1.0 + ln(1.0 + opens.toDouble())
            sim = maxOf(sim, jaccard(app.tags, other.tags) * w / 3.0)
        }
        sim = sim.coerceAtMost(1.0)
        val noise = stableNoise(s.profileId + ":" + (now / DAY_MS) + ":" + app.id)
        val ago = now - (s.lastShown[app.id] ?: 0L)
        val penalty = when { s.lastShown[app.id] == null -> 0.0; ago < DAY_MS -> 0.25; ago < 3 * DAY_MS -> 0.10; else -> 0.0 }
        return Parts(cat, tag, sim, fresh, editor, featured, noise, penalty)
    }

    private fun reasonOf(p: Parts, hasHistory: Boolean): Reason? {
        if (!hasHistory) return if (p.editor > 0.0) Reason.EDITOR else null
        val c = listOf(Reason.INTEREST to 1.10 * p.cat, Reason.SIMILAR to 0.80 * p.sim, Reason.NEW to 0.45 * p.fresh, Reason.EDITOR to 0.30 * p.editor)
        val best = c.maxByOrNull { it.second } ?: return null
        return if (best.second >= 0.25) best.first else null
    }

    private fun eligible(catalog: StoreCatalog, installed: Set<String>, s: StoreSignals) =
        catalog.apps.filter { it.id !in installed && it.id !in s.dismissed }

    private fun scoreAll(apps: List<StoreApp>, catalog: StoreCatalog, s: StoreSignals, now: Long): List<Scored> {
        val history = s.personalize && (s.interests.isNotEmpty() || s.installedOpens.isNotEmpty() || s.categories.snapshot().isNotEmpty())
        return apps.map { a -> val p = parts(a, catalog, s, now); Scored(a, p.total, reasonOf(p, history)) }
            .sortedWith(compareByDescending<Scored> { it.score }.thenBy { it.app.name })
    }

    /** Greedy re-rank: within the first [window] slots no category may take more than [perCategory] places. */
    private fun diversify(sorted: List<Scored>, limit: Int, perCategory: Int, window: Int): List<Scored> {
        val remaining = sorted.toMutableList()
        val out = ArrayList<Scored>()
        val counts = HashMap<String, Int>()
        while (remaining.isNotEmpty() && out.size < limit) {
            var idx = 0
            if (out.size < window) { val found = remaining.indexOfFirst { (counts[it.app.category] ?: 0) < perCategory }; if (found >= 0) idx = found }
            val pick = remaining.removeAt(idx)
            out.add(pick)
            counts[pick.app.category] = (counts[pick.app.category] ?: 0) + 1
        }
        return out
    }

    /** "Picked for you": personal score + diversity + one deliberate discovery slot from a category you have not explored. */
    fun forYou(catalog: StoreCatalog, s: StoreSignals, installed: Set<String>, now: Long, limit: Int = 10): List<Scored> {
        val ranked = scoreAll(eligible(catalog, installed, s), catalog, s, now)
        val list = diversify(ranked, limit, perCategory = 3, window = 6).toMutableList()
        if (s.personalize && list.size >= 6) {
            val installedCats = catalog.apps.filter { it.id in installed }.map { it.category }.toSet()
            val unexplored = ranked.filter { r ->
                r.app.category !in installedCats && s.categories.value(r.app.category, now) <= 0.05 && r.app.category !in s.interests &&
                    list.take(4).none { it.app.id == r.app.id }
            }
            val pick = unexplored.firstOrNull()
            if (pick != null) {
                list.removeAll { it.app.id == pick.app.id }
                list.add(3, Scored(pick.app, pick.score, Reason.DISCOVERY))
            }
        }
        return list.take(limit)
    }

    /** Front-page carousel: featured titles, ordered for this person. */
    fun hero(catalog: StoreCatalog, s: StoreSignals, installed: Set<String>, now: Long, limit: Int = 5): List<StoreApp> {
        var pool = eligible(catalog, installed, s).filter { it.featured && it.heroUrl != null }
        if (pool.size < 3) pool = eligible(catalog, installed, s).filter { (it.featured || it.editorsChoice) && it.heroUrl != null }
        if (pool.isEmpty()) pool = catalog.apps.filter { it.heroUrl != null }
        return diversify(scoreAll(pool, catalog, s, now), limit, perCategory = 2, window = limit).map { it.app }
    }

    fun similar(app: StoreApp, catalog: StoreCatalog, s: StoreSignals, installed: Set<String>, limit: Int = 8): List<StoreApp> =
        eligible(catalog, installed, s).filter { it.id != app.id }
            .map { o -> Pair(o, 2.0 * jaccard(app.tags, o.tags) + (if (o.category == app.category) 1.0 else 0.0) + 0.05 * stableNoise(app.id + o.id)) }
            .filter { it.second > 0.0 }
            .sortedWith(compareByDescending<Pair<StoreApp, Double>> { it.second }.thenBy { it.first.name })
            .take(limit).map { it.first }

    /** "Because you use X": the installed app you open most, and apps like it. */
    fun becauseYouUse(catalog: StoreCatalog, s: StoreSignals, installed: Set<String>, limit: Int = 8): Pair<StoreApp, List<StoreApp>>? {
        if (!s.personalize) return null
        val anchor = installed.mapNotNull { id -> catalog.app(id)?.let { Pair(it, s.installedOpens[id] ?: 0) } }
            .sortedWith(compareByDescending<Pair<StoreApp, Int>> { it.second }.thenBy { it.first.name }).firstOrNull()?.first ?: return null
        val like = similar(anchor, catalog, s, installed, limit)
        return if (like.size >= 2) Pair(anchor, like) else null
    }

    fun newAndNoteworthy(catalog: StoreCatalog, s: StoreSignals, installed: Set<String>, limit: Int = 10): List<StoreApp> =
        eligible(catalog, installed, s).sortedWith(compareByDescending<StoreApp> { it.freshnessEpochDay }.thenByDescending { it.editorsChoice }.thenBy { it.name }).take(limit)

    fun editors(catalog: StoreCatalog, s: StoreSignals, installed: Set<String>, now: Long, limit: Int = 5): List<StoreApp> =
        scoreAll(eligible(catalog, installed, s).filter { it.editorsChoice }, catalog, s, now).take(limit).map { it.app }

    /** Categories ordered by how much this person cares about them. */
    fun topCategories(catalog: StoreCatalog, s: StoreSignals, now: Long, n: Int = 3): List<StoreCategory> =
        catalog.usedCategories.sortedByDescending { c ->
            (if (s.personalize) s.categories.value(c.id, now) + (if (c.id in s.interests) 2.0 else 0.0) else 0.0) + 0.001 * stableNoise(s.profileId + c.id)
        }.take(n)

    fun inCategory(catalog: StoreCatalog, apps: List<StoreApp>, s: StoreSignals, now: Long, sort: SortMode): List<StoreApp> = when (sort) {
        SortMode.RECOMMENDED -> scoreAll(apps.filter { it.id !in s.dismissed }, catalog, s, now).map { it.app }
        SortMode.NEWEST -> apps.filter { it.id !in s.dismissed }.sortedWith(compareByDescending<StoreApp> { it.freshnessEpochDay }.thenBy { it.name })
        SortMode.NAME -> apps.filter { it.id !in s.dismissed }.sortedBy { it.name.lowercase() }
    }

    /** Search: name > tag > category > text, personal score only breaks ties. */
    fun search(catalog: StoreCatalog, query: String, s: StoreSignals, now: Long): List<StoreApp> {
        val tokens = query.lowercase().split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (tokens.isEmpty()) return emptyList()
        val tie = scoreAll(catalog.apps, catalog, s, now).associate { it.app.id to it.score }
        return catalog.apps.map { a ->
            val name = a.name.lowercase(); val cat = catalog.categoryName(a.category).lowercase()
            var pts = 0.0
            for (t in tokens) {
                val w = name.split(' ')
                pts += when {
                    name == t -> 10.0
                    w.any { it == t } -> 7.0
                    name.startsWith(t) || w.any { it.startsWith(t) } -> 6.0
                    name.contains(t) -> 4.0
                    else -> 0.0
                }
                if (a.tags.any { it.lowercase() == t }) pts += 3.0 else if (a.tags.any { it.lowercase().startsWith(t) }) pts += 1.5
                if (cat.contains(t)) pts += 2.0
                if (a.summary.lowercase().contains(t)) pts += 1.0
                if (a.description.lowercase().contains(t)) pts += 0.5
            }
            Pair(a, pts)
        }.filter { it.second > 0.0 }
            .sortedWith(compareByDescending<Pair<StoreApp, Double>> { it.second + 0.1 * (tie[it.first.id] ?: 0.0) }.thenBy { it.first.name })
            .map { it.first }
    }
}
