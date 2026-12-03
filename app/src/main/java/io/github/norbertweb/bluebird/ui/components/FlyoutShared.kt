package io.github.norbertweb.bluebird.ui.components

import android.content.Context
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.norbertweb.bluebird.ui.theme.LocalIsDarkTheme
import kotlin.math.cos
import kotlin.math.sin

// ═══════════════════════════════════════════════════════════════════════════
//  FlyoutShared.kt
//  Shared pieces for CalendarFlyout + ActionCenter (Windows 11 look):
//   • theme tokens (dark + light) + accent presets
//   • persisted flyout settings (accent, which cards are visible, ...)
//   • FlyoutHooks  → the placeholders you connect to Firebase / your music player
//   • tiny canvas-drawn glyphs (no icon-library dependency)
//   • FlyoutCard / buttons / switch / slider / appearance card
// ═══════════════════════════════════════════════════════════════════════════

// ───────────────────────────── Data models ──────────────────────────────────

data class FlyoutNotification(
    val id: String,
    val appName: String,
    val title: String,
    val body: String,
    val timeLabel: String = "",
    val appColor: Color = Color(0xFF25D366),
    val avatar: ImageBitmap? = null
)

data class AgendaEvent(
    val id: String,
    val startLabel: String,          // "9:30 AM"
    val durationLabel: String,       // "1 hr"
    val title: String,
    val location: String = "",
    val recurring: Boolean = false,
    val muted: Boolean = false,
    val canJoin: Boolean = false,    // shows Join + Chat buttons
    val startsInLabel: String? = null // "in 5 min" pill shown above the event
)

data class MediaState(
    val title: String,
    val artist: String,
    val sourceApp: String = "",
    val albumArt: ImageBitmap? = null,
    val isPlaying: Boolean = false,
    val progress: Float = 0f          // 0..1
)

// ───────────────────────────── PLACEHOLDERS ─────────────────────────────────
// This is where you plug things in. Everything is Compose state, so just assign
// and the flyouts update live.
//
//   Firebase Remote Config  →  FlyoutHooks.notifications = parsed list
//   Your music player       →  FlyoutHooks.media = MediaState(...)  + the on* callbacks
//   Calendar / agenda       →  FlyoutHooks.agenda = list of AgendaEvent
object FlyoutHooks {
    // Notifications card (Calendar flyout)
    var notifications by mutableStateOf<List<FlyoutNotification>>(emptyList())
    var onClearAllNotifications: (() -> Unit)? = null
    var onDoNotDisturbChanged: ((Boolean) -> Unit)? = null

    // Agenda (Calendar flyout)
    var agenda by mutableStateOf<List<AgendaEvent>>(emptyList())
    var onJoinEvent: ((AgendaEvent) -> Unit)? = null
    var onChatEvent: ((AgendaEvent) -> Unit)? = null
    var secondaryClockLabel by mutableStateOf<String?>(null) // e.g. "6:01 PM Yesterday"

    // Focus session (Calendar flyout footer)
    var onFocusStart: ((minutes: Int) -> Unit)? = null
    var onFocusStop: (() -> Unit)? = null

    // Music card (Action Center)
    var media by mutableStateOf<MediaState?>(null)
    var onMediaPrevious: (() -> Unit)? = null
    var onMediaPlayPause: (() -> Unit)? = null
    var onMediaNext: (() -> Unit)? = null
}

/** Demo content so you can SEE the exact design before wiring real data (Appearance → Show sample content). */
internal object FlyoutSamples {
    val notifications = listOf(
        FlyoutNotification("s1", "WhatsApp", "Amanda Brady", "Hey! Can you help me out with this problem really quick?", "Yesterday"),
        FlyoutNotification("s2", "WhatsApp", "Amanda Brady", "Are you free later today?", "Yesterday")
    )
    val agenda = listOf(
        AgendaEvent("e1", "8:15 AM", "45 min", "Design Marketing Sync", "Conference room 16537/AV", recurring = true),
        AgendaEvent("e2", "9:30 AM", "1 hr", "Planning FY2025", "Conference room 16537/AV", recurring = true, canJoin = true, startsInLabel = "in 5 min"),
        AgendaEvent("e3", "10:30 AM", "1 hr", "Planning FY2025 marketing", muted = true),
        AgendaEvent("e4", "12:00 PM", "1 hr", "Dentist", "Redmond Dentistry", muted = true),
        AgendaEvent("e5", "2:30 PM", "1 hr", "People managers sync")
    )
    val media = MediaState("Sample song", "Sample artist", "Music", null, isPlaying = true, progress = 0.35f)
    const val secondaryClock = "6:01 PM Yesterday"
}

