package io.github.norbertweb.bluebird.ui.components

import android.content.Context
import android.os.Environment
import android.widget.Toast
import java.io.File

/**
 * Creating desktop shortcuts for installed apps from anywhere (Start menu, taskbar, ...).
 *
 * Every call makes a NEW shortcut ("TikTok", "TikTok (2)", ...) and nothing is remembered about
 * which apps already have one, so the same app can be added as many times as the user likes (for
 * example two TikTok shortcuts, one renamed and given a different icon in Properties). The desktop
 * folder is watched, so the new icon appears on its own.
 */
object DesktopShortcuts {

    /** Adds an app shortcut for [packageName] to the desktop. Returns true if it was created. */
    fun addApp(context: Context, packageName: String): Boolean {
        val pm = context.packageManager
        val label = if (packageName.startsWith("pwa:"))
            io.github.norbertweb.bluebird.browser.pwa.PwaRepository(context).find(packageName.removePrefix("pwa:"))?.name ?: packageName
        else runCatching { pm.getApplicationLabel(pm.getApplicationInfo(packageName, 0)).toString() }
            .getOrDefault(packageName)
        val safe = label.replace('/', '_').ifBlank { packageName }
        val created = runCatching {
            val dir = File(Environment.getExternalStorageDirectory(), "Desktop").apply { mkdirs() }
            var file = File(dir, "$safe.desktop")
            var n = 2
            while (file.exists()) { file = File(dir, "$safe ($n).desktop"); n++ }
            file.writeText("type=app\npackage=$packageName\nlabel=$label\n")
            true
        }.getOrDefault(false)
        Toast.makeText(
            context,
            if (created) "Added $label to desktop" else "Could not add to desktop. Check Bluebird's file access.",
            Toast.LENGTH_SHORT
        ).show()
        return created
    }
}
