// Creado: 2026-12-19 00:27
package com.p3calendar.app.data

import android.content.Context
import com.p3calendar.app.BuildConfig
import com.p3calendar.app.notifications.AlarmScheduler
import com.p3calendar.app.util.DateUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.util.UUID

sealed interface ActiveSheet {
    data class EventForm(
        val editingEventIso: String? = null,
        val editingEventIdx: Int? = null,
        val editingRecurringId: String? = null,
        val initialRecurring: Boolean = false,
        val prefillDate: LocalDate? = null,
        val prefillTime: String? = null,
        val prefillTitle: String = "",
        val prefillSub: String = "",
        val prefillType: String = "cyan",
        val prefillSlots: List<RecurringTimeSlot>? = null,
    ) : ActiveSheet

    data class SubjectForm(val editIndex: Int? = null) : ActiveSheet
    data class TaskForm(val taskId: String) : ActiveSheet
    data object AccountSettings : ActiveSheet
    data class UpdateAvailable(val update: AvailableUpdate) : ActiveSheet
}

data class P3UiState(
    val loaded: Boolean = false,
    val tab: NavTab = NavTab.CALENDAR,
    val calLayer: CalendarLayer = CalendarLayer.EVENTS,
    val calMode: CalendarViewMode = CalendarViewMode.MONTH,
    val taskFilter: TaskFilter = TaskFilter.ALL,
    val sched7d: Boolean = false,
    val currentYear: Int = LocalDate.now().year,
    val currentMonth: Int = LocalDate.now().monthValue,
    val selectedDate: LocalDate = LocalDate.now(),
    val state: CalendarStatePayload = CalendarStatePayload(
        settings = Defaults.DEFAULT_SETTINGS,
    ),
    val session: AuthSession? = null,
    val syncText: String = "Modo invitado · Guardado local",
    val syncOk: Boolean = false,
    val activeSheet: ActiveSheet? = null,
    val toasts: List<ToastNotice> = emptyList(),
    val availableUpdate: AvailableUpdate? = null,
    val checkingUpdate: Boolean = false,
) {
    val today: LocalDate
        get() = if (state.settings.useRealToday) LocalDate.now() else LocalDate.of(2026, 10, 27)
}

