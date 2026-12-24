package io.github.norbertweb.bluebird.crash

import android.content.Context
import android.content.Intent
import android.os.Process
import io.github.norbertweb.bluebird.FeedbackMailer
import io.github.norbertweb.bluebird.edition.Edition
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.system.exitProcess

/**
 * Local crash reporting. There is NO crash-reporting service and nothing is uploaded.
 *
 * When Bluebird crashes, the error is written to a small text file inside the app's own storage. The next
 * time Bluebird starts, [showPendingReport] opens [CrashReportActivity]: a Windows 11 style window that says
 * "Bluebird crashed" and lets the person email the details to the developer (or copy them). They see the
 * whole text before anything is sent, and sending is their own choice in their own email app.
 *
 * Install once, as early as possible: MainActivity.onCreate() does this.
 */
object CrashReporter {
    private const val DIR_NAME = "crash"
    private const val REPORT_FILE = "last_crash.txt"
    private const val PENDING_FILE = "pending"
    private const val MAX_BREADCRUMBS = 40
    private const val MAX_TRACE_CHARS = 12_000

    private val breadcrumbs = java.util.ArrayDeque<String>()

    @Volatile
    private var installed = false

    /**
     * A short note about what the app was doing. The last few are added to the next crash report, which makes
     * crashes in menus and windows much easier to chase. Kept in memory only and never throws.
     */
    fun breadcrumb(message: String) {
        try {
            synchronized(breadcrumbs) {
                if (breadcrumbs.size >= MAX_BREADCRUMBS) breadcrumbs.pollFirst()
                breadcrumbs.addLast(message.take(200))
            }
            // Uptodown edition: also attached to the uploaded crash report, if the person allowed crash reports.
            Edition.breadcrumb(message)
        } catch (_: Throwable) {
            // A diagnostic note must never be able to crash the app.
        }
    }

    /** Records uncaught exceptions to a file, then lets Android handle the crash exactly as before. */
    fun install(context: Context) {
        if (installed) return
        installed = true
        val app = context.applicationContext
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            try {
                save(app, thread, error)
            } catch (_: Throwable) {
                // Out of memory or storage: nothing more can be done, and the crash must still end the process.
            }
            if (previous != null) {
                previous.uncaughtException(thread, error)
            } else {
                Process.killProcess(Process.myPid())
                exitProcess(10)
            }
        }
    }

    /** True when the last crash has not been shown to the person yet. */
    fun hasPending(context: Context): Boolean = File(dir(context), PENDING_FILE).exists()

    /** True when a crash report is stored (shown already or not). */
    fun hasReport(context: Context): Boolean = File(dir(context), REPORT_FILE).exists()

    fun readReport(context: Context): String? = try {
        File(dir(context), REPORT_FILE).takeIf { it.exists() }?.readText()
    } catch (_: Throwable) {
        null
    }

    fun clearPending(context: Context) {
        try { File(dir(context), PENDING_FILE).delete() } catch (_: Throwable) { }
    }

    /** Opens the crash window if the last run ended in a crash that has not been shown yet. */
    fun showPendingReport(context: Context) {
        if (hasPending(context)) open(context)
    }

    /** Opens the crash window for the stored report (also used by Settings, to look at the last crash again). */
    fun open(context: Context) {
        try {
            context.startActivity(
                Intent(context, CrashReportActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        } catch (_: Throwable) {
            // The crash window is a courtesy; failing to open it must never stop Bluebird from starting.
        }
    }

    private fun dir(context: Context): File = File(context.applicationContext.filesDir, DIR_NAME)

    private fun save(app: Context, thread: Thread, error: Throwable) {
        val dir = dir(app).apply { mkdirs() }
        File(dir, REPORT_FILE).writeText(buildReport(app, thread, error))
        File(dir, PENDING_FILE).writeText("1")
    }

    private fun buildReport(app: Context, thread: Thread, error: Throwable): String {
        val writer = StringWriter()
        PrintWriter(writer).use { error.printStackTrace(it) }
        val trace = writer.toString()
        val time = SimpleDateFormat("yyyy-MM-dd HH:mm:ss Z", Locale.US).format(Date())

        return buildString {
            appendLine("Bluebird crash report")
            appendLine("Time: $time")
            appendLine(FeedbackMailer.deviceSummary(app))
            appendLine("Thread: ${thread.name}")
            appendLine()
            appendLine("Error:")
            appendLine(trace.take(MAX_TRACE_CHARS))
            if (trace.length > MAX_TRACE_CHARS) appendLine("... (shortened)")
            val crumbs = synchronized(breadcrumbs) { breadcrumbs.toList() }
            if (crumbs.isNotEmpty()) {
                appendLine()
                appendLine("Recent activity:")
                crumbs.forEach { appendLine("- $it") }
            }
        }
    }
}
