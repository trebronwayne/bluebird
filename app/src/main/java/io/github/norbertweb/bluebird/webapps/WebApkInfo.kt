package io.github.norbertweb.bluebird.webapps

import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import java.io.File
import java.net.URL

/**
 * A web app that Chrome (or another Chromium browser) installed as a real Android package ("WebAPK").
 * Everything here is read from the package's own manifest meta-data, so nothing has to be fetched.
 */
data class WebApkInfo(
    val packageName: String,
    val name: String,
    val startUrl: String,
    val scope: String,
    val display: String,            // standalone | fullscreen | minimal-ui | browser
    val themeColor: Int?,
    val backgroundColor: Int?,
    val manifestUrl: String?
) {
    val origin: String get() = runCatching { URL(startUrl).let { "${it.protocol}://${it.authority}" } }.getOrDefault(startUrl)
    val host: String get() = runCatching { URL(startUrl).host }.getOrDefault(startUrl)

    /** True when [url] belongs to this app (same origin, under the manifest scope). */
    fun inScope(url: String): Boolean {
        val s = if (scope.endsWith("/")) scope else "$scope/"
        return url == scope || url.startsWith(s) || (scope.trimEnd('/') == origin && url.startsWith(origin))
    }
}

object WebApks {
    private const val ICON_DIR = "webapk_icons"
    private val cache = HashMap<String, WebApkInfo?>()

    /** Icon path relative to filesDir - the form Bluebird's window/taskbar code expects. */
    fun iconRelativePath(pkg: String) = "$ICON_DIR/$pkg.png"

    @Suppress("DEPRECATION")
    fun read(context: Context, pkg: String): WebApkInfo? = synchronized(cache) {
        if (cache.containsKey(pkg)) return cache[pkg]
        val info = runCatching {
            val ai = context.packageManager.getApplicationInfo(pkg, PackageManager.GET_META_DATA)
            val md = ai.metaData ?: return@runCatching null
            // Keys look like "org.chromium.webapk.shell_apk.startUrl"; match by suffix so forks work too.
            fun value(suffix: String): String? =
                md.keySet().firstOrNull { it.contains("webapk", true) && it.endsWith(".$suffix", true) }
                    ?.let { md.get(it)?.toString() }?.takeIf { it.isNotBlank() }
            val start = value("startUrl")?.takeIf { it.startsWith("http", true) } ?: return@runCatching null
            if (!pkg.startsWith("org.chromium.webapk.") && md.keySet().none { it.contains("webapk", true) }) return@runCatching null
            fun color(raw: String?): Int? {
                val v = raw?.trim()?.removeSuffix("L")?.toLongOrNull() ?: return null
                return if (v == 2147483648L) null else v.toInt()          // 2147483648 = "not set" in Chromium
            }
            WebApkInfo(
                packageName = pkg,
                name = value("name") ?: value("shortName") ?: context.packageManager.getApplicationLabel(ai).toString(),
                startUrl = start,
                scope = value("scope")?.takeIf { it.startsWith("http", true) } ?: start.substringBeforeLast('/', start),
                display = value("displayMode") ?: "standalone",
                themeColor = color(value("themeColor")),
                backgroundColor = color(value("backgroundColor")),
                manifestUrl = value("webManifestUrl")
            )
        }.getOrNull()
        cache[pkg] = info
        info
    }

    fun isWebApk(context: Context, pkg: String) = read(context, pkg) != null

    /** Every web app installed by Chrome & co. that is visible to Bluebird. */
    @Suppress("DEPRECATION")
    fun scan(context: Context): List<WebApkInfo> {
        synchronized(cache) { cache.clear() }
        val pm = context.packageManager
        return runCatching {
            pm.getInstalledApplications(PackageManager.GET_META_DATA)
                .mapNotNull { read(context, it.packageName) }
                .sortedBy { it.name.lowercase() }
        }.getOrDefault(emptyList())
    }

    /** Saves the app's launcher icon as a PNG so taskbar / window title bars can show it. */
    fun ensureIcon(context: Context, pkg: String): String {
        val file = File(context.filesDir, iconRelativePath(pkg))
        if (!file.exists()) runCatching {
            file.parentFile?.mkdirs()
            val d: Drawable = context.packageManager.getApplicationIcon(pkg)
            val bmp = if (d is BitmapDrawable && d.bitmap != null) d.bitmap else {
                Bitmap.createBitmap(192, 192, Bitmap.Config.ARGB_8888).also { b ->
                    val c = android.graphics.Canvas(b); d.setBounds(0, 0, 192, 192); d.draw(c)
                }
            }
            file.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
        return iconRelativePath(pkg)
    }

    fun forget(pkg: String) = synchronized(cache) { cache.remove(pkg) }
}
