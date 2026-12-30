package io.github.norbertweb.bluebird.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import io.github.norbertweb.bluebird.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.norbertweb.bluebird.edition.Edition
import io.github.norbertweb.bluebird.i18n.ui
import io.github.norbertweb.bluebird.ui.theme.LocalIsDarkTheme

/**
 * Asks, once, what the Uptodown edition may share. Usage statistics and crash reports start ON (the person can switch
 * them off), as do update checks. Currently not shown: see PopupSchedule.PRIVACY_PROMPT_ENABLED.
 * It is only ever shown when [Edition.IS_FULL] and [Edition.consentAsked] is false, so the
 * F-Droid / IzzyOnDroid / GitHub edition never sees it. The same three switches live in Settings → Privacy &
 * security, so the choice can be changed at any time.
 *
 * Closing the sheet without choosing (for example with the Back button) saves nothing and it is asked again next time.
 */
@Composable
fun TelemetryConsentPrompt(onFinished: () -> Unit) {
    val ctx = LocalContext.current
    val dark = LocalIsDarkTheme.current
    val sheet = rememberOobeSheetState()
    var usage by remember { mutableStateOf(Edition.analyticsAllowed(ctx)) }   // on by default; the person can switch it off
    var crashes by remember { mutableStateOf(Edition.crashReportsAllowed(ctx)) }   // on by default; the person can switch it off
    var updates by remember { mutableStateOf(Edition.updateChecksAllowed(ctx)) }

    fun save(u: Boolean, c: Boolean, up: Boolean) {
        Edition.saveConsent(ctx, analytics = u, crashReports = c, updateChecks = up)
        sheet.close()
    }

    OobeTheme(dark) {
        val w = LocalOobe.current
        OobeSheet(
            state = sheet,
            onClosed = { onFinished() },
            canDismissByScrim = false
        ) {
            OobeSheetLayout(
                art = null,
                primary = { m -> OobePrimaryButton(ui("Save my choices"), { save(usage, crashes, updates) }, m) },
                secondary = { m -> OobeLinkButton(ui("No thanks, turn everything off"), { save(false, false, false) }, m) },
                tertiary = { OobeLinkButton(ui("Allow all"), { save(true, true, true) }) }
            ) {
                Text(
                    ui("Help improve Bluebird?"),
                    color = w.text,
                    fontSize = if (compact) 22.sp else 26.sp,
                    lineHeight = if (compact) 28.sp else 32.sp
                )
                Text(
                    ui("This edition can share a little information with the developer through Google's Firebase service. Usage statistics (analytics), crash reports and update checks are on by default. You can change all three here or any time in Settings."),
                    color = w.textSecondary,
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )
                Column(Modifier.padding(top = 2.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    ConsentRow(
                        ui("Usage statistics"),
                        ui("On by default. Which Bluebird features are used, your Display size and theme, and your device model and Android version. You can switch this off."),
                        usage
                    ) { usage = it }
                    ConsentRow(
                        ui("Crash reports"),
                        ui("On by default. If Bluebird crashes, the error details are sent so it can be fixed. You can switch this off."),
                        crashes
                    ) { crashes = it }
                    ConsentRow(
                        ui("Check for updates"),
                        ui("Once a day, ask whether a newer version is on Uptodown."),
                        updates
                    ) { updates = it }
                }
                Text(
                    ui("Never sent: your files, contacts, photos, messages or the list of apps you have installed."),
                    color = w.textTertiary,
                    fontSize = 12.sp,
                    lineHeight = 16.sp
                )
            }
        }
    }
}

@Composable
private fun ConsentRow(title: String, text: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val w = LocalOobe.current
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = w.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Text(text, color = w.textSecondary, fontSize = 12.sp, lineHeight = 16.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedTrackColor = w.accent, checkedThumbColor = Color.White)
        )
    }
}
