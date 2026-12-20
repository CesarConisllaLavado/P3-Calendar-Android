// Creado: 2026-12-19 00:27
package com.p3calendar.app.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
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
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    var holdingDate by remember { mutableStateOf<LocalDate?>(null) }
    var holdProgress by remember { mutableFloatStateOf(0f) }
    var holdJob by remember { mutableStateOf<Job?>(null) }

    val monthPagerState = rememberPagerState(
        initialPage = monthPageFor(ui.currentYear, ui.currentMonth),
        pageCount = { PAGER_COUNT },
    )
    val weekPagerState = rememberPagerState(
        initialPage = weekPageFor(ui.selectedDate),
        pageCount = { PAGER_COUNT },
    )

    LaunchedEffect(monthPagerState.isScrollInProgress, weekPagerState.isScrollInProgress) {
        if (monthPagerState.isScrollInProgress || weekPagerState.isScrollInProgress) {
            holdJob?.cancel()
            holdingDate = null
            holdProgress = 0f
        }
    }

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

    val displayYm = if (ui.calMode == CalendarViewMode.MONTH) {
        MONTH_EPOCH.plusMonths((monthPagerState.currentPage - PAGER_ORIGIN).toLong())
    } else {
        YearMonth.of(ui.currentYear, ui.currentMonth)
    }

    val agenda = remember(ui.selectedDate, ui.calLayer, ui.state) {
        repo.resolveEntriesForDate(ui.selectedDate, ui.calLayer)
    }

    val upcomingNext = remember(ui.selectedDate, ui.state.events) {
        ui.state.events.entries
            .mapNotNull { (iso, ev) ->
                val d = runCatching { LocalDate.parse(iso) }.getOrNull() ?: return@mapNotNull null
                if (d.isAfter(ui.selectedDate)) d to ev else null
            }
            .minByOrNull { it.first }
    }

    val semStart = remember(ui.state.settings.semesterStart) {
        DateUtils.parseIsoDate(ui.state.settings.semesterStart)
    }
    val semWeek = DateUtils.semesterWeekNumber(ui.today, semStart).coerceIn(1, ui.state.settings.totalWeeks)
    val semPct = ((semWeek.toFloat() / ui.state.settings.totalWeeks.coerceAtLeast(1)) * 100f).toInt().coerceIn(0, 100)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Rail: Layer switcher + Mes/Sem + Edit CTA
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier
                    .background(P3Colors.GlassDark)
                    .border(1.dp, Color(0x38FFFFFF))
            ) {
                listOf(
                    CalendarLayer.EVENTS to "Eventos",
                    CalendarLayer.RECURRING to "Horario ${ui.state.recurring.count { it.enabled }}",
                    CalendarLayer.ALL to "Todo",
                ).forEach { (layer, label) ->
                    val active = ui.calLayer == layer
                    Box(
                        modifier = Modifier
                            .background(if (active) P3Colors.Magenta else Color.Transparent)
                            .clickable { repo.setCalLayer(layer) }
                            .padding(horizontal = 7.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = label.uppercase(),
                            color = if (active) P3Colors.White else P3Colors.TextMuted,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Black,
                            fontStyle = FontStyle.Italic,
                            maxLines = 1,
                        )
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .background(P3Colors.GlassDark)
                        .border(1.dp, Color(0x38FFFFFF))
                ) {
                    listOf(CalendarViewMode.MONTH to "Mes", CalendarViewMode.WEEK to "Sem").forEach { (mode, lbl) ->
                        val active = ui.calMode == mode
                        Box(
                            modifier = Modifier
                                .background(if (active) P3Colors.Cyan else Color.Transparent)
                                .clickable { repo.setCalMode(mode) }
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = lbl.uppercase(),
                                color = if (active) P3Colors.Navy else P3Colors.TextMuted,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                                fontStyle = FontStyle.Italic,
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .background(P3Colors.Yellow, SlantShape(5.dp))
                        .clickable { repo.openSheet(ActiveSheet.Manager(null)) }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text("✎", color = P3Colors.Navy, fontSize = 12.sp, fontWeight = FontWeight.Black)
                }
            }
        }

        // Month/Week navigation bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "${Defaults.MONTH_NAMES[displayYm.monthValue - 1]} · ${displayYm.year}",
                color = P3Colors.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
                fontStyle = FontStyle.Italic,
                letterSpacing = 0.8.sp,
            )
            Row(
                modifier = Modifier
                    .background(P3Colors.GlassDark)
                    .border(1.dp, Color(0x33FFFFFF))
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
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                )
                Text(
                    text = "Hoy",
                    color = P3Colors.Cyan,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier
                        .clickable { repo.goToday() }
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                )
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
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }

        if (ui.calMode == CalendarViewMode.MONTH) {
            // Weekday header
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

            // Smooth horizontally sliding 5/6 week month pages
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
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    pageWeeks.forEach { row ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Box(
                        modifier = Modifier
                            .width(28.dp)
                            .padding(top = 8.dp)
                            .background(if (row.hasToday) P3Colors.Cyan.copy(alpha = 0.16f) else Color.Transparent),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = row.semLabel,
                            color = if (row.hasToday) P3Colors.Cyan else P3Colors.TextMuted.copy(alpha = 0.76f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            fontStyle = FontStyle.Italic,
                        )
                    }

                    row.days.forEach { cell ->
                        val isSelected = !cell.isOutside && cell.date == ui.selectedDate
                        val dayIso = with(DateUtils) { cell.date.toIsoKey() }
                        val isMilestone = !cell.isOutside && (ui.state.events[dayIso]?.milestone == true)
                        val dayEntries = if (!cell.isOutside) repo.resolveEntriesForDate(cell.date, ui.calLayer) else emptyList()
                        val isHoldingThis = holdingDate == cell.date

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
                                                    initialRecurring = ui.calLayer == CalendarLayer.RECURRING,
                                                    prefillDate = cell.date,
                                                )
                                            )
                                        },
                                        onPress = {
                                            holdJob?.cancel()
                                            holdingDate = cell.date
                                            holdProgress = 0f
                                            holdJob = scope.launch {
                                                val steps = 20
                                                repeat(steps) { i ->
                                                    delay(29L)
                                                    holdProgress = (i + 1f) / steps
                                                }
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                holdingDate = null
                                                holdProgress = 0f
                                                repo.selectDate(cell.date)
                                                repo.openSheet(ActiveSheet.Manager(cell.date))
                                            }
                                            tryAwaitRelease()
                                            if (holdJob?.isActive == true) {
                                                holdJob?.cancel()
                                                holdingDate = null
                                                holdProgress = 0f
                                            }
                                        },
                                    )
                                },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Box(
                                modifier = Modifier.size(34.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (isSelected) {
                                    Box(
                                        modifier = Modifier
                                            .size(width = 42.dp, height = 30.dp)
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
                                                cell.isToday -> P3Colors.Cyan.copy(alpha = 0.25f)
                                                isMilestone -> P3Colors.Gold.copy(alpha = 0.2f)
                                                else -> Color.Transparent
                                            }
                                        )
                                        .then(
                                            when {
                                                cell.isToday -> Modifier.border(2.dp, P3Colors.Cyan, CircleShape)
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
                                if (isHoldingThis && holdProgress > 0f) {
                                    Canvas(modifier = Modifier.size(34.dp)) {
                                        drawArc(
                                            color = P3Colors.Yellow,
                                            startAngle = -90f,
                                            sweepAngle = holdProgress * 360f,
                                            useCenter = false,
                                            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
                                        )
                                    }
                                }
                            }

                            if (dayEntries.isNotEmpty()) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    dayEntries.take(3).forEach { e ->
                                        Box(
                                            modifier = Modifier
                                                .size(width = 10.dp, height = 4.dp)
                                                .background(
                                                    color = P3Colors.accent(e.type),
                                                    shape = if (e.isRecurring) CircleShape else androidx.compose.ui.graphics.RectangleShape,
                                                )
                                        )
                                    }
                                    if (dayEntries.size > 3) {
                                        Text("+${dayEntries.size - 3}", color = P3Colors.Cyan, fontSize = 7.sp, fontWeight = FontWeight.Black)
                                    }
                                }
                            }
                        }
                    }
                }
                Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0x1CFFFFFF)))
            }
                }
            }
        } else {
            // Smooth horizontally sliding Week mode strip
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
                    .padding(vertical = 8.dp, horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                weekDates.forEachIndexed { idx, d ->
                    val isToday = d == ui.today
                    val isSel = d == ui.selectedDate
                    val count = repo.resolveEntriesForDate(d, ui.calLayer).size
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
                            Text("${d.dayOfMonth}", color = P3Colors.White, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, fontStyle = FontStyle.Italic)
                        }
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(if (count > 0) P3Colors.Cyan else Color.Transparent)
                        )
                    }
                }
            }
            }
        }

        // Integrated agenda panel ("Tu agenda")
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(P3Colors.GlassDark.copy(alpha = 0.72f))
                .border(1.dp, P3Colors.Cyan.copy(alpha = 0.35f))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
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
                        fontSize = 36.sp,
                        fontWeight = FontWeight.Black,
                        fontStyle = FontStyle.Italic,
                    )
                    Column {
                        Text(
                            text = Defaults.WEEKDAYS_FULL[DateUtils.weekdayIndex(ui.selectedDate)],
                            color = P3Colors.White,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Black,
                            fontStyle = FontStyle.Italic,
                        )
                        Text(
                            text = if (agenda.isEmpty()) "Día libre" else "${agenda.size} ${if (agenda.size == 1) "actividad" else "actividades"}",
                            color = P3Colors.Cyan,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .background(P3Colors.Cyan, ChamferShape(6.dp))
                        .clickable {
                            repo.openSheet(
                                ActiveSheet.EventForm(
                                    initialRecurring = ui.calLayer == CalendarLayer.RECURRING,
                                    prefillDate = ui.selectedDate,
                                )
                            )
                        }
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    Text("+ Añadir", color = P3Colors.Navy, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                }
            }

            if (agenda.isEmpty()) {
                Text(
                    "Sin actividades programadas para este día.",
                    color = P3Colors.TextMuted.copy(alpha = 0.8f),
                    fontSize = 12.sp,
                    fontStyle = FontStyle.Italic,
                )
            } else {
                val nowHour = LocalTime.now().hour
                val isTodaySelected = ui.selectedDate == ui.today
                agenda.forEach { entry ->
                    val isNowHour = isTodaySelected && (DateUtils.parseMinutes(entry.time) / 60 == nowHour)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0x8803113C))
                            .clickable {
                                if (entry.isRecurring && entry.recurringId != null) {
                                    repo.openSheet(ActiveSheet.EventForm(editingRecurringId = entry.recurringId, initialRecurring = true))
                                } else if (entry.eventIso != null && entry.eventIdx != null) {
                                    repo.openSheet(ActiveSheet.EventForm(editingEventIso = entry.eventIso, editingEventIdx = entry.eventIdx))
                                }
                            }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(if (isNowHour) P3Colors.Yellow else P3Colors.accent(entry.type))
                        )
                        Text(
                            text = entry.time,
                            color = if (isNowHour) P3Colors.Yellow else P3Colors.Cyan,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.width(42.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = entry.title,
                                    color = if (isNowHour) P3Colors.Yellow else P3Colors.White,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                                if (entry.isRecurring) {
                                    val isVirt = entry.modality == "virtual"
                                    Box(
                                        modifier = Modifier
                                            .background(if (isVirt) P3Colors.Magenta.copy(alpha = 0.28f) else P3Colors.Yellow.copy(alpha = 0.22f))
                                            .padding(horizontal = 4.dp, vertical = 1.dp)
                                    ) {
                                        Text(
                                            if (isVirt) "VIRT" else "PRES",
                                            color = if (isVirt) Color(0xFFFFB0EF) else P3Colors.Yellow,
                                            fontSize = 8.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                        )
                                    }
                                }
                            }
                            if (entry.sub.isNotBlank()) {
                                Text(entry.sub, color = P3Colors.TextMuted.copy(alpha = 0.8f), fontSize = 11.sp)
                            }
                        }
                        Text(
                            text = "✕",
                            color = P3Colors.CrimsonSoft,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clickable {
                                    if (entry.isRecurring && entry.recurringId != null) {
                                        repo.deleteRecurring(entry.recurringId)
                                    } else if (entry.eventIso != null && entry.eventIdx != null) {
                                        repo.requestDeleteEvent(entry.eventIso, entry.eventIdx)
                                    }
                                }
                                .padding(4.dp),
                        )
                    }
                }
            }

            // Milestone + Semester strip
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xDA030C30), ChamferShape(6.dp))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                if (upcomingNext != null) {
                    val diff = ChronoUnit.DAYS.between(ui.selectedDate, upcomingNext.first).coerceAtLeast(0)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "${"%02d".format(diff)} ${if (diff == 1L) "DÍA" else "DÍAS"}",
                            color = P3Colors.Gold,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Black,
                            fontStyle = FontStyle.Italic,
                        )
                        Text(
                            text = "${upcomingNext.second.chip} · ${DateUtils.formatShortDate(upcomingNext.first)}",
                            color = P3Colors.White,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        "${ui.state.settings.semesterName} · S$semWeek/${ui.state.settings.totalWeeks}",
                        color = P3Colors.TextMuted,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(5.dp)
                            .background(Color(0x30FFFFFF), SlantShape(3.dp))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(semPct / 100f)
                                .height(5.dp)
                                .background(P3Colors.Cyan, SlantShape(3.dp))
                        )
                    }
                    Text("$semPct%", color = P3Colors.Cyan, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
        }

        Spacer(Modifier.height(10.dp))
    }
}
