// Creado: 2026-12-19 00:27
package com.p3calendar.app.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.p3calendar.app.BuildConfig
import com.p3calendar.app.data.ActiveSheet
import com.p3calendar.app.data.CalendarRepository
import com.p3calendar.app.data.Defaults
import com.p3calendar.app.data.P3UiState
import com.p3calendar.app.data.RecurringTimeSlot
import com.p3calendar.app.notifications.AlarmScheduler
import com.p3calendar.app.ui.theme.ChamferShape
import com.p3calendar.app.ui.theme.P3Colors
import com.p3calendar.app.ui.theme.SlantShape
import com.p3calendar.app.util.DateUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun P3SheetHost(
    ui: P3UiState,
    repo: CalendarRepository,
) {
    val sheet = ui.activeSheet ?: return
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = { repo.closeSheet() },
        sheetState = sheetState,
        containerColor = Color(0xF804103E),
        contentColor = P3Colors.White,
        dragHandle = {
            Column(
                modifier = Modifier.fillMaxWidth().background(Color(0xFF06165A)),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(modifier = Modifier.fillMaxWidth().height(2.5.dp).background(P3Colors.Cyan))
                Spacer(Modifier.height(8.dp))
                Box(modifier = Modifier.width(42.dp).height(4.dp).background(Color(0x55FFFFFF)))
                Spacer(Modifier.height(6.dp))
            }
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when (sheet) {
                is ActiveSheet.EventForm -> EventFormSheetContent(ui, sheet, repo)
                is ActiveSheet.SubjectForm -> SubjectFormSheetContent(ui, sheet, repo)
                is ActiveSheet.TaskForm -> TaskFormSheetContent(ui, sheet, repo)
                ActiveSheet.AccountSettings -> AccountSettingsSheetContent(ui, repo)
                is ActiveSheet.UpdateAvailable -> UpdateSheetContent(sheet, repo)
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EventFormSheetContent(
    ui: P3UiState,
    sheet: ActiveSheet.EventForm,
    repo: CalendarRepository,
) {
    val editingRec = sheet.editingRecurringId?.let { id -> ui.state.recurring.find { it.id == id } }
    val editingEv = if (sheet.editingEventIso != null && sheet.editingEventIdx != null) {
        ui.state.events[sheet.editingEventIso]?.let { ev ->
            ev.agenda.getOrNull(sheet.editingEventIdx)?.let { ev to it }
        }
    } else null

    val isEditing = editingRec != null || editingEv != null
    var isRecurring by remember(sheet) { mutableStateOf(editingRec != null || sheet.initialRecurring) }
    var title by remember(sheet) { mutableStateOf(editingRec?.title ?: editingEv?.second?.title ?: sheet.prefillTitle) }
    var sub by remember(sheet) { mutableStateOf(editingRec?.sub ?: editingEv?.second?.sub ?: sheet.prefillSub) }
    var dateIso by remember(sheet) {
        mutableStateOf(
            sheet.editingEventIso
                ?: with(DateUtils) { (sheet.prefillDate ?: ui.selectedDate).toIsoKey() }
        )
    }
    var time by remember(sheet) {
        mutableStateOf(
            editingEv?.second?.time
                ?: sheet.prefillTime
                ?: sheet.prefillSlots?.firstOrNull()?.time
                ?: "09:00"
        )
    }
    var type by remember(sheet) { mutableStateOf(editingRec?.type ?: editingEv?.first?.type ?: sheet.prefillType) }
    var milestone by remember(sheet) { mutableStateOf(editingEv?.first?.milestone ?: false) }
    var selectedSubject by remember(sheet) {
        mutableStateOf(
            ui.state.subjects.firstOrNull { s ->
                (editingEv?.second?.title ?: sheet.prefillTitle).contains(s.name, ignoreCase = true)
            }?.name
        )
    }
    var confirmDelete by remember(sheet) { mutableStateOf(false) }

    var category by remember(sheet) { mutableStateOf(editingRec?.category ?: "clase") }
    var modality by remember(sheet) { mutableStateOf(editingRec?.modality ?: "presencial") }
    var durationMode by remember(sheet) { mutableStateOf(editingRec?.durationMode ?: "forever") }
    var startDate by remember(sheet) {
        mutableStateOf(
            editingRec?.startDate ?: with(DateUtils) { (sheet.prefillDate ?: ui.selectedDate).toIsoKey() }
        )
    }
    var endDate by remember(sheet) { mutableStateOf(editingRec?.endDate.orEmpty()) }
    var slots by remember(sheet) {
        mutableStateOf(
            editingRec?.effectiveSlots()
                ?: sheet.prefillSlots
                ?: listOf(RecurringTimeSlot(DateUtils.weekdayIndex(sheet.prefillDate ?: ui.selectedDate), "09:00", "10:30"))
        )
    }

    val headerTitle = when {
        editingRec != null -> "EDITAR ACTIVIDAD"
        editingEv != null -> "EDITAR EVENTO"
        isRecurring -> "NUEVA ACTIVIDAD"
        else -> "NUEVO EVENTO"
    }

    SheetHeader(headerTitle) { repo.closeSheet() }

    if (!isEditing) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(P3Colors.GlassDark)
                .border(1.dp, Color(0x38FFFFFF)),
        ) {
            listOf(false to "Evento puntual", true to "Horario fijo").forEach { (rec, lbl) ->
                val active = isRecurring == rec
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .background(
                            when {
                                active && rec -> P3Colors.Magenta
                                active -> P3Colors.Cyan
                                else -> Color.Transparent
                            }
                        )
                        .clickable { isRecurring = rec }
                        .padding(vertical = 9.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        lbl.uppercase(),
                        color = when {
                            active && rec -> P3Colors.White
                            active -> P3Colors.Navy
                            else -> P3Colors.TextMuted
                        },
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Black,
                        fontStyle = FontStyle.Italic,
                    )
                }
            }
        }
    }

    P3Input(
        label = "TÍTULO",
        value = title,
        onChange = { title = it },
        placeholder = if (isRecurring) "Ej. Cálculo II / Turno de trabajo" else "Ej. Parcial de Álgebra",
    )

    if (!isRecurring) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            P3Input("FECHA", dateIso, { dateIso = it }, "2026-10-27", Modifier.weight(1.2f))
            P3Input("HORA", time, { time = it }, "09:00", Modifier.weight(0.8f))
        }
        P3Input("LUGAR", sub, { sub = it }, "Aula 204 o enlace")

        // Rule #3: Inline subject chips inside the same sheet (zero nested modal)
        if (ui.state.subjects.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                FieldLabel("MATERIA")
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    val chosen = selectedSubject
                    if (chosen != null) {
                        Row(
                            modifier = Modifier
                                .background(P3Colors.Cyan.copy(alpha = 0.16f))
                                .border(1.dp, P3Colors.Cyan.copy(alpha = 0.45f))
                                .padding(horizontal = 9.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(chosen, color = P3Colors.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Text(
                                "×",
                                color = P3Colors.Cyan,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Black,
                                modifier = Modifier.clickable { selectedSubject = null },
                            )
                        }
                    } else {
                        ui.state.subjects.take(4).forEach { s ->
                            Box(
                                modifier = Modifier
                                    .background(Color(0x10FFFFFF))
                                    .border(1.dp, Color(0x28FFFFFF))
                                    .clickable {
                                        selectedSubject = s.name
                                        if (title.isBlank()) title = s.name
                                        if (sub.isBlank() && s.prof.isNotBlank()) {
                                            sub = s.prof.split("·").getOrNull(1)?.trim() ?: s.prof
                                        }
                                        type = if (s.type == "magenta") "cyan" else s.type
                                    }
                                    .padding(horizontal = 9.dp, vertical = 5.dp),
                            ) {
                                Text("+ ${s.name}", color = P3Colors.TextMuted, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(
                checked = milestone,
                onCheckedChange = { milestone = it },
                colors = CheckboxDefaults.colors(checkedColor = P3Colors.Gold, checkmarkColor = P3Colors.Navy),
            )
            Text("Marcar como hito", color = P3Colors.White, fontSize = 12.5.sp)
        }
    } else {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                FieldLabel("TIPO")
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf("clase" to "Clase", "trabajo" to "Trabajo", "otro" to "Otro").forEach { (k, lbl) ->
                        ChipSelect(lbl, category == k, P3Colors.Cyan, Modifier.weight(1f)) { category = k }
                    }
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                FieldLabel("MODALIDAD")
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    ChipSelect("Pres.", modality == "presencial", P3Colors.Yellow, Modifier.weight(1f)) { modality = "presencial" }
                    ChipSelect("Virtual", modality == "virtual", P3Colors.Magenta, Modifier.weight(1f)) { modality = "virtual" }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FieldLabel("DÍAS Y HORARIOS")
            Box(
                modifier = Modifier
                    .border(1.dp, P3Colors.Cyan.copy(alpha = 0.55f))
                    .background(P3Colors.Cyan.copy(alpha = 0.12f))
                    .clickable {
                        val last = slots.lastOrNull()
                        val nextDay = ((last?.weekday ?: 0) + 2) % 7
                        slots = slots + RecurringTimeSlot(nextDay, last?.time ?: "09:00", last?.endTime ?: "10:30")
                    }
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            ) {
                Text("+ Otro horario", color = P3Colors.Cyan, fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold)
            }
        }

        slots.forEachIndexed { idx, slot ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .width(54.dp)
                        .background(Color(0x18FFFFFF))
                        .border(1.dp, P3Colors.Cyan.copy(alpha = 0.45f))
                        .clickable {
                            val nextWd = (slot.weekday + 1) % 7
                            slots = slots.mapIndexed { i, s -> if (i == idx) s.copy(weekday = nextWd) else s }
                        }
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(Defaults.WEEKDAYS_ABBR[slot.weekday], color = P3Colors.White, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                }
                OutlinedTextField(
                    value = slot.time,
                    onValueChange = { v -> slots = slots.mapIndexed { i, s -> if (i == idx) s.copy(time = v) else s } },
                    singleLine = true,
                    placeholder = { Text("08:00", color = P3Colors.TextDim, fontSize = 11.sp) },
                    colors = p3FieldColors(),
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = slot.endTime.orEmpty(),
                    onValueChange = { v -> slots = slots.mapIndexed { i, s -> if (i == idx) s.copy(endTime = v.ifBlank { null }) else s } },
                    singleLine = true,
                    placeholder = { Text("10:00", color = P3Colors.TextDim, fontSize = 11.sp) },
                    colors = p3FieldColors(),
                    modifier = Modifier.weight(1f),
                )
                if (slots.size > 1) {
                    Text(
                        "✕",
                        color = P3Colors.CrimsonSoft,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier
                            .clickable { slots = slots.filterIndexed { i, _ -> i != idx } }
                            .padding(6.dp),
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            FieldLabel("VIGENCIA")
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ChipSelect("Para siempre", durationMode == "forever", P3Colors.Cyan, Modifier.weight(1f)) { durationMode = "forever" }
                ChipSelect("Semestre", durationMode == "semester", P3Colors.Cyan, Modifier.weight(1f)) { durationMode = "semester" }
                ChipSelect("Fechas", durationMode == "range", P3Colors.Cyan, Modifier.weight(1f)) { durationMode = "range" }
            }
            if (durationMode == "range") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    P3Input("DESDE", startDate, { startDate = it }, "2026-10-27", Modifier.weight(1f))
                    P3Input("HASTA", endDate, { endDate = it }, "2027-01-31", Modifier.weight(1f))
                }
            }
        }

        P3Input("LUGAR", sub, { sub = it }, if (modality == "virtual") "Zoom · Virtual" else "Auditorio B / Oficina")
    }

    // Rule #3: Inline delete confirmation bar inside the same sheet (zero nested modal)
    if (confirmDelete) {
        InlineConfirmBar(
            prompt = if (isRecurring) "¿Eliminar del horario?" else "¿Eliminar este evento?",
            onCancel = { confirmDelete = false },
            onConfirm = {
                if (editingRec != null) {
                    repo.deleteRecurring(editingRec.id)
                    repo.closeSheet()
                } else if (sheet.editingEventIso != null && sheet.editingEventIdx != null) {
                    repo.deleteEvent(sheet.editingEventIso, sheet.editingEventIdx)
                }
            },
        )
    } else {
        val canSave = !isRecurring || slots.isNotEmpty()
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (isEditing) {
                DangerGhostButton("Eliminar") { confirmDelete = true }
            } else {
                Spacer(Modifier.width(1.dp))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Cancelar",
                    color = P3Colors.TextMuted,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable { repo.closeSheet() }.padding(12.dp),
                )
                Spacer(Modifier.width(4.dp))
                Box(
                    modifier = Modifier
                        .background(if (canSave) P3Colors.Cyan else Color(0x44FFFFFF), ChamferShape(6.dp))
                        .clickable(enabled = canSave) {
                            if (isRecurring) {
                                repo.saveRecurring(editingRec?.id, title, category, modality, slots, sub, type, durationMode, startDate, endDate)
                            } else {
                                repo.savePunctualEvent(title, dateIso, time, sub, type, milestone, sheet.editingEventIso, sheet.editingEventIdx)
                            }
                        }
                        .padding(horizontal = 18.dp, vertical = 10.dp),
                ) {
                    Text("Guardar", color = P3Colors.Navy, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

@Composable
private fun SubjectFormSheetContent(
    ui: P3UiState,
    sheet: ActiveSheet.SubjectForm,
    repo: CalendarRepository,
) {
    val existing = sheet.editIndex?.let { ui.state.subjects.getOrNull(it) }
    var code by remember(sheet) { mutableStateOf(existing?.code.orEmpty()) }
    var name by remember(sheet) { mutableStateOf(existing?.name.orEmpty()) }
    var prof by remember(sheet) { mutableStateOf(existing?.prof.orEmpty()) }
    var schedule by remember(sheet) { mutableStateOf(existing?.slots?.joinToString(", ").orEmpty()) }
    var progressStr by remember(sheet) { mutableStateOf((existing?.progress ?: 0).toString()) }
    var confirmDelete by remember(sheet) { mutableStateOf(false) }

    SheetHeader(if (existing != null) "EDITAR MATERIA" else "NUEVA MATERIA") { repo.closeSheet() }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        P3Input("CÓDIGO", code, { code = it }, "Ej. FIS-210", Modifier.weight(1.2f))
        P3Input("AVANCE (%)", progressStr, { progressStr = it }, "0", Modifier.weight(0.8f))
    }
    P3Input("NOMBRE", name, { name = it }, "Ej. Estadística Aplicada")
    P3Input("DOCENTE Y AULA", prof, { prof = it }, "Prof. Vega · Aula 301")
    P3Input("HORARIO", schedule, { schedule = it }, "Lun 10:00, Mié 10:00")

    if (confirmDelete && sheet.editIndex != null) {
        InlineConfirmBar(
            prompt = "¿Eliminar esta materia?",
            onCancel = { confirmDelete = false },
            onConfirm = { repo.deleteSubject(sheet.editIndex) },
        )
    } else {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (existing != null) {
                DangerGhostButton("Eliminar") { confirmDelete = true }
            } else {
                Spacer(Modifier.width(1.dp))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Cancelar",
                    color = P3Colors.TextMuted,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable { repo.closeSheet() }.padding(12.dp),
                )
                Box(
                    modifier = Modifier
                        .background(P3Colors.Cyan, ChamferShape(6.dp))
                        .clickable {
                            repo.saveSubject(
                                editIdx = sheet.editIndex,
                                code = code,
                                name = name,
                                prof = prof,
                                type = existing?.type ?: "cyan",
                                schedule = schedule,
                                progress = progressStr.toIntOrNull(),
                            )
                        }
                        .padding(horizontal = 18.dp, vertical = 10.dp),
                ) {
                    Text("Guardar", color = P3Colors.Navy, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

@Composable
private fun TaskFormSheetContent(
    ui: P3UiState,
    sheet: ActiveSheet.TaskForm,
    repo: CalendarRepository,
) {
    val task = ui.state.tasks.find { it.id == sheet.taskId } ?: return
    var title by remember(sheet) { mutableStateOf(task.title) }
    var subject by remember(sheet) { mutableStateOf(task.subject) }
    var due by remember(sheet) { mutableStateOf(task.due) }
    var urgent by remember(sheet) { mutableStateOf(task.urgent) }
    var confirmDelete by remember(sheet) { mutableStateOf(false) }

    SheetHeader("EDITAR TAREA") { repo.closeSheet() }
    P3Input("TAREA", title, { title = it }, "Título de la tarea")
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        P3Input("MATERIA", subject, { subject = it }, "Ej. Humanidades", Modifier.weight(1.1f))
        P3Input("ENTREGA", due, { due = it }, "Ej. 12 nov", Modifier.weight(0.9f))
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(
            checked = urgent,
            onCheckedChange = { urgent = it },
            colors = CheckboxDefaults.colors(checkedColor = P3Colors.CrimsonSoft, checkmarkColor = P3Colors.White),
        )
        Text("Marcar como urgente", color = P3Colors.White, fontSize = 12.5.sp)
    }

    if (confirmDelete) {
        InlineConfirmBar(
            prompt = "¿Eliminar esta tarea?",
            onCancel = { confirmDelete = false },
            onConfirm = { repo.deleteTask(task.id) },
        )
    } else {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DangerGhostButton("Eliminar") { confirmDelete = true }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Cancelar",
                    color = P3Colors.TextMuted,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable { repo.closeSheet() }.padding(12.dp),
                )
                Box(
                    modifier = Modifier
                        .background(P3Colors.Cyan, ChamferShape(6.dp))
                        .clickable { repo.updateTask(task.id, title, subject, due, urgent) }
                        .padding(horizontal = 18.dp, vertical = 10.dp),
                ) {
                    Text("Guardar", color = P3Colors.Navy, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

@Composable
private fun AccountSettingsSheetContent(
    ui: P3UiState,
    repo: CalendarRepository,
) {
    val context = LocalContext.current
    var semName by remember(ui.state.settings) { mutableStateOf(ui.state.settings.semesterName) }
    var semStart by remember(ui.state.settings) { mutableStateOf(ui.state.settings.semesterStart) }
    var totalWks by remember(ui.state.settings) { mutableStateOf(ui.state.settings.totalWeeks.toString()) }
    var useRealToday by remember(ui.state.settings) { mutableStateOf(ui.state.settings.useRealToday) }
    var magicEmail by remember { mutableStateOf("") }
    var magicMsg by remember { mutableStateOf("") }
    var confirmReset by remember { mutableStateOf(false) }
    var resetWord by remember { mutableStateOf("") }

    var notifGranted by remember(ui.activeSheet) {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                    android.content.pm.PackageManager.PERMISSION_GRANTED
            } else true
        )
    }
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        notifGranted = granted
    }
    val exactOk = remember(ui.activeSheet) { AlarmScheduler.canScheduleExact(context) }

    SheetHeader("CONFIGURACIÓN") { repo.closeSheet() }

    if (ui.session == null) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(P3Colors.White, ChamferShape(6.dp))
                .clickable {
                    val customTabs = CustomTabsIntent.Builder().build()
                    customTabs.launchUrl(context, Uri.parse(repo.googleAuthUrl()))
                }
                .padding(vertical = 11.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text("G  Continuar con Google", color = Color(0xFF0F172A), fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = magicEmail,
                onValueChange = { magicEmail = it },
                placeholder = { Text("tu@correo.com", color = P3Colors.TextDim, fontSize = 12.sp) },
                singleLine = true,
                colors = p3FieldColors(),
                modifier = Modifier.weight(1f),
            )
            Box(
                modifier = Modifier
                    .background(P3Colors.Cyan, ChamferShape(5.dp))
                    .clickable {
                        if (magicEmail.isNotBlank()) {
                            repo.requestMagicLink(magicEmail) { res ->
                                magicMsg = if (res.ok) (res.message ?: "Enlace enviado.") else (res.error ?: "Error al enviar")
                            }
                        }
                    }
                    .padding(horizontal = 12.dp, vertical = 14.dp),
            ) {
                Text("Enviar", color = P3Colors.Navy, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
            }
        }
        if (magicMsg.isNotBlank()) Text(magicMsg, color = P3Colors.Cyan, fontSize = 11.sp)
    } else {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0x10FFFFFF))
                .border(1.dp, Color(0x22FFFFFF))
                .padding(10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(ui.session.user.name, color = P3Colors.White, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                Text(ui.session.user.email, color = P3Colors.TextMuted, fontSize = 11.sp)
            }
            Text(
                "Cerrar sesión",
                color = P3Colors.CrimsonSoft,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.clickable { repo.logout() }.padding(6.dp),
            )
        }
    }

    Text(ui.syncText, color = if (ui.syncOk) P3Colors.Cyan else P3Colors.TextMuted, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)

    // Full-row clickable Android permission rows
    FieldLabel("PERMISOS")
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(P3Colors.GlassDark)
            .border(1.dp, Color(0x22FFFFFF)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notifGranted) {
                        notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
                .padding(horizontal = 12.dp, vertical = 11.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Notificaciones", color = P3Colors.White, fontSize = 12.5.sp)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    if (notifGranted) "Activado" else "Activar",
                    color = if (notifGranted) P3Colors.TextMuted else P3Colors.Yellow,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                )
                if (!notifGranted) {
                    Icon(Icons.Rounded.ChevronRight, null, tint = P3Colors.Yellow, modifier = Modifier.size(16.dp))
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0x1EFFFFFF)))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !exactOk) {
                        context.startActivity(
                            Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}"))
                        )
                    }
                }
                .padding(horizontal = 12.dp, vertical = 11.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Alarmas exactas", color = P3Colors.White, fontSize = 12.5.sp)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    if (exactOk) "Activado" else "Activar",
                    color = if (exactOk) P3Colors.TextMuted else P3Colors.Yellow,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                )
                if (!exactOk) {
                    Icon(Icons.Rounded.ChevronRight, null, tint = P3Colors.Yellow, modifier = Modifier.size(16.dp))
                }
            }
        }
    }

    P3Input("PERIODO", semName, { semName = it }, "Semestre 02")
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        P3Input("INICIO", semStart, { semStart = it }, "2026-09-28", Modifier.weight(1.2f))
        P3Input("SEMANAS", totalWks, { totalWks = it }, "18", Modifier.weight(0.8f))
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(
            checked = useRealToday,
            onCheckedChange = { useRealToday = it },
            colors = CheckboxDefaults.colors(checkedColor = P3Colors.Cyan, checkmarkColor = P3Colors.Navy),
        )
        Text("Usar fecha actual del equipo", color = P3Colors.White, fontSize = 12.5.sp)
    }

    val pendingUpdate = ui.availableUpdate
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(P3Colors.GlassDark)
            .border(1.dp, Color(0x22FFFFFF))
            .clickable {
                if (pendingUpdate != null) repo.openSheet(ActiveSheet.UpdateAvailable(pendingUpdate))
                else repo.checkForUpdates(manual = true)
            }
            .padding(horizontal = 12.dp, vertical = 11.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("Versión v${BuildConfig.VERSION_NAME}", color = P3Colors.White, fontSize = 12.5.sp)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = when {
                    ui.checkingUpdate -> "Buscando..."
                    pendingUpdate != null -> "Nueva v${pendingUpdate.version}"
                    else -> "Buscar actualización"
                },
                color = if (pendingUpdate != null) P3Colors.Yellow else P3Colors.Cyan,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
            )
            Icon(Icons.Rounded.ChevronRight, null, tint = P3Colors.TextMuted.copy(alpha = 0.65f), modifier = Modifier.size(16.dp))
        }
    }

    // Rule #3: Inline reset confirmation inside the same sheet (zero nested modal, no duplicate Cancelar)
    if (confirmReset) {
        val ready = resetWord.trim().equals("REINICIAR", ignoreCase = true)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(P3Colors.Crimson.copy(alpha = 0.14f))
                .border(1.dp, P3Colors.CrimsonSoft.copy(alpha = 0.45f))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                "Esto borrará todos tus eventos, horario, materias y pendientes. Escribe REINICIAR para confirmar.",
                color = Color(0xFFFFD0DA),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
            )
            OutlinedTextField(
                value = resetWord,
                onValueChange = { resetWord = it },
                singleLine = true,
                placeholder = { Text("REINICIAR", color = P3Colors.TextDim, fontSize = 12.sp) },
                colors = p3FieldColors(),
                modifier = Modifier.fillMaxWidth(),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "Cancelar",
                    color = P3Colors.TextMuted,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable {
                        confirmReset = false
                        resetWord = ""
                    }.padding(10.dp),
                )
                Spacer(Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .background(if (ready) P3Colors.Crimson else Color(0x44FFFFFF))
                        .clickable(enabled = ready) { repo.resetAllData() }
                        .padding(horizontal = 14.dp, vertical = 9.dp),
                ) {
                    Text("Reiniciar", color = P3Colors.White, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    } else {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DangerGhostButton("Reiniciar calendario") {
                resetWord = ""
                confirmReset = true
            }
            Box(
                modifier = Modifier
                    .background(P3Colors.Cyan, ChamferShape(6.dp))
                    .clickable { repo.saveSettings(semName, semStart, totalWks.toIntOrNull() ?: 18, useRealToday) }
                    .padding(horizontal = 18.dp, vertical = 10.dp),
            ) {
                Text("Guardar", color = P3Colors.Navy, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

@Composable
private fun UpdateSheetContent(
    sheet: ActiveSheet.UpdateAvailable,
    repo: CalendarRepository,
) {
    val context = LocalContext.current
    val upd = sheet.update
    SheetHeader("ACTUALIZACIÓN", P3Colors.Cyan) { repo.closeSheet() }
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("v${BuildConfig.VERSION_NAME}", color = P3Colors.TextMuted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        Text("→", color = P3Colors.Cyan, fontWeight = FontWeight.Black)
        Box(
            modifier = Modifier
                .background(P3Colors.Yellow.copy(alpha = 0.22f), SlantShape(4.dp))
                .border(1.dp, P3Colors.Yellow.copy(alpha = 0.5f), SlantShape(4.dp))
                .padding(horizontal = 8.dp, vertical = 3.dp),
        ) {
            Text("v${upd.version}", color = P3Colors.Yellow, fontSize = 11.sp, fontWeight = FontWeight.Black, fontStyle = FontStyle.Italic)
        }
    }
    if (upd.notes.isNotBlank()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(P3Colors.GlassDark)
                .border(1.dp, Color(0x22FFFFFF))
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text("NOVEDADES", color = P3Colors.Cyan, fontSize = 10.sp, fontWeight = FontWeight.Black, fontStyle = FontStyle.Italic)
            Text(
                text = upd.notes.take(1200),
                color = P3Colors.TextMuted,
                fontSize = 11.5.sp,
                lineHeight = 16.sp,
            )
        }
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("Más tarde", color = P3Colors.TextMuted, fontWeight = FontWeight.Bold, modifier = Modifier.clickable { repo.closeSheet() }.padding(10.dp))
        Box(
            modifier = Modifier
                .background(P3Colors.Cyan, ChamferShape(6.dp))
                .clickable {
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(upd.downloadUrl)))
                    }
                    repo.closeSheet()
                }
                .padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
            Text("Descargar APK", color = P3Colors.Navy, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold)
        }
    }
}

