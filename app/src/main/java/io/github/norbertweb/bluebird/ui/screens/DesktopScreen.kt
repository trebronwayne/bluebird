package io.github.norbertweb.bluebird.ui.screens

import io.github.norbertweb.bluebird.ui.components.AppDirection
import io.github.norbertweb.bluebird.ui.components.PhysicalCoordinates
import io.github.norbertweb.bluebird.edition.Edition
import androidx.compose.ui.res.stringResource
import io.github.norbertweb.bluebird.R
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import io.github.norbertweb.bluebird.ui.components.applySystemBarIconColors
import io.github.norbertweb.bluebird.ui.components.applySystemBarVisibility
import io.github.norbertweb.bluebird.ui.components.findHostActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import io.github.norbertweb.bluebird.i18n.Text
import io.github.norbertweb.bluebird.i18n.Icon
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow // Crucial import for .shadow() modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import coil.compose.AsyncImage
import io.github.norbertweb.bluebird.LauncherScreen
import io.github.norbertweb.bluebird.LauncherViewModel
import io.github.norbertweb.bluebird.WallpaperTarget
import io.github.norbertweb.bluebird.AppLinks
import io.github.norbertweb.bluebird.PopupSchedule
import io.github.norbertweb.bluebird.PopupSession
import io.github.norbertweb.bluebird.PowerAction // Imported enum type safely
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import io.github.norbertweb.bluebird.ui.components.trackMenuTouch
import io.github.norbertweb.bluebird.ui.components.*
import io.github.norbertweb.bluebird.ui.components.wallpaperGradients
import io.github.norbertweb.bluebird.ui.theme.LocalTextScale
import io.github.norbertweb.bluebird.ui.theme.bluebirdColors

/** The toast host shows at most this many at once, and the list never holds more (see the collector below). */
private const val MAX_TOASTS_ON_SCREEN = 3

