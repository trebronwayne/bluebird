package io.github.norbertweb.bluebird.ui.screens

import android.content.Context
import android.content.SharedPreferences
import android.text.format.DateFormat
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import io.github.norbertweb.bluebird.ui.components.BluebirdNotification
import io.github.norbertweb.bluebird.ui.components.NotificationCategory
import io.github.norbertweb.bluebird.ui.components.NotificationCenter
import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

// ═══════════════════════════════════════════════════════════════════════════
//  CalendarStore.kt
//  One source of truth for calendars + events, shared by the Calendar app
//  (CalendarScreen in AppScreens.kt) and the calendar flyout.
//   • survives restarts (JSON in SharedPreferences, written on every change)
//   • recurring events (daily / weekly / monthly / yearly)
//   • CalendarReminders: turns "reminder before start" into in-app notifications
// ═══════════════════════════════════════════════════════════════════════════

enum class CalRepeat(val label: String) {
    NONE("Does not repeat"),
    DAILY("Daily"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly"),
    YEARLY("Yearly")
}

// ───────────────────────────── Occurrence helpers ───────────────────────────

internal fun CalEvent.startDate(): LocalDate = LocalDate.of(year, month + 1, day)

/** True if this event (or one of its repeats) falls on [d]. */
internal fun CalEvent.occursOn(d: LocalDate): Boolean {
    val s = startDate()
    if (d.isBefore(s)) return false
    return when (repeat) {
        CalRepeat.NONE -> d == s
        CalRepeat.DAILY -> true
        CalRepeat.WEEKLY -> d.dayOfWeek == s.dayOfWeek
        CalRepeat.MONTHLY -> d.dayOfMonth == minOf(s.dayOfMonth, d.lengthOfMonth())
        CalRepeat.YEARLY -> d.monthValue == s.monthValue &&
            d.dayOfMonth == minOf(s.dayOfMonth, d.month.length(d.isLeapYear))
    }
}

/** A copy of this event placed on [d] (used for repeats, so every screen sees a normal event). */
internal fun CalEvent.onDate(d: LocalDate): CalEvent =
    copy(day = d.dayOfMonth, month = d.monthValue - 1, year = d.year)

private val calOrder = compareBy<CalEvent>({ !it.isAllDay }, { parseMinutes(it.time) ?: 540 })

/**
 * Drop-in replacement for the old "events grouped by date" map. Looking a date up
 * computes that day's events on demand, so recurring events show on every repeat.
 */
internal class CalOccurrenceMap(
    events: List<CalEvent>,
    visibleCalendarIds: Set<Int>
) : HashMap<LocalDate, List<CalEvent>>() {
    private val source = events.filter { it.calendarId in visibleCalendarIds }
    private val cache = HashMap<LocalDate, List<CalEvent>>()

    override fun get(key: LocalDate): List<CalEvent>? =
        cache.getOrPut(key) {
            source.filter { it.occursOn(key) }.map { it.onDate(key) }.sortedWith(calOrder)
        }
}

/** Accepts "meet.example.com/abc" and returns a usable https link ("" stays ""). */
internal fun normalizeUrl(raw: String): String {
    val s = raw.trim()
    if (s.isEmpty()) return ""
    return if (s.startsWith("http://", true) || s.startsWith("https://", true)) s else "https://$s"
}

// ───────────────────────────── Store ────────────────────────────────────────

internal object CalendarStore {
    private const val PREFS = "bluebird_calendar_store"
    private var appContext: Context? = null
    private var loaded = false

    var events by mutableStateOf<List<CalEvent>>(emptyList())
        private set
    var calendars by mutableStateOf(listOf(CalCalendar(0, "Calendar", calendarPalette[0])))
        private set

    /** Safe to call from anywhere, any number of times. Loads from disk once. */
    @Synchronized
    fun init(context: Context) {
        if (loaded) return
        appContext = context.applicationContext
        val sp = prefs() ?: return
        runCatching {
            sp.getString("calendars", null)?.let { json ->
                val list = JSONArray(json).let { arr ->
                    (0 until arr.length()).map { arr.getJSONObject(it).toCalendar() }
                }
                if (list.isNotEmpty()) calendars = list
            }
        }
        runCatching {
            sp.getString("events", null)?.let { json ->
                val arr = JSONArray(json)
                events = (0 until arr.length()).map { arr.getJSONObject(it).toEvent() }
            }
        }
        loaded = true
    }

    fun replaceEvents(list: List<CalEvent>) { events = list; persist() }
    fun replaceCalendars(list: List<CalCalendar>) { calendars = list; persist() }

    /** Events on [date] from visible calendars, repeats included, all-day first then by time. */
    fun occurrencesOn(date: LocalDate): List<CalEvent> {
        val visible = calendars.filter { it.visible }.map { it.id }.toSet()
        return events
            .filter { it.calendarId in visible && it.occursOn(date) }
            .map { it.onDate(date) }
            .sortedWith(calOrder)
    }

    private fun prefs(): SharedPreferences? =
        appContext?.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun persist() {
        val sp = prefs() ?: return
        sp.edit()
            .putString("events", JSONArray().also { a -> events.forEach { a.put(it.toJson()) } }.toString())
            .putString("calendars", JSONArray().also { a -> calendars.forEach { a.put(it.toJson()) } }.toString())
            .apply()
    }

