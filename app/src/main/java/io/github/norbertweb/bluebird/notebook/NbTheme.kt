package io.github.norbertweb.bluebird.notebook

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.norbertweb.bluebird.ui.theme.LocalBluebirdFontFamily

// ─────────────────────────────────────────────────────────────────────────────
// NOTEBOOK — DESIGN TOKENS
//
// Values are copied from the Windows 11 Settings screen (SwColors in WinTheme.kt) so the two apps
// look like siblings, but this file deliberately does NOT import anything from Settings: the
// Notebook can evolve (or Settings can change) without breaking the other.
// ─────────────────────────────────────────────────────────────────────────────

private val ACCENT_LIGHT = Color(0xFF0067C0)
private val ACCENT_DARK = Color(0xFF60CDFF)

@Immutable
internal class NbColors(
    val dark: Boolean,
    val base: Color,
    val card: Color,
    val cardHover: Color,
    val cardStroke: Color,
    val divider: Color,
    val text1: Color,
    val text2: Color,
    val text3: Color,
    val textDisabled: Color,
    val controlFill: Color,
    val controlFillHover: Color,
    val controlStroke: Color,
    val controlStrong: Color,
    val subtleHover: Color,
    val navSelected: Color,
    val accent: Color,
    val onAccent: Color,
    val flyout: Color,
    val flyoutStroke: Color,
    val scrim: Color,
    val success: Color,
    val caution: Color,
    val critical: Color,
    /** The pane that holds navigation (slightly different from the page, like Mica vs. Mica Alt). */
    val pane: Color,
)

internal fun nbColors(dark: Boolean): NbColors = if (!dark) NbColors(
    dark = false,
    base = Color(0xFFF3F3F3),
    card = Color(0xFFFBFBFB),
    cardHover = Color(0xFFF6F6F6),
    cardStroke = Color(0x0F000000),
    divider = Color(0x0F000000),
    text1 = Color(0xE4000000),
    text2 = Color(0x9E000000),
    text3 = Color(0x72000000),
    textDisabled = Color(0x5C000000),
    controlFill = Color(0xFFFFFFFF),
    controlFillHover = Color(0xFFF9F9F9),
    controlStroke = Color(0x0F000000),
    controlStrong = Color(0x72000000),
    subtleHover = Color(0x09000000),
    navSelected = Color(0x09000000),
    accent = ACCENT_LIGHT,
    onAccent = Color(0xFFFFFFFF),
    flyout = Color(0xFFF9F9F9),
    flyoutStroke = Color(0x0F000000),
    scrim = Color(0x66000000),
    success = Color(0xFF0F7B0F),
    caution = Color(0xFF9D5D00),
    critical = Color(0xFFC42B1C),
    pane = Color(0xFFEEEEEE),
) else NbColors(
    dark = true,
    base = Color(0xFF202020),
    card = Color(0xFF2B2B2B),
    cardHover = Color(0xFF323232),
    cardStroke = Color(0x19000000),
    divider = Color(0x15FFFFFF),
    text1 = Color(0xFFFFFFFF),
    text2 = Color(0xC5FFFFFF),
    text3 = Color(0x87FFFFFF),
    textDisabled = Color(0x5DFFFFFF),
    controlFill = Color(0x0FFFFFFF),
    controlFillHover = Color(0x15FFFFFF),
    controlStroke = Color(0x12FFFFFF),
    controlStrong = Color(0x8BFFFFFF),
    subtleHover = Color(0x0FFFFFFF),
    navSelected = Color(0x0FFFFFFF),
    accent = ACCENT_DARK,
    onAccent = Color(0xFF000000),
    flyout = Color(0xFF2C2C2C),
    flyoutStroke = Color(0x33000000),
    scrim = Color(0x66000000),
    success = Color(0xFF6CCB5F),
    caution = Color(0xFFFCE100),
    critical = Color(0xFFFF99A4),
    pane = Color(0xFF1B1B1B),
)

internal val LocalNb = staticCompositionLocalOf { nbColors(false) }

/** true when the window is narrow (phone): drawer navigation, single-column layouts. */
internal val LocalNbCompact = compositionLocalOf { false }

internal object NbShapes {
    val Card = RoundedCornerShape(4.dp)
    val Control = RoundedCornerShape(4.dp)
    val Flyout = RoundedCornerShape(8.dp)
    val Dialog = RoundedCornerShape(8.dp)
    val Tile = RoundedCornerShape(8.dp)
}

/** Windows 11 type ramp. Pair = font size to line height (sp). */
internal object NbType {
    val Caption = 12f to 16f
    val Body = 14f to 20f
    val BodyLarge = 18f to 24f
    val Subtitle = 20f to 28f
    val Title = 28f to 36f
    val TitleCompact = 24f to 32f
}