@Composable
fun DesktopScreen(viewModel: LauncherViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    // The real light/dark state (same source the Start menu, taskbar and windows use). uiState.isDarkTheme does not
    // follow the system theme, which left the toasts dark in light mode.
    val isDarkNow = io.github.norbertweb.bluebird.ui.theme.LocalIsDarkTheme.current
    val textScale = LocalTextScale.current

    // Real, measured taskbar height in px — fed into Desktop() below so it knows to
    // reserve that space at the bottom when placing/clamping icon drag positions.
    // Measuring the actual rendered taskbar (rather than duplicating its settings-driven
    // height calculation here) means this stays correct automatically whatever taskbar
    // height/rounded-corner setting the user has chosen, without this file needing to
    // know about TaskbarPrefs at all.
    var taskbarHeightPx by remember { mutableStateOf(0f) }
    // The taskbar's real height in dp (its preset height until the first measurement lands).
    // Every flyout sits above it, so none of them can overlap a taller taskbar.
    val taskbarMetricsVersion = io.github.norbertweb.bluebird.ui.components.TaskbarSizePrefs.version
    val taskbarDp: androidx.compose.ui.unit.Dp = with(androidx.compose.ui.platform.LocalDensity.current) {
        if (taskbarHeightPx > 0f) taskbarHeightPx.toDp()
        else io.github.norbertweb.bluebird.ui.components.TaskbarSizePrefs
            .metrics(androidx.compose.ui.platform.LocalContext.current).heightDp.dp
            .also { taskbarMetricsVersion }
    }

    // ── Real Acrylic/Mica backdrop blur (see HazeBlurSetup.kt) ──
    // One HazeState for the whole screen: Desktop + open Windows are the
    // blur *source* (.hazeSource below), every floating panel — Taskbar,
    // Start Menu, Search, Action Center, Widgets, Power Menu — reads from
    // it via .hazeMaterial(). Materials are tinted by wallpaperAccent, a
    // muted color sampled from Bluebird's own currently-active wallpaper
    // (see WallpaperAccent.kt/Desktop's onWallpaperAccent callback below)
    // — the same way real Windows 11 Mica/Acrylic follow the desktop
    // background, instead of a manual opacity slider.
    val hazeState = rememberBluebirdHazeState()
    // Separate state whose ONLY source is the wallpaper/desktop: app windows use it for Mica so a
    // window never blurs other windows (real Windows 11 behaviour) and never samples itself.
    val windowHazeState = rememberBluebirdHazeState()
    // Menus are separate popup windows; publish the state so they can blur the wallpaper too.
    androidx.compose.runtime.SideEffect {
        io.github.norbertweb.bluebird.ui.components.MenuHaze.state = hazeState
    }
    var wallpaperAccent by remember { mutableStateOf(DS.accentStart) }

    // Floating bluebird-style toast popups — fed by the ViewModel's one-shot
    // toastEvents flow (fires exactly once per new device notification).
    val activeToasts = remember { mutableStateListOf<ToastNotifData>() }

    // Defer PackageManager/app-icon discovery until the first desktop composition has
    // rendered. This keeps expensive launcher enumeration out of the critical startup frame.
    LaunchedEffect(Unit) { viewModel.ensureInstalledAppsLoaded() }
    // Tips are scheduled from HERE (not MainActivity): this is where the toast host that listens
    // for them actually lives, and during first-run setup DesktopScreen isn't on screen yet. The
    // short delay lets the desktop settle so the tip is actually seen.
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(2500)
        // Pop-ups are off by default. Tips are only scheduled (and counted as shown) while they are on.
        if (!DesktopPreferences(context).notificationToasts) return@LaunchedEffect
        viewModel.maybeShowScheduledTip()
        viewModel.checkForUpdateTip(updateTipText = null)
        // BPK reminder waits a few seconds so it never lands on top of a regular tip.
        kotlinx.coroutines.delay(6000)
        viewModel.maybeShowBpkReminder()
    }
    LaunchedEffect(Unit) {
        if (DesktopPreferences(context).notificationToasts && DesktopPreferences(context).notificationSound) NotificationSound.warmUp(context)
        viewModel.toastEvents.collect { toast ->
            // Pop-ups are off by default and switched on in Settings. Read the switch for every pop-up so a
            // change takes effect at once. When off, the pop-up is simply dropped.
            if (!DesktopPreferences(context).notificationToasts) return@collect
            // Same message already showing? Replace it instead of stacking a copy.
            activeToasts.removeAll { it.id == toast.id || (it.title == toast.title && it.body == toast.body) }
            activeToasts.add(toast)
            // Never queue more than the host can show. A toast the host cannot draw has no timer, so it
            // used to sit in the list and replay in full each time a slot freed up: an endless tip loop.
            while (activeToasts.size > MAX_TOASTS_ON_SCREEN) activeToasts.removeAt(0)
            // The notification sound: on by default, turned off in Settings → System → Notifications.
            if (DesktopPreferences(context).notificationSound) NotificationSound.play(context)
        }
    }

    val wallpaperPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            viewModel.setCustomWallpaper(it.toString(), uiState.wallpaperPickerTarget, context)
            viewModel.closeWallpaperPicker()
        }
    }

    if (uiState.isLocked) {
        LockScreenOverlay(
            wallpaper = uiState.wallpaper,
            userProfile = uiState.userProfile,
            onUnlock = { viewModel.unlockScreen() }
        )
        return
    }

    val rootView = androidx.compose.ui.platform.LocalView.current
    // Lets closeWindow / closeTab take focus off a WebView before it is removed (see ViewFocusGuard).
    DisposableEffect(rootView) {
        io.github.norbertweb.bluebird.ui.components.ViewFocusGuard.attach(rootView)
        onDispose { io.github.norbertweb.bluebird.ui.components.ViewFocusGuard.detach(rootView) }
    }

    // ── Status bar / navigation bar (Settings → Personalization → Taskbar) ──
    // barStyle says what to keep outside the desktop and what colour to paint there; see
    // SystemBarsPrefs.kt. The icon colours and the shown/hidden state are applied to the real window.
    val barStyle = io.github.norbertweb.bluebird.ui.components.rememberSystemBarStyle(isDarkNow)
    val barContext = LocalContext.current
    val barSettingsVersion = io.github.norbertweb.bluebird.ui.components.SystemBarsPrefs.version
    SideEffect {
        barContext.findHostActivity()?.applySystemBarIconColors(barStyle)
    }
    LaunchedEffect(barSettingsVersion) {
        barContext.findHostActivity()?.applySystemBarVisibility()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            // Black behind everything: this is what shows in the strips kept outside the desktop.
            .background(Color.Black)
            // Remember where the finger is so popup menus open at the pressed tile, not away from it.
            .trackMenuTouch(rootView)
            .pointerInput(Unit) {
                detectTapGestures(
                    onDoubleTap = { viewModel.toggleTaskbar() },
                    onTap = {
                        if (uiState.isStartMenuOpen || uiState.isActionCenterOpen ||
                            uiState.isCalendarOpen ||
                            uiState.isSearchOpen || uiState.isWidgetsOpen || uiState.isPowerMenuOpen ||
                            uiState.isDesktopContextMenuOpen
                        ) {
                            viewModel.dismissAllOverlays()
                        }
                    }
                )
            }
    ) {
        // Parts of the system bars the desktop must not draw under (see SystemBarStyle).
        var barBoundary: WindowInsets = WindowInsets(0, 0, 0, 0)
        if (barStyle.padStatus) {
            barBoundary = barBoundary.union(WindowInsets.statusBars.only(WindowInsetsSides.Top))
        }
        if (barStyle.padNavAll) {
            barBoundary = barBoundary.union(WindowInsets.navigationBars)
        } else if (barStyle.padNavBottom) {
            barBoundary = barBoundary.union(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom))
        }
        // Coloured strips in the space the boundary leaves free.
        if (barStyle.padStatus) {
            Box(
                Modifier.align(Alignment.TopCenter).fillMaxWidth()
                    .windowInsetsTopHeight(WindowInsets.statusBars).background(barStyle.statusColor)
            )
        }
        if (barStyle.padNavAll || barStyle.padNavBottom) {
            Box(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                    .windowInsetsBottomHeight(WindowInsets.navigationBars).background(barStyle.navColor)
            )
        }
        if (barStyle.padNavAll) {
            Box(
                Modifier.align(Alignment.CenterStart).fillMaxHeight()
                    .windowInsetsStartWidth(WindowInsets.navigationBars).background(barStyle.navColor)
            )
            Box(
                Modifier.align(Alignment.CenterEnd).fillMaxHeight()
                    .windowInsetsEndWidth(WindowInsets.navigationBars).background(barStyle.navColor)
            )
        }
        CompositionLocalProvider(
            io.github.norbertweb.bluebird.ui.components.LocalSystemBarStyle provides barStyle
        ) {
        Box(Modifier.fillMaxSize().windowInsetsPadding(barBoundary)) {
        // ── 1. Desktop ──
        // .hazeSource marks this (wallpaper + icons) as content that glass
        // panels drawn later (Taskbar, Start Menu, …) should blur through.
        PhysicalCoordinates { Desktop(
            wallpaper = uiState.wallpaper,
            viewModel = viewModel,
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (uiState.transparencyEffects)
                        Modifier.hazeSource(state = hazeState).hazeSource(state = windowHazeState)
                    else Modifier
                ),
            bottomSafeAreaPx = if (uiState.isTaskbarVisible) taskbarHeightPx else 0f,
            onWallpaperAccent = { wallpaperAccent = it }
        ) }

        // ── 2. Windows ──
        // Also a haze source — a panel opened over a maximized app window
        // should blur that window's content too, not just the wallpaper.
        PhysicalCoordinates { WindowManager(
            windows = uiState.openWindows,
            activeWindowId = uiState.activeWindowId,
            isDark = isDarkNow,
            viewModel = viewModel,
            hazeState = windowHazeState,
            accent = wallpaperAccent,
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = if (uiState.isTaskbarVisible) taskbarDp + 8.dp else 0.dp)
                // Not while a web page is on screen: blurring a live WebView flickers (see LiveWebContent).
                .then(
                    if (uiState.transparencyEffects && io.github.norbertweb.bluebird.ui.components.LiveWebContent.count == 0)
                        Modifier.hazeSource(state = hazeState)
                    else Modifier
                )
        ) }

        // ── 3. Scrim ──
        val anyOverlay = uiState.isStartMenuOpen || uiState.isActionCenterOpen ||
                uiState.isCalendarOpen ||
                uiState.isSearchOpen || uiState.isWidgetsOpen || uiState.isPowerMenuOpen
        AnimatedVisibility(
            visible = anyOverlay,
            enter = fadeIn(tween(150)),
            exit = fadeOut(tween(150))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x40000000))
                    .pointerInput(Unit) { detectTapGestures(onTap = { viewModel.dismissAllOverlays() }) }
            )
        }

        // Windows 11 "Left" alignment (wide screens only): Start, Search and Power open on the left,
        // and Widgets opens on the right, above its button.
        val leftShell = io.github.norbertweb.bluebird.ui.components.TaskbarAlignment.leftActive()

        // ── 4. Widgets ──
        AnimatedVisibility(
            visible = uiState.isWidgetsOpen,
            modifier = Modifier.align(if (leftShell) Alignment.CenterEnd else Alignment.CenterStart),
            enter = slideInHorizontally(animationSpec = spring(stiffness = Spring.StiffnessMediumLow), initialOffsetX = { AppDirection.sign * if (leftShell) it else -it }),
            exit = slideOutHorizontally(animationSpec = spring(stiffness = Spring.StiffnessMediumLow), targetOffsetX = { AppDirection.sign * if (leftShell) it else -it })
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .padding(bottom = if (uiState.isTaskbarVisible) taskbarDp + 8.dp else 0.dp)
                    .pointerInput(Unit) { detectTapGestures { /* consume */ } }
            ) {
                WidgetsPanel(uiState = uiState, viewModel = viewModel, hazeState = hazeState, accent = wallpaperAccent)
            }
        }

        val shellAlignment = if (leftShell) Alignment.BottomStart else Alignment.BottomCenter
        val shellStart = if (leftShell) 8.dp else 0.dp

        // ── 5. Start Menu ──
        AnimatedVisibility(
            visible = uiState.isStartMenuOpen,
            modifier = Modifier.align(shellAlignment),
            enter = slideInVertically(animationSpec = spring(stiffness = Spring.StiffnessMediumLow), initialOffsetY = { it / 3 }) + fadeIn(tween(200)),
            exit = slideOutVertically(animationSpec = spring(stiffness = Spring.StiffnessMediumLow), targetOffsetY = { it / 3 }) + fadeOut(tween(150))
        ) {
            Box(
                modifier = Modifier
                    .padding(bottom = if (uiState.isTaskbarVisible) taskbarDp + 14.dp else 8.dp)
                    .padding(start = shellStart)
                    .pointerInput(Unit) { detectTapGestures { /* consume */ } }
            ) {
                StartMenu(uiState = uiState, viewModel = viewModel, hazeState = hazeState, accent = wallpaperAccent)
            }
        }

        // ── 6. Power Menu ──
        AnimatedVisibility(
            visible = uiState.isPowerMenuOpen,
            modifier = Modifier.align(shellAlignment),
            enter = slideInVertically(initialOffsetY = { it / 4 }) + fadeIn(tween(150)),
            exit = slideOutVertically(targetOffsetY = { it / 4 }) + fadeOut(tween(100))
        ) {
            Box(
                modifier = Modifier
                    .padding(bottom = if (uiState.isTaskbarVisible) taskbarDp + 18.dp else 12.dp)
                    .padding(start = if (leftShell) 160.dp else 0.dp, end = if (leftShell) 0.dp else 160.dp)
                    .pointerInput(Unit) { detectTapGestures { /* consume */ } }
            ) {
                PowerMenu(
                    isDark = isDarkNow,
                    hazeState = hazeState,
                    accent = wallpaperAccent,
                    onAction = { action ->
                        viewModel.dismissAllOverlays()
                        viewModel.performPowerAction(context, action)
                    }
                )
            }
        }

        // ── 7. Action Center ──
        AnimatedVisibility(
            visible = uiState.isActionCenterOpen,
            modifier = Modifier.align(Alignment.BottomEnd),
            enter = slideInVertically(animationSpec = spring(stiffness = Spring.StiffnessMediumLow), initialOffsetY = { it / 3 }) + fadeIn(tween(200)),
            exit = slideOutVertically(animationSpec = spring(stiffness = Spring.StiffnessMediumLow), targetOffsetY = { it / 3 }) + fadeOut(tween(150))
        ) {
            Box(
                modifier = Modifier
                    .padding(bottom = if (uiState.isTaskbarVisible) taskbarDp + 14.dp else 8.dp)
                    .padding(end = 8.dp)
                    .pointerInput(Unit) { detectTapGestures { /* consume */ } }
            ) {
                ActionCenter(uiState = uiState, viewModel = viewModel, hazeState = hazeState, accent = wallpaperAccent)
            }
        }

        // ── 7b. Calendar ── opened by tapping the taskbar clock/date, separate
        // from Action Center (wifi/volume/battery). Same corner, same motion.
        AnimatedVisibility(
            visible = uiState.isCalendarOpen,
            modifier = Modifier.align(Alignment.BottomEnd),
            enter = slideInVertically(animationSpec = spring(stiffness = Spring.StiffnessMediumLow), initialOffsetY = { it / 3 }) + fadeIn(tween(200)),
            exit = slideOutVertically(animationSpec = spring(stiffness = Spring.StiffnessMediumLow), targetOffsetY = { it / 3 }) + fadeOut(tween(150))
        ) {
            Box(
                modifier = Modifier
                    .padding(bottom = if (uiState.isTaskbarVisible) taskbarDp + 14.dp else 8.dp)
                    .padding(end = 8.dp)
                    .pointerInput(Unit) { detectTapGestures { /* consume */ } }
            ) {
                CalendarFlyout(hazeState = hazeState, accent = wallpaperAccent)
            }
        }

        // ── 8. Search ──
        AnimatedVisibility(
            visible = uiState.isSearchOpen,
            modifier = Modifier.align(shellAlignment),
            enter = slideInVertically(animationSpec = spring(stiffness = Spring.StiffnessMediumLow), initialOffsetY = { it / 3 }) + fadeIn(tween(200)),
            exit = slideOutVertically(targetOffsetY = { it / 3 }) + fadeOut(tween(150))
        ) {
            Box(
                modifier = Modifier
                    .padding(bottom = if (uiState.isTaskbarVisible) taskbarDp + 14.dp else 8.dp)
                    .padding(start = shellStart)
                    .pointerInput(Unit) { detectTapGestures { /* consume */ } }
            ) {
                SearchOverlay(uiState = uiState, viewModel = viewModel, hazeState = hazeState, accent = wallpaperAccent)
            }
        }

        // ── 9. Taskbar ──
        AnimatedVisibility(
            visible = uiState.isTaskbarVisible,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = slideInVertically(initialOffsetY = { it }),
            exit = slideOutVertically(targetOffsetY = { it })
        ) {
            bluebirdTaskbar(
                uiState = uiState,
                viewModel = viewModel,
                hazeState = hazeState,
                accent = wallpaperAccent,
                // Was previously forced to a hardcoded 44.dp here regardless of the
                // user's actual taskbar height setting (Compact/Normal/Large all have
                // different real heights) — that mismatch meant Compact left dead
                // space in this box while Large could clip/overflow it. bluebirdTaskbar
                // already sizes itself correctly via its own settings-driven height
                // internally, so just measure whatever it actually renders at instead
                // of fighting it with an external fixed height.
                modifier = Modifier
                    .fillMaxWidth()
                    .onGloballyPositioned { taskbarHeightPx = it.size.height.toFloat() }
            )
        }

        // ── 10. Wallpaper Picker Dialog ──
        if (uiState.isWallpaperPickerOpen) {
            WallpaperPickerDialog(
                target = uiState.wallpaperPickerTarget,
                currentWallpaper = uiState.wallpaper,
                isDark = isDarkNow,
                onSelectBuiltIn = { index -> viewModel.setBuiltInWallpaper(index, uiState.wallpaperPickerTarget) },
                onBrowse = { wallpaperPicker.launch("image/*") },
                onDismiss = { viewModel.closeWallpaperPicker() }
            )
        }

        // ── 11. Undo toast — "Moved/Copied/Deleted N items · Undo", shared by
        //    Desktop and File Explorer since both route through the same
        //    ViewModel-level showUndoAction()/performUndo(). ──
        AnimatedVisibility(
            visible = uiState.undoAction != null,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = if (uiState.isTaskbarVisible) taskbarDp + 20.dp else 16.dp),
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit  = slideOutVertically(targetOffsetY = { it }) + fadeOut()
        ) {
            uiState.undoAction?.let { action ->
                UndoToast(
                    label   = action.label,
                    isDark  = isDarkNow,
                    onUndo  = { viewModel.performUndo() },
                    onClose = { viewModel.dismissUndo() }
                )
            }
        }

        // ── 12. Notification Toasts — floating bluebird-style popups, drawn above
        //    everything else (windows, overlays, taskbar) so a new notification
        //    is always visible regardless of what's currently open. ──
        NotificationToastHost(
            toasts    = activeToasts,
            isDark    = isDarkNow,
            textScale = textScale,
            maxVisible = MAX_TOASTS_ON_SCREEN,
            modifier  = Modifier.padding(bottom = if (uiState.isTaskbarVisible) taskbarDp + 8.dp else 0.dp),
            onDismiss = { id -> activeToasts.removeAll { it.id == id } },
            onOpen    = { toast ->
                toast.packageName?.let { pkg ->
                    try {
                        context.packageManager.getLaunchIntentForPackage(pkg)
                            ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            ?.let { context.startActivity(it) }
                    } catch (e: Exception) { e.printStackTrace() }
                }
            },
            onAction  = { url ->
                if (url == io.github.norbertweb.bluebird.AppLinks.ACTION_OPEN_BPK_GUIDE) {
                    // BPK reminder → the BPK developer guide in the Bluebird repository
                    io.github.norbertweb.bluebird.AppLinks.openBpkGuide(context)
                } else if (url == io.github.norbertweb.bluebird.AppLinks.ACTION_SHARE_APP) {
                    // "Share Bluebird" tip → Android share sheet carrying the Uptodown link
                    io.github.norbertweb.bluebird.AppLinks.shareApp(context, context.getString(R.string.share_bluebird))
                } else try {
                    context.startActivity(
                        Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                } catch (e: Exception) { e.printStackTrace() }
            }
        )

        // ── 13. Scheduled pop-ups (set as default launcher / feedback).
        //    Drawn after the taskbar and every window, so the sheet covers all of it. ──
        ScheduledPopups(busy = anyOverlay)

        // ── 14. Windows 11 "Shutting down" / "Restarting" screen. LAST so it covers everything. ──
        io.github.norbertweb.bluebird.ui.components.PowerTransitionOverlay()

        }   // end of the desktop area kept inside the system bars
        }   // end of CompositionLocalProvider(LocalSystemBarStyle)

        // Context menus: drawn inside this window so they get the same real blur as Start / Search.
        // Kept OUTSIDE the padded area on purpose: menu positions are window coordinates, and this
        // layer must start at the window's own corner.
        io.github.norbertweb.bluebird.ui.components.MenuHostLayer()
    }
}

