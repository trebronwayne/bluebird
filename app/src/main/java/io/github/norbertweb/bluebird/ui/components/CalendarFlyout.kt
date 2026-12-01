package io.github.norbertweb.bluebird.ui.components

import androidx.compose.ui.res.stringResource
import io.github.norbertweb.bluebird.R
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.norbertweb.bluebird.ui.theme.LocalIsDarkTheme
import io.github.norbertweb.bluebird.ui.theme.LocalTextScale
import io.github.norbertweb.bluebird.ui.theme.bluebirdColors
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

// Standalone calendar flyout. Opened by tapping the clock/date in the
// system tray — separate from Action Center, which only owns wifi/volume/
// brightness quick settings. One consistent panel: a header with today's
// full date, a body with a month you can page through (any month, any
// year), and a footer with a live, seconds-accurate clock.
@Composable
fun CalendarFlyout(
    hazeState: dev.chrisbanes.haze.HazeState,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val textScale = LocalTextScale.current
    val textColor = if (isDark) bluebirdColors.TextPrimary else bluebirdColors.TextPrimaryLight

    // Ticks once a second. Drives the header's date and the footer's clock,
    // and is also the "what day is today" reference for the grid highlight.
    var now by remember { mutableStateOf(Calendar.getInstance()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = Calendar.getInstance()
            delay(1000L)
        }
    }

    // The month/year currently paged to in the grid. Independent of `now`
    // so browsing to another month (or year — add() rolls over correctly
    // in either direction) never disturbs the live clock above.
    var displayed by remember { mutableStateOf(Calendar.getInstance()) }

    // One consistent, mostly-opaque panel - the same Acrylic tint Start
    // Menu, Action Center and the Power Menu all use - instead of three
    // separately tinted bands. The header/footer used to sit at 2-5%
    // opacity, so almost all of the live blur showed through there while
    // the body (at ~90% opaque) read as solid; that mismatch is what made
    // it look glassy and cheap next to the others. Now the whole card is
    // one solid surface, and hairline dividers do the section separation
    // instead of swinging opacity up and down.
    val panelBg = if (isDark) ShellScrimDark else ShellScrimLight
    val dividerColor = shellZoneDivider(isDark)
    val headerTint = shellHeaderFill(isDark)

    AcrylicSurface(
        modifier = modifier
            .widthIn(min = 252.dp, max = if (androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp >= 900) 340.dp else 296.dp)
            .wrapContentHeight(),
        isDark = isDark,
        accent = accent,
        cornerRadius = 12.dp,
        hazeState = hazeState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight()
                .clip(RoundedCornerShape(12.dp))
                .background(panelBg)
        ) {
            CalendarHeader(
                now = now,
                textColor = textColor,
                textScale = textScale,
                background = headerTint
            )

            HorizontalDivider(color = dividerColor, thickness = 0.5.dp)

            val isViewingCurrentMonth = displayed.get(Calendar.YEAR) == now.get(Calendar.YEAR) &&
                displayed.get(Calendar.MONTH) == now.get(Calendar.MONTH)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                MonthNavRow(
                    displayed = displayed,
                    textColor = textColor,
                    textScale = textScale,
                    onPrev = { displayed = (displayed.clone() as Calendar).apply { add(Calendar.MONTH, -1) } },
                    onNext = { displayed = (displayed.clone() as Calendar).apply { add(Calendar.MONTH, 1) } }
                )
                if (!isViewingCurrentMonth) {
                    Spacer(Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(accent.copy(alpha = if (isDark) 0.16f else 0.10f))
                            .clickable { displayed = Calendar.getInstance() }
                            .padding(horizontal = 9.dp, vertical = 4.dp)
                    ) {
                        Text(
                            stringResource(R.string.jump_to_today),
                            color = bluebirdColors.AccentBlue,
                            fontSize = (8.5f * textScale).sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                MiniCalendarGrid(
                    displayed = displayed,
                    today = now,
                    textColor = textColor,
                    accent = bluebirdColors.AccentBlue,
                    textScale = textScale
                )
            }

            HorizontalDivider(color = dividerColor, thickness = 0.5.dp)

            Box(Modifier.fillMaxWidth().background(shellFooterFill(isDark))) {
                CalendarFooter(
                    now = now,
                    textColor = textColor,
                    textScale = textScale
                )
            }
        }
    }
}

@Composable
private fun CalendarHeader(
    now: Calendar,
    textColor: Color,
    textScale: Float,
    background: Color
) {
    val dateFormat = remember { SimpleDateFormat("EEEE, MMMM d, yyyy", Locale.getDefault()) }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(background)
            .padding(horizontal = 14.dp, vertical = 11.dp)
    ) {
        // A touch lighter than the rest of the flyout's bold-everywhere
        // type, plus a hair of tracking, so the date reads as a header
        // instead of blending into the nav row and grid below it.
        Text(
            dateFormat.format(now.time),
            color = textColor,
            fontSize = (12.5f * textScale).sp,
            fontWeight = FontWeight.SemiBold,
            style = TextStyle(letterSpacing = 0.2.sp)
        )
    }
}

