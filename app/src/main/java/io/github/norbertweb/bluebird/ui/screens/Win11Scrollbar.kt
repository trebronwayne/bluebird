package io.github.norbertweb.bluebird.ui.screens

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

// ════════════════════════════════════════════════════════════════════════════
//  Windows 11 "panning" scrollbar.
//
//  Idle      : a 2dp rounded line hugging the right edge (hero + gallery shots).
//  Hover/drag: expands to a 6dp thumb on a 12dp track with ▲ ▼ chevrons at the ends
//              (the arrows visible in the dark Gallery shot).
//
//  Usage – put it next to the scrolling content inside the same Box:
//      Box(Modifier.weight(1f)) {
//          LazyColumn(state = listState) { … }
//          Win11Scrollbar(listState, palette, Modifier.align(Alignment.CenterEnd))
//      }
// ════════════════════════════════════════════════════════════════════════════

/** offset / content / viewport are all in px. */
private class ScrollMetrics(val offset: Float, val content: Float, val viewport: Float)

@Composable
fun Win11Scrollbar(state: ScrollState, p: Win11Palette, modifier: Modifier = Modifier) {
    val scope = rememberCoroutineScope()
    var viewport by remember { mutableFloatStateOf(0f) }
    ScrollbarCore(
        p = p,
        modifier = modifier.onSizeChanged { viewport = it.height.toFloat() },
        metrics = { ScrollMetrics(state.value.toFloat(), state.maxValue + viewport, viewport) },
        scrollToFraction = { f -> scope.launch { state.scrollTo((f * state.maxValue).roundToInt()) } }
    )
}

@Composable
fun Win11Scrollbar(state: LazyListState, p: Win11Palette, modifier: Modifier = Modifier) {
    val scope = rememberCoroutineScope()
    ScrollbarCore(
        p = p,
        modifier = modifier,
        metrics = {
            val info = state.layoutInfo
            val visible = info.visibleItemsInfo
            val total = info.totalItemsCount
            if (visible.isEmpty() || total == 0) ScrollMetrics(0f, 0f, 0f) else {
                val avg = visible.sumOf { it.size }.toFloat() / visible.size
                val viewport = (info.viewportEndOffset - info.viewportStartOffset).toFloat()
                val offset = state.firstVisibleItemIndex * avg + state.firstVisibleItemScrollOffset
                ScrollMetrics(offset, avg * total, viewport)
            }
        },
        scrollToFraction = { f ->
            val info = state.layoutInfo
            val visible = info.visibleItemsInfo
            if (visible.isNotEmpty() && info.totalItemsCount > 0) {
                val avg = visible.sumOf { it.size }.toFloat() / visible.size
                val viewport = (info.viewportEndOffset - info.viewportStartOffset).toFloat()
                val range = max(0f, avg * info.totalItemsCount - viewport)
                val px = f * range
                val index = (px / avg).toInt().coerceIn(0, info.totalItemsCount - 1)
                val rest = (px - index * avg).roundToInt().coerceAtLeast(0)
                scope.launch { state.scrollToItem(index, rest) }
            }
        }
    )
}

@Composable
fun Win11Scrollbar(state: LazyGridState, p: Win11Palette, modifier: Modifier = Modifier) {
    val scope = rememberCoroutineScope()

    // A grid "line" is one row of tiles. Section headers span the full line, so the
    // estimate uses the tallest repeated line height seen on screen.
    fun lineStats(): Triple<Float, Int, Float>? {
        val info = state.layoutInfo
        val visible = info.visibleItemsInfo
        if (visible.isEmpty() || info.totalItemsCount == 0) return null
        val lines = visible.groupBy { it.offset.y }
        val lineHeight = lines.values.map { l -> l.maxOf { it.size.height } }.average().toFloat()
        val perLine = max(1, lines.values.maxOf { it.size })
        val viewport = (info.viewportEndOffset - info.viewportStartOffset).toFloat()
        return Triple(lineHeight, perLine, viewport)
    }

    ScrollbarCore(
        p = p,
        modifier = modifier,
        metrics = {
            val stats = lineStats()
            if (stats == null) ScrollMetrics(0f, 0f, 0f) else {
                val (lineHeight, perLine, viewport) = stats
                val totalLines = kotlin.math.ceil(state.layoutInfo.totalItemsCount / perLine.toFloat())
                val firstLine = state.firstVisibleItemIndex / perLine.toFloat()
                ScrollMetrics(firstLine * lineHeight + state.firstVisibleItemScrollOffset, totalLines * lineHeight, viewport)
            }
        },
        scrollToFraction = { f ->
            val stats = lineStats()
            if (stats != null) {
                val (lineHeight, perLine, viewport) = stats
                val total = state.layoutInfo.totalItemsCount
                val totalLines = kotlin.math.ceil(total / perLine.toFloat())
                val range = max(0f, totalLines * lineHeight - viewport)
                val px = f * range
                val line = (px / lineHeight).toInt()
                val index = (line * perLine).coerceIn(0, total - 1)
                val rest = (px - line * lineHeight).roundToInt().coerceAtLeast(0)
                scope.launch { state.scrollToItem(index, rest) }
            }
        }
    )
}