class CalendarRepository(private val appContext: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val localStore = LocalStore(appContext)
    private val api = ApiClient()
    private var pushJob: Job? = null
    private val firedToastKeys = mutableSetOf<String>()

    private val _ui = MutableStateFlow(P3UiState())
    val ui: StateFlow<P3UiState> = _ui.asStateFlow()

    init {
        scope.launch {
            val savedState = localStore.loadState()
            val savedSession = localStore.loadSession()
            val initialPayload = savedState ?: CalendarStatePayload(
                settings = Defaults.DEFAULT_SETTINGS,
            )
            val today = if (initialPayload.settings.useRealToday) LocalDate.now() else LocalDate.of(2026, 10, 27)
            _ui.update {
                it.copy(
                    loaded = true,
                    state = initialPayload,
                    session = savedSession,
                    currentYear = today.year,
                    currentMonth = today.monthValue,
                    selectedDate = today,
                    syncText = if (savedSession != null) "Conectando..." else "Modo invitado · Guardado local",
                )
            }
            AlarmScheduler.rescheduleAll(appContext, initialPayload)
            if (savedSession != null) {
                syncPull()
            }
            checkForUpdates(manual = false)
        }
        startForegroundReminderLoop()
    }

    private fun startForegroundReminderLoop() {
        scope.launch {
            delay(1_500L)
            while (true) {
                checkForegroundReminders()
                delay(20_000L)
            }
        }
    }

    private fun checkForegroundReminders() {
        val snap = _ui.value
        if (!snap.loaded) return
        val today = snap.today
        val now = LocalTime.now()
        val nowMin = now.hour * 60 + now.minute
        val iso = with(DateUtils) { today.toIsoKey() }
        val wd = DateUtils.weekdayIndex(today)

        // 1) Eventos puntuales -> 1 hora antes y al iniciar (0 min)
        val punctualThresholds = listOf(60, 0)
        snap.state.events[iso]?.agenda?.forEachIndexed { idx, item ->
            val diff = DateUtils.parseMinutes(item.time) - nowMin
            if (diff in punctualThresholds) {
                val key = "ev|$iso|$idx|${item.time}|$diff"
                if (firedToastKeys.add(key)) {
                    val label = if (diff == 0) "Ahora" else "En 1 h"
                    val accent = if (diff == 0) "magenta" else "cyan"
                    val subtitle = listOf(item.time, item.sub).filter { it.isNotBlank() }.joinToString(" · ")
                    pushToast(ToastNotice(key, item.title, subtitle, label, accent))
                }
            }
        }

        // 2) Horario recurrente -> presencial (60, 30, 0) | virtual (60, 10, 0)
        snap.state.recurring
            .filter { DateUtils.isRecurringActiveOnDate(it, today, snap.state.settings) }
            .forEach { rec ->
                val isVirtual = rec.modality == "virtual"
                val thresholds = if (isVirtual) listOf(60, 10, 0) else listOf(60, 30, 0)
                rec.effectiveSlots().filter { it.weekday == wd }.forEach { slot ->
                    val diff = DateUtils.parseMinutes(slot.time) - nowMin
                    if (diff in thresholds) {
                        val key = "rec|${rec.id}|$iso|${slot.time}|$diff"
                        if (firedToastKeys.add(key)) {
                            val label = when (diff) {
                                0 -> "Ahora"
                                60 -> "En 1 h"
                                else -> "En $diff min"
                            }
                            val accent = when {
                                diff <= 0 -> "magenta"
                                diff <= 10 -> "crimson"
                                diff <= 30 -> "amber"
                                else -> "cyan"
                            }
                            val range = if (!slot.endTime.isNullOrBlank()) "${slot.time}–${slot.endTime}" else slot.time
                            val subtitle = listOf(range, rec.sub).filter { it.isNotBlank() }.joinToString(" · ")
                            pushToast(ToastNotice(key, rec.title, subtitle, label, accent))
                        }
                    }
                }
            }
    }

    fun pushToast(notice: ToastNotice) {
        _ui.update { it.copy(toasts = (listOf(notice) + it.toasts.filterNot { t -> t.id == notice.id }).take(3)) }
        scope.launch {
            delay(10_000L)
            dismissToast(notice.id)
        }
    }

    fun dismissToast(id: String) {
        _ui.update { it.copy(toasts = it.toasts.filterNot { t -> t.id == id }) }
    }

    private fun persistAndSync(transform: (CalendarStatePayload) -> CalendarStatePayload) {
        val next = transform(_ui.value.state)
        _ui.update { it.copy(state = next) }
        scope.launch {
            localStore.saveState(next)
            AlarmScheduler.rescheduleAll(appContext, next)
        }
        val session = _ui.value.session ?: return
        pushJob?.cancel()
        pushJob = scope.launch {
            delay(320L)
            val code = api.pushState(session.token, next)
            when (code) {
                200 -> _ui.update { it.copy(syncText = "Sincronizado en la nube", syncOk = true) }
                401 -> {
                    localStore.saveSession(null)
                    _ui.update { it.copy(session = null, syncText = "Sesión expirada · Inicia sesión", syncOk = false) }
                }
                else -> _ui.update { it.copy(syncText = "Sin conexión · Guardado local", syncOk = false) }
            }
        }
    }

    fun googleAuthUrl(): String = api.googleAuthUrl()

    fun requestMagicLink(email: String, onResult: (AuthResponse) -> Unit) {
        scope.launch { onResult(api.requestMagicLink(email.trim())) }
    }

    fun handleAuthDeepLink(uriString: String) {
        val uri = runCatching { android.net.Uri.parse(uriString) }.getOrNull() ?: return
        if (uri.scheme != "p3calendar" || uri.host != "auth") return
        val path = uri.path.orEmpty()
        if (path.isNotEmpty() && path != "/callback") return

        val magicToken = uri.getQueryParameter("magic_token")
        val fragment = uri.fragment.orEmpty()
        val authError = Regex("auth_error=([^&]+)").find(fragment)?.groupValues?.getOrNull(1)
            ?.let { runCatching { java.net.URLDecoder.decode(it, "UTF-8") }.getOrNull() }
        if (!authError.isNullOrBlank()) {
            pushToast(ToastNotice("auth-err", "No se pudo iniciar sesión", authError, "Aviso", "crimson"))
            return
        }
        val authToken = Regex("auth_token=([^&]+)").find(fragment)?.groupValues?.getOrNull(1)
            ?.let { runCatching { java.net.URLDecoder.decode(it, "UTF-8") }.getOrNull() }

        scope.launch {
            val res = when {
                !magicToken.isNullOrBlank() -> api.verifyMagicLink(magicToken)
                !authToken.isNullOrBlank() -> {
                    val me = api.fetchMe(authToken)
                    if (me.ok && me.user != null) AuthResponse(ok = true, token = authToken, user = me.user) else me
                }
                else -> return@launch
            }
            val token = res.token
            val user = res.user
            if (res.ok && !token.isNullOrBlank() && user != null) {
                val session = AuthSession(token, user)
                localStore.saveSession(session)
                _ui.update { it.copy(session = session, syncText = "Sincronizando...", activeSheet = null) }
                syncPull()
            } else {
                pushToast(ToastNotice("auth-err", "No se pudo iniciar sesión", res.error ?: "Intenta nuevamente", "Aviso", "crimson"))
            }
        }
    }

    fun syncPull() {
        val session = _ui.value.session ?: return
        scope.launch {
            val (code, remote) = api.pullState(session.token)
            if (code == 401) {
                localStore.saveSession(null)
                _ui.update { it.copy(session = null, syncText = "Sesión expirada · Inicia sesión", syncOk = false) }
                return@launch
            }
            if (remote == null || !remote.initialized) {
                if (code == 200) {
                    _ui.update { it.copy(syncText = "Conectado · Cuenta lista", syncOk = true) }
                } else {
                    _ui.update { it.copy(syncText = "Sin conexión · Guardado local", syncOk = false) }
                }
                return@launch
            }
            val merged = _ui.value.state.copy(
                events = remote.events ?: _ui.value.state.events,
                recurring = remote.recurring ?: _ui.value.state.recurring,
                subjects = remote.subjects ?: _ui.value.state.subjects,
                tasks = remote.tasks ?: _ui.value.state.tasks,
                settings = remote.settings ?: _ui.value.state.settings,
            )
            localStore.saveState(merged)
            AlarmScheduler.rescheduleAll(appContext, merged)
            _ui.update { it.copy(state = merged, syncText = "Sincronizado en la nube", syncOk = true) }
        }
    }

    fun logout() {
        scope.launch {
            localStore.saveSession(null)
            _ui.update { it.copy(session = null, syncText = "Modo invitado · Guardado local", syncOk = false, activeSheet = null) }
        }
    }

    // Navigation & View state
    fun switchTab(tab: NavTab) = _ui.update {
        it.copy(
            tab = tab,
            calLayer = if (tab == NavTab.CALENDAR) CalendarLayer.EVENTS else it.calLayer,
        )
    }
    fun setCalLayer(layer: CalendarLayer) = _ui.update { it.copy(calLayer = layer) }
    fun setCalMode(mode: CalendarViewMode) = _ui.update { it.copy(calMode = mode) }
    fun setTaskFilter(filter: TaskFilter) = _ui.update { it.copy(taskFilter = filter) }
    fun setSched7d(enabled: Boolean) = _ui.update { it.copy(sched7d = enabled) }
    fun openSheet(sheet: ActiveSheet) = _ui.update { it.copy(activeSheet = sheet) }
    fun closeSheet() = _ui.update { it.copy(activeSheet = null) }

    fun selectDate(date: LocalDate) = _ui.update {
        it.copy(currentYear = date.year, currentMonth = date.monthValue, selectedDate = date)
    }

    fun goToday() = selectDate(_ui.value.today)

    fun shiftMonth(delta: Int) = _ui.update {
        val next = LocalDate.of(it.currentYear, it.currentMonth, 1).plusMonths(delta.toLong())
        val clampedDay = it.selectedDate.dayOfMonth.coerceAtMost(next.lengthOfMonth())
        it.copy(currentYear = next.year, currentMonth = next.monthValue, selectedDate = next.withDayOfMonth(clampedDay))
    }

    fun shiftWeek(delta: Int) = selectDate(_ui.value.selectedDate.plusDays(delta * 7L))

    fun jumpToDate(date: LocalDate) = _ui.update {
        it.copy(tab = NavTab.CALENDAR, calMode = CalendarViewMode.MONTH, currentYear = date.year, currentMonth = date.monthValue, selectedDate = date)
    }

    fun resolveEntriesForDate(date: LocalDate, layer: CalendarLayer): List<ResolvedAgendaEntry> {
        val st = _ui.value.state
        val iso = with(DateUtils) { date.toIsoKey() }
        val wd = DateUtils.weekdayIndex(date)
        val out = mutableListOf<ResolvedAgendaEntry>()

        if (layer != CalendarLayer.RECURRING) {
            val ev = st.events[iso]
            ev?.agenda?.forEachIndexed { idx, item ->
                out.add(
                    ResolvedAgendaEntry(
                        time = item.time,
                        title = item.title.ifBlank { ev.chip },
                        sub = item.sub,
                        type = ev.type,
                        isRecurring = false,
                        eventIso = iso,
                        eventIdx = idx,
                    )
                )
            }
        }

        if (layer != CalendarLayer.EVENTS) {
            st.recurring
                .filter { DateUtils.isRecurringActiveOnDate(it, date, st.settings) }
                .forEach { rec ->
                    rec.effectiveSlots().filter { it.weekday == wd }.forEach { slot ->
                        out.add(
                            ResolvedAgendaEntry(
                                time = slot.time,
                                endTime = slot.endTime,
                                title = rec.title,
                                sub = rec.sub,
                                type = rec.type,
                                isRecurring = true,
                                recurringId = rec.id,
                                modality = rec.modality,
                                durationMode = rec.durationMode,
                                startDate = rec.startDate,
                                endDate = rec.endDate,
                            )
                        )
                    }
                }
        }

        return out.sortedBy { it.time }
    }

    // CRUD: Puntual Events
    fun savePunctualEvent(
        title: String,
        dateIso: String,
        time: String,
        sub: String,
        type: String,
        milestone: Boolean,
        editIso: String?,
        editIdx: Int?,
    ) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return
        val cleanSub = sub.trim()
        val targetDate = DateUtils.parseIsoDate(dateIso, _ui.value.selectedDate)

        persistAndSync { st ->
            val next = st.events.toMutableMap()
            if (editIso != null && editIdx != null) {
                val old = next[editIso]
                if (old != null && editIdx in old.agenda.indices) {
                    val trimmed = old.agenda.toMutableList().apply { removeAt(editIdx) }
                    if (trimmed.isEmpty()) next.remove(editIso)
                    else next[editIso] = old.copy(chip = trimmed.first().title, agenda = trimmed)
                }
            }
            val existing = next[dateIso]
            val mergedAgenda = ((existing?.agenda ?: emptyList()) + AgendaItem(time, cleanTitle, cleanSub))
                .sortedBy { it.time }
            next[dateIso] = CalendarEvent(
                chip = mergedAgenda.first().title,
                type = type,
                milestone = milestone,
                meta = if (cleanSub.isNotEmpty()) "${DateUtils.formatShortDate(targetDate)} · $cleanSub" else DateUtils.formatShortDate(targetDate),
                agenda = mergedAgenda,
            )
            st.copy(events = next)
        }
        selectDate(targetDate)
        closeSheet()
    }

    fun deleteEvent(iso: String, idx: Int) {
        persistAndSync { st ->
            val next = st.events.toMutableMap()
            val ev = next[iso] ?: return@persistAndSync st
            if (idx !in ev.agenda.indices) return@persistAndSync st
            val trimmed = ev.agenda.toMutableList().apply { removeAt(idx) }
            if (trimmed.isEmpty()) next.remove(iso)
            else next[iso] = ev.copy(chip = trimmed.first().title, agenda = trimmed)
            st.copy(events = next)
        }
        closeSheet()
    }

    // CRUD: Recurring Schedule
    fun saveRecurring(
        editId: String?,
        title: String,
        category: String,
        modality: String,
        slots: List<RecurringTimeSlot>,
        sub: String,
        type: String,
        durationMode: String,
        startDate: String?,
        endDate: String?,
    ) {
        val cleanTitle = title.trim()
        val cleanSlots = slots
            .filter { it.weekday in 0..6 && it.time.isNotBlank() }
            .sortedWith(compareBy({ it.weekday }, { it.time }))
        if (cleanTitle.isEmpty() || cleanSlots.isEmpty()) return

        val cleanSub = sub.trim().ifBlank {
            when {
                modality == "virtual" -> "Curso virtual"
                category == "trabajo" -> "Jornada laboral"
                else -> "Presencial"
            }
        }
        val item = RecurringActivity(
            id = editId ?: "rec-${UUID.randomUUID().toString().take(8)}",
            title = cleanTitle,
            category = category,
            modality = modality,
            weekdays = cleanSlots.map { it.weekday }.distinct().sorted(),
            time = cleanSlots.first().time,
            endTime = cleanSlots.first().endTime,
            slots = cleanSlots,
            sub = cleanSub,
            type = type,
            enabled = true,
            durationMode = durationMode,
            startDate = if (durationMode == "range") startDate?.takeIf { it.isNotBlank() } else null,
            endDate = if (durationMode == "range") endDate?.takeIf { it.isNotBlank() } else null,
        )

        persistAndSync { st ->
            val next = if (editId != null) {
                st.recurring.map { if (it.id == editId) item else it }
            } else {
                st.recurring + item
            }
            st.copy(recurring = next)
        }
        _ui.update {
            if (it.tab == NavTab.CALENDAR) it.copy(tab = NavTab.SCHEDULE) else it
        }
        closeSheet()
    }

    fun deleteRecurring(id: String) {
        persistAndSync { st -> st.copy(recurring = st.recurring.filterNot { it.id == id }) }
    }

    // CRUD: Subjects
    fun saveSubject(
        editIdx: Int?,
        code: String,
        name: String,
        prof: String,
        type: String,
        schedule: String,
        progress: Int? = null,
    ) {
        val cleanCode = code.trim().uppercase()
        val cleanName = name.trim()
        if (cleanCode.isEmpty() || cleanName.isEmpty()) return
        val slots = schedule.split(",").map { it.trim() }.filter { it.isNotEmpty() }.ifEmpty { listOf("Por definir") }
        val cleanProgress = progress?.coerceIn(0, 100)
        persistAndSync { st ->
            val next = st.subjects.toMutableList()
            if (editIdx != null && editIdx in next.indices) {
                next[editIdx] = next[editIdx].copy(
                    code = cleanCode,
                    name = cleanName,
                    prof = prof.trim().ifBlank { "Por asignar" },
                    type = type,
                    slots = slots,
                    progress = cleanProgress ?: next[editIdx].progress,
                )
            } else {
                next.add(
                    Subject(
                        id = "sub-${System.currentTimeMillis()}",
                        code = cleanCode,
                        name = cleanName,
                        prof = prof.trim().ifBlank { "Por asignar" },
                        type = type,
                        slots = slots,
                        next = "Sin evaluaciones",
                        progress = cleanProgress ?: 0,
                    )
                )
            }
            st.copy(subjects = next)
        }
        closeSheet()
    }

    fun deleteSubject(idx: Int) {
        persistAndSync { st -> st.copy(subjects = st.subjects.filterIndexed { i, _ -> i != idx }) }
        closeSheet()
    }

    // CRUD: Tasks
    fun addTask(title: String, subject: String, type: String, kind: String, due: String) {
        if (title.isBlank()) return
        val task = AcademicTask(
            id = "t-${System.currentTimeMillis()}",
            title = title.trim(),
            subject = subject.ifBlank { "General" },
            sub = "Entrega",
            type = type,
            kind = kind,
            due = due.trim().ifBlank { "Sin fecha" },
        )
        persistAndSync { st -> st.copy(tasks = listOf(task) + st.tasks) }
    }

    fun updateTask(id: String, title: String, subject: String, due: String, urgent: Boolean) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return
        persistAndSync { st ->
            st.copy(
                tasks = st.tasks.map { t ->
                    if (t.id == id) {
                        t.copy(
                            title = cleanTitle,
                            subject = subject.ifBlank { t.subject },
                            due = due.trim().ifBlank { "Sin fecha" },
                            urgent = urgent,
                        )
                    } else t
                }
            )
        }
        closeSheet()
    }

    fun toggleTask(id: String) {
        persistAndSync { st ->
            st.copy(tasks = st.tasks.map { if (it.id == id) it.copy(done = !it.done) else it })
        }
    }

    fun deleteTask(id: String) {
        persistAndSync { st -> st.copy(tasks = st.tasks.filterNot { it.id == id }) }
        closeSheet()
    }

    // Settings & Utilities
    fun saveSettings(name: String, startIso: String, totalWeeks: Int, useRealToday: Boolean) {
        persistAndSync { st ->
            st.copy(
                settings = AppSettings(
                    semesterName = name.trim().ifBlank { "Semestre 02" },
                    semesterStart = startIso.trim().ifBlank { "2026-09-28" },
                    totalWeeks = totalWeeks.coerceIn(8, 26),
                    useRealToday = useRealToday,
                )
            )
        }
        goToday()
        closeSheet()
    }

    fun checkForUpdates(manual: Boolean = false) {
        if (_ui.value.checkingUpdate) return
        _ui.update { it.copy(checkingUpdate = true) }
        scope.launch {
            val release = api.fetchLatestRelease()
            _ui.update { it.copy(checkingUpdate = false) }
            if (release == null) {
                if (manual) {
                    pushToast(ToastNotice("upd-err", "No se pudo comprobar actualizaciones", "Revisa tu conexión e intenta de nuevo", "Aviso", "amber"))
                }
                return@launch
            }
            val remoteVersion = release.tag_name.trim().removePrefix("v").removePrefix("V")
            val localVersion = BuildConfig.VERSION_NAME.trim().removePrefix("v").removePrefix("V")
            if (remoteVersion.isBlank() || !isNewerVersion(remoteVersion, localVersion)) {
                _ui.update { it.copy(availableUpdate = null) }
                if (manual) {
                    pushToast(ToastNotice("upd-ok", "Ya tienes la última versión", "P3 Calendar v$localVersion", "Al día", "cyan"))
                }
                return@launch
            }
            val apkAsset = release.assets.firstOrNull { it.name.equals("app-release.apk", ignoreCase = true) }
                ?: release.assets.firstOrNull { it.name.endsWith(".apk", ignoreCase = true) }
            val downloadUrl = apkAsset?.browser_download_url?.takeIf { it.isNotBlank() }
                ?: release.html_url
            if (downloadUrl.isBlank()) return@launch
            val info = AvailableUpdate(
                version = remoteVersion,
                notes = release.body.trim(),
                downloadUrl = downloadUrl,
                releasePageUrl = release.html_url.ifBlank { downloadUrl },
            )
            _ui.update {
                val shouldOpen = manual || it.activeSheet == null
                it.copy(
                    availableUpdate = info,
                    activeSheet = if (shouldOpen) ActiveSheet.UpdateAvailable(info) else it.activeSheet,
                )
            }
        }
    }

    private fun isNewerVersion(remote: String, local: String): Boolean {
        val rParts = remote.split(".").map { it.takeWhile(Char::isDigit).toIntOrNull() ?: 0 }
        val lParts = local.split(".").map { it.takeWhile(Char::isDigit).toIntOrNull() ?: 0 }
        val maxLen = maxOf(rParts.size, lParts.size)
        for (i in 0 until maxLen) {
            val r = rParts.getOrElse(i) { 0 }
            val l = lParts.getOrElse(i) { 0 }
            if (r != l) return r > l
        }
        return false
    }

    fun resetAllData() {
        persistAndSync {
            CalendarStatePayload(settings = AppSettings(useRealToday = true))
        }
        goToday()
        closeSheet()
    }
}
