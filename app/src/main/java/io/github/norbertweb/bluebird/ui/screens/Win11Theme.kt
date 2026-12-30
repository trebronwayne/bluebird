package io.github.norbertweb.bluebird.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import io.github.norbertweb.bluebird.i18n.Icon
import io.github.norbertweb.bluebird.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fluent.ui.system.icons.FluentIcons
import fluent.ui.system.icons.regular.ChevronDown

// ════════════════════════════════════════════════════════════════════════════
//  Windows 11 File Explorer — design tokens
//
//  Every value below was either sampled from the reference screenshots you
//  supplied (marked "shot") or, where a JPEG was too noisy / no dark variant
//  exists (classic dialogs), taken from the official Fluent / WinUI 3 token
//  table (marked "fluent").
// ════════════════════════════════════════════════════════════════════════════

@Immutable
class Win11Palette(
    val isDark: Boolean,

    // ── Window chrome ──────────────────────────────────────────────────────
    val tabStrip: Color,          // title / tab strip (Mica base)
    val addressRow: Color,        // back/forward/up + address + search row
    val commandBar: Color,        // New / Cut / Copy / Sort / View row
    val content: Color,           // file area
    val nav: Color,               // navigation pane
    val statusBar: Color,
    val chromeDivider: Color,     // 1dp line between chrome rows

    // ── Fields (address / search) ──────────────────────────────────────────
    val fieldBg: Color,
    val fieldBorder: Color,
    val fieldBorderFocus: Color,

    // ── Text ───────────────────────────────────────────────────────────────
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val textDisabled: Color,
    val groupHeader: Color,       // "Folders (6)", "Devices and drives (1)"
    val divider: Color,

    // ── Accent ─────────────────────────────────────────────────────────────
    val accent: Color,            // text / outline accent
    val accentFill: Color,        // filled controls (checked boxes, pills)
    val onAccentFill: Color,

    // ── Interaction states ─────────────────────────────────────────────────
    val hover: Color,             // subtle fill, already carries alpha
    val pressed: Color,
    val navSelected: Color,
    val itemHover: Color,
    val itemSelected: Color,
    val itemSelectedHover: Color,
    val itemSelectedBorder: Color,

    // ── Flyouts / context menu ─────────────────────────────────────────────
    val menuBg: Color,
    val menuBorder: Color,
    val menuHover: Color,
    val menuDivider: Color,

    // ── Classic dialogs (Folder Options / Properties) ──────────────────────
    val dialogTitle: Color,
    val dialogBody: Color,
    val dialogField: Color,
    val dialogBorder: Color,
    val controlBorder: Color,     // unchecked check / radio ring
    val buttonBg: Color,
    val buttonBorder: Color,

    // ── Scrollbar ──────────────────────────────────────────────────────────
    val scrollThumbIdle: Color,
    val scrollThumbActive: Color,
    val scrollTrack: Color,
    val scrollArrow: Color,

    // ── Drive capacity bar ─────────────────────────────────────────────────
    val driveBarFill: Color,
    val driveBarTrack: Color,
    val driveBarWarn: Color,

    val danger: Color
)

object Win11Palettes {

