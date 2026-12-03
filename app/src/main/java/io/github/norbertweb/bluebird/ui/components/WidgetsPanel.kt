package io.github.norbertweb.bluebird.ui.components

// Icons come from the shared FluentIcon object (FluentIcon.kt), which wraps
// the io.github.niyajali:fluentui-system-icons Compose Multiplatform library.
// Dependency (module build.gradle.kts):
//     implementation("io.github.niyajali:fluentui-system-icons:1.0.1")
import io.github.norbertweb.bluebird.i18n.ui
import androidx.compose.ui.res.stringResource
import io.github.norbertweb.bluebird.R
import android.Manifest
import android.app.AlarmManager
import android.app.AppOpsManager
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.session.MediaSessionManager
import android.net.TrafficStats
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.CalendarContract
import android.provider.MediaStore
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toArgb
import kotlinx.coroutines.withTimeoutOrNull
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.ui.unit.DpOffset
import androidx.core.graphics.drawable.toBitmap
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import coil.compose.AsyncImage
import io.github.norbertweb.bluebird.LauncherUiState
import io.github.norbertweb.bluebird.LauncherScreen
import io.github.norbertweb.bluebird.LauncherViewModel
import io.github.norbertweb.bluebird.ui.theme.LocalIsDarkTheme
import io.github.norbertweb.bluebird.ui.theme.LocalTextScale
import io.github.norbertweb.bluebird.ui.theme.bluebirdColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.roundToInt
import androidx.compose.material3.Slider
import androidx.compose.animation.animateContentSize
import androidx.compose.material3.SliderDefaults
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.unit.Dp
import java.util.TimeZone

// ─── Persistence helpers ──────────────────────────────────────────────────────

private fun Context.widgetPrefs() = getSharedPreferences("widget_prefs", Context.MODE_PRIVATE)

private fun saveTodos(context: Context, tasks: List<TodoTask>) {
    val json = org.json.JSONArray().apply {
        tasks.forEach { t ->
            put(JSONObject().apply {
                put("id", t.id)
                put("text", t.text)
                put("done", t.done)
                put("priority", t.priority.name)
                put("dueAt", t.dueAt ?: JSONObject.NULL)
            })
        }
    }
    context.widgetPrefs().edit().putString("todos", json.toString()).apply()
}

private fun loadTodos(context: Context): List<TodoTask> {
    val raw = context.widgetPrefs().getString("todos", null) ?: return emptyList()
    return try {
        val arr = org.json.JSONArray(raw)
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            // "id"/"priority"/"dueAt" are new fields — fall back gracefully so
            // to-dos saved by older versions of this widget still load fine.
            TodoTask(
                id       = o.optString("id").ifBlank { UUID.randomUUID().toString() },
                text     = o.getString("text"),
                done     = o.getBoolean("done"),
                priority = try {
                    TaskPriority.valueOf(o.optString("priority", TaskPriority.NONE.name))
                } catch (e: Exception) { TaskPriority.NONE },
                dueAt    = if (o.isNull("dueAt")) null else o.optLong("dueAt").takeIf { it > 0 }
            )
        }
    } catch (e: Exception) { emptyList() }
}

private fun saveTodoSortByPriority(context: Context, enabled: Boolean) {
    context.widgetPrefs().edit().putBoolean("todo_sort_by_priority", enabled).apply()
}

private fun loadTodoSortByPriority(context: Context): Boolean =
    context.widgetPrefs().getBoolean("todo_sort_by_priority", false)

private fun saveTodoFilter(context: Context, filter: String) {
    context.widgetPrefs().edit().putString("todo_filter", filter).apply()
}

private fun loadTodoFilter(context: Context): String =
    context.widgetPrefs().getString("todo_filter", "all") ?: "all"

// ─── Sticky notes ───────────────────────────────────────────────────────────

private fun saveStickyNotes(context: Context, notes: List<StickyNote>) {
    val json = org.json.JSONArray().apply {
        notes.forEach { n ->
            put(JSONObject().apply {
                put("id", n.id)
                put("text", n.text)
                put("color", n.colorHex)
            })
        }
    }
    context.widgetPrefs().edit().putString("sticky_notes", json.toString()).apply()
}

private fun loadStickyNotes(context: Context): List<StickyNote> {
    val raw = context.widgetPrefs().getString("sticky_notes", null) ?: return emptyList()
    return try {
        val arr = org.json.JSONArray(raw)
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            StickyNote(
                id       = o.optString("id").ifBlank { UUID.randomUUID().toString() },
                text     = o.getString("text"),
                colorHex = o.optString("color", StickyNoteColors.default)
            )
        }
    } catch (e: Exception) { emptyList() }
}

private fun saveWidgetOrder(context: Context, order: List<String>) {
    context.widgetPrefs().edit().putString("widget_order", order.joinToString(",")).apply()
}

private fun loadWidgetOrder(context: Context): List<String> {
    val default = listOf("clock","photos","todo","notes","alarm","network")
    val saved = context.widgetPrefs().getString("widget_order", null) ?: return default
    val savedList = saved.split(",").filter { it.isNotBlank() }
    val allowedBuiltIns = default.toSet()
    val cleaned = savedList.filter { it.startsWith("ext:") || it in allowedBuiltIns }
    // Keep saved order, remove retired built-ins, and append newly available ones.
    return (cleaned + default.filter { it !in cleaned })
}

// ─── External (third-party) app widgets ────────────────────────────────────
// Bound via AppWidgetHost. Represented in `widget_order` as "ext:<appWidgetId>"
// entries so they can be freely reordered alongside the built-in widgets.

private fun saveExternalWidgetIds(context: Context, ids: Set<Int>) {
    context.widgetPrefs().edit()
        .putStringSet("external_widget_ids", ids.map { it.toString() }.toSet())
        .apply()
}

private fun loadExternalWidgetIds(context: Context): Set<Int> =
    context.widgetPrefs().getStringSet("external_widget_ids", emptySet())
        ?.mapNotNull { it.toIntOrNull() }?.toSet() ?: emptySet()

private fun saveHiddenWidgets(context: Context, hidden: Set<String>) {
    context.widgetPrefs().edit().putStringSet("hidden_widgets", hidden).apply()
}

private fun loadHiddenWidgets(context: Context): Set<String> =
    context.widgetPrefs().getStringSet("hidden_widgets", emptySet()) ?: emptySet()

// ─── Pinned widgets ─────────────────────────────────────────────────────────
// Pinned widgets always render first, above the rest of the (still freely
// reorderable) list — the same "pin to top" idea as a pinned Slack channel
// or a pinned home-screen app.

private fun savePinnedWidgets(context: Context, pinned: Set<String>) {
    context.widgetPrefs().edit().putStringSet("pinned_widgets", pinned).apply()
}

private fun loadPinnedWidgets(context: Context): Set<String> =
    context.widgetPrefs().getStringSet("pinned_widgets", emptySet()) ?: emptySet()

// ─── Compact density ────────────────────────────────────────────────────────

private fun saveWidgetSize(context: Context, widgetId: Int, size: String) {
    context.widgetPrefs().edit().putString("widget_size_$widgetId", size).apply()
}

private fun loadWidgetSize(context: Context, widgetId: Int): String =
    context.widgetPrefs().getString("widget_size_$widgetId", "S") ?: "S"

private fun saveCompactDensity(context: Context, compact: Boolean) {
    context.widgetPrefs().edit().putBoolean("compact_density", compact).apply()
}

private fun loadCompactDensity(context: Context): Boolean =
    context.widgetPrefs().getBoolean("compact_density", false)

// ─── Dynamic (wallpaper-matched) color ──────────────────────────────────────
// Only meaningful on Android 12+ (S), where the system exposes a
// wallpaper-derived Material You palette. Defaults to on when available.

private fun saveDynamicColorEnabled(context: Context, enabled: Boolean) {
    context.widgetPrefs().edit().putBoolean("dynamic_color_enabled", enabled).apply()
}

private fun loadDynamicColorEnabled(context: Context): Boolean =
    context.widgetPrefs().getBoolean("dynamic_color_enabled", true)

// ═════════════════════════════════════════════════════════════════════════════
//  WIDGET BOARD — DESIGN SYSTEM
//  Surface, text and accent tokens for the dark and light themes. Every card,
//  tile, link and button in this file reads from here, so the whole board can be
//  re-tuned in one place.
// ═════════════════════════════════════════════════════════════════════════════

private object W11 {
    // ── Text (primary / secondary / tertiary) ──
    fun textPrimary(dark: Boolean)   = if (dark) Color(0xFFFFFFFF) else Color(0xE4000000)
    fun textSecondary(dark: Boolean) = if (dark) Color(0xC5FFFFFF) else Color(0x9E000000)
    fun textTertiary(dark: Boolean)  = if (dark) Color(0x8BFFFFFF) else Color(0x72000000)

    // ── Accent ──
    fun accent(dark: Boolean)   = if (dark) Color(0xFF60CDFF) else Color(0xFF0067C0)
    fun onAccent(dark: Boolean) = if (dark) Color(0xE6000000) else Color(0xFFFFFFFF)
    /** Hyperlink text ("Take the quiz", "See more…") */
    fun link(dark: Boolean)     = if (dark) Color(0xFF60CDFF) else Color(0xFF005FB8)

    // ── Surfaces ──
    /** Opaque fallback of the frosted board behind the cards. */
    fun panelSolid(dark: Boolean) = if (dark) Color(0xFF202020) else Color(0xFFEEF1F6)
    /** Opaque card (Solid style, or when transparency effects are off). */
    fun cardSolid(dark: Boolean)  = if (dark) Color(0xFF2B2B2B) else Color(0xFFFBFCFE)
    fun sheetBody(dark: Boolean)  = if (dark) Color(0xFF242424) else Color(0xFFF6F7FA)

    /** Only used by the "Outlined" card style and by controls that need a visible edge. */
    fun outlineStroke(dark: Boolean) = if (dark) Color(0x38FFFFFF) else Color(0x33000000)

    /** Inner tile used inside a card (stock rows, "Local Disk" box, clock tile …). Borderless. */
    fun tileFill(dark: Boolean)    = if (dark) Color(0x12FFFFFF) else Color(0xB8FFFFFF)
    fun tileFillRaised(dark: Boolean) = if (dark) Color(0x1FFFFFFF) else Color(0xFFFFFFFF)
    fun segmentTrack(dark: Boolean) = if (dark) Color(0x33000000) else Color(0x0F000000)

    fun divider(dark: Boolean)     = if (dark) Color(0x15FFFFFF) else Color(0x0F000000)

    /** Deep-blue tile used by the second World Clock zone. */
    fun navyTile(dark: Boolean)    = if (dark) Color(0xFF1B2B52) else Color(0xFF1F2F5A)
}

// ─── Accent presets ─────────────────────────────────────────────────────────
// 0 = default blue, 1 = the launcher's own accent, 2.. = the presets below.
private val ACCENT_PRESETS = listOf(
    "Sky" to Color(0xFF4CC2FF),
    "Indigo" to Color(0xFF7A8BFF),
    "Violet" to Color(0xFFB16CF0),
    "Rose" to Color(0xFFFF6FA5),
    "Amber" to Color(0xFFFFA43D),
    "Green" to Color(0xFF3DCB8C)
)

private fun resolveWidgetAccent(s: WidgetStyleSettings, dark: Boolean, launcher: Color): Color = when {
    s.accentChoice == 0 -> W11.accent(dark)
    s.accentChoice == 1 -> launcher
    else -> {
        val base = ACCENT_PRESETS.getOrNull(s.accentChoice - 2)?.second ?: W11.accent(dark)
        // Presets are tuned for dark surfaces; deepen them a little on light ones for contrast.
        if (dark) base else androidx.compose.ui.graphics.lerp(base, Color.Black, 0.28f)
    }
}

// ─── Card styles ────────────────────────────────────────────────────────────

private enum class WidgetCardStyle(val label: String, val blurb: String) {
    ACRYLIC("Translucent", "Frosted cards with a smooth, layered surface."),
    FLOATING("Floating", "Borderless cards that float over the wallpaper, without a panel behind them."),
    SOLID("Solid", "Opaque cards with a soft, even surface."),
    OUTLINE("Outlined", "Transparent cards defined only by a fine outline.")
}

private data class WidgetStyleSettings(
    val cardStyle: WidgetCardStyle = WidgetCardStyle.ACRYLIC,
    /** Frosted panel behind the cards. The floating style turns it off. */
    val panelBackdrop: Boolean = true,
    /** 0..1, how opaque translucent cards are. */
    val cardOpacity: Float = 0.4f,
    /** 0 = sharp (4dp), 1 = standard (8dp), 2 = rounded (14dp). */
    val cornerLevel: Int = 1,
    /** 0 = auto (by screen width), otherwise 1..3. */
    val columns: Int = 0,
    /** 0 = narrow, 1 = standard, 2 = wide. */
    val widthLevel: Int = 1,
    val compact: Boolean = false,
    /** 0 = default, 1 = launcher accent, 2.. = ACCENT_PRESETS. */
    val accentChoice: Int = 0,
    val animations: Boolean = true
)

private fun WidgetStyleSettings.cardCorner(): Dp = when (cornerLevel) { 0 -> 4.dp; 2 -> 14.dp; else -> 8.dp }

private fun loadWidgetStyleSettings(context: Context): WidgetStyleSettings {
    val p = context.widgetPrefs()
    val style = try {
        WidgetCardStyle.valueOf(p.getString("card_style", null) ?: WidgetCardStyle.ACRYLIC.name)
    } catch (e: Exception) { WidgetCardStyle.ACRYLIC }
    // Older versions stored a boolean "launcher_accent"; carry that choice over once.
    val accentChoice = if (p.contains("accent_choice")) p.getInt("accent_choice", 0)
                       else if (p.getBoolean("launcher_accent", false)) 1 else 0
    return WidgetStyleSettings(
        cardStyle     = style,
        panelBackdrop = p.getBoolean("panel_backdrop", true),
        cardOpacity   = p.getFloat("card_opacity", 0.4f).coerceIn(0f, 1f),
        cornerLevel   = p.getInt("corner_level", 1).coerceIn(0, 2),
        columns       = p.getInt("panel_columns", 0).coerceIn(0, 3),
        widthLevel    = p.getInt("panel_width_level", 1).coerceIn(0, 2),
        compact       = loadCompactDensity(context),
        accentChoice  = accentChoice.coerceIn(0, 1 + ACCENT_PRESETS.size),
        animations    = p.getBoolean("widget_animations", true)
    )
}

private fun saveWidgetStyleSettings(context: Context, s: WidgetStyleSettings) {
    context.widgetPrefs().edit()
        .putString("card_style", s.cardStyle.name)
        .putBoolean("panel_backdrop", s.panelBackdrop)
        .putFloat("card_opacity", s.cardOpacity)
        .putInt("corner_level", s.cornerLevel)
        .putInt("panel_columns", s.columns)
        .putInt("panel_width_level", s.widthLevel)
        .putInt("accent_choice", s.accentChoice)
        .putBoolean("widget_animations", s.animations)
        .apply()
    saveCompactDensity(context, s.compact)
}

private val LocalWidgetStyle = staticCompositionLocalOf { WidgetStyleSettings() }

// World Clock zones the second tile cycles through when tapped.
private val CLOCK_ZONES = listOf(
    "America/New_York", "Europe/London", "Asia/Tokyo", "Asia/Dubai",
    "Australia/Sydney", "America/Los_Angeles", "UTC"
)

private enum class TaskPriority(val label: String, val color: Color) {
    NONE("No priority", Color(0xFF9E9E9E)),
    LOW("Low", Color(0xFF66BB6A)),
    MEDIUM("Medium", Color(0xFFFFA726)),
    HIGH("High", Color(0xFFEF5350));

    fun next(): TaskPriority = values()[(ordinal + 1) % values().size]
}

private data class TodoTask(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val done: Boolean,
    val priority: TaskPriority = TaskPriority.NONE,
    val dueAt: Long? = null
)

private data class WeatherData(
    val city: String, val condition: String, val temp: Int,
    val high: Int, val low: Int, val forecast: List<DayForecast>
)
private data class DayForecast(val day: String, val icon: String, val high: Int, val low: Int)
private data class StockTicker(val symbol: String, val change: String, val price: String, val isUp: Boolean, val points: List<Float>)
private data class NewsArticle(val title: String, val source: String, val url: String)
private data class CalendarEvent(val title: String, val time: String, val color: Color)

// ─── Sticky notes ───────────────────────────────────────────────────────────

private data class StickyNote(val id: String, val text: String, val colorHex: String)

/** Classic pastel sticky-note palette, referenced by hex so it round-trips through JSON cleanly. */
private object StickyNoteColors {
    val palette = listOf(
        "#FFF9C4", // yellow
        "#F8BBD0", // pink
        "#BBDEFB", // blue
        "#C8E6C9", // green
        "#E1BEE7", // purple
        "#FFE0B2", // orange
    )
    val default get() = palette[0]
}

private fun stickyColor(hex: String): Color = try {
    Color(android.graphics.Color.parseColor(hex))
} catch (e: Exception) { Color(0xFFFFF9C4) }

/** Shared divider tone used inside widget cards. */
private fun widgetDividerColor(textColor: Color): Color = textColor.copy(alpha = 0.10f)

/** Two-slider "tune" glyph used for the widget settings button (drawn, no icon dependency). */
@Composable
private fun WidgetTuneGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(18.dp)) {
        val sw = 1.5.dp.toPx()
        val w = size.width
        val h = size.height
        drawLine(color, Offset(w * 0.10f, h * 0.32f), Offset(w * 0.90f, h * 0.32f), sw, StrokeCap.Round)
        drawLine(color, Offset(w * 0.10f, h * 0.68f), Offset(w * 0.90f, h * 0.68f), sw, StrokeCap.Round)
        drawCircle(color, 2.6.dp.toPx(), Offset(w * 0.66f, h * 0.32f))
        drawCircle(color, 2.6.dp.toPx(), Offset(w * 0.34f, h * 0.68f))
    }
}

/** Card header: small app glyph, title, and an optional trailing action. (Long press opens the card menu.) */
@Composable
private fun WidgetHeaderRaw(
    title: String,
    textColor: Color,
    textScale: Float,
    trailing: (@Composable () -> Unit)? = null,
    leading: @Composable () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 24.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        leading()
        Spacer(Modifier.width(8.dp))
        Text(
            title,
            color = textColor,
            fontSize = (12.5f * textScale).sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        trailing?.invoke()
    }
}

@Composable
private fun WidgetHeader(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    textColor: Color,
    textScale: Float,
    iconTint: Color? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    WidgetHeaderRaw(title, textColor, textScale, trailing) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint ?: textColor.copy(alpha = 0.78f),
            modifier = Modifier.size(16.dp)
        )
    }
}

/** Inner tile (the slightly lighter rounded box inside a card). */
@Composable
private fun WidgetTile(
    isDark: Boolean,
    modifier: Modifier = Modifier,
    corner: Dp = 4.dp,
    padding: Dp = 10.dp,
    fill: Color = W11.tileFill(isDark),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(corner)
    Column(
        modifier = modifier
            .clip(shape)
            .background(fill)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(padding),
        content = content
    )
}

