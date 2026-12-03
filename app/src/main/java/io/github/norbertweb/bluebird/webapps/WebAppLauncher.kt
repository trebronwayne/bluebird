package io.github.norbertweb.bluebird.webapps

import android.app.ActivityOptions
import android.content.Context
import android.content.Intent
import android.graphics.Rect
import io.github.norbertweb.bluebird.LauncherScreen
import io.github.norbertweb.bluebird.LauncherViewModel

/**
 * Single place that decides how an installed package opens: in a Bluebird window (taskbar, Start and
 * desktop all treat it as a normal window), as a freeform Android window, or the plain Android way.
 */
object WebAppLauncher {
    private var cascade = 0

    /** @return true when the launch was fully handled here; false = caller should launch normally. */
    fun launch(context: Context, vm: LauncherViewModel, packageName: String, label: String): Boolean {
        val web = WebApks.read(context, packageName)
        val mode = when {
            web != null -> WebAppSettings.modeFor(context, packageName)
            WebAppSettings.freeformAllApps(context) -> WebAppLaunchMode.FREEFORM
            else -> WebAppLaunchMode.ANDROID
        }
        return when (mode) {
            WebAppLaunchMode.BLUEBIRD_WINDOW -> if (web != null) { openInWindow(context, vm, web); true } else false
            WebAppLaunchMode.FREEFORM -> launchFreeform(context, packageName)
            WebAppLaunchMode.ANDROID -> false
        }
    }

    /** Opens the web app inside a Bluebird window. The window is keyed by the real package, so a pinned taskbar icon lights up. */
    fun openInWindow(context: Context, vm: LauncherViewModel, web: WebApkInfo) {
        val icon = WebApks.ensureIcon(context, web.packageName)
        vm.openWindow(
            screen = LauncherScreen.WEB_APP_VIEWER,
            extras = mapOf(
                "bpkAppId" to "webapk:${web.packageName}",
                "bpkAppName" to web.name,
                "appPackageName" to web.packageName,
                "windowTitle" to web.name
            ),
            customIconPath = icon
        )
    }

    /** Starts the app's real Android task as a freeform window (needs device freeform support, see Settings). */
    fun launchFreeform(context: Context, packageName: String): Boolean {
        val intent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return false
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
        // Not part of the public SDK; honoured on desktop-mode builds, ignored (harmlessly) elsewhere.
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
}
