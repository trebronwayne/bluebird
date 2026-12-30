@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package io.github.norbertweb.bluebird.notebook

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import io.github.norbertweb.bluebird.i18n.Icon
import io.github.norbertweb.bluebird.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.norbertweb.bluebird.ui.components.BluebirdDropdownMenu
import io.github.norbertweb.bluebird.ui.theme.LocalBluebirdFontFamily
import kotlinx.coroutines.delay

// ============================================================================================
// NbComponents.kt — Windows 11 (Settings-style) building blocks used across the Notebook.
// ============================================================================================

@Composable
internal fun NbText(
    text: String,
    modifier: Modifier = Modifier,
    size: Pair<Float, Float> = NbType.Body,
    color: Color = LocalNb.current.text1,
    weight: FontWeight = FontWeight.Normal,
    maxLines: Int = Int.MAX_VALUE,
    textAlign: TextAlign? = null,
) {
    Text(
        text = text, modifier = modifier, style = nbStyle(size, color, weight),
        maxLines = maxLines, overflow = TextOverflow.Ellipsis, textAlign = textAlign,
    )
}

@Composable
internal fun Modifier.nbSurface(shape: Shape = NbShapes.Card, fill: Color? = null, stroke: Color? = null): Modifier {
    val c = LocalNb.current
    return this
        .background(fill ?: c.card, shape)
        .border(1.dp, stroke ?: c.cardStroke, shape)
}

internal fun Modifier.nbClickable(onClick: () -> Unit, onLongClick: (() -> Unit)? = null): Modifier =
    this.combinedClickable(onClick = onClick, onLongClick = onLongClick)

@Composable
internal fun NbCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    fill: Color? = null,
    selected: Boolean = false,
    padding: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = LocalNb.current
    val shape = NbShapes.Card
    Column(
        modifier
            .nbSurface(shape, fill, if (selected) c.accent else null)
            .clip(shape)
            .then(if (onClick != null) Modifier.nbClickable(onClick, onLongClick) else Modifier)
            .padding(padding),
        content = content,
    )
}

@Composable
internal fun NbDivider(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(1.dp).background(LocalNb.current.divider))
}

@Composable
internal fun NbSectionTitle(text: String, modifier: Modifier = Modifier) {
    NbText(text, modifier.padding(top = 4.dp, bottom = 8.dp), size = NbType.Body, weight = FontWeight.SemiBold)
}

@Composable
internal fun NbIconButton(
    icon: ImageVector,
    desc: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
    tint: Color? = null,
    active: Boolean = false,
    enabled: Boolean = true,
) {
    val c = LocalNb.current
    val color = when {
        !enabled -> c.textDisabled
        active -> c.accent
        else -> tint ?: c.text1
    }
    Box(
        modifier
            .size(size)
            .clip(NbShapes.Control)
            .background(if (active) c.accent.copy(alpha = 0.14f) else Color.Transparent)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, desc, Modifier.size(18.dp), tint = color)
    }
}

@Composable
internal fun NbButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accent: Boolean = false,
    destructive: Boolean = false,
    icon: ImageVector? = null,
    enabled: Boolean = true,
) {
    val c = LocalNb.current
    val fill = when {
        !enabled -> c.controlFill
        accent -> c.accent
        destructive -> c.critical
        else -> c.controlFill
    }
    val textColor = when {
        !enabled -> c.textDisabled
        accent || destructive -> if (destructive && c.dark) Color.Black else c.onAccent
        else -> c.text1
    }
    Row(
        modifier
            .heightIn(min = 36.dp)
            .clip(NbShapes.Control)
            .background(fill)
            .border(1.dp, if (accent || destructive) Color.Transparent else c.controlStroke, NbShapes.Control)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (icon != null) {
            Icon(icon, null, Modifier.size(16.dp), tint = textColor)
            Spacer(Modifier.width(8.dp))
        }
        NbText(text, color = textColor, maxLines = 1)
    }
}

@Composable
internal fun NbChip(text: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = LocalNb.current
    Box(
        modifier
            .clip(NbShapes.Control)
            .background(if (selected) c.accent else c.controlFill)
            .border(1.dp, if (selected) Color.Transparent else c.controlStroke, NbShapes.Control)
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        NbText(text, size = NbType.Caption, color = if (selected) c.onAccent else c.text1, maxLines = 1)
    }
}

