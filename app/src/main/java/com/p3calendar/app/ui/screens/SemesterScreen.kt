// Creado: 2026-12-19 00:27
package com.p3calendar.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.p3calendar.app.data.ActiveSheet
import com.p3calendar.app.data.CalendarRepository
import com.p3calendar.app.data.Defaults
import com.p3calendar.app.data.P3UiState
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
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "${DateUtils.formatShortDate(semStart)} ${semStart.year} — ${DateUtils.formatShortDate(semEnd)} ${semEnd.year}",
                color = P3Colors.TextMuted,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Box(
                modifier = Modifier
                    .background(P3Colors.Yellow, SlantShape(5.dp))
                    .clickable { repo.openSheet(ActiveSheet.AccountSettings) }
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text("Configurar", color = P3Colors.Navy, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
            }
        }

        // 3 KPIs
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KpiCard(
                label = "SEMANA",
                value = "S$currentWk",
                suffix = "/$totalWeeks",
                note = "$pct% completado",
                accent = P3Colors.Magenta,
                modifier = Modifier.weight(1f),
            )
            KpiCard(
                label = "CARGA",
                value = "%02d".format(ui.state.subjects.size),
                suffix = "CUR",
                note = "Cursos activos",
                accent = P3Colors.Cyan,
                modifier = Modifier.weight(1f),
            )
            val upcomingCount = milestones.count { it.third >= 0 }
            KpiCard(
                label = "HITOS",
                value = "%02d".format(upcomingCount),
                suffix = "CLAVE",
                note = milestones.firstOrNull { it.third >= 0 }?.second?.chip ?: "Sin próximos",
                accent = P3Colors.Gold,
                modifier = Modifier.weight(1f),
            )
        }

        Text(
            "MAPA DE SEMANAS (TOCA PARA IR)",
            color = P3Colors.Cyan,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Black,
            fontStyle = FontStyle.Italic,
            letterSpacing = 0.8.sp,
        )

        // 6-column tile grid
        val rows = (1..totalWeeks).chunked(6)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            rows.forEach { wkRow ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    wkRow.forEach { wk ->
                        val mon = semStart.plusDays(((wk - 1) * 7).toLong())
                        val isDone = wk < rawWk
                        val isCurr = wk == rawWk
                        val hasHito = wk in hitoWeeks
                        Column(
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
                                        hasHito -> P3Colors.Gold
                                        isDone -> P3Colors.Cyan.copy(alpha = 0.36f)
                                        else -> Color(0x28FFFFFF)
                                    },
                                )
                                .clickable { repo.jumpToDate(mon) }
                                .padding(vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                "S$wk${if (hasHito) "★" else ""}",
                                color = P3Colors.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Black,
                                fontStyle = FontStyle.Italic,
                            )
                            Text(
                                Defaults.MONTH_SHORT[mon.monthValue - 1].replaceFirstChar { it.uppercase() },
                                color = P3Colors.TextMuted.copy(alpha = 0.82f),
                                fontSize = 8.5.sp,
                            )
                        }
                    }
                    repeat(6 - wkRow.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }

        Text(
            "HITOS Y EVALUACIONES CLAVE",
            color = P3Colors.Cyan,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Black,
            fontStyle = FontStyle.Italic,
            letterSpacing = 0.8.sp,
        )

        if (milestones.isEmpty()) {
            Text("Aún no hay hitos registrados.", color = P3Colors.TextMuted, fontStyle = FontStyle.Italic)
        } else {
            milestones.forEach { (d, ev, diff) ->
                val past = diff < 0
                val badge = when {
                    past -> "COMPLETADO"
                    diff == 0L -> "HOY"
                    else -> "EN ${"%02d".format(diff)} D"
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
                        .alpha(if (past) 0.56f else 1f)
                        .background(P3Colors.GlassRow)
                        .clickable { repo.jumpToDate(d) }
                        .padding(end = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(modifier = Modifier.width(3.5.dp).fillMaxHeight().background(if (past) Color(0x55FFFFFF) else P3Colors.Gold))
                    Column(modifier = Modifier.weight(1f).padding(horizontal = 12.dp, vertical = 8.dp)) {
                        Text(ev.chip, color = P3Colors.White, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                        Text(ev.meta.ifBlank { DateUtils.formatShortDate(d) }, color = P3Colors.TextMuted, fontSize = 11.sp)
                    }
                    Box(
                        modifier = Modifier
                            .background(if (past) Color(0x28FFFFFF) else P3Colors.Gold.copy(alpha = 0.22f))
                            .padding(horizontal = 7.dp, vertical = 3.dp)
                    ) {
                        Text(badge, color = if (past) P3Colors.TextMuted else P3Colors.Gold, fontSize = 10.sp, fontWeight = FontWeight.Black, fontStyle = FontStyle.Italic)
                    }
                }
            }
        }
        Spacer(Modifier.height(14.dp))
    }
}

@Composable
private fun KpiCard(
    label: String,
    value: String,
    suffix: String,
    note: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .background(P3Colors.GlassRow)
            .padding(top = 0.dp),
    ) {
        Box(modifier = Modifier.fillMaxWidth().height(3.dp).background(accent))
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(label, color = P3Colors.TextMuted.copy(alpha = 0.78f), fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.6.sp)
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(value, color = P3Colors.White, fontSize = 21.sp, fontWeight = FontWeight.Black, fontStyle = FontStyle.Italic)
                Text(suffix, color = accent, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(bottom = 2.dp))
            }
            Text(note, color = P3Colors.TextMuted.copy(alpha = 0.8f), fontSize = 9.5.sp, maxLines = 1)
        }
    }
}