/** Centered hyperlink-style text ("See more moments of the day"). */
@Composable
private fun WidgetLink(text: String, isDark: Boolean, textScale: Float, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(4.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = W11.link(isDark), fontSize = (12 * textScale).sp, fontWeight = FontWeight.Normal)
    }
}

/** Accent-filled button ("Boost" in the reference). */
@Composable
private fun WidgetAccentButton(text: String, isDark: Boolean, textScale: Float, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 32.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(LocalWidgetAccent.current)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = W11.onAccent(isDark), fontSize = (13 * textScale).sp, fontWeight = FontWeight.SemiBold)
    }
}

// ─── Widget IDs ───────────────────────────────────────────────────────────────

// Built-in widget ids. Third-party app widgets bound via AppWidgetHost are
// represented separately as "ext:<appWidgetId>" entries inside widgetOrder —
// they don't need a fixed slot here since their count is dynamic.
private val ALL_WIDGET_IDS = listOf(
    "clock", "photos", "todo", "notes", "alarm", "network"
)

private val WIDGET_LABELS = mapOf(
    "clock"      to "Clock",
    "photos"     to "Photos",
    "todo"       to "To Do",
    "notes"      to "Sticky Notes",
    "alarm"      to "Next Alarm",
    "network"    to "Network Speed"
)

// A small fixed palette, picked deterministically per widget id so every
// row gets a distinct, consistent identity color across sessions — the
// same trick iOS/Android settings screens use for app icons in a list.
private val WIDGET_SWATCH_HUES = listOf(210f, 265f, 152f, 28f, 338f, 190f, 48f, 300f)
private fun widgetAccentColor(id: String): Color {
    val hue = WIDGET_SWATCH_HUES[Math.floorMod(id.hashCode(), WIDGET_SWATCH_HUES.size)]
    val argb = android.graphics.Color.HSVToColor(floatArrayOf(hue, 0.58f, 0.93f))
    return Color(argb)
}

/** Real app name + icon for a hosted third-party widget, so the rearrange list can show "Google Keep" instead of a generic "App widget". */
private data class ExternalWidgetMeta(val label: String, val icon: android.graphics.Bitmap?)

private fun loadExternalWidgetMeta(context: Context, appWidgetManager: AppWidgetManager, widgetId: Int): ExternalWidgetMeta {
    val pm = context.packageManager
    return try {
        val info = appWidgetManager.getAppWidgetInfo(widgetId)
            ?: return ExternalWidgetMeta("Widget", null)
        val appInfo = pm.getApplicationInfo(info.provider.packageName, 0)
        val appLabel = pm.getApplicationLabel(appInfo).toString()
        val widgetLabel = try { info.loadLabel(pm) } catch (e: Exception) { "" }
        val label = if (widgetLabel.isNotBlank() && !widgetLabel.equals(appLabel, ignoreCase = true))
            "$appLabel \u2022 $widgetLabel" else appLabel
        val icon = try { info.loadIcon(context, 0)?.toBitmap(width = 96, height = 96) }
            catch (e: Exception) { try { appInfo.loadIcon(pm).toBitmap(width = 96, height = 96) } catch (e2: Exception) { null } }
        ExternalWidgetMeta(label, icon)
    } catch (e: Exception) {
        ExternalWidgetMeta("Widget", null)
    }
}

// ─────────────────────────────────────────────────────────
// Main Widget Panel
// ─────────────────────────────────────────────────────────
// A fixed host id for this panel's AppWidgetHost. Any small positive int is
// fine as long as it's unique within the app (only one widget surface hosts
// widgets here, so a constant is fine).
private const val BLUEBIRD_APPWIDGET_HOST_ID = 1042

// ─── Widget picker ──────────────────────────────────────────────────────────
// Modern two-step picker, like the system widget galleries:
//   1. a searchable list of every APP that offers widgets (icon, name, widget count);
//   2. choosing an app opens a swipeable gallery of ITS widgets, each page showing the widget's
//      name, the app's own description of it, a preview and its size, with "Add widget" below.
// We still go through the system only once, to ask for BIND_APPWIDGET permission on the exact
// widget chosen here, never to browse.

private data class WidgetProviderEntry(
    val info: android.appwidget.AppWidgetProviderInfo,
    val label: String,
    val description: String?,
    val preview: android.graphics.Bitmap?,
    val cols: Int,
    val rows: Int,
)

private data class WidgetAppGroup(
    val packageName: String,
    val appLabel: String,
    val icon: android.graphics.Bitmap?,
    val widgets: List<WidgetProviderEntry>,
)

/**
 * Draws any drawable into a bitmap no larger than [maxSide]. Widget previews can be huge (some
 * apps ship multi-megapixel previews) and loading them at full size for every provider at once
 * ran the launcher out of memory; this also copes with drawables that report no intrinsic size.
 */
private fun android.graphics.drawable.Drawable.toSafeBitmap(maxSide: Int): android.graphics.Bitmap? = try {
    val w = intrinsicWidth.takeIf { it > 0 } ?: maxSide
    val h = intrinsicHeight.takeIf { it > 0 } ?: maxSide
    val scale = minOf(1f, maxSide.toFloat() / maxOf(w, h))
    val bw = (w * scale).roundToInt().coerceAtLeast(1)
    val bh = (h * scale).roundToInt().coerceAtLeast(1)
    val bmp = android.graphics.Bitmap.createBitmap(bw, bh, android.graphics.Bitmap.Config.ARGB_8888)
    setBounds(0, 0, bw, bh)
    draw(android.graphics.Canvas(bmp))
    bmp
} catch (_: Throwable) { null }

/** Rough home-screen cell size (dp) used to turn a provider's minWidth/minHeight into "N×M". */
private fun widgetCells(sizeDp: Int): Int = ((sizeDp + 30) / 70).coerceIn(1, 6)

