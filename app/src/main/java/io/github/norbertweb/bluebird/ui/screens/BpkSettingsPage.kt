package io.github.norbertweb.bluebird.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fluent.ui.system.icons.FluentIcons
import fluent.ui.system.icons.regular.ArrowClockwise
import fluent.ui.system.icons.regular.Code
import io.github.norbertweb.bluebird.AppLinks
import io.github.norbertweb.bluebird.ui.components.BpkReminderPrefs
import io.github.norbertweb.bluebird.ui.components.LocalMicaBackdrop

// ─────────────────────────────────────────────────────────────────────────────
// SETTINGS → BPK APPS
//
// Deliberately small. The full BPK developer guide lives in the Bluebird repository, so this
// page only explains what BPK is and links to it, instead of duplicating pages of documentation
// inside the app. Every surface is a near-opaque tonal fill and every text colour comes from
// Settings' own theme, so contrast does not depend on the wallpaper behind the blur.
// ─────────────────────────────────────────────────────────────────────────────

@Composable
internal fun BpkAppsSettings(a: ScreenArgs) {
    val ctx = a.ctx
    val mica = LocalMicaBackdrop.current
    val card = when {
        !mica -> a.surfaceBg
        a.isDark -> Color(0xF0262626)
        else -> Color(0xF5FFFFFF)
    }
    val stroke = if (a.isDark) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.09f)
    var remindersOn by remember { mutableStateOf(BpkReminderPrefs.isEnabled(ctx)) }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {

        Box(
            Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(card)
                .border(BorderStroke(1.dp, stroke), RoundedCornerShape(8.dp))
        ) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(
                        Modifier.size(44.dp).clip(RoundedCornerShape(8.dp)).background(a.accent.copy(alpha = if (a.isDark) 0.22f else 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(FluentIcons.Regular.Code, null, tint = a.accent, modifier = Modifier.size(24.dp))
                    }
                    Column(Modifier.weight(1f)) {
                        Text("Build apps for Bluebird", color = a.textColor, fontSize = (17 * a.scale).sp, fontWeight = FontWeight.SemiBold)
                        Text("BPK packages turn a web app into an installable Bluebird app.", color = a.textColor.copy(alpha = 0.75f), fontSize = (12.5f * a.scale).sp)
                    }
                }
                Text(
                    "The BPK developer guide covers the manifest, permissions, the JavaScript bridge, packaging and updates. It is kept in the Bluebird repository so it is always current.",
                    color = a.textColor.copy(alpha = 0.8f), fontSize = (13 * a.scale).sp
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { AppLinks.openBpkGuide(ctx) },
                        shape = RoundedCornerShape(6.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = a.accent, contentColor = Color.White)
                    ) { Text("Open BPK developer guide", fontSize = (13 * a.scale).sp, fontWeight = FontWeight.SemiBold) }
                    OutlinedButton(
                        onClick = { AppLinks.openUrl(ctx, AppLinks.BPK_DOCS_URL) },
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, a.textColor.copy(alpha = 0.28f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = a.textColor)
                    ) { Text("All documentation", fontSize = (13 * a.scale).sp, maxLines = 1) }
                }
            }
        }

        SettingsGroup("Reminders", a) {
            SToggle(
                icon = FluentIcons.Regular.ArrowClockwise,
                label = "BPK tips and reminders",
                sub = "Occasional tips about building apps for Bluebird. Tap one to open the guide.",
                a = a,
                checked = remindersOn,
                onToggle = { remindersOn = !remindersOn; BpkReminderPrefs.setEnabled(ctx, remindersOn) }
            )
        }
    }
}
