package io.github.norbertweb.bluebird.ui.components

// Icons come from the shared FluentIcon object (FluentIcon.kt), which wraps
// the io.github.niyajali:fluentui-system-icons Compose Multiplatform library.
// Dependency (module build.gradle.kts):
//     implementation("io.github.niyajali:fluentui-system-icons:1.0.1")
import io.github.norbertweb.bluebird.windowGeometryKey
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.rememberUpdatedState
import io.github.norbertweb.bluebird.i18n.pluralText
import io.github.norbertweb.bluebird.i18n.localizedAppName
import androidx.compose.ui.res.stringResource
import io.github.norbertweb.bluebird.R
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.norbertweb.bluebird.CopyJobStatus
import io.github.norbertweb.bluebird.CopyOpType
import io.github.norbertweb.bluebird.LauncherScreen
import io.github.norbertweb.bluebird.LauncherViewModel
import io.github.norbertweb.bluebird.WindowState
import io.github.norbertweb.bluebird.browser.ui.BrowserScreen
import io.github.norbertweb.bluebird.editor.ui.screens.PremiumTextEditorScreen
import io.github.norbertweb.bluebird.store.StoreScreen
import io.github.norbertweb.bluebird.ui.screens.CalculatorScreen
import io.github.norbertweb.bluebird.ui.screens.CalendarScreen
import io.github.norbertweb.bluebird.ui.screens.FileExplorerScreen
import io.github.norbertweb.bluebird.ui.screens.ImageViewerScreen
import io.github.norbertweb.bluebird.ui.screens.MediaPlayerScreen

import io.github.norbertweb.bluebird.ui.screens.RecycleBinScreen
import io.github.norbertweb.bluebird.ui.screens.SettingsScreen
import io.github.norbertweb.bluebird.ui.theme.LocalIsDarkTheme
import io.github.norbertweb.bluebird.ui.theme.bluebirdColors
import io.github.norbertweb.bluebird.wordprocessor.PhoneScreen
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import java.io.File

// ─────────────────────────────────────────────────────────────────────────────
// Window size constraints (dp)
// ─────────────────────────────────────────────────────────────────────────────
private const val MIN_WINDOW_W = 320f
/** Where a minimised window is parked (px, both axes): far outside any screen. */
private const val MINIMIZED_PARK_PX = -100_000
private const val MIN_WINDOW_H = 260f
/** Height of [WindowTitleBar]. An installer window = the package's client size + this. */
private const val TITLE_BAR_HEIGHT_DP = 34f
private const val MAX_WINDOW_W = 1600f
private const val MAX_WINDOW_H = 1000f

// How many dp from an edge counts as the resize handle zone
private const val RESIZE_HANDLE_DP = 10f

// Long-press threshold for snap layout picker (ms)
private const val SNAP_LONG_PRESS_MS = 500L

// ─────────────────────────────────────────────────────────────────────────────
// Resize edge / corner enum
// ─────────────────────────────────────────────────────────────────────────────
private enum class ResizeEdge {
    NONE,
    LEFT, RIGHT, TOP, BOTTOM,
    TOP_LEFT, TOP_RIGHT, BOTTOM_LEFT, BOTTOM_RIGHT
}

// ─────────────────────────────────────────────────────────────────────────────
// Snap layout slots — mirrors Windows 11's snap assist grid
// ─────────────────────────────────────────────────────────────────────────────
enum class SnapLayout {
    LEFT_HALF,
    RIGHT_HALF,
    TOP_HALF,
    BOTTOM_HALF,
    TOP_LEFT_QUARTER,
    TOP_RIGHT_QUARTER,
    BOTTOM_LEFT_QUARTER,
    BOTTOM_RIGHT_QUARTER,
    CENTER_TWO_THIRDS
}

// ─────────────────────────────────────────────────────────────────────────────
// Icon helper
// ─────────────────────────────────────────────────────────────────────────────
// Icon lookups (including `iconForKey`) now come from the shared FluentIcon.kt,
// used by every UI file in this package. This also fixes a real inconsistency:
// this file used to map MEDIA_PLAYER to a music-note icon while Taskbar.kt used
// a play icon for the same window — they now agree (FluentIcon.PlayCircle).

// ─────────────────────────────────────────────────────────────────────────────
// Default window sizes per screen type
// ─────────────────────────────────────────────────────────────────────────────
private fun defaultSizeFor(screen: LauncherScreen): Pair<Float, Float> = when (screen) {
    LauncherScreen.CALCULATOR      -> 420f to 540f
    LauncherScreen.WORD_IMPRESS           -> 420f to 600f
    LauncherScreen.BLUEBIRD_STORE        -> 920f to 640f
    LauncherScreen.CALENDAR        -> 560f to 480f

    LauncherScreen.PROGRAM_MANAGER -> 760f to 560f
    LauncherScreen.COPY_PROGRESS   -> 360f to 300f
    LauncherScreen.PROPERTIES      -> 372f to 500f
    else                           -> 750f to 520f
}

