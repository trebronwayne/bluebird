package io.github.norbertweb.bluebird.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import fluent.ui.system.icons.FluentIcons
import fluent.ui.system.icons.regular.Open
import io.github.norbertweb.bluebird.R
import io.github.norbertweb.bluebird.i18n.ui
import io.github.norbertweb.bluebird.ui.components.cardHaze
import io.github.norbertweb.bluebird.ui.theme.LocalBluebirdFontFamily
import kotlin.math.roundToInt

// ─────────────────────────────────────────────────────────────────────────────
// WINDOWS 11 CONTROL KIT
//
// Everything Settings draws goes through these. Sizes follow WinUI 3 / the Windows Community Toolkit
// SettingsCard: card min-height 68, 16 dp side padding, 20 dp glyph, 4 dp corner radius, 4 dp between
// cards; 32 dp buttons / combo boxes / text boxes; 40×20 toggle; 36 dp menu rows.
// Colours come from WinColors only (see WinTheme.kt).
// ─────────────────────────────────────────────────────────────────────────────

/** Text with the Windows type ramp, scaled by the user's text-size setting. */
@Composable
internal fun WinText(
    text: String,
    a: ScreenArgs,
    modifier: Modifier = Modifier,
    type: Pair<Float, Float> = WinType.Body,
    color: Color = a.w.text1,
    weight: FontWeight = FontWeight.Normal,
    maxLines: Int = Int.MAX_VALUE,
    textAlign: TextAlign? = null
) {
    Text(
        text = text,
        modifier = modifier,
        color = color,
        fontSize = (type.first * a.scale).sp,
        lineHeight = (type.second * a.scale).sp,
        fontWeight = weight,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        textAlign = textAlign
    )
}

/** Card surface: clip → blur haze → fill → 1 dp stroke (same order the old Settings used, so blur keeps working). */
@Composable
internal fun Modifier.winSurface(
    a: ScreenArgs,
    fill: Color,
    shape: RoundedCornerShape = WinShapes.Card,
    stroke: Color? = a.w.cardStroke
): Modifier {
    var m = this.clip(shape).cardHaze(a.isDark, shape).background(fill)
    if (stroke != null) m = m.border(1.dp, stroke, shape)
    return m
}

// ── Layout helpers ───────────────────────────────────────────────────────────

/** A run of cards: 4 dp apart, like the Settings app. */
@Composable
internal fun WinStack(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp), content = content)
}

/** Section title (14 sp semibold) above a stack of cards. A null title just gives you the stack. */
@Composable
internal fun WinSection(a: ScreenArgs, title: String?, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (title != null) WinText(title, a, weight = FontWeight.SemiBold, modifier = Modifier.padding(top = 4.dp))
        WinStack(content = content)
    }
}

// ── Cards ────────────────────────────────────────────────────────────────────

/**
 * The Windows 11 SettingsCard.
 *
 * [stack] = this card carries a wide control (combo box, buttons). When the window is narrow the control
 * drops below the text instead of squeezing it, as the Settings app does.
 */
