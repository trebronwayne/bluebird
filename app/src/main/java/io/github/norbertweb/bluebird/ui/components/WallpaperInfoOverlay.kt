package io.github.norbertweb.bluebird.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import io.github.norbertweb.bluebird.i18n.Icon
import io.github.norbertweb.bluebird.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import io.github.norbertweb.bluebird.AppLinks
import io.github.norbertweb.bluebird.LiveWallpaperType
import io.github.norbertweb.bluebird.i18n.ui
import io.github.norbertweb.bluebird.ui.theme.LocalBluebirdFontFamily
import io.github.norbertweb.bluebird.ui.theme.LocalIsDarkTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest

// ─────────────────────────────────────────────────────────────────────────────
// "About this wallpaper" button.
//
// While the desktop icons are hidden, a small picture button sits in the top-right corner, a bit
// like Windows' "Learn more about this picture". It fades away after IDLE_HIDE_MS without a touch on
// the desktop, and comes back with the next touch. Tapping it opens a card with the picture's
// title, author, source and licence.
// ─────────────────────────────────────────────────────────────────────────────

/** How long the desktop must go untouched before the button fades out. */
const val WALLPAPER_INFO_IDLE_MS = 5_000L

data class WallpaperDetails(
    val title: String,
    val author: String?,
    val source: String,
    val licence: String?,
    val link: String?,
    val licenceUrl: String?,
    val about: String,
    /** Anything Coil can load (a drawable id or a Uri), for the small preview. Null for none. */
    val thumbnail: Any?
)

/** What to tell the user about whatever the desktop is showing right now. */
fun wallpaperDetails(
    mode: DesktopWallpaperMode,
    imageIndex: Int,
    customUri: String,
    live: LiveWallpaperType
): WallpaperDetails = when {
    live != LiveWallpaperType.NONE -> WallpaperDetails(
        title = "Live wallpaper: " + live.name.lowercase().replaceFirstChar { it.uppercase() },
        author = "Bluebird", source = "Original animation", licence = "Apache License 2.0",
        link = null, licenceUrl = null, thumbnail = null,
        about = "An animated wallpaper drawn by Bluebird. Turn it off in Settings, Personalization, Background to use a picture."
    )
    mode == DesktopWallpaperMode.CUSTOM && customUri.isNotEmpty() -> WallpaperDetails(
        title = "Your own picture", author = null, source = "Chosen by you", licence = null,
        link = null, licenceUrl = null, thumbnail = android.net.Uri.parse(customUri),
        about = "You picked this picture yourself. Bluebird only shows it. It stays inside Bluebird and does not change your Android wallpaper."
    )
    mode == DesktopWallpaperMode.DEFAULT -> wallpaperInfo(imageIndex).let {
        WallpaperDetails(
            title = it.title, author = it.author, source = it.source, licence = it.licence,
            link = it.link, licenceUrl = it.licenceUrl, about = it.about, thumbnail = it.res
        )
    }
    else -> WallpaperDetails(
        title = "Gradient wallpaper", author = "Bluebird", source = "Original artwork", licence = "Apache License 2.0",
        link = null, licenceUrl = null, thumbnail = null,
        about = "A slow colour gradient made by Bluebird. Pick a picture instead in Settings, Personalization, Background."
    )
}

/**
 * Put this inside the desktop's root Box, above the icons. [active] should be true only while the
 * desktop icons are hidden. [lastTouchMs] must change whenever the desktop is touched. It is a lambda
 * on purpose: it is read here, inside a snapshotFlow, so a touch recomposes only this overlay and not
 * the whole desktop.
 */
