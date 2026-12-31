package io.github.norbertweb.bluebird.crash

import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import io.github.norbertweb.bluebird.i18n.Icon
import io.github.norbertweb.bluebird.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.norbertweb.bluebird.DeveloperContact
import io.github.norbertweb.bluebird.FeedbackMailer
import io.github.norbertweb.bluebird.ui.components.FluentIcon

/**
 * "Bluebird crashed": a Windows 11 style window that opens on the next start after a crash.
 *
 * It runs in its own process (see the manifest), so it stays on screen even if the desktop crashes again
 * while starting. It needs nothing from the rest of the app: no view model, no theme, no network.
 * Nothing is sent anywhere by Bluebird. "Email the developer" opens the person's own email app with the
 * report already written; they can read it and choose whether to send.
 */
class CrashReportActivity : ComponentActivity() {

    private var report by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        loadReport()
        setContent { io.github.norbertweb.bluebird.ui.components.BluebirdDirection { CrashWindow(report = report, onClose = { finish() }) }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        loadReport()
    }

    private fun loadReport() {
        report = CrashReporter.readReport(this)
        // It is on screen now: from here on it is "seen", so it does not open again on every start.
        CrashReporter.clearPending(this)
    }
}

// ── Windows 11 colours (Fluent), light and dark ──────────────────────────────

private class CrashColors(
    val scrim: Color,
    val window: Color,
    val footer: Color,
    val border: Color,
    val text: Color,
    val textSecondary: Color,
    val subtle: Color,
    val code: Color,
    val accent: Color,
    val onAccent: Color,
    val warning: Color
)

private val DarkCrashColors = CrashColors(
    scrim = Color(0x99000000), window = Color(0xFF2B2B2B), footer = Color(0xFF202020),
    border = Color(0xFF454545), text = Color(0xFFFFFFFF), textSecondary = Color(0xFFCFCFCF),
    subtle = Color(0xFF3A3A3A), code = Color(0xFF1C1C1C), accent = Color(0xFF60CDFF),
    onAccent = Color(0xFF000000), warning = Color(0xFFFCE100)
)

private val LightCrashColors = CrashColors(
    scrim = Color(0x66000000), window = Color(0xFFF9F9F9), footer = Color(0xFFF0F0F0),
    border = Color(0xFFD1D1D1), text = Color(0xFF1A1A1A), textSecondary = Color(0xFF5C5C5C),
    subtle = Color(0xFFFFFFFF), code = Color(0xFFFFFFFF), accent = Color(0xFF0067C0),
    onAccent = Color(0xFFFFFFFF), warning = Color(0xFF9D5D00)
)

@Composable
private fun CrashWindow(report: String?, onClose: () -> Unit) {
    val context = LocalContext.current
    val dark = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
        Configuration.UI_MODE_NIGHT_YES
    val c = if (dark) DarkCrashColors else LightCrashColors
    val shape = RoundedCornerShape(8.dp)

    var showDetails by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf<String?>(null) }

    val whenText = report?.lineSequence()?.firstOrNull { it.startsWith("Time:") }?.removePrefix("Time:")?.trim()
    val details = report ?: "No crash report is stored."

    fun emailDeveloper() {
        val subject = "Bluebird crash report (${FeedbackMailer.versionName(context)})"
        val body = "What were you doing when Bluebird crashed? (optional)\n\n\n" +
            "------------------------------\n" + details
        notice = if (FeedbackMailer.compose(context, subject, body)) null
        else {
            FeedbackMailer.copyToClipboard(context, "Bluebird crash report", body)
            "No email app was found. The details were copied. Please send them to ${DeveloperContact.EMAIL}."
        }
    }

    fun copyDetails() {
        FeedbackMailer.copyToClipboard(context, "Bluebird crash report", details)
        notice = "Details copied."
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(c.scrim)
            // The scrim swallows taps so the window is only closed deliberately (Close, X or Back).
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { }
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            Modifier
                .widthIn(max = 400.dp)
                .fillMaxWidth()
                .shadow(16.dp, shape)
                .clip(shape)
                .background(c.window)
                .border(BorderStroke(1.dp, c.border), shape)
                .verticalScroll(rememberScrollState())
        ) {
            // Title bar
            Row(
                Modifier.fillMaxWidth().height(36.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Spacer(Modifier.width(12.dp))
                Icon(FluentIcon.Warning, contentDescription = null, tint = c.warning, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(8.dp))
                Text("Bluebird", color = c.text, fontSize = 12.sp, modifier = Modifier.weight(1f))
                Box(
                    Modifier.width(46.dp).height(36.dp).clickable(onClick = onClose),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(FluentIcon.Dismiss, contentDescription = "Close", tint = c.text, modifier = Modifier.size(14.dp))
                }
            }

            // Message
            Row(
                Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Icon(FluentIcon.Warning, contentDescription = null, tint = c.warning, modifier = Modifier.size(32.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Bluebird crashed", color = c.text, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                    Text(
                        "Bluebird closed unexpectedly" + (if (whenText != null) " ($whenText)" else "") + ". Sorry about that.",
                        color = c.textSecondary, fontSize = 13.sp, lineHeight = 18.sp
                    )
                    Text(
                        "If you email the details to the developer, the problem can be fixed in a future update. Nothing is sent automatically: your email app opens, and you choose whether to send.",
                        color = c.textSecondary, fontSize = 13.sp, lineHeight = 18.sp
                    )
                    Text(
                        if (showDetails) "Hide details" else "Show details",
                        color = c.accent, fontSize = 13.sp, fontWeight = FontWeight.Medium,
                        modifier = Modifier.clickable { showDetails = !showDetails }.padding(vertical = 4.dp)
                    )
                    if (showDetails) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .heightIn(max = 180.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(c.code)
                                .border(BorderStroke(1.dp, c.border), RoundedCornerShape(4.dp))
                                .verticalScroll(rememberScrollState())
                                .horizontalScroll(rememberScrollState())
                                .padding(8.dp)
                        ) {
                            Text(
                                details, color = c.text, fontSize = 10.sp, lineHeight = 14.sp,
                                fontFamily = FontFamily.Monospace, softWrap = false
                            )
                        }
                    }
                    if (notice != null) {
                        Text(notice!!, color = c.text, fontSize = 12.sp, lineHeight = 17.sp)
                    }
                }
            }

            // Footer with the buttons, like a Windows 11 dialog
            Column(
                Modifier.fillMaxWidth().background(c.footer).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CrashButton("Email the developer", c.accent, c.onAccent, null, Modifier.fillMaxWidth()) { emailDeveloper() }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CrashButton("Copy details", c.subtle, c.text, c.border, Modifier.weight(1f)) { copyDetails() }
                    CrashButton("Close", c.subtle, c.text, c.border, Modifier.weight(1f)) { onClose() }
                }
            }
        }
    }
}

@Composable
private fun CrashButton(
    label: String,
    background: Color,
    textColor: Color,
    borderColor: Color?,
    modifier: Modifier,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(4.dp)
    Box(
        modifier
            .height(34.dp)
            .clip(shape)
            .background(background)
            .then(if (borderColor != null) Modifier.border(BorderStroke(1.dp, borderColor), shape) else Modifier)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = textColor, fontSize = 13.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center, maxLines = 1)
    }
}
