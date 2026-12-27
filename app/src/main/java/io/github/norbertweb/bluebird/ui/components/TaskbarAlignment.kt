package io.github.norbertweb.bluebird.ui.components

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext

/** Windows 11 "Taskbar alignment". Only wide screens use it; portrait phones keep the compact bar. */
object TaskbarAlignment {
    private const val KEY = "alignLeft"
    private var changes by mutableStateOf(0)

    private fun prefs(c: Context) = c.getSharedPreferences("taskbar_settings", Context.MODE_PRIVATE)

    fun isLeft(c: Context): Boolean { changes; return prefs(c).getBoolean(KEY, false) }

    fun setLeft(c: Context, left: Boolean) {
        prefs(c).edit().putBoolean(KEY, left).apply()
        changes++
    }

    /** Landscape phones, tablets and unfolded foldables. Uses the system's dp width, not Bluebird's scaling. */
    @Composable
    fun isWide(): Boolean = LocalConfiguration.current.screenWidthDp >= 600

    /** True when Start, Search and the taskbar should be on the left. */
    @Composable
    fun leftActive(): Boolean = isWide() && isLeft(LocalContext.current)
}

/** [start] and [end] stick to the edges; [center] is centred on the screen unless that would overlap them. */
@Composable
internal fun CenteredBar(
    modifier: Modifier,
    start: @Composable () -> Unit,
    center: @Composable () -> Unit,
    end: @Composable () -> Unit
) {
    Layout(contents = listOf(start, center, end), modifier = modifier) { (s, c, e), constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val left = s.map { it.measure(loose) }
        val right = e.map { it.measure(loose) }
        val lw = left.sumOf { it.width }
        val rw = right.sumOf { it.width }
        val mid = c.map { it.measure(loose.copy(maxWidth = (constraints.maxWidth - lw - rw).coerceAtLeast(0))) }
        val mw = mid.sumOf { it.width }
        val h = constraints.maxHeight
        layout(constraints.maxWidth, h) {
            left.forEach { it.placeRelative(0, (h - it.height) / 2) }
            val x = ((constraints.maxWidth - mw) / 2).coerceAtMost(constraints.maxWidth - rw - mw).coerceAtLeast(lw)
            mid.forEach { it.placeRelative(x, (h - it.height) / 2) }
            right.forEach { it.placeRelative(constraints.maxWidth - rw, (h - it.height) / 2) }
        }
    }
}
