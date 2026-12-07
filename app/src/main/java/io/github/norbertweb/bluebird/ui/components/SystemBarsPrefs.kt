package io.github.norbertweb.bluebird.ui.components

import android.app.Activity
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBarsIgnoringVisibility
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

// ─────────────────────────────────────────────────────────────────────────────
// STATUS BAR + NAVIGATION BAR SETTINGS
//
// Everything the user can choose about the Android status bar and the 3-button navigation bar
// lives here, so MainActivity (visibility), DesktopScreen (layout + colours) and Settings all read
// the same values.
//
//  - Status bar:       shown or hidden (hidden = the original full-screen look, still the default).
//  - Navigation bar:   immersive (hidden until the user swipes from the edge) or always visible.
//  - Bar colour:       BLACK (default: a solid black bar never fights with the taskbar colours),
//                      CONTRAST (a shade close to the taskbar colour that still sets it apart, in
//                      both light and dark theme) or TASKBAR (the taskbar colour continues behind
//                      the buttons, as before).
//  - Landscape:        keep the bar OUTSIDE the desktop (black), so in landscape it never sits under
//                      the taskbar. Uses the real insets, so it adapts: a phone's side bar and a
//                      tablet's bottom bar are both handled.
//
// Gesture navigation: the bar is only a thin pill, so none of the colour/landscape options are
// recommended there and they are ignored (see NavigationStyle).
// ─────────────────────────────────────────────────────────────────────────────

enum class NavBarColorMode { BLACK, CONTRAST, TASKBAR }

enum class NavigationStyle {
    /** Back / Home / Recents buttons (3-button, and 2-button on Android 9). */
    BUTTONS,
    /** Gesture navigation: just a thin pill. */
    GESTURE;

    companion object {
        /**
         * [navThicknessDp] is the navigation bar's real thickness measured from the window insets,
         * ignoring whether it is hidden right now: a gesture pill is thin (about 16-24 dp), three
         * buttons are about 48 dp.
         */
        fun detect(ctx: Context, navThicknessDp: Float): NavigationStyle {
            if (navThicknessDp > 0f && navThicknessDp < 32f) return GESTURE
            if (Build.VERSION.SDK_INT >= 29) {
                // 0 = 3-button, 1 = 2-button, 2 = gestural.
                val mode = runCatching {
                    Settings.Secure.getInt(ctx.contentResolver, "navigation_mode", -1)
                }.getOrDefault(-1)
                if (mode == 2) return GESTURE
            }
            return BUTTONS
        }
    }
}

object SystemBarsPrefs {
    private const val FILE = "system_bars_settings"

    /** Bumps whenever a choice changes so the desktop re-reads it immediately. */
    var version by mutableIntStateOf(0)
        private set

    private fun prefs(ctx: Context) =
        ctx.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    // Default OFF keeps today's behaviour (status bar hidden) for existing users.
    fun showStatusBar(ctx: Context): Boolean = prefs(ctx).getBoolean("showStatusBar", false)
    fun setShowStatusBar(ctx: Context, value: Boolean) {
        prefs(ctx).edit().putBoolean("showStatusBar", value).apply(); version++
    }

    /** Immersive: the navigation bar is hidden until the user swipes in from the edge. Default OFF. */
    fun immersiveNavBar(ctx: Context): Boolean = prefs(ctx).getBoolean("immersiveNavBar", false)
    fun setImmersiveNavBar(ctx: Context, value: Boolean) {
        prefs(ctx).edit().putBoolean("immersiveNavBar", value).apply(); version++
    }

    fun navBarColorMode(ctx: Context): NavBarColorMode {
        val saved = prefs(ctx).getString("navBarColorMode", null)
        return NavBarColorMode.entries.firstOrNull { it.name == saved } ?: NavBarColorMode.BLACK
    }
    fun setNavBarColorMode(ctx: Context, mode: NavBarColorMode) {
        prefs(ctx).edit().putString("navBarColorMode", mode.name).apply(); version++
    }

    /** Landscape: keep the navigation bar outside the desktop, in black. Default ON. */
    fun landscapeBoundary(ctx: Context): Boolean = prefs(ctx).getBoolean("landscapeBoundary", true)
    fun setLandscapeBoundary(ctx: Context, value: Boolean) {
        prefs(ctx).edit().putBoolean("landscapeBoundary", value).apply(); version++
    }
}

/**
 * Shows or hides the status bar and the navigation bar to match the settings. Called from
 * MainActivity (create / resume / focus: Android resets hidden bars whenever a menu or dialog
 * takes focus) and from DesktopScreen when a setting changes.
 */
