// Creado: 2026-12-19 00:27
package com.p3calendar.app.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.p3calendar.app.data.ActiveSheet
import com.p3calendar.app.data.CalendarLayer
import com.p3calendar.app.data.CalendarRepository
import com.p3calendar.app.data.CalendarViewMode
import com.p3calendar.app.data.Defaults
import com.p3calendar.app.data.P3UiState
import com.p3calendar.app.ui.theme.ChamferShape
import com.p3calendar.app.ui.theme.P3Colors
import com.p3calendar.app.ui.theme.P3TriangleShape
import com.p3calendar.app.ui.theme.SlantShape
import com.p3calendar.app.util.DateUtils
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.temporal.ChronoUnit

private const val PAGER_COUNT = 10000
private const val PAGER_ORIGIN = 5000
private val MONTH_EPOCH: YearMonth = YearMonth.of(2026, 1)
private val WEEK_EPOCH_MONDAY: LocalDate = LocalDate.of(2026, 1, 5)

private fun monthPageFor(year: Int, month: Int): Int =
    (PAGER_ORIGIN + (year - MONTH_EPOCH.year) * 12 + (month - MONTH_EPOCH.monthValue)).coerceIn(0, PAGER_COUNT - 1)

private fun weekPageFor(date: LocalDate): Int {
    val monday = date.with(DayOfWeek.MONDAY)
    val weeks = Math.floorDiv(ChronoUnit.DAYS.between(WEEK_EPOCH_MONDAY, monday), 7L).toInt()
    return (PAGER_ORIGIN + weeks).coerceIn(0, PAGER_COUNT - 1)
}