    val Light = Win11Palette(
        isDark = false,
        tabStrip = Color(0xFFF3F3F3),          // shot: hero title bar
        addressRow = Color(0xFFF9F9F9),        // shot: hero command bar
        commandBar = Color(0xFFF9F9F9),
        content = Color(0xFFFFFFFF),           // shot: content / nav / status
        nav = Color(0xFFFFFFFF),
        statusBar = Color(0xFFFFFFFF),
        chromeDivider = Color(0xFFEBEBEB),     // shot: hero divider
        fieldBg = Color(0xFFFFFFFF),
        fieldBorder = Color(0xFFE1E1E1),       // shot: hero address field
        fieldBorderFocus = Color(0xFF0067C0),
        textPrimary = Color(0xFF1A1A1A),       // shot ≈ #141318 / #252525
        textSecondary = Color(0xFF5F5F5F),
        textTertiary = Color(0xFF767676),      // shot: icons #767676
        textDisabled = Color(0xFFA6A6A6),
        groupHeader = Color(0xFF1E3287),       // shot: "Folders (6)" navy
        divider = Color(0xFFEBEBEB),
        accent = Color(0xFF0067C0),            // shot: checked box #2062A2 ≈ fluent
        accentFill = Color(0xFF0067C0),
        onAccentFill = Color(0xFFFFFFFF),
        hover = Color(0x0F000000),             // fluent SubtleFillSecondary
        pressed = Color(0x09000000),
        navSelected = Color(0xFFD9D9D9),       // shot: nav selected (26, hero)
        itemHover = Color(0xFFE5F3FF),
        itemSelected = Color(0xFFCCE8FF),      // shot: #CCE8FE
        itemSelectedHover = Color(0xFFC2E3FF),
        itemSelectedBorder = Color(0xFF99D1FF),
        menuBg = Color(0xFFFBFBFB),            // shot: #FAFAFA / #FBFBFB
        menuBorder = Color(0xFFE0E0E0),
        menuHover = Color(0x0F000000),
        menuDivider = Color(0xFFE5E5E5),
        dialogTitle = Color(0xFFF3F3F3),       // shot: properties title #F4F4F4
        dialogBody = Color(0xFFF7F7F7),        // shot: properties body #F7F7F7
        dialogField = Color(0xFFFFFFFF),
        dialogBorder = Color(0xFFD0D0D0),
        controlBorder = Color(0xFF8A8A8A),     // fluent ControlStrongStroke
        buttonBg = Color(0xFFFDFDFD),
        buttonBorder = Color(0xFFD1D1D1),
        scrollThumbIdle = Color(0xFFA6A6A6),   // shot: hero nav scrollbar
        scrollThumbActive = Color(0xFF8C8C8C), // shot: gallery scrollbar
        scrollTrack = Color(0xFFF0F0F0),       // shot: #F0F0F0
        scrollArrow = Color(0xFF606060),
        driveBarFill = Color(0xFF26A0DA),
        driveBarTrack = Color(0xFFE6E6E6),
        driveBarWarn = Color(0xFFC42B1C),
        danger = Color(0xFFC42B1C)
    )

    val Dark = Win11Palette(
        isDark = true,
        tabStrip = Color(0xFF202020),          // fluent mica base
        addressRow = Color(0xFF202020),
        commandBar = Color(0xFF202020),
        content = Color(0xFF191919),           // shot: 22/24/25/27 all #191919
        nav = Color(0xFF191919),
        statusBar = Color(0xFF191919),
        chromeDivider = Color(0xFF2B2B2B),
        fieldBg = Color(0xFF2B2B2B),           // shot: address #292C33 ≈
        fieldBorder = Color(0xFF3A3A3A),
        fieldBorderFocus = Color(0xFF60CDFF),
        textPrimary = Color(0xFFFFFFFF),
        textSecondary = Color(0xFFC5C5C5),
        textTertiary = Color(0xFF9D9D9D),      // shot: subtitle #9C9E9D
        textDisabled = Color(0xFF636363),
        groupHeader = Color(0xFFE3E3E3),
        divider = Color(0xFF2E2E2E),
        accent = Color(0xFF60CDFF),
        accentFill = Color(0xFF4CC2FF),        // shot: Recent pill ≈ #479FE9..#4AC1EB
        onAccentFill = Color(0xFF000000),
        hover = Color(0x0FFFFFFF),             // fluent SubtleFillSecondary dark
        pressed = Color(0x0AFFFFFF),
        navSelected = Color(0xFF343434),       // shot: #333333 / #343434
        itemHover = Color(0xFF262626),
        itemSelected = Color(0xFF2D2D2D),      // shot: row selected ≈ #282725
        itemSelectedHover = Color(0xFF333333),
        itemSelectedBorder = Color(0x9960CDFF),
        menuBg = Color(0xFF2C2C2C),            // shot: #2B2B2B / #2C2C2C
        menuBorder = Color(0xFF3A3A3A),
        menuHover = Color(0x0FFFFFFF),
        menuDivider = Color(0xFF3D3D3D),
        dialogTitle = Color(0xFF202020),
        dialogBody = Color(0xFF2B2B2B),
        dialogField = Color(0xFF1F1F1F),
        dialogBorder = Color(0xFF404040),
        controlBorder = Color(0xFF9D9D9D),
        buttonBg = Color(0xFF373737),
        buttonBorder = Color(0xFF4B4B4B),
        scrollThumbIdle = Color(0xFF8A8A8A),
        scrollThumbActive = Color(0xFFAAAAAA),
        scrollTrack = Color(0xFF2B2B2B),
        scrollArrow = Color(0xFFCFCFCF),
        driveBarFill = Color(0xFF4BA5C8),      // shot: This PC drive bar
        driveBarTrack = Color(0xFF4C4C4C),     // shot: #4C4C4C
        driveBarWarn = Color(0xFFFF99A4),
        danger = Color(0xFFFF99A4)
    )