fun Activity.applySystemBarVisibility() {
    val controller = WindowInsetsControllerCompat(window, window.decorView)
    if (SystemBarsPrefs.showStatusBar(this)) controller.show(WindowInsetsCompat.Type.statusBars())
    else controller.hide(WindowInsetsCompat.Type.statusBars())
    if (SystemBarsPrefs.immersiveNavBar(this)) controller.hide(WindowInsetsCompat.Type.navigationBars())
    else controller.show(WindowInsetsCompat.Type.navigationBars())
    controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
}

/** What DesktopScreen should draw around the desktop for the current settings, device and theme. */
@Immutable
data class SystemBarStyle(
    val navigation: NavigationStyle = NavigationStyle.GESTURE,
    /** Keep the whole navigation bar (bottom AND sides) outside the desktop. */
    val padNavAll: Boolean = false,
    /** Keep only the bottom part of the navigation bar outside the desktop. */
    val padNavBottom: Boolean = false,
    /** Keep the status bar outside the desktop (only true while it is shown). */
    val padStatus: Boolean = false,
    val navColor: Color = Color.Black,
    val statusColor: Color = Color.Black,
    /** Icons (Back/Home/Recents) drawn dark because the bar behind them is light. */
    val navIconsDark: Boolean = false,
    val statusIconsDark: Boolean = false
) {
    /**
     * True when the taskbar's own background should continue under the navigation bar (the taskbar
     * grows by the bar's height). False when the bar is kept outside the desktop instead.
     */
    val taskbarExtendsUnderNav: Boolean get() = !padNavAll && !padNavBottom
}

val LocalSystemBarStyle = staticCompositionLocalOf { SystemBarStyle() }

/** The taskbar is #1C1C1C (dark) / #F3F3F3 (light); this is a shade near it that still stands apart. */
private fun contrastColor(isDark: Boolean): Color =
    if (isDark) Color(0xFF101010) else lerp(Color(0xFFF3F3F3), Color.Black, 0.14f)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun rememberNavigationStyle(): NavigationStyle {
    val ctx = LocalContext.current
    val density = LocalDensity.current
    val dir = LocalLayoutDirection.current
    val insets = WindowInsets.navigationBarsIgnoringVisibility
    val thicknessPx = maxOf(insets.getBottom(density), insets.getLeft(density, dir), insets.getRight(density, dir))
    val thicknessDp = thicknessPx / density.density
    return remember(thicknessDp) { NavigationStyle.detect(ctx, thicknessDp) }
}

@Composable
fun rememberSystemBarStyle(isDark: Boolean): SystemBarStyle {
    val ctx = LocalContext.current
    val config = LocalConfiguration.current
    val navigation = rememberNavigationStyle()
    @Suppress("UNUSED_VARIABLE") val settingsVersion = SystemBarsPrefs.version // re-resolve on change
    val landscape = config.orientation == Configuration.ORIENTATION_LANDSCAPE
    val mode = SystemBarsPrefs.navBarColorMode(ctx)
    val buttons = navigation == NavigationStyle.BUTTONS
    val statusShown = SystemBarsPrefs.showStatusBar(ctx)

    val padAll = buttons && landscape && SystemBarsPrefs.landscapeBoundary(ctx)
    val padBottom = buttons && !padAll && mode != NavBarColorMode.TASKBAR

    // Landscape boundary is always black; otherwise the chosen colour.
    val navColor = if (!padAll && mode == NavBarColorMode.CONTRAST) contrastColor(isDark) else Color.Black
    val statusColor = if (mode == NavBarColorMode.CONTRAST) contrastColor(isDark) else Color.Black
    // Light bar behind the icons -> dark icons. Black bars always get light icons.
    val navLight = navColor != Color.Black && !isDark
    val statusLight = statusColor != Color.Black && !isDark

    return remember(navigation, padAll, padBottom, statusShown, navColor, statusColor) {
        SystemBarStyle(
            navigation = navigation,
            padNavAll = padAll,
            padNavBottom = padBottom,
            padStatus = statusShown,
            navColor = navColor,
            statusColor = statusColor,
            navIconsDark = navLight,
            statusIconsDark = statusLight
        )
    }
}

/** Tells Android whether the status/navigation icons should be dark or light. */
fun Activity.applySystemBarIconColors(style: SystemBarStyle) {
    val controller = WindowCompat.getInsetsController(window, window.decorView)
    controller.isAppearanceLightStatusBars = style.statusIconsDark
    controller.isAppearanceLightNavigationBars = style.navIconsDark
}

/** The Activity behind a (possibly wrapped) Context, or null. (Named findHostActivity: PowerMenu.kt and LanguageSettings.kt already have private findActivity helpers.) */
fun Context.findHostActivity(): Activity? {
    var c: Context? = this
    while (c is android.content.ContextWrapper) {
        if (c is Activity) return c
        c = c.baseContext
    }
    return null
}
