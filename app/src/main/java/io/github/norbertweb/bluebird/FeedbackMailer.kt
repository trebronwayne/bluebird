package io.github.norbertweb.bluebird

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build

/**
 * Where feedback and crash reports go.
 *
 * Bluebird has no server, no account and no analytics. Feedback and crash reports are written into an
 * email that opens in the person's own email app, so they can read it and decide whether to send it.
 * Nothing leaves the device unless they press Send there.
 */
object DeveloperContact {
    const val EMAIL = "trebronwayne@gmail.com"
}

object FeedbackMailer {

    fun versionName(ctx: Context): String =
        runCatching { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName }.getOrNull() ?: "unknown"

    fun versionCode(ctx: Context): Long = runCatching {
        val info = ctx.packageManager.getPackageInfo(ctx.packageName, 0)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) info.longVersionCode
        else @Suppress("DEPRECATION") info.versionCode.toLong()
    }.getOrDefault(0L)

    /** App version and device model only. No identifiers of any kind. */
    fun deviceSummary(ctx: Context): String = buildString {
        appendLine("App: Bluebird ${versionName(ctx)} (build ${versionCode(ctx)})")
        appendLine("Android: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
        append("Device: ${Build.MANUFACTURER} ${Build.MODEL}")
    }

    /**
     * Opens the person's email app with a draft to the developer. Returns false when no email app is
     * installed (the caller then offers to copy the text instead).
     */
    fun compose(ctx: Context, subject: String, body: String): Boolean {
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${DeveloperContact.EMAIL}")).apply {
            putExtra(Intent.EXTRA_EMAIL, arrayOf(DeveloperContact.EMAIL))
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, body)
            if (ctx !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try { ctx.startActivity(intent); true } catch (_: Exception) { false }
    }

    /** Feedback from Settings or the rating pop-up: the message, then the device summary. */
    fun composeFeedback(ctx: Context, category: String, message: String): Boolean {
        val subject = "Bluebird feedback: $category (${versionName(ctx)})"
        val body = message.trim() + "\n\n---\n" + deviceSummary(ctx)
        return compose(ctx, subject, body)
    }

    fun copyToClipboard(ctx: Context, label: String, text: String) {
        runCatching {
            val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            cm.setPrimaryClip(ClipData.newPlainText(label, text))
        }
    }
}
