package io.github.norbertweb.bluebird.ui.theme

import io.github.norbertweb.bluebird.edition.Edition
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import io.github.norbertweb.bluebird.ui.components.DesktopPreferences

// ─────────────────────────────────────────────────────────────────────────────
// Theme STYLES (the colour family) — separate from the light/dark MODE.
//
//   • Mode  (System / Light / Dark)  → LauncherUiState.appTheme, default System.
//   • Style (this file)              → which palette light and dark are drawn in.
//
// "Windows 11" uses the Windows 11 / WinUI surface and accent values. The other styles are
// Bluebird's own palettes. The styles change colours only; they add no wallpapers or artwork.
// ─────────────────────────────────────────────────────────────────────────────
class ThemeStyle(
    val id: String,
    /** English name; run through ui() before showing it. */
    val label: String,
    /** Window / flyout surfaces (DS.surfaceDark / DS.surfaceLight). */
    val windowDark: Color, val windowLight: Color,
    /** App background and cards (Material background / surface). */
    val baseDark: Color, val baseLight: Color,
    val containerDark: Color, val containerLight: Color,
    /** Accent used by the shared design system (DS.accentStart / accentEnd). */
    val accent: Color, val accentEnd: Color,
    /** Brand accent used by Material controls and bluebirdColors.AccentBlue*. */
    val brand: Color, val brandLight: Color, val brandDark: Color,
    /** Built-in wallpaper that goes with the style (index into DEFAULT_WALLPAPERS). */
    val wallpaperIndex: Int
)

object ThemeStyles {
    val Bluebird = ThemeStyle(
        id = "bluebird", label = "Bluebird",
        windowDark = Color(0xFF202020), windowLight = Color(0xFFF7F7F7),
        baseDark = Color(0xFF1C1C1C), baseLight = Color(0xFFF7F7F7),
        containerDark = Color(0xFF242424), containerLight = Color(0xFFFFFFFF),
        accent = Color(0xFF0078D4), accentEnd = Color(0xFF005FB8),
        brand = Color(0xFF0F6CBD), brandLight = Color(0xFF479EF5), brandDark = Color(0xFF115EA3),
        wallpaperIndex = 0
    )

    /** Windows 11 (WinUI) values: #202020 / #F3F3F3 base, #2C2C2C / #FFFFFF layers, #0078D4 accent. */
    val Windows11 = ThemeStyle(
        id = "windows11", label = "Windows 11",
        windowDark = Color(0xFF202020), windowLight = Color(0xFFF3F3F3),
        baseDark = Color(0xFF202020), baseLight = Color(0xFFF3F3F3),
        containerDark = Color(0xFF2C2C2C), containerLight = Color(0xFFFFFFFF),
        accent = Color(0xFF0078D4), accentEnd = Color(0xFF005FB8),
        brand = Color(0xFF0067C0), brandLight = Color(0xFF60CDFF), brandDark = Color(0xFF003E92),
        wallpaperIndex = 0
    )

    val Ocean = ThemeStyle(
        id = "ocean", label = "Ocean",
        windowDark = Color(0xFF0F1B22), windowLight = Color(0xFFF0F7FA),
        baseDark = Color(0xFF0C161C), baseLight = Color(0xFFF0F7FA),
        containerDark = Color(0xFF16262F), containerLight = Color(0xFFFFFFFF),
        accent = Color(0xFF0E7490), accentEnd = Color(0xFF155E75),
        brand = Color(0xFF0E7490), brandLight = Color(0xFF22D3EE), brandDark = Color(0xFF155E75),
        wallpaperIndex = 1
    )

    val Forest = ThemeStyle(
        id = "forest", label = "Forest",
        windowDark = Color(0xFF121A15), windowLight = Color(0xFFF2F7F3),
        baseDark = Color(0xFF0E1511), baseLight = Color(0xFFF2F7F3),
        containerDark = Color(0xFF1B2620), containerLight = Color(0xFFFFFFFF),
        accent = Color(0xFF2F7D4F), accentEnd = Color(0xFF1F5A38),
        brand = Color(0xFF2F7D4F), brandLight = Color(0xFF6CCB92), brandDark = Color(0xFF1F5A38),
        wallpaperIndex = 0
    )

    val Sunset = ThemeStyle(
        id = "sunset", label = "Sunset",
        windowDark = Color(0xFF1C1512), windowLight = Color(0xFFFBF5F0),
        baseDark = Color(0xFF171110), baseLight = Color(0xFFFBF5F0),
        containerDark = Color(0xFF2A1F1A), containerLight = Color(0xFFFFFFFF),
        accent = Color(0xFFC2410C), accentEnd = Color(0xFF9A3412),
        brand = Color(0xFFC2410C), brandLight = Color(0xFFFB923C), brandDark = Color(0xFF9A3412),
        wallpaperIndex = 1
    )

    val Violet = ThemeStyle(
        id = "violet", label = "Violet",
        windowDark = Color(0xFF17131F), windowLight = Color(0xFFF6F3FB),
        baseDark = Color(0xFF120F19), baseLight = Color(0xFFF6F3FB),
        containerDark = Color(0xFF221C2E), containerLight = Color(0xFFFFFFFF),
        accent = Color(0xFF6D28D9), accentEnd = Color(0xFF5B21B6),
        brand = Color(0xFF6D28D9), brandLight = Color(0xFFA78BFA), brandDark = Color(0xFF5B21B6),
        wallpaperIndex = 0
    )

    val all: List<ThemeStyle> = listOf(Bluebird, Windows11, Ocean, Forest, Sunset, Violet)

    fun byId(id: String?): ThemeStyle = all.firstOrNull { it.id == id } ?: Bluebird
}

/**
 * The style currently in force. It is Compose state, so every composable that reads a colour from
 * [bluebirdColors] or the design system updates the moment the user picks another style.
 */
object ThemeSettings {
    var style: ThemeStyle by mutableStateOf(ThemeStyles.Bluebird)
        private set

    /** Reads the saved style. Call once at start-up, before the first frame. */
    fun load(context: Context) {
        style = ThemeStyles.byId(DesktopPreferences(context).themeStyle)
    }

    fun apply(context: Context, newStyle: ThemeStyle) {
        style = newStyle
        DesktopPreferences(context).themeStyle = newStyle.id
        Edition.event("theme_changed", "style" to newStyle.id)
    }
}