@Composable
internal fun NbSearchBox(
    value: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "Search",
) {
    val c = LocalNb.current
    Row(
        modifier
            .height(36.dp)
            .clip(NbShapes.Control)
            .background(c.controlFill)
            .border(1.dp, c.controlStroke, NbShapes.Control)
            .padding(start = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(NbIcons.Search, null, Modifier.size(16.dp), tint = c.text3)
        Box(Modifier.weight(1f).padding(horizontal = 8.dp), contentAlignment = Alignment.CenterStart) {
            if (value.isEmpty()) NbText(placeholder, color = c.text3, maxLines = 1)
            BasicTextField(
                value = value, onValueChange = onChange, singleLine = true,
                textStyle = nbStyle(NbType.Body, c.text1), cursorBrush = SolidColor(c.accent),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (value.isNotEmpty()) {
            NbIconButton(NbIcons.Close, "Clear", { onChange("") }, size = 34.dp, tint = c.text2)
        }
    }
}

@Composable
internal fun NbTextField(
    value: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    singleLine: Boolean = true,
    minLines: Int = 1,
) {
    val c = LocalNb.current
    Box(
        modifier
            .clip(NbShapes.Control)
            .background(c.controlFill)
            .border(1.dp, c.controlStroke, NbShapes.Control)
            .padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        if (value.isEmpty() && placeholder.isNotEmpty()) NbText(placeholder, color = c.text3)
        BasicTextField(
            value = value, onValueChange = onChange, singleLine = singleLine, minLines = minLines,
            textStyle = nbStyle(NbType.Body, c.text1), cursorBrush = SolidColor(c.accent),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/**
 * In-window dialog (stays inside the app window instead of becoming a separate system dialog, which
 * would escape the floating window it belongs to). Call it inside a Box that fills the window.
 */
@Composable
internal fun NbDialog(
    title: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    confirmText: String? = null,
    onConfirm: (() -> Unit)? = null,
    confirmEnabled: Boolean = true,
    destructive: Boolean = false,
    cancelText: String = "Cancel",
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = LocalNb.current
    val none = remember { MutableInteractionSource() }
    Box(
        Modifier.fillMaxSize().background(c.scrim).clickable(interactionSource = none, indication = null, onClick = onDismiss),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier
                .padding(16.dp)
                .widthIn(max = 440.dp)
                .fillMaxWidth()
                .heightIn(max = 560.dp)
                .clip(NbShapes.Dialog)
                .background(c.flyout)
                .border(1.dp, c.flyoutStroke, NbShapes.Dialog)
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = {})
                .padding(24.dp),
        ) {
            NbText(title, size = NbType.Subtitle, weight = FontWeight.SemiBold, maxLines = 2)
            Spacer(Modifier.height(14.dp))
            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()), content = content)
            Spacer(Modifier.height(20.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
                NbButton(cancelText, onDismiss)
                if (confirmText != null && onConfirm != null) {
                    NbButton(confirmText, onConfirm, accent = !destructive, destructive = destructive, enabled = confirmEnabled)
                }
            }
        }
    }
}


/**
 * Drop-down menu. Use this instead of BluebirdDropdownMenu directly.
 *
 * The launcher draws menu content in its own overlay layer (MenuHost), which is a different
 * composition from the Notebook window, so CompositionLocals such as LocalNb are NOT inherited
 * there. Without re-providing them, menu text fell back to the light palette and looked faded on
 * the dark menu surface. We capture the values here and provide them again inside the menu.
 */
@Composable
internal fun NbMenu(expanded: Boolean, onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    if (!expanded) return
    val colors = LocalNb.current
    val compact = LocalNbCompact.current
    val toasts = LocalNbToasts.current
    val font = LocalBluebirdFontFamily.current
    BluebirdDropdownMenu(expanded, onDismiss) {
        CompositionLocalProvider(
            LocalNb provides colors,
            LocalNbCompact provides compact,
            LocalNbToasts provides toasts,
            LocalBluebirdFontFamily provides font,
        ) {
            content()
        }
    }
}

/** Windows 11 style toggle switch. */
@Composable
internal fun NbSwitch(checked: Boolean, onChange: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    val c = LocalNb.current
    Box(
        modifier
            .width(40.dp).height(20.dp)
            .clip(CircleShape)
            .background(if (checked) c.accent else Color.Transparent)
            .border(1.dp, if (checked) c.accent else c.controlStrong, CircleShape)
            .clickable(role = Role.Switch) { onChange(!checked) },
        contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart,
    ) {
        Box(
            Modifier.padding(horizontal = 4.dp).size(if (checked) 12.dp else 12.dp).clip(CircleShape)
                .background(if (checked) c.onAccent else c.controlStrong),
        )
    }
}

/** Badge for a library file: PDF / DOC / TXT, or the extension for other document types. */
@Composable
internal fun NbFileBadge(file: NbFileItem, size: Dp = 40.dp, modifier: Modifier = Modifier) {
    Box(
        modifier.size(size).clip(RoundedCornerShape(8.dp)).background(nbBadgeColor(file)),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            nbBadgeLabel(file),
            style = nbStyle(NbType.Caption, Color.White, FontWeight.Bold).copy(fontSize = (size.value * 0.28f).sp),
            maxLines = 1,
        )
    }
}

/** Row for use inside NbMenu. */
@Composable
internal fun NbMenuItem(
    text: String,
    onClick: () -> Unit,
    icon: ImageVector? = null,
    destructive: Boolean = false,
    checked: Boolean = false,
) {
    val c = LocalNb.current
    val tint = if (destructive) c.critical else c.text1
    Row(
        Modifier
            .widthIn(min = 190.dp)
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, null, Modifier.size(16.dp), tint = tint)
            Spacer(Modifier.width(12.dp))
        }
        NbText(text, Modifier.weight(1f), color = tint, maxLines = 1)
        if (checked) Icon(NbIcons.Check, null, Modifier.size(16.dp), tint = c.accent)
    }
}

