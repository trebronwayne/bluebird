package io.github.norbertweb.bluebird.ui.screens

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

// ─────────────────────────────────────────────────────────────────────────────
// WINDOWS 11 SETTINGS — DESIGN TOKENS
//
// Every colour below was measured from the reference screenshots (light and dark) and cross-checked
// against the WinUI 3 / Fluent token table:
//
//                          measured in screenshots     token
//   page / Mica fallback   light #F3F3F3, dark #202020 SolidBackgroundFillColorBase
//   card                   light #FBFBFB, dark #2B2B2B CardBackgroundFillColorDefault (white 70 % / white 5.12 %)
//   selected nav item      light #EAEAEA, dark #2E2E2E SubtleFillColorSecondary (black 3.5 % / white 6 %)
//   search box             light #FCFCFC              ControlFillColorDefault (white 70 %)
//   accent (light)         #0067C0                    SystemAccentColorDark1 (default blue)
//   accent (dark)          #60CDFF in WinUI default. The dark screenshot uses a custom cyan accent, so this is the
//                          default Windows 11 dark accent; change ACCENT_DARK below to match your own.
//
// Cards, buttons, fields and the nav selection use the translucent WinUI fills when Mica / blur is
// active, and the solid equivalents above when it is not. Nothing else in Settings hard-codes a colour.
// ─────────────────────────────────────────────────────────────────────────────

/** true = Settings uses Bluebird's accent (bluebirdColors.AccentBlue) instead of the Windows 11 default blue. */
internal const val SETTINGS_USE_APP_ACCENT = false

private val ACCENT_LIGHT = Color(0xFF0067C0)
private val ACCENT_DARK = Color(0xFF60CDFF)

@Immutable
internal class WinColors(
    val dark: Boolean,
    /** Page background (shown through Mica when blur is on). */
    val base: Color,
    val card: Color,
    val cardHover: Color,
    val cardPressed: Color,
    val cardStroke: Color,
    val divider: Color,
    /** Pure black (light) / white (dark). Use .copy(alpha = …) for tints. */
    val ink: Color,
    val text1: Color,
    val text2: Color,
    val text3: Color,
    val textDisabled: Color,
    val controlFill: Color,
    val controlFillHover: Color,
    val controlFillPressed: Color,
    val controlStroke: Color,
    val controlStrokeBottom: Color,
    /** Toggle outline, radio outline, slider track, search-box underline. */
    val controlStrong: Color,
    val subtleHover: Color,
    val subtlePressed: Color,
    val navSelected: Color,
    val accent: Color,
    val accentHover: Color,
    val accentPressed: Color,
    val onAccent: Color,
    /** Drop-down / menu / drawer surface. */
    val flyout: Color,
    val flyoutStroke: Color,
    val dialogTop: Color,
    val dialogBottom: Color,
    val scrim: Color,
    val success: Color,
    val caution: Color,
    val critical: Color,
    /** Dark bezel around monitor thumbnails. */
    val bezel: Color
)

/**
 * @param translucent true when Mica / blur is active: card + control fills become the translucent WinUI
 *        values so the blur shows through, exactly like Windows 11 Settings over Mica.
 */
internal fun winColors(dark: Boolean, translucent: Boolean, appAccent: Color? = null): WinColors {
    val accent = if (SETTINGS_USE_APP_ACCENT && appAccent != null) appAccent else if (dark) ACCENT_DARK else ACCENT_LIGHT
    return if (!dark) WinColors(
        dark = false,
        base = Color(0xFFF3F3F3),
        card = if (translucent) Color(0xB3FFFFFF) else Color(0xFFFBFBFB),
        cardHover = if (translucent) Color(0x80F6F6F6) else Color(0xFFF6F6F6),
        cardPressed = if (translucent) Color(0x4DF6F6F6) else Color(0xFFF3F3F3),
        cardStroke = Color(0x0F000000),
        divider = Color(0x0F000000),
        ink = Color(0xFF000000),
        text1 = Color(0xE4000000),
        text2 = Color(0x9E000000),
        text3 = Color(0x72000000),
        textDisabled = Color(0x5C000000),
        controlFill = Color(0xB3FFFFFF),
        controlFillHover = Color(0x80F9F9F9),
        controlFillPressed = Color(0x4DF9F9F9),
        controlStroke = Color(0x0F000000),
        controlStrokeBottom = Color(0x29000000),
        controlStrong = Color(0x72000000),
        subtleHover = Color(0x09000000),
        subtlePressed = Color(0x06000000),
        navSelected = Color(0x09000000),
        accent = accent,
        accentHover = accent.copy(alpha = 0.9f),
        accentPressed = accent.copy(alpha = 0.8f),
        onAccent = Color(0xFFFFFFFF),
        flyout = Color(0xFFF9F9F9),
        flyoutStroke = Color(0x0F000000),
        dialogTop = Color(0xFFFBFBFB),
        dialogBottom = Color(0xFFF3F3F3),
        scrim = Color(0x66000000),
        success = Color(0xFF0F7B0F),
        caution = Color(0xFF9D5D00),
        critical = Color(0xFFC42B1C),
        bezel = Color(0xFF1B1B1B)
    ) else WinColors(
        dark = true,
        base = Color(0xFF202020),
        card = if (translucent) Color(0x0DFFFFFF) else Color(0xFF2B2B2B),
        cardHover = if (translucent) Color(0x15FFFFFF) else Color(0xFF323232),
        cardPressed = if (translucent) Color(0x08FFFFFF) else Color(0xFF272727),
        cardStroke = Color(0x19000000),
        divider = Color(0x15FFFFFF),
        ink = Color(0xFFFFFFFF),
        text1 = Color(0xFFFFFFFF),
        text2 = Color(0xC5FFFFFF),
        text3 = Color(0x87FFFFFF),
        textDisabled = Color(0x5DFFFFFF),
        controlFill = Color(0x0FFFFFFF),
        controlFillHover = Color(0x15FFFFFF),
        controlFillPressed = Color(0x08FFFFFF),
        controlStroke = Color(0x12FFFFFF),
        controlStrokeBottom = Color(0x18FFFFFF),
        controlStrong = Color(0x8BFFFFFF),
        subtleHover = Color(0x0FFFFFFF),
        subtlePressed = Color(0x0AFFFFFF),
        navSelected = Color(0x0FFFFFFF),
        accent = accent,
        accentHover = accent.copy(alpha = 0.9f),
        accentPressed = accent.copy(alpha = 0.8f),
        onAccent = Color(0xFF000000),
        flyout = Color(0xFF2C2C2C),
        flyoutStroke = Color(0x33000000),
        dialogTop = Color(0xFF2B2B2B),
        dialogBottom = Color(0xFF202020),
        scrim = Color(0x66000000),
        success = Color(0xFF6CCB5F),
        caution = Color(0xFFFCE100),
        critical = Color(0xFFFF99A4),
        bezel = Color(0xFF0B0B0B)
    )
}