@Composable
fun CalendarScreen(
    ui: P3UiState,
    repo: CalendarRepository,
) {
    // Rule #10: Unified skeleton matching exact 6x7 grid + agenda geometry (zero empty-state flash)
    if (!ui.loaded) {
        CalendarLoadingSkeleton()
        return
    }

    val scope = rememberCoroutineScope()

    val monthPagerState = rememberPagerState(
        initialPage = monthPageFor(ui.currentYear, ui.currentMonth),
        pageCount = { PAGER_COUNT },
    )
    val weekPagerState = rememberPagerState(
        initialPage = weekPageFor(ui.selectedDate),
        pageCount = { PAGER_COUNT },
    )

    LaunchedEffect(monthPagerState.settledPage, ui.calMode) {
        if (ui.calMode != CalendarViewMode.MONTH) return@LaunchedEffect
        val targetYm = MONTH_EPOCH.plusMonths((monthPagerState.settledPage - PAGER_ORIGIN).toLong())
        if (targetYm.year != ui.currentYear || targetYm.monthValue != ui.currentMonth) {
            val clampedDay = ui.selectedDate.dayOfMonth.coerceAtMost(targetYm.lengthOfMonth())
            repo.selectDate(targetYm.atDay(clampedDay))
        }
    }

    LaunchedEffect(ui.calMode, ui.currentYear, ui.currentMonth) {
        if (ui.calMode != CalendarViewMode.MONTH) return@LaunchedEffect
        val desired = monthPageFor(ui.currentYear, ui.currentMonth)
        if (monthPagerState.currentPage != desired && !monthPagerState.isScrollInProgress) {
            monthPagerState.animateScrollToPage(desired)
        }
    }

    LaunchedEffect(weekPagerState.settledPage, ui.calMode) {
        if (ui.calMode != CalendarViewMode.WEEK) return@LaunchedEffect
        val targetMonday = WEEK_EPOCH_MONDAY.plusWeeks((weekPagerState.settledPage - PAGER_ORIGIN).toLong())
        val selectedMonday = ui.selectedDate.with(DayOfWeek.MONDAY)
        if (targetMonday != selectedMonday) {
            repo.selectDate(targetMonday.plusDays(DateUtils.weekdayIndex(ui.selectedDate).toLong()))
        }
    }

    LaunchedEffect(ui.calMode, ui.selectedDate) {
        if (ui.calMode != CalendarViewMode.WEEK) return@LaunchedEffect
        val desired = weekPageFor(ui.selectedDate)
        if (weekPagerState.currentPage != desired && !weekPagerState.isScrollInProgress) {
            weekPagerState.animateScrollToPage(desired)
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "triPulse")
    val triScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.09f,
        animationSpec = infiniteRepeatable(tween(360), RepeatMode.Reverse),
        label = "triScale",
    )

    val agenda = remember(ui.selectedDate, ui.state) {
        repo.resolveEntriesForDate(ui.selectedDate, CalendarLayer.EVENTS)
    }

    val upcomingNext = remember(ui.selectedDate, ui.state.events) {
        val after = ui.state.events.entries
            .mapNotNull { (iso, ev) ->
                val d = runCatching { LocalDate.parse(iso) }.getOrNull() ?: return@mapNotNull null
                if (d.isAfter(ui.selectedDate)) d to ev else null
            }
            .sortedBy { it.first }
        after.firstOrNull { it.second.milestone } ?: after.firstOrNull()
    }

    val semStart = remember(ui.state.settings.semesterStart) {
        DateUtils.parseIsoDate(ui.state.settings.semesterStart)
    }
    val totalWeeks = ui.state.settings.totalWeeks.coerceIn(8, 26)
    val semWeek = DateUtils.semesterWeekNumber(ui.today, semStart).coerceIn(1, totalWeeks)
    val semPct = ((semWeek.toFloat() / totalWeeks) * 100f).toInt().coerceIn(0, 100)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Single clean action rail (Rules #2, #5, #9): ‹ Hoy › | Mes Sem | + Nuevo
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier
                    .background(P3Colors.GlassDark)
                    .border(1.dp, Color(0x33FFFFFF)),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "‹",
                    color = P3Colors.White,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clickable {
                            scope.launch {
                                if (ui.calMode == CalendarViewMode.MONTH) {
                                    monthPagerState.animateScrollToPage((monthPagerState.currentPage - 1).coerceAtLeast(0))
                                } else {
                                    weekPagerState.animateScrollToPage((weekPagerState.currentPage - 1).coerceAtLeast(0))
                                }
                            }
                        }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                )
                Box(Modifier.width(1.dp).height(18.dp).background(Color(0x28FFFFFF)))
                Text(
                    text = "Hoy",
                    color = P3Colors.White,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clickable { repo.goToday() }
                        .padding(horizontal = 9.dp, vertical = 6.dp),
                )
                Box(Modifier.width(1.dp).height(18.dp).background(Color(0x28FFFFFF)))
                Text(
                    text = "›",
                    color = P3Colors.White,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clickable {
                            scope.launch {
                                if (ui.calMode == CalendarViewMode.MONTH) {
                                    monthPagerState.animateScrollToPage((monthPagerState.currentPage + 1).coerceAtMost(PAGER_COUNT - 1))
                                } else {
                                    weekPagerState.animateScrollToPage((weekPagerState.currentPage + 1).coerceAtMost(PAGER_COUNT - 1))
                                }
                            }
                        }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .background(P3Colors.GlassDark)
                        .border(1.dp, Color(0x33FFFFFF)),
                ) {
                    listOf(CalendarViewMode.MONTH to "Mes", CalendarViewMode.WEEK to "Sem").forEach { (mode, lbl) ->
                        val active = ui.calMode == mode
                        Box(
                            modifier = Modifier
                                .background(if (active) P3Colors.Cyan else Color.Transparent)
                                .clickable { repo.setCalMode(mode) }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = lbl,
                                color = if (active) P3Colors.Navy else P3Colors.White.copy(alpha = 0.9f),
                                fontSize = 11.5.sp,
                                fontWeight = if (active) FontWeight.ExtraBold else FontWeight.SemiBold,
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .background(P3Colors.Cyan, ChamferShape(6.dp))
                        .clickable {
                            repo.openSheet(
                                ActiveSheet.EventForm(
                                    initialRecurring = false,
                                    prefillDate = ui.selectedDate,
                                )
                            )
                        }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Text("+ Evento", color = P3Colors.Navy, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
        }

        if (ui.calMode == CalendarViewMode.MONTH) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "S.",
                    color = P3Colors.TextMuted.copy(alpha = 0.72f),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.width(28.dp),
                )
                Defaults.WEEKDAYS_ABBR.forEachIndexed { idx, abbr ->
                    Text(
                        text = abbr,
                        color = when (idx) {
                            5 -> P3Colors.SatCyan
                            6 -> P3Colors.SunCoral
                            else -> P3Colors.White
                        },
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0x38FFFFFF)))

            // Fixed 6-row month pager -> 0dp shift when swiping between months (Rule #7)
            HorizontalPager(
                state = monthPagerState,
                beyondViewportPageCount = 1,
                verticalAlignment = Alignment.Top,
                modifier = Modifier.fillMaxWidth(),
            ) { page ->
                val pageYm = MONTH_EPOCH.plusMonths((page - PAGER_ORIGIN).toLong())
                val pageWeeks = remember(pageYm, ui.today, ui.state.settings) {
                    DateUtils.buildMonthWeeks(pageYm.year, pageYm.monthValue, ui.today, ui.state.settings)
                }
                Column(modifier = Modifier.fillMaxWidth()) {
                    pageWeeks.forEachIndexed { rowIdx, row ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(28.dp)
                                    .padding(top = 8.dp)
                                    .alpha(if (row.allOutside) 0.36f else 1f)
                                    .background(if (row.hasToday) P3Colors.Cyan.copy(alpha = 0.14f) else Color.Transparent),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = row.semLabel,
                                    color = if (row.hasToday) P3Colors.Cyan else P3Colors.TextMuted.copy(alpha = 0.78f),
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontStyle = FontStyle.Italic,
                                )
                            }

                            row.days.forEach { cell ->
                                val isSelected = !cell.isOutside && cell.date == ui.selectedDate
                                val dayIso = with(DateUtils) { cell.date.toIsoKey() }
                                val dayEv = if (!cell.isOutside) ui.state.events[dayIso] else null
                                val isMilestone = dayEv?.milestone == true
                                val eventCount = dayEv?.agenda?.size ?: 0

                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(top = 2.dp)
                                        .pointerInput(cell.date, cell.isOutside) {
                                            if (cell.isOutside) return@pointerInput
                                            detectTapGestures(
                                                onTap = { repo.selectDate(cell.date) },
                                                onDoubleTap = {
                                                    repo.selectDate(cell.date)
                                                    repo.openSheet(
                                                        ActiveSheet.EventForm(
                                                            initialRecurring = false,
                                                            prefillDate = cell.date,
                                                        )
                                                    )
                                                },
                                                onLongPress = {
                                                    repo.selectDate(cell.date)
                                                    repo.openSheet(
                                                        ActiveSheet.EventForm(
                                                            initialRecurring = false,
                                                            prefillDate = cell.date,
                                                        )
                                                    )
                                                },
                                            )
                                        },
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Box(
                                        modifier = Modifier.size(32.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (isSelected) {
                                            Box(
                                                modifier = Modifier
                                                    .size(width = 40.dp, height = 28.dp)
                                                    .graphicsLayer {
                                                        scaleX = triScale
                                                        scaleY = triScale
                                                        rotationZ = -3f
                                                    }
                                                    .background(P3Colors.Magenta, P3TriangleShape())
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    when {
                                                        cell.isToday && !cell.isOutside -> P3Colors.Cyan.copy(alpha = 0.24f)
                                                        isMilestone -> P3Colors.Gold.copy(alpha = 0.18f)
                                                        else -> Color.Transparent
                                                    }
                                                )
                                                .then(
                                                    when {
                                                        cell.isToday && !cell.isOutside -> Modifier.border(2.dp, P3Colors.Cyan, CircleShape)
                                                        isMilestone -> Modifier.border(1.8.dp, P3Colors.Gold, CircleShape)
                                                        else -> Modifier
                                                    }
                                                ),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                text = "${cell.date.dayOfMonth}",
                                                color = when {
                                                    cell.isOutside -> Color.White.copy(alpha = 0.3f)
                                                    isSelected -> P3Colors.White
                                                    cell.colIdx == 5 -> P3Colors.SatCyan
                                                    cell.colIdx == 6 -> P3Colors.SunCoral
                                                    else -> P3Colors.White
                                                },
                                                fontSize = 14.sp,
                                                fontWeight = if (cell.isOutside) FontWeight.Medium else FontWeight.ExtraBold,
                                                fontStyle = FontStyle.Italic,
                                            )
                                        }
                                    }

                                    // Clean uniform event dots (gold for milestone exception, cyan otherwise)
                                    if (eventCount > 0) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            val dotCount = eventCount.coerceAtMost(3)
                                            repeat(dotCount) { idx ->
                                                Box(
                                                    modifier = Modifier
                                                        .size(5.dp)
                                                        .clip(CircleShape)
                                                        .background(if (isMilestone && idx == 0) P3Colors.Gold else P3Colors.Cyan)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        if (rowIdx < pageWeeks.lastIndex) {
                            Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0x1CFFFFFF)))
                        }
                    }
                }
            }
        } else {
            HorizontalPager(
                state = weekPagerState,
                beyondViewportPageCount = 1,
                verticalAlignment = Alignment.Top,
                modifier = Modifier.fillMaxWidth(),
            ) { page ->
                val monday = WEEK_EPOCH_MONDAY.plusWeeks((page - PAGER_ORIGIN).toLong())
                val weekDates = remember(monday) { (0..6).map { monday.plusDays(it.toLong()) } }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(P3Colors.GlassDark)
                        .border(1.dp, Color(0x22FFFFFF))
                        .padding(vertical = 8.dp, horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    weekDates.forEachIndexed { idx, d ->
                        val isToday = d == ui.today
                        val isSel = d == ui.selectedDate
                        val dayEv = ui.state.events[with(DateUtils) { d.toIsoKey() }]
                        val count = dayEv?.agenda?.size ?: 0
                        Column(
                            modifier = Modifier
                                .clickable { repo.selectDate(d) }
                                .padding(horizontal = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Text(
                                Defaults.WEEKDAYS_ABBR[idx],
                                color = when (idx) {
                                    5 -> P3Colors.SatCyan
                                    6 -> P3Colors.SunCoral
                                    else -> P3Colors.TextMuted
                                },
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                            )
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            isSel -> P3Colors.Magenta
                                            isToday -> P3Colors.Cyan.copy(alpha = 0.24f)
                                            else -> Color.Transparent
                                        }
                                    )
                                    .then(if (isToday) Modifier.border(2.dp, P3Colors.Cyan, CircleShape) else Modifier),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    "${d.dayOfMonth}",
                                    color = P3Colors.White,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontStyle = FontStyle.Italic,
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(5.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            dayEv?.milestone == true -> P3Colors.Gold
                                            count > 0 -> P3Colors.Cyan
                                            else -> Color.Transparent
                                        }
                                    )
                            )
                        }
                    }
                }
            }
        }

        // Integrated Agenda surface (Rules #1, #4, #6, #8)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(ChamferShape(10.dp))
                .background(P3Colors.GlassDark.copy(alpha = 0.78f), ChamferShape(10.dp))
                .border(1.dp, Color(0x22FFFFFF), ChamferShape(10.dp)),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${ui.selectedDate.dayOfMonth}",
                        color = P3Colors.White,
                        fontSize = 34.sp,
                        fontWeight = FontWeight.Black,
                        fontStyle = FontStyle.Italic,
                    )
                    Column {
                        Text(
                            text = Defaults.WEEKDAYS_FULL[DateUtils.weekdayIndex(ui.selectedDate)],
                            color = P3Colors.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Black,
                            fontStyle = FontStyle.Italic,
                        )
                        Text(
                            text = if (agenda.isEmpty()) "Día libre" else "${agenda.size} ${if (agenda.size == 1) "evento" else "eventos"}",
                            color = if (agenda.isEmpty()) P3Colors.TextMuted else P3Colors.Cyan,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }

                if (agenda.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .border(1.dp, P3Colors.Cyan.copy(alpha = 0.55f), SlantShape(5.dp))
                            .background(Color(0x99040E3A), SlantShape(5.dp))
                            .clickable {
                                repo.openSheet(
                                    ActiveSheet.EventForm(
                                        initialRecurring = false,
                                        prefillDate = ui.selectedDate,
                                    )
                                )
                            }
                            .padding(horizontal = 11.dp, vertical = 6.dp),
                    ) {
                        Text(
                            "+ Agendar el ${DateUtils.formatShortDate(ui.selectedDate)}",
                            color = P3Colors.Cyan,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }

            if (agenda.isNotEmpty()) {
                val nowHour = LocalTime.now().hour
                val isTodaySelected = ui.selectedDate == ui.today

                agenda.forEach { entry ->
                    val isNowHour = isTodaySelected && (DateUtils.parseMinutes(entry.time) / 60 == nowHour)
                    Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0x1EFFFFFF)))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (entry.eventIso != null && entry.eventIdx != null) {
                                    repo.openSheet(
                                        ActiveSheet.EventForm(
                                            editingEventIso = entry.eventIso,
                                            editingEventIdx = entry.eventIdx,
                                        )
                                    )
                                }
                            }
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(if (isNowHour) P3Colors.Yellow else P3Colors.Cyan)
                        )
                        Text(
                            text = entry.time,
                            color = if (isNowHour) P3Colors.Yellow else P3Colors.Cyan,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.width(42.dp),
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = entry.title,
                                color = if (isNowHour) P3Colors.Yellow else P3Colors.White,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (isNowHour || entry.sub.isNotBlank()) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    if (isNowHour) {
                                        Box(
                                            modifier = Modifier
                                                .background(P3Colors.Yellow.copy(alpha = 0.22f), SlantShape(3.dp))
                                                .padding(horizontal = 5.dp, vertical = 1.dp),
                                        ) {
                                            Text(
                                                "EN CURSO",
                                                color = P3Colors.Yellow,
                                                fontSize = 8.5.sp,
                                                fontWeight = FontWeight.Black,
                                            )
                                        }
                                    }
                                    if (entry.sub.isNotBlank()) {
                                        Text(
                                            text = entry.sub,
                                            color = P3Colors.TextMuted.copy(alpha = 0.85f),
                                            fontSize = 11.5.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = P3Colors.TextMuted.copy(alpha = 0.65f),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }

        // Full-row clickable Milestone + Semester strip (Rule #1: top gold accent, zero left stripe)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(ChamferShape(10.dp))
                .background(Color(0xD8040E3A), ChamferShape(10.dp))
                .border(1.dp, Color(0x28FFFFFF), ChamferShape(10.dp)),
        ) {
            if (upcomingNext != null) {
                val diff = ChronoUnit.DAYS.between(ui.selectedDate, upcomingNext.first).coerceAtLeast(0)
                val shortMeta = upcomingNext.second.meta
                    .split("·")
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .take(2)
                    .joinToString(" · ")
                    .ifBlank { DateUtils.formatShortDate(upcomingNext.first) }

                Box(Modifier.fillMaxWidth().height(2.dp).background(P3Colors.Gold))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { repo.jumpToDate(upcomingNext.first) }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "%02d".format(diff),
                        color = P3Colors.White,
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Black,
                        fontStyle = FontStyle.Italic,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (diff == 1L) "DÍA RESTANTE" else "DÍAS RESTANTES",
                            color = P3Colors.Gold,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.8.sp,
                        )
                        Text(
                            text = upcomingNext.second.chip,
                            color = P3Colors.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = shortMeta,
                            color = P3Colors.TextMuted.copy(alpha = 0.82f),
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = P3Colors.Gold.copy(alpha = 0.8f),
                        modifier = Modifier.size(18.dp),
                    )
                }
                Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0x1CFFFFFF)))
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "Semana $semWeek de $totalWeeks",
                    color = P3Colors.TextMuted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(6.dp)
                        .background(Color(0x28FFFFFF), SlantShape(3.dp)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(semPct / 100f)
                            .height(6.dp)
                            .background(P3Colors.Cyan, SlantShape(3.dp)),
                    )
                }
                Text(
                    text = "$semPct%",
                    color = P3Colors.Cyan,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Black,
                    fontStyle = FontStyle.Italic,
                )
            }
        }

        Spacer(Modifier.height(10.dp))
    }
}

