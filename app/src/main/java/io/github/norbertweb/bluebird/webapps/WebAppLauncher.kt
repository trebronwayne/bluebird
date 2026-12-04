package io.github.norbertweb.bluebird.webapps

import android.app.ActivityOptions
import android.content.Context
import android.content.Intent
import android.graphics.Rect
import android.net.Uri
import io.github.norbertweb.bluebird.LauncherScreen
import io.github.norbertweb.bluebird.LauncherViewModel
import io.github.norbertweb.bluebird.browser.pwa.PwaApp
import io.github.norbertweb.bluebird.browser.pwa.PwaInstaller
import io.github.norbertweb.bluebird.browser.pwa.PwaRepository

/**
 * Single place that decides how an installed app opens: in a Bluebird window (taskbar, Start and
 * desktop all treat it as a normal window), as a freeform Android window, or the plain Android way.
 * Works for Chrome-installed web apps ("com.x.webapk"), Bluebird Browser apps ("pwa:<id>") and,
 * when enabled, any Android app.
 */
object WebAppLauncher {
    private var cascade = 0

    /** @return true when the launch was fully handled here; false = caller should launch normally. */
    fun launch(context: Context, vm: LauncherViewModel, packageName: String, label: String): Boolean {
        if (packageName.startsWith("pwa:")) {
            val app = PwaRepository(context).find(packageName.removePrefix("pwa:")) ?: return true   // stale entry: nothing to open
            openPwa(context, vm, app); return true
        }
        val web = WebApks.read(context, packageName)
        val mode = when {
            web != null -> WebAppSettings.modeFor(context, packageName)
            WebAppSettings.freeformAllApps(context) -> WebAppLaunchMode.FREEFORM
            else -> WebAppLaunchMode.ANDROID
        }
        return when (mode) {
            WebAppLaunchMode.BLUEBIRD_WINDOW -> if (web != null) { openInWindow(context, vm, web); true } else false
            WebAppLaunchMode.FREEFORM -> launchFreeform(context, context.packageManager.getLaunchIntentForPackage(packageName))
            WebAppLaunchMode.ANDROID -> false
        }
    }

    /** Opens a Bluebird-installed web app according to its launch mode. */
    fun openPwa(context: Context, vm: LauncherViewModel, app: PwaApp) {
        when (WebAppSettings.modeFor(context, "pwa:${app.id}")) {
            WebAppLaunchMode.BLUEBIRD_WINDOW -> openWindow(context, vm, "pwa:${app.id}", "pwa:${app.id}", app.name, "pwa_icons/${app.iconFile}")
            WebAppLaunchMode.FREEFORM -> launchFreeform(context, PwaInstaller.launchIntent(context, app))
            WebAppLaunchMode.ANDROID -> runCatching { context.startActivity(PwaInstaller.launchIntent(context, app).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        }
    }

    /** For callers that only have a Context (the browser's Apps panel, Settings). */
    fun openPwaFromContext(context: Context, pwaId: String) {
        val app = PwaRepository(context).find(pwaId) ?: return
        val vm = LauncherVmAccess.from(context)
        if (vm != null) openPwa(context, vm, app)
        else runCatching { context.startActivity(PwaInstaller.launchIntent(context, app).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }

    fun openInWindow(context: Context, vm: LauncherViewModel, web: WebApkInfo) {
        val icon = WebApks.ensureIcon(context, web.packageName)
        openWindow(context, vm, "webapk:${web.packageName}", web.packageName, web.name, icon)
    }

    /** The window is keyed by the app's package/pwa id, so a pinned taskbar icon lights up while it runs. */
    private fun openWindow(context: Context, vm: LauncherViewModel, windowId: String, packageKey: String, name: String, iconRelPath: String) {
        vm.dismissAllOverlays()
        vm.openWindow(
            screen = LauncherScreen.WEB_APP_VIEWER,
            extras = mapOf(
                "bpkAppId" to windowId,
                "bpkAppName" to name,
                "appPackageName" to packageKey,
                "windowTitle" to name
            ),
            customIconPath = iconRelPath
        )
    }

    /** Starts the app's real Android task as a freeform window (needs device freeform support, see Settings). */
    fun launchFreeform(context: Context, intent: Intent?): Boolean {
        intent ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val dm = context.resources.displayMetrics
        val pct = WebAppSettings.freeformPercent(context) / 100f
        val w = (dm.widthPixels * pct).toInt()
        val h = (dm.heightPixels * pct).toInt()
        val step = (dm.density * 28).toInt() * (cascade++ % 6)
        val left = ((dm.widthPixels - w) / 2 + step - (dm.density * 56).toInt()).coerceIn(0, dm.widthPixels - w)
        val top = ((dm.heightPixels - h) / 2 + step - (dm.density * 56).toInt()).coerceIn(0, dm.heightPixels - h)
        val options = ActivityOptions.makeBasic()
        options.setLaunchBounds(Rect(left, top, left + w, top + h))
        runCatching { ActivityOptions::class.java.getMethod("setLaunchWindowingMode", Int::class.javaPrimitiveType).invoke(options, 5) }
        if (android.os.Build.VERSION.SDK_INT >= 30) runCatching { context.display?.displayId?.let { options.setLaunchDisplayId(it) } }
        return runCatching { context.startActivity(intent, options.toBundle()); true }.getOrDefault(false)
    }

    /** Opens the genuine Chrome-installed app, ignoring every Bluebird preference. */
    fun launchAndroid(context: Context, packageName: String) {
        context.packageManager.getLaunchIntentForPackage(packageName)?.let {
            runCatching { context.startActivity(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        }
    }

    /** Opens [url] in a new tab of Bluebird's own browser window. */
    fun openInBluebirdBrowser(context: Context, url: String) {
        BrowserLinkBus.pending.value = url
        val vm = LauncherVmAccess.from(context)
        if (vm != null) vm.openWindow(LauncherScreen.BROWSER)
    }

    /** Opens [url] with whatever browser Android has as default. */
    fun openInSystemBrowser(context: Context, uri: Uri) {
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri).addCategory(Intent.CATEGORY_BROWSABLE).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }

    /** Removes a Bluebird-installed app and closes any window it has open. */
    fun uninstallPwa(context: Context, pwaId: String) {
        val repo = PwaRepository(context)
        val app = repo.find(pwaId) ?: return
        LauncherVmAccess.from(context)?.let { vm ->
            vm.uiState.value.openWindows
                .filter { it.screen == LauncherScreen.WEB_APP_VIEWER && it.extras["bpkAppId"] == "pwa:$pwaId" }
                .forEach { vm.closeWindow(it.id) }
        }
        PwaInstaller.uninstall(context, app)
    }
}
