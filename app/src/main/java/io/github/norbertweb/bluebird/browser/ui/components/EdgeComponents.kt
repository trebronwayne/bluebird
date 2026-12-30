package io.github.norbertweb.bluebird.browser.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import io.github.norbertweb.bluebird.i18n.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import io.github.norbertweb.bluebird.browser.ui.theme.EdgeColors
import io.github.norbertweb.bluebird.ui.theme.LocalBluebirdFontFamily

/** Text in Bluebird's Windows font. */
@Composable
fun EdgeText(
    text: String,
    color: Color,
    modifier: Modifier = Modifier,
    size: TextUnit = 12.sp,
    weight: FontWeight = FontWeight.Normal,
    maxLines: Int = 1
) = Text(
    text, modifier = modifier, color = color, fontSize = size, fontWeight = weight,
    maxLines = maxLines, overflow = TextOverflow.Ellipsis, fontFamily = LocalBluebirdFontFamily.current
)

/** Rounded-square toolbar button with Edge's soft hover/press fill. */
@Composable
fun EdgeButton(
    size: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier.size(size).clip(RoundedCornerShape(6.dp)).clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
        content = content
    )
}

@Composable
fun EdgeIconButton(
    icon: ImageVector,
    description: String?,
    colors: EdgeColors,
    size: Dp,
    iconSize: Dp,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tint: Color = colors.icon,
    onClick: () -> Unit
) = EdgeButton(size, onClick, modifier, enabled) {
    FluentIcon(icon, description, tint = if (enabled) tint else tint.copy(alpha = .35f), modifier = Modifier.size(iconSize))
}

/** Icons Fluent's gateway doesn't expose, drawn directly so no new icon dependency is needed. */
enum class EdgeGlyph { DOTS_HORIZONTAL, APPS_GRID, MIC, LENS, HOME, TABS }

@Composable
fun EdgeGlyphIcon(glyph: EdgeGlyph, tint: Color, size: Dp = 18.dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width
        val sw = w * 0.085f
        when (glyph) {
            EdgeGlyph.DOTS_HORIZONTAL -> listOf(.2f, .5f, .8f).forEach {
                drawCircle(tint, radius = w * 0.075f, center = Offset(w * it, w * .5f))
            }
            EdgeGlyph.APPS_GRID -> for (r in 0..2) for (c in 0..2) {
                drawCircle(tint, radius = w * 0.075f, center = Offset(w * (.2f + .3f * c), w * (.2f + .3f * r)))
            }
            EdgeGlyph.MIC -> {
                drawRoundRect(tint, Offset(w * .36f, w * .10f), Size(w * .28f, w * .46f), androidx.compose.ui.geometry.CornerRadius(w * .14f), style = Stroke(sw))
                drawArc(tint, 0f, 180f, false, Offset(w * .24f, w * .30f), Size(w * .52f, w * .42f), style = Stroke(sw, cap = StrokeCap.Round))
                drawLine(tint, Offset(w * .5f, w * .72f), Offset(w * .5f, w * .88f), sw, StrokeCap.Round)
            }
            EdgeGlyph.LENS -> {   // "visual search" corners + dot
                val a = w * .18f; val b = w * .82f; val l = w * .22f
                for ((x, y, dx, dy) in listOf(listOf(a, a, 1f, 1f), listOf(b, a, -1f, 1f), listOf(a, b, 1f, -1f), listOf(b, b, -1f, -1f))) {
                    drawLine(tint, Offset(x, y), Offset(x + dx * l, y), sw, StrokeCap.Round)
                    drawLine(tint, Offset(x, y), Offset(x, y + dy * l), sw, StrokeCap.Round)
                }
                drawCircle(tint, radius = w * .12f, center = Offset(w * .5f, w * .5f), style = Stroke(sw))
            }
            EdgeGlyph.HOME -> {
                val p = androidx.compose.ui.graphics.Path().apply {
                    moveTo(w * .14f, w * .48f); lineTo(w * .5f, w * .16f); lineTo(w * .86f, w * .48f)
                    moveTo(w * .24f, w * .42f); lineTo(w * .24f, w * .84f); lineTo(w * .76f, w * .84f); lineTo(w * .76f, w * .42f)
                }
                drawPath(p, tint, style = Stroke(sw, cap = StrokeCap.Round))
            }
            EdgeGlyph.TABS -> {
                drawRoundRect(tint, Offset(w * .14f, w * .22f), Size(w * .72f, w * .56f), androidx.compose.ui.geometry.CornerRadius(w * .1f), style = Stroke(sw))
            }
        }
    }
}

