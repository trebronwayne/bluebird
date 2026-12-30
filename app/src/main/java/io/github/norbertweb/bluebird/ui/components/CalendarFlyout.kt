package io.github.norbertweb.bluebird.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.text.format.DateFormat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import io.github.norbertweb.bluebird.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.norbertweb.bluebird.R
import io.github.norbertweb.bluebird.ui.screens.CalendarStore
import io.github.norbertweb.bluebird.ui.screens.parseMinutes
import io.github.norbertweb.bluebird.ui.theme.LocalTextScale
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Calendar
import java.util.Locale

// ═══════════════════════════════════════════════════════════════════════════
//  CalendarFlyout — Windows 11 "notification center" look, on real data
//
//   ┌ Notifications card (floating, hideable) ┐   ← NotificationCenter (Bluebird's own)
//   └─────────────────────────────────────────┘
//   ┌ Calendar card ──────────────────────────┐
//   │ header: big clock + date + [bell][✎][⌄] │
//   │ month grid — tap a date to see its agenda
//   │ agenda  ← events created in the Calendar app (CalendarStore)
//   │ footer: − 30 mins +            ▶ Focus  │
//   └─────────────────────────────────────────┘
//   ┌ Appearance card (opens from the ✎)      ┐
//   └─────────────────────────────────────────┘
// ═══════════════════════════════════════════════════════════════════════════
@Composable
fun CalendarFlyout(
    hazeState: dev.chrisbanes.haze.HazeState,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    // Load saved events and notifications before the first frame (idempotent, tiny files).
    remember {
        CalendarStore.init(context)
        NotificationCenter.init(context)
    }
    val prefs = rememberFlyoutPrefs()
    val t = rememberFlyoutTokens(accent, prefs)
    val m = rememberFlyoutMetrics()
    val textScale = LocalTextScale.current

    // Ticks once a second: header clock, "in 5 min" pill, relative notification times.
    var now by remember { mutableStateOf(Calendar.getInstance()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = Calendar.getInstance()
            delay(1000L)
        }
    }
    var displayed by remember { mutableStateOf(Calendar.getInstance()) }
    var selectedDate by remember { mutableStateOf<LocalDate?>(null) }
    var gridExpanded by remember { mutableStateOf(true) }
    var showAppearance by remember { mutableStateOf(false) }
    // Hidden every time the flyout opens; only the bell button shows it.
    var showNotifications by remember { mutableStateOf(false) }

    val today = LocalDate.of(now.get(Calendar.YEAR), now.get(Calendar.MONTH) + 1, now.get(Calendar.DAY_OF_MONTH))
    val agendaDate = selectedDate ?: today
    val agenda = buildAgenda(agendaDate, today, now, DateFormat.is24HourFormat(context))

    FlyoutStack(metrics = m, modifier = modifier) {
        // ── Floating notifications card (hide/show from the bell button below) ──
        AnimatedVisibility(
            visible = showNotifications,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Column {
                NotificationsCard(
                    hazeState = hazeState, t = t, m = m, textScale = textScale,
                    items = NotificationCenter.items,
                    nowMs = now.timeInMillis,
                    dndOn = NotificationCenter.doNotDisturb,
                    onToggleDnd = {
                        val next = !NotificationCenter.doNotDisturb
                        NotificationCenter.updateDoNotDisturb(next)
                        FlyoutHooks.onDoNotDisturbChanged?.invoke(next)
                    }
                )
                Spacer(Modifier.height(12.dp))
            }
        }

        // ── Main calendar card ──
        FlyoutCard(hazeState, t) {
            CalendarHeader(
                now = now, t = t, m = m, textScale = textScale,
                bigClock = prefs.showClockHeader,
                secondaryClock = FlyoutHooks.secondaryClockLabel,
                gridExpanded = gridExpanded,
                onToggleGrid = { gridExpanded = !gridExpanded },
                notificationsShown = showNotifications,
                unreadCount = NotificationCenter.unreadCount,
                onToggleNotifications = { showNotifications = !showNotifications },
                appearanceOpen = showAppearance,
                onToggleAppearance = { showAppearance = !showAppearance }
            )
            FlyoutDivider(t)

            AnimatedVisibility(
                visible = gridExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(Modifier.fillMaxWidth().background(t.sectionTint)) {
                    MonthNavRow(displayed, now, t, m, textScale) { displayed = it }
                    MonthGrid(
                        displayed, now, t, m, textScale, prefs.weekStartsMonday,
                        selectedDate = selectedDate, onSelect = { selectedDate = it }
                    )
                    Spacer(Modifier.height(8.dp))
                }
            }

            if (prefs.showAgenda) {
                if (gridExpanded) FlyoutDivider(t)
                AgendaSection(
                    events = agenda, isToday = agendaDate == today, date = agendaDate,
                    t = t, m = m, textScale = textScale,
                    maxHeight = when {
                        !gridExpanded -> 380.dp
                        m.compactHeight -> 140.dp
                        else -> 230.dp
                    }
                )
            }

            if (prefs.showFocusBar) {
                FlyoutDivider(t)
                FocusBar(t, m, textScale)
            }
        }

        // ── Appearance (accent color + toggles) ──
        AnimatedVisibility(
            visible = showAppearance,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Column {
                Spacer(Modifier.height(12.dp))
                FlyoutAppearanceCard(
                    prefs = prefs, kind = FlyoutKind.Calendar, launcherAccent = accent,
                    hazeState = hazeState, t = t, m = m, textScale = textScale,
                    onClose = { showAppearance = false }
                )
            }
        }
    }
}

