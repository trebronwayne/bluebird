package io.github.norbertweb.bluebird.ui.components

import android.content.Context
import android.os.Environment
import io.github.norbertweb.bluebird.i18n.Toast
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

    /**
     * Adds one shortcut per entry. Each entry is (key, label), where key is an installed app's package
     * name, "pwa:<id>" for a web app, or "bluebird:<SCREEN>" for one of Bluebird's own apps. Like
     * [addApp] it always makes NEW files ("Calculator", "Calculator (2)", ...), so an app that is already
     * on the desktop is simply added again, the way Windows 11 does. Shows no toast. Returns how many
     * shortcuts were created.
     */
    fun addMany(entries: List<Pair<String, String>>): Int {
        val dir = File(Environment.getExternalStorageDirectory(), "Desktop")
        runCatching { dir.mkdirs() }
        var created = 0
        for ((key, label) in entries) {
            val safe = label.replace('/', '_').ifBlank { key.replace('/', '_').replace(':', '_') }
            val ok = runCatching {
                var file = File(dir, "$safe.desktop")
                var n = 2
                while (file.exists()) { file = File(dir, "$safe ($n).desktop"); n++ }
                val body = if (key.startsWith("bluebird:"))
                    "type=app\nlabel=$label\nbluebirdScreen=${key.removePrefix("bluebird:")}\n"
                else
                    "type=app\npackage=$key\nlabel=$label\n"
                file.writeText(body)
                true
            }.getOrDefault(false)
            if (ok) created++
        }
        return created
    }

    /** Adds an app shortcut for [packageName] to the desktop. Returns true if it was created. */
    fun addApp(context: Context, packageName: String): Boolean {
        val pm = context.packageManager
        val label = if (packageName.startsWith("pwa:"))
            io.github.norbertweb.bluebird.browser.pwa.PwaRepository(context).find(packageName.removePrefix("pwa:"))?.name ?: packageName
        else if (io.github.norbertweb.bluebird.ProfileApps.isKey(packageName))
            io.github.norbertweb.bluebird.ProfileApps.info(context, packageName)?.label?.toString() ?: packageName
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
            io.github.norbertweb.bluebird.i18n.ui(context, if (created) "Added $label to desktop" else "Could not add to desktop. Check Bluebird's file access."),
            Toast.LENGTH_SHORT
        ).show()
        return created
    }
}
