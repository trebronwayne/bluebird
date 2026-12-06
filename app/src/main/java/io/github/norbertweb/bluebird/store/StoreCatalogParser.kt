package io.github.norbertweb.bluebird.store

import org.json.JSONArray
import org.json.JSONObject

/**
 * Turns catalog.json into a [StoreCatalog].
 *
 * The parser is deliberately strict about anything that touches the network or the installer
 * (package URL, SHA-256, size) and forgiving about cosmetics: a broken screenshot is dropped,
 * a broken *app* is skipped, and one bad entry never takes the whole Store down.
 */
object StoreCatalogParser {
    const val MAX_BYTES = 2 * 1024 * 1024
    const val MAX_APPS = 500
    const val MAX_PACKAGE_BYTES = 100L * 1024 * 1024
    const val SUPPORTED_SCHEMA = 1
    private val hex64 = Regex("^[0-9a-fA-F]{64}$")
    private val idRegex = Regex("^[A-Za-z0-9._-]{2,128}$")

    class CatalogException(message: String) : Exception(message)

    fun parse(text: String, catalogUrl: String): StoreCatalog {
        if (text.length > MAX_BYTES) throw CatalogException("The catalog is too large.")
        val root = try { JSONObject(text) } catch (e: Exception) { throw CatalogException("The catalog is not valid JSON.") }
        val schema = root.optInt("schema", 0)
        if (schema < 1) throw CatalogException("The catalog has no schema version.")
        if (schema > SUPPORTED_SCHEMA) throw CatalogException("This catalog needs a newer Bluebird (schema $schema).")

        val categories = ArrayList<StoreCategory>()
        val catArray = root.optJSONArray("categories") ?: JSONArray()
        for (i in 0 until catArray.length()) {
            val o = catArray.optJSONObject(i) ?: continue
            val id = str(o, "id")
            if (id.isEmpty()) continue
            categories.add(StoreCategory(id, str(o, "name").ifEmpty { id }, str(o, "icon"), color(str(o, "color")), str(o, "blurb")))
        }

        val apps = ArrayList<StoreApp>()
        var skipped = 0
        val seen = HashSet<String>()
        val appArray = root.optJSONArray("apps") ?: JSONArray()
        for (i in 0 until minOf(appArray.length(), MAX_APPS)) {
            val app = appArray.optJSONObject(i)?.let { parseApp(it, catalogUrl) }
            if (app == null || !seen.add(app.id)) skipped++ else apps.add(app)
        }
        return StoreCatalog(schema, str(root, "generated"), categories, apps, skipped)
    }

    private fun parseApp(o: JSONObject, base: String): StoreApp? {
        val id = str(o, "id")
        val name = str(o, "name")
        val version = str(o, "version")
        val sha = str(o, "sha256")
        val size = o.optLong("sizeBytes", 0L)
        if (!idRegex.matches(id) || name.isEmpty() || version.isEmpty()) return null
        if (!hex64.matches(sha) || size <= 0L || size > MAX_PACKAGE_BYTES) return null
        val pkg = StoreUrl.resolve(base, str(o, "package")) ?: return null
        val icon = StoreUrl.resolve(base, str(o, "icon")) ?: return null

        val shots = ArrayList<StoreShot>()
        val sa = o.optJSONArray("screenshots")
        if (sa != null) for (i in 0 until minOf(sa.length(), 12)) {
            val s = sa.optJSONObject(i) ?: continue
            val url = StoreUrl.resolve(base, str(s, "url")) ?: continue
            shots.add(StoreShot(url, str(s, "caption"), str(s, "style")))
        }
        return StoreApp(
            id = id, slug = str(o, "slug").ifEmpty { id.substringAfterLast('.') }, name = name,
            publisher = str(o, "publisher"), version = version,
            summary = str(o, "summary"), description = str(o, "description"), whatsNew = str(o, "whatsNew"),
            category = str(o, "category"), tags = strings(o.optJSONArray("tags"), 12), permissions = strings(o.optJSONArray("permissions"), 16),
            ageRating = str(o, "ageRating").ifEmpty { "3+" },
            featured = o.optBoolean("featured", false), editorsChoice = o.optBoolean("editorsChoice", false),
            released = str(o, "released"), updated = str(o, "updated"), heroColor = color(str(o, "heroColor")),
            iconUrl = icon, heroUrl = StoreUrl.resolve(base, str(o, "hero")), screenshots = shots,
            packageUrl = pkg, sizeBytes = size, sha256 = sha.lowercase()
        )
    }

    // Android's org.json turns an explicit JSON null into the text "null"; never show that.
    private fun str(o: JSONObject, key: String): String = if (o.isNull(key)) "" else o.optString(key, "").trim()

    private fun strings(a: JSONArray?, max: Int): List<String> {
        if (a == null) return emptyList()
        val out = ArrayList<String>()
        for (i in 0 until minOf(a.length(), max)) { val s = a.optString(i, "").trim(); if (s.isNotEmpty() && s != "null") out.add(s) }
        return out
    }

    private fun color(hex: String): Long {
        val h = hex.removePrefix("#")
        if (h.length != 6) return 0xFF0078D4L
        val rgb = h.toLongOrNull(16) ?: return 0xFF0078D4L
        return 0xFF000000L or rgb
    }
}
