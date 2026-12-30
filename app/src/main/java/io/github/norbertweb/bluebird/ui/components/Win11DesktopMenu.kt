package io.github.norbertweb.bluebird.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import io.github.norbertweb.bluebird.i18n.Icon
import androidx.compose.material3.Surface
import io.github.norbertweb.bluebird.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// ─────────────────────────────────────────────────────────────────
// Windows 11 desktop context menu: measurements, colours, rows and glyphs.
//
// Measured from a 100 % Windows 11 screenshot (screenshot px ÷ 0.65 = dp):
//   main menu 292 dp wide, 36 dp rows on a 38 dp pitch, 9 dp separator blocks
//   submenu   252 dp wide, 31 dp rows, overlaps its parent by a few dp
//   8 dp corners, 4 dp side inset, 16 dp glyphs, 14 sp label, 11.5 sp shortcut
// ─────────────────────────────────────────────────────────────────

internal object Win11Ctx {
    val MenuWidth = 260.dp
    val SubMenuWidth = 228.dp
    val RowHeight = 33.dp
    val RowGap = 2.dp
    val SubRowHeight = 30.dp
    val Corner = RoundedCornerShape(8.dp)
    val RowCorner = RoundedCornerShape(4.dp)
}

@Immutable
internal data class Win11CtxColors(
    val background: Color,
    val border: Color,
    val divider: Color,
    val hover: Color,
    val text: Color,
    val shortcut: Color,
    val disabled: Color,
    val accent: Color,
    val danger: Color = Color(0xFFC42B1C)
)

internal fun win11CtxColors(isDark: Boolean): Win11CtxColors =
    if (isDark) Win11CtxColors(
        background = Color(0xFF2C2C2C),
        border = Color(0x33000000),
        divider = Color(0x1FFFFFFF),
        hover = Color(0x0FFFFFFF),
        text = Color(0xFFFFFFFF),
        shortcut = Color(0xFF9E9E9E),
        disabled = Color(0xFF6E6E6E),
        accent = Color(0xFF4CC2D6),
        danger = Color(0xFFFF99A4)
    ) else Win11CtxColors(
        background = Color(0xFFF9F9F9),
        border = Color(0x14000000),
        divider = Color(0x14000000),
        hover = Color(0x0A000000),
        text = Color(0xFF1B1B1B),
        shortcut = Color(0xFF6B6B6B),
        disabled = Color(0xFFA0A0A0),
        accent = Color(0xFF12808F)
    )

/** The menu panel. Scrolls when the screen is too short for it (phones in landscape). */
@Composable
internal fun Win11CtxSurface(
    c: Win11CtxColors,
    width: Dp = Win11Ctx.MenuWidth,
    rowGap: Dp = Win11Ctx.RowGap,
    content: @Composable ColumnScope.() -> Unit
) {
    val maxHeight = (LocalConfiguration.current.screenHeightDp - 24).coerceAtLeast(160).dp
    Surface(
        modifier = Modifier.width(width),
        shape = Win11Ctx.Corner,
        color = c.background,
        shadowElevation = 8.dp,
        border = BorderStroke(1.dp, c.border)
    ) {
        Column(
            Modifier
                .heightIn(max = maxHeight)
                .verticalScroll(rememberScrollState())
                .padding(vertical = 3.dp),
            verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(rowGap),
            content = content
        )
    }
}

/** Highlight on mouse hover or while a finger is down, plus the tap itself. */
@Composable
private fun Modifier.win11Pressable(c: Win11CtxColors, enabled: Boolean, selected: Boolean, onClick: () -> Unit): Modifier {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    var pressed by remember { mutableStateOf(false) }
    val click by rememberUpdatedState(onClick)
    return this
        .clip(Win11Ctx.RowCorner)
        .background(if (enabled && (hovered || pressed || selected)) c.hover else Color.Transparent)
        .hoverable(interaction, enabled)
        .pointerInput(enabled) {
            if (enabled) detectTapGestures(
                onPress = { pressed = true; tryAwaitRelease(); pressed = false },
                onTap = { click() }
            )
        }
}