/**
 * Decides, once per app launch, whether the "make Bluebird your home screen" sheet or the feedback sheet
 * is due (see PopupSchedule for the rules) and hosts it. Never shows two in one launch, never while a
 * Start / Search / Action Center style panel is open, and never right on top of the start-up tips.
 */
@Composable
private fun ScheduledPopups(busy: Boolean) {
    val ctx = LocalContext.current
    // 0 = nothing, 1 = default launcher, 2 = feedback, 3 = privacy choices (Uptodown edition only).
    // Saveable so a rotation does not lose an open sheet.
    var scheduled by rememberSaveable { mutableStateOf(0) }
    val busyNow by rememberUpdatedState(busy)

    // Update prompt (Uptodown edition only). Checked on every return to the desktop, because a launcher can
    // stay alive for days; "Remind me later" keeps it quiet for a day.
    var showUpdate by rememberSaveable { mutableStateOf(false) }
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    LaunchedEffect(lifecycleOwner) {
        if (!Edition.IS_FULL) return@LaunchedEffect
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            kotlinx.coroutines.delay(4_000)
            if (showUpdate || !editionUpdatePromptDue(ctx)) return@repeatOnLifecycle
            while (busyNow || scheduled != 0) kotlinx.coroutines.delay(3_000)
            PopupSession.promptShown = true
            showUpdate = true
        }
    }

    LaunchedEffect(Unit) {
        if (PopupSession.promptShown || scheduled != 0) return@LaunchedEffect
        // Tips appear at ~2.5 s and the BPK reminder at ~8.5 s: wait until those are out of the way.
        kotlinx.coroutines.delay(14_000)
        while (busyNow) kotlinx.coroutines.delay(3_000)
        if (PopupSession.promptShown) return@LaunchedEffect
        val now = System.currentTimeMillis()
        when {
            // Privacy choices (Uptodown edition only): currently switched off, see PopupSchedule.PRIVACY_PROMPT_ENABLED.
            Edition.IS_FULL && PopupSchedule.PRIVACY_PROMPT_ENABLED && !Edition.consentAsked(ctx) && PopupSchedule.shouldShowPrivacy(ctx, now) -> {
                PopupSession.promptShown = true
                scheduled = 3
            }
            PopupSchedule.shouldShowDefaultLauncher(ctx, AppLinks.isDefaultLauncher(ctx), now) -> {
                PopupSession.promptShown = true
                PopupSchedule.markDefaultShown(ctx, now)
                scheduled = 1
            }
            PopupSchedule.shouldShowFeedback(ctx, now) -> {
                PopupSession.promptShown = true
                PopupSchedule.markFeedbackShown(ctx, now)
                scheduled = 2
            }
        }
    }

    when (scheduled) {
        1 -> DefaultLauncherPrompt(
            onFinished = { outcome ->
                PopupSchedule.recordDefaultOutcome(ctx, outcome, AppLinks.isDefaultLauncher(ctx))
                scheduled = 0
            }
        )
        2 -> FeedbackPrompt(
            onFinished = { outcome ->
                PopupSchedule.recordFeedbackOutcome(ctx, outcome)
                scheduled = 0
            }
        )
        3 -> TelemetryConsentPrompt(onFinished = { scheduled = 0 })
    }

    if (showUpdate) EditionUpdatePrompt(onFinished = { showUpdate = false })
}

