package io.github.norbertweb.bluebird.ui.screens

import io.github.norbertweb.bluebird.ui.components.AppDirection
import io.github.norbertweb.bluebird.i18n.ui
import io.github.norbertweb.bluebird.ui.theme.LocalBluebirdFontFamily
import android.text.format.DateFormat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import io.github.norbertweb.bluebird.i18n.Icon
import io.github.norbertweb.bluebird.i18n.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.core.os.ConfigurationCompat
import io.github.norbertweb.bluebird.ui.components.FluentIcon
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.WeekFields
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.cbrt
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan
import kotlin.random.Random

// ─────────────────────────────────────────────────────────────────────────────
//  Windows 11 (WinUI 3 / Fluent 2) design tokens — dark + light
//  Calculator: Standard + Scientific, history/memory pane
//  Calendar:   Day / Week / Month, mini calendar, calendars list (Outlook style)
// ─────────────────────────────────────────────────────────────────────────────

@Immutable
private class FlPalette(
    val mica: Color,
    val layer: Color,
    val layerStroke: Color,
    val card: Color,
    val cardStroke: Color,
    val flyout: Color,
    val flyoutStroke: Color,
    val dialog: Color,
    val dialogCommandArea: Color,
    val dialogStroke: Color,
    val text: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val textDisabled: Color,
    val accent: Color,
    val accentPressed: Color,
    val onAccent: Color,
    val controlFill: Color,
    val controlFillPressed: Color,
    val controlStroke: Color,
    val controlStrongStroke: Color,
    val inputFocusedFill: Color,
    val subtlePressed: Color,
    val subtleSelected: Color,
    val divider: Color,
    val critical: Color,
    val scrim: Color,
    val offMonth: Color,
    val keyDigit: Color,
    val keyDigitPressed: Color,
    val keyFunc: Color,
    val keyFuncPressed: Color,
    val keyStroke: Color
)

private val FlDark = FlPalette(
    mica = Color(0xFF202020),
    layer = Color(0xFF282828),
    layerStroke = Color(0x19000000),
    card = Color(0x0DFFFFFF),
    cardStroke = Color(0x19000000),
    flyout = Color(0xFF2C2C2C),
    flyoutStroke = Color(0xFF3D3D3D),
    dialog = Color(0xFF202020),
    dialogCommandArea = Color(0xFF1C1C1C),
    dialogStroke = Color(0x66757575),
    text = Color(0xFFFFFFFF),
    textSecondary = Color(0xC5FFFFFF),
    textTertiary = Color(0x87FFFFFF),
    textDisabled = Color(0x5DFFFFFF),
    accent = Color(0xFF60CDFF),
    accentPressed = Color(0xCC60CDFF),
    onAccent = Color(0xFF000000),
    controlFill = Color(0x0FFFFFFF),
    controlFillPressed = Color(0x08FFFFFF),
    controlStroke = Color(0x12FFFFFF),
    controlStrongStroke = Color(0x9BFFFFFF),
    inputFocusedFill = Color(0xFF1F1F1F),
    subtlePressed = Color(0x0AFFFFFF),
    subtleSelected = Color(0x0FFFFFFF),
    divider = Color(0x15FFFFFF),
    critical = Color(0xFFFF99A4),
    scrim = Color(0x4D000000),
    offMonth = Color(0x0AFFFFFF),
    keyDigit = Color(0xFF3B3B3B),
    keyDigitPressed = Color(0xFF323232),
    keyFunc = Color(0xFF323232),
    keyFuncPressed = Color(0xFF3B3B3B),
    keyStroke = Color(0x00000000)
)

private val FlLight = FlPalette(
    mica = Color(0xFFF3F3F3),
    layer = Color(0xFFF9F9F9),
    layerStroke = Color(0x0F000000),
    card = Color(0xB3FFFFFF),
    cardStroke = Color(0x0F000000),
    flyout = Color(0xFFFCFCFC),
    flyoutStroke = Color(0xFFE5E5E5),
    dialog = Color(0xFFF9F9F9),
    dialogCommandArea = Color(0xFFF3F3F3),
    dialogStroke = Color(0x66757575),
    text = Color(0xE4000000),
    textSecondary = Color(0x9E000000),
    textTertiary = Color(0x72000000),
    textDisabled = Color(0x5C000000),
    accent = Color(0xFF0067C0),
    accentPressed = Color(0xCC0067C0),
    onAccent = Color(0xFFFFFFFF),
    controlFill = Color(0xB3FFFFFF),
    controlFillPressed = Color(0x80F9F9F9),
    controlStroke = Color(0x0F000000),
    controlStrongStroke = Color(0x72000000),
    inputFocusedFill = Color(0xFFFFFFFF),
    subtlePressed = Color(0x06000000),
    subtleSelected = Color(0x09000000),
    divider = Color(0x0F000000),
    critical = Color(0xFFC42B1C),
    scrim = Color(0x4D000000),
    offMonth = Color(0x08000000),
    keyDigit = Color(0xFFFDFDFD),
    keyDigitPressed = Color(0xFFF5F5F5),
    keyFunc = Color(0xFFF6F6F6),
    keyFuncPressed = Color(0xFFEDEDED),
    keyStroke = Color(0x14000000)
)

private fun fl(isDark: Boolean): FlPalette = if (isDark) FlDark else FlLight

private object FlType {
    val Caption = TextStyle(fontSize = 12.sp, lineHeight = 16.sp)
    val Body = TextStyle(fontSize = 14.sp, lineHeight = 20.sp)
    val BodyStrong = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold)
    val Subtitle = TextStyle(fontSize = 20.sp, lineHeight = 28.sp, fontWeight = FontWeight.SemiBold)
    val Title = TextStyle(fontSize = 28.sp, lineHeight = 36.sp, fontWeight = FontWeight.SemiBold)
}

private fun flIcon(name: String, pathData: String): ImageVector =
    ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).addPath(
        pathData = PathParser().parsePathString(pathData).toNodes(),
        fill = SolidColor(Color.Black)
    ).build()

