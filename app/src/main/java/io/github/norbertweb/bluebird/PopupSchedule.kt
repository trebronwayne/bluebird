package io.github.norbertweb.bluebird

import android.content.Context

/**
 * How a pop-up ended.
 *  - ACCEPTED  : default-launcher sheet → user tried to set it; feedback sheet → feedback was sent.
 *  - DISMISSED : closed without acting ("Maybe later" / "Not now" / tap outside / Back).
 *  - NEVER     : "Don't remind me again" / "Don't ask again".
 */
enum class PromptOutcome { ACCEPTED, DISMISSED, NEVER }

/** The two scheduled pop-ups. Also used by Settings → Accessibility to preview them on demand. */
enum class PromptKind { DEFAULT_LAUNCHER, FEEDBACK }

/** At most ONE scheduled pop-up per app process, so a single launch never stacks prompts. */
object PopupSession {
    @Volatile
    var promptShown = false
}

/**
 * Decides WHEN the two scheduled pop-ups may appear. Everything is local (SharedPreferences) and
 * every number you might want to tune is a constant below.
 *
 * Privacy choices pop-up (Uptodown edition only)
 *  - switched off (PRIVACY_PROMPT_ENABLED). If switched on: never on first launch, 1 day after the app was first seen AND from the 2nd session
 *
 * Default-launcher pop-up
 *  - never when Bluebird already is the default launcher
 *  - first reminder 1 day after the app was first seen (or 1 day after "Maybe later" in setup)
 *  - every dismissal makes the next reminder further away: 1 → 3 → 7 → 14 → 30 days (then every 30)
 *  - from the 3rd time on, the sheet offers "Don't remind me again"
 *
 * Feedback pop-up
 *  - first ask only once the person has actually used the app: 3 days AND 4 sessions
 *  - after sending feedback: again in 30 days
 *  - after dismissing: 7 days, then 30, then 90 days
 *  - from the 3rd time on, the sheet offers "Don't ask again"
 *
 * Both
 *  - never within 12 hours of any other scheduled pop-up
 */
object PopupSchedule {
    private const val FILE = "popup_schedule_v1"
    private const val HOUR = 60L * 60L * 1000L
    private const val DAY = 24L * HOUR

    /** The privacy choices prompt is kept in the code but not shown. The switches are in Settings. */
    const val PRIVACY_PROMPT_ENABLED = false

    // ── tunables ──────────────────────────────────────────────────────────────
    private val DEFAULT_BACKOFF_DAYS = longArrayOf(1, 3, 7, 14, 30)
    private const val DEFAULT_FIRST_DELAY_DAYS = 1L

    private const val PRIVACY_FIRST_DELAY_DAYS = 1L
    private const val PRIVACY_MIN_SESSIONS = 2

    private const val FEEDBACK_FIRST_DELAY_DAYS = 3L
    private const val FEEDBACK_MIN_SESSIONS = 4
    private const val FEEDBACK_AFTER_SUBMIT_DAYS = 30L
    private const val FEEDBACK_AFTER_1_DISMISS_DAYS = 7L
    private const val FEEDBACK_AFTER_2_DISMISS_DAYS = 30L
    private const val FEEDBACK_AFTER_MANY_DISMISS_DAYS = 90L

    private const val MIN_GAP_BETWEEN_PROMPTS_HOURS = 12L

    /** After this many dismissals the sheet shows the "don't remind me again" link. */
    const val SHOW_NEVER_AFTER = 2

    private fun sp(ctx: Context) =
        ctx.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    /** Call once per app process (ViewModel init). Records the first-seen time and counts sessions. */
    fun registerSession(ctx: Context) {
        val s = sp(ctx)
        val e = s.edit()
        if (!s.contains("first_seen")) e.putLong("first_seen", System.currentTimeMillis())
        e.putInt("sessions", s.getInt("sessions", 0) + 1)
        e.apply()
    }

    private fun gapTooSmall(ctx: Context, now: Long): Boolean {
        val last = sp(ctx).getLong("last_any_shown", 0L)
        return last != 0L && now - last < MIN_GAP_BETWEEN_PROMPTS_HOURS * HOUR
    }

    // ── privacy choices ───────────────────────────────────────────────────────

