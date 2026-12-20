// Creado: 2026-12-19 00:27
package com.p3calendar.app.data

import kotlinx.serialization.Serializable

enum class NavTab(val id: String, val shortLabel: String, val watermark: String) {
    CALENDAR("calendario", "Cal.", "OCTUBRE"),
    SCHEDULE("horario", "Horario", "HORARIO"),
    SUBJECTS("materias", "Mat.", "MATERIAS"),
    TASKS("pendientes", "Tareas", "PENDIENTES"),
    SEMESTER("semestre", "Sem.", "SEMESTRE"),
}

enum class CalendarLayer { EVENTS, RECURRING, ALL }
enum class CalendarViewMode { MONTH, WEEK }
enum class TaskFilter { ALL, EXAM, DELIVERY, DONE }

@Serializable
data class AuthUser(
    val id: String,
    val name: String,
    val email: String,
)

@Serializable
data class AuthSession(
    val token: String,
    val user: AuthUser,
)

@Serializable
data class AuthResponse(
    val ok: Boolean = false,
    val token: String? = null,
    val user: AuthUser? = null,
    val error: String? = null,
    val message: String? = null,
    val devMagicLink: String? = null,
)

@Serializable
data class AgendaItem(
    val time: String = "09:00",
    val title: String = "",
    val sub: String = "",
)

@Serializable
data class CalendarEvent(
    val chip: String = "",
    val type: String = "cyan",
    val milestone: Boolean = false,
    val meta: String = "",
    val agenda: List<AgendaItem> = emptyList(),
)

@Serializable
data class RecurringTimeSlot(
    val weekday: Int = 0, // 0=Lun .. 6=Dom
    val time: String = "09:00",
    val endTime: String? = null,
)

@Serializable
data class RecurringActivity(
    val id: String,
    val title: String,
    val category: String = "clase", // clase | trabajo | otro
    val modality: String = "presencial", // presencial | virtual
    val weekdays: List<Int> = emptyList(),
    val time: String = "09:00",
    val endTime: String? = null,
    val slots: List<RecurringTimeSlot> = emptyList(),
    val sub: String = "",
    val type: String = "cyan",
    val enabled: Boolean = true,
    val durationMode: String = "forever", // forever | semester | range
    val startDate: String? = null,
    val endDate: String? = null,
) {
    fun effectiveSlots(): List<RecurringTimeSlot> =
        if (slots.isNotEmpty()) slots
        else weekdays.map { RecurringTimeSlot(weekday = it, time = time, endTime = endTime) }
}

@Serializable
data class Subject(
    val id: String? = null,
    val code: String = "",
    val name: String = "",
    val prof: String = "",
    val type: String = "cyan",
    val slots: List<String> = emptyList(),
    val next: String = "",
    val progress: Int = 0,
)

@Serializable
data class AcademicTask(
    val id: String,
    val title: String,
    val subject: String = "",
    val sub: String = "",
    val type: String = "cyan",
    val kind: String = "delivery", // exam | delivery
    val due: String = "",
    val urgent: Boolean = false,
    val done: Boolean = false,
)

@Serializable
data class AppSettings(
    val semesterName: String = "Semestre 02",
    val semesterStart: String = "2026-09-28",
    val totalWeeks: Int = 18,
    val useRealToday: Boolean = true,
)

@Serializable
data class CalendarStatePayload(
    val events: Map<String, CalendarEvent> = emptyMap(),
    val recurring: List<RecurringActivity> = emptyList(),
    val subjects: List<Subject> = emptyList(),
    val tasks: List<AcademicTask> = emptyList(),
    val settings: AppSettings = AppSettings(),
)

@Serializable
data class RemoteStateResponse(
    val ok: Boolean = false,
    val initialized: Boolean = false,
    val events: Map<String, CalendarEvent>? = null,
    val recurring: List<RecurringActivity>? = null,
    val subjects: List<Subject>? = null,
    val tasks: List<AcademicTask>? = null,
    val settings: AppSettings? = null,
)

data class ResolvedAgendaEntry(
    val time: String,
    val endTime: String? = null,
    val title: String,
    val sub: String,
    val type: String,
    val isRecurring: Boolean,
    val recurringId: String? = null,
    val modality: String? = null,
    val eventIso: String? = null,
    val eventIdx: Int? = null,
    val durationMode: String? = null,
    val startDate: String? = null,
    val endDate: String? = null,
)

data class ToastNotice(
    val id: String,
    val title: String,
    val subtitle: String,
    val label: String, // "En 1 h", "En 30 min", "En 10 min", "Ahora"
    val accentKey: String, // cyan | amber | crimson | magenta
)

data class PendingDeleteTarget(
    val iso: String,
    val idx: Int,
    val title: String,
    val time: String,
    val dateLabel: String,
)

@Serializable
data class GitHubReleaseAsset(
    val name: String = "",
    val browser_download_url: String = "",
)

@Serializable
data class GitHubRelease(
    val tag_name: String = "",
    val body: String = "",
    val html_url: String = "",
    val assets: List<GitHubReleaseAsset> = emptyList(),
)

data class AvailableUpdate(
    val version: String,
    val notes: String,
    val downloadUrl: String,
    val releasePageUrl: String,
)
