package io.github.norbertweb.bluebird.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import io.github.norbertweb.bluebird.i18n.Icon
import io.github.norbertweb.bluebird.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fluent.ui.system.icons.FluentIcons
import io.github.norbertweb.bluebird.ui.theme.LocalBluebirdFontFamily
import fluent.ui.system.icons.filled.Checkmark
import fluent.ui.system.icons.filled.Home
import fluent.ui.system.icons.regular.Alert
import fluent.ui.system.icons.regular.AppsList
import fluent.ui.system.icons.regular.ArrowDownload
import fluent.ui.system.icons.regular.ArrowSync
import fluent.ui.system.icons.regular.ChevronRight
import fluent.ui.system.icons.regular.Edit
import fluent.ui.system.icons.regular.FolderOpen
import fluent.ui.system.icons.regular.HardDrive
import fluent.ui.system.icons.regular.Image
import fluent.ui.system.icons.regular.ImageMultiple
import fluent.ui.system.icons.regular.LockClosedKey
import fluent.ui.system.icons.regular.Person
import fluent.ui.system.icons.regular.ShieldCheckmark
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin

// ═════════════════════════════════════════════════════════════════════════════
//  OOBE kit — the Windows 11 "out of box experience" look, shared by the setup
//  wizard and the two bottom-sheet pop-ups (default launcher, feedback).
// ═════════════════════════════════════════════════════════════════════════════

internal object OobeIcons {
    val Home          = FluentIcons.Filled.Home
    val Check         = FluentIcons.Filled.Checkmark
    val Lock          = FluentIcons.Regular.LockClosedKey
    val Person        = FluentIcons.Regular.Person
    val Image         = FluentIcons.Regular.Image
    val FolderOpen    = FluentIcons.Regular.FolderOpen
    val Storage       = FluentIcons.Regular.HardDrive
    val Notifications = FluentIcons.Regular.Alert
    val ChevronRight  = FluentIcons.Regular.ChevronRight
    val Dashboard     = FluentIcons.Regular.AppsList
    val PhotoLibrary  = FluentIcons.Regular.ImageMultiple
    val Sync          = FluentIcons.Regular.ArrowSync
    val Download      = FluentIcons.Regular.ArrowDownload
    val Shield        = FluentIcons.Regular.ShieldCheckmark
    val Edit          = FluentIcons.Regular.Edit
}

// ─────────────────────────────────────────────────────────
// Palette (sampled from the Windows 11 OOBE screenshots)
// ─────────────────────────────────────────────────────────

@Immutable
internal class OobeColors(
    val dark: Boolean,
    val bgBase: Color,
    val bgBase2: Color,
    val bloomTop: Color,
    val bloomA: Color,
    val bloomB: Color,
    val text: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val accent: Color,
    val accentPressed: Color,
    val onAccent: Color,
    val link: Color,
    val surface: Color,
    val surfaceBorder: Color,
    val surfacePressed: Color,
    val field: Color,
    val fieldBorder: Color,
    val fieldBottom: Color,
    val disabledBg: Color,
    val disabledText: Color,
    val buttonStd: Color,
    val buttonStdBorder: Color,
    val dialog: Color,
    val satellite: Color,
    val success: Color,
    val danger: Color
)

internal val OobeLight = OobeColors(
    dark = false,
    bgBase = Color(0xFFF4F8FC),
    bgBase2 = Color(0xFFE8EEF7),
    bloomTop = Color(0x99CBE0F6),
    bloomA = Color(0x99A9C8F2),
    bloomB = Color(0x88B7B5E6),
    text = Color(0xFF1A1A1A),
    textSecondary = Color(0xFF5C5C5C),
    textTertiary = Color(0xFF8A8A8A),
    accent = Color(0xFF0067C0),
    accentPressed = Color(0xFF003E92),
    onAccent = Color.White,
    link = Color(0xFF005FB8),
    surface = Color(0xB3FFFFFF),
    surfaceBorder = Color(0x14000000),
    surfacePressed = Color(0x0F000000),
    field = Color.White,
    fieldBorder = Color(0x1A000000),
    fieldBottom = Color(0xFF8A8A8A),
    disabledBg = Color(0xFFC5C7CC),
    disabledText = Color(0xFF8E9096),
    buttonStd = Color.White,
    buttonStdBorder = Color(0x1A000000),
    dialog = Color(0xFFF3F3F3),
    satellite = Color.White,
    success = Color(0xFF0F7B0F),
    danger = Color(0xFFC42B1C)
)

