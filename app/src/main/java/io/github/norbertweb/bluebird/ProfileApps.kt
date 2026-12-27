package io.github.norbertweb.bluebird

import android.content.Context
import android.content.Intent
import android.content.pm.LauncherActivityInfo
import android.content.pm.LauncherApps
import android.net.Uri
import android.os.Process
import android.os.UserHandle
import android.os.UserManager

/**
 * Apps from work and clone ("twin") profiles, through Android's LauncherApps (no permission needed).
 * Their key is "user:<serial>:<package>", used wherever a main-profile app uses its package name.
 */
object ProfileApps {
    private const val PREFIX = "user:"

    fun isKey(key: String) = key.startsWith(PREFIX)
    private fun packageOf(key: String) = key.removePrefix(PREFIX).substringAfter(':')

    private fun launcher(c: Context) = c.getSystemService(LauncherApps::class.java)
    private fun users(c: Context) = c.getSystemService(UserManager::class.java)

    private fun userOf(c: Context, key: String): UserHandle? =
        key.removePrefix(PREFIX).substringBefore(':').toLongOrNull()?.let { users(c).getUserForSerialNumber(it) }

    fun info(c: Context, key: String): LauncherActivityInfo? = runCatching {
        userOf(c, key)?.let { launcher(c).getActivityList(packageOf(key), it).firstOrNull() }
    }.getOrNull()

    fun load(c: Context): List<AppInfo> = runCatching {
        users(c).userProfiles.filter { it != Process.myUserHandle() }.flatMap { user ->
            val serial = users(c).getSerialNumberForUser(user)
            runCatching { launcher(c).getActivityList(null, user) }.getOrDefault(emptyList())
                .filter { it.applicationInfo.packageName != c.packageName }
                .distinctBy { it.applicationInfo.packageName }
                .map {
                    AppInfo(
                        name = c.packageManager.getUserBadgedLabel(it.label, user).toString(),
                        packageName = "$PREFIX$serial:${it.applicationInfo.packageName}",
                        icon = it.getBadgedIcon(0)
                    )
                }
        }
    }.getOrDefault(emptyList())

    fun launch(c: Context, key: String): Boolean = runCatching {
        val app = info(c, key) ?: return false
        launcher(c).startMainActivity(app.componentName, app.user, null, null)
        true
    }.getOrDefault(false)

    fun openAppInfo(c: Context, key: String): Boolean = runCatching {
        val app = info(c, key) ?: return false
        launcher(c).startAppDetailsActivity(app.componentName, app.user, null, null)
        true
    }.getOrDefault(false)

    fun uninstall(c: Context, key: String): Boolean = runCatching {
        val user = userOf(c, key) ?: return false
        c.startActivity(
            Intent(Intent.ACTION_DELETE, Uri.fromParts("package", packageOf(key), null))
                .putExtra(Intent.EXTRA_USER, user)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
        true
    }.getOrDefault(false)

    /** Calls [onChange] when an app is added, removed or changed in any profile. */
    fun watch(c: Context, onChange: () -> Unit): LauncherApps.Callback {
        val callback = object : LauncherApps.Callback() {
            override fun onPackageAdded(packageName: String, user: UserHandle) = onChange()
            override fun onPackageRemoved(packageName: String, user: UserHandle) = onChange()
            override fun onPackageChanged(packageName: String, user: UserHandle) = onChange()
            override fun onPackagesAvailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) = onChange()
            override fun onPackagesUnavailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) = onChange()
        }
        launcher(c).registerCallback(callback, android.os.Handler(android.os.Looper.getMainLooper()))
        return callback
    }

    fun unwatch(c: Context, callback: LauncherApps.Callback) = launcher(c).unregisterCallback(callback)
}