/** Site icon: real favicon when we have one, otherwise a coloured letter tile. */
@Composable
fun SiteIcon(faviconUrl: String?, title: String, colorLong: Long, size: Dp, modifier: Modifier = Modifier) {
    @Composable fun letter() {
        Box(modifier.size(size).clip(RoundedCornerShape(size * .22f)).background(Color(colorLong)), contentAlignment = Alignment.Center) {
            Text(title.trim().take(1).uppercase().ifEmpty { "•" }, color = Color.White, fontSize = (size.value * .55f).sp, fontWeight = FontWeight.SemiBold)
        }
    }
    if (faviconUrl.isNullOrBlank()) letter()
    else SubcomposeAsyncImage(
        model = faviconUrl, contentDescription = null,
        modifier = modifier.size(size).clip(RoundedCornerShape(size * .22f)),
        loading = { letter() }, error = { letter() }
    )
}

/**
 * Edge omnibox: pill with lock/search glyph, select-all on focus, accent focus ring,
 * and a trailing slot for the star / "App available" buttons.
 */
@Composable
fun EdgeOmnibox(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    colors: EdgeColors,
    height: Dp,
    secure: Boolean,
    showSiteGlyph: Boolean,
    modifier: Modifier = Modifier,
    onGo: (String) -> Unit,
    onFocusChange: (Boolean) -> Unit = {},
    trailing: @Composable RowScope.() -> Unit = {}
) {
    var tfv by remember { mutableStateOf(TextFieldValue(value)) }
    var focused by remember { mutableStateOf(false) }
    LaunchedEffect(value) { if (!focused && tfv.text != value) tfv = TextFieldValue(value) }

    val shape = RoundedCornerShape(height / 2)
    val border = if (focused) BorderStroke(2.dp, colors.focusRing) else BorderStroke(1.dp, colors.omniboxBorder)
    Row(
        modifier.height(height).clip(shape).background(colors.omnibox, shape).border(border, shape).padding(start = 10.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (showSiteGlyph) {
            FluentIcon(if (secure) FluentIcons.Lock else FluentIcons.Info, null, tint = colors.icon, modifier = Modifier.size(15.dp))
        } else {
            FluentIcon(FluentIcons.Search, null, tint = colors.icon, modifier = Modifier.size(15.dp))
        }
        Spacer(Modifier.width(8.dp))
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (tfv.text.isEmpty()) EdgeText(placeholder, colors.textSecondary, size = 13.sp)
            BasicTextField(
                value = tfv,
                onValueChange = { tfv = it; onValueChange(it.text) },
                singleLine = true,
                textStyle = TextStyle(color = colors.text, fontSize = 13.sp, fontFamily = LocalBluebirdFontFamily.current),
                cursorBrush = SolidColor(colors.focusRing),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go, keyboardType = KeyboardType.Uri),
                keyboardActions = KeyboardActions(onGo = { onGo(tfv.text) }),
                modifier = Modifier.fillMaxWidth().onFocusChanged {
                    if (it.isFocused && !focused) tfv = tfv.copy(selection = TextRange(0, tfv.text.length))
                    if (focused != it.isFocused) { focused = it.isFocused; onFocusChange(it.isFocused) }
                }
            )
        }
        trailing()
    }
}

/** Small round dot used for the loading/"app available" accents. */
@Composable
fun AccentDot(colors: EdgeColors, size: Dp = 6.dp) =
    Box(Modifier.size(size).clip(CircleShape).background(colors.accent))