@Composable
internal fun WinCard(
    a: ScreenArgs,
    title: String,
    modifier: Modifier = Modifier,
    description: String? = null,
    icon: ImageVector? = null,
    iconTint: Color? = null,
    leading: (@Composable () -> Unit)? = null,
    chevron: Boolean = false,
    external: Boolean = false,
    stack: Boolean = false,
    enabled: Boolean = true,
    titleColor: Color? = null,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null
) {
    val src = remember { MutableInteractionSource() }
    val hovered by src.collectIsHoveredAsState()
    val pressed by src.collectIsPressedAsState()
    val isClickable = onClick != null && enabled
    val fill = when {
        isClickable && pressed -> a.w.cardPressed
        isClickable && hovered -> a.w.cardHover
        else -> a.w.card
    }
    var m = modifier.fillMaxWidth().alpha(if (enabled) 1f else 0.5f).winSurface(a, fill)
    if (onClick != null && enabled) {
        m = m.hoverable(src).clickable(interactionSource = src, indication = null, role = Role.Button, onClick = onClick)
    }

    @Composable fun Lead() {
        if (leading != null) { leading(); Spacer(Modifier.width(16.dp)) }
        else if (icon != null) {
            Icon(icon, null, tint = iconTint ?: a.w.text1, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(16.dp))
        }
    }
    @Composable fun Tail() {
        if (external) {
            Spacer(Modifier.width(16.dp))
            Icon(FluentIcons.Regular.Open, null, tint = a.w.text2, modifier = Modifier.size(14.dp))
        } else if (chevron) {
            Spacer(Modifier.width(16.dp))
            Icon(WinIcons.ChevronRight, null, tint = a.w.text2, modifier = Modifier.size(14.dp))
        }
    }
    @Composable fun Texts(mod: Modifier) {
        Column(mod, verticalArrangement = Arrangement.Center) {
            WinText(title, a, color = titleColor ?: a.w.text1)
            if (!description.isNullOrBlank()) WinText(description, a, type = WinType.Caption, color = a.w.text2)
        }
    }

    if (stack && a.compact && trailing != null) {
        Column(
            m.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Lead(); Texts(Modifier.weight(1f)); Tail()
            }
            val indent = if (leading != null) 48.dp else if (icon != null) 36.dp else 0.dp
            Row(
                Modifier.padding(start = indent),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) { trailing() }
        }
    } else {
        Row(
            m.heightIn(min = 68.dp).padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Lead()
            Texts(Modifier.weight(1f))
            if (trailing != null) { Spacer(Modifier.width(16.dp)); trailing() }
            Tail()
        }
    }
}

/** Card with an On/Off toggle; the whole card toggles it. */
@Composable
internal fun WinToggleCard(
    a: ScreenArgs,
    title: String,
    checked: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    description: String? = null,
    icon: ImageVector? = null,
    enabled: Boolean = true
) {
    WinCard(a, title, modifier, description, icon, enabled = enabled, onClick = onToggle) {
        WinToggle(a, checked, enabled = enabled)
    }
}

/** Plain label / value row (device specifications, app details). */
@Composable
internal fun WinInfoRow(
    a: ScreenArgs,
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    onCopy: (() -> Unit)? = null,
    onClick: (() -> Unit)? = null
) {
    WinCard(a, label, modifier, onClick = onClick) {
        WinText(
            value, a, color = a.w.text2, textAlign = TextAlign.End,
            modifier = Modifier.widthIn(max = if (a.compact) 180.dp else 360.dp)
        )
        if (onCopy != null) {
            Spacer(Modifier.width(8.dp))
            WinIconButton(a, WinIcons.Copy, onCopy, size = 28.dp, iconSize = 14.dp)
        }
    }
}

/** Win11 InfoBar: neutral card with an info glyph. */
@Composable
internal fun WinInfoBar(a: ScreenArgs, text: String, modifier: Modifier = Modifier, title: String? = null) {
    Row(
        modifier.fillMaxWidth().winSurface(a, a.w.card).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(WinIcons.Info, null, tint = a.w.accent, modifier = Modifier.size(20.dp))
        Column(Modifier.weight(1f)) {
            if (title != null) WinText(title, a, weight = FontWeight.SemiBold)
            WinText(text, a, type = WinType.Caption.let { it.first to 18f }, color = a.w.text2)
        }
    }
}

/** Header-less card that hosts several rows separated by hairlines (legacy SettingsGroup look and expander body). */
@Composable
internal fun WinGroupCard(a: ScreenArgs, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxWidth().winSurface(a, a.w.card), content = content)
}

@Composable
internal fun WinDivider(a: ScreenArgs, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(1.dp).background(a.w.divider))
}

