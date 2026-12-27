package io.github.norbertweb.bluebird.ui.components

import android.content.Context
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

/** A desktop-style pointer that glides to wherever the screen is touched. Off unless switched on. */
object MousePointer {
    private const val KEY = "showPointer"
    var enabled by mutableStateOf(false)
        private set
    var target by mutableStateOf<Offset?>(null)

    private fun prefs(c: Context) = c.getSharedPreferences("mouse_settings", Context.MODE_PRIVATE)

    fun load(c: Context) { enabled = prefs(c).getBoolean(KEY, false) }

    fun set(c: Context, on: Boolean) {
        prefs(c).edit().putBoolean(KEY, on).apply()
        enabled = on
        if (!on) target = null
    }
}

/** Drawn over everything; it takes no touch input, so taps act immediately. */
@Composable
fun MousePointerOverlay() {
    val context = LocalContext.current
    remember { MousePointer.load(context) }
    if (!MousePointer.enabled) return
    val position = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
    var origin by remember { mutableStateOf(Offset.Zero) }
    var placed by remember { mutableStateOf(false) }
    val target = MousePointer.target
    LaunchedEffect(target) {
        if (target == null) return@LaunchedEffect
        if (!placed) { position.snapTo(target); placed = true }
        else position.animateTo(target, tween(durationMillis = 260, easing = FastOutSlowInEasing))
    }
    Canvas(Modifier.fillMaxSize().onGloballyPositioned { origin = it.positionInWindow() }) {
        if (!placed) return@Canvas
        val u = 1.dp.toPx()
        val arrow = Path().apply {
            moveTo(0f, 0f)
            lineTo(0f, 19 * u)
            lineTo(4.5f * u, 15 * u)
            lineTo(7.5f * u, 22 * u)
            lineTo(11 * u, 20.5f * u)
            lineTo(8 * u, 14 * u)
            lineTo(14 * u, 14 * u)
            close()
        }
        translate(position.value.x - origin.x, position.value.y - origin.y) {
            drawPath(arrow, Color.White)
            drawPath(arrow, Color.Black, style = Stroke(width = 1.2f * u))
        }
    }
}
