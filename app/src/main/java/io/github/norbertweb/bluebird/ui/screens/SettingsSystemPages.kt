package io.github.norbertweb.bluebird.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.CircularProgressIndicator
import io.github.norbertweb.bluebird.i18n.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import fluent.ui.system.icons.FluentIcons
import fluent.ui.system.icons.regular.Alert
import fluent.ui.system.icons.regular.Apps
import fluent.ui.system.icons.regular.ArrowClockwise
import fluent.ui.system.icons.regular.ArrowDownload
import fluent.ui.system.icons.regular.ArrowSync
import fluent.ui.system.icons.regular.Bug
import fluent.ui.system.icons.regular.CameraAdd
import fluent.ui.system.icons.regular.Checkmark
import fluent.ui.system.icons.regular.CloudArrowUp
import fluent.ui.system.icons.regular.Code
import fluent.ui.system.icons.regular.DataTrending
import fluent.ui.system.icons.regular.Desktop
import fluent.ui.system.icons.regular.Dismiss
import fluent.ui.system.icons.regular.Edit
import fluent.ui.system.icons.regular.Info
import fluent.ui.system.icons.regular.Open
import fluent.ui.system.icons.regular.Shield
import fluent.ui.system.icons.regular.ShieldCheckmark
import fluent.ui.system.icons.regular.Speaker2
import io.github.norbertweb.bluebird.AppLinks
import io.github.norbertweb.bluebird.DeveloperContact
import io.github.norbertweb.bluebird.FeedbackMailer
import io.github.norbertweb.bluebird.R
import io.github.norbertweb.bluebird.crash.CrashReporter
import io.github.norbertweb.bluebird.edition.Edition
import io.github.norbertweb.bluebird.i18n.ui
import io.github.norbertweb.bluebird.ui.components.DesktopPreferences
import io.github.norbertweb.bluebird.ui.components.NotificationSound
import kotlinx.coroutines.launch

// ─────────────────────────────────────────────────────────────────────────────
// System (+ default launcher / notifications / support / about), Accounts, Privacy & security,
// About (version) + feedback. Bluebird never checks for updates; updates come from F-Droid, IzzyOnDroid or GitHub.
// ─────────────────────────────────────────────────────────────────────────────

private fun copyText(ctx: Context, label: String, text: String) {
    runCatching {
        val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText(label, text))
    }
}

// ── System ───────────────────────────────────────────────────────────────────

@Composable
internal fun SystemPage(a: ScreenArgs) {
    when (a.subParts.firstOrNull()) {
        "launcher" -> LauncherPage(a)
        "notifications" -> NotificationsPage(a)
        "support" -> SupportPage(a)
        "about" -> AboutPage(a)
        else -> SystemHome(a)
    }
}

@Composable
private fun SystemHome(a: ScreenArgs) {
    val ctx = a.ctx
    DeviceHero(a)
    val isDefault = remember { AppLinks.isDefaultLauncher(ctx) }
    SwStack {
        AndroidLinkCard(a, ui("Display"), ui("Brightness, screen timeout, display size"), FluentIcons.Regular.Desktop, Settings.ACTION_DISPLAY_SETTINGS)
        AndroidLinkCard(a, ui("Sound"), ui("Volume levels, ringtone, vibration"), FluentIcons.Regular.Speaker2, Settings.ACTION_SOUND_SETTINGS)
        SwCard(a, ui("Notifications"), description = ui("Notification sound"), icon = FluentIcons.Regular.Alert, chevron = true, onClick = { a.onSub("notifications") })
        SwCard(
            a, ui("Default launcher"),
            description = if (isDefault) ui("Bluebird is your home app") else ui("Set Bluebird as your home app"),
            icon = FluentIcons.Regular.ShieldCheckmark, chevron = true, onClick = { a.onSub("launcher") }
        )
        SwCard(a, ui("Support Bluebird"), description = ui("Share, star, donate"), icon = FluentIcons.Regular.CloudArrowUp, chevron = true, onClick = { a.onSub("support") })
        SwCard(a, ui("About"), description = ui("Device specifications, version"), icon = FluentIcons.Regular.Info, chevron = true, onClick = { a.onSub("about") })
    }
}