// ───────────────────────────── Agenda data (real events) ────────────────────

private fun durationText(minutes: Int): String = when {
    minutes < 60 -> "$minutes min"
    minutes % 60 == 0 -> "${minutes / 60} hr"
    else -> "${minutes / 60} hr ${minutes % 60} min"
}

/** Turns the Calendar app's events for [date] into agenda rows. */
private fun buildAgenda(date: LocalDate, today: LocalDate, now: Calendar, is24: Boolean): List<AgendaEvent> {
    val nowMin = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
    val fmt = DateTimeFormatter.ofPattern(if (is24) "HH:mm" else "h:mm a", Locale.getDefault())
    val events = CalendarStore.occurrencesOn(date)

    // The next timed event starting within the hour gets the "in 5 min" pill (today only).
    val soonId: Int? = if (date == today) {
        events.firstOrNull { !it.isAllDay && (parseMinutes(it.time) ?: -1) > nowMin }
            ?.takeIf { (parseMinutes(it.time) ?: Int.MAX_VALUE) - nowMin <= 60 }
            ?.id
    } else null

    return events.map { ev ->
        val start = if (ev.isAllDay) null else parseMinutes(ev.time)
        val end = if (ev.isAllDay) null else parseMinutes(ev.endTime)
        val untilStart = if (start != null) start - nowMin else 0
        AgendaEvent(
            id = ev.id,
            startLabel = if (start == null) "All day" else fmt.format(LocalTime.of(start / 60, start % 60)),
            durationLabel = if (start != null && end != null && end > start) durationText(end - start) else "",
            title = ev.title,
            location = ev.location,
            color = ev.color,
            recurring = ev.repeat != io.github.norbertweb.bluebird.ui.screens.CalRepeat.NONE,
            muted = ev.reminderMinutes < 0,
            meetingUrl = ev.meetingUrl,
            chatUrl = ev.chatUrl,
            startsInLabel = if (ev.id == soonId) {
                if (untilStart >= 60) "in 1 hr" else "in $untilStart min"
            } else null,
            isPast = date < today || (date == today && end != null && end <= nowMin)
        )
    }
}

private fun openLink(context: Context, url: String) {
    if (url.isBlank()) return
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}

// ───────────────────────────── Notifications card ───────────────────────────

