package io.github.norbertweb.bluebird

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.google.android.gms.tasks.Tasks
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.ktx.Firebase
import com.google.firebase.remoteconfig.ktx.remoteConfig
import com.google.firebase.remoteconfig.ktx.remoteConfigSettings
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import io.github.norbertweb.bluebird.edition.Edition
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// ─────────────────────────────────────────────────────────────────────────────
// BACKGROUND JOBS — update checks, update reminders, feedback delivery
//
// UPTODOWN ("full") EDITION ONLY. This file does not exist in the F-Droid / IzzyOnDroid / GitHub edition.
// The daily update check and reminder are on by default and stop when the person turns "Check for updates"
// off in Settings (Edition.updateChecksAllowed). Feedback is delivered only for messages the person
// sent themselves.
//
// Everything runs through WorkManager, so Android batches it with other apps' work, runs it only
// when the conditions hold (network for the network jobs) and never keeps Bluebird alive. Nothing
// here uses a foreground service, a wake lock or a polling loop.
//
//  UPDATE CHECK    once a day (and shortly after the app starts, if the last check is old):
//                  read the latest version from Firebase Remote Config. When a newer version
//                  exists it is REMEMBERED, and from then on this job does nothing at all — the
//                  app stops checking.
//  UPDATE REMINDER once a day, no network needed: while an update is remembered and not yet
//                  installed, post a notification that opens the download link that came from
//                  Firebase (our Uptodown page). The moment the installed version reaches the
//                  remembered one, reminders stop and daily checking resumes.
//  FEEDBACK        feedback is saved on the device first and delivered whenever the network is
//                  there: immediately when possible, otherwise by a daily job, until the server
//                  has confirmed it.
// ─────────────────────────────────────────────────────────────────────────────

// ── Update state (small, local, no network) ────────────────────────────────────────────────

object UpdatePrefs {
    private const val PREFS = "update_state"

    private fun p(ctx: Context) = ctx.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun installedVersionCode(ctx: Context): Long = try {
        val info = ctx.packageManager.getPackageInfo(ctx.packageName, 0)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) info.longVersionCode else @Suppress("DEPRECATION") info.versionCode.toLong()
    } catch (_: Exception) { 0L }

    /** Version code of a newer release we already know about (0 = none). */
    fun pendingCode(ctx: Context): Long = p(ctx).getLong("pending_code", 0L)
    fun pendingName(ctx: Context): String = p(ctx).getString("pending_name", "") ?: ""
    fun pendingUrl(ctx: Context): String = p(ctx).getString("pending_url", "") ?: ""
    fun pendingNotes(ctx: Context): String = p(ctx).getString("pending_notes", "") ?: ""
    fun lastCheckMs(ctx: Context): Long = p(ctx).getLong("last_check_ms", 0L)

    fun markChecked(ctx: Context) { p(ctx).edit().putLong("last_check_ms", System.currentTimeMillis()).apply() }

    fun savePending(ctx: Context, code: Long, name: String, url: String, notes: String) {
        p(ctx).edit().putLong("pending_code", code).putString("pending_name", name)
            .putString("pending_url", url).putString("pending_notes", notes).apply()
    }

    private const val REMIND_AFTER_MS = 24L * 60 * 60 * 1000

    /** "Remind me later": the launch prompt and the notification stay quiet for a day. */
    fun remindLater(ctx: Context) {
        p(ctx).edit().putLong("remind_after", System.currentTimeMillis() + REMIND_AFTER_MS).apply()
    }

    fun isSnoozed(ctx: Context): Boolean = System.currentTimeMillis() < p(ctx).getLong("remind_after", 0L)

    fun clearPending(ctx: Context) {
        p(ctx).edit().remove("pending_code").remove("pending_name").remove("pending_url").remove("pending_notes").remove("remind_after").apply()
    }

    /** True when a newer release is known and the installed version is still older. */
    fun isUpdatePending(ctx: Context): Boolean = pendingCode(ctx) > installedVersionCode(ctx)

    /** Drops a remembered update once it has been installed. Cheap; safe to call any time. */
    fun reconcile(ctx: Context) {
        if (pendingCode(ctx) > 0L && installedVersionCode(ctx) >= pendingCode(ctx)) clearPending(ctx)
    }

    fun askedNotificationPermission(ctx: Context): Boolean = p(ctx).getBoolean("asked_notif_permission", false)
    fun setAskedNotificationPermission(ctx: Context) { p(ctx).edit().putBoolean("asked_notif_permission", true).apply() }
}

