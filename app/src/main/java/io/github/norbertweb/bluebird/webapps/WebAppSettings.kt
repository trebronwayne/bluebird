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

/** How web apps (and, optionally, every Android app) are opened. Tiny SharedPreferences wrapper. */
object WebAppSettings {
    private const val PREFS = "web_app_settings"

    /** Bumps on every change so Compose screens that read it refresh. */
    var version by mutableIntStateOf(0)
        private set

    private fun prefs(c: Context) = c.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private fun bump() { version++ }

    fun defaultMode(c: Context): WebAppLaunchMode =
        runCatching { WebAppLaunchMode.valueOf(prefs(c).getString("default_mode", null) ?: "") }.getOrDefault(WebAppLaunchMode.BLUEBIRD_WINDOW)

    fun setDefaultMode(c: Context, m: WebAppLaunchMode) { prefs(c).edit().putString("default_mode", m.name).apply(); bump() }

    /** Per-app choice, or null when the app follows the default. */
    fun overrideFor(c: Context, pkg: String): WebAppLaunchMode? =
        prefs(c).getString("mode_$pkg", null)?.let { runCatching { WebAppLaunchMode.valueOf(it) }.getOrNull() }

    fun setOverride(c: Context, pkg: String, m: WebAppLaunchMode?) {
        prefs(c).edit().apply { if (m == null) remove("mode_$pkg") else putString("mode_$pkg", m.name) }.apply(); bump()
    }

    fun modeFor(c: Context, pkg: String) = overrideFor(c, pkg) ?: defaultMode(c)

    /** When on, every Android app (not just web apps) opens as a freeform window. */
    fun freeformAllApps(c: Context) = prefs(c).getBoolean("freeform_all", false)
    fun setFreeformAllApps(c: Context, on: Boolean) { prefs(c).edit().putBoolean("freeform_all", on).apply(); bump() }

    /** Freeform window size as a percentage of the screen (40-95). */
    fun freeformPercent(c: Context) = prefs(c).getInt("freeform_percent", 72).coerceIn(40, 95)
    fun setFreeformPercent(c: Context, p: Int) { prefs(c).edit().putInt("freeform_percent", p.coerceIn(40, 95)).apply(); bump() }
}