internal val OobeDark = OobeColors(
    dark = true,
    bgBase = Color(0xFF121418),
    bgBase2 = Color(0xFF0B0D12),
    bloomTop = Color(0x66163A63),
    bloomA = Color(0x99103F91),
    bloomB = Color(0x80372A8C),
    text = Color.White,
    textSecondary = Color(0xFFC5C5C5),
    textTertiary = Color(0xFF8E8E8E),
    accent = Color(0xFF60CDFF),
    accentPressed = Color(0xFF4CB4E6),
    onAccent = Color.Black,
    link = Color(0xFF99EBFF),
    surface = Color(0x14FFFFFF),
    surfaceBorder = Color(0x1AFFFFFF),
    surfacePressed = Color(0x0DFFFFFF),
    field = Color(0xFF2D2D2D),
    fieldBorder = Color(0x14FFFFFF),
    fieldBottom = Color(0xFF9A9A9A),
    disabledBg = Color(0x28FFFFFF),
    disabledText = Color(0x5CFFFFFF),
    buttonStd = Color(0x14FFFFFF),
    buttonStdBorder = Color(0x12FFFFFF),
    dialog = Color(0xFF2C2C2C),
    satellite = Color(0xFF2B2D33),
    success = Color(0xFF6CCB5F),
    danger = Color(0xFFFF99A4)
)

internal val LocalOobe = staticCompositionLocalOf { OobeLight }

@Composable
internal fun OobeTheme(dark: Boolean, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalOobe provides (if (dark) OobeDark else OobeLight), content = content)
}

internal val OobeGradBlue = Color(0xFF1B8DEB)
internal val OobeGradViolet = Color(0xFF5B3CD8)

internal fun Modifier.oobeBackground(w: OobeColors): Modifier = this.drawBehind {
    drawRect(
        Brush.linearGradient(
            listOf(w.bgBase, w.bgBase2),
            start = Offset.Zero,
            end = Offset(size.width, size.height)
        )
    )
    val m = size.maxDimension
    drawRect(
        Brush.radialGradient(
            listOf(w.bloomTop, Color.Transparent),
            center = Offset(size.width * 0.55f, -size.height * 0.05f),
            radius = m * 0.55f
        )
    )
    drawRect(
        Brush.radialGradient(
            listOf(w.bloomA, Color.Transparent),
            center = Offset(size.width * 0.10f, size.height * 1.05f),
            radius = m * 0.60f
        )
    )
    drawRect(
        Brush.radialGradient(
            listOf(w.bloomB, Color.Transparent),
            center = Offset(size.width * 0.98f, size.height * 0.92f),
            radius = m * 0.50f
        )
    )
}

// ─────────────────────────────────────────────────────────
// Spinners
// ─────────────────────────────────────────────────────────

/** The chasing-dots spinner of the Windows "Getting ready" screens. */
@Composable
internal fun OobeDotSpinner(color: Color, dim: Dp) {
    val transition = rememberInfiniteTransition(label = "dots")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing)),
        label = "phase"
    )
    Canvas(Modifier.size(dim)) {
        val dotR = 2.3.dp.toPx()
        val r = this.size.minDimension / 2f - dotR
        val c = Offset(this.size.width / 2f, this.size.height / 2f)
        for (i in 0 until 5) {
            var f = phase - i * 0.055f
            if (f < 0f) f += 1f
            val angle = Math.toRadians((FastOutSlowInEasing.transform(f) * 360f - 90f).toDouble())
            drawCircle(
                color = color,
                radius = dotR,
                center = Offset(c.x + r * cos(angle).toFloat(), c.y + r * sin(angle).toFloat())
            )
        }
    }
}

/** The ring spinner of the Windows "Checking for updates" page. */
@Composable
internal fun OobeRingSpinner(dim: Dp, color: Color, track: Color) {
    val transition = rememberInfiniteTransition(label = "ring")
    val rot by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing)),
        label = "rot"
    )
    val sweep by transition.animateFloat(
        initialValue = 40f,
        targetValue = 250f,
        animationSpec = infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "sweep"
    )
    Canvas(Modifier.size(dim)) {
        val sw = dim.toPx() * 0.075f
        val inset = sw / 2f
        val arcSize = Size(size.width - sw, size.height - sw)
        drawArc(track, 0f, 360f, false, Offset(inset, inset), arcSize, style = Stroke(sw))
        drawArc(color, rot, sweep, false, Offset(inset, inset), arcSize, style = Stroke(sw, cap = StrokeCap.Round))
    }
}