// ── Update check ───────────────────────────────────────────────────────────────────────────────

sealed class UpdateCheckResult {
    object UpToDate : UpdateCheckResult()
    object Failed : UpdateCheckResult()
    data class Available(val versionName: String, val notes: String, val url: String) : UpdateCheckResult()
}

object UpdateChecker {
    /** Version name and release notes for "What's new". Offline, the last fetched copy is returned. */
    suspend fun whatsNew(): Pair<String, String> = withContext(Dispatchers.IO) {
        runCatching {
            val rc = Firebase.remoteConfig
            rc.setConfigSettingsAsync(remoteConfigSettings { minimumFetchIntervalInSeconds = 0L })
            runCatching { Tasks.await(rc.fetchAndActivate(), 25, TimeUnit.SECONDS) }
            rc.getString("latest_version_name") to rc.getString("release_notes")
        }.getOrDefault("" to "")
    }

    // Remote Config keys (Firebase console → Remote Config):
    //   latest_version_code (Number), latest_version_name (String), release_notes (String),
    //   download_url (String) — the Uptodown page the update notification opens.
    suspend fun check(ctx: Context, minFetchSeconds: Long = 3600L): UpdateCheckResult = withContext(Dispatchers.IO) {
        val app = ctx.applicationContext
        val rc = Firebase.remoteConfig
        rc.setConfigSettingsAsync(remoteConfigSettings { minimumFetchIntervalInSeconds = minFetchSeconds })
        val fetched = runCatching { Tasks.await(rc.fetchAndActivate(), 25, TimeUnit.SECONDS) }.isSuccess
        if (!fetched) return@withContext UpdateCheckResult.Failed

        UpdatePrefs.markChecked(app)
        val latest = rc.getLong("latest_version_code")
        if (latest > UpdatePrefs.installedVersionCode(app)) {
            val url = rc.getString("download_url").ifBlank { AppLinks.STORE_URL }
            val name = rc.getString("latest_version_name")
            val notes = rc.getString("release_notes")
            // Remember it: from now on checking stops and reminders take over.
            UpdatePrefs.savePending(app, latest, name, url, notes)
            UpdateCheckResult.Available(name, notes, url)
        } else {
            UpdatePrefs.clearPending(app)
            UpdateCheckResult.UpToDate
        }
    }
}

object UpdateNotifier {
    private const val CHANNEL_ID = "bluebird_updates"
    private const val NOTIFICATION_ID = 4101

    fun canNotify(ctx: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return false
        return NotificationManagerCompat.from(ctx).areNotificationsEnabled()
    }

    /** Posts (or refreshes) the "update available" notification. Silently does nothing if notifications are off. */
    fun post(ctx: Context) {
        val app = ctx.applicationContext
        if (!canNotify(app)) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = app.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, io.github.norbertweb.bluebird.i18n.ui(app, "App updates"), NotificationManager.IMPORTANCE_DEFAULT).apply {
                    description = io.github.norbertweb.bluebird.i18n.ui(app, "Tells you when a new version of Bluebird is available.")
                }
            )
        }
        val url = UpdatePrefs.pendingUrl(app).ifBlank { AppLinks.STORE_URL }
        val name = UpdatePrefs.pendingName(app)
        val open = PendingIntent.getActivity(
            app, 0,
            Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notes = UpdatePrefs.pendingNotes(app)
        val builder = NotificationCompat.Builder(app, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_update)
            .setContentTitle(io.github.norbertweb.bluebird.i18n.ui(app, if (name.isNotBlank()) "Bluebird $name is available" else "A new version of Bluebird is available"))
            .setContentText(io.github.norbertweb.bluebird.i18n.ui(app, "Tap to download the update."))
            .setContentIntent(open)
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
        if (notes.isNotBlank()) builder.setStyle(NotificationCompat.BigTextStyle().bigText(notes + "\n\nTap to download the update."))
        runCatching { NotificationManagerCompat.from(app).notify(NOTIFICATION_ID, builder.build()) }
    }

    fun cancel(ctx: Context) {
        runCatching { NotificationManagerCompat.from(ctx.applicationContext).cancel(NOTIFICATION_ID) }
    }
}

