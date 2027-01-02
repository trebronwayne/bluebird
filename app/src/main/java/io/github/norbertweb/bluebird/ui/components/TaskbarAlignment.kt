package io.github.norbertweb.bluebird.ui.components

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.LocalContext

/** Windows 11 "Taskbar alignment". Portrait phones follow it too unless that is switched off. */
object TaskbarAlignment {
    private const val KEY = "alignLeft"
    private var changes by mutableStateOf(0)

    private fun prefs(c: Context) = c.getSharedPreferences("taskbar_settings", Context.MODE_PRIVATE)

    fun isLeft(c: Context): Boolean { changes; return prefs(c).getBoolean(KEY, false) }

    fun setLeft(c: Context, left: Boolean) {
        prefs(c).edit().putBoolean(KEY, left).apply()
        changes++
    }

    private const val KEY_PORTRAIT = "alignInPortrait"

    fun inPortrait(c: Context): Boolean { changes; return prefs(c).getBoolean(KEY_PORTRAIT, true) }

    fun setInPortrait(c: Context, on: Boolean) {
        prefs(c).edit().putBoolean(KEY_PORTRAIT, on).apply()
        changes++
    }

    /**
     * Landscape phones, tablets and unfolded foldables. Read from the live window size, because
     * LocalConfiguration kept the old width after a rotation. Uses the system's density, not
     * Bluebird's scaling.
     */
    @Composable
    fun isWide(): Boolean {
        val px = LocalWindowInfo.current.containerSize.width
        return px / LocalContext.current.resources.displayMetrics.density >= 600f
    }

    /** True when the chosen alignment is in effect on this screen. */
    @Composable
    fun applies(): Boolean = isWide() || inPortrait(LocalContext.current)

    /** True when Start, Search and the taskbar should be on the left. */
    @Composable
    fun leftActive(): Boolean = applies() && isLeft(LocalContext.current)
}

/** How Search appears on the taskbar. [label] is the Windows 11 wording. */
enum class TaskbarSearchStyle(val label: String) {
    HIDDEN("Hide"),
    ICON("Search icon only"),
    ICON_AND_LABEL("Search icon and label"),
    BOX("Search box")
}

/** Which pictures the Start and Search buttons use. */
enum class TaskbarIconStyle(val label: String) {
    BLUEBIRD("Bluebird"),
    FLUENT("Fluent color")
}

/** Which buttons and tray icons the taskbar shows. The defaults are the taskbar as it always was. */
data class TaskbarSettings(
    val searchStyle: TaskbarSearchStyle = TaskbarSearchStyle.BOX,
    val iconStyle: TaskbarIconStyle = TaskbarIconStyle.BLUEBIRD,
    val showWidgets: Boolean = true,
    val showDesktopButton: Boolean = true,
    val showClock: Boolean = true,
    val showBattery: Boolean = true,
    val showVolume: Boolean = true,
    val showNetwork: Boolean = true,
    val showRecentApps: Boolean = false,
    /** Most recent apps shown at once, 2 to 6. */
    val recentAppsMax: Int = 4
)

object TaskbarItems {
    /** Bumps on every change so the taskbar redraws at once. */
    var version by mutableStateOf(0)
        private set

    private fun prefs(c: Context) = c.getSharedPreferences("taskbar_settings", Context.MODE_PRIVATE)

    fun load(c: Context): TaskbarSettings {
        val p = prefs(c)
        val style = p.getString("searchStyle", null)
        return TaskbarSettings(
            searchStyle = TaskbarSearchStyle.entries.firstOrNull { it.name == style } ?: TaskbarSearchStyle.BOX,
            iconStyle = TaskbarIconStyle.entries.firstOrNull { it.name == p.getString("iconStyle", null) } ?: TaskbarIconStyle.BLUEBIRD,
            showWidgets = p.getBoolean("showWidgets", true),
            showDesktopButton = p.getBoolean("showDesktopButton", true),
            showClock = p.getBoolean("showClock", true),
            showBattery = p.getBoolean("showBattery", true),
            showVolume = p.getBoolean("showVolume", true),
            showNetwork = p.getBoolean("showNetwork", true),
            showRecentApps = p.getBoolean("showRecentApps", false),
            recentAppsMax = p.getInt("recentAppsMax", 4).coerceIn(2, 6)
        )
    }

    fun save(c: Context, s: TaskbarSettings) {
        prefs(c).edit()
            .putString("searchStyle", s.searchStyle.name)
            .putString("iconStyle", s.iconStyle.name)
            .putBoolean("showWidgets", s.showWidgets)
            .putBoolean("showDesktopButton", s.showDesktopButton)
            .putBoolean("showClock", s.showClock)
            .putBoolean("showBattery", s.showBattery)
            .putBoolean("showVolume", s.showVolume)
            .putBoolean("showNetwork", s.showNetwork)
            .putBoolean("showRecentApps", s.showRecentApps)
            .putInt("recentAppsMax", s.recentAppsMax)
            .apply()
        version++
    }
}

/** [start] and [end] stick to the edges; [center] is centred on the screen unless that would overlap them. */
@Composable
internal fun CenteredBar(
    modifier: Modifier,
    start: @Composable () -> Unit,
    center: @Composable () -> Unit,
    end: @Composable () -> Unit
) {
    Layout(contents = listOf(start, center, end), modifier = modifier) { (s, c, e), constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val left = s.map { it.measure(loose) }
        val right = e.map { it.measure(loose) }
        val lw = left.sumOf { it.width }
        val rw = right.sumOf { it.width }
        val mid = c.map { it.measure(loose.copy(maxWidth = (constraints.maxWidth - lw - rw).coerceAtLeast(0))) }
        val mw = mid.sumOf { it.width }
        val h = constraints.maxHeight
        layout(constraints.maxWidth, h) {
            left.forEach { it.placeRelative(0, (h - it.height) / 2) }
            val x = ((constraints.maxWidth - mw) / 2).coerceAtMost(constraints.maxWidth - rw - mw).coerceAtLeast(lw)
            mid.forEach { it.placeRelative(x, (h - it.height) / 2) }
            right.forEach { it.placeRelative(constraints.maxWidth - rw, (h - it.height) / 2) }
        }
    }
}