/** Expander: a card header that opens a body of rows underneath (Accent colour, Related support …). */
@Composable
internal fun WinExpander(
    a: ScreenArgs,
    title: String,
    modifier: Modifier = Modifier,
    description: String? = null,
    icon: ImageVector? = null,
    initiallyOpen: Boolean = false,
    headerTrailing: (@Composable RowScope.() -> Unit)? = null,
    body: @Composable ColumnScope.() -> Unit
) {
    var open by remember { mutableStateOf(initiallyOpen) }
    Column(modifier.fillMaxWidth().winSurface(a, a.w.card)) {
        val src = remember { MutableInteractionSource() }
        val hovered by src.collectIsHoveredAsState()
        Row(
            Modifier
                .fillMaxWidth()
                .background(if (hovered) a.w.subtleHover else Color.Transparent)
                .hoverable(src)
                .clickable(interactionSource = src, indication = null, role = Role.Button) { open = !open }
                .heightIn(min = 68.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Icon(icon, null, tint = a.w.text1, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(16.dp))
            }
            Column(Modifier.weight(1f)) {
                WinText(title, a)
                if (!description.isNullOrBlank()) WinText(description, a, type = WinType.Caption, color = a.w.text2)
            }
            if (headerTrailing != null) { Spacer(Modifier.width(12.dp)); headerTrailing() }
            Spacer(Modifier.width(16.dp))
            Icon(if (open) WinIcons.ChevronUp else WinIcons.ChevronDown, null, tint = a.w.text2, modifier = Modifier.size(14.dp))
        }
        if (open) {
            WinDivider(a)
            Column(Modifier.fillMaxWidth().background(a.w.subtlePressed), content = body)
        }
    }
}

// ── Toggle ───────────────────────────────────────────────────────────────────

/** Windows 11 toggle switch: 40×20, 12 dp knob, "On"/"Off" label. Pass [onCheckedChange] only when it is not inside a clickable card. */
@Composable
internal fun WinToggle(
    a: ScreenArgs,
    checked: Boolean,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    showLabel: Boolean = true,
    onCheckedChange: ((Boolean) -> Unit)? = null
) {
    val knobX by animateDpAsState(if (checked) 24.dp else 4.dp, tween(110))
    val trackColor by animateColorAsState(if (checked) a.w.accent else Color.Transparent, tween(110))
    val knobColor = if (checked) a.w.onAccent else a.w.controlStrong
    var m = modifier.alpha(if (enabled) 1f else 0.4f)
    if (onCheckedChange != null && enabled) {
        m = m.toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
    }
    Row(m, verticalAlignment = Alignment.CenterVertically) {
        if (showLabel) {
            WinText(if (checked) ui("On") else ui("Off"), a, modifier = Modifier.widthIn(min = 24.dp), textAlign = TextAlign.End)
            Spacer(Modifier.width(12.dp))
        }
        Box(
            Modifier
                .size(width = 40.dp, height = 20.dp)
                .clip(CircleShape)
                .background(trackColor)
                .then(if (checked) Modifier else Modifier.border(1.dp, a.w.controlStrong, CircleShape))
        ) {
            Box(
                Modifier
                    .offset(x = knobX, y = 4.dp)
                    .size(12.dp)
                    .background(knobColor, CircleShape)
            )
        }
    }
}

// ── Buttons ──────────────────────────────────────────────────────────────────

