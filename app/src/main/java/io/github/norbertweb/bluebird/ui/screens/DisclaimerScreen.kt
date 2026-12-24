package io.github.norbertweb.bluebird.ui.screens

import io.github.norbertweb.bluebird.edition.Edition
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import io.github.norbertweb.bluebird.AppLinks
import io.github.norbertweb.bluebird.R
import io.github.norbertweb.bluebird.i18n.ui
import io.github.norbertweb.bluebird.ui.components.FluentIcon
import io.github.norbertweb.bluebird.ui.components.PngIcon
import io.github.norbertweb.bluebird.ui.theme.LocalBluebirdFontFamily
import io.github.norbertweb.bluebird.ui.theme.LocalIsDarkTheme

// ─────────────────────────────────────────────────────────────────────────────
// Disclaimer window. Opens once on first launch and any time from Settings → About and feedback.
// It is a FIXED-size window (see WindowManager: no resize handles, no maximise, no snapping),
// like a Windows 11 dialog box.
//
// Layout: a wallpaper-art header, a highlighted "not affiliated" card, one card per point
// (each with a small coloured icon), and a footer with the links and the confirm button.
// ─────────────────────────────────────────────────────────────────────────────

/** Size of the window in dp (title bar included). Used by WindowManager's defaultSizeFor. */
const val DISCLAIMER_WINDOW_W = 440f
const val DISCLAIMER_WINDOW_H = 600f

private val Accent = Color(0xFF0067C0)
private val Amber = Color(0xFFC77700)
private val Green = Color(0xFF107C10)
private val Violet = Color(0xFF7A4EDB)
private val Slate = Color(0xFF5B6B7F)

@Composable
fun DisclaimerScreen(isDark: Boolean, onAccept: () -> Unit) {
    val ctx = LocalContext.current
    val dark = isDark || LocalIsDarkTheme.current
    val body = if (dark) Color(0xFF2B2B2B) else Color(0xFFFFFFFF)
    val footer = if (dark) Color(0xFF202020) else Color(0xFFF3F3F3)
    val card = if (dark) Color(0xFF353535) else Color(0xFFF6F6F6)
    val text1 = if (dark) Color(0xFFFFFFFF) else Color(0xFF1A1A1A)
    val text2 = if (dark) Color(0xFFCFCFCF) else Color(0xFF5C5C5C)
    val line = if (dark) Color(0xFF454545) else Color(0xFFE2E2E2)
    val link = if (dark) Color(0xFF60CDFF) else Accent
    val family = LocalBluebirdFontFamily.current

    Column(Modifier.fillMaxSize().background(body)) {
        Header(family)

        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Callout(
                title = ui("Not affiliated with Microsoft"),
                body = ui("Bluebird is an independent, open-source project. It is not affiliated with, endorsed by, sponsored by or connected to Microsoft Corporation."),
                dark = dark, text1 = text1, text2 = text2, family = family
            )
            InfoCard(FluentIcon.Document, Amber, ui("Trademarks"),
                ui("Windows, Windows 11, Microsoft and related names and logos are trademarks of Microsoft Corporation. They appear here only to describe the look and feel that Bluebird takes inspiration from. Android, Google and other product names belong to their owners."),
                card, line, text1, text2, family)
            InfoCard(FluentIcon.Code, Accent, ui("Not Windows"),
                ui("Bluebird is an Android launcher. It is not an operating system, contains no Windows code and cannot run Windows programs."),
                card, line, text1, text2, family)
            InfoCard(FluentIcon.Warning, Amber, ui("Your files are real"),
                ui("File Explorer, the Recycle Bin and the transfer window work on real files on this phone. Deleting, moving or overwriting a file can be permanent, so back up what matters."),
                card, line, text1, text2, family)
            InfoCard(FluentIcon.LockClosed, Green, ui("Privacy"),
                if (Edition.IS_FULL) {
                    ui("Bluebird has no account and no ads. In this Uptodown edition, crash reports are on by default and you can turn them off, while usage statistics and update checks stay off until you allow them, in Settings under Privacy and security. Your files, contacts and installed apps are never sent.")
                } else {
                    ui("Bluebird has no account, no ads and no analytics, and it sends no usage data. A crash report is only written on this phone, and it is emailed only if you choose to send it.")
                },
                card, line, text1, text2, family)
            InfoCard(FluentIcon.Info, Slate, ui("No warranty"),
                ui("Bluebird is free software under the Apache License 2.0 and is provided \"as is\", without warranty of any kind. You use it at your own risk, and the developer is not liable for any loss or damage."),
                card, line, text1, text2, family)
            InfoCard(FluentIcon.Link, Violet, ui("Third-party material"),
                ui("Fonts, libraries and some images and icons come from other sources and stay under their own licences. Bluebird's built-in wallpapers are original artwork, the developer's own images, or photographs used under their own licences."),
                card, line, text1, text2, family)
        }

        Box(Modifier.fillMaxWidth().height(1.dp).background(line))
        Row(
            Modifier.fillMaxWidth().background(footer).padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                LinkText(ui("Privacy"), link, family) { AppLinks.openUrl(ctx, AppLinks.PRIVACY_URL) }
                LinkText(ui("Terms"), link, family) { AppLinks.openUrl(ctx, AppLinks.TERMS_URL) }
                LinkText(ui("Source"), link, family) { AppLinks.openRepo(ctx) }
            }
            Box(
                Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(Accent)
                    .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(6.dp))
                    .clickable(role = Role.Button, onClick = onAccept)
                    .padding(horizontal = 26.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(ui("I understand"), color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, fontFamily = family)
            }
        }
    }
}

