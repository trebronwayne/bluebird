package io.github.norbertweb.bluebird

import io.github.norbertweb.bluebird.ui.components.applySystemBarVisibility
import io.github.norbertweb.bluebird.browser.ui.BrowserLinks
import io.github.norbertweb.bluebird.ui.components.FlyoutHooks
import io.github.norbertweb.bluebird.crash.CrashReporter
import io.github.norbertweb.bluebird.edition.Edition
import io.github.norbertweb.bluebird.ui.components.LocalTransparencyEnabled
import io.github.norbertweb.bluebird.ui.components.NotificationCenter
import io.github.norbertweb.bluebird.ui.components.trimAppIconCache
import android.content.ComponentCallbacks2
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.os.Bundle
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import io.github.norbertweb.bluebird.ui.screens.CalendarReminders
import io.github.norbertweb.bluebird.ui.screens.DesktopScreen
import io.github.norbertweb.bluebird.ui.screens.SetupScreen
import io.github.norbertweb.bluebird.ui.theme.LocalTextScale
import io.github.norbertweb.bluebird.ui.theme.bluebirdTheme

class MainActivity : ComponentActivity() {

    private val viewModel: LauncherViewModel by viewModels()

    // Context wrapper — handles Views and XML inflation outside Compose
    override fun attachBaseContext(base: Context) {
        val desktopContext = DesktopModeHelper.buildDesktopContext(base)
        super.attachBaseContext(io.github.norbertweb.bluebird.i18n.BluebirdLanguages.wrapContext(desktopContext))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        // Crashes are recorded to a local file only (nothing is uploaded). Installed first, so it covers
        // everything below. If the last run crashed, a "Bluebird crashed" window opens with an email button.
        CrashReporter.install(this)
        // Saved colour style (Bluebird, Windows 11, …) must be in place before the first frame.
        io.github.norbertweb.bluebird.ui.theme.ThemeSettings.load(this)
        DisplaySettings.load(this)
        io.github.norbertweb.bluebird.ui.components.BlurPrefs.load(this)
        // Uptodown edition only (does nothing in the F-Droid / IzzyOnDroid / GitHub edition): puts the person's saved
        // privacy choices into effect. Analytics and crash upload are on unless turned off.
        Edition.onAppCreate(application)
        Edition.property("display_size", DisplaySettings.size.id)
        if (savedInstanceState == null) Edition.event("app_open")
        installSplashScreen()
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) CrashReporter.showPendingReport(this)

        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_FULL_USER

        // NOTE: FLAG_KEEP_SCREEN_ON is intentionally NOT set here anymore.
        // It used to be added unconditionally on create AND re-added on every
        // brightness change below, with nothing ever clearing it — so the
        // screen could never time out and turn off, even when the launcher
        // was just sitting idle. The flag is now applied/cleared reactively
        // in setContent() based on uiState.activeMediaPlaybackIds, so it's
        // only held while a video is actually playing (browser or the
        // built-in Media Player), matching normal Android/desktop behavior.
        WindowCompat.setDecorFitsSystemWindows(window, false)
        // Draw behind the navigation bar (3 buttons or gesture pill) instead of hiding it; the taskbar
        // adds the bar's height to itself (see bluebirdTaskbar) so nothing sits underneath the buttons.
        window.navigationBarColor = android.graphics.Color.TRANSPARENT
        if (android.os.Build.VERSION.SDK_INT >= 29) window.isNavigationBarContrastEnforced = false
        hideSystemBars()

        // Buttons on the calendar flyout and the music card open the real apps.
        FlyoutHooks.onOpenCalendar = { viewModel.openWindow(LauncherScreen.CALENDAR) }
        FlyoutHooks.onOpenMediaPlayer = { viewModel.openWindow(LauncherScreen.MEDIA_PLAYER) }
        // Web links from notifications open in Bluebird's own browser window (not the Android browser).
        FlyoutHooks.onOpenUrl = { url ->
            BrowserLinks.open(url)
            viewModel.openWindow(LauncherScreen.BROWSER)
        }
        // Notification buttons whose actionUri is an in-app link, e.g. "bluebird://calendar".
        // (Links starting with https:// are opened in the browser by the flyout itself.)
        FlyoutHooks.onNotificationAction = { uri ->
            when (uri.removePrefix("bluebird://").trim('/').lowercase()) {
                "calendar" -> viewModel.openWindow(LauncherScreen.CALENDAR)
                "media"    -> viewModel.openWindow(LauncherScreen.MEDIA_PLAYER)
                "settings" -> viewModel.openWindow(LauncherScreen.SETTINGS)
                "store"    -> viewModel.openWindow(LauncherScreen.BLUEBIRD_STORE)
                "files"    -> viewModel.openWindow(LauncherScreen.FILE_EXPLORER)
            }
        }