@Composable
private fun LauncherPage(a: ScreenArgs) {
    val ctx = a.ctx
    var isDefault by remember { mutableStateOf(AppLinks.isDefaultLauncher(ctx)) }

    // Re-check whenever we come back from the system role dialog / Home settings.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) isDefault = AppLinks.isDefaultLauncher(ctx)
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val roleLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        isDefault = AppLinks.isDefaultLauncher(ctx)
    }

    SwStack {
        SwCard(
            a,
            stringResource(if (isDefault) R.string.default_launcher_active else R.string.default_launcher_inactive),
            description = stringResource(if (isDefault) R.string.default_launcher_active_desc else R.string.default_launcher_inactive_desc),
            icon = if (isDefault) FluentIcons.Regular.ShieldCheckmark else FluentIcons.Regular.Info,
            iconTint = if (isDefault) a.w.success else a.w.text1
        )
        if (!isDefault) {
            SwCard(
                a, stringResource(R.string.set_default_launcher), description = stringResource(R.string.set_default_launcher_desc),
                icon = FluentIcons.Regular.Apps, stack = true
            ) {
                SwButton(a, ui("Set"), {
                    try { roleLauncher.launch(AppLinks.defaultLauncherIntent(ctx, forceChooser = false)) }
                    catch (e: Exception) { AppLinks.openDefaultLauncherSettings(ctx) }
                }, accent = true)
            }
        }
        SwCard(
            a, stringResource(R.string.change_default_launcher), description = stringResource(R.string.change_default_launcher_desc),
            icon = FluentIcons.Regular.Open, external = true, onClick = { AppLinks.openDefaultLauncherSettings(ctx, forceChooser = true) }
        )
        SwCard(
            a, stringResource(R.string.keep_running_title), description = stringResource(R.string.keep_running_desc),
            icon = FluentIcons.Regular.Open, external = true, onClick = { AppLinks.openBatteryOptimizationSettings(ctx) }
        )
    }
}

@Composable
private fun NotificationsPage(a: ScreenArgs) {
    val ctx = a.ctx
    // Pop-ups are OFF by default and turned on here. The sound only matters while pop-ups are on.
    var toastsOn by remember { mutableStateOf(DesktopPreferences(ctx).notificationToasts) }
    var soundOn by remember { mutableStateOf(DesktopPreferences(ctx).notificationSound) }
    SwStack {
        SwToggleCard(
            a, ui("Notification pop-ups"), toastsOn,
            onToggle = {
                toastsOn = !toastsOn
                DesktopPreferences(ctx).notificationToasts = toastsOn
            },
            description = ui("Show a small pop-up for Bluebird's own notifications, tips and battery alerts. Off by default."),
            icon = FluentIcons.Regular.Alert
        )
        SwToggleCard(
            a, ui("Notification sound"), soundOn,
            onToggle = {
                soundOn = !soundOn
                DesktopPreferences(ctx).notificationSound = soundOn
                if (soundOn) NotificationSound.play(ctx) // a quick preview
            },
            description = ui("Play a short sound when a notification appears"),
            icon = FluentIcons.Regular.Alert
        )
    }
}

@Composable
private fun SupportPage(a: ScreenArgs) {
    val shareTitle = stringResource(R.string.share_bluebird)
    SwStack {
        SwCard(
            a, ui("Support on Ko-fi"),
            description = ui("A little support goes a long way! If you’d like to help me keep creating, you can do so at https://ko-fi.com/nobertlamn"),
            icon = FluentIcons.Regular.CloudArrowUp, stack = true, onClick = { AppLinks.openSupport(a.ctx) }
        ) { SwButton(a, ui("Support on Ko-fi"), { AppLinks.openSupport(a.ctx) }, accent = true) }
        SwCard(a, shareTitle, description = stringResource(R.string.share_bluebird_desc), icon = FluentIcons.Regular.CloudArrowUp, chevron = true, onClick = { AppLinks.shareApp(a.ctx, shareTitle) })
        SwCard(a, stringResource(R.string.open_source_repo), description = stringResource(R.string.open_source_repo_desc), icon = FluentIcons.Regular.Code, external = true, onClick = { AppLinks.openRepo(a.ctx) })
        SwCard(a, stringResource(R.string.show_a_tip), description = stringResource(R.string.show_a_tip_desc), icon = FluentIcons.Regular.Info, chevron = true, onClick = { a.vm?.showTipNow() })
    }
}

@Composable
private fun SpecRow(a: ScreenArgs, label: String, value: String, divider: Boolean) {
    if (divider) SwDivider(a)
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.Top
    ) {
        SwText(label, a, Modifier.width(if (a.compact) 112.dp else 160.dp), type = SwType.Caption, color = a.w.text2)
        SwText(value, a, Modifier.weight(1f), type = SwType.Caption)
    }
}