// ─────────────────────────────────────────────────────────────────────────────
// WindowSize — passed into each screen so it can respond to user resizing
// ─────────────────────────────────────────────────────────────────────────────
data class WindowSize(
    val widthDp: Dp,
    val heightDp: Dp,
    val isCompact: Boolean  = false,
    val isMedium: Boolean   = false,
    val isExpanded: Boolean = false
) {
    companion object {
        fun from(widthDp: Dp, heightDp: Dp): WindowSize {
            val w = widthDp.value
            return WindowSize(
                widthDp    = widthDp,
                heightDp   = heightDp,
                isCompact  = w < 480f,
                isMedium   = w in 480f..720f,
                isExpanded = w > 720f
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Per-window persisted geometry — stored in ViewModel so closing and reopening
// a window restores the last position and size.
// ─────────────────────────────────────────────────────────────────────────────
/** Runtime visibility contract for a window's content. Closed windows are removed
 * from WindowManager and therefore disposed. Minimized windows remain alive, but
 * expensive UI-only work should suspend while they are hidden. */
data class WindowRuntimeState(
    val isMinimized: Boolean = false,
    val isActive: Boolean = true
)

val LocalWindowRuntime = compositionLocalOf { WindowRuntimeState() }

data class WindowGeometry(
    val offsetX: Float,
    val offsetY: Float,
    val widthDp: Float,
    val heightDp: Float
)

// ─────────────────────────────────────────────────────────────────────────────
// WindowManager — manages the full z-ordered stack
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun WindowManager(
    windows: List<WindowState>,
    activeWindowId: String?,
    isDark: Boolean, // kept for source compatibility with existing call sites; ignored — see below
    viewModel: LauncherViewModel,
    /** Haze state whose ONLY source is the desktop wallpaper — used for per-window Mica. */
    hazeState: dev.chrisbanes.haze.HazeState? = null,
    accent: Color = DS.accentStart,
    modifier: Modifier = Modifier
) {
    // Single source of truth for light/dark (see Theme.kt / LocalIsDarkTheme)
    // instead of trusting whatever the caller passes in — this is the one
    // place WindowManager decides, and every window below inherits it.
    val effectiveIsDark = LocalIsDarkTheme.current
    Box(modifier = modifier) {
        windows.forEach { window ->
            key(window.id) {
                val isMinimized = window.isMinimized

                // ── Minimized window touch fix ────────────────────────────────
                // graphicsLayer(alpha=0) hides the window visually but the Box
                // still occupies its full layout area and intercepts all touches.
                // Fix: collapse to 0×0 so the layout system gives it zero
                // hit-test area. The inner content stays fully composed
                // (MediaPlayer keeps playing, Calculator keeps state) and is
                // rendered via graphicsLayer with clip=false — but alpha=0 keeps
                // it invisible. Desktop receives all touches normally.
                // ─────────────────────────────────────────────────────────────
                Box(
                    modifier = if (isMinimized)
                        Modifier.size(0.dp)
                    else
                        Modifier
                ) {
                    Box(
                        modifier = Modifier.graphicsLayer {
                            alpha           = if (isMinimized) 0f else 1f
                            clip            = false
                        }
                    ) {
                        FloatingWindow(
                            windowState = window,
                            isActive    = window.id == activeWindowId,
                            isDark      = effectiveIsDark,
                            viewModel   = viewModel,
                            hazeState   = hazeState,
                            accent      = accent,
                            onClose     = { viewModel.closeWindow(window.id) },
                            onMinimize  = { viewModel.minimizeWindow(window.id) },
                            onMaximize  = {
                                // Installer windows are fixed-size: ignore maximise from any source.
                                val fixedInstaller = window.screen == LauncherScreen.PROGRAM_MANAGER &&
                                    !window.extras["bpkPath"].isNullOrBlank()
                                if (!fixedInstaller) viewModel.maximizeWindow(window.id)
                            },
                            onFocus     = { viewModel.setActiveWindow(window.id) }
                        )
                    }
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// FloatingWindow — owns position AND size state so resizing never restarts
// the window's content composables (MediaPlayer stays playing, Calculator
// keeps its expression, etc.)
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun FloatingWindow(
    windowState: WindowState,
    isActive: Boolean,
    isDark: Boolean,
    viewModel: LauncherViewModel,
    onClose: () -> Unit,
    onMinimize: () -> Unit,
    onMaximize: () -> Unit,
    onFocus: () -> Unit,
    hazeState: dev.chrisbanes.haze.HazeState? = null,
    accent: Color = DS.accentStart
) {
    val density = LocalDensity.current

    // ── Restore last geometry if available, else use defaults ─────────────────
    val isFixedBpkInstaller = windowState.screen == LauncherScreen.PROGRAM_MANAGER &&
        !windowState.extras["bpkPath"].isNullOrBlank()
    // Stable identity (NOT the per-window UUID) so a window reopens exactly where it was closed.
    val geoKey = remember(windowState.screen, windowState.extras["bpkAppId"]) {
        windowGeometryKey(windowState.screen, windowState.extras)
    }
    // Another window of the same app already open? Then this is a secondary instance: it
    // cascades from the remembered spot and does not overwrite the primary's saved position.
    val siblingCount = remember(windowState.id) {
        viewModel.uiState.value.openWindows.count {
            it.id != windowState.id && !(it.screen == LauncherScreen.PROGRAM_MANAGER && !it.extras["bpkPath"].isNullOrBlank()) && windowGeometryKey(it.screen, it.extras) == geoKey
        }
    }
    val isPrimaryInstance = siblingCount == 0
    val savedGeometry = remember(windowState.id) {
        if (isFixedBpkInstaller) null
        else viewModel.getWindowGeometry(windowState.id) ?: viewModel.getWindowGeometry(geoKey)
    }
    val cascade = siblingCount * 32f
    // An installer window has ONE fixed size per package and is never resizable (like the Windows 11 App
    // Installer): the client size the package declares in metadata/installer.json, or a computed one for
    // packages without it, plus the title bar. This used to be a hard-coded 520 x 620 for every package,
    // which left a lot of empty space behind installers designed for ~500 x 340.
    val installerClientSize = remember(windowState.extras["bpkPath"], isFixedBpkInstaller) {
        if (isFixedBpkInstaller) bpkInstallerWindowSize(File(windowState.extras["bpkPath"].orEmpty())) else null
    }
    val (defaultW, defaultH) = remember(windowState.screen, installerClientSize) {
        if (installerClientSize != null)
            installerClientSize.width.value to (installerClientSize.height.value + TITLE_BAR_HEIGHT_DP)
        else defaultSizeFor(windowState.screen)
    }

    var offsetX        by remember { mutableStateOf((savedGeometry?.offsetX ?: 80f) + cascade) }
    var offsetY        by remember { mutableStateOf((savedGeometry?.offsetY ?: 40f) + cascade) }
    var windowWidthDp  by remember { mutableStateOf(if (isFixedBpkInstaller) defaultW else (savedGeometry?.widthDp ?: defaultW)) }
    var windowHeightDp by remember { mutableStateOf(if (isFixedBpkInstaller) defaultH else (savedGeometry?.heightDp ?: defaultH)) }

    // ── Persist geometry after the user pauses, rather than once per drag frame.
    // Dragging can produce dozens of state changes per second; the old keyed
    // LaunchedEffect restarted a coroutine and wrote the geometry for every one.
    // The primary instance writes the remembered spot (persisted); secondary instances only
    // keep a per-window entry so they never move the primary's saved position.
    val saveKey = if (isPrimaryInstance) geoKey else windowState.id
    if (!isFixedBpkInstaller) LaunchedEffect(windowState.id) {
        snapshotFlow {
            WindowGeometry(offsetX, offsetY, windowWidthDp, windowHeightDp)
        }
            .distinctUntilChanged()
            .debounce(150)
            .collect { geometry ->
                viewModel.saveWindowGeometry(saveKey, geometry)
            }
    }
    // The debounce above would LOSE the final position if the window is closed within 150 ms of
    // the last drag (the coroutine is cancelled before it fires). Flush the latest geometry when
    // the window leaves composition so close → reopen is exact.
    // (A lambda, not rememberUpdatedState(WindowGeometry(...)): building the value in composition
    // would read the geometry state there, recomposing the whole window on every dragged pixel.)
    val geometryNow = remember { { WindowGeometry(offsetX, offsetY, windowWidthDp, windowHeightDp) } }
    if (!isFixedBpkInstaller) DisposableEffect(windowState.id) {
        onDispose { viewModel.saveWindowGeometry(saveKey, geometryNow()) }
    }

    // ── Snap layout picker visibility ─────────────────────────────────────────
    var showSnapPicker by remember { mutableStateOf(false) }

    // ── Snap-zone highlight (accent border while dragging near an edge) ────────
    var isSnapping by remember { mutableStateOf(false) }

    // The window's own placed layout. Resize reads pointer positions in ROOT space through it:
    // pointer positions are local to the window, and the window itself moves/resizes under the
    // finger while its left/top edge is dragged, so local deltas fed back into the very size
    // being changed (a feedback loop that made the window shake and flash while resizing).
    val windowCoords = remember { arrayOfNulls<androidx.compose.ui.layout.LayoutCoordinates>(1) }

    // ── Parent canvas size — measured so we can clamp drag within bounds ───────
    var canvasWidthPx  by remember { mutableStateOf(0) }
    var canvasHeightPx by remember { mutableStateOf(0) }

    // ── PiP (Picture-in-Picture) mode ─────────────────────────────────────────
    var isPip by remember { mutableStateOf(false) }
    val pipW = 220f
    val pipH = 130f

    // ── Always-on-top flag ────────────────────────────────────────────────────
    var alwaysOnTop by remember { mutableStateOf(false) }

    // ── Per-window opacity (premium) ──────────────────────────────────────────
    var windowOpacity by remember { mutableStateOf(1f) }

    // ── Context menu ──────────────────────────────────────────────────────────
    var showContextMenu by remember { mutableStateOf(false) }

    // ── Windows 11 window frame ───────────────────────────────────────────────
    // • 8 dp corners (Windows 11 uses an 8 px radius for top-level windows)
    // • 1 dp NEUTRAL hairline border — Windows 11 does not tint window borders with the
    //   accent colour by default; the accent is only used for the snap-zone hint
    // • Active window: deeper, softer shadow. Inactive: shallow shadow, dimmer border
    // • Maximized: square corners, no border, no shadow (flush with the screen edges)
    val maxedOut = windowState.isMaximized && !isPip
    val elevation = when {
        maxedOut -> 0.dp
        isActive -> 28.dp
        else     -> 10.dp
    }
    val windowBg = if (isDark) DS.surfaceDark else DS.surfaceLight
    // Every window keeps its live Mica (wallpaper-sampled) backdrop whether or not it is focused.
    // Previously only the active window had it, so opening a second window made every other
    // window's blur vanish and fall back to a flat colour.
    val micaOn = LocalTransparencyEnabled.current && hazeState != null && screenUsesMica(windowState.screen)
    val borderColor = when {
        maxedOut   -> Color.Transparent
        isSnapping -> bluebirdColors.AccentBlue.copy(alpha = 0.9f)
        isDark     -> Color.White.copy(alpha = if (isActive) 0.20f else 0.10f)
        else       -> Color.Black.copy(alpha = if (isActive) 0.28f else 0.14f)
    }
    val borderWidth = when {
        maxedOut   -> 0.dp
        isSnapping -> 2.dp
        else       -> 1.dp
    }

    // ── Position and size ─────────────────────────────────────────────────────
    // PERFORMANCE: dragging or resizing changes these values dozens of times a second. They are
    // read ONLY inside layout lambdas below (offset { } and layout { }), so a drag just re-places
    // the window and a resize just re-measures it. Reading them in the composable body instead
    // recomposed the whole window — title bar, content and all — for every pixel moved.
    // Maximize/restore and drag stay instant and 1:1 with input (no tween).
    val maximizedNow = windowState.isMaximized && !isPip
    // ── Keep the whole window on screen ───────────────────────────────────────
    // A window must never be bigger than the area it lives in, or its right-hand controls
    // (minimise / maximise / close) and its bottom edge end up off screen. That is what happened on
    // phones (a 750 x 520 dp default on a ~360 dp wide screen), after rotating to landscape (a
    // remembered size that no longer fits), and with geometry saved on a larger display. The fit is
    // applied at layout time, so even the very first frame is already on screen.
    fun canvasWdpNow(): Float = with(density) { canvasWidthPx.toDp().value }
    fun canvasHdpNow(): Float = with(density) { canvasHeightPx.toDp().value }
    fun fitWidth(w: Float): Float {
        val c = canvasWdpNow()
        return if (c > 0f) w.coerceIn(minOf(MIN_WINDOW_W, c), c) else w
    }
    fun fitHeight(h: Float): Float {
        val c = canvasHdpNow()
        return if (c > 0f) h.coerceIn(minOf(MIN_WINDOW_H, c), c) else h
    }
    fun widthDpNow(): Float = if (isPip) pipW else if (windowState.isMaximized)
        canvasWdpNow() else fitWidth(windowWidthDp)
    fun heightDpNow(): Float = if (isPip) pipH else if (windowState.isMaximized)
        canvasHdpNow() else fitHeight(windowHeightDp)
    fun fitOffsetX(x: Float): Float {
        val c = canvasWdpNow()
        return if (c > 0f) x.coerceIn(0f, (c - widthDpNow()).coerceAtLeast(0f)) else x
    }
    fun fitOffsetY(y: Float): Float {
        val c = canvasHdpNow()
        return if (c > 0f) y.coerceIn(0f, (c - heightDpNow()).coerceAtLeast(0f)) else y
    }
    val animCorner = if (maximizedNow) 0.dp else 8.dp

    // While a resize gesture is running the content only needs to know its size roughly (to pick
    // compact / medium / expanded layouts), so report it in 12 dp steps. Exact size is restored
    // the moment the finger lifts.
    var isResizing by remember { mutableStateOf(false) }

    // ── Canvas size clamp: when the canvas changes (rotation, taskbar change, first measurement) or a
    // maximised window is restored, write the fitted size and position back into the real state so
    // dragging and resizing work from what is actually on screen. The saved geometry is rewritten
    // with the fitted values by the debounced save above.
    LaunchedEffect(canvasWidthPx, canvasHeightPx, windowState.isMaximized, isPip) {
        if (canvasWidthPx > 0 && canvasHeightPx > 0 && !windowState.isMaximized && !isPip) {
            windowWidthDp  = fitWidth(windowWidthDp)
            windowHeightDp = fitHeight(windowHeightDp)
            offsetX = fitOffsetX(offsetX)
            offsetY = fitOffsetY(offsetY)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { coords ->
                canvasWidthPx  = coords.size.width
                canvasHeightPx = coords.size.height
            }
    ) {
        // ── Single always-composed window Box ─────────────────────────────────
        Box(
            modifier = Modifier
                .offset {
                    // A minimized window is parked far outside the screen. Even if something still
                    // thought it had a hit area, no touch can ever land there.
                    if (windowState.isMinimized) IntOffset(MINIMIZED_PARK_PX, MINIMIZED_PARK_PX)
                    else if (maximizedNow) IntOffset.Zero
                    else IntOffset(
                        (fitOffsetX(offsetX) * density.density).roundToInt(),
                        (fitOffsetY(offsetY) * density.density).roundToInt()
                    )
                }
                .layout { measurable, _ ->
                    val wPx = (widthDpNow() * density.density).roundToInt().coerceAtLeast(1)
                    val hPx = (heightDpNow() * density.density).roundToInt().coerceAtLeast(1)
                    // Content is still measured at its real size (so a minimised media player, WebView
                    // or Calculator keeps its state and keeps running), but a minimised window REPORTS
                    // a 0 x 0 size. Compose hit-tests against the size a layout modifier reports, not
                    // against the parent's constraints: the old "size(0.dp)" wrapper was ignored, so the
                    // invisible window kept catching touches (even long-press -> File Explorer menu).
                    val placeable = measurable.measure(androidx.compose.ui.unit.Constraints.fixed(wPx, hPx))
                    if (windowState.isMinimized) layout(0, 0) { placeable.place(0, 0) }
                    else layout(wPx, hPx) { placeable.place(0, 0) }
                }
                .graphicsLayer { alpha = windowOpacity }
                .shadow(elevation, RoundedCornerShape(animCorner))
                .clip(RoundedCornerShape(animCorner))
                .then(
                    if (micaOn) Modifier.windowMicaBackdrop(hazeState!!, accent, isDark, RoundedCornerShape(animCorner))
                    else Modifier.background(windowBg, RoundedCornerShape(animCorner))
                )
                .border(borderWidth, borderColor, RoundedCornerShape(animCorner))
                .onGloballyPositioned { windowCoords[0] = it }
                // Touching ANYWHERE on a window brings it to the front, including the buttons, lists and
                // title bar inside it. This watches in the Initial pass and never consumes anything.
                // The old detectTapGestures(onPress) only saw a touch that nothing inside the window had
                // already used, so a window sitting behind another one ignored touches on its content
                // and never came to the top.
                .pointerInput(windowState.id) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        onFocus()
                    }
                }
                .pointerInput(Unit) {
                    val handlePx = with(density) { RESIZE_HANDLE_DP.dp.toPx() }
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val down  = event.changes.firstOrNull() ?: continue
                            if (!down.changedToDown()) continue

                            val edge = detectEdge(
                                pos      = down.position,
                                w        = size.width.toFloat(),
                                h        = size.height.toFloat(),
                                handlePx = handlePx
                            )

                            if (edge == ResizeEdge.NONE || windowState.isMaximized || isPip ||
                                windowState.screen == LauncherScreen.COPY_PROGRESS || windowState.screen == LauncherScreen.PROPERTIES || isFixedBpkInstaller) continue

                            onFocus()
                            down.consume()

                            // Finger position in ROOT space: local position + where the window is
                            // placed right now. Both come from the same layout pass, so the sum
                            // is the true finger position even while the window moves.
                            fun rootOf(local: Offset): Offset =
                                local + (windowCoords[0]?.takeIf { it.isAttached }?.positionInRoot() ?: Offset.Zero)

                            var prevPos = rootOf(down.position)
                            isResizing = true
                            while (true) {
                                val dragEvent = awaitPointerEvent(PointerEventPass.Initial)
                                val change    = dragEvent.changes.firstOrNull() ?: break
                                if (!change.pressed) break

                                val rootPos = rootOf(change.position)
                                val delta = rootPos - prevPos
                                prevPos   = rootPos

                                val dx = with(density) { delta.x.toDp().value }
                                val dy = with(density) { delta.y.toDp().value }
                                val canvasWdp = with(density) { canvasWidthPx.toDp().value }
                                val canvasHdp = with(density) { canvasHeightPx.toDp().value }

                                // Work on local copies, clamp each edge against min/max size AND
                                // the canvas, and move the left/top edge by the amount the size
                                // REALLY changed, so a clamped edge no longer slides the window.
                                var x = offsetX; var y = offsetY
                                var w = windowWidthDp; var h = windowHeightDp
                                val left   = edge == ResizeEdge.LEFT  || edge == ResizeEdge.TOP_LEFT    || edge == ResizeEdge.BOTTOM_LEFT
                                val right  = edge == ResizeEdge.RIGHT || edge == ResizeEdge.TOP_RIGHT   || edge == ResizeEdge.BOTTOM_RIGHT
                                val top    = edge == ResizeEdge.TOP   || edge == ResizeEdge.TOP_LEFT    || edge == ResizeEdge.TOP_RIGHT
                                val bottom = edge == ResizeEdge.BOTTOM|| edge == ResizeEdge.BOTTOM_LEFT || edge == ResizeEdge.BOTTOM_RIGHT
                                if (left) {
                                    val nw = (w - dx).coerceIn(MIN_WINDOW_W, minOf(MAX_WINDOW_W, w + x).coerceAtLeast(MIN_WINDOW_W))
                                    x += w - nw; w = nw
                                }
                                if (right) {
                                    val maxW = if (canvasWdp > 0f) minOf(MAX_WINDOW_W, canvasWdp - x) else MAX_WINDOW_W
                                    w = (w + dx).coerceIn(MIN_WINDOW_W, maxW.coerceAtLeast(MIN_WINDOW_W))
                                }
                                if (top) {
                                    val nh = (h - dy).coerceIn(MIN_WINDOW_H, minOf(MAX_WINDOW_H, h + y).coerceAtLeast(MIN_WINDOW_H))
                                    y += h - nh; h = nh
                                }
                                if (bottom) {
                                    val maxH = if (canvasHdp > 0f) minOf(MAX_WINDOW_H, canvasHdp - y) else MAX_WINDOW_H
                                    h = (h + dy).coerceIn(MIN_WINDOW_H, maxH.coerceAtLeast(MIN_WINDOW_H))
                                }
                                offsetX = x; offsetY = y; windowWidthDp = w; windowHeightDp = h
                                change.consume()
                            }
                            isResizing = false
                        }
                    }
                }
        ) {
            val winSize = if (isResizing) {
                WindowSize.from(((widthDpNow() / 12f).toInt() * 12f).dp, ((heightDpNow() / 12f).toInt() * 12f).dp)
            } else WindowSize.from(widthDpNow().dp, heightDpNow().dp)

            if (!isPip) {
                // ── Full window content ───────────────────────────────────────
                CompositionLocalProvider(
                    LocalWindowRuntime provides WindowRuntimeState(
                        isMinimized = windowState.isMinimized,
                        isActive = isActive
                    ),
                    LocalMicaBackdrop provides micaOn
                ) {
                    WindowContent(
                        windowState     = windowState,
                    windowSize      = winSize,
                    isDark          = isDark,
                    viewModel       = viewModel,
                    alwaysOnTop     = alwaysOnTop,
                    windowOpacity   = windowOpacity,
                    isPip           = false,
                    onClose         = onClose,
                    onMinimize      = onMinimize,
                    onMaximize      = {
                        showSnapPicker = false
                        onMaximize()
                    },
                    isFixedBpkInstaller = isFixedBpkInstaller,
                    onSnapPickerToggle = { showSnapPicker = !showSnapPicker },
                    onPip           = { isPip = true },
                    onAlwaysOnTop   = { alwaysOnTop = !alwaysOnTop },
                    onOpacityChange = { windowOpacity = it },
                    onContextMenu   = { showContextMenu = !showContextMenu },
                    onDrag          = if (windowState.isMaximized) null else { dx, dy ->
                        val newX = offsetX + with(density) { dx.toDp().value }
                        val newY = offsetY + with(density) { dy.toDp().value }
                        val maxX = with(density) { canvasWidthPx.toDp().value } - windowWidthDp
                        val maxY = with(density) { canvasHeightPx.toDp().value } - windowHeightDp

                        isSnapping = !isFixedBpkInstaller && (newX < 20f || newX > maxX - 20f ||
                                newY < 20f || newY > maxY - 20f)

                        if (newY < -10f && !isFixedBpkInstaller) {
                            onMaximize()
                        } else {
                            offsetX = newX.coerceIn(0f, maxX.coerceAtLeast(0f))
                            offsetY = newY.coerceIn(0f, maxY.coerceAtLeast(40f))
                        }
                    },
                        onDragEnd = { isSnapping = false }
                    )
                }

                if (!windowState.isMaximized && !isFixedBpkInstaller) {
                    ResizeHandles(isDark = isDark)
                }
            } else {
                // ── PiP thumbnail mode ────────────────────────────────────────
                PipThumbnail(
                    windowState = windowState,
                    isDark      = isDark,
                    onExpand    = { isPip = false },
                    onDrag      = { dx, dy ->
                        val newX = offsetX + with(density) { dx.toDp().value }
                        val newY = offsetY + with(density) { dy.toDp().value }
                        val maxX = with(density) { canvasWidthPx.toDp().value } - pipW
                        val maxY = with(density) { canvasHeightPx.toDp().value } - pipH
                        offsetX = newX.coerceIn(0f, maxX.coerceAtLeast(0f))
                        offsetY = newY.coerceIn(0f, maxY.coerceAtLeast(0f))
                    }
                )
            }
        }

        // ── Snap Layout Picker overlay (anchored to the window's maximize button) ─
        if (showSnapPicker && !isFixedBpkInstaller) {
            SnapLayoutPicker(
                isDark          = isDark,
                canvasW         = with(density) { canvasWidthPx.toDp().value },
                canvasH         = with(density) { canvasHeightPx.toDp().value },
                anchorX         = (if (maximizedNow) 0f else offsetX) + widthDpNow() - 80f, // near maximize btn
                anchorY         = (if (maximizedNow) 0f else offsetY) + 34f,
                onDismiss       = { showSnapPicker = false },
                onLayoutSelected = { layout ->
                    showSnapPicker = false
                    // Restore if maximized before applying snap
                    if (windowState.isMaximized) onMaximize()
                    applySnapLayout(
                        layout         = layout,
                        canvasW        = with(density) { canvasWidthPx.toDp().value },
                        canvasH        = with(density) { canvasHeightPx.toDp().value },
                        setOffsetX     = { offsetX = it },
                        setOffsetY     = { offsetY = it },
                        setWindowW     = { windowWidthDp = it },
                        setWindowH     = { windowHeightDp = it }
                    )
                }
            )
        }

        // ── Context menu overlay ───────────────────────────────────────────────
        if (showContextMenu) {
            WindowContextMenu(
                isDark          = isDark,
                alwaysOnTop     = alwaysOnTop,
                windowOpacity   = windowOpacity,
                canMaximize     = !isFixedBpkInstaller,
                anchorX         = (if (maximizedNow) 0f else offsetX) + 10f,
                anchorY         = (if (maximizedNow) 0f else offsetY) + 34f,
                onDismiss       = { showContextMenu = false },
                onMinimize      = { showContextMenu = false; onMinimize() },
                onMaximize      = { showContextMenu = false; if (!isFixedBpkInstaller) onMaximize() },
                onClose         = { showContextMenu = false; onClose() },
                onToggleAlwaysOnTop = { alwaysOnTop = !alwaysOnTop },
                onOpacityChange = { windowOpacity = it },
                onPip           = { showContextMenu = false; if (!isFixedBpkInstaller) isPip = true }
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Snap layout math — maps a SnapLayout to concrete position + size
// ─────────────────────────────────────────────────────────────────────────────
private fun applySnapLayout(
    layout: SnapLayout,
    canvasW: Float, canvasH: Float,
    setOffsetX: (Float) -> Unit,
    setOffsetY: (Float) -> Unit,
    setWindowW: (Float) -> Unit,
    setWindowH: (Float) -> Unit
) {
    val halfW = canvasW / 2f
    val halfH = canvasH / 2f
    val twoThirdsW = canvasW * 2f / 3f

    when (layout) {
        SnapLayout.LEFT_HALF           -> { setOffsetX(0f);     setOffsetY(0f);     setWindowW(halfW);       setWindowH(canvasH) }
        SnapLayout.RIGHT_HALF          -> { setOffsetX(halfW);  setOffsetY(0f);     setWindowW(halfW);       setWindowH(canvasH) }
        SnapLayout.TOP_HALF            -> { setOffsetX(0f);     setOffsetY(0f);     setWindowW(canvasW);     setWindowH(halfH) }
        SnapLayout.BOTTOM_HALF         -> { setOffsetX(0f);     setOffsetY(halfH);  setWindowW(canvasW);     setWindowH(halfH) }
        SnapLayout.TOP_LEFT_QUARTER    -> { setOffsetX(0f);     setOffsetY(0f);     setWindowW(halfW);       setWindowH(halfH) }
        SnapLayout.TOP_RIGHT_QUARTER   -> { setOffsetX(halfW);  setOffsetY(0f);     setWindowW(halfW);       setWindowH(halfH) }
        SnapLayout.BOTTOM_LEFT_QUARTER -> { setOffsetX(0f);     setOffsetY(halfH);  setWindowW(halfW);       setWindowH(halfH) }
        SnapLayout.BOTTOM_RIGHT_QUARTER-> { setOffsetX(halfW);  setOffsetY(halfH);  setWindowW(halfW);       setWindowH(halfH) }
        SnapLayout.CENTER_TWO_THIRDS   -> { setOffsetX((canvasW - twoThirdsW) / 2f); setOffsetY(0f); setWindowW(twoThirdsW); setWindowH(canvasH) }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// SnapLayoutPicker — Windows 11-style snap assist grid popup
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun SnapLayoutPicker(
    isDark: Boolean,
    canvasW: Float,
    canvasH: Float,
    anchorX: Float,
    anchorY: Float,
    onDismiss: () -> Unit,
    onLayoutSelected: (SnapLayout) -> Unit
) {
    val density = LocalDensity.current
    val bg     = menuSurfaceColor(isDark)
    val accent = bluebirdColors.AccentBlue
    val cell   = if (isDark) bluebirdColors.SurfaceContainer else bluebirdColors.SurfaceContainerLight
    val hover  = accent.copy(alpha = 0.7f)

    // Dismiss on outside tap
    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) { detectTapGestures { onDismiss() } }
    )

    Box(
        modifier = Modifier
            .offset { IntOffset((anchorX * density.density).roundToInt(), (anchorY * density.density).roundToInt()) }
            .shadow(StrongMenuElevation, RoundedCornerShape(DS.cornerRadius))
            .clip(RoundedCornerShape(DS.cornerRadius))
            .menuHaze(isDark, RoundedCornerShape(DS.cornerRadius))
            .background(bg)
            .border(1.dp, strongMenuBorder(isDark), RoundedCornerShape(DS.cornerRadius))
            .padding(10.dp)
            .pointerInput(Unit) { detectTapGestures { /* absorb */ } }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text       = stringResource(R.string.snap_layout),
                color      = if (isDark) bluebirdColors.TextPrimary.copy(0.7f) else bluebirdColors.TextPrimaryLight,
                fontSize   = 11.sp,
                fontWeight = FontWeight.Medium,
                modifier   = Modifier.padding(bottom = 2.dp)
            )

            // Row 1 — halves
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                SnapCell(label = stringResource(R.string.left),   color = cell, hover = hover, onClick = { onLayoutSelected(SnapLayout.LEFT_HALF) })
                SnapCell(label = stringResource(R.string.right),  color = cell, hover = hover, onClick = { onLayoutSelected(SnapLayout.RIGHT_HALF) })
                SnapCell(label = stringResource(R.string.top),    color = cell, hover = hover, onClick = { onLayoutSelected(SnapLayout.TOP_HALF) })
                SnapCell(label = stringResource(R.string.bottom), color = cell, hover = hover, onClick = { onLayoutSelected(SnapLayout.BOTTOM_HALF) })
            }
            // Row 2 — quarters
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                SnapCell(label = "↖",  color = cell, hover = hover, onClick = { onLayoutSelected(SnapLayout.TOP_LEFT_QUARTER) })
                SnapCell(label = "↗",  color = cell, hover = hover, onClick = { onLayoutSelected(SnapLayout.TOP_RIGHT_QUARTER) })
                SnapCell(label = "↙",  color = cell, hover = hover, onClick = { onLayoutSelected(SnapLayout.BOTTOM_LEFT_QUARTER) })
                SnapCell(label = "↘",  color = cell, hover = hover, onClick = { onLayoutSelected(SnapLayout.BOTTOM_RIGHT_QUARTER) })
            }
            // Row 3 — center wide
            Row {
                SnapCell(label = stringResource(R.string.center), color = cell, hover = hover,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { onLayoutSelected(SnapLayout.CENTER_TWO_THIRDS) })
            }
        }
    }
}

@Composable
private fun SnapCell(
    label: String,
    color: Color,
    hover: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    var hovered by remember { mutableStateOf(false) }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(36.dp)
            .width(64.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(if (hovered) hover else color)
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        when (event.type) {
                            PointerEventType.Enter -> hovered = true
                            PointerEventType.Exit  -> hovered = false
                        }
                    }
                }
            }
            .pointerInput(Unit) { detectTapGestures { onClick() } }
    ) {
        Text(label, fontSize = 10.sp, color = if (hovered) Color.White else Color.Unspecified)
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// WindowContextMenu — right-click / long-press on title bar
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun WindowContextMenu(
    isDark: Boolean,
    alwaysOnTop: Boolean,
    windowOpacity: Float,
    canMaximize: Boolean = true,
    anchorX: Float,
    anchorY: Float,
    onDismiss: () -> Unit,
    onMinimize: () -> Unit,
    onMaximize: () -> Unit,
    onClose: () -> Unit,
    onToggleAlwaysOnTop: () -> Unit,
    onOpacityChange: (Float) -> Unit,
    onPip: () -> Unit
) {
    val density = LocalDensity.current
    // Same strong surface as every other context menu (nearly solid fill, visible hairline, deep shadow).
    val bg      = menuSurfaceColor(isDark)
    val itemCol = if (isDark) bluebirdColors.TextPrimary else bluebirdColors.TextPrimaryLight
    val divider = strongMenuDivider(isDark)

    Box(modifier = Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { onDismiss() } })

    Box(
        modifier = Modifier
            .offset { IntOffset((anchorX * density.density).roundToInt(), (anchorY * density.density).roundToInt()) }
            .width(220.dp)
            .shadow(StrongMenuElevation, RoundedCornerShape(DS.cornerRadius))
            .clip(RoundedCornerShape(DS.cornerRadius))
            .menuHaze(isDark, RoundedCornerShape(DS.cornerRadius))
            .background(bg)
            .border(1.dp, strongMenuBorder(isDark), RoundedCornerShape(DS.cornerRadius))
            .padding(6.dp)
            .pointerInput(Unit) { detectTapGestures { /* absorb */ } }
    ) {
        Column {
            ContextMenuItem(stringResource(R.string.minimize),       itemCol, onClick = onMinimize)
            if (canMaximize) ContextMenuItem(stringResource(R.string.maximize_restore), itemCol, onClick = onMaximize)
            ContextMenuItem(stringResource(R.string.picture_in_picture), itemCol, onClick = onPip)
            Box(Modifier.fillMaxWidth().height(1.dp).background(divider).padding(vertical = 2.dp))
            ContextMenuItem(
                label   = if (alwaysOnTop) "✓ Always on Top" else stringResource(R.string.always_on_top),
                color   = itemCol,
                onClick = onToggleAlwaysOnTop
            )
            Box(Modifier.fillMaxWidth().height(1.dp).background(divider).padding(vertical = 2.dp))
            // Opacity slider
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                Text(stringResource(R.string.opacity, (windowOpacity * 100).toInt()),
                    color = itemCol.copy(alpha = 0.7f), fontSize = 11.sp)
                // Simple tap-based opacity steps (full slider requires Material3 Slider)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 4.dp)) {
                    listOf(0.3f, 0.5f, 0.7f, 0.85f, 1f).forEach { v ->
                        val isSelected = windowOpacity == v
                        Box(
                            modifier = Modifier
                                .size(28.dp, 20.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(if (isSelected) bluebirdColors.AccentBlue else divider)
                                .pointerInput(Unit) { detectTapGestures { onOpacityChange(v) } },
                            contentAlignment = Alignment.Center
                        ) {
                            Text("${(v * 100).toInt()}", fontSize = 9.sp,
                                color = if (isSelected) Color.White else itemCol)
                        }
                    }
                }
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(divider).padding(vertical = 2.dp))
            ContextMenuItem(stringResource(R.string.close),          DS.badgeRed, onClick = onClose)
        }
    }
}

@Composable
private fun ContextMenuItem(label: String, color: Color, onClick: () -> Unit) {
    var hovered by remember { mutableStateOf(false) }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(if (hovered) bluebirdColors.AccentBlue.copy(alpha = 0.28f) else Color.Transparent)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        when (event.type) {
                            PointerEventType.Enter -> hovered = true
                            PointerEventType.Exit  -> hovered = false
                        }
                    }
                }
            }
            // Touch has no hover, so show the highlight while the finger is down as well.
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = { hovered = true; tryAwaitRelease(); hovered = false },
                    onTap   = { onClick() }
                )
            }
    ) {
        Text(label, color = color, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// PiP thumbnail — a draggable mini preview with an expand button
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun PipThumbnail(
    windowState: WindowState,
    isDark: Boolean,
    onExpand: () -> Unit,
    onDrag: (Float, Float) -> Unit
) {
    val bg   = if (isDark) DS.surfaceDark else DS.surfaceLight

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bg)
            .pointerInput(Unit) {
                detectDragGestures { _, delta -> onDrag(delta.x, delta.y) }
            }
            .pointerInput(Unit) {
                detectTapGestures(onDoubleTap = { onExpand() })
            },
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            // Now checks for the same custom SVG Start Menu/Desktop use before
            // falling back to iconForKey()'s Fluent glyph.
            PngIcon(res = windowIconRes(windowState.iconKey), modifier = Modifier.size(28.dp))
            Spacer(Modifier.height(4.dp))
            Text(localizedAppName(windowState.title), fontSize = 10.sp,
                color = if (isDark) bluebirdColors.TextPrimary.copy(0.6f) else bluebirdColors.TextPrimaryLight.copy(0.6f),
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(bluebirdColors.AccentBlue)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
                    .pointerInput(Unit) { detectTapGestures { onExpand() } }
            ) {
                Text(stringResource(R.string.expand), fontSize = 9.sp, color = Color.White)
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Helpers for resize math
// ─────────────────────────────────────────────────────────────────────────────
private fun detectEdge(pos: Offset, w: Float, h: Float, handlePx: Float): ResizeEdge {
    val nearLeft   = pos.x < handlePx
    val nearRight  = pos.x > w - handlePx
    val nearTop    = pos.y < handlePx
    val nearBottom = pos.y > h - handlePx

    return when {
        nearTop    && nearLeft  -> ResizeEdge.TOP_LEFT
        nearTop    && nearRight -> ResizeEdge.TOP_RIGHT
        nearBottom && nearLeft  -> ResizeEdge.BOTTOM_LEFT
        nearBottom && nearRight -> ResizeEdge.BOTTOM_RIGHT
        nearLeft                -> ResizeEdge.LEFT
        nearRight               -> ResizeEdge.RIGHT
        nearTop                 -> ResizeEdge.TOP
        nearBottom              -> ResizeEdge.BOTTOM
        else                    -> ResizeEdge.NONE
    }
}

private fun applyResize(
    edge: ResizeEdge,
    dx: Float, dy: Float,
    offsetXRef: (Float) -> Unit,
    offsetYRef: (Float) -> Unit,
    widthRef:   (Float) -> Unit,
    heightRef:  (Float) -> Unit
) {
    when (edge) {
        ResizeEdge.RIGHT         -> widthRef(dx)
        ResizeEdge.BOTTOM        -> heightRef(dy)
        ResizeEdge.LEFT          -> { offsetXRef(dx); widthRef(-dx) }
        ResizeEdge.TOP           -> { offsetYRef(dy); heightRef(-dy) }
        ResizeEdge.TOP_LEFT      -> { offsetXRef(dx); widthRef(-dx); offsetYRef(dy); heightRef(-dy) }
        ResizeEdge.TOP_RIGHT     -> { widthRef(dx);   offsetYRef(dy); heightRef(-dy) }
        ResizeEdge.BOTTOM_LEFT   -> { offsetXRef(dx); widthRef(-dx); heightRef(dy) }
        ResizeEdge.BOTTOM_RIGHT  -> { widthRef(dx);   heightRef(dy) }
        ResizeEdge.NONE          -> {}
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Resize handle affordances — all four corners + edge grips
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun BoxScope.ResizeHandles(isDark: Boolean) {
    // Windows 11 draws NO visible resize grips: the resize zone is an invisible border band
    // around the window (see detectEdge / RESIZE_HANDLE_DP) and the affordance is the cursor
    // change. The old corner squares and edge pills made windows look like a 2010-era skin.
    // Kept as a no-op so existing call sites keep compiling.
}

// ─────────────────────────────────────────────────────────────────────────────
// WindowContent — title bar + screen content
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun WindowContent(
    windowState: WindowState,
    windowSize: WindowSize,
    isDark: Boolean,
    viewModel: LauncherViewModel,
    alwaysOnTop: Boolean,
    windowOpacity: Float,
    isPip: Boolean,
    onClose: () -> Unit,
    onMinimize: () -> Unit,
    onMaximize: () -> Unit,
    isFixedBpkInstaller: Boolean = false,
    onSnapPickerToggle: () -> Unit,
    onPip: () -> Unit,
    onAlwaysOnTop: () -> Unit,
    onOpacityChange: (Float) -> Unit,
    onContextMenu: () -> Unit,
    onDrag: ((Float, Float) -> Unit)? = null,
    onDragEnd: (() -> Unit)? = null
) {
    val extras = windowState.extras
    val context = LocalContext.current
    Column(modifier = Modifier.fillMaxSize()) {

        // ── Title bar ─────────────────────────────────────────────────────────
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (onDrag != null) Modifier.pointerInput(Unit) {
                        detectDragGestures(
                            onDragEnd = { onDragEnd?.invoke() },
                            onDrag    = { _, d -> onDrag(d.x, d.y) }
                        )
                    } else Modifier
                )
                // Long-press on title bar opens context menu
                .pointerInput(Unit) {
                    detectTapGestures(
                        onLongPress = { onContextMenu() }
                    )
                }
        ) {
            WindowTitleBar(
                title              = extras["windowTitle"] ?: windowState.title,
                iconKey            = windowState.iconKey,
                customIconPath     = extras["windowIconPath"] ?: windowState.customIconPath,
                isDark             = isDark,
                windowSize         = windowSize,
                isMaximized        = windowState.isMaximized,
                alwaysOnTop        = alwaysOnTop,
                canMaximize        = windowState.screen != LauncherScreen.COPY_PROGRESS && windowState.screen != LauncherScreen.PROPERTIES && !isFixedBpkInstaller,
                showDisabledMaximize = isFixedBpkInstaller,
                onMinimize         = onMinimize,
                onMaximize         = onMaximize,
                onSnapPickerToggle = onSnapPickerToggle,
                onClose            = onClose
            )
        }

        // ── Screen content ────────────────────────────────────────────────────
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (windowState.screen) {
                LauncherScreen.PremiumTextEditorScreen -> PremiumTextEditorScreen(isDark, filePath = extras["filePath"] ?: "")
                LauncherScreen.SETTINGS      -> SettingsScreen(
            isDark = isDark,
            viewModel = viewModel,
            initialCategory = extras["category"]
        )
                LauncherScreen.FILE_EXPLORER -> FileExplorerScreen(isDark, viewModel, startPath = extras["path"])
                LauncherScreen.BROWSER       -> BrowserScreen(isDark)
                LauncherScreen.CALCULATOR    -> CalculatorScreen(isDark)
                LauncherScreen.CALENDAR      -> CalendarScreen(isDark)
                LauncherScreen.MEDIA_PLAYER  -> {
                    // Was remember(windowState.id) — froze filePath forever
                    // once this window's first file loaded. Now that the same
                    // window can be reused for a second file (single-instance
                    // guard in openWindow), the key has to include the path
                    // itself so a swap is actually picked up.
                    val filePath = remember(windowState.id, extras["filePath"]) { extras["filePath"] ?: "" }
                    MediaPlayerScreen(isDark, filePath)
                }
                LauncherScreen.IMAGE_VIEWER  -> {
                    val filePath = remember(windowState.id, extras["filePath"]) { extras["filePath"] ?: "" }
                    ImageViewerScreen(isDark, filePath, viewModel)
                }
                LauncherScreen.WORD_IMPRESS      -> PhoneScreen(isDark, initialPath = extras["filePath"] ?: "")

                LauncherScreen.RECYCLE_BIN -> RecycleBinScreen(isDark, viewModel)

                LauncherScreen.BLUEBIRD_STORE -> StoreScreen(isDark, viewModel)

                LauncherScreen.PROGRAM_MANAGER -> {
                    val bpkPath = extras["bpkPath"]
                    if (!bpkPath.isNullOrBlank()) {
                        val packageFile = File(bpkPath)
                        BpkInstallerDialog(
                            packageFile = packageFile,
                            isDark = isDark,
                            onInstalled = { installed, actions ->
                                viewModel.completeBpkInstallation(installed, actions)
                            },
                            onDismiss = { viewModel.closeWindow(windowState.id) }
                        )
                    } else {
                        ProgramManagerScreen(
                            isDark = isDark,
                            viewModel = viewModel,
                            onLaunchApp = { app -> viewModel.launchBpkApp(app.id) }
                        )
                    }
                }
                LauncherScreen.WEB_APP_VIEWER -> {
                    val context = LocalContext.current
                    val app = remember(windowState.id, extras) {
                        val localDir = extras["bpkAppLocalDir"] ?: ""
                        val manifest = localDir.takeIf { it.isNotBlank() }?.let {
                            BpkPackageManager(context).readManifestFromInstall(File(it))
                        }
                        InstalledBpkApp(
                            id = manifest?.id ?: extras["bpkAppId"].orEmpty(),
                            name = manifest?.name ?: extras["bpkAppName"] ?: "Application",
                            version = manifest?.version.orEmpty(),
                            publisher = manifest?.publisher.orEmpty(),
                            installDir = localDir,
                            executablePath = extras["bpkAppExecutable"].orEmpty(),
                            entry = manifest?.entry ?: extras["bpkAppEntry"] ?: "app/index.html",
                            iconPath = manifest?.let { File(localDir, it.icon).absolutePath } ?: extras["bpkAppIcon"].orEmpty(),
                            installedAt = 0L
                        )
                    }
                    WebAppViewerScreen(isDark = isDark, app = app)
                }
                LauncherScreen.COPY_PROGRESS -> CopyProgressScreen(isDark = isDark, viewModel = viewModel)
                LauncherScreen.PROPERTIES -> {
                    val target = extras["path"]?.let { java.io.File(it) }
                    if (target != null) {
                        ItemPropertiesPanel(
                            file = target, isDark = isDark,
                            onDismiss = { viewModel.closeWindow(windowState.id) },
                            onChanged = { viewModel.refreshDesktopFiles(); ItemPropertiesBus.version++ }
                        )
                    }
                }
                else -> {}

            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// WindowTitleBar — Windows 11 style
//   • Icon + title (left-aligned)
//   • Minimize, Maximize/Restore, Close buttons (right-aligned, bluebird look)
//   • Maximize button: tap = maximize/restore, long-press = snap picker
//   • "Always on Top" pin badge shown when active
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun WindowTitleBar(
    title: String,
    iconKey: String = "",
    customIconPath: String? = null,
    isDark: Boolean,
    windowSize: WindowSize = WindowSize(750.dp, 520.dp),
    isMaximized: Boolean = false,
    alwaysOnTop: Boolean = false,
    canMaximize: Boolean = true,
    showDisabledMaximize: Boolean = false,
    onMinimize: () -> Unit,
    onMaximize: () -> Unit,
    onSnapPickerToggle: () -> Unit,
    onClose: () -> Unit
) {
    // Transparent over a live Mica backdrop (Windows 11 title bars are part of the Mica surface).
    val barBg   = micaOr(if (isDark) DS.surfaceDark else DS.surfaceLight)
    val textCol = if (isDark) bluebirdColors.TextPrimary else bluebirdColors.TextPrimaryLight
    val bmpIcon = rememberWindowBitmapIcon(customIconPath)

    // Show dimensions in compact mode
    val sizeLabel = if (windowSize.isCompact)
        " — ${windowSize.widthDp.value.toInt()}×${windowSize.heightDp.value.toInt()}"
    else ""

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(34.dp)
            .background(barBg)
            .padding(start = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // ── App icon — real favicon bitmap when available, Material icon otherwise ──
        if (bmpIcon != null) {
            androidx.compose.foundation.Image(
                bitmap             = bmpIcon,
                contentDescription = null,
                modifier           = Modifier.size(14.dp).clip(RoundedCornerShape(3.dp))
            )
        } else {
            // Now checks for the same custom SVG Start Menu/Desktop use before
            // falling back to iconForKey()'s Fluent glyph.
            PngIcon(res = windowIconRes(iconKey), modifier = Modifier.size(14.dp))
        }
        Spacer(Modifier.width(6.dp))

        // ── Title ─────────────────────────────────────────────────────────────
        Text(
            text       = title + sizeLabel,
            color      = textCol,
            fontSize   = 12.sp,
            fontWeight = FontWeight.Medium,
            maxLines   = 1,
            overflow   = TextOverflow.Ellipsis,
            modifier   = Modifier.weight(1f)
        )

        // ── Always-on-top badge ───────────────────────────────────────────────
        if (alwaysOnTop) {
            Text("📌", fontSize = 11.sp, modifier = Modifier.padding(end = 4.dp))
        }

        // ── Windows 11 style control buttons ─────────────────────────────────
        // Minimize —
        bluebirdTitleButton(
            glyph   = CaptionGlyph.MINIMIZE, tint = textCol,
            hoverBg = if (isDark) DS.pressedDark else DS.pressedLight,
            onClick = onMinimize
        )

        // Maximize / Restore □ (tap) + long-press = snap picker — hidden entirely for
        // windows that don't support it (e.g. the copy/move progress dialog), matching
        // real Windows 11 behavior where non-resizable dialogs simply omit this button.
        if (canMaximize || showDisabledMaximize) {
            // A disabled caption button is dim at rest (Windows 11 does the same for non-resizable dialogs) and
            // gives no hover or press feedback. Before, only the HOVER colour was dimmed, so at rest it looked
            // like a normal, working button.
            bluebirdTitleButton(
                glyph        = if (isMaximized) CaptionGlyph.RESTORE else CaptionGlyph.MAXIMIZE,
                tint         = if (showDisabledMaximize) textCol.copy(alpha = 0.30f) else textCol,
                enabled      = !showDisabledMaximize,
                hoverBg      = if (isDark) DS.pressedDark else DS.pressedLight,
                onClick      = if (showDisabledMaximize) ({}) else onMaximize,
                onLongPress  = if (showDisabledMaximize) null else onSnapPickerToggle
            )
        }

        // Close ✕ — red hover
        bluebirdTitleButton(
            glyph        = CaptionGlyph.CLOSE, tint = textCol,
            hoverBg      = DS.badgeRed,
            hoverTextCol = Color.White,
            onClick      = onClose
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// bluebirdTitleButton — flat, hover-highlighted, supports long-press
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun bluebirdTitleButton(
    glyph: CaptionGlyph,
    tint: Color,
    hoverBg: Color,
    hoverTextCol: Color = Color.Unspecified,
    /** false = drawn with the (already dimmed) [tint] only: no hover or press highlight. */
    enabled: Boolean = true,
    onClick: () -> Unit,
    onLongPress: (() -> Unit)? = null
) {
    var hovered  by remember { mutableStateOf(false) }
    var pressing by remember { mutableStateOf(false) }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(width = 46.dp, height = 34.dp)
            .background(
                when {
                    enabled && pressing -> hoverBg.copy(alpha = 0.85f)
                    enabled && hovered  -> hoverBg
                    else                -> Color.Transparent
                }
            )
            // True hover for mouse input
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        when (event.type) {
                            PointerEventType.Enter -> hovered = true
                            PointerEventType.Exit  -> { hovered = false; pressing = false }
                        }
                    }
                }
            }
            // Tap + long-press (touch-friendly)
            .pointerInput(onLongPress) {
                detectTapGestures(
                    onPress = {
                        pressing = true
                        tryAwaitRelease()
                        pressing = false
                    },
                    onLongPress = { onLongPress?.invoke() },
                    onTap = { onClick() }
                )
            }
    ) {
        CaptionGlyphIcon(
            glyph = glyph,
            color = if (enabled && (hovered || pressing) && hoverTextCol != Color.Unspecified) hoverTextCol else tint
        )
    }
}

private enum class CaptionGlyph { MINIMIZE, MAXIMIZE, RESTORE, CLOSE }

/**
 * Windows 11 caption glyphs drawn as crisp 1-px-style strokes, snapped to whole device pixels.
 * Text glyphs (—, □, ❐, ✕) came from different fonts, were anti-aliased across pixel boundaries and
 * looked soft, especially the restore icon. A 10 dp canvas with half-pixel-centred strokes stays
 * sharp at every density.
 */
@Composable
private fun CaptionGlyphIcon(glyph: CaptionGlyph, color: Color) {
    androidx.compose.foundation.Canvas(Modifier.size(10.dp)) {
        val px = size.width                       // 10 dp in device pixels
        val sw = kotlin.math.max(1f, kotlin.math.round(density))   // ~1 dp, whole pixels
        val half = sw / 2f
        val stroke = androidx.compose.ui.graphics.drawscope.Stroke(width = sw)
        fun snap(v: Float) = kotlin.math.floor(v) + half
        val lo = snap(0f)
        val hi = snap(px - sw)
        when (glyph) {
            CaptionGlyph.MINIMIZE -> {
                val y = snap(px / 2f)
                drawLine(color, Offset(lo - half, y), Offset(hi + half, y), strokeWidth = sw)
            }
            CaptionGlyph.MAXIMIZE -> drawRect(color, topLeft = Offset(lo, lo), size = androidx.compose.ui.geometry.Size(hi - lo, hi - lo), style = stroke)
            CaptionGlyph.RESTORE -> {
                val off = kotlin.math.round(px * 0.2f)
                val front = androidx.compose.ui.geometry.Size(hi - lo - off, hi - lo - off)
                // back window: only its top and right edges stay visible
                drawLine(color, Offset(lo + off - half, lo), Offset(hi + half, lo), strokeWidth = sw)
                drawLine(color, Offset(hi, lo - half), Offset(hi, hi - off + half), strokeWidth = sw)
                drawRect(color, topLeft = Offset(lo, lo + off), size = front, style = stroke)
            }
            CaptionGlyph.CLOSE -> {
                drawLine(color, Offset(lo, lo), Offset(hi, hi), strokeWidth = sw, cap = androidx.compose.ui.graphics.StrokeCap.Square)
                drawLine(color, Offset(hi, lo), Offset(lo, hi), strokeWidth = sw, cap = androidx.compose.ui.graphics.StrokeCap.Square)
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// CopyProgressScreen — Windows-11-style file operation dialog. Lives inside a
// window that can be dragged and minimized but not maximized or resized (see
// FloatingWindow / WindowTitleBar's canMaximize gating for LauncherScreen.COPY_PROGRESS).
// Shows every active/recent CopyJob from the ViewModel's shared copy engine.
// ─────────────────────────────────────────────────────────────────────────────
private fun formatBytesShort(bytes: Long): String = when {
    bytes >= 1_073_741_824L -> "%.1f GB".format(bytes / 1_073_741_824.0)
    bytes >= 1_048_576L     -> "%.1f MB".format(bytes / 1_048_576.0)
    bytes >= 1024L          -> "%.0f KB".format(bytes / 1024.0)
    else                    -> "$bytes B"
}

private fun formatEta(bytesRemaining: Long, bytesPerSec: Long): String {
    if (bytesPerSec <= 0) return "Calculating…"
    val secs = bytesRemaining / bytesPerSec
    return when {
        secs < 60   -> "$secs sec remaining"
        secs < 3600 -> "${secs / 60} min remaining"
        else        -> "${secs / 3600} hr ${(secs % 3600) / 60} min remaining"
    }
}

@Composable
fun CopyProgressScreen(isDark: Boolean, viewModel: LauncherViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val jobs = uiState.copyJobs
    val bg   = if (isDark) DS.surfaceDark else DS.surfaceLight
    val tc   = if (isDark) bluebirdColors.TextPrimary else bluebirdColors.TextPrimaryLight
    val tcDim = tc.copy(alpha = 0.55f)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bg)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (jobs.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.no_file_operations_in_progress), color = tcDim, fontSize = 13.sp)
            }
            return@Column
        }
        jobs.forEach { job ->
            key(job.id) {
                val destName = File(job.destDir).name.ifBlank { stringResource(R.string.desktop) }
                val rawProgress = if (job.totalBytes > 0) (job.copiedBytes.toFloat() / job.totalBytes).coerceIn(0f, 1f) else 0f
                val progress by animateFloatAsState(
                    targetValue = rawProgress,
                    animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                    label = "copyProgress"
                )

                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = FluentIcon.Copy,
                            contentDescription = null,
                            tint = DS.accentStart,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = when (job.status) {
                                    CopyJobStatus.SCANNING  -> stringResource(if (job.operation == CopyOpType.MOVE) R.string.copy_preparing_move else R.string.copy_preparing_copy)
                                    CopyJobStatus.RUNNING   -> stringResource(if (job.operation == CopyOpType.MOVE) R.string.copy_running_move else R.string.copy_running_copy, pluralText(R.plurals.plural_items, job.sourceNames.size), destName)
                                    CopyJobStatus.DONE      -> stringResource(if (job.operation == CopyOpType.MOVE) R.string.copy_done_move else R.string.copy_done_copy, destName)
                                    CopyJobStatus.CANCELLED -> stringResource(R.string.cancelled)
                                    CopyJobStatus.ERROR     -> stringResource(R.string.copy_error, job.error ?: "error")
                                },
                                color = tc, fontSize = 13.sp, fontWeight = FontWeight.Medium,
                                maxLines = 1, overflow = TextOverflow.Ellipsis
                            )
                            if (job.status == CopyJobStatus.RUNNING && job.currentFileName.isNotBlank()) {
                                Text(
                                    text = job.currentFileName, color = tcDim, fontSize = 11.sp,
                                    maxLines = 1, overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if (job.status == CopyJobStatus.RUNNING || job.status == CopyJobStatus.SCANNING) {
                            IconButton(onClick = { viewModel.cancelCopyJob(job.id) }, modifier = Modifier.size(28.dp)) {
                                Icon(imageVector = FluentIcon.Dismiss, contentDescription = stringResource(R.string.cancel), tint = tcDim, modifier = Modifier.size(16.dp))
                            }
                        } else {
                            IconButton(onClick = { viewModel.dismissCopyJob(job.id) }, modifier = Modifier.size(28.dp)) {
                                Icon(imageVector = FluentIcon.Dismiss, contentDescription = stringResource(R.string.common_dismiss), tint = tcDim, modifier = Modifier.size(16.dp))
                            }
                        }
                    }

                    when (job.status) {
                        CopyJobStatus.SCANNING -> LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)),
                            color = DS.accentStart
                        )
                        CopyJobStatus.RUNNING -> {
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp)),
                                color = DS.accentStart
                            )

                            if (job.speedHistory.size >= 2) {
                                val history = job.speedHistory
                                val maxSpeed = history.maxOrNull()?.coerceAtLeast(1L) ?: 1L
                                Canvas(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(58.dp)
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(DS.accentStart.copy(alpha = if (isDark) 0.045f else 0.035f))
                                ) {
                                    val step = size.width / (history.size - 1).coerceAtLeast(1)
                                    val fillPath = Path()
                                    val linePath = Path()
                                    history.forEachIndexed { index, speed ->
                                        val x = index * step
                                        val y = size.height * (1f - speed.toFloat() / maxSpeed.toFloat())
                                        if (index == 0) {
                                            fillPath.moveTo(x, y)
                                            linePath.moveTo(x, y)
                                        } else {
                                            fillPath.lineTo(x, y)
                                            linePath.lineTo(x, y)
                                        }
                                    }
                                    fillPath.lineTo(size.width, size.height)
                                    fillPath.lineTo(0f, size.height)
                                    fillPath.close()
                                    drawPath(
                                        fillPath,
                                        brush = Brush.verticalGradient(
                                            listOf(DS.accentStart.copy(alpha = 0.24f), DS.accentStart.copy(alpha = 0f))
                                        )
                                    )
                                    drawPath(
                                        linePath,
                                        color = DS.accentStart,
                                        style = Stroke(width = 1.5f)
                                    )
                                    listOf(0.25f, 0.5f, 0.75f).forEach { frac ->
                                        drawLine(
                                            color = DS.accentStart.copy(alpha = 0.10f),
                                            start = Offset(0f, size.height * frac),
                                            end = Offset(size.width, size.height * frac),
                                            strokeWidth = 0.5f
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        stringResource(R.string.throughput), color = tcDim, fontSize = 9.sp
                                    )
                                    Text(
                                        "${formatBytesShort(job.speedBytesPerSec)}/s", color = DS.accentStart, fontSize = 9.sp
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    stringResource(R.string.copy_progress_detail, formatBytesShort(job.copiedBytes), formatBytesShort(job.totalBytes), job.filesDone, job.totalFiles),
                                    color = tcDim, fontSize = 10.sp
                                )
                                Text(
                                    formatEta(job.totalBytes - job.copiedBytes, job.speedBytesPerSec),
                                    color = tcDim, fontSize = 10.sp
                                )
                            }
                        }
                        else -> {}
                    }
                }
                if (job != jobs.last()) {
                    Divider(color = tcDim.copy(alpha = 0.15f))
                }
            }
        }
    }
}