// ─────────────────────────────────────────────────────────
// Controls
// ─────────────────────────────────────────────────────────

@Composable
internal fun OobeBackArrow(label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val w = LocalOobe.current
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Box(
        modifier
            .size(44.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(if (pressed) w.surfacePressed else Color.Transparent)
            .semantics { contentDescription = label }
            .clickable(interactionSource = src, indication = null, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.size(16.dp).graphicsLayer { scaleX = if (rtl) -1f else 1f }) {
            val sw = 1.5.dp.toPx()
            val midY = size.height / 2f
            drawLine(w.text, Offset(size.width, midY), Offset(0f, midY), sw, StrokeCap.Round)
            drawLine(w.text, Offset(0f, midY), Offset(size.width * 0.5f, 0f), sw, StrokeCap.Round)
            drawLine(w.text, Offset(0f, midY), Offset(size.width * 0.5f, size.height), sw, StrokeCap.Round)
        }
    }
}

@Composable
internal fun OobePrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val w = LocalOobe.current
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val bg = when {
        !enabled -> w.disabledBg
        pressed -> w.accentPressed
        else -> w.accent
    }
    Box(
        modifier
            .widthIn(min = 108.dp)
            .heightIn(min = 44.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(bg)
            .clickable(
                interactionSource = src,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = 20.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text,
            color = if (enabled) w.onAccent else w.disabledText,
            fontSize = 14.sp,
            fontWeight = FontWeight.Normal
        )
    }
}

@Composable
internal fun OobeLinkButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val w = LocalOobe.current
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    Box(
        modifier
            .heightIn(min = 44.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(if (pressed) w.surfacePressed else Color.Transparent)
            .clickable(interactionSource = src, indication = null, role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = w.link, fontSize = 14.sp)
    }
}

@Composable
internal fun OobeStandardButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val w = LocalOobe.current
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val shape = RoundedCornerShape(4.dp)
    Box(
        modifier
            .heightIn(min = 36.dp)
            .clip(shape)
            .background(if (pressed) w.surfacePressed else w.buttonStd)
            .border(1.dp, w.buttonStdBorder, shape)
            .clickable(interactionSource = src, indication = null, role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = w.text, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
internal fun OobeTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    minHeight: Dp = 44.dp,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default
) {
    val w = LocalOobe.current
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(4.dp)
    // ONE explicit style for the typed text, the hint and (through them) the caret: same font as the rest of
    // Bluebird, a fixed 20 sp line with the glyphs centred in it. Mixing a themed Text with a bare
    // BasicTextField is what left the caret floating above the line.
    val fieldStyle = TextStyle(
        fontFamily = LocalBluebirdFontFamily.current,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        lineHeightStyle = LineHeightStyle(
            alignment = LineHeightStyle.Alignment.Center,
            trim = LineHeightStyle.Trim.None
        )
    )
    Box(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(w.field)
            .border(1.dp, w.fieldBorder, shape)
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = singleLine,
            textStyle = fieldStyle.copy(color = w.text),
            cursorBrush = SolidColor(w.accent),
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            modifier = Modifier.fillMaxWidth().onFocusChanged { focused = it.isFocused },
            decorationBox = { inner ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = minHeight)
                        .padding(start = 12.dp, end = 4.dp),
                    verticalAlignment = if (singleLine) Alignment.CenterVertically else Alignment.Top
                ) {
                    Box(
                        Modifier
                            .weight(1f)
                            .padding(vertical = if (singleLine) 0.dp else 12.dp),
                        contentAlignment = Alignment.TopStart
                    ) {
                        if (value.isEmpty()) {
                            Text(
                                placeholder,
                                style = fieldStyle.copy(color = w.textTertiary),
                                maxLines = if (singleLine) 1 else 3
                            )
                        }
                        inner()
                    }
                    if (value.isNotEmpty() && singleLine) {
                        Box(
                            Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .clickable(role = Role.Button) { onValueChange("") },
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(Modifier.size(11.dp)) {
                                val sw = 1.4.dp.toPx()
                                drawLine(w.textSecondary, Offset(0f, 0f), Offset(size.width, size.height), sw, StrokeCap.Round)
                                drawLine(w.textSecondary, Offset(size.width, 0f), Offset(0f, size.height), sw, StrokeCap.Round)
                            }
                        }
                    }
                }
            }
        )
        // Windows text-box underline: thin when idle, accent + thicker when focused.
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(if (focused) 2.dp else 1.dp)
                .background(if (focused) w.accent else w.fieldBottom)
        )
    }
}

