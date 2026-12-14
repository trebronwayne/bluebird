package io.github.norbertweb.bluebird.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.norbertweb.bluebird.AppLinks
import io.github.norbertweb.bluebird.R
import io.github.norbertweb.bluebird.i18n.ui
import io.github.norbertweb.bluebird.ui.components.PngIcon
import io.github.norbertweb.bluebird.ui.theme.LocalBluebirdFontFamily
import io.github.norbertweb.bluebird.ui.theme.LocalIsDarkTheme

// ─────────────────────────────────────────────────────────────────────────────
// Disclaimer window. Opens once on first launch and any time from Settings → About and feedback.
// It is a FIXED-size window (see WindowManager: no resize handles, no maximise, no snapping),
// like a Windows 11 dialog box.
// ─────────────────────────────────────────────────────────────────────────────

/** Size of the window in dp (title bar included). Used by WindowManager's defaultSizeFor. */
const val DISCLAIMER_WINDOW_W = 440f
const val DISCLAIMER_WINDOW_H = 600f

@Composable
fun DisclaimerScreen(isDark: Boolean, onAccept: () -> Unit) {
    val ctx = LocalContext.current
    val dark = isDark || LocalIsDarkTheme.current
    val body = if (dark) Color(0xFF2B2B2B) else Color(0xFFFFFFFF)
    val footer = if (dark) Color(0xFF202020) else Color(0xFFF3F3F3)
    val text1 = if (dark) Color(0xFFFFFFFF) else Color(0xFF1A1A1A)
    val text2 = if (dark) Color(0xFFCFCFCF) else Color(0xFF5C5C5C)
    val line = if (dark) Color(0xFF3D3D3D) else Color(0xFFE0E0E0)
    val accent = Color(0xFF0067C0)
    val family = LocalBluebirdFontFamily.current

    Column(Modifier.fillMaxSize().background(body)) {
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                PngIcon(res = R.drawable.ic_app_disclaimer, modifier = Modifier.size(40.dp))
                Column {
                    Text(ui("Before you start"), color = text1, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, fontFamily = family)
                    Text(ui("Please read this short notice."), color = text2, fontSize = 13.sp, fontFamily = family)
                }
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(line))

            Point(ui("Not affiliated with Microsoft"), ui("Bluebird is an independent, open-source project. It is not affiliated with, endorsed by, sponsored by or connected to Microsoft Corporation."), text1, text2, family)
            Point(ui("Trademarks"), ui("Windows, Windows 11, Microsoft and related names and logos are trademarks of Microsoft Corporation. They appear here only to describe the look and feel that Bluebird takes inspiration from. Android, Google and other product names belong to their owners."), text1, text2, family)
            Point(ui("Not Windows"), ui("Bluebird is an Android launcher. It is not an operating system, contains no Windows code and cannot run Windows programs."), text1, text2, family)
            Point(ui("Your files are real"), ui("File Explorer, the Recycle Bin and the transfer window work on real files on this phone. Deleting, moving or overwriting a file can be permanent, so back up what matters."), text1, text2, family)
            Point(ui("Privacy"), ui("Bluebird has no account, no ads and no analytics, and it sends no usage data. A crash report is only written on this phone, and it is emailed only if you choose to send it."), text1, text2, family)
            Point(ui("No warranty"), ui("Bluebird is free software under the Apache License 2.0 and is provided \"as is\", without warranty of any kind. You use it at your own risk, and the developer is not liable for any loss or damage."), text1, text2, family)
            Point(ui("Third-party material"), ui("Some icons, fonts and libraries come from other open-source projects and stay under their own licences."), text1, text2, family)

            Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                LinkText(ui("Privacy policy"), accent, family) { AppLinks.openUrl(ctx, AppLinks.PRIVACY_URL) }
                LinkText(ui("Terms"), accent, family) { AppLinks.openUrl(ctx, AppLinks.TERMS_URL) }
                LinkText(ui("Source code"), accent, family) { AppLinks.openRepo(ctx) }
            }
        }

        Box(Modifier.fillMaxWidth().height(1.dp).background(line))
        Row(
            Modifier.fillMaxWidth().background(footer).padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.End
        ) {
            Box(
                Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(accent)
                    .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(4.dp))
                    .clickable(role = Role.Button, onClick = onAccept)
                    .padding(horizontal = 28.dp, vertical = 9.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(ui("I understand"), color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, fontFamily = family)
            }
        }
    }
}

@Composable
private fun Point(title: String, body: String, text1: Color, text2: Color, family: androidx.compose.ui.text.font.FontFamily) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(title, color = text1, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, fontFamily = family)
        Text(body, color = text2, fontSize = 13.sp, lineHeight = 18.sp, fontFamily = family)
    }
}

@Composable
private fun LinkText(label: String, color: Color, family: androidx.compose.ui.text.font.FontFamily, onClick: () -> Unit) {
    Text(
        label, color = color, fontSize = 13.sp, fontFamily = family,
        modifier = Modifier.clip(RoundedCornerShape(3.dp)).clickable(role = Role.Button, onClick = onClick).padding(vertical = 4.dp)
    )
}