@Composable
internal fun WinButton(
    a: ScreenArgs,
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accent: Boolean = false,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    minWidth: Dp = 0.dp
) {
    val src = remember { MutableInteractionSource() }
    val hovered by src.collectIsHoveredAsState()
    val pressed by src.collectIsPressedAsState()
    val shape = WinShapes.Control
    val w = a.w
    val fill = when {
        accent && !enabled -> if (w.dark) Color(0x28FFFFFF) else Color(0x37000000)
        accent && pressed -> w.accentPressed
        accent && hovered -> w.accentHover
        accent -> w.accent
        pressed -> w.controlFillPressed
        hovered -> w.controlFillHover
        else -> w.controlFill
    }
    val content = when {
        !enabled -> w.textDisabled
        accent -> w.onAccent
        pressed -> w.text2
        else -> w.text1
    }
    val h = if (a.compact) 36.dp else 32.dp
    Row(
        modifier
            .defaultMinSize(minWidth = minWidth, minHeight = h)
            .clip(shape)
            .background(fill)
            .then(if (accent) Modifier else Modifier.border(1.dp, w.controlStroke, shape))
            .then(
                if (accent) Modifier else Modifier.drawBehind {
                    val y = size.height - 0.5.dp.toPx()
                    drawLine(w.controlStrokeBottom, Offset(4.dp.toPx(), y), Offset(size.width - 4.dp.toPx(), y), 1.dp.toPx())
                }
            )
            .hoverable(src)
            .clickable(interactionSource = src, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (icon != null) {
            Icon(icon, null, tint = content, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(8.dp))
        }
        WinText(text, a, color = content, maxLines = 1)
    }
}

/** Borderless icon button (⋯, copy, close). */
@Composable
internal fun WinIconButton(
    a: ScreenArgs,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 32.dp,
    iconSize: Dp = 16.dp,
    tint: Color = a.w.text1,
    enabled: Boolean = true
) {
    val src = remember { MutableInteractionSource() }
    val hovered by src.collectIsHoveredAsState()
    val pressed by src.collectIsPressedAsState()
    Box(
        modifier
            .size(size)
            .clip(WinShapes.Control)
            .background(if (pressed) a.w.subtlePressed else if (hovered) a.w.subtleHover else Color.Transparent)
            .hoverable(src)
            .clickable(interactionSource = src, indication = null, enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, null, tint = if (enabled) tint else a.w.textDisabled, modifier = Modifier.size(iconSize))
    }
}

/** Accent-coloured text link ("Rename", "Get help"). */
@Composable
internal fun WinLink(a: ScreenArgs, text: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null) {
    Row(
        modifier.clip(WinShapes.Control).clickable(role = Role.Button, onClick = onClick).padding(vertical = 4.dp, horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) { Icon(icon, null, tint = a.w.accent, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(8.dp)) }
        WinText(text, a, type = WinType.Body, color = a.w.accent)
    }
}

// ── Flyout, menu and combo box ───────────────────────────────────────────────

private class FlyoutPosition(private val padPx: Int, private val gapPx: Int, private val alignEnd: Boolean) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect, windowSize: IntSize, layoutDirection: LayoutDirection, popupContentSize: IntSize
    ): IntOffset {
        var x = if (alignEnd) anchorBounds.right - popupContentSize.width + padPx else anchorBounds.left - padPx
        x = x.coerceIn(0, (windowSize.width - popupContentSize.width).coerceAtLeast(0))
        var y = anchorBounds.bottom - padPx + gapPx
        if (y + popupContentSize.height > windowSize.height) {
            y = (anchorBounds.top + padPx - gapPx - popupContentSize.height).coerceAtLeast(0)
        }
        return IntOffset(x, y)
    }
}

/** A Windows 11 flyout (8 dp corners, hairline stroke, soft shadow) anchored under its parent. */
@Composable
internal fun WinFlyout(
    a: ScreenArgs,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    alignEnd: Boolean = true,
    minWidth: Dp = 0.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val density = LocalDensity.current
    val pad = 8.dp
    val provider = remember(alignEnd, density) {
        FlyoutPosition(with(density) { pad.roundToPx() }, with(density) { 2.dp.roundToPx() }, alignEnd)
    }
    Popup(popupPositionProvider = provider, onDismissRequest = onDismiss, properties = PopupProperties(focusable = true)) {
        Box(Modifier.padding(pad)) {
            Column(
                modifier
                    .widthIn(min = minWidth, max = 360.dp)
                    .shadow(8.dp, WinShapes.Flyout)
                    .clip(WinShapes.Flyout)
                    .background(a.w.flyout)
                    .border(1.dp, a.w.flyoutStroke, WinShapes.Flyout)
                    .padding(vertical = 4.dp),
                content = content
            )
        }
    }
}

/** One row in a flyout. [selected] shows the accent pill, [danger] tints the text. */
@Composable
internal fun WinMenuItem(
    a: ScreenArgs,
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    selected: Boolean = false,
    danger: Boolean = false
) {
    val src = remember { MutableInteractionSource() }
    val hovered by src.collectIsHoveredAsState()
    val pressed by src.collectIsPressedAsState()
    val bg = when {
        pressed -> a.w.subtlePressed
        selected -> a.w.navSelected
        hovered -> a.w.subtleHover
        else -> Color.Transparent
    }
    Box(modifier.padding(horizontal = 4.dp, vertical = 1.dp)) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = if (a.compact) 44.dp else 36.dp)
                .clip(WinShapes.Control)
                .background(bg)
                .hoverable(src)
                .clickable(interactionSource = src, indication = null, role = Role.Button, onClick = onClick)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Icon(icon, null, tint = if (danger) a.w.critical else a.w.text1, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(12.dp))
            }
            WinText(text, a, color = if (danger) a.w.critical else a.w.text1, maxLines = 1)
        }
        if (selected) {
            Box(
                Modifier.align(Alignment.CenterStart).padding(start = 0.dp)
                    .size(width = 3.dp, height = 16.dp)
                    .background(a.w.accent, RoundedCornerShape(1.5.dp))
            )
        }
    }
}