@Composable
internal fun OobeListItem(
    title: String,
    subtitle: String?,
    selected: Boolean,
    onClick: () -> Unit
) {
    val w = LocalOobe.current
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val bg = when {
        selected && pressed -> w.accentPressed
        selected -> w.accent
        pressed -> w.surfacePressed
        else -> Color.Transparent
    }
    val fg = if (selected) w.onAccent else w.text
    val fg2 = if (selected) w.onAccent.copy(alpha = 0.82f) else w.textSecondary
    Column(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(bg)
            .selectable(
                selected = selected,
                interactionSource = src,
                indication = null,
                role = Role.RadioButton,
                onClick = onClick
            )
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text(title, color = fg, fontSize = 15.sp, maxLines = 1)
        if (!subtitle.isNullOrBlank() && subtitle != title) {
            Text(subtitle, color = fg2, fontSize = 12.sp, maxLines = 1)
        }
    }
}

@Composable
internal fun OobeActionCard(icon: ImageVector, text: String, onClick: () -> Unit) {
    val w = LocalOobe.current
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val shape = RoundedCornerShape(8.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(shape)
            .background(if (pressed) w.surfacePressed else w.surface)
            .border(1.dp, w.surfaceBorder, shape)
            .clickable(interactionSource = src, indication = null, role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, null, tint = w.accent, modifier = Modifier.size(22.dp))
        Text(text, color = w.text, fontSize = 14.sp, modifier = Modifier.weight(1f))
        Icon(OobeIcons.ChevronRight, null, tint = w.textSecondary, modifier = Modifier.size(16.dp))
    }
}

/** A row with a small accent icon and a line of text — used for benefit / summary lists. */
@Composable
internal fun OobeFeatureRow(icon: ImageVector, text: String, tint: Color? = null) {
    val w = LocalOobe.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, null, tint = tint ?: w.accent, modifier = Modifier.size(20.dp))
        Text(text, color = w.text, fontSize = 14.sp, lineHeight = 19.sp, modifier = Modifier.weight(1f))
    }
}

/** Little progress dots for multi-step sheets. */
@Composable
internal fun OobeStepDots(current: Int, total: Int) {
    val w = LocalOobe.current
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        repeat(total) { i ->
            Box(
                Modifier
                    .size(width = if (i == current) 18.dp else 6.dp, height = 6.dp)
                    .clip(CircleShape)
                    .background(if (i <= current) w.accent else w.textTertiary.copy(alpha = 0.35f))
            )
        }
    }
}

// ─────────────────────────────────────────────────────────
// Illustrations (drawn in code — no image assets needed)
// ─────────────────────────────────────────────────────────

/** Gradient disc + glow + floating tiles, echoing the Microsoft-app scatter on the sign-in page. */
@Composable
internal fun OobeHeroArt(dim: Dp, icon: ImageVector, satellites: List<ImageVector>) {
    val w = LocalOobe.current
    val offsets = listOf(
        Pair(-0.36f, -0.24f),
        Pair(0.34f, -0.30f),
        Pair(0.31f, 0.30f)
    )
    Box(Modifier.size(dim), contentAlignment = Alignment.Center) {
        Box(
            Modifier.size(dim * 0.66f).drawBehind {
                drawCircle(
                    Brush.radialGradient(
                        listOf(
                            Color(0xFF2F8CFF).copy(alpha = if (w.dark) 0.45f else 0.30f),
                            Color.Transparent
                        )
                    ),
                    radius = this.size.minDimension * 0.85f
                )
            }
        )
        Box(
            Modifier
                .size(dim * 0.5f)
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(OobeGradBlue, OobeGradViolet))),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null, tint = Color.White, modifier = Modifier.size(dim * 0.22f))
        }
        satellites.take(offsets.size).forEachIndexed { i, sat ->
            val shape = RoundedCornerShape(dim * 0.045f)
            Box(
                Modifier
                    .offset(x = dim * offsets[i].first, y = dim * offsets[i].second)
                    .size(dim * 0.19f)
                    .shadow(if (w.dark) 0.dp else 6.dp, shape)
                    .background(w.satellite, shape),
                contentAlignment = Alignment.Center
            ) {
                Icon(sat, null, tint = w.accent, modifier = Modifier.size(dim * 0.095f))
            }
        }
    }
}