@Composable
private fun UndoToast(
    label: String,
    isDark: Boolean,
    onUndo: () -> Unit,
    onClose: () -> Unit
) {
    val bg = if (isDark) Color(0xFF2B2B2B) else Color(0xFF323232)
    Surface(
        shape    = RoundedCornerShape(6.dp),
        color    = bg,
        shadowElevation = 8.dp
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, color = Color.White, fontSize = 13.sp, modifier = Modifier.padding(end = 12.dp))
            TextButton(onClick = onUndo) {
                Text(stringResource(R.string.undo), color = Color(0xFF66B3FF), fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            }
            IconButton(onClick = onClose, modifier = Modifier.size(28.dp)) {
                Icon(FluentIcon.Close, contentDescription = stringResource(R.string.common_dismiss), tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(16.dp))
            }
        }
    }
}

// ── 11. Custom Windows 11 Power Menu Layout ──
//
// Previously fully hand-rolled: flat hex colors (#252B32/#E8ECF0), a plain
// Modifier.shadow(), no relation at all to DS/StartMenu/SearchOverlay. It
// was the most visibly "different app" surface in Bluebird — now it shares
// the same glass material, corner radius language, and soft-shadow as
// every other flyout.
@Composable
fun PowerMenu(
    isDark: Boolean,
    hazeState: HazeState,
    accent: Color,
    onAction: (PowerAction) -> Unit,
    modifier: Modifier = Modifier
) {
    val cornerRadius = 12.dp
    val borderColor = if (isDark) DS.borderDark else DS.borderLight
    val textColor = if (isDark) bluebirdColors.TextPrimary else bluebirdColors.TextPrimaryLight

    Box(
        modifier = modifier
            .width(150.dp)
            .softShadow(cornerRadius = cornerRadius, blurRadius = 24.dp, alpha = 0.24f, offsetY = 8.dp)
            .hazeMaterial(hazeState, windowsAcrylic(accent, isDark), RoundedCornerShape(cornerRadius))
            .border(1.dp, borderColor, RoundedCornerShape(cornerRadius))
    ) {
        Column(
            modifier = Modifier.padding(vertical = 4.dp)
        ) {
            PowerMenuItem(
                label = stringResource(R.string.sleep),
                icon = FluentIcon.BedtimeOff,
                textColor = textColor,
                onClick = { onAction(PowerAction.SLEEP) }
            )
            PowerMenuItem(
                label = stringResource(R.string.shut_down_2),
                icon = FluentIcon.Power,
                textColor = textColor,
                onClick = { onAction(PowerAction.SHUTDOWN) } // Corrected enum variable mapping name
            )
            PowerMenuItem(
                label = stringResource(R.string.restart),
                icon = FluentIcon.RestartAlt,
                textColor = textColor,
                onClick = { onAction(PowerAction.RESTART) }
            )
        }
    }
}

