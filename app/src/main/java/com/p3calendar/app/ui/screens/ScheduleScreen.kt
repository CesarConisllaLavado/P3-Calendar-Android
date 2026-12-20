// Creado: 2026-12-19 00:27
package com.p3calendar.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.p3calendar.app.data.ActiveSheet
import com.p3calendar.app.data.CalendarLayer
import com.p3calendar.app.data.CalendarRepository
import com.p3calendar.app.data.Defaults
import com.p3calendar.app.data.P3UiState
import com.p3calendar.app.data.RecurringTimeSlot
import com.p3calendar.app.data.ResolvedAgendaEntry
import com.p3calendar.app.ui.theme.ChamferShape
import com.p3calendar.app.ui.theme.P3Colors
import com.p3calendar.app.ui.theme.SlantShape
import com.p3calendar.app.util.DateUtils
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalTime
import kotlin.math.max
import kotlin.math.min

private const val START_HOUR = 0
private const val END_HOUR = 23
private val ROW_HEIGHT_DP = 46.dp

private data class PositionedBlock(
    val entry: ResolvedAgendaEntry,
    val startMin: Int,
    val endMin: Int,
    val colIdx: Int,
    val totalCols: Int,
)

@Composable
fun ScheduleScreen(
    ui: P3UiState,
    repo: CalendarRepository,
) {
    val weekDates = remember(ui.selectedDate) { DateUtils.weekDatesFromAnchor(ui.selectedDate) }
    val hours = remember { (START_HOUR..END_HOUR).toList() }

    // Selección en 2 toques dentro del modo edición: 1er toque fija inicio, 2do toque confirma y abre modal
    var anchorDayIdx by remember { mutableStateOf<Int?>(null) }
    var anchorHour by remember { mutableStateOf<Int?>(null) }

    val halfHoursInUse = remember(weekDates, ui.state) {
        val set = mutableSetOf<Int>()
        weekDates.forEach { d ->
            repo.resolveEntriesForDate(d, CalendarLayer.ALL).forEach { e ->
                listOfNotNull(e.time, e.endTime).forEach { t ->
                    val parts = t.split(":")
                    val h = parts.getOrNull(0)?.toIntOrNull()
                    val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
                    if (h != null && m > 0) set.add(h)
                }
            }
        }
        set
    }

    val firstDay = weekDates.first()
    val lastDay = weekDates.last()
    val weekMonthLabel = when {
        firstDay.monthValue == lastDay.monthValue ->
            "${Defaults.MONTH_NAMES[firstDay.monthValue - 1]} · ${firstDay.year}"
        firstDay.year == lastDay.year ->
            "${Defaults.MONTH_SHORT[firstDay.monthValue - 1].uppercase()} – ${Defaults.MONTH_SHORT[lastDay.monthValue - 1].uppercase()} · ${firstDay.year}"
        else ->
            "${Defaults.MONTH_SHORT[firstDay.monthValue - 1].uppercase()} ${firstDay.year} – ${Defaults.MONTH_SHORT[lastDay.monthValue - 1].uppercase()} ${lastDay.year}"
    }
    val weekRangeLabel = if (firstDay.monthValue == lastDay.monthValue) {
        "${firstDay.dayOfMonth} – ${lastDay.dayOfMonth}"
    } else {
        "${DateUtils.formatShortDate(firstDay)} – ${DateUtils.formatShortDate(lastDay)}"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        // Active week month + date range
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = weekMonthLabel,
                color = P3Colors.Cyan,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.ExtraBold,
                fontStyle = FontStyle.Italic,
                letterSpacing = 0.8.sp,
                maxLines = 1,
            )
            Text(
                text = weekRangeLabel,
                color = P3Colors.TextMuted,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                fontStyle = FontStyle.Italic,
                maxLines = 1,
            )
        }

        // Toolbar: ‹ Hoy › | 3D/7D | ✎ Editar | +
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier
                    .background(P3Colors.GlassDark)
                    .border(1.dp, Color(0x33FFFFFF))
            ) {
                Text("‹", color = P3Colors.White, fontWeight = FontWeight.Bold, modifier = Modifier.clickable { repo.shiftWeek(-1) }.padding(horizontal = 9.dp, vertical = 5.dp))
                Text("Hoy", color = P3Colors.Cyan, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.clickable { repo.goToday() }.padding(horizontal = 7.dp, vertical = 6.dp))
                Text("›", color = P3Colors.White, fontWeight = FontWeight.Bold, modifier = Modifier.clickable { repo.shiftWeek(1) }.padding(horizontal = 9.dp, vertical = 5.dp))
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(
                    modifier = Modifier
                        .background(P3Colors.GlassDark)
                        .border(1.dp, Color(0x38FFFFFF))
                ) {
                    listOf(false to "3D", true to "7D").forEach { (is7d, lbl) ->
                        val active = ui.sched7d == is7d
                        Box(
                            modifier = Modifier
                                .background(if (active) P3Colors.Cyan else Color.Transparent)
                                .clickable { repo.setSched7d(is7d) }
                                .padding(horizontal = 9.dp, vertical = 6.dp)
                        ) {
                            Text(lbl, color = if (active) P3Colors.Navy else P3Colors.TextMuted, fontSize = 10.5.sp, fontWeight = FontWeight.Black, fontStyle = FontStyle.Italic)
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .background(if (ui.schedEditMode) P3Colors.Magenta else P3Colors.Yellow, SlantShape(5.dp))
                        .clickable {
                            anchorDayIdx = null
                            anchorHour = null
                            repo.toggleSchedEditMode()
                        }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        if (ui.schedEditMode) "✓ Listo" else "✎ Editar",
                        color = if (ui.schedEditMode) P3Colors.White else P3Colors.Navy,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                    )
                }

                Box(
                    modifier = Modifier
                        .background(P3Colors.Cyan, ChamferShape(5.dp))
                        .clickable { repo.openSheet(ActiveSheet.EventForm(initialRecurring = true)) }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text("+", color = P3Colors.Navy, fontSize = 13.sp, fontWeight = FontWeight.Black)
                }
            }
        }

        if (ui.schedEditMode) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(P3Colors.Magenta.copy(alpha = 0.2f))
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(modifier = Modifier.background(P3Colors.Magenta, SlantShape(3.dp)).padding(horizontal = 6.dp, vertical = 2.dp)) {
                    Text("MODO EDICIÓN", color = P3Colors.White, fontSize = 9.5.sp, fontWeight = FontWeight.Black, fontStyle = FontStyle.Italic)
                }
                Text(
                    if (anchorDayIdx != null && anchorHour != null) "Toca la hora final en la misma columna" else "Toca hora inicio y luego hora fin",
                    color = Color(0xFFFFF6A8),
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }

        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .then(
                    if (ui.schedEditMode) Modifier.border(1.5.dp, P3Colors.Magenta.copy(alpha = 0.72f))
                    else Modifier
                )
        ) {
            val hourAxisWidth = if (ui.sched7d) 40.dp else 48.dp
            val colWidth = (if (ui.sched7d) (maxWidth - hourAxisWidth) / 7f else (maxWidth - hourAxisWidth) / 3f).coerceAtLeast(1.dp)
            val hScroll = rememberScrollState()
            val vScroll = rememberScrollState()
            val totalHeight = ROW_HEIGHT_DP * hours.size
            val density = LocalDensity.current

            var nowTime by remember { mutableStateOf(LocalTime.now()) }
            LaunchedEffect(Unit) {
                while (true) {
                    delay(30_000L)
                    nowTime = LocalTime.now()
                }
            }
            val currentHour = nowTime.hour
            val nowMin = nowTime.hour * 60 + nowTime.minute
            val nowLabel = "%02d:%02d".format(nowTime.hour, nowTime.minute)
            val nowYDp = ((nowMin - START_HOUR * 60) / 60f) * ROW_HEIGHT_DP.value
            val todayIdxInWeek = weekDates.indexOf(ui.today)
            val hasTodayInWeek = todayIdxInWeek >= 0

            LaunchedEffect(Unit) {
                withFrameNanos { }
                val viewportPx = with(density) { (maxHeight - 36.dp).toPx().coerceAtLeast(0f) }
                val nowTopPx = with(density) { nowYDp.dp.toPx() }
                val target = (nowTopPx - viewportPx * 0.35f).toInt().coerceAtLeast(0)
                vScroll.scrollTo(target)
            }

            LaunchedEffect(ui.sched7d, ui.selectedDate, colWidth) {
                if (ui.sched7d) return@LaunchedEffect
                withFrameNanos { }
                val focusIdx = if (todayIdxInWeek >= 0) todayIdxInWeek else weekDates.indexOf(ui.selectedDate).coerceAtLeast(0)
                val startCol = (focusIdx - 1).coerceIn(0, 4)
                val targetX = with(density) { (colWidth * startCol).toPx().toInt() }
                hScroll.scrollTo(targetX)
            }

            Column(modifier = Modifier.fillMaxSize()) {
                // Header row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0x66040E3A))
                        .border(width = 1.dp, color = Color(0x38FFFFFF))
                ) {
                    Box(
                        modifier = Modifier.width(hourAxisWidth).padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("HORA", color = P3Colors.TextMuted.copy(alpha = 0.72f), fontSize = 9.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    Row(modifier = Modifier.then(if (ui.sched7d) Modifier else Modifier.horizontalScroll(hScroll))) {
                        weekDates.forEachIndexed { idx, d ->
                            val isToday = d == ui.today
                            Box(
                                modifier = Modifier
                                    .width(colWidth)
                                    .then(
                                        if (isToday) {
                                            Modifier.background(
                                                Brush.verticalGradient(listOf(P3Colors.Cyan.copy(alpha = 0.3f), P3Colors.Cyan.copy(alpha = 0.12f)))
                                            )
                                        } else Modifier
                                    )
                                    .padding(vertical = 7.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                val abbr = if (ui.sched7d) Defaults.WEEKDAYS_ABBR[idx].take(1) else Defaults.WEEKDAYS_ABBR[idx]
                                Text(
                                    text = "$abbr ${d.dayOfMonth}",
                                    color = when {
                                        isToday -> P3Colors.Cyan
                                        idx == 5 -> P3Colors.SatCyan
                                        idx == 6 -> P3Colors.SunCoral
                                        else -> P3Colors.White
                                    },
                                    fontSize = if (ui.sched7d) 10.sp else 11.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                            }
                        }
                    }
                }

                // Body
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(vScroll)
                ) {
                    // Hours column (dynamic HH:30 only where used + live current-hour pill)
                    Box(modifier = Modifier.width(hourAxisWidth).height(totalHeight)) {
                        Column(modifier = Modifier.fillMaxSize()) {
                            hours.forEach { hr ->
                                val isCurHour = hr == currentHour
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(ROW_HEIGHT_DP)
                                        .border(0.5.dp, Color(0x1CFFFFFF)),
                                ) {
                                    Text(
                                        text = "%02d:00".format(hr),
                                        color = if (isCurHour) P3Colors.Yellow else P3Colors.TextMuted.copy(alpha = 0.85f),
                                        fontSize = if (ui.sched7d) 9.sp else 10.5.sp,
                                        fontWeight = if (isCurHour) FontWeight.Black else FontWeight.Bold,
                                        fontStyle = FontStyle.Italic,
                                        modifier = Modifier.align(Alignment.TopEnd).padding(top = 2.dp, end = 4.dp),
                                    )
                                    if (hr in halfHoursInUse) {
                                        Text(
                                            text = "%02d:30".format(hr),
                                            color = P3Colors.Cyan.copy(alpha = 0.85f),
                                            fontSize = 8.5.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontStyle = FontStyle.Italic,
                                            modifier = Modifier.align(Alignment.CenterEnd).offset(y = 0.dp).padding(end = 4.dp),
                                        )
                                    }
                                }
                            }
                        }

                        if (hasTodayInWeek) {
                            val pillY = (nowYDp - 9f).coerceIn(0f, totalHeight.value - 18f)
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = (-2).dp, y = pillY.dp)
                                    .background(P3Colors.Yellow, SlantShape(4.dp))
                                    .padding(horizontal = if (ui.sched7d) 3.dp else 5.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = nowLabel,
                                    color = P3Colors.Navy,
                                    fontSize = if (ui.sched7d) 8.5.sp else 9.5.sp,
                                    fontWeight = FontWeight.Black,
                                    fontStyle = FontStyle.Italic,
                                    lineHeight = 10.sp,
                                    maxLines = 1,
                                )
                            }
                        }
                    }

                    // Day lanes
                    Box(
                        modifier = Modifier
                            .height(totalHeight)
                            .then(if (ui.sched7d) Modifier else Modifier.horizontalScroll(hScroll))
                    ) {
                    Row(modifier = Modifier.fillMaxHeight()) {
                        weekDates.forEachIndexed { dayIdx, d ->
                            val isToday = d == ui.today
                            val entries = repo.resolveEntriesForDate(d, CalendarLayer.ALL)
                            val positioned = packOverlaps(entries)

                            Box(
                                modifier = Modifier
                                    .width(colWidth)
                                    .fillMaxHeight()
                                    .then(
                                        if (isToday) {
                                            Modifier
                                                .background(
                                                    Brush.verticalGradient(
                                                        listOf(P3Colors.Cyan.copy(alpha = 0.16f), P3Colors.Cyan.copy(alpha = 0.08f))
                                                    )
                                                )
                                                .border(1.5.dp, P3Colors.Cyan.copy(alpha = 0.56f))
                                        } else {
                                            Modifier.border(0.5.dp, Color(0x1CFFFFFF))
                                        }
                                    )
                            ) {
                                // Hour slots
                                Column(modifier = Modifier.fillMaxSize()) {
                                    hours.forEach { hr ->
                                        val isAnchored = ui.schedEditMode && anchorDayIdx == dayIdx && anchorHour == hr
                                        val isCurrentHourSlot = isToday && hr == currentHour
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(ROW_HEIGHT_DP)
                                                .background(
                                                    when {
                                                        isAnchored -> P3Colors.Cyan.copy(alpha = 0.28f)
                                                        isCurrentHourSlot -> P3Colors.Yellow.copy(alpha = 0.16f)
                                                        else -> Color.Transparent
                                                    }
                                                )
                                                .border(
                                                    width = if (isCurrentHourSlot) 1.dp else 0.5.dp,
                                                    color = when {
                                                        isCurrentHourSlot -> P3Colors.Yellow.copy(alpha = 0.52f)
                                                        ui.schedEditMode -> P3Colors.Cyan.copy(alpha = 0.22f)
                                                        else -> Color(0x18FFFFFF)
                                                    },
                                                )
                                                .clickable {
                                                    if (!ui.schedEditMode) return@clickable
                                                    val curDay = anchorDayIdx
                                                    val curHr = anchorHour
                                                    if (curDay == null || curDay != dayIdx || curHr == null) {
                                                        anchorDayIdx = dayIdx
                                                        anchorHour = hr
                                                    } else {
                                                        val startH = min(curHr, hr)
                                                        val endH = min(END_HOUR + 1, max(curHr, hr) + 1)
                                                        val startStr = "%02d:00".format(startH)
                                                        val endStr = if (endH >= 24) "23:59" else "%02d:00".format(endH)
                                                        anchorDayIdx = null
                                                        anchorHour = null
                                                        repo.openSheet(
                                                            ActiveSheet.EventForm(
                                                                initialRecurring = true,
                                                                prefillDate = d,
                                                                prefillSlots = listOf(RecurringTimeSlot(dayIdx, startStr, endStr)),
                                                            )
                                                        )
                                                    }
                                                },
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            if (hr in halfHoursInUse) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(1.dp)
                                                        .background(P3Colors.Cyan.copy(alpha = 0.28f))
                                                )
                                            }
                                            if (ui.schedEditMode && !isAnchored) {
                                                Text(
                                                    "+%02d".format(hr),
                                                    color = P3Colors.Cyan.copy(alpha = 0.3f),
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontStyle = FontStyle.Italic,
                                                )
                                            }
                                            if (isAnchored) {
                                                Text(
                                                    "Inicio %02d:00".format(hr),
                                                    color = P3Colors.White,
                                                    fontSize = 8.5.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                )
                                            }
                                        }
                                    }
                                }

                                // Activity blocks
                                positioned.forEach { blk ->
                                    val topDp = ((blk.startMin - START_HOUR * 60) / 60f) * ROW_HEIGHT_DP.value
                                    val minHeight = if (!blk.entry.isRecurring) ROW_HEIGHT_DP.value - 2f else 24f
                                    val hDp = max(minHeight, ((blk.endMin - blk.startMin) / 60f) * ROW_HEIGHT_DP.value - 2f)
                                    val isMicro = !ui.sched7d && hDp < 34f
                                    val isCurrentBlock = isToday && nowMin in blk.startMin until blk.endMin
                                    val bw = colWidth / blk.totalCols.toFloat()
                                    val xDp = bw * blk.colIdx
                                    val accent = P3Colors.accent(blk.entry.type)

                                    fun openBlockEditor() {
                                        if (blk.entry.isRecurring && blk.entry.recurringId != null) {
                                            repo.openSheet(ActiveSheet.EventForm(editingRecurringId = blk.entry.recurringId, initialRecurring = true))
                                        } else if (blk.entry.eventIso != null && blk.entry.eventIdx != null) {
                                            repo.openSheet(ActiveSheet.EventForm(editingEventIso = blk.entry.eventIso, editingEventIdx = blk.entry.eventIdx))
                                        }
                                    }

                                    Box(
                                        modifier = Modifier
                                            .offset(x = xDp + 1.dp, y = topDp.dp + 1.dp)
                                            .width(bw - 2.dp)
                                            .height(hDp.dp)
                                            .background(Color(0xE8040E3A))
                                            .then(
                                                if (isCurrentBlock) Modifier.border(1.dp, P3Colors.Yellow.copy(alpha = 0.72f))
                                                else Modifier
                                            )
                                            .pointerInput(blk, ui.schedEditMode, d) {
                                                detectTapGestures(
                                                    onTap = {
                                                        if (ui.schedEditMode) openBlockEditor()
                                                        else repo.openSheet(ActiveSheet.Detail(blk.entry, d))
                                                    },
                                                    onDoubleTap = { openBlockEditor() },
                                                )
                                            }
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxHeight()
                                                .width(3.dp)
                                                .background(if (isCurrentBlock) P3Colors.Yellow else accent)
                                        )
                                        if (isMicro) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .padding(start = 6.dp, end = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            ) {
                                                Text(
                                                    text = blk.entry.time,
                                                    color = if (isCurrentBlock) P3Colors.Yellow else P3Colors.Cyan,
                                                    fontSize = 8.5.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    maxLines = 1,
                                                )
                                                Text(
                                                    text = blk.entry.title,
                                                    color = P3Colors.White,
                                                    fontSize = 9.5.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f),
                                                )
                                            }
                                        } else {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .padding(start = 5.dp, end = 3.dp, top = 2.dp, bottom = 2.dp),
                                            ) {
                                                if (ui.sched7d) {
                                                    Text(
                                                        text = blk.entry.time.take(2),
                                                        color = if (isCurrentBlock) P3Colors.Yellow else P3Colors.Cyan,
                                                        fontSize = 8.sp,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        lineHeight = 9.sp,
                                                    )
                                                    Text(
                                                        text = blk.entry.title.take(if (blk.totalCols > 1) 2 else 4).uppercase(),
                                                        color = P3Colors.White,
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.Black,
                                                        maxLines = 1,
                                                    )
                                                } else {
                                                    Text(
                                                        text = if (!blk.entry.endTime.isNullOrBlank() && blk.totalCols == 1) "${blk.entry.time}–${blk.entry.endTime}" else blk.entry.time,
                                                        color = if (isCurrentBlock) P3Colors.Yellow else P3Colors.Cyan,
                                                        fontSize = 8.5.sp,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        maxLines = 1,
                                                    )
                                                    Text(
                                                        text = blk.entry.title,
                                                        color = P3Colors.White,
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                    if (hDp >= 48f && blk.totalCols == 1 && blk.entry.sub.isNotBlank()) {
                                                        Text(
                                                            text = blk.entry.sub,
                                                            color = P3Colors.TextMuted.copy(alpha = 0.8f),
                                                            fontSize = 8.5.sp,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        if (ui.schedEditMode && !ui.sched7d) {
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.BottomEnd)
                                                    .padding(2.dp)
                                                    .background(P3Colors.Crimson)
                                                    .clickable {
                                                        if (blk.entry.isRecurring && blk.entry.recurringId != null) {
                                                            repo.deleteRecurring(blk.entry.recurringId)
                                                        } else if (blk.entry.eventIso != null && blk.entry.eventIdx != null) {
                                                            repo.requestDeleteEvent(blk.entry.eventIso, blk.entry.eventIdx)
                                                        }
                                                    }
                                                    .padding(horizontal = 4.dp, vertical = 1.dp)
                                            ) {
                                                Text("✕", color = P3Colors.White, fontSize = 8.sp, fontWeight = FontWeight.Black)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Continuous now line across all visible days
                    if (hasTodayInWeek) {
                        Box(
                            modifier = Modifier
                                .offset(y = nowYDp.dp)
                                .width(colWidth * 7)
                                .height(2.dp)
                                .background(P3Colors.Yellow)
                        )
                        Box(
                            modifier = Modifier
                                .offset(
                                    x = (colWidth * todayIdxInWeek - 3.dp).coerceAtLeast(0.dp),
                                    y = (nowYDp - 3f).coerceAtLeast(0f).dp,
                                )
                                .size(8.dp)
                                .background(P3Colors.Yellow, CircleShape)
                        )
                    }
                    }
                }
            }
        }
        Spacer(Modifier.height(2.dp))
    }
}

private fun packOverlaps(entries: List<ResolvedAgendaEntry>): List<PositionedBlock> {
    data class Raw(val e: ResolvedAgendaEntry, val s: Int, val en: Int)
    val sorted = entries.map { e ->
        val rawStart = DateUtils.parseMinutes(e.time)
        val s = if (!e.isRecurring) {
            rawStart.coerceIn(START_HOUR * 60, (END_HOUR + 1) * 60 - 60)
        } else {
            rawStart.coerceIn(START_HOUR * 60, (END_HOUR + 1) * 60 - 30)
        }
        val en = if (!e.isRecurring) {
            min((END_HOUR + 1) * 60, s + 60)
        } else {
            val rawEnd = if (!e.endTime.isNullOrBlank()) DateUtils.parseMinutes(e.endTime) else s + 60
            max(s + 30, rawEnd).coerceAtMost((END_HOUR + 1) * 60)
        }
        Raw(e, s, en)
    }.sortedWith(compareBy({ it.s }, { -it.en }))

    val result = mutableListOf<PositionedBlock>()
    val cluster = mutableListOf<Raw>()
    var clusterEnd = -1

    fun flush() {
        if (cluster.isEmpty()) return
        val colEnds = mutableListOf<Int>()
        val assigned = cluster.map { item ->
            var col = colEnds.indexOfFirst { it <= item.s }
            if (col == -1) {
                col = colEnds.size
                colEnds.add(item.en)
            } else {
                colEnds[col] = item.en
            }
            item to col
        }
        val total = max(1, colEnds.size)
        assigned.forEach { (item, col) ->
            result.add(PositionedBlock(item.e, item.s, item.en, col, total))
        }
        cluster.clear()
        clusterEnd = -1
    }

    sorted.forEach { item ->
        if (cluster.isNotEmpty() && item.s >= clusterEnd) flush()
        cluster.add(item)
        clusterEnd = max(clusterEnd, item.en)
    }
    flush()
    return result
}