@Composable
private fun CalendarLoadingSkeleton() {
    val shimmer = rememberInfiniteTransition(label = "calSkel")
    val alpha by shimmer.animateFloat(
        initialValue = 0.32f,
        targetValue = 0.72f,
        animationSpec = infiniteRepeatable(tween(750), RepeatMode.Reverse),
        label = "skelAlpha",
    )
    val barColor = Color.White.copy(alpha = 0.18f * alpha / 0.72f)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(Modifier.size(width = 110.dp, height = 30.dp).background(barColor))
            Box(Modifier.size(width = 148.dp, height = 30.dp).background(barColor))
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            repeat(6) {
                Row(
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(width = 20.dp, height = 12.dp).background(barColor))
                    repeat(7) {
                        Box(Modifier.size(22.dp).clip(CircleShape).background(barColor))
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(ChamferShape(10.dp))
                .background(P3Colors.GlassDark.copy(alpha = 0.65f), ChamferShape(10.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(width = 40.dp, height = 34.dp).background(barColor))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(Modifier.size(width = 96.dp, height = 14.dp).background(barColor))
                    Box(Modifier.size(width = 64.dp, height = 10.dp).background(barColor))
                }
            }
            repeat(2) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(width = 38.dp, height = 12.dp).background(barColor))
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.weight(1f)) {
                        Box(Modifier.fillMaxWidth(0.7f).height(13.dp).background(barColor))
                        Box(Modifier.fillMaxWidth(0.45f).height(10.dp).background(barColor))
                    }
                }
            }
        }
    }
}