        // Pressing Home while Bluebird is already in front arrives here.
        addOnNewIntentListener { intent ->
            if (intent.hasCategory(android.content.Intent.CATEGORY_HOME)) viewModel.closeOverlays()
        }

        setContent { io.github.norbertweb.bluebird.ui.components.BluebirdDirection {
            val uiState by viewModel.uiState.collectAsState()
            val context = LocalContext.current
            val systemDarkTheme = isSystemInDarkTheme()
            // Mode: System by default; Light / Dark when the user picks one in Settings → Colors.
            val themeIsDark = when (uiState.appTheme) {
                AppTheme.LIGHT -> false
                AppTheme.DARK, AppTheme.SPECIAL -> true
                else -> systemDarkTheme
            }

            // Bluebird's own in-app notifications (calendar reminders etc.) live on the device only.
            LaunchedEffect(Unit) { NotificationCenter.init(context) }

            // Turns each calendar event's reminder into a notification (loops while the launcher is alive,
            // so it must stay in its own LaunchedEffect).
            LaunchedEffect(Unit) { CalendarReminders.run(context) }

            // Tips are the only thing left that's shown on a schedule like this
            // (Bluebird's own in-app notifications are started just above and are
            // separate from tips). Both calls are no-ops most of the
            // time — maybeShowScheduledTip() only actually posts a toast once
            // every ~6h, and checkForUpdateTip() only posts once per version
            // bump — so it's safe to call on every launch/recomposition.
            // NOTE: tips are NOT scheduled here any more. The toast host lives in DesktopScreen, which
            // is not composed during first-run setup, so tips raised from here were lost. See
            // DesktopScreen (LaunchedEffect after the desktop appears).

            // Apply the brightness override ONLY while the user has moved the Action Center
            // slider; otherwise follow the system. The override lives in memory only, so an
            // app restart always returns to the system's brightness.
            LaunchedEffect(uiState.brightness, uiState.brightnessOverridden) {
                window?.attributes = window?.attributes?.apply {
                    screenBrightness = if (uiState.brightnessOverridden) uiState.brightness
                    else WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                }
            }

            // Screen stays awake only while something is actually playing media —
            // e.g. a browser video or the built-in Media Player — not just because
            // the launcher app is open. Toggled reactively: FLAG_KEEP_SCREEN_ON is
            // added the moment any player id is added to activeMediaPlaybackIds,
            // and removed the moment the set goes empty, so normal screen-timeout
            // and lock behavior work correctly the rest of the time.
            LaunchedEffect(uiState.activeMediaPlaybackIds.isNotEmpty()) {
                if (uiState.activeMediaPlaybackIds.isNotEmpty()) {
                    window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                } else {
                    window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
            }

            // ── THIS IS THE ACTUAL FIX ────────────────────────────────────────
            // DesktopDensityOverride overrides LocalDensity for the entire
            // Compose tree. Every dp value — padding, font size, component size —
            // is now measured against the io.github.norbertweb.io.github.norbertweb.bluebird density, not the phone's native
            // density. This is equivalent to changing "Smallest width" in Dev Options
            // but works entirely within the app, no root or ADB needed.
            // ─────────────────────────────────────────────────────────────────────
            DesktopDensityOverride(context = context) {
                CompositionLocalProvider(
                    LocalTextScale provides uiState.textScale,
                    LocalTransparencyEnabled provides uiState.transparencyEffects
                ) {
                    // Follows the Android system's light/dark setting by default; the user can force Light or
                    // Dark in Settings → Personalization → Colors → "Choose your mode" (see Theme.kt).
                    bluebirdTheme(darkTheme = themeIsDark) {
                        Surface(modifier = Modifier.fillMaxSize()) {
                            if (!uiState.hasCompletedSetup) {
                                SetupScreen(
                                    viewModel = viewModel,

                                )
                            } else {
                                DesktopScreen(viewModel = viewModel)
                            }
                        }
                    }
                }
            }

            io.github.norbertweb.bluebird.ui.components.MousePointerOverlay()

            BackHandler {
                val state = viewModel.uiState.value
                when {
                    state.isWidgetsOpen -> viewModel.toggleWidgets()
                    state.isStartMenuOpen || state.isActionCenterOpen ||
                            state.isCalendarOpen ||
                            state.isSearchOpen || state.isPowerMenuOpen ||
                            state.isDesktopContextMenuOpen -> viewModel.dismissAllOverlays()
                    state.openWindows.isNotEmpty() -> state.activeWindowId?.let {
                        viewModel.closeWindow(it)
                    }
                    else -> viewModel.dismissAllOverlays()
                }
            } }
        }
    }