/** Globe + paper plane — the "country / region" artwork. */
@Composable
internal fun OobeGlobeArt(dim: Dp) {
    Canvas(Modifier.size(dim)) {
        val c = Offset(size.width / 2f, size.height / 2f)
        val r = size.minDimension * 0.34f

        drawCircle(
            Brush.radialGradient(listOf(Color(0x552F8CFF), Color.Transparent), center = c, radius = r * 1.7f),
            radius = r * 1.7f,
            center = c
        )
        drawCircle(
            Brush.linearGradient(
                listOf(OobeGradBlue, OobeGradViolet),
                start = Offset(c.x - r, c.y - r),
                end = Offset(c.x + r, c.y + r)
            ),
            radius = r,
            center = c
        )

        val globe = Path().apply { addOval(Rect(center = c, radius = r)) }
        clipPath(globe) {
            val na = Path().apply {
                moveTo(c.x - 0.55f * r, c.y - 0.45f * r)
                cubicTo(c.x - 0.20f * r, c.y - 0.80f * r, c.x + 0.15f * r, c.y - 0.40f * r, c.x - 0.05f * r, c.y - 0.05f * r)
                cubicTo(c.x - 0.10f * r, c.y + 0.15f * r, c.x - 0.40f * r, c.y - 0.05f * r, c.x - 0.60f * r, c.y - 0.10f * r)
                close()
            }
            val sa = Path().apply {
                moveTo(c.x - 0.10f * r, c.y + 0.20f * r)
                cubicTo(c.x + 0.25f * r, c.y + 0.15f * r, c.x + 0.35f * r, c.y + 0.50f * r, c.x + 0.10f * r, c.y + 0.85f * r)
                cubicTo(c.x - 0.05f * r, c.y + 0.70f * r, c.x - 0.20f * r, c.y + 0.40f * r, c.x - 0.10f * r, c.y + 0.20f * r)
                close()
            }
            drawPath(na, Color.White.copy(alpha = 0.22f))
            drawPath(sa, Color.White.copy(alpha = 0.22f))
        }

        val s = r * 1.25f
        val o = Offset(c.x + 0.05f * r, c.y - 0.70f * r)
        fun p(x: Float, y: Float) = Offset(o.x + x * s, o.y + y * s)
        val wing = Path().apply {
            moveTo(p(1.0f, 0.0f).x, p(1.0f, 0.0f).y)
            lineTo(p(0.0f, 0.42f).x, p(0.0f, 0.42f).y)
            lineTo(p(0.40f, 0.60f).x, p(0.40f, 0.60f).y)
            close()
        }
        val body = Path().apply {
            moveTo(p(1.0f, 0.0f).x, p(1.0f, 0.0f).y)
            lineTo(p(0.40f, 0.60f).x, p(0.40f, 0.60f).y)
            lineTo(p(0.58f, 1.0f).x, p(0.58f, 1.0f).y)
            close()
        }
        drawPath(body, Color(0xFFDDE2EC))
        drawPath(wing, Color.White)
    }
}

