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
        useRealToday = false,
    )

    val DEFAULT_EVENTS: Map<String, CalendarEvent> = mapOf(
        "2026-10-14" to CalendarEvent(
            chip = "Parcial de cálculo",
            type = "crimson",
            milestone = true,
            meta = "14 oct · Auditorio B",
            agenda = listOf(
                AgendaItem("08:00", "Parcial de cálculo", "Auditorio B · Tema 1–4"),
                AgendaItem("14:00", "Laboratorio", "Edificio C · Sala 102"),
            ),
        ),
        "2026-10-22" to CalendarEvent(
            chip = "Entrega de proyecto",
            type = "amber",
            meta = "22 oct · Plataforma",
            agenda = listOf(
                AgendaItem("10:00", "Entrega de proyecto", "Plataforma virtual · v1.0"),
                AgendaItem("16:00", "Revisión grupal", "Biblioteca · Cubículo 4"),
            ),
        ),
        "2026-10-27" to CalendarEvent(
            chip = "Álgebra · 09:00",
            type = "cyan",
            agenda = listOf(
                AgendaItem("09:00", "Álgebra", "Aula 204"),
                AgendaItem("11:00", "Diseño", "Taller 3"),
            ),
        ),
        "2026-10-30" to CalendarEvent(
            chip = "Ensayo final",
            type = "royal",
            meta = "30 oct · Humanidades",
            agenda = listOf(AgendaItem("12:00", "Ensayo final", "Humanidades · Entrega PDF")),
        ),
        "2026-11-12" to CalendarEvent(
            chip = "Parcial 2 · Álgebra",
            type = "crimson",
            milestone = true,
            meta = "12 nov · Aula 204",
            agenda = listOf(AgendaItem("09:00", "Parcial 2 · Álgebra", "Aula 204 · Matrices y vectores")),
        ),
        "2026-11-24" to CalendarEvent(
            chip = "Entrega diseño",
            type = "amber",
            meta = "24 nov · Taller 3",
            agenda = listOf(AgendaItem("11:00", "Entrega diseño", "Taller 3 · Prototipo final")),
        ),
        "2026-12-10" to CalendarEvent(
            chip = "Examen final",
            type = "crimson",
            milestone = true,
            meta = "10 dic · Auditorio A",
            agenda = listOf(AgendaItem("09:00", "Examen final · Cálculo", "Auditorio A · Integrales")),
        ),
    )

    val DEFAULT_RECURRING: List<RecurringActivity> = listOf(
        RecurringActivity(
            id = "rec-calc",
            title = "Cálculo II",
            category = "clase",
            modality = "presencial",
            weekdays = listOf(0, 2),
            time = "08:00",
            endTime = "10:00",
            slots = listOf(
                RecurringTimeSlot(0, "08:00", "10:00"),
                RecurringTimeSlot(2, "08:00", "10:00"),
            ),
            sub = "Auditorio B · Presencial",
            type = "crimson",
            enabled = true,
            durationMode = "semester",
        ),
        RecurringActivity(
            id = "rec-alg",
            title = "Álgebra Lineal",
            category = "clase",
            modality = "presencial",
            weekdays = listOf(1, 3),
            time = "09:00",
            endTime = "11:00",
            slots = listOf(
                RecurringTimeSlot(1, "09:00", "11:00"),
                RecurringTimeSlot(3, "09:00", "11:00"),
            ),
            sub = "Aula 204 · Presencial",
            type = "cyan",
            enabled = true,
            durationMode = "semester",
        ),
        RecurringActivity(
            id = "rec-work",
            title = "Turno de trabajo",
            category = "trabajo",
            modality = "presencial",
            weekdays = listOf(0, 2, 4),
            time = "15:00",
            endTime = "19:00",
            slots = listOf(
                RecurringTimeSlot(0, "15:00", "19:00"),
                RecurringTimeSlot(2, "15:00", "19:00"),
                RecurringTimeSlot(4, "15:00", "19:00"),
            ),
            sub = "Oficina Central · Presencial",
            type = "amber",
            enabled = true,
            durationMode = "forever",
        ),
        RecurringActivity(
            id = "rec-virtual",
            title = "Inglés Técnico",
            category = "clase",
            modality = "virtual",
            weekdays = listOf(1, 4),
            time = "18:00",
            endTime = "19:30",
            slots = listOf(
                RecurringTimeSlot(1, "18:00", "19:30"),
                RecurringTimeSlot(4, "18:00", "19:30"),
            ),
            sub = "Zoom · Curso virtual",
            type = "royal",
            enabled = true,
            durationMode = "semester",
        ),
    )

    val DEFAULT_SUBJECTS: List<Subject> = listOf(
        Subject("sub-1", "MAT-201", "Cálculo II", "Prof. Herrera · Auditorio B", "crimson", listOf("LUN 08:00", "MIÉ 08:00"), "Examen final · 10 dic", 62),
        Subject("sub-2", "MAT-204", "Álgebra Lineal", "Prof. Morales · Aula 204", "cyan", listOf("MAR 09:00", "JUE 09:00"), "Parcial 2 · 12 nov", 54),
        Subject("sub-3", "DIS-112", "Diseño Visual", "Prof. Tanaka · Taller 3", "amber", listOf("MAR 11:00", "VIE 11:00"), "Entrega final · 24 nov", 70),
        Subject("sub-4", "HUM-105", "Humanidades", "Prof. Reyes · Sala 108", "royal", listOf("MIÉ 12:00", "VIE 12:00"), "Ensayo final · 30 oct", 78),
        Subject("sub-5", "FIS-202", "Física Aplicada", "Prof. Castro · Edificio C", "magenta", listOf("LUN 14:00", "MIÉ 14:00"), "Lab. Óptica · 05 nov", 45),
    )

    val DEFAULT_TASKS: List<AcademicTask> = listOf(
        AcademicTask("t1", "Terminar redacción de Ensayo final", "Humanidades", "Entrega PDF · Plataforma", "royal", "delivery", "En 3 días", urgent = true, done = false),
        AcademicTask("t2", "Repasar guía de matrices y vectores", "Álgebra Lineal", "Parcial 2 · Aula 204", "crimson", "exam", "12 nov", urgent = false, done = false),
        AcademicTask("t3", "Ajustar prototipo final interactivo", "Diseño Visual", "Taller 3 · Revisión", "amber", "delivery", "24 nov", urgent = false, done = false),
        AcademicTask("t4", "Resolver serie de ejercicios de integrales", "Cálculo II", "Tema 5–6 · Auditorio B", "crimson", "exam", "10 dic", urgent = false, done = false),
        AcademicTask("t5", "Subir entrega v1.0 de proyecto", "Diseño Visual", "Plataforma virtual", "amber", "delivery", "22 oct", urgent = false, done = true),
        AcademicTask("t6", "Estudiar temas 1–4 de Cálculo", "Cálculo II", "Parcial 1 · Auditorio B", "crimson", "exam", "14 oct", urgent = false, done = true),
    )
}