@Composable
private fun NotificationsCard(
    hazeState: dev.chrisbanes.haze.HazeState,
    t: FlyoutTokens,
    m: FlyoutMetrics,
    textScale: Float,
    items: List<BluebirdNotification>,
    nowMs: Long,
    dndOn: Boolean,
    onToggleDnd: () -> Unit
) {
    val context = LocalContext.current
    val logo = rememberAppLogo()
    val unread = items.count { !NotificationCenter.isRead(it.id) }

    FlyoutCard(hazeState, t) {
        Row(
            Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 12.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Notifications", color = t.text, fontSize = m.font(14f, textScale),
                fontWeight = FontWeight.SemiBold
            )
            if (unread > 0) {
                Spacer(Modifier.width(8.dp))
                Box(
                    Modifier.clip(CircleShape).background(t.accent).padding(horizontal = 7.dp, vertical = 1.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "$unread", color = t.onAccent, fontSize = m.font(11f, textScale),
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            FlyoutIconButton(
                FlyoutGlyph.BellZ, "Do not disturb", t,
                size = 28.dp, glyphSize = 16.dp, active = dndOn, onClick = onToggleDnd
            )
            if (items.isNotEmpty()) {
                Spacer(Modifier.width(8.dp))
                FlyoutTextButton("Clear all", t, m, textScale) { NotificationCenter.clearAll() }
            }
        }

        if (dndOn) {
            Text(
                "Do not disturb is on",
                color = t.textTertiary, fontSize = m.font(12f, textScale),
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 8.dp)
            )
        }

        if (items.isEmpty()) {
            Box(
                Modifier.fillMaxWidth().height(if (m.compactHeight) 96.dp else 188.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("No new notifications", color = t.text, fontSize = m.font(13f, textScale))
            }
        } else {
            Column(Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, bottom = 12.dp)) {
                // Group header: the app logo and name, as on Windows.
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        Modifier.size(20.dp).clip(RoundedCornerShape(5.dp)).background(t.itemFill),
                        contentAlignment = Alignment.Center
                    ) {
                        if (logo != null) Image(logo, null, Modifier.size(20.dp))
                    }
                    Text("Bluebird", color = t.text, fontSize = m.font(13f, textScale), modifier = Modifier.weight(1f))
                    Text("${items.size}", color = t.textTertiary, fontSize = m.font(12f, textScale))
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items.forEach { n -> NotificationItem(n, nowMs, t, m, textScale, context) }
                }
            }
        }
    }
}

/**
 * One notification:
 *   CATEGORY · 5 min ago                 Important   ✕
 *   Title (semi-bold)
 *   Message (up to three lines; tap to expand)
 *   [ Action ]
 */
@Composable
private fun NotificationItem(
    n: BluebirdNotification,
    nowMs: Long,
    t: FlyoutTokens,
    m: FlyoutMetrics,
    textScale: Float,
    context: Context
) {
    var expanded by remember { mutableStateOf(false) }
    val unread = !NotificationCenter.isRead(n.id)
    val important = n.priority == NotificationPriority.HIGH
    val shape = RoundedCornerShape(8.dp)

    Row(
        Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .clip(shape)
            .background(t.itemFill)
            .border(1.dp, t.itemStroke, shape)
            .clickable {
                expanded = !expanded
                NotificationCenter.markRead(n.id)
            }
    ) {
        if (important) Box(Modifier.width(3.dp).fillMaxHeight().background(t.accent))
        Column(Modifier.weight(1f).padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (unread) {
                    Box(Modifier.size(6.dp).clip(CircleShape).background(t.accent))
                    Spacer(Modifier.width(6.dp))
                }
                Text(
                    n.category.label.uppercase(), color = t.textTertiary,
                    fontSize = m.font(10.5f, textScale), fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.5.sp, maxLines = 1
                )
                Text(
                    "  ·  " + notificationTimeLabel(n.createdAt, nowMs), color = t.textTertiary,
                    fontSize = m.font(11f, textScale), maxLines = 1,
                    modifier = Modifier.weight(1f)
                )
                if (important) {
                    Text(
                        "Important", color = if (t.isDark) t.accent else t.text,
                        fontSize = m.font(11f, textScale), fontWeight = FontWeight.SemiBold
                    )
                }
                FlyoutIconButton(
                    FlyoutGlyph.Close, "Dismiss notification", t,
                    size = 28.dp, glyphSize = 11.dp, plain = true
                ) { NotificationCenter.dismiss(n.id) }
            }
            Spacer(Modifier.height(2.dp))
            Text(
                n.title, color = t.text, fontSize = m.font(14f, textScale),
                fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(end = 6.dp)
            )
            Spacer(Modifier.height(3.dp))
            Text(
                n.message, color = t.textSecondary, fontSize = m.font(13f, textScale),
                maxLines = if (expanded) 12 else 3, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(end = 6.dp)
            )
            if (n.actionLabel != null && n.actionUri != null) {
                Spacer(Modifier.height(10.dp))
                FlyoutTextButton(n.actionLabel, t, m, textScale) {
                    NotificationCenter.markRead(n.id)
                    val uri = n.actionUri
                    if (uri.startsWith("http://", true) || uri.startsWith("https://", true)) {
                        FlyoutHooks.onOpenUrl?.invoke(uri) ?: openLink(context, uri)
                    }
                    else FlyoutHooks.onNotificationAction?.invoke(uri)
                }
            }
        }
    }
}