@Composable
private fun InlineConfirmBar(
    prompt: String,
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(P3Colors.Crimson.copy(alpha = 0.16f))
            .border(1.dp, P3Colors.CrimsonSoft.copy(alpha = 0.45f))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = prompt,
            color = Color(0xFFFFD0DA),
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f),
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "Cancelar",
                color = P3Colors.TextMuted,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.clickable(onClick = onCancel).padding(horizontal = 8.dp, vertical = 6.dp),
            )
            Box(
                modifier = Modifier
                    .background(P3Colors.Crimson)
                    .clickable(onClick = onConfirm)
                    .padding(horizontal = 12.dp, vertical = 7.dp),
            ) {
                Text("Eliminar", color = P3Colors.White, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

@Composable
private fun DangerGhostButton(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .background(P3Colors.Crimson.copy(alpha = 0.14f))
            .border(1.dp, P3Colors.CrimsonSoft.copy(alpha = 0.48f))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 9.dp),
    ) {
        Text(label, color = Color(0xFFFF8AA0), fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun SheetHeader(title: String, color: Color = P3Colors.White, onClose: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(title, color = color, fontSize = 20.sp, fontWeight = FontWeight.Black, fontStyle = FontStyle.Italic)
        Text("✕", color = P3Colors.White, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clickable(onClick = onClose).padding(6.dp))
    }
}

@Composable
private fun FieldLabel(text: String) {
    Text(text, color = P3Colors.Cyan, fontSize = 11.sp, fontWeight = FontWeight.Black, fontStyle = FontStyle.Italic, letterSpacing = 0.8.sp)
}

@Composable
private fun P3Input(label: String, value: String, onChange: (String) -> Unit, placeholder: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        FieldLabel(label)
        OutlinedTextField(
            value = value,
            onValueChange = onChange,
            singleLine = true,
            placeholder = { Text(placeholder, color = P3Colors.TextDim, fontSize = 12.sp) },
            colors = p3FieldColors(),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun p3FieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = P3Colors.White,
    unfocusedTextColor = P3Colors.White,
    focusedBorderColor = P3Colors.Cyan,
    unfocusedBorderColor = Color(0x553AF4FD),
)

@Composable
private fun ChipSelect(label: String, active: Boolean, activeBg: Color, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val textColor = if (active && activeBg == P3Colors.Magenta) P3Colors.White else if (active) P3Colors.Navy else P3Colors.TextMuted
    Box(
        modifier = modifier
            .background(if (active) activeBg else Color(0x14FFFFFF))
            .border(1.dp, if (active) activeBg else Color(0x383AF4FD))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = textColor, fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
    }
}
