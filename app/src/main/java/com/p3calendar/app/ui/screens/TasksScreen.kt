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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.p3calendar.app.data.AcademicTask
import com.p3calendar.app.data.ActiveSheet
import com.p3calendar.app.data.CalendarRepository
import com.p3calendar.app.data.P3UiState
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

    val activeTasks = remember(ui.state.tasks) { ui.state.tasks.filter { !it.done } }
    val doneTasks = remember(ui.state.tasks) { ui.state.tasks.filter { it.done } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Rule #5: Removed 4 redundant filter tabs — single direct CTA
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .background(P3Colors.Cyan, ChamferShape(6.dp))
                    .clickable { quickOpen = !quickOpen }
                    .padding(horizontal = 12.dp, vertical = 7.dp),
            ) {
                Text(
                    if (quickOpen) "Cerrar" else "+ Nueva tarea",
                    color = P3Colors.Navy,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                )
            }
        }

        if (quickOpen) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(ChamferShape(8.dp))
                    .background(P3Colors.GlassStrong, ChamferShape(8.dp))
                    .border(1.dp, P3Colors.Cyan.copy(alpha = 0.42f), ChamferShape(8.dp))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = newTitle,
                    onValueChange = { newTitle = it },
                    placeholder = { Text("Título de la tarea", color = P3Colors.TextDim) },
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
                        placeholder = { Text("Ej. 05 nov", color = P3Colors.TextDim) },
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
                                    val defaultSub = ui.state.subjects.firstOrNull()?.name ?: "General"
                                    repo.addTask(newTitle, defaultSub, "cyan", "delivery", newDue)
                                    newTitle = ""
                                    newDue = ""
                                    quickOpen = false
                                }
                            }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                    ) {
                        Text("Agregar", color = P3Colors.Navy, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }

        // Tight-height unified glass list (Rules #1, #6, #8)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(ChamferShape(10.dp))
                .background(P3Colors.GlassRow, ChamferShape(10.dp))
                .border(1.dp, Color(0x22FFFFFF), ChamferShape(10.dp)),
        ) {
            if (ui.state.tasks.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 22.dp),
                ) {
                    Text("Sin pendientes.", color = P3Colors.TextMuted, fontSize = 13.sp)
                }
            } else {
                activeTasks.forEachIndexed { idx, t ->
                    TaskRowItem(
                        task = t,
                        onToggle = { repo.toggleTask(t.id) },
                        onOpen = { repo.openSheet(ActiveSheet.TaskForm(t.id)) },
                    )
                    if (idx < activeTasks.lastIndex || doneTasks.isNotEmpty()) {
                        Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0x1EFFFFFF)))
                    }
                }

                if (doneTasks.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0x5C020A2A))
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                    ) {
                        Text(
                            text = "COMPLETADAS (${doneTasks.size})",
                            color = P3Colors.TextMuted.copy(alpha = 0.7f),
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.8.sp,
                        )
                    }
                    Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0x1EFFFFFF)))
                    doneTasks.forEachIndexed { idx, t ->
                        TaskRowItem(
                            task = t,
                            onToggle = { repo.toggleTask(t.id) },
                            onOpen = { repo.openSheet(ActiveSheet.TaskForm(t.id)) },
                        )
                        if (idx < doneTasks.lastIndex) {
                            Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0x1EFFFFFF)))
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))
    }
}

@Composable
private fun TaskRowItem(
    task: AcademicTask,
    onToggle: () -> Unit,
    onOpen: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (task.done) 0.56f else 1f)
            .clickable(onClick = onOpen)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .background(if (task.done) P3Colors.Cyan else Color(0xCC030C32), SlantShape(3.dp))
                .border(1.8.dp, P3Colors.Cyan.copy(alpha = 0.8f), SlantShape(3.dp))
                .clickable(onClick = onToggle),
            contentAlignment = Alignment.Center,
        ) {
            if (task.done) {
                Text("✓", color = P3Colors.Navy, fontSize = 13.sp, fontWeight = FontWeight.Black)
            }
        }

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = task.title,
                color = P3Colors.White,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                textDecoration = if (task.done) TextDecoration.LineThrough else TextDecoration.None,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            val meta = listOf(task.subject, task.sub).filter { it.isNotBlank() }.joinToString(" · ")
            if (meta.isNotBlank()) {
                Text(
                    text = meta,
                    color = P3Colors.TextMuted.copy(alpha = 0.82f),
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        // Rule #6: Badges ONLY for urgent exceptions; plain text for normal dates & done
        when {
            task.done -> {
                Text(
                    text = "Completada",
                    color = P3Colors.TextMuted.copy(alpha = 0.82f),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
            task.urgent -> {
                Box(
                    modifier = Modifier
                        .background(P3Colors.Crimson.copy(alpha = 0.28f), SlantShape(4.dp))
                        .border(1.dp, P3Colors.CrimsonSoft.copy(alpha = 0.5f), SlantShape(4.dp))
                        .padding(horizontal = 7.dp, vertical = 2.5.dp),
                ) {
                    Text(
                        text = task.due.uppercase(),
                        color = Color(0xFFFF9CB0),
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                    )
                }
            }
            else -> {
                Text(
                    text = task.due,
                    color = P3Colors.TextMuted.copy(alpha = 0.86f),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                )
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