/** Laptop + chat bubble + smiley — used for the name step and the feedback sheet. */
@Composable
internal fun OobeLaptopArt(dim: Dp) {
    val w = LocalOobe.current
    Canvas(Modifier.size(dim)) {
        val sw = size.width
        val sh = size.height
        val body = if (w.dark) Color(0xFF55585F) else Color(0xFFBDBEC3)
        val inner = if (w.dark) Color(0xFF2B2D33) else Color(0xFFF3F4F6)
        val bar = if (w.dark) Color(0xFF3A3D45) else Color(0xFFDADCE1)

        drawRoundRect(body, Offset(0.16f * sw, 0.32f * sh), Size(0.50f * sw, 0.34f * sh), CornerRadius(0.025f * sw))
        drawRoundRect(inner, Offset(0.185f * sw, 0.345f * sh), Size(0.45f * sw, 0.29f * sh), CornerRadius(0.015f * sw))
        drawRoundRect(bar, Offset(0.30f * sw, 0.47f * sh), Size(0.28f * sw, 0.045f * sh), CornerRadius(0.01f * sw))
        drawRoundRect(bar, Offset(0.42f * sw, 0.55f * sh), Size(0.14f * sw, 0.03f * sh), CornerRadius(0.01f * sw))
        drawRoundRect(body, Offset(0.10f * sw, 0.66f * sh), Size(0.62f * sw, 0.035f * sh), CornerRadius(0.02f * sw))

        drawRoundRect(
            Brush.linearGradient(
                listOf(Color(0xFF1E4FD8), OobeGradViolet),
                start = Offset(0.42f * sw, 0.17f * sh),
                end = Offset(0.84f * sw, 0.33f * sh)
            ),
            Offset(0.42f * sw, 0.17f * sh), Size(0.42f * sw, 0.16f * sh), CornerRadius(0.08f * sh)
        )
        val dotY = 0.25f * sh
        drawCircle(Color.White, 0.026f * sw, Offset(0.52f * sw, dotY))
        drawCircle(Color.White.copy(alpha = 0.55f), 0.026f * sw, Offset(0.60f * sw, dotY))
        drawCircle(Color.White.copy(alpha = 0.35f), 0.026f * sw, Offset(0.68f * sw, dotY))

        val cc = Offset(0.24f * sw, 0.58f * sh)
        val cr = 0.105f * sw
        drawCircle(
            Brush.linearGradient(
                listOf(Color(0xFF2FD3B0), Color(0xFF1FB38F)),
                start = Offset(cc.x - cr, cc.y - cr),
                end = Offset(cc.x + cr, cc.y + cr)
            ),
            cr, cc
        )
        drawCircle(Color.White, 0.014f * sw, Offset(cc.x - 0.04f * sw, cc.y - 0.03f * sw))
        drawCircle(Color.White, 0.014f * sw, Offset(cc.x + 0.04f * sw, cc.y - 0.03f * sw))
        drawArc(
            Color.White, 20f, 140f, false,
            topLeft = Offset(cc.x - 0.05f * sw, cc.y - 0.02f * sw),
            size = Size(0.10f * sw, 0.07f * sw),
            style = Stroke(width = 0.012f * sw, cap = StrokeCap.Round)
        )
    }
}

/** A phone showing a launcher home screen, with a badge: home icon, or a green check once it is the default. */
@Composable
internal fun OobeHomeScreenArt(dim: Dp, isDefault: Boolean) {
    val w = LocalOobe.current
    Box(Modifier.size(dim), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val sw = size.width
            val sh = size.height
            val center = Offset(sw / 2f, sh / 2f)
            drawCircle(
                Brush.radialGradient(listOf(Color(0x552F8CFF), Color.Transparent), center = center, radius = sw * 0.5f),
                radius = sw * 0.5f,
                center = center
            )
            val pw = sw * 0.40f
            val ph = sh * 0.78f
            val left = (sw - pw) / 2f - sw * 0.04f
            val top = (sh - ph) / 2f
            drawRoundRect(
                Color(0xFF23262E),
                Offset(left - sw * 0.012f, top - sw * 0.012f),
                Size(pw + sw * 0.024f, ph + sw * 0.024f),
                CornerRadius(sw * 0.075f)
            )
            drawRoundRect(
                Brush.linearGradient(
                    listOf(OobeGradBlue, OobeGradViolet),
                    start = Offset(left, top),
                    end = Offset(left + pw, top + ph)
                ),
                Offset(left, top),
                Size(pw, ph),
                CornerRadius(sw * 0.065f)
            )
            val cell = pw * 0.2f
            val gap = pw * 0.07f
            val gridW = cell * 3f + gap * 2f
            val gx = left + (pw - gridW) / 2f
            val gy = top + ph * 0.13f
            for (row in 0 until 4) {
                for (col in 0 until 3) {
                    drawRoundRect(
                        Color.White.copy(alpha = 0.85f),
                        Offset(gx + col * (cell + gap), gy + row * (cell + gap)),
                        Size(cell, cell),
                        CornerRadius(cell * 0.28f)
                    )
                }
            }
            val dockTop = top + ph * 0.85f
            drawRoundRect(
                Color.White.copy(alpha = 0.30f),
                Offset(left + pw * 0.08f, dockTop),
                Size(pw * 0.84f, ph * 0.10f),
                CornerRadius(ph * 0.05f)
            )
            for (i in 0 until 3) {
                drawRoundRect(
                    Color.White.copy(alpha = 0.9f),
                    Offset(left + pw * 0.2f + i * pw * 0.22f, dockTop + ph * 0.02f),
                    Size(ph * 0.06f, ph * 0.06f),
                    CornerRadius(ph * 0.018f)
                )
            }
        }
        Box(
            Modifier
                .offset(x = dim * 0.26f, y = dim * 0.26f)
                .size(dim * 0.25f)
                .shadow(if (w.dark) 0.dp else 6.dp, CircleShape)
                .clip(CircleShape)
                .background(if (isDefault) w.success else w.accent),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                if (isDefault) OobeIcons.Check else OobeIcons.Home,
                null,
                tint = if (isDefault) Color.White else w.onAccent,
                modifier = Modifier.size(dim * 0.12f)
            )
        }
    }
}