@Composable
internal fun NbEmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null,
) {
    val c = LocalNb.current
    Column(
        modifier.fillMaxWidth().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(Modifier.size(64.dp).clip(CircleShape).background(c.accent.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
            Icon(icon, null, Modifier.size(28.dp), tint = c.accent)
        }
        Spacer(Modifier.height(16.dp))
        NbText(title, size = NbType.BodyLarge, weight = FontWeight.SemiBold, textAlign = TextAlign.Center)
        Spacer(Modifier.height(4.dp))
        NbText(subtitle, color = c.text2, textAlign = TextAlign.Center)
        if (action != null) {
            Spacer(Modifier.height(16.dp))
            action()
        }
    }
}

/** Coloured square showing PDF / DOC / TXT. */
@Composable
internal fun NbTypeBadge(kind: NbFileKind, size: Dp = 40.dp, modifier: Modifier = Modifier) {
    Box(
        modifier.size(size).clip(RoundedCornerShape(8.dp)).background(nbKindColor(kind)),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            nbKindLabel(kind),
            style = nbStyle(NbType.Caption, Color.White, FontWeight.Bold).copy(fontSize = (size.value * 0.3f).sp),
            maxLines = 1,
        )
    }
}

@Composable
internal fun NbColorDots(selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val c = LocalNb.current
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        NbNoteColors.forEachIndexed { i, nc ->
            Box(
                Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(nc.dot)
                    .border(if (i == selected) 2.dp else 1.dp, if (i == selected) c.text1 else c.cardStroke, CircleShape)
                    .clickable { onSelect(i) },
            )
        }
    }
}

// ── toasts ───────────────────────────────────────────────────────────────────

internal class NbToasts {
    var message by mutableStateOf<String?>(null)
        private set
    var actionLabel by mutableStateOf<String?>(null)
        private set
    var token by mutableIntStateOf(0)
        private set
    var onAction: (() -> Unit)? = null
        private set

    fun show(message: String, actionLabel: String? = null, onAction: (() -> Unit)? = null) {
        this.message = message
        this.actionLabel = actionLabel
        this.onAction = onAction
        token++
    }

    fun dismiss() {
        message = null
        actionLabel = null
        onAction = null
    }
}

internal val LocalNbToasts = staticCompositionLocalOf { NbToasts() }

@Composable
internal fun NbToastHost(modifier: Modifier = Modifier) {
    val c = LocalNb.current
    val toasts = LocalNbToasts.current
    val message = toasts.message
    LaunchedEffect(toasts.token) {
        if (toasts.message != null) {
            delay(4500)
            toasts.dismiss()
        }
    }
    if (message != null) {
        Box(modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.BottomCenter) {
            Row(
                Modifier
                    .widthIn(max = 480.dp)
                    .clip(NbShapes.Flyout)
                    .background(c.flyout)
                    .border(1.dp, c.flyoutStroke, NbShapes.Flyout)
                    .padding(start = 16.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                NbText(message, Modifier.weight(1f, fill = false), maxLines = 3)
                val label = toasts.actionLabel
                val action = toasts.onAction
                if (label != null && action != null) {
                    Spacer(Modifier.width(12.dp))
                    Box(
                        Modifier.clip(NbShapes.Control).clickable { action(); toasts.dismiss() }.padding(horizontal = 10.dp, vertical = 8.dp),
                    ) { NbText(label, color = c.accent, weight = FontWeight.SemiBold) }
                }
            }
        }
    }
}