/** Windows 11 combo box (32 dp, 4 dp radius, chevron) with its flyout list. */
@Composable
internal fun WinDropdown(
    a: ScreenArgs,
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    minWidth: Dp = 120.dp,
    label: @Composable (String) -> String = { it }
) {
    var open by remember { mutableStateOf(false) }
    var anchorW by remember { mutableStateOf(0) }
    val src = remember { MutableInteractionSource() }
    val hovered by src.collectIsHoveredAsState()
    val pressed by src.collectIsPressedAsState()
    val w = a.w
    val density = LocalDensity.current
    Box(modifier) {
        Box(
            Modifier
                .defaultMinSize(minWidth = minWidth, minHeight = if (a.compact) 36.dp else 32.dp)
                .onSizeChanged { anchorW = it.width }
                .clip(WinShapes.Control)
                .background(if (pressed) w.controlFillPressed else if (hovered) w.controlFillHover else w.controlFill)
                .border(1.dp, w.controlStroke, WinShapes.Control)
                .drawBehind {
                    val y = size.height - 0.5.dp.toPx()
                    drawLine(w.controlStrokeBottom, Offset(4.dp.toPx(), y), Offset(size.width - 4.dp.toPx(), y), 1.dp.toPx())
                }
                .hoverable(src)
                .clickable(interactionSource = src, indication = null, role = Role.DropdownList) { open = true }
        ) {
            WinText(
                label(selected), a, maxLines = 1,
                modifier = Modifier.align(Alignment.CenterStart).padding(start = 12.dp, end = 36.dp, top = 5.dp, bottom = 5.dp)
            )
            Icon(
                WinIcons.ChevronDown, null, tint = w.text2,
                modifier = Modifier.align(Alignment.CenterEnd).padding(end = 12.dp).size(12.dp)
            )
        }
        if (open) {
            WinFlyout(a, onDismiss = { open = false }, alignEnd = false, minWidth = with(density) { anchorW.toDp() }) {
                options.forEach { opt ->
                    WinMenuItem(a, label(opt), onClick = { onSelect(opt); open = false }, selected = opt == selected)
                }
            }
        }
    }
}

/** Card + combo box in one call (the most common Settings row). */
@Composable
internal fun WinDropdownCard(
    a: ScreenArgs,
    title: String,
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    description: String? = null,
    icon: ImageVector? = null,
    label: @Composable (String) -> String = { it },
    minWidth: Dp = 140.dp
) {
    WinCard(a, title, modifier, description, icon, stack = true) {
        WinDropdown(a, options, selected, onSelect, minWidth = minWidth, label = label)
    }
}

// ── Slider ───────────────────────────────────────────────────────────────────

