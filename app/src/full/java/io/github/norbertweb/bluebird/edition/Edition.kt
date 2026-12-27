package io.github.norbertweb.bluebird.edition

import android.app.Application
import android.content.Context
import android.os.Bundle
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.crashlytics.FirebaseCrashlytics
import io.github.norbertweb.bluebird.BackgroundJobs
import io.github.norbertweb.bluebird.FeedbackOutbox

/**
 * The Uptodown edition. Adds Firebase Analytics, Crashlytics, Remote Config (update prompt) and Firestore
 * (feedback), with these defaults:
 *
 *  - Crash reports are ON by default, so crashes can be fixed, and the person can turn them off in the consent
 *    prompt or in Settings → Privacy & security (the choice is then kept).
 *  - Usage statistics is ON by default and can be turned off the same way.
 *  - The daily update check is ON by default and can be turned off in Settings.
 *  - Firebase collection is switched OFF in the manifest (src/full) and is set from these choices here at start-up.
 *  - The daily update check runs only if "Check for updates" was allowed. Checking by hand in Settings is the
 *    person's own request and always works.
 *  - Feedback is sent only when the person presses Send.
 *
 * What is logged is listed in EDITIONS.md. Nothing about installed apps, files, contacts or the person is sent.
 * The F-Droid / IzzyOnDroid / GitHub edition has an Edition object with the same functions that does nothing.
 */
object Edition {
    const val IS_FULL = true

    private const val PREFS = "edition_consent"
    private const val K_ASKED = "asked"
    private const val K_ANALYTICS = "analytics"
    private const val K_CRASH = "crash_reports"
    private const val K_UPDATES = "update_checks"

    @Volatile
    private var appContext: Context? = null

    private fun prefs(ctx: Context) = ctx.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    // ── Google services ──────────────────────────────────────────────────────────────────────

    /**
     * Some phones have Play services without the Google Services Framework. Analytics then crashes
     * inside Google's own code (SecurityException on com.google.android.gsf.gservices), which cannot
     * be caught here, so Analytics stays off on those phones.
     */
    private fun hasGoogleServices(ctx: Context): Boolean = runCatching {
        ctx.packageManager.resolveContentProvider("com.google.android.gsf.gservices", 0) != null
    }.getOrDefault(false)

    private fun analyticsUsable(ctx: Context) = analyticsAllowed(ctx) && hasGoogleServices(ctx)

    // ── Permission (statistics and crash reports start ON, update checks all start ON) ───────────────────────────────────────────────────────────

    fun consentAsked(ctx: Context): Boolean = prefs(ctx).getBoolean(K_ASKED, false)
    fun analyticsAllowed(ctx: Context): Boolean = prefs(ctx).getBoolean(K_ANALYTICS, true)
    /** ON unless the person turned it off: a missing value means "never chosen", which counts as on. */
    fun crashReportsAllowed(ctx: Context): Boolean = prefs(ctx).getBoolean(K_CRASH, true)
    fun updateChecksAllowed(ctx: Context): Boolean = prefs(ctx).getBoolean(K_UPDATES, true)

    /** Saves all three choices at once (the consent prompt) and puts them into effect. */
    fun saveConsent(ctx: Context, analytics: Boolean, crashReports: Boolean, updateChecks: Boolean) {
        val wasAnalytics = analyticsAllowed(ctx)
        prefs(ctx).edit()
            .putBoolean(K_ASKED, true)
            .putBoolean(K_ANALYTICS, analytics)
            .putBoolean(K_CRASH, crashReports)
            .putBoolean(K_UPDATES, updateChecks)
            .apply()
        putIntoEffect(ctx, wasAnalytics)
    }

    // One switch at a time (Settings). Each also counts as having been asked.
    fun setAnalytics(ctx: Context, on: Boolean) = change(ctx, K_ANALYTICS, on)
    fun setCrashReports(ctx: Context, on: Boolean) = change(ctx, K_CRASH, on)
    fun setUpdateChecks(ctx: Context, on: Boolean) = change(ctx, K_UPDATES, on)

