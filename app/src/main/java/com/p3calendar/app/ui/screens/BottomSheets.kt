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
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.p3calendar.app.data.CalendarLayer
import com.p3calendar.app.data.CalendarRepository
import com.p3calendar.app.data.Defaults
import com.p3calendar.app.data.P3UiState
import com.p3calendar.app.data.RecurringTimeSlot
import com.p3calendar.app.notifications.AlarmScheduler
import com.p3calendar.app.ui.theme.ChamferShape
import com.p3calendar.app.ui.theme.P3Colors
import com.p3calendar.app.ui.theme.SlantShape
import com.p3calendar.app.util.DateUtils
import kotlinx.coroutines.delay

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
                is ActiveSheet.Manager -> ManagerSheetContent(ui, sheet, repo)
                is ActiveSheet.Detail -> DetailSheetContent(sheet, repo)
                is ActiveSheet.DeleteConfirm -> DeleteConfirmSheetContent(sheet, repo)
                is ActiveSheet.SubjectForm -> SubjectFormSheetContent(ui, sheet, repo)
                ActiveSheet.AccountSettings -> AccountSettingsSheetContent(ui, repo)
                ActiveSheet.ResetConfirm -> ResetConfirmSheetContent(repo)
                is ActiveSheet.UpdateAvailable -> UpdateSheetContent(sheet, repo)
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}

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
    var time by remember(sheet) { mutableStateOf(editingEv?.second?.time ?: sheet.prefillSlots?.firstOrNull()?.time ?: "09:00") }
    var type by remember(sheet) { mutableStateOf(editingRec?.type ?: editingEv?.first?.type ?: sheet.prefillType) }
    var milestone by remember(sheet) { mutableStateOf(editingEv?.first?.milestone ?: false) }

    var category by remember(sheet) { mutableStateOf(editingRec?.category ?: "clase") }
    var modality by remember(sheet) { mutableStateOf(editingRec?.modality ?: "presencial") }
    var durationMode by remember(sheet) { mutableStateOf(editingRec?.durationMode ?: "forever") }
    var startDate by remember(sheet) { mutableStateOf(editingRec?.startDate ?: with(DateUtils) { (sheet.prefillDate ?: ui.selectedDate).toIsoKey() }) }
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
            modifier = Modifier.fillMaxWidth().background(P3Colors.GlassDark).border(1.dp, Color(0x38FFFFFF))
        ) {
            listOf(false to "Evento puntual", true to "↻ Horario").forEach { (rec, lbl) ->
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
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black,
                        fontStyle = FontStyle.Italic,
                    )
                }
            }
        }
    }

    P3Input("TÍTULO", title, { title = it }, if (isRecurring) "Ej. Cálculo II / Turno de trabajo" else "Ej. Parcial de Álgebra")

    if (!isRecurring) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            P3Input("FECHA (YYYY-MM-DD)", dateIso, { dateIso = it }, "2026-10-27", Modifier.weight(1.2f))
            P3Input("HORA (HH:MM)", time, { time = it }, "09:00", Modifier.weight(0.8f))
        }
        P3Input("LUGAR / DETALLE (OPCIONAL)", sub, { sub = it }, "Ej. Aula 204 / Consultorio")
        ColorPickerRow(type) { type = it }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(
                checked = milestone,
                onCheckedChange = { milestone = it },
                colors = CheckboxDefaults.colors(checkedColor = P3Colors.Gold, checkmarkColor = P3Colors.Navy),
            )
            Text("Marcar como hito clave (anillo dorado)", color = P3Colors.White, fontSize = 12.sp)
        }
    } else {
        // Tipo & Modalidad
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

        // Días y horarios multi-franja
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FieldLabel("DÍAS Y HORARIOS")
            Box(
                modifier = Modifier
                    .border(1.dp, P3Colors.Cyan.copy(alpha = 0.6f))
                    .background(P3Colors.Cyan.copy(alpha = 0.14f))
                    .clickable {
                        val last = slots.lastOrNull()
                        val nextDay = ((last?.weekday ?: 0) + 2) % 7
                        slots = slots + RecurringTimeSlot(nextDay, last?.time ?: "09:00", last?.endTime ?: "10:30")
                    }
                    .padding(horizontal = 8.dp, vertical = 4.dp)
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

        // Vigencia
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
                    P3Input("HASTA (OPC.)", endDate, { endDate = it }, "2027-01-31", Modifier.weight(1f))
                }
            }
        }

        P3Input("AULA / ENLACE / LUGAR", sub, { sub = it }, if (modality == "virtual") "Zoom · Sala 2" else "Auditorio B / Oficina")
        ColorPickerRow(type) { type = it }
    }

    val canSave = !isRecurring || slots.isNotEmpty()
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (isEditing) {
            Box(
                modifier = Modifier
                    .background(P3Colors.Crimson.copy(alpha = 0.14f), SlantShape(5.dp))
                    .border(1.dp, P3Colors.CrimsonSoft.copy(alpha = 0.72f), SlantShape(5.dp))
                    .clickable {
                        if (editingRec != null) {
                            repo.deleteRecurring(editingRec.id)
                            repo.closeSheet()
                        } else if (sheet.editingEventIso != null && sheet.editingEventIdx != null) {
                            repo.requestDeleteEvent(sheet.editingEventIso, sheet.editingEventIdx)
                        }
                    }
                    .padding(horizontal = 14.dp, vertical = 9.dp)
            ) {
                Text("Eliminar", color = P3Colors.CrimsonSoft, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
            }
        } else {
            Spacer(Modifier.width(1.dp))
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Cancelar", color = P3Colors.TextMuted, fontWeight = FontWeight.Bold, modifier = Modifier.clickable { repo.closeSheet() }.padding(12.dp))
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
                    .padding(horizontal = 18.dp, vertical = 10.dp)
            ) {
                Text(if (isRecurring) "Guardar horario" else "Guardar evento", color = P3Colors.Navy, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

@Composable
private fun ManagerSheetContent(
    ui: P3UiState,
    sheet: ActiveSheet.Manager,
    repo: CalendarRepository,
) {
    val focusDate = sheet.focusDate
    var scope by remember(sheet) { mutableStateOf(if (focusDate != null) "day" else "all") }
    var query by remember { mutableStateOf("") }

    val title = if (focusDate != null && scope == "day") {
        "EDITAR ${DateUtils.formatShortDate(focusDate).uppercase()}"
    } else if (scope == "recurring") "HORARIO" else "EDITAR EVENTOS"

    SheetHeader(title) { repo.closeSheet() }

    Row(
        modifier = Modifier.fillMaxWidth().background(P3Colors.GlassDark).border(1.dp, Color(0x38FFFFFF))
    ) {
        if (focusDate != null) {
            ChipTab("Día ${focusDate.dayOfMonth}", scope == "day", P3Colors.Cyan, Modifier.weight(1f)) { scope = "day" }
        }
        ChipTab("Eventos", scope == "all", P3Colors.Cyan, Modifier.weight(1f)) { scope = "all" }
        ChipTab("Horario (${ui.state.recurring.size})", scope == "recurring", P3Colors.Magenta, Modifier.weight(1f)) { scope = "recurring" }
    }

    OutlinedTextField(
        value = query,
        onValueChange = { query = it },
        singleLine = true,
        placeholder = { Text("Buscar por título, aula o día...", color = P3Colors.TextDim, fontSize = 12.sp) },
        colors = p3FieldColors(),
        modifier = Modifier.fillMaxWidth(),
    )

    val q = query.trim().lowercase()
    when (scope) {
        "day" -> {
            val rows = if (focusDate != null) repo.resolveEntriesForDate(focusDate, CalendarLayer.ALL) else emptyList()
            rows.filter { q.isBlank() || it.title.lowercase().contains(q) || it.sub.lowercase().contains(q) }.forEach { entry ->
                Row(
                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min).background(Color(0xD8040E3A)).padding(end = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(Modifier.width(3.5.dp).fillMaxHeight().background(P3Colors.accent(entry.type)))
                    Column(modifier = Modifier.weight(1f).padding(vertical = 10.dp)) {
                        Text("${entry.time} · ${entry.title}", color = P3Colors.White, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold)
                        Text(entry.sub, color = P3Colors.TextMuted, fontSize = 10.5.sp)
                    }
                    Text(
                        "✎",
                        color = P3Colors.Cyan,
                        modifier = Modifier.clickable {
                            if (entry.isRecurring && entry.recurringId != null) {
                                repo.openSheet(ActiveSheet.EventForm(editingRecurringId = entry.recurringId, initialRecurring = true))
                            } else if (entry.eventIso != null && entry.eventIdx != null) {
                                repo.openSheet(ActiveSheet.EventForm(editingEventIso = entry.eventIso, editingEventIdx = entry.eventIdx))
                            }
                        }.padding(6.dp),
                    )
                    Text(
                        "✕",
                        color = P3Colors.CrimsonSoft,
                        modifier = Modifier.clickable {
                            if (entry.isRecurring && entry.recurringId != null) {
                                repo.deleteRecurring(entry.recurringId)
                            } else if (entry.eventIso != null && entry.eventIdx != null) {
                                repo.requestDeleteEvent(entry.eventIso, entry.eventIdx)
                            }
                        }.padding(6.dp),
                    )
                }
            }
        }
        "recurring" -> {
            ui.state.recurring.filter { q.isBlank() || it.title.lowercase().contains(q) || it.sub.lowercase().contains(q) }.forEach { rec ->
                val durLabel = DateUtils.formatDurationLabel(rec.durationMode, rec.startDate, rec.endDate)
                Row(
                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min).background(Color(0xD8040E3A)).padding(end = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(Modifier.width(3.5.dp).fillMaxHeight().background(P3Colors.accent(rec.type)))
                    Column(modifier = Modifier.weight(1f).padding(vertical = 10.dp)) {
                        Text(rec.title, color = P3Colors.White, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                        Text("${rec.effectiveSlots().joinToString(" · ") { "${Defaults.WEEKDAYS_ABBR[it.weekday]} ${it.time}" }}  ($durLabel)", color = P3Colors.TextMuted, fontSize = 10.sp)
                    }
                    Text("✎", color = P3Colors.Cyan, modifier = Modifier.clickable { repo.openSheet(ActiveSheet.EventForm(editingRecurringId = rec.id, initialRecurring = true)) }.padding(6.dp))
                    Text("✕", color = P3Colors.CrimsonSoft, modifier = Modifier.clickable { repo.deleteRecurring(rec.id) }.padding(6.dp))
                }
            }
        }
        else -> {
            ui.state.events.entries.sortedBy { it.key }.forEach { (iso, ev) ->
                ev.agenda.forEachIndexed { idx, item ->
                    if (q.isNotBlank() && !item.title.lowercase().contains(q) && !item.sub.lowercase().contains(q)) return@forEachIndexed
                    Row(
                        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min).background(Color(0xD8040E3A)).padding(end = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(Modifier.width(3.5.dp).fillMaxHeight().background(P3Colors.accent(ev.type)))
                        Column(modifier = Modifier.weight(1f).padding(vertical = 10.dp)) {
                            Text("$iso · ${item.time} · ${item.title}", color = P3Colors.White, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                            Text(item.sub, color = P3Colors.TextMuted, fontSize = 10.5.sp)
                        }
                        Text("✎", color = P3Colors.Cyan, modifier = Modifier.clickable { repo.openSheet(ActiveSheet.EventForm(editingEventIso = iso, editingEventIdx = idx)) }.padding(6.dp))
                        Text("✕", color = P3Colors.CrimsonSoft, modifier = Modifier.clickable { repo.requestDeleteEvent(iso, idx) }.padding(6.dp))
                    }
                }
            }
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .background(P3Colors.Cyan, ChamferShape(6.dp))
                .clickable {
                    repo.openSheet(
                        ActiveSheet.EventForm(
                            initialRecurring = scope == "recurring",
                            prefillDate = focusDate ?: ui.selectedDate,
                        )
                    )
                }
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Text("+ Agregar actividad", color = P3Colors.Navy, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
        }
        Text("Cerrar", color = P3Colors.TextMuted, fontWeight = FontWeight.Bold, modifier = Modifier.clickable { repo.closeSheet() }.padding(10.dp))
    }
}

@Composable
private fun DetailSheetContent(
    sheet: ActiveSheet.Detail,
    repo: CalendarRepository,
) {
    val e = sheet.entry
    val accent = P3Colors.accent(e.type)
    SheetHeader("DETALLE DE ACTIVIDAD") { repo.closeSheet() }

    Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
        Box(modifier = Modifier.width(4.dp).fillMaxHeight().background(accent))
        Column(modifier = Modifier.weight(1f).padding(start = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                val badge = if (e.isRecurring) {
                    if (e.modality == "virtual") "HORARIO · VIRTUAL" else "HORARIO · PRESENCIAL"
                } else "EVENTO PUNTUAL"
                Box(modifier = Modifier.background(if (e.modality == "virtual") P3Colors.Magenta.copy(alpha = 0.25f) else P3Colors.Yellow.copy(alpha = 0.2f)).padding(horizontal = 8.dp, vertical = 3.dp)) {
                    Text(badge, color = if (e.modality == "virtual") Color(0xFFFFB0EF) else P3Colors.Yellow, fontSize = 9.5.sp, fontWeight = FontWeight.ExtraBold)
                }
                if (e.isRecurring) {
                    Box(modifier = Modifier.background(Color(0x1CFFFFFF)).padding(horizontal = 8.dp, vertical = 3.dp)) {
                        Text(DateUtils.formatDurationLabel(e.durationMode ?: "forever", e.startDate, e.endDate), color = P3Colors.White, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Text(e.title, color = P3Colors.White, fontSize = 20.sp, fontWeight = FontWeight.Black)
            Column(
                modifier = Modifier.fillMaxWidth().background(P3Colors.GlassDark).border(1.dp, Color(0x28FFFFFF)).padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                DetailRow("DÍA", "${Defaults.WEEKDAYS_FULL[DateUtils.weekdayIndex(sheet.date)]} ${DateUtils.formatShortDate(sheet.date).uppercase()}")
                DetailRow("HORARIO", if (!e.endTime.isNullOrBlank()) "${e.time}–${e.endTime}" else e.time, P3Colors.Cyan)
                if (e.sub.isNotBlank()) DetailRow("LUGAR / DETALLE", e.sub)
            }
        }
    }

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text("Cerrar", color = P3Colors.TextMuted, fontWeight = FontWeight.Bold, modifier = Modifier.clickable { repo.closeSheet() }.padding(10.dp))
        Box(
            modifier = Modifier
                .background(P3Colors.Yellow, SlantShape(6.dp))
                .clickable {
                    if (e.isRecurring && e.recurringId != null) {
                        repo.openSheet(ActiveSheet.EventForm(editingRecurringId = e.recurringId, initialRecurring = true))
                    } else if (e.eventIso != null && e.eventIdx != null) {
                        repo.openSheet(ActiveSheet.EventForm(editingEventIso = e.eventIso, editingEventIdx = e.eventIdx))
                    }
                }
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Text("✎ Editar", color = P3Colors.Navy, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold)
        }
    }
}

@Composable
private fun DeleteConfirmSheetContent(
    sheet: ActiveSheet.DeleteConfirm,
    repo: CalendarRepository,
) {
    var remainingMs by remember(sheet.target) { mutableIntStateOf(1500) }
    LaunchedEffect(sheet.target) {
        while (remainingMs > 0) {
            delay(50L)
            remainingMs = (remainingMs - 50).coerceAtLeast(0)
        }
    }
    val locked = remainingMs > 0
    val pct = ((1500 - remainingMs) / 1500f).coerceIn(0f, 1f)

    SheetHeader("¿ESTÁS SEGURO?", P3Colors.CrimsonSoft) { repo.closeSheet() }
    Text("Esta acción eliminará el siguiente evento:", color = P3Colors.TextMuted, fontSize = 12.5.sp)
    Column(modifier = Modifier.fillMaxWidth().background(P3Colors.Crimson.copy(alpha = 0.16f)).padding(12.dp)) {
        Text(sheet.target.title, color = P3Colors.White, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
        Text("${sheet.target.dateLabel} · ${sheet.target.time}", color = Color(0xFFFFD6E0), fontSize = 11.5.sp)
    }

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text("Cancelar", color = P3Colors.TextMuted, fontWeight = FontWeight.Bold, modifier = Modifier.clickable { repo.closeSheet() }.padding(10.dp))
        Box(
            modifier = Modifier
                .width(142.dp)
                .height(40.dp)
                .background(Color(0xFF8F0D2B), SlantShape(6.dp))
                .clickable(enabled = !locked) { repo.confirmDeleteEvent(sheet.target) },
            contentAlignment = Alignment.Center,
        ) {
            Box(modifier = Modifier.align(Alignment.CenterStart).fillMaxWidth(pct).height(40.dp).background(P3Colors.Crimson))
            Text(
                if (locked) "Espera ${"%.1f".format(remainingMs / 1000f)}s..." else "Sí, eliminar",
                color = P3Colors.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
            )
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
    var type by remember(sheet) { mutableStateOf(existing?.type ?: "cyan") }

    SheetHeader(if (existing != null) "EDITAR MATERIA" else "NUEVA MATERIA") { repo.closeSheet() }
    P3Input("CÓDIGO", code, { code = it }, "Ej. FIS-210")
    P3Input("NOMBRE", name, { name = it }, "Ej. Estadística Aplicada")
    P3Input("DOCENTE Y AULA", prof, { prof = it }, "Ej. Prof. Vega · Aula 301")
    P3Input("HORARIO", schedule, { schedule = it }, "Ej. LUN 10:00, MIÉ 10:00")
    ColorPickerRow(type) { type = it }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
        Text("Cancelar", color = P3Colors.TextMuted, fontWeight = FontWeight.Bold, modifier = Modifier.clickable { repo.closeSheet() }.padding(12.dp))
        Box(
            modifier = Modifier
                .background(P3Colors.Cyan, ChamferShape(6.dp))
                .clickable { repo.saveSubject(sheet.editIndex, code, name, prof, type, schedule) }
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Text("Guardar materia", color = P3Colors.Navy, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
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

    var notifGranted by remember(ui.activeSheet) {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == android.content.pm.PackageManager.PERMISSION_GRANTED
            } else true
        )
    }
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        notifGranted = granted
    }
    val exactOk = remember(ui.activeSheet) { AlarmScheduler.canScheduleExact(context) }

    SheetHeader("CUENTA Y AJUSTES") { repo.closeSheet() }

    if (ui.session == null) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(P3Colors.White)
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
                                magicMsg = if (res.ok) (res.message ?: "Te enviamos el enlace a tu correo.") else (res.error ?: "Error al enviar")
                            }
                        }
                    }
                    .padding(horizontal = 12.dp, vertical = 14.dp)
            ) {
                Text("Enviar", color = P3Colors.Navy, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
            }
        }
        if (magicMsg.isNotBlank()) Text(magicMsg, color = P3Colors.Cyan, fontSize = 11.sp)
    } else {
        Row(
            modifier = Modifier.fillMaxWidth().background(P3Colors.GlassDark).padding(10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(ui.session.user.name, color = P3Colors.White, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                Text(ui.session.user.email, color = P3Colors.TextMuted, fontSize = 11.sp)
            }
            Text("Salir", color = P3Colors.CrimsonSoft, fontWeight = FontWeight.ExtraBold, modifier = Modifier.clickable { repo.logout() }.padding(6.dp))
        }
    }

    Text(ui.syncText, color = if (ui.syncOk) P3Colors.Cyan else P3Colors.TextMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold)

    // Android notification permissions
    FieldLabel("PERMISOS ANDROID")
    Row(
        modifier = Modifier.fillMaxWidth().background(P3Colors.GlassDark).clickable {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notifGranted) {
                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }.padding(10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text("Notificaciones", color = P3Colors.White, fontSize = 12.sp)
        Text(if (notifGranted) "Activado ✓" else "Activar →", color = if (notifGranted) P3Colors.Cyan else P3Colors.Yellow, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
    }
    Row(
        modifier = Modifier.fillMaxWidth().background(P3Colors.GlassDark).clickable {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !exactOk) {
                context.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}")))
            }
        }.padding(10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text("Alarmas exactas (app cerrada)", color = P3Colors.White, fontSize = 12.sp)
        Text(if (exactOk) "Activado ✓" else "Activar →", color = if (exactOk) P3Colors.Cyan else P3Colors.Yellow, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
    }

    // Semester config
    P3Input("NOMBRE DEL PERIODO", semName, { semName = it }, "Semestre 02")
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        P3Input("INICIO (LUNES S1)", semStart, { semStart = it }, "2026-09-28", Modifier.weight(1.2f))
        P3Input("SEMANAS", totalWks, { totalWks = it }, "18", Modifier.weight(0.8f))
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked = useRealToday, onCheckedChange = { useRealToday = it }, colors = CheckboxDefaults.colors(checkedColor = P3Colors.Cyan, checkmarkColor = P3Colors.Navy))
        Text("Usar la fecha real de hoy", color = P3Colors.White, fontSize = 12.sp)
    }

    // Version & updates
    val pendingUpdate = ui.availableUpdate
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(P3Colors.GlassDark)
            .clickable {
                if (pendingUpdate != null) repo.openSheet(ActiveSheet.UpdateAvailable(pendingUpdate))
                else repo.checkForUpdates(manual = true)
            }
            .padding(10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("Versión v${BuildConfig.VERSION_NAME}", color = P3Colors.White, fontSize = 12.sp)
        Text(
            text = when {
                ui.checkingUpdate -> "Buscando..."
                pendingUpdate != null -> "Nueva v${pendingUpdate.version} →"
                else -> "Buscar actualizaciones"
            },
            color = if (pendingUpdate != null) P3Colors.Yellow else P3Colors.Cyan,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.ExtraBold,
        )
    }

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
        Text("Reiniciar todo", color = P3Colors.CrimsonSoft, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clickable { repo.openSheet(ActiveSheet.ResetConfirm) }.padding(6.dp))
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(P3Colors.Cyan, ChamferShape(6.dp))
            .clickable { repo.saveSettings(semName, semStart, totalWks.toIntOrNull() ?: 18, useRealToday) }
            .padding(vertical = 11.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text("Guardar cambios", color = P3Colors.Navy, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold)
    }
}

@Composable
private fun ResetConfirmSheetContent(repo: CalendarRepository) {
    var confirmWord by remember { mutableStateOf("") }
    val ready = confirmWord.trim().equals("REINICIAR", ignoreCase = true)

    SheetHeader("REINICIAR CALENDARIO", P3Colors.CrimsonSoft) { repo.closeSheet() }
    Text("Se eliminarán todos tus eventos, horario, materias y pendientes. Escribe REINICIAR para confirmar.", color = P3Colors.TextMuted, fontSize = 12.sp)
    P3Input("CONFIRMACIÓN", confirmWord, { confirmWord = it }, "REINICIAR")
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
        Text("Cancelar", color = P3Colors.TextMuted, fontWeight = FontWeight.Bold, modifier = Modifier.clickable { repo.closeSheet() }.padding(12.dp))
        Box(
            modifier = Modifier
                .background(if (ready) P3Colors.Crimson else Color(0x44FFFFFF), SlantShape(6.dp))
                .clickable(enabled = ready) { repo.resetAllData() }
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Text("Confirmar reinicio", color = P3Colors.White, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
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
        Box(
            modifier = Modifier
                .background(Color(0x28FFFFFF), SlantShape(4.dp))
                .padding(horizontal = 8.dp, vertical = 3.dp)
        ) {
            Text("v${BuildConfig.VERSION_NAME}", color = P3Colors.TextMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
        Text("→", color = P3Colors.Cyan, fontWeight = FontWeight.Black)
        Box(
            modifier = Modifier
                .background(P3Colors.Yellow, SlantShape(4.dp))
                .padding(horizontal = 8.dp, vertical = 3.dp)
        ) {
            Text("v${upd.version}", color = P3Colors.Navy, fontSize = 11.sp, fontWeight = FontWeight.Black, fontStyle = FontStyle.Italic)
        }
    }
    if (upd.notes.isNotBlank()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(P3Colors.GlassDark)
                .border(1.dp, P3Colors.Cyan.copy(alpha = 0.35f))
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
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Text("Descargar APK", color = P3Colors.Navy, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold)
        }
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

@Composable
private fun ChipTab(label: String, active: Boolean, activeBg: Color, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val textColor = if (active && activeBg == P3Colors.Magenta) P3Colors.White else if (active) P3Colors.Navy else P3Colors.TextMuted
    Box(
        modifier = modifier
            .background(if (active) activeBg else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label.uppercase(), color = textColor, fontSize = 10.5.sp, fontWeight = FontWeight.Black, fontStyle = FontStyle.Italic)
    }
}

@Composable
private fun ColorPickerRow(selected: String, onSelect: (String) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        FieldLabel("COLOR")
        listOf("cyan", "amber", "crimson", "royal").forEach { key ->
            val col = P3Colors.accent(key)
            Box(
                modifier = Modifier
                    .width(34.dp)
                    .height(22.dp)
                    .background(col, SlantShape(4.dp))
                    .then(if (selected == key) Modifier.border(2.dp, P3Colors.White, SlantShape(4.dp)) else Modifier)
                    .clickable { onSelect(key) }
            )
        }
    }
}

@Composable
private fun DetailRow(k: String, v: String, valueColor: Color = P3Colors.White) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(k, color = P3Colors.Cyan, fontSize = 11.sp, fontWeight = FontWeight.Black, fontStyle = FontStyle.Italic)
        Text(v, color = valueColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}
