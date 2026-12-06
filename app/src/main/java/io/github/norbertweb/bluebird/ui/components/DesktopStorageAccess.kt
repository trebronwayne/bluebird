package io.github.norbertweb.bluebird.ui.components

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.core.content.ContextCompat
import java.io.File

/**
 * One place that knows how file access works on each Android version, for the Desktop folder
 * (/storage/emulated/0/Desktop, a raw path in shared storage).
 *
 *  - Android 10 and below (API <= 29): classic runtime permissions. Creating files needs
 *    WRITE_EXTERNAL_STORAGE as well as READ_EXTERNAL_STORAGE (Android 10 also needs
 *    requestLegacyExternalStorage, already set in the manifest).
 *  - Android 11+ (API 30+): scoped storage. The media permissions (READ_EXTERNAL_STORAGE on 11-12,
 *    READ_MEDIA_* on 13+) only expose photos/videos/audio and can NOT create a folder like
 *    /Desktop. The only permission that allows it is "All files access" (MANAGE_EXTERNAL_STORAGE).
 *
 * hasAccess() also tries a real write, so a device that allows the folder by some other route
 * (or an OEM that behaves differently) is never told "not granted" when it is actually fine.
 */
object DesktopStorageAccess {

    /** True on Android 11+, where "All files access" is the permission that matters. */
    val usesAllFilesAccess: Boolean
        get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R

    /** Runtime permissions to request on Android 10 and below. Empty on Android 11+. */
    fun legacyRuntimePermissions(): Array<String> =
        if (usesAllFilesAccess) emptyArray()
        else arrayOf(
            Manifest.permission.READ_EXTERNAL_STORAGE,
            Manifest.permission.WRITE_EXTERNAL_STORAGE
        )

    fun hasAccess(context: Context): Boolean {
        val byPermission =
            if (usesAllFilesAccess) Environment.isExternalStorageManager()
            else legacyRuntimePermissions().all {
                ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
            }
        return byPermission || canWriteDesktop()
    }

    /** Real check: can a file actually be created in the Desktop folder right now? */
    fun canWriteDesktop(): Boolean = try {
        val dir = File(Environment.getExternalStorageDirectory(), "Desktop")
        if (!dir.isDirectory) dir.mkdirs()
        if (!dir.isDirectory) {
            false
        } else {
            val probe = File(dir, ".bluebird_write_test")
            probe.writeText("ok")
            probe.delete()
            true
        }
    } catch (_: Exception) {
        false
    }

    /**
     * Opens the screen where the user can grant access: the per-app "All files access" page on
     * Android 11+ (falling back to the global list, then App info), App info on older versions.
     */
    fun openGrantScreen(context: Context) {
        val pkg = Uri.parse("package:${context.packageName}")
        val attempts = buildList {
            if (usesAllFilesAccess) {
                add(Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, pkg))
                add(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION))
            }
            add(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pkg))
        }
        for (intent in attempts) {
            if (context !is Activity) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            try {
                context.startActivity(intent)
                return
            } catch (_: Exception) {
                // try the next, more general screen
            }
        }
    }
}
