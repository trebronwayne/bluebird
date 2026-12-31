package io.github.norbertweb.bluebird.ui.screens

import io.github.norbertweb.bluebird.ui.components.AppDirection
import io.github.norbertweb.bluebird.ui.components.BluebirdDropdownMenu
import io.github.norbertweb.bluebird.i18n.ui
import io.github.norbertweb.bluebird.i18n.pluralText
import io.github.norbertweb.bluebird.R

// ─────────────────────────────────────────────────────────────────
// MediaPlayerScreen.kt  —  Bluebird Films & TV  (Media3 rewrite)
//
// Playback now lives in PlaybackService (a Media3 MediaSessionService),
// reached here through a MediaController. This screen no longer owns a
// MediaPlayer or VideoView. What that buys you, concretely:
//
//  BUG FIXES from the previous version
//  B-01  seekTo crash: all seeks now go through the controller and are
//        no-ops (not exceptions) if the player isn't ready — Media3
//        handles this internally, no more manual playerPrepared flag.
//  B-02  Disk-write storm: PlaybackService persists queue/position on a
//        3s debounce, not on every 250ms position tick. This screen's
//        polling loop only touches Compose state, never SharedPreferences.
//  B-03  Drag-to-seek spam: ProgressBar now seeks in onValueChangeFinished,
//        not onValueChange — one seek per gesture, not one per pixel.
//  B-04  Duplicate/leaking video views: one ExoPlayer instance lives in
//        the service; windowed and fullscreen are just two PlayerView
//        attachments to the same player, released cleanly via onRelease.
//  B-05  Reflection-based video speed: gone. Player.setPlaybackSpeed()
//        is native in ExoPlayer and applies to audio AND video uniformly.
//  B-06  Fake crossfade: crossfadeSec now actually drives a volume-fade
//        across the (real, native) gapless transition — see PlaybackService.
//  B-07  EQ/Bass/Virtualizer silently no-op on video: they now attach to
//        the player's real audioSessionId regardless of media type.
//  B-08  Gesture "brightness" permanently changed the system-wide screen
//        brightness (and needed WRITE_SETTINGS). Now sets this window's
//        LayoutParams.screenBrightness only — no special permission,
//        and it reverts when you leave the screen, like every other app.
//
//  NEW
//  N-01  Library scan uses MediaLibraryRepository (MediaStore query)
//        instead of a recursive filesystem walk + per-file metadata
//        retriever pass — this is the fix for the multi-second scan on
//        every open.
//  N-02  Lock-screen / notification transport controls, via Media3's
//        default media notification (nothing to build here — it's a
//        consequence of playback living in a proper MediaSessionService).
//  N-03  Background playback: navigating away from this screen no longer
//        stops playback, because the player isn't tied to this
//        composable's lifecycle anymore.
//  N-04  Real SRT subtitle loading, wired end to end via
//        MediaItem.SubtitleConfiguration (file picking is done by the
//        hosting Activity — see onPickSubtitle param below).
// ─────────────────────────────────────────────────────────────────

import android.app.Activity
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.view.ViewGroup
import android.view.WindowManager
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
// Microsoft Fluent System UI icons (https://github.com/niyajali/fluentui-system-icons) —
// replaces the previous Material Icons set. FluentIcons.Filled.* is used for active/emphasis
// states (currently-selected tab, active toggle, primary transport button); FluentIcons.Regular.*
// is used everywhere else, matching Fluent's own filled-vs-outline usage convention.
//
// Add to your module's build.gradle.kts:
//   implementation("io.github.niyajali:fluentui-system-icons:1.0.1")
//
// CONFIRMED (the hard way, via Android Studio's own auto-import): every single
// icon is its own top-level symbol and needs its own import line — e.g.
// `FluentIcons.Regular.Image` requires `import fluent.ui.system.icons.regular.Image`.
// `FluentIcons.Filled.X` / `FluentIcons.Regular.X` in code is really sugar over
// these individually-imported properties, not a nested-object lookup. All of
// them are listed together right below, grouped by style, so this is the one
// place to look if a future icon addition needs the same treatment.

import androidx.compose.material3.*
import io.github.norbertweb.bluebird.i18n.Text
import io.github.norbertweb.bluebird.i18n.Icon
import androidx.compose.runtime.*
import io.github.norbertweb.bluebird.ui.components.LocalWindowRuntime
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.os.bundleOf
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.MimeTypes
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaController
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionToken
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import androidx.palette.graphics.Palette
import io.github.norbertweb.bluebird.media.MediaLibraryRepository
import io.github.norbertweb.bluebird.media.PlaybackService
import io.github.norbertweb.bluebird.media.ScannedTrack
import com.google.common.util.concurrent.MoreExecutors
import fluent.ui.system.icons.FluentIcons
import fluent.ui.system.icons.filled.AppsList
import fluent.ui.system.icons.filled.AppsListDetail
import fluent.ui.system.icons.filled.CheckboxChecked
import fluent.ui.system.icons.filled.Folder
import fluent.ui.system.icons.filled.History
import fluent.ui.system.icons.filled.Home
import fluent.ui.system.icons.filled.MusicNote2
import fluent.ui.system.icons.filled.Next
import fluent.ui.system.icons.filled.Pause
import fluent.ui.system.icons.filled.Play
import fluent.ui.system.icons.filled.PlayCircle
import fluent.ui.system.icons.filled.Previous
import fluent.ui.system.icons.filled.Star
import fluent.ui.system.icons.filled.Video
import fluent.ui.system.icons.regular.Add
import fluent.ui.system.icons.regular.AddSquare
import fluent.ui.system.icons.regular.AppsList
import fluent.ui.system.icons.regular.AppsListDetail
import fluent.ui.system.icons.regular.ArrowClockwise
import fluent.ui.system.icons.regular.ArrowCounterclockwise
import fluent.ui.system.icons.regular.ArrowLeft
import fluent.ui.system.icons.regular.ArrowRepeat1
import fluent.ui.system.icons.regular.ArrowRepeatAll
import fluent.ui.system.icons.regular.ArrowShuffle
import fluent.ui.system.icons.regular.Checkbox1
import fluent.ui.system.icons.regular.Checkmark
import fluent.ui.system.icons.regular.ChevronDown
import fluent.ui.system.icons.regular.ChevronUp
import fluent.ui.system.icons.regular.Delete
import fluent.ui.system.icons.regular.Dismiss
import fluent.ui.system.icons.regular.Edit
import fluent.ui.system.icons.regular.Folder
import fluent.ui.system.icons.regular.FolderAdd
import fluent.ui.system.icons.regular.FullScreenMaximize
import fluent.ui.system.icons.regular.FullScreenMinimize
import fluent.ui.system.icons.regular.History
import fluent.ui.system.icons.regular.Home
import fluent.ui.system.icons.regular.Image
import fluent.ui.system.icons.regular.MoreVertical
import fluent.ui.system.icons.regular.MusicNote2
import fluent.ui.system.icons.regular.Navigation
import fluent.ui.system.icons.regular.Options
import fluent.ui.system.icons.regular.Play
import fluent.ui.system.icons.regular.Search
import fluent.ui.system.icons.regular.Settings
import fluent.ui.system.icons.regular.Share
import fluent.ui.system.icons.regular.Speaker0
import fluent.ui.system.icons.regular.Speaker2
import fluent.ui.system.icons.regular.SpeakerMute
import fluent.ui.system.icons.regular.Star
import fluent.ui.system.icons.regular.Subtitles
import fluent.ui.system.icons.regular.Timer
import fluent.ui.system.icons.regular.Video
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.File
import kotlin.math.abs
import kotlin.math.roundToInt

// ─────────────────────────────────────────────────────────────────
// Fluent icon set — Microsoft Fluent System UI icons
//
// Every icon used by this screen is centralized here as a single object,
// `FI`, instead of scattering `FluentIcons.Filled.Y` / `FluentIcons.Regular.Y`
// references across 40+ call sites. Benefits:
//  - One place to audit which icons the screen depends on.
//  - One place to swap Regular↔Filled emphasis without touching UI code.
//  - Compiles to a direct property reference, so there's no runtime cost
//    versus referencing FluentIcons directly.
//
// A couple of the less common names below (e.g. MusicNote2, AppsListDetail,
// SpeakerZero) are typed from Fluent's published icon catalog naming
// conventions but weren't individually confirmed against your exact library
// version. If Android Studio flags any one of them as unresolved, open the
// interactive catalog (niyajali.github.io/fluentui-system-icons), search for
// the icon by appearance, and swap in the exact name it shows — everything
// else in the file references icons only through this object, so a fix here
// is a one-line change with no ripple effect.
// ─────────────────────────────────────────────────────────────────
private object FI {
    // Navigation / chrome
    val Back            = FluentIcons.Regular.ArrowLeft
    val Menu            = FluentIcons.Regular.Navigation
    val Home            = FluentIcons.Regular.Home
    val HomeFilled      = FluentIcons.Filled.Home
    val Close           = FluentIcons.Regular.Dismiss
    val Search          = FluentIcons.Regular.Search
    val Settings        = FluentIcons.Regular.Settings
    val MoreVert        = FluentIcons.Regular.MoreVertical
    val Tune            = FluentIcons.Regular.Options
    val Fullscreen      = FluentIcons.Regular.FullScreenMaximize
    val FullscreenExit  = FluentIcons.Regular.FullScreenMinimize

    // Media type / library — Regular/Filled pairs so tab and row "active" states
    // can swap weight consistently, the way Fluent apps do (e.g. Windows' own
    // Media Player / Groove Music nav rail).
    val Movie           = FluentIcons.Filled.Video
    val MovieOutline    = FluentIcons.Regular.Video
    val MusicNoteFilled = FluentIcons.Filled.MusicNote2
    val MusicNote       = FluentIcons.Regular.MusicNote2
    val PlaylistPlayFilled = FluentIcons.Filled.AppsList
    val PlaylistPlay    = FluentIcons.Regular.AppsList
    val QueueMusicFilled = FluentIcons.Filled.AppsListDetail
    val QueueMusic      = FluentIcons.Regular.AppsListDetail
    val FolderFilled    = FluentIcons.Filled.Folder
    val Folder          = FluentIcons.Regular.Folder
    val HistoryFilled   = FluentIcons.Filled.History
    val History         = FluentIcons.Regular.History
    val Star            = FluentIcons.Filled.Star
    val StarBorder      = FluentIcons.Regular.Star
    val PlayCircle      = FluentIcons.Filled.PlayCircle

    // Transport controls
    val Play            = FluentIcons.Filled.Play
    val Pause           = FluentIcons.Filled.Pause
    val SkipNext        = FluentIcons.Filled.Next
    val SkipPrevious    = FluentIcons.Filled.Previous
    val Shuffle         = FluentIcons.Regular.ArrowShuffle
    val Repeat          = FluentIcons.Regular.ArrowRepeatAll
    val RepeatOne       = FluentIcons.Regular.ArrowRepeat1
    val Replay10        = FluentIcons.Regular.ArrowCounterclockwise
    val Forward10       = FluentIcons.Regular.ArrowClockwise

    // Volume
    val VolumeOff       = FluentIcons.Regular.SpeakerMute
    val VolumeDown      = FluentIcons.Regular.Speaker0
    val VolumeUp        = FluentIcons.Regular.Speaker2

    // Queue / playlist row actions
    val Add             = FluentIcons.Regular.Add
    val Check           = FluentIcons.Regular.Checkmark
    val CheckBox        = FluentIcons.Filled.CheckboxChecked
    val CheckBoxOutline = FluentIcons.Regular.Checkbox1
    val Edit            = FluentIcons.Regular.Edit
    val Delete          = FluentIcons.Regular.Delete
    val Share           = FluentIcons.Regular.Share
    val Subtitles       = FluentIcons.Regular.Subtitles
    val LibraryAdd      = FluentIcons.Regular.FolderAdd
    val PlaylistAdd     = FluentIcons.Regular.AddSquare
    val QueuePlayNext   = FluentIcons.Regular.Play
    val Remove          = FluentIcons.Regular.Dismiss
    val KeyboardArrowUp = FluentIcons.Regular.ChevronUp
    val KeyboardArrowDown = FluentIcons.Regular.ChevronDown
    val Timer           = FluentIcons.Regular.Timer
}

// ─────────────────────────────────────────────────────────────────
// Design tokens (unchanged)
// ─────────────────────────────────────────────────────────────────

// ─────────────────────────────────────────────────────────────────
// Theme system — io.github.norbertweb.io.github.norbertweb.bluebird-style accent themes. FTV keeps every existing
// call site (`FTV.Accent`, `FTV.Gold`, …) working unchanged; those
// properties now read from whichever BBTheme is currently selected via
// a plain Compose-observable holder. Structural surface/bg colors stay
// as before — only the "personality" colors are themeable.
// ─────────────────────────────────────────────────────────────────

data class BBPalette(
    val accent: Color, val accentGlow: Color, val accentDim: Color,
    val gold: Color, val videoColor: Color, val audioColor: Color
)

enum class BBTheme(val label: String, val palette: BBPalette) {
    MEDIA("Media Player", BBPalette(
        accent = Color(0xFFF47B2D), accentGlow = Color(0xFFFF9A55), accentDim = Color(0xFFC9601A),
        gold = Color(0xFFFFB900), videoColor = Color(0xFF16C60C), audioColor = Color(0xFFB146C2)
    )),
    FLUENT("Fluent Blue", BBPalette(
        accent = Color(0xFF0078D4), accentGlow = Color(0xFF429CE3), accentDim = Color(0xFF005A9E),
        gold = Color(0xFFFFB900), videoColor = Color(0xFF16C60C), audioColor = Color(0xFF9B59B6)
    )),
    NORD("Nord", BBPalette(
        accent = Color(0xFF88C0D0), accentGlow = Color(0xFFA3D4E0), accentDim = Color(0xFF5E9AAD),
        gold = Color(0xFFEBCB8B), videoColor = Color(0xFFA3BE8C), audioColor = Color(0xFFB48EAD)
    )),
    DRACULA("Dracula", BBPalette(
        accent = Color(0xFFBD93F9), accentGlow = Color(0xFFD6BCFA), accentDim = Color(0xFF8C6FC4),
        gold = Color(0xFFF1FA8C), videoColor = Color(0xFF50FA7B), audioColor = Color(0xFFFF79C6)
    )),
    WINAMP("Classic Winamp", BBPalette(
        accent = Color(0xFF00FF41), accentGlow = Color(0xFF6BFF8E), accentDim = Color(0xFF00B82E),
        gold = Color(0xFFFFD400), videoColor = Color(0xFF00E5FF), audioColor = Color(0xFF00FF41)
    )),
    SOLAR("Solarized", BBPalette(
        accent = Color(0xFF268BD2), accentGlow = Color(0xFF5AA9DE), accentDim = Color(0xFF1B6796),
        gold = Color(0xFFB58900), videoColor = Color(0xFF859900), audioColor = Color(0xFFD33682)
    )),
    SUNSET("Sunset", BBPalette(
        accent = Color(0xFFFF6B6B), accentGlow = Color(0xFFFF9E9E), accentDim = Color(0xFFCC4F4F),
        gold = Color(0xFFFFD166), videoColor = Color(0xFF4ECDC4), audioColor = Color(0xFFFF6B6B)
    ));
}

private object ThemeHolder {
    var current by mutableStateOf(BBTheme.MEDIA)
}

private const val THEME_PREFS_KEY = "bluebird_theme"

private data class LibraryLoadResult(
    val tracks: List<MediaTrack>,
    val recentPaths: List<String>,
    val playlists: List<BBPlaylist>,
    val theme: String
)

private fun loadThemeName(ctx: Context): String =
    prefs(ctx).getString(THEME_PREFS_KEY, BBTheme.MEDIA.name) ?: BBTheme.MEDIA.name

private fun applyThemeName(name: String) {
    ThemeHolder.current = try { BBTheme.valueOf(name) } catch (_: Exception) { BBTheme.MEDIA }
}

private fun saveTheme(ctx: Context, theme: BBTheme) {
    ThemeHolder.current = theme
    prefs(ctx).edit().putString(THEME_PREFS_KEY, theme.name).apply()
}

private object FTV {
    val Bg           = Color(0xFF262626)
    val BgMid        = Color(0xFF1F1F1F)
    val Surface      = Color(0xFF2C2C2C)
    val SurfaceHigh  = Color(0xFF383838)
    val Border       = Color(0xFF3A3A3A)
    val SelectedBg   get() = Accent.copy(alpha = 0.14f)
    val Text         = Color(0xFFFFFFFF)
    val TextSec      = Color(0xFFC8C8C8)
    val TextMuted    = Color(0xFF9D9D9D)
    val Accent       get() = ThemeHolder.current.palette.accent
    val AccentGlow   get() = ThemeHolder.current.palette.accentGlow
    val AccentDim    get() = ThemeHolder.current.palette.accentDim
    val Gold         get() = ThemeHolder.current.palette.gold
    val VideoGreen   get() = ThemeHolder.current.palette.videoColor
    val AudioPurple  get() = ThemeHolder.current.palette.audioColor
    val DangerRed    = Color(0xFFD83B01)
    val SuccessGreen = Color(0xFF107C10)

    val LBg          = Color(0xFFF3F3F3)
    val LSurface     = Color(0xFFFFFFFF)
    val LSurfaceHigh = Color(0xFFEBEBEB)
    val LBorder      = Color(0xFFDDDDDD)
    val LText        = Color(0xFF1A1A1A)
    val LTextSec     = Color(0xFF555555)
    val LTextMuted   = Color(0xFF999999)
}

// ─────────────────────────────────────────────────────────────────
// Constants & helpers
// ─────────────────────────────────────────────────────────────────

private val SPEED_STEPS  = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
private val SLEEP_OPTIONS = listOf(15 to "15 min", 30 to "30 min", 45 to "45 min", 60 to "1 hour")

private fun speedLabel(s: Float) = when (s) {
    0.5f  -> "0.5×"; 0.75f -> "0.75×"; 1.0f -> "1×"
    1.25f -> "1.25×"; 1.5f -> "1.5×"; 2.0f -> "2×"; else -> "1×"
}

fun formatDuration(ms: Long): String {
    if (ms <= 0) return "0:00"
    val t = ms / 1000
    val h = t / 3600; val m = (t % 3600) / 60; val s = t % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
}

private fun formatTimer(sec: Long): String { val m = sec / 60; val s = sec % 60; return "%d:%02d".format(m, s) }

/**
 * Fluent-style flyout chrome for dropdown/overflow menus: rounded corners and a
 * hairline border instead of Material's sharp-cornered, borderless popup — matches
 * the rounded, bordered "Flyout" surface Fluent apps use for context menus.
 */
@Composable
private fun fluentMenuModifier(isDark: Boolean): Modifier = Modifier
    .shadow(10.dp, RoundedCornerShape(8.dp), ambientColor = Color.Black.copy(alpha = 0.25f), spotColor = Color.Black.copy(alpha = 0.25f))
    .clip(RoundedCornerShape(8.dp))
    .background(if (isDark) FTV.Surface else FTV.LSurface)
    .border(1.dp, if (isDark) FTV.Border else FTV.LBorder, RoundedCornerShape(8.dp))

/**
 * Same Fluent flyout chrome, tuned for the always-dark, on-video-scrim chips
 * (Speed / Sleep Timer / Aspect Ratio) that only ever appear over the black
 * fullscreen-video overlay, regardless of the app's light/dark setting.
 */
private fun fluentFlyoutOnScrimModifier(): Modifier = Modifier
    .shadow(10.dp, RoundedCornerShape(8.dp), ambientColor = Color.Black.copy(alpha = 0.4f), spotColor = Color.Black.copy(alpha = 0.4f))
    .clip(RoundedCornerShape(8.dp))
    .background(Color(0xFF242424))
    .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(8.dp))

// Equalizer preset bands (gain in millibels for 60Hz, 230Hz, 910Hz, 3.6kHz, 14kHz)
private enum class EqPreset(val label: String, val gains: IntArray) {
    FLAT       ("Flat",       intArrayOf(   0,    0,    0,    0,    0)),
    BASS       ("Bass Boost", intArrayOf( 600,  400,    0, -200, -200)),
    ROCK       ("Rock",       intArrayOf( 400,  200, -200,  200,  400)),
    JAZZ       ("Jazz",       intArrayOf( 200,    0,  200,  200,  100)),
    CLASSICAL  ("Classical",  intArrayOf( 300,  200,    0,  200,  300)),
    VOCAL      ("Vocal",      intArrayOf(-200, -100,  400,  300,  100)),
    ELECTRONIC ("Electronic", intArrayOf( 400,  300,    0,  300,  400)),
}

private enum class AspectRatio(val label: String) {
    FIT("Fit"), FILL("Fill"), RATIO_4_3("4:3"), RATIO_16_9("16:9"), STRETCH("Stretch")
}

private fun AspectRatio.toResizeMode(): Int = when (this) {
    AspectRatio.FIT                            -> AspectRatioFrameLayout.RESIZE_MODE_FIT
    AspectRatio.FILL                           -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
    AspectRatio.STRETCH                        -> AspectRatioFrameLayout.RESIZE_MODE_FILL
    AspectRatio.RATIO_4_3, AspectRatio.RATIO_16_9 -> AspectRatioFrameLayout.RESIZE_MODE_FIT
}

// ─────────────────────────────────────────────────────────────────
// Data models
// ─────────────────────────────────────────────────────────────────

data class MediaTrack(
    val contentUri    : Uri,
    val file          : File?,
    val title         : String,
    val artist        : String     = "Unknown Artist",
    val album         : String     = "Unknown Album",
    val durationMs    : Long       = 0L,
    val isVideo       : Boolean    = false,
    val artworkUri    : Uri?       = null,
    // Mutable counters — not part of equals/hashCode intentionally
    var playCount     : Int        = 0,
    // N-04: real SRT subtitle wiring
    var subtitleUri   : Uri?       = null,
    // When the file was last modified (seconds), used to list the newest first
    val dateModified  : Long       = 0L,
    // Audio that is not an mp3: listed on the Others tab instead of Music
    val isOtherAudio  : Boolean    = false,
    val trackNo       : Int        = 0
) {
    // Compose-observable: toggling a favorite, saving tags or saving a resume point
    // refreshes every list that shows this track immediately.
    var isFavorite by mutableStateOf(false)
    var editTitle  by mutableStateOf<String?>(null)   // Edited metadata (null = use retrieved)
    var editArtist by mutableStateOf<String?>(null)
    var editAlbum  by mutableStateOf<String?>(null)
    var resumeMs   by mutableStateOf(0L)              // video resume point

    val displayTitle  get() = editTitle  ?: title
    val displayArtist get() = editArtist ?: artist
    val displayAlbum  get() = editAlbum  ?: album

    /** Stable key for prefs/meta storage and queue identity. */
    val metaKey get() = contentUri.toString()

    fun toMediaItem(): MediaItem {
        val metadata = MediaMetadata.Builder()
            .setTitle(displayTitle)
            .setArtist(displayArtist)
            .setAlbumTitle(displayAlbum)
            .setArtworkUri(artworkUri)
            .setIsBrowsable(false)
            .setIsPlayable(true)
            // N-06: lets PlaybackService tell audio from video with zero extra
            // plumbing (no custom Bundle/extra needed) — it just reads
            // player.currentMediaItem.mediaMetadata.mediaType to decide
            // whether this item should get a notification at all.
            .setMediaType(if (isVideo) MediaMetadata.MEDIA_TYPE_VIDEO else MediaMetadata.MEDIA_TYPE_MUSIC)
            .build()
        val builder = MediaItem.Builder()
            .setUri(contentUri)
            .setMediaId(metaKey)
            .setMediaMetadata(metadata)
        if (isVideo && subtitleUri != null) {
            builder.setSubtitleConfigurations(
                listOf(
                    MediaItem.SubtitleConfiguration.Builder(subtitleUri!!)
                        .setMimeType(MimeTypes.APPLICATION_SUBRIP)
                        .setLanguage("en")
                        .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
                        .build()
                )
            )
        }
        return builder.build()
    }
}

private fun ScannedTrack.toMediaTrack() = MediaTrack(
    contentUri = contentUri,
    file       = file,
    title      = title,
    artist     = artist,
    album      = album,
    durationMs = durationMs,
    isVideo    = isVideo,
    artworkUri = artworkUri,
    dateModified = dateModified,
    isOtherAudio = isOtherAudio,
    trackNo = trackNo
)

enum class RepeatMode { OFF, REPEAT_ALL, REPEAT_ONE }
enum class MediaTab   { VIDEOS, MUSIC, OTHERS, PLAYLIST, PLAYLISTS, FOLDERS, RECENTS, FAVORITES }

private fun RepeatMode.toPlayerRepeat() = when (this) {
    RepeatMode.OFF        -> Player.REPEAT_MODE_OFF
    RepeatMode.REPEAT_ALL -> Player.REPEAT_MODE_ALL
    RepeatMode.REPEAT_ONE -> Player.REPEAT_MODE_ONE
}
private fun Int.toRepeatMode() = when (this) {
    Player.REPEAT_MODE_ALL -> RepeatMode.REPEAT_ALL
    Player.REPEAT_MODE_ONE -> RepeatMode.REPEAT_ONE
    else                   -> RepeatMode.OFF
}

// ─────────────────────────────────────────────────────────────────
// Persistence helpers — favorites / tags / recents (unchanged from
// before; these were never the slow or buggy part). Queue/position
// persistence now lives in PlaybackService, on the same prefs file.
// ─────────────────────────────────────────────────────────────────

private fun prefs(ctx: Context): SharedPreferences =
    ctx.getSharedPreferences(PlaybackService.PREFS_NAME, Context.MODE_PRIVATE)

private fun saveTrackMeta(ctx: Context, track: MediaTrack) {
    val key = "meta_${track.metaKey}"
    prefs(ctx).edit()
        .putBoolean("${key}_fav",    track.isFavorite)
        .putInt("${key}_plays",      track.playCount)
        .putString("${key}_etitle",  track.editTitle ?: "")
        .putString("${key}_eartist", track.editArtist ?: "")
        .putString("${key}_ealbum",  track.editAlbum ?: "")
        .apply()
}

private fun loadTrackMeta(ctx: Context, track: MediaTrack) {
    val key = "meta_${track.metaKey}"
    val p   = prefs(ctx)
    track.isFavorite = p.getBoolean("${key}_fav",   false)
    track.playCount  = p.getInt("${key}_plays",      0)
    track.editTitle  = p.getString("${key}_etitle",  "")?.takeIf { it.isNotEmpty() }
    track.editArtist = p.getString("${key}_eartist", "")?.takeIf { it.isNotEmpty() }
    track.editAlbum  = p.getString("${key}_ealbum",  "")?.takeIf { it.isNotEmpty() }
    track.resumeMs   = p.getLong("resume_${track.metaKey}", 0L)
}

private fun pushRecent(ctx: Context, key: String) {
    val p   = prefs(ctx)
    val raw = p.getString("recents", "[]")!!
    val arr = try { JSONArray(raw) } catch (_: Exception) { JSONArray() }
    val list = mutableListOf<String>()
    for (i in 0 until arr.length()) { val s = arr.getString(i); if (s != key) list.add(s) }
    list.add(0, key)
    if (list.size > 50) list.subList(50, list.size).clear()
    val out = JSONArray().also { a -> list.forEach { a.put(it) } }
    p.edit().putString("recents", out.toString()).apply()
}

private fun loadRecents(ctx: Context): List<String> {
    val raw = prefs(ctx).getString("recents", "[]")!!
    return try {
        val arr = JSONArray(raw)
        (0 until arr.length()).map { arr.getString(it) }
    } catch (_: Exception) { emptyList() }
}

/** Reads the queue PlaybackService last persisted (mediaId list + index + position). */
private fun loadSavedQueueIds(ctx: Context): Triple<List<String>, Int, Long> {
    val p = prefs(ctx)
    val raw = p.getString("queue_ids", null) ?: return Triple(emptyList(), -1, 0L)
    val idx = p.getInt("queue_index", -1)
    val pos = p.getLong("queue_pos", 0L)
    return try {
        val arr = JSONArray(raw)
        Triple((0 until arr.length()).map { arr.getString(it) }, idx, pos)
    } catch (_: Exception) { Triple(emptyList(), -1, 0L) }
}

// ─────────────────────────────────────────────────────────────────
// User playlists — named, persisted collections distinct from the live
// playback queue (MediaTab.PLAYLIST). Stored as one JSON blob; this is
// a "few dozen playlists, few hundred tracks each" scale feature, so a
// single pref key read/written whole is simpler and fast enough — no
// need for a database for this.
// ─────────────────────────────────────────────────────────────────

data class BBPlaylist(
    val id: String,
    var name: String,
    val trackKeys: MutableList<String> = mutableListOf()
)

private const val PLAYLISTS_PREFS_KEY = "bluebird_playlists"

private fun loadPlaylists(ctx: Context): List<BBPlaylist> {
    val raw = prefs(ctx).getString(PLAYLISTS_PREFS_KEY, "[]")!!
    return try {
        val arr = JSONArray(raw)
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            val keysArr = o.getJSONArray("keys")
            BBPlaylist(
                id = o.getString("id"),
                name = o.getString("name"),
                trackKeys = (0 until keysArr.length()).map { keysArr.getString(it) }.toMutableList()
            )
        }
    } catch (_: Exception) { emptyList() }
}

private fun savePlaylists(ctx: Context, playlists: List<BBPlaylist>) {
    val arr = JSONArray()
    playlists.forEach { pl ->
        val o = org.json.JSONObject()
        o.put("id", pl.id)
        o.put("name", pl.name)
        o.put("keys", JSONArray().also { a -> pl.trackKeys.forEach { a.put(it) } })
        arr.put(o)
    }
    prefs(ctx).edit().putString(PLAYLISTS_PREFS_KEY, arr.toString()).apply()
}

// ─────────────────────────────────────────────────────────────────
// State holder
// ─────────────────────────────────────────────────────────────────

