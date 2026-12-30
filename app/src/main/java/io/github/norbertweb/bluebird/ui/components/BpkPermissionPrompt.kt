package io.github.norbertweb.bluebird.ui.components

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import io.github.norbertweb.bluebird.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.norbertweb.bluebird.R

/** Human readable capability name, e.g. "Connect to the Internet". Used by the installer and the prompt. */
fun bpkCapabilityLabel(context: Context, capability: String): String = when (capability) {
    BpkCapability.LOG -> context.getString(R.string.bpk2_cap_logs)
    BpkCapability.APP_STORAGE -> context.getString(R.string.bpk2_cap_app_storage)
    BpkCapability.INTERNET -> context.getString(R.string.bpk2_cap_internet)
    BpkCapability.MEDIA_PICKER -> context.getString(R.string.bpk2_cap_media_picker)
    BpkCapability.FILE_PICKER -> context.getString(R.string.bpk2_cap_file_picker)
    BpkCapability.VIDEO -> context.getString(R.string.bpk2_cap_video_playback)
    BpkCapability.AUDIO -> context.getString(R.string.bpk2_cap_audio_playback)
    BpkCapability.BRIGHTNESS -> context.getString(R.string.bpk2_cap_brightness_control)
    else -> capability
}

/** The question shown in the prompt, e.g. "Allow Notepad to connect to the Internet?". */
fun bpkPermissionQuestion(context: Context, capability: String, appName: String): String = when (capability) {
    BpkCapability.LOG -> context.getString(R.string.bpk2_perm_q_logs, appName)
    BpkCapability.APP_STORAGE -> context.getString(R.string.bpk2_perm_q_app_storage, appName)
    BpkCapability.INTERNET -> context.getString(R.string.bpk2_perm_q_internet, appName)
    BpkCapability.MEDIA_PICKER -> context.getString(R.string.bpk2_perm_q_media_picker, appName)
    BpkCapability.FILE_PICKER -> context.getString(R.string.bpk2_perm_q_file_picker, appName)
    BpkCapability.VIDEO -> context.getString(R.string.bpk2_perm_q_video_playback, appName)
    BpkCapability.AUDIO -> context.getString(R.string.bpk2_perm_q_audio_playback, appName)
    BpkCapability.BRIGHTNESS -> context.getString(R.string.bpk2_perm_q_brightness_control, appName)
    else -> capability
}

/**
 * In-window permission prompt (Windows 11 / Android style). Drawn over the app's own window,
 * not as a separate Dialog, so it can never appear detached from the app that asked.
 */
@Composable
fun BpkPermissionPrompt(
    appName: String,
    capability: String,
    icon: Bitmap?,
    isDark: Boolean,
    onAllow: () -> Unit,
    onDeny: () -> Unit
) {
    val context = LocalContext.current
    val card = if (isDark) Color(0xFF2B2B2B) else Color(0xFFF9F9F9)
    val text = if (isDark) Color.White else Color.Black
    val dim = text.copy(alpha = 0.66f)
    val border = if (isDark) Color(0xFF454545) else Color(0xFFD0D0D0)
    val accent = Color(0xFF496925)
    val interaction = remember { MutableInteractionSource() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.45f))
            // swallow taps on the scrim so the page underneath is not clicked by accident
            .clickable(interactionSource = interaction, indication = null, onClick = {}),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .padding(20.dp)
                .widthIn(max = 380.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(card)
                .border(1.dp, border, RoundedCornerShape(8.dp))
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (icon != null) {
                    Image(
                        bitmap = icon.asImageBitmap(),
                        contentDescription = null,
                        modifier = Modifier.size(40.dp).clip(RoundedCornerShape(8.dp))
                    )
                }
                Text(
                    context.getString(R.string.bpk2_perm_title, appName),
                    color = text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold
                )
            }
            Text(bpkPermissionQuestion(context, capability, appName), color = text, fontSize = 14.sp)
            Text(context.getString(R.string.bpk2_perm_hint), color = dim, fontSize = 12.sp)
            Spacer(Modifier.height(4.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PromptButton(context.getString(R.string.bpk2_perm_allow), true, accent, text, border, Modifier.weight(1f), onAllow)
                PromptButton(context.getString(R.string.bpk2_perm_deny), false, accent, text, border, Modifier.weight(1f), onDeny)
            }
        }
    }
}

@Composable
private fun PromptButton(
    label: String, primary: Boolean, accent: Color, text: Color, border: Color,
    modifier: Modifier, onClick: () -> Unit
) {
    val shape = RoundedCornerShape(4.dp)
    Box(
        modifier = modifier
            .height(36.dp)
            .clip(shape)
            .background(if (primary) accent else Color.Transparent)
            .border(1.dp, if (primary) accent else border, shape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = if (primary) Color.White else text, fontSize = 13.sp)
    }
}