/** A row of the main menu (and of the New / Open with submenus). */
@Composable
internal fun Win11CtxItem(
    c: Win11CtxColors,
    label: String,
    icon: ImageVector? = null,
    shortcut: String? = null,
    chevron: Boolean = false,
    enabled: Boolean = true,
    selected: Boolean = false,
    bold: Boolean = false,
    color: Color? = null,
    onClick: () -> Unit
) {
    val textColor = if (!enabled) c.disabled else color ?: c.text
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp)
            .height(Win11Ctx.RowHeight)
            .win11Pressable(c, enabled, selected, onClick)
            .padding(start = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // The icon column is kept even without an icon, so "Refresh" lines up with the other labels.
        Box(Modifier.size(16.dp)) {
            if (icon != null) Icon(
                icon, null,
                // Win11Glyphs carry their own two colours; other icons take the text colour.
                tint = if (icon.name.startsWith(WIN11_GLYPH_PREFIX)) Color.Unspecified else textColor,
                modifier = Modifier.size(16.dp).alpha(if (enabled) 1f else 0.4f)
            )
        }
        Spacer(Modifier.width(12.dp))
        Text(
            label, color = textColor, fontSize = 13.sp,
            fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f)
        )
        if (shortcut != null) Text(shortcut, color = c.shortcut, fontSize = 11.5.sp, maxLines = 1)
        // Chevron column: Ctrl+Z stops before it, Shift+F10 runs into it, as on Windows.
        when {
            chevron -> Box(Modifier.width(26.dp), contentAlignment = Alignment.Center) {
                Icon(FluentIcon.ChevronRight, null, tint = c.shortcut, modifier = Modifier.size(12.dp))
            }
            shortcut != null -> Spacer(Modifier.width(if (shortcut.startsWith("Shift")) 11.dp else 26.dp))
            else -> Spacer(Modifier.width(10.dp))
        }
    }
}

/** A submenu row with the bullet / tick column in front of the icon (View and Sort by). */
@Composable
internal fun Win11CtxOption(
    c: Win11CtxColors,
    label: String,
    icon: ImageVector? = null,
    shortcut: String? = null,
    dot: Boolean = false,
    check: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val textColor = if (enabled) c.text else c.disabled
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp)
            .height(Win11Ctx.SubRowHeight)
            .win11Pressable(c, enabled, false, onClick)
            .padding(end = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.width(32.dp), contentAlignment = Alignment.Center) {
            if (dot) Box(Modifier.size(5.dp).clip(CircleShape).background(textColor))
            else if (check) Icon(FluentIcon.Checkmark, null, tint = textColor, modifier = Modifier.size(14.dp))
        }
        Spacer(Modifier.width(4.dp))
        Box(Modifier.size(16.dp)) {
            if (icon != null) Icon(
                icon, null, tint = Color.Unspecified,
                modifier = Modifier.size(16.dp).alpha(if (enabled) 1f else 0.4f)
            )
        }
        Spacer(Modifier.width(12.dp))
        Text(
            label, color = textColor, fontSize = 13.sp, maxLines = 1,
            overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f)
        )
        if (shortcut != null) Text(shortcut, color = c.shortcut, fontSize = 11.5.sp, maxLines = 1)
    }
}

/** Edge-to-edge hairline. With the menu's row gap this makes the 9 dp block of Windows. */
@Composable
internal fun Win11CtxDivider(c: Win11CtxColors, vertical: Dp = 3.dp) {
    Spacer(Modifier.padding(vertical = vertical).fillMaxWidth().height(1.dp).background(c.divider))
}

// ─────────────────────────────────────────────────────────────────
// Glyphs, drawn on a 16 × 16 grid: a text-coloured line with a teal accent.
// ─────────────────────────────────────────────────────────────────
private const val WIN11_GLYPH_PREFIX = "Win11Ctx."

private class Layer(val path: String, val accent: Boolean = false, val fill: Boolean = false, val color: Color? = null)

private fun glyph(name: String, c: Win11CtxColors, vararg layers: Layer): ImageVector {
    val b = ImageVector.Builder(
        name = WIN11_GLYPH_PREFIX + name,
        defaultWidth = 16.dp, defaultHeight = 16.dp,
        viewportWidth = 16f, viewportHeight = 16f
    )
    layers.forEach { l ->
        val brush = SolidColor(l.color ?: if (l.accent) c.accent else c.text)
        b.addPath(
            pathData = PathParser().parsePathString(l.path).toNodes(),
            fill = if (l.fill) brush else null,
            stroke = if (l.fill) null else brush,
            strokeLineWidth = 1f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        )
    }
    return b.build()
}

