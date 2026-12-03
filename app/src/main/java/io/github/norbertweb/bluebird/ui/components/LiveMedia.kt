package io.github.norbertweb.bluebird.ui.components

import android.content.ComponentName
import android.net.Uri
import android.os.Build
import android.util.Size
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.media3.common.C
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import coil.compose.AsyncImage
import io.github.norbertweb.bluebird.media.PlaybackService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

// ═══════════════════════════════════════════════════════════════════════════
//  LiveMedia.kt — links the Action Center music card to your media player.
//
//  Your player already runs inside PlaybackService (a Media3 session), so this
//  just attaches a second MediaController to the same session. Whatever Films &
//  TV is playing shows up here (title, artist, artwork, progress) and the card's
//  buttons control the very same queue. Nothing is stopped when the flyout
//  closes — the controller is simply released.
// ═══════════════════════════════════════════════════════════════════════════

class LiveMediaHandle(
    val state: MediaState?,
    val previous: () -> Unit,
    val playPause: () -> Unit,
    val next: () -> Unit
)

@Composable
fun rememberLiveMedia(): LiveMediaHandle {
    val context = LocalContext.current
    var controller by remember { mutableStateOf<MediaController?>(null) }
    var snapshot by remember { mutableStateOf<MediaState?>(null) }

    // Connect to the same session the Films & TV window uses.
    DisposableEffect(Unit) {
        val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        future.addListener(
            { controller = runCatching { future.get() }.getOrNull() },
            ContextCompat.getMainExecutor(context)
        )
        onDispose {
            MediaController.releaseFuture(future)
            controller = null
        }
    }

    // Mirror the player's state.
    DisposableEffect(controller) {
        val c = controller ?: return@DisposableEffect onDispose {}
        val listener = object : Player.Listener {
            override fun onEvents(player: Player, events: Player.Events) {
                snapshot = player.toMediaState()
            }
        }
        c.addListener(listener)
        snapshot = c.toMediaState()
        onDispose { c.removeListener(listener) }
    }

    // Progress only needs polling while something is actually playing.
    val playing = snapshot?.isPlaying == true
    LaunchedEffect(controller, playing) {
        val c = controller ?: return@LaunchedEffect
        while (playing) {
            delay(500L)
            snapshot = c.toMediaState()
        }
    }

    return LiveMediaHandle(
        state = snapshot,
        previous = {
            controller?.let { c ->
                // Same behaviour as Windows: restart the track first, go back only if already near the start.
                if (c.currentPosition > 3000L) c.seekTo(0L) else c.seekToPreviousMediaItem()
            }
        },
        playPause = { controller?.let { c -> if (c.isPlaying) c.pause() else c.play() } },
        next = { controller?.seekToNextMediaItem() }
    )
}

private fun Player.toMediaState(): MediaState? {
    val item = currentMediaItem ?: return null
    val md = item.mediaMetadata
    val dur = duration.takeIf { it != C.TIME_UNSET && it > 0L } ?: 0L
    val pos = currentPosition.coerceAtLeast(0L)
    val isVideo = md.mediaType == MediaMetadata.MEDIA_TYPE_VIDEO
    val artist = md.artist?.toString().orEmpty().takeUnless { it.equals("Unknown Artist", ignoreCase = true) }.orEmpty()
    return MediaState(
        title = md.title?.toString().orEmpty().ifBlank { "Unknown title" },
        artist = artist.ifBlank { if (isVideo) "Video" else "Unknown artist" },
        sourceApp = if (isVideo) "Films & TV" else "Music",
        artworkUri = md.artworkUri,
        sourceUri = item.localConfiguration?.uri,
        isVideo = isVideo,
        isPlaying = isPlaying,
        progress = if (dur > 0L) (pos.toFloat() / dur).coerceIn(0f, 1f) else 0f,
        positionMs = pos,
        durationMs = dur
    )
}

private fun clock(ms: Long): String {
    val total = (ms / 1000L).coerceAtLeast(0L)
    val h = total / 3600; val m = (total % 3600) / 60; val s = total % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
}

/** Artwork from the file itself (embedded art or a video frame) when the track has no art URI. */
@Composable
private fun rememberThumbnail(uri: Uri?): ImageBitmap? {
    val context = LocalContext.current
    val bmp by produceState<ImageBitmap?>(initialValue = null, uri) {
        value = if (uri != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.loadThumbnail(uri, Size(256, 256), null).asImageBitmap()
                }.getOrNull()
            }
        } else null
    }
    return bmp
}

// ───────────────────────────── The card ─────────────────────────────────────

@Composable
fun FlyoutMediaCard(
    hazeState: dev.chrisbanes.haze.HazeState,
    t: FlyoutTokens,
    m: FlyoutMetrics,
    textScale: Float
) {
    val live = rememberLiveMedia()
    val media = live.state
    val connected = media != null

    FlyoutCard(hazeState, t) {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clickable(enabled = connected) { FlyoutHooks.onOpenMediaPlayer?.invoke() }
            ) {
                Box(
                    Modifier.size(64.dp).clip(RoundedCornerShape(6.dp)).background(t.accent.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    val thumb = rememberThumbnail(if (media != null && media.artworkUri == null) media.sourceUri else null)
                    when {
                        media?.artworkUri != null ->
                            AsyncImage(media.artworkUri, null, Modifier.size(64.dp), contentScale = ContentScale.Crop)
                        thumb != null ->
                            Image(thumb, null, Modifier.size(64.dp), contentScale = ContentScale.Crop)
                        else -> FlyoutGlyphIcon(FlyoutGlyph.MusicNote, t.accent, size = 28.dp)
                    }
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        media?.sourceApp ?: "Media", color = t.textTertiary,
                        fontSize = m.font(11f, textScale), maxLines = 1
                    )
                    Text(
                        media?.title ?: "No media playing", color = t.text,
                        fontSize = m.font(14f, textScale), fontWeight = FontWeight.SemiBold,
                        maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        media?.artist ?: "Start playback in Films & TV", color = t.textSecondary,
                        fontSize = m.font(12f, textScale), maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            Box(
                Modifier.fillMaxWidth().height(3.dp).clip(CircleShape)
                    .background(t.sliderInactive.copy(alpha = 0.35f))
            ) {
                Box(
                    Modifier.fillMaxWidth(media?.progress ?: 0f)
                        .fillMaxHeight().background(t.accent)
                )
            }
            Row(Modifier.fillMaxWidth().padding(top = 4.dp)) {
                Text(
                    clock(media?.positionMs ?: 0L), color = t.textTertiary,
                    fontSize = m.font(11f, textScale), modifier = Modifier.weight(1f)
                )
                Text(clock(media?.durationMs ?: 0L), color = t.textTertiary, fontSize = m.font(11f, textScale))
            }

            Spacer(Modifier.height(4.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FlyoutIconButton(
                    FlyoutGlyph.Previous, "Previous", t, size = 36.dp, glyphSize = 16.dp,
                    plain = true, enabled = connected, onClick = live.previous
                )
                FlyoutIconButton(
                    if (media?.isPlaying == true) FlyoutGlyph.Pause else FlyoutGlyph.Play,
                    if (media?.isPlaying == true) "Pause" else "Play", t,
                    size = 40.dp, glyphSize = 20.dp, plain = true, enabled = connected, onClick = live.playPause
                )
                FlyoutIconButton(
                    FlyoutGlyph.Next, "Next", t, size = 36.dp, glyphSize = 16.dp,
                    plain = true, enabled = connected, onClick = live.next
                )
            }
        }
    }
}