@Composable
private fun AboutPage(a: ScreenArgs) {
    val ctx = a.ctx
    // getPackageInfo() is a Binder call: remember it so recompositions don't repeat it.
    val pkgInfo = remember(ctx) { try { ctx.packageManager.getPackageInfo(ctx.packageName, 0) } catch (_: Exception) { null } }
    val specs = listOf(
        "Device name" to Build.MODEL,
        "Manufacturer" to Build.MANUFACTURER,
        "Android version" to Build.VERSION.RELEASE,
        "API level" to Build.VERSION.SDK_INT.toString(),
        "Processor" to Build.HARDWARE
    )
    DeviceHero(a)
    SwExpander(
        a, stringResource(R.string.device),
        description = ui("Device specifications"), initiallyOpen = true,
        headerTrailing = {
            SwButton(a, ui("Copy"), {
                copyText(ctx, "Device", specs.joinToString("\n") { "${it.first}: ${it.second}" })
            }, icon = SwIcons.Copy)
        }
    ) {
        specs.forEachIndexed { i, (label, value) -> SpecRow(a, ui(label), value, divider = i > 0) }
    }

    SwSection(a, stringResource(R.string.bluebird_launcher)) {
        SwInfoRow(a, stringResource(R.string.version), pkgInfo?.versionName ?: "1.0")
        // Bug reports go to the GitHub issue tracker so they are visible and trackable.
        SwCard(
            a, stringResource(R.string.report_a_bug), description = stringResource(R.string.open_an_issue_on_github),
            icon = FluentIcons.Regular.Bug, external = true,
            onClick = {
                ctx.startActivity(
                    Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/trebronwayne/bluebird-releases/issues"))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
        )
        // Credit required by Icons8's free licence: a visible, clickable link.
        SwCard(
            a, ui("Some icons by Icons8"), description = "icons8.com",
            icon = FluentIcons.Regular.Open, external = true,
            onClick = {
                runCatching {
                    ctx.startActivity(
                        Intent(Intent.ACTION_VIEW, Uri.parse("https://icons8.com"))
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                }
            }
        )
        // A one-line privacy statement, not a link, so it does not look clickable.
        SwCard(a, stringResource(R.string.all_data_local), icon = FluentIcons.Regular.Shield)
    }
}

// ── Accounts ─────────────────────────────────────────────────────────────────

@Composable
internal fun AccountsPage(a: ScreenArgs) {
    var isEditingName by remember { mutableStateOf(false) }
    var editedName by remember { mutableStateOf("") }

    // GetContent() opens the system picker; the result goes to vm.setProfilePicture(), which copies the image
    // into app storage and persists the path.
    val profilePictureLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) a.vm?.setProfilePicture(a.ctx, uri)
    }
    val ui0 = a.uiState
    val vm = a.vm
    if (ui0 == null || vm == null) return

    SwCard(
        a, ui0.userProfile.userName, description = stringResource(R.string.local_account),
        leading = { SettingsAvatar(a, 64.dp) }, titleColor = a.w.text1
    )

    SwSection(a, stringResource(R.string.your_account)) {
        if (isEditingName) {
            fun commit() {
                val trimmed = editedName.trim()
                if (trimmed.isNotEmpty()) vm.setUserName(trimmed)
                isEditingName = false
            }
            Column(
                Modifier.fillMaxWidth().swSurface(a, a.w.card).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SwText(stringResource(R.string.change_username), a)
                SwTextBox(a, editedName, { editedName = it }, Modifier.fillMaxWidth(), placeholder = stringResource(R.string.setup_display_name))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SwButton(a, stringResource(R.string.save), { commit() }, accent = true, enabled = editedName.isNotBlank(), minWidth = 96.dp)
                    SwButton(a, stringResource(R.string.cancel), { isEditingName = false }, minWidth = 96.dp)
                }
            }
        } else {
            SwCard(
                a, stringResource(R.string.change_username), description = stringResource(R.string.update_your_display_name),
                icon = FluentIcons.Regular.Edit, chevron = true,
                onClick = { editedName = ui0.userProfile.userName; isEditingName = true }
            )
        }
        SwCard(
            a, stringResource(R.string.change_profile_picture), description = stringResource(R.string.pick_a_photo_from_your_gallery),
            icon = FluentIcons.Regular.CameraAdd, chevron = true, onClick = { profilePictureLauncher.launch("image/*") }
        )
    }
}

// ── Privacy & security ───────────────────────────────────────────────────────

@Composable
internal fun PrivacyPage(a: ScreenArgs) {
    val ctx = a.ctx
    // A crash report is only ever stored on this device. Opening it again sends nothing.
    val hasCrashReport = remember { CrashReporter.hasReport(ctx) }
    SwSection(a, stringResource(R.string.data_diagnostics)) {
        if (Edition.IS_FULL) {
            // Uptodown edition: analytics, crash upload and update checks, each on until the person turns it off.
            EditionPrivacySection(a)
        } else {
            SwInfoBar(
                a,
                title = ui("Bluebird collects no data"),
                text = ui("There is no analytics, no tracking and no crash-reporting service in Bluebird. Your settings, files and apps stay on this device.")
            )
        }
        SwCard(
            a, ui("Last crash report"),
            description = if (hasCrashReport) {
                ui("Bluebird saved details about its last crash on this device. Open them to read the report or email it to the developer.")
            } else {
                ui("Bluebird has not crashed. If it ever does, you can email the details to the developer. Nothing is sent automatically.")
            },
            icon = FluentIcons.Regular.Bug,
            chevron = hasCrashReport,
            onClick = if (hasCrashReport) ({ CrashReporter.open(ctx) }) else null
        )
    }
}

