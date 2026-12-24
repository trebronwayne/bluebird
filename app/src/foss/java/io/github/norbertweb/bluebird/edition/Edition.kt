package io.github.norbertweb.bluebird.edition

import android.app.Application
import android.content.Context

/**
 * The F-Droid / IzzyOnDroid / GitHub edition. Nothing is collected, uploaded or checked: every function here
 * does nothing, and [IS_FULL] is false so the shared code hides the related screens.
 *
 * The Uptodown edition has its own Edition object with the same functions (src/full). Shared code only ever
 * talks to this one, so the two editions cannot drift apart.
 */
object Edition {
    const val IS_FULL = false

    fun onAppCreate(app: Application) = Unit
    fun event(name: String, vararg params: Pair<String, Any>) = Unit
    fun property(name: String, value: String) = Unit
    fun breadcrumb(message: String) = Unit

    /** True so the consent prompt never appears: there is nothing to ask about. */
    fun consentAsked(ctx: Context): Boolean = true
    fun analyticsAllowed(ctx: Context): Boolean = false
    fun crashReportsAllowed(ctx: Context): Boolean = false
    fun updateChecksAllowed(ctx: Context): Boolean = false
    fun saveConsent(ctx: Context, analytics: Boolean, crashReports: Boolean, updateChecks: Boolean) = Unit

    /** There is no feedback service here: callers use the email route. */
    suspend fun submitFeedback(ctx: Context, category: String, message: String, replyEmail: String?): FeedbackDelivery =
        FeedbackDelivery.UNAVAILABLE
}