private fun loadWidgetGroups(context: Context, appWidgetManager: AppWidgetManager): List<WidgetAppGroup> {
    val pm = context.packageManager
    val densityDpi = context.resources.displayMetrics.densityDpi
    val entries = appWidgetManager.installedProviders.mapNotNull { info ->
        try {
            // Lock-screen-only widgets cannot be bound by a launcher.
            if ((info.widgetCategory and android.appwidget.AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN) == 0) return@mapNotNull null
            val pkg = info.provider.packageName
            val appInfo = pm.getApplicationInfo(pkg, 0)
            val appLabel = pm.getApplicationLabel(appInfo).toString()
            val label = runCatching { info.loadLabel(pm) }.getOrNull()?.takeIf { it.isNotBlank() } ?: appLabel
            val description = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
                runCatching { info.loadDescription(context)?.toString() }.getOrNull()?.takeIf { it.isNotBlank() } else null
            val preview = runCatching { info.loadPreviewImage(context, densityDpi) }.getOrNull()?.toSafeBitmap(560)
            Triple(
                pkg to (appLabel to runCatching { appInfo.loadIcon(pm) }.getOrNull()),
                info,
                WidgetProviderEntry(
                    info, label, description, preview,
                    widgetCells((info.minWidth / context.resources.displayMetrics.density).roundToInt()),
                    widgetCells((info.minHeight / context.resources.displayMetrics.density).roundToInt())
                )
            )
        } catch (e: Throwable) { null }
    }
    return entries.groupBy { it.first.first }.map { (pkg, items) ->
        val (appLabel, iconDrawable) = items.first().first.second
        // Two widgets from one app with the same name get their size appended, so the gallery
        // never shows two identical titles.
        val raw = items.map { it.third }
        val dupes = raw.groupBy { it.label }.filter { it.value.size > 1 }.keys
        WidgetAppGroup(
            packageName = pkg,
            appLabel = appLabel,
            icon = iconDrawable?.toSafeBitmap(96),
            widgets = raw.map { if (it.label in dupes) it.copy(label = "${it.label} (${it.cols}\u00D7${it.rows})") else it }
                .sortedBy { it.label.lowercase(Locale.getDefault()) }
        )
    }.sortedBy { it.appLabel.lowercase(Locale.getDefault()) }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun WidgetPickerSheet(
    isDark: Boolean,
    textColor: Color,
    textScale: Float,
    onDismiss: () -> Unit,
    onPick: (android.appwidget.AppWidgetProviderInfo) -> Unit,
) {
    val context = LocalContext.current
    val appWidgetManager = remember { AppWidgetManager.getInstance(context) }
    val sheetBg = W11.sheetBody(isDark)
    val accent = LocalWidgetAccent.current
    var query by remember { mutableStateOf("") }
    var groups by remember { mutableStateOf<List<WidgetAppGroup>?>(null) }
    var selectedPackage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        groups = withContext(Dispatchers.IO) {
            runCatching { loadWidgetGroups(context, appWidgetManager) }.getOrDefault(emptyList())
        }
    }
    val selected = groups?.firstOrNull { it.packageName == selectedPackage }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.40f))
            .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) { onDismiss() },
        contentAlignment = Alignment.BottomCenter
    ) {
        // Portrait phones: a shorter, wider sheet so the board stays visible behind it.
        // Landscape and tablets keep the tall layout.
        val portrait = maxHeight > maxWidth
        val sheetHeight = if (portrait) minOf(maxHeight * 0.64f, 600.dp).coerceAtLeast(minOf(maxHeight, 380.dp)) else maxHeight * 0.92f
        val previewHeight = (sheetHeight - 300.dp).coerceIn(130.dp, 280.dp)
        val sheetShape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
        Column(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxWidth()
                .height(sheetHeight)
                .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) {}
                .shadow(elevation = 24.dp, shape = sheetShape)
                .clip(sheetShape)
                .background(sheetBg)
        ) {
            // Grab handle
            Box(
                Modifier.align(Alignment.CenterHorizontally).padding(top = 8.dp)
                    .size(width = 36.dp, height = 4.dp).clip(RoundedCornerShape(2.dp)).background(textColor.copy(alpha = 0.25f))
            )

            // Header: back (detail page) + title + close
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (selected != null) {
                    IconButton(onClick = { selectedPackage = null }, modifier = Modifier.size(34.dp)) {
                        Icon(FluentIcon.ChevronRight, stringResource(R.string.setup_back), tint = textColor.copy(alpha = 0.85f),
                            modifier = Modifier.size(18.dp).rotate(180f))
                    }
                    Spacer(Modifier.width(4.dp))
                }
                Text(
                    selected?.appLabel ?: stringResource(R.string.add_a_widget),
                    color = textColor, fontSize = (18 * textScale).sp, fontWeight = FontWeight.SemiBold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDismiss, modifier = Modifier.size(34.dp)) {
                    Icon(FluentIcon.Dismiss, stringResource(R.string.close), tint = textColor.copy(alpha = 0.6f), modifier = Modifier.size(18.dp))
                }
            }

            if (selected == null) {
                // ── Page 1: apps that offer widgets ───────────────────────────
                Row(
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(textColor.copy(alpha = 0.07f))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(FluentIcon.Search, null, tint = textColor.copy(alpha = 0.5f), modifier = Modifier.size(16.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (query.isEmpty()) {
                            Text(stringResource(R.string.search_widgets_or_apps), color = textColor.copy(alpha = 0.45f), fontSize = (13.5f * textScale).sp)
                        }
                        BasicTextField(
                            value = query,
                            onValueChange = { query = it },
                            singleLine = true,
                            textStyle = androidx.compose.ui.text.TextStyle(
                                fontFamily = io.github.norbertweb.bluebird.ui.theme.LocalBluebirdFontFamily.current,
                                color = textColor, fontSize = (13.5f * textScale).sp
                            ),
                            cursorBrush = androidx.compose.ui.graphics.SolidColor(accent),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (query.isNotEmpty()) {
                        Icon(FluentIcon.Dismiss, stringResource(R.string.clear_search), tint = textColor.copy(alpha = 0.5f),
                            modifier = Modifier.size(14.dp).clickable { query = "" })
                    }
                }
                Spacer(Modifier.height(8.dp))

                val list = groups
                val filtered = remember(list, query) {
                    if (query.isBlank()) list.orEmpty() else list.orEmpty().filter { g ->
                        g.appLabel.contains(query, ignoreCase = true) || g.widgets.any { it.label.contains(query, ignoreCase = true) }
                    }
                }
                when {
                    list == null -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = accent, modifier = Modifier.size(28.dp))
                    }
                    filtered.isEmpty() -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text(stringResource(R.string.no_widgets_found), color = textColor.copy(alpha = 0.5f), fontSize = (13 * textScale).sp)
                    }
                    else -> LazyColumn(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        items(filtered, key = { it.packageName }) { group ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { selectedPackage = group.packageName }
                                    .padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Box(Modifier.size(44.dp).clip(RoundedCornerShape(10.dp)), contentAlignment = Alignment.Center) {
                                    if (group.icon != null) Image(bitmap = group.icon.asImageBitmap(), contentDescription = null, modifier = Modifier.fillMaxSize())
                                    else Icon(FluentIcon.Apps, null, tint = textColor.copy(alpha = 0.4f), modifier = Modifier.size(24.dp))
                                }
                                Column(Modifier.weight(1f)) {
                                    Text(group.appLabel, color = textColor, fontSize = (15 * textScale).sp, fontWeight = FontWeight.Medium,
                                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        if (group.widgets.size == 1) "1 widget" else "${group.widgets.size} widgets",
                                        color = textColor.copy(alpha = 0.55f), fontSize = (12 * textScale).sp
                                    )
                                }
                                Icon(FluentIcon.ChevronRight, null, tint = textColor.copy(alpha = 0.4f), modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            } else {
                // ── Page 2: swipe through this app's widgets ─────────────────
                val pagerState = androidx.compose.foundation.pager.rememberPagerState(pageCount = { selected.widgets.size })
                androidx.compose.foundation.pager.HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    pageSpacing = 12.dp
                ) { page ->
                    val w = selected.widgets[page]
                    Column(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp).verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Spacer(Modifier.height(8.dp))
                        Text(w.label, color = textColor, fontSize = (20 * textScale).sp, fontWeight = FontWeight.SemiBold,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            w.description ?: "Add ${w.label} from ${selected.appLabel} to your widgets panel.",
                            color = textColor.copy(alpha = 0.62f), fontSize = (13.5f * textScale).sp,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                        Spacer(Modifier.height(18.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(previewHeight)
                                .clip(RoundedCornerShape(16.dp))
                                .background(textColor.copy(alpha = if (isDark) 0.07f else 0.05f)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (w.preview != null) {
                                Image(bitmap = w.preview.asImageBitmap(), contentDescription = w.label,
                                    modifier = Modifier.padding(20.dp).fillMaxSize(),
                                    contentScale = androidx.compose.ui.layout.ContentScale.Fit)
                            } else if (selected.icon != null) {
                                Image(bitmap = selected.icon.asImageBitmap(), contentDescription = w.label,
                                    modifier = Modifier.size(64.dp).clip(RoundedCornerShape(14.dp)))
                            } else {
                                Icon(FluentIcon.Image, null, tint = textColor.copy(alpha = 0.3f), modifier = Modifier.size(40.dp))
                            }
                            Box(
                                modifier = Modifier.align(Alignment.TopEnd).padding(10.dp)
                                    .clip(RoundedCornerShape(6.dp)).background(Color.Black.copy(alpha = 0.55f))
                                    .padding(horizontal = 7.dp, vertical = 3.dp)
                            ) {
                                Text("${w.cols}\u00D7${w.rows}", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                }

                // Page dots (only when this app has more than one widget)
                if (selected.widgets.size > 1) {
                    Row(
                        Modifier.fillMaxWidth().padding(top = 10.dp),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        repeat(selected.widgets.size) { i ->
                            Box(
                                Modifier.padding(horizontal = 3.dp).size(7.dp).clip(CircleShape)
                                    .background(if (i == pagerState.currentPage) textColor.copy(alpha = 0.9f) else textColor.copy(alpha = 0.25f))
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth().padding(horizontal = 24.dp, vertical = 12.dp)
                        .height(44.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(accent)
                        .clickable { onPick(selected.widgets[pagerState.currentPage].info) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(stringResource(R.string.add_a_widget), color = W11.onAccent(isDark), fontSize = (15 * textScale).sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
fun WidgetsPanel(
    uiState: LauncherUiState,
    viewModel: LauncherViewModel,
    hazeState: dev.chrisbanes.haze.HazeState,
    accent: Color,
    modifier: Modifier = Modifier,
    // Defaults to actually opening the photo — openWindow() already reuses
    // an existing Image Viewer window instead of stacking a new one, so this
    // works out of the box without the caller needing to wire anything up.
    onOpenPhoto: (Uri) -> Unit = { uri ->
        viewModel.openWindow(LauncherScreen.IMAGE_VIEWER, extras = mapOf("filePath" to uri.toString()))
    }
) {
    val context    = LocalContext.current
    // Follows the system's light/dark setting directly instead of the app's
    // own theme toggle, so this panel always matches the rest of Android.
    val isDark     = LocalIsDarkTheme.current
    val textColor  = W11.textPrimary(isDark)
    val scope      = rememberCoroutineScope()
    val textScale  = LocalTextScale.current

    var isRefreshing  by remember { mutableStateOf(false) }
    var editMode      by remember { mutableStateOf(false) }
    var showWidgetPicker by remember { mutableStateOf(false) }
    var configurePendingId by remember { mutableStateOf(-1) }
    var widgetOrder   by remember { mutableStateOf(loadWidgetOrder(context)) }
    var hiddenWidgets by remember { mutableStateOf(loadHiddenWidgets(context).filter { it in ALL_WIDGET_IDS || it.startsWith("ext:") }.toSet()) }
    var externalIds   by remember { mutableStateOf(loadExternalWidgetIds(context)) }
    // Looked up once per set of external widgets so the edit panel can show
    // "Google Keep" instead of a generic "App widget" label.
    val externalMeta = remember(externalIds) {
        externalIds.associateWith { id -> loadExternalWidgetMeta(context, AppWidgetManager.getInstance(context), id) }
    }
    var pinnedWidgets by remember { mutableStateOf(loadPinnedWidgets(context).filter { it in ALL_WIDGET_IDS || it.startsWith("ext:") }.toSet()) }
    // ── Style settings (card style, columns, density, corners …) — persisted in widget_prefs ──
    var styleSettings by remember { mutableStateOf(loadWidgetStyleSettings(context)) }
    var showSettings by remember { mutableStateOf(false) }
    fun updateStyle(new: WidgetStyleSettings) {
        styleSettings = new
        saveWidgetStyleSettings(context, new)
    }
    // Default blue, the launcher's own accent, or one of the presets.
    val accentColor = resolveWidgetAccent(styleSettings, isDark, accent)
    val density = if (styleSettings.compact) WidgetDensity.COMPACT else WidgetDensity.COMFORTABLE

    // ── AppWidgetHost: lets this panel embed widgets from other installed apps ──
    val appWidgetManager = remember { AppWidgetManager.getInstance(context) }
    val appWidgetHost = remember { AppWidgetHost(context, BLUEBIRD_APPWIDGET_HOST_ID) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> safeStartListening(appWidgetHost)
                Lifecycle.Event.ON_STOP  -> safeStopListening(appWidgetHost)
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        safeStartListening(appWidgetHost)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            safeStopListening(appWidgetHost)
        }
    }

    fun addExternalWidget(id: Int) {
        externalIds = externalIds + id
        saveExternalWidgetIds(context, externalIds)
        val newOrder = widgetOrder + "ext:$id"
        widgetOrder = newOrder
        saveWidgetOrder(context, newOrder)
    }

    fun removeExternalWidget(id: Int) {
        appWidgetHost.deleteAppWidgetId(id)
        externalIds = externalIds - id
        saveExternalWidgetIds(context, externalIds)
        val newOrder = widgetOrder.filter { it != "ext:$id" }
        widgetOrder = newOrder
        saveWidgetOrder(context, newOrder)
    }

    // Step 2b: the widget's own configuration activity (e.g. "pick a
    // calendar", "pick a photo album") — only added to the panel once the
    // provider itself reports success, same as a real home screen.
    var configureEditing by remember { mutableStateOf(false) }
    var refreshAfterEdit by remember { mutableStateOf(0) }
    val configureLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val id = configurePendingId
        val editing = configureEditing
        configurePendingId = -1
        configureEditing = false
        if (id != -1) {
            when {
                // Editing an existing widget: whatever the user chose, the widget stays; just
                // make the host re-read it so the new settings show.
                editing -> refreshAfterEdit++
                result.resultCode == android.app.Activity.RESULT_OK -> addExternalWidget(id)
                else -> runCatching { appWidgetHost.deleteAppWidgetId(id) }
            }
        }
    }

    /** Starts a provider's own configuration screen. False if this device cannot open it. */
    fun launchConfigure(id: Int, provider: android.appwidget.AppWidgetProviderInfo, editing: Boolean): Boolean {
        configurePendingId = id
        configureEditing = editing
        return try {
            configureLauncher.launch(
                Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE).apply {
                    component = provider.configure
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                }
            )
            true
        } catch (e: Exception) {
            // Not exported / not found / blocked: never take the launcher down for it.
            configurePendingId = -1
            configureEditing = false
            false
        }
    }

    // Whether some part of the flow still needs the provider's own setup
    // screen (e.g. a calendar widget asking which calendar to show) before
    // it's actually added to the panel.
    fun finishAdding(id: Int, provider: android.appwidget.AppWidgetProviderInfo?) {
        if (provider?.configure != null) {
            if (!launchConfigure(id, provider, editing = false)) {
                // The setup screen cannot be opened, so the widget would stay blank. Add it
                // as-is: most widgets still work with their defaults.
                addExternalWidget(id)
            }
        } else {
            addExternalWidget(id)
        }
    }

    /** Long-press → Edit: reopen the widget's own settings (weather location, calendar, ...). */
    fun editWidget(id: Int) {
        val provider = runCatching { appWidgetManager.getAppWidgetInfo(id) }.getOrNull() ?: return
        if (provider.configure != null && !launchConfigure(id, provider, editing = true)) {
            android.widget.Toast.makeText(context, "This widget can't be edited here.", android.widget.Toast.LENGTH_SHORT).show()
        }
    }

    // Step 2 (only reached if the provider needed explicit bind approval):
    // the system asked the user a single yes/no "allow?" question scoped to
    // the exact widget already chosen in our own picker UI below — never a
    // browsing list.
    val bindLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val id = result.data?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, -1) ?: -1
        if (result.resultCode == android.app.Activity.RESULT_OK && id != -1) {
            finishAdding(id, appWidgetManager.getAppWidgetInfo(id))
        } else if (id != -1) {
            runCatching { appWidgetHost.deleteAppWidgetId(id) }
        }
    }

    // Step 1: our own picker (grid of real previews, grouped by app) has
    // already chosen a specific provider. Try to bind it directly — most
    // widgets are pre-approved for a launcher and this succeeds silently,
    // with zero system UI at all. Only fall back to asking the system for
    // permission when bindAppWidgetIdIfAllowed refuses.
    fun addProviderWidget(provider: android.appwidget.AppWidgetProviderInfo) {
        val newId = try { appWidgetHost.allocateAppWidgetId() } catch (e: Exception) {
            android.widget.Toast.makeText(context, "Couldn't add that widget.", android.widget.Toast.LENGTH_SHORT).show()
            showWidgetPicker = false
            return
        }
        val bound = try {
            appWidgetManager.bindAppWidgetIdIfAllowed(newId, provider.provider)
        } catch (e: Exception) { false }
        if (bound) {
            finishAdding(newId, provider)
        } else {
            try {
                bindLauncher.launch(
                    Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
                        putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, newId)
                        putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, provider.provider)
                    }
                )
            } catch (e: android.content.ActivityNotFoundException) {
                // Some devices/ROMs ship no widget-bind permission screen. Release the id we
                // allocated so it does not leak, and tell the user instead of crashing.
                runCatching { appWidgetHost.deleteAppWidgetId(newId) }
                android.widget.Toast.makeText(
                    context,
                    "This device does not allow Bluebird to host that widget.",
                    android.widget.Toast.LENGTH_LONG
                ).show()
            }
        }
        showWidgetPicker = false
    }

    // Refresh trigger — only widgets that support an explicit refresh observe it.
    var refreshTick by remember { mutableStateOf(0) }
    val visibleWidgetIds = remember(widgetOrder, hiddenWidgets, pinnedWidgets) {
        val visible = widgetOrder.filter { it !in hiddenWidgets }
        val pinned  = visible.filter { it in pinnedWidgets }
        val rest    = visible.filter { it !in pinnedWidgets }
        pinned + rest
    }
    val effectiveTextScale = textScale * density.textScaleMultiplier


    // Greeting + date shown at the top of the board, as the heading of the board.
    val dateText = remember { SimpleDateFormat("EEEE, MMMM d", Locale.getDefault()).format(Date()) }
    val greeting = remember { TimeGreetings.pick() }

    // Draws one widget (built-in or hosted) — shared by every column.
    val renderWidgetBody: @Composable (String) -> Unit = { id ->
        when {
            id.startsWith("ext:") -> {
                val widgetId = id.removePrefix("ext:").toIntOrNull()
                if (widgetId != null) {
                    ExternalAppWidget(
                        widgetId = widgetId,
                        host = appWidgetHost,
                        manager = appWidgetManager,
                        isDark = isDark,
                        refreshTick = refreshTick + refreshAfterEdit,
                        onRemove = { removeExternalWidget(widgetId) },
                        onEdit = { editWidget(widgetId) }
                    )
                }
            }
            else -> {
                // Built-in widgets: long-press (or the "···" button) for Pin / Hide.
                val builtInMenu: @Composable ColumnScope.(() -> Unit) -> Unit = { dismiss ->
                    BluebirdMenuItem(
                        text = { Text(if (id in pinnedWidgets) "Unpin from top" else "Pin to top") },
                        leadingIcon = { Icon(FluentIcon.Pin, null, modifier = Modifier.size(16.dp)) },
                        onClick = {
                            dismiss()
                            pinnedWidgets = if (id in pinnedWidgets) pinnedWidgets - id else pinnedWidgets + id
                            savePinnedWidgets(context, pinnedWidgets)
                        }
                    )
                    BluebirdMenuItem(
                        text = { Text(stringResource(R.string.remove), color = Color(0xFFE5484D)) },
                        leadingIcon = { Icon(FluentIcon.Dismiss, null, tint = Color(0xFFE5484D), modifier = Modifier.size(16.dp)) },
                        onClick = {
                            dismiss()
                            hiddenWidgets = hiddenWidgets + id
                            saveHiddenWidgets(context, hiddenWidgets)
                        }
                    )
                }
                WidgetContextHost(menu = builtInMenu) {
                    when (id) {
                        "clock"   -> ClockWidget(isDark, context, effectiveTextScale)
                        "photos"  -> PhotosWidget(isDark, context, effectiveTextScale, onOpenPhoto = onOpenPhoto)
                        "todo"    -> TodoWidget(isDark, context, effectiveTextScale)
                        "notes"   -> StickyNotesWidget(isDark, context, effectiveTextScale)
                        "alarm"   -> AlarmWidget(isDark, context, effectiveTextScale)
                        "network" -> NetworkSpeedWidget(isDark, effectiveTextScale)
                    }
                }
            }
        }
    }

    // Each card eases in once when it first appears, and animates when its content changes height.
    val renderWidget: @Composable (String) -> Unit = { id ->
        val anim = styleSettings.animations
        val appear = remember(id) { Animatable(if (anim) 0f else 1f) }
        LaunchedEffect(id, anim) {
            if (anim && appear.value < 1f) appear.animateTo(1f, tween(340, easing = FastOutSlowInEasing))
            else appear.snapTo(1f)
        }
        Box(
            Modifier
                .graphicsLayer { alpha = appear.value; translationY = (1f - appear.value) * 28f }
                .then(if (anim) Modifier.animateContentSize(spring(stiffness = Spring.StiffnessMediumLow)) else Modifier)
        ) { renderWidgetBody(id) }
    }

    CompositionLocalProvider(
        LocalWidgetAccent provides accentColor,
        LocalWidgetDensity provides density,
        LocalWidgetStyle provides styleSettings
    ) {
    // ── Adaptive board: 1 column on phones, 2 on large phones/foldables/small tablets,
    //    3 on big tablets / desktop windows. The user can force 1–3 in the settings. ──
    BoxWithConstraints(modifier.fillMaxHeight()) {
        val gap = density.itemSpacing
        val sidePad = 16.dp
        val minColumnWidth = 280.dp
        val fitCols = ((maxWidth - sidePad * 2 + gap) / (minColumnWidth + gap)).toInt().coerceIn(1, 3)
        val autoCols = when {
            maxWidth >= 960.dp -> 3
            maxWidth >= 620.dp -> 2
            else -> 1
        }.coerceAtMost(fitCols)
        val cols = if (styleSettings.columns == 0) autoCols else styleSettings.columns.coerceAtMost(fitCols)
        val widthFactor = when (styleSettings.widthLevel) { 0 -> 0.86f; 2 -> 1.2f; else -> 1f }
        val preferredColumnWidth = when (cols) { 1 -> 400.dp; 2 -> 340.dp; else -> 330.dp } * widthFactor
        val desiredWidth = preferredColumnWidth * cols + gap * (cols - 1) + sidePad * 2
        val panelWidth = minOf(maxWidth, desiredWidth)
        val panelCorner = (styleSettings.cardCorner() + 4.dp)

        // Greedy masonry: every widget goes into the currently shortest column (by rough height),
        // so columns stay balanced and the reading order stays left → right.
        val columnLists = remember(visibleWidgetIds, cols) {
            val heights = IntArray(cols)
            val lists = List(cols) { mutableListOf<String>() }
            visibleWidgetIds.forEach { id ->
                val est = when {
                    id.startsWith("ext:") -> 240
                    id == "clock" -> 190
                    id == "photos" -> 160
                    id == "todo" -> 280
                    id == "notes" -> 220
                    id == "alarm" -> 110
                    id == "network" -> 120
                    else -> 180
                }
                val target = heights.indices.minByOrNull { heights[it] } ?: 0
                lists[target].add(id)
                heights[target] += est + 12
            }
            lists
        }

        val panelContent: @Composable () -> Unit = {
            Column(modifier = Modifier.fillMaxSize()) {
                // ── Header (stays fixed while the cards scroll) ──────────────────
                val onBoard = styleSettings.panelBackdrop
                val headerRow: @Composable () -> Unit = {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = if (onBoard) sidePad else 14.dp, end = 8.dp,
                            top = if (onBoard) 14.dp else 8.dp, bottom = if (onBoard) 10.dp else 8.dp
                        ),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            dateText,
                            color = W11.textSecondary(isDark),
                            fontSize = (11 * textScale).sp,
                            maxLines = 1, overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            ui(greeting.text),
                            color = textColor,
                            fontSize = (18 * textScale).sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1, overflow = TextOverflow.Ellipsis
                        )
                    }
                    // Add widget
                    IconButton(onClick = { showWidgetPicker = true }, modifier = Modifier.size(34.dp)) {
                        Icon(
                            imageVector = FluentIcon.Add,
                            contentDescription = stringResource(R.string.add_a_widget),
                            tint = textColor.copy(alpha = 0.78f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    // Refresh — a single determinate spin, not a looping animation.
                    val rotation = remember { Animatable(0f) }
                    IconButton(onClick = {
                        if (!isRefreshing) {
                            isRefreshing = true
                            refreshTick++
                            scope.launch {
                                rotation.snapTo(0f)
                                rotation.animateTo(360f, tween(450, easing = FastOutSlowInEasing))
                                isRefreshing = false
                            }
                        }
                    }, modifier = Modifier.size(34.dp)) {
                        Icon(
                            imageVector = FluentIcon.ArrowSync,
                            contentDescription = stringResource(R.string.refresh_widgets),
                            tint = textColor.copy(alpha = 0.78f),
                            modifier = Modifier.size(18.dp).rotate(rotation.value)
                        )
                    }
                    // Edit / Done
                    IconButton(onClick = { editMode = !editMode }, modifier = Modifier.size(34.dp)) {
                        Icon(
                            imageVector = if (editMode) FluentIcon.Checkmark else FluentIcon.Edit,
                            contentDescription = if (editMode) stringResource(R.string.done_editing) else stringResource(R.string.edit_widgets),
                            tint = if (editMode) accentColor else textColor.copy(alpha = 0.78f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    // Widget settings (card style, columns, density …)
                    IconButton(onClick = { showSettings = true }, modifier = Modifier.size(34.dp)) {
                        WidgetTuneGlyph(textColor.copy(alpha = 0.78f))
                    }
                }
                }
                // Without the panel behind it, the header gets its own card so the date, greeting
                // and buttons stay legible over any wallpaper.
                if (onBoard) headerRow() else Box(
                    Modifier.fillMaxWidth().padding(start = sidePad, end = sidePad, top = 12.dp, bottom = 10.dp)
                ) { WidgetSurface(isDark = isDark, contentPadding = 0.dp) { headerRow() } }

                // ── Scrolling card area ──────────────────────────────────────────
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(start = sidePad, end = sidePad, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(gap)
                ) {
                    // Edit mode: visibility toggles + drag-to-reorder + add widget
                    AnimatedVisibility(visible = editMode) {
                        WidgetEditPanel(
                            order       = widgetOrder,
                            hidden      = hiddenWidgets,
                            pinned      = pinnedWidgets,
                            isDark      = isDark,
                            textColor   = textColor,
                            textScale   = textScale,
                            externalMeta = externalMeta,
                            onToggle    = { id ->
                                hiddenWidgets = if (id in hiddenWidgets)
                                    hiddenWidgets - id else hiddenWidgets + id
                                saveHiddenWidgets(context, hiddenWidgets)
                            },
                            onTogglePin = { id ->
                                pinnedWidgets = if (id in pinnedWidgets)
                                    pinnedWidgets - id else pinnedWidgets + id
                                savePinnedWidgets(context, pinnedWidgets)
                            },
                            onReorder   = { newOrder ->
                                widgetOrder = newOrder
                                saveWidgetOrder(context, newOrder)
                            },
                            onRemoveExternal = { id -> removeExternalWidget(id) },
                            onAddWidget = { showWidgetPicker = true }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(gap),
                        verticalAlignment = Alignment.Top
                    ) {
                        columnLists.forEach { ids ->
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(gap)
                            ) {
                                ids.forEach { id -> key(id) { renderWidget(id) } }
                            }
                        }
                    }
                }
            }
        }

        if (styleSettings.panelBackdrop) {
            AcrylicSurface(
                modifier = Modifier.width(panelWidth).fillMaxHeight(),
                isDark = isDark, accent = accent, cornerRadius = panelCorner,
                hazeState = hazeState,
                solidBody = W11.panelSolid(isDark)
            ) {
                Box(Modifier.fillMaxSize()) {
                    // Soft sheen at the top of the panel for a smoother, layered surface.
                    Box(
                        Modifier.fillMaxSize().background(
                            Brush.verticalGradient(listOf(Color.White.copy(alpha = if (isDark) 0.045f else 0.35f), Color.Transparent))
                        )
                    )
                    panelContent()
                }
            }
        } else {
            // "Floating" layout: no board at all — the cards float straight over the wallpaper.
            Box(modifier = Modifier.width(panelWidth).fillMaxHeight()) { panelContent() }
        }

        if (showWidgetPicker) {
            WidgetPickerSheet(
                isDark = isDark,
                textColor = textColor,
                textScale = textScale,
                onDismiss = { showWidgetPicker = false },
                onPick = { provider -> addProviderWidget(provider) }
            )
        }

        if (showSettings) {
            WidgetSettingsSheet(
                isDark = isDark,
                settings = styleSettings,
                launcherAccent = accent,
                textScale = textScale,
                onChange = { updateStyle(it) },
                onReset = { updateStyle(WidgetStyleSettings()) },
                onDismiss = { showSettings = false }
            )
        }
    }
    }
}


// ─────────────────────────────────────────────────────────
// Widget settings — card style, layout, appearance, behavior
// ─────────────────────────────────────────────────────────

@Composable
private fun WidgetSegmented(
    options: List<String>,
    selected: Int,
    isDark: Boolean,
    textScale: Float,
    onSelect: (Int) -> Unit
) {
    val accent = LocalWidgetAccent.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(W11.segmentTrack(isDark))
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        options.forEachIndexed { i, label ->
            val sel = i == selected
            val bg by animateColorAsState(if (sel) accent else Color.Transparent, tween(180), label = "seg")
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(6.dp))
                    .background(bg)
                    .clickable { onSelect(i) }
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    label,
                    color = if (sel) W11.onAccent(isDark) else W11.textSecondary(isDark),
                    fontSize = (12 * textScale).sp,
                    fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Medium,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/** Small icon-sized preview of a card style, shown on the style picker. */
@Composable
private fun WidgetStyleThumb(style: WidgetCardStyle, selected: Boolean, isDark: Boolean) {
    val accent = LocalWidgetAccent.current
    val outer = RoundedCornerShape(10.dp)
    val cardShape = RoundedCornerShape(5.dp)
    val hasBoard = style != WidgetCardStyle.FLOATING
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .clip(outer)
            .background(Brush.linearGradient(listOf(Color(0xFF0A3A8C), Color(0xFF1A7FD4), Color(0xFF14286B))))
            .then(if (selected) Modifier.border(2.dp, accent, outer) else Modifier)
            .padding(if (hasBoard) 5.dp else 8.dp)
    ) {
        val inner: @Composable () -> Unit = {
            Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                repeat(2) {
                    val cardMod = Modifier.weight(1f).fillMaxHeight()
                    val styled = when (style) {
                        WidgetCardStyle.ACRYLIC -> cardMod.clip(cardShape)
                            .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.22f), Color.White.copy(alpha = 0.12f))))
                        WidgetCardStyle.FLOATING -> cardMod
                            .shadow(4.dp, cardShape)
                            .clip(cardShape)
                            .background(Color.White.copy(alpha = 0.24f))
                        WidgetCardStyle.SOLID -> cardMod.clip(cardShape)
                            .background(Color(0xFF2B2B2B))
                        WidgetCardStyle.OUTLINE -> cardMod.clip(cardShape)
                            .border(1.dp, Color.White.copy(alpha = 0.55f), cardShape)
                    }
                    Box(styled.padding(4.dp)) {
                        Box(
                            Modifier.fillMaxWidth(0.6f).height(3.dp)
                                .clip(RoundedCornerShape(2.dp)).background(Color.White.copy(alpha = 0.6f))
                        )
                    }
                }
            }
        }
        if (hasBoard) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xCC1C1C1C))
                    .padding(4.dp)
            ) { inner() }
        } else {
            inner()
        }
    }
}

/** Live preview: a miniature board that reflects the current settings as they are changed. */
@Composable
private fun WidgetSettingsPreview(s: WidgetStyleSettings, isDark: Boolean, accent: Color) {
    val corner = minOf(s.cardCorner(), 10.dp)
    val shape = RoundedCornerShape(corner)
    val level = s.cardOpacity
    val barColor = if (s.cardStyle == WidgetCardStyle.SOLID && !isDark) Color(0x66000000) else Color.White.copy(alpha = 0.62f)

    @Composable
    fun MiniCard(modifier: Modifier, withButton: Boolean = false) {
        val base = when (s.cardStyle) {
            WidgetCardStyle.ACRYLIC -> modifier.clip(shape)
                .background(Brush.verticalGradient(listOf(
                    Color.White.copy(alpha = 0.12f + 0.16f * level),
                    Color.White.copy(alpha = 0.06f + 0.10f * level)
                )))
            WidgetCardStyle.FLOATING -> modifier.shadow(6.dp, shape).clip(shape)
                .background(Color.White.copy(alpha = 0.18f + 0.12f * level))
            WidgetCardStyle.SOLID -> modifier.shadow(3.dp, shape).clip(shape)
                .background(W11.cardSolid(isDark))
            WidgetCardStyle.OUTLINE -> modifier.clip(shape)
                .border(1.dp, Color.White.copy(alpha = 0.55f), shape)
        }
        Column(base.padding(7.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(Modifier.size(6.dp).clip(CircleShape).background(accent))
                Box(Modifier.fillMaxWidth(0.45f).height(3.dp).clip(RoundedCornerShape(2.dp)).background(barColor))
            }
            Box(Modifier.fillMaxWidth(0.85f).height(3.dp).clip(RoundedCornerShape(2.dp)).background(barColor.copy(alpha = 0.35f)))
            if (withButton) {
                Spacer(Modifier.weight(1f))
                Box(Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(3.dp)).background(accent))
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(176.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF0A3A8C), Color(0xFF1A7FD4), Color(0xFF14286B))))
    ) {
        val content: @Composable () -> Unit = {
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                MiniCard(Modifier.fillMaxWidth().height(34.dp))
                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        MiniCard(Modifier.fillMaxWidth().weight(1.25f), withButton = true)
                        MiniCard(Modifier.fillMaxWidth().weight(0.75f))
                    }
                    Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        MiniCard(Modifier.fillMaxWidth().weight(0.75f))
                        MiniCard(Modifier.fillMaxWidth().weight(1.25f), withButton = true)
                    }
                }
            }
        }
        if (s.panelBackdrop) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(8.dp)
                    .clip(RoundedCornerShape(corner + 4.dp))
                    .background(if (isDark) Color(0xD01C1C1C) else Color(0xD0EEF1F6))
                    .padding(8.dp)
            ) { content() }
        } else {
            Box(Modifier.fillMaxSize().padding(14.dp)) { content() }
        }
    }
}