    fun of(isDark: Boolean): Win11Palette = if (isDark) Dark else Light
}

/** Fixed metrics measured from the screenshots (1 dp ≈ 1 px at 100 % scale). */
object Win11Metrics {
    val ControlRadius = 4.dp
    val FlyoutRadius = 8.dp
    val DialogRadius = 8.dp
    val CommandBarHeight = 40.dp
    val AddressRowHeight = 44.dp
    val TabStripHeight = 36.dp
    val FieldHeight = 32.dp
    val NavItemHeight = 32.dp
    val NavWidthExpanded = 220.dp
    val NavWidthRail = 48.dp
    val ListRowHeight = 36.dp
    val StatusBarHeight = 24.dp
    val MenuWidth = 236.dp
    val MenuItemHeight = 36.dp
    val ScrollThin = 2.dp
    val ScrollThick = 6.dp
    val ScrollTrackWidth = 12.dp
}

/**
 * Responsive buckets for the Explorer window. The window is a resizable desktop-shell
 * window, so this is derived from the window's own width, not the screen's.
 *
 *  Compact  < 520dp  – phone-sized windows: icon-only ribbon with overflow, nav rail overlay,
 *                      search collapses to an icon, details columns collapse.
 *  Medium   < 880dp  – tablet / small window: full ribbon with icon-only Sort / View.
 *  Expanded ≥ 880dp  – full Windows 11 layout incl. Details pane and every column.
 */
enum class Win11Width { Compact, Medium, Expanded }

fun win11WidthFor(width: Dp): Win11Width = when {
    width < 520.dp -> Win11Width.Compact
    width < 880.dp -> Win11Width.Medium
    else -> Win11Width.Expanded
}

// ════════════════════════════════════════════════════════════════════════════
//  Icons that don't exist in the Fluent set the project already uses.
//  Drawn from stroke paths so no new dependency / drawable is needed.
// ════════════════════════════════════════════════════════════════════════════

private fun strokeIcon(name: String, vararg paths: String, width: Float = 1.5f): ImageVector =
    ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
        paths.forEach { d ->
            addPath(
                pathData = PathParser().parsePathString(d).toNodes(),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = width,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            )
        }
    }.build()

private fun fillIcon(name: String, vararg paths: String): ImageVector =
    ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
        paths.forEach { d ->
            addPath(
                pathData = PathParser().parsePathString(d).toNodes(),
                fill = SolidColor(Color.Black)
            )
        }
    }.build()