    /**
     * Android tells us when memory is getting tight. Bluebird is the home screen, so the best way to stay alive is
     * to be light: let go of cached icons first when memory runs low, and all of them once Bluebird is in the
     * background and Android is looking for processes to stop. They are decoded again when needed.
     */
    @Suppress("DEPRECATION")
    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        when {
            level >= ComponentCallbacks2.TRIM_MEMORY_BACKGROUND -> trimAppIconCache(keep = 0)
            level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL -> trimAppIconCache(keep = 40)
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        // Compose automatically recomposes and re-reads LocalDensity on config
        // change, so DesktopDensityOverride will recompute the target density
        // from the new DisplayMetrics automatically. Nothing extra needed.
        hideSystemBars()
    }

    // Keeps the app list honest after Uninstall (and installs / updates done elsewhere).
    private val packageChangeReceiver = object : android.content.BroadcastReceiver() {
        override fun onReceive(context: android.content.Context, intent: android.content.Intent) {
            // During an update Android sends REMOVED(replacing) then ADDED/REPLACED — wait for the latter.
            if (intent.action == android.content.Intent.ACTION_PACKAGE_REMOVED &&
                intent.getBooleanExtra(android.content.Intent.EXTRA_REPLACING, false)) return
            viewModel.refreshInstalledApps()
        }
    }

    override fun onStart() {
        super.onStart()
        val filter = android.content.IntentFilter().apply {
            addAction(android.content.Intent.ACTION_PACKAGE_REMOVED)
            addAction(android.content.Intent.ACTION_PACKAGE_ADDED)
            addAction(android.content.Intent.ACTION_PACKAGE_REPLACED)
            addDataScheme("package")
        }
        androidx.core.content.ContextCompat.registerReceiver(
            this, packageChangeReceiver, filter, androidx.core.content.ContextCompat.RECEIVER_NOT_EXPORTED
        )
    }

    /** Tells the on-screen mouse pointer (Settings → Bluetooth & devices) where the finger is. */
    override fun dispatchTouchEvent(event: android.view.MotionEvent): Boolean {
        val pointer = io.github.norbertweb.bluebird.ui.components.MousePointer
        if (pointer.enabled &&
            (event.actionMasked == android.view.MotionEvent.ACTION_DOWN || event.actionMasked == android.view.MotionEvent.ACTION_MOVE) &&
            event.getToolType(0) != android.view.MotionEvent.TOOL_TYPE_MOUSE
        ) pointer.target = androidx.compose.ui.geometry.Offset(event.x, event.y)
        return super.dispatchTouchEvent(event)
    }

    override fun onStop() {
        try { unregisterReceiver(packageChangeReceiver) } catch (_: Exception) { }
        super.onStop()
    }

    override fun onResume() {
        super.onResume()
        hideSystemBars()

        viewModel.syncBrightnessFromSystem(this)
        val state = viewModel.uiState.value
        window?.attributes = window?.attributes?.apply {
            screenBrightness = if (state.brightnessOverridden) state.brightness
            else WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemBars()
    }

    private fun hideSystemBars() {
        // Status bar shown/hidden and navigation bar immersive/visible now follow Settings
        // (see SystemBarsPrefs). Called again on resume and focus because Android resets hidden
        // bars whenever a menu or dialog takes focus.
        applySystemBarVisibility()
    }
}