// ───────────────────────────── Persisted settings ───────────────────────────

class FlyoutPrefs private constructor(context: Context) {
    private val sp = context.getSharedPreferences("bluebird_flyout_prefs", Context.MODE_PRIVATE)

    var accentId by mutableStateOf(sp.getString("accent", "sky") ?: "sky")
        private set
    var showNotifications by mutableStateOf(sp.getBoolean("showNotifications", true))
        private set
    var showAgenda by mutableStateOf(sp.getBoolean("showAgenda", true))
        private set
    var showClockHeader by mutableStateOf(sp.getBoolean("showClockHeader", true))
        private set
    var showFocusBar by mutableStateOf(sp.getBoolean("showFocusBar", true))
        private set
    var weekStartsMonday by mutableStateOf(sp.getBoolean("weekStartsMonday", false))
        private set
    var showMedia by mutableStateOf(sp.getBoolean("showMedia", true))
        private set
    var showSamples by mutableStateOf(sp.getBoolean("showSamples", false))
        private set

    fun setAccent(id: String) { accentId = id; sp.edit().putString("accent", id).apply() }
    fun updateShowNotifications(v: Boolean) { showNotifications = v; putBool("showNotifications", v) }
    fun updateShowAgenda(v: Boolean) { showAgenda = v; putBool("showAgenda", v) }
    fun updateShowClockHeader(v: Boolean) { showClockHeader = v; putBool("showClockHeader", v) }
    fun updateShowFocusBar(v: Boolean) { showFocusBar = v; putBool("showFocusBar", v) }
    fun updateWeekStartsMonday(v: Boolean) { weekStartsMonday = v; putBool("weekStartsMonday", v) }
    fun updateShowMedia(v: Boolean) { showMedia = v; putBool("showMedia", v) }
    fun updateShowSamples(v: Boolean) { showSamples = v; putBool("showSamples", v) }

    private fun putBool(key: String, v: Boolean) { sp.edit().putBoolean(key, v).apply() }

    companion object {
        @Volatile private var instance: FlyoutPrefs? = null
        fun get(context: Context): FlyoutPrefs =
            instance ?: synchronized(this) {
                instance ?: FlyoutPrefs(context.applicationContext).also { instance = it }
            }
    }
}

@Composable
fun rememberFlyoutPrefs(): FlyoutPrefs {
    val context = LocalContext.current
    return remember { FlyoutPrefs.get(context) }
}

// Effective content = real data from FlyoutHooks, or the demo data when "Show sample content" is on.
internal fun FlyoutPrefs.visibleNotifications(): List<FlyoutNotification> =
    FlyoutHooks.notifications.ifEmpty { if (showSamples) FlyoutSamples.notifications else emptyList() }

internal fun FlyoutPrefs.visibleAgenda(): List<AgendaEvent> =
    FlyoutHooks.agenda.ifEmpty { if (showSamples) FlyoutSamples.agenda else emptyList() }

internal fun FlyoutPrefs.visibleMedia(): MediaState? =
    FlyoutHooks.media ?: if (showSamples) FlyoutSamples.media else null

internal fun FlyoutPrefs.visibleSecondaryClock(): String? =
    FlyoutHooks.secondaryClockLabel ?: if (showSamples) FlyoutSamples.secondaryClock else null

// ───────────────────────────── Accent presets ───────────────────────────────
// "sky"        = Windows blue seen in the calendar screenshots (today circle, Focus)
// "cornflower" = the lighter blue seen in the dark quick-settings screenshot
// "salmon"     = the coral/salmon quick-settings screenshot
// "launcher"   = whatever accent the launcher passes in

class FlyoutAccentPreset(val id: String, val name: String, val dark: Color, val light: Color)