@Composable
internal fun nbStyle(
    size: Pair<Float, Float> = NbType.Body,
    color: Color = LocalNb.current.text1,
    weight: FontWeight = FontWeight.Normal,
): TextStyle = TextStyle(
    fontFamily = LocalBluebirdFontFamily.current,
    fontSize = size.first.sp,
    lineHeight = size.second.sp,
    fontWeight = weight,
    color = color,
)

// ── Note colours (Sticky-Notes style): light fill, dark fill, accent dot ─────

internal class NbNoteColor(val name: String, val light: Color, val dark: Color, val dot: Color)

internal val NbNoteColors = listOf(
    NbNoteColor("Default", Color(0xFFFBFBFB), Color(0xFF2B2B2B), Color(0xFF8A8A8A)),
    NbNoteColor("Yellow", Color(0xFFFFF4C2), Color(0xFF4A4420), Color(0xFFF2C811)),
    NbNoteColor("Green", Color(0xFFDDF3D8), Color(0xFF2C4A2E), Color(0xFF5DB85B)),
    NbNoteColor("Pink", Color(0xFFFADCE8), Color(0xFF4F2D3C), Color(0xFFE56FA0)),
    NbNoteColor("Purple", Color(0xFFE6DBF6), Color(0xFF3D3254), Color(0xFF9A74D6)),
    NbNoteColor("Blue", Color(0xFFD6E9FA), Color(0xFF263F57), Color(0xFF3B98E8)),
    NbNoteColor("Gray", Color(0xFFE4E4E4), Color(0xFF3A3A3A), Color(0xFF9E9E9E)),
)

internal fun noteFill(index: Int, dark: Boolean): Color {
    val c = NbNoteColors.getOrElse(index) { NbNoteColors[0] }
    return if (dark) c.dark else c.light
}

internal fun noteDot(index: Int): Color = NbNoteColors.getOrElse(index) { NbNoteColors[0] }.dot

// ── Icons ────────────────────────────────────────────────────────────────────
// Simple stroked paths (24×24, 1.5 stroke) so nothing here depends on the Fluent icon pack.

private fun stroke(name: String, path: String, width: Float = 1.5f): ImageVector =
    ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).addPath(
        pathData = addPathNodes(path),
        pathFillType = PathFillType.NonZero,
        stroke = SolidColor(Color.Black),
        strokeLineWidth = width,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
    ).build()