@Composable
private fun PowerMenuItem(
    label: String,
    icon: ImageVector,
    textColor: Color,
    onClick: () -> Unit
) {
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = Motion.micro(),
        label = "powerMenuItemPress"
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(RoundedCornerShape(6.dp))
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        pressed = true
                        tryAwaitRelease()
                        pressed = false
                    },
                    onTap = { onClick() }
                )
            }
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = textColor.copy(alpha = 0.75f),
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = label,
            color = textColor,
            fontSize = 13.sp,
            fontWeight = FontWeight.Normal
        )
    }
}

@Composable
fun WallpaperPickerDialog(
    target: WallpaperTarget,
    currentWallpaper: io.github.norbertweb.bluebird.WallpaperState,
    isDark: Boolean,
    onSelectBuiltIn: (Int) -> Unit,
    onBrowse: () -> Unit,
    onDismiss: () -> Unit
) {
    val textColor = if (isDark) bluebirdColors.TextPrimary else bluebirdColors.TextPrimaryLight

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(
                    if (target == WallpaperTarget.LOCK_SCREEN) FluentIcon.Lock else FluentIcon.WallpaperIcon,
                    null, tint = bluebirdColors.AccentBlue, modifier = Modifier.size(20.dp)
                )
                Text(if (target == WallpaperTarget.LOCK_SCREEN) stringResource(R.string.lock_screen_wallpaper) else stringResource(R.string.desktop_wallpaper), fontWeight = FontWeight.Medium)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(stringResource(R.string.choose_a_gradient_theme), style = MaterialTheme.typography.labelMedium, color = textColor.copy(alpha = 0.7f))

                val names = listOf(stringResource(R.string.blue_bloom), stringResource(R.string.sunset_purple), stringResource(R.string.forest_green), stringResource(R.string.deep_space), stringResource(R.string.aurora))
                wallpaperGradients.forEachIndexed { index, gradient ->
                    val isSelected = if (target == WallpaperTarget.HOME)
                        currentWallpaper.homeWallpaperIndex == index && currentWallpaper.homeWallpaperUri.isEmpty()
                    else
                        currentWallpaper.lockWallpaperIndex == index && currentWallpaper.lockWallpaperUri.isEmpty()

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .border(if (isSelected) 2.dp else 0.dp, bluebirdColors.AccentBlue, RoundedCornerShape(8.dp))
                            .clickable { onSelectBuiltIn(index) }
                            .padding(2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(80.dp, 44.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(Brush.linearGradient(gradient)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) Icon(FluentIcon.Checkmark, null, tint = Color.White, modifier = Modifier.size(20.dp))
                        }
                        Text(names[index], color = textColor, fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal)
                    }
                }

                Divider(color = textColor.copy(alpha = 0.1f))
                Text(stringResource(R.string.or_choose_a_custom_photo), style = MaterialTheme.typography.labelMedium, color = textColor.copy(alpha = 0.7f))
                OutlinedButton(
                    onClick = onBrowse,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = bluebirdColors.AccentBlue),
                    border = BorderStroke(1.dp, bluebirdColors.AccentBlue)
                ) {
                    Icon(FluentIcon.Image, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.browse_gallery))
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.program_done)) }
        }
    )
}