private class PlayerState {
    // Library
    var allTracks   by mutableStateOf(listOf<MediaTrack>())
    var videoTracks by mutableStateOf(listOf<MediaTrack>())
    var audioTracks by mutableStateOf(listOf<MediaTrack>())
    // Audio that is not an mp3 (voice notes, recordings, wav, m4a...): kept out of Music, found on the Others tab
    var otherTracks by mutableStateOf(listOf<MediaTrack>())
    var isLoading   by mutableStateOf(false)
    var isLibraryReady by mutableStateOf(false)
    var hasRestoredQueue by mutableStateOf(false)
    // Was a one-shot Boolean: once true, it permanently blocked handling any
    // later initialPath. Now that a window can be reused for a second file
    // (single-instance guard in openWindow), this needs to remember *which*
    // path it already handled, so a genuinely new path still gets through
    // while a no-op recomposition for the same path still doesn't replay it.
    var lastHandledInitialPath by mutableStateOf<String?>(null)

    // Playlist — mirrors the controller's timeline; controller is the
    // source of truth, this is a display-friendly projection of it.
    var playlist     by mutableStateOf(listOf<MediaTrack>())
    var currentIndex by mutableStateOf(-1)
    var isPlaying    by mutableStateOf(false)
    var isShuffle    by mutableStateOf(false)
    var repeatMode   by mutableStateOf(RepeatMode.OFF)

    // Position / duration — polled from the controller for UI display only.
    // No disk I/O happens as a result of these changing (B-02).
    var positionMs by mutableStateOf(0L)
    var durationMs by mutableStateOf(0L)

    var volume  by mutableStateOf(1f)
    var isMuted by mutableStateOf(false)

    // UI
    var activeTab     by mutableStateOf(MediaTab.MUSIC)
    var showQueue     by mutableStateOf(true)
    // Player collapsed to the bottom dock (VLC / Windows Media Player style): the library takes
    // the whole window so you can browse and switch tracks, and the dock keeps playback in reach.
    var playerCollapsed by mutableStateOf(false)
    // The always-visible "Recent" strip at the top of the library can be folded away.
    var recentExpanded  by mutableStateOf(true)
    var isFullscreen  by mutableStateOf(false)
    var showControls  by mutableStateOf(true)
    var isBuffering   by mutableStateOf(false)
    var searchQuery   by mutableStateOf("")

    // Engine — a single controller, shared by windowed and fullscreen views
    var controller by mutableStateOf<MediaController?>(null)

    var playbackSpeed by mutableStateOf(1.0f)

    // Sleep timer
    var sleepTimerSeconds by mutableStateOf(0L)
    var sleepTimerActive  by mutableStateOf(false)

    // Crossfade — now a real setting sent to the service (B-06)
    var crossfadeSec by mutableStateOf(0)

    // Equalizer
    var eqPreset       by mutableStateOf(EqPreset.FLAT)
    var bassBoostOn    by mutableStateOf(false)
    var virtualizerOn  by mutableStateOf(false)

    // Video aspect ratio
    var aspectRatio by mutableStateOf(AspectRatio.FIT)

    // Windows 11 Media Player UI state
    var nowPlayingOpen by mutableStateOf(false)
    var navExpanded    by mutableStateOf(true)
    var navOverlayOpen by mutableStateOf(false)
    var showEqualizer  by mutableStateOf(false)
    var eqEnabled      by mutableStateOf(true)
    var eqGains        by mutableStateOf(IntArray(5))
    // Library browsing: Songs / Albums / Artists, sorting, detail pages
    var musicGroup     by mutableStateOf(W11Group.SONGS)
    var openAlbum      by mutableStateOf<String?>(null)
    var openArtist     by mutableStateOf<String?>(null)
    var sortMode       by mutableStateOf(W11Sort.DATE_ADDED)
    // Bumped on every touch of the video controls so the auto-hide timer restarts
    var controlsPing   by mutableStateOf(0)

    // Recents
    var recentPaths by mutableStateOf(listOf<String>())

    // Overlays
    var showSettings  by mutableStateOf(false)
    var showTagEditor by mutableStateOf<MediaTrack?>(null)
    var showMoreControls by mutableStateOf(false)

    // User playlists (distinct from the live queue)
    var userPlaylists    by mutableStateOf(listOf<BBPlaylist>())
    var openPlaylistId   by mutableStateOf<String?>(null)
    var showAddToPlaylist by mutableStateOf<MediaTrack?>(null) // non-null = "add this track" sheet is open
    var showNewPlaylistDialog by mutableStateOf(false)
    var editingPlaylistId by mutableStateOf<String?>(null) // rename-in-progress

    // Groupings
    val audioGroups: Map<String, List<MediaTrack>> get() =
        audioTracks.groupBy { it.displayAlbum.ifBlank { "Unknown Album" } }.toSortedMap()
    val videoGroups: Map<String, List<MediaTrack>> get() =
        videoTracks.groupBy { it.file?.parentFile?.name ?: "Videos" }.toSortedMap()
    val folderGroups: Map<String, List<MediaTrack>> get() =
        allTracks.groupBy { it.file?.parentFile?.absolutePath ?: it.displayAlbum }
            .toSortedMap(Comparator<String> { a, b -> naturalCompare(a.substringAfterLast('/'), b.substringAfterLast('/')).takeIf { it != 0 } ?: a.compareTo(b) })

    val currentTrack get() = playlist.getOrNull(currentIndex)

    val openPlaylist get() = userPlaylists.firstOrNull { it.id == openPlaylistId }
    val openPlaylistTracks: List<MediaTrack> get() {
        val pl = openPlaylist ?: return emptyList()
        val byKey = allTracks.associateBy { it.metaKey }
        return pl.trackKeys.mapNotNull { byKey[it] }
    }

    val filteredTracks get() = when (activeTab) {
        MediaTab.VIDEOS    -> videoTracks
        MediaTab.MUSIC     -> audioTracks
        MediaTab.OTHERS    -> otherTracks
        MediaTab.PLAYLIST  -> playlist
        MediaTab.PLAYLISTS -> openPlaylistTracks
        MediaTab.FOLDERS   -> allTracks
        // Home shows recents; typing there searches the whole library.
        MediaTab.RECENTS   -> if (searchQuery.isBlank()) recentPaths.mapNotNull { key -> allTracks.firstOrNull { it.metaKey == key } } else allTracks
        MediaTab.FAVORITES -> allTracks.filter { it.isFavorite }
    }.filter { it.matches(searchQuery) }

    // ── Controller-backed actions ───────────────────────────────────
    // Every one of these replaces hand-rolled index math from the old
    // version with the controller's own (correct, tested) queue handling.

    fun playQueue(tracks: List<MediaTrack>, startIndex: Int, startPositionMs: Long = 0L) {
        val ctrl = controller ?: return
        if (tracks.isEmpty()) return
        ctrl.setMediaItems(tracks.map { it.toMediaItem() }, startIndex.coerceIn(0, tracks.size - 1), startPositionMs.coerceAtLeast(0L))
        ctrl.prepare()
        ctrl.play()
    }

    fun playTrackAt(index: Int) {
        controller?.let {
            if (index in playlist.indices) {
                val t = playlist[index]
                val pos = if (t.isVideo && index != it.currentMediaItemIndex) t.resumeMs else 0L
                it.seekTo(index, pos); it.play()
            }
        }
    }

    fun togglePlayPause() {
        val ctrl = controller ?: return
        if (ctrl.isPlaying) ctrl.pause() else ctrl.play()
    }

    fun skipNext() { controller?.let { if (it.hasNextMediaItem()) it.seekToNext() } }

    fun skipPrev() {
        val ctrl = controller ?: return
        if (ctrl.currentPosition > 3000) { ctrl.seekTo(0); return }
        if (ctrl.hasPreviousMediaItem()) ctrl.seekToPrevious() else ctrl.seekTo(0)
    }

    fun seekTo(ms: Long) {
        val ctrl = controller ?: return
        if (!ctrl.isCommandAvailable(Player.COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM)) return
        ctrl.seekTo(ms.coerceIn(0, ctrl.duration.takeIf { it != C.TIME_UNSET } ?: ms))
    }

    fun addToPlaylist(track: MediaTrack) {
        val ctrl = controller ?: return
        val exists = (0 until ctrl.mediaItemCount).any { ctrl.getMediaItemAt(it).mediaId == track.metaKey }
        if (!exists) ctrl.addMediaItem(track.toMediaItem())
        if (ctrl.mediaItemCount == 1 && !ctrl.isPlaying) { ctrl.prepare(); ctrl.play() }
    }

    fun playNext(track: MediaTrack) {
        val ctrl = controller ?: return
        val existing = (0 until ctrl.mediaItemCount).firstOrNull { ctrl.getMediaItemAt(it).mediaId == track.metaKey }
        existing?.let { ctrl.removeMediaItem(it) }
        val insertAt = (ctrl.currentMediaItemIndex + 1).coerceIn(0, ctrl.mediaItemCount)
        ctrl.addMediaItem(insertAt, track.toMediaItem())
    }

    fun removeFromPlaylist(index: Int) {
        controller?.let { if (index in 0 until it.mediaItemCount) it.removeMediaItem(index) }
    }

    fun moveInPlaylist(from: Int, to: Int) {
        controller?.moveMediaItem(from, to)
    }

    fun clearQueue() {
        controller?.clearMediaItems()
    }

    fun setSpeed(speed: Float) {
        playbackSpeed = speed
        controller?.setPlaybackSpeed(speed) // B-05: native, no reflection, works for audio + video
    }

    fun sendEffectCommand(action: String, bundle: android.os.Bundle) {
        controller?.sendCustomCommand(SessionCommand(action, android.os.Bundle.EMPTY), bundle)
    }

    fun applyEqPreset(preset: EqPreset) {
        eqPreset = preset
        eqGains = preset.gains.copyOf()
        eqEnabled = true
        sendEffectCommand(PlaybackService.CMD_SET_EQ_PRESET, bundleOf(PlaybackService.ARG_VALUE to preset.gains))
    }

    fun setBassBoost(on: Boolean) {
        bassBoostOn = on
        sendEffectCommand(PlaybackService.CMD_SET_BASS_BOOST, bundleOf(PlaybackService.ARG_VALUE to on))
    }

    fun setVirtualizer(on: Boolean) {
        virtualizerOn = on
        sendEffectCommand(PlaybackService.CMD_SET_VIRTUALIZER, bundleOf(PlaybackService.ARG_VALUE to on))
    }

    fun setCrossfade(seconds: Int) {
        crossfadeSec = seconds
        sendEffectCommand(PlaybackService.CMD_SET_CROSSFADE, bundleOf(PlaybackService.ARG_VALUE to seconds))
    }

    // ── User playlists ───────────────────────────────────────────────

    fun createPlaylist(ctx: Context, name: String): BBPlaylist {
        val pl = BBPlaylist(id = System.currentTimeMillis().toString(), name = name.ifBlank { "New Playlist" })
        userPlaylists = userPlaylists + pl
        savePlaylists(ctx, userPlaylists)
        return pl
    }

    fun deletePlaylist(ctx: Context, id: String) {
        userPlaylists = userPlaylists.filterNot { it.id == id }
        if (openPlaylistId == id) openPlaylistId = null
        savePlaylists(ctx, userPlaylists)
    }

    fun renamePlaylist(ctx: Context, id: String, newName: String) {
        if (newName.isBlank()) return
        userPlaylists = userPlaylists.map { if (it.id == id) it.copy(name = newName) else it }
        savePlaylists(ctx, userPlaylists)
    }

    fun addTrackToPlaylist(ctx: Context, playlistId: String, track: MediaTrack) {
        userPlaylists = userPlaylists.map { pl ->
            if (pl.id == playlistId && track.metaKey !in pl.trackKeys) {
                BBPlaylist(pl.id, pl.name, (pl.trackKeys + track.metaKey).toMutableList())
            } else pl
        }
        savePlaylists(ctx, userPlaylists)
    }

    fun removeTrackFromPlaylist(ctx: Context, playlistId: String, track: MediaTrack) {
        userPlaylists = userPlaylists.map { pl ->
            if (pl.id == playlistId) BBPlaylist(pl.id, pl.name, pl.trackKeys.filterNot { it == track.metaKey }.toMutableList())
            else pl
        }
        savePlaylists(ctx, userPlaylists)
    }

    fun playPlaylist(id: String, startIndex: Int = 0) {
        val pl = userPlaylists.firstOrNull { it.id == id } ?: return
        val byKey = allTracks.associateBy { it.metaKey }
        val tracks = pl.trackKeys.mapNotNull { byKey[it] }
        playQueue(tracks, startIndex)
    }
}

@Composable
private fun rememberPlayerState() = remember { PlayerState() }

/** Rebuilds the display playlist from the controller's actual timeline (source of truth). */
private fun rebuildPlaylistFromController(ctrl: MediaController, library: List<MediaTrack>): List<MediaTrack> {
    val byId = library.associateBy { it.metaKey }
    return (0 until ctrl.mediaItemCount).mapNotNull { i -> byId[ctrl.getMediaItemAt(i).mediaId] }
}

// ─────────────────────────────────────────────────────────────────
// Entry Point
// ─────────────────────────────────────────────────────────────────