    fun shouldShowPrivacy(ctx: Context, now: Long): Boolean {
        val s = sp(ctx)
        val first = s.getLong("first_seen", now)
        return now >= first + PRIVACY_FIRST_DELAY_DAYS * DAY && s.getInt("sessions", 0) >= PRIVACY_MIN_SESSIONS
    }

    // ── default launcher ──────────────────────────────────────────────────────

    fun defaultDismissals(ctx: Context): Int = sp(ctx).getInt("dl_dismissals", 0)

    /** The person pressed "Maybe later" on the setup step: first reminder comes after a day. */
    fun noteSetupSkippedDefault(ctx: Context) {
        sp(ctx).edit().putLong("dl_last_shown", System.currentTimeMillis()).apply()
    }

    fun shouldShowDefaultLauncher(ctx: Context, isDefault: Boolean, now: Long): Boolean {
        if (isDefault) return false
        val s = sp(ctx)
        if (s.getBoolean("dl_never", false)) return false
        if (gapTooSmall(ctx, now)) return false
        val first = s.getLong("first_seen", now)
        val last = s.getLong("dl_last_shown", 0L)
        val dismissals = s.getInt("dl_dismissals", 0)
        val dueAt = if (last == 0L) {
            first + DEFAULT_FIRST_DELAY_DAYS * DAY
        } else {
            last + DEFAULT_BACKOFF_DAYS[dismissals.coerceIn(0, DEFAULT_BACKOFF_DAYS.size - 1)] * DAY
        }
        return now >= dueAt
    }

    fun markDefaultShown(ctx: Context, now: Long) {
        sp(ctx).edit().putLong("dl_last_shown", now).putLong("last_any_shown", now).apply()
    }

    fun recordDefaultOutcome(ctx: Context, outcome: PromptOutcome, nowDefault: Boolean) {
        val s = sp(ctx)
        when {
            outcome == PromptOutcome.NEVER -> s.edit().putBoolean("dl_never", true).apply()
            outcome == PromptOutcome.ACCEPTED && nowDefault -> Unit // default now: nothing more to schedule
            else -> s.edit().putInt("dl_dismissals", s.getInt("dl_dismissals", 0) + 1).apply()
        }
    }

    // ── feedback ──────────────────────────────────────────────────────────────

    fun feedbackDismissals(ctx: Context): Int = sp(ctx).getInt("fb_dismissals", 0)

    fun shouldShowFeedback(ctx: Context, now: Long): Boolean {
        val s = sp(ctx)
        if (s.getBoolean("fb_never", false)) return false
        if (gapTooSmall(ctx, now)) return false
        val first = s.getLong("first_seen", now)
        val sessions = s.getInt("sessions", 0)
        val last = s.getLong("fb_last_shown", 0L)
        if (last == 0L) {
            return now >= first + FEEDBACK_FIRST_DELAY_DAYS * DAY && sessions >= FEEDBACK_MIN_SESSIONS
        }
        val waitDays = if (s.getString("fb_last_outcome", "") == "submitted") {
            FEEDBACK_AFTER_SUBMIT_DAYS
        } else {
            when (s.getInt("fb_dismissals", 0)) {
                0, 1 -> FEEDBACK_AFTER_1_DISMISS_DAYS
                2 -> FEEDBACK_AFTER_2_DISMISS_DAYS
                else -> FEEDBACK_AFTER_MANY_DISMISS_DAYS
            }
        }
        return now >= last + waitDays * DAY
    }

    fun markFeedbackShown(ctx: Context, now: Long) {
        sp(ctx).edit().putLong("fb_last_shown", now).putLong("last_any_shown", now).apply()
    }

    fun recordFeedbackOutcome(ctx: Context, outcome: PromptOutcome) {
        val s = sp(ctx)
        when (outcome) {
            PromptOutcome.ACCEPTED -> s.edit()
                .putString("fb_last_outcome", "submitted")
                .putInt("fb_dismissals", 0)
                .apply()
            PromptOutcome.DISMISSED -> s.edit()
                .putString("fb_last_outcome", "dismissed")
                .putInt("fb_dismissals", s.getInt("fb_dismissals", 0) + 1)
                .apply()
            PromptOutcome.NEVER -> s.edit().putBoolean("fb_never", true).apply()
        }
    }
}