internal class Win11Glyphs(c: Win11CtxColors) {
    private val fourSquares =
        "M2.5 2.5h3.6v3.6h-3.6z M9.9 2.5h3.6v3.6h-3.6z M2.5 9.9h3.6v3.6h-3.6z M9.9 9.9h3.6v3.6h-3.6z"

    val view = glyph("view", c, Layer(fourSquares))
    val sortBy = glyph(
        "sort", c,
        Layer("M5 13.5V2.8 M2.3 5.5L5 2.8l2.7 2.7"),
        Layer("M11 2.5v10.7 M8.3 10.5l2.7 2.7l2.7-2.7")
    )
    val undo = glyph("undo", c, Layer("M2.5 2.5v4.7h4.7 M2.8 6.8C5 2.6 10.5 2 12.8 5.200C14.800 8.200 12.500 10.500 7.500 14.200", accent = true))
    val newItem = glyph(
        "new", c,
        Layer("M8 1.6a6.400 6.400 0 1 0 0.010 0z", accent = true),
        Layer("M8 5v6 M5 8h6", accent = true)
    )
    val displaySettings = glyph(
        "display", c,
        Layer("M7 3h6.500a1 1 0 0 1 1 1v6.500a1 1 0 0 1-1 1h-9.500a1 1 0 0 1-1-1V8"),
        Layer("M6 14h6 M7.500 11.500v2.500 M10.500 11.500v2.500"),
        Layer("M4 1.300a2.700 2.700 0 1 0 0.010 0z", accent = true),
        Layer("M4 3.200a0.800 0.800 0 1 0 0.010 0z", accent = true, fill = true)
    )
    val personalize = glyph(
        "personalize", c,
        Layer("M13 1.800c0.800-0.400 1.600 0.400 1.200 1.200L8.500 10.500L5.500 7.500z"),
        Layer("M5.500 8.800c-2 0-2 2-2.200 3.200c-0.200 1-0.800 1.500-1.600 1.900c2 0.800 5.500 0.600 5.500-2.700z", accent = true)
    )
    val showMore = glyph(
        "more", c,
        Layer("M7 2.500H4a1.500 1.500 0 0 0-1.500 1.500v8a1.500 1.500 0 0 0 1.500 1.500h8a1.500 1.500 0 0 0 1.500-1.500V9"),
        Layer("M9.500 2.500h4v4 M13.300 2.700L8.500 7.500 M2.500 8h5.500v5.500")
    )
    val largeIcons = glyph("large", c, Layer("M3.500 1.500h9a1 1 0 0 1 1 1v8a1 1 0 0 1-1 1h-9a1 1 0 0 1-1-1v-8a1 1 0 0 1 1-1z M3 14.500h10"))
    val mediumIcons = glyph("medium", c, Layer("M5 2.500h6a1 1 0 0 1 1 1v5.500a1 1 0 0 1-1 1H5a1 1 0 0 1-1-1V3.500a1 1 0 0 1 1-1z M4 13.500h8"))
    val smallIcons = glyph("small", c, Layer(fourSquares))
    val autoArrange = glyph(
        "auto", c,
        Layer("M3 3h10v10H3z", accent = true),
        Layer("M1.500 1.500h3v3h-3z M11.500 1.500h3v3h-3z M1.500 11.500h3v3h-3z M11.500 11.500h3v3h-3z", accent = true, fill = true),
        Layer("M8 5.500L10.500 8L8 10.500L5.500 8z", accent = true, fill = true)
    )
    val alignGrid = glyph(
        "align", c,
        Layer("M4 4h8v9H4z"),
        Layer("M1.500 2h4 M2 1.500v4 M14.500 2h-4 M14 1.500v4", accent = true)
    )
    val paste = glyph(
        "paste", c,
        Layer("M5.500 2.500H4a1 1 0 0 0-1 1v10a1 1 0 0 0 1 1h8a1 1 0 0 0 1-1v-10a1 1 0 0 0-1-1h-1.500"),
        Layer("M6 1.500h4v2.500H6z", accent = true)
    )
}