private object FlIcons {
    val Menu by lazy { flIcon("Menu", "M3,18h18v-2H3v2zM3,13h18v-2H3v2zM3,6v2h18V6H3z") }
    val ChevronDown by lazy { flIcon("ChevronDown", "M16.59,8.59L12,13.17 7.41,8.59 6,10l6,6 6,-6z") }
    val ChevronUp by lazy { flIcon("ChevronUp", "M7.41,15.41L12,10.83l4.59,4.58L18,14l-6,-6 -6,6z") }
    val Add by lazy { flIcon("Add", "M19,13h-6v6h-2v-6H5v-2h6V5h2v6h6v2z") }
    val Today by lazy {
        flIcon(
            "Today",
            "M19,3h-1V1h-2v2H8V1H6v2H5C3.89,3 3,3.9 3,5v14c0,1.1 0.89,2 2,2h14c1.1,0 2,-0.9 2,-2V5C21,3.9 20.1,3 19,3zM19,19H5V8h14V19zM7,10h5v5H7z"
        )
    }
    val Backspace by lazy {
        flIcon(
            "Backspace",
            "M22,3H7c-0.69,0 -1.23,0.35 -1.59,0.88L0,12l5.41,8.11c0.36,0.53 0.9,0.89 1.59,0.89h15c1.1,0 2,-0.9 2,-2V5c0,-1.1 -0.9,-2 -2,-2zM19,15.59L17.59,17 14,13.41 10.41,17 9,15.59 12.59,12 9,8.41 10.41,7 14,10.59 17.59,7 19,8.41 15.41,12 19,15.59z"
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  Fluent primitives
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun FlText(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
    textAlign: TextAlign? = null
) {
    Text(
        text = text,
        modifier = modifier,
        color = color,
        style = style.copy(fontFamily = LocalBluebirdFontFamily.current),
        maxLines = maxLines,
        overflow = overflow,
        textAlign = textAlign
    )
}

/** WinUI "subtle" button behaviour: transparent, fills on press / selected, no ripple. */
@Composable
private fun Modifier.flSubtle(
    isDark: Boolean,
    shape: Shape = RoundedCornerShape(4.dp),
    selected: Boolean = false,
    onClick: () -> Unit
): Modifier {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val p = fl(isDark)
    return this
        .clip(shape)
        .background(
            when {
                pressed -> p.subtlePressed
                selected -> p.subtleSelected
                else -> Color.Transparent
            }
        )
        .clickable(interactionSource = source, indication = null, onClick = onClick)
}

@Composable
private fun FlIconButton(
    icon: ImageVector,
    contentDescription: String?,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = fl(isDark).text,
    size: Dp = 36.dp,
    iconSize: Dp = 16.dp
) {
    Box(
        modifier
            .size(size)
            .flSubtle(isDark, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription, tint = tint, modifier = Modifier.size(iconSize))
    }
}

@Composable
private fun FlButton(
    text: String?,
    isDark: Boolean,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    accent: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val p = fl(isDark)
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val shape = RoundedCornerShape(4.dp)

    val fill = when {
        !enabled -> if (accent) p.controlFill else p.controlFillPressed
        accent -> if (pressed) p.accentPressed else p.accent
        pressed -> p.controlFillPressed
        else -> p.controlFill
    }
    val content = when {
        !enabled -> p.textDisabled
        accent -> p.onAccent
        pressed -> p.textSecondary
        else -> p.text
    }

    Row(
        modifier
            .heightIn(min = 32.dp)
            .clip(shape)
            .background(fill)
            .then(if (accent && enabled) Modifier else Modifier.border(1.dp, p.controlStroke, shape))
            .clickable(
                interactionSource = source,
                indication = null,
                enabled = enabled,
                onClick = onClick
            )
            .padding(horizontal = if (text == null) 8.dp else 12.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
    ) {
        if (icon != null) {
            Icon(icon, null, tint = content, modifier = Modifier.size(16.dp))
        }
        if (text != null) {
            FlText(text, FlType.Body, content, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** WinUI TextBox. */
@Composable
private fun FlTextBox(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    isDark: Boolean,
    modifier: Modifier = Modifier,
    invalid: Boolean = false
) {
    val p = fl(isDark)
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(4.dp)
    val density = LocalDensity.current

    Box(
        modifier
            .height(32.dp)
            .clip(shape)
            .background(if (focused) p.inputFocusedFill else p.controlFill)
            .border(1.dp, if (invalid) p.critical else p.controlStroke, shape)
            .drawBehind {
                val lineH = with(density) { (if (focused) 2.dp else 1.dp).toPx() }
                drawRect(
                    color = when {
                        invalid -> p.critical
                        focused -> p.accent
                        else -> p.controlStrongStroke
                    },
                    topLeft = Offset(0f, size.height - lineH),
                    size = Size(size.width, lineH)
                )
            }
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        if (value.isEmpty()) {
            FlText(placeholder, FlType.Body, p.textTertiary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            textStyle = FlType.Body.copy(
                fontFamily = LocalBluebirdFontFamily.current,
                color = p.text
            ),
            cursorBrush = SolidColor(p.text),
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { focused = it.isFocused }
        )
    }
}

/** WinUI ToggleSwitch. */
@Composable
private fun FlToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    isDark: Boolean
) {
    val p = fl(isDark)
    val knobX by animateDpAsState(if (checked) 23.dp else 4.dp, tween(120))
    val shape = RoundedCornerShape(10.dp)

    Box(
        Modifier
            .size(width = 40.dp, height = 20.dp)
            .clip(shape)
            .background(if (checked) p.accent else Color.Transparent)
            .then(if (checked) Modifier else Modifier.border(1.dp, p.controlStrongStroke, shape))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onCheckedChange(!checked) }
    ) {
        Box(
            Modifier
                .offset(x = knobX, y = 4.dp)
                .size(12.dp)
                .clip(CircleShape)
                .background(if (checked) p.onAccent else p.textSecondary)
        )
    }
}

@Composable
private fun FlFlyout(
    expanded: Boolean,
    onDismiss: () -> Unit,
    isDark: Boolean,
    alignEnd: Boolean = false,
    anchorHeight: Dp = 32.dp,
    minWidth: Dp = 176.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    if (!expanded) return

    val p = fl(isDark)
    val density = LocalDensity.current
    val shape = RoundedCornerShape(8.dp)
    val yOffset = with(density) { (anchorHeight + 4.dp).roundToPx() }

    Popup(
        alignment = if (alignEnd) Alignment.TopEnd else Alignment.TopStart,
        offset = IntOffset(0, yOffset),
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true)
    ) {
        Column(
            Modifier
                .padding(bottom = 12.dp, start = 8.dp, end = 8.dp)
                .widthIn(min = minWidth, max = 280.dp)
                .shadow(16.dp, shape)
                .clip(shape)
                .background(p.flyout)
                .border(1.dp, p.flyoutStroke, shape)
                .padding(4.dp),
            content = content
        )
    }
}

@Composable
private fun FlMenuItem(
    text: String,
    isDark: Boolean,
    checked: Boolean = false,
    onClick: () -> Unit
) {
    val p = fl(isDark)
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 36.dp)
            .flSubtle(isDark, onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(Modifier.size(16.dp), contentAlignment = Alignment.Center) {
            if (checked) {
                Icon(FluentIcon.Checkmark, null, tint = p.text, modifier = Modifier.size(16.dp))
            }
        }
        FlText(text, FlType.Body, p.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** WinUI ContentDialog. */
@Composable
private fun FlDialog(
    isDark: Boolean,
    title: String,
    primaryText: String,
    secondaryText: String,
    onPrimary: () -> Unit,
    onDismiss: () -> Unit,
    primaryEnabled: Boolean = true,
    content: @Composable ColumnScope.() -> Unit
) {
    val p = fl(isDark)
    val shape = RoundedCornerShape(8.dp)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            Modifier
                .padding(horizontal = 24.dp, vertical = 16.dp)
                .widthIn(max = 440.dp)
                .fillMaxWidth()
                .shadow(32.dp, shape)
                .clip(shape)
                .background(p.dialog)
                .border(1.dp, p.dialogStroke, shape)
        ) {
            Column(
                Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                FlText(title, FlType.Subtitle, p.text)
                content()
            }

            Row(
                Modifier
                    .fillMaxWidth()
                    .background(p.dialogCommandArea)
                    .padding(24.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FlButton(
                    text = primaryText,
                    isDark = isDark,
                    modifier = Modifier.weight(1f),
                    accent = true,
                    enabled = primaryEnabled,
                    onClick = onPrimary
                )
                FlButton(
                    text = secondaryText,
                    isDark = isDark,
                    modifier = Modifier.weight(1f),
                    onClick = onDismiss
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  CALCULATOR — Windows 11 Calculator: Standard + Scientific, history & memory
// ─────────────────────────────────────────────────────────────────────────────

/** Formats a Double for display: whole numbers with no trailing ".0", otherwise trimmed decimals. */
private fun formatCalcValue(value: Double): String {
    if (value.isNaN()) return "Error"
    if (value.isInfinite()) return if (value > 0) "∞" else "-∞"
    if (abs(value) >= 1e15 || (value != 0.0 && abs(value) < 1e-9)) {
        return toScientific(value)
    }
    return if (value == value.toLong().toDouble()) {
        value.toLong().toString()
    } else {
        "%.9f".format(Locale.US, value).trimEnd('0').trimEnd('.')
    }
}

private fun toScientific(value: Double): String {
    if (value.isNaN() || value.isInfinite()) return formatCalcValue(value)
    val s = "%.9e".format(Locale.US, value)
    val mantissa = s.substringBefore('e').trimEnd('0').trimEnd('.')
    return mantissa + "e" + s.substringAfter('e')
}

/** 1234567.5 -> 1,234,567.5 (display only; the engines keep the raw string). */
private fun groupDigits(raw: String): String {
    if (raw == "Error" || raw.contains('∞') || raw.contains('e')) return raw
    val negative = raw.startsWith("-")
    val body = if (negative) raw.substring(1) else raw
    val intPart = body.substringBefore('.')
    val fraction = if (body.contains('.')) "." + body.substringAfter('.') else ""
    val grouped = intPart.reversed().chunked(3).joinToString(",").reversed()
    return (if (negative) "-" else "") + grouped + fraction
}

private fun applyCalcOp(a: Double, op: String, b: Double): Double = when (op) {
    "+" -> a + b
    "−" -> a - b
    "×" -> a * b
    "÷" -> if (b != 0.0) a / b else Double.NaN
    else -> b
}

private fun cleanResult(v: Double): Double {
    if (v.isNaN() || v.isInfinite()) return v
    if (abs(v) < 1e-12) return 0.0
    return java.math.BigDecimal(v).round(java.math.MathContext(14)).toDouble()
}

/** History + memory shared by both calculator modes. */
private class CalcShared {
    var history by mutableStateOf(listOf<Pair<String, String>>())
        private set
    var memory by mutableStateOf(listOf<Double>()) // newest first
        private set

    fun addHistory(expr: String, result: String) {
        history = (listOf(expr to result) + history).take(30)
    }

    fun clearHistory() {
        history = emptyList()
    }

    fun memoryStore(v: Double) {
        memory = (listOf(v) + memory).take(20)
    }

    fun memoryAdd(v: Double) {
        memory = if (memory.isEmpty()) listOf(v) else listOf(memory[0] + v) + memory.drop(1)
    }

    fun memorySubtract(v: Double) {
        memory = if (memory.isEmpty()) listOf(-v) else listOf(memory[0] - v) + memory.drop(1)
    }

    fun memoryClear() {
        memory = emptyList()
    }

    fun memoryClearAt(index: Int) {
        memory = memory.filterIndexed { i, _ -> i != index }
    }
}

private interface CalcSurface {
    val value: Double
    fun load(v: Double)
}

/**
 * Standard engine. The running total lives in its own `accumulator`, separate from what is on
 * screen, so chained operations (2 + 3 + 4, repeated ×, repeated =) keep working.
 */
private class CalcEngine(private val shared: CalcShared) : CalcSurface {
    var display by mutableStateOf("0")
        private set
    var expression by mutableStateOf("")
        private set

    private var accumulator: Double? = null
    private var pendingOp: String? = null
    private var lastOperand: Double? = null
    private var lastOp: String? = null
    private var awaitingNewNumber = true
    private var justEvaluated = false
    private var overwrite = false

    override val value: Double get() = display.toDoubleOrNull() ?: 0.0

    override fun load(v: Double) {
        display = formatCalcValue(v)
        awaitingNewNumber = false
        overwrite = true
        justEvaluated = false
        if (pendingOp == null) expression = ""
    }

    fun inputDigit(d: String) {
        if (justEvaluated) {
            display = "0"; expression = ""; justEvaluated = false; awaitingNewNumber = true
        }
        if (overwrite) {
            display = d
            overwrite = false
            awaitingNewNumber = false
            return
        }
        display = when {
            awaitingNewNumber -> d
            display == "0" -> d
            display.length < 16 -> display + d
            else -> display
        }
        awaitingNewNumber = false
    }

    fun inputDecimal() {
        if (justEvaluated) {
            display = "0"; expression = ""; justEvaluated = false; awaitingNewNumber = true
        }
        if (overwrite || awaitingNewNumber) {
            display = "0."
            overwrite = false
            awaitingNewNumber = false
        } else if (!display.contains(".") && !display.contains("e")) {
            display += "."
        }
    }

    fun clearAll() {
        display = "0"; expression = ""
        accumulator = null; pendingOp = null
        lastOperand = null; lastOp = null
        awaitingNewNumber = true; justEvaluated = false; overwrite = false
    }

    fun clearEntry() {
        if (justEvaluated) {
            clearAll()
        } else {
            display = "0"
            awaitingNewNumber = false
            overwrite = false
        }
    }

    fun backspace() {
        if (awaitingNewNumber || overwrite || justEvaluated) return
        display = if (display.length <= 1 || (display.length == 2 && display.startsWith("-"))) {
            "0"
        } else {
            display.dropLast(1)
        }
    }

    fun toggleSign() {
        display = when {
            display == "0" || display == "Error" -> display
            display.startsWith("-") -> display.substring(1)
            else -> "-$display"
        }
    }

    fun percent() {
        val acc = accumulator
        val op = pendingOp
        val cur = value
        val result = if (acc != null && (op == "+" || op == "−")) acc * cur / 100.0 else cur / 100.0
        display = formatCalcValue(result)
        overwrite = true
        awaitingNewNumber = false
    }

    fun unary(kind: String) {
        val v = value
        val shown = formatCalcValue(v)
        val (result, note) = when (kind) {
            "sq" -> v * v to "sqr($shown)"
            "inv" -> (if (v != 0.0) 1.0 / v else Double.NaN) to "1/($shown)"
            "sqrt" -> (if (v >= 0.0) sqrt(v) else Double.NaN) to "√($shown)"
            else -> return
        }
        display = formatCalcValue(cleanResult(result))
        val acc = accumulator
        val op = pendingOp
        val prefix = if (acc != null && op != null) "${formatCalcValue(acc)} $op " else ""
        expression = prefix + note
        overwrite = true
        awaitingNewNumber = false
        justEvaluated = false
    }

    fun setOperator(op: String) {
        val current = value
        val acc = accumulator
        val pending = pendingOp
        if (acc != null && pending != null && !awaitingNewNumber) {
            val result = applyCalcOp(acc, pending, current)
            accumulator = result
            display = formatCalcValue(result)
        } else {
            accumulator = current
        }
        pendingOp = op
        expression = "${formatCalcValue(accumulator ?: 0.0)} $op"
        awaitingNewNumber = true
        overwrite = false
        justEvaluated = false
    }

    fun equalsPressed() {
        val current = value
        val op = pendingOp
        val acc = accumulator
        val lOp = lastOp
        val lOperand = lastOperand

        val result: Double
        val exprText: String

        if (op != null && acc != null) {
            result = applyCalcOp(acc, op, current)
            exprText = "${formatCalcValue(acc)} $op ${formatCalcValue(current)} ="
            lastOp = op
            lastOperand = current
        } else if (lOp != null && lOperand != null) {
            // Pressing "=" again repeats the last operation (5 + 2 = = → 9)
            result = applyCalcOp(current, lOp, lOperand)
            exprText = "${formatCalcValue(current)} $lOp ${formatCalcValue(lOperand)} ="
        } else {
            return
        }

        val text = formatCalcValue(cleanResult(result))
        shared.addHistory(exprText, text)
        expression = exprText
        display = text
        accumulator = null
        pendingOp = null
        awaitingNewNumber = true
        overwrite = false
        justEvaluated = true
    }
}

private enum class AngleMode(val label: String) { DEG("DEG"), RAD("RAD"), GRAD("GRAD") }

private val SCI_OPS = setOf("+", "−", "×", "÷", "^", "mod")

private fun factorial(v: Double): Double {
    if (v < 0.0 || v != floor(v) || v > 170.0) return Double.NaN
    var r = 1.0
    var i = 2
    while (i <= v.toInt()) {
        r *= i
        i++
    }
    return r
}

/** Precedence parser: ^ > × ÷ mod > + −, parentheses, unary minus. */
private class SciParser(private val t: List<String>) {
    private var i = 0

    fun parse(): Double {
        val v = parseExpr()
        if (i < t.size) throw IllegalStateException("trailing tokens")
        return v
    }

    private fun parseExpr(): Double {
        var v = parseTerm()
        while (i < t.size && (t[i] == "+" || t[i] == "−")) {
            val op = t[i++]
            val r = parseTerm()
            v = if (op == "+") v + r else v - r
        }
        return v
    }

    private fun parseTerm(): Double {
        var v = parsePow()
        while (i < t.size && (t[i] == "×" || t[i] == "÷" || t[i] == "mod")) {
            val op = t[i++]
            val r = parsePow()
            v = when (op) {
                "×" -> v * r
                "÷" -> if (r == 0.0) Double.NaN else v / r
                else -> if (r == 0.0) Double.NaN else v % r
            }
        }
        return v
    }

    private fun parsePow(): Double {
        val base = parseAtom()
        if (i < t.size && t[i] == "^") {
            i++
            return base.pow(parsePow())
        }
        return base
    }

    private fun parseAtom(): Double {
        val tok = t.getOrNull(i) ?: throw IllegalStateException("unexpected end")
        i++
        return when (tok) {
            "(" -> {
                val v = parseExpr()
                if (t.getOrNull(i) == ")") i++
                v
            }
            "−" -> -parseAtom()
            else -> tok.toDouble()
        }
    }
}

/** Scientific engine: token based so parentheses and precedence work like Windows. */
private class SciEngine(private val shared: CalcShared) : CalcSurface {
    var entry by mutableStateOf("0")
        private set
    var expression by mutableStateOf("")
        private set
    var angle by mutableStateOf(AngleMode.DEG)
    var scientific by mutableStateOf(false)
    var second by mutableStateOf(false)

    private val tokens = mutableListOf<String>()
    private var note = ""
    private var awaiting = true
    private var overwrite = false
    private var evaluated = false

    override val value: Double get() = entry.toDoubleOrNull() ?: 0.0

    override fun load(v: Double) {
        entry = formatCalcValue(v)
        awaiting = false
        overwrite = true
        note = ""
        refresh()
    }

    val shown: String
        get() = if (scientific && entry.toDoubleOrNull() != null) toScientific(value) else entry

    private fun refresh() {
        expression = (tokens.joinToString(" ") + (if (note.isNotEmpty()) " $note" else "")).trim()
    }

    private fun startFresh() {
        if (evaluated) {
            tokens.clear()
            evaluated = false
            note = ""
            expression = ""
        }
    }

    fun digit(d: String) {
        startFresh()
        note = ""
        if (overwrite) {
            entry = d
            overwrite = false
            awaiting = false
        } else if (awaiting) {
            entry = d
            awaiting = false
        } else {
            entry = if (entry == "0") d else if (entry.length < 16) entry + d else entry
        }
        refresh()
    }

    fun decimal() {
        startFresh()
        note = ""
        if (overwrite || awaiting) {
            entry = "0."
            overwrite = false
            awaiting = false
        } else if (!entry.contains('.') && !entry.contains('e')) {
            entry += "."
        }
        refresh()
    }

    fun operator(op: String) {
        if (evaluated) {
            tokens.clear()
            evaluated = false
            awaiting = false
        }
        note = ""
        val last = tokens.lastOrNull()
        when {
            awaiting && last != null && last in SCI_OPS -> tokens[tokens.lastIndex] = op
            awaiting && last == ")" -> tokens.add(op)
            else -> {
                tokens.add(entry)
                tokens.add(op)
            }
        }
        awaiting = true
        overwrite = false
        refresh()
    }

    /** "exp": value × 10 ^ next entry */
    fun exponent() {
        operator("×")
        tokens.add("10")
        tokens.add("^")
        refresh()
    }

    fun openParen() {
        startFresh()
        note = ""
        if (!awaiting) {
            tokens.add(entry)
            tokens.add("×")
        }
        tokens.add("(")
        entry = "0"
        awaiting = true
        overwrite = false
        refresh()
    }

    fun closeParen() {
        val open = tokens.count { it == "(" } - tokens.count { it == ")" }
        if (open <= 0) return
        note = ""
        val last = tokens.lastOrNull()
        if (!awaiting || (last != null && (last in SCI_OPS || last == "("))) tokens.add(entry)
        tokens.add(")")
        awaiting = true
        overwrite = false
        refresh()
    }

    fun constant(v: Double) {
        startFresh()
        entry = formatCalcValue(v)
        awaiting = false
        overwrite = true
        note = ""
        refresh()
    }

    fun unary(kind: String) {
        if (evaluated) {
            tokens.clear()
            evaluated = false
            expression = ""
        }
        val v = value
        val s = formatCalcValue(v)
        val nan = Double.NaN
        fun toRad(x: Double): Double = when (angle) {
            AngleMode.DEG -> Math.toRadians(x)
            AngleMode.RAD -> x
            AngleMode.GRAD -> x * PI / 200.0
        }
        fun fromRad(x: Double): Double = when (angle) {
            AngleMode.DEG -> Math.toDegrees(x)
            AngleMode.RAD -> x
            AngleMode.GRAD -> x * 200.0 / PI
        }

        val pair: Pair<Double, String> = when (kind) {
            "sq" -> if (second) (v * v * v to "cube($s)") else (v * v to "sqr($s)")
            "inv" -> (if (v != 0.0) 1.0 / v else nan) to "1/($s)"
            "abs" -> abs(v) to "abs($s)"
            "sqrt" -> if (second) (cbrt(v) to "cuberoot($s)") else ((if (v >= 0.0) sqrt(v) else nan) to "√($s)")
            "fact" -> factorial(v) to "fact($s)"
            "tenx" -> if (second) (2.0.pow(v) to "2^($s)") else (10.0.pow(v) to "10^($s)")
            "log" -> (if (v > 0.0) log10(v) else nan) to "log($s)"
            "ln" -> if (second) (kotlin.math.exp(v) to "e^($s)") else ((if (v > 0.0) ln(v) else nan) to "ln($s)")
            "sin" -> sin(toRad(v)) to "sin($s)"
            "cos" -> cos(toRad(v)) to "cos($s)"
            "tan" -> tan(toRad(v)) to "tan($s)"
            "asin" -> (if (v in -1.0..1.0) fromRad(asin(v)) else nan) to "sin⁻¹($s)"
            "acos" -> (if (v in -1.0..1.0) fromRad(acos(v)) else nan) to "cos⁻¹($s)"
            "atan" -> fromRad(atan(v)) to "tan⁻¹($s)"
            "floor" -> floor(v) to "floor($s)"
            "ceil" -> ceil(v) to "ceil($s)"
            "rand" -> Random.nextDouble() to ""
            else -> return
        }
        entry = formatCalcValue(cleanResult(pair.first))
        note = pair.second
        awaiting = false
        overwrite = true
        refresh()
    }

    fun toggleSign() {
        if (entry == "0" || entry == "Error") return
        entry = if (entry.startsWith("-")) entry.substring(1) else "-$entry"
    }

    fun backspace() {
        if (awaiting || overwrite || evaluated) return
        entry = if (entry.length <= 1 || (entry.length == 2 && entry.startsWith("-"))) "0" else entry.dropLast(1)
    }

    fun clearEntry() {
        if (entry == "0" || evaluated) {
            clearAll()
        } else {
            entry = "0"
            awaiting = false
            overwrite = false
            note = ""
            refresh()
        }
    }

    fun clearAll() {
        tokens.clear()
        entry = "0"
        note = ""
        awaiting = true
        overwrite = false
        evaluated = false
        expression = ""
    }

    fun equalsPressed() {
        val list = tokens.toMutableList()
        if (list.isEmpty()) return

        val last = list.last()
        when {
            last in SCI_OPS || last == "(" -> list.add(entry)
            last == ")" && !awaiting -> {
                list.add("×")
                list.add(entry)
            }
        }
        repeat(list.count { it == "(" } - list.count { it == ")" }) { list.add(")") }

        val result = try {
            SciParser(list).parse()
        } catch (_: Exception) {
            Double.NaN
        }
        val text = formatCalcValue(cleanResult(result))
        val exprText = list.joinToString(" ")
        shared.addHistory(exprText, text)

        expression = "$exprText ="
        entry = text
        tokens.clear()
        note = ""
        awaiting = true
        overwrite = false
        evaluated = true
    }
}

private enum class CalcMode(val title: String) {
    STANDARD("Standard"),
    SCIENTIFIC("Scientific")
}

private enum class KeyKind { DIGIT, FUNC, EQUALS }

private class CalcKeyDef(
    val id: String,
    val label: String,
    val kind: KeyKind = KeyKind.FUNC,
    val icon: ImageVector? = null,
    val active: Boolean = false
)

private fun digitKey(id: String, label: String = id) = CalcKeyDef(id, label, KeyKind.DIGIT)

private fun standardRows(): List<List<CalcKeyDef>> = listOf(
    listOf(
        CalcKeyDef("%", "%"), CalcKeyDef("CE", "CE"), CalcKeyDef("C", "C"),
        CalcKeyDef("back", "⌫", icon = FlIcons.Backspace)
    ),
    listOf(
        CalcKeyDef("inv", "¹⁄ₓ"), CalcKeyDef("sq", "x²"), CalcKeyDef("sqrt", "²√x"),
        CalcKeyDef("÷", "÷")
    ),
    listOf(digitKey("7"), digitKey("8"), digitKey("9"), CalcKeyDef("×", "×")),
    listOf(digitKey("4"), digitKey("5"), digitKey("6"), CalcKeyDef("−", "−")),
    listOf(digitKey("1"), digitKey("2"), digitKey("3"), CalcKeyDef("+", "+")),
    listOf(
        digitKey("±", "+/−"), digitKey("0"), digitKey("."),
        CalcKeyDef("=", "=", KeyKind.EQUALS)
    )
)

private fun scientificRows(second: Boolean): List<List<CalcKeyDef>> = listOf(
    listOf(
        CalcKeyDef("2nd", "2ⁿᵈ", active = second), CalcKeyDef("pi", "π"), CalcKeyDef("e", "e"),
        CalcKeyDef("CE", "CE"), CalcKeyDef("back", "⌫", icon = FlIcons.Backspace)
    ),
    listOf(
        CalcKeyDef("sq", if (second) "x³" else "x²"), CalcKeyDef("inv", "¹⁄ₓ"),
        CalcKeyDef("abs", "|x|"), CalcKeyDef("exp", "exp"), CalcKeyDef("mod", "mod")
    ),
    listOf(
        CalcKeyDef("sqrt", if (second) "³√x" else "²√x"), CalcKeyDef("(", "("),
        CalcKeyDef(")", ")"), CalcKeyDef("fact", "n!"), CalcKeyDef("÷", "÷")
    ),
    listOf(
        CalcKeyDef("pow", "xʸ"), digitKey("7"), digitKey("8"), digitKey("9"), CalcKeyDef("×", "×")
    ),
    listOf(
        CalcKeyDef("tenx", if (second) "2ˣ" else "10ˣ"), digitKey("4"), digitKey("5"),
        digitKey("6"), CalcKeyDef("−", "−")
    ),
    listOf(
        CalcKeyDef("log", "log"), digitKey("1"), digitKey("2"), digitKey("3"), CalcKeyDef("+", "+")
    ),
    listOf(
        CalcKeyDef("ln", if (second) "eˣ" else "ln"), digitKey("±", "+/−"), digitKey("0"),
        digitKey("."), CalcKeyDef("=", "=", KeyKind.EQUALS)
    )
)

@Composable
fun CalculatorScreen(isDark: Boolean) {
    val p = fl(isDark)

    val shared = remember { CalcShared() }
    val standard = remember { CalcEngine(shared) }
    val scientific = remember { SciEngine(shared) }

    var mode by remember { mutableStateOf(CalcMode.STANDARD) }
    var paneOpen by remember { mutableStateOf(false) }
    var paneTab by remember { mutableStateOf(0) }
    var navOpen by remember { mutableStateOf(false) }

    val surface: CalcSurface = if (mode == CalcMode.STANDARD) standard else scientific

    fun pressStandard(id: String) {
        when (id) {
            "C" -> standard.clearAll()
            "CE" -> standard.clearEntry()
            "back" -> standard.backspace()
            "±" -> standard.toggleSign()
            "%" -> standard.percent()
            "inv", "sq", "sqrt" -> standard.unary(id)
            "+", "−", "×", "÷" -> standard.setOperator(id)
            "=" -> standard.equalsPressed()
            "." -> standard.inputDecimal()
            else -> standard.inputDigit(id)
        }
    }

    fun pressScientific(id: String) {
        when (id) {
            "2nd" -> scientific.second = !scientific.second
            "pi" -> scientific.constant(PI)
            "e" -> scientific.constant(Math.E)
            "CE" -> scientific.clearEntry()
            "back" -> scientific.backspace()
            "±" -> scientific.toggleSign()
            "sq", "inv", "abs", "sqrt", "fact", "tenx", "log", "ln" -> scientific.unary(id)
            "exp" -> scientific.exponent()
            "mod" -> scientific.operator("mod")
            "pow" -> scientific.operator("^")
            "(" -> scientific.openParen()
            ")" -> scientific.closeParen()
            "+", "−", "×", "÷" -> scientific.operator(id)
            "=" -> scientific.equalsPressed()
            "." -> scientific.decimal()
            else -> scientific.digit(id)
        }
    }

    fun pressMemory(id: String) {
        when (id) {
            "MC" -> shared.memoryClear()
            "MR" -> shared.memory.firstOrNull()?.let { surface.load(it) }
            "M+" -> shared.memoryAdd(surface.value)
            "M−" -> shared.memorySubtract(surface.value)
            "MS" -> shared.memoryStore(surface.value)
            "M▾" -> {
                if (paneOpen && paneTab == 1) {
                    paneOpen = false
                } else {
                    paneOpen = true
                    paneTab = 1
                }
            }
        }
    }

    fun recall(text: String) {
        text.toDoubleOrNull()?.let { surface.load(it) }
    }

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(p.mica)
    ) {
        val wide = maxWidth >= 640.dp
        val dockPane = wide && paneOpen
        val navWidth = minOf(300.dp, maxWidth * 0.86f)

        Row(Modifier.fillMaxSize()) {
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                contentAlignment = Alignment.TopCenter
            ) {
                CalcMain(
                    isDark = isDark,
                    mode = mode,
                    standard = standard,
                    scientific = scientific,
                    shared = shared,
                    paneOpen = paneOpen,
                    onMenu = { navOpen = true },
                    onHistory = {
                        if (paneOpen && paneTab == 0) {
                            paneOpen = false
                        } else {
                            paneOpen = true
                            paneTab = 0
                        }
                    },
                    onKey = { id -> if (mode == CalcMode.STANDARD) pressStandard(id) else pressScientific(id) },
                    onMemory = { id -> pressMemory(id) },
                    modifier = Modifier
                        .widthIn(max = if (mode == CalcMode.SCIENTIFIC) 640.dp else 520.dp)
                        .fillMaxHeight()
                )

                // Narrow windows: the pane covers the lower part of the calculator, like Windows
                if (paneOpen && !wide) {
                    CalcSidePane(
                        isDark = isDark,
                        shared = shared,
                        tab = paneTab,
                        onTab = { paneTab = it },
                        onRecall = { recall(it) },
                        onClose = { paneOpen = false },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .fillMaxHeight(0.64f)
                            .shadow(12.dp, RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                            .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                    )
                }
            }

            if (dockPane) {
                CalcSidePane(
                    isDark = isDark,
                    shared = shared,
                    tab = paneTab,
                    onTab = { paneTab = it },
                    onRecall = { recall(it) },
                    onClose = { paneOpen = false },
                    modifier = Modifier
                        .width(320.dp)
                        .fillMaxHeight()
                )
            }
        }

        // Navigation pane (mode switcher)
        AnimatedVisibility(
            visible = navOpen,
            enter = fadeIn(tween(150)),
            exit = fadeOut(tween(150)),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(p.scrim)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { navOpen = false }
            )
        }

        AnimatedVisibility(
            visible = navOpen,
            enter = slideInHorizontally(tween(200)) { AppDirection.sign * -it },
            exit = slideOutHorizontally(tween(160)) { AppDirection.sign * -it },
            modifier = Modifier.align(Alignment.CenterStart)
        ) {
            CalcNavPane(
                isDark = isDark,
                mode = mode,
                onClose = { navOpen = false },
                onMode = {
                    mode = it
                    navOpen = false
                },
                modifier = Modifier
                    .width(navWidth)
                    .fillMaxHeight()
                    .shadow(16.dp)
                    .background(p.flyout)
            )
        }
    }
}

@Composable
private fun CalcNavPane(
    isDark: Boolean,
    mode: CalcMode,
    onClose: () -> Unit,
    onMode: (CalcMode) -> Unit,
    modifier: Modifier
) {
    val p = fl(isDark)
    val density = LocalDensity.current

    Column(
        modifier
            .padding(horizontal = 4.dp)
            .padding(top = 6.dp)
    ) {
        FlIconButton(
            icon = FlIcons.Menu,
            contentDescription = null,
            isDark = isDark,
            onClick = onClose,
            size = 40.dp
        )

        Spacer(Modifier.height(8.dp))
        FlText(
            ui("Calculator"),
            FlType.BodyStrong,
            p.textSecondary,
            modifier = Modifier.padding(start = 12.dp, bottom = 6.dp)
        )

        CalcMode.values().forEach { m ->
            val selected = m == mode
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .flSubtle(isDark, selected = selected) { onMode(m) }
                    .drawBehind {
                        if (selected) {
                            val h = with(density) { 16.dp.toPx() }
                            val w = with(density) { 3.dp.toPx() }
                            drawRoundRect(
                                color = p.accent,
                                topLeft = Offset(0f, (size.height - h) / 2f),
                                size = Size(w, h),
                                cornerRadius = CornerRadius(w / 2f)
                            )
                        }
                    }
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FlText(ui(m.title), FlType.Body, p.text)
            }
        }
    }
}

@Composable
private fun CalcMain(
    isDark: Boolean,
    mode: CalcMode,
    standard: CalcEngine,
    scientific: SciEngine,
    shared: CalcShared,
    paneOpen: Boolean,
    onMenu: () -> Unit,
    onHistory: () -> Unit,
    onKey: (String) -> Unit,
    onMemory: (String) -> Unit,
    modifier: Modifier
) {
    val p = fl(isDark)
    val isSci = mode == CalcMode.SCIENTIFIC

    val expression = if (isSci) scientific.expression else standard.expression
    val display = if (isSci) scientific.shown else standard.display

    Column(modifier.fillMaxWidth()) {
        // Header: hamburger, mode title, history
        Row(
            Modifier
                .fillMaxWidth()
                .height(48.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FlIconButton(
                icon = FlIcons.Menu,
                contentDescription = ui("Navigation"),
                isDark = isDark,
                onClick = onMenu,
                size = 40.dp
            )
            FlText(
                ui(mode.title),
                FlType.Subtitle,
                p.text,
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 8.dp),
                maxLines = 1
            )
            FlIconButton(
                icon = FluentIcon.History,
                contentDescription = ui("History"),
                isDark = isDark,
                onClick = onHistory,
                tint = if (paneOpen) p.accent else p.text,
                size = 40.dp
            )
        }

        CalcDisplayArea(
            expression = expression,
            display = display,
            isDark = isDark,
            large = !isSci,
            modifier = Modifier
                .weight(if (isSci) 0.8f else 1f)
                .fillMaxWidth()
        )

        if (isSci) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                CalcTextButton(
                    label = scientific.angle.label,
                    isDark = isDark,
                    onClick = {
                        scientific.angle = AngleMode.values()[(scientific.angle.ordinal + 1) % AngleMode.values().size]
                    }
                )
                CalcTextButton(
                    label = "F-E",
                    isDark = isDark,
                    active = scientific.scientific,
                    onClick = { scientific.scientific = !scientific.scientific }
                )
            }
        }

        // Memory row
        val hasMemory = shared.memory.isNotEmpty()
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            listOf("MC", "MR", "M+", "M−", "MS", "M▾").forEach { id ->
                val enabled = hasMemory || id == "M+" || id == "M−" || id == "MS"
                CalcTextButton(
                    label = id,
                    isDark = isDark,
                    enabled = enabled,
                    modifier = Modifier.weight(1f),
                    onClick = { onMemory(id) }
                )
            }
        }

        if (isSci) {
            ScientificDropdowns(isDark = isDark, scientific = scientific)
        }

        CalcKeypad(
            rows = if (isSci) scientificRows(scientific.second) else standardRows(),
            isDark = isDark,
            modifier = Modifier
                .weight(if (isSci) 2.9f else 2.3f)
                .fillMaxWidth(),
            onKey = onKey
        )
    }
}

@Composable
private fun CalcDisplayArea(
    expression: String,
    display: String,
    isDark: Boolean,
    large: Boolean,
    modifier: Modifier
) {
    val p = fl(isDark)
    val shown = groupDigits(display)
    val base = if (large) 56 else 44
    val fontSize: TextUnit = when {
        shown.length > 18 -> (base * 0.5f).sp
        shown.length > 14 -> (base * 0.62f).sp
        shown.length > 11 -> (base * 0.75f).sp
        shown.length > 8 -> (base * 0.88f).sp
        else -> base.sp
    }

    Column(
        modifier.padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.Bottom
    ) {
        FlText(
            expression.ifEmpty { " " },
            FlType.Body,
            p.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.End,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = shown,
            color = p.text,
            maxLines = 1,
            softWrap = false,
            textAlign = TextAlign.End,
            style = FlType.Title.copy(
                fontFamily = LocalBluebirdFontFamily.current,
                fontSize = fontSize,
                lineHeight = fontSize * 1.15f,
                fontWeight = FontWeight.SemiBold
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 10.dp)
        )
    }
}

@Composable
private fun CalcTextButton(
    label: String,
    isDark: Boolean,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    active: Boolean = false,
    onClick: () -> Unit
) {
    val p = fl(isDark)
    Box(
        modifier
            .heightIn(min = 36.dp)
            .then(if (enabled) Modifier.flSubtle(isDark, onClick = onClick) else Modifier)
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        FlText(
            label,
            FlType.Body,
            when {
                !enabled -> p.textDisabled
                active -> p.accent
                else -> p.text
            },
            maxLines = 1
        )
    }
}

@Composable
private fun ScientificDropdowns(
    isDark: Boolean,
    scientific: SciEngine
) {
    val p = fl(isDark)
    var trigOpen by remember { mutableStateOf(false) }
    var funcOpen by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxWidth()) {
        HorizontalDivider(color = p.divider)
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box {
                CalcDropdownButton(ui("Trigonometry"), isDark) { trigOpen = true }
                FlFlyout(
                    expanded = trigOpen,
                    onDismiss = { trigOpen = false },
                    isDark = isDark,
                    minWidth = 150.dp,
                    anchorHeight = 36.dp
                ) {
                    listOf(
                        "sin" to "sin", "cos" to "cos", "tan" to "tan",
                        "asin" to "sin⁻¹", "acos" to "cos⁻¹", "atan" to "tan⁻¹"
                    ).forEach { (id, label) ->
                        FlMenuItem(text = label, isDark = isDark) {
                            trigOpen = false
                            scientific.unary(id)
                        }
                    }
                }
            }
            Box {
                CalcDropdownButton(ui("Function"), isDark) { funcOpen = true }
                FlFlyout(
                    expanded = funcOpen,
                    onDismiss = { funcOpen = false },
                    isDark = isDark,
                    minWidth = 150.dp,
                    anchorHeight = 36.dp
                ) {
                    listOf(
                        "abs" to "|x|", "floor" to "⌊x⌋", "ceil" to "⌈x⌉", "rand" to "rand"
                    ).forEach { (id, label) ->
                        FlMenuItem(text = label, isDark = isDark) {
                            funcOpen = false
                            scientific.unary(id)
                        }
                    }
                }
            }
        }
        HorizontalDivider(color = p.divider)
    }
}

@Composable
private fun CalcDropdownButton(label: String, isDark: Boolean, onClick: () -> Unit) {
    val p = fl(isDark)
    Row(
        Modifier
            .height(36.dp)
            .flSubtle(isDark, onClick = onClick)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FlText(label, FlType.Body, p.text, maxLines = 1)
        Icon(FlIcons.ChevronDown, null, tint = p.textSecondary, modifier = Modifier.size(12.dp))
    }
}

@Composable
private fun CalcKeypad(
    rows: List<List<CalcKeyDef>>,
    isDark: Boolean,
    modifier: Modifier,
    onKey: (String) -> Unit
) {
    Column(
        modifier.padding(4.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        rows.forEach { row ->
            Row(
                Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                row.forEach { key ->
                    CalcKey(
                        def = key,
                        isDark = isDark,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        onClick = { onKey(key.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun CalcKey(
    def: CalcKeyDef,
    isDark: Boolean,
    modifier: Modifier,
    onClick: () -> Unit
) {
    val p = fl(isDark)
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val shape = RoundedCornerShape(4.dp)

    val fill = when {
        def.kind == KeyKind.EQUALS -> if (pressed) p.accentPressed else p.accent
        def.active -> if (pressed) p.accentPressed else p.accent
        def.kind == KeyKind.DIGIT -> if (pressed) p.keyDigitPressed else p.keyDigit
        else -> if (pressed) p.keyFuncPressed else p.keyFunc
    }
    val content = when {
        def.kind == KeyKind.EQUALS || def.active -> p.onAccent
        pressed -> p.textSecondary
        else -> p.text
    }

    Box(
        modifier
            .clip(shape)
            .background(fill)
            .then(
                if (def.kind == KeyKind.FUNC || def.kind == KeyKind.DIGIT) {
                    Modifier.border(1.dp, p.keyStroke, shape)
                } else {
                    Modifier
                }
            )
            .clickable(interactionSource = source, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (def.icon != null) {
            Icon(def.icon, def.label, tint = content, modifier = Modifier.size(18.dp))
        } else {
            FlText(
                def.label,
                if (def.kind == KeyKind.DIGIT && def.id.length == 1 && def.id[0].isDigit()) {
                    FlType.Body.copy(fontSize = 20.sp, lineHeight = 26.sp)
                } else {
                    FlType.Body.copy(fontSize = 16.sp, lineHeight = 22.sp)
                },
                content,
                maxLines = 1,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun CalcSidePane(
    isDark: Boolean,
    shared: CalcShared,
    tab: Int,
    onTab: (Int) -> Unit,
    onRecall: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier
) {
    val p = fl(isDark)

    Column(modifier.background(p.layer)) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = 8.dp, end = 4.dp, top = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf(ui("History"), ui("Memory")).forEachIndexed { i, label ->
                val selected = tab == i
                Column(
                    Modifier
                        .flSubtle(isDark) { onTab(i) }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    FlText(
                        label,
                        FlType.BodyStrong,
                        if (selected) p.text else p.textTertiary,
                        maxLines = 1
                    )
                    Spacer(Modifier.height(4.dp))
                    Box(
                        Modifier
                            .size(width = 24.dp, height = 3.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(if (selected) p.accent else Color.Transparent)
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            FlIconButton(
                icon = FluentIcon.Close,
                contentDescription = null,
                isDark = isDark,
                onClick = onClose,
                size = 32.dp,
                iconSize = 14.dp
            )
        }

        if (tab == 0) {
            if (shared.history.isEmpty()) {
                CalcPaneEmpty(ui("There's no history yet"), isDark, Modifier.weight(1f))
            } else {
                LazyColumn(
                    Modifier.weight(1f),
                    contentPadding = PaddingValues(8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    items(shared.history) { (expr, result) ->
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .flSubtle(isDark) { onRecall(result) }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.End
                        ) {
                            FlText(
                                expr,
                                FlType.Caption,
                                p.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            FlText(
                                groupDigits(result),
                                FlType.Subtitle,
                                p.text,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    FlIconButton(
                        icon = FluentIcon.Delete,
                        contentDescription = ui("Clear history"),
                        isDark = isDark,
                        onClick = { shared.clearHistory() }
                    )
                }
            }
        } else {
            if (shared.memory.isEmpty()) {
                CalcPaneEmpty(ui("There's nothing saved in memory"), isDark, Modifier.weight(1f))
            } else {
                LazyColumn(
                    Modifier.weight(1f),
                    contentPadding = PaddingValues(8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    items(shared.memory.size) { index ->
                        val v = shared.memory[index]
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .flSubtle(isDark) { onRecall(formatCalcValue(v)) }
                                .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FlText(
                                groupDigits(formatCalcValue(v)),
                                FlType.Subtitle,
                                p.text,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.End
                            )
                            FlIconButton(
                                icon = FluentIcon.Delete,
                                contentDescription = null,
                                isDark = isDark,
                                onClick = { shared.memoryClearAt(index) },
                                size = 32.dp,
                                iconSize = 14.dp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalcPaneEmpty(text: String, isDark: Boolean, modifier: Modifier) {
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        FlText(text, FlType.Body, fl(isDark).textSecondary, textAlign = TextAlign.Center)
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  CALENDAR — Outlook / Windows 11 style: Day · Week · Month, mini calendar,
//  calendars list, agenda. Responsive from phone to desktop widths.
//    >= 900dp  inline left pane (mini calendar + calendars)
//    >= 1180dp month view also gets a docked agenda pane
//    <  900dp  left pane becomes a slide-in drawer (hamburger)
//    <  600dp  compact: dots in the month grid + agenda below, 2-row command bar
// ─────────────────────────────────────────────────────────────────────────────

data class CalEvent(
    val id: Int,
    val title: String,
    val time: String,
    val endTime: String,
    val color: Color,
    val day: Int,
    val month: Int,   // 0-based (java.util.Calendar.MONTH)
    val year: Int,
    val isAllDay: Boolean = false,
    val location: String = "",
    val calendarId: Int = 0,
    val repeat: CalRepeat = CalRepeat.NONE,
    val reminderMinutes: Int = 15,      // minutes before the start; -1 = no reminder
    val meetingUrl: String = "",        // shows "Join" on the flyout
    val chatUrl: String = ""            // shows "Chat" on the flyout
)

private val CalEvent.date: LocalDate get() = LocalDate.of(year, month + 1, day)

internal data class CalCalendar(
    val id: Int,
    val name: String,
    val color: Color,
    val visible: Boolean = true
)

internal val calendarPalette = listOf(
    Color(0xFF0F6CBD), Color(0xFF8764B8), Color(0xFF107C10), Color(0xFFCA5010),
    Color(0xFFC239B3), Color(0xFF038387), Color(0xFFC42B1C), Color(0xFFB8860B)
)

private enum class CalView { DAY, WEEK, MONTH }

private class CalendarState {
    var selected by mutableStateOf(LocalDate.now())
    var view by mutableStateOf(CalView.MONTH)
    var miniMonth by mutableStateOf(YearMonth.now())
    var paneOpen by mutableStateOf(true)
    var overlayOpen by mutableStateOf(false)
    // Backed by CalendarStore: saved to disk on every change and shared with the calendar flyout.
    var events: List<CalEvent>
        get() = CalendarStore.events
        set(value) { CalendarStore.replaceEvents(value) }
    var calendars: List<CalCalendar>
        get() = CalendarStore.calendars
        set(value) { CalendarStore.replaceCalendars(value) }
    var calendarsExpanded by mutableStateOf(true)

    fun shift(direction: Int) {
        val n = direction.toLong()
        selected = when (view) {
            CalView.DAY -> selected.plusDays(n)
            CalView.WEEK -> selected.plusWeeks(n)
            CalView.MONTH -> selected.plusMonths(n)
        }
    }
}

private class NewEventInput(
    val title: String,
    val startTime: String,
    val endTime: String,
    val isAllDay: Boolean,
    val location: String,
    val calendarId: Int,
    val repeat: CalRepeat,
    val reminderMinutes: Int,
    val meetingUrl: String,
    val chatUrl: String
)

@Immutable
private class CalEnv(
    val isDark: Boolean,
    val locale: Locale,
    val firstDow: DayOfWeek,
    val today: LocalDate,
    val is24: Boolean
) {
    private val timeFmt = DateTimeFormatter.ofPattern(if (is24) "HH:mm" else "h:mm a", locale)
    private val hourFmt = DateTimeFormatter.ofPattern(if (is24) "HH:mm" else "h a", locale)

    fun time(minutes: Int): String =
        java.time.LocalTime.of((minutes / 60) % 24, minutes % 60).format(timeFmt)

    fun hourLabel(hour: Int): String =
        java.time.LocalTime.of(hour % 24, 0).format(hourFmt)

    fun monthYear(ym: YearMonth): String =
        ym.atDay(1).format(DateTimeFormatter.ofPattern("MMMM yyyy", locale))

    fun dowShort(d: DayOfWeek): String =
        d.getDisplayName(java.time.format.TextStyle.SHORT, locale)

    fun longDate(d: LocalDate): String =
        d.format(DateTimeFormatter.ofPattern("EEEE, MMMM d", locale))

    fun rangeTitle(s: LocalDate, e: LocalDate): String {
        val short = DateTimeFormatter.ofPattern("MMM d", locale)
        val full = DateTimeFormatter.ofPattern("MMM d, yyyy", locale)
        return if (s.year == e.year) "${s.format(short)} – ${e.format(full)}"
        else "${s.format(full)} – ${e.format(full)}"
    }
}

private fun weekStart(date: LocalDate, firstDow: DayOfWeek): LocalDate =
    date.minusDays(((date.dayOfWeek.value - firstDow.value + 7) % 7).toLong())

private fun monthWeeks(ym: YearMonth, firstDow: DayOfWeek): List<List<LocalDate>> {
    val first = ym.atDay(1)
    val lead = (first.dayOfWeek.value - firstDow.value + 7) % 7
    val start = first.minusDays(lead.toLong())
    val weeks = (lead + ym.lengthOfMonth() + 6) / 7
    return (0 until weeks).map { w ->
        (0 until 7).map { d -> start.plusDays((w * 7 + d).toLong()) }
    }
}

private val TIME_REGEX = Regex("^\\s*(\\d{1,2})[:.](\\d{2})\\s*$")

internal fun parseMinutes(s: String): Int? {
    val m = TIME_REGEX.matchEntire(s) ?: return null
    val h = m.groupValues[1].toInt()
    val mi = m.groupValues[2].toInt()
    return if (h in 0..23 && mi in 0..59) h * 60 + mi else null
}

private class PlacedEvent(
    val event: CalEvent,
    val startMin: Int,
    val endMin: Int,
    val lane: Int,
    val lanes: Int
)

/** Side-by-side lanes for overlapping timed events. */
private fun placeEvents(list: List<CalEvent>): List<PlacedEvent> {
    val items = list.filter { !it.isAllDay }.map { ev ->
        val s = parseMinutes(ev.time) ?: 540
        var e = parseMinutes(ev.endTime) ?: (s + 60)
        if (e <= s) e = min(s + 60, 1440)
        Triple(ev, s, e)
    }.sortedBy { it.second }

    val result = ArrayList<PlacedEvent>()
    var cluster = ArrayList<Triple<CalEvent, Int, Int>>()
    var clusterEnd = -1

    fun flush() {
        if (cluster.isEmpty()) return
        val laneEnds = ArrayList<Int>()
        val assigned = ArrayList<Int>()
        for (t in cluster) {
            var lane = laneEnds.indexOfFirst { it <= t.second }
            if (lane == -1) {
                laneEnds.add(t.third)
                lane = laneEnds.lastIndex
            } else {
                laneEnds[lane] = t.third
            }
            assigned.add(lane)
        }
        cluster.forEachIndexed { idx, t ->
            result.add(PlacedEvent(t.first, t.second, t.third, assigned[idx], laneEnds.size))
        }
        cluster = ArrayList()
    }

    for (t in items) {
        if (cluster.isNotEmpty() && t.second >= clusterEnd) {
            flush()
            clusterEnd = -1
        }
        cluster.add(t)
        clusterEnd = max(clusterEnd, t.third)
    }
    flush()
    return result
}

@Composable
fun CalendarScreen(isDark: Boolean) {
    val p = fl(isDark)
    val context = LocalContext.current

    val locale = ConfigurationCompat.getLocales(context.resources.configuration).get(0)
        ?: Locale.getDefault()
    val firstDow = remember(locale) { WeekFields.of(locale).firstDayOfWeek }
    val is24 = DateFormat.is24HourFormat(context)
    val today = LocalDate.now()
    val env = remember(isDark, locale, firstDow, today, is24) {
        CalEnv(isDark, locale, firstDow, today, is24)
    }

    val state = remember {
        CalendarStore.init(context)
        CalendarState()
    }
    var showNewEvent by remember { mutableStateOf(false) }
    var showNewCalendar by remember { mutableStateOf(false) }

    LaunchedEffect(state.selected) {
        state.miniMonth = YearMonth.from(state.selected)
    }

    val byDate: Map<LocalDate, List<CalEvent>> = remember(state.events, state.calendars) {
        CalOccurrenceMap(state.events, state.calendars.filter { it.visible }.map { it.id }.toSet())
    }

    fun addEvent(input: NewEventInput) {
        val cal = state.calendars.firstOrNull { it.id == input.calendarId } ?: state.calendars.first()
        val d = state.selected
        state.events = state.events + CalEvent(
            id = (state.events.maxOfOrNull { it.id } ?: 0) + 1,
            title = input.title.trim(),
            time = input.startTime.trim(),
            endTime = input.endTime.trim(),
            color = cal.color,
            day = d.dayOfMonth,
            month = d.monthValue - 1,
            year = d.year,
            isAllDay = input.isAllDay,
            location = input.location.trim(),
            calendarId = cal.id,
            repeat = input.repeat,
            reminderMinutes = input.reminderMinutes,
            meetingUrl = normalizeUrl(input.meetingUrl),
            chatUrl = normalizeUrl(input.chatUrl)
        )
    }

    fun deleteEvent(id: Int) {
        state.events = state.events.filterNot { it.id == id }
    }

    if (showNewEvent) {
        CalNewEventDialog(
            env = env,
            date = state.selected,
            calendars = state.calendars,
            onDismiss = { showNewEvent = false },
            onAdd = {
                addEvent(it)
                showNewEvent = false
            }
        )
    }

    if (showNewCalendar) {
        CalNewCalendarDialog(
            isDark = isDark,
            onDismiss = { showNewCalendar = false },
            onAdd = { name, color ->
                state.calendars = state.calendars +
                    CalCalendar((state.calendars.maxOfOrNull { it.id } ?: 0) + 1, name.trim(), color)
                showNewCalendar = false
            }
        )
    }

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(p.mica)
    ) {
        val w = maxWidth
        val compact = w < 600.dp
        val paneInline = w >= 900.dp && state.paneOpen
        val showHamburger = w < 900.dp || !state.paneOpen
        val agendaPane = w >= 1180.dp && state.view == CalView.MONTH
        val drawerWidth = minOf(300.dp, w * 0.86f)

        val title = when (state.view) {
            CalView.MONTH -> env.monthYear(YearMonth.from(state.selected))
            CalView.WEEK -> {
                val s = weekStart(state.selected, firstDow)
                env.rangeTitle(s, s.plusDays(6))
            }
            CalView.DAY -> env.longDate(state.selected)
        }

        Row(Modifier.fillMaxSize()) {
            if (paneInline) {
                CalSidePane(
                    env = env,
                    state = state,
                    byDate = byDate,
                    onAddCalendar = { showNewCalendar = true },
                    modifier = Modifier
                        .width(268.dp)
                        .fillMaxHeight()
                )
            }

            val layerShape = if (paneInline) RoundedCornerShape(topStart = 8.dp) else RoundedCornerShape(0.dp)

            Row(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(layerShape)
                    .background(p.layer)
                    .border(1.dp, p.layerStroke, layerShape)
            ) {
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    CalCommandBar(
                        env = env,
                        state = state,
                        compact = compact,
                        showMenu = showHamburger || (w >= 900.dp),
                        title = title,
                        onMenu = {
                            if (w >= 900.dp) state.paneOpen = !state.paneOpen else state.overlayOpen = true
                        },
                        onNewEvent = { showNewEvent = true }
                    )
                    HorizontalDivider(color = p.divider)

                    when (state.view) {
                        CalView.MONTH -> if (compact) {
                            CalMonthCompact(
                                env = env,
                                state = state,
                                byDate = byDate,
                                onNewEvent = { showNewEvent = true },
                                onDelete = { deleteEvent(it) },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                            )
                        } else {
                            CalMonthWide(
                                env = env,
                                state = state,
                                byDate = byDate,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                            )
                        }

                        CalView.WEEK -> {
                            val start = weekStart(state.selected, firstDow)
                            CalTimeGrid(
                                env = env,
                                state = state,
                                byDate = byDate,
                                days = (0..6).map { start.plusDays(it.toLong()) },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                            )
                        }

                        CalView.DAY -> CalTimeGrid(
                            env = env,
                            state = state,
                            byDate = byDate,
                            days = listOf(state.selected),
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        )
                    }
                }

                if (agendaPane) {
                    Box(
                        Modifier
                            .width(1.dp)
                            .fillMaxHeight()
                            .background(p.divider)
                    )
                    CalAgenda(
                        env = env,
                        date = state.selected,
                        events = byDate[state.selected].orEmpty(),
                        onNewEvent = { showNewEvent = true },
                        onDelete = { deleteEvent(it) },
                        modifier = Modifier
                            .width(300.dp)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                    )
                }
            }
        }

        // Drawer for the left pane on narrower windows
        AnimatedVisibility(
            visible = state.overlayOpen && w < 900.dp,
            enter = fadeIn(tween(150)),
            exit = fadeOut(tween(150)),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(p.scrim)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { state.overlayOpen = false }
            )
        }

        AnimatedVisibility(
            visible = state.overlayOpen && w < 900.dp,
            enter = slideInHorizontally(tween(200)) { AppDirection.sign * -it },
            exit = slideOutHorizontally(tween(160)) { AppDirection.sign * -it },
            modifier = Modifier.align(Alignment.CenterStart)
        ) {
            Column(
                Modifier
                    .width(drawerWidth)
                    .fillMaxHeight()
                    .shadow(16.dp)
                    .background(p.flyout)
            ) {
                FlIconButton(
                    icon = FlIcons.Menu,
                    contentDescription = null,
                    isDark = isDark,
                    onClick = { state.overlayOpen = false },
                    size = 40.dp,
                    modifier = Modifier.padding(start = 4.dp, top = 6.dp)
                )
                CalSidePane(
                    env = env,
                    state = state,
                    byDate = byDate,
                    onAddCalendar = {
                        state.overlayOpen = false
                        showNewCalendar = true
                    },
                    onPicked = { state.overlayOpen = false },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun CalCommandBar(
    env: CalEnv,
    state: CalendarState,
    compact: Boolean,
    showMenu: Boolean,
    title: String,
    onMenu: () -> Unit,
    onNewEvent: () -> Unit
) {
    val p = fl(env.isDark)

    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (showMenu) {
                FlIconButton(
                    icon = FlIcons.Menu,
                    contentDescription = ui("Calendars"),
                    isDark = env.isDark,
                    onClick = onMenu
                )
            }

            if (!compact) {
                FlButton(
                    text = ui("Today"),
                    isDark = env.isDark,
                    icon = FlIcons.Today,
                    onClick = { state.selected = env.today }
                )
                FlIconButton(
                    icon = FluentIcon.ChevronLeft,
                    contentDescription = null,
                    isDark = env.isDark,
                    onClick = { state.shift(-1) }
                )
                FlIconButton(
                    icon = FluentIcon.ChevronRight,
                    contentDescription = null,
                    isDark = env.isDark,
                    onClick = { state.shift(1) }
                )
                FlText(
                    title,
                    FlType.Subtitle,
                    p.text,
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 8.dp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                CalViewSwitcher(env, state, fill = false, modifier = Modifier)
                Spacer(Modifier.width(8.dp))
                FlButton(
                    text = ui("New event"),
                    isDark = env.isDark,
                    icon = FlIcons.Add,
                    accent = true,
                    onClick = onNewEvent
                )
            } else {
                FlText(
                    title,
                    FlType.Subtitle,
                    p.text,
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 4.dp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                FlIconButton(
                    icon = FlIcons.Today,
                    contentDescription = ui("Today"),
                    isDark = env.isDark,
                    onClick = { state.selected = env.today }
                )
                FlIconButton(
                    icon = FluentIcon.ChevronLeft,
                    contentDescription = null,
                    isDark = env.isDark,
                    onClick = { state.shift(-1) }
                )
                FlIconButton(
                    icon = FluentIcon.ChevronRight,
                    contentDescription = null,
                    isDark = env.isDark,
                    onClick = { state.shift(1) }
                )
            }
        }

        if (compact) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 12.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CalViewSwitcher(env, state, fill = true, modifier = Modifier.weight(1f))
                FlButton(
                    text = null,
                    isDark = env.isDark,
                    icon = FlIcons.Add,
                    accent = true,
                    onClick = onNewEvent
                )
            }
        }
    }
}

@Composable
private fun CalViewSwitcher(
    env: CalEnv,
    state: CalendarState,
    fill: Boolean,
    modifier: Modifier
) {
    val p = fl(env.isDark)
    val shape = RoundedCornerShape(4.dp)

    Row(
        modifier
            .height(32.dp)
            .clip(shape)
            .border(1.dp, p.controlStroke, shape)
            .padding(2.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        listOf(
            CalView.DAY to ui("Day"),
            CalView.WEEK to ui("Week"),
            CalView.MONTH to ui("Month")
        ).forEach { (view, label) ->
            val active = state.view == view
            Box(
                (if (fill) Modifier.weight(1f) else Modifier.widthIn(min = 60.dp))
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(3.dp))
                    .background(if (active) p.accent.copy(alpha = 0.18f) else Color.Transparent)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { state.view = view }
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                FlText(
                    label,
                    if (active) FlType.BodyStrong else FlType.Body,
                    p.text,
                    maxLines = 1
                )
            }
        }
    }
}

// ── Left pane: mini calendar + calendars ─────────────────────────────────────

@Composable
private fun CalSidePane(
    env: CalEnv,
    state: CalendarState,
    byDate: Map<LocalDate, List<CalEvent>>,
    onAddCalendar: () -> Unit,
    modifier: Modifier,
    onPicked: () -> Unit = {}
) {
    val p = fl(env.isDark)

    Column(
        modifier
            .verticalScroll(rememberScrollState())
            .padding(top = 8.dp, bottom = 16.dp)
    ) {
        CalMiniCalendar(env, state, byDate, onPicked)

        HorizontalDivider(
            color = p.divider,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
        )

        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp)
                .height(36.dp)
                .flSubtle(env.isDark) { onAddCalendar() }
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(FlIcons.Add, null, tint = p.accent, modifier = Modifier.size(16.dp))
            FlText(ui("Add calendar"), FlType.Body, p.text)
        }

        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp)
                .height(36.dp)
                .flSubtle(env.isDark) { state.calendarsExpanded = !state.calendarsExpanded }
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                if (state.calendarsExpanded) FlIcons.ChevronDown else FluentIcon.ChevronRight,
                null,
                tint = p.textSecondary,
                modifier = Modifier.size(16.dp)
            )
            FlText(ui("My calendars"), FlType.BodyStrong, p.text)
        }

        if (state.calendarsExpanded) {
            state.calendars.forEach { cal ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp)
                        .height(36.dp)
                        .flSubtle(env.isDark) {
                            state.calendars = state.calendars.map {
                                if (it.id == cal.id) it.copy(visible = !it.visible) else it
                            }
                        }
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(if (cal.visible) cal.color else Color.Transparent)
                            .border(1.5.dp, cal.color, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (cal.visible) {
                            Icon(
                                FluentIcon.Checkmark,
                                null,
                                tint = Color.White,
                                modifier = Modifier.size(11.dp)
                            )
                        }
                    }
                    FlText(
                        cal.name,
                        FlType.Body,
                        p.text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun CalMiniCalendar(
    env: CalEnv,
    state: CalendarState,
    byDate: Map<LocalDate, List<CalEvent>>,
    onPicked: () -> Unit
) {
    val p = fl(env.isDark)
    val weeks = remember(state.miniMonth, env.firstDow) { monthWeeks(state.miniMonth, env.firstDow) }

    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FlText(
                env.monthYear(state.miniMonth),
                FlType.BodyStrong,
                p.text,
                modifier = Modifier.weight(1f),
                maxLines = 1
            )
            FlIconButton(
                icon = FlIcons.ChevronUp,
                contentDescription = null,
                isDark = env.isDark,
                size = 30.dp,
                iconSize = 16.dp,
                onClick = { state.miniMonth = state.miniMonth.minusMonths(1) }
            )
            FlIconButton(
                icon = FlIcons.ChevronDown,
                contentDescription = null,
                isDark = env.isDark,
                size = 30.dp,
                iconSize = 16.dp,
                onClick = { state.miniMonth = state.miniMonth.plusMonths(1) }
            )
        }

        Spacer(Modifier.height(4.dp))

        Row(Modifier.fillMaxWidth()) {
            (0..6).forEach { i ->
                Box(
                    Modifier
                        .weight(1f)
                        .height(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    FlText(
                        env.dowShort(env.firstDow.plus(i.toLong())).take(2),
                        FlType.Caption,
                        p.textSecondary,
                        maxLines = 1
                    )
                }
            }
        }

        weeks.forEach { week ->
            val weekHighlight = state.view == CalView.WEEK && week.contains(state.selected)
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(34.dp)
                    .then(
                        if (weekHighlight) {
                            Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(p.accent.copy(alpha = 0.16f))
                        } else {
                            Modifier
                        }
                    )
            ) {
                week.forEach { d ->
                    val isToday = d == env.today
                    val isSelected = d == state.selected && state.view != CalView.WEEK
                    val inMonth = YearMonth.from(d) == state.miniMonth
                    val hasEvents = byDate[d].orEmpty().isNotEmpty()

                    Box(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                state.selected = d
                                onPicked()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            Modifier
                                .size(28.dp)
                                .clip(if (isToday) CircleShape else RoundedCornerShape(4.dp))
                                .background(if (isToday) p.accent else Color.Transparent)
                                .then(
                                    if (isSelected && !isToday) {
                                        Modifier.border(1.5.dp, p.accent, RoundedCornerShape(4.dp))
                                    } else {
                                        Modifier
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            FlText(
                                d.dayOfMonth.toString(),
                                if (isToday) FlType.BodyStrong.copy(fontSize = 12.sp) else FlType.Caption,
                                when {
                                    isToday -> p.onAccent
                                    inMonth -> p.text
                                    else -> p.textTertiary
                                },
                                maxLines = 1
                            )
                        }
                        if (hasEvents && !isToday) {
                            Box(
                                Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = 1.dp)
                                    .size(4.dp)
                                    .clip(CircleShape)
                                    .background(p.accent)
                            )
                        }
                    }
                }
            }
        }
    }
}

// ── Month view ───────────────────────────────────────────────────────────────

@Composable
private fun CalMonthWide(
    env: CalEnv,
    state: CalendarState,
    byDate: Map<LocalDate, List<CalEvent>>,
    modifier: Modifier
) {
    val p = fl(env.isDark)
    val month = YearMonth.from(state.selected)
    val weeks = remember(month, env.firstDow) { monthWeeks(month, env.firstDow) }

    Column(modifier) {
        Row(
            Modifier
                .fillMaxWidth()
                .height(28.dp)
        ) {
            (0..6).forEach { i ->
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(start = 8.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    FlText(
                        env.dowShort(env.firstDow.plus(i.toLong())),
                        FlType.Caption,
                        p.textSecondary,
                        maxLines = 1
                    )
                }
            }
        }
        HorizontalDivider(color = p.divider)

        BoxWithConstraints(
            Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            val cellHeight = maxHeight / weeks.size
            val capacity = ((cellHeight - 30.dp) / 20.dp).toInt().coerceAtLeast(0)

            Column(Modifier.fillMaxSize()) {
                weeks.forEach { week ->
                    Row(
                        Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        week.forEach { d ->
                            CalMonthCell(
                                env = env,
                                state = state,
                                date = d,
                                month = month,
                                events = byDate[d].orEmpty(),
                                capacity = capacity,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalMonthCell(
    env: CalEnv,
    state: CalendarState,
    date: LocalDate,
    month: YearMonth,
    events: List<CalEvent>,
    capacity: Int,
    modifier: Modifier
) {
    val p = fl(env.isDark)
    val isToday = date == env.today
    val isSelected = date == state.selected
    val inMonth = YearMonth.from(date) == month

    Column(
        modifier
            .background(
                when {
                    isToday -> p.accent.copy(alpha = 0.07f)
                    !inMonth -> p.offMonth
                    else -> Color.Transparent
                }
            )
            .border(0.5.dp, p.divider)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { state.selected = date }
            .clipToBounds()
            .padding(4.dp)
    ) {
        Box(
            Modifier
                .height(24.dp)
                .widthIn(min = 24.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(
                    when {
                        isToday -> p.accent
                        isSelected -> p.accent.copy(alpha = 0.18f)
                        else -> Color.Transparent
                    }
                )
                .padding(horizontal = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            FlText(
                if (date.dayOfMonth == 1) "${date.dayOfMonth} ${date.month.getDisplayName(java.time.format.TextStyle.SHORT, env.locale)}"
                else date.dayOfMonth.toString(),
                if (isToday || isSelected) FlType.BodyStrong.copy(fontSize = 12.sp) else FlType.Caption,
                when {
                    isToday -> p.onAccent
                    inMonth -> p.text
                    else -> p.textTertiary
                },
                maxLines = 1
            )
        }

        Spacer(Modifier.height(2.dp))

        val shown = if (events.size > capacity && capacity > 0) events.take(capacity - 1) else events.take(capacity)
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            shown.forEach { ev -> CalEventChip(env, ev) }
            val more = events.size - shown.size
            if (more > 0) {
                FlText(
                    "+$more " + ui("more"),
                    FlType.Caption,
                    p.textSecondary,
                    modifier = Modifier.padding(start = 4.dp),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun CalEventChip(env: CalEnv, ev: CalEvent) {
    val p = fl(env.isDark)
    Box(
        Modifier
            .fillMaxWidth()
            .height(18.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(ev.color.copy(alpha = if (env.isDark) 0.32f else 0.20f))
            .drawBehind {
                drawRect(color = ev.color, topLeft = Offset.Zero, size = Size(3.dp.toPx(), size.height))
            }
            .padding(start = 7.dp, end = 4.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        FlText(
            ev.title,
            FlType.Caption.copy(fontSize = 11.sp, lineHeight = 14.sp),
            p.text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun CalMonthCompact(
    env: CalEnv,
    state: CalendarState,
    byDate: Map<LocalDate, List<CalEvent>>,
    onNewEvent: () -> Unit,
    onDelete: (Int) -> Unit,
    modifier: Modifier
) {
    val p = fl(env.isDark)
    val month = YearMonth.from(state.selected)
    val weeks = remember(month, env.firstDow) { monthWeeks(month, env.firstDow) }

    Column(
        modifier.verticalScroll(rememberScrollState())
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp)
                .height(28.dp)
        ) {
            (0..6).forEach { i ->
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.Center
                ) {
                    FlText(
                        env.dowShort(env.firstDow.plus(i.toLong())),
                        FlType.Caption,
                        p.textSecondary,
                        maxLines = 1
                    )
                }
            }
        }

        weeks.forEach { week ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .padding(horizontal = 4.dp)
            ) {
                week.forEach { d ->
                    val isToday = d == env.today
                    val isSelected = d == state.selected
                    val inMonth = YearMonth.from(d) == month
                    val dots = byDate[d].orEmpty().take(3).map { it.color }

                    Column(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { state.selected = d },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        isToday -> p.accent
                                        isSelected -> p.accent.copy(alpha = 0.18f)
                                        else -> Color.Transparent
                                    }
                                )
                                .then(
                                    if (isSelected && !isToday) {
                                        Modifier.border(1.5.dp, p.accent, CircleShape)
                                    } else {
                                        Modifier
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            FlText(
                                d.dayOfMonth.toString(),
                                if (isToday || isSelected) FlType.BodyStrong else FlType.Body,
                                when {
                                    isToday -> p.onAccent
                                    inMonth -> p.text
                                    else -> p.textTertiary
                                },
                                maxLines = 1
                            )
                        }
                        Row(
                            Modifier.height(6.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            dots.forEach { c ->
                                Box(
                                    Modifier
                                        .size(4.dp)
                                        .clip(CircleShape)
                                        .background(c)
                                )
                            }
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = p.divider, modifier = Modifier.padding(top = 4.dp))

        CalAgenda(
            env = env,
            date = state.selected,
            events = byDate[state.selected].orEmpty(),
            onNewEvent = onNewEvent,
            onDelete = onDelete,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 220.dp)
        )
    }
}

// ── Agenda (selected day) ────────────────────────────────────────────────────

@Composable
private fun CalAgenda(
    env: CalEnv,
    date: LocalDate,
    events: List<CalEvent>,
    onNewEvent: () -> Unit,
    onDelete: (Int) -> Unit,
    modifier: Modifier
) {
    val p = fl(env.isDark)
    val shape = RoundedCornerShape(4.dp)

    Column(
        modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        FlText(
            env.longDate(date),
            FlType.Subtitle,
            p.text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        // Like the Windows flyout: "Add an event or reminder"
        Row(
            Modifier
                .fillMaxWidth()
                .height(36.dp)
                .clip(shape)
                .border(1.dp, p.controlStrongStroke.copy(alpha = 0.5f), shape)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onNewEvent
                )
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FlText(ui("Add an event or reminder"), FlType.Body, p.textTertiary, maxLines = 1)
        }

        if (events.isEmpty()) {
            FlText(ui("No events"), FlType.Body, p.textSecondary)
        } else {
            events.forEach { ev ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
                        .clip(shape)
                        .background(p.card)
                        .border(1.dp, p.cardStroke, shape),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier
                            .width(4.dp)
                            .fillMaxHeight()
                            .background(ev.color)
                    )
                    Column(
                        Modifier
                            .width(76.dp)
                            .padding(start = 10.dp, top = 8.dp, bottom = 8.dp)
                    ) {
                        if (ev.isAllDay) {
                            FlText(ui("All day"), FlType.Caption, p.text, maxLines = 1)
                        } else {
                            val s = parseMinutes(ev.time)
                            val e = parseMinutes(ev.endTime)
                            FlText(if (s != null) env.time(s) else ev.time, FlType.Caption, p.text, maxLines = 1)
                            FlText(
                                if (e != null) env.time(e) else ev.endTime,
                                FlType.Caption,
                                p.textTertiary,
                                maxLines = 1
                            )
                        }
                    }
                    Column(
                        Modifier
                            .weight(1f)
                            .padding(vertical = 8.dp)
                    ) {
                        FlText(
                            ev.title,
                            FlType.BodyStrong,
                            p.text,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (ev.location.isNotEmpty()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    FluentIcon.Location,
                                    null,
                                    tint = p.textTertiary,
                                    modifier = Modifier.size(11.dp)
                                )
                                FlText(
                                    ev.location,
                                    FlType.Caption,
                                    p.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    FlIconButton(
                        icon = FluentIcon.Delete,
                        contentDescription = ui("Delete event"),
                        isDark = env.isDark,
                        tint = p.textSecondary,
                        size = 32.dp,
                        iconSize = 14.dp,
                        onClick = { onDelete(ev.id) },
                        modifier = Modifier.padding(end = 4.dp)
                    )
                }
            }
        }
    }
}

// ── Day / Week time grid ─────────────────────────────────────────────────────

@Composable
private fun CalTimeGrid(
    env: CalEnv,
    state: CalendarState,
    byDate: Map<LocalDate, List<CalEvent>>,
    days: List<LocalDate>,
    modifier: Modifier
) {
    val p = fl(env.isDark)
    val hourHeight = 56.dp
    val gutter = 56.dp
    val verticalScroll = rememberScrollState()
    val horizontalScroll = rememberScrollState()
    val density = LocalDensity.current

    LaunchedEffect(days.size) {
        verticalScroll.scrollTo(with(density) { (hourHeight * 7).roundToPx() })
    }

    BoxWithConstraints(modifier) {
        val viewWidth = maxWidth
        val columnWidth = ((viewWidth - gutter) / days.size).coerceAtLeast(96.dp)
        val contentWidth = maxOf(gutter + columnWidth * days.size, viewWidth)
        val hasAllDay = days.any { d -> byDate[d].orEmpty().any { it.isAllDay } }

        Box(
            Modifier
                .fillMaxSize()
                .horizontalScroll(horizontalScroll)
        ) {
            Column(
                Modifier
                    .width(contentWidth)
                    .fillMaxHeight()
            ) {
                // Day headers
                Row(
                    Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                ) {
                    Spacer(Modifier.width(gutter))
                    days.forEach { d ->
                        val isToday = d == env.today
                        Column(
                            Modifier
                                .width(columnWidth)
                                .fillMaxHeight()
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) {
                                    state.selected = d
                                    state.view = CalView.DAY
                                },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            FlText(
                                env.dowShort(d.dayOfWeek),
                                FlType.Caption,
                                if (isToday) p.accent else p.textSecondary,
                                maxLines = 1
                            )
                            Box(
                                Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(if (isToday) p.accent else Color.Transparent),
                                contentAlignment = Alignment.Center
                            ) {
                                FlText(
                                    d.dayOfMonth.toString(),
                                    FlType.BodyStrong,
                                    if (isToday) p.onAccent else p.text,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                if (hasAllDay) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 28.dp)
                    ) {
                        Box(
                            Modifier
                                .width(gutter)
                                .padding(top = 6.dp, end = 8.dp),
                            contentAlignment = Alignment.TopEnd
                        ) {
                            FlText(ui("All day"), FlType.Caption, p.textTertiary, maxLines = 1)
                        }
                        days.forEach { d ->
                            Column(
                                Modifier
                                    .width(columnWidth)
                                    .padding(2.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                byDate[d].orEmpty().filter { it.isAllDay }.forEach { ev ->
                                    CalEventChip(env, ev)
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = p.divider)

                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(verticalScroll)
                ) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .height(hourHeight * 24)
                    ) {
                        Box(
                            Modifier
                                .width(gutter)
                                .fillMaxHeight()
                        ) {
                            (1..23).forEach { h ->
                                FlText(
                                    env.hourLabel(h),
                                    FlType.Caption,
                                    p.textTertiary,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .offset(y = hourHeight * h - 8.dp)
                                        .padding(end = 8.dp),
                                    maxLines = 1
                                )
                            }
                        }

                        days.forEach { d ->
                            CalTimeColumn(
                                env = env,
                                state = state,
                                date = d,
                                events = byDate[d].orEmpty(),
                                columnWidth = columnWidth,
                                hourHeight = hourHeight
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalTimeColumn(
    env: CalEnv,
    state: CalendarState,
    date: LocalDate,
    events: List<CalEvent>,
    columnWidth: Dp,
    hourHeight: Dp
) {
    val p = fl(env.isDark)
    val placed = remember(events) { placeEvents(events) }
    val isToday = date == env.today
    val lineColor = p.divider

    Box(
        Modifier
            .width(columnWidth)
            .fillMaxHeight()
            .background(if (isToday) p.accent.copy(alpha = 0.05f) else Color.Transparent)
            .drawBehind {
                val step = hourHeight.toPx()
                for (h in 1..23) {
                    drawRect(
                        color = lineColor,
                        topLeft = Offset(0f, step * h),
                        size = Size(size.width, 1f)
                    )
                }
                drawRect(color = lineColor, topLeft = Offset.Zero, size = Size(1f, size.height))
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { state.selected = date }
    ) {
        placed.forEach { pe ->
            val top = hourHeight * (pe.startMin / 60f)
            val height = hourHeight * (max(pe.endMin - pe.startMin, 30) / 60f)
            val laneWidth = (columnWidth - 6.dp) / pe.lanes

            Column(
                Modifier
                    .offset(x = 3.dp + laneWidth * pe.lane, y = top)
                    .width(laneWidth - 2.dp)
                    .height(height - 2.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(pe.event.color.copy(alpha = if (env.isDark) 0.34f else 0.22f))
                    .drawBehind {
                        drawRect(
                            color = pe.event.color,
                            topLeft = Offset.Zero,
                            size = Size(3.dp.toPx(), size.height)
                        )
                    }
                    .padding(start = 8.dp, end = 4.dp, top = 3.dp, bottom = 2.dp)
            ) {
                FlText(
                    pe.event.title,
                    FlType.BodyStrong.copy(fontSize = 12.sp, lineHeight = 16.sp),
                    p.text,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (height >= 44.dp) {
                    FlText(
                        env.time(pe.startMin) + " – " + env.time(pe.endMin),
                        FlType.Caption.copy(fontSize = 11.sp, lineHeight = 14.sp),
                        p.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (height >= 62.dp && pe.event.location.isNotEmpty()) {
                    FlText(
                        pe.event.location,
                        FlType.Caption.copy(fontSize = 11.sp, lineHeight = 14.sp),
                        p.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        if (isToday) {
            val now = java.time.LocalTime.now()
            val nowMinutes = now.hour * 60 + now.minute
            Box(
                Modifier
                    .offset(y = hourHeight * (nowMinutes / 60f) - 1.dp)
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(p.accent)
            )
            Box(
                Modifier
                    .offset(x = (-4).dp, y = hourHeight * (nowMinutes / 60f) - 4.dp)
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(p.accent)
            )
        }
    }
}

// ── Dialogs ──────────────────────────────────────────────────────────────────

@Composable
private fun CalNewEventDialog(
    env: CalEnv,
    date: LocalDate,
    calendars: List<CalCalendar>,
    onDismiss: () -> Unit,
    onAdd: (NewEventInput) -> Unit
) {
    val p = fl(env.isDark)
    var title by remember { mutableStateOf("") }
    var start by remember { mutableStateOf("09:00") }
    var end by remember { mutableStateOf("10:00") }
    var allDay by remember { mutableStateOf(false) }
    var location by remember { mutableStateOf("") }
    var calendarId by remember { mutableStateOf(calendars.first().id) }
    var repeat by remember { mutableStateOf(CalRepeat.NONE) }
    var reminderOn by remember { mutableStateOf(true) }
    var reminderMinutes by remember { mutableStateOf(15) }
    var meetingUrl by remember { mutableStateOf("") }
    var chatUrl by remember { mutableStateOf("") }

    val startMinutes = parseMinutes(start)
    val endMinutes = parseMinutes(end)
    val timesValid = allDay || (startMinutes != null && endMinutes != null && endMinutes > startMinutes)

    FlDialog(
        isDark = env.isDark,
        title = ui("New event"),
        primaryText = ui("Save"),
        secondaryText = ui("Cancel"),
        primaryEnabled = title.isNotBlank() && timesValid,
        onPrimary = {
            onAdd(
                NewEventInput(
                    title, start, end, allDay, location, calendarId,
                    repeat, if (reminderOn) reminderMinutes else -1, meetingUrl, chatUrl
                )
            )
        },
        onDismiss = onDismiss
    ) {
        FlText(env.longDate(date), FlType.Caption, p.textTertiary)

        FlTextBox(
            value = title,
            onValueChange = { title = it },
            placeholder = ui("Add a title"),
            isDark = env.isDark,
            modifier = Modifier.fillMaxWidth()
        )

        if (calendars.size > 1) {
            Row(
                Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                calendars.forEach { cal ->
                    val selected = cal.id == calendarId
                    val chipShape = RoundedCornerShape(16.dp)
                    Row(
                        Modifier
                            .clip(chipShape)
                            .border(1.dp, if (selected) p.accent else p.controlStroke, chipShape)
                            .background(if (selected) p.accent.copy(alpha = 0.14f) else Color.Transparent)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { calendarId = cal.id }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(cal.color)
                        )
                        FlText(cal.name, FlType.Caption, p.text, maxLines = 1)
                    }
                }
            }
        }

        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FlText(ui("All day"), FlType.Body, p.text, modifier = Modifier.weight(1f))
            FlToggle(checked = allDay, onCheckedChange = { allDay = it }, isDark = env.isDark)
        }

        if (!allDay) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(
                    Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    FlText(ui("Start") + " (HH:mm)", FlType.Caption, p.textSecondary)
                    FlTextBox(
                        value = start,
                        onValueChange = { start = it },
                        placeholder = "09:00",
                        isDark = env.isDark,
                        invalid = startMinutes == null,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Column(
                    Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    FlText(ui("End") + " (HH:mm)", FlType.Caption, p.textSecondary)
                    FlTextBox(
                        value = end,
                        onValueChange = { end = it },
                        placeholder = "10:00",
                        isDark = env.isDark,
                        invalid = endMinutes == null || (startMinutes != null && endMinutes <= startMinutes),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            if (!timesValid) {
                FlText(
                    ui("Use HH:mm — the end must be after the start"),
                    FlType.Caption,
                    p.critical
                )
            }
        }

        FlTextBox(
            value = location,
            onValueChange = { location = it },
            placeholder = ui("Add a location"),
            isDark = env.isDark,
            modifier = Modifier.fillMaxWidth()
        )

        // Repeat
        FlText(ui("Repeat"), FlType.Caption, p.textSecondary)
        CalChoiceRow(
            options = CalRepeat.values().map { it to ui(it.label) },
            selected = repeat,
            isDark = env.isDark,
            onSelect = { repeat = it }
        )

        // Reminder (turns into a notification before the event starts)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            FlText(ui("Reminder"), FlType.Body, p.text, modifier = Modifier.weight(1f))
            FlToggle(checked = reminderOn, onCheckedChange = { reminderOn = it }, isDark = env.isDark)
        }
        if (reminderOn && !allDay) {
            CalChoiceRow(
                options = listOf(5, 10, 15, 30, 60).map { it to (if (it == 60) "1 hr" else "$it min") + " " + ui("before") },
                selected = reminderMinutes,
                isDark = env.isDark,
                onSelect = { reminderMinutes = it }
            )
        }

        // Online meeting (shows Join / Chat on the calendar flyout)
        FlTextBox(
            value = meetingUrl,
            onValueChange = { meetingUrl = it },
            placeholder = ui("Meeting link (optional)"),
            isDark = env.isDark,
            modifier = Modifier.fillMaxWidth()
        )
        FlTextBox(
            value = chatUrl,
            onValueChange = { chatUrl = it },
            placeholder = ui("Chat link (optional)"),
            isDark = env.isDark,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/** A row of pill choices (same look as the calendar chips in this dialog). */
@Composable
private fun <T> CalChoiceRow(
    options: List<Pair<T, String>>,
    selected: T,
    isDark: Boolean,
    onSelect: (T) -> Unit
) {
    val p = fl(isDark)
    Row(
        Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        options.forEach { (value, label) ->
            val isSelected = value == selected
            val chipShape = RoundedCornerShape(16.dp)
            Box(
                Modifier
                    .clip(chipShape)
                    .border(1.dp, if (isSelected) p.accent else p.controlStroke, chipShape)
                    .background(if (isSelected) p.accent.copy(alpha = 0.14f) else Color.Transparent)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { onSelect(value) }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                FlText(label, FlType.Caption, p.text, maxLines = 1)
            }
        }
    }
}

@Composable
private fun CalNewCalendarDialog(
    isDark: Boolean,
    onDismiss: () -> Unit,
    onAdd: (String, Color) -> Unit
) {
    val p = fl(isDark)
    var name by remember { mutableStateOf("") }
    var color by remember { mutableStateOf(calendarPalette[1]) }

    FlDialog(
        isDark = isDark,
        title = ui("Add calendar"),
        primaryText = ui("Save"),
        secondaryText = ui("Cancel"),
        primaryEnabled = name.isNotBlank(),
        onPrimary = { onAdd(name, color) },
        onDismiss = onDismiss
    ) {
        FlTextBox(
            value = name,
            onValueChange = { name = it },
            placeholder = ui("Calendar name"),
            isDark = isDark,
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            calendarPalette.forEach { c ->
                val selected = c == color
                Box(
                    Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .then(if (selected) Modifier.border(2.dp, p.text, CircleShape) else Modifier)
                        .padding(3.dp)
                        .clip(CircleShape)
                        .background(c)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { color = c },
                    contentAlignment = Alignment.Center
                ) {
                    if (selected) {
                        Icon(FluentIcon.Checkmark, null, tint = Color.White, modifier = Modifier.size(12.dp))
                    }
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Shared formatting helper (kept for any external references)
// ─────────────────────────────────────────────────────────────────────────────
fun formatResult(value: Double): String = formatCalcValue(value)
