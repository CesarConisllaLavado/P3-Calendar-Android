// Creado: 2026-12-19 00:27
package com.p3calendar.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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

    val firstDay = weekDates.first()
    val lastDay = weekDates.last()
    val weekRangeLabel = if (firstDay.monthValue == lastDay.monthValue) {
        "${Defaults.MONTH_NAMES[firstDay.monthValue - 1]} · ${firstDay.dayOfMonth}–${lastDay.dayOfMonth}"
    } else {
        "${DateUtils.formatShortDate(firstDay)} – ${DateUtils.formatShortDate(lastDay)}"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        // Single clean toolbar (Rules #2, #5): ‹ Hoy › | 3D 7D | + Nueva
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
                Text("‹", color = P3Colors.White, fontWeight = FontWeight.Bold, modifier = Modifier.clickable { repo.shiftWeek(-1) }.padding(horizontal = 10.dp, vertical = 6.dp))
                Box(Modifier.width(1.dp).height(18.dp).background(Color(0x28FFFFFF)))
                Text("Hoy", color = P3Colors.White, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clickable { repo.goToday() }.padding(horizontal = 9.dp, vertical = 6.dp))
                Box(Modifier.width(1.dp).height(18.dp).background(Color(0x28FFFFFF)))
                Text("›", color = P3Colors.White, fontWeight = FontWeight.Bold, modifier = Modifier.clickable { repo.shiftWeek(1) }.padding(horizontal = 10.dp, vertical = 6.dp))
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(
                    modifier = Modifier
                        .background(P3Colors.GlassDark)
                        .border(1.dp, Color(0x33FFFFFF)),
                ) {
                    listOf(false to "3D", true to "7D").forEach { (is7d, lbl) ->
                        val active = ui.sched7d == is7d
                        Box(
                            modifier = Modifier
                                .background(if (active) P3Colors.Cyan else Color.Transparent)
                                .clickable { repo.setSched7d(is7d) }
                                .padding(horizontal = 9.dp, vertical = 6.dp),
                        ) {
                            Text(
                                lbl,
                                color = if (active) P3Colors.Navy else P3Colors.White.copy(alpha = 0.9f),
                                fontSize = 11.sp,
                                fontWeight = if (active) FontWeight.ExtraBold else FontWeight.SemiBold,
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .background(P3Colors.Cyan, ChamferShape(6.dp))
                        .clickable { repo.openSheet(ActiveSheet.EventForm(initialRecurring = true, prefillDate = ui.selectedDate)) }
                        .padding(horizontal = 11.dp, vertical = 6.dp),
                ) {
                    Text("+ Actividad", color = P3Colors.Navy, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
        }

        Text(
            text = weekRangeLabel,
            color = P3Colors.TextMuted,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 2.dp),
        )

        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            val hourAxisWidth = if (ui.sched7d) 40.dp else 46.dp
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
            val currentMinute = nowTime.minute
            val nowMin = currentHour * 60 + currentMinute
            val nowLabel = "%02d:%02d".format(currentHour, currentMinute)
            val nowYDp = ((nowMin - START_HOUR * 60) / 60f) * ROW_HEIGHT_DP.value
            val todayIdxInWeek = weekDates.indexOf(ui.today)
            val hasTodayInWeek = todayIdxInWeek >= 0

            LaunchedEffect(Unit) {
                withFrameNanos { }
                val target = with(density) { (ROW_HEIGHT_DP * 7).toPx().toInt() }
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
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0x66040E3A))
                        .border(width = 1.dp, color = Color(0x33FFFFFF)),
                ) {
                    Box(
                        modifier = Modifier.width(hourAxisWidth).padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("HORA", color = P3Colors.Cyan, fontSize = 9.5.sp, fontWeight = FontWeight.ExtraBold, fontStyle = FontStyle.Italic)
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
                                                Brush.verticalGradient(listOf(P3Colors.Cyan.copy(alpha = 0.24f), P3Colors.Cyan.copy(alpha = 0.08f)))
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

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(vScroll),
                ) {
                    // Hours axis with automatic occlusion so live yellow pill never collides with HH:00
                    Box(modifier = Modifier.width(hourAxisWidth).height(totalHeight)) {
                        Column(modifier = Modifier.fillMaxSize()) {
                            hours.forEach { hr ->
                                val isCurHour = hasTodayInWeek && hr == currentHour
                                val isOccluded = hasTodayInWeek && (
                                    (hr == currentHour && currentMinute < 26) ||
                                    (hr == currentHour + 1 && currentMinute > 42)
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(ROW_HEIGHT_DP)
                                        .border(0.5.dp, Color(0x18FFFFFF)),
                                ) {
                                    Text(
                                        text = "%02d:00".format(hr),
                                        color = if (isCurHour) P3Colors.Yellow else P3Colors.TextMuted.copy(alpha = 0.8f),
                                        fontSize = if (ui.sched7d) 9.sp else 10.sp,
                                        fontWeight = if (isCurHour) FontWeight.Black else FontWeight.Bold,
                                        fontStyle = FontStyle.Italic,
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(top = 2.dp, end = 4.dp)
                                            .alpha(if (isOccluded) 0f else 1f),
                                    )
                                }
                            }
                        }

                        if (hasTodayInWeek) {
                            val pillY = (nowYDp - 8f).coerceIn(0f, totalHeight.value - 16f)
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = (-2).dp, y = pillY.dp)
                                    .background(P3Colors.Yellow, SlantShape(4.dp))
                                    .padding(horizontal = if (ui.sched7d) 3.dp else 5.dp, vertical = 1.5.dp),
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

                    // Day lanes: slots -> yellow now line (BEHIND blocks!) -> activity blocks
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(totalHeight)
                            .then(if (ui.sched7d) Modifier else Modifier.horizontalScroll(hScroll)),
                    ) {
                        // Layer 1: Background hour slots (1-tap creates activity at that weekday & hour)
                        Row(modifier = Modifier.fillMaxHeight()) {
                            weekDates.forEachIndexed { dayIdx, d ->
                                val isToday = d == ui.today
                                Column(
                                    modifier = Modifier
                                        .width(colWidth)
                                        .fillMaxHeight()
                                        .then(
                                            if (isToday) Modifier.background(P3Colors.Cyan.copy(alpha = 0.08f))
                                            else Modifier
                                        )
                                        .border(0.5.dp, Color(0x18FFFFFF)),
                                ) {
                                    hours.forEach { hr ->
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(ROW_HEIGHT_DP)
                                                .border(0.5.dp, Color(0x14FFFFFF))
                                                .clickable {
                                                    val startStr = "%02d:00".format(hr)
                                                    val endStr = if (hr >= 23) "23:59" else "%02d:00".format(hr + 1)
                                                    repo.openSheet(
                                                        ActiveSheet.EventForm(
                                                            initialRecurring = true,
                                                            prefillDate = d,
                                                            prefillTime = startStr,
                                                            prefillSlots = listOf(RecurringTimeSlot(dayIdx, startStr, endStr)),
                                                        )
                                                    )
                                                },
                                        )
                                    }
                                }
                            }
                        }

                        // Layer 2: Continuous yellow now line (drawn BEHIND activity cards so it never strikes through titles)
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

                        // Layer 3: Uniform clean activity blocks (ZERO colored left bars, 1-tap opens editor directly)
                        Row(modifier = Modifier.fillMaxHeight()) {
                            weekDates.forEach { d ->
                                val isToday = d == ui.today
                                val entries = repo.resolveEntriesForDate(d, CalendarLayer.ALL)
                                val positioned = packOverlaps(entries)

                                Box(
                                    modifier = Modifier
                                        .width(colWidth)
                                        .fillMaxHeight(),
                                ) {
                                    positioned.forEach { blk ->
                                        val topDp = ((blk.startMin - START_HOUR * 60) / 60f) * ROW_HEIGHT_DP.value
                                        val minHeight = if (!blk.entry.isRecurring) ROW_HEIGHT_DP.value - 2f else 26f
                                        val hDp = max(minHeight, ((blk.endMin - blk.startMin) / 60f) * ROW_HEIGHT_DP.value - 2f)
                                        val isMicro = !ui.sched7d && hDp < 34f
                                        val isCurrentBlock = isToday && nowMin in blk.startMin until blk.endMin
                                        val bw = colWidth / blk.totalCols.toFloat()
                                        val xDp = bw * blk.colIdx
                                        val blockShape = ChamferShape(6.dp)

                                        Box(
                                            modifier = Modifier
                                                .offset(x = xDp + 2.dp, y = topDp.dp + 1.dp)
                                                .width((bw - 4.dp).coerceAtLeast(1.dp))
                                                .height(hDp.dp)
                                                .clip(blockShape)
                                                .background(
                                                    if (isCurrentBlock) Color(0xF2121C4C) else Color(0xEB040E3A),
                                                    blockShape,
                                                )
                                                .border(
                                                    width = 1.dp,
                                                    color = if (isCurrentBlock) P3Colors.Yellow else Color(0x2AFFFFFF),
                                                    shape = blockShape,
                                                )
                                                .clickable {
                                                    if (blk.entry.isRecurring && blk.entry.recurringId != null) {
                                                        repo.openSheet(
                                                            ActiveSheet.EventForm(
                                                                editingRecurringId = blk.entry.recurringId,
                                                                initialRecurring = true,
                                                            )
                                                        )
                                                    } else if (blk.entry.eventIso != null && blk.entry.eventIdx != null) {
                                                        repo.openSheet(
                                                            ActiveSheet.EventForm(
                                                                editingEventIso = blk.entry.eventIso,
                                                                editingEventIdx = blk.entry.eventIdx,
                                                            )
                                                        )
                                                    }
                                                }
                                                .padding(horizontal = if (blk.totalCols > 1) 4.dp else 6.dp, vertical = 3.dp),
                                        ) {
                                            if (isMicro) {
                                                Row(
                                                    modifier = Modifier.fillMaxSize(),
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
                                                        color = if (isCurrentBlock) P3Colors.Yellow else P3Colors.White,
                                                        fontSize = 9.5.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f),
                                                    )
                                                }
                                            } else {
                                                Column(modifier = Modifier.fillMaxSize()) {
                                                    if (ui.sched7d) {
                                                        Text(
                                                            text = blk.entry.time.take(2),
                                                            color = if (isCurrentBlock) P3Colors.Yellow else P3Colors.Cyan,
                                                            fontSize = 8.sp,
                                                            fontWeight = FontWeight.ExtraBold,
                                                            lineHeight = 9.sp,
                                                            maxLines = 1,
                                                        )
                                                        Text(
                                                            text = blk.entry.title.take(if (blk.totalCols > 1) 2 else 4).uppercase(),
                                                            color = if (isCurrentBlock) P3Colors.Yellow else P3Colors.White,
                                                            fontSize = 9.sp,
                                                            fontWeight = FontWeight.Black,
                                                            maxLines = 1,
                                                        )
                                                    } else {
                                                        Text(
                                                            text = if (!blk.entry.endTime.isNullOrBlank() && blk.totalCols == 1) {
                                                                "${blk.entry.time}–${blk.entry.endTime}"
                                                            } else blk.entry.time,
                                                            color = if (isCurrentBlock) P3Colors.Yellow else P3Colors.Cyan,
                                                            fontSize = 8.5.sp,
                                                            fontWeight = FontWeight.ExtraBold,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                        )
                                                        Text(
                                                            text = blk.entry.title,
                                                            color = if (isCurrentBlock) P3Colors.Yellow else P3Colors.White,
                                                            fontSize = 10.5.sp,
                                                            fontWeight = FontWeight.ExtraBold,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                        )
                                                        if (hDp >= 52f && blk.totalCols == 1 && blk.entry.sub.isNotBlank()) {
                                                            Text(
                                                                text = blk.entry.sub,
                                                                color = P3Colors.TextMuted.copy(alpha = 0.82f),
                                                                fontSize = 9.sp,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis,
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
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
