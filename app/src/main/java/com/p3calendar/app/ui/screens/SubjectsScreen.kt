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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.p3calendar.app.data.ActiveSheet
import com.p3calendar.app.data.CalendarRepository
import com.p3calendar.app.data.P3UiState
import com.p3calendar.app.ui.theme.ChamferShape
import com.p3calendar.app.ui.theme.P3Colors
import com.p3calendar.app.ui.theme.SlantShape

@Composable
fun SubjectsScreen(
    ui: P3UiState,
    repo: CalendarRepository,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .background(P3Colors.Cyan, ChamferShape(6.dp))
                    .clickable { repo.openSheet(ActiveSheet.SubjectForm(null)) }
                    .padding(horizontal = 12.dp, vertical = 7.dp),
            ) {
                Text("+ Nueva materia", color = P3Colors.Navy, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
            }
        }

        // Tight-height unified glass list (Rules #1, #6, #8, #9)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(ChamferShape(10.dp))
                .background(P3Colors.GlassRow, ChamferShape(10.dp))
                .border(1.dp, Color(0x22FFFFFF), ChamferShape(10.dp)),
        ) {
            if (ui.state.subjects.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 22.dp),
                ) {
                    Text("Sin materias.", color = P3Colors.TextMuted, fontSize = 13.sp)
                }
            } else {
                ui.state.subjects.forEachIndexed { idx, s ->
                    val urgentTask = ui.state.tasks.firstOrNull {
                        !it.done && it.urgent && it.subject.equals(s.name, ignoreCase = true)
                    }
                    val scheduleText = formatSubjectSchedule(s.slots)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { repo.openSheet(ActiveSheet.SubjectForm(idx)) }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                            ) {
                                Text(
                                    text = s.code,
                                    color = P3Colors.Cyan,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Black,
                                    fontStyle = FontStyle.Italic,
                                )
                                Text(
                                    text = s.name,
                                    color = P3Colors.White,
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }

                            Text(
                                text = listOf(s.prof, scheduleText).filter { it.isNotBlank() }.joinToString(" · "),
                                color = P3Colors.TextMuted.copy(alpha = 0.84f),
                                fontSize = 11.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(modifier = Modifier.weight(1f)) {
                                    if (urgentTask != null) {
                                        val shortNext = s.next.split("·").firstOrNull()?.trim().orEmpty()
                                        val badgeText = if (shortNext.isNotBlank()) "$shortNext · ${urgentTask.due}" else urgentTask.due
                                        Box(
                                            modifier = Modifier
                                                .background(P3Colors.Crimson.copy(alpha = 0.28f), SlantShape(4.dp))
                                                .border(1.dp, P3Colors.CrimsonSoft.copy(alpha = 0.5f), SlantShape(4.dp))
                                                .padding(horizontal = 7.dp, vertical = 2.dp),
                                        ) {
                                            Text(
                                                text = badgeText.uppercase(),
                                                color = Color(0xFFFF9CB0),
                                                fontSize = 9.5.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    } else {
                                        Text(
                                            text = s.next,
                                            color = P3Colors.White.copy(alpha = 0.9f),
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }

                                Spacer(Modifier.width(10.dp))

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(56.dp)
                                            .height(5.dp)
                                            .background(Color(0x28FFFFFF), SlantShape(3.dp)),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(s.progress.coerceIn(0, 100) / 100f)
                                                .height(5.dp)
                                                .background(P3Colors.Cyan, SlantShape(3.dp)),
                                        )
                                    }
                                    Text(
                                        text = "${s.progress}%",
                                        color = P3Colors.White,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontStyle = FontStyle.Italic,
                                    )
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

                    if (idx < ui.state.subjects.lastIndex) {
                        Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0x1EFFFFFF)))
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))
    }
}

private fun formatSubjectSchedule(slots: List<String>): String {
    if (slots.isEmpty()) return ""
    val times = linkedSetOf<String>()
    val days = mutableListOf<String>()
    for (s in slots) {
        val parts = s.trim().split(Regex("\\s+"))
        if (parts.size == 2) {
            val day = parts[0].lowercase().replaceFirstChar { it.uppercase() }
            days.add(day)
            times.add(parts[1])
        } else {
            return slots.joinToString(", ")
        }
    }
    return if (times.size == 1) "${days.joinToString(", ")} ${times.first()}" else slots.joinToString(", ")
}
