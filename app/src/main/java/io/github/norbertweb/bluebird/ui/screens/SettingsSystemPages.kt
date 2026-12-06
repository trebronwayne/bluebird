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
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import io.github.norbertweb.bluebird.BackgroundJobs
import io.github.norbertweb.bluebird.FeedbackOutbox
import io.github.norbertweb.bluebird.R
import io.github.norbertweb.bluebird.UpdateCheckResult
import io.github.norbertweb.bluebird.UpdateChecker
import io.github.norbertweb.bluebird.UpdateNotifier
import io.github.norbertweb.bluebird.UpdatePrefs
import io.github.norbertweb.bluebird.i18n.ui
import io.github.norbertweb.bluebird.ui.components.DesktopPreferences
import io.github.norbertweb.bluebird.ui.components.NotificationSound
import kotlinx.coroutines.launch

// ─────────────────────────────────────────────────────────────────────────────
// System (+ default launcher / notifications / support / about), Accounts, Privacy & security,
// Bluebird Update (+ feedback). Behaviour is the original's; only the presentation changed.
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
    WinStack {
        AndroidLinkCard(a, ui("Display"), ui("Brightness, screen timeout, display size"), FluentIcons.Regular.Desktop, Settings.ACTION_DISPLAY_SETTINGS)
        AndroidLinkCard(a, ui("Sound"), ui("Volume levels, ringtone, vibration"), FluentIcons.Regular.Speaker2, Settings.ACTION_SOUND_SETTINGS)
        WinCard(a, ui("Notifications"), description = ui("Notification sound"), icon = FluentIcons.Regular.Alert, chevron = true, onClick = { a.onSub("notifications") })
        WinCard(
            a, ui("Default launcher"),
            description = if (isDefault) ui("Bluebird is your home app") else ui("Set Bluebird as your home app"),
            icon = FluentIcons.Regular.ShieldCheckmark, chevron = true, onClick = { a.onSub("launcher") }
        )
        WinCard(a, ui("Support Bluebird"), description = ui("Share, star, donate"), icon = FluentIcons.Regular.CloudArrowUp, chevron = true, onClick = { a.onSub("support") })
        WinCard(a, ui("About"), description = ui("Device specifications, version"), icon = FluentIcons.Regular.Info, chevron = true, onClick = { a.onSub("about") })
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

    WinStack {
        WinCard(
            a,
            stringResource(if (isDefault) R.string.default_launcher_active else R.string.default_launcher_inactive),
            description = stringResource(if (isDefault) R.string.default_launcher_active_desc else R.string.default_launcher_inactive_desc),
            icon = if (isDefault) FluentIcons.Regular.ShieldCheckmark else FluentIcons.Regular.Info,
            iconTint = if (isDefault) a.w.success else a.w.text1
        )
        if (!isDefault) {
            WinCard(
                a, stringResource(R.string.set_default_launcher), description = stringResource(R.string.set_default_launcher_desc),
                icon = FluentIcons.Regular.Apps, stack = true
            ) {
                WinButton(a, ui("Set"), {
                    try { roleLauncher.launch(AppLinks.defaultLauncherIntent(ctx, forceChooser = false)) }
                    catch (e: Exception) { AppLinks.openDefaultLauncherSettings(ctx) }
                }, accent = true)
            }
        }
        WinCard(
            a, stringResource(R.string.change_default_launcher), description = stringResource(R.string.change_default_launcher_desc),
            icon = FluentIcons.Regular.Open, external = true, onClick = { AppLinks.openDefaultLauncherSettings(ctx, forceChooser = true) }
        )
        WinCard(
            a, stringResource(R.string.keep_running_title), description = stringResource(R.string.keep_running_desc),
            icon = FluentIcons.Regular.Open, external = true, onClick = { AppLinks.openBatteryOptimizationSettings(ctx) }
        )
    }
}