val FlyoutAccentPresets = listOf(
    FlyoutAccentPreset("sky", "Sky blue", Color(0xFF4CC2FF), Color(0xFF005FB8)),
    FlyoutAccentPreset("cornflower", "Cornflower", Color(0xFF6DB7FF), Color(0xFF0A6DC0)),
    FlyoutAccentPreset("salmon", "Salmon", Color(0xFFE67662), Color(0xFFD4543B)),
    FlyoutAccentPreset("lilac", "Lilac", Color(0xFFB9A2FF), Color(0xFF6B4FBB)),
    FlyoutAccentPreset("mint", "Mint", Color(0xFF6CCB5F), Color(0xFF107C10)),
    FlyoutAccentPreset("gold", "Gold", Color(0xFFFFC83D), Color(0xFF9D5D00)),
    FlyoutAccentPreset("rose", "Rose", Color(0xFFFF7EB6), Color(0xFFC30052))
)

private fun resolveFlyoutAccent(id: String, launcher: Color, isDark: Boolean): Color {
    if (id == "launcher") return launcher
    val p = FlyoutAccentPresets.firstOrNull { it.id == id } ?: return launcher
    return if (isDark) p.dark else p.light
}

// ───────────────────────────── Theme tokens ─────────────────────────────────

@Immutable
class FlyoutTokens(
    val isDark: Boolean,
    val accent: Color,
    val onAccent: Color,
    val cardTint: Color,      // main surface laid over the acrylic blur
    val sectionTint: Color,   // calendar grid / agenda zone (slightly lighter than the header)
    val footerTint: Color,    // bottom bars
    val stroke: Color,        // card outline
    val divider: Color,
    val itemFill: Color,      // buttons, tiles (off), event cards
    val itemStroke: Color,
    val text: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val sliderInactive: Color
)

private fun buildFlyoutTokens(isDark: Boolean, accent: Color): FlyoutTokens {
    // Windows picks black text on light accents and white text on dark accents.
    val onAccent = if (accent.luminance() > 0.40f) Color(0xE6000000) else Color.White
    return if (isDark) {
        FlyoutTokens(
            isDark = true, accent = accent, onAccent = onAccent,
            cardTint = Color(0xFF202020).copy(alpha = 0.80f),
            sectionTint = Color.White.copy(alpha = 0.035f),
            footerTint = Color.Black.copy(alpha = 0.16f),
            stroke = Color.White.copy(alpha = 0.09f),
            divider = Color.White.copy(alpha = 0.08f),
            itemFill = Color.White.copy(alpha = 0.06f),
            itemStroke = Color.White.copy(alpha = 0.05f),
            text = Color.White,
            textSecondary = Color.White.copy(alpha = 0.78f),
            textTertiary = Color.White.copy(alpha = 0.55f),
            sliderInactive = Color.White.copy(alpha = 0.54f)
        )
    } else {
        FlyoutTokens(
            isDark = false, accent = accent, onAccent = onAccent,
            cardTint = Color(0xFFF3F3F3).copy(alpha = 0.80f),
            sectionTint = Color.White.copy(alpha = 0.30f),
            footerTint = Color.Black.copy(alpha = 0.03f),
            stroke = Color.Black.copy(alpha = 0.08f),
            divider = Color.Black.copy(alpha = 0.08f),
            itemFill = Color.White.copy(alpha = 0.70f),
            itemStroke = Color.Black.copy(alpha = 0.06f),
            text = Color(0xFF1A1A1A),
            textSecondary = Color(0xFF5F5F5F),
            textTertiary = Color(0xFF8B8B8B),
            sliderInactive = Color.Black.copy(alpha = 0.54f)
        )
    }
}

@Composable
fun rememberFlyoutTokens(launcherAccent: Color, prefs: FlyoutPrefs): FlyoutTokens {
    val isDark = LocalIsDarkTheme.current
    val accent = resolveFlyoutAccent(prefs.accentId, launcherAccent, isDark)
    return remember(isDark, accent) { buildFlyoutTokens(isDark, accent) }
}

// ───────────────────────────── Responsive metrics ───────────────────────────

class FlyoutMetrics(
    val width: Dp,
    val maxHeight: Dp,
    val compactHeight: Boolean,
    val scale: Float
) {
    fun font(base: Float, textScale: Float): TextUnit = (base * textScale * scale).sp
}

@Composable
fun rememberFlyoutMetrics(): FlyoutMetrics {
    val cfg = LocalConfiguration.current
    val w = cfg.screenWidthDp
    val h = cfg.screenHeightDp
    return remember(w, h) {
        // 360dp is the real Windows 11 flyout width; phones get edge margins, tablets a touch more.
        val target = when {
            w >= 1200 -> 392
            w >= 840 -> 380
            else -> 360
        }
        val width = minOf(target, w - 16).coerceAtLeast(240)
        FlyoutMetrics(
            width = width.dp,
            maxHeight = (h - 24).coerceAtLeast(240).dp,
            compactHeight = h < 640,
            scale = (width / 360f).coerceIn(0.85f, 1.1f)
        )
    }
}