@Composable
private fun WidgetSettingsSheet(
    isDark: Boolean,
    settings: WidgetStyleSettings,
    launcherAccent: Color,
    textScale: Float,
    onChange: (WidgetStyleSettings) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit
) {
    val textP = W11.textPrimary(isDark)
    val textS = W11.textSecondary(isDark)
    val textT = W11.textTertiary(isDark)
    val accent = LocalWidgetAccent.current
    val sheetShape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
    val groupShape = RoundedCornerShape(12.dp)

    @Composable
    fun SectionLabel(text: String) {
        Text(
            text.uppercase(Locale.getDefault()), color = textT, fontSize = (10.5f * textScale).sp,
            fontWeight = FontWeight.SemiBold, letterSpacing = 0.8.sp,
            modifier = Modifier.padding(top = 10.dp, start = 4.dp)
        )
    }

    @Composable
    fun Group(content: @Composable ColumnScope.() -> Unit) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(groupShape)
                .background(W11.tileFill(isDark))
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            content = content
        )
    }

    @Composable
    fun Labeled(title: String, subtitle: String? = null, content: @Composable () -> Unit) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Column {
                Text(title, color = textP, fontSize = (13.5f * textScale).sp, fontWeight = FontWeight.Medium)
                if (subtitle != null) Text(subtitle, color = textT, fontSize = (11.5f * textScale).sp)
            }
            content()
        }
    }

    @Composable
    fun SwitchRow(title: String, subtitle: String, checked: Boolean, onChecked: (Boolean) -> Unit) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).padding(end = 12.dp)) {
                Text(title, color = textP, fontSize = (13.5f * textScale).sp, fontWeight = FontWeight.Medium)
                Text(subtitle, color = textT, fontSize = (11.5f * textScale).sp)
            }
            Switch(
                checked = checked,
                onCheckedChange = onChecked,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = W11.onAccent(isDark),
                    checkedTrackColor = accent,
                    checkedBorderColor = Color.Transparent,
                    uncheckedThumbColor = textS,
                    uncheckedTrackColor = Color.Transparent,
                    uncheckedBorderColor = textS
                )
            )
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.40f))
            .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) { onDismiss() },
        contentAlignment = Alignment.BottomCenter
    ) {
        // Portrait phones get a shorter sheet (the board stays visible behind it);
        // landscape and tablets use more of the height.
        val portrait = maxHeight > maxWidth
        val sheetHeight = if (portrait) minOf(maxHeight * 0.82f, 720.dp) else maxHeight * 0.94f

        Column(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxWidth()
                .height(sheetHeight)
                .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) {}
                .shadow(elevation = 24.dp, shape = sheetShape)
                .clip(sheetShape)
                .background(W11.sheetBody(isDark))
        ) {
            Box(
                Modifier.align(Alignment.CenterHorizontally).padding(top = 8.dp)
                    .size(width = 36.dp, height = 4.dp).clip(RoundedCornerShape(2.dp)).background(textP.copy(alpha = 0.25f))
            )
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 8.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Widget settings", color = textP, fontSize = (18 * textScale).sp, fontWeight = FontWeight.SemiBold)
                    Text("Choose how widgets look and behave.", color = textT, fontSize = (12 * textScale).sp)
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(36.dp)) {
                    Icon(FluentIcon.Dismiss, stringResource(R.string.close), tint = textP.copy(alpha = 0.8f), modifier = Modifier.size(18.dp))
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                WidgetSettingsPreview(settings, isDark, accent)

                // ── Card style ──
                SectionLabel("Card style")
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WidgetCardStyle.values().forEach { style ->
                        val sel = style == settings.cardStyle
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    // The floating style has no panel behind the cards; every other style keeps it.
                                    onChange(settings.copy(cardStyle = style, panelBackdrop = style != WidgetCardStyle.FLOATING))
                                },
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            WidgetStyleThumb(style, sel, isDark)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                style.label,
                                color = if (sel) accent else textS,
                                fontSize = (11.5f * textScale).sp,
                                fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Medium,
                                maxLines = 1
                            )
                        }
                    }
                }
                Text(settings.cardStyle.blurb, color = textT, fontSize = (11.5f * textScale).sp, modifier = Modifier.padding(horizontal = 4.dp))

                // ── Layout ──
                SectionLabel("Layout")
                Group {
                    SwitchRow("Panel background", "A frosted panel behind the cards.", settings.panelBackdrop) {
                        onChange(settings.copy(panelBackdrop = it))
                    }
                    HorizontalDivider(color = W11.divider(isDark), thickness = 0.5.dp)
                    Labeled("Columns", "Auto adapts to the screen width.") {
                        WidgetSegmented(listOf("Auto", "1", "2", "3"), settings.columns, isDark, textScale) {
                            onChange(settings.copy(columns = it))
                        }
                    }
                    Labeled("Panel width") {
                        WidgetSegmented(listOf("Narrow", "Standard", "Wide"), settings.widthLevel, isDark, textScale) {
                            onChange(settings.copy(widthLevel = it))
                        }
                    }
                    Labeled("Density") {
                        WidgetSegmented(listOf("Comfortable", "Compact"), if (settings.compact) 1 else 0, isDark, textScale) {
                            onChange(settings.copy(compact = it == 1))
                        }
                    }
                }

                // ── Appearance ──
                SectionLabel("Appearance")
                Group {
                    Labeled("Corner radius") {
                        WidgetSegmented(listOf("Sharp", "Standard", "Rounded"), settings.cornerLevel, isDark, textScale) {
                            onChange(settings.copy(cornerLevel = it))
                        }
                    }
                    Labeled("Card opacity  ${(settings.cardOpacity * 100).roundToInt()}%", "Applies to translucent and floating cards while transparency effects are on.") {
                        Slider(
                            value = settings.cardOpacity,
                            onValueChange = { onChange(settings.copy(cardOpacity = it)) },
                            colors = SliderDefaults.colors(
                                thumbColor = accent,
                                activeTrackColor = accent,
                                inactiveTrackColor = W11.divider(isDark)
                            )
                        )
                    }
                    val accentName = when (settings.accentChoice) {
                        0 -> "Default"
                        1 -> "Launcher accent"
                        else -> ACCENT_PRESETS.getOrNull(settings.accentChoice - 2)?.first ?: "Default"
                    }
                    Labeled("Accent color", accentName) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            (0..(1 + ACCENT_PRESETS.size)).forEach { choice ->
                                val swatch = resolveWidgetAccent(settings.copy(accentChoice = choice), isDark, launcherAccent)
                                val sel = settings.accentChoice == choice
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .then(if (sel) Modifier.border(2.dp, textP, CircleShape) else Modifier)
                                        .padding(if (sel) 3.dp else 0.dp)
                                        .clip(CircleShape)
                                        .background(swatch)
                                        .clickable { onChange(settings.copy(accentChoice = choice)) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (sel) Icon(FluentIcon.Checkmark, null, tint = W11.onAccent(isDark), modifier = Modifier.size(14.dp))
                                }
                            }
                        }
                    }
                }

                // ── Behavior ──
                SectionLabel("Behavior")
                Group {
                    SwitchRow("Animations", "Smooth entrance and layout transitions for cards.", settings.animations) {
                        onChange(settings.copy(animations = it))
                    }
                }
                Spacer(Modifier.height(4.dp))
            }

            // ── Footer ──
            HorizontalDivider(color = W11.divider(isDark), thickness = 0.5.dp)
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 40.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(W11.segmentTrack(isDark))
                        .clickable { onReset() },
                    contentAlignment = Alignment.Center
                ) {
                    Text("Restore defaults", color = textP, fontSize = (13.5f * textScale).sp, fontWeight = FontWeight.Medium)
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 40.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(accent)
                        .clickable { onDismiss() },
                    contentAlignment = Alignment.Center
                ) {
                    Text("Done", color = W11.onAccent(isDark), fontSize = (13.5f * textScale).sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────
// Long-press menu shared by every widget
// ─────────────────────────────────────────────────────────

/**
 * Detects a long press without stealing taps or scrolls: it watches in the Initial pass, only
 * fires if the finger stays put for the long-press timeout, and then swallows the rest of that
 * touch so the widget underneath does not also receive a click. Works over hosted third-party
 * widgets (AndroidView), which handle their own touches.
 */
private fun Modifier.widgetLongPress(onLongPress: (Offset) -> Unit): Modifier = pointerInput(Unit) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        val completedEarly = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val change = event.changes.firstOrNull { it.id == down.id } ?: return@withTimeoutOrNull true
                if (!change.pressed) return@withTimeoutOrNull true
                if ((change.position - down.position).getDistance() > viewConfiguration.touchSlop) return@withTimeoutOrNull true
            }
            @Suppress("UNREACHABLE_CODE") false
        }
        if (completedEarly == null) {
            // Timed out while still pressed and still: that is a long press.
            onLongPress(down.position)
            do {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                event.changes.forEach { it.consume() }
            } while (event.changes.any { it.pressed })
        }
    }
}

/**
 * Wraps a widget so a long press opens a small context menu next to the finger
 * (pin, hide, resize, edit, remove).
 */
@Composable
private fun WidgetContextHost(
    menu: @Composable ColumnScope.(dismiss: () -> Unit) -> Unit,
    content: @Composable () -> Unit
) {
    val density = LocalDensity.current
    var showMenu by remember { mutableStateOf(false) }
    var touch by remember { mutableStateOf(Offset.Zero) }
    var heightPx by remember { mutableStateOf(0) }
    Box(
        Modifier
            .onSizeChanged { heightPx = it.height }
            .widgetLongPress { pos -> touch = pos; showMenu = true }
    ) {
        content()
        // The menu is anchored to this Box's bottom-left, so shift it up to where the finger is.
        val offset = with(density) { DpOffset(touch.x.toDp(), (touch.y - heightPx).toDp()) }
        BluebirdDropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }, offset = offset) {
            menu { showMenu = false }
        }
    }
}

// ─────────────────────────────────────────────────────────
// External app widget host — renders a widget picked from another app exactly as the app
// designed it (no extra frame), with a long-press menu:
//   Resize (Small / Medium / Large, only if the widget allows vertical resizing)
//   Edit   (only if the widget has a settings screen it lets hosts reopen — weather, calendar...)
//   Remove
// ─────────────────────────────────────────────────────────
@Composable
private fun ExternalAppWidget(
    widgetId: Int,
    host: AppWidgetHost,
    manager: AppWidgetManager,
    isDark: Boolean,
    refreshTick: Int,
    onRemove: () -> Unit,
    onEdit: () -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val textColor = W11.textPrimary(isDark)
    val danger = Color(0xFFE5484D)
    val info = remember(widgetId, refreshTick) { runCatching { manager.getAppWidgetInfo(widgetId) }.getOrNull() }

    // The provider app was uninstalled or disabled: keep the slot so the user can remove it,
    // instead of silently drawing nothing forever.
    if (info == null) {
        WidgetContextHost(menu = { dismiss ->
            BluebirdMenuItem(
                text = { Text(stringResource(R.string.remove), color = danger) },
                leadingIcon = { Icon(FluentIcon.Dismiss, null, tint = danger, modifier = Modifier.size(16.dp)) },
                onClick = { dismiss(); onRemove() }
            )
        }) {
            WidgetCard(isDark) {
                Text("This widget is no longer available. Long-press to remove it.", color = W11.textSecondary(isDark), fontSize = 12.sp)
            }
        }
        return
    }

    var size by remember(widgetId) { mutableStateOf(loadWidgetSize(context, widgetId)) }
    val canResize = (info.resizeMode and android.appwidget.AppWidgetProviderInfo.RESIZE_VERTICAL) != 0
    val canEdit = info.configure != null && (
        Build.VERSION.SDK_INT < Build.VERSION_CODES.P ||
            (info.widgetFeatures and android.appwidget.AppWidgetProviderInfo.WIDGET_FEATURE_RECONFIGURABLE) != 0
        )

    // Provider sizes are PIXELS (the system already scaled them for this screen), not dp.
    val dm = context.resources.displayMetrics
    val minHeightDp = (info.minHeight / dm.density).roundToInt().coerceAtLeast(96)
    val minResizeDp = if (info.minResizeHeight > 0) (info.minResizeHeight / dm.density).roundToInt() else 0
    val maxResizeDp = if (info.maxResizeHeight > 0) (info.maxResizeHeight / dm.density).roundToInt() else 640
    val heightDp = remember(size, minHeightDp, minResizeDp, maxResizeDp, canResize) {
        if (!canResize) minHeightDp else {
            val wanted = when (size) { "L" -> minHeightDp * 2.4f; "M" -> minHeightDp * 1.6f; else -> minHeightDp.toFloat() }
            wanted.roundToInt().coerceIn(minOf(minHeightDp, maxOf(minResizeDp, 1)), maxOf(maxResizeDp, minHeightDp))
        }
    }

    var slotWidthPx by remember { mutableStateOf(0) }

    WidgetContextHost(menu = { dismiss ->
        if (canResize) {
            listOf("S" to "Small", "M" to "Medium", "L" to "Large").forEach { (code, label) ->
                BluebirdMenuItem(
                    text = { Text(label) },
                    leadingIcon = { if (size == code) Icon(FluentIcon.Checkmark, null, modifier = Modifier.size(16.dp)) },
                    onClick = { dismiss(); size = code; saveWidgetSize(context, widgetId, code) }
                )
            }
            BluebirdMenuDivider()
        }
        if (canEdit) {
            BluebirdMenuItem(
                text = { Text(stringResource(R.string.edit)) },
                leadingIcon = { Icon(FluentIcon.Edit, null, modifier = Modifier.size(16.dp)) },
                onClick = { dismiss(); onEdit() }
            )
        }
        BluebirdMenuItem(
            text = { Text(stringResource(R.string.remove), color = danger) },
            leadingIcon = { Icon(FluentIcon.Dismiss, null, tint = danger, modifier = Modifier.size(16.dp)) },
            onClick = { dismiss(); onRemove() }
        )
    }) {
        // The hosted widget is drawn as-is: no card frame, header or outline, so its own colors
        // and corners are never fought by a second surface. It is only clipped to the board's
        // corner radius so square legacy widgets still line up with the other cards.
        val hostShape = RoundedCornerShape(LocalWidgetStyle.current.cardCorner())
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(heightDp.dp)
                .onSizeChanged { slotWidthPx = it.width }
                .clip(hostShape)
        ) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    // A misbehaving provider can throw while its view is built. Show a note in
                    // its place; never let one widget take the whole launcher down.
                    try {
                        host.createView(ctx, widgetId, info).apply { setPadding(0, 0, 0, 0) }
                    } catch (e: Throwable) {
                        android.widget.TextView(ctx).apply {
                            text = "This widget can't be shown."
                            setTextColor(textColor.copy(alpha = 0.6f).toArgb())
                            gravity = android.view.Gravity.CENTER
                        }
                    }
                },
                update = { view ->
                    // RemoteViews only pick the right layout once they know how much room they
                    // have, so tell the widget its real size (in dp) whenever it changes.
                    if (slotWidthPx > 0 && view is android.appwidget.AppWidgetHostView) {
                        val widthDp = with(density) { slotWidthPx.toDp().value.toInt() }
                        runCatching { view.updateAppWidgetSize(Bundle(), widthDp, heightDp, widthDp, heightDp) }
                    }
                }
            )
        }
    }
}

// ─── Edit Panel (visibility, pin and drag-to-reorder) ───────────────────────

