package io.github.norbertweb.bluebird.browser.pwa

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.content.pm.ShortcutManager
import androidx.core.content.pm.ShortcutManagerCompat
import io.github.norbertweb.bluebird.webapps.WebAppsRegistry
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.URL

/** One installed web app ("PWA"). Icons are stored as PNG files in filesDir/pwa_icons. */
data class PwaApp(
    val id: String,
    val name: String,
    val shortName: String,
    val startUrl: String,
    val scope: String,
    val display: String,          // standalone | fullscreen | minimal-ui | browser
    val themeColor: Int?,
    val backgroundColor: Int?,
    val orientation: String,
    val iconFile: String,
    val maskable: Boolean,
    val manifestUrl: String?,
    val installedAt: Long = System.currentTimeMillis()
) {
    val origin: String get() = originOf(startUrl)

    /** Spec-style scope check: URL must live under the scope prefix. */
    fun inScope(url: String): Boolean {
        val s = if (scope.endsWith("/")) scope else "$scope/"
        return url == scope || url.startsWith(s) || (scope.removeSuffix("/") == origin && url.startsWith(origin))
    }

    companion object {
        fun originOf(url: String): String = runCatching {
            val u = URL(url)
            val port = if (u.port == -1 || u.port == u.defaultPort) "" else ":${u.port}"
            "${u.protocol}://${u.host}$port"
        }.getOrDefault(url)
    }
}

/** Offline store for installed PWAs (shared with PwaActivity, so plain SharedPreferences + files). */
class PwaRepository(private val context: Context) {
    private val prefs = context.getSharedPreferences("bluebird_pwa", Context.MODE_PRIVATE)
    private val iconDir get() = File(context.filesDir, "pwa_icons").apply { mkdirs() }

    @Synchronized
    fun all(): List<PwaApp> = runCatching {
        val arr = JSONArray(prefs.getString("apps", "[]"))
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            PwaApp(
                id = o.getString("id"), name = o.getString("name"), shortName = o.optString("shortName", o.getString("name")),
                startUrl = o.getString("startUrl"), scope = o.optString("scope", o.getString("startUrl")),
                display = o.optString("display", "standalone"),
                themeColor = if (o.has("themeColor")) o.getInt("themeColor") else null,
                backgroundColor = if (o.has("backgroundColor")) o.getInt("backgroundColor") else null,
                orientation = o.optString("orientation", "any"), iconFile = o.optString("iconFile"),
                maskable = o.optBoolean("maskable", false),
                manifestUrl = o.optString("manifestUrl", "").takeIf { it.isNotBlank() },
                installedAt = o.optLong("installedAt")
            )
        }
    }.getOrDefault(emptyList())

    fun find(id: String): PwaApp? = all().firstOrNull { it.id == id }

    /** The installed app (if any) that owns this URL. */
    fun findForUrl(url: String): PwaApp? = all().firstOrNull { it.inScope(url) }

    @Synchronized
    fun upsert(app: PwaApp, icon: Bitmap) {
        File(iconDir, app.iconFile).outputStream().use { icon.compress(Bitmap.CompressFormat.PNG, 100, it) }
        write(all().filterNot { it.id == app.id } + app)
        WebAppsRegistry.notifyChanged()        // Start / taskbar / desktop lists pick the new app up
    }

    @Synchronized
    fun remove(app: PwaApp) {
        File(iconDir, app.iconFile).delete()
        write(all().filterNot { it.id == app.id })
        runCatching {
            ShortcutManagerCompat.removeDynamicShortcuts(context, listOf("pwa_${app.id}"))
            ShortcutManagerCompat.disableShortcuts(context, listOf("pwa_${app.id}"), "App was uninstalled")
        }
        WebAppsRegistry.notifyChanged()
    }

    fun loadIcon(app: PwaApp): Bitmap? = runCatching { BitmapFactory.decodeFile(File(iconDir, app.iconFile).absolutePath) }.getOrNull()

    private fun write(apps: List<PwaApp>) {
        val arr = JSONArray()
        apps.forEach { a ->
            arr.put(JSONObject().apply {
                put("id", a.id); put("name", a.name); put("shortName", a.shortName)
                put("startUrl", a.startUrl); put("scope", a.scope); put("display", a.display)
                a.themeColor?.let { put("themeColor", it) }
                a.backgroundColor?.let { put("backgroundColor", it) }
                put("orientation", a.orientation); put("iconFile", a.iconFile); put("maskable", a.maskable)
                put("manifestUrl", a.manifestUrl ?: ""); put("installedAt", a.installedAt)
            })
        }
        prefs.edit().putString("apps", arr.toString()).apply()
    }
}