@Composable
private fun ScrollbarCore(
    p: Win11Palette,
    modifier: Modifier,
    metrics: () -> ScrollMetrics,
    scrollToFraction: (Float) -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    var dragging by remember { mutableStateOf(false) }
    var heightPx by remember { mutableFloatStateOf(0f) }
    val expanded = hovered || dragging

    val thumbWidth by animateDpAsState(
        if (expanded) Win11Metrics.ScrollThick else Win11Metrics.ScrollThin,
        tween(150), label = "w11ScrollThumb"
    )
    val density = LocalDensity.current
    val arrowPad = with(density) { 14.dp.toPx() }

    Canvas(
        modifier = modifier
            .fillMaxHeight()
            .width(Win11Metrics.ScrollTrackWidth)
            .onSizeChanged { heightPx = it.height.toFloat() }
            .hoverable(interaction)
            .pointerInput(Unit) {
                var grabOffset = 0f
                detectDragGestures(
                    onDragStart = { start ->
                        val m = metrics()
                        dragging = true
                        val pad = arrowPad
                        val trackH = max(1f, size.height - pad * 2)
                        val thumbH = max(24f, trackH * min(1f, m.viewport / max(1f, m.content)))
                        val range = max(1f, m.content - m.viewport)
                        val thumbTop = pad + (trackH - thumbH) * (m.offset / range).coerceIn(0f, 1f)
                        grabOffset = if (start.y in thumbTop..(thumbTop + thumbH)) start.y - thumbTop else thumbH / 2f
                        val frac = ((start.y - grabOffset - pad) / max(1f, trackH - thumbH)).coerceIn(0f, 1f)
                        scrollToFraction(frac)
                    },
                    onDragEnd = { dragging = false },
                    onDragCancel = { dragging = false },
                    onDrag = { change, _ ->
                        change.consume()
                        val m = metrics()
                        val pad = arrowPad
                        val trackH = max(1f, size.height - pad * 2)
                        val thumbH = max(24f, trackH * min(1f, m.viewport / max(1f, m.content)))
                        val frac = ((change.position.y - grabOffset - pad) / max(1f, trackH - thumbH)).coerceIn(0f, 1f)
                        scrollToFraction(frac)
                    }
                )
            }
    ) {
        val m = metrics()
        if (m.viewport <= 0f || m.content <= m.viewport + 1f) return@Canvas

        val pad = if (expanded) arrowPad else 0f
        val trackH = max(1f, size.height - pad * 2)
        val thumbH = max(24f, trackH * min(1f, m.viewport / m.content))
        val range = max(1f, m.content - m.viewport)
        val thumbTop = pad + (trackH - thumbH) * (m.offset / range).coerceIn(0f, 1f)
        val tw = thumbWidth.toPx()

        // Track + chevrons only while the bar is "expanded", exactly like WinUI's panning indicator.
        if (expanded) {
            drawRect(color = p.scrollTrack, topLeft = Offset(0f, 0f), size = Size(size.width, size.height))
            val cx = size.width / 2f
            val s = 3.dp.toPx()
            val up = Path().apply {
                moveTo(cx - s, arrowPad / 2f + s / 2f); lineTo(cx, arrowPad / 2f - s / 2f); lineTo(cx + s, arrowPad / 2f + s / 2f)
            }
            val dy = size.height - arrowPad / 2f
            val down = Path().apply {
                moveTo(cx - s, dy - s / 2f); lineTo(cx, dy + s / 2f); lineTo(cx + s, dy - s / 2f)
            }
            val st = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            drawPath(up, p.scrollArrow, style = st)
            drawPath(down, p.scrollArrow, style = st)
        }
        drawRoundRect(
            color = if (expanded) p.scrollThumbActive else p.scrollThumbIdle,
            topLeft = Offset(size.width - tw - 2.dp.toPx(), thumbTop),
            size = Size(tw, thumbH),
            cornerRadius = CornerRadius(tw / 2f, tw / 2f)
        )
    }
}
