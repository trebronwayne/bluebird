package io.github.norbertweb.bluebird.ui.screens

import fluent.ui.system.icons.regular.Info
import android.content.Context
import android.content.Intent
import android.net.Uri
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
import io.github.norbertweb.bluebird.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fluent.ui.system.icons.FluentIcons
import fluent.ui.system.icons.regular.ArrowClockwise
import fluent.ui.system.icons.regular.ArrowDownload
import fluent.ui.system.icons.regular.ArrowSync
import fluent.ui.system.icons.regular.Checkmark
import fluent.ui.system.icons.regular.DataTrending
import fluent.ui.system.icons.regular.Dismiss
import fluent.ui.system.icons.regular.Edit
import fluent.ui.system.icons.regular.Bug
import io.github.norbertweb.bluebird.AppLinks
import io.github.norbertweb.bluebird.FeedbackMailer
import io.github.norbertweb.bluebird.FeedbackOutbox
import io.github.norbertweb.bluebird.R
import io.github.norbertweb.bluebird.UpdateCheckResult
import io.github.norbertweb.bluebird.UpdateChecker
import io.github.norbertweb.bluebird.UpdateNotifier
import io.github.norbertweb.bluebird.UpdatePrefs
import io.github.norbertweb.bluebird.edition.Edition
import io.github.norbertweb.bluebird.edition.FeedbackDelivery
import io.github.norbertweb.bluebird.i18n.ui
import io.github.norbertweb.bluebird.ui.theme.LocalIsDarkTheme
import kotlinx.coroutines.launch

// ─────────────────────────────────────────────────────────────────────────────────────────────────
// UPTODOWN ("full") EDITION ONLY. The F-Droid / IzzyOnDroid / GitHub edition has empty stand-ins in src/foss.
// ─────────────────────────────────────────────────────────────────────────────────────────────────

// ── Privacy & security: what this edition may share (all on by default) ──

@Composable
internal fun EditionPrivacySection(a: ScreenArgs) {
    val ctx = a.ctx
    var analytics by remember { mutableStateOf(Edition.analyticsAllowed(ctx)) }
    var crashes by remember { mutableStateOf(Edition.crashReportsAllowed(ctx)) }
    var updates by remember { mutableStateOf(Edition.updateChecksAllowed(ctx)) }

    SwInfoBar(
        a,
        title = ui("You decide what this edition shares"),
        text = ui("The Uptodown edition can send anonymous usage statistics and crash reports to Google Firebase, and can check for updates. Usage statistics, crash reports and update checks are on by default, and you can turn them off here. Nothing about your files, contacts or installed apps is ever sent.")
    )
    SwToggleCard(
        a, ui("Usage statistics"), checked = analytics,
        onToggle = { analytics = !analytics; Edition.setAnalytics(ctx, analytics) },
        description = ui("Which Bluebird features are used, your Display size and theme, and your device model and Android version. Helps decide what to improve."),
        icon = FluentIcons.Regular.DataTrending
    )
    SwToggleCard(
        a, ui("Crash reports"), checked = crashes,
        onToggle = { crashes = !crashes; Edition.setCrashReports(ctx, crashes) },
        description = ui("If Bluebird crashes, the error details are sent so the developer can fix it."),
        icon = FluentIcons.Regular.Bug
    )
    SwToggleCard(
        a, ui("Check for updates"), checked = updates,
        onToggle = { updates = !updates; Edition.setUpdateChecks(ctx, updates) },
        description = ui("Once a day Bluebird asks whether a newer version is on Uptodown, and reminds you until you update."),
        icon = FluentIcons.Regular.ArrowSync
    )
    SwHint(a, ui("Turning usage statistics off also deletes the data Firebase kept on this device."))
}

// ── "Update available" prompt, shown on launch ─────────────────────────────────────────────────

private var lastPromptCheckMs = 0L

/** True when a newer version is known and the person has not asked to be reminded later. */
internal suspend fun editionUpdatePromptDue(ctx: Context): Boolean {
    if (!Edition.updateChecksAllowed(ctx)) return false
    UpdatePrefs.reconcile(ctx)
    val now = System.currentTimeMillis()
    // Ask the server at most once an hour from here, and only when the last answer is old.
    if (!UpdatePrefs.isUpdatePending(ctx) && now - UpdatePrefs.lastCheckMs(ctx) > 6 * 3_600_000L &&
        now - lastPromptCheckMs > 3_600_000L) {
        lastPromptCheckMs = now
        runCatching { UpdateChecker.check(ctx) }
    }
    return UpdatePrefs.isUpdatePending(ctx) && !UpdatePrefs.isSnoozed(ctx)
}