// ───────────────────────────── Header ───────────────────────────────────────

@Composable
private fun CalendarHeader(
    now: Calendar,
    t: FlyoutTokens,
    m: FlyoutMetrics,
    textScale: Float,
    bigClock: Boolean,
    secondaryClock: String?,
    gridExpanded: Boolean,
    onToggleGrid: () -> Unit,
    notificationsShown: Boolean,
    unreadCount: Int,
    onToggleNotifications: () -> Unit,
    appearanceOpen: Boolean,
    onToggleAppearance: () -> Unit
) {
    val timeFmt = remember { SimpleDateFormat("h:mm:ss", Locale.getDefault()) }
    val ampmFmt = remember { SimpleDateFormat("a", Locale.getDefault()) }
    val dateFmt = remember { SimpleDateFormat("EEEE, MMMM d", Locale.getDefault()) }

    Column(
        Modifier
            .fillMaxWidth()
            .padding(
                start = 20.dp, end = 12.dp,
                top = if (bigClock) 16.dp else 11.dp,
                bottom = if (bigClock) 14.dp else 11.dp
            )
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f), verticalAlignment = Alignment.Bottom) {
                if (bigClock) {
                    Text(
                        timeFmt.format(now.time), color = t.text,
                        fontSize = m.font(34f, textScale), fontWeight = FontWeight.SemiBold, maxLines = 1
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        ampmFmt.format(now.time), color = t.text,
                        fontSize = m.font(16f, textScale), maxLines = 1,
                        modifier = Modifier.padding(bottom = 5.dp)
                    )
                } else {
                    Text(
                        dateFmt.format(now.time), color = t.text,
                        fontSize = m.font(15f, textScale), maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                }
            }
            // Hide / show the floating notifications card
            FlyoutIconButton(
                glyph = FlyoutGlyph.Bell,
                description = if (notificationsShown) "Hide notifications card" else "Show notifications card",
                t = t, size = 28.dp, glyphSize = 15.dp,
                active = notificationsShown,
                badge = !notificationsShown && unreadCount > 0, onClick = onToggleNotifications
            )
            Spacer(Modifier.width(6.dp))
            // Appearance (accent color + options)
            FlyoutIconButton(
                glyph = FlyoutGlyph.Pencil, description = "Appearance",
                t = t, size = 28.dp, glyphSize = 14.dp, active = appearanceOpen, onClick = onToggleAppearance
            )
            Spacer(Modifier.width(6.dp))
            // Collapse / expand the month grid (the chevron in the screenshots)
            FlyoutIconButton(
                glyph = if (gridExpanded) FlyoutGlyph.ChevronDown else FlyoutGlyph.ChevronUp,
                description = if (gridExpanded) "Collapse calendar" else "Expand calendar",
                t = t, size = 28.dp, glyphSize = 16.dp, onClick = onToggleGrid
            )
        }
        if (bigClock) {
            Text(
                dateFmt.format(now.time), color = t.text,
                fontSize = m.font(14f, textScale), maxLines = 1
            )
            // PLACEHOLDER: FlyoutHooks.secondaryClockLabel (e.g. a second time zone)
            if (secondaryClock != null) {
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    Text(secondaryClock, color = t.textSecondary, fontSize = m.font(13f, textScale))
                }
            }
        }
    }
}

// ───────────────────────────── Month navigation + grid ──────────────────────