@OptIn(UnstableApi::class)
@Composable
fun MediaPlayerScreen(
    isDark      : Boolean,
    initialPath : String = "",
    /**
     * N-04: subtitle files require the Storage Access Framework, which
     * needs an ActivityResultLauncher registered at the Activity level —
     * that can't be started from inside a plain Composable. The hosting
     * Activity passes a launcher-backed callback in; default is a no-op
     * so this screen still compiles/works if the caller hasn't wired it.
     */
    onPickSubtitle: ((onPicked: (Uri) -> Unit) -> Unit)? = null
) {
    val ctx   = LocalContext.current
    val windowRuntime = LocalWindowRuntime.current
    val state = rememberPlayerState()
    val scope = rememberCoroutineScope()

    val bg      = if (isDark) FTV.Bg         else FTV.LBg
    val surface = if (isDark) FTV.Surface    else FTV.LSurface
    val surfaceH= if (isDark) FTV.SurfaceHigh else FTV.LSurfaceHigh
    val border  = if (isDark) FTV.Border     else FTV.LBorder
    val tc      = if (isDark) FTV.Text       else FTV.LText
    val tcs     = if (isDark) FTV.TextSec    else FTV.LTextSec
    val tcm     = if (isDark) FTV.TextMuted  else FTV.LTextMuted

    // ── N-01: MediaStore-backed scan — no filesystem walk, no per-file
    // metadata retriever pass. This is the fix for the slow-open complaint.
    LaunchedEffect(windowRuntime.isMinimized) {
        if (windowRuntime.isMinimized || state.isLibraryReady) return@LaunchedEffect
        state.isLoading = true
        val libraryData = withContext(Dispatchers.IO) {
            val scanned = MediaLibraryRepository.scan(ctx)
            val tracks = scanned.map { it.toMediaTrack() }
            tracks.forEach { loadTrackMeta(ctx, it) }
            LibraryLoadResult(
                tracks = tracks,
                recentPaths = loadRecents(ctx),
                playlists = loadPlaylists(ctx),
                theme = loadThemeName(ctx)
            )
        }
        val tracks = libraryData.tracks
        // Every list is newest first (by when the file was last modified), so new files sit on top and older
        // ones further down. Music is mp3 only; other audio types are on the Others tab.
        val newestFirst = compareByDescending<MediaTrack> { it.dateModified }.thenBy { it.displayTitle.lowercase() }
        state.allTracks   = tracks.sortedWith(newestFirst)
        state.videoTracks = tracks.filter { it.isVideo }.sortedWith(newestFirst)
        state.audioTracks = tracks.filter { !it.isVideo && !it.isOtherAudio }.sortedWith(newestFirst)
        state.otherTracks = tracks.filter { !it.isVideo && it.isOtherAudio }.sortedWith(newestFirst)
        state.isLoading   = false
        state.isLibraryReady = true
        state.recentPaths = libraryData.recentPaths
        state.userPlaylists = libraryData.playlists
        applyThemeName(libraryData.theme)

    }

    // ── B-13: B-08's per-window brightness override is only ever written,
    // never cleared — the gesture in VideoPlayerArea/FullscreenVideoView sets
    // window.attributes.screenBrightness but nothing restored it, so the real
    // screen stayed stuck at whatever brightness you left it at even after
    // closing this virtual window entirely. Reset to "follow system" on exit.
    DisposableEffect(Unit) {
        // Remember what the window had (system default OR an Action Center override) and
        // restore exactly that — resetting to "system" would wipe the user's slider choice.
        val previousBrightness = (ctx as? Activity)?.window?.attributes?.screenBrightness
            ?: WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
        onDispose {
            (ctx as? Activity)?.let { activity ->
                val lp = activity.window.attributes
                lp.screenBrightness = previousBrightness
                activity.window.attributes = lp
            }
        }
    }

    // N-08: keep the screen awake only while video is actually playing — audio
    // doesn't need this (screen off is normal/expected for background audio),
    // and paused video shouldn't hold the screen awake either. DisposableEffect
    // rather than LaunchedEffect specifically so the flag is guaranteed to
    // clear the moment either key changes OR this window closes — a plain
    // LaunchedEffect only cancels its coroutine on exit, it doesn't run any
    // cleanup, which would leave FLAG_KEEP_SCREEN_ON stuck exactly like the
    // brightness-never-reset bug (B-13) above.
    DisposableEffect(state.currentTrack?.isVideo, state.isPlaying) {
        val activity = ctx as? Activity
        if (activity != null && state.currentTrack?.isVideo == true && state.isPlaying) {
            activity.window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    // ── Connect to PlaybackService via MediaController ───────────────
    DisposableEffect(Unit) {
        val token = SessionToken(ctx, ComponentName(ctx, PlaybackService::class.java))
        val future = MediaController.Builder(ctx, token).buildAsync()
        future.addListener({
            state.controller = try { future.get() } catch (_: Exception) { null }
        }, MoreExecutors.directExecutor())
        onDispose {
            // N-07: this fires exactly on a real window close, never on
            // minimize — WindowManager keeps a minimized window's content
            // fully composed (that's how MediaPlayer "keeps playing" while
            // minimized) and only disposes it once the window is actually
            // closed. Without an explicit stop() here, release() alone just
            // detaches this UI from the session — PlaybackService keeps
            // playing regardless, since surviving a simple navigate-away is
            // the whole point of it being a MediaSessionService. Closing the
            // window should end playback outright, not just stop watching it.
            state.controller?.let { ctrl ->
                state.currentTrack?.takeIf { it.isVideo }?.let { persistResume(ctx, it, ctrl.currentPosition) }
                runCatching { ctrl.stop() }
                runCatching { ctrl.release() }
            }
            MediaController.releaseFuture(future)
            state.controller = null
        }
    }

    // ── Mirror controller state into Compose state ───────────────────
    DisposableEffect(state.controller) {
        val ctrl = state.controller
        if (ctrl == null) return@DisposableEffect onDispose {}
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                state.isPlaying = isPlaying
                if (!isPlaying) state.currentTrack?.takeIf { it.isVideo }?.let { persistResume(ctx, it, ctrl.currentPosition) }
            }
            override fun onPositionDiscontinuity(oldPosition: Player.PositionInfo, newPosition: Player.PositionInfo, reason: Int) {
                if (oldPosition.mediaItemIndex != newPosition.mediaItemIndex) {
                    state.playlist.getOrNull(oldPosition.mediaItemIndex)?.takeIf { it.isVideo }
                        ?.let { persistResume(ctx, it, oldPosition.positionMs) }
                }
            }
            override fun onPlaybackStateChanged(playbackState: Int) {
                state.isBuffering = playbackState == Player.STATE_BUFFERING
                if (playbackState == Player.STATE_READY) {
                    state.durationMs = ctrl.duration.takeIf { it != C.TIME_UNSET } ?: 0L
                }
            }
            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                state.currentIndex = ctrl.currentMediaItemIndex
                state.durationMs = ctrl.duration.takeIf { it != C.TIME_UNSET } ?: 0L
                state.positionMs = 0L
                val track = state.playlist.getOrNull(state.currentIndex) ?: return
                track.playCount++
                scope.launch(Dispatchers.IO) { saveTrackMeta(ctx, track) }
                scope.launch { pushRecent(ctx, track.metaKey); state.recentPaths = loadRecents(ctx) }
            }
            override fun onTimelineChanged(timeline: Timeline, reason: Int) {
                state.playlist = rebuildPlaylistFromController(ctrl, state.allTracks)
                state.currentIndex = ctrl.currentMediaItemIndex
            }
            override fun onShuffleModeEnabledChanged(enabled: Boolean) { state.isShuffle = enabled }
            override fun onRepeatModeChanged(mode: Int) { state.repeatMode = mode.toRepeatMode() }
        }
        ctrl.addListener(listener)
        // Prime initial state in case the controller connected with an
        // already-active session (e.g. re-entering the screen).
        state.isPlaying    = ctrl.isPlaying
        state.isShuffle     = ctrl.shuffleModeEnabled
        state.repeatMode    = ctrl.repeatMode.toRepeatMode()
        state.currentIndex  = ctrl.currentMediaItemIndex
        state.durationMs    = ctrl.duration.takeIf { it != C.TIME_UNSET } ?: 0L
        onDispose { ctrl.removeListener(listener) }
    }

    // ── Open a file explicitly requested by Explorer/Desktop. This runs only after
    // both the MediaStore library and PlaybackService controller are ready. The old
    // implementation tried to play during the library scan, before the controller
    // existed, so the app window opened with an empty player.
    LaunchedEffect(state.controller, state.isLibraryReady, initialPath) {
        val ctrl = state.controller ?: return@LaunchedEffect
        if (!state.isLibraryReady || initialPath.isBlank()) return@LaunchedEffect
        if (initialPath == state.lastHandledInitialPath) return@LaunchedEffect

        val target = state.allTracks.firstOrNull {
            it.file?.absolutePath == initialPath ||
                it.contentUri.toString() == initialPath
        }
        if (target != null) {
            state.lastHandledInitialPath = initialPath
            val index = state.allTracks.indexOf(target)
            state.activeTab = when { target.isVideo -> MediaTab.VIDEOS; target.isOtherAudio -> MediaTab.OTHERS; else -> MediaTab.MUSIC }
            state.playQueue(state.allTracks, index)
            state.nowPlayingOpen = true
        } else {
            // MediaStore can occasionally omit a freshly-created or unusual file.
            // Still open it directly through our FileProvider instead of presenting
            // an empty Media Player window.
            val file = File(initialPath)
            if (file.isFile) {
                val uri = runCatching {
                    androidx.core.content.FileProvider.getUriForFile(
                        ctx, "${ctx.packageName}.fileprovider", file
                    )
                }.getOrNull()
                if (uri != null) {
                    val ext = file.extension.lowercase()
                    val direct = MediaTrack(
                        contentUri = uri,
                        file = file,
                        title = file.nameWithoutExtension,
                        isVideo = ext in setOf("mp4", "mkv", "avi", "mov", "webm", "3gp", "wmv", "m4v"),
                        isOtherAudio = ext != "mp3" && ext !in setOf("mp4", "mkv", "avi", "mov", "webm", "3gp", "wmv", "m4v")
                    )
                    state.lastHandledInitialPath = initialPath
                    state.activeTab = when { direct.isVideo -> MediaTab.VIDEOS; direct.isOtherAudio -> MediaTab.OTHERS; else -> MediaTab.MUSIC }
                    state.playQueue(listOf(direct), 0)
                    state.nowPlayingOpen = true
                }
            }
        }
    }

    // ── Restore last queue once both library and controller are ready ─
    LaunchedEffect(state.controller, state.isLibraryReady) {
        val ctrl = state.controller ?: return@LaunchedEffect
        // An explicit Explorer/Desktop file launch always wins over the saved queue.
        if (initialPath.isNotBlank()) return@LaunchedEffect
        if (!state.isLibraryReady || state.hasRestoredQueue) return@LaunchedEffect
        state.hasRestoredQueue = true
        if (ctrl.mediaItemCount > 0) return@LaunchedEffect // service already has an active queue
        val (ids, idx, pos) = loadSavedQueueIds(ctx)
        if (ids.isEmpty()) return@LaunchedEffect
        val byId = state.allTracks.associateBy { it.metaKey }
        val restored = ids.mapNotNull { byId[it] }
        if (restored.isNotEmpty()) {
            ctrl.setMediaItems(
                restored.map { it.toMediaItem() },
                idx.coerceIn(0, restored.size - 1),
                pos.coerceAtLeast(0)
            )
            ctrl.prepare()
        }
    }

    // ── Position polling for the UI progress bar only — no disk I/O (B-02)
    LaunchedEffect(state.controller, state.isPlaying, windowRuntime.isMinimized) {
        val ctrl = state.controller ?: return@LaunchedEffect
        if (windowRuntime.isMinimized) return@LaunchedEffect
        var lastPublished = -1L
        var lastResumeSave = -20_000L
        while (isActive) {
            if (state.isPlaying) {
                val position = ctrl.currentPosition.coerceAtLeast(0)
                if (lastPublished < 0L || kotlin.math.abs(position - lastPublished) >= 450L) {
                    state.positionMs = position
                    lastPublished = position
                }
                // Resume point for videos: one tiny prefs write every ~10s (not per tick — B-02).
                if (kotlin.math.abs(position - lastResumeSave) >= 10_000L) {
                    lastResumeSave = position
                    state.currentTrack?.takeIf { it.isVideo }?.let { persistResume(ctx, it, position) }
                }
            }
            delay(500)
        }
    }

    // Volume sync — one code path for audio AND video now (was split before)
    LaunchedEffect(state.volume, state.isMuted) {
        state.controller?.volume = if (state.isMuted) 0f else state.volume
    }

    // Shuffle / repeat sync
    LaunchedEffect(state.isShuffle) { state.controller?.shuffleModeEnabled = state.isShuffle }
    LaunchedEffect(state.repeatMode) { state.controller?.repeatMode = state.repeatMode.toPlayerRepeat() }

    // Auto-hide controls in fullscreen
    LaunchedEffect(state.showControls, state.isFullscreen, state.controlsPing) {
        if (state.isFullscreen && state.showControls) {
            delay(4000)
            if (isActive) state.showControls = false
        }
    }

    // Sleep timer
    LaunchedEffect(state.sleepTimerActive) {
        if (!state.sleepTimerActive) return@LaunchedEffect
        while (isActive && state.sleepTimerSeconds > 0 && state.sleepTimerActive) {
            delay(1000)
            state.sleepTimerSeconds--
        }
        if (state.sleepTimerActive && state.sleepTimerSeconds == 0L) {
            state.sleepTimerActive = false
            state.controller?.pause()
        }
    }

    // ── ROOT LAYOUT (Windows 11 Media Player UI) ────────────────────
    W11Root(state, isDark, ctx, onPickSubtitle)

    if (state.showSettings) {
        AnimatedOverlay(
            onDismissed = { state.showSettings = false },
            contentAlignment = Alignment.CenterEnd,
            scrimAlpha = 0.4f,
            contentEnter = slideInHorizontally(tween(220)) { AppDirection.sign * it } + fadeIn(tween(180)),
            contentExit  = slideOutHorizontally(tween(200)) { AppDirection.sign * it } + fadeOut(tween(150))
        ) { dismiss -> SettingsSheet(state, isDark, tc, tcs, tcm, surface, border, ctx, onDismiss = dismiss) }
    }

    state.showTagEditor?.let { t ->
        AnimatedOverlay(
            onDismissed = { state.showTagEditor = null },
            contentEnter = scaleIn(tween(200), initialScale = 0.9f) + fadeIn(tween(180)),
            contentExit  = scaleOut(tween(150), targetScale = 0.9f) + fadeOut(tween(130))
        ) { dismiss ->
            TagEditorSheet(t, isDark, tc, tcs, surface, border,
                onSave = { newTitle, newArtist, newAlbum ->
                    t.editTitle  = newTitle.takeIf { it.isNotBlank() }
                    t.editArtist = newArtist.takeIf { it.isNotBlank() }
                    t.editAlbum  = newAlbum.takeIf { it.isNotBlank() }
                    scope.launch(Dispatchers.IO) { saveTrackMeta(ctx, t) }
                    state.showTagEditor = null
                },
                onDismiss = dismiss
            )
        }
    }

    state.showAddToPlaylist?.let { t ->
        AnimatedOverlay(
            onDismissed = { state.showAddToPlaylist = null },
            contentEnter = scaleIn(tween(200), initialScale = 0.9f) + fadeIn(tween(180)),
            contentExit  = scaleOut(tween(150), targetScale = 0.9f) + fadeOut(tween(130))
        ) { dismiss ->
            AddToPlaylistDialog(
                state = state, track = t, isDark = isDark, tc = tc, tcs = tcs, tcm = tcm, surface = surface, border = border,
                onCreateNew = { name ->
                    val pl = state.createPlaylist(ctx, name)
                    state.addTrackToPlaylist(ctx, pl.id, t)
                },
                onToggle = { playlistId, alreadyIn ->
                    if (alreadyIn) state.removeTrackFromPlaylist(ctx, playlistId, t)
                    else state.addTrackToPlaylist(ctx, playlistId, t)
                },
                onDismiss = dismiss
            )
        }
    }

    if (state.showNewPlaylistDialog) {
        AnimatedOverlay(
            onDismissed = { state.showNewPlaylistDialog = false },
            contentEnter = scaleIn(tween(200), initialScale = 0.9f) + fadeIn(tween(180)),
            contentExit  = scaleOut(tween(150), targetScale = 0.9f) + fadeOut(tween(130))
        ) { dismiss ->
            NamePromptDialog(
                title = stringResource(R.string.media_new_playlist), initialValue = "", isDark = isDark, tc = tc, surface = surface, border = border,
                onConfirm = { name -> state.createPlaylist(ctx, name); state.showNewPlaylistDialog = false },
                onDismiss = dismiss
            )
        }
    }

    state.editingPlaylistId?.let { id ->
        val pl = state.userPlaylists.firstOrNull { it.id == id }
        if (pl != null) {
            AnimatedOverlay(
                onDismissed = { state.editingPlaylistId = null },
                contentEnter = scaleIn(tween(200), initialScale = 0.9f) + fadeIn(tween(180)),
                contentExit  = scaleOut(tween(150), targetScale = 0.9f) + fadeOut(tween(130))
            ) { dismiss ->
                NamePromptDialog(
                    title = stringResource(R.string.rename_playlist), initialValue = pl.name, isDark = isDark, tc = tc, surface = surface, border = border,
                    onConfirm = { name -> state.renamePlaylist(ctx, id, name); state.editingPlaylistId = null },
                    onDismiss = dismiss
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────
// B-04: shared video surface — one PlayerView factory used by both the
// windowed and fullscreen composables. Both just attach/detach the SAME
// controller; there is only ever one decoder running.
// ─────────────────────────────────────────────────────────────────

@OptIn(UnstableApi::class)
@Composable
private fun VideoSurface(controller: MediaController?, aspectRatio: AspectRatio, modifier: Modifier = Modifier) {
    val boxModifier = when (aspectRatio) {
        AspectRatio.RATIO_4_3  -> modifier.aspectRatio(4f / 3f)
        AspectRatio.RATIO_16_9 -> modifier.aspectRatio(16f / 9f)
        else                   -> modifier.fillMaxSize()
    }
    val playerViewRef = remember { arrayOfNulls<PlayerView>(1) }
    val lifecycleOwner = LocalLifecycleOwner.current

    // B-09: force a surface reattach on resume. SurfaceView's native surface
    // is destroyed by the OS whenever the window isn't visible (screen off,
    // app backgrounded, another app in front) — that's normal Android
    // behavior, not a leak. The problem is that ExoPlayer keeps decoding
    // against the service's foreground playback the whole time, and simply
    // getting a new Surface back on return doesn't always push a fresh frame
    // promptly: what was showing before is a stale/black frame that can take
    // a while to catch up, or never does until the next seek. Detaching and
    // reattaching the player here forces PlayerView's internal SurfaceHolder
    // callback to rebind from scratch and immediately render the current
    // frame, which is the standard fix for this exact ExoPlayer symptom.
    DisposableEffect(lifecycleOwner, controller) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val view = playerViewRef[0] ?: return@LifecycleEventObserver
                if (controller != null) {
                    view.player = null
                    view.player = controller
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    AndroidView(
        factory = { cx ->
            PlayerView(cx).apply {
                layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                useController = false // we draw our own transport controls
                player = controller
                resizeMode = aspectRatio.toResizeMode()
                subtitleView?.visibility = android.view.View.VISIBLE
                playerViewRef[0] = this
            }
        },
        update = { view ->
            if (view.player !== controller) view.player = controller
            view.resizeMode = aspectRatio.toResizeMode()
        },
        onRelease = { view -> view.player = null; playerViewRef[0] = null }, // B-04: explicit cleanup, was entirely absent before
        modifier = boxModifier
    )
}

/** B-08: per-window brightness instead of a permanent system-wide Settings.System write. */
private fun setWindowBrightness(ctx: Context, fraction: Float) {
    val activity = ctx as? Activity ?: return
    val lp: WindowManager.LayoutParams = activity.window.attributes
    lp.screenBrightness = fraction.coerceIn(0.01f, 1f)
    activity.window.attributes = lp
}

// ─────────────────────────────────────────────────────────────────
// Fullscreen Video
// ─────────────────────────────────────────────────────────────────

@OptIn(UnstableApi::class)
@Composable
private fun FullscreenVideoView(
    state: PlayerState,
    tc: Color, tcm: Color,
    isDark: Boolean,
    ctx: Context
) {
    Box(
        Modifier.fillMaxSize().background(Color.Black)
            .pointerInput(Unit) {
                var dragX = 0f; var dragY = 0f; var startX = 0f
                detectDragGestures(
                    onDragStart = { offset -> dragX = 0f; dragY = 0f; startX = offset.x },
                    onDrag      = { _, d -> dragX += d.x; dragY += d.y },
                    onDragEnd   = {
                        if (abs(dragX) > abs(dragY) && abs(dragX) > 20f) {
                            val seekMs = (dragX / 8f * 1000).toLong()
                            val newPos = (state.positionMs + seekMs).coerceIn(0L, state.durationMs)
                            state.seekTo(newPos); state.positionMs = newPos
                        } else if (abs(dragY) > 20f) {
                            if (startX > size.width / 2) {
                                state.volume = (state.volume + (-dragY / 300f)).coerceIn(0f, 1f)
                            } else {
                                // B-11: brightness must read the window's *current* brightness
                                // and clamp into a valid range, same as the windowed video
                                // gesture handler below — this previously wrapped an
                                // unrelated `state.volume` read in a throwaway `.let`, which
                                // did nothing but obscure that the base value could be
                                // ScreenBrightness.BRIGHTNESS_OVERRIDE_NONE (-1f) and produce
                                // an invalid, out-of-range brightness.
                                val current = (ctx as? Activity)?.window?.attributes?.screenBrightness
                                    ?.takeIf { it in 0f..1f } ?: 0.5f
                                setWindowBrightness(ctx, current + (-dragY / 600f))
                            }
                        }
                    }
                )
            }
            .pointerInput(Unit) { detectTapGestures(onTap = { state.showControls = !state.showControls }) }
    ) {
        state.currentTrack?.let { VideoPoster(it, ctx, Modifier.fillMaxSize()) }
        VideoSurface(state.controller, state.aspectRatio, Modifier.fillMaxSize())

        if (state.isBuffering) CircularProgressIndicator(color = FTV.Accent, modifier = Modifier.align(Alignment.Center))

        AnimatedVisibility(state.showControls, enter = fadeIn(), exit = fadeOut()) {
            Box(Modifier.fillMaxSize()) {
                Row(
                    Modifier.fillMaxWidth()
                        .background(Brush.verticalGradient(listOf(Color.Black.copy(0.85f), Color.Transparent)))
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { state.isFullscreen = false }) {
                        Icon(FI.FullscreenExit, null, tint = Color.White)
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(state.currentTrack?.displayTitle ?: "", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    AspectRatioChip(state, Color.White.copy(0.7f))
                    Spacer(Modifier.width(8.dp))
                    SpeedChip(state, Color.White.copy(0.7f), Color.White)
                    Spacer(Modifier.width(8.dp))
                    SleepTimerChip(state, Color.White.copy(0.7f))
                }
                Column(
                    Modifier.fillMaxWidth().align(Alignment.BottomCenter)
                        .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(0.9f))))
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    ProgressBar(state, Color.White, Color.White.copy(0.5f))
                    Spacer(Modifier.height(8.dp))
                    MainControls(state, Color.White)
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────
// Library Pane
// ─────────────────────────────────────────────────────────────────

@Composable
private fun LibraryPane(
    state: PlayerState,
    isDark: Boolean,
    ctx: Context,
    surface: Color, surfaceH: Color, border: Color,
    tc: Color, tcs: Color, tcm: Color,
    onPickSubtitle: ((onPicked: (Uri) -> Unit) -> Unit)?,
    fullWidth: Boolean = false,
    modifier: Modifier = Modifier.width(300.dp).fillMaxHeight()
) {
    val scope = rememberCoroutineScope()
    // Wide library (player collapsed) lays tracks out as a grid of cards; the 300dp sidebar stays one column.
    BoxWithConstraints(modifier) {
    val gridCols = (maxWidth / 280.dp).toInt().coerceIn(1, 4)
    Column(Modifier.fillMaxSize().background(surface)) {
        val compactH = LocalCompactH.current
        Row(
            Modifier.fillMaxWidth().background(if (isDark) FTV.BgMid else FTV.LSurface)
                .padding(horizontal = 10.dp, vertical = if (compactH) 4.dp else 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // "Films & TV" is the show/hide-player control: tap it to fold the player into the
            // bottom dock (library goes full width) or bring it back.
            Row(
                Modifier.weight(1f)
                    .smoothPress(onClick = { state.playerCollapsed = !state.playerCollapsed })
                    .clip(RoundedCornerShape(12.dp))
                    .padding(horizontal = 6.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    Modifier.size(if (compactH) 26.dp else 32.dp)
                        .background(Brush.linearGradient(listOf(FTV.Accent, FTV.Accent.copy(alpha = 0.7f))), RoundedCornerShape(9.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(FI.Movie, null, tint = Color.White, modifier = Modifier.size(if (compactH) 15.dp else 18.dp))
                }
                Column(Modifier.weight(1f, fill = false)) {
                    Text(stringResource(R.string.films_tv), color = tc, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    if (!compactH) {
                        if (state.isLoading)
                            Text(stringResource(R.string.loading_2), color = FTV.Accent, fontSize = 11.sp)
                        else
                            Text(pluralText(R.plurals.plural_items, state.allTracks.size), color = tcm, fontSize = 11.sp)
                    }
                }
                val playerHidden = state.playerCollapsed
                val rot by animateFloatAsState(if (playerHidden) 180f else 0f, tween(280, easing = FastOutSlowInEasing), label = "playerChevron")
                Row(
                    Modifier.clip(RoundedCornerShape(50)).background(FTV.Accent.copy(alpha = 0.16f))
                        .padding(horizontal = if (fullWidth) 10.dp else 5.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (fullWidth) Text(if (playerHidden) "Show player" else "Hide player", color = FTV.Accent, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    Icon(FI.KeyboardArrowDown, null, tint = FTV.Accent, modifier = Modifier.size(16.dp).graphicsLayer { rotationZ = rot })
                }
            }
            IconButton(onClick = { state.showSettings = true }, modifier = Modifier.size(28.dp)) {
                Icon(FI.Settings, null, tint = tcm, modifier = Modifier.size(16.dp))
            }
        }
        Divider(color = border)

        val tabs = listOf(
            MediaTab.MUSIC to (FI.MusicNote to FI.MusicNoteFilled),
            MediaTab.OTHERS to (FI.Tune to FI.Tune),
            MediaTab.VIDEOS to (FI.MovieOutline to FI.Movie),
            MediaTab.PLAYLISTS to (FI.PlaylistPlay to FI.PlaylistPlayFilled),
            MediaTab.PLAYLIST to (FI.QueueMusic to FI.QueueMusicFilled),
            MediaTab.FOLDERS to (FI.Folder to FI.FolderFilled),
            MediaTab.RECENTS to (FI.History to FI.HistoryFilled),
            MediaTab.FAVORITES to (FI.StarBorder to FI.Star)
        )
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                .background(surfaceH).padding(horizontal = 8.dp, vertical = if (compactH) 3.dp else 6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            tabs.forEach { (tab, icons) ->
                val active = state.activeTab == tab
                val (iconRegular, iconFilled) = icons
                val tabBg by animateColorAsState(if (active) FTV.Accent else Color.Transparent, label = "tabbg")
                Row(
                    Modifier
                        .smoothPress(onClick = { state.activeTab = tab; if (tab != MediaTab.PLAYLISTS) state.openPlaylistId = null })
                        .clip(RoundedCornerShape(10.dp))
                        .background(tabBg)
                        .padding(horizontal = 11.dp, vertical = if (compactH) 5.dp else 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(if (active) iconFilled else iconRegular, null, tint = if (active) Color.White else tcm, modifier = Modifier.size(13.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        when (tab) {
                            MediaTab.MUSIC -> stringResource(R.string.music); MediaTab.VIDEOS -> stringResource(R.string.videos)
                            MediaTab.OTHERS -> stringResource(R.string.media_tab_others)
                            MediaTab.PLAYLISTS -> stringResource(R.string.playlists)
                            MediaTab.PLAYLIST -> stringResource(R.string.queue); MediaTab.FOLDERS -> stringResource(R.string.folders)
                            MediaTab.RECENTS -> stringResource(R.string.recent); MediaTab.FAVORITES -> stringResource(R.string.faves)
                        },
                        color = if (active) Color.White else tcm, fontSize = 12.sp,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal
                    )
                }
            }
        }

        val showsPlaylistFolderList = state.activeTab == MediaTab.PLAYLISTS && state.openPlaylist == null

        if (!showsPlaylistFolderList) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = if (compactH) 3.dp else 6.dp).height(if (compactH) 34.dp else 40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isDark) FTV.SurfaceHigh else FTV.LSurfaceHigh)
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(FI.Search, null, tint = tcm, modifier = Modifier.size(14.dp))
                // FIX: same cursor-floats-above-text bug as FileExplorer's search box —
                // this Box had no contentAlignment, so both the placeholder and the
                // BasicTextField defaulted to top-start instead of centering on the line.
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (state.searchQuery.isEmpty()) Text(stringResource(R.string.search_2), color = tcm, fontSize = 14.sp)
                    androidx.compose.foundation.text.BasicTextField(
                        value = state.searchQuery, onValueChange = { state.searchQuery = it },
                        textStyle = androidx.compose.ui.text.TextStyle(fontFamily = io.github.norbertweb.bluebird.ui.theme.LocalBluebirdFontFamily.current, color = tc, fontSize = 14.sp, fontWeight = FontWeight.Medium),
                        cursorBrush = SolidColor(FTV.Accent), singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (state.searchQuery.isNotEmpty())
                    Icon(FI.Close, null, tint = tcm, modifier = Modifier.size(13.dp).clickable { state.searchQuery = "" })
            }
        }

        if (state.activeTab == MediaTab.PLAYLISTS) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val openPl = state.openPlaylist
                if (openPl != null) {
                    IconButton(onClick = { state.openPlaylistId = null }, modifier = Modifier.size(32.dp)) {
                        Icon(FI.Back, null, tint = tc, modifier = Modifier.size(18.dp))
                    }
                    Text(openPl.name, color = tc, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                        maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    IconButton(onClick = { state.playPlaylist(openPl.id) }, modifier = Modifier.size(32.dp)) {
                        Icon(FI.Play, null, tint = FTV.Accent, modifier = Modifier.size(18.dp))
                    }
                } else {
                    Text(stringResource(R.string.your_playlists), color = tcs, fontSize = 13.sp, modifier = Modifier.weight(1f))
                    Row(
                        Modifier.clip(RoundedCornerShape(8.dp)).background(FTV.Accent)
                            .clickable { state.showNewPlaylistDialog = true }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(FI.Add, null, tint = Color.White, modifier = Modifier.size(13.dp))
                        Text(stringResource(R.string.new_label), color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            Divider(color = border.copy(alpha = 0.5f))
        }

        if (!showsPlaylistFolderList) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 2.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                val cnt = state.filteredTracks.size
                Text(pluralText(when(state.activeTab){ MediaTab.VIDEOS->R.plurals.plural_videos; MediaTab.MUSIC->R.plurals.plural_tracks; else->R.plurals.plural_items }, cnt), color = tcm, fontSize = 11.sp)
                if (state.activeTab == MediaTab.MUSIC || state.activeTab == MediaTab.VIDEOS || state.activeTab == MediaTab.OTHERS) {
                    Text(stringResource(R.string.add_all_to_queue), color = FTV.Accent, fontSize = 11.sp,
                        modifier = Modifier.clickable { state.filteredTracks.forEach { state.addToPlaylist(it) } })
                }
                if (state.activeTab == MediaTab.PLAYLIST && state.playlist.isNotEmpty()) {
                    Text(stringResource(R.string.clear_queue), color = FTV.DangerRed, fontSize = 11.sp,
                        modifier = Modifier.clickable { state.clearQueue() })
                }
                if (state.activeTab == MediaTab.PLAYLISTS && state.openPlaylist != null) {
                    Text(stringResource(R.string.add_tracks), color = FTV.Accent, fontSize = 11.sp,
                        modifier = Modifier.clickable { state.activeTab = MediaTab.MUSIC })
                }
            }
            Divider(color = border.copy(alpha = 0.5f))
        }

        // Always-visible Recent strip (hidden only on the Recent/Queue tabs, which ARE lists of it,
        // while searching, and on the playlist folder list).
        val showRecentStrip = !showsPlaylistFolderList && state.searchQuery.isBlank() &&
            state.activeTab != MediaTab.RECENTS && state.activeTab != MediaTab.PLAYLIST
        if (showRecentStrip && !compactH) RecentStrip(state, isDark, ctx, tc, tcs, tcm, border)

        val tracks    = state.filteredTracks
        LazyVerticalGrid(
            columns = GridCells.Fixed(gridCols),
            state = rememberLazyGridState(),
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = if (compactH) 4.dp else 8.dp),
            verticalArrangement = Arrangement.spacedBy(if (compactH) 4.dp else 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Short windows: Recent scrolls with the list so the list owns the whole height.
            if (showRecentStrip && compactH) {
                item(key = "recent_strip", span = { GridItemSpan(maxLineSpan) }) {
                    RecentStrip(state, isDark, ctx, tc, tcs, tcm, border, inGrid = true)
                }
            }
            when (state.activeTab) {
                MediaTab.PLAYLIST -> {
                    itemsIndexed(state.playlist, key = { i, t -> "${i}_${t.metaKey}" }) { idx, t ->
                        LibraryRow(
                            track = t, isActive = state.currentIndex == idx,
                            isPlaying = state.isPlaying, isDark = isDark, tc = tc, tcs = tcs, tcm = tcm, border = border, ctx = ctx,
                            showMoveControls = true,
                            onMoveUp   = if (idx > 0) {{ state.moveInPlaylist(idx, idx - 1) }} else null,
                            onMoveDown = if (idx < state.playlist.size - 1) {{ state.moveInPlaylist(idx, idx + 1) }} else null,
                            onClick = { state.playTrackAt(idx) },
                            // B-12: these were no-ops. A track already in the queue can still
                            // usefully be duplicated to the end, or bumped to play next.
                            onAddToQueue = { state.addToPlaylist(t) },
                            onPlayNext   = { state.playNext(t) },
                            onRemoveFromQueue = { state.removeFromPlaylist(idx) },
                            onFavorite = { t.isFavorite = !t.isFavorite; scope.launch(Dispatchers.IO) { saveTrackMeta(ctx, t) } },
                            onAddToPlaylist = { state.showAddToPlaylist = t },
                            onShare    = { shareTrack(ctx, t) },
                            onTagEdit  = { state.showTagEditor = t },
                            onLoadSubtitle = if (t.isVideo) { { pickSubtitleFor(t, onPickSubtitle, state) } } else null,
                            modifier = Modifier.animateItem()
                        )
                    }
                }
                MediaTab.PLAYLISTS -> {
                    val openPl = state.openPlaylist
                    if (openPl == null) {
                        if (state.userPlaylists.isEmpty()) {
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                Column(
                                    Modifier.fillMaxWidth().padding(32.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(FI.PlaylistPlay, null, tint = tcm, modifier = Modifier.size(32.dp))
                                    Text(stringResource(R.string.no_playlists_yet), color = tcs, fontSize = 13.sp)
                                    Text(stringResource(R.string.tap_new_to_create_one), color = tcm, fontSize = 11.sp)
                                }
                            }
                        }
                        items(state.userPlaylists, key = { it.id }) { pl ->
                            var showPlMenu by remember(pl.id) { mutableStateOf(false) }
                            Row(
                                Modifier.fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isDark) Color.White.copy(alpha = 0.05f) else Color(0xFFF7F7F7))
                                    .border(1.dp, if (isDark) Color.White.copy(alpha = 0.07f) else Color.Black.copy(alpha = 0.07f), RoundedCornerShape(10.dp))
                                    .clickable { state.openPlaylistId = pl.id }
                                    .padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(Modifier.size(40.dp).clip(RoundedCornerShape(8.dp)).background(FTV.Accent.copy(0.15f)),
                                    contentAlignment = Alignment.Center) {
                                    Icon(FI.PlaylistPlay, null, tint = FTV.Accent, modifier = Modifier.size(20.dp))
                                }
                                Column(Modifier.weight(1f)) {
                                    Text(pl.name, color = tc, fontSize = 14.sp, fontWeight = FontWeight.Medium,
                                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(pluralText(R.plurals.plural_tracks, pl.trackKeys.size), color = tcm, fontSize = 12.sp)
                                }
                                Box {
                                    Icon(FI.MoreVert, null, tint = tcm,
                                        modifier = Modifier.size(16.dp).clickable { showPlMenu = true })
                                    BluebirdDropdownMenu(expanded = showPlMenu, onDismissRequest = { showPlMenu = false },
                                        modifier = fluentMenuModifier(isDark)) {
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.play), color = if (isDark) FTV.Text else FTV.LText, fontSize = 14.sp) },
                                            onClick = { state.playPlaylist(pl.id); showPlMenu = false },
                                            leadingIcon = { Icon(FI.Play, null, tint = FTV.Accent, modifier = Modifier.size(16.dp)) }
                                        )
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.rename), color = if (isDark) FTV.Text else FTV.LText, fontSize = 14.sp) },
                                            onClick = { state.editingPlaylistId = pl.id; showPlMenu = false },
                                            leadingIcon = { Icon(FI.Edit, null, tint = FTV.Accent, modifier = Modifier.size(16.dp)) }
                                        )
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.delete), color = FTV.DangerRed, fontSize = 14.sp) },
                                            onClick = { state.deletePlaylist(ctx, pl.id); showPlMenu = false },
                                            leadingIcon = { Icon(FI.Delete, null, tint = FTV.DangerRed, modifier = Modifier.size(16.dp)) }
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        val plTracks = state.openPlaylistTracks
                        if (plTracks.isEmpty()) {
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                Column(
                                    Modifier.fillMaxWidth().padding(32.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(stringResource(R.string.this_playlist_is_empty), color = tcs, fontSize = 13.sp)
                                    Text(stringResource(R.string.long_press_or_use_on_any_track_to_add), color = tcm, fontSize = 11.sp, textAlign = TextAlign.Center)
                                }
                            }
                        }
                        itemsIndexed(plTracks, key = { _, t -> "${openPl.id}_${t.metaKey}" }) { idx, t ->
                            LibraryRow(t, state.currentTrack?.metaKey == t.metaKey, state.isPlaying, isDark, tc, tcs, tcm, border, ctx,
                                onClick = { state.playPlaylist(openPl.id, idx) },
                                onAddToQueue = { state.addToPlaylist(t) },
                                onPlayNext   = { state.playNext(t) },
                                onRemoveFromQueue = { state.removeTrackFromPlaylist(ctx, openPl.id, t) },
                                removeLabel = stringResource(R.string.remove_from_playlist),
                                onFavorite = { t.isFavorite = !t.isFavorite; scope.launch(Dispatchers.IO) { saveTrackMeta(ctx, t) } },
                                onAddToPlaylist = { state.showAddToPlaylist = t },
                                onShare    = { shareTrack(ctx, t) },
                                onTagEdit  = { state.showTagEditor = t },
                                onLoadSubtitle = if (t.isVideo) { { pickSubtitleFor(t, onPickSubtitle, state) } } else null,
                                modifier = Modifier.animateItem()
                            )
                        }
                    }
                }
                MediaTab.FOLDERS -> {
                    state.folderGroups.forEach { (folderPath, groupTracks) ->
                        item(key = "folder_$folderPath", span = { GridItemSpan(maxLineSpan) }) {
                            GroupHeader(File(folderPath).name.ifBlank { folderPath }, groupTracks.size, isDark, tc, tcm, surface, surfaceH) {
                                state.playQueue(groupTracks, 0)
                            }
                        }
                        itemsIndexed(groupTracks, key = { _, t -> t.metaKey }) { idx, t ->
                            LibraryRow(t, state.currentTrack?.metaKey == t.metaKey, state.isPlaying, isDark, tc, tcs, tcm, border, ctx,
                                onClick = { state.playQueue(groupTracks, idx) },
                                onAddToQueue = { state.addToPlaylist(t) },
                                onPlayNext   = { state.playNext(t) },
                                onRemoveFromQueue = {},
                                onFavorite = { t.isFavorite = !t.isFavorite; scope.launch(Dispatchers.IO) { saveTrackMeta(ctx, t) } },
                                onAddToPlaylist = { state.showAddToPlaylist = t },
                                onShare    = { shareTrack(ctx, t) },
                                onTagEdit  = { state.showTagEditor = t },
                                onLoadSubtitle = if (t.isVideo) { { pickSubtitleFor(t, onPickSubtitle, state) } } else null,
                                modifier = Modifier.animateItem()
                            )
                        }
                    }
                }
                MediaTab.MUSIC -> {
                    // Deliberately flat — no per-album section headers. A wall of
                    // dividerless rows reads calmer and more "premium" than a
                    // library chopped into a header every 3-4 tracks (the sticky
                    // GroupHeader treatment is kept for Folders only, where
                    // people actually think in those buckets; nobody browses
                    // their own music by album titles they don't remember).
                    itemsIndexed(tracks, key = { _, t -> t.metaKey }) { idx, t ->
                        LibraryRow(t, state.currentTrack?.metaKey == t.metaKey, state.isPlaying, isDark, tc, tcs, tcm, border, ctx,
                            onClick = { state.playQueue(tracks, idx) },
                            onAddToQueue = { state.addToPlaylist(t) },
                            onPlayNext   = { state.playNext(t) },
                            onRemoveFromQueue = {},
                            onFavorite = { t.isFavorite = !t.isFavorite; scope.launch(Dispatchers.IO) { saveTrackMeta(ctx, t) } },
                            onAddToPlaylist = { state.showAddToPlaylist = t },
                            onShare    = { shareTrack(ctx, t) },
                            onTagEdit  = { state.showTagEditor = t },
                            onLoadSubtitle = null,
                            modifier = Modifier.animateItem()
                        )
                    }
                }
                else -> {
                    // Same call as Music: no sticky section headers. Folders
                    // keeps its grouping above since that's the one tab where
                    // the section IS the point; Videos/Recents/Favorites/etc.
                    // just flow, matching Music's "premium, uninterrupted"
                    // list feel instead of chopping every few items.
                    itemsIndexed(tracks, key = { _, t -> t.metaKey }) { idx, t ->
                        LibraryRow(t, state.currentTrack?.metaKey == t.metaKey, state.isPlaying, isDark, tc, tcs, tcm, border, ctx,
                            onClick = { state.playQueue(tracks, idx) },
                            onAddToQueue = { state.addToPlaylist(t) },
                            onPlayNext   = { state.playNext(t) },
                            onRemoveFromQueue = {},
                            onFavorite = { t.isFavorite = !t.isFavorite; scope.launch(Dispatchers.IO) { saveTrackMeta(ctx, t) } },
                            onAddToPlaylist = { state.showAddToPlaylist = t },
                            onShare    = { shareTrack(ctx, t) },
                            onTagEdit  = { state.showTagEditor = t },
                            onLoadSubtitle = if (t.isVideo) { { pickSubtitleFor(t, onPickSubtitle, state) } } else null,
                            modifier = Modifier.animateItem()
                        )
                    }
                }
            }
            item(span = { GridItemSpan(maxLineSpan) }) { Spacer(Modifier.height(8.dp)) }
        }

        if (state.currentTrack != null && !fullWidth) {
            Divider(color = border)
            MiniNowPlaying(state, isDark, tc, tcs, tcm, ctx)
        }
    }
    }
}

private fun pickSubtitleFor(track: MediaTrack, onPickSubtitle: ((onPicked: (Uri) -> Unit) -> Unit)?, state: PlayerState) {
    onPickSubtitle?.invoke { uri ->
        track.subtitleUri = uri
        // Re-queue is required for ExoPlayer to pick up the new subtitle config;
        // this replaces the current item in place at the same position/time.
        val ctrl = state.controller ?: return@invoke
        val idx = state.playlist.indexOfFirst { it.metaKey == track.metaKey }
        if (idx >= 0) {
            val pos = if (idx == state.currentIndex) ctrl.currentPosition else 0L
            ctrl.replaceMediaItem(idx, track.toMediaItem())
            if (idx == state.currentIndex) ctrl.seekTo(idx, pos)
        }
    }
}

// ─────────────────────────────────────────────────────────────────
// Group header
// ─────────────────────────────────────────────────────────────────

@Composable
private fun GroupHeader(name: String, count: Int, isDark: Boolean, tc: Color, tcm: Color, surface: Color, surfaceH: Color, onPlayAll: () -> Unit) {
    Row(
        Modifier.fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Column(Modifier.weight(1f)) {
            Text(name, color = tc, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(pluralText(R.plurals.plural_tracks, count), color = tcm, fontSize = 11.sp)
        }
        Box(Modifier.size(26.dp).clip(CircleShape).background(FTV.Accent.copy(0.15f)).clickable { onPlayAll() }, contentAlignment = Alignment.Center) {
            Icon(FI.Play, null, tint = FTV.Accent, modifier = Modifier.size(14.dp))
        }
    }
}

// ─────────────────────────────────────────────────────────────────
// N-05: Video thumbnails. Audio tracks get real album-art bitmaps from
// MediaStore via `artworkUri`, but video files essentially never have an
// equivalent indexed thumbnail — so every video row/poster was falling
// back to a flat colored icon while every audio one showed real art. This
// closes that gap by pulling an actual frame out of the video itself
// (MediaMetadataRetriever, no extra permission/dependency) the first time
// a track is shown, and caching the decoded bitmap in memory so scrolling
// or revisiting Now Playing never re-decodes it.
// ─────────────────────────────────────────────────────────────────

private object VideoThumbCache {
    private val hits   = java.util.concurrent.ConcurrentHashMap<String, Bitmap>()
    private val misses = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()

    fun peek(key: String): Bitmap? = hits[key]

    suspend fun get(ctx: Context, track: MediaTrack): Bitmap? {
        hits[track.metaKey]?.let { return it }
        if (track.metaKey in misses) return null
        return withContext(Dispatchers.IO) {
            // A fixed 1s seek fails outright on anything shorter than that;
            // aim for the midpoint of the clip instead, capped at 3s so long
            // videos don't wait on a seek, floored at 0 for zero-duration/
            // not-yet-known-duration tracks.
            val timeUs = (track.durationMs.takeIf { it > 0 }?.div(2)?.coerceAtMost(3000L) ?: 0L) * 1000L
            val bmp = runCatching {
                val retriever = MediaMetadataRetriever()
                try {
                    retriever.setDataSource(ctx, track.contentUri)
                    val scaled = if (Build.VERSION.SDK_INT >= 27) {
                        runCatching { retriever.getScaledFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC, 480, 270) }.getOrNull()
                    } else null
                    scaled
                        ?: runCatching { retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC) }.getOrNull()
                        ?: runCatching { retriever.frameAtTime }.getOrNull() // last resort: whatever frame it'll give us
                } finally {
                    retriever.release()
                }
            }.getOrNull()
            if (bmp != null) hits[track.metaKey] = bmp else misses.add(track.metaKey)
            bmp
        }
    }
}

@Composable
private fun rememberVideoThumbnail(ctx: Context, track: MediaTrack): Bitmap? {
    var bmp by remember(track.metaKey) { mutableStateOf(VideoThumbCache.peek(track.metaKey)) }
    LaunchedEffect(track.metaKey) {
        if (bmp == null) bmp = VideoThumbCache.get(ctx, track)
    }
    return bmp
}

/**
 * One shared thumbnail box for every place a track's art shows up (library
 * rows, mini player, Now Playing poster) so audio and video get exactly the
 * same treatment: real artwork > a real video frame > the colored icon
 * fallback — instead of video quietly getting a worse tier than audio.
 */
@Composable
private fun TrackThumbnail(
    track: MediaTrack, ctx: Context, size: Dp, radius: Dp = 8.dp,
    isActive: Boolean = false, isPlaying: Boolean = false
) {
    // Video's `artworkUri`, when the scanner sets one at all, is typically a
    // MediaStore video-thumbnail URI — those are unreliable on modern Android
    // (scoped storage) and were silently failing to load, which blocked this
    // from ever reaching the extracted-frame fallback below. For video we
    // always prefer a real frame over that URI rather than gating on it.
    val videoFrame = if (track.isVideo) rememberVideoThumbnail(ctx, track) else null
    when {
        track.isVideo && videoFrame != null -> Image(
            bitmap = videoFrame.asImageBitmap(), contentDescription = null,
            modifier = Modifier.size(size).clip(RoundedCornerShape(radius)),
            contentScale = ContentScale.Crop
        )
        else -> Box(
            Modifier.size(size).clip(RoundedCornerShape(radius)).background(artGradient(track)),
            contentAlignment = Alignment.Center
        ) {
            if (isActive && isPlaying) AnimatedEqualizer(Color.White)
            else Icon(if (track.isVideo) FI.MovieOutline else FI.MusicNote, null,
                tint = Color.White.copy(alpha = 0.92f),
                modifier = Modifier.size(size * 0.5f))
            CoverImage(track, Modifier.fillMaxSize())
        }
    }
}

/**
 * Full-bleed variant of [TrackThumbnail] used as a backdrop behind the
 * ExoPlayer surface in the video screens — no fixed size/crop-to-square,
 * no icon fallback (black is the right fallback there, not a music note).
 */
@Composable
private fun VideoPoster(track: MediaTrack, ctx: Context, modifier: Modifier = Modifier) {
    val videoFrame = rememberVideoThumbnail(ctx, track)
    if (videoFrame != null) {
        Image(bitmap = videoFrame.asImageBitmap(), contentDescription = null, modifier = modifier, contentScale = ContentScale.Crop)
    } else if (track.artworkUri != null) {
        AsyncImage(model = track.artworkUri, contentDescription = null, modifier = modifier, contentScale = ContentScale.Crop)
    }
}

// ─────────────────────────────────────────────────────────────────
// Visual language: smooth press feedback, rich art gradients, short-screen mode
// ─────────────────────────────────────────────────────────────────

/** True when the window is short (phone in landscape). Layout shrinks chrome to give lists room. */
private val LocalCompactH = compositionLocalOf { false }

/**
 * Press feedback shared by every card and chip: a gentle spring scale-down while the finger is
 * down, then back. Must be the FIRST modifier in the chain so the whole card (fill, border,
 * content) scales together instead of only its content.
 */
@Composable
private fun Modifier.smoothPress(onClick: () -> Unit, onLongPress: (() -> Unit)? = null): Modifier {
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        if (pressed) 0.975f else 1f,
        spring(dampingRatio = 0.65f, stiffness = 520f), label = "press"
    )
    return this
        .graphicsLayer { scaleX = scale; scaleY = scale }
        .pointerInput(onClick, onLongPress) {
            detectTapGestures(
                onPress = { pressed = true; tryAwaitRelease(); pressed = false },
                onTap = { onClick() },
                onLongPress = if (onLongPress != null) ({ _: Offset -> onLongPress() }) else null
            )
        }
}

/** Curated, saturated-but-friendly gradient pairs; one is picked per track so art-less items still look rich. */
private val ArtPalette = listOf(
    Color(0xFF7C4DFF) to Color(0xFF3D5AFE),   // violet → indigo
    Color(0xFFFF6B6B) to Color(0xFFFF8E53),   // coral → orange
    Color(0xFF00C9A7) to Color(0xFF0097E6),   // teal → blue
    Color(0xFFF857A6) to Color(0xFFFF5858),   // pink → red
    Color(0xFF43C59E) to Color(0xFF2E86AB),   // green → steel blue
    Color(0xFFFFB347) to Color(0xFFFF7A59)    // amber → orange
)

private fun artGradient(track: MediaTrack): Brush {
    val (a, b) = ArtPalette[(track.metaKey.hashCode() and Int.MAX_VALUE) % ArtPalette.size]
    return Brush.linearGradient(listOf(a, b))
}

// ─────────────────────────────────────────────────────────────────
// Library Row
// ─────────────────────────────────────────────────────────────────

@Composable
private fun LibraryRow(
    track: MediaTrack,
    isActive: Boolean, isPlaying: Boolean,
    isDark: Boolean,
    tc: Color, tcs: Color, tcm: Color, border: Color, ctx: Context,
    showMoveControls: Boolean = false,
    onMoveUp: (() -> Unit)? = null,
    onMoveDown: (() -> Unit)? = null,
    onClick: () -> Unit,
    onAddToQueue: () -> Unit,
    onPlayNext: () -> Unit,
    onRemoveFromQueue: () -> Unit,
    removeLabel: String = "Remove from queue",
    onFavorite: () -> Unit,
    onAddToPlaylist: () -> Unit = {},
    onShare: () -> Unit,
    onTagEdit: () -> Unit,
    onLoadSubtitle: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var showMenu by remember { mutableStateOf(false) }
    val compact = LocalCompactH.current
    val shape = RoundedCornerShape(12.dp)
    // 0 → 1 as the card becomes the playing one; colours are blended so the change is a smooth fade.
    val t by animateFloatAsState(if (isActive) 1f else 0f, tween(280, easing = FastOutSlowInEasing), label = "cardActive")
    val idleA = if (isDark) Color.White.copy(alpha = 0.085f) else Color.White
    val idleB = if (isDark) Color.White.copy(alpha = 0.045f) else Color(0xFFF1F3F6)
    val fillA = lerp(idleA, FTV.Accent.copy(alpha = if (isDark) 0.38f else 0.22f), t)
    val fillB = lerp(idleB, FTV.Accent.copy(alpha = if (isDark) 0.10f else 0.06f), t)
    val edgeA = lerp(if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.07f), FTV.Accent.copy(alpha = 0.75f), t)
    val edgeB = lerp(if (isDark) Color.White.copy(alpha = 0.04f) else Color.Black.copy(alpha = 0.04f), FTV.Accent.copy(alpha = 0.22f), t)

    // A compact rounded card: art, title, artist · length, actions. Light top edge gives depth.
    Row(
        modifier.fillMaxWidth()
            .smoothPress(onClick = onClick, onLongPress = { showMenu = true })
            .clip(shape)
            .background(Brush.horizontalGradient(listOf(fillA, fillB)))
            .border(1.dp, Brush.verticalGradient(listOf(edgeA, edgeB)), shape)
            .padding(horizontal = 8.dp, vertical = if (compact) 5.dp else 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        val thumb = if (compact) 34.dp else 40.dp
        Box(Modifier.size(thumb), contentAlignment = Alignment.Center) {
            TrackThumbnail(track, ctx, size = thumb, radius = 9.dp, isActive = isActive, isPlaying = isPlaying)
        }
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(track.displayTitle, color = if (isActive) FTV.Accent else tc, fontSize = if (compact) 12.5.sp else 13.sp,
                    fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                if (track.isFavorite) Icon(FI.Star, null, tint = FTV.Gold, modifier = Modifier.size(11.dp))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(ui(track.displayArtist), color = tcs, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                if (track.durationMs > 0) {
                    Text("·", color = tcm, fontSize = 11.5.sp)
                    Text(formatDuration(track.durationMs), color = tcm, fontSize = 11.5.sp, maxLines = 1)
                }
            }
        }
        if (showMoveControls) {
            Column(Modifier.width(20.dp)) {
                if (onMoveUp != null)
                    Icon(FI.KeyboardArrowUp, null, tint = tcm, modifier = Modifier.size(16.dp).clickable { onMoveUp() })
                if (onMoveDown != null)
                    Icon(FI.KeyboardArrowDown, null, tint = tcm, modifier = Modifier.size(16.dp).clickable { onMoveDown() })
            }
        }
        Box(Modifier.size(28.dp).clip(CircleShape).clickable { showMenu = true }, contentAlignment = Alignment.Center) {
            Icon(FI.MoreVert, null, tint = tcm, modifier = Modifier.size(16.dp))
            BluebirdDropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false },
                modifier = fluentMenuModifier(isDark)) {
                val items = buildList {
                    add(Triple(FI.Play, "Play now", onClick))
                    add(Triple(FI.PlaylistAdd, "Add to queue", onAddToQueue))
                    add(Triple(FI.QueuePlayNext, "Play next", onPlayNext))
                    add(Triple(FI.Remove, removeLabel, onRemoveFromQueue))
                    add(Triple(FI.LibraryAdd, "Add to playlist…", onAddToPlaylist))
                    add(Triple(if (track.isFavorite) FI.StarBorder else FI.Star,
                        if (track.isFavorite) "Unfavorite" else "Favorite", onFavorite))
                    add(Triple(FI.Edit, "Edit tags", onTagEdit))
                    add(Triple(FI.Share, "Share", onShare))
                    if (onLoadSubtitle != null) add(Triple(FI.Subtitles, "Load subtitles…", onLoadSubtitle))
                }
                items.forEach { (icon, label, action) ->
                    DropdownMenuItem(
                        text = { Text(ui(label), color = if (isDark) FTV.Text else FTV.LText, fontSize = 14.sp) },
                        onClick = { action(); showMenu = false },
                        leadingIcon = { Icon(icon, null, tint = FTV.Accent, modifier = Modifier.size(16.dp)) }
                    )
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────
// Now-playing dock — the collapsed player (VLC / Windows Media Player style)
// A full-width bar pinned to the bottom. Browse the whole library above it; tap the bar
// (anywhere that is not a button) or the chevron to bring the full player back.
// ─────────────────────────────────────────────────────────────────

@Composable
private fun NowPlayingDock(
    state: PlayerState, isDark: Boolean,
    surface: Color, border: Color,
    tc: Color, tcs: Color, tcm: Color,
    ctx: Context
) {
    val track = state.currentTrack ?: return
    val accent = FTV.Accent
    val progress = if (state.durationMs > 0) (state.positionMs.toFloat() / state.durationMs).coerceIn(0f, 1f) else 0f
    var seekPreview by remember { mutableStateOf<Float?>(null) }

    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val wide = maxWidth >= 640.dp
        val medium = maxWidth >= 460.dp
        Column(
            Modifier.fillMaxWidth()
                .shadow(8.dp, RectangleShape, ambientColor = Color.Black.copy(0.4f), spotColor = Color.Black.copy(0.4f))
                .background(if (isDark) Color(0xFF202020) else Color(0xFFFBFBFB))
                .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) {
                    state.playerCollapsed = false
                }
        ) {
            // Slim seek line along the top edge: scrub without expanding.
            FluentSeekBar(
                progress = seekPreview ?: progress, accent = accent, trackColor = tc.copy(alpha = 0.14f),
                compact = true, modifier = Modifier.fillMaxWidth(),
                onPreview = { seekPreview = it },
                onCommit = { frac ->
                    val ms = (frac * state.durationMs).toLong()
                    state.seekTo(ms); state.positionMs = ms; seekPreview = null
                }
            )
            Row(
                Modifier.fillMaxWidth().padding(start = 12.dp, end = 8.dp, top = 2.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Left: live preview (video) or artwork, with title and artist.
                Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (track.isVideo) {
                        Box(Modifier.size(width = 80.dp, height = 45.dp).clip(RoundedCornerShape(6.dp)).background(Color.Black)) {
                            VideoPoster(track, ctx, Modifier.fillMaxSize())
                            VideoSurface(state.controller, state.aspectRatio, Modifier.fillMaxSize())
                        }
                    } else {
                        TrackThumbnail(track, ctx, size = 44.dp, radius = 8.dp, isActive = true, isPlaying = state.isPlaying)
                    }
                    Column(Modifier.weight(1f, fill = false)) {
                        Text(track.displayTitle, color = tc, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(ui(track.displayArtist), color = tcs, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                // Centre: compact transport.
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    if (medium) ControlBtn(FI.Shuffle, if (state.isShuffle) accent else tc.copy(0.6f), 16.dp, 30.dp) { state.isShuffle = !state.isShuffle }
                    ControlBtn(FI.SkipPrevious, tc, 18.dp, 32.dp) { state.skipPrev() }
                    PlayButton(state, accent, size = 36.dp)
                    ControlBtn(FI.SkipNext, tc, 18.dp, 32.dp) { state.skipNext() }
                    if (medium) ControlBtn(
                        when (state.repeatMode) { RepeatMode.REPEAT_ONE -> FI.RepeatOne; else -> FI.Repeat },
                        if (state.repeatMode != RepeatMode.OFF) accent else tc.copy(0.6f), 16.dp, 30.dp
                    ) { state.repeatMode = RepeatMode.entries[(state.repeatMode.ordinal + 1) % RepeatMode.entries.size] }
                }
                // Right: time, volume, expand.
                Row(
                    if (medium) Modifier.weight(1f) else Modifier,
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.End
                ) {
                    if (wide) {
                        Text(
                            formatDuration(((seekPreview ?: progress) * state.durationMs).toLong()) + " / " + formatDuration(state.durationMs),
                            color = tcm, fontSize = 11.sp, maxLines = 1
                        )
                        Spacer(Modifier.width(8.dp))
                        VolumeCompact(state, tc, accent, showSlider = true)
                    }
                    ControlBtn(FI.KeyboardArrowUp, tc, 18.dp, 34.dp) { state.playerCollapsed = false }
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────
// Recent — always-visible strip at the top of the library, plus the home stage
// ─────────────────────────────────────────────────────────────────

/** Art for a track at any size/aspect: video frame → artwork → tinted icon tile. */
@Composable
private fun TrackArt(track: MediaTrack, ctx: Context, modifier: Modifier = Modifier) {
    val videoFrame = if (track.isVideo) rememberVideoThumbnail(ctx, track) else null
    val tint = if (track.isVideo) FTV.VideoGreen else FTV.AudioPurple
    when {
        track.isVideo && videoFrame != null -> Image(
            bitmap = videoFrame.asImageBitmap(), contentDescription = null,
            modifier = modifier, contentScale = ContentScale.Crop
        )
        else -> Box(modifier.background(artGradient(track)), contentAlignment = Alignment.Center) {
            Icon(if (track.isVideo) FI.MovieOutline else FI.MusicNote, null, tint = Color.White.copy(alpha = 0.92f), modifier = Modifier.size(26.dp))
            CoverImage(track, Modifier.fillMaxSize())
        }
    }
}

@Composable
private fun RecentCard(
    track: MediaTrack, active: Boolean, playing: Boolean, isDark: Boolean,
    tc: Color, tcm: Color, ctx: Context,
    modifier: Modifier = Modifier, showSubtitle: Boolean = true, onClick: () -> Unit
) {
    val shape = RoundedCornerShape(12.dp)
    val t by animateFloatAsState(if (active) 1f else 0f, tween(280, easing = FastOutSlowInEasing), label = "recentActive")
    val fillA = lerp(if (isDark) Color.White.copy(alpha = 0.085f) else Color.White, FTV.Accent.copy(alpha = if (isDark) 0.38f else 0.22f), t)
    val fillB = lerp(if (isDark) Color.White.copy(alpha = 0.045f) else Color(0xFFF1F3F6), FTV.Accent.copy(alpha = if (isDark) 0.10f else 0.06f), t)
    val edgeA = lerp(if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.07f), FTV.Accent.copy(alpha = 0.75f), t)
    val edgeB = lerp(if (isDark) Color.White.copy(alpha = 0.04f) else Color.Black.copy(alpha = 0.04f), FTV.Accent.copy(alpha = 0.22f), t)
    Column(
        modifier
            .smoothPress(onClick = onClick)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(fillA, fillB)))
            .border(1.dp, Brush.verticalGradient(listOf(edgeA, edgeB)), shape)
            .padding(5.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(8.dp))) {
            TrackArt(track, ctx, Modifier.fillMaxSize())
            // soft scrim so the badge/title edge never fights a bright cover
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.28f)))))
            if (active) {
                Box(
                    Modifier.align(Alignment.BottomEnd).padding(4.dp).size(20.dp).background(FTV.Accent, CircleShape),
                    contentAlignment = Alignment.Center
                ) { Icon(if (playing) FI.Pause else FI.Play, null, tint = Color.White, modifier = Modifier.size(11.dp)) }
            }
        }
        Column(Modifier.padding(horizontal = 3.dp)) {
            Text(track.displayTitle, color = if (active) FTV.Accent else tc, fontSize = 11.5.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (showSubtitle) Text(ui(track.displayArtist), color = tcm, fontSize = 10.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/**
 * "Recent" cards above the library. On normal windows it is pinned (always visible); on short
 * windows ([inGrid] = true) it is the first item of the scrolling list with smaller covers so
 * the list keeps almost all of the height. Tap the header to fold it.
 */
@Composable
private fun RecentStrip(
    state: PlayerState, isDark: Boolean, ctx: Context,
    tc: Color, tcs: Color, tcm: Color, border: Color,
    inGrid: Boolean = false
) {
    val byKey = remember(state.allTracks) { state.allTracks.associateBy { it.metaKey } }
    val recents = remember(state.recentPaths, byKey) { state.recentPaths.mapNotNull { byKey[it] }.take(12) }
    if (recents.isEmpty()) return
    val cardW = if (inGrid) 96.dp else 124.dp

    Column(Modifier.fillMaxWidth().animateContentSize(tween(240, easing = FastOutSlowInEasing))) {
        Row(
            Modifier.fillMaxWidth()
                .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) { state.recentExpanded = !state.recentExpanded }
                .padding(horizontal = if (inGrid) 4.dp else 14.dp, vertical = if (inGrid) 4.dp else 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(FI.HistoryFilled, null, tint = FTV.Accent, modifier = Modifier.size(14.dp))
            Text(stringResource(R.string.recent), color = tc, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            val rot by animateFloatAsState(if (state.recentExpanded) 180f else 0f, tween(240), label = "recentChevron")
            Icon(FI.KeyboardArrowDown, null, tint = tcm, modifier = Modifier.size(16.dp).graphicsLayer { rotationZ = rot })
        }
        if (state.recentExpanded) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = if (inGrid) 0.dp else 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(bottom = 8.dp)
            ) {
                itemsIndexed(recents, key = { _, t -> "recent_" + t.metaKey }) { index, t ->
                    RecentCard(
                        t, state.currentTrack?.metaKey == t.metaKey, state.isPlaying, isDark, tc, tcm, ctx,
                        modifier = Modifier.width(cardW), showSubtitle = !inGrid
                    ) { state.playQueue(recents, index) }
                }
            }
        }
        if (!inGrid) Divider(color = border)
    }
}

/** What the player pane shows before anything is playing: a calm home with recent items to resume. */
@Composable
private fun HomeStage(
    state: PlayerState, ctx: Context, isDark: Boolean,
    tc: Color, tcs: Color, tcm: Color
) {
    val byKey = remember(state.allTracks) { state.allTracks.associateBy { it.metaKey } }
    val recents = remember(state.recentPaths, byKey) { state.recentPaths.mapNotNull { byKey[it] }.take(6) }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)
    ) {
        Icon(FluentIcons.Regular.MusicNote2, contentDescription = null, tint = tcm, modifier = Modifier.size(64.dp))
        Text("Nothing playing", color = tc, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        Text(
            if (recents.isEmpty()) "Pick a song or video from your library to start."
            else "Pick something from your library, or continue with a recent item.",
            color = tcs, fontSize = 13.sp, textAlign = TextAlign.Center
        )
        if (recents.isNotEmpty()) {
            recents.chunked(3).forEach { rowItems ->
                Row(Modifier.fillMaxWidth().widthIn(max = 520.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    rowItems.forEach { t ->
                        RecentCard(t, false, false, isDark, tc, tcm, ctx, Modifier.weight(1f)) {
                            state.playQueue(recents, recents.indexOf(t))
                        }
                    }
                    repeat(3 - rowItems.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────
// Mini now-playing (sidebar bottom)
// ─────────────────────────────────────────────────────────────────

@Composable
private fun MiniNowPlaying(state: PlayerState, isDark: Boolean, tc: Color, tcs: Color, tcm: Color, ctx: Context) {
    val track = state.currentTrack ?: return
    Row(
        Modifier.fillMaxWidth()
            .shadow(6.dp, RectangleShape, ambientColor = Color.Black.copy(alpha = 0.2f), spotColor = Color.Black.copy(alpha = 0.2f))
            .background(if (isDark) FTV.SurfaceHigh else FTV.LSurfaceHigh)
            .padding(start = 10.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(Modifier.size(34.dp), contentAlignment = Alignment.Center) {
            TrackThumbnail(track, ctx, size = 34.dp)
        }
        Column(Modifier.weight(1f)) {
            Text(track.displayTitle,  color = tc,  fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Medium)
            Text(ui(track.displayArtist), color = tcm, fontSize = 11.sp,  maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        IconButton(onClick = { state.togglePlayPause() }, modifier = Modifier.size(30.dp)) {
            Icon(if (state.isPlaying) FI.Pause else FI.Play, null, tint = FTV.Accent, modifier = Modifier.size(18.dp))
        }
        IconButton(
            onClick = { state.skipNext() },
            enabled = state.currentIndex < state.playlist.size - 1,
            modifier = Modifier.size(30.dp)
        ) {
            Icon(FI.SkipNext, null,
                tint = if (state.currentIndex < state.playlist.size - 1) tcs else tcm.copy(alpha = 0.4f),
                modifier = Modifier.size(16.dp))
        }
    }
}

// ─────────────────────────────────────────────────────────────────
// Player Pane
// ─────────────────────────────────────────────────────────────────

@Composable
private fun PlayerPane(
    state: PlayerState,
    isDark: Boolean,
    bg: Color, surface: Color, border: Color,
    tc: Color, tcs: Color, tcm: Color,
    ctx: Context
) {
    val track = state.currentTrack
    // Dynamic accent pulled from the current track's artwork — falls back to the
    // theme accent for video, tracks with no art, or while extraction is running.
    var dynamicAccent by remember(track?.metaKey) { mutableStateOf(FTV.Accent) }

    Column(Modifier.fillMaxSize().background(bg)) {
        Row(
            Modifier.fillMaxWidth().height(if (LocalCompactH.current) 40.dp else 48.dp).background(surface).padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            ToolbarBtn(FI.Menu, tc) { state.showQueue = !state.showQueue }
            Spacer(Modifier.width(4.dp))
            if (track != null) {
                Icon(if (track.isVideo) FI.Movie else FI.MusicNoteFilled, null, tint = FTV.Accent, modifier = Modifier.size(14.dp))
                Text(track.displayTitle, color = tc, fontSize = 14.sp, fontWeight = FontWeight.Medium,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 160.dp))
                if (track.displayArtist != "Unknown Artist") {
                    Text("—", color = tcm, fontSize = 12.sp)
                    Text(ui(track.displayArtist), color = tcs, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 120.dp))
                }
            } else Text(stringResource(R.string.films_tv), color = tcs, fontSize = 14.sp)
            Spacer(Modifier.weight(1f))
            if (track != null) {
                val scope = rememberCoroutineScope()
                IconButton(onClick = {
                    track.isFavorite = !track.isFavorite
                    // B-10 (perf): this used to write to SharedPreferences synchronously
                    // on the main/UI thread on every tap. Dispatch to IO like every other
                    // favorite toggle in this file so tapping the star never causes a
                    // dropped frame.
                    scope.launch(Dispatchers.IO) { saveTrackMeta(ctx, track) }
                }, modifier = Modifier.size(32.dp)) {
                    Icon(if (track.isFavorite) FI.Star else FI.StarBorder, null,
                        tint = if (track.isFavorite) FTV.Gold else tcm, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = { state.showTagEditor = track }, modifier = Modifier.size(32.dp)) {
                    Icon(FI.Edit, null, tint = tcm, modifier = Modifier.size(15.dp))
                }
                ToolbarBtn(FI.Tune, tc) { state.showMoreControls = true }
            }
            if (track?.isVideo == true) {
                ToolbarBtn(FI.Fullscreen, tc) { state.isFullscreen = true }
            }
            // Fold the player into the bottom dock so the whole library is browsable while it plays.
            if (track != null) ToolbarBtn(FI.KeyboardArrowDown, tc) { state.playerCollapsed = true }
        }
        Divider(color = border)

        Box(
            Modifier.weight(1f).fillMaxWidth()
                .background(
                    if (track != null && !track.isVideo)
                        Brush.verticalGradient(listOf(dynamicAccent.copy(alpha = if (isDark) 0.16f else 0.08f), if (isDark) FTV.BgMid else FTV.LBg))
                    else
                        Brush.verticalGradient(listOf(if (isDark) FTV.BgMid else FTV.LBg, if (isDark) FTV.BgMid else FTV.LBg))
                ),
            contentAlignment = Alignment.Center
        ) {
            when {
                track == null  -> HomeStage(state, ctx, isDark, tc, tcs, tcm)
                track.isVideo  -> VideoPlayerArea(state, track, tc, tcm, ctx)
                else           -> AudioPlayerArea(state, track, isDark, tc, tcs, tcm, ctx) { dynamicAccent = it }
            }
        }

        Column(
            Modifier.fillMaxWidth()
                .background(Brush.verticalGradient(listOf(if (isDark) FTV.Bg else FTV.LBg, surface)))
                .padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 6.dp)
        ) {
            ProgressBar(state, tc, tcm, dynamicAccent)
            MainControls(state, tc, dynamicAccent)
        }
    }

    if (state.showMoreControls) {
        AnimatedOverlay(
            onDismissed = { state.showMoreControls = false },
            contentAlignment = Alignment.BottomCenter,
            contentEnter = slideInVertically(tween(220)) { it } + fadeIn(tween(180)),
            contentExit  = slideOutVertically(tween(200)) { it } + fadeOut(tween(150))
        ) { dismiss -> MoreControlsSheet(state, isDark, tc, tcs, tcm, surface, border, dynamicAccent, dismiss) }
    }
}

// ─────────────────────────────────────────────────────────────────
// Empty state
// ─────────────────────────────────────────────────────────────────

@Composable
private fun EmptyState(tc: Color, tcm: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Box(contentAlignment = Alignment.Center) {
            Box(Modifier.size(160.dp).background(FTV.Accent.copy(0.05f), CircleShape))
            Box(Modifier.size(120.dp).background(FTV.Accent.copy(0.08f), CircleShape))
            Box(Modifier.size(80.dp).background(FTV.Accent.copy(0.14f), CircleShape), contentAlignment = Alignment.Center) {
                Icon(FI.MovieOutline, null, tint = FTV.Accent, modifier = Modifier.size(36.dp))
            }
        }
        Text(stringResource(R.string.media_no_selection), color = tc, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        Text(stringResource(R.string.media_pick_item), color = tcm, fontSize = 14.sp)
    }
}

// ─────────────────────────────────────────────────────────────────
// Video Player Area (windowed)
// ─────────────────────────────────────────────────────────────────

@OptIn(UnstableApi::class)
@Composable
private fun VideoPlayerArea(state: PlayerState, track: MediaTrack, tc: Color, tcm: Color, ctx: Context) {
    var gestureLabel by remember { mutableStateOf("") }
    var showGesture  by remember { mutableStateOf(false) }
    val scope        = rememberCoroutineScope()

    Box(
        Modifier.fillMaxSize().background(Color.Black)
            .pointerInput(Unit) {
                var tx = 0f; var ty = 0f; var startX = 0f
                detectDragGestures(
                    onDragStart = { offset -> tx = 0f; ty = 0f; startX = offset.x },
                    onDrag      = { _, d  -> tx += d.x; ty += d.y },
                    onDragEnd   = {
                        if (abs(tx) > abs(ty) && abs(tx) > 20f) {
                            val seekMs = (tx / 8f * 1000).toLong()
                            val newPos = (state.positionMs + seekMs).coerceIn(0L, state.durationMs)
                            state.seekTo(newPos); state.positionMs = newPos
                            gestureLabel = if (seekMs > 0) "+${seekMs/1000}s" else "${seekMs/1000}s"
                            showGesture = true; scope.launch { delay(1000); showGesture = false }
                        } else if (abs(ty) > 20f) {
                            if (startX > size.width / 2) {
                                state.volume = (state.volume + (-ty / 300f)).coerceIn(0f, 1f)
                                gestureLabel = "Vol ${(state.volume * 100).roundToInt()}%"
                            } else {
                                // B-08: per-window brightness, no WRITE_SETTINGS permission needed
                                val activity = ctx as? Activity
                                val current = activity?.window?.attributes?.screenBrightness
                                    ?.takeIf { it in 0f..1f } ?: 0.5f
                                val newB = (current + (-ty / 600f)).coerceIn(0.01f, 1f)
                                setWindowBrightness(ctx, newB)
                                gestureLabel = "Brightness ${(newB * 100).roundToInt()}%"
                            }
                            showGesture = true; scope.launch { delay(1000); showGesture = false }
                        }
                    }
                )
            }
            .pointerInput(Unit) { detectTapGestures(onTap = { state.showControls = !state.showControls }) }
    ) {
        // N-05: a real poster (art or an extracted video frame) sits behind the
        // surface so buffering/startup shows something intentional instead of
        // flat black — the same "always something to look at" feel audio's
        // art card gets. It's simply covered once the decoder draws a frame.
        VideoPoster(track, ctx, Modifier.fillMaxSize())
        VideoSurface(state.controller, state.aspectRatio, Modifier.fillMaxSize())

        if (state.isBuffering) CircularProgressIndicator(color = FTV.Accent, modifier = Modifier.align(Alignment.Center))

        AnimatedVisibility(showGesture, modifier = Modifier.align(Alignment.Center), enter = fadeIn(), exit = fadeOut()) {
            Box(Modifier.clip(RoundedCornerShape(8.dp)).background(Color.Black.copy(0.7f)).padding(horizontal = 16.dp, vertical = 8.dp)) {
                Text(gestureLabel, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────
// Audio Player Area
// ─────────────────────────────────────────────────────────────────

@Composable
private fun AudioPlayerArea(
    state: PlayerState, track: MediaTrack, isDark: Boolean,
    tc: Color, tcs: Color, tcm: Color,
    ctx: Context,
    onAccentExtracted: (Color) -> Unit
) {
    // Pull a dominant color out of the album art so the whole Now Playing
    // screen feels tied to *this* track instead of one static app-wide blue.
    // Falls back silently to the theme accent if there's no art or extraction
    // fails for any reason — never blocks or breaks playback.
    val minimized = LocalWindowRuntime.current.isMinimized
    LaunchedEffect(track.artworkUri, minimized) {
        if (minimized) return@LaunchedEffect
        val uri = track.artworkUri
        if (uri == null) { onAccentExtracted(FTV.Accent); return@LaunchedEffect }
        try {
            val request = ImageRequest.Builder(ctx).data(uri).allowHardware(false).build()
            val result = ctx.imageLoader.execute(request)
            if (result is SuccessResult) {
                val bitmap = (result.drawable as? android.graphics.drawable.BitmapDrawable)?.bitmap
                if (bitmap != null) {
                    // Palette extraction is CPU-heavy. Keep it off the main thread so
                    // changing tracks never competes with playback controls/animation frames.
                    val rgb = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                        val palette = Palette.from(bitmap).generate()
                        (palette.vibrantSwatch ?: palette.mutedSwatch ?: palette.dominantSwatch)?.rgb
                    }
                    if (rgb != null) {
                        onAccentExtracted(Color(rgb))
                        return@LaunchedEffect
                    }
                }
            }
        } catch (_: Exception) { /* degrade to theme accent, same as effects failing elsewhere in this file */ }
        onAccentExtracted(FTV.Accent)
    }

    val breathe = if (!minimized) {
        val transition = rememberInfiniteTransition(label = "artBreathe")
        val value by transition.animateFloat(
            initialValue = 1f, targetValue = 1.035f,
            animationSpec = infiniteRepeatable(tween(2400, easing = FastOutSlowInEasing), androidx.compose.animation.core.RepeatMode.Reverse),
            label = "breathe"
        )
        value
    } else 1f

    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val short = maxHeight < 300.dp
        // Art never exceeds the room available, so nothing is cut off on a landscape phone.
        val artSize = if (short) (maxHeight - 24.dp).coerceIn(72.dp, 170.dp)
                      else minOf(232.dp, maxHeight - 96.dp).coerceAtLeast(110.dp)
        val art: @Composable () -> Unit = {
            Box(
                Modifier
                    .size(artSize)
                    .graphicsLayer {
                        val s = if (state.isPlaying) breathe else 1f
                        scaleX = s; scaleY = s
                    }
                    .shadow(if (short) 10.dp else 24.dp, RoundedCornerShape(20.dp))
                    .clip(RoundedCornerShape(20.dp))
                    .background(artGradient(track)),
                contentAlignment = Alignment.Center
            ) {
                Icon(FI.MusicNote, null, tint = Color.White.copy(alpha = 0.92f), modifier = Modifier.size(artSize * 0.36f))
                CoverImage(track, Modifier.fillMaxSize())
            }
        }
        val info: @Composable (Alignment.Horizontal) -> Unit = { align ->
            Column(horizontalAlignment = align, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(track.displayTitle, color = tc, fontSize = if (short) 17.sp else 21.sp, fontWeight = FontWeight.SemiBold,
                    maxLines = if (short) 2 else 1, overflow = TextOverflow.Ellipsis,
                    textAlign = if (short) TextAlign.Start else TextAlign.Center,
                    modifier = Modifier.widthIn(max = 320.dp))
                Text(ui(track.displayArtist), color = tcs, fontSize = if (short) 13.sp else 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        val upNext: @Composable () -> Unit = {
            if (maxHeight >= 420.dp && state.playlist.size > 1 && state.currentIndex < state.playlist.size - 1) {
                val next = state.playlist[state.currentIndex + 1]
                Row(
                    Modifier.clip(RoundedCornerShape(12.dp)).background(if (isDark) FTV.SurfaceHigh else FTV.LSurfaceHigh)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(FI.QueueMusic, null, tint = tcm, modifier = Modifier.size(14.dp))
                    Text(stringResource(R.string.up_next, next.displayTitle), color = tcs, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        if (short) {
            // Landscape phone: art on the left, text on the right.
            Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                art()
                Box(Modifier.weight(1f, fill = false)) { info(Alignment.Start) }
            }
        } else {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
                art(); info(Alignment.CenterHorizontally); upNext()
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────
// Animated equalizer bars (playing indicator)
// ─────────────────────────────────────────────────────────────────

@Composable
private fun AnimatedEqualizer(color: Color) {
    val transition = rememberInfiniteTransition(label = "eq")
    Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.Bottom, modifier = Modifier.size(16.dp)) {
        repeat(3) { i ->
            val height by transition.animateFloat(
                initialValue = 4f, targetValue = 16f,
                animationSpec = infiniteRepeatable(
                    animation = tween(400 + i * 120, easing = FastOutSlowInEasing),
                    repeatMode = androidx.compose.animation.core.RepeatMode.Reverse
                ), label = "bar$i"
            )
            Box(Modifier.width(3.dp).height(height.dp).background(color, RoundedCornerShape(1.dp)))
        }
    }
}

// ─────────────────────────────────────────────────────────────────
// Progress bar — B-03: seeks on release, not per pixel of drag
// ─────────────────────────────────────────────────────────────────

@Composable
private fun ProgressBar(state: PlayerState, tc: Color, tcm: Color, accent: Color = FTV.Accent) {
    var seekPreview by remember { mutableStateOf<Float?>(null) }
    val progress = seekPreview
        ?: if (state.durationMs > 0) (state.positionMs.toFloat() / state.durationMs).coerceIn(0f, 1f) else 0f
    val shownMs = (progress * state.durationMs).toLong()

    // Windows 11 Media Player layout: elapsed · slim seek bar · total, all on one line.
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(formatDuration(shownMs), color = tcm, fontSize = 11.sp, maxLines = 1, modifier = Modifier.widthIn(min = 32.dp))
        FluentSeekBar(
            progress = progress, accent = accent, trackColor = tc.copy(alpha = 0.18f),
            modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
            onPreview = { seekPreview = it },           // B-03: preview only while dragging
            onCommit = { frac ->                          // one seek per gesture
                val ms = (frac * state.durationMs).toLong()
                state.seekTo(ms); state.positionMs = ms
                seekPreview = null
            }
        )
        Text(formatDuration(state.durationMs), color = tcm, fontSize = 11.sp, maxLines = 1, textAlign = TextAlign.End, modifier = Modifier.widthIn(min = 32.dp))
    }
}

/**
 * Slim Fluent seek/volume bar: 3dp track, accent fill, 12dp thumb that grows while dragging.
 * Tap anywhere to jump; drag to scrub (onPreview fires continuously, onCommit once at the end).
 * [compact] draws a 2dp edge-to-edge line with no resting thumb, used on the dock's top edge.
 */
@Composable
private fun FluentSeekBar(
    progress: Float,
    accent: Color,
    trackColor: Color,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    onPreview: (Float) -> Unit,
    onCommit: (Float) -> Unit
) {
    io.github.norbertweb.bluebird.ui.components.PhysicalCoordinates {
    var widthPx by remember { mutableStateOf(0) }
    var dragging by remember { mutableStateOf(false) }
    var lastFraction by remember { mutableStateOf(0f) }
    val currentPreview by rememberUpdatedState(onPreview)
    val currentCommit by rememberUpdatedState(onCommit)
    val thumbPx = with(LocalDensity.current) { 12.dp.toPx() }
    val p = progress.coerceIn(0f, 1f)
    val thumbScale by animateFloatAsState(if (dragging) 1f else 0.78f, label = "seekThumb")
    val trackHeight = if (compact) 2.dp else 3.dp

    Box(
        modifier
            .height(if (compact) 14.dp else 20.dp)
            .onSizeChanged { widthPx = it.width }
            .pointerInput(Unit) {
                detectTapGestures { off ->
                    if (widthPx > 0) currentCommit((off.x / widthPx).coerceIn(0f, 1f))
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { off ->
                        dragging = true
                        if (widthPx > 0) { lastFraction = (off.x / widthPx).coerceIn(0f, 1f); currentPreview(lastFraction) }
                    },
                    onDragEnd = { dragging = false; currentCommit(lastFraction) },
                    onDragCancel = { dragging = false },
                    onHorizontalDrag = { change, _ ->
                        if (widthPx > 0) { lastFraction = (change.position.x / widthPx).coerceIn(0f, 1f); currentPreview(lastFraction) }
                    }
                )
            },
        contentAlignment = Alignment.CenterStart
    ) {
        Box(Modifier.fillMaxWidth().height(trackHeight).clip(RoundedCornerShape(2.dp)).background(trackColor))
        Box(Modifier.fillMaxWidth(p).height(trackHeight).clip(RoundedCornerShape(2.dp)).background(accent))
        if (!compact || dragging) {
            Box(
                Modifier
                    .offset { IntOffset((p * widthPx - thumbPx / 2f).roundToInt().coerceIn(0, (widthPx - thumbPx.toInt()).coerceAtLeast(0)), 0) }
                    .size(12.dp)
                    .graphicsLayer { scaleX = thumbScale; scaleY = thumbScale }
                    .background(Color.White, CircleShape)
                    .border(2.dp, accent, CircleShape)
            )
        }
    }
    }
}

// ─────────────────────────────────────────────────────────────────
// Main controls row — Windows 11 Media Player proportions:
// a 40dp accent play button, 34dp skip buttons, 30dp secondary buttons, 16–18dp glyphs.
// Layout adapts to width: speed (left) and volume slider (right) appear when there is room.
// ─────────────────────────────────────────────────────────────────

@Composable
private fun MainControls(state: PlayerState, tc: Color, accent: Color = FTV.Accent) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val wide = maxWidth >= 520.dp
        val medium = maxWidth >= 380.dp
        Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (wide) SpeedChip(state, tc, tc)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                ControlBtn(FI.Shuffle, if (state.isShuffle) accent else tc.copy(0.6f), 16.dp, 30.dp) { state.isShuffle = !state.isShuffle }
                if (medium) ControlBtn(FI.Replay10, tc.copy(0.7f), 16.dp, 30.dp) { state.seekTo((state.positionMs - 10000).coerceAtLeast(0)) }
                ControlBtn(FI.SkipPrevious, tc, 18.dp, 34.dp) { state.skipPrev() }
                PlayButton(state, accent)
                ControlBtn(FI.SkipNext, tc, 18.dp, 34.dp) { state.skipNext() }
                if (medium) ControlBtn(FI.Forward10, tc.copy(0.7f), 16.dp, 30.dp) { state.seekTo((state.positionMs + 10000).coerceAtMost(state.durationMs)) }
                ControlBtn(
                    when (state.repeatMode) { RepeatMode.REPEAT_ONE -> FI.RepeatOne; else -> FI.Repeat },
                    if (state.repeatMode != RepeatMode.OFF) accent else tc.copy(0.6f), 16.dp, 30.dp
                ) { state.repeatMode = RepeatMode.entries[(state.repeatMode.ordinal + 1) % RepeatMode.entries.size] }
            }
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                VolumeCompact(state, tc, accent, showSlider = wide)
            }
        }
    }
}

/** Solid accent circle, Windows 11 style: no glow, subtle press scale. */
@Composable
private fun PlayButton(state: PlayerState, accent: Color, size: Dp = 40.dp) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(if (isPressed) 0.92f else 1f, spring(stiffness = Spring.StiffnessMedium), label = "playbtn_scale")
    Box(
        Modifier.size(size)
            .graphicsLayer { scaleX = pressScale; scaleY = pressScale }
            .clip(CircleShape)
            .background(accent, CircleShape)
            .clickable(interactionSource = interactionSource, indication = LocalIndication.current) { state.togglePlayPause() },
        contentAlignment = Alignment.Center
    ) {
        Icon(if (state.isPlaying) FI.Pause else FI.Play, null, tint = Color.White, modifier = Modifier.size(size * 0.5f))
    }
}

/** Speaker button (tap = mute) with an optional slim volume bar, like the Windows 11 flyout. */
@Composable
private fun VolumeCompact(state: PlayerState, tc: Color, accent: Color, showSlider: Boolean) {
    val icon = when {
        state.isMuted || state.volume == 0f -> FI.VolumeOff
        state.volume < 0.5f -> FI.VolumeDown
        else -> FI.VolumeUp
    }
    ControlBtn(icon, tc.copy(0.8f), 16.dp, 30.dp) { state.isMuted = !state.isMuted }
    if (showSlider) {
        FluentSeekBar(
            progress = if (state.isMuted) 0f else state.volume,
            accent = accent, trackColor = tc.copy(alpha = 0.18f),
            modifier = Modifier.width(88.dp),
            onPreview = { state.volume = it; state.isMuted = false },
            onCommit = { state.volume = it; state.isMuted = false }
        )
    }
}

// ─────────────────────────────────────────────────────────────────
// Volume control
// ─────────────────────────────────────────────────────────────────

// NOTE: not currently wired into any toolbar — volume is exposed today via
// MoreControlsSheet's full-width slider instead. Left in place (and kept
// visually consistent with the rest of the Fluent-styled chips/menus) in
// case a compact toolbar affordance is wanted later; safe to delete otherwise.
@Composable
private fun VolumeControl(state: PlayerState, isDark: Boolean, tc: Color, tcm: Color) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        ToolbarBtn(
            when { state.isMuted || state.volume == 0f -> FI.VolumeOff
                   state.volume < 0.5f -> FI.VolumeDown
                   else -> FI.VolumeUp },
            tc
        ) { expanded = !expanded }
        BluebirdDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }, modifier = fluentMenuModifier(isDark)) {
            Column(Modifier.width(160.dp).padding(horizontal = 12.dp, vertical = 8.dp)) {
                Slider(
                    value = if (state.isMuted) 0f else state.volume,
                    onValueChange = { state.volume = it; state.isMuted = false },
                    colors = SliderDefaults.colors(thumbColor = FTV.Accent, activeTrackColor = FTV.Accent)
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────
// Speed chip
// ─────────────────────────────────────────────────────────────────

@Composable
private fun SpeedChip(state: PlayerState, bgTint: Color, tc: Color) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        Row(
            Modifier.clip(RoundedCornerShape(8.dp)).background(bgTint.copy(0.12f))
                .clickable { expanded = true }.padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) { Text(speedLabel(state.playbackSpeed), color = tc, fontSize = 12.sp, fontWeight = FontWeight.Medium) }
        BluebirdDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }, modifier = fluentFlyoutOnScrimModifier()) {
            SPEED_STEPS.forEach { s ->
                val active = state.playbackSpeed == s
                DropdownMenuItem(
                    text = { Text(speedLabel(s), color = Color.White, fontWeight = if (active) FontWeight.Bold else FontWeight.Normal) },
                    onClick = { state.setSpeed(s); expanded = false },
                    trailingIcon = if (active) { { Icon(FI.Check, null, tint = FTV.Accent, modifier = Modifier.size(16.dp)) } } else null
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────
// Sleep timer chip
// ─────────────────────────────────────────────────────────────────

@Composable
private fun SleepTimerChip(state: PlayerState, bgTint: Color) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        Row(
            Modifier.clip(RoundedCornerShape(8.dp)).background(bgTint.copy(0.12f))
                .clickable { expanded = true }.padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(FI.Timer, null, tint = bgTint, modifier = Modifier.size(13.dp))
            if (state.sleepTimerActive) Text(formatTimer(state.sleepTimerSeconds), color = bgTint, fontSize = 12.sp)
        }
        BluebirdDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }, modifier = fluentFlyoutOnScrimModifier()) {
            if (state.sleepTimerActive) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.cancel_timer), color = FTV.DangerRed) },
                    onClick = { state.sleepTimerActive = false; expanded = false },
                    leadingIcon = { Icon(FI.Close, null, tint = FTV.DangerRed, modifier = Modifier.size(16.dp)) }
                )
            } else {
                SLEEP_OPTIONS.forEach { (min, label) ->
                    DropdownMenuItem(text = { Text(label, color = Color.White) }, onClick = {
                        state.sleepTimerSeconds = min * 60L; state.sleepTimerActive = true; expanded = false
                    })
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────
// More controls sheet — houses Speed / Sleep Timer / Volume (and
// Aspect Ratio for video) as full-width rows instead of cramming them
// into the toolbar as tiny chips. Opened from the single "Tune" icon
// in PlayerPane's toolbar.
// ─────────────────────────────────────────────────────────────────

/**
 * N-09: every sheet/dialog in this file was popping in and out instantly —
 * full opacity, final position, one frame. This drives the scrim and the
 * content off a single shared transition (via
 * AnimatedVisibilityScope.animateEnterExit, so they're not just similarly
 * timed but the literal same transition), and defers calling [onDismissed]
 * — which is what actually clears the caller's show-state and removes this
 * composable from the tree — until the exit transition has genuinely
 * finished playing. Without that deferral, dismissing would just cut the
 * slide/fade off mid-animation the instant the state flag flipped.
 */
@Composable
private fun AnimatedOverlay(
    onDismissed: () -> Unit,
    contentEnter: EnterTransition,
    contentExit: ExitTransition,
    contentAlignment: Alignment = Alignment.Center,
    scrimAlpha: Float = 0.5f,
    content: @Composable (dismiss: () -> Unit) -> Unit
) {
    val transitionState = remember { MutableTransitionState(false) }
    LaunchedEffect(Unit) { transitionState.targetState = true }
    LaunchedEffect(transitionState.currentState, transitionState.targetState) {
        if (!transitionState.targetState && !transitionState.currentState) onDismissed()
    }
    val dismiss: () -> Unit = { transitionState.targetState = false }

    AnimatedVisibility(visibleState = transitionState, enter = EnterTransition.None, exit = ExitTransition.None) {
        Box(
            Modifier.fillMaxSize()
                .animateEnterExit(enter = fadeIn(tween(200)), exit = fadeOut(tween(180)))
                .background(Color.Black.copy(alpha = scrimAlpha))
                .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }, onClick = dismiss),
            contentAlignment = contentAlignment
        ) {
            Box(Modifier.animateEnterExit(enter = contentEnter, exit = contentExit).clickable(enabled = false) {}) {
                content(dismiss)
            }
        }
    }
}

@Composable
private fun MoreControlsSheet(
    state: PlayerState, isDark: Boolean,
    tc: Color, tcs: Color, tcm: Color,
    surface: Color, border: Color,
    accent: Color,
    onDismiss: () -> Unit
) {
    val track = state.currentTrack
    Column(
            Modifier.fillMaxWidth()
                .shadow(16.dp, RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                .background(if (isDark) FTV.Surface else FTV.LSurface)
                .clickable(enabled = false) {}
                .padding(horizontal = 20.dp, vertical = 16.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Box(Modifier.width(36.dp).height(4.dp).clip(RoundedCornerShape(2.dp)).background(border))
            }

            // Playback speed
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(stringResource(R.string.media_playback_speed), color = tcs, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Text(speedLabel(state.playbackSpeed), color = accent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SPEED_STEPS.forEach { s ->
                        val active = state.playbackSpeed == s
                        val chipBg by animateColorAsState(if (active) accent else (if (isDark) FTV.SurfaceHigh else FTV.LSurfaceHigh), label = "speedchip")
                        Text(
                            speedLabel(s), color = if (active) Color.White else tc, fontSize = 13.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                            modifier = Modifier.clip(RoundedCornerShape(8.dp))
                                .background(chipBg)
                                .clickable { state.setSpeed(s) }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            Divider(color = border)

            // Sleep timer
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.media_sleep_timer), color = tcs, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    if (state.sleepTimerActive) {
                        Text(formatTimer(state.sleepTimerSeconds), color = accent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (state.sleepTimerActive) {
                        Text(
                            stringResource(R.string.cancel), color = FTV.DangerRed, fontSize = 13.sp, fontWeight = FontWeight.Medium,
                            modifier = Modifier.clip(RoundedCornerShape(8.dp))
                                .background(FTV.DangerRed.copy(0.12f))
                                .clickable { state.sleepTimerActive = false }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    } else {
                        SLEEP_OPTIONS.forEach { (min, label) ->
                            Text(
                                label, color = tc, fontSize = 13.sp,
                                modifier = Modifier.clip(RoundedCornerShape(8.dp))
                                    .background(if (isDark) FTV.SurfaceHigh else FTV.LSurfaceHigh)
                                    .clickable { state.sleepTimerSeconds = min * 60L; state.sleepTimerActive = true }
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }

            Divider(color = border)

            // Volume
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stringResource(R.string.media_volume), color = tcs, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(
                        when { state.isMuted || state.volume == 0f -> FI.VolumeOff
                               state.volume < 0.5f -> FI.VolumeDown
                               else -> FI.VolumeUp },
                        null, tint = tc, modifier = Modifier.size(20.dp).clickable { state.isMuted = !state.isMuted }
                    )
                    Slider(
                        value = if (state.isMuted) 0f else state.volume,
                        onValueChange = { state.volume = it; state.isMuted = false },
                        colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (track?.isVideo == true) {
                Divider(color = border)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.media_aspect_ratio), color = tcs, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AspectRatio.values().forEach { ar ->
                            val active = state.aspectRatio == ar
                            val chipBg by animateColorAsState(if (active) accent else (if (isDark) FTV.SurfaceHigh else FTV.LSurfaceHigh), label = "archip")
                            Text(
                                ui(ar.label), color = if (active) Color.White else tc, fontSize = 13.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                modifier = Modifier.clip(RoundedCornerShape(8.dp))
                                    .background(chipBg)
                                    .clickable { state.aspectRatio = ar }
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(4.dp))
        }
    }

// ─────────────────────────────────────────────────────────────────
// Aspect ratio chip
// ─────────────────────────────────────────────────────────────────

@Composable
private fun AspectRatioChip(state: PlayerState, tint: Color) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        Row(
            Modifier.clip(RoundedCornerShape(8.dp)).background(tint.copy(0.12f))
                .clickable { expanded = true }.padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) { Text(ui(state.aspectRatio.label), color = tint, fontSize = 12.sp) }
        BluebirdDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }, modifier = fluentFlyoutOnScrimModifier()) {
            AspectRatio.entries.forEach { ar ->
                val active = state.aspectRatio == ar
                DropdownMenuItem(
                    text = { Text(ui(ar.label), color = Color.White, fontWeight = if (active) FontWeight.Bold else FontWeight.Normal) },
                    onClick = { state.aspectRatio = ar; expanded = false },
                    trailingIcon = if (active) { { Icon(FI.Check, null, tint = FTV.Accent, modifier = Modifier.size(16.dp)) } } else null
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────
// Settings sheet (EQ, bass boost, virtualizer, crossfade)
// ─────────────────────────────────────────────────────────────────

@Composable
private fun SettingsSheet(
    state: PlayerState, isDark: Boolean,
    tc: Color, tcs: Color, tcm: Color,
    surface: Color, border: Color,
    ctx: Context,
    onDismiss: () -> Unit
) {
    Column(
            Modifier.width(320.dp).fillMaxHeight()
                .shadow(16.dp, RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp))
                .background(if (isDark) FTV.Surface else FTV.LSurface)
                .clickable(enabled = false) {}
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.media_settings), color = tc, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                IconButton(onClick = onDismiss) { Icon(FI.Close, null, tint = tcm) }
            }
            Divider(color = border)

            Text(stringResource(R.string.media_theme), color = tcs, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BBTheme.values().forEach { theme ->
                    val active = ThemeHolder.current == theme
                    val swatchBg by animateColorAsState(if (active) theme.palette.accent.copy(0.15f) else (if (isDark) FTV.SurfaceHigh else FTV.LSurfaceHigh), label = "themebg")
                    val swatchBorder by animateColorAsState(if (active) theme.palette.accent else Color.Transparent, label = "themeborder")
                    Column(
                        Modifier.clip(RoundedCornerShape(12.dp))
                            .background(swatchBg)
                            .border(1.dp, swatchBorder, RoundedCornerShape(12.dp))
                            .clickable { saveTheme(ctx, theme) }
                            .padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(Modifier.size(28.dp).clip(CircleShape).background(theme.palette.accent))
                        Text(ui(theme.label), color = tc, fontSize = 11.sp, maxLines = 1)
                    }
                }
            }

            Divider(color = border)

            Text(stringResource(R.string.media_equalizer), color = tcs, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                EqPreset.values().forEach { preset ->
                    val active = state.eqPreset == preset
                    val presetBg by animateColorAsState(if (active) FTV.Accent else (if (isDark) FTV.SurfaceHigh else FTV.LSurfaceHigh), label = "eqbg")
                    Box(
                        Modifier.clip(RoundedCornerShape(16.dp))
                            .background(presetBg)
                            .clickable { state.applyEqPreset(preset) }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) { Text(ui(preset.label), color = if (active) Color.White else tc, fontSize = 13.sp) }
                }
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text(stringResource(R.string.media_bass_boost), color = tc, fontSize = 14.sp)
                    Text(stringResource(R.string.enhance_low_frequencies_now_applies_to), color = tcm, fontSize = 12.sp)
                }
                Switch(checked = state.bassBoostOn, onCheckedChange = { state.setBassBoost(it) },
                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = FTV.Accent))
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text(stringResource(R.string.media_virtualizer), color = tc, fontSize = 14.sp)
                    Text(stringResource(R.string.spacious_surround_sound), color = tcm, fontSize = 12.sp)
                }
                Switch(checked = state.virtualizerOn, onCheckedChange = { state.setVirtualizer(it) },
                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = FTV.Accent))
            }

            Divider(color = border)

            Text(stringResource(R.string.media_crossfade), color = tcs, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp)
            Column {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(stringResource(R.string.duration), color = tc, fontSize = 14.sp)
                    Text(if (state.crossfadeSec == 0) stringResource(R.string.off) else "${state.crossfadeSec}s", color = FTV.Accent, fontSize = 14.sp)
                }
                Slider(
                    value = state.crossfadeSec.toFloat(), onValueChange = { state.setCrossfade(it.roundToInt()) },
                    valueRange = 0f..10f, steps = 9,
                    colors = SliderDefaults.colors(thumbColor = FTV.Accent, activeTrackColor = FTV.Accent)
                )
            }
        }
}

// ─────────────────────────────────────────────────────────────────
// Tag editor sheet
// ─────────────────────────────────────────────────────────────────

@Composable
private fun TagEditorSheet(
    track: MediaTrack,
    isDark: Boolean,
    tc: Color, tcs: Color,
    surface: Color, border: Color,
    onSave: (String, String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var title  by remember { mutableStateOf(track.displayTitle) }
    var artist by remember { mutableStateOf(track.displayArtist) }
    var album  by remember { mutableStateOf(track.displayAlbum) }

    Column(
            Modifier.width(360.dp)
                .shadow(20.dp, RoundedCornerShape(16.dp), ambientColor = Color.Black.copy(alpha = 0.3f), spotColor = Color.Black.copy(alpha = 0.3f))
                .clip(RoundedCornerShape(16.dp))
                .background(if (isDark) FTV.Surface else FTV.LSurface)
                .border(1.dp, border, RoundedCornerShape(16.dp))
                .clickable(enabled = false) {}
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(stringResource(R.string.media_edit_tags), color = tc, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Text(stringResource(R.string.changes_are_saved_in_app_only_does_not), color = tcs, fontSize = 12.sp)
            Divider(color = border)
            listOf(
                Triple("Title", title) { v: String -> title = v },
                Triple("Artist", artist) { v: String -> artist = v },
                Triple("Album", album) { v: String -> album = v }
            ).forEach { (label, value, setter) ->
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(label, color = tcs, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    OutlinedTextField(
                        value = value, onValueChange = setter,
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = tc, unfocusedTextColor = tc,
                            focusedBorderColor = FTV.Accent, unfocusedBorderColor = border
                        ),
                        shape = RoundedCornerShape(8.dp)
                    )
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End)) {
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel), color = tcs) }
                Button(onClick = { onSave(title, artist, album) }, colors = ButtonDefaults.buttonColors(containerColor = FTV.Accent)) {
                    Text(stringResource(R.string.save), color = Color.White)
                }
            }
        }
}

// ─────────────────────────────────────────────────────────────────
// Share track
// ─────────────────────────────────────────────────────────────────

private fun shareTrack(ctx: Context, track: MediaTrack) {
    try {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = if (track.isVideo) "video/*" else "audio/*"
            putExtra(Intent.EXTRA_STREAM, track.contentUri)
            putExtra(Intent.EXTRA_SUBJECT, track.displayTitle)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        ctx.startActivity(Intent.createChooser(intent, io.github.norbertweb.bluebird.i18n.ui(ctx, "Share ${track.displayTitle}")))
    } catch (_: Exception) {}
}

// ─────────────────────────────────────────────────────────────────
// Small helper composables
// ─────────────────────────────────────────────────────────────────

@Composable
private fun ControlBtn(icon: ImageVector, tint: Color, iconSize: Dp, box: Dp = 34.dp, onClick: () -> Unit) {
    val animatedTint by animateColorAsState(tint, label = "controlbtn_tint")
    Box(Modifier.size(box).clip(CircleShape).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = animatedTint, modifier = Modifier.size(iconSize))
    }
}

@Composable
private fun ToolbarBtn(icon: ImageVector, tc: Color, onClick: () -> Unit) {
    Box(Modifier.size(36.dp).clip(RoundedCornerShape(8.dp)).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = tc, modifier = Modifier.size(18.dp))
    }
}

// ─────────────────────────────────────────────────────────────────
// Add-to-playlist dialog — lists all playlists with a checkbox-style
// toggle for "is this track in it", plus an inline "new playlist" row.
// ─────────────────────────────────────────────────────────────────

@Composable
private fun AddToPlaylistDialog(
    state: PlayerState,
    track: MediaTrack,
    isDark: Boolean,
    tc: Color, tcs: Color, tcm: Color,
    surface: Color, border: Color,
    onCreateNew: (String) -> Unit,
    onToggle: (playlistId: String, alreadyIn: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var showNewRow by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }

    Column(
            Modifier.width(320.dp).heightIn(max = 480.dp)
                .shadow(20.dp, RoundedCornerShape(16.dp), ambientColor = Color.Black.copy(alpha = 0.3f), spotColor = Color.Black.copy(alpha = 0.3f))
                .clip(RoundedCornerShape(16.dp))
                .background(if (isDark) FTV.Surface else FTV.LSurface)
                .border(1.dp, border, RoundedCornerShape(16.dp))
                .clickable(enabled = false) {}
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text(stringResource(R.string.media_add_playlist), color = tc, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Text(track.displayTitle, color = tcs, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) { Icon(FI.Close, null, tint = tcm, modifier = Modifier.size(16.dp)) }
            }
            Divider(color = border)

            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                if (state.userPlaylists.isEmpty() && !showNewRow) {
                    Text(stringResource(R.string.media_no_playlists), color = tcm, fontSize = 13.sp, modifier = Modifier.padding(vertical = 12.dp))
                }
                state.userPlaylists.forEach { pl ->
                    val alreadyIn = track.metaKey in pl.trackKeys
                    Row(
                        Modifier.fillMaxWidth().clickable { onToggle(pl.id, alreadyIn) }.padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            if (alreadyIn) FI.CheckBox else FI.CheckBoxOutline, null,
                            tint = if (alreadyIn) FTV.Accent else tcm, modifier = Modifier.size(18.dp)
                        )
                        Text(pl.name, color = tc, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        Text("${pl.trackKeys.size}", color = tcm, fontSize = 12.sp)
                    }
                }
            }

            Divider(color = border)

            if (showNewRow) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        Modifier.weight(1f).height(36.dp).clip(RoundedCornerShape(8.dp))
                            .background(if (isDark) FTV.SurfaceHigh else FTV.LSurfaceHigh)
                            .padding(horizontal = 10.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (newName.isEmpty()) Text(stringResource(R.string.playlist_name), color = tcm, fontSize = 13.sp)
                        androidx.compose.foundation.text.BasicTextField(
                            value = newName, onValueChange = { newName = it },
                            textStyle = androidx.compose.ui.text.TextStyle(fontFamily = io.github.norbertweb.bluebird.ui.theme.LocalBluebirdFontFamily.current, color = tc, fontSize = 14.sp),
                            cursorBrush = SolidColor(FTV.Accent), singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    IconButton(onClick = {
                        if (newName.isNotBlank()) { onCreateNew(newName); showNewRow = false; newName = "" }
                    }, modifier = Modifier.size(36.dp)) {
                        Icon(FI.Check, null, tint = FTV.Accent, modifier = Modifier.size(20.dp))
                    }
                }
            } else {
                Row(
                    Modifier.fillMaxWidth().clickable { showNewRow = true }.padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(FI.Add, null, tint = FTV.Accent, modifier = Modifier.size(18.dp))
                    Text(stringResource(R.string.media_new_playlist), color = FTV.Accent, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                }
            }
        }
}

// ─────────────────────────────────────────────────────────────────
// Generic single-text-field prompt — used for both "new playlist" and
// "rename playlist" so we don't duplicate the same little dialog twice.
// ─────────────────────────────────────────────────────────────────

@Composable
private fun NamePromptDialog(
    title: String,
    initialValue: String,
    isDark: Boolean,
    tc: Color,
    surface: Color, border: Color,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var value by remember { mutableStateOf(initialValue) }
    Column(
            Modifier.width(300.dp)
                .shadow(20.dp, RoundedCornerShape(16.dp), ambientColor = Color.Black.copy(alpha = 0.3f), spotColor = Color.Black.copy(alpha = 0.3f))
                .clip(RoundedCornerShape(16.dp))
                .background(if (isDark) FTV.Surface else FTV.LSurface)
                .border(1.dp, border, RoundedCornerShape(16.dp))
                .clickable(enabled = false) {}
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(title, color = tc, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Box(
                Modifier.fillMaxWidth().height(40.dp).clip(RoundedCornerShape(8.dp))
                    .background(if (isDark) FTV.SurfaceHigh else FTV.LSurfaceHigh)
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                androidx.compose.foundation.text.BasicTextField(
                    value = value, onValueChange = { value = it },
                    textStyle = androidx.compose.ui.text.TextStyle(fontFamily = io.github.norbertweb.bluebird.ui.theme.LocalBluebirdFontFamily.current, color = tc, fontSize = 14.sp),
                    cursorBrush = SolidColor(FTV.Accent), singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.cancel), color = FTV.TextMuted, fontSize = 14.sp, modifier = Modifier.clickable(onClick = onDismiss).padding(8.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.save), color = FTV.Accent, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clickable { if (value.isNotBlank()) onConfirm(value) }.padding(8.dp))
            }
        }
}

// ═════════════════════════════════════════════════════════════════
// WINDOWS 11 MEDIA PLAYER UI
// ═════════════════════════════════════════════════════════════════

// ─────────────────────────────────────────────────────────────────
// Windows 11 palette + size classes
// ─────────────────────────────────────────────────────────────────

@Immutable
private class W11Pal(
    val dark: Boolean,
    val nav: Color, val page: Color, val bar: Color,
    val card: Color, val cardStrong: Color, val stroke: Color,
    val text: Color, val textSec: Color, val textTer: Color,
    val track: Color, val thumbRing: Color
)

private val W11Dark = W11Pal(
    dark = true,
    nav = Color(0xFF1F1F1F), page = Color(0xFF262626), bar = Color(0xFF1C1C1C),
    card = Color(0x0DFFFFFF), cardStrong = Color(0x14FFFFFF), stroke = Color(0x1AFFFFFF),
    text = Color(0xFFFFFFFF), textSec = Color(0xFFC8C8C8), textTer = Color(0xFF9D9D9D),
    track = Color(0x8CFFFFFF), thumbRing = Color(0xFF9A9A9A)
)

private val W11Light = W11Pal(
    dark = false,
    nav = Color(0xFFEEEEEE), page = Color(0xFFF9F9F9), bar = Color(0xFFF3F3F3),
    card = Color(0x0A000000), cardStrong = Color(0x12000000), stroke = Color(0x1A000000),
    text = Color(0xFF1A1A1A), textSec = Color(0xFF5F5F5F), textTer = Color(0xFF8A8A8A),
    track = Color(0x73000000), thumbRing = Color(0xFF7A7A7A)
)

private enum class W11Size { COMPACT, MEDIUM, EXPANDED }
private val LocalW11Size = compositionLocalOf { W11Size.EXPANDED }

private enum class W11Dest(val label: String, val regular: ImageVector, val filled: ImageVector, val tab: MediaTab) {
    HOME("Home", FI.Home, FI.HomeFilled, MediaTab.RECENTS),
    MUSIC("Music library", FI.MusicNote, FI.MusicNoteFilled, MediaTab.MUSIC),
    VIDEOS("Video library", FI.MovieOutline, FI.Movie, MediaTab.VIDEOS),
    QUEUE("Play queue", FI.QueueMusic, FI.QueueMusicFilled, MediaTab.PLAYLIST),
    PLAYLISTS("Playlists", FI.PlaylistPlay, FI.PlaylistPlayFilled, MediaTab.PLAYLISTS);

    fun owns(t: MediaTab): Boolean = when (this) {
        HOME -> t == MediaTab.RECENTS
        MUSIC -> t == MediaTab.MUSIC || t == MediaTab.OTHERS || t == MediaTab.FOLDERS || t == MediaTab.FAVORITES
        else -> t == tab
    }
}

/** Windows shows time as 00:00:27, and the right-hand label counts DOWN (time remaining). */
private fun w11Clock(ms: Long): String {
    val t = ms.coerceAtLeast(0L) / 1000
    return "%02d:%02d:%02d".format(t / 3600, (t % 3600) / 60, t % 60)
}

/** Dark text on bright accents (Windows 11 dark mode), white on deep ones. */
private fun w11OnAccent(accent: Color): Color = if (accent.luminance() > 0.3f) Color(0xE6000000) else Color.White

private fun w11VolIcon(state: PlayerState): ImageVector = when {
    state.isMuted || state.volume == 0f -> FI.VolumeOff
    state.volume < 0.5f -> FI.VolumeDown
    else -> FI.VolumeUp
}

/** Start playback; videos jump straight to the Now Playing page, like Windows. */
private fun PlayerState.startPlayback(tracks: List<MediaTrack>, index: Int) {
    val t = tracks.getOrNull(index)
    playQueue(tracks, index, if (t != null && t.isVideo) t.resumeMs else 0L)
    if (t?.isVideo == true) nowPlayingOpen = true
}

private fun PlayerState.afterPlay(t: MediaTrack) { if (t.isVideo) nowPlayingOpen = true }

private fun PlayerState.setEqGains(gains: IntArray) {
    eqGains = gains
    EqPreset.entries.firstOrNull { it.gains.contentEquals(gains) }?.let { eqPreset = it }
    if (eqEnabled) sendEffectCommand(PlaybackService.CMD_SET_EQ_PRESET, bundleOf(PlaybackService.ARG_VALUE to gains))
}

private fun PlayerState.setEqEnabled(on: Boolean) {
    eqEnabled = on
    sendEffectCommand(PlaybackService.CMD_SET_EQ_PRESET, bundleOf(PlaybackService.ARG_VALUE to (if (on) eqGains else IntArray(5))))
}

/** Fluent press feedback: flat fill that brightens while pressed (no scale, like WinUI list items). */
@Composable
private fun Modifier.w11Tap(
    onClick: () -> Unit, onLongPress: (() -> Unit)? = null,
    pressedFill: Color, baseFill: Color = Color.Transparent
): Modifier {
    var pressed by remember { mutableStateOf(false) }
    return this
        .background(if (pressed) pressedFill else baseFill)
        .pointerInput(onClick, onLongPress) {
            detectTapGestures(
                onPress = { pressed = true; tryAwaitRelease(); pressed = false },
                onTap = { onClick() },
                onLongPress = if (onLongPress != null) ({ _: Offset -> onLongPress() }) else null
            )
        }
}

// ─────────────────────────────────────────────────────────────────
// Small controls
// ─────────────────────────────────────────────────────────────────

@Composable
private fun W11IconBtn(
    icon: ImageVector, tint: Color,
    size: Dp = 40.dp, iconSize: Dp = 18.dp,
    enabled: Boolean = true, rotation: Float = 0f, desc: String? = null,
    onClick: () -> Unit
) {
    Box(
        Modifier.size(size).clip(RoundedCornerShape(4.dp)).clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            icon, desc, tint = if (enabled) tint else tint.copy(alpha = 0.36f),
            modifier = Modifier.size(iconSize).graphicsLayer { rotationZ = rotation }
        )
    }
}

@Composable
private fun W11Button(
    label: String?, icon: ImageVector?, pal: W11Pal,
    accent: Boolean = false, enabled: Boolean = true,
    modifier: Modifier = Modifier, onClick: () -> Unit
) {
    val a = FTV.Accent
    val fg = (if (accent) w11OnAccent(a) else pal.text).let { if (enabled) it else it.copy(alpha = 0.4f) }
    val shape = RoundedCornerShape(4.dp)
    Row(
        modifier.height(36.dp)
            .then(if (label == null) Modifier.width(36.dp) else Modifier.widthIn(min = 36.dp))
            .clip(shape)
            .background(if (accent) (if (enabled) a else a.copy(alpha = 0.4f)) else pal.cardStrong)
            .then(if (accent) Modifier else Modifier.border(1.dp, pal.stroke, shape))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = if (label == null) 0.dp else 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
    ) {
        if (icon != null) Icon(icon, null, tint = fg, modifier = Modifier.size(16.dp))
        if (label != null) Text(label, color = fg, fontSize = 14.sp, maxLines = 1)
    }
}

/** Windows 11 slider: thin track, accent fill, orange dot in a grey ring. Seeks once on release (B-03). */
@Composable
private fun W11Slider(
    progress: Float, accent: Color, pal: W11Pal, modifier: Modifier = Modifier,
    onPreview: (Float) -> Unit, onCommit: (Float) -> Unit
) {
    io.github.norbertweb.bluebird.ui.components.PhysicalCoordinates {
    var widthPx by remember { mutableStateOf(0) }
    var dragging by remember { mutableStateOf(false) }
    var lastFraction by remember { mutableStateOf(0f) }
    val currentPreview by rememberUpdatedState(onPreview)
    val currentCommit by rememberUpdatedState(onCommit)
    val thumbPx = with(LocalDensity.current) { 16.dp.toPx() }
    val p = progress.coerceIn(0f, 1f)
    val inner by animateDpAsState(if (dragging) 14.dp else 12.dp, label = "w11SliderThumb")
    val toFrac: (Float) -> Float = { x -> ((x - thumbPx / 2f) / (widthPx - thumbPx).coerceAtLeast(1f)).coerceIn(0f, 1f) }

    Box(
        modifier.height(28.dp)
            .onSizeChanged { widthPx = it.width }
            .pointerInput(Unit) { detectTapGestures { off -> if (widthPx > 0) currentCommit(toFrac(off.x)) } }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { off -> dragging = true; lastFraction = toFrac(off.x); currentPreview(lastFraction) },
                    onDragEnd = { dragging = false; currentCommit(lastFraction) },
                    onDragCancel = { dragging = false; currentCommit(lastFraction) },
                    onHorizontalDrag = { change, _ -> lastFraction = toFrac(change.position.x); currentPreview(lastFraction) }
                )
            },
        contentAlignment = Alignment.CenterStart
    ) {
        Box(Modifier.padding(horizontal = 8.dp).fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp)).background(pal.track))
        Box(Modifier.padding(horizontal = 8.dp).fillMaxWidth(p).height(3.dp).clip(RoundedCornerShape(2.dp)).background(accent))
        Box(
            Modifier
                .offset { IntOffset((p * (widthPx - thumbPx)).roundToInt().coerceAtLeast(0), 0) }
                .size(16.dp).background(pal.thumbRing, CircleShape),
            contentAlignment = Alignment.Center
        ) { Box(Modifier.size(inner).background(accent, CircleShape)) }
    }
    }
}

/** Gradient-ring play button from the Windows 11 Media Player (accent → purple ring, white glyph). */
@Composable
private fun W11PlayButton(state: PlayerState, pal: W11Pal, size: Dp) {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.92f else 1f, spring(stiffness = Spring.StiffnessMedium), label = "w11Play")
    val ring = Brush.linearGradient(listOf(FTV.Accent, FTV.AudioPurple))
    Box(
        Modifier.size(size)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(CircleShape)
            .border(2.5.dp, ring, CircleShape)
            .clickable(interactionSource = src, indication = LocalIndication.current) { state.togglePlayPause() },
        contentAlignment = Alignment.Center
    ) {
        if (state.isBuffering) CircularProgressIndicator(color = pal.text, strokeWidth = 2.dp, modifier = Modifier.size(size * 0.4f))
        else Icon(if (state.isPlaying) FI.Pause else FI.Play, ui(if (state.isPlaying) "Pause" else "Play"), tint = pal.text, modifier = Modifier.size(size * 0.42f))
    }
}

/** The ⟲10 / 30⟳ buttons: a circular arrow with the number inside. */
@Composable
private fun W11SeekSkipBtn(forward: Boolean, seconds: Int, pal: W11Pal, onClick: () -> Unit) {
    Box(
        Modifier.size(40.dp).clip(RoundedCornerShape(4.dp)).clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(if (forward) FI.Forward10 else FI.Replay10, null, tint = pal.text, modifier = Modifier.size(24.dp))
        Text("$seconds", color = pal.text, fontSize = 8.sp, fontWeight = FontWeight.Bold, modifier = Modifier.offset(y = 1.dp))
    }
}

/** Art tile: video frame or cover, over the plain note / video tile shown when there is neither. */
@Composable
private fun W11Art(track: MediaTrack, ctx: Context, size: Dp, pal: W11Pal, radius: Dp = 4.dp) {
    W11ArtFill(track, ctx, pal, Modifier.size(size).clip(RoundedCornerShape(radius)), size * 0.5f)
}

@Composable
private fun W11ArtFill(track: MediaTrack, ctx: Context, pal: W11Pal, modifier: Modifier, iconSize: Dp = 36.dp) {
    Box(modifier.background(if (pal.dark) Color(0xFF2B2B2B) else Color(0xFFE4E4E4)), contentAlignment = Alignment.Center) {
        Icon(if (track.isVideo) FI.MovieOutline else FI.MusicNote, null, tint = pal.textSec, modifier = Modifier.size(iconSize))
        val frame = if (track.isVideo) rememberVideoThumbnail(ctx, track) else null
        if (frame != null) Image(frame.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        CoverImage(track, Modifier.fillMaxSize())
    }
}

/** Album art for audio. Draws nothing when the file has none, leaving the icon behind it visible. */
@Composable
private fun CoverImage(track: MediaTrack, modifier: Modifier) {
    if (!track.isVideo && track.artworkUri != null)
        AsyncImage(model = track.artworkUri, contentDescription = null, modifier = modifier, contentScale = ContentScale.Crop)
}

@Composable
private fun W11MenuRow(icon: ImageVector, label: String, pal: W11Pal, checked: Boolean = false, onClick: () -> Unit) {
    DropdownMenuItem(
        text = { Text(label, color = pal.text, fontSize = 14.sp) },
        onClick = onClick,
        leadingIcon = { Icon(icon, null, tint = if (checked) FTV.Accent else pal.textSec, modifier = Modifier.size(18.dp)) },
        trailingIcon = if (checked) { { Icon(FI.Check, null, tint = FTV.Accent, modifier = Modifier.size(16.dp)) } } else null
    )
}

@Composable
private fun W11Empty(
    pal: W11Pal, title: String, subtitle: String, modifier: Modifier = Modifier,
    loading: Boolean = false, mascot: Boolean = false, action: (@Composable () -> Unit)? = null
) {
    Column(
        modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically)
    ) {
        if (loading) CircularProgressIndicator(color = FTV.Accent, strokeWidth = 3.dp, modifier = Modifier.size(28.dp))
        else {
            if (mascot) Icon(FluentIcons.Regular.MusicNote2, contentDescription = null, tint = pal.textSec, modifier = Modifier.size(56.dp))
            Text(title, color = pal.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
            Text(subtitle, color = pal.textSec, fontSize = 13.sp, textAlign = TextAlign.Center)
            action?.invoke()
        }
    }
}

// ─────────────────────────────────────────────────────────────────
// Root: Library ⇄ Now Playing ⇄ Fullscreen video
// ─────────────────────────────────────────────────────────────────

@Composable
private fun W11Root(
    state: PlayerState, isDark: Boolean, ctx: Context,
    onPickSubtitle: ((onPicked: (Uri) -> Unit) -> Unit)?
) {
    val pal = if (isDark) W11Dark else W11Light
    val track = state.currentTrack
    // Clearing the queue must never leave us stuck on an empty Now Playing page.
    LaunchedEffect(track == null) { if (track == null) state.nowPlayingOpen = false }
    W11BackHandler(state)
    val focusRequester = remember { FocusRequester() }

    BoxWithConstraints(
        Modifier.fillMaxSize().background(pal.page)
            .focusRequester(focusRequester)
            .onKeyEvent { ev -> w11HandleKey(state, ev) }
            .focusable()
            // Keyboard shortcuts only listen after the user interacts with this window.
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    runCatching { focusRequester.requestFocus() }
                }
            }
    ) {
        val size = when {
            maxWidth < 600.dp -> W11Size.COMPACT
            maxWidth < 900.dp -> W11Size.MEDIUM
            else -> W11Size.EXPANDED
        }
        val rootW = maxWidth
        CompositionLocalProvider(LocalCompactH provides (maxHeight < 420.dp), LocalW11Size provides size) {
            when {
                state.isFullscreen && track?.isVideo == true -> W11FullscreenVideo(state, onPickSubtitle, ctx)
                state.nowPlayingOpen && track != null -> W11NowPlaying(state, pal, ctx, onPickSubtitle)
                else -> W11Library(state, pal, ctx, onPickSubtitle, rootW)
            }

            if (state.showMoreControls) {
                AnimatedOverlay(
                    onDismissed = { state.showMoreControls = false },
                    contentAlignment = Alignment.BottomCenter,
                    contentEnter = slideInVertically(tween(220)) { it } + fadeIn(tween(180)),
                    contentExit = slideOutVertically(tween(200)) { it } + fadeOut(tween(150))
                ) { dismiss ->
                    Box(Modifier.widthIn(max = 520.dp)) {
                        MoreControlsSheet(
                            state, isDark, pal.text, pal.textSec, pal.textTer,
                            if (isDark) FTV.Surface else FTV.LSurface,
                            if (isDark) FTV.Border else FTV.LBorder,
                            FTV.Accent, dismiss
                        )
                    }
                }
            }
            if (state.showEqualizer) {
                AnimatedOverlay(
                    onDismissed = { state.showEqualizer = false },
                    contentEnter = scaleIn(tween(200), initialScale = 0.92f) + fadeIn(tween(180)),
                    contentExit = scaleOut(tween(150), targetScale = 0.92f) + fadeOut(tween(130))
                ) { dismiss -> W11EqualizerFlyout(state, pal, dismiss) }
            }
        }
    }
}

@Composable
private fun W11Library(
    state: PlayerState, pal: W11Pal, ctx: Context,
    onPickSubtitle: ((onPicked: (Uri) -> Unit) -> Unit)?,
    rootW: Dp
) {
    val size = LocalW11Size.current
    val pinned = size == W11Size.EXPANDED && state.navExpanded
    val rail = !pinned && size != W11Size.COMPACT
    val toggleMenu: () -> Unit = {
        if (size == W11Size.EXPANDED) state.navExpanded = !state.navExpanded
        else state.navOverlayOpen = !state.navOverlayOpen
    }
    LaunchedEffect(size) { state.navOverlayOpen = false }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            Row(Modifier.weight(1f).fillMaxWidth()) {
                if (pinned || rail) {
                    W11NavPane(
                        state, pal, expanded = pinned, onMenu = toggleMenu, onNavigated = {},
                        modifier = Modifier.width(if (pinned) 280.dp else 52.dp).fillMaxHeight()
                    )
                }
                Box(Modifier.weight(1f).fillMaxHeight().background(pal.page)) {
                    W11Page(state, pal, ctx, onPickSubtitle, showMenuButton = !pinned && !rail, onMenu = toggleMenu)
                }
            }
            AnimatedVisibility(
                visible = state.currentTrack != null,
                enter = slideInVertically(tween(240, easing = FastOutSlowInEasing)) { it } + fadeIn(tween(160)),
                exit = slideOutVertically(tween(180)) { it } + fadeOut(tween(120))
            ) { W11PlaybackBar(state, pal, ctx, onPickSubtitle, nowPlaying = false) }
        }

        // Full-pane flyout used on phones and in the icon-rail layout.
        val paneW = 300.dp.coerceAtMost(rootW * 0.85f)
        AnimatedVisibility(
            visible = state.navOverlayOpen && !pinned,
            enter = fadeIn(tween(150)), exit = fadeOut(tween(120))
        ) {
            Box(
                Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.5f))
                    .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) { state.navOverlayOpen = false }
            )
        }
        AnimatedVisibility(
            visible = state.navOverlayOpen && !pinned,
            enter = slideInHorizontally(tween(220, easing = FastOutSlowInEasing)) { AppDirection.sign * -it },
            exit = slideOutHorizontally(tween(180)) { AppDirection.sign * -it }
        ) {
            W11NavPane(
                state, pal, expanded = true,
                onMenu = { state.navOverlayOpen = false },
                onNavigated = { state.navOverlayOpen = false },
                modifier = Modifier.width(paneW).fillMaxHeight().shadow(16.dp)
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────
// Navigation pane
// ─────────────────────────────────────────────────────────────────

@Composable
private fun W11NavPane(
    state: PlayerState, pal: W11Pal, expanded: Boolean,
    onMenu: () -> Unit, onNavigated: () -> Unit, modifier: Modifier = Modifier
) {
    Column(modifier.background(pal.nav).padding(horizontal = 4.dp, vertical = 4.dp)) {
        W11IconBtn(FI.Menu, pal.text, size = 44.dp, desc = ui("Menu")) { onMenu() }
        if (expanded) {
            W11SearchBox(state, pal, Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp))
        } else {
            W11NavItem(FI.Search, ui("Search"), false, false, pal) { onMenu() }
        }
        Spacer(Modifier.height(4.dp))
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            W11Dest.entries.forEach { d ->
                if (d == W11Dest.QUEUE) Divider(color = pal.stroke, modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp))
                val sel = d.owns(state.activeTab)
                W11NavItem(if (sel) d.filled else d.regular, ui(d.label), sel, expanded, pal) {
                    state.activeTab = d.tab
                    state.openPlaylistId = null
                    if (d == W11Dest.MUSIC) { state.openAlbum = null; state.openArtist = null }
                    onNavigated()
                }
            }
        }
        Divider(color = pal.stroke, modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp))
        W11NavItem(FI.Settings, stringResource(R.string.media_settings), false, expanded, pal) {
            state.showSettings = true
            onNavigated()
        }
    }
}

@Composable
private fun W11NavItem(icon: ImageVector, label: String, selected: Boolean, expanded: Boolean, pal: W11Pal, onClick: () -> Unit) {
    Box(
        Modifier.fillMaxWidth().height(40.dp).clip(RoundedCornerShape(4.dp))
            .background(if (selected) pal.cardStrong else Color.Transparent)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.CenterStart
    ) {
        if (selected) Box(Modifier.width(3.dp).height(16.dp).clip(RoundedCornerShape(2.dp)).background(FTV.Accent))
        Row(
            Modifier.fillMaxWidth().padding(start = if (expanded) 14.dp else 0.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = if (expanded) Arrangement.spacedBy(14.dp) else Arrangement.Center
        ) {
            Icon(icon, if (expanded) null else label, tint = if (selected) pal.text else pal.textSec, modifier = Modifier.size(20.dp))
            if (expanded) Text(label, color = pal.text, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun W11SearchBox(state: PlayerState, pal: W11Pal, modifier: Modifier = Modifier) {
    val src = remember { MutableInteractionSource() }
    val focused by src.collectIsFocusedAsState()
    val accent = FTV.Accent
    Box(modifier.height(36.dp).clip(RoundedCornerShape(4.dp)).background(if (focused) pal.cardStrong else pal.card)) {
        Row(Modifier.fillMaxSize().padding(start = 12.dp, end = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (state.searchQuery.isEmpty()) Text(stringResource(R.string.search_2), color = pal.textTer, fontSize = 14.sp)
                androidx.compose.foundation.text.BasicTextField(
                    value = state.searchQuery, onValueChange = { state.searchQuery = it },
                    textStyle = androidx.compose.ui.text.TextStyle(
                        fontFamily = io.github.norbertweb.bluebird.ui.theme.LocalBluebirdFontFamily.current,
                        color = pal.text, fontSize = 14.sp
                    ),
                    cursorBrush = SolidColor(accent), singleLine = true, interactionSource = src,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (state.searchQuery.isNotEmpty())
                Icon(FI.Close, null, tint = pal.textSec, modifier = Modifier.size(14.dp).clickable { state.searchQuery = "" })
            else
                Icon(FI.Search, null, tint = pal.textSec, modifier = Modifier.size(14.dp))
        }
        Box(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(if (focused) 2.dp else 1.dp)
                .background(if (focused) accent else pal.stroke)
        )
    }
}

// ─────────────────────────────────────────────────────────────────
// Library page: header + content per destination
// ─────────────────────────────────────────────────────────────────

@Composable
private fun W11Page(
    state: PlayerState, pal: W11Pal, ctx: Context,
    onPickSubtitle: ((onPicked: (Uri) -> Unit) -> Unit)?,
    showMenuButton: Boolean, onMenu: () -> Unit
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val w = maxWidth
        val hPad = if (w < 520.dp) 16.dp else 24.dp
        val cols = when { w < 520.dp -> 1; w < 780.dp -> 2; else -> 3 }
        Column(Modifier.fillMaxSize()) {
            W11PageHeader(state, pal, wide = w >= 840.dp, hPad = hPad, showMenuButton = showMenuButton, onMenu = onMenu)
            val body = Modifier.weight(1f).fillMaxWidth()
            when (state.activeTab) {
                MediaTab.RECENTS -> if (state.searchQuery.isBlank()) W11Home(state, pal, ctx, cols, hPad, body)
                    else W11TrackList(state, pal, ctx, cols, hPad, onPickSubtitle, body)
                MediaTab.VIDEOS -> W11VideoLibrary(state, pal, ctx, cols, hPad, body)
                MediaTab.PLAYLISTS -> W11Playlists(state, pal, ctx, cols, hPad, onPickSubtitle, body)
                MediaTab.MUSIC -> when (state.musicGroup) {
                    W11Group.SONGS -> W11TrackList(state, pal, ctx, cols, hPad, onPickSubtitle, body)
                    W11Group.ALBUMS -> W11GroupBrowser(state, pal, ctx, cols, hPad, onPickSubtitle, body, artists = false)
                    W11Group.ARTISTS -> W11GroupBrowser(state, pal, ctx, cols, hPad, onPickSubtitle, body, artists = true)
                }
                else -> W11TrackList(state, pal, ctx, cols, hPad, onPickSubtitle, body)
            }
        }
    }
}

@Composable
private fun W11PageHeader(state: PlayerState, pal: W11Pal, wide: Boolean, hPad: Dp, showMenuButton: Boolean, onMenu: () -> Unit) {
    val tab = state.activeTab
    val compactH = LocalCompactH.current
    val isMusic = tab == MediaTab.MUSIC || tab == MediaTab.OTHERS || tab == MediaTab.FOLDERS || tab == MediaTab.FAVORITES
    // Detail pages: an open playlist / album / artist replaces the title and shows a back arrow.
    val detail: String? = when {
        tab == MediaTab.PLAYLISTS -> state.openPlaylist?.name
        tab == MediaTab.MUSIC && state.musicGroup == W11Group.ALBUMS -> state.openAlbum
        tab == MediaTab.MUSIC && state.musicGroup == W11Group.ARTISTS -> state.openArtist
        else -> null
    }
    val title = detail ?: when (tab) {
        MediaTab.RECENTS -> ui("Home")
        MediaTab.VIDEOS -> ui("Video library")
        MediaTab.PLAYLIST -> ui("Play queue")
        MediaTab.PLAYLISTS -> ui("Playlists")
        else -> ui("Music library")
    }
    val labels = if (isMusic && detail == null) listOf(
        ui("Songs"), ui("Albums"), ui("Artists"),
        stringResource(R.string.media_tab_others), stringResource(R.string.folders), stringResource(R.string.faves)
    ) else emptyList()
    val selectedIdx = when (tab) {
        MediaTab.MUSIC -> state.musicGroup.ordinal
        MediaTab.OTHERS -> 3
        MediaTab.FOLDERS -> 4
        else -> 5
    }
    val onPivot: (Int) -> Unit = { i ->
        when (i) {
            0, 1, 2 -> {
                state.activeTab = MediaTab.MUSIC
                state.musicGroup = W11Group.entries[i]
                state.openAlbum = null; state.openArtist = null
            }
            3 -> state.activeTab = MediaTab.OTHERS
            4 -> state.activeTab = MediaTab.FOLDERS
            else -> state.activeTab = MediaTab.FAVORITES
        }
    }
    val onBack: () -> Unit = {
        if (tab == MediaTab.PLAYLISTS) state.openPlaylistId = null
        else if (state.musicGroup == W11Group.ALBUMS) state.openAlbum = null
        else state.openArtist = null
    }
    val inlinePivot = wide && labels.isNotEmpty()

    Column(Modifier.fillMaxWidth().padding(start = hPad, end = hPad, top = if (compactH) 6.dp else 18.dp, bottom = 4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (showMenuButton) { W11IconBtn(FI.Menu, pal.text, desc = ui("Menu")) { onMenu() }; Spacer(Modifier.width(4.dp)) }
            if (detail != null) { W11IconBtn(FI.Back, pal.text, desc = ui("Back")) { onBack() }; Spacer(Modifier.width(4.dp)) }
            Text(
                title, color = pal.text,
                fontSize = if (compactH) 22.sp else if (wide) 28.sp else 24.sp,
                fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = if (inlinePivot) Modifier else Modifier.weight(1f)
            )
            if (inlinePivot) {
                Spacer(Modifier.width(28.dp))
                W11Pivot(labels, selectedIdx, pal, Modifier.weight(1f, fill = false), onPivot)
                Spacer(Modifier.weight(1f))
            }
            if (showMenuButton) W11IconBtn(FI.Search, pal.textSec, desc = ui("Search")) { onMenu() }
        }
        if (!inlinePivot && labels.isNotEmpty()) W11Pivot(labels, selectedIdx, pal, Modifier.padding(top = 2.dp), onPivot)
    }
}

@Composable
private fun W11Pivot(labels: List<String>, selected: Int, pal: W11Pal, modifier: Modifier = Modifier, onSelect: (Int) -> Unit) {
    Row(modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
        labels.forEachIndexed { i, label ->
            val sel = i == selected
            Column(
                Modifier.clip(RoundedCornerShape(4.dp)).clickable { onSelect(i) }.padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(label, color = if (sel) pal.text else pal.textSec, fontSize = 16.sp, maxLines = 1)
                Spacer(Modifier.height(3.dp))
                Box(Modifier.width(16.dp).height(3.dp).clip(RoundedCornerShape(2.dp)).background(if (sel) FTV.Accent else Color.Transparent))
            }
        }
    }
}

@Composable
private fun W11ActionRow(state: PlayerState, pal: W11Pal, tracks: List<MediaTrack>, cols: Int, hPad: Dp, showSort: Boolean = true) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = hPad, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        W11Button(ui("Shuffle and play"), FI.Shuffle, pal, accent = true, enabled = tracks.isNotEmpty()) {
            state.isShuffle = true
            state.startPlayback(tracks, tracks.indices.random())
        }
        W11Button(if (cols == 1) null else ui("Add to queue"), FI.PlaylistAdd, pal, enabled = tracks.isNotEmpty()) {
            tracks.forEach { state.addToPlaylist(it) }
        }
        Spacer(Modifier.weight(1f))
        if (cols > 1) Text(pluralText(R.plurals.plural_items, tracks.size), color = pal.textTer, fontSize = 12.sp, maxLines = 1)
        if (showSort) W11SortButton(state, pal, compact = cols == 1)
    }
}

// ── Home: "Recent media" card grid ────────────────────────────────

@Composable
private fun W11Home(state: PlayerState, pal: W11Pal, ctx: Context, cols: Int, hPad: Dp, modifier: Modifier) {
    val recents = state.filteredTracks
    if (recents.isEmpty()) {
        W11Empty(
            pal, ui("Nothing played yet"), ui("Pick a song or video from your library to start."),
            modifier, loading = state.isLoading, mascot = true
        ) { W11Button(ui("Open Music library"), FI.MusicNote, pal, accent = true) { state.activeTab = MediaTab.MUSIC } }
        return
    }
    // Unfinished videos, newest first (from the recents list)
    val cont = recents.filter {
        it.isVideo && it.resumeMs >= 5_000L && (it.durationMs <= 0L || it.resumeMs < it.durationMs - 10_000L)
    }.take(10)
    LazyVerticalGrid(
        columns = GridCells.Adaptive(if (cols == 1) 128.dp else 156.dp),
        modifier = modifier,
        contentPadding = PaddingValues(start = hPad - 8.dp, end = hPad - 8.dp, top = 8.dp, bottom = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (cont.isNotEmpty()) {
            item(key = "cw_header", span = { GridItemSpan(maxLineSpan) }) {
                Text(ui("Continue watching"), color = pal.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 8.dp, top = 4.dp, bottom = 4.dp))
            }
            item(key = "cw_row", span = { GridItemSpan(maxLineSpan) }) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    itemsIndexed(cont, key = { _, t -> "cw_" + t.metaKey }) { i, t ->
                        W11MediaCard(
                            t, state.currentTrack?.metaKey == t.metaKey, state.isPlaying, ctx, pal, 16f / 9f,
                            progress = t.resumeFraction(),
                            modifier = Modifier.width(if (cols == 1) 200.dp else 240.dp)
                        ) { state.startPlayback(cont, i) }
                    }
                }
            }
        }
        item(key = "recent_header", span = { GridItemSpan(maxLineSpan) }) {
            Text(ui("Recent media"), color = pal.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 8.dp, top = 4.dp, bottom = 4.dp))
        }
        itemsIndexed(recents, key = { _, t -> "home_" + t.metaKey }) { i, t ->
            W11MediaCard(t, state.currentTrack?.metaKey == t.metaKey, state.isPlaying, ctx, pal, 1f) { state.startPlayback(recents, i) }
        }
    }
}

@Composable
private fun W11MediaCard(
    track: MediaTrack, active: Boolean, playing: Boolean, ctx: Context, pal: W11Pal,
    aspect: Float, progress: Float = 0f, modifier: Modifier = Modifier, onClick: () -> Unit
) {
    Column(
        modifier.clip(RoundedCornerShape(6.dp))
            .w11Tap(onClick = onClick, pressedFill = pal.cardStrong)
            .padding(8.dp)
    ) {
        Box(Modifier.fillMaxWidth().aspectRatio(aspect).clip(RoundedCornerShape(4.dp))) {
            W11ArtFill(track, ctx, pal, Modifier.fillMaxSize())
            if (active) {
                Box(
                    Modifier.align(Alignment.BottomStart).padding(6.dp).size(24.dp).background(FTV.Accent, CircleShape),
                    contentAlignment = Alignment.Center
                ) { Icon(if (playing) FI.Pause else FI.Play, null, tint = w11OnAccent(FTV.Accent), modifier = Modifier.size(12.dp)) }
            }
            if (track.isVideo && track.durationMs > 0) {
                Box(
                    Modifier.align(Alignment.BottomEnd).padding(6.dp).clip(RoundedCornerShape(3.dp))
                        .background(Color.Black.copy(alpha = 0.7f)).padding(horizontal = 5.dp, vertical = 1.dp)
                ) { Text(formatDuration(track.durationMs), color = Color.White, fontSize = 11.sp) }
            }
            if (progress > 0f) {
                Box(Modifier.align(Alignment.BottomStart).fillMaxWidth().height(3.dp).background(Color.Black.copy(alpha = 0.55f))) {
                    Box(Modifier.fillMaxWidth(progress).fillMaxHeight().background(FTV.Accent))
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(track.displayTitle, color = if (active) FTV.Accent else pal.text, fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(ui(track.displayArtist), color = pal.textTer, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

// ── Video library: 16:9 thumbnail grid ────────────────────────────

@Composable
private fun W11VideoLibrary(state: PlayerState, pal: W11Pal, ctx: Context, cols: Int, hPad: Dp, modifier: Modifier) {
    val videos = state.applySort(state.filteredTracks)
    Column(modifier) {
        W11ActionRow(state, pal, videos, cols, hPad)
        if (videos.isEmpty()) {
            W11Empty(pal, ui("No videos found"), ui("Videos on this device will show up here."), Modifier.weight(1f), loading = state.isLoading)
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(if (cols == 1) 150.dp else 210.dp),
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(start = hPad - 8.dp, end = hPad - 8.dp, top = 4.dp, bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                itemsIndexed(videos, key = { _, t -> "vid_" + t.metaKey }) { i, t ->
                    W11MediaCard(t, state.currentTrack?.metaKey == t.metaKey, state.isPlaying, ctx, pal, 16f / 9f, progress = t.resumeFraction()) { state.startPlayback(videos, i) }
                }
            }
        }
    }
}

// ── Songs / Others / Folders / Favorites / Play queue ─────────────

@Composable
private fun W11TrackList(
    state: PlayerState, pal: W11Pal, ctx: Context, cols: Int, hPad: Dp,
    onPickSubtitle: ((onPicked: (Uri) -> Unit) -> Unit)?, modifier: Modifier,
    overrideTracks: List<MediaTrack>? = null
) {
    val tab = state.activeTab
    val tracks = overrideTracks ?: state.applySort(state.filteredTracks)
    val query = state.searchQuery
    val queue = state.playlist.withIndex().filter { it.value.matches(query) }
    val empty = if (tab == MediaTab.PLAYLIST) queue.isEmpty() else tracks.isEmpty()
    Column(modifier) {
        if (tab == MediaTab.PLAYLIST) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = hPad, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                W11Button(ui("Clear"), FI.Delete, pal, enabled = state.playlist.isNotEmpty()) { state.clearQueue() }
                W11Button(ui("Save as a playlist"), FI.PlaylistAdd, pal, enabled = state.playlist.isNotEmpty()) {
                    val name = "Queue " + java.text.SimpleDateFormat("MMM d, HH:mm", java.util.Locale.getDefault()).format(java.util.Date())
                    val pl = state.createPlaylist(ctx, name)
                    state.playlist.forEach { state.addTrackToPlaylist(ctx, pl.id, it) }
                }
                Spacer(Modifier.weight(1f))
                Text(pluralText(R.plurals.plural_tracks, state.playlist.size), color = pal.textTer, fontSize = 12.sp, maxLines = 1)
            }
        } else {
            W11ActionRow(state, pal, tracks, cols, hPad, showSort = overrideTracks == null)
        }

        if (empty) {
            W11Empty(
                pal,
                if (query.isNotBlank()) ui("No results") else when (tab) {
                    MediaTab.PLAYLIST -> ui("Your play queue is empty")
                    MediaTab.FAVORITES -> ui("No favorites yet")
                    else -> ui("Nothing here yet")
                },
                if (query.isNotBlank()) ui("Try a different search.") else when (tab) {
                    MediaTab.PLAYLIST -> ui("Add songs or videos from your library.")
                    MediaTab.FAVORITES -> ui("Mark tracks as favorite from the … menu.")
                    else -> ui("Media on this device will show up here.")
                },
                Modifier.weight(1f), loading = state.isLoading
            )
        } else {
            LazyColumn(
                Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(start = hPad - 6.dp, end = hPad - 6.dp, top = 4.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                when (tab) {
                    MediaTab.PLAYLIST -> itemsIndexed(queue, key = { _, e -> "${e.index}_${e.value.metaKey}" }) { _, (idx, t) ->
                        W11TrackRow(
                            t, state, ctx, pal, cols, state.currentIndex == idx,
                            { state.playTrackAt(idx); state.afterPlay(t) }, onPickSubtitle,
                            onRemove = { state.removeFromPlaylist(idx) },
                            onMoveUp = if (query.isBlank() && idx > 0) { { state.moveInPlaylist(idx, idx - 1) } } else null,
                            onMoveDown = if (query.isBlank() && idx < state.playlist.size - 1) { { state.moveInPlaylist(idx, idx + 1) } } else null,
                            showMove = query.isBlank()
                        )
                    }
                    MediaTab.FOLDERS -> state.folderGroups.forEach { (path, group) ->
                        val shown = state.applySort(group.filter { it.matches(query) })
                        if (shown.isNotEmpty()) {
                            item(key = "folder_$path") {
                                W11SectionHeader(File(path).name.ifBlank { path }, shown.size, pal) { state.startPlayback(shown, 0) }
                            }
                            itemsIndexed(shown, key = { _, t -> t.metaKey }) { idx, t ->
                                W11TrackRow(
                                    t, state, ctx, pal, cols, state.currentTrack?.metaKey == t.metaKey,
                                    { state.startPlayback(shown, idx) }, onPickSubtitle
                                )
                            }
                        }
                    }
                    else -> itemsIndexed(tracks, key = { _, t -> t.metaKey }) { idx, t ->
                        W11TrackRow(
                            t, state, ctx, pal, cols, state.currentTrack?.metaKey == t.metaKey,
                            { state.startPlayback(tracks, idx) }, onPickSubtitle
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun W11SectionHeader(name: String, count: Int, pal: W11Pal, onPlayAll: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(start = 8.dp, end = 4.dp, top = 12.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(name, color = pal.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(pluralText(R.plurals.plural_tracks, count), color = pal.textTer, fontSize = 12.sp)
        }
        W11IconBtn(FI.Play, FTV.Accent, size = 36.dp, iconSize = 16.dp) { onPlayAll() }
    }
}

@Composable
private fun W11TrackRow(
    track: MediaTrack, state: PlayerState, ctx: Context, pal: W11Pal, cols: Int,
    active: Boolean, onPlay: () -> Unit,
    onPickSubtitle: ((onPicked: (Uri) -> Unit) -> Unit)?,
    modifier: Modifier = Modifier,
    onRemove: (() -> Unit)? = null, removeLabel: String = "Remove from queue",
    onMoveUp: (() -> Unit)? = null, onMoveDown: (() -> Unit)? = null, showMove: Boolean = false
) {
    var menu by remember { mutableStateOf(false) }
    val accent = FTV.Accent
    val compactH = LocalCompactH.current
    val thumb = if (compactH || cols > 1) 36.dp else 44.dp
    val titleColor = if (active) accent else pal.text

    Row(
        modifier.fillMaxWidth().heightIn(min = if (compactH) 44.dp else 52.dp)
            .clip(RoundedCornerShape(4.dp))
            .w11Tap(onClick = onPlay, onLongPress = { menu = true }, pressedFill = pal.cardStrong, baseFill = if (active) pal.card else Color.Transparent)
            .padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Windows shows an orange equalizer on the current row.
        Box(Modifier.width(if (cols == 1) 18.dp else 26.dp), contentAlignment = Alignment.Center) {
            if (active) {
                if (state.isPlaying) AnimatedEqualizer(accent)
                else Icon(FI.MusicNoteFilled, null, tint = accent, modifier = Modifier.size(14.dp))
            }
        }
        W11Art(track, ctx, thumb, pal)
        Spacer(Modifier.width(12.dp))
        if (cols == 1) {
            Column(Modifier.weight(1f)) {
                Text(track.displayTitle, color = titleColor, fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    ui(track.displayArtist) + (if (track.durationMs > 0) "  ·  " + formatDuration(track.durationMs) else ""),
                    color = pal.textTer, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis
                )
            }
        } else {
            Text(track.displayTitle, color = titleColor, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(3f))
            Text(ui(track.displayArtist), color = pal.textSec, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(2f).padding(start = 12.dp))
            if (cols >= 3) Text(ui(track.displayAlbum), color = pal.textSec, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(2f).padding(start = 12.dp))
            Text(formatDuration(track.durationMs), color = pal.textTer, fontSize = 13.sp, textAlign = TextAlign.End, maxLines = 1, modifier = Modifier.width(64.dp))
        }
        if (track.isFavorite) Icon(FI.Star, null, tint = FTV.Gold, modifier = Modifier.padding(start = 6.dp).size(12.dp))
        if (showMove) {
            Column(Modifier.padding(start = 4.dp)) {
                if (onMoveUp != null) Icon(FI.KeyboardArrowUp, null, tint = pal.textSec, modifier = Modifier.size(18.dp).clickable { onMoveUp() })
                if (onMoveDown != null) Icon(FI.KeyboardArrowDown, null, tint = pal.textSec, modifier = Modifier.size(18.dp).clickable { onMoveDown() })
            }
        }
        Box {
            W11IconBtn(FI.MoreVert, pal.textSec, size = 36.dp, iconSize = 16.dp) { menu = true }
            W11TrackMenu(menu, { menu = false }, track, state, ctx, pal, onPlay, onRemove, removeLabel, onPickSubtitle)
        }
    }
}

@Composable
private fun W11TrackMenu(
    expanded: Boolean, onDismiss: () -> Unit,
    track: MediaTrack, state: PlayerState, ctx: Context, pal: W11Pal,
    onPlay: () -> Unit, onRemove: (() -> Unit)?, removeLabel: String,
    onPickSubtitle: ((onPicked: (Uri) -> Unit) -> Unit)?
) {
    val scope = rememberCoroutineScope()
    BluebirdDropdownMenu(expanded = expanded, onDismissRequest = onDismiss, modifier = fluentMenuModifier(pal.dark)) {
        val items = buildList<Triple<ImageVector, String, () -> Unit>> {
            add(Triple(FI.Play, "Play now", onPlay))
            add(Triple(FI.PlaylistAdd, "Add to queue", { state.addToPlaylist(track) }))
            add(Triple(FI.QueuePlayNext, "Play next", { state.playNext(track) }))
            if (track.isVideo && track.resumeMs >= 5_000L)
                add(Triple(FI.Replay10, "Play from beginning", { state.playQueue(listOf(track), 0, 0L); state.nowPlayingOpen = true }))
            if (onRemove != null) add(Triple(FI.Remove, removeLabel, onRemove))
            add(Triple(FI.LibraryAdd, "Add to playlist…", { state.showAddToPlaylist = track }))
            add(Triple(
                if (track.isFavorite) FI.StarBorder else FI.Star,
                if (track.isFavorite) "Unfavorite" else "Favorite",
                { track.isFavorite = !track.isFavorite; scope.launch(Dispatchers.IO) { saveTrackMeta(ctx, track) } }
            ))
            add(Triple(FI.Edit, "Edit tags", { state.showTagEditor = track }))
            add(Triple(FI.Share, "Share", { shareTrack(ctx, track) }))
            if (track.isVideo && onPickSubtitle != null) add(Triple(FI.Subtitles, "Load subtitles…", { pickSubtitleFor(track, onPickSubtitle, state) }))
        }
        items.forEach { (icon, label, action) ->
            W11MenuRow(icon, ui(label), pal) { action(); onDismiss() }
        }
    }
}

// ── Playlists ─────────────────────────────────────────────────────

@Composable
private fun W11Playlists(
    state: PlayerState, pal: W11Pal, ctx: Context, cols: Int, hPad: Dp,
    onPickSubtitle: ((onPicked: (Uri) -> Unit) -> Unit)?, modifier: Modifier
) {
    val openPl = state.openPlaylist
    Column(modifier) {
        if (openPl == null) {
            Row(Modifier.fillMaxWidth().padding(horizontal = hPad, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                W11Button(stringResource(R.string.media_new_playlist), FI.Add, pal, accent = true) { state.showNewPlaylistDialog = true }
            }
            if (state.userPlaylists.isEmpty()) {
                W11Empty(pal, stringResource(R.string.no_playlists_yet), stringResource(R.string.tap_new_to_create_one), Modifier.weight(1f))
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(if (cols == 1) 140.dp else 168.dp),
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(start = hPad - 8.dp, end = hPad - 8.dp, top = 4.dp, bottom = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(state.userPlaylists.filter { it.name.contains(state.searchQuery.trim(), true) }, key = { it.id }) { pl -> W11PlaylistCard(pl, state, ctx, pal) }
                }
            }
        } else {
            val allInPlaylist = state.openPlaylistTracks
            val plTracks = allInPlaylist.filter { it.matches(state.searchQuery) }
            Row(
                Modifier.fillMaxWidth().padding(horizontal = hPad, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                W11Button(stringResource(R.string.play), FI.Play, pal, accent = true, enabled = plTracks.isNotEmpty()) { state.playPlaylist(openPl.id) }
                W11Button(stringResource(R.string.add_tracks), FI.Add, pal) { state.activeTab = MediaTab.MUSIC }
                Spacer(Modifier.weight(1f))
                Text(pluralText(R.plurals.plural_tracks, plTracks.size), color = pal.textTer, fontSize = 12.sp, maxLines = 1)
            }
            if (plTracks.isEmpty()) {
                W11Empty(pal, stringResource(R.string.this_playlist_is_empty), stringResource(R.string.long_press_or_use_on_any_track_to_add), Modifier.weight(1f))
            } else {
                LazyColumn(
                    Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(start = hPad - 6.dp, end = hPad - 6.dp, top = 4.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    itemsIndexed(plTracks, key = { _, t -> "${openPl.id}_${t.metaKey}" }) { idx, t ->
                        W11TrackRow(
                            t, state, ctx, pal, cols, state.currentTrack?.metaKey == t.metaKey,
                            { state.playPlaylist(openPl.id, allInPlaylist.indexOf(t)); state.afterPlay(t) }, onPickSubtitle,
                            onRemove = { state.removeTrackFromPlaylist(ctx, openPl.id, t) },
                            removeLabel = stringResource(R.string.remove_from_playlist)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun W11PlaylistCard(pl: BBPlaylist, state: PlayerState, ctx: Context, pal: W11Pal) {
    var menu by remember(pl.id) { mutableStateOf(false) }
    Column(
        Modifier.clip(RoundedCornerShape(6.dp))
            .w11Tap(onClick = { state.openPlaylistId = pl.id }, onLongPress = { menu = true }, pressedFill = pal.cardStrong)
            .padding(8.dp)
    ) {
        Box(
            Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(4.dp)).background(FTV.Accent.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) { Icon(FI.PlaylistPlay, null, tint = FTV.Accent, modifier = Modifier.size(40.dp)) }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(pl.name, color = pal.text, fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(pluralText(R.plurals.plural_tracks, pl.trackKeys.size), color = pal.textTer, fontSize = 12.sp)
            }
            Box {
                W11IconBtn(FI.MoreVert, pal.textSec, size = 32.dp, iconSize = 16.dp) { menu = true }
                BluebirdDropdownMenu(expanded = menu, onDismissRequest = { menu = false }, modifier = fluentMenuModifier(pal.dark)) {
                    W11MenuRow(FI.Play, stringResource(R.string.play), pal) { state.playPlaylist(pl.id); menu = false }
                    W11MenuRow(FI.Edit, stringResource(R.string.rename), pal) { state.editingPlaylistId = pl.id; menu = false }
                    W11MenuRow(FI.Delete, stringResource(R.string.delete), pal) { state.deletePlaylist(ctx, pl.id); menu = false }
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────
// Now Playing page
// ─────────────────────────────────────────────────────────────────

@Composable
private fun W11NowPlaying(
    state: PlayerState, pal: W11Pal, ctx: Context,
    onPickSubtitle: ((onPicked: (Uri) -> Unit) -> Unit)?
) {
    val track = state.currentTrack ?: return
    val compactH = LocalCompactH.current

    if (track.isVideo) {
        // Video: fills the window; top row + playback bar overlay it and fade out after 4s of
        // inactivity while playing (tap the picture to bring them back). Always shown when paused.
        val dark = W11Dark
        LaunchedEffect(track.metaKey) { state.showControls = true }
        LaunchedEffect(state.isPlaying, state.showControls, state.controlsPing) {
            if (!state.isPlaying) state.showControls = true
            else if (state.showControls) { delay(4000); state.showControls = false }
        }
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            VideoPlayerArea(state, track, dark.text, dark.textTer, ctx)
            AnimatedVisibility(
                visible = state.showControls,
                modifier = Modifier.align(Alignment.TopCenter),
                enter = fadeIn(tween(150)), exit = fadeOut(tween(250))
            ) {
                Row(
                    Modifier.fillMaxWidth().w11Ping(state)
                        .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.8f), Color.Transparent)))
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    W11IconBtn(FI.Back, Color.White, desc = ui("Back")) { state.nowPlayingOpen = false }
                    Text(track.displayTitle, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 4.dp).weight(1f))
                }
            }
            AnimatedVisibility(
                visible = state.showControls,
                modifier = Modifier.align(Alignment.BottomCenter),
                enter = fadeIn(tween(150)), exit = fadeOut(tween(250))
            ) {
                W11PlaybackBar(state, dark, ctx, onPickSubtitle, nowPlaying = true, overlay = true, modifier = Modifier.w11Ping(state))
            }
        }
        return
    }

    Column(Modifier.fillMaxSize().background(pal.page)) {
        Row(
            Modifier.fillMaxWidth().height(if (compactH) 40.dp else 48.dp).padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            W11IconBtn(FI.Back, pal.text, desc = ui("Back")) { state.nowPlayingOpen = false }
            Icon(FI.PlayCircle, null, tint = FTV.Accent, modifier = Modifier.padding(start = 4.dp).size(16.dp))
            Text(stringResource(R.string.films_tv), color = pal.text, fontSize = 12.sp, modifier = Modifier.padding(start = 8.dp))
        }
        Box(Modifier.weight(1f).fillMaxWidth()) { W11AudioStage(state, track, pal, ctx) }
        W11PlaybackBar(state, pal, ctx, onPickSubtitle, nowPlaying = true)
    }
}

@Composable
private fun W11AudioStage(state: PlayerState, track: MediaTrack, pal: W11Pal, ctx: Context) {
    val accent = FTV.Accent
    // Backdrop takes its colour from the album art (falls back to the theme accent).
    var tint by remember(track.metaKey) { mutableStateOf(accent) }
    val minimized = LocalWindowRuntime.current.isMinimized
    LaunchedEffect(track.artworkUri, minimized) {
        if (minimized) return@LaunchedEffect
        val uri = track.artworkUri
        if (uri == null) { tint = accent; return@LaunchedEffect }
        try {
            val request = ImageRequest.Builder(ctx).data(uri).allowHardware(false).build()
            val result = ctx.imageLoader.execute(request)
            if (result is SuccessResult) {
                val bitmap = (result.drawable as? android.graphics.drawable.BitmapDrawable)?.bitmap
                if (bitmap != null) {
                    val rgb = withContext(Dispatchers.Default) {
                        val palette = Palette.from(bitmap).generate()
                        (palette.vibrantSwatch ?: palette.mutedSwatch ?: palette.dominantSwatch)?.rgb
                    }
                    if (rgb != null) { tint = Color(rgb); return@LaunchedEffect }
                }
            }
        } catch (_: Exception) { /* keep the theme accent */ }
        tint = accent
    }
    val tintAnim by animateColorAsState(tint, tween(600), label = "w11Tint")
    BoxWithConstraints(
        Modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(tintAnim.copy(alpha = if (pal.dark) 0.34f else 0.18f), Color.Transparent))
        )
    ) {
        val wide = maxWidth >= 620.dp && maxHeight >= 260.dp
        val art = if (wide) minOf(maxHeight - 48.dp, 280.dp).coerceAtLeast(120.dp)
                  else minOf(minOf(maxWidth - 48.dp, maxHeight - 110.dp), 280.dp).coerceAtLeast(96.dp)
        val artBox: @Composable () -> Unit = {
            Box(
                Modifier.size(art).clip(RoundedCornerShape(8.dp))
                    .background(if (pal.dark) Color(0xFF2B2B2B) else Color(0xFFE4E4E4)),
                contentAlignment = Alignment.Center
            ) {
                Icon(FI.MusicNote, null, tint = pal.textSec, modifier = Modifier.size(art * 0.4f))
                CoverImage(track, Modifier.fillMaxSize())
            }
        }
        val next = state.playlist.getOrNull(state.currentIndex + 1)
        if (wide) {
            Row(
                Modifier.align(Alignment.Center).padding(horizontal = 32.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(32.dp)
            ) {
                artBox()
                Column(Modifier.weight(1f, fill = false), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(track.displayTitle, color = pal.text, fontSize = 28.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(ui(track.displayArtist), color = pal.textSec, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(ui(track.displayAlbum), color = pal.textTer, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (next != null) Text(stringResource(R.string.up_next, next.displayTitle), color = pal.textTer, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 10.dp))
                }
            }
        } else {
            Column(
                Modifier.align(Alignment.Center).padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                artBox()
                Spacer(Modifier.height(10.dp))
                Text(track.displayTitle, color = pal.text, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
                Text(ui(track.displayArtist), color = pal.textSec, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────
// Fullscreen video — same gestures as before, Windows 11 controls on top
// ─────────────────────────────────────────────────────────────────

@OptIn(UnstableApi::class)
@Composable
private fun W11FullscreenVideo(
    state: PlayerState,
    onPickSubtitle: ((onPicked: (Uri) -> Unit) -> Unit)?,
    ctx: Context
) {
    Box(
        Modifier.fillMaxSize().background(Color.Black)
            .pointerInput(Unit) {
                var dragX = 0f; var dragY = 0f; var startX = 0f
                detectDragGestures(
                    onDragStart = { offset -> dragX = 0f; dragY = 0f; startX = offset.x },
                    onDrag      = { _, d -> dragX += d.x; dragY += d.y },
                    onDragEnd   = {
                        if (abs(dragX) > abs(dragY) && abs(dragX) > 20f) {
                            val seekMs = (dragX / 8f * 1000).toLong()
                            val newPos = (state.positionMs + seekMs).coerceIn(0L, state.durationMs)
                            state.seekTo(newPos); state.positionMs = newPos
                        } else if (abs(dragY) > 20f) {
                            if (startX > size.width / 2) {
                                state.volume = (state.volume + (-dragY / 300f)).coerceIn(0f, 1f)
                            } else {
                                val current = (ctx as? Activity)?.window?.attributes?.screenBrightness
                                    ?.takeIf { it in 0f..1f } ?: 0.5f
                                setWindowBrightness(ctx, current + (-dragY / 600f))
                            }
                        }
                    }
                )
            }
            .pointerInput(Unit) { detectTapGestures(onTap = { state.showControls = !state.showControls }) }
    ) {
        state.currentTrack?.let { VideoPoster(it, ctx, Modifier.fillMaxSize()) }
        VideoSurface(state.controller, state.aspectRatio, Modifier.fillMaxSize())

        if (state.isBuffering) CircularProgressIndicator(color = FTV.Accent, modifier = Modifier.align(Alignment.Center))

        AnimatedVisibility(state.showControls, enter = fadeIn(), exit = fadeOut()) {
            Box(Modifier.fillMaxSize()) {
                Row(
                    Modifier.fillMaxWidth()
                        .background(Brush.verticalGradient(listOf(Color.Black.copy(0.85f), Color.Transparent)))
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    W11IconBtn(FI.Back, Color.White) { state.isFullscreen = false }
                    Spacer(Modifier.width(4.dp))
                    Text(state.currentTrack?.displayTitle ?: "", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    AspectRatioChip(state, Color.White.copy(0.7f))
                    Spacer(Modifier.width(8.dp))
                    SpeedChip(state, Color.White.copy(0.7f), Color.White)
                    Spacer(Modifier.width(8.dp))
                    SleepTimerChip(state, Color.White.copy(0.7f))
                }
                W11PlaybackBar(
                    state, W11Dark, ctx, onPickSubtitle, nowPlaying = true, overlay = true,
                    modifier = Modifier.align(Alignment.BottomCenter).w11Ping(state)
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────
// Playback bar — the heart of the Windows 11 look
//   seek row: elapsed ─────●────────── remaining
//   controls: [art + title]   ⇄ ⏮ ⟲10 (▶) 30⟳ ⏭ ⟳   [🔊 ⤢ …]
// ─────────────────────────────────────────────────────────────────

@Composable
private fun W11PlaybackBar(
    state: PlayerState, pal: W11Pal, ctx: Context,
    onPickSubtitle: ((onPicked: (Uri) -> Unit) -> Unit)?,
    nowPlaying: Boolean,
    modifier: Modifier = Modifier,
    overlay: Boolean = false
) {
    val track = state.currentTrack ?: return
    val accent = FTV.Accent
    val compactH = LocalCompactH.current
    var seekPreview by remember { mutableStateOf<Float?>(null) }
    val progress = seekPreview
        ?: if (state.durationMs > 0) (state.positionMs.toFloat() / state.durationMs).coerceIn(0f, 1f) else 0f
    val elapsedMs = (progress * state.durationMs).toLong()
    val remainingMs = (state.durationMs - elapsedMs).coerceAtLeast(0L)

    Column(
        modifier.fillMaxWidth().then(
            if (overlay) Modifier.background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.88f))))
            else Modifier.background(pal.bar)
        )
    ) {
        if (!overlay) Divider(color = pal.stroke)

        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(top = if (compactH) 2.dp else 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(w11Clock(elapsedMs), color = pal.textSec, fontSize = 12.sp, maxLines = 1)
            W11Slider(
                progress, accent, pal, Modifier.weight(1f).padding(horizontal = 8.dp),
                onPreview = { seekPreview = it },
                onCommit = { frac ->
                    val ms = (frac * state.durationMs).toLong()
                    state.seekTo(ms); state.positionMs = ms; seekPreview = null
                }
            )
            Text(w11Clock(remainingMs), color = pal.textSec, fontSize = 12.sp, maxLines = 1)
        }

        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val full = maxWidth >= 760.dp
            val mid = maxWidth >= 520.dp
            val inlineVolume = maxWidth >= 1000.dp
            val artSize = when { compactH -> 40.dp; full -> 56.dp; else -> 48.dp }
            val seekBy: (Long) -> Unit = { delta ->
                val np = (state.positionMs + delta).coerceIn(0L, state.durationMs.coerceAtLeast(0L))
                state.seekTo(np); state.positionMs = np
            }
            val expandIcon = if ((nowPlaying && !track.isVideo) || state.isFullscreen) FI.FullscreenExit else FI.Fullscreen
            val onExpand: () -> Unit = {
                when {
                    state.isFullscreen -> state.isFullscreen = false
                    !nowPlaying -> state.nowPlayingOpen = true
                    track.isVideo -> state.isFullscreen = true
                    else -> state.nowPlayingOpen = false
                }
            }

            Row(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp).padding(top = 2.dp, bottom = if (compactH) 4.dp else 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // LEFT — art + title (tap opens Now Playing)
                Row(
                    Modifier.weight(1f).clip(RoundedCornerShape(4.dp)).clickable(enabled = !nowPlaying) { state.nowPlayingOpen = true },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    W11Art(track, ctx, artSize, pal)
                    Column(Modifier.weight(1f, fill = false)) {
                        Text(track.displayTitle, color = pal.text, fontSize = if (full) 16.sp else 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (track.displayArtist != "Unknown Artist")
                            Text(ui(track.displayArtist), color = pal.textSec, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }

                // CENTER — transport
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (mid) W11IconBtn(FI.Shuffle, if (state.isShuffle) accent else pal.textSec, desc = ui("Shuffle")) { state.isShuffle = !state.isShuffle }
                    W11IconBtn(FI.SkipPrevious, pal.text, desc = ui("Previous")) { state.skipPrev() }
                    if (mid && nowPlaying) W11SeekSkipBtn(false, 10, pal) { seekBy(-10_000L) }
                    W11PlayButton(state, pal, if (compactH) 40.dp else 44.dp)
                    if (mid && nowPlaying) W11SeekSkipBtn(true, 30, pal) { seekBy(30_000L) }
                    W11IconBtn(FI.SkipNext, pal.text, desc = ui("Next")) { state.skipNext() }
                    if (mid) W11IconBtn(
                        if (state.repeatMode == RepeatMode.REPEAT_ONE) FI.RepeatOne else FI.Repeat,
                        if (state.repeatMode != RepeatMode.OFF) accent else pal.textSec,
                        desc = ui("Repeat")
                    ) { state.repeatMode = RepeatMode.entries[(state.repeatMode.ordinal + 1) % RepeatMode.entries.size] }
                }

                // RIGHT — captions · volume · expand · more
                Row(
                    if (full) Modifier.weight(1f) else Modifier,
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (full && nowPlaying && track.isVideo)
                        W11IconBtn(FI.Subtitles, pal.text, enabled = onPickSubtitle != null) { pickSubtitleFor(track, onPickSubtitle, state) }
                    if (full) {
                        W11VolumeButton(state, pal, inlineSlider = inlineVolume)
                        W11IconBtn(expandIcon, pal.text, desc = ui("Full screen")) { onExpand() }
                    }
                    W11MoreButton(
                        state, track, pal, ctx, onPickSubtitle,
                        showShuffleRepeat = !mid, showVolume = !full,
                        onExpand = if (full) null else onExpand, expandIcon = expandIcon
                    )
                }
            }
        }
    }
}

@Composable
private fun W11VolumeButton(state: PlayerState, pal: W11Pal, inlineSlider: Boolean) {
    var volOpen by remember { mutableStateOf(false) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box {
            W11IconBtn(w11VolIcon(state), pal.text, desc = ui("Volume")) {
                if (inlineSlider) { state.isMuted = !state.isMuted }
                if (!inlineSlider) { volOpen = true }
            }
            BluebirdDropdownMenu(expanded = volOpen, onDismissRequest = { volOpen = false }, modifier = fluentMenuModifier(pal.dark)) {
                W11VolumeRow(state, pal)
            }
        }
        if (inlineSlider) {
            W11Slider(
                if (state.isMuted) 0f else state.volume, FTV.Accent, pal, Modifier.width(110.dp),
                onPreview = { state.volume = it; state.isMuted = false },
                onCommit = { state.volume = it; state.isMuted = false }
            )
        }
    }
}

@Composable
private fun W11VolumeRow(state: PlayerState, pal: W11Pal) {
    val shown = if (state.isMuted) 0f else state.volume
    Row(Modifier.width(240.dp).padding(horizontal = 10.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        W11IconBtn(w11VolIcon(state), pal.text, size = 36.dp) { state.isMuted = !state.isMuted }
        W11Slider(
            shown, FTV.Accent, pal, Modifier.weight(1f),
            onPreview = { state.volume = it; state.isMuted = false },
            onCommit = { state.volume = it; state.isMuted = false }
        )
        Text("${(shown * 100).roundToInt()}", color = pal.textSec, fontSize = 13.sp, textAlign = TextAlign.End, maxLines = 1, modifier = Modifier.width(32.dp))
    }
}

@Composable
private fun W11MoreButton(
    state: PlayerState, track: MediaTrack, pal: W11Pal, ctx: Context,
    onPickSubtitle: ((onPicked: (Uri) -> Unit) -> Unit)?,
    showShuffleRepeat: Boolean, showVolume: Boolean,
    onExpand: (() -> Unit)?, expandIcon: ImageVector
) {
    var moreOpen by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    Box {
        W11IconBtn(FI.MoreVert, pal.text, rotation = 90f, desc = ui("More options")) { moreOpen = true }
        BluebirdDropdownMenu(expanded = moreOpen, onDismissRequest = { moreOpen = false }, modifier = fluentMenuModifier(pal.dark)) {
            if (showShuffleRepeat) {
                W11MenuRow(FI.Shuffle, ui("Shuffle"), pal, checked = state.isShuffle) { state.isShuffle = !state.isShuffle }
                W11MenuRow(
                    if (state.repeatMode == RepeatMode.REPEAT_ONE) FI.RepeatOne else FI.Repeat,
                    ui(when (state.repeatMode) { RepeatMode.OFF -> "Repeat: Off"; RepeatMode.REPEAT_ALL -> "Repeat: All"; RepeatMode.REPEAT_ONE -> "Repeat: One" }),
                    pal, checked = state.repeatMode != RepeatMode.OFF
                ) { state.repeatMode = RepeatMode.entries[(state.repeatMode.ordinal + 1) % RepeatMode.entries.size] }
            }
            if (showVolume) W11VolumeRow(state, pal)
            if (onExpand != null) {
                W11MenuRow(expandIcon, ui(if (expandIcon == FI.Fullscreen) "Full screen" else "Back"), pal) { moreOpen = false; onExpand() }
            }
            if (showShuffleRepeat || showVolume || onExpand != null) Divider(color = pal.stroke)
            W11MenuRow(FI.Timer, ui("Playback speed & sleep timer"), pal) { moreOpen = false; state.showMoreControls = true }
            W11MenuRow(FI.Tune, ui("Equalizer"), pal) { moreOpen = false; state.showEqualizer = true }
            if (track.isVideo && onPickSubtitle != null)
                W11MenuRow(FI.Subtitles, ui("Load subtitles…"), pal) { moreOpen = false; pickSubtitleFor(track, onPickSubtitle, state) }
            Divider(color = pal.stroke)
            W11MenuRow(if (track.isFavorite) FI.Star else FI.StarBorder, ui(if (track.isFavorite) "Unfavorite" else "Favorite"), pal, checked = track.isFavorite) {
                track.isFavorite = !track.isFavorite
                scope.launch(Dispatchers.IO) { saveTrackMeta(ctx, track) }
                moreOpen = false
            }
            W11MenuRow(FI.Edit, ui("Edit info"), pal) { moreOpen = false; state.showTagEditor = track }
            W11MenuRow(FI.Share, ui("Share"), pal) { moreOpen = false; shareTrack(ctx, track) }
            Divider(color = pal.stroke)
            W11MenuRow(FI.Settings, stringResource(R.string.media_settings), pal) { moreOpen = false; state.showSettings = true }
        }
    }
}

// ─────────────────────────────────────────────────────────────────
// Equalizer flyout (Windows 11 layout on your 5-band service)
// Presets + free sliders. If you later add a 9-band service command,
// extend EQ_BANDS and eqGains' size — the UI is already generic.
// ─────────────────────────────────────────────────────────────────

private val EQ_BANDS = listOf("60 Hz", "230 Hz", "910 Hz", "3.6 kHz", "14 kHz")
private const val EQ_RANGE_MB = 1200   // ±12 dB, in millibels

@Composable
private fun W11EqualizerFlyout(state: PlayerState, pal: W11Pal, onDismiss: () -> Unit) {
    val accent = FTV.Accent
    var linked by remember { mutableStateOf(true) }
    var presetMenu by remember { mutableStateOf(false) }
    val current = EqPreset.entries.firstOrNull { it.gains.contentEquals(state.eqGains) }
    val shape = RoundedCornerShape(8.dp)
    val sliderH = 150.dp

    Column(
        Modifier.widthIn(max = 400.dp).fillMaxWidth(0.94f)
            .shadow(24.dp, shape, ambientColor = Color.Black.copy(0.4f), spotColor = Color.Black.copy(0.4f))
            .clip(shape)
            .background(if (pal.dark) FTV.Surface else FTV.LSurface)
            .border(1.dp, pal.stroke, shape)
            .clickable(enabled = false) {}
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(ui("Equalizer"), color = pal.text, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Text(if (state.eqEnabled) ui("On") else ui("Off"), color = pal.textSec, fontSize = 14.sp)
            Spacer(Modifier.width(8.dp))
            Switch(
                checked = state.eqEnabled, onCheckedChange = { state.setEqEnabled(it) },
                colors = SwitchDefaults.colors(checkedThumbColor = w11OnAccent(accent), checkedTrackColor = accent)
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(ui("Preset"), color = pal.textSec, fontSize = 14.sp)
            Box {
                Row(
                    Modifier.clip(RoundedCornerShape(4.dp)).background(pal.cardStrong)
                        .border(1.dp, pal.stroke, RoundedCornerShape(4.dp))
                        .clickable { presetMenu = true }
                        .height(34.dp).widthIn(min = 120.dp).padding(start = 12.dp, end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(ui(current?.label ?: "Custom"), color = pal.text, fontSize = 14.sp, maxLines = 1)
                    Spacer(Modifier.width(8.dp))
                    Icon(FI.KeyboardArrowDown, null, tint = pal.textSec, modifier = Modifier.size(16.dp))
                }
                BluebirdDropdownMenu(expanded = presetMenu, onDismissRequest = { presetMenu = false }, modifier = fluentMenuModifier(pal.dark)) {
                    EqPreset.entries.forEach { p ->
                        DropdownMenuItem(
                            text = { Text(ui(p.label), color = pal.text, fontSize = 14.sp) },
                            onClick = { state.applyEqPreset(p); presetMenu = false },
                            trailingIcon = if (p == current) { { Icon(FI.Check, null, tint = accent, modifier = Modifier.size(16.dp)) } } else null
                        )
                    }
                }
            }
        }

        Row(Modifier.fillMaxWidth().alpha(if (state.eqEnabled) 1f else 0.45f), verticalAlignment = Alignment.Top) {
            Column(
                Modifier.height(sliderH).padding(end = 8.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                listOf("+12 dB", "+6 dB", "0 dB", "−6 dB", "−12 dB").forEach { Text(it, color = pal.textTer, fontSize = 11.sp, maxLines = 1) }
            }
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.SpaceEvenly) {
                EQ_BANDS.forEachIndexed { i, label ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        W11VSlider(state.eqGains.getOrElse(i) { 0 }, state.eqEnabled, pal, Modifier.height(sliderH)) { new ->
                            val cur = state.eqGains
                            val out = cur.copyOf()
                            val v = new.coerceIn(-EQ_RANGE_MB, EQ_RANGE_MB)
                            val delta = v - cur[i]
                            out[i] = v
                            if (linked) listOf(i - 1, i + 1).forEach { j ->
                                if (j in out.indices) out[j] = (out[j] + delta / 2).coerceIn(-EQ_RANGE_MB, EQ_RANGE_MB)
                            }
                            state.setEqGains(out)
                        }
                        Text(label, color = pal.textSec, fontSize = 11.sp, maxLines = 1)
                    }
                }
            }
        }

        Row(
            Modifier.clip(RoundedCornerShape(4.dp)).clickable { linked = !linked }.padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                Modifier.size(18.dp).clip(RoundedCornerShape(4.dp))
                    .background(if (linked) accent else Color.Transparent)
                    .border(1.dp, if (linked) accent else pal.textTer, RoundedCornerShape(4.dp)),
                contentAlignment = Alignment.Center
            ) { if (linked) Icon(FI.Check, null, tint = w11OnAccent(accent), modifier = Modifier.size(13.dp)) }
            Text(ui("Move nearby sliders together"), color = pal.text, fontSize = 14.sp)
        }

        W11Button(ui("Close"), null, pal, modifier = Modifier.fillMaxWidth(), onClick = onDismiss)
    }
}

@Composable
private fun W11VSlider(valueMb: Int, enabled: Boolean, pal: W11Pal, modifier: Modifier = Modifier, onChange: (Int) -> Unit) {
    var heightPx by remember { mutableStateOf(0) }
    var dragging by remember { mutableStateOf(false) }
    val thumbPx = with(LocalDensity.current) { 16.dp.toPx() }
    val currentChange by rememberUpdatedState(onChange)
    val accent = FTV.Accent
    val toMb: (Float) -> Int = { y ->
        val f = ((y - thumbPx / 2f) / (heightPx - thumbPx).coerceAtLeast(1f)).coerceIn(0f, 1f)
        (((0.5f - f) * 2f * EQ_RANGE_MB) / 50f).roundToInt() * 50   // snap to 0.5 dB
    }
    val f = (0.5f - valueMb / (2f * EQ_RANGE_MB)).coerceIn(0f, 1f)   // 0 = top (+12 dB) … 1 = bottom

    Box(
        modifier.width(28.dp)
            .onSizeChanged { heightPx = it.height }
            .pointerInput(enabled) { if (enabled) detectTapGestures { off -> currentChange(toMb(off.y)) } }
            .pointerInput(enabled) {
                if (enabled) detectVerticalDragGestures(
                    onDragStart = { off -> dragging = true; currentChange(toMb(off.y)) },
                    onDragEnd = { dragging = false },
                    onDragCancel = { dragging = false },
                    onVerticalDrag = { change, _ -> currentChange(toMb(change.position.y)) }
                )
            },
        contentAlignment = Alignment.TopCenter
    ) {
        Box(Modifier.fillMaxHeight().padding(vertical = 8.dp).width(3.dp).clip(RoundedCornerShape(2.dp)).background(pal.track))
        Box(
            Modifier
                .offset { IntOffset(0, (f * (heightPx - thumbPx)).roundToInt().coerceAtLeast(0)) }
                .size(16.dp).background(pal.thumbRing, CircleShape),
            contentAlignment = Alignment.Center
        ) { Box(Modifier.size(if (dragging) 14.dp else 12.dp).background(if (enabled) accent else pal.textTer, CircleShape)) }
    }
}

// ═════════════════════════════════════════════════════════════════
// Browse: Albums / Artists, sorting, resume, back button, shortcuts
// ═════════════════════════════════════════════════════════════════

private enum class W11Group { SONGS, ALBUMS, ARTISTS }

/** Every typed word must appear in the title, artist, album or file name. */
private fun MediaTrack.matches(query: String): Boolean {
    if (query.isBlank()) return true
    val text = "$displayTitle $displayArtist $displayAlbum ${file?.name.orEmpty()}"
    return query.trim().split(' ').all { text.contains(it, ignoreCase = true) }
}

/** A-Z the way people count: "Track 2" before "Track 10". */
private fun naturalCompare(a: String, b: String): Int {
    var i = 0
    var j = 0
    while (i < a.length && j < b.length) {
        if (a[i].isDigit() && b[j].isDigit()) {
            var x = i
            var y = j
            while (x < a.length && a[x].isDigit()) x++
            while (y < b.length && b[y].isDigit()) y++
            val n = a.substring(i, x).trimStart('0')
            val m = b.substring(j, y).trimStart('0')
            val c = if (n.length != m.length) n.length - m.length else n.compareTo(m)
            if (c != 0) return c
            i = x
            j = y
        } else {
            val c = a[i].lowercaseChar().compareTo(b[j].lowercaseChar())
            if (c != 0) return c
            i++
            j++
        }
    }
    return (a.length - i) - (b.length - j)
}

private enum class W11Sort(val label: String) {
    DATE_ADDED("Date added"), TITLE("A - Z"), ARTIST("Artist"), LENGTH("Length")
}

private fun PlayerState.applySort(list: List<MediaTrack>): List<MediaTrack> = when (sortMode) {
    W11Sort.DATE_ADDED -> list.sortedWith(compareByDescending<MediaTrack> { it.dateModified }.thenBy { it.displayTitle.lowercase() })
    W11Sort.TITLE -> list.sortedWith { a, b -> naturalCompare(a.displayTitle, b.displayTitle) }
    W11Sort.ARTIST -> list.sortedWith(compareBy<MediaTrack> { it.displayArtist.lowercase() }.thenBy { it.displayTitle.lowercase() })
    W11Sort.LENGTH -> list.sortedByDescending { it.durationMs }
}

private fun MediaTrack.resumeFraction(): Float =
    if (isVideo && durationMs > 0L && resumeMs > 0L) (resumeMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f

/**
 * Video resume point. Under 5s is ignored (also protects against a not-yet-seeked 0 reading);
 * within 10s of the end counts as finished and clears the point.
 */
private fun persistResume(ctx: Context, track: MediaTrack, posMs: Long) {
    val dur = track.durationMs
    val key = "resume_${track.metaKey}"
    val finished = dur > 0L && posMs >= dur - 10_000L
    if (finished) {
        track.resumeMs = 0L
        prefs(ctx).edit().remove(key).apply()
    } else if (posMs >= 5_000L) {
        track.resumeMs = posMs
        prefs(ctx).edit().putLong(key, posMs).apply()
    }
}

/** Touching the video controls restarts the 4-second auto-hide timer. */
private fun Modifier.w11Ping(state: PlayerState): Modifier = pointerInput(Unit) {
    awaitPointerEventScope {
        while (true) {
            awaitPointerEvent(PointerEventPass.Initial)
            state.controlsPing++
        }
    }
}

@Composable
private fun W11SortButton(state: PlayerState, pal: W11Pal, compact: Boolean) {
    var sortOpen by remember { mutableStateOf(false) }
    Box {
        Row(
            Modifier.clip(RoundedCornerShape(4.dp)).clickable { sortOpen = true }.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (!compact) Text(ui("Sort by:"), color = pal.text, fontSize = 14.sp, maxLines = 1)
            Text(ui(state.sortMode.label), color = FTV.Accent, fontSize = 14.sp, maxLines = 1)
            Icon(FI.KeyboardArrowDown, null, tint = pal.textSec, modifier = Modifier.size(14.dp))
        }
        BluebirdDropdownMenu(expanded = sortOpen, onDismissRequest = { sortOpen = false }, modifier = fluentMenuModifier(pal.dark)) {
            W11Sort.entries.forEach { s ->
                DropdownMenuItem(
                    text = { Text(ui(s.label), color = pal.text, fontSize = 14.sp) },
                    onClick = { state.sortMode = s; sortOpen = false },
                    trailingIcon = if (s == state.sortMode) { { Icon(FI.Check, null, tint = FTV.Accent, modifier = Modifier.size(16.dp)) } } else null
                )
            }
        }
    }
}

/** Albums / Artists: a card grid; opening one shows its tracks in the normal song list. */
@Composable
private fun W11GroupBrowser(
    state: PlayerState, pal: W11Pal, ctx: Context, cols: Int, hPad: Dp,
    onPickSubtitle: ((onPicked: (Uri) -> Unit) -> Unit)?, modifier: Modifier, artists: Boolean
) {
    val open = if (artists) state.openArtist else state.openAlbum
    val groups = state.audioTracks
        .groupBy { if (artists) it.displayArtist.ifBlank { "Unknown Artist" } else it.displayAlbum.ifBlank { "Unknown Album" } }
        .toSortedMap(String.CASE_INSENSITIVE_ORDER)

    if (open != null) {
        val list = groups[open].orEmpty()
        val found = list.filter { it.matches(state.searchQuery) }
        // Album pages follow the disc's track order; files without a number go by name.
        val ordered = if (artists) state.applySort(found)
            else found.sortedWith { a, b -> if (a.trackNo != b.trackNo) a.trackNo.compareTo(b.trackNo) else naturalCompare(a.displayTitle, b.displayTitle) }
        W11TrackList(state, pal, ctx, cols, hPad, onPickSubtitle, modifier, overrideTracks = ordered)
        return
    }

    val query = state.searchQuery
    val shown = groups.entries.filter { (name, list) ->
        name.contains(query.trim(), true) || list.any { it.matches(query) }
    }
    if (shown.isEmpty()) {
        W11Empty(
            pal, ui(if (artists) "No artists yet" else "No albums yet"), ui("Music on this device will show up here."),
            modifier, loading = state.isLoading
        )
        return
    }
    LazyVerticalGrid(
        columns = GridCells.Adaptive(if (cols == 1) 128.dp else 156.dp),
        modifier = modifier,
        contentPadding = PaddingValues(start = hPad - 8.dp, end = hPad - 8.dp, top = 8.dp, bottom = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        items(shown, key = { (if (artists) "artist_" else "album_") + it.key }) { entry ->
            W11GroupCard(entry.key, entry.value, artists, ctx, pal) {
                if (artists) state.openArtist = entry.key else state.openAlbum = entry.key
            }
        }
    }
}

@Composable
private fun W11GroupCard(name: String, tracks: List<MediaTrack>, artist: Boolean, ctx: Context, pal: W11Pal, onClick: () -> Unit) {
    val cover = tracks.firstOrNull { it.artworkUri != null } ?: tracks.first()
    val sub = if (artist) pluralText(R.plurals.plural_tracks, tracks.size) else {
        val artistNames = tracks.map { it.displayArtist }.distinct()
        if (artistNames.size > 1) "Various artists" else ui(artistNames.firstOrNull() ?: "Unknown Artist")
    }
    Column(
        Modifier.clip(RoundedCornerShape(6.dp)).w11Tap(onClick = onClick, pressedFill = pal.cardStrong).padding(8.dp),
        horizontalAlignment = if (artist) Alignment.CenterHorizontally else Alignment.Start
    ) {
        if (artist) {
            Box(
                Modifier.fillMaxWidth(0.85f).aspectRatio(1f).clip(CircleShape).background(FTV.Accent.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Text(name.trim().take(1).uppercase(), color = FTV.Accent, fontSize = 40.sp, fontWeight = FontWeight.SemiBold)
                CoverImage(cover, Modifier.fillMaxSize())
            }
        } else {
            Box(Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(4.dp))) {
                W11ArtFill(cover, ctx, pal, Modifier.fillMaxSize())
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            name, color = pal.text, fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis,
            textAlign = if (artist) TextAlign.Center else TextAlign.Start, modifier = Modifier.fillMaxWidth()
        )
        Text(
            sub, color = pal.textTer, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
            textAlign = if (artist) TextAlign.Center else TextAlign.Start, modifier = Modifier.fillMaxWidth()
        )
    }
}

// ── Android back button / gesture ────────────────────────────────

private tailrec fun Context.findComponentActivity(): androidx.activity.ComponentActivity? = when (this) {
    is androidx.activity.ComponentActivity -> this
    is android.content.ContextWrapper -> baseContext.findComponentActivity()
    else -> null
}

/** Back closes, in order: sheets → fullscreen → nav flyout → Now Playing → open playlist/album/artist. */
@Composable
private fun W11BackHandler(state: PlayerState) {
    val ctx = LocalContext.current
    val inPlaylist = state.activeTab == MediaTab.PLAYLISTS && state.openPlaylistId != null
    val inAlbum = state.activeTab == MediaTab.MUSIC && state.musicGroup == W11Group.ALBUMS && state.openAlbum != null
    val inArtist = state.activeTab == MediaTab.MUSIC && state.musicGroup == W11Group.ARTISTS && state.openArtist != null
    val enabled = state.showEqualizer || state.showMoreControls || state.isFullscreen || state.navOverlayOpen ||
        (state.nowPlayingOpen && state.currentTrack != null) || inPlaylist || inAlbum || inArtist

    val callback = remember {
        object : androidx.activity.OnBackPressedCallback(false) {
            override fun handleOnBackPressed() {
                when {
                    state.showEqualizer -> state.showEqualizer = false
                    state.showMoreControls -> state.showMoreControls = false
                    state.isFullscreen -> state.isFullscreen = false
                    state.navOverlayOpen -> state.navOverlayOpen = false
                    state.nowPlayingOpen -> state.nowPlayingOpen = false
                    state.activeTab == MediaTab.PLAYLISTS && state.openPlaylistId != null -> state.openPlaylistId = null
                    state.activeTab == MediaTab.MUSIC && state.musicGroup == W11Group.ALBUMS && state.openAlbum != null -> state.openAlbum = null
                    state.activeTab == MediaTab.MUSIC && state.musicGroup == W11Group.ARTISTS && state.openArtist != null -> state.openArtist = null
                }
            }
        }
    }
    SideEffect { callback.isEnabled = enabled }
    DisposableEffect(ctx) {
        ctx.findComponentActivity()?.onBackPressedDispatcher?.addCallback(callback)
        onDispose { callback.remove() }
    }
}

// ── Keyboard shortcuts (tablets / desktop mode / Bluetooth keyboards) ─────
//   Space or K play/pause · ←/→ seek 10s · ↑/↓ volume · M mute · N/P next/previous
//   S shuffle · R repeat · F fullscreen (video) · Esc leave fullscreen / Now Playing

private fun w11HandleKey(state: PlayerState, ev: androidx.compose.ui.input.key.KeyEvent): Boolean {
    if (ev.type != KeyEventType.KeyDown || state.currentTrack == null) return false
    fun seekBy(delta: Long) {
        val np = (state.positionMs + delta).coerceIn(0L, state.durationMs.coerceAtLeast(0L))
        state.seekTo(np); state.positionMs = np
    }
    return when (ev.key) {
        Key.Spacebar, Key.K -> { state.togglePlayPause(); true }
        Key.DirectionLeft -> { seekBy(-10_000L); true }
        Key.DirectionRight -> { seekBy(10_000L); true }
        Key.DirectionUp -> { state.volume = (state.volume + 0.05f).coerceIn(0f, 1f); state.isMuted = false; true }
        Key.DirectionDown -> { state.volume = (state.volume - 0.05f).coerceIn(0f, 1f); true }
        Key.M -> { state.isMuted = !state.isMuted; true }
        Key.N -> { state.skipNext(); true }
        Key.P -> { state.skipPrev(); true }
        Key.S -> { state.isShuffle = !state.isShuffle; true }
        Key.R -> { state.repeatMode = RepeatMode.entries[(state.repeatMode.ordinal + 1) % RepeatMode.entries.size]; true }
        Key.F -> if (state.currentTrack?.isVideo == true) { state.isFullscreen = !state.isFullscreen; true } else false
        Key.Escape -> when {
            state.isFullscreen -> { state.isFullscreen = false; true }
            state.nowPlayingOpen -> { state.nowPlayingOpen = false; true }
            else -> false
        }
        else -> false
    }
}