/** Vertical stack of floating cards. Scrolls if the screen is too short for all cards. */
@Composable
fun FlyoutStack(
    metrics: FlyoutMetrics,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .width(metrics.width)
            .heightIn(max = metrics.maxHeight)
            .verticalScroll(rememberScrollState()),
        content = content
    )
}

/** One floating card (its own acrylic surface, not connected to its neighbours). */
@Composable
fun FlyoutCard(
    hazeState: dev.chrisbanes.haze.HazeState,
    t: FlyoutTokens,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(8.dp)
    AcrylicSurface(
        modifier = modifier.fillMaxWidth().wrapContentHeight(),
        isDark = t.isDark,
        accent = t.accent,
        cornerRadius = 8.dp,
        hazeState = hazeState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight()
                .clip(shape)
                .background(t.cardTint)
                .border(1.dp, t.stroke, shape),
            content = content
        )
    }
}

@Composable
fun FlyoutDivider(t: FlyoutTokens) {
    HorizontalDivider(color = t.divider, thickness = 1.dp)
}

// ───────────────────────────── Glyphs (canvas drawn) ────────────────────────

enum class FlyoutGlyph {
    ChevronUp, ChevronDown, ChevronRight, TriangleUp, TriangleDown,
    Play, Pause, Previous, Next, Plus, Minus, Check, Close,
    MusicNote, Bell, BellSlash, BellZ, Pencil, Clock, Repeat,
    Video, Chat, Moon, Cast
}

@Composable
fun FlyoutGlyphIcon(glyph: FlyoutGlyph, tint: Color, modifier: Modifier = Modifier, size: Dp = 16.dp) {
    Canvas(modifier.size(size)) {
        val s = this.size.minDimension / 24f
        withTransform({ scale(s, s, pivot = Offset.Zero) }) {
            drawGlyph(glyph, tint)
        }
    }
}