object Win11Icons {
    val Forward by lazy { strokeIcon("Forward", "M4 12h16", "M14 6l6 6-6 6") }
    val Share by lazy {
        strokeIcon("Share", "M12 15V3", "M7.5 7.5L12 3l4.5 4.5", "M5 12v6.5A1.5 1.5 0 006.5 20h11a1.5 1.5 0 001.5-1.5V12")
    }
    val MoreHorizontal by lazy {
        fillIcon(
            "More",
            "M4.5 12a1.6 1.6 0 103.2 0a1.6 1.6 0 10-3.2 0Z",
            "M10.4 12a1.6 1.6 0 103.2 0a1.6 1.6 0 10-3.2 0Z",
            "M16.3 12a1.6 1.6 0 103.2 0a1.6 1.6 0 10-3.2 0Z"
        )
    }
    val Check by lazy { strokeIcon("Check", "M5 12.5l4.5 4.5L19 7.5", width = 2f) }
    val Close by lazy { strokeIcon("Close", "M6 6l12 12", "M18 6L6 18") }
    val Plus by lazy { strokeIcon("Plus", "M12 5v14", "M5 12h14") }
    val PlusCircle by lazy { strokeIcon("PlusCircle", "M12 3a9 9 0 100 18a9 9 0 000-18Z", "M12 8v8", "M8 12h8") }
    val Sort by lazy { strokeIcon("Sort", "M8 4v16", "M4 8l4-4 4 4", "M16 20V4", "M12 16l4 4 4-4") }
    val Pin by lazy {
        strokeIcon("Pin", "M9 4h6l-1 6 3 3H7l3-3-1-6Z", "M12 13v7")
    }
    val Star by lazy {
        strokeIcon("Star", "M12 3.5l2.6 5.3 5.9.9-4.3 4.1 1 5.8L12 16.8 6.8 19.6l1-5.8L3.5 9.7l5.9-.9L12 3.5Z")
    }
    val Clock by lazy { strokeIcon("Clock", "M12 3a9 9 0 100 18a9 9 0 000-18Z", "M12 7v5l3 2") }
    val People by lazy {
        strokeIcon("People", "M9 11a3 3 0 100-6a3 3 0 000 6Z", "M3.5 19a5.5 5.5 0 0111 0", "M16 6.2a3 3 0 010 5.6", "M17.5 14a5.5 5.5 0 013 5")
    }
    val DetailsPane by lazy {
        strokeIcon("DetailsPane", "M4 5h16v14H4Z", "M14.5 5v14")
    }
    val ListView by lazy { strokeIcon("ListView", "M4 7h16", "M4 12h16", "M4 17h16") }
    val TilesView by lazy {
        strokeIcon("TilesView", "M4 4h7v7H4Z", "M13 4h7v7h-7Z", "M4 13h7v7H4Z", "M13 13h7v7h-7Z")
    }
    val Undo by lazy { strokeIcon("Undo", "M9 7L4 12l5 5", "M4 12h10a6 6 0 010 12") }
    val Home by lazy { strokeIcon("Home", "M4 11l8-7 8 7", "M6 10v9h4v-5h4v5h4v-9") }
    val Settings by lazy {
        strokeIcon(
            "Settings",
            "M12 15a3 3 0 100-6a3 3 0 000 6Z",
            "M19.4 13a7.6 7.6 0 000-2l2-1.5-2-3.4-2.3.9a7.6 7.6 0 00-1.7-1L15 3h-4l-.4 2.5a7.6 7.6 0 00-1.7 1l-2.3-.9-2 3.4 2 1.5a7.6 7.6 0 000 2l-2 1.5 2 3.4 2.3-.9a7.6 7.6 0 001.7 1L11 21h4l.4-2.5a7.6 7.6 0 001.7-1l2.3.9 2-3.4-2-1.5Z"
        )
    }
    val Compress by lazy { strokeIcon("Compress", "M5 4h14v16H5Z", "M12 4v3", "M12 9v2", "M12 13v2", "M10 16h4v4h-4Z") }
    val CopyPath by lazy { strokeIcon("CopyPath", "M4 8h16v10H4Z", "M7 12h2", "M11 12h2", "M15 12h2") }
    val Chevron by lazy { strokeIcon("Chevron", "M9 6l6 6-6 6") }
    val SelectNone by lazy { strokeIcon("SelectNone", "M4 4h16v16H4Z", "M8 8l8 8", "M16 8l-8 8") }
    val InvertSelection by lazy { strokeIcon("Invert", "M4 4h16v16H4Z", "M4 4l16 16") }
}

// ════════════════════════════════════════════════════════════════════════════
//  Shared Windows-11-style controls (used by Folder Options + Properties)
// ════════════════════════════════════════════════════════════════════════════

