package io.github.norbertweb.bluebird.ui.components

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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.norbertweb.bluebird.R
import io.github.norbertweb.bluebird.ui.theme.LocalTextScale
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

// ═══════════════════════════════════════════════════════════════════════════
//  CalendarFlyout — Windows 11 "notification center" look
//
//   ┌ Notifications card (floating, hideable) ┐   ← placeholder for Remote Config
//   └─────────────────────────────────────────┘
//   ┌ Calendar card ──────────────────────────┐
//   │ header: big clock + date + [bell][⚙][⌄] │
//   │ month grid  (Su Mo Tu … / S M T …)      │
//   │ agenda (optional)                       │
//   │ footer: − 30 mins +            ▶ Focus  │
//   └─────────────────────────────────────────┘
//   ┌ Appearance card (opens from the ⚙)      ┐
//   └─────────────────────────────────────────┘
//
//  Same signature as before. Colors/accents come from FlyoutShared.kt.
// ═══════════════════════════════════════════════════════════════════════════
@Composable
fun CalendarFlyout(
    hazeState: dev.chrisbanes.haze.HazeState,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val prefs = rememberFlyoutPrefs()
    val t = rememberFlyoutTokens(accent, prefs)
    val m = rememberFlyoutMetrics()
    val textScale = LocalTextScale.current

    // Ticks once a second: header clock + "today" reference for the grid.
    var now by remember { mutableStateOf(Calendar.getInstance()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = Calendar.getInstance()
            delay(1000L)
        }
    }
    // Month currently paged to; independent of the live clock.
    var displayed by remember { mutableStateOf(Calendar.getInstance()) }
    var gridExpanded by remember { mutableStateOf(true) }
    var showAppearance by remember { mutableStateOf(false) }
    var dndOn by remember { mutableStateOf(false) }
    var clearedIds by remember { mutableStateOf(setOf<String>()) }

    val notifications = prefs.visibleNotifications().filter { it.id !in clearedIds }

    FlyoutStack(metrics = m, modifier = modifier) {
        // ── Floating notifications card (hide/show from the bell button below) ──
        AnimatedVisibility(
            visible = prefs.showNotifications,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Column {
                NotificationsCard(
                    hazeState = hazeState, t = t, m = m, textScale = textScale,
                    items = notifications,
                    dndOn = dndOn,
                    onToggleDnd = {
                        dndOn = !dndOn
                        FlyoutHooks.onDoNotDisturbChanged?.invoke(dndOn)
                    },
                    onClearAll = {
                        clearedIds = clearedIds + notifications.map { it.id }
                        FlyoutHooks.onClearAllNotifications?.invoke()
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
                secondaryClock = prefs.visibleSecondaryClock(),
                gridExpanded = gridExpanded,
                onToggleGrid = { gridExpanded = !gridExpanded },
                notificationsShown = prefs.showNotifications,
                onToggleNotifications = { prefs.updateShowNotifications(!prefs.showNotifications) },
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
                    MonthGrid(displayed, now, t, m, textScale, prefs.weekStartsMonday)
                    Spacer(Modifier.height(8.dp))
                }
            }

            if (prefs.showAgenda) {
                if (gridExpanded) FlyoutDivider(t)
                AgendaSection(
                    events = prefs.visibleAgenda(), t = t, m = m, textScale = textScale,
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

// ───────────────────────────── Notifications card ───────────────────────────

@Composable
private fun NotificationsCard(
    hazeState: dev.chrisbanes.haze.HazeState,
    t: FlyoutTokens,
    m: FlyoutMetrics,
    textScale: Float,
    items: List<FlyoutNotification>,
    dndOn: Boolean,
    onToggleDnd: () -> Unit,
    onClearAll: () -> Unit
) {
    FlyoutCard(hazeState, t) {
        Row(
            Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 12.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Notifications", color = t.text, fontSize = m.font(14f, textScale),
                fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f)
            )
            FlyoutIconButton(
                FlyoutGlyph.BellZ, "Do not disturb", t,
                size = 28.dp, glyphSize = 16.dp, active = dndOn, onClick = onToggleDnd
            )
            if (items.isNotEmpty()) {
                Spacer(Modifier.width(8.dp))
                FlyoutTextButton("Clear all", t, m, textScale, onClick = onClearAll)
            }
        }

        if (items.isEmpty()) {
            // PLACEHOLDER: assign FlyoutHooks.notifications from Firebase Remote Config to fill this card.
            Box(
                Modifier.fillMaxWidth().height(if (m.compactHeight) 96.dp else 188.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("No new notifications", color = t.text, fontSize = m.font(13f, textScale))
            }
        } else {
            Column(
                Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items.groupBy { it.appName }.forEach { (app, group) ->
                    NotificationGroup(app, group, t, m, textScale)
                }
            }
        }
    }
}

@Composable
private fun NotificationGroup(
    app: String,
    group: List<FlyoutNotification>,
    t: FlyoutTokens,
    m: FlyoutMetrics,
    textScale: Float
) {
    var expanded by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(8.dp)
    Column {
        Row(
            Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                Modifier.size(20.dp).clip(RoundedCornerShape(5.dp)).background(group.first().appColor),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    app.take(1).uppercase(), color = Color.White,
                    fontSize = m.font(11f, textScale), fontWeight = FontWeight.Bold
                )
            }
            Text(app, color = t.text, fontSize = m.font(13f, textScale))
        }
        Column(
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(t.itemFill)
                .border(1.dp, t.itemStroke, shape)
                .padding(12.dp)
        ) {
            Row(
                Modifier.clickable { expanded = !expanded },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(group.first().timeLabel, color = t.textSecondary, fontSize = m.font(13f, textScale))
                FlyoutGlyphIcon(
                    if (expanded) FlyoutGlyph.ChevronUp else FlyoutGlyph.ChevronDown,
                    t.textSecondary, size = 12.dp
                )
            }
            val shown = if (expanded) group else group.take(1)
            shown.forEach { n ->
                Row(
                    Modifier.padding(top = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        Modifier.size(40.dp).clip(CircleShape).background(t.accent.copy(alpha = 0.25f)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (n.avatar != null) {
                            Image(n.avatar, null, Modifier.size(40.dp), contentScale = ContentScale.Crop)
                        } else {
                            Text(
                                n.title.take(1).uppercase(), color = t.text,
                                fontSize = m.font(15f, textScale), fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    Column(Modifier.weight(1f)) {
                        Text(n.title, color = t.text, fontSize = m.font(15f, textScale), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(n.body, color = t.textSecondary, fontSize = m.font(14f, textScale), maxLines = 3, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            val extra = group.size - shown.size
            if (extra > 0) {
                Spacer(Modifier.height(10.dp))
                FlyoutTextButton(
                    "+$extra notification" + if (extra > 1) "s" else "", t, m, textScale
                ) { expanded = true }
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
                glyph = if (notificationsShown) FlyoutGlyph.Bell else FlyoutGlyph.BellSlash,
                description = if (notificationsShown) "Hide notifications card" else "Show notifications card",
                t = t, size = 28.dp, glyphSize = 15.dp, onClick = onToggleNotifications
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
    mondayFirst: Boolean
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
    val sundayFirst = if (t.isDark) listOf("Su", "Mo", "Tu", "We", "Th", "Fr", "Sa")
    else listOf("S", "M", "T", "W", "T", "F", "S")
    val weekDays = if (mondayFirst) sundayFirst.drop(1) + sundayFirst.first() else sundayFirst

    val isCurrentMonth = year == today.get(Calendar.YEAR) && month == today.get(Calendar.MONTH)
    val todayDay = today.get(Calendar.DAY_OF_MONTH)
    var selectedDay by remember(year, month) { mutableStateOf<Int?>(null) }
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
                        val isToday = isCurrentMonth && inMonth && raw == todayDay
                        val isSelected = inMonth && selectedDay == raw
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
                                        if (inMonth) Modifier.clickable { selectedDay = if (selectedDay == raw) null else raw }
                                        else Modifier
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
    t: FlyoutTokens,
    m: FlyoutMetrics,
    textScale: Float,
    maxHeight: Dp
) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(t.sectionTint)
            .heightIn(max = maxHeight)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (events.isEmpty()) {
            // PLACEHOLDER: assign FlyoutHooks.agenda to list the day's events here.
            Box(Modifier.fillMaxWidth().padding(vertical = 18.dp), contentAlignment = Alignment.Center) {
                Text("No upcoming events", color = t.textSecondary, fontSize = m.font(13f, textScale))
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
                        Text(ev.startsInLabel, color = t.onAccent, fontSize = m.font(13f, textScale), fontWeight = FontWeight.SemiBold)
                    }
                }
                AgendaCard(ev, t, m, textScale)
            }
        }
    }
}

@Composable
private fun AgendaCard(ev: AgendaEvent, t: FlyoutTokens, m: FlyoutMetrics, textScale: Float) {
    val shape = RoundedCornerShape(6.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .clip(shape)
            .background(t.itemFill)
            .border(1.dp, t.itemStroke, shape)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(Modifier.width(3.dp).fillMaxHeight().clip(CircleShape).background(t.accent))
        Column(Modifier.width(62.dp)) {
            Text(ev.startLabel, color = t.textSecondary, fontSize = m.font(13f, textScale), maxLines = 1)
            Text(ev.durationLabel, color = t.textTertiary, fontSize = m.font(13f, textScale), maxLines = 1)
        }
        Column(Modifier.weight(1f)) {
            Text(
                ev.title, color = t.text, fontSize = m.font(14f, textScale),
                fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis
            )
            if (ev.location.isNotEmpty()) {
                Text(ev.location, color = t.textSecondary, fontSize = m.font(12f, textScale), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (ev.canJoin) {
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FlyoutTextButton("Join", t, m, textScale, leading = FlyoutGlyph.Video) { FlyoutHooks.onJoinEvent?.invoke(ev) }
                    FlyoutTextButton("Chat", t, m, textScale, leading = FlyoutGlyph.Chat) { FlyoutHooks.onChatEvent?.invoke(ev) }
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