@Composable
fun LockScreenOverlay(
    wallpaper: io.github.norbertweb.bluebird.WallpaperState,
    userProfile: io.github.norbertweb.bluebird.UserProfile,
    onUnlock: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures(onTap = { onUnlock() })
            },
        contentAlignment = Alignment.Center
    ) {
        // Wallpaper
        if (wallpaper.lockWallpaperUri.isNotEmpty()) {
            AsyncImage(
                model = Uri.parse(wallpaper.lockWallpaperUri),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else {
            val gradient = wallpaperGradients[wallpaper.lockWallpaperIndex % wallpaperGradients.size]
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            gradient,
                            start = Offset(0f, 0f),
                            end = androidx.compose.ui.geometry.Offset(2000f, 1200f)
                        )
                    )
            )
        }

        // Overlay
        Box(modifier = Modifier.fillMaxSize().background(Color(0x44000000)))

        // Lock screen content
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            val cal = remember { java.util.Calendar.getInstance() }
            val hour = cal.get(java.util.Calendar.HOUR_OF_DAY)
            val min = cal.get(java.util.Calendar.MINUTE)
            val amPm = if (hour < 12) "AM" else "PM"
            val displayHour = if (hour % 12 == 0) 12 else hour % 12
            val sdf = java.text.SimpleDateFormat("EEEE, MMMM d", java.util.Locale.getDefault())

            Text(
                "$displayHour:${min.toString().padStart(2, '0')} $amPm",
                style = MaterialTheme.typography.displayLarge,
                color = Color.White,
                fontWeight = FontWeight.Light
            )
            Text(sdf.format(cal.time), color = Color.White.copy(alpha = 0.8f), fontSize = 18.sp)

            Spacer(Modifier.height(24.dp))

            if (userProfile.profilePicturePath.isNotEmpty()) {
                AsyncImage(
                    model = Uri.parse(userProfile.profilePicturePath),
                    contentDescription = null,
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .border(2.dp, Color.White.copy(alpha = 0.5f), CircleShape),
                    contentScale = ContentScale.Crop
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .background(bluebirdColors.AccentBlue.copy(alpha = 0.8f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        userProfile.userName.firstOrNull()?.toString()?.uppercase() ?: "U",
                        color = Color.White,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Text(userProfile.userName, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Medium)
            Text(stringResource(R.string.tap_anywhere_to_unlock), color = Color.White.copy(alpha = 0.6f), fontSize = 13.sp)

            Spacer(Modifier.height(8.dp))
            Icon(FluentIcon.LockOpen, null, tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(28.dp))
        }
    }
}
