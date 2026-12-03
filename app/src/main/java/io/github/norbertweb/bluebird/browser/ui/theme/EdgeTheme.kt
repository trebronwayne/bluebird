package io.github.norbertweb.bluebird.browser.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Microsoft Edge (Windows 11) palette. Dark values were sampled from the Edge dark
 * new-tab screenshot; light values follow Edge's light theme. Tweak colours here only.
 */
@Immutable
class EdgeColors(
    val isDark: Boolean,
    val frame: Color,          // tab strip background
    val tabActive: Color,
    val tabHover: Color,
    val toolbar: Color,
    val omnibox: Color,
    val omniboxBorder: Color,
    val focusRing: Color,
    val page: Color,
    val flyout: Color,         // menus, side panels, dialogs
    val flyoutBorder: Color,
    val field: Color,          // NTP search box, tiles
    val chip: Color,           // NTP footer pills
    val chipBorder: Color,
    val text: Color,
    val textSecondary: Color,
    val icon: Color,
    val divider: Color,
    val hover: Color,
    val accent: Color,
    val onAccent: Color,
    val scrim: Color
)

val EdgeDark = EdgeColors(
    isDark = true,
    frame = Color(0xFF0A0A0A),
    tabActive = Color(0xFF3B3B3B),
    tabHover = Color(0xFF1F1F1F),
    toolbar = Color(0xFF2B2B2B),
    omnibox = Color(0xFF1B1B1B),
    omniboxBorder = Color(0xFF3B3B3B),
    focusRing = Color(0xFF60CDFF),
    page = Color(0xFF242424),
    flyout = Color(0xFF2B2B2B),
    flyoutBorder = Color(0xFF3F3F3F),
    field = Color(0xFF4A4A4A),
    chip = Color(0xFF1F1F1F),
    chipBorder = Color(0xFF535353),
    text = Color(0xFFE6E6E6),
    textSecondary = Color(0xFF9E9E9E),
    icon = Color(0xFFE6E6E6),
    divider = Color(0xFF3F3F3F),
    hover = Color(0x1FFFFFFF),
    accent = Color(0xFF60CDFF),
    onAccent = Color(0xFF003A5C),
    scrim = Color(0x66000000)
)

val EdgeLight = EdgeColors(
    isDark = false,
    frame = Color(0xFFDCDDE1),
    tabActive = Color(0xFFFFFFFF),
    tabHover = Color(0xFFE9EAEE),
    toolbar = Color(0xFFFFFFFF),
    omnibox = Color(0xFFF3F4F8),
    omniboxBorder = Color(0xFFD1D1D1),
    focusRing = Color(0xFF0F6CBD),
    page = Color(0xFFF7F7F7),
    flyout = Color(0xFFFFFFFF),
    flyoutBorder = Color(0xFFE0E0E0),
    field = Color(0xFFFFFFFF),
    chip = Color(0xFFFFFFFF),
    chipBorder = Color(0xFFD1D1D1),
    text = Color(0xFF1B1B1B),
    textSecondary = Color(0xFF616161),
    icon = Color(0xFF424242),
    divider = Color(0xFFE0E0E0),
    hover = Color(0x14000000),
    accent = Color(0xFF0F6CBD),
    onAccent = Color(0xFFFFFFFF),
    scrim = Color(0x33000000)
)

fun edgeColors(isDark: Boolean) = if (isDark) EdgeDark else EdgeLight

enum class EdgeSize { COMPACT, MEDIUM, EXPANDED }

/** Window-width breakpoints. Bluebird windows float, so we size by the window, not the screen. */
fun edgeSizeFor(widthDp: Dp): EdgeSize = when {
    widthDp < 520.dp -> EdgeSize.COMPACT
    widthDp < 900.dp -> EdgeSize.MEDIUM
    else -> EdgeSize.EXPANDED
}

@Immutable
class EdgeMetrics(
    val tabStripHeight: Dp,
    val tabHeight: Dp,
    val toolbarHeight: Dp,
    val button: Dp,
    val icon: Dp,
    val omniboxHeight: Dp,
    val favoritesHeight: Dp
)

fun edgeMetrics(size: EdgeSize) = when (size) {
    EdgeSize.COMPACT -> EdgeMetrics(40.dp, 34.dp, 48.dp, 38.dp, 18.dp, 36.dp, 34.dp)
    EdgeSize.MEDIUM -> EdgeMetrics(40.dp, 34.dp, 46.dp, 34.dp, 17.dp, 34.dp, 32.dp)
    EdgeSize.EXPANDED -> EdgeMetrics(40.dp, 34.dp, 44.dp, 32.dp, 16.dp, 32.dp, 32.dp)
}