// All glyphs are authored on a 24 x 24 grid.
private fun DrawScope.drawGlyph(g: FlyoutGlyph, c: Color) {
    val line = Stroke(width = 1.8f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    fun stroke(block: Path.() -> Unit) = drawPath(Path().apply(block), c, style = line)
    fun fill(block: Path.() -> Unit) = drawPath(Path().apply(block), c, style = Fill)
    fun Path.bell(dx: Float, dy: Float) {
        moveTo(5.5f + dx, 17f + dy); lineTo(18.5f + dx, 17f + dy); lineTo(17f + dx, 15.5f + dy)
        lineTo(17f + dx, 11f + dy)
        cubicTo(17f + dx, 8f + dy, 14.8f + dx, 5.8f + dy, 12f + dx, 5.8f + dy)
        cubicTo(9.2f + dx, 5.8f + dy, 7f + dx, 8f + dy, 7f + dx, 11f + dy)
        lineTo(7f + dx, 15.5f + dy); close()
    }
    fun arrowHead(angleDeg: Float) {
        val a = Math.toRadians(angleDeg.toDouble())
        val nx = cos(a).toFloat(); val ny = sin(a).toFloat()
        val ex = 12f + 7f * nx; val ey = 12f + 7f * ny
        val tx = -ny; val ty = nx
        stroke {
            moveTo(ex - tx * 3f + nx * 2.6f, ey - ty * 3f + ny * 2.6f)
            lineTo(ex, ey)
            lineTo(ex - tx * 3f - nx * 2.6f, ey - ty * 3f - ny * 2.6f)
        }
    }
    when (g) {
        FlyoutGlyph.ChevronDown -> stroke { moveTo(6f, 9f); lineTo(12f, 15f); lineTo(18f, 9f) }
        FlyoutGlyph.ChevronUp -> stroke { moveTo(6f, 15f); lineTo(12f, 9f); lineTo(18f, 15f) }
        FlyoutGlyph.ChevronRight -> stroke { moveTo(9f, 6f); lineTo(15f, 12f); lineTo(9f, 18f) }
        FlyoutGlyph.TriangleUp -> fill { moveTo(12f, 8f); lineTo(18f, 16f); lineTo(6f, 16f); close() }
        FlyoutGlyph.TriangleDown -> fill { moveTo(6f, 8f); lineTo(18f, 8f); lineTo(12f, 16f); close() }
        FlyoutGlyph.Play -> fill { moveTo(8f, 5f); lineTo(19f, 12f); lineTo(8f, 19f); close() }
        FlyoutGlyph.Pause -> fill { addRect(Rect(7f, 5f, 10.5f, 19f)); addRect(Rect(13.5f, 5f, 17f, 19f)) }
        FlyoutGlyph.Previous -> fill {
            addRect(Rect(5.5f, 5f, 7.5f, 19f))
            moveTo(19f, 5f); lineTo(9f, 12f); lineTo(19f, 19f); close()
        }
        FlyoutGlyph.Next -> fill {
            addRect(Rect(16.5f, 5f, 18.5f, 19f))
            moveTo(5f, 5f); lineTo(15f, 12f); lineTo(5f, 19f); close()
        }
        FlyoutGlyph.Plus -> stroke { moveTo(12f, 5f); lineTo(12f, 19f); moveTo(5f, 12f); lineTo(19f, 12f) }
        FlyoutGlyph.Minus -> stroke { moveTo(5f, 12f); lineTo(19f, 12f) }
        FlyoutGlyph.Check -> stroke { moveTo(5f, 12.5f); lineTo(10f, 17.5f); lineTo(19f, 7f) }
        FlyoutGlyph.Close -> stroke { moveTo(6f, 6f); lineTo(18f, 18f); moveTo(18f, 6f); lineTo(6f, 18f) }
        FlyoutGlyph.MusicNote -> {
            stroke { moveTo(12f, 17f); lineTo(12f, 5.5f); lineTo(18.5f, 7.5f) }
            drawCircle(c, radius = 3f, center = Offset(9f, 17.5f))
        }
        FlyoutGlyph.Bell -> {
            stroke { bell(0f, 0f) }
            stroke { moveTo(10f, 19.8f); lineTo(14f, 19.8f) }
        }
        FlyoutGlyph.BellSlash -> {
            stroke { bell(0f, 0f) }
            stroke { moveTo(10f, 19.8f); lineTo(14f, 19.8f) }
            stroke { moveTo(4.5f, 4.5f); lineTo(19.5f, 19.5f) }
        }
        FlyoutGlyph.BellZ -> {
            stroke { bell(-1.5f, 1.5f) }
            stroke { moveTo(8.5f, 21f); lineTo(12.5f, 21f) }
            stroke { moveTo(15f, 3f); lineTo(19.5f, 3f); lineTo(15f, 8f); lineTo(19.5f, 8f) }
        }
        FlyoutGlyph.Pencil -> {
            stroke { moveTo(4.5f, 19.5f); lineTo(5.2f, 15.5f); lineTo(16f, 4.7f); lineTo(19.3f, 8f); lineTo(8.5f, 18.8f); close() }
            stroke { moveTo(13.8f, 6.9f); lineTo(17.1f, 10.2f) }
        }
        FlyoutGlyph.Clock -> {
            drawCircle(c, radius = 8f, center = Offset(12f, 12f), style = line)
            stroke { moveTo(12f, 7.5f); lineTo(12f, 12f); lineTo(15.2f, 13.8f) }
        }
        FlyoutGlyph.Repeat -> {
            drawArc(c, 200f, 140f, false, Offset(5f, 5f), Size(14f, 14f), style = line)
            drawArc(c, 20f, 140f, false, Offset(5f, 5f), Size(14f, 14f), style = line)
            arrowHead(340f)
            arrowHead(160f)
        }
        FlyoutGlyph.Video -> {
            stroke { addRoundRect(RoundRect(3f, 7f, 15f, 17f, 2f, 2f)) }
            stroke { moveTo(15f, 11f); lineTo(21f, 8f); lineTo(21f, 16f); lineTo(15f, 13f) }
        }
        FlyoutGlyph.Chat -> stroke {
            addRoundRect(RoundRect(4f, 4.5f, 20f, 16f, 3f, 3f))
            moveTo(9f, 16f); lineTo(8f, 20f); lineTo(13f, 16f)
        }
        FlyoutGlyph.Moon -> {
            val outer = Path().apply { addOval(Rect(Offset(12f, 12f), 8.5f)) }
            val bite = Path().apply { addOval(Rect(Offset(16f, 9f), 7f)) }
            drawPath(Path.combine(PathOperation.Difference, outer, bite), c)
        }
        FlyoutGlyph.Cast -> {
            stroke { moveTo(3f, 8.5f); lineTo(3f, 6f); lineTo(21f, 6f); lineTo(21f, 18.5f); lineTo(14f, 18.5f) }
            drawArc(c, 270f, 90f, false, Offset(-5f, 10.5f), Size(16f, 16f), style = line)
            drawArc(c, 270f, 90f, false, Offset(-1f, 14.5f), Size(8f, 8f), style = line)
            drawCircle(c, radius = 1.2f, center = Offset(3.5f, 18f))
        }
    }
}

// ───────────────────────────── Small controls ───────────────────────────────

@Composable
fun FlyoutIconButton(
    glyph: FlyoutGlyph,
    description: String,
    t: FlyoutTokens,
    modifier: Modifier = Modifier,
    size: Dp = 28.dp,
    glyphSize: Dp = 14.dp,
    active: Boolean = false,
    plain: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(4.dp)
    val bg = when {
        active -> t.accent
        plain -> Color.Transparent
        else -> t.itemFill
    }
    Box(
        modifier = modifier
            .size(size)
            .alpha(if (enabled) 1f else 0.4f)
            .clip(shape)
            .background(bg)
            .then(if (!active && !plain) Modifier.border(1.dp, t.itemStroke, shape) else Modifier)
            .clickable(enabled = enabled, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center
    ) {
        FlyoutGlyphIcon(glyph, if (active) t.onAccent else t.text, size = glyphSize)
    }
}

@Composable
fun FlyoutTextButton(
    label: String,
    t: FlyoutTokens,
    m: FlyoutMetrics,
    textScale: Float,
    modifier: Modifier = Modifier,
    leading: FlyoutGlyph? = null,
    filled: Boolean = false,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(4.dp)
    val fg = if (filled) t.onAccent else t.text
    Row(
        modifier = modifier
            .height(28.dp)
            .clip(shape)
            .background(if (filled) t.accent else t.itemFill)
            .then(if (!filled) Modifier.border(1.dp, t.itemStroke, shape) else Modifier)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
    ) {
        if (leading != null) FlyoutGlyphIcon(leading, fg, size = 14.dp)
        Text(label, color = fg, fontSize = m.font(13f, textScale), maxLines = 1)
    }
}

/** Windows-style toggle switch. */
@Composable
fun FlyoutSwitch(checked: Boolean, t: FlyoutTokens, onChange: (Boolean) -> Unit) {
    val knobX by animateDpAsState(if (checked) 23.dp else 4.dp, label = "flyoutSwitchKnob")
    Box(
        modifier = Modifier
            .size(width = 40.dp, height = 20.dp)
            .clip(CircleShape)
            .background(if (checked) t.accent else Color.Transparent)
            .border(1.dp, if (checked) t.accent else t.textSecondary, CircleShape)
            .clickable { onChange(!checked) }
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .offset(x = knobX)
                .size(12.dp)
                .clip(CircleShape)
                .background(if (checked) t.onAccent else t.textSecondary)
        )
    }
}

/** Windows 11 slider: 4dp rounded track, accent fill, round thumb with an accent core. */
@Composable
fun FlyoutSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    t: FlyoutTokens,
    modifier: Modifier = Modifier
) {
    var widthPx by remember { mutableStateOf(1f) }
    val density = LocalDensity.current
    val thumbR = with(density) { 10.dp.toPx() }
    val trackH = with(density) { 4.dp.toPx() }
    val coreR = with(density) { 6.dp.toPx() }
    val ringColor = if (t.isDark) Color(0xFF454545) else Color.White
    val current by rememberUpdatedState(onValueChange)

    fun fractionFor(x: Float): Float =
        ((x - thumbR) / (widthPx - 2f * thumbR).coerceAtLeast(1f)).coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .height(32.dp)
            .onSizeChanged { widthPx = it.width.toFloat().coerceAtLeast(1f) }
            .pointerInput(Unit) { detectTapGestures { current(fractionFor(it.x)) } }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { current(fractionFor(it.x)) }
                ) { change, _ ->
                    change.consume()
                    current(fractionFor(change.position.x))
                }
            }
    ) {
        Canvas(Modifier.fillMaxWidth().height(32.dp)) {
            val cy = size.height / 2f
            val cx = thumbR + value.coerceIn(0f, 1f) * (size.width - 2f * thumbR)
            val r = CornerRadius(trackH / 2f, trackH / 2f)
            drawRoundRect(t.sliderInactive, Offset(0f, cy - trackH / 2f), Size(size.width, trackH), r)
            drawRoundRect(t.accent, Offset(0f, cy - trackH / 2f), Size(cx.coerceAtLeast(trackH), trackH), r)
            drawCircle(ringColor, radius = thumbR, center = Offset(cx, cy))
            drawCircle(
                if (t.isDark) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.10f),
                radius = thumbR, center = Offset(cx, cy), style = Stroke(width = 1f)
            )
            drawCircle(t.accent, radius = coreR, center = Offset(cx, cy))
        }
    }
}