@Composable
private fun MonthNavRow(
    displayed: Calendar,
    today: Calendar,
    t: FlyoutTokens,
    m: FlyoutMetrics,
    textScale: Float,
    onChange: (Calendar) -> Unit
) {
    val monthYear = remember(displayed.get(Calendar.MONTH), displayed.get(Calendar.YEAR)) {
        SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(displayed.time)
    }
    val isCurrentMonth = displayed.get(Calendar.YEAR) == today.get(Calendar.YEAR) &&
        displayed.get(Calendar.MONTH) == today.get(Calendar.MONTH)

    Row(
        Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            monthYear, color = t.text, fontSize = m.font(14f, textScale),
            fontWeight = FontWeight.SemiBold, maxLines = 1
        )
        if (!isCurrentMonth) {
            Spacer(Modifier.width(10.dp))
            Box(
                Modifier
                    .clip(CircleShape)
                    .background(t.accent.copy(alpha = if (t.isDark) 0.20f else 0.14f))
                    .clickable { onChange(Calendar.getInstance()) }
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    stringResource(R.string.jump_to_today),
                    color = if (t.isDark) t.accent else t.text,
                    fontSize = m.font(11f, textScale), fontWeight = FontWeight.SemiBold, maxLines = 1
                )
            }
        }
        Spacer(Modifier.weight(1f))
        NavTriangle(FlyoutGlyph.TriangleUp, stringResource(R.string.previous_month), t) {
            onChange((displayed.clone() as Calendar).apply { add(Calendar.MONTH, -1) })
        }
        NavTriangle(FlyoutGlyph.TriangleDown, stringResource(R.string.next_month), t) {
            onChange((displayed.clone() as Calendar).apply { add(Calendar.MONTH, 1) })
        }
    }
}

@Composable
private fun NavTriangle(glyph: FlyoutGlyph, description: String, t: FlyoutTokens, onClick: () -> Unit) {
    // The small grey ▲ ▼ from the screenshots (previous / next month)
    FlyoutIconButton(
        glyph = glyph, description = description, t = t,
        size = 36.dp, glyphSize = 14.dp, plain = true, onClick = onClick
    )
}