@Composable
internal fun EditionUpdatePrompt(onFinished: () -> Unit) {
    val ctx = LocalContext.current
    val dark = LocalIsDarkTheme.current
    val sheet = rememberOobeSheetState()
    val name = remember { UpdatePrefs.pendingName(ctx) }
    val notes = remember { UpdatePrefs.pendingNotes(ctx) }

    fun download() {
        val url = UpdatePrefs.pendingUrl(ctx).ifBlank { AppLinks.STORE_URL }
        runCatching {
            ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
        sheet.close()
    }

    OobeTheme(dark) {
        val w = LocalOobe.current
        OobeSheet(
            state = sheet,
            // However it closes (either button or Back), stay quiet for a day.
            onClosed = { UpdatePrefs.remindLater(ctx); onFinished() },
            canDismissByScrim = false
        ) {
            OobeSheetLayout(
                art = null,
                primary = { m -> OobePrimaryButton(stringResource(R.string.download), { download() }, m) },
                secondary = { m -> OobeLinkButton(ui("Remind me later"), { sheet.close() }, m) }
            ) {
                Text(
                    stringResource(R.string.update_available),
                    color = w.text,
                    fontSize = if (compact) 22.sp else 26.sp,
                    lineHeight = if (compact) 28.sp else 32.sp
                )
                Text(
                    if (name.isNotBlank()) stringResource(R.string.version_is_available, name) else ui("A new version is available"),
                    color = w.textSecondary,
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )
                if (notes.isNotBlank()) {
                    Text(notes, color = w.textSecondary, fontSize = 13.sp, lineHeight = 18.sp)
                }
            }
        }
    }
}

// ── Bluebird Update ──────────────────────────────────────────────────────────────────────────────

@Composable
internal fun EditionUpdatePage(a: ScreenArgs) {
    val ctx = a.ctx
    val scope = rememberCoroutineScope()

    // The daily check (when allowed) stops as soon as it finds a newer version, and reminds until you install it.
    var isChecking by remember { mutableStateOf(false) }
    var checkFailed by remember { mutableStateOf(false) }
    var pendingName by remember { mutableStateOf(UpdatePrefs.pendingName(ctx)) }
    var pendingNotes by remember { mutableStateOf(UpdatePrefs.pendingNotes(ctx)) }
    var pendingUrl by remember { mutableStateOf(UpdatePrefs.pendingUrl(ctx)) }
    var updatePending by remember { mutableStateOf(UpdatePrefs.isUpdatePending(ctx)) }
    var checkedOnce by remember { mutableStateOf(false) }
    var autoCheck by remember { mutableStateOf(Edition.updateChecksAllowed(ctx)) }
    // "What's new" is shown only when asked for; it never opens by itself.
    var news by remember { mutableStateOf<Pair<String, String>?>(null) }
    var loadingNews by remember { mutableStateOf(false) }

    // Checking only ever happens when the person presses the button here: opening the page sends nothing.
    fun runCheck() {
        if (isChecking) return
        isChecking = true; checkFailed = false
        scope.launch {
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

    val version = remember(ctx) {
        runCatching { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName }.getOrNull() ?: "1.0"
    }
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

    SwStack {
        SwCard(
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
                SwButton(a, stringResource(R.string.download), {
                    ctx.startActivity(
                        Intent(Intent.ACTION_VIEW, Uri.parse(pendingUrl.ifBlank { AppLinks.STORE_URL })).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                }, accent = true, minWidth = 120.dp)
            } else {
                SwButton(
                    a, if (checkedOnce) stringResource(R.string.check_again) else ui("Check for updates"), { runCheck() },
                    enabled = !isChecking, icon = FluentIcons.Regular.ArrowClockwise, minWidth = 120.dp
                )
            }
        }
        if (updatePending) {
            SwInfoBar(
                a,
                title = if (pendingName.isNotBlank()) stringResource(R.string.version_is_available, pendingName) else ui("A new version is available"),
                text = (if (pendingNotes.isNotBlank()) pendingNotes + "\n\n" else "") +
                    ui("Bluebird has stopped checking and will remind you daily until you update.")
            )
        } else {
            SwHint(a, ui("Checking asks Google's Firebase service for the latest version. Nothing about you is sent."))
        }
        SwToggleCard(
            a, ui("Check for updates every day"), checked = autoCheck,
            onToggle = { autoCheck = !autoCheck; Edition.setUpdateChecks(ctx, autoCheck) },
            description = ui("On by default. When on, Bluebird checks once a day in the background and reminds you when an update is out."),
            icon = FluentIcons.Regular.ArrowSync
        )
        SwCard(
            a, ui("What's new"),
            description = if (loadingNews) stringResource(R.string.checking) else ui("See what changed in the latest version"),
            icon = FluentIcons.Regular.Info, chevron = true,
            onClick = {
                if (news != null) news = null
                else if (!loadingNews) {
                    loadingNews = true
                    scope.launch {
                        news = UpdateChecker.whatsNew()
                        loadingNews = false
                    }
                }
            }
        )
        news?.let { (name, notes) ->
            SwInfoBar(
                a,
                title = if (name.isNotBlank()) ui("What's new") + " · " + name else ui("What's new"),
                text = notes.ifBlank { ui("Couldn't load the notes. Check your connection and try again.") }
            )
        }
    }

    SwSection(a, ui("More options")) {
        SwCard(
            a, stringResource(R.string.send_feedback), description = stringResource(R.string.report_a_bug_or_share_an_idea_it_goes),
            icon = FluentIcons.Regular.Edit, chevron = true, onClick = { a.onSub("feedback") }
        )
    }
}

// ── Send feedback (delivered to the developer through Firebase, queued until there is a network) ──

@Composable
internal fun EditionFeedbackPage(a: ScreenArgs) {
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
        isSending = true; outcome = null
        scope.launch {
            val result = Edition.submitFeedback(ctx, category, message, email)
            isSending = false
            waiting = FeedbackOutbox.pending(ctx).size
            outcome = if (result == FeedbackDelivery.SENT) "sent" else "queued"
            message = ""; email = ""
        }
    }

    SwStack {
        SwDropdownCard(
            a, ui("Feedback type"), listOf("Bug", "Idea", "Other"), category,
            onSelect = { category = it },
            description = stringResource(R.string.report_a_bug_or_share_an_idea_it_goes),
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
            SwTextBox(
                a, email, { email = it; outcome = null }, Modifier.fillMaxWidth(),
                placeholder = stringResource(R.string.email_optional_only_if_youd_like_a)
            )
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                    when {
                        isSending -> {
                            CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = a.w.accent)
                            Spacer(Modifier.width(8.dp))
                            SwText(ui("Sending…"), a, type = SwType.Caption, color = a.w.text2)
                        }
                        outcome == "sent" -> {
                            Icon(FluentIcons.Regular.Checkmark, null, tint = a.w.success, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            SwText(stringResource(R.string.sent), a, type = SwType.Caption, color = a.w.success)
                        }
                        outcome == "queued" -> {
                            Icon(FluentIcons.Regular.ArrowClockwise, null, tint = a.w.accent, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            SwText(ui("Saved. Sends when you're online"), a, type = SwType.Caption, color = a.w.text2)
                        }
                    }
                }
                SwButton(a, stringResource(R.string.send_feedback), { send() }, accent = true, enabled = message.isNotBlank() && !isSending)
            }
        }
        if (waiting > 0 && !isSending) {
            SwCard(
                a,
                if (waiting == 1) ui("1 feedback is waiting to be sent") else ui("$waiting feedback items are waiting to be sent"),
                description = ui("They go out automatically when you're online."),
                stack = true
            ) {
                SwButton(a, ui("Send now"), {
                    isSending = true
                    scope.launch {
                        waiting = FeedbackOutbox.flush(ctx)
                        isSending = false
                        if (waiting == 0) outcome = "sent"
                    }
                })
            }
        }
        SwHint(a, ui("Your message goes to the developer through Google's Firebase service, with your app version, device model and Android version. Your email is sent only if you type it above."))
        SwCard(
            a, ui("Email the developer instead"),
            description = ui("Opens your email app with the message already written."),
            icon = FluentIcons.Regular.Edit, chevron = true,
            onClick = { if (message.isNotBlank()) FeedbackMailer.composeFeedback(ctx, category, message) }
        )
    }
}