/** Windows 11 slider: 4 dp track, accent fill, 20 dp round thumb with an accent core. */
@Composable
internal fun WinSlider(
    a: ScreenArgs,
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    range: ClosedFloatingPointRange<Float> = 0f..1f
) {
    var widthPx by remember { mutableStateOf(0) }
    val latest by rememberUpdatedState(onValueChange)
    val density = LocalDensity.current
    val thumbPx = with(density) { 20.dp.toPx() }
    val span = (range.endInclusive - range.start).takeIf { it > 0f } ?: 1f
    val frac = ((value - range.start) / span).coerceIn(0f, 1f)
    fun fromX(x: Float): Float {
        val usable = (widthPx - thumbPx).coerceAtLeast(1f)
        val f = ((x - thumbPx / 2f) / usable).coerceIn(0f, 1f)
        return range.start + f * span
    }
    Box(
        modifier
            .fillMaxWidth()
            .height(32.dp)
            .onSizeChanged { widthPx = it.width }
            .semantics {
                progressBarRangeInfo = ProgressBarRangeInfo(value.coerceIn(range), range)
                setProgress { v -> latest(v.coerceIn(range)); true }
            }
            .pointerInput(range) { detectTapGestures { off -> latest(fromX(off.x)) } }
            .pointerInput(range) { detectHorizontalDragGestures { change, _ -> change.consume(); latest(fromX(change.position.x)) } },
        contentAlignment = Alignment.CenterStart
    ) {
        val thumbDp = 20.dp
        Box(
            Modifier.fillMaxWidth().padding(horizontal = thumbDp / 2).height(4.dp)
                .background(a.w.controlStrong.copy(alpha = if (a.w.dark) 0.5f else 0.45f), RoundedCornerShape(2.dp))
        )
        Box(
            Modifier.padding(start = thumbDp / 2).height(4.dp)
                .width(with(density) { ((widthPx - thumbPx) * frac).coerceAtLeast(0f).toDp() })
                .background(a.w.accent, RoundedCornerShape(2.dp))
        )
        Box(
            Modifier
                .offset { IntOffset(((widthPx - thumbPx) * frac).roundToInt(), 0) }
                .size(thumbDp)
                .shadow(2.dp, CircleShape)
                .background(if (a.w.dark) Color(0xFF454545) else Color(0xFFFFFFFF), CircleShape),
            contentAlignment = Alignment.Center
        ) { Box(Modifier.size(12.dp).background(a.w.accent, CircleShape)) }
    }
}

// ── Radio ────────────────────────────────────────────────────────────────────

@Composable
internal fun WinRadio(a: ScreenArgs, selected: Boolean, modifier: Modifier = Modifier) {
    Box(
        modifier.size(20.dp).clip(CircleShape)
            .background(if (selected) a.w.accent else a.w.controlFill)
            .then(if (selected) Modifier else Modifier.border(1.dp, a.w.controlStrong, CircleShape)),
        contentAlignment = Alignment.Center
    ) {
        if (selected) Box(Modifier.size(8.dp).background(a.w.onAccent, CircleShape))
    }
}

/** Card row with a radio on the left (language list, taskbar size). */
@Composable
internal fun WinRadioCard(
    a: ScreenArgs,
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    description: String? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null
) {
    WinCard(a, title, modifier, description, leading = { WinRadio(a, selected) }, onClick = onClick, trailing = trailing)
}

// ── Accent swatch ────────────────────────────────────────────────────────────

@Composable
internal fun WinSwatch(a: ScreenArgs, color: Color, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val onColor = if (color.red * 0.299f + color.green * 0.587f + color.blue * 0.114f > 0.6f) Color.Black else Color.White
    Box(
        modifier
            .size(40.dp)
            .clip(WinShapes.Control)
            .background(color)
            .then(if (selected) Modifier.border(2.dp, a.w.text1, WinShapes.Control) else Modifier)
            .clickable(role = Role.RadioButton, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (selected) Icon(WinIcons.Check, null, tint = onColor, modifier = Modifier.size(18.dp))
    }
}

// ── Search box ───────────────────────────────────────────────────────────────

/** Windows 11 text box: 32 dp, 4 dp radius, 1 dp strong underline that becomes a 2 dp accent line on focus. */
@Composable
internal fun WinTextBox(
    a: ScreenArgs,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    trailingIcon: ImageVector? = null,
    singleLine: Boolean = true,
    onTrailingClick: (() -> Unit)? = null,
    /** > 0 makes it a multi-line box: at least this tall, text starts at the top. */
    minHeight: Dp = 0.dp
) {
    var focused by remember { mutableStateOf(false) }
    val w = a.w
    val fill = if (focused) (if (w.dark) Color(0xB31E1E1E) else Color(0xFFFFFFFF)) else w.controlFill
    val line = if (focused) w.accent else w.controlStrong
    val lineH = if (focused) 2.dp else 1.dp
    Row(
        modifier
            .heightIn(min = maxOf(minHeight, if (a.compact) 36.dp else 32.dp))
            .clip(WinShapes.Control)
            .cardHaze(a.isDark, WinShapes.Control)
            .background(fill)
            .border(1.dp, w.controlStroke, WinShapes.Control)
            .drawBehind {
                val h = lineH.toPx()
                drawRect(line, Offset(0f, size.height - h), androidx.compose.ui.geometry.Size(size.width, h))
            }
            .padding(start = 10.dp, end = 4.dp),
        verticalAlignment = if (minHeight > 0.dp) Alignment.Top else Alignment.CenterVertically
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = singleLine,
            textStyle = TextStyle(
                fontFamily = LocalBluebirdFontFamily.current, color = w.text1,
                fontSize = (14 * a.scale).sp, lineHeight = (20 * a.scale).sp
            ),
            cursorBrush = SolidColor(w.accent),
            modifier = Modifier.weight(1f).padding(vertical = 5.dp).onFocusChanged { focused = it.isFocused },
            decorationBox = { inner ->
                Box(contentAlignment = if (minHeight > 0.dp) Alignment.TopStart else Alignment.CenterStart) {
                    if (value.isEmpty() && placeholder.isNotEmpty()) WinText(placeholder, a, color = w.text3, maxLines = 1)
                    inner()
                }
            }
        )
        if (trailingIcon != null) {
            WinIconButton(a, trailingIcon, onTrailingClick ?: {}, size = 28.dp, iconSize = 14.dp, tint = w.text2, enabled = onTrailingClick != null)
        }
    }
}

