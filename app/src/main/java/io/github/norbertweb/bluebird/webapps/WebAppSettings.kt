package io.github.norbertweb.bluebird.webapps

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue

enum class WebAppLaunchMode(val label: String) {
    BLUEBIRD_WINDOW("In a Bluebird window"),
    FREEFORM("Freeform Android window"),
    ANDROID("Android default (full screen)")
}

enum class ExternalLinkMode(val label: String) {
    ASK("Ask me each time"),
    BLUEBIRD_BROWSER("Bluebird Browser"),
    SYSTEM_BROWSER("Android default browser")
}

/**
 * How web apps (and, optionally, every Android app) open.
 *
 * Launch mode, desktop site and link handling each have ONE default here that every app follows, and
 * each app can override launch mode and desktop site. Link handling stays universal: where a link
 * opens is a habit of the person, not of a particular site.
 */
object WebAppSettings {
    private const val PREFS = "web_app_settings"

    /** Bumps on every change so Compose screens (and open windows) that read it refresh. */
    var version by mutableIntStateOf(0)
        private set

    private fun prefs(c: Context) = c.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private fun bump() { version++ }

    // ── launch mode ──
    fun defaultMode(c: Context): WebAppLaunchMode =
        runCatching { WebAppLaunchMode.valueOf(prefs(c).getString("default_mode", null) ?: "") }.getOrDefault(WebAppLaunchMode.BLUEBIRD_WINDOW)
    fun setDefaultMode(c: Context, m: WebAppLaunchMode) { prefs(c).edit().putString("default_mode", m.name).apply(); bump() }
    fun overrideFor(c: Context, key: String): WebAppLaunchMode? =
        prefs(c).getString("mode_$key", null)?.let { runCatching { WebAppLaunchMode.valueOf(it) }.getOrNull() }
    fun setOverride(c: Context, key: String, m: WebAppLaunchMode?) {
        prefs(c).edit().apply { if (m == null) remove("mode_$key") else putString("mode_$key", m.name) }.apply(); bump()
    }
    fun modeFor(c: Context, key: String) = overrideFor(c, key) ?: defaultMode(c)

    // ── desktop site ──
    fun defaultDesktop(c: Context) = prefs(c).getBoolean("desktop_default", false)
    fun setDefaultDesktop(c: Context, on: Boolean) { prefs(c).edit().putBoolean("desktop_default", on).apply(); bump() }
    fun desktopOverride(c: Context, key: String): Boolean? = prefs(c).takeIf { it.contains("desktop_$key") }?.getBoolean("desktop_$key", false)
    fun setDesktopOverride(c: Context, key: String, on: Boolean?) {
        prefs(c).edit().apply { if (on == null) remove("desktop_$key") else putBoolean("desktop_$key", on) }.apply(); bump()
    }
    fun desktopFor(c: Context, key: String) = desktopOverride(c, key) ?: defaultDesktop(c)

    // ── links that leave the app ──
    fun externalLinks(c: Context): ExternalLinkMode =
        runCatching { ExternalLinkMode.valueOf(prefs(c).getString("external_links", null) ?: "") }.getOrDefault(ExternalLinkMode.ASK)
    fun setExternalLinks(c: Context, m: ExternalLinkMode) { prefs(c).edit().putString("external_links", m.name).apply(); bump() }

    // ── freeform ──
    fun freeformAllApps(c: Context) = prefs(c).getBoolean("freeform_all", false)
    fun setFreeformAllApps(c: Context, on: Boolean) { prefs(c).edit().putBoolean("freeform_all", on).apply(); bump() }
    fun freeformPercent(c: Context) = prefs(c).getInt("freeform_percent", 72).coerceIn(40, 95)
    fun setFreeformPercent(c: Context, p: Int) { prefs(c).edit().putInt("freeform_percent", p.coerceIn(40, 95)).apply(); bump() }
}