internal object NbIcons {
    val Hamburger: ImageVector by lazy { stroke("hamburger", "M3 6h18M3 12h18M3 18h18") }
    val Back: ImageVector by lazy { stroke("back", "M20 12H5M11 5l-7 7 7 7") }
    val More: ImageVector by lazy { stroke("more", "M5 12h.01M12 12h.01M19 12h.01", 3f) }
    val Search: ImageVector by lazy { stroke("search", "M10.5 3.5a7 7 0 1 0 0 14 7 7 0 0 0 0-14zM15.8 15.8L21 21") }
    val Trash: ImageVector by lazy { stroke("trash", "M4 7h16M10 11v6M14 11v6M6 7l1 13h10l1-13M9 7V4h6v3") }
    val Folder: ImageVector by lazy { stroke("folder", "M3 6a1 1 0 0 1 1-1h5l2 2h9a1 1 0 0 1 1 1v10a1 1 0 0 1-1 1H4a1 1 0 0 1-1-1z") }
    val FolderPlus: ImageVector by lazy { stroke("folderplus", "M3 6a1 1 0 0 1 1-1h5l2 2h9a1 1 0 0 1 1 1v10a1 1 0 0 1-1 1H4a1 1 0 0 1-1-1zM12 11v6M9 14h6") }
    val Sort: ImageVector by lazy { stroke("sort", "M7 4v16M7 20l-3-3M7 20l3-3M17 20V4M17 4l-3 3M17 4l3 3") }
    val Info: ImageVector by lazy { stroke("info", "M12 3a9 9 0 1 0 0 18 9 9 0 0 0 0-18zM12 11v6M12 7.5h.01") }
    val Check: ImageVector by lazy { stroke("check", "M5 12.5l4.5 4.5L19 7.5", 1.8f) }
    val Close: ImageVector by lazy { stroke("close", "M6 6l12 12M18 6L6 18") }
    val ChevronDown: ImageVector by lazy { stroke("chevdown", "M6 9l6 6 6-6", 1.6f) }
    val ChevronRight: ImageVector by lazy { stroke("chevright", "M9 6l6 6-6 6", 1.6f) }
    val Home: ImageVector by lazy { stroke("home", "M4 11l8-7 8 7M6 10v10h12V10M10 20v-6h4v6") }
    val Note: ImageVector by lazy { stroke("note", "M6 3h9l4 4v14H6zM15 3v4h4M9 12h7M9 16h5") }
    val Doc: ImageVector by lazy { stroke("doc", "M6 3h9l4 4v14H6zM15 3v4h4M9 13h6M9 17h6") }
    val DocPlus: ImageVector by lazy { stroke("docplus", "M6 3h9l4 4v14H6zM15 3v4h4M12 11v6M9 14h6") }
    val Star: ImageVector by lazy { stroke("star", "M12 3l2.7 5.6 6.1.9-4.4 4.3 1 6.1L12 17l-5.4 2.9 1-6.1L3.2 9.5l6.1-.9z") }
    val Pin: ImageVector by lazy { stroke("pin", "M9 4h6l-1 6 3 3H7l3-3zM12 13v8") }
    val Plus: ImageVector by lazy { stroke("plus", "M12 5v14M5 12h14", 1.8f) }
    val Grid: ImageVector by lazy { stroke("grid", "M4 4h6v6H4zM14 4h6v6h-6zM4 14h6v6H4zM14 14h6v6h-6z") }
    val ListView: ImageVector by lazy { stroke("list", "M8 6h12M8 12h12M8 18h12M4 6h.01M4 12h.01M4 18h.01", 2f) }
    val Share: ImageVector by lazy { stroke("share", "M12 3v12M8 7l4-4 4 4M5 12v8h14v-8") }
    val Bookmark: ImageVector by lazy { stroke("bookmark", "M7 3h10v18l-5-4-5 4z") }
    val Edit: ImageVector by lazy { stroke("edit", "M4 20h4L19 9l-4-4L4 16zM13.5 6.5l4 4") }
    val Undo: ImageVector by lazy { stroke("undo", "M9 14L4 9l5-5M4 9h10a6 6 0 0 1 0 12h-3") }
    val Redo: ImageVector by lazy { stroke("redo", "M15 14l5-5-5-5M20 9H10a6 6 0 0 0 0 12h3") }
    val Bold: ImageVector by lazy { stroke("bold", "M7 4h6a4 4 0 0 1 0 8H7zM7 12h7a4 4 0 0 1 0 8H7z", 1.8f) }
    val Italic: ImageVector by lazy { stroke("italic", "M10 4h8M6 20h8M15 4L9 20") }
    val Underline: ImageVector by lazy { stroke("underline", "M7 4v7a5 5 0 0 0 10 0V4M5 21h14") }
    val ZoomIn: ImageVector by lazy { stroke("zoomin", "M10.5 3.5a7 7 0 1 0 0 14 7 7 0 0 0 0-14zM15.8 15.8L21 21M10.5 7.5v6M7.5 10.5h6") }
    val ZoomOut: ImageVector by lazy { stroke("zoomout", "M10.5 3.5a7 7 0 1 0 0 14 7 7 0 0 0 0-14zM15.8 15.8L21 21M7.5 10.5h6") }
    val Moon: ImageVector by lazy { stroke("moon", "M20 14.5A8 8 0 0 1 9.5 4 8 8 0 1 0 20 14.5z") }
    val Restore: ImageVector by lazy { stroke("restore", "M4 12a8 8 0 1 0 3-6.2M4 4v5h5") }
    val Checklist: ImageVector by lazy { stroke("checklist", "M4 6l2 2 3-3M4 14l2 2 3-3M12 7h8M12 15h8") }
    val FitWidth: ImageVector by lazy { stroke("fitwidth", "M4 12h16M8 8l-4 4 4 4M16 8l4 4-4 4") }
    val Pages: ImageVector by lazy { stroke("pages", "M5 3h10v14H5zM9 21h10V7") }
    val Save: ImageVector by lazy { stroke("save", "M5 4h11l3 3v13H5zM8 4v5h7V4M8 20v-6h8v6") }
    val Open: ImageVector by lazy { stroke("open", "M3 7a1 1 0 0 1 1-1h5l2 2h8a1 1 0 0 1 1 1v2M3 7v11a1 1 0 0 0 1 1h14l3-8H7l-3 8") }
    val Move: ImageVector by lazy { stroke("move", "M4 12h14M13 7l5 5-5 5M4 5v14") }
    val Scan: ImageVector by lazy { stroke("scan", "M4 8V5a1 1 0 0 1 1-1h3M16 4h3a1 1 0 0 1 1 1v3M20 16v3a1 1 0 0 1-1 1h-3M8 20H5a1 1 0 0 1-1-1v-3M4 12h16") }
    val Sidebar: ImageVector by lazy { stroke("sidebar", "M4 5h16v14H4zM9 5v14") }
}