    private fun CalEvent.toJson(): JSONObject = JSONObject()
        .put("id", id).put("title", title).put("time", time).put("endTime", endTime)
        .put("color", color.toArgb()).put("day", day).put("month", month).put("year", year)
        .put("allDay", isAllDay).put("location", location).put("calendarId", calendarId)
        .put("repeat", repeat.name).put("reminder", reminderMinutes)
        .put("meetingUrl", meetingUrl).put("chatUrl", chatUrl)

    private fun JSONObject.toEvent(): CalEvent = CalEvent(
        id = getInt("id"),
        title = optString("title"),
        time = optString("time"),
        endTime = optString("endTime"),
        color = Color(optInt("color", 0xFF0F6CBD.toInt())),
        day = getInt("day"),
        month = getInt("month"),
        year = getInt("year"),
        isAllDay = optBoolean("allDay", false),
        location = optString("location"),
        calendarId = optInt("calendarId", 0),
        repeat = runCatching { CalRepeat.valueOf(optString("repeat", "NONE")) }.getOrDefault(CalRepeat.NONE),
        reminderMinutes = optInt("reminder", 15),
        meetingUrl = optString("meetingUrl"),
        chatUrl = optString("chatUrl")
    )

    private fun CalCalendar.toJson(): JSONObject = JSONObject()
        .put("id", id).put("name", name).put("color", color.toArgb()).put("visible", visible)

    private fun JSONObject.toCalendar(): CalCalendar = CalCalendar(
        id = getInt("id"),
        name = optString("name", "Calendar"),
        color = Color(optInt("color", 0xFF0F6CBD.toInt())),
        visible = optBoolean("visible", true)
    )
}

// ───────────────────────────── Reminders ────────────────────────────────────

/**
 * Posts an in-app notification when an event's reminder time arrives.
 * Start it ONCE from the launcher root:
 *
 *     LaunchedEffect(Unit) { CalendarReminders.run(context) }
 *
 * Runs while the launcher process is alive (no system permission needed).
 * A reminder fires at most once per event per day, and up to 15 minutes after
 * the start time (so a brief pause or restart doesn't lose it).
 */
internal object CalendarReminders {
    private const val PREFS = "bluebird_calendar_reminders"
    private const val LATE_GRACE_MIN = 15L

    suspend fun run(context: Context) {
        val app = context.applicationContext
        CalendarStore.init(app)
        NotificationCenter.init(app)
        val sp = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        while (true) {
            runCatching { tick(app, sp) }
            delay(30_000L)
        }
    }

    private fun tick(ctx: Context, sp: SharedPreferences) {
        val now = LocalDateTime.now()
        val today = now.toLocalDate()
        val fmt = DateTimeFormatter.ofPattern(
            if (DateFormat.is24HourFormat(ctx)) "HH:mm" else "h:mm a", Locale.getDefault()
        )
        val fired = (sp.getStringSet("fired", emptySet()) ?: emptySet()).toMutableSet()
        var changed = false

        listOf(today, today.plusDays(1)).forEach { date ->
            CalendarStore.occurrencesOn(date).forEach { ev ->
                if (ev.isAllDay || ev.reminderMinutes < 0) return@forEach
                val startMin = parseMinutes(ev.time) ?: return@forEach
                val start = date.atTime(startMin / 60, startMin % 60)
                val remindAt = start.minusMinutes(ev.reminderMinutes.toLong())
                val key = "${ev.id}@$date"
                val due = !now.isBefore(remindAt) && now.isBefore(start.plusMinutes(LATE_GRACE_MIN))
                if (!due || key in fired) return@forEach

                val mins = Duration.between(now, start).toMinutes()
                val message = buildString {
                    if (mins > 0) {
                        append(io.github.norbertweb.bluebird.i18n.ui(ctx, "Starts at ${fmt.format(start)}, in $mins ${if (mins == 1L) "minute" else "minutes"}."))
                    } else {
                        append(io.github.norbertweb.bluebird.i18n.ui(ctx, "Scheduled to start at ${fmt.format(start)}."))
                    }
                    if (ev.location.isNotBlank()) append(io.github.norbertweb.bluebird.i18n.ui(ctx, " Location: ${ev.location}."))
                }
                val meeting = normalizeUrl(ev.meetingUrl)
                NotificationCenter.post(
                    BluebirdNotification(
                        id = "reminder-${ev.id}-$date",
                        category = NotificationCategory.REMINDER,
                        title = ev.title,
                        message = message,
                        createdAt = System.currentTimeMillis(),
                        expiresAt = start.plusHours(2).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(),
                        actionLabel = if (meeting.isNotEmpty()) "Join meeting" else null,
                        actionUri = meeting.ifEmpty { null }
                    )
                )
                fired += key
                changed = true
            }
        }

        if (changed) {
            val keep = today.minusDays(2)
            val pruned = fired.filter { k ->
                runCatching { !LocalDate.parse(k.substringAfter('@')).isBefore(keep) }.getOrDefault(false)
            }.toSet()
            sp.edit().putStringSet("fired", pruned).apply()
        }
    }
}
