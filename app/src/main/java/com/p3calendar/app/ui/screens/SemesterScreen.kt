// Creado: 2026-12-19 00:27
package com.p3calendar.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.p3calendar.app.data.ActiveSheet
import com.p3calendar.app.data.CalendarRepository
import com.p3calendar.app.data.Defaults
import com.p3calendar.app.data.P3UiState
import com.p3calendar.app.ui.theme.ChamferShape
import com.p3calendar.app.ui.theme.P3Colors
import com.p3calendar.app.ui.theme.SlantShape
import com.p3calendar.app.util.DateUtils
import java.time.LocalDate
import java.time.temporal.ChronoUnit

@Composable
fun SemesterScreen(
    ui: P3UiState,
    repo: CalendarRepository,
) {
    val (semStart, semEnd) = remember(ui.state.settings) { DateUtils.semesterBounds(ui.state.settings) }
    val totalWeeks = ui.state.settings.totalWeeks.coerceIn(8, 26)
    val rawWk = DateUtils.semesterWeekNumber(ui.today, semStart)
    val currentWk = rawWk.coerceIn(1, totalWeeks)
    val pct = ((currentWk.toFloat() / totalWeeks) * 100f).toInt().coerceIn(0, 100)

    val milestones = remember(ui.state.events, ui.today) {
        ui.state.events.entries
            .filter { it.value.milestone || it.value.meta.isNotBlank() }
            .mapNotNull { (iso, ev) ->
                val d = runCatching { LocalDate.parse(iso) }.getOrNull() ?: return@mapNotNull null
                val diff = ChronoUnit.DAYS.between(ui.today, d)
                Triple(d, ev, diff)
            }
            .sortedBy { it.first }
    }

    val nextUpcomingDate = remember(milestones) {
        milestones.firstOrNull { it.third >= 0 }?.first
    }

    val hitoWeeks = remember(milestones, semStart) {
        milestones.map { DateUtils.semesterWeekNumber(it.first, semStart) }.toSet()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .border(1.dp, P3Colors.Cyan.copy(alpha = 0.55f), SlantShape(6.dp))
                    .background(Color(0xA6040F3A), SlantShape(6.dp))
                    .clickable { repo.openSheet(ActiveSheet.AccountSettings) }
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            ) {
                Text("Configuración", color = P3Colors.Cyan, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
            }
        }

        // Rule #5: Single clean progress strip replacing the 3 decorative KPI cards
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(ChamferShape(10.dp))
                .background(P3Colors.GlassRow, ChamferShape(10.dp))
                .border(1.dp, Color(0x22FFFFFF), ChamferShape(10.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                Text(
                    text = "Semana $currentWk de $totalWeeks · ${DateUtils.formatShortDate(semStart)} – ${DateUtils.formatShortDate(semEnd)}",
                    color = P3Colors.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "$pct%",
                    color = P3Colors.Cyan,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Black,
                    fontStyle = FontStyle.Italic,
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .background(Color(0x28FFFFFF), SlantShape(3.dp)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(pct / 100f)
                        .height(6.dp)
                        .background(P3Colors.Cyan, SlantShape(3.dp)),
                )
            }
        }

        // Rule #2: Plain heading without parenthetical instruction
        Text(
            text = "SEMANAS",
            color = P3Colors.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.Black,
            fontStyle = FontStyle.Italic,
            letterSpacing = 1.sp,
        )

        val rows = (1..totalWeeks).chunked(6)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            rows.forEach { wkRow ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    wkRow.forEach { wk ->
                        val mon = semStart.plusDays(((wk - 1) * 7).toLong())
                        val isDone = wk < rawWk
                        val isCurr = wk == rawWk
                        val hasHito = wk in hitoWeeks
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .background(
                                    when {
                                        isCurr -> P3Colors.Magenta
                                        isDone -> P3Colors.Cyan.copy(alpha = 0.16f)
                                        else -> P3Colors.GlassRow
                                    }
                                )
                                .border(
                                    1.dp,
                                    when {
                                        isCurr -> P3Colors.White
                                        isDone -> P3Colors.Cyan.copy(alpha = 0.36f)
                                        else -> Color(0x22FFFFFF)
                                    },
                                )
                                .clickable { repo.jumpToDate(mon) }
                                .padding(vertical = 8.dp),
                        ) {
                            if (hasHito) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(4.dp)
                                        .size(5.dp)
                                        .clip(CircleShape)
                                        .background(P3Colors.Gold)
                                )
                            }
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(
                                    text = "S$wk",
                                    color = P3Colors.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Black,
                                    fontStyle = FontStyle.Italic,
                                )
                                Text(
                                    text = "${mon.dayOfMonth} ${Defaults.MONTH_SHORT[mon.monthValue - 1]}",
                                    color = P3Colors.TextMuted.copy(alpha = 0.82f),
                                    fontSize = 8.5.sp,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                    repeat(6 - wkRow.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }

        Text(
            text = "EVALUACIONES Y HITOS",
            color = P3Colors.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.Black,
            fontStyle = FontStyle.Italic,
            letterSpacing = 1.sp,
        )

        // Tight-height unified glass list (Rules #1, #6, #8)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(ChamferShape(10.dp))
                .background(P3Colors.GlassRow, ChamferShape(10.dp))
                .border(1.dp, Color(0x22FFFFFF), ChamferShape(10.dp)),
        ) {
            if (milestones.isEmpty()) {
                Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 20.dp)) {
                    Text("Sin hitos registrados.", color = P3Colors.TextMuted, fontSize = 13.sp)
                }
            } else {
                milestones.forEachIndexed { idx, (d, ev, diff) ->
                    val past = diff < 0
                    val isNextException = !past && d == nextUpcomingDate
                    val badgeLabel = when {
                        diff == 0L -> "HOY"
                        diff == 1L -> "EN 1 DÍA"
                        else -> "EN $diff DÍAS"
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .alpha(if (past) 0.56f else 1f)
                            .clickable { repo.jumpToDate(d) }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = ev.chip,
                                color = P3Colors.White,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = ev.meta.ifBlank { DateUtils.formatShortDate(d) },
                                color = P3Colors.TextMuted.copy(alpha = 0.82f),
                                fontSize = 11.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        if (isNextException) {
                            Box(
                                modifier = Modifier
                                    .background(P3Colors.Gold.copy(alpha = 0.22f), SlantShape(4.dp))
                                    .border(1.dp, P3Colors.Gold.copy(alpha = 0.48f), SlantShape(4.dp))
                                    .padding(horizontal = 7.dp, vertical = 2.5.dp),
                            ) {
                                Text(
                                    text = badgeLabel,
                                    color = P3Colors.Gold,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                            }
                        } else {
                            Text(
                                text = if (past) "Completado" else DateUtils.formatShortDate(d),
                                color = P3Colors.TextMuted.copy(alpha = 0.84f),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }

                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = P3Colors.TextMuted.copy(alpha = 0.65f),
                            modifier = Modifier.size(18.dp),
                        )
                    }

                    if (idx < milestones.lastIndex) {
                        Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0x1EFFFFFF)))
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))
    }
}
