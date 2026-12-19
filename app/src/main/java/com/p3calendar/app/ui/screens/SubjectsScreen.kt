// Creado: 2026-12-19 00:27
package com.p3calendar.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.p3calendar.app.data.ActiveSheet
import com.p3calendar.app.data.CalendarRepository
import com.p3calendar.app.data.P3UiState
import com.p3calendar.app.ui.theme.ChamferShape
import com.p3calendar.app.ui.theme.P3Colors
import com.p3calendar.app.ui.theme.SlantShape

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SubjectsScreen(
    ui: P3UiState,
    repo: CalendarRepository,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "${ui.state.settings.semesterName} · ${ui.state.subjects.size} cursos",
                color = P3Colors.TextMuted,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                fontStyle = FontStyle.Italic,
            )
            Box(
                modifier = Modifier
                    .background(P3Colors.Cyan, ChamferShape(6.dp))
                    .clickable { repo.openSheet(ActiveSheet.SubjectForm(null)) }
                    .padding(horizontal = 12.dp, vertical = 7.dp)
            ) {
                Text("+ Nueva materia", color = P3Colors.Navy, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
            }
        }

        if (ui.state.subjects.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text("Aún no tienes materias registradas.", color = P3Colors.TextMuted, fontStyle = FontStyle.Italic)
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                itemsIndexed(ui.state.subjects) { idx, s ->
                    val accent = P3Colors.accent(s.type)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min)
                            .clip(ChamferShape(8.dp))
                            .background(P3Colors.GlassRow, ChamferShape(8.dp)),
                    ) {
                        Box(
                            modifier = Modifier
                                .width(4.dp)
                                .fillMaxHeight()
                                .background(accent)
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(s.code, color = accent, fontSize = 12.sp, fontWeight = FontWeight.Black, fontStyle = FontStyle.Italic)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text("✎", color = P3Colors.TextMuted, fontSize = 12.sp, modifier = Modifier.clickable { repo.openSheet(ActiveSheet.SubjectForm(idx)) }.padding(3.dp))
                                    Text("✕", color = P3Colors.CrimsonSoft, fontSize = 12.sp, modifier = Modifier.clickable { repo.deleteSubject(idx) }.padding(3.dp))
                                    Box(
                                        modifier = Modifier
                                            .background(P3Colors.Cyan, SlantShape(4.dp))
                                            .clickable {
                                                val room = s.prof.split("·").getOrNull(1)?.trim() ?: s.prof
                                                val validType = if (s.type == "magenta") "cyan" else s.type
                                                repo.openSheet(
                                                    ActiveSheet.EventForm(
                                                        prefillTitle = s.name,
                                                        prefillSub = room,
                                                        prefillType = validType,
                                                        prefillDate = ui.selectedDate,
                                                    )
                                                )
                                            }
                                            .padding(horizontal = 8.dp, vertical = 3.dp)
                                    ) {
                                        Text("+ Evento", color = P3Colors.Navy, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                                    }
                                }
                            }
                            Text(s.name, color = P3Colors.White, fontSize = 15.5.sp, fontWeight = FontWeight.ExtraBold)
                            Text(s.prof, color = P3Colors.TextMuted.copy(alpha = 0.84f), fontSize = 11.5.sp)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                s.slots.forEach { slot ->
                                    Box(
                                        modifier = Modifier
                                            .background(Color(0x1CFFFFFF))
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(slot, color = P3Colors.White, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text("Próx: ${s.next}", color = P3Colors.TextMuted, fontSize = 10.5.sp)
                                Text("${s.progress}%", color = accent, fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold)
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .background(Color(0x28FFFFFF), SlantShape(3.dp))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth((s.progress.coerceIn(0, 100) / 100f))
                                        .height(5.dp)
                                        .background(accent, SlantShape(3.dp))
                                )
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(12.dp)) }
            }
        }
    }
}