@Composable
private fun CalendarFooter(
    now: Calendar,
    textColor: Color,
    textScale: Float
) {
    // h:mm carries the eye; seconds + AM/PM are real but secondary, so they
    // sit a step dimmer instead of matching weight with the main time.
    val mainFormat = remember { SimpleDateFormat("h:mm", Locale.getDefault()) }
    val suffixFormat = remember { SimpleDateFormat(":ss a", Locale.getDefault()) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.Bottom
    ) {
        Text(
            mainFormat.format(now.time),
            color = textColor,
            fontSize = (11.5f * textScale).sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            suffixFormat.format(now.time),
            color = textColor.copy(alpha = 0.55f),
            fontSize = (9.5f * textScale).sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(bottom = 0.5.dp)
        )
    }
}

@Composable
private fun MonthNavRow(
    displayed: Calendar,
    textColor: Color,
    textScale: Float,
    onPrev: () -> Unit,
    onNext: () -> Unit
) {
    val monthYear = remember(displayed.get(Calendar.MONTH), displayed.get(Calendar.YEAR)) {
        SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(displayed.time)
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        MonthNavArrow(icon = FluentIcon.ChevronLeft, contentDescription = stringResource(R.string.previous_month), textColor = textColor, onClick = onPrev)
        Text(monthYear, color = textColor, fontSize = (11f * textScale).sp, fontWeight = FontWeight.Bold)
        MonthNavArrow(icon = FluentIcon.ChevronRight, contentDescription = stringResource(R.string.next_month), textColor = textColor, onClick = onNext)
    }
}

@Composable
private fun MonthNavArrow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    textColor: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(20.dp)
            .clip(CircleShape)
            .background(textColor.copy(alpha = 0.08f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = contentDescription, tint = textColor, modifier = Modifier.size(13.dp))
    }
}

@Composable
private fun MiniCalendarGrid(
    displayed: Calendar,
    today: Calendar,
    textColor: Color,
    accent: Color,
    textScale: Float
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
    val firstDayOffset = remember(year, month) {
        // Monday-first, matching the compact Windows calendar rhythm.
        ((first.get(Calendar.DAY_OF_WEEK) + 5) % 7)
    }
    val daysInMonth = remember(year, month) { first.getActualMaximum(Calendar.DAY_OF_MONTH) }
    val weekDays = listOf("M", "T", "W", "T", "F", "S", "S")

    val isCurrentMonth = year == today.get(Calendar.YEAR) && month == today.get(Calendar.MONTH)
    val todayDayOfMonth = today.get(Calendar.DAY_OF_MONTH)

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            weekDays.forEachIndexed { index, day ->
                val isWeekend = index == 5 || index == 6
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Text(
                        day,
                        color = if (isWeekend) accent.copy(alpha = 0.75f) else textColor.copy(alpha = 0.55f),
                        fontSize = (9.5f * textScale).sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))

        // Tapping a date outlines it; tapping it again clears it.
        var selectedDay by remember(year, month) { mutableStateOf<Int?>(null) }
        val daysInPrevMonth = remember(year, month) {
            Calendar.getInstance().apply {
                set(Calendar.YEAR, year); set(Calendar.MONTH, month); set(Calendar.DAY_OF_MONTH, 1)
                add(Calendar.MONTH, -1)
            }.getActualMaximum(Calendar.DAY_OF_MONTH)
        }
        val totalCells = ((firstDayOffset + daysInMonth + 6) / 7) * 7
        val cellShape = RoundedCornerShape(6.dp)
        val cellFill = textColor.copy(alpha = 0.06f)
        val cellBorder = textColor.copy(alpha = 0.10f)

        // Every date sits in its own softly bounded cell: today is a solid accent tile, the
        // selected date gets an accent outline, and the tail of the previous / head of the next
        // month show dimmed with no boundary so the month's own days read as one block.
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            repeat(totalCells / 7) { rowIndex ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    repeat(7) { colIndex ->
                        val raw = rowIndex * 7 + colIndex - firstDayOffset + 1
                        val inMonth = raw in 1..daysInMonth
                        val shown = when {
                            raw < 1 -> daysInPrevMonth + raw
                            raw > daysInMonth -> raw - daysInMonth
                            else -> raw
                        }
                        val isToday = isCurrentMonth && inMonth && raw == todayDayOfMonth
                        val isSelected = inMonth && selectedDay == raw
                        val isWeekend = colIndex == 5 || colIndex == 6
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(30.dp)
                                .clip(cellShape)
                                .background(
                                    when {
                                        isToday -> accent
                                        inMonth -> cellFill
                                        else -> Color.Transparent
                                    }
                                )
                                .border(
                                    width = if (isSelected && !isToday) 1.5.dp else if (inMonth && !isToday) 0.5.dp else 0.dp,
                                    color = if (isSelected) accent else cellBorder,
                                    shape = cellShape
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
                                    isToday -> Color.White
                                    !inMonth -> textColor.copy(alpha = 0.30f)
                                    isWeekend -> accent.copy(alpha = 0.90f)
                                    else -> textColor.copy(alpha = 0.90f)
                                },
                                fontSize = (11.5f * textScale).sp,
                                fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }
    }
}
