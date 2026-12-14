package io.github.norbertweb.bluebird.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.platform.LocalContext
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
    /** The Activity whose desktop this menu belongs to; only that Activity's layer draws it. */
    var host: Any? = null
}

private object NoOpProvider : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect, windowSize: IntSize,
        layoutDirection: androidx.compose.ui.unit.LayoutDirection, popupContentSize: IntSize
    ) = IntOffset.Zero
}

internal class MenuHostLayerReg(val token: Any, val host: Any)

internal object MenuHost {
    val entries = mutableStateListOf<MenuHostEntry>()

    /** One registration per mounted MenuHostLayer, in mount order. */
    val layerRegs = mutableStateListOf<MenuHostLayerReg>()

    /** Is a layer mounted for THIS host (Activity)? If not, HostedPopup falls back to a real Popup. */
    fun hasLayerFor(host: Any): Boolean = layerRegs.any { it.host === host }

    /** The first layer mounted for this host: the only one allowed to draw that host's menus. */
    fun firstTokenFor(host: Any): Any? = layerRegs.firstOrNull { it.host === host }?.token
}

/**
 * Breadcrumbs for the local crash report. Menus that "stop working" and then crash are hard to chase
 * without knowing what the menu system looked like at the time; these short lines are kept in memory and
 * added to the next crash report (which the person can email, see CrashReporter). They are written only
 * when a menu opens/closes or a layer mounts, never per frame. Nothing is uploaded.
 */
internal object MenuDiagnostics {
    fun note(message: String) {
        try {
            io.github.norbertweb.bluebird.crash.CrashReporter
                .breadcrumb("menu: $message | entries=${MenuHost.entries.size} layers=${MenuHost.layerRegs.size}")
        } catch (_: Throwable) {
            // Diagnostics must never be able to crash the app.
        }
    }
}

/** Drop-in for Popup: same blur as the rest of the shell because it lives in the desktop window. */
@Composable
fun HostedPopup(
    popupPositionProvider: PopupPositionProvider,
    onDismissRequest: () -> Unit,
    focusable: Boolean = true,
    content: @Composable () -> Unit
) {
    // Menus are scoped to the Activity they were opened in. A global "first layer wins" rule could let a
    // lingering second instance (or a stale layer) own the menus while the visible one drew nothing.
    val host: Any = LocalContext.current.findHostActivity() ?: Unit
    if (!MenuHost.hasLayerFor(host)) {
        LaunchedEffect(Unit) { MenuDiagnostics.note("no layer for this host - using a real Popup window") }
        Popup(
            popupPositionProvider = popupPositionProvider,
            onDismissRequest = onDismissRequest,
            properties = PopupProperties(focusable = focusable, dismissOnClickOutside = true),
            content = content
        )
        return
    }
    val entry = remember { MenuHostEntry() }
    entry.host = host
    SideEffect {
        entry.provider = popupPositionProvider
        entry.onDismiss = onDismissRequest
        entry.focusable = focusable
        entry.content = content
    }
    DisposableEffect(entry) {
        // Never register the same entry twice: a duplicate would draw the same menu/flyout twice.
        if (entry !in MenuHost.entries) MenuHost.entries.add(entry)
        MenuDiagnostics.note("menu opened")
        onDispose {
            MenuHost.entries.remove(entry)
            MenuDiagnostics.note("menu closed")
        }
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
    val host: Any = LocalContext.current.findHostActivity() ?: Unit
    val reg = remember(host) { MenuHostLayerReg(Any(), host) }
    DisposableEffect(reg) {
        MenuHost.layerRegs.add(reg)
        MenuDiagnostics.note("layer mounted")
        onDispose {
            MenuHost.layerRegs.remove(reg)
            MenuDiagnostics.note("layer removed")
        }
    }
    // Two layers in the SAME Activity would draw every menu twice, so only the first one does. Layers
    // of other Activities never matter here: each one only draws its own Activity's menus.
    if (MenuHost.firstTokenFor(host) !== reg.token) return
    val entries = MenuHost.entries.filter { it.host === host }
    if (entries.isEmpty()) return
    BackHandler(true) { MenuHost.entries.lastOrNull { it.host === host }?.onDismiss?.invoke() }
    Box(Modifier.fillMaxSize()) {
        entries.forEach { e -> key(e) { HostedEntry(e) } }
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
