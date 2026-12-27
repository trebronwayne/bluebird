package io.github.norbertweb.bluebird.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue

/**
 * Keeps live web pages out of the blur, which otherwise makes the screen flicker.
 *
 * A Haze source records everything inside it into a graphics layer, and every blur effect draws that
 * layer again. The window layer is a source so flyouts can blur the windows under them, and the
 * taskbar's blur reaches into it too. With a WebView in that layer, the page was also drawn inside an
 * offscreen blur on every new web frame, which Android's WebView does not cope with.
 *
 * Call [KeepWebViewOutOfBlur] next to every WebView hosted on the desktop. While one is on screen
 * DesktopScreen stops using the windows as a blur source: flyouts then blur the wallpaper only.
 */
object LiveWebContent {
    var count by mutableIntStateOf(0)
        internal set
}

@Composable
fun KeepWebViewOutOfBlur() {
    // A minimised window is parked off screen, so it does not need to switch the blur off.
    if (LocalWindowRuntime.current.isMinimized) return
    DisposableEffect(Unit) {
        LiveWebContent.count++
        onDispose { LiveWebContent.count-- }
    }
}
