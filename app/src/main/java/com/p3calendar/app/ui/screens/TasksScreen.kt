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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.p3calendar.app.data.CalendarRepository
import com.p3calendar.app.data.P3UiState
import com.p3calendar.app.data.TaskFilter
import com.p3calendar.app.ui.theme.ChamferShape
import com.p3calendar.app.ui.theme.P3Colors
import com.p3calendar.app.ui.theme.SlantShape

@Composable
fun TasksScreen(
    ui: P3UiState,
    repo: CalendarRepository,
) {
    var quickOpen by remember { mutableStateOf(false) }
    var newTitle by remember { mutableStateOf("") }
    var newDue by remember { mutableStateOf("") }

    val filtered = remember(ui.state.tasks, ui.taskFilter) {
        ui.state.tasks.filter { t ->
            when (ui.taskFilter) {
                TaskFilter.DONE -> t.done
                TaskFilter.EXAM -> !t.done && t.kind == "exam"
                TaskFilter.DELIVERY -> !t.done && t.kind == "delivery"
                TaskFilter.ALL -> true
            }
        }
    }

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
            Row(
                modifier = Modifier
                    .background(P3Colors.GlassDark)
                    .border(1.dp, Color(0x38FFFFFF))
            ) {
                listOf(
                    TaskFilter.ALL to "Todos",
                    TaskFilter.EXAM to "Exám.",
                    TaskFilter.DELIVERY to "Entreg.",
                    TaskFilter.DONE to "Listos",
                ).forEach { (f, lbl) ->
                    val active = ui.taskFilter == f
                    Box(
                        modifier = Modifier
                            .background(if (active) P3Colors.Cyan else Color.Transparent)
                            .clickable { repo.setTaskFilter(f) }
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        Text(
                            lbl.uppercase(),
                            color = if (active) P3Colors.Navy else P3Colors.TextMuted,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Black,
                            fontStyle = FontStyle.Italic,
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .background(P3Colors.Cyan, ChamferShape(6.dp))
                    .clickable { quickOpen = !quickOpen }
                    .padding(horizontal = 11.dp, vertical = 7.dp)
            ) {
                Text(if (quickOpen) "Cerrar" else "+ Tarea", color = P3Colors.Navy, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
            }
        }

        if (quickOpen) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(P3Colors.GlassStrong, ChamferShape(6.dp))
                    .border(1.dp, P3Colors.Cyan.copy(alpha = 0.45f), ChamferShape(6.dp))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = newTitle,
                    onValueChange = { newTitle = it },
                    placeholder = { Text("Ej. Resolver guía de integrales...", color = P3Colors.TextDim) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = P3Colors.White,
                        unfocusedTextColor = P3Colors.White,
                        focusedBorderColor = P3Colors.Cyan,
                        unfocusedBorderColor = Color(0x553AF4FD),
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = newDue,
                        onValueChange = { newDue = it },
                        placeholder = { Text("Ej. 04 nov", color = P3Colors.TextDim) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = P3Colors.White,
                            unfocusedTextColor = P3Colors.White,
                            focusedBorderColor = P3Colors.Cyan,
                            unfocusedBorderColor = Color(0x553AF4FD),
                        ),
                        modifier = Modifier.weight(1f),
                    )
                    Box(
                        modifier = Modifier
                            .background(P3Colors.Cyan, ChamferShape(6.dp))
                            .clickable {
                                if (newTitle.isNotBlank()) {
                                    repo.addTask(newTitle, "General", "cyan", "delivery", newDue)
                                    newTitle = ""
                                    newDue = ""
                                    quickOpen = false
                                }
                            }
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        Text("Agregar", color = P3Colors.Navy, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            Box(modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp), contentAlignment = Alignment.Center) {
                Text("No hay pendientes en esta categoría.", color = P3Colors.TextMuted, fontStyle = FontStyle.Italic)
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(filtered, key = { it.id }) { t ->
                    val accent = P3Colors.accent(t.type)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min)
                            .alpha(if (t.done) 0.6f else 1f)
                            .background(P3Colors.GlassRow)
                            .padding(end = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(modifier = Modifier.width(3.5.dp).fillMaxHeight().background(accent))
                        Spacer(Modifier.width(10.dp))
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .background(if (t.done) P3Colors.Cyan else Color.Transparent)
                                .border(2.dp, P3Colors.Cyan)
                                .clickable { repo.toggleTask(t.id) },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (t.done) Text("✓", color = P3Colors.Navy, fontSize = 14.sp, fontWeight = FontWeight.Black)
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f).padding(vertical = 8.dp)) {
                            Text(
                                t.title,
                                color = P3Colors.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                textDecoration = if (t.done) TextDecoration.LineThrough else TextDecoration.None,
                            )
                            Text("${t.subject} · ${t.sub}", color = P3Colors.TextMuted.copy(alpha = 0.78f), fontSize = 10.5.sp)
                        }
                        Box(
                            modifier = Modifier
                                .background(
                                    when {
                                        t.done -> Color(0x28FFFFFF)
                                        t.urgent -> P3Colors.Crimson
                                        else -> P3Colors.Cyan.copy(alpha = 0.16f)
                                    },
                                    SlantShape(4.dp),
                                )
                                .padding(horizontal = 7.dp, vertical = 3.dp)
                        ) {
                            Text(
                                if (t.done) "LISTO" else t.due.uppercase(),
                                color = when {
                                    t.done -> P3Colors.TextMuted
                                    t.urgent -> P3Colors.White
                                    else -> P3Colors.Cyan
                                },
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Black,
                                fontStyle = FontStyle.Italic,
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "✕",
                            color = P3Colors.CrimsonSoft,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.clickable { repo.deleteTask(t.id) }.padding(4.dp),
                        )
                    }
                }
                item { Spacer(Modifier.height(12.dp)) }
            }
        }
    }
}