// ── About + Send feedback ────────────────────────────────────────────────────

@Composable
internal fun FeedbackHubPage(a: ScreenArgs) {
    when (a.subParts.firstOrNull()) {
        "feedback" -> if (Edition.IS_FULL) EditionFeedbackPage(a) else FeedbackPage(a)
        "update" -> if (Edition.IS_FULL) EditionUpdatePage(a) else FeedbackHubMain(a)
        else -> FeedbackHubMain(a)
    }
}

@Composable
private fun FeedbackHubMain(a: ScreenArgs) {
    val ctx = a.ctx
    val version = remember(ctx) {
        runCatching { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName }.getOrNull() ?: "1.0"
    }

    SwStack {
        SwCard(
            a, ui("Bluebird"),
            description = stringResource(R.string.current_version) + ": " + version,
            icon = FluentIcons.Regular.Info
        )
        if (Edition.IS_FULL) {
            SwCard(
                a, ui("Bluebird Update"),
                description = ui("Check whether a newer version is available."),
                icon = FluentIcons.Regular.ArrowDownload, chevron = true, onClick = { a.onSub("update") }
            )
        }
        SwCard(
            a, stringResource(R.string.send_feedback),
            description = if (Edition.IS_FULL) ui("Report a bug or share an idea. It goes straight to the developer.")
                          else ui("Report a bug or share an idea. It opens an email to the developer."),
            icon = FluentIcons.Regular.Edit, chevron = true, onClick = { a.onSub("feedback") }
        )
        SwCard(
            a, ui("Legal disclaimer"),
            description = ui("Not affiliated with Microsoft, trademarks, warranty and privacy"),
            icon = FluentIcons.Regular.Shield, chevron = true,
            onClick = { a.vm?.openWindow(io.github.norbertweb.bluebird.LauncherScreen.DISCLAIMER) }
        )
    }
}

@Composable
private fun FeedbackPage(a: ScreenArgs) {
    val ctx = a.ctx

    // Bluebird has no server. "Email feedback" opens the person's own email app with a message to the developer
    // already written, so they can read it and decide whether to press Send there.
    var category by remember { mutableStateOf("Bug") }
    var message by remember { mutableStateOf("") }
    // null = idle, "opened" = the email app was opened, "noapp" = no email app is installed
    var outcome by remember { mutableStateOf<String?>(null) }

    fun send() {
        outcome = if (FeedbackMailer.composeFeedback(ctx, category, message)) "opened" else "noapp"
    }

    SwStack {
        SwDropdownCard(
            a, ui("Feedback type"), listOf("Bug", "Idea", "Other"), category,
            onSelect = { category = it },
            description = ui("Report a bug or share an idea. It opens an email to the developer."),
            icon = FluentIcons.Regular.Edit,
            label = { ui(it) }
        )
        Column(
            Modifier.fillMaxWidth().swSurface(a, a.w.card).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SwTextBox(
                a, message, { if (it.length <= 1000) { message = it; outcome = null } }, Modifier.fillMaxWidth(),
                placeholder = stringResource(R.string.whats_on_your_mind), singleLine = false, minHeight = 120.dp
            )
            SwText("${message.length}/1000", a, Modifier.fillMaxWidth(), type = SwType.Caption, color = a.w.text3, textAlign = androidx.compose.ui.text.style.TextAlign.End)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                    when (outcome) {
                        "opened" -> {
                            Icon(FluentIcons.Regular.Checkmark, null, tint = a.w.success, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            SwText(ui("Your email app is open. Press Send there."), a, type = SwType.Caption, color = a.w.success)
                        }
                        "noapp" -> {
                            Icon(FluentIcons.Regular.Dismiss, null, tint = a.w.critical, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            SwText(ui("No email app found. Write to") + " " + DeveloperContact.EMAIL, a, type = SwType.Caption, color = a.w.critical)
                        }
                    }
                }
                SwButton(a, ui("Email feedback"), { send() }, accent = true, enabled = message.isNotBlank())
            }
        }
        SwHint(a, ui("Nothing is sent until you press Send in your email app. Your device model and Android version are added to the message."))
    }
}