//
// Each screen now receives a `windowSize: WindowSize` parameter.
// Use it like this:
//
//   @Composable
//   fun FileExplorerScreen(isDark: Boolean, viewModel: LauncherViewModel, windowSize: WindowSize) {
//       if (windowSize.isExpanded) {
//           Row {
//               FolderSidebar(modifier = Modifier.width(180.dp))
//               FileGrid(columns = 4, modifier = Modifier.weight(1f))
//           }
//       } else if (windowSize.isMedium) {
//           Row {
//               FolderSidebar(modifier = Modifier.width(120.dp))
//               FileGrid(columns = 3, modifier = Modifier.weight(1f))
//           }
//       } else {
//           FileGrid(columns = 2, modifier = Modifier.fillMaxWidth())
//       }
//   }
//
//   // Settings: sidebar nav when wide, tab nav when compact
//   @Composable
//   fun SettingsScreen(isDark: Boolean, viewModel: LauncherViewModel, windowSize: WindowSize) {
//       if (windowSize.isExpanded) {
//           Row {
//               SettingsNav(modifier = Modifier.width(200.dp))
//               SettingsDetail(modifier = Modifier.weight(1f))
//           }
//       } else {
//           Column { SettingsTabBar(); SettingsDetail() }
//       }
//   }
//
// The WindowSize fields:
//   windowSize.widthDp     — exact current width as Dp
//   windowSize.heightDp    — exact current height as Dp
//   windowSize.isCompact   — width < 480dp (phone-like)
//   windowSize.isMedium    — width 480–720dp
//   windowSize.isExpanded  — width > 720dp (io.github.norbertweb.io.github.norbertweb.bluebird-like)
//
// ─────────────────────────────────────────────────────────────────────────────
//
// HOW TO ADD ViewModel support for persisted geometry + always-on-top ordering
// ─────────────────────────────────────────────────────────────────────────────
//
// In LauncherViewModel add:
//
//   private val _windowGeometries = mutableMapOf<String, WindowGeometry>()
//
//   fun getWindowGeometry(id: String): WindowGeometry? = _windowGeometries[id]
//
//   fun saveWindowGeometry(id: String, geometry: WindowGeometry) {
//       _windowGeometries[id] = geometry
//   }
//
// For always-on-top ordering, sort the windows list before passing to
// WindowManager so always-on-top windows render last (on top):
//
//   val sortedWindows = windows.sortedBy { it.isAlwaysOnTop }
//
// ─────────────────────────────────────────────────────────────────────────────