private fun DrawScope.arcArrow(c: Offset, r: Float, start: Float, sweep: Float, color: Color, stroke: Float) {
    drawArc(
        color, start, sweep, false,
        Offset(c.x - r, c.y - r), Size(2f * r, 2f * r),
        style = Stroke(stroke, cap = StrokeCap.Round)
    )
    val end = Math.toRadians((start + sweep).toDouble())
    val px = c.x + r * cos(end).toFloat()
    val py = c.y + r * sin(end).toFloat()
    val tx = -sin(end).toFloat()
    val ty = cos(end).toFloat()
    val nx = cos(end).toFloat()
    val ny = sin(end).toFloat()
    val hw = stroke * 1.9f
    val hl = stroke * 2.2f
    val head = Path().apply {
        moveTo(px + tx * hl, py + ty * hl)
        lineTo(px + nx * hw, py + ny * hw)
        lineTo(px - nx * hw, py - ny * hw)
        close()
    }
    drawPath(head, color)
}

/** Violet star tile flanked by two blue arrows — the Windows "update" artwork. */
@Composable
internal fun OobeUpdateArt(dim: Dp) {
    val w = LocalOobe.current
    Canvas(Modifier.size(dim)) {
        val sw = size.width
        val sh = size.height
        val c = Offset(sw / 2f, sh / 2f)
        val card = if (w.dark) Color.White.copy(alpha = 0.07f) else Color.White.copy(alpha = 0.9f)
        drawRoundRect(card, Offset(c.x - 0.44f * sw, c.y - 0.22f * sh), Size(0.20f * sw, 0.44f * sh), CornerRadius(0.03f * sw))
        drawRoundRect(card, Offset(c.x + 0.24f * sw, c.y - 0.22f * sh), Size(0.20f * sw, 0.44f * sh), CornerRadius(0.03f * sw))

        val s = 0.30f * sw
        drawRoundRect(
            Brush.linearGradient(
                listOf(Color(0xFF7B6CF6), Color(0xFF4A3FD6)),
                start = Offset(c.x - s / 2f, c.y - s / 2f),
                end = Offset(c.x + s / 2f, c.y + s / 2f)
            ),
            Offset(c.x - s / 2f, c.y - s / 2f),
            Size(s, s),
            CornerRadius(s * 0.2f)
        )
        val starR = s * 0.30f
        val star = Path().apply {
            for (i in 0 until 10) {
                val ang = Math.toRadians((-90 + i * 36).toDouble())
                val rad = if (i % 2 == 0) starR else starR * 0.42f
                val x = c.x + rad * cos(ang).toFloat()
                val y = c.y + rad * sin(ang).toFloat()
                if (i == 0) moveTo(x, y) else lineTo(x, y)
            }
            close()
        }
        drawPath(star, Color.White)

        val blue = Color(0xFF2B63E8)
        val stroke = 0.045f * sw
        arcArrow(c, 0.27f * sw, 115f, 125f, blue, stroke)
        arcArrow(c, 0.27f * sw, 295f, 125f, blue, stroke)
    }
}

// ─────────────────────────────────────────────────────────
// Bottom sheet host — full-screen overlay, rises from the bottom, covers the taskbar.
//   phone portrait  : full-width sheet with rounded top corners
//   phone landscape : docked, two-column (art left, text right)
//   tablet portrait : floating card, centred
//   tablet landscape: floating card, two-column
// ─────────────────────────────────────────────────────────

internal interface OobeSheetScope {
    val compact: Boolean
    val wide: Boolean
    val maxHeight: Dp
}

private class OobeSheetScopeImpl(
    override val compact: Boolean,
    override val wide: Boolean,
    override val maxHeight: Dp
) : OobeSheetScope

@Stable
internal class OobeSheetState {
    val transition = MutableTransitionState(false).apply { targetState = true }
    fun close() {
        transition.targetState = false
    }
}

@Composable
internal fun rememberOobeSheetState(): OobeSheetState = remember { OobeSheetState() }

