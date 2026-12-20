// Creado: 2026-12-19 00:27
package com.p3calendar.app.data

object Defaults {
    val MONTH_NAMES = listOf(
        "ENERO", "FEBRERO", "MARZO", "ABRIL", "MAYO", "JUNIO",
        "JULIO", "AGOSTO", "SEPTIEMBRE", "OCTUBRE", "NOVIEMBRE", "DICIEMBRE"
    )

    val MONTH_SHORT = listOf(
        "ene", "feb", "mar", "abr", "may", "jun",
        "jul", "ago", "sep", "oct", "nov", "dic"
    )

    val WEEKDAYS_FULL = listOf(
        "LUNES", "MARTES", "MIÉRCOLES", "JUEVES", "VIERNES", "SÁBADO", "DOMINGO"
    )

    val WEEKDAYS_ABBR = listOf("LUN", "MAR", "MIÉ", "JUE", "VIE", "SÁB", "DOM")

    val DEFAULT_SETTINGS = AppSettings(
        semesterName = "Semestre 02",
        semesterStart = "2026-09-28",
        totalWeeks = 18,
        useRealToday = true,
    )

    val DEFAULT_EVENTS: Map<String, CalendarEvent> = emptyMap()

    val DEFAULT_RECURRING: List<RecurringActivity> = emptyList()

    val DEFAULT_SUBJECTS: List<Subject> = emptyList()

    val DEFAULT_TASKS: List<AcademicTask> = emptyList()
}