@Composable
private fun MonthGrid(
    displayed: Calendar,
    today: Calendar,
    t: FlyoutTokens,
    m: FlyoutMetrics,
    textScale: Float,
    mondayFirst: Boolean,
    selectedDate: LocalDate?,
    onSelect: (LocalDate?) -> Unit
) {
    val year = displayed.get(Calendar.YEAR)
    val month = displayed.get(Calendar.MONTH)

    val first = remember(year, month) {
        Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month)
            set(Calendar.DAY_OF_MONTH, 1)
        }
    }
    val dow = first.get(Calendar.DAY_OF_WEEK) // Sunday = 1 … Saturday = 7
    val firstDayOffset = if (mondayFirst) (dow + 5) % 7 else dow - 1
    val daysInMonth = first.getActualMaximum(Calendar.DAY_OF_MONTH)
    val daysInPrevMonth = remember(year, month) {
        Calendar.getInstance().apply {
            set(Calendar.YEAR, year); set(Calendar.MONTH, month); set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, -1)
        }.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    // Dark screenshot uses two-letter labels (Su Mo …), light uses one letter (S M …).
    val english = java.util.Locale.getDefault().language == "en"
    val sundayFirst = if (english) {
        if (t.isDark) listOf("Su", "Mo", "Tu", "We", "Th", "Fr", "Sa")
        else listOf("S", "M", "T", "W", "T", "F", "S")
    } else {
        // Day letters come from the language in use, Sunday first.
        (listOf(java.time.DayOfWeek.SUNDAY) + java.time.DayOfWeek.values().take(6))
            .map { it.getDisplayName(java.time.format.TextStyle.NARROW, java.util.Locale.getDefault()) }
    }
    val weekDays = if (mondayFirst) sundayFirst.drop(1) + sundayFirst.first() else sundayFirst

    val isCurrentMonth = year == today.get(Calendar.YEAR) && month == today.get(Calendar.MONTH)
    val todayDay = today.get(Calendar.DAY_OF_MONTH)
    val totalCells = ((firstDayOffset + daysInMonth + 6) / 7) * 7

    BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
        // Row pitch is 44dp at full width, and shrinks gracefully on narrow flyouts.
        val cellH: Dp = minOf(44.dp, maxWidth / 7)
        val circle: Dp = cellH - 2.dp

        Column(Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth().height(34.dp)) {
                weekDays.forEach { day ->
                    Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                        Text(
                            day, color = t.text, fontSize = m.font(13f, textScale),
                            fontWeight = FontWeight.SemiBold, maxLines = 1
                        )
                    }
                }
            }
            repeat(totalCells / 7) { rowIndex ->
                Row(Modifier.fillMaxWidth()) {
                    repeat(7) { colIndex ->
                        val raw = rowIndex * 7 + colIndex - firstDayOffset + 1
                        val inMonth = raw in 1..daysInMonth
                        val shown = when {
                            raw < 1 -> daysInPrevMonth + raw
                            raw > daysInMonth -> raw - daysInMonth
                            else -> raw
                        }
                        val cellDate = if (inMonth) LocalDate.of(year, month + 1, raw) else null
                        val isToday = isCurrentMonth && inMonth && raw == todayDay
                        val isSelected = cellDate != null && selectedDate == cellDate
                        Box(Modifier.weight(1f).height(cellH), contentAlignment = Alignment.Center) {
                            Box(
                                Modifier
                                    .size(circle)
                                    .clip(CircleShape)
                                    .background(if (isToday) t.accent else Color.Transparent)
                                    .then(
                                        if (isSelected && !isToday) Modifier.border(1.5.dp, t.accent, CircleShape)
                                        else Modifier
                                    )
                                    .then(
                                        if (cellDate != null) Modifier.clickable {
                                            onSelect(if (selectedDate == cellDate) null else cellDate)
                                        } else Modifier
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    shown.toString(),
                                    color = when {
                                        isToday -> t.onAccent
                                        !inMonth -> t.text.copy(alpha = 0.42f)
                                        else -> t.text
                                    },
                                    fontSize = m.font(15f, textScale),
                                    fontWeight = if (isToday) FontWeight.SemiBold else FontWeight.Normal,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ───────────────────────────── Agenda ───────────────────────────────────────

@Composable
private fun AgendaSection(
    events: List<AgendaEvent>,
    isToday: Boolean,
    date: LocalDate,
    t: FlyoutTokens,
    m: FlyoutMetrics,
    textScale: Float,
    maxHeight: Dp
) {
    val context = LocalContext.current
    val dateLabel = remember(date) {
        date.format(DateTimeFormatter.ofPattern("EEEE, MMMM d", Locale.getDefault()))
    }
    Column(
        Modifier
            .fillMaxWidth()
            .background(t.sectionTint)
            .heightIn(max = maxHeight)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // Caption: which day this agenda is for, plus a shortcut into the Calendar app.
        Row(
            Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                if (isToday) "Today" else dateLabel, color = t.textSecondary,
                fontSize = m.font(12f, textScale), fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            if (FlyoutHooks.onOpenCalendar != null) {
                FlyoutIconButton(
                    FlyoutGlyph.Plus, "Add event in Calendar", t,
                    size = 28.dp, glyphSize = 14.dp, plain = true
                ) { FlyoutHooks.onOpenCalendar?.invoke() }
            }
        }

        if (events.isEmpty()) {
            Column(
                Modifier.fillMaxWidth().padding(vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    if (isToday) "No events today" else "No events on this day",
                    color = t.textSecondary, fontSize = m.font(13f, textScale)
                )
                if (FlyoutHooks.onOpenCalendar != null) {
                    FlyoutTextButton("Open Calendar", t, m, textScale) { FlyoutHooks.onOpenCalendar?.invoke() }
                }
            }
        } else {
            events.forEach { ev ->
                if (ev.startsInLabel != null) {
                    Row(
                        Modifier
                            .padding(vertical = 2.dp)
                            .height(28.dp)
                            .clip(CircleShape)
                            .background(t.accent)
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FlyoutGlyphIcon(FlyoutGlyph.Clock, t.onAccent, size = 15.dp)
                        Text(
                            ev.startsInLabel, color = t.onAccent,
                            fontSize = m.font(13f, textScale), fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                AgendaCard(ev, t, m, textScale, context)
            }
        }
    }
}

@Composable
private fun AgendaCard(ev: AgendaEvent, t: FlyoutTokens, m: FlyoutMetrics, textScale: Float, context: Context) {
    val shape = RoundedCornerShape(6.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .alpha(if (ev.isPast) 0.55f else 1f)
            .clip(shape)
            .background(t.itemFill)
            .border(1.dp, t.itemStroke, shape)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(Modifier.width(3.dp).fillMaxHeight().clip(CircleShape).background(ev.color ?: t.accent))
        Column(Modifier.width(62.dp)) {
            Text(ev.startLabel, color = t.textSecondary, fontSize = m.font(13f, textScale), maxLines = 1)
            if (ev.durationLabel.isNotEmpty()) {
                Text(ev.durationLabel, color = t.textTertiary, fontSize = m.font(13f, textScale), maxLines = 1)
            }
        }
        Column(Modifier.weight(1f)) {
            Text(
                ev.title, color = t.text, fontSize = m.font(14f, textScale),
                fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis
            )
            if (ev.location.isNotEmpty()) {
                Text(
                    ev.location, color = t.textSecondary, fontSize = m.font(12f, textScale),
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
            }
            if (ev.meetingUrl.isNotBlank() || ev.chatUrl.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (ev.meetingUrl.isNotBlank()) {
                        FlyoutTextButton("Join", t, m, textScale, leading = FlyoutGlyph.Video) {
                            FlyoutHooks.onJoinEvent?.invoke(ev) ?: openLink(context, ev.meetingUrl)
                        }
                    }
                    if (ev.chatUrl.isNotBlank()) {
                        FlyoutTextButton("Chat", t, m, textScale, leading = FlyoutGlyph.Chat) {
                            FlyoutHooks.onChatEvent?.invoke(ev) ?: openLink(context, ev.chatUrl)
                        }
                    }
                }
            }
        }
        if (ev.recurring || ev.muted) {
            FlyoutGlyphIcon(
                if (ev.muted) FlyoutGlyph.BellSlash else FlyoutGlyph.Repeat,
                t.textSecondary, size = 16.dp
            )
        }
    }
}

// ───────────────────────────── Focus bar ────────────────────────────────────

@Composable
private fun FocusBar(t: FlyoutTokens, m: FlyoutMetrics, textScale: Float) {
    var minutes by remember { mutableStateOf(30) }
    var remaining by remember { mutableStateOf(0) } // seconds; 0 = idle
    val running = remaining > 0

    LaunchedEffect(running) {
        while (remaining > 0) {
            delay(1000L)
            remaining -= 1
        }
    }

    Row(
        Modifier.fillMaxWidth().background(t.footerTint).padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FlyoutIconButton(
            FlyoutGlyph.Minus, "Decrease focus time", t, size = 28.dp, enabled = !running
        ) { minutes = (minutes - 5).coerceAtLeast(5) }
        Spacer(Modifier.width(12.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            if (running) {
                Text(
                    "%d:%02d".format(remaining / 60, remaining % 60), color = t.text,
                    fontSize = m.font(15f, textScale), fontWeight = FontWeight.SemiBold, maxLines = 1
                )
            } else {
                Text(
                    "$minutes", color = t.text, fontSize = m.font(15f, textScale),
                    fontWeight = FontWeight.Bold, maxLines = 1
                )
                Text(" mins", color = t.textSecondary, fontSize = m.font(15f, textScale), maxLines = 1)
            }
        }
        Spacer(Modifier.width(12.dp))
        FlyoutIconButton(
            FlyoutGlyph.Plus, "Increase focus time", t, size = 28.dp, enabled = !running
        ) { minutes = (minutes + 5).coerceAtMost(240) }
        Spacer(Modifier.weight(1f))
        FlyoutTextButton(
            label = if (running) "Stop" else "Focus", t = t, m = m, textScale = textScale,
            leading = if (running) FlyoutGlyph.Pause else FlyoutGlyph.Play
        ) {
            if (running) {
                remaining = 0
                FlyoutHooks.onFocusStop?.invoke()
            } else {
                remaining = minutes * 60
                FlyoutHooks.onFocusStart?.invoke(minutes)
            }
        }
    }
}