/** Wallpaper-art banner with the shield badge and the title. Always dark, so its text is always white. */
@Composable
private fun Header(family: FontFamily) {
    Box(Modifier.fillMaxWidth().height(124.dp)) {
        // AsyncImage decodes at the size it is drawn; the wallpaper is far larger than this banner.
        AsyncImage(
            model = R.drawable.desktop_wp_4,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(listOf(Color(0x33000814), Color(0xB3000814)))
            )
        )
        Row(
            Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                Modifier
                    .size(60.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.16f))
                    .border(1.dp, Color.White.copy(alpha = 0.38f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                PngIcon(res = R.drawable.ic_app_disclaimer, modifier = Modifier.size(40.dp))
            }
            Column(Modifier.padding(bottom = 2.dp)) {
                Text(
                    ui("Before you start"), color = Color.White, fontSize = 21.sp,
                    fontWeight = FontWeight.SemiBold, fontFamily = family,
                    modifier = Modifier.semantics { heading() }
                )
                Text(
                    ui("A short notice about Bluebird."), color = Color.White.copy(alpha = 0.86f),
                    fontSize = 13.sp, fontFamily = family
                )
            }
        }
    }
}

/** The main point, set apart from the rest with the accent colour. */
@Composable
private fun Callout(title: String, body: String, dark: Boolean, text1: Color, text2: Color, family: FontFamily) {
    val tint = if (dark) Color(0xFF60CDFF) else Accent
    val shape = RoundedCornerShape(10.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(tint.copy(alpha = if (dark) 0.14f else 0.09f))
            .border(1.dp, tint.copy(alpha = 0.40f), shape)
            .semantics(mergeDescendants = true) {}
            .padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            Modifier.size(36.dp).clip(CircleShape).background(Accent),
            contentAlignment = Alignment.Center
        ) {
            Icon(FluentIcon.Shield, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
        }
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, color = text1, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, fontFamily = family)
            Text(body, color = text2, fontSize = 13.sp, lineHeight = 18.sp, fontFamily = family)
        }
    }
}

@Composable
private fun InfoCard(
    icon: ImageVector, tint: Color, title: String, body: String,
    card: Color, line: Color, text1: Color, text2: Color, family: FontFamily
) {
    val shape = RoundedCornerShape(10.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(card)
            .border(1.dp, line, shape)
            .semantics(mergeDescendants = true) {}
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            Modifier.size(32.dp).clip(RoundedCornerShape(8.dp)).background(tint.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, color = text1, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, fontFamily = family)
            Text(body, color = text2, fontSize = 12.5.sp, lineHeight = 17.sp, fontFamily = family)
        }
    }
}

@Composable
private fun LinkText(label: String, color: Color, family: FontFamily, onClick: () -> Unit) {
    Text(
        label, color = color, fontSize = 13.sp, fontFamily = family,
        modifier = Modifier.clip(RoundedCornerShape(3.dp)).clickable(role = Role.Button, onClick = onClick).padding(vertical = 6.dp)
    )
}