/** Daily update check. Does nothing while an update is already known (the app has stopped checking). */
class UpdateCheckWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext
        if (!Edition.updateChecksAllowed(app)) return Result.success()   // permission withdrawn since it was scheduled
        UpdatePrefs.reconcile(app)
        if (UpdatePrefs.isUpdatePending(app)) return Result.success()
        when (val result = UpdateChecker.check(app, minFetchSeconds = 3600L)) {
            is UpdateCheckResult.Available -> UpdateNotifier.post(app)
            else -> Unit   // up to date or offline: try again at the next scheduled run, never a retry storm
        }
        return Result.success()
    }
}

/** Daily reminder while an update is known and not installed. Needs no network at all. */
class UpdateReminderWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext
        if (!Edition.updateChecksAllowed(app)) { UpdateNotifier.cancel(app); return Result.success() }
        UpdatePrefs.reconcile(app)
        if (!UpdatePrefs.isUpdatePending(app)) UpdateNotifier.cancel(app)
        else if (!UpdatePrefs.isSnoozed(app)) UpdateNotifier.post(app)
        return Result.success()
    }
}

// ── Feedback outbox ────────────────────────────────────────────────────────────────────────────

data class PendingFeedback(
    val id: String = UUID.randomUUID().toString(),
    val message: String,
    val email: String?,
    val category: String,
    val createdAtMs: Long = System.currentTimeMillis(),
    val appVersion: String,
    val deviceModel: String,
    val deviceManufacturer: String,
    val androidSdk: Int,
    val attempts: Int = 0
)

/**
 * Feedback is written to the device first, then delivered. If the network is down it simply waits
 * in this outbox and the daily FeedbackWorker (and the next app start) deliver it, so nothing is
 * lost and nobody has to retype it. Each item has its own id used as the Firestore document id,
 * so a retry never creates a duplicate.
 */
object FeedbackOutbox {
    private const val PREFS = "feedback_outbox"
    private const val KEY = "items"
    private const val MAX_ATTEMPTS = 40
    private val gson = Gson()

    private fun p(ctx: Context) = ctx.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    @Synchronized
    fun pending(ctx: Context): List<PendingFeedback> = try {
        val type = object : TypeToken<List<PendingFeedback>>() {}.type
        gson.fromJson<List<PendingFeedback>>(p(ctx).getString(KEY, "[]"), type) ?: emptyList()
    } catch (_: Exception) { emptyList() }

    @Synchronized
    private fun save(ctx: Context, items: List<PendingFeedback>) {
        p(ctx).edit().putString(KEY, gson.toJson(items)).apply()
    }

    fun create(ctx: Context, message: String, email: String?, category: String): PendingFeedback {
        val version = runCatching { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName }.getOrNull() ?: "unknown"
        return PendingFeedback(
            message = message.trim(), email = email?.trim()?.ifBlank { null }, category = category,
            appVersion = version, deviceModel = Build.MODEL, deviceManufacturer = Build.MANUFACTURER,
            androidSdk = Build.VERSION.SDK_INT
        )
    }

    @Synchronized
    fun enqueue(ctx: Context, item: PendingFeedback) { save(ctx, pending(ctx) + item) }

    @Synchronized
    private fun remove(ctx: Context, id: String) { save(ctx, pending(ctx).filterNot { it.id == id }) }

    @Synchronized
    private fun bumpAttempts(ctx: Context, id: String) {
        save(ctx, pending(ctx).map { if (it.id == id) it.copy(attempts = it.attempts + 1) else it })
    }

    /** Tries to deliver one item and waits for the server's confirmation. True once it is stored. */
    suspend fun trySend(ctx: Context, item: PendingFeedback): Boolean = withContext(Dispatchers.IO) {
        val doc = hashMapOf(
            "message" to item.message,
            "email" to item.email,
            "category" to item.category,
            "appVersion" to item.appVersion,
            "deviceModel" to item.deviceModel,
            "deviceManufacturer" to item.deviceManufacturer,
            "androidSdk" to item.androidSdk,
            "createdAtDevice" to item.createdAtMs,
            "timestamp" to FieldValue.serverTimestamp()
        )
        try {
            Tasks.await(FirebaseFirestore.getInstance().collection("feedback").document(item.id).set(doc), 20, TimeUnit.SECONDS)
            remove(ctx, item.id)
            true
        } catch (e: Exception) {
            val denied = (e.cause as? FirebaseFirestoreException)?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED
            // A retry of something the server already stored looks like an update and is refused:
            // that means the first attempt did arrive, so stop retrying it. Also give up after a
            // long run of failures so one bad item cannot make the job run forever.
            if ((denied && item.attempts > 0) || item.attempts + 1 >= MAX_ATTEMPTS) remove(ctx, item.id)
            else bumpAttempts(ctx, item.id)
            false
        }
    }