/** Win11 check box: 18dp, 4dp radius, 1.2dp strong stroke, accent fill + check when on. */
@Composable
fun Win11Checkbox(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    p: Win11Palette,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val pressed by interaction.collectIsPressedAsState()
    val ring = if (!enabled) p.textDisabled else p.controlBorder
    val fill = when {
        checked && enabled -> if (pressed) p.accentFill.copy(alpha = 0.8f) else if (hovered) p.accentFill.copy(alpha = 0.9f) else p.accentFill
        checked -> p.textDisabled
        hovered -> p.hover
        else -> Color.Transparent
    }
    Box(
        modifier = modifier
            .size(18.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(fill)
            .then(if (checked) Modifier else Modifier.border(1.dp, ring, RoundedCornerShape(4.dp)))
            .hoverable(interaction)
            .then(
                if (onCheckedChange != null && enabled)
                    Modifier.clickable(interactionSource = interaction, indication = null, role = Role.Checkbox) {
                        onCheckedChange(!checked)
                    }
                else Modifier
            ),
        contentAlignment = Alignment.Center
    ) {
        if (checked) {
            Icon(Win11Icons.Check, null, tint = p.onAccentFill, modifier = Modifier.size(14.dp))
        }
    }
}

/** Win11 radio: 20dp ring; selected = accent disc with a 8dp inner dot (as in the Folder Options shot). */
@Composable
fun Win11RadioButton(
    selected: Boolean,
    onClick: (() -> Unit)?,
    p: Win11Palette,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    Box(
        modifier = modifier
            .size(20.dp)
            .clip(CircleShape)
            .background(
                when {
                    selected && enabled -> p.accentFill
                    selected -> p.textDisabled
                    hovered -> p.hover
                    else -> Color.Transparent
                }
            )
            .then(
                if (selected) Modifier
                else Modifier.border(1.dp, if (enabled) p.controlBorder else p.textDisabled, CircleShape)
            )
            .hoverable(interaction)
            .then(
                if (onClick != null && enabled)
                    Modifier.clickable(interactionSource = interaction, indication = null, role = Role.RadioButton) { onClick() }
                else Modifier
            ),
        contentAlignment = Alignment.Center
    ) {
        if (selected) {
            Box(Modifier.size(8.dp).clip(CircleShape).background(p.onAccentFill))
        }
    }
}

/** A radio / checkbox row: control + label, whole row clickable. */
@Composable
fun Win11ChoiceRow(
    label: String,
    p: Win11Palette,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    control: @Composable () -> Unit,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 30.dp)
            .clip(RoundedCornerShape(4.dp))
            .then(if (enabled) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 4.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        control()
        Text(
            label,
            color = if (enabled) p.textPrimary else p.textDisabled,
            fontSize = 13.sp,
            lineHeight = 17.sp,
            modifier = Modifier.weight(1f, fill = true)
        )
    }
}

/** Standard / default button from the Folder Options shot (default one has a 1.5dp accent outline). */
@Composable
fun Win11Button(
    text: String,
    onClick: () -> Unit,
    p: Win11Palette,
    modifier: Modifier = Modifier,
    isDefault: Boolean = false,
    enabled: Boolean = true
) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val pressed by interaction.collectIsPressedAsState()
    val bg = when {
        !enabled -> p.buttonBg.copy(alpha = 0.5f)
        pressed -> androidx.compose.ui.graphics.lerp(p.buttonBg, p.textPrimary, 0.03f)
        hovered -> androidx.compose.ui.graphics.lerp(p.buttonBg, p.textPrimary, 0.06f)
        else -> p.buttonBg
    }
    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 76.dp, minHeight = 30.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(bg)
            .border(
                if (isDefault && enabled) 1.5.dp else 1.dp,
                if (isDefault && enabled) p.accent else p.buttonBorder,
                RoundedCornerShape(4.dp)
            )
            .hoverable(interaction)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = 14.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = if (enabled) p.textPrimary else p.textDisabled, fontSize = 13.sp)
    }
}

/** Combo box shown in the General tab ("Open File Explorer to: This PC"). */
@Composable
fun Win11ComboBox(
    valueLabel: String,
    options: List<Pair<String, String>>,   // key to label
    onSelect: (String) -> Unit,
    p: Win11Palette,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    Box(modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(32.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(if (hovered) androidx.compose.ui.graphics.lerp(p.dialogField, p.textPrimary, 0.04f) else p.dialogField)
                .border(1.dp, p.dialogBorder, RoundedCornerShape(4.dp))
                .hoverable(interaction)
                .clickable(interactionSource = interaction, indication = null) { expanded = true }
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(valueLabel, color = p.textPrimary, fontSize = 13.sp, modifier = Modifier.weight(1f), maxLines = 1)
            Icon(FluentIcons.Regular.ChevronDown, null, tint = p.textSecondary, modifier = Modifier.size(14.dp))
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.background(p.menuBg)
        ) {
            options.forEach { (key, label) ->
                DropdownMenuItem(
                    text = { Text(label, color = p.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Normal) },
                    onClick = { expanded = false; onSelect(key) }
                )
            }
        }
    }
}

/** Hairline used between ribbon/address/etc. */
@Composable
fun Win11HairlineDivider(p: Win11Palette, modifier: Modifier = Modifier) {
    Spacer(modifier.fillMaxWidth().height(1.dp).background(p.chromeDivider))
}

fun win11Border(p: Win11Palette): BorderStroke = BorderStroke(1.dp, p.fieldBorder)