@Composable
fun WallpaperInfoOverlay(active: Boolean, lastTouchMs: () -> Long, details: WallpaperDetails) {
    if (!active) return

    val context = LocalContext.current
    val dark = LocalIsDarkTheme.current
    val family = LocalBluebirdFontFamily.current
    var open by remember { mutableStateOf(false) }
    var buttonShown by remember { mutableStateOf(true) }

    // Show the button, then hide it again after a quiet spell. Every touch restarts the wait, and
    // the button stays while its card is open.
    LaunchedEffect(open) {
        snapshotFlow { lastTouchMs() }.collectLatest {
            buttonShown = true
            if (!open) {
                delay(WALLPAPER_INFO_IDLE_MS)
                buttonShown = false
            }
        }
    }

    val card = if (dark) Color(0xFF2B2B2B) else Color(0xFFFFFFFF)
    val line = if (dark) Color(0xFF454545) else Color(0xFFDCDCDC)
    val text1 = if (dark) Color(0xFFFFFFFF) else Color(0xFF1A1A1A)
    val text2 = if (dark) Color(0xFFC8C8C8) else Color(0xFF5C5C5C)
    val accent = if (dark) Color(0xFF60CDFF) else Color(0xFF0067C0)
    val shape = RoundedCornerShape(10.dp)

    Box(Modifier.fillMaxSize()) {
        if (open) {
            // Tapping anywhere outside the card closes it.
            Box(
                Modifier.fillMaxSize().clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { open = false }
            )
        }

        AnimatedVisibility(
            visible = buttonShown || open,
            modifier = Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(12.dp),
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(450))
        ) {
            Box(
                Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color(0x73000000))
                    .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape)
                    .clickable(role = Role.Button) { open = !open },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    FluentIcon.Image,
                    contentDescription = ui("About this wallpaper"),
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        if (open) {
            Column(
                Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(top = 60.dp, end = 12.dp, start = 12.dp)
                    .width(300.dp)
                    .shadow(14.dp, shape)
                    .clip(shape)
                    .background(card)
                    .border(1.dp, line, shape)
                    .padding(14.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (details.thumbnail != null) {
                    AsyncImage(
                        model = details.thumbnail,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxWidth().height(110.dp).clip(RoundedCornerShape(6.dp))
                    )
                }
                Text(ui(details.title), color = text1, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, fontFamily = family)
                details.author?.let {
                    Text(ui("by") + " " + it, color = text2, fontSize = 13.sp, fontFamily = family)
                }
                Text(ui(details.about), color = text2, fontSize = 12.5.sp, lineHeight = 17.sp, fontFamily = family)

                Box(Modifier.fillMaxWidth().height(1.dp).background(line))
                FactRow(ui("Source"), details.source, text1, text2, family)
                details.licence?.let { FactRow(ui("Licence"), it, text1, text2, family) }

                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    details.link?.let { url ->
                        PanelLink(ui("Original"), accent, family) { AppLinks.openUrl(context, url) }
                    }
                    details.licenceUrl?.let { url ->
                        PanelLink(ui("Licence"), accent, family) { AppLinks.openUrl(context, url) }
                    }
                    PanelLink(ui("All credits"), accent, family) {
                        AppLinks.openUrl(context, AppLinks.REPO_URL + "/blob/master/THIRD_PARTY_ASSETS.md")
                    }
                }
            }
        }
    }
}

@Composable
private fun FactRow(
    label: String, value: String, text1: Color, text2: Color,
    family: androidx.compose.ui.text.font.FontFamily
) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(label, color = text2, fontSize = 12.5.sp, fontFamily = family, modifier = Modifier.width(58.dp))
        Text(ui(value), color = text1, fontSize = 12.5.sp, fontFamily = family)
    }
}

@Composable
private fun PanelLink(
    label: String, color: Color, family: androidx.compose.ui.text.font.FontFamily, onClick: () -> Unit
) {
    Text(
        label, color = color, fontSize = 13.sp, fontFamily = family,
        modifier = Modifier.clip(RoundedCornerShape(3.dp)).clickable(role = Role.Button, onClick = onClick).padding(vertical = 6.dp)
    )
}