    /** Delivers everything waiting. Returns how many are still waiting afterwards. */
    suspend fun flush(ctx: Context): Int {
        for (item in pending(ctx)) trySend(ctx, item)
        return pending(ctx).size
    }
}

/** Delivers waiting feedback. Runs when the network is available; also once a day. */
class FeedbackWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        FeedbackOutbox.flush(applicationContext)
        return Result.success()   // anything left is picked up by the next scheduled run
    }
}

// ── Scheduling ─────────────────────────────────────────────────────────────────────────────────

object BackgroundJobs {
    private const val UPDATE_CHECK_DAILY = "bluebird_update_check_daily"
    private const val UPDATE_CHECK_NOW   = "bluebird_update_check_now"
    private const val UPDATE_REMINDER    = "bluebird_update_reminder_daily"
    private const val FEEDBACK_DAILY     = "bluebird_feedback_daily"
    private const val FEEDBACK_NOW       = "bluebird_feedback_now"
    private const val CHECK_IF_OLDER_THAN_MS = 6L * 60 * 60 * 1000

    private val needsNetwork = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

    /**
     * Call at app start and whenever the person changes the update-check permission. Registers the daily jobs
     * when update checks are allowed (KEEP, so it never resets them) and cancels them when they are not.
     */
    fun onAppStart(ctx: Context) {
        val app = ctx.applicationContext
        runCatching {
            val wm = WorkManager.getInstance(app)
            UpdatePrefs.reconcile(app)

            if (Edition.updateChecksAllowed(app)) {
                wm.enqueueUniquePeriodicWork(
                    UPDATE_CHECK_DAILY, ExistingPeriodicWorkPolicy.KEEP,
                    PeriodicWorkRequestBuilder<UpdateCheckWorker>(24, TimeUnit.HOURS).setConstraints(needsNetwork).build()
                )
                wm.enqueueUniquePeriodicWork(
                    UPDATE_REMINDER, ExistingPeriodicWorkPolicy.KEEP,
                    PeriodicWorkRequestBuilder<UpdateReminderWorker>(24, TimeUnit.HOURS).build()
                )
                // One cheap check if the last one is old and no update is known yet.
                if (!UpdatePrefs.isUpdatePending(app) &&
                    System.currentTimeMillis() - UpdatePrefs.lastCheckMs(app) > CHECK_IF_OLDER_THAN_MS) {
                    wm.enqueueUniqueWork(
                        UPDATE_CHECK_NOW, ExistingWorkPolicy.KEEP,
                        OneTimeWorkRequestBuilder<UpdateCheckWorker>().setConstraints(needsNetwork).build()
                    )
                }
            } else {
                wm.cancelUniqueWork(UPDATE_CHECK_DAILY)
                wm.cancelUniqueWork(UPDATE_CHECK_NOW)
                wm.cancelUniqueWork(UPDATE_REMINDER)
                UpdateNotifier.cancel(app)
            }

            // Feedback the person already sent keeps being delivered: daily, and now if anything is waiting.
            wm.enqueueUniquePeriodicWork(
                FEEDBACK_DAILY, ExistingPeriodicWorkPolicy.KEEP,
                PeriodicWorkRequestBuilder<FeedbackWorker>(24, TimeUnit.HOURS).setConstraints(needsNetwork).build()
            )
            if (FeedbackOutbox.pending(app).isNotEmpty()) flushFeedbackSoon(app)
        }
    }

    /** Queues a delivery attempt for waiting feedback; it runs as soon as there is a network. */
    fun flushFeedbackSoon(ctx: Context) {
        runCatching {
            WorkManager.getInstance(ctx.applicationContext).enqueueUniqueWork(
                FEEDBACK_NOW, ExistingWorkPolicy.REPLACE,
                OneTimeWorkRequestBuilder<FeedbackWorker>().setConstraints(needsNetwork).build()
            )
        }
    }
}