@Composable
internal fun OobeSheet(
    state: OobeSheetState,
    onClosed: () -> Unit,
    canDismissByScrim: Boolean = true,
    onBack: () -> Unit = { state.close() },
    content: @Composable OobeSheetScope.() -> Unit
) {
    val w = LocalOobe.current
    val t = state.transition
    val latestOnClosed by rememberUpdatedState(onClosed)
    var reported by remember { mutableStateOf(false) }

    // The exit animation lasts ~260 ms; report once it is over.
    LaunchedEffect(t.targetState) {
        if (!t.targetState) {
            delay(380)
            if (!reported) {
                reported = true
                latestOnClosed()
            }
        }
    }
    BackHandler(onBack = onBack)

    Box(Modifier.fillMaxSize()) {
        AnimatedVisibility(
            visibleState = t,
            enter = fadeIn(tween(220)),
            exit = fadeOut(tween(200))
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color(0x66000000))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { if (canDismissByScrim) state.close() }
            )
        }

        BoxWithConstraints(Modifier.fillMaxSize()) {
            val landscape = maxWidth > maxHeight
            val compact = maxWidth < 600.dp
            val wide = landscape && maxWidth >= 560.dp
            val floating = !compact && maxHeight >= 600.dp
            val maxSheetH = maxHeight * (if (maxHeight < 500.dp) 0.96f else 0.92f)
            val shape = if (floating) RoundedCornerShape(16.dp)
            else RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
            val sheetScope = remember(compact, wide, maxSheetH) { OobeSheetScopeImpl(compact, wide, maxSheetH) }

            AnimatedVisibility(
                visibleState = t,
                modifier = Modifier.align(Alignment.BottomCenter).imePadding(),
                enter = slideInVertically(tween(340, easing = FastOutSlowInEasing)) { it } + fadeIn(tween(200)),
                exit = slideOutVertically(tween(260, easing = FastOutSlowInEasing)) { it } + fadeOut(tween(200))
            ) {
                Box(
                    Modifier
                        .then(
                            if (floating) Modifier.padding(start = 16.dp, end = 16.dp, bottom = 24.dp)
                            else Modifier
                        )
                        .widthIn(max = if (wide) 800.dp else 620.dp)
                        .fillMaxWidth()
                        .heightIn(max = maxSheetH)
                        .shadow(18.dp, shape, clip = false)
                        .clip(shape)
                        .oobeBackground(w)
                        .border(1.dp, w.surfaceBorder, shape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { /* swallow taps so they never reach the scrim */ }
                ) {
                    Box(Modifier.navigationBarsPadding()) {
                        sheetScope.content()
                    }
                }
            }
        }
    }
}

/**
 * Standard sheet layout. Compact: art on top, stacked full-width buttons. Wide: art on the left,
 * text on the right, buttons right-aligned. The body scrolls; the buttons stay pinned.
 */
@Composable
internal fun OobeSheetScope.OobeSheetLayout(
    art: (@Composable (Dp) -> Unit)?,
    primary: @Composable (Modifier) -> Unit,
    secondary: (@Composable (Modifier) -> Unit)? = null,
    tertiary: (@Composable () -> Unit)? = null,
    body: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    val pad = if (compact) 20.dp else 28.dp
    if (wide) {
        Row(
            Modifier.fillMaxWidth().padding(pad),
            horizontalArrangement = Arrangement.spacedBy(24.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (art != null) {
                Box(Modifier.weight(0.8f), contentAlignment = Alignment.Center) {
                    art(minOf(maxHeight * 0.5f, 200.dp))
                }
            }
            Column(Modifier.weight(1.2f)) {
                Column(
                    Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    content = body
                )
                Spacer(Modifier.height(14.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    secondary?.invoke(Modifier)
                    primary(Modifier)
                }
                if (tertiary != null) {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) { tertiary() }
                }
            }
        }
    } else {
        val artH = if (maxHeight < 620.dp) 96.dp else 132.dp
        Column(Modifier.fillMaxWidth().padding(start = pad, end = pad, top = 16.dp, bottom = 12.dp)) {
            if (art != null) {
                Box(Modifier.fillMaxWidth().height(artH), contentAlignment = Alignment.Center) { art(artH) }
                Spacer(Modifier.height(8.dp))
            }
            Column(
                Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                content = body
            )
            Spacer(Modifier.height(16.dp))
            primary(Modifier.fillMaxWidth())
            if (secondary != null) {
                Spacer(Modifier.height(4.dp))
                secondary(Modifier.fillMaxWidth())
            }
            if (tertiary != null) {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { tertiary() }
            }
        }
    }
}