@Composable
private fun WidgetEditPanel(
    order: List<String>,
    hidden: Set<String>,
    pinned: Set<String>,
    isDark: Boolean,
    textColor: Color,
    textScale: Float,
    externalMeta: Map<Int, ExternalWidgetMeta>,
    onToggle: (String) -> Unit,
    onTogglePin: (String) -> Unit,
    onReorder: (List<String>) -> Unit,
    onRemoveExternal: (Int) -> Unit,
    onAddWidget: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val accent = LocalWidgetAccent.current
    val rowShape = RoundedCornerShape(6.dp)
    val gapPx = with(density) { 4.dp.toPx() }

    // ── Manual drag-to-reorder state ──
    // Rows report their measured height; while dragging we track how far the pointer has moved
    // and swap the dragged row past a neighbor once it crosses that neighbor's midpoint.
    var localOrder by remember(order) { mutableStateOf(order) }
    var draggingId by remember { mutableStateOf<String?>(null) }
    var dragOffset by remember { mutableFloatStateOf(0f) }
    val rowHeightPx = remember { mutableStateOf(1f) }

    WidgetSurface(isDark = isDark, contentPadding = 12.dp) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                stringResource(R.string.edit_widgets),
                color = textColor,
                fontSize = (14 * textScale).sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                stringResource(R.string.hold_the_grip_to_drag),
                color = W11.textTertiary(isDark),
                fontSize = (10 * textScale).sp,
                fontWeight = FontWeight.Medium
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            localOrder.forEachIndexed { index, id ->
                key(id) {
                    val isExternal = id.startsWith("ext:")
                    val externalId = if (isExternal) id.removePrefix("ext:").toIntOrNull() else null
                    val meta = externalId?.let { externalMeta[it] }
                    val label = meta?.label ?: ui(WIDGET_LABELS[id] ?: id)
                    val visible = id !in hidden
                    val isPinned = id in pinned
                    val isDragged = id == draggingId
                    val rowAccent = widgetAccentColor(id)

                    // FLIP-style reflow: when a swap moves this row to a new index it slides
                    // into its slot instead of teleporting.
                    val flipOffset = remember { Animatable(0f) }
                    var lastIndex by remember { mutableStateOf(index) }
                    LaunchedEffect(index) {
                        if (!isDragged && lastIndex != index) {
                            val delta = (lastIndex - index) * rowHeightPx.value
                            lastIndex = index
                            flipOffset.snapTo(delta)
                            flipOffset.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow))
                        } else {
                            lastIndex = index
                        }
                    }
                    val liftT by animateFloatAsState(if (isDragged) 1f else 0f, animationSpec = spring(stiffness = Spring.StiffnessMedium), label = "liftT")

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .onGloballyPositioned { rowHeightPx.value = it.size.height.toFloat() + gapPx }
                            .zIndex(if (isDragged) 1f else 0f)
                            .graphicsLayer {
                                translationY = if (isDragged) dragOffset else flipOffset.value
                                val scale = 1f + liftT * 0.02f
                                scaleX = scale; scaleY = scale
                            }
                            .shadow(
                                elevation = (liftT * 12f).dp,
                                shape = rowShape,
                                ambientColor = Color.Black.copy(alpha = 0.35f),
                                spotColor = Color.Black.copy(alpha = 0.35f)
                            )
                            .clip(rowShape)
                            .background(if (isDragged) W11.tileFillRaised(isDark) else W11.tileFill(isDark))
                            .then(if (isDragged) Modifier.border(1.5.dp, accent.copy(alpha = 0.7f), rowShape) else Modifier)
                            .padding(horizontal = 6.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Drag grip (dot grid)
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(6.dp))
                                // Keyed on the row's own stable id, NOT on localOrder — keying on the
                                // mutating list tore the gesture down on the first swap.
                                .pointerInput(id) {
                                    detectDragGesturesAfterLongPress(
                                        onDragStart = {
                                            draggingId = id; dragOffset = 0f
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        },
                                        onDragEnd = { draggingId = null; dragOffset = 0f; onReorder(localOrder) },
                                        onDragCancel = { draggingId = null; dragOffset = 0f },
                                        onDrag = { change, delta ->
                                            change.consume()
                                            dragOffset += delta.y
                                            val rowH = rowHeightPx.value.coerceAtLeast(1f)
                                            val currentIdx = localOrder.indexOf(id)
                                            val targetIdx = (currentIdx + (dragOffset / rowH).roundToInt())
                                                .coerceIn(0, localOrder.lastIndex)
                                            if (targetIdx != currentIdx) {
                                                localOrder = localOrder.toMutableList().apply {
                                                    add(targetIdx, removeAt(currentIdx))
                                                }
                                                dragOffset -= (targetIdx - currentIdx) * rowH
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                        }
                                    )
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            val dotColor = if (isDragged) accent else textColor.copy(alpha = 0.45f)
                            Canvas(modifier = Modifier.size(14.dp, 18.dp)) {
                                val r = 1.5.dp.toPx()
                                val colXs = listOf(size.width * 0.28f, size.width * 0.72f)
                                val rowYs = listOf(size.height * 0.12f, size.height * 0.5f, size.height * 0.88f)
                                for (cx in colXs) for (cy in rowYs) {
                                    drawCircle(color = dotColor, radius = r, center = Offset(cx, cy))
                                }
                            }
                        }

                        // Identity: the real app icon for a hosted widget, a tinted initial for a built-in one.
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(rowAccent.copy(alpha = if (isDark) 0.25f else 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (meta?.icon != null) {
                                Image(
                                    bitmap = meta.icon.asImageBitmap(),
                                    contentDescription = null,
                                    modifier = Modifier.size(22.dp).clip(RoundedCornerShape(5.dp))
                                )
                            } else {
                                Text(
                                    label.take(1).uppercase(Locale.getDefault()),
                                    color = rowAccent,
                                    fontSize = (13 * textScale).sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Text(
                            label, color = textColor,
                            fontSize = (13.5f * textScale).sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { onTogglePin(id) }, modifier = Modifier.size(30.dp)) {
                            Icon(
                                imageVector = FluentIcon.Pin,
                                contentDescription = if (isPinned) stringResource(R.string.unpin_widget) else stringResource(R.string.pin_widget_to_top),
                                tint = if (isPinned) accent else textColor.copy(alpha = 0.35f),
                                modifier = Modifier.size(17.dp)
                            )
                        }
                        if (isExternal) {
                            IconButton(
                                onClick = { externalId?.let(onRemoveExternal) },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(imageVector = FluentIcon.Delete, contentDescription = stringResource(R.string.remove_widget),
                                    tint = bluebirdColors.Error.copy(alpha = 0.8f), modifier = Modifier.size(17.dp))
                            }
                        }
                        Switch(
                            checked = visible,
                            onCheckedChange = { onToggle(id) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = W11.onAccent(isDark),
                                checkedTrackColor = accent,
                                checkedBorderColor = Color.Transparent,
                                uncheckedThumbColor = W11.textSecondary(isDark),
                                uncheckedTrackColor = Color.Transparent,
                                uncheckedBorderColor = W11.textSecondary(isDark)
                            ),
                            modifier = Modifier.graphicsLayer { scaleX = 0.8f; scaleY = 0.8f }
                        )
                    }
                }
            }
        }

        // ── Add a widget from any installed app ──
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(rowShape)
                .background(accent.copy(alpha = 0.12f))
                .clickable { onAddWidget() }
                .padding(vertical = 10.dp, horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(imageVector = FluentIcon.Add, contentDescription = null, tint = W11.link(isDark), modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                stringResource(R.string.add_widget_from_an_app),
                color = W11.link(isDark),
                fontSize = (13 * textScale).sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

// Shared corner radius fallback (the live value comes from the corner setting — see cardCorner()).
private val WIDGET_CORNER = 8.dp

// Fixed Bluebird Fluent accent shared by the widget shell (overridden by the panel from the settings).
private val LocalWidgetAccent = staticCompositionLocalOf { bluebirdColors.AccentBlue }

// ── Compact/comfortable density, same CompositionLocal approach. Comfortable matches the
// the standard board (16dp card padding); compact tightens it so more widgets fit.
private enum class WidgetDensity { COMFORTABLE, COMPACT }
private val LocalWidgetDensity = staticCompositionLocalOf { WidgetDensity.COMFORTABLE }
private val WidgetDensity.cardPadding get() = if (this == WidgetDensity.COMPACT) 12.dp else 16.dp
private val WidgetDensity.itemSpacing get() = if (this == WidgetDensity.COMPACT) 8.dp else 12.dp

/** True density-scale multiplier applied on top of the user's accessibility text scale. */
private val WidgetDensity.textScaleMultiplier get() = if (this == WidgetDensity.COMPACT) 0.94f else 1f

// ─── Shared card surface ──────────────────────────────────────────────────────
// One place decides what a card looks like for the chosen style. No card draws a boundary
// line except the "Outlined" style; depth comes from a smooth vertical tone gradient instead.
//   TRANSLUCENT – frosted layer, lighter at the top, sitting on the panel
//   FLOATING    – borderless, soft shadow, blurs the wallpaper by itself (no panel behind)
//   SOLID       – opaque layer with a soft elevation
//   OUTLINED    – transparent with a fine outline
@Composable
private fun WidgetSurface(
    isDark: Boolean,
    modifier: Modifier = Modifier,
    contentPadding: Dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val st = LocalWidgetStyle.current
    val shape = RoundedCornerShape(st.cardCorner())
    val translucent = LocalTransparencyEnabled.current
    val blurActive = menuBlurActive()
    val level = st.cardOpacity
    val floating = st.cardStyle == WidgetCardStyle.FLOATING

    fun glass(base: Float, lift: Float): Pair<Color, Color> =
        if (isDark) Color.White.copy(alpha = (base + lift).coerceIn(0f, 1f)) to Color.White.copy(alpha = (base - lift * 0.55f).coerceIn(0f, 1f))
        else Color.White.copy(alpha = (base + lift).coerceIn(0f, 0.98f)) to Color.White.copy(alpha = (base - lift * 0.8f).coerceIn(0f, 1f))
    val solidTop = androidx.compose.ui.graphics.lerp(W11.cardSolid(isDark), Color.White, if (isDark) 0.05f else 0f)
    val solidBottom = W11.cardSolid(isDark)

    val (topFill, bottomFill) = when (st.cardStyle) {
        WidgetCardStyle.ACRYLIC ->
            if (translucent) glass(if (isDark) 0.03f + 0.12f * level else 0.50f + 0.45f * level, if (isDark) 0.022f else 0.10f)
            else solidTop to solidBottom
        WidgetCardStyle.FLOATING ->
            if (translucent) {
                val base = if (isDark) 0.06f + 0.14f * level else 0.55f + 0.40f * level
                val k = if (blurActive) 0.7f else 1f
                glass(base * k, if (isDark) 0.03f else 0.08f)
            } else solidTop to solidBottom
        WidgetCardStyle.SOLID -> solidTop to solidBottom
        WidgetCardStyle.OUTLINE -> Color.Transparent to Color.Transparent
    }

    // Cards sitting on the frosted panel don't blur on their own (the panel already does);
    // cards floating straight over the wallpaper do, when blur is enabled.
    val ownBlur = blurActive && (floating || !st.panelBackdrop)
    val haze: Modifier = if (ownBlur) Modifier.cardHaze(isDark, shape) else Modifier
    val shadowMod: Modifier = when {
        floating -> Modifier.shadow(
            elevation = 10.dp, shape = shape,
            ambientColor = Color.Black.copy(alpha = if (isDark) 0.35f else 0.12f),
            spotColor = Color.Black.copy(alpha = if (isDark) 0.35f else 0.12f)
        )
        st.cardStyle == WidgetCardStyle.SOLID -> Modifier.shadow(
            elevation = 3.dp, shape = shape,
            ambientColor = Color.Black.copy(alpha = if (isDark) 0.30f else 0.10f),
            spotColor = Color.Black.copy(alpha = if (isDark) 0.30f else 0.10f)
        )
        else -> Modifier
    }
    val outline: Modifier =
        if (st.cardStyle == WidgetCardStyle.OUTLINE) Modifier.border(1.dp, W11.outlineStroke(isDark), shape) else Modifier

    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(shadowMod)
            .clip(shape)
            .then(haze)
            .background(Brush.verticalGradient(listOf(topFill, bottomFill)))
            .then(outline)
    ) {
        Column(modifier = Modifier.padding(contentPadding), content = content)
    }
}

@Composable
private fun WidgetCard(
    isDark: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    WidgetSurface(isDark, modifier, LocalWidgetDensity.current.cardPadding, content)
}

/**
 * "Show more / Show less" as a hyperlink, for widgets whose list is capped by
 * default (Markets, News, …).
 */
@Composable
private fun ExpandToggle(expanded: Boolean, textScale: Float, onToggle: () -> Unit) {
    val dark = LocalIsDarkTheme.current
    WidgetLink(
        text = if (expanded) stringResource(R.string.show_less) else stringResource(R.string.show_more),
        isDark = dark,
        textScale = textScale,
        modifier = Modifier.padding(top = 4.dp),
        onClick = onToggle
    )
}

// ─────────────────────────────────────────────────────────
// 1. World Clock Widget — local time + a second zone (tap the blue tile to change it)
// ─────────────────────────────────────────────────────────
@Composable
private fun ClockWidget(isDark: Boolean, context: Context, textScale: Float) {
    val textColor  = W11.textPrimary(isDark)
    val secondary  = W11.textSecondary(isDark)
    val tertiary   = W11.textTertiary(isDark)
    val windowRuntime = LocalWindowRuntime.current

    // Wake once a minute, right on the minute boundary (the card shows no seconds, and a hidden
    // widget sleeps even longer).
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(windowRuntime.isMinimized) {
        while (isActive) {
            now = System.currentTimeMillis()
            delay(if (windowRuntime.isMinimized) 60_000L else (60_000L - now % 60_000L + 25L))
        }
    }

    var zoneId by remember {
        mutableStateOf(context.widgetPrefs().getString("clock_zone", CLOCK_ZONES[0]) ?: CLOCK_ZONES[0])
    }
    val minute = now / 60_000L
    val localTz = remember { TimeZone.getDefault() }
    val otherTz = remember(zoneId) { TimeZone.getTimeZone(zoneId) }

    fun zoneLabel(tz: TimeZone, id: String): String {
        val city = if (id == "UTC") "UTC" else id.substringAfter('/').replace('_', ' ')
        val abbr = tz.getDisplayName(tz.inDaylightTime(Date(now)), TimeZone.SHORT, Locale.getDefault())
        return "$city ($abbr)"
    }

    val localTime = remember(minute) { SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(now)) }
    val otherTime = remember(minute, zoneId) {
        SimpleDateFormat("hh:mm", Locale.getDefault()).apply { timeZone = otherTz }.format(Date(now))
    }
    val localAbbr = remember(minute) { localTz.getDisplayName(localTz.inDaylightTime(Date(now)), TimeZone.SHORT, Locale.getDefault()) }
    val dayWord = remember(minute, zoneId) {
        fun dayKey(tz: TimeZone): Int {
            val c = Calendar.getInstance(tz).apply { timeInMillis = now }
            return c.get(Calendar.YEAR) * 400 + c.get(Calendar.DAY_OF_YEAR)
        }
        val diff = dayKey(otherTz) - dayKey(localTz)
        when {
            diff == 0 -> "Today"
            diff == 1 || diff < -300 -> "Tomorrow"
            else -> "Yesterday"
        }
    }
    val offsetText = remember(minute, zoneId) {
        val hours = (otherTz.getOffset(now) - localTz.getOffset(now)) / 3_600_000.0
        val abs = kotlin.math.abs(hours)
        val num = if (abs % 1.0 == 0.0) abs.toInt().toString() else "%.1f".format(abs)
        val unit = if (abs == 1.0) "hour" else "hours"
        when {
            hours > 0 -> "+$num $unit"
            hours < 0 -> "-$num $unit"
            else -> "Same time"
        }
    }

    WidgetCard(isDark) {
        WidgetHeader("World Clock", FluentIcon.Alarm, textColor, textScale, iconTint = Color(0xFFFFB900))
        Spacer(Modifier.height(10.dp))

        // Local time tile
        WidgetTile(isDark, Modifier.fillMaxWidth(), padding = 12.dp) {
            Text("Local ($localAbbr)", color = tertiary, fontSize = (11 * textScale).sp)
            Text(localTime, color = textColor, fontSize = (30 * textScale).sp, fontWeight = FontWeight.Normal, maxLines = 1)
        }
        Spacer(Modifier.height(6.dp))

        // Second zone — deep-blue tile like the reference; tap to cycle through zones
        WidgetTile(
            isDark, Modifier.fillMaxWidth(), padding = 12.dp,
            fill = W11.navyTile(isDark),
            onClick = {
                val next = CLOCK_ZONES[(CLOCK_ZONES.indexOf(zoneId) + 1).mod(CLOCK_ZONES.size)]
                zoneId = next
                context.widgetPrefs().edit().putString("clock_zone", next).apply()
            }
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(zoneLabel(otherTz, zoneId), color = Color.White.copy(alpha = 0.85f), fontSize = (11 * textScale).sp,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                Text(dayWord, color = Color.White.copy(alpha = 0.85f), fontSize = (11 * textScale).sp)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                Text(otherTime, color = Color.White, fontSize = (30 * textScale).sp, fontWeight = FontWeight.Normal, maxLines = 1)
                Text(offsetText, color = Color.White.copy(alpha = 0.7f), fontSize = (11 * textScale).sp,
                    modifier = Modifier.padding(bottom = 6.dp))
            }
        }
    }
}

// ─────────────────────────────────────────────────────────
// 2. Weather Widget (real API via OpenWeatherMap free tier)
// ─────────────────────────────────────────────────────────
@Composable
private fun WeatherWidget(isDark: Boolean, context: Context, textScale: Float, refreshTick: Int) {
    var weatherData by remember { mutableStateOf<WeatherData?>(null) }
    var loading     by remember { mutableStateOf(true) }
    var error       by remember { mutableStateOf(false) }

    // ── 1. Track whether we have location permission ──────────────────────────
    var hasLocationPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
                    == PackageManager.PERMISSION_GRANTED ||
                    ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION)
                    == PackageManager.PERMISSION_GRANTED
        )
    }

    // ── 2. Permission launcher ────────────────────────────────────────────────
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        hasLocationPermission = results[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                results[Manifest.permission.ACCESS_COARSE_LOCATION] == true
    }

    // ── 3. Ask for permission on first composition if not granted ─────────────
    LaunchedEffect(Unit) {
        if (!hasLocationPermission) {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    // ── 4. Fetch weather once we have permission (or on refresh) ──────────────
    LaunchedEffect(refreshTick, hasLocationPermission) {
        if (!hasLocationPermission) { loading = false; return@LaunchedEffect }

        loading = true; error = false

        // Resolve current lat/lon on IO thread
        val location: Pair<Double, Double>? = withContext(Dispatchers.IO) {
            try {
                val lm = context.getSystemService(Context.LOCATION_SERVICE) as android.location.LocationManager
                val provider = when {
                    lm.isProviderEnabled(android.location.LocationManager.GPS_PROVIDER)     -> android.location.LocationManager.GPS_PROVIDER
                    lm.isProviderEnabled(android.location.LocationManager.NETWORK_PROVIDER) -> android.location.LocationManager.NETWORK_PROVIDER
                    else -> null
                } ?: return@withContext null

                @Suppress("MissingPermission")
                val loc = lm.getLastKnownLocation(provider) ?: return@withContext null
                Pair(loc.latitude, loc.longitude)
            } catch (e: Exception) { null }
        }

        if (location == null) { error = true; loading = false; return@LaunchedEffect }

        val (lat, lon) = location

        withContext(Dispatchers.IO) {
            try {
                val apiKey = "42b87f7284bf8558f040e20a112874b9"   // ← your key
                val url  = "https://api.openweathermap.org/data/2.5/forecast" +
                        "?lat=$lat&lon=$lon&units=imperial&cnt=5&appid=$apiKey"
                val raw  = URL(url).readText()
                val json = JSONObject(raw)
                val city = json.getJSONObject("city").getString("name")
                val list = json.getJSONArray("list")
                val current = list.getJSONObject(0)
                val temp    = current.getJSONObject("main").getDouble("temp").toInt()
                val high    = current.getJSONObject("main").getDouble("temp_max").toInt()
                val low     = current.getJSONObject("main").getDouble("temp_min").toInt()
                val cond    = current.getJSONArray("weather").getJSONObject(0).getString("main")
                val forecast = (0 until minOf(5, list.length())).map { i ->
                    val item  = list.getJSONObject(i)
                    val dt    = item.getLong("dt") * 1000
                    val day   = SimpleDateFormat("EEE", Locale.getDefault()).format(Date(dt))
                    val ic    = item.getJSONArray("weather").getJSONObject(0).getString("main")
                    val hi    = item.getJSONObject("main").getDouble("temp_max").toInt()
                    val lo    = item.getJSONObject("main").getDouble("temp_min").toInt()
                    val emoji = when {
                        ic.contains("Clear")   -> "☀️"
                        ic.contains("Cloud")   -> "⛅"
                        ic.contains("Rain")    -> "🌧"
                        ic.contains("Snow")    -> "❄️"
                        ic.contains("Thunder") -> "⛈"
                        else                   -> "🌤"
                    }
                    DayForecast(day, emoji, hi, lo)
                }
                withContext(Dispatchers.Main) {
                    weatherData = WeatherData(city, cond, temp, high, low, forecast)
                    loading = false
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) { error = true; loading = false }
            }
        }
    }

    // ── 5. UI — identical to before ──────────────────────────────────────────
    val gradientColors = when {
        weatherData?.condition?.contains("Clear") == true ||
                weatherData?.condition?.contains("Sunny") == true ->
            listOf(Color(0xFF1565C0), Color(0xFF42A5F5))
        weatherData?.condition?.contains("Cloud") == true ->
            listOf(Color(0xFF546E7A), Color(0xFF90A4AE))
        weatherData?.condition?.contains("Rain") == true ->
            listOf(Color(0xFF455A64), Color(0xFF607D8B))
        weatherData?.condition?.contains("Snow") == true ->
            listOf(Color(0xFF78909C), Color(0xFFB0BEC5))
        else -> listOf(Color(0xFF1565C0), Color(0xFF42A5F5))
    }

    Card(
        modifier  = Modifier.fillMaxWidth(),
        shape     = RoundedCornerShape(14.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Box(
            modifier = Modifier.fillMaxWidth()
                .background(Brush.linearGradient(gradientColors))
                .padding(16.dp)
        ) {
            when {
                !hasLocationPermission -> Box(
                    Modifier.fillMaxWidth().height(80.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(imageVector = FluentIcon.LocationOff, contentDescription = null,
                            tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(28.dp))
                        Spacer(Modifier.height(4.dp))
                        Text(stringResource(R.string.location_permission_needed),
                            color = Color.White.copy(alpha = 0.7f), fontSize = (11 * textScale).sp)
                    }
                }
                loading -> Box(Modifier.fillMaxWidth().height(100.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(28.dp), strokeWidth = 2.dp)
                }
                error -> Box(Modifier.fillMaxWidth().height(80.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(imageVector = FluentIcon.CloudOff, contentDescription = null, tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(28.dp))
                        Spacer(Modifier.height(4.dp))
                        Text(stringResource(R.string.could_not_load_weather), color = Color.White.copy(alpha = 0.7f), fontSize = (11 * textScale).sp)
                    }
                }
                weatherData != null -> {
                    val data = weatherData!!
                    Column {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                            Column {
                                Text(data.city, color = Color.White, fontSize = (15 * textScale).sp, fontWeight = FontWeight.SemiBold)
                                Text(data.condition, color = Color.White.copy(alpha = 0.8f), fontSize = (12 * textScale).sp)
                                Spacer(Modifier.height(8.dp))
                                Text("${data.temp}°", fontSize = (48 * textScale).sp, color = Color.White, fontWeight = FontWeight.Light)
                                Text(stringResource(R.string.weather_high_low, data.high, data.low), color = Color.White.copy(alpha = 0.7f), fontSize = (11 * textScale).sp)
                            }
                            Icon(
                                when {
                                    data.condition.contains("Clear") || data.condition.contains("Sunny") -> FluentIcon.WeatherSunny
                                    data.condition.contains("Cloud") -> FluentIcon.WeatherCloudy
                                    data.condition.contains("Rain")  -> FluentIcon.WeatherRain
                                    else -> FluentIcon.WeatherSunny
                                },
                                null, tint = Color.White.copy(alpha = 0.9f), modifier = Modifier.size(56.dp)
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        LazyRow(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            items(data.forecast) { day ->
                                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(end = 12.dp)) {
                                    Text(day.day, color = Color.White.copy(alpha = 0.7f), fontSize = (11 * textScale).sp)
                                    Text(day.icon, fontSize = (16 * textScale).sp)
                                    Text("${day.high}°", color = Color.White, fontSize = (11 * textScale).sp)
                                    Text("${day.low}°", color = Color.White.copy(alpha = 0.5f), fontSize = (10 * textScale).sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
// ─────────────────────────────────────────────────────────
// 3. Now Playing Widget (MediaSession) — NEW
// ─────────────────────────────────────────────────────────
@Composable
private fun NowPlayingWidget(isDark: Boolean, context: Context, textScale: Float) {
    val textColor = if (isDark) bluebirdColors.TextPrimary else bluebirdColors.TextPrimaryLight

    var title    by remember { mutableStateOf<String?>(null) }
    var artist   by remember { mutableStateOf<String?>(null) }
    var albumArt by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    var isPlaying by remember { mutableStateOf(false) }
    var controller by remember { mutableStateOf<android.media.session.MediaController?>(null) }

    // Check notification listener permission (needed for MediaSessionManager).
    // This widget observes the active-session list instead of taking a one-time snapshot.
    val hasPermission = remember {
        val enabled = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners") ?: ""
        enabled.contains(context.packageName)
    }

    DisposableEffect(hasPermission) {
        if (!hasPermission) {
            onDispose { }
        } else {
            val msm = context.getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
            if (msm == null) {
                onDispose { }
            } else {
                val component = android.content.ComponentName(
                    context,
                    io.github.norbertweb.bluebird.data.NotificationListener::class.java
                )

                var registeredController: android.media.session.MediaController? = null

                val controllerCallback = object : android.media.session.MediaController.Callback() {
                    override fun onMetadataChanged(metadata: android.media.MediaMetadata?) {
                        title = metadata?.getString(android.media.MediaMetadata.METADATA_KEY_TITLE)
                        artist = metadata?.getString(android.media.MediaMetadata.METADATA_KEY_ARTIST)
                        albumArt = metadata?.getBitmap(android.media.MediaMetadata.METADATA_KEY_ALBUM_ART)
                    }

                    override fun onPlaybackStateChanged(
                        state: android.media.session.PlaybackState?
                    ) {
                        isPlaying = state?.state == android.media.session.PlaybackState.STATE_PLAYING
                    }
                }

                fun attach(active: android.media.session.MediaController?) {
                    if (registeredController === active) return
                    registeredController?.unregisterCallback(controllerCallback)
                    registeredController = active
                    controller = active
                    active?.registerCallback(controllerCallback)

                    val metadata = active?.metadata
                    title = metadata?.getString(android.media.MediaMetadata.METADATA_KEY_TITLE)
                    artist = metadata?.getString(android.media.MediaMetadata.METADATA_KEY_ARTIST)
                    albumArt = metadata?.getBitmap(android.media.MediaMetadata.METADATA_KEY_ALBUM_ART)
                    isPlaying = active?.playbackState?.state ==
                        android.media.session.PlaybackState.STATE_PLAYING
                }

                val listener = MediaSessionManager.OnActiveSessionsChangedListener { sessions ->
                    attach(sessions?.firstOrNull())
                }

                try {
                    attach(msm.getActiveSessions(component).firstOrNull())
                    msm.addOnActiveSessionsChangedListener(listener, component)
                } catch (_: SecurityException) {
                    // Permission can disappear while the settings screen is open.
                } catch (_: IllegalArgumentException) {
                    // Listener registration can fail if the notification service is unavailable.
                }

                onDispose {
                    try { msm.removeOnActiveSessionsChangedListener(listener) } catch (_: Exception) {}
                    registeredController?.unregisterCallback(controllerCallback)
                    registeredController = null
                    controller = null
                    albumArt = null
                }
            }
        }
    }

    val albumImage = remember(albumArt) { albumArt?.asImageBitmap() }

    WidgetCard(isDark) {
        WidgetHeader(stringResource(R.string.now_playing), FluentIcon.MusicNote2, textColor, textScale)
        Spacer(Modifier.height(10.dp))

        if (!hasPermission) {
            TextButton(onClick = {
                context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }) { Text(stringResource(R.string.grant_notification_access), fontSize = (12 * textScale).sp) }
        } else if (title == null) {
            Text(stringResource(R.string.nothing_playing), color = textColor.copy(alpha = 0.5f), fontSize = (13 * textScale).sp, fontWeight = FontWeight.Medium)
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Album art
                if (albumArt != null) {
                    Image(
                        bitmap = albumImage!!,
                        contentDescription = null,
                        modifier = Modifier.size(52.dp).clip(RoundedCornerShape(8.dp))
                    )
                } else {
                    Box(
                        modifier = Modifier.size(52.dp).clip(RoundedCornerShape(8.dp))
                            .background(LocalWidgetAccent.current.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) { Icon(imageVector = FluentIcon.MusicNote2, contentDescription = null, tint = LocalWidgetAccent.current, modifier = Modifier.size(24.dp)) }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(title ?: "", color = textColor, fontSize = (13 * textScale).sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(artist ?: "", color = textColor.copy(alpha = 0.6f), fontSize = (11 * textScale).sp, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Medium)
                }
            }
            Spacer(Modifier.height(10.dp))
            // Playback controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val ctrl = controller
                IconButton(onClick = { ctrl?.transportControls?.skipToPrevious() }) {
                    Icon(imageVector = FluentIcon.SkipBack, contentDescription = null, tint = textColor, modifier = Modifier.size(28.dp))
                }
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier.size(42.dp).clip(CircleShape)
                        .background(LocalWidgetAccent.current)
                        .clickable {
                            if (isPlaying) ctrl?.transportControls?.pause()
                            else ctrl?.transportControls?.play()
                            isPlaying = !isPlaying
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(imageVector = if (isPlaying) FluentIcon.Pause else FluentIcon.Play, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                }
                Spacer(Modifier.width(8.dp))
                IconButton(onClick = { ctrl?.transportControls?.skipToNext() }) {
                    Icon(imageVector = FluentIcon.SkipForward, contentDescription = null, tint = textColor, modifier = Modifier.size(28.dp))
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────
// 4. Stock / Markets Widget (real quotes via Stooq's public CSV endpoint —
//    no API key required; delayed data, refreshed on demand)
// ─────────────────────────────────────────────────────────
private val TRACKED_SYMBOLS = listOf("msft.us", "aapl.us", "googl.us", "amzn.us", "tsla.us", "nvda.us", "meta.us", "nflx.us")
private const val STOCKS_COLLAPSED_COUNT = 5

@Composable
private fun StockWidget(isDark: Boolean, textScale: Float, refreshTick: Int) {
    val textColor = if (isDark) bluebirdColors.TextPrimary else bluebirdColors.TextPrimaryLight
    var stocks   by remember { mutableStateOf<List<StockTicker>>(emptyList()) }
    var loading  by remember { mutableStateOf(true) }
    var error    by remember { mutableStateOf(false) }
    var expanded by remember { mutableStateOf(false) }

    LaunchedEffect(refreshTick) {
        loading = true
        val result = withContext(Dispatchers.IO) {
            try {
                val symbols = TRACKED_SYMBOLS.joinToString(",")
                val url = "https://stooq.com/q/l/?s=$symbols&f=sd2t2ohlc&h&e=csv"
                val lines = URL(url).readText().lines().drop(1).filter { it.isNotBlank() }
                lines.mapNotNull { line ->
                    val cols = line.split(",")
                    if (cols.size < 7) return@mapNotNull null
                    val symbol = cols[0].removeSuffix(".US")
                    val open  = cols[3].toDoubleOrNull() ?: return@mapNotNull null
                    val high  = cols[4].toDoubleOrNull() ?: open
                    val low   = cols[5].toDoubleOrNull() ?: open
                    val close = cols[6].toDoubleOrNull() ?: open
                    val changePct = if (open != 0.0) (close - open) / open * 100.0 else 0.0
                    // Real open/low/high/close shape (4 points) rather than a
                    // fabricated multi-day history — honest about what we have.
                    val lo = minOf(open, low, high, close)
                    val hi = maxOf(open, low, high, close).coerceAtLeast(lo + 0.01)
                    val points = listOf(open, low, high, close).map { ((it - lo) / (hi - lo)).toFloat() }
                    StockTicker(
                        symbol   = symbol.uppercase(),
                        change   = "${if (changePct >= 0) "+" else ""}${"%.2f".format(changePct)}%",
                        price    = "$" + "%.2f".format(close),
                        isUp     = changePct >= 0,
                        points   = points
                    )
                }
            } catch (e: Exception) { null }
        }
        if (result.isNullOrEmpty()) { error = stocks.isEmpty() } else { stocks = result; error = false }
        loading = false
    }

    WidgetCard(isDark) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(stringResource(R.string.markets), color = textColor, fontSize = (15 * textScale).sp, fontWeight = FontWeight.SemiBold)
            if (loading) CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = LocalWidgetAccent.current)
            else Icon(imageVector = FluentIcon.ArrowTrendingUp, contentDescription = null, tint = LocalWidgetAccent.current, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.height(10.dp))
        when {
            error && stocks.isEmpty() -> Text(stringResource(R.string.could_not_load_markets), color = textColor.copy(alpha = 0.5f), fontSize = (12 * textScale).sp, fontWeight = FontWeight.Medium)
            else -> {
                val shown = if (expanded) stocks else stocks.take(STOCKS_COLLAPSED_COUNT)
                shown.forEach { stock ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(0.25f)) {
                        Text(stock.symbol, color = textColor, fontSize = (13 * textScale).sp, fontWeight = FontWeight.SemiBold)
                        Text(stock.price, color = textColor.copy(alpha = 0.5f), fontSize = (10 * textScale).sp, fontWeight = FontWeight.Medium)
                    }
                    Canvas(modifier = Modifier.weight(0.4f).height(22.dp)) {
                        val pts  = stock.points
                        val path = Path()
                        pts.forEachIndexed { i, yRatio ->
                            val x = i * (size.width / (pts.size - 1))
                            val y = size.height * (1 - yRatio)
                            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                        }
                        drawPath(path,
                            color = if (stock.isUp) bluebirdColors.SuccessGreen else bluebirdColors.DangerRed,
                            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
                    }
                    Text(
                        stock.change,
                        color      = if (stock.isUp) bluebirdColors.SuccessGreen else bluebirdColors.DangerRed,
                        fontSize   = (12 * textScale).sp,
                        fontWeight = FontWeight.Medium,
                        modifier   = Modifier.weight(0.25f)
                    )
                }
                }
                if (stocks.size > STOCKS_COLLAPSED_COUNT) {
                    ExpandToggle(expanded, textScale) { expanded = !expanded }
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────
// 6. News Widget (real headlines via BBC News' public RSS feed)
// ─────────────────────────────────────────────────────────
private const val NEWS_RSS_URL = "https://feeds.bbci.co.uk/news/rss.xml"

private const val NEWS_COLLAPSED_COUNT = 4

@Composable
private fun NewsWidget(isDark: Boolean, textScale: Float, refreshTick: Int) {
    val context   = LocalContext.current
    val textColor = if (isDark) bluebirdColors.TextPrimary else bluebirdColors.TextPrimaryLight
    var articles  by remember { mutableStateOf<List<NewsArticle>>(emptyList()) }
    var loading   by remember { mutableStateOf(true) }
    var expanded  by remember { mutableStateOf(false) }

    LaunchedEffect(refreshTick) {
        loading = true
        val fetched = withContext(Dispatchers.IO) {
            try { parseRssFeed(URL(NEWS_RSS_URL).readText()) } catch (e: Exception) { null }
        }
        if (fetched.isNullOrEmpty()) {
            if (articles.isEmpty()) { articles = emptyList() }
        } else {
            articles = fetched
        }
        loading = false
    }

    WidgetCard(isDark) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(stringResource(R.string.news), color = textColor, fontSize = (15 * textScale).sp, fontWeight = FontWeight.SemiBold)
            if (loading) CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = LocalWidgetAccent.current)
            else Icon(imageVector = FluentIcon.DocumentText, contentDescription = null, tint = LocalWidgetAccent.current, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.height(10.dp))
        val shownArticles = if (expanded) articles.take(8) else articles.take(NEWS_COLLAPSED_COUNT)
        shownArticles.forEach { article ->
            Row(
                modifier = Modifier.fillMaxWidth().clickable {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(article.url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                }.padding(vertical = 6.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier.size(48.dp).clip(RoundedCornerShape(6.dp)).background(LocalWidgetAccent.current.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) { Icon(imageVector = FluentIcon.DocumentText, contentDescription = null, tint = LocalWidgetAccent.current, modifier = Modifier.size(22.dp)) }
                Column(modifier = Modifier.weight(1f)) {
                    Text(article.title, color = textColor, fontWeight = FontWeight.Medium,
                        fontSize = (12 * textScale).sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(2.dp))
                    Text(article.source, fontSize = (10 * textScale).sp, color = textColor.copy(alpha = 0.5f), fontWeight = FontWeight.Medium)
                }
            }
        }
        if (articles.size > NEWS_COLLAPSED_COUNT) {
            ExpandToggle(expanded, textScale) { expanded = !expanded }
        }
    }
}

/** Minimal RSS 2.0 parser — good enough for standard <item><title>/<link> feeds. */
private fun parseRssFeed(xml: String): List<NewsArticle> {
    val items = xml.split("<item>").drop(1)
    return items.mapNotNull { item ->
        val title = Regex("<title>(.*?)</title>", RegexOption.DOT_MATCHES_ALL)
            .find(item)?.groupValues?.get(1)
            ?.replace("<![CDATA[", "")?.replace("]]>", "")?.trim() ?: return@mapNotNull null
        val link = Regex("<link>(.*?)</link>", RegexOption.DOT_MATCHES_ALL)
            .find(item)?.groupValues?.get(1)?.trim() ?: return@mapNotNull null
        NewsArticle(title = title, source = "BBC News", url = link)
    }
}



// ─────────────────────────────────────────────────────────
// 7. Calendar Widget (real events, fixed permission refresh)
// ─────────────────────────────────────────────────────────
@Composable
private fun CalendarWidget(isDark: Boolean, context: Context, textScale: Float) {
    val textColor = if (isDark) bluebirdColors.TextPrimary else bluebirdColors.TextPrimaryLight

    var hasPermission by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED)
    }
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasPermission = granted
    }

    var events by remember { mutableStateOf<List<CalendarEvent>>(emptyList()) }
    LaunchedEffect(hasPermission) {
        if (!hasPermission) return@LaunchedEffect
        events = withContext(Dispatchers.IO) { getUpcomingEvents(context, 5) }
    }

    WidgetCard(isDark) {
        WidgetHeader(stringResource(R.string.appname_calendar), FluentIcon.Calendar, textColor, textScale)
        Spacer(Modifier.height(10.dp))
        when {
            !hasPermission -> TextButton(onClick = { permLauncher.launch(Manifest.permission.READ_CALENDAR) }) {
                Text(stringResource(R.string.grant_calendar_access), fontSize = (12 * textScale).sp)
            }
            events.isEmpty() -> Text(stringResource(R.string.no_upcoming_events), color = textColor.copy(alpha = 0.5f), fontSize = (12 * textScale).sp, fontWeight = FontWeight.Medium)
            else -> events.forEach { event ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(modifier = Modifier.width(3.dp).height(28.dp).background(event.color, RoundedCornerShape(2.dp)))
                    Column {
                        Text(event.title, color = textColor, fontSize = (12 * textScale).sp, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Medium)
                        Text(event.time, color = textColor.copy(alpha = 0.55f), fontSize = (10 * textScale).sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
    }
}

private fun getUpcomingEvents(context: Context, maxResults: Int): List<CalendarEvent> {
    val events = mutableListOf<CalendarEvent>()
    val projection = arrayOf(CalendarContract.Events.TITLE, CalendarContract.Events.DTSTART, CalendarContract.Events.EVENT_COLOR)
    val now = System.currentTimeMillis()
    val selection = "(${CalendarContract.Events.DTSTART} >= ?) AND (${CalendarContract.Events.DELETED} = 0)"
    try {
        context.contentResolver.query(
            CalendarContract.Events.CONTENT_URI, projection, selection, arrayOf(now.toString()),
            "${CalendarContract.Events.DTSTART} ASC LIMIT $maxResults"
        )?.use {
            while (it.moveToNext()) {
                val title = it.getString(0) ?: "Event"
                val start = it.getLong(1)
                val color = try { Color(it.getInt(2)) } catch (e: Exception) { bluebirdColors.AccentBlue }
                events.add(CalendarEvent(title, SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(Date(start)), color))
            }
        }
    } catch (e: SecurityException) { }
    return events
}

// ─────────────────────────────────────────────────────────
// 8. Photos Widget (fixed permission refresh)
// ─────────────────────────────────────────────────────────
@Composable
private fun PhotosWidget(
    isDark: Boolean,
    context: Context,
    textScale: Float,
    onOpenPhoto: (Uri) -> Unit = {}
) {
    val textColor = if (isDark) bluebirdColors.TextPrimary else bluebirdColors.TextPrimaryLight

    // Mirrors ImageViewerScreen's hasImageAccess(): on API 34+ a user can grant
    // "Select photos" (READ_MEDIA_VISUAL_USER_SELECTED) instead of full access.
    // Checking only READ_MEDIA_IMAGES meant this widget got stuck on the
    // permission prompt (or silently returned nothing) for anyone who picked
    // that option in the viewer, even though the viewer itself works fine.
    fun hasPhotoAccess(): Boolean = when {
        Build.VERSION.SDK_INT >= 34 ->
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_IMAGES) ==
                PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(context, "android.permission.READ_MEDIA_VISUAL_USER_SELECTED") ==
                PackageManager.PERMISSION_GRANTED
        Build.VERSION.SDK_INT >= 33 ->
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_IMAGES) ==
                PackageManager.PERMISSION_GRANTED
        else ->
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE) ==
                PackageManager.PERMISSION_GRANTED
    }

    var hasPermission by remember { mutableStateOf(hasPhotoAccess()) }
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        hasPermission = hasPhotoAccess()
    }
    var photos by remember { mutableStateOf<List<Uri>>(emptyList()) }

    val windowRuntime = LocalWindowRuntime.current
    LaunchedEffect(hasPermission) {
        if (!hasPermission) return@LaunchedEffect
        // Keep refreshing while the panel is visible so a newly taken/imported
        // photo actually shows up here instead of the list freezing at
        // whatever was recent the first time permission was granted.
        while (isActive) {
            photos = withContext(Dispatchers.IO) { getRecentPhotos(context, 10) }
            // Recent photos rarely change; a MediaStore query every 4 s kept the disk and CPU busy.
            delay(if (windowRuntime.isMinimized) 60000 else 15000)
        }
    }

    WidgetCard(isDark) {
        WidgetHeader(stringResource(R.string.photos_2), FluentIcon.Image, textColor, textScale, iconTint = Color(0xFF4CC2FF))
        Spacer(Modifier.height(10.dp))
        when {
            !hasPermission -> WidgetAccentButton(stringResource(R.string.grant_photo_access), isDark, textScale) {
                val perms = when {
                    Build.VERSION.SDK_INT >= 34 -> arrayOf(
                        Manifest.permission.READ_MEDIA_IMAGES,
                        "android.permission.READ_MEDIA_VISUAL_USER_SELECTED"
                    )
                    Build.VERSION.SDK_INT >= 33 -> arrayOf(Manifest.permission.READ_MEDIA_IMAGES)
                    else -> arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
                }
                permLauncher.launch(perms)
            }
            photos.isEmpty() -> Text(stringResource(R.string.no_recent_photos), color = W11.textSecondary(isDark), fontSize = (12 * textScale).sp, fontWeight = FontWeight.Medium)
            else -> PhotoMosaic(photos, onOpenPhoto)
        }
    }
}

/** Photo collage: one big picture + two stacked, then a strip of the rest. */
@Composable
private fun PhotoMosaic(photos: List<Uri>, onOpen: (Uri) -> Unit) {
    val shape = RoundedCornerShape(4.dp)
    val gap = 4.dp
    val crop = androidx.compose.ui.layout.ContentScale.Crop
    if (photos.size < 3) {
        Row(Modifier.fillMaxWidth().height(120.dp), horizontalArrangement = Arrangement.spacedBy(gap)) {
            photos.forEach { uri ->
                AsyncImage(
                    model = uri, contentDescription = null, contentScale = crop,
                    modifier = Modifier.weight(1f).fillMaxHeight().clip(shape).clickable { onOpen(uri) }
                )
            }
        }
    } else {
        Row(Modifier.fillMaxWidth().height(140.dp), horizontalArrangement = Arrangement.spacedBy(gap)) {
            AsyncImage(
                model = photos[0], contentDescription = null, contentScale = crop,
                modifier = Modifier.weight(1.5f).fillMaxHeight().clip(shape).clickable { onOpen(photos[0]) }
            )
            Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(gap)) {
                AsyncImage(
                    model = photos[1], contentDescription = null, contentScale = crop,
                    modifier = Modifier.weight(1f).fillMaxWidth().clip(shape).clickable { onOpen(photos[1]) }
                )
                AsyncImage(
                    model = photos[2], contentDescription = null, contentScale = crop,
                    modifier = Modifier.weight(1f).fillMaxWidth().clip(shape).clickable { onOpen(photos[2]) }
                )
            }
        }
        if (photos.size > 3) {
            Spacer(Modifier.height(gap))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(gap)) {
                items(photos.drop(3)) { uri ->
                    AsyncImage(
                        model = uri, contentDescription = null, contentScale = crop,
                        modifier = Modifier.size(56.dp).clip(shape).clickable { onOpen(uri) }
                    )
                }
            }
        }
    }
}

private fun getRecentPhotos(context: Context, maxCount: Int): List<Uri> {
    val uris       = mutableListOf<Uri>()
    val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q)
        MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
    else MediaStore.Images.Media.EXTERNAL_CONTENT_URI
    try {
        context.contentResolver.query(
            collection,
            arrayOf(MediaStore.Images.Media._ID, MediaStore.Images.Media.DATE_MODIFIED),
            null, null,
            "${MediaStore.Images.Media.DATE_MODIFIED} DESC"
        )?.use { cursor ->
            val col = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
            var n = 0
            while (cursor.moveToNext() && n < maxCount) {
                uris.add(ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, cursor.getLong(col)))
                n++
            }
        }
    } catch (e: SecurityException) { }
    return uris
}

// Sports and Traffic widgets were removed: both only ever rendered static,
// hardcoded sample data (fake scores, a fixed "25 min to home"), and neither
// has a real data source available without a paid/keyed API (live sports
// scores, and Google's Directions/Traffic API respectively). Rather than
// ship something that looks live but never changes, they're gone. If you
// get an API key for either later (e.g. TheSportsDB, Google Maps Platform),
// they can follow the same real-fetch pattern now used by Weather/Stocks/News.

// ─────────────────────────────────────────────────────────
// 11. To‑Do Widget (persistent, swipe-to-delete, priorities, due dates)
// ─────────────────────────────────────────────────────────

private enum class TodoFilter(val label: String) { ALL("All"), ACTIVE("Active"), DONE("Done") }

/** Calendar-day granularity due-date helpers — no time-of-day, just "which day". */
private fun startOfDay(millis: Long = System.currentTimeMillis()): Long =
    Calendar.getInstance().apply {
        timeInMillis = millis
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }.timeInMillis

private fun daysFromToday(dueAt: Long): Int {
    val today = startOfDay()
    val due = startOfDay(dueAt)
    return ((due - today) / (24 * 60 * 60 * 1000L)).toInt()
}

@Composable
private fun dueLabel(dueAt: Long): String = when (val d = daysFromToday(dueAt)) {
    0 -> stringResource(R.string.today)
    1 -> stringResource(R.string.tomorrow)
    -1 -> stringResource(R.string.yesterday)
    in -6..-2 -> stringResource(R.string.overdue_days, -d)
    in 2..6 -> SimpleDateFormat("EEE", Locale.getDefault()).format(Date(dueAt))
    else -> SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(dueAt))
}

private fun dueColor(dueAt: Long, done: Boolean, textColor: Color): Color {
    if (done) return textColor.copy(alpha = 0.35f)
    val d = daysFromToday(dueAt)
    return when {
        d < 0  -> bluebirdColors.Error
        d == 0 -> TaskPriority.MEDIUM.color
        else   -> textColor.copy(alpha = 0.5f)
    }
}

// ─────────────────────────────────────────────────────────
// Round check-box used by the To Do list (animated fill + check mark)
// ─────────────────────────────────────────────────────────
@Composable
private fun TaskCheck(checked: Boolean, isDark: Boolean, onToggle: () -> Unit) {
    val accent = LocalWidgetAccent.current
    val fill by animateColorAsState(if (checked) accent else Color.Transparent, tween(160), label = "taskFill")
    val ring by animateColorAsState(if (checked) accent else W11.textTertiary(isDark), tween(160), label = "taskRing")
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .clickable(onClick = onToggle),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(20.dp)
                .clip(CircleShape)
                .background(fill)
                .border(1.5.dp, ring, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (checked) Icon(FluentIcon.Checkmark, null, tint = W11.onAccent(isDark), modifier = Modifier.size(12.dp))
        }
    }
}

// ─────────────────────────────────────────────────────────
// To Do widget — quick add, round check-boxes, due-date chips, completed section,
// swipe to delete, tap a task for priority / due date / delete.
// ─────────────────────────────────────────────────────────
@Composable
private fun TodoWidget(isDark: Boolean, context: Context, textScale: Float) {
    val textColor = W11.textPrimary(isDark)
    val secondary = W11.textSecondary(isDark)
    val tertiary  = W11.textTertiary(isDark)
    val accent    = LocalWidgetAccent.current
    var tasks         by remember { mutableStateOf(loadTodos(context)) }
    var newTaskText   by remember { mutableStateOf("") }
    var filter        by remember {
        mutableStateOf(
            try { TodoFilter.valueOf(loadTodoFilter(context).uppercase()) }
            catch (e: Exception) { TodoFilter.ALL }
        )
    }
    var sortByPriority by remember { mutableStateOf(loadTodoSortByPriority(context)) }
    var menuForTaskId by remember { mutableStateOf<String?>(null) }
    var showCompleted by remember { mutableStateOf(false) }
    var showAll       by remember { mutableStateOf(false) }

    fun save(updated: List<TodoTask>) { tasks = updated; saveTodos(context, updated) }
    fun submitNewTask() {
        if (newTaskText.isNotBlank()) {
            save(tasks + TodoTask(text = newTaskText.trim(), done = false))
            newTaskText = ""
        }
    }

    val activeCount = tasks.count { !it.done }
    val doneCount = tasks.count { it.done }

    fun orderTasks(list: List<TodoTask>): List<TodoTask> =
        if (sortByPriority) list.sortedWith(
            compareByDescending<TodoTask> { it.priority.ordinal }.thenBy { it.dueAt ?: Long.MAX_VALUE }
        ) else list

    // Which rows are shown: "All" lists open tasks first and tucks finished ones into a
    // collapsible "Completed" section, like a mobile to-do app; the other filters are flat.
    val openTasks = remember(tasks, sortByPriority) { orderTasks(tasks.filterNot { it.done }) }
    val finishedTasks = remember(tasks) { tasks.filter { it.done } }
    val visibleOpen = when (filter) {
        TodoFilter.DONE -> emptyList()
        else -> if (showAll || openTasks.size <= 6) openTasks else openTasks.take(6)
    }
    val visibleDone = when (filter) {
        TodoFilter.ACTIVE -> emptyList()
        TodoFilter.DONE -> finishedTasks
        TodoFilter.ALL -> if (showCompleted) finishedTasks else emptyList()
    }

    @Composable
    fun TaskRow(task: TodoTask) {
        var offsetX   by remember(task.id) { mutableFloatStateOf(0f) }
        var dismissed by remember(task.id) { mutableStateOf(false) }
        if (dismissed) {
            LaunchedEffect(task.id) { save(tasks.filterNot { it.id == task.id }) }
            return
        }
        val rowShape = RoundedCornerShape(8.dp)
        Box(modifier = Modifier.fillMaxWidth()) {
            // Swipe-to-delete background
            if (offsetX < -30f) {
                Box(
                    modifier = Modifier.matchParentSize().clip(rowShape)
                        .background(bluebirdColors.Error.copy(alpha = (-offsetX / 200f).coerceIn(0f, 1f))),
                    contentAlignment = Alignment.CenterEnd
                ) { Icon(FluentIcon.Delete, null, tint = Color.White, modifier = Modifier.padding(end = 14.dp).size(16.dp)) }
            }
            Row(
                modifier = Modifier
                    .offset { IntOffset(offsetX.toInt(), 0) }
                    .fillMaxWidth()
                    .clip(rowShape)
                    .background(W11.tileFill(isDark))
                    .pointerInput(task.id) {
                        detectHorizontalDragGestures(
                            onDragEnd = { if (offsetX < -160f) dismissed = true else offsetX = 0f },
                            onHorizontalDrag = { _, delta -> offsetX = (offsetX + delta).coerceAtMost(0f) }
                        )
                    }
                    .clickable { menuForTaskId = task.id }
                    .padding(start = 2.dp, end = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TaskCheck(task.done, isDark) {
                    save(tasks.map { if (it.id == task.id) it.copy(done = !it.done) else it })
                }
                Column(modifier = Modifier.weight(1f).padding(vertical = 8.dp)) {
                    Text(
                        task.text,
                        color          = if (task.done) tertiary else textColor,
                        fontSize       = (13.5f * textScale).sp,
                        fontWeight     = FontWeight.Normal,
                        textDecoration = if (task.done) TextDecoration.LineThrough else null,
                        maxLines = 3, overflow = TextOverflow.Ellipsis
                    )
                    if (task.dueAt != null) {
                        val c = dueColor(task.dueAt, task.done, textColor)
                        Row(
                            modifier = Modifier.padding(top = 4.dp).clip(RoundedCornerShape(10.dp)).background(c.copy(alpha = 0.14f))
                                .padding(horizontal = 7.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(FluentIcon.Calendar, null, tint = c, modifier = Modifier.size(10.dp))
                            Text(dueLabel(task.dueAt), color = c, fontSize = (10.5f * textScale).sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }
                if (task.priority != TaskPriority.NONE && !task.done) {
                    Box(Modifier.padding(start = 8.dp).size(8.dp).clip(CircleShape).background(task.priority.color))
                }
                // Task menu — opened by tapping the row
                Box {
                    BluebirdDropdownMenu(expanded = menuForTaskId == task.id, onDismissRequest = { menuForTaskId = null }) {
                        Text(
                            stringResource(R.string.priority), color = textColor.copy(alpha = 0.4f), fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                        TaskPriority.values().forEach { p ->
                            DropdownMenuItem(
                                text = { Text(ui(p.label), fontSize = 13.sp) },
                                leadingIcon = {
                                    Box(Modifier.size(10.dp).clip(CircleShape).background(if (p == TaskPriority.NONE) widgetDividerColor(textColor) else p.color))
                                },
                                onClick = {
                                    save(tasks.map { if (it.id == task.id) it.copy(priority = p) else it })
                                    menuForTaskId = null
                                }
                            )
                        }
                        HorizontalDivider(color = widgetDividerColor(textColor), thickness = 0.5.dp)
                        Text(
                            stringResource(R.string.due_date), color = textColor.copy(alpha = 0.4f), fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                        listOf("Today" to 0, "Tomorrow" to 1, "Next week" to 7).forEach { (label, offsetDays) ->
                            DropdownMenuItem(
                                text = { Text(ui(label), fontSize = 13.sp) },
                                onClick = {
                                    val due = startOfDay() + offsetDays * 24L * 60 * 60 * 1000
                                    save(tasks.map { if (it.id == task.id) it.copy(dueAt = due) else it })
                                    menuForTaskId = null
                                }
                            )
                        }
                        if (task.dueAt != null) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.clear_due_date), fontSize = 13.sp, color = textColor.copy(alpha = 0.6f)) },
                                onClick = {
                                    save(tasks.map { if (it.id == task.id) it.copy(dueAt = null) else it })
                                    menuForTaskId = null
                                }
                            )
                        }
                        HorizontalDivider(color = widgetDividerColor(textColor), thickness = 0.5.dp)
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.delete_task), fontSize = 13.sp, color = bluebirdColors.Error) },
                            onClick = {
                                save(tasks.filterNot { it.id == task.id })
                                menuForTaskId = null
                            }
                        )
                    }
                }
            }
        }
    }

    WidgetCard(isDark) {
        WidgetHeader(
            stringResource(R.string.to_do), FluentIcon.Checkmark, textColor, textScale,
            iconTint = Color(0xFF4F9DFF),
            trailing = {
                // Priority sort: highest priority first, then due date.
                IconButton(
                    onClick = {
                        sortByPriority = !sortByPriority
                        saveTodoSortByPriority(context, sortByPriority)
                    },
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = FluentIcon.ArrowSort,
                        contentDescription = if (sortByPriority) stringResource(R.string.sorting_by_priority) else stringResource(R.string.sort_by_priority),
                        tint = if (sortByPriority) accent else tertiary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        )
        Spacer(Modifier.height(6.dp))

        // Title + summary
        Row(verticalAlignment = Alignment.Bottom) {
            Text(ui("My Day"), color = textColor, fontSize = (20 * textScale).sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.width(8.dp))
            Text(
                if (tasks.isEmpty()) "" else if (activeCount == 0) "All done" else "$activeCount to do",
                color = secondary, fontSize = (12 * textScale).sp,
                modifier = Modifier.padding(bottom = 3.dp)
            )
        }

        if (tasks.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            val progress by animateFloatAsState(
                if (tasks.isEmpty()) 0f else doneCount.toFloat() / tasks.size, tween(300), label = "todoProgress"
            )
            LinearProgressIndicator(
                progress = { progress },
                modifier   = Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp)),
                color      = accent,
                trackColor = W11.divider(isDark)
            )
            Spacer(Modifier.height(10.dp))
            WidgetSegmented(
                options = listOf("All", "Active ($activeCount)", "Done ($doneCount)"),
                selected = filter.ordinal, isDark = isDark, textScale = textScale
            ) { i ->
                filter = TodoFilter.values()[i]
                saveTodoFilter(context, filter.name)
            }
        }
        Spacer(Modifier.height(10.dp))

        // Quick-add field — always visible; Enter adds the task and keeps the keyboard open
        // for the next one.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(W11.tileFill(isDark))
                .padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(FluentIcon.Add, null, tint = accent, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(10.dp))
            BasicTextField(
                value = newTaskText,
                onValueChange = { newTaskText = it },
                modifier = Modifier.weight(1f).heightIn(min = 36.dp),
                singleLine = true,
                textStyle = androidx.compose.ui.text.TextStyle(
                    fontFamily = io.github.norbertweb.bluebird.ui.theme.LocalBluebirdFontFamily.current,
                    fontSize = (13.5f * textScale).sp, color = textColor
                ),
                cursorBrush = androidx.compose.ui.graphics.SolidColor(accent),
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = androidx.compose.foundation.text.KeyboardActions(onDone = { submitNewTask() }),
                decorationBox = { inner ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (newTaskText.isEmpty()) {
                            Text("Add a task", color = tertiary, fontSize = (13.5f * textScale).sp)
                        }
                        inner()
                    }
                }
            )
            if (newTaskText.isNotBlank()) {
                IconButton(onClick = { submitNewTask() }, modifier = Modifier.size(30.dp)) {
                    Icon(FluentIcon.Checkmark, stringResource(R.string.save_task), tint = accent, modifier = Modifier.size(18.dp))
                }
            }
        }
        Spacer(Modifier.height(8.dp))

        if (tasks.isEmpty()) {
            Text(stringResource(R.string.nothing_on_your_list_tap_to_add_a_task), color = tertiary, fontSize = (12 * textScale).sp, fontWeight = FontWeight.Medium)
        } else if (visibleOpen.isEmpty() && visibleDone.isEmpty() && filter != TodoFilter.ALL) {
            Text(
                if (filter == TodoFilter.DONE) stringResource(R.string.no_completed_tasks_yet) else stringResource(R.string.nothing_active_nice_work),
                color = tertiary, fontSize = (12 * textScale).sp, fontWeight = FontWeight.Medium
            )
        }

        Column(
            modifier = Modifier.animateContentSize(),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            visibleOpen.forEach { task -> key(task.id) { TaskRow(task) } }

            if (filter == TodoFilter.ALL && openTasks.size > 6) {
                ExpandToggle(showAll, textScale) { showAll = !showAll }
            }

            // Completed section
            if (filter == TodoFilter.ALL && finishedTasks.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { showCompleted = !showCompleted }
                        .padding(horizontal = 4.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        if (showCompleted) FluentIcon.ChevronDown else FluentIcon.ChevronRight, null,
                        tint = secondary, modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Completed  ${finishedTasks.size}", color = secondary, fontSize = (12 * textScale).sp, fontWeight = FontWeight.Medium)
                }
            }
            visibleDone.forEach { task -> key(task.id) { TaskRow(task) } }
        }

        if (doneCount > 0) {
            Spacer(Modifier.height(6.dp))
            Text(
                stringResource(R.string.clear_completed),
                color = W11.link(isDark),
                fontSize = (11.5f * textScale).sp,
                modifier = Modifier.clip(RoundedCornerShape(4.dp)).clickable { save(tasks.filterNot { it.done }) }.padding(vertical = 4.dp, horizontal = 2.dp)
            )
        }
    }
}

// ─────────────────────────────────────────────────────────
// Sticky Notes widget — "Take a note" box, balanced two-column board, tap a note to edit it
// (text, color, delete). Note colors adapt to the theme, so notes stay readable in dark mode.
// ─────────────────────────────────────────────────────────

/** Note body and ink colors for the current theme. The stored hex is the light pastel. */
private fun noteBody(hex: String, isDark: Boolean): Color {
    val base = stickyColor(hex)
    return if (isDark) androidx.compose.ui.graphics.lerp(base, Color(0xFF111111), 0.60f) else base
}
private fun noteInk(isDark: Boolean): Color = if (isDark) Color(0xFFF3F1E8) else Color(0xFF2E2B22)

@Composable
private fun StickyNotesWidget(isDark: Boolean, context: Context, textScale: Float) {
    val textColor = W11.textPrimary(isDark)
    val tertiary  = W11.textTertiary(isDark)
    val accent    = LocalWidgetAccent.current
    var notes        by remember { mutableStateOf(loadStickyNotes(context)) }
    // null = editor closed, "" = writing a new note, otherwise the id of the note being edited
    var editingId    by remember { mutableStateOf<String?>(null) }
    var draftText    by remember { mutableStateOf("") }
    var draftColor   by remember { mutableStateOf(StickyNoteColors.default) }
    var showAll      by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }

    fun save(updated: List<StickyNote>) { notes = updated; saveStickyNotes(context, updated) }
    fun openEditor(note: StickyNote?) {
        editingId = note?.id ?: ""
        draftText = note?.text ?: ""
        draftColor = note?.colorHex ?: StickyNoteColors.default
    }
    fun closeEditor() { editingId = null; draftText = ""; draftColor = StickyNoteColors.default }
    fun commit() {
        val id = editingId
        if (id != null && draftText.isNotBlank()) {
            if (id.isEmpty()) save(listOf(StickyNote(UUID.randomUUID().toString(), draftText.trim(), draftColor)) + notes)
            else save(notes.map { if (it.id == id) it.copy(text = draftText.trim(), colorHex = draftColor) else it })
        }
        closeEditor()
    }

    LaunchedEffect(editingId) {
        if (editingId != null) { delay(80); runCatching { focusRequester.requestFocus() } }
    }

    val shown = if (showAll || notes.size <= 6) notes else notes.take(6)

    WidgetCard(isDark) {
        WidgetHeader(
            stringResource(R.string.sticky_notes), FluentIcon.Pin, textColor, textScale,
            iconTint = Color(0xFFFFD43B),
            trailing = {
                if (notes.isNotEmpty()) Text("${notes.size}", color = tertiary, fontSize = (11.5f * textScale).sp)
            }
        )
        Spacer(Modifier.height(10.dp))

        if (editingId == null) {
            // "Take a note…" entry point
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(W11.tileFill(isDark))
                    .clickable { openEditor(null) }
                    .padding(horizontal = 12.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(FluentIcon.Add, null, tint = accent, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(10.dp))
                Text(stringResource(R.string.write_a_note), color = tertiary, fontSize = (13.5f * textScale).sp)
            }
        } else {
            // Editor — drawn in the note's own color so the choice is visible while typing
            val body = noteBody(draftColor, isDark)
            val ink = noteInk(isDark)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(body)
                    .padding(12.dp)
            ) {
                BasicTextField(
                    value = draftText,
                    onValueChange = { draftText = it },
                    modifier = Modifier.fillMaxWidth().focusRequester(focusRequester).heightIn(min = 72.dp),
                    textStyle = androidx.compose.ui.text.TextStyle(
                        fontFamily = io.github.norbertweb.bluebird.ui.theme.LocalBluebirdFontFamily.current,
                        fontSize = (14 * textScale).sp, color = ink, fontWeight = FontWeight.Normal, lineHeight = (19 * textScale).sp
                    ),
                    cursorBrush = androidx.compose.ui.graphics.SolidColor(ink),
                    decorationBox = { inner ->
                        Box(contentAlignment = Alignment.TopStart) {
                            if (draftText.isEmpty()) {
                                Text(stringResource(R.string.write_a_note), fontSize = (14 * textScale).sp, color = ink.copy(alpha = 0.45f))
                            }
                            inner()
                        }
                    }
                )
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StickyNoteColors.palette.forEach { hex ->
                            val selected = hex == draftColor
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(noteBody(hex, isDark))
                                    .border(if (selected) 2.dp else 1.dp, if (selected) ink else ink.copy(alpha = 0.25f), CircleShape)
                                    .clickable { draftColor = hex }
                            )
                        }
                    }
                    if (editingId != null && editingId != "") {
                        IconButton(
                            onClick = { val id = editingId; save(notes.filterNot { it.id == id }); closeEditor() },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(FluentIcon.Delete, stringResource(R.string.delete_note), tint = ink.copy(alpha = 0.75f), modifier = Modifier.size(16.dp))
                        }
                    }
                    IconButton(onClick = { closeEditor() }, modifier = Modifier.size(32.dp)) {
                        Icon(FluentIcon.Dismiss, stringResource(R.string.cancel), tint = ink.copy(alpha = 0.75f), modifier = Modifier.size(16.dp))
                    }
                    IconButton(onClick = { commit() }, modifier = Modifier.size(32.dp)) {
                        Icon(FluentIcon.Checkmark, stringResource(R.string.save_note), tint = ink, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        if (notes.isEmpty() && editingId == null) {
            Spacer(Modifier.height(10.dp))
            Text(stringResource(R.string.no_notes_yet_tap_to_jot_something_down), color = tertiary, fontSize = (12 * textScale).sp, fontWeight = FontWeight.Medium)
        }

        if (shown.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            // Two balanced columns: each note goes to the column that is currently shorter
            // (estimated from text length), so tall and short notes interlock like a real board.
            val left = mutableListOf<StickyNote>()
            val right = mutableListOf<StickyNote>()
            var lh = 0; var rh = 0
            shown.forEach { n ->
                val est = 48 + (n.text.length / 18 + n.text.count { it == '\n' }).coerceAtMost(7) * 16
                if (lh <= rh) { left.add(n); lh += est } else { right.add(n); rh += est }
            }
            Row(
                modifier = Modifier.fillMaxWidth().animateContentSize(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top
            ) {
                listOf(left, right).forEach { col ->
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        col.forEach { note ->
                            key(note.id) {
                                StickyNoteCard(note, isDark, textScale, onClick = { openEditor(note) })
                            }
                        }
                    }
                }
            }
            if (notes.size > 6) {
                ExpandToggle(showAll, textScale) { showAll = !showAll }
            }
        }
    }
}

/** A single sticky note: flat, theme-aware color, readable ink; tap to edit. */
@Composable
private fun StickyNoteCard(
    note: StickyNote,
    isDark: Boolean,
    textScale: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ink = noteInk(isDark)
    val shape = RoundedCornerShape(10.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(noteBody(note.colorHex, isDark))
            .clickable(onClick = onClick)
            .heightIn(min = 64.dp)
            .padding(horizontal = 11.dp, vertical = 10.dp)
    ) {
        Text(
            note.text,
            color = ink,
            fontSize = (12.5f * textScale).sp,
            fontWeight = FontWeight.Normal,
            maxLines = 8,
            overflow = TextOverflow.Ellipsis,
            lineHeight = (17 * textScale).sp
        )
    }
}

// ─────────────────────────────────────────────────────────
// 12. Upcoming Alarm Widget
// ─────────────────────────────────────────────────────────
@Composable
private fun AlarmWidget(isDark: Boolean, context: Context, textScale: Float) {
    val textColor = W11.textPrimary(isDark)

    val triggerMs = remember {
        try {
            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            am.nextAlarmClock?.triggerTime
        } catch (e: Exception) { null }
    }

    WidgetCard(isDark) {
        WidgetHeader(stringResource(R.string.next_alarm), FluentIcon.Alarm, textColor, textScale, iconTint = Color(0xFFFFB900))
        Spacer(Modifier.height(10.dp))
        if (triggerMs == null) {
            Text(stringResource(R.string.no_alarm_set), color = W11.textSecondary(isDark), fontSize = (12 * textScale).sp, fontWeight = FontWeight.Medium)
        } else {
            WidgetTile(isDark, Modifier.fillMaxWidth(), padding = 12.dp) {
                Text(
                    SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(triggerMs)),
                    color = textColor, fontSize = (28 * textScale).sp, fontWeight = FontWeight.Normal
                )
                Text(
                    SimpleDateFormat("EEEE, MMM d", Locale.getDefault()).format(Date(triggerMs)),
                    color = W11.textSecondary(isDark), fontSize = (12 * textScale).sp
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────
// 13. Network Speed Widget — NEW
// ─────────────────────────────────────────────────────────
@Composable
private fun NetworkSpeedWidget(isDark: Boolean, textScale: Float) {
    val textColor = if (isDark) bluebirdColors.TextPrimary else bluebirdColors.TextPrimaryLight
    val windowRuntime = LocalWindowRuntime.current
    var rxSpeed by remember { mutableStateOf("— KB/s") }
    var txSpeed by remember { mutableStateOf("— KB/s") }

    LaunchedEffect(Unit) {
        var prevRx = TrafficStats.getTotalRxBytes()
        var prevTx = TrafficStats.getTotalTxBytes()
        while (isActive) {
            // Hidden widgets should not poll at dashboard cadence.
            delay(if (windowRuntime.isMinimized) 10000 else 2000)
            val curRx = TrafficStats.getTotalRxBytes()
            val curTx = TrafficStats.getTotalTxBytes()
            val diffRx = (curRx - prevRx).coerceAtLeast(0)
            val diffTx = (curTx - prevTx).coerceAtLeast(0)
            rxSpeed = formatSpeed(diffRx)
            txSpeed = formatSpeed(diffTx)
            prevRx = curRx; prevTx = curTx
        }
    }

    WidgetCard(isDark) {
        WidgetHeader(stringResource(R.string.network_speed), FluentIcon.TopSpeed, textColor, textScale, iconTint = LocalWidgetAccent.current)
        Spacer(Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SpeedTile(Modifier.weight(1f), isDark, textScale, stringResource(R.string.download), FluentIcon.ArrowDownload, LocalWidgetAccent.current, rxSpeed)
            SpeedTile(Modifier.weight(1f), isDark, textScale, stringResource(R.string.upload), FluentIcon.ArrowUpload, bluebirdColors.Success, txSpeed)
        }
    }
}

@Composable
private fun SpeedTile(
    modifier: Modifier,
    isDark: Boolean,
    textScale: Float,
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    value: String
) {
    WidgetTile(isDark, modifier, padding = 10.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(14.dp))
            Text(label, color = W11.textTertiary(isDark), fontSize = (10.5f * textScale).sp, fontWeight = FontWeight.Medium)
        }
        Spacer(Modifier.height(2.dp))
        Text(value, color = W11.textPrimary(isDark), fontSize = (16 * textScale).sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

private fun formatSpeed(bytesPerSec: Long): String {
    return when {
        bytesPerSec < 1024      -> "${bytesPerSec} B/s"
        bytesPerSec < 1024*1024 -> "${"%.1f".format(bytesPerSec/1024f)} KB/s"
        else                    -> "${"%.1f".format(bytesPerSec/1024f/1024f)} MB/s"
    }
}

// ─────────────────────────────────────────────────────────
// 14. Screen Time Widget — NEW
// ─────────────────────────────────────────────────────────
@Composable
private fun ScreenTimeWidget(isDark: Boolean, context: Context, textScale: Float) {
    val textColor = if (isDark) bluebirdColors.TextPrimary else bluebirdColors.TextPrimaryLight

    val hasPermission = remember {
        try {
            val ops = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
            val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ops.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, android.os.Process.myUid(), context.packageName)
            } else {
                @Suppress("DEPRECATION")
                ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, android.os.Process.myUid(), context.packageName)
            }
            mode == AppOpsManager.MODE_ALLOWED
        } catch (e: Exception) { false }
    }

    data class AppUsage(val name: String, val minutes: Long, val fraction: Float)

    var topApps by remember { mutableStateOf<List<AppUsage>>(emptyList()) }

    LaunchedEffect(hasPermission) {
        if (!hasPermission) return@LaunchedEffect
        withContext(Dispatchers.IO) {
            try {
                val usm   = context.getSystemService(Context.USAGE_STATS_SERVICE) as android.app.usage.UsageStatsManager
                val end   = System.currentTimeMillis()
                val start = end - 24 * 60 * 60 * 1000L
                val stats = usm.queryUsageStats(android.app.usage.UsageStatsManager.INTERVAL_DAILY, start, end)
                    .filter { it.totalTimeInForeground > 0 }
                    .sortedByDescending { it.totalTimeInForeground }
                    .take(4)
                val total = stats.sumOf { it.totalTimeInForeground }.coerceAtLeast(1)
                val result = stats.map { s ->
                    val name = try {
                        context.packageManager.getApplicationLabel(
                            context.packageManager.getApplicationInfo(s.packageName, 0)
                        ).toString()
                    } catch (e: Exception) { s.packageName.substringAfterLast('.') }
                    AppUsage(name, s.totalTimeInForeground / 60000, s.totalTimeInForeground.toFloat() / total)
                }
                withContext(Dispatchers.Main) { topApps = result }
            } catch (e: Exception) { }
        }
    }

    WidgetCard(isDark) {
        WidgetHeader(stringResource(R.string.screen_time), FluentIcon.PhoneAndroid, textColor, textScale)
        Spacer(Modifier.height(10.dp))
        if (!hasPermission) {
            TextButton(onClick = {
                context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }) { Text(stringResource(R.string.grant_usage_access), fontSize = (12 * textScale).sp) }
        } else if (topApps.isEmpty()) {
            Text(stringResource(R.string.no_data_yet), color = textColor.copy(alpha = 0.5f), fontSize = (12 * textScale).sp, fontWeight = FontWeight.Medium)
        } else {
            topApps.forEach { app ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(app.name, color = textColor, fontSize = (12 * textScale).sp,
                        maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.width(90.dp))
                    LinearProgressIndicator(
                        progress = { app.fraction },
                        modifier = Modifier.weight(1f).height(5.dp).clip(RoundedCornerShape(3.dp)),
                        color      = LocalWidgetAccent.current,
                        trackColor = widgetDividerColor(textColor)
                    )
                    Text("${app.minutes}m", color = textColor.copy(alpha = 0.55f), fontSize = (10 * textScale).sp,
                        modifier = Modifier.width(32.dp), textAlign = androidx.compose.ui.text.style.TextAlign.End)
                }
            }
        }
    }
}


// Some OEM builds of AppWidgetServiceImpl throw a NullPointerException (surfaced to us as a
// RuntimeException wrapping a RemoteException) from start/stopListening when a provider
// is mid-update. Listening is best-effort UI refresh, so never let it take the launcher down.
private fun safeStartListening(host: android.appwidget.AppWidgetHost) {
    try { host.startListening() } catch (_: RuntimeException) { }
}

private fun safeStopListening(host: android.appwidget.AppWidgetHost) {
    try { host.stopListening() } catch (_: RuntimeException) { }
}