/** Corner radii (Windows 11: controls and cards 4, flyouts and dialogs 8). */
internal object WinShapes {
    val Card = RoundedCornerShape(4.dp)
    val Control = RoundedCornerShape(4.dp)
    val NavItem = RoundedCornerShape(4.dp)
    val Flyout = RoundedCornerShape(8.dp)
    val Dialog = RoundedCornerShape(8.dp)
    val Thumb = RoundedCornerShape(8.dp)
}

/** Window-width breakpoints, taken from WinUI NavigationView (minimal ≤ 640, expanded ≥ 1008). */
internal object WinBreak {
    val Minimal = 640.dp
    val Expanded = 1008.dp
    /** Content width under which cards stack their controls under the text. */
    val CompactContent = 560.dp
    val MaxContent = 960.dp
}

/** Type scale in sp (before the user's text-size multiplier). Pair = size to line height. */
internal object WinType {
    val Caption = 12f to 16f
    val Body = 14f to 20f
    val BodyLarge = 18f to 24f
    val Subtitle = 20f to 28f
    val Title = 28f to 36f
    val TitleCompact = 24f to 32f
}

// ── Icons that do not depend on the Fluent icon pack ─────────────────────────
// Drawn with simple strokes so the chrome (hamburger, back arrow, ⋯, search, trash …) can never fail to
// compile because of an icon name. 24×24 viewport, 1.5 stroke, like Fluent "regular".

private fun strokeIcon(name: String, path: String, width: Float = 1.5f): ImageVector =
    ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).addPath(
        pathData = addPathNodes(path),
        pathFillType = PathFillType.NonZero,
        stroke = SolidColor(Color.Black),
        strokeLineWidth = width,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round
    ).build()

internal object WinIcons {
    val Hamburger: ImageVector by lazy { strokeIcon("hamburger", "M3 6h18M3 12h18M3 18h18") }
    val Back: ImageVector by lazy { strokeIcon("back", "M20 12H5M11 5l-7 7 7 7") }
    val More: ImageVector by lazy { strokeIcon("more", "M5 12h.01M12 12h.01M19 12h.01", 3f) }
    val Search: ImageVector by lazy { strokeIcon("search", "M10.5 3.5a7 7 0 1 0 0 14 7 7 0 0 0 0-14zM15.8 15.8L21 21") }
    val Trash: ImageVector by lazy { strokeIcon("trash", "M4 7h16M10 11v6M14 11v6M6 7l1 13h10l1-13M9 7V4h6v3") }
    val Copy: ImageVector by lazy { strokeIcon("copy", "M8 8h11v13H8zM5 16V3h11") }
    val Folder: ImageVector by lazy { strokeIcon("folder", "M3 6a1 1 0 0 1 1-1h5l2 2h9a1 1 0 0 1 1 1v10a1 1 0 0 1-1 1H4a1 1 0 0 1-1-1z") }
    val Sort: ImageVector by lazy { strokeIcon("sort", "M7 4v16M7 20l-3-3M7 20l3-3M17 20V4M17 4l-3 3M17 4l3 3") }
    val Lock: ImageVector by lazy { strokeIcon("lock", "M6 11h12v10H6zM8 11V7a4 4 0 0 1 8 0v4") }
    val Info: ImageVector by lazy { strokeIcon("info", "M12 3a9 9 0 1 0 0 18 9 9 0 0 0 0-18zM12 11v6M12 7.5h.01") }
    val Check: ImageVector by lazy { strokeIcon("check", "M5 12.5l4.5 4.5L19 7.5", 1.8f) }
    val Close: ImageVector by lazy { strokeIcon("close", "M6 6l12 12M18 6L6 18") }
    val ChevronUp: ImageVector by lazy { strokeIcon("chevup", "M6 15l6-6 6 6", 1.6f) }
    val ChevronDown: ImageVector by lazy { strokeIcon("chevdown", "M6 9l6 6 6-6", 1.6f) }
    val ChevronRight: ImageVector by lazy { strokeIcon("chevright", "M9 6l6 6-6 6", 1.6f) }
}

/** Compact = narrow window (touch): slightly taller controls and 44 dp nav rows. Provided at the screen root. */
internal val LocalWinCompact = compositionLocalOf { false }