@Composable
private fun NotificationsPage(a: ScreenArgs) {
    val ctx = a.ctx
    // Notification sound: on by default, turned off here.
    var soundOn by remember { mutableStateOf(DesktopPreferences(ctx).notificationSound) }
    WinStack {
        WinToggleCard(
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
    WinStack {
        WinCard(
            a, ui("Support on Ko-fi"),
            description = ui("A little support goes a long way! If you’d like to help me keep creating, you can do so at https://ko-fi.com/nobertlamn"),
            icon = FluentIcons.Regular.CloudArrowUp, stack = true, onClick = { AppLinks.openSupport(a.ctx) }
        ) { WinButton(a, ui("Support on Ko-fi"), { AppLinks.openSupport(a.ctx) }, accent = true) }
        WinCard(a, shareTitle, description = stringResource(R.string.share_bluebird_desc), icon = FluentIcons.Regular.CloudArrowUp, chevron = true, onClick = { AppLinks.shareApp(a.ctx, shareTitle) })
        WinCard(a, stringResource(R.string.open_source_repo), description = stringResource(R.string.open_source_repo_desc), icon = FluentIcons.Regular.Code, external = true, onClick = { AppLinks.openRepo(a.ctx) })
        WinCard(a, stringResource(R.string.show_a_tip), description = stringResource(R.string.show_a_tip_desc), icon = FluentIcons.Regular.Info, chevron = true, onClick = { a.vm?.showTipNow() })
    }
}

@Composable
private fun SpecRow(a: ScreenArgs, label: String, value: String, divider: Boolean) {
    if (divider) WinDivider(a)
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.Top
    ) {
        WinText(label, a, Modifier.width(if (a.compact) 112.dp else 160.dp), type = WinType.Caption, color = a.w.text2)
        WinText(value, a, Modifier.weight(1f), type = WinType.Caption)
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
    WinExpander(
        a, stringResource(R.string.device),
        description = ui("Device specifications"), initiallyOpen = true,
        headerTrailing = {
            WinButton(a, ui("Copy"), {
                copyText(ctx, "Device", specs.joinToString("\n") { "${it.first}: ${it.second}" })
            }, icon = WinIcons.Copy)
        }
    ) {
        specs.forEachIndexed { i, (label, value) -> SpecRow(a, ui(label), value, divider = i > 0) }
    }

    WinSection(a, stringResource(R.string.bluebird_launcher)) {
        WinInfoRow(a, stringResource(R.string.version), pkgInfo?.versionName ?: "1.0")
        // Bug reports go to the GitHub issue tracker so they are visible and trackable.
        WinCard(
            a, stringResource(R.string.report_a_bug), description = stringResource(R.string.open_an_issue_on_github),
            icon = FluentIcons.Regular.Bug, external = true,
            onClick = {
                ctx.startActivity(
                    Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/trebronwayne/bluebird-releases/issues"))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
        )
        // A one-line privacy statement, not a link, so it does not look clickable.
        WinCard(a, stringResource(R.string.all_data_local), icon = FluentIcons.Regular.Shield)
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

    WinCard(
        a, ui0.userProfile.userName, description = stringResource(R.string.local_account),
        leading = { SettingsAvatar(a, 64.dp) }, titleColor = a.w.text1
    )

    WinSection(a, stringResource(R.string.your_account)) {
        if (isEditingName) {
            fun commit() {
                val trimmed = editedName.trim()
                if (trimmed.isNotEmpty()) vm.setUserName(trimmed)
                isEditingName = false
            }
            Column(
                Modifier.fillMaxWidth().winSurface(a, a.w.card).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                WinText(stringResource(R.string.change_username), a)
                WinTextBox(a, editedName, { editedName = it }, Modifier.fillMaxWidth(), placeholder = stringResource(R.string.setup_display_name))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WinButton(a, stringResource(R.string.save), { commit() }, accent = true, enabled = editedName.isNotBlank(), minWidth = 96.dp)
                    WinButton(a, stringResource(R.string.cancel), { isEditingName = false }, minWidth = 96.dp)
                }
            }
        } else {
            WinCard(
                a, stringResource(R.string.change_username), description = stringResource(R.string.update_your_display_name),
                icon = FluentIcons.Regular.Edit, chevron = true,
                onClick = { editedName = ui0.userProfile.userName; isEditingName = true }
            )
        }
        WinCard(
            a, stringResource(R.string.change_profile_picture), description = stringResource(R.string.pick_a_photo_from_your_gallery),
            icon = FluentIcons.Regular.CameraAdd, chevron = true, onClick = { profilePictureLauncher.launch("image/*") }
        )
    }
}

// ── Privacy & security ───────────────────────────────────────────────────────

@Composable
internal fun PrivacyPage(a: ScreenArgs) {
    val on = a.uiState?.usageDiagnostics ?: true
    WinSection(a, stringResource(R.string.data_diagnostics)) {
        WinToggleCard(
            a, stringResource(R.string.usage_diagnostics), on,
            onToggle = { a.vm?.setUsageDiagnostics(!on) },
            description = stringResource(R.string.send_anonymous_crash_reports_and_usage),
            icon = FluentIcons.Regular.DataTrending
        )
    }
}

// ── Bluebird Update (+ Send feedback) ────────────────────────────────────────

@Composable
internal fun UpdatePage(a: ScreenArgs) {
    when (a.subParts.firstOrNull()) {
        "feedback" -> FeedbackPage(a)
        else -> UpdateMain(a)
    }
}

@Composable
private fun UpdateMain(a: ScreenArgs) {
    val ctx = a.ctx
    val scope = rememberCoroutineScope()

    // Bluebird checks once a day in the background. As soon as it finds a newer version it STOPS checking and
    // reminds you (with the download link from Firebase) until you install it.
    var isChecking by remember { mutableStateOf(false) }
    var checkFailed by remember { mutableStateOf(false) }
    var pendingName by remember { mutableStateOf(UpdatePrefs.pendingName(ctx)) }
    var pendingNotes by remember { mutableStateOf(UpdatePrefs.pendingNotes(ctx)) }
    var pendingUrl by remember { mutableStateOf(UpdatePrefs.pendingUrl(ctx)) }
    var updatePending by remember { mutableStateOf(UpdatePrefs.isUpdatePending(ctx)) }
    var checkedOnce by remember { mutableStateOf(false) }

    fun runCheck() {
        if (isChecking) return
        isChecking = true; checkFailed = false
        scope.launch {
            // minFetch 0: the person asked, so look right now (the daily job stays throttled).
            when (val r = UpdateChecker.check(ctx, minFetchSeconds = 0L)) {
                is UpdateCheckResult.Available -> {
                    pendingName = r.versionName; pendingNotes = r.notes; pendingUrl = r.url
                    updatePending = true
                    UpdateNotifier.post(ctx)
                }
                UpdateCheckResult.UpToDate -> { updatePending = false }
                UpdateCheckResult.Failed -> checkFailed = true
            }
            checkedOnce = true
            isChecking = false
        }
    }
    // Opening this page checks once, but only while no update is known (otherwise checking has stopped).
    LaunchedEffect(Unit) { if (!updatePending) runCheck() }

    val pkgInfo = remember(ctx) { runCatching { ctx.packageManager.getPackageInfo(ctx.packageName, 0) }.getOrNull() }
    val version = pkgInfo?.versionName ?: "1.0"

    val headline = when {
        isChecking -> stringResource(R.string.checking)
        updatePending -> stringResource(R.string.update_available)
        checkFailed -> stringResource(R.string.couldnt_check)
        checkedOnce -> stringResource(R.string.up_to_date)
        else -> ui("Bluebird Update")
    }
    val statusTint = when {
        updatePending -> a.w.accent
        checkFailed -> a.w.critical
        checkedOnce && !isChecking -> a.w.success
        else -> a.w.text2
    }

    WinStack {
        WinCard(
            a, headline,
            description = stringResource(R.string.current_version) + ": " + version,
            leading = {
                if (isChecking) {
                    CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp, color = a.w.accent)
                } else {
                    Icon(
                        when {
                            updatePending -> FluentIcons.Regular.ArrowDownload
                            checkFailed -> FluentIcons.Regular.Dismiss
                            checkedOnce -> FluentIcons.Regular.Checkmark
                            else -> FluentIcons.Regular.ArrowSync
                        },
                        null, tint = statusTint, modifier = Modifier.size(24.dp)
                    )
                }
            },
            stack = true
        ) {
            if (updatePending) {
                WinButton(a, stringResource(R.string.download), {
                    ctx.startActivity(
                        Intent(Intent.ACTION_VIEW, Uri.parse(pendingUrl.ifBlank { AppLinks.STORE_URL })).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                }, accent = true, minWidth = 120.dp)
            } else {
                WinButton(a, stringResource(R.string.check_again), { runCheck() }, enabled = !isChecking, icon = FluentIcons.Regular.ArrowClockwise, minWidth = 120.dp)
            }
        }
        if (updatePending) {
            WinInfoBar(
                a,
                title = if (pendingName.isNotBlank()) stringResource(R.string.version_is_available, pendingName) else ui("A new version is available"),
                text = (if (pendingNotes.isNotBlank()) pendingNotes + "\n\n" else "") +
                    ui("Bluebird has stopped checking and will remind you daily until you update.")
            )
        } else {
            WinHint(a, ui("Bluebird also checks once a day on its own."))
        }
    }

    WinSection(a, ui("More options")) {
        WinCard(
            a, stringResource(R.string.send_feedback), description = stringResource(R.string.report_a_bug_or_share_an_idea_it_goes),
            icon = FluentIcons.Regular.Edit, chevron = true, onClick = { a.onSub("feedback") }
        )
    }
}

@Composable
private fun FeedbackPage(a: ScreenArgs) {
    val ctx = a.ctx
    val scope = rememberCoroutineScope()

    // Feedback is saved on the device first and delivered when there is a network (see FeedbackOutbox), so a bad
    // connection never loses it and never leaves the form stuck.
    var category by remember { mutableStateOf("Bug") }
    var message by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var isSending by remember { mutableStateOf(false) }
    // null = idle, "sent" = confirmed by the server, "queued" = saved, will deliver later
    var outcome by remember { mutableStateOf<String?>(null) }
    var waiting by remember { mutableStateOf(FeedbackOutbox.pending(ctx).size) }

    fun send() {
        val item = FeedbackOutbox.create(ctx, message, email, category)
        FeedbackOutbox.enqueue(ctx, item)
        isSending = true; outcome = null
        scope.launch {
            val delivered = FeedbackOutbox.trySend(ctx, item)
            isSending = false
            waiting = FeedbackOutbox.pending(ctx).size
            if (delivered) { outcome = "sent"; message = ""; email = "" }
            else { outcome = "queued"; message = ""; email = ""; BackgroundJobs.flushFeedbackSoon(ctx) }
        }
    }

    WinStack {
        WinDropdownCard(
            a, ui("Feedback type"), listOf("Bug", "Idea", "Other"), category,
            onSelect = { category = it },
            description = stringResource(R.string.report_a_bug_or_share_an_idea_it_goes),
            icon = FluentIcons.Regular.Edit,
            label = { ui(it) }
        )
        Column(
            Modifier.fillMaxWidth().winSurface(a, a.w.card).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            WinTextBox(
                a, message, { if (it.length <= 1000) { message = it; outcome = null } }, Modifier.fillMaxWidth(),
                placeholder = stringResource(R.string.whats_on_your_mind), singleLine = false, minHeight = 120.dp
            )
            WinText("${message.length}/1000", a, Modifier.fillMaxWidth(), type = WinType.Caption, color = a.w.text3, textAlign = androidx.compose.ui.text.style.TextAlign.End)
            WinTextBox(
                a, email, { email = it; outcome = null }, Modifier.fillMaxWidth(),
                placeholder = stringResource(R.string.email_optional_only_if_youd_like_a)
            )
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                    when {
                        isSending -> {
                            CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = a.w.accent)
                            Spacer(Modifier.width(8.dp))
                            WinText(ui("Sending…"), a, type = WinType.Caption, color = a.w.text2)
                        }
                        outcome == "sent" -> {
                            Icon(FluentIcons.Regular.Checkmark, null, tint = a.w.success, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            WinText(stringResource(R.string.sent), a, type = WinType.Caption, color = a.w.success)
                        }
                        outcome == "queued" -> {
                            Icon(FluentIcons.Regular.ArrowClockwise, null, tint = a.w.accent, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            WinText(ui("Saved. Sends when you're online"), a, type = WinType.Caption, color = a.w.text2)
                        }
                    }
                }
                WinButton(a, stringResource(R.string.send_feedback), { send() }, accent = true, enabled = message.isNotBlank() && !isSending)
            }
        }
        if (waiting > 0 && !isSending) {
            WinCard(
                a,
                if (waiting == 1) ui("1 feedback is waiting to be sent") else ui("$waiting feedback items are waiting to be sent"),
                description = ui("They go out automatically when you're online."),
                stack = true
            ) {
                WinButton(a, ui("Send now"), {
                    isSending = true
                    scope.launch {
                        waiting = FeedbackOutbox.flush(ctx)
                        isSending = false
                        if (waiting == 0) outcome = "sent"
                    }
                })
            }
        }
    }
}
