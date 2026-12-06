package io.github.norbertweb.bluebird.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties

// ─────────────────────────────────────────────────────────────────────────────
// IN-WINDOW MENU HOST
//
// A Compose Popup is a separate Android window. Haze cannot blur the wallpaper through a window
// boundary (and the compositor blur-behind flag is disabled on many phones), so menus in a Popup
// were only ever "a bit transparent". HostedPopup keeps the same call shape as Popup but draws the
// menu inside the desktop's own window (see MenuHostLayer in DesktopScreen), where the same real
// Haze blur used by Start / Search / the taskbar works. If no host is mounted it falls back to Popup.
// ─────────────────────────────────────────────────────────────────────────────

internal class MenuHostEntry {
    var provider: PopupPositionProvider by mutableStateOf(NoOpProvider)
    var onDismiss: () -> Unit by mutableStateOf({})
    var focusable: Boolean by mutableStateOf(true)
    var anchor: IntRect by mutableStateOf(IntRect.Zero)
    var content: @Composable () -> Unit by mutableStateOf({})
}

private object NoOpProvider : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect, windowSize: IntSize,
        layoutDirection: androidx.compose.ui.unit.LayoutDirection, popupContentSize: IntSize
    ) = IntOffset.Zero
}

internal object MenuHost {
    val entries = mutableStateListOf<MenuHostEntry>()

    /** One token per mounted MenuHostLayer, in mount order. Only the FIRST one draws the menus. */
    val layerTokens = mutableStateListOf<Any>()

    /** Number of mounted layers (0 = no host, so HostedPopup falls back to a real Popup window). */
    val layers: Int get() = layerTokens.size
}

/** Drop-in for Popup: same blur as the rest of the shell because it lives in the desktop window. */
@Composable
fun HostedPopup(
    popupPositionProvider: PopupPositionProvider,
    onDismissRequest: () -> Unit,
    focusable: Boolean = true,
    content: @Composable () -> Unit
) {
    if (MenuHost.layers <= 0) {
        Popup(
            popupPositionProvider = popupPositionProvider,
            onDismissRequest = onDismissRequest,
            properties = PopupProperties(focusable = focusable, dismissOnClickOutside = true),
            content = content
        )
        return
    }
    val entry = remember { MenuHostEntry() }
    SideEffect {
        entry.provider = popupPositionProvider
        entry.onDismiss = onDismissRequest
        entry.focusable = focusable
        entry.content = content
    }
    DisposableEffect(entry) {
        // Never register the same entry twice: a duplicate would draw the same menu/flyout twice.
        if (entry !in MenuHost.entries) MenuHost.entries.add(entry)
        onDispose { MenuHost.entries.remove(entry) }
    }
    // Zero-size marker: reports the bounds of the layout this popup is declared in (anchor).
    Layout(
        content = {},
        modifier = Modifier.onGloballyPositioned { c ->
            c.parentLayoutCoordinates?.let { p ->
                val b = p.boundsInWindow()
                entry.anchor = IntRect(b.left.toInt(), b.top.toInt(), b.right.toInt(), b.bottom.toInt())
            }
        }
    ) { _, _ -> layout(0, 0) {} }
}

/** Mount once, as the LAST child of the desktop's root Box, so menus sit above every window. */
@Composable
fun MenuHostLayer() {
    val token = remember { Any() }
    DisposableEffect(token) {
        MenuHost.layerTokens.add(token)
        onDispose { MenuHost.layerTokens.remove(token) }
    }
    // Menus live in one global list, so if a second layer were ever mounted (a duplicated desktop,
    // another window, a secondary display) every menu would be drawn once PER layer - the same
    // flyout showing twice at different places. Only the first mounted layer draws; any other
    // draws nothing.
    if (MenuHost.layerTokens.firstOrNull() !== token) return
    val entries = MenuHost.entries
    if (entries.isEmpty()) return
    BackHandler(true) { entries.lastOrNull()?.onDismiss?.invoke() }
    Box(Modifier.fillMaxSize()) {
        entries.toList().forEach { e -> key(e) { HostedEntry(e) } }
    }
}

@Composable
private fun HostedEntry(e: MenuHostEntry) {
    Box(Modifier.fillMaxSize()) {
        if (e.focusable) {
            // Invisible scrim: a tap outside the menu dismisses it and goes no further.
            Box(
                Modifier.fillMaxSize().pointerInput(e) {
                    detectTapGestures(onPress = { e.onDismiss() })
                }
            )
        }
        Layout(
            content = {
                Box(Modifier.pointerInput(Unit) { detectTapGestures { /* keep taps on the menu */ } }) {
                    e.content()
                }
            },
            modifier = Modifier.fillMaxSize()
        ) { measurables, constraints ->
            val p = measurables.first().measure(
                Constraints(maxWidth = constraints.maxWidth, maxHeight = constraints.maxHeight)
            )
            layout(constraints.maxWidth, constraints.maxHeight) {
                val pos = e.provider.calculatePosition(
                    e.anchor, IntSize(constraints.maxWidth, constraints.maxHeight), layoutDirection,
                    IntSize(p.width, p.height)
                )
                p.place(pos.x, pos.y)
            }
        }
    }
}
