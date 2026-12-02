package io.github.norbertweb.bluebird.ui.components

import android.content.Context
import android.content.res.Resources
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf

// ─────────────────────────────────────────────────────────────────────────────
// TASKBAR SIZE — the single source of truth for how big the taskbar and everything on it is
//
// One preset decides the bar height, button size, icon size, Start button, search pill and tray
// icons together, so they always stay in proportion. The taskbar draws from it, and the desktop
// icon area, flyout offsets and window area follow the REAL measured taskbar, never a second
// copy of the number (two copies disagreeing was what left a dead gap above the taskbar).
// ─────────────────────────────────────────────────────────────────────────────

/** What the user picks in Settings → Appearance → Taskbar. */
enum class TaskbarSizeSetting { AUTOMATIC, SMALL, MEDIUM, LARGE, EXTRA_LARGE }

/** Concrete sizes (all dp) for one preset. */
data class TaskbarMetrics(
    val level: TaskbarSizeSetting,
    val heightDp: Int,
    val buttonDp: Int,
    val iconDp: Int,
    val startDp: Int,
    val startLogoDp: Int,
    val searchWidthDp: Int,
    val searchHeightDp: Int,
    val searchIconDp: Int,
    val trayIconDp: Int
)

object TaskbarSizes {
    val SMALL       = TaskbarMetrics(TaskbarSizeSetting.SMALL,       40, 34, 18, 36, 24, 160, 32, 16, 13)
    val MEDIUM      = TaskbarMetrics(TaskbarSizeSetting.MEDIUM,      48, 40, 22, 42, 28, 180, 36, 18, 15)
    val LARGE       = TaskbarMetrics(TaskbarSizeSetting.LARGE,       56, 46, 26, 48, 32, 200, 40, 20, 17)
    val EXTRA_LARGE = TaskbarMetrics(TaskbarSizeSetting.EXTRA_LARGE, 64, 52, 30, 54, 36, 220, 44, 22, 19)

    fun forLevel(level: TaskbarSizeSetting): TaskbarMetrics = when (level) {
        TaskbarSizeSetting.MEDIUM      -> MEDIUM
        TaskbarSizeSetting.LARGE       -> LARGE
        TaskbarSizeSetting.EXTRA_LARGE -> EXTRA_LARGE
        else                           -> SMALL
    }
}

/** The metrics in force; provided by Taskbar() so every piece of the bar reads the same values. */
val LocalTaskbarMetrics = staticCompositionLocalOf { TaskbarSizes.SMALL }

object TaskbarSizePrefs {
    private const val FILE = "taskbar_settings"
    private const val KEY = "taskbarSizePreset"
    private const val KEY_MIGRATED = "taskbarSizeMigrated"

    /** Bumps whenever the choice changes so the taskbar and desktop re-read it immediately. */
    var version by mutableIntStateOf(0)
        private set

    private fun prefs(ctx: Context) = ctx.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    /**
     * Early versions saved an unrelated "taskbarHeight" (Compact / Normal / Large) and a rounded
     * option that the taskbar no longer honours but the desktop layout still read, which is what
     * reserved a dead strip above the taskbar. Drop both once so nothing stale can leak back in.
     */
    private fun migrateOnce(ctx: Context) {
        val p = prefs(ctx)
        if (p.getBoolean(KEY_MIGRATED, false)) return
        p.edit().remove("taskbarHeight").remove("roundedTaskbar").putBoolean(KEY_MIGRATED, true).apply()
    }

    fun get(ctx: Context): TaskbarSizeSetting {
        migrateOnce(ctx)
        val saved = prefs(ctx).getString(KEY, null)
        return TaskbarSizeSetting.entries.firstOrNull { it.name == saved } ?: TaskbarSizeSetting.AUTOMATIC
    }

    fun set(ctx: Context, setting: TaskbarSizeSetting) {
        prefs(ctx).edit().putString(KEY, setting.name).apply()
        version++
    }

    /**
     * What "Automatic" resolves to. Uses the PHYSICAL screen (the system's own density, ignoring
     * Bluebird's desktop-mode density override) so a phone, a small tablet and a large tablet get
     * different sizes: under 600 dp smallest width → Small, under 900 → Medium, under 1280 →
     * Large, beyond → Extra large. A 13" tablet at 360 dpi lands on Large.
     */
    fun automaticLevel(): TaskbarSizeSetting {
        val dm = Resources.getSystem().displayMetrics
        val smallestDp = minOf(dm.widthPixels, dm.heightPixels) / dm.density
        return when {
            smallestDp < 600f  -> TaskbarSizeSetting.SMALL
            smallestDp < 900f  -> TaskbarSizeSetting.MEDIUM
            smallestDp < 1280f -> TaskbarSizeSetting.LARGE
            else               -> TaskbarSizeSetting.EXTRA_LARGE
        }
    }

    /** The concrete metrics for the saved choice ("Automatic" already resolved). */
    fun metrics(ctx: Context): TaskbarMetrics {
        val setting = get(ctx)
        return TaskbarSizes.forLevel(if (setting == TaskbarSizeSetting.AUTOMATIC) automaticLevel() else setting)
    }
}