// ───────────────────────────── Appearance card ──────────────────────────────

enum class FlyoutKind { Calendar, ActionCenter }

/**
 * The small settings card: accent colour + which extra cards / sections are visible.
 * Shown as its own floating card under the main one.
 */
@Composable
fun FlyoutAppearanceCard(
    prefs: FlyoutPrefs,
    kind: FlyoutKind,
    launcherAccent: Color,
    hazeState: dev.chrisbanes.haze.HazeState,
    t: FlyoutTokens,
    m: FlyoutMetrics,
    textScale: Float,
    onClose: () -> Unit
) {
    FlyoutCard(hazeState, t) {
        Row(
            Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 12.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Appearance", color = t.text, fontSize = m.font(14f, textScale),
                fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f)
            )
            FlyoutIconButton(FlyoutGlyph.Close, "Close", t, plain = true, onClick = onClose)
        }
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)) {
            Text("Accent color", color = t.textSecondary, fontSize = m.font(12f, textScale))
            Spacer(Modifier.height(10.dp))

            val options: List<Pair<String, Color>> =
                listOf("launcher" to launcherAccent) +
                    FlyoutAccentPresets.map { it.id to (if (t.isDark) it.dark else it.light) }
            options.chunked(4).forEach { rowItems ->
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    rowItems.forEach { (id, color) ->
                        val selected = prefs.accentId == id
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(color)
                                .then(if (selected) Modifier.border(2.dp, t.text, CircleShape) else Modifier)
                                .clickable { prefs.setAccent(id) },
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                FlyoutGlyphIcon(
                                    FlyoutGlyph.Check,
                                    if (color.luminance() > 0.40f) Color(0xE6000000) else Color.White,
                                    size = 16.dp
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
            }
            val selectedName = if (prefs.accentId == "launcher") "Launcher default"
            else FlyoutAccentPresets.firstOrNull { it.id == prefs.accentId }?.name ?: "Launcher default"
            Text(selectedName, color = t.textTertiary, fontSize = m.font(12f, textScale))
        }
        FlyoutDivider(t)
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp)) {
            when (kind) {
                FlyoutKind.Calendar -> {
                    ToggleRow("Notifications card", prefs.showNotifications, t, m, textScale) { prefs.updateShowNotifications(it) }
                    ToggleRow("Agenda", prefs.showAgenda, t, m, textScale) { prefs.updateShowAgenda(it) }
                    ToggleRow("Large clock in header", prefs.showClockHeader, t, m, textScale) { prefs.updateShowClockHeader(it) }
                    ToggleRow("Focus timer", prefs.showFocusBar, t, m, textScale) { prefs.updateShowFocusBar(it) }
                    ToggleRow("Week starts on Monday", prefs.weekStartsMonday, t, m, textScale) { prefs.updateWeekStartsMonday(it) }
                }
                FlyoutKind.ActionCenter -> {
                    ToggleRow("Music card", prefs.showMedia, t, m, textScale) { prefs.updateShowMedia(it) }
                }
            }
            ToggleRow("Show sample content", prefs.showSamples, t, m, textScale) { prefs.updateShowSamples(it) }
        }
    }
}

@Composable
private fun ToggleRow(
    label: String,
    checked: Boolean,
    t: FlyoutTokens,
    m: FlyoutMetrics,
    textScale: Float,
    onChange: (Boolean) -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable { onChange(!checked) }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = t.text, fontSize = m.font(13f, textScale), modifier = Modifier.weight(1f))
        FlyoutSwitch(checked, t, onChange)
    }
}