/** "Find a setting" / "Search apps" box. */
@Composable
internal fun WinSearchBox(a: ScreenArgs, value: String, onValueChange: (String) -> Unit, modifier: Modifier = Modifier, placeholder: String? = null) {
    WinTextBox(
        a, value, onValueChange, modifier,
        placeholder = placeholder ?: stringResource(R.string.settings_find),
        trailingIcon = if (value.isEmpty()) WinIcons.Search else WinIcons.Close,
        onTrailingClick = if (value.isEmpty()) null else ({ onValueChange("") })
    )
}

// ── Dialog ───────────────────────────────────────────────────────────────────

/** Windows 11 ContentDialog: title + body, then two equal-width buttons on the darker command bar. */
@Composable
internal fun WinDialog(
    a: ScreenArgs,
    title: String,
    body: String,
    primaryText: String,
    onPrimary: () -> Unit,
    onDismiss: () -> Unit,
    secondaryText: String = ui("Cancel"),
    primaryIsAccent: Boolean = true
) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            Modifier
                .padding(24.dp)
                .widthIn(max = 440.dp)
                .fillMaxWidth()
                .shadow(16.dp, WinShapes.Dialog)
                .clip(WinShapes.Dialog)
                .border(1.dp, a.w.flyoutStroke, WinShapes.Dialog)
        ) {
            Column(
                Modifier.fillMaxWidth().background(a.w.dialogTop).padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                WinText(title, a, type = WinType.Subtitle, weight = FontWeight.SemiBold)
                WinText(body, a, color = a.w.text1)
            }
            Row(
                Modifier.fillMaxWidth().background(a.w.dialogBottom).padding(horizontal = 24.dp, vertical = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WinButton(a, primaryText, onPrimary, Modifier.weight(1f), accent = primaryIsAccent)
                WinButton(a, secondaryText, onDismiss, Modifier.weight(1f))
            }
        }
    }
}

// ── Small shared pieces ──────────────────────────────────────────────────────

/** Pill label ("Chrome web app", "Pending"). */
@Composable
internal fun WinChip(a: ScreenArgs, text: String, modifier: Modifier = Modifier, tint: Color = a.w.text2) {
    WinText(
        text, a, type = WinType.Caption, color = tint, maxLines = 1,
        modifier = modifier
            .border(1.dp, a.w.controlStroke, RoundedCornerShape(10.dp))
            .background(a.w.subtleHover, RoundedCornerShape(10.dp))
            .padding(horizontal = 8.dp, vertical = 1.dp)
    )
}

/** Plain caption line under a group ("Changes apply the next time an app opens."). */
@Composable
internal fun WinHint(a: ScreenArgs, text: String, modifier: Modifier = Modifier) {
    WinText(text, a, modifier.padding(horizontal = 2.dp), type = WinType.Caption, color = a.w.text2)
}
