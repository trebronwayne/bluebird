package io.github.norbertweb.bluebird.store

import java.util.Locale

/** A shelf in the Store (Productivity, Games, …). Defined in bpk_samples/categories.json. */
data class StoreCategory(
    val id: String,
    val name: String,
    /** Name of a FluentIcon value, e.g. "Work" or "SportsEsports". Resolved in the UI. */
    val icon: String,
    val color: Long,
    val blurb: String
)

data class StoreShot(val url: String, val caption: String, val style: String) {
    /** Phone-shaped screenshots are shown narrower than desktop ones. */
    val isPhone: Boolean get() = style.startsWith("phone")
}

data class StoreApp(
    val id: String,
    val slug: String,
    val name: String,
    val publisher: String,
    val version: String,
    val summary: String,
    val description: String,
    val whatsNew: String,
    val category: String,
    val tags: List<String>,
    val permissions: List<String>,
    val ageRating: String,
    val featured: Boolean,
    val editorsChoice: Boolean,
    val released: String,
    val updated: String,
    val heroColor: Long,
    val iconUrl: String,
    val heroUrl: String?,
    val screenshots: List<StoreShot>,
    val packageUrl: String,
    val sizeBytes: Long,
    val sha256: String
) {
    /** Most recent of released/updated as an epoch day (0 when neither parses). */
    val freshnessEpochDay: Long get() = maxOf(StoreDates.epochDay(released), StoreDates.epochDay(updated))
}

data class StoreCatalog(
    val schema: Int,
    val generated: String,
    val categories: List<StoreCategory>,
    val apps: List<StoreApp>,
    /** Entries that were present but invalid and therefore left out. */
    val skipped: Int = 0
) {
    fun app(id: String): StoreApp? = apps.firstOrNull { it.id == id }
    fun category(id: String): StoreCategory? = categories.firstOrNull { it.id == id }
    fun categoryName(id: String): String =
        category(id)?.name ?: id.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.ROOT) else it.toString() }

    /** Categories that actually contain at least one app. */
    val usedCategories: List<StoreCategory>
        get() = categories.filter { c -> apps.any { it.category == c.id } }
}

object StoreDates {
    /** "2026-12-04" -> days since 1970-01-01, or 0 when the text is not an ISO date. */
    fun epochDay(iso: String): Long = try {
        java.time.LocalDate.parse(iso.trim()).toEpochDay()
    } catch (e: Exception) {
        0L
    }
}

/** Only https URLs are ever fetched, and relative references can never escape the catalog folder. */
object StoreUrl {
    private val schemeRegex = Regex("^[A-Za-z][A-Za-z0-9+.-]*:")

    fun isHttps(url: String): Boolean = url.startsWith("https://", ignoreCase = true) && url.length > 8

    /** Folder part of a catalog URL, with a trailing slash. */
    fun directoryOf(url: String): String = url.substringBefore('?').substringBeforeLast('/') + "/"

    /**
     * Resolve [ref] against [catalogUrl]. Returns null for anything unsafe:
     * non-https schemes, protocol-relative or absolute paths, backslashes, control characters and ".." segments.
     */
    fun resolve(catalogUrl: String, ref: String): String? {
        val r = ref.trim()
        if (r.isEmpty() || r.length > 600) return null
        if (r.any { it == '\\' || it.code < 0x20 }) return null
        if (schemeRegex.containsMatchIn(r)) return if (isHttps(r)) r else null
        if (r.startsWith("/") || r.startsWith("//")) return null
        if (r.split('/').any { it == ".." || it == "." }) return null
        if (!isHttps(catalogUrl)) return null
        return directoryOf(catalogUrl) + r
    }
}

object StoreVersion {
    private data class Parsed(val core: List<Long>, val pre: String?)

    private fun parse(v: String): Parsed {
        val clean = v.trim().removePrefix("v").removePrefix("V")
        val main = clean.substringBefore('+')
        val core = main.substringBefore('-').split('.').map { it.filter { c -> c.isDigit() }.toLongOrNull() ?: 0L }
        val pre = if (main.contains('-')) main.substringAfter('-') else null
        return Parsed(core, pre)
    }

    /** Semantic-ish comparison: 1.10.0 > 1.9.0, and 1.0.0 > 1.0.0-beta. */
    fun compare(a: String, b: String): Int {
        val x = parse(a)
        val y = parse(b)
        for (i in 0 until maxOf(x.core.size, y.core.size)) {
            val c = (x.core.getOrElse(i) { 0L }).compareTo(y.core.getOrElse(i) { 0L })
            if (c != 0) return c
        }
        return when {
            x.pre == null && y.pre == null -> 0
            x.pre == null -> 1
            y.pre == null -> -1
            else -> x.pre.compareTo(y.pre)
        }
    }

    fun isNewer(candidate: String, installed: String): Boolean = compare(candidate, installed) > 0
}

object StoreFormat {
    fun bytes(n: Long): String {
        if (n <= 0L) return "—"
        val units = arrayOf("B", "KB", "MB", "GB")
        var v = n.toDouble()
        var i = 0
        while (v >= 1024.0 && i < units.lastIndex) { v /= 1024.0; i++ }
        return if (i == 0) "${v.toInt()} ${units[i]}" else String.format(Locale.US, "%.1f %s", v, units[i])
    }
}