    private fun change(ctx: Context, key: String, on: Boolean) {
        val wasAnalytics = analyticsAllowed(ctx)
        prefs(ctx).edit().putBoolean(K_ASKED, true).putBoolean(key, on).apply()
        putIntoEffect(ctx, wasAnalytics)
    }

    private fun putIntoEffect(ctx: Context, wasAnalytics: Boolean) {
        val app = ctx.applicationContext
        runCatching { FirebaseAnalytics.getInstance(app).setAnalyticsCollectionEnabled(analyticsUsable(app)) }
        // Withdrawing permission also deletes what Firebase kept on the device and starts a new anonymous id.
        if (wasAnalytics && !analyticsAllowed(app) && hasGoogleServices(app)) runCatching { FirebaseAnalytics.getInstance(app).resetAnalyticsData() }
        runCatching { FirebaseCrashlytics.getInstance().setCrashlyticsCollectionEnabled(crashReportsAllowed(app)) }
        BackgroundJobs.onAppStart(app)
    }

    // ── Start-up ─────────────────────────────────────────────────────────────────────────────

    /** Call once from MainActivity.onCreate. Applies the saved choices and schedules the allowed background jobs. */
    fun onAppCreate(app: Application) {
        appContext = app.applicationContext
        runCatching { FirebaseAnalytics.getInstance(app).setAnalyticsCollectionEnabled(analyticsUsable(app)) }
        runCatching { FirebaseCrashlytics.getInstance().setCrashlyticsCollectionEnabled(crashReportsAllowed(app)) }
        BackgroundJobs.onAppStart(app)
    }

    // ── What gets logged ─────────────────────────────────────────────────────────────────────

    /** Logs a usage event, only if the person allowed usage statistics. Names: letters, digits, underscore. */
    fun event(name: String, vararg params: Pair<String, Any>) {
        val app = appContext ?: return
        if (!analyticsUsable(app)) return
        val bundle = Bundle()
        for ((key, value) in params) {
            when (value) {
                is Int -> bundle.putLong(key, value.toLong())
                is Long -> bundle.putLong(key, value)
                is Float -> bundle.putDouble(key, value.toDouble())
                is Double -> bundle.putDouble(key, value)
                else -> bundle.putString(key, value.toString().take(100))
            }
        }
        runCatching { FirebaseAnalytics.getInstance(app).logEvent(name.take(40), bundle) }
    }

    /** A user property to split reports by (for example the Display size). Only with usage statistics allowed. */
    fun property(name: String, value: String) {
        val app = appContext ?: return
        if (!analyticsUsable(app)) return
        runCatching { FirebaseAnalytics.getInstance(app).setUserProperty(name.take(24), value.take(36)) }
    }

    /** A short note that is attached to the next crash report. Only with crash reports allowed. */
    fun breadcrumb(message: String) {
        val app = appContext ?: return
        if (!crashReportsAllowed(app)) return
        runCatching { FirebaseCrashlytics.getInstance().log(message.take(200)) }
    }

    // ── Feedback ─────────────────────────────────────────────────────────────────────────────

    /** Saves the feedback on the device and delivers it to the developer as soon as there is a network. */
    suspend fun submitFeedback(ctx: Context, category: String, message: String, replyEmail: String?): FeedbackDelivery {
        val item = FeedbackOutbox.create(ctx, message, replyEmail, category)
        FeedbackOutbox.enqueue(ctx, item)
        val delivered = FeedbackOutbox.trySend(ctx, item)
        if (!delivered) BackgroundJobs.flushFeedbackSoon(ctx)
        event("feedback_submitted", "category" to category)
        return if (delivered) FeedbackDelivery.SENT else FeedbackDelivery.QUEUED
    }
}
