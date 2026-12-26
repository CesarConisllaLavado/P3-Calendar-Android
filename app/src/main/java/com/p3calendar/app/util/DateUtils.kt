// Creado: 2026-12-19 00:27
package com.p3calendar.app.util

import com.p3calendar.app.data.AppSettings
import com.p3calendar.app.data.Defaults
import com.p3calendar.app.data.RecurringActivity
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

object DateUtils {
    fun dateKey(year: Int, month: Int, day: Int): String =
        "%04d-%02d-%02d".format(year, month, day)

    fun LocalDate.toIsoKey(): String = dateKey(year, monthValue, dayOfMonth)

    /** 0 = Lunes .. 6 = Domingo */
    fun weekdayIndex(date: LocalDate): Int = date.dayOfWeek.value - 1

    fun parseIsoDate(raw: String?, fallback: LocalDate = LocalDate.of(2026, 9, 28)): LocalDate =
        runCatching {
            if (raw.isNullOrBlank()) fallback else LocalDate.parse(raw.trim())
        }.getOrDefault(fallback)

    fun semesterWeekNumber(date: LocalDate, semesterStart: LocalDate): Int {
        val diff = ChronoUnit.DAYS.between(semesterStart, date)
        return Math.floorDiv(diff, 7L).toInt() + 1
    }

    fun semesterBounds(settings: AppSettings): Pair<LocalDate, LocalDate> {
        val start = parseIsoDate(settings.semesterStart)
        val total = settings.totalWeeks.coerceIn(8, 26)
        val end = start.plusDays((total * 7L) - 1L)
        return start to end
    }

    fun isRecurringActiveOnDate(
        rec: RecurringActivity,
        date: LocalDate,
        settings: AppSettings,
    ): Boolean {
        if (!rec.enabled) return false
        return when (rec.durationMode) {
            "semester" -> {
                val (start, end) = semesterBounds(settings)
                !date.isBefore(start) && !date.isAfter(end)
            }
            "range" -> {
                val start = rec.startDate?.takeIf { it.isNotBlank() }?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
                val end = rec.endDate?.takeIf { it.isNotBlank() }?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
                if (start != null && date.isBefore(start)) return false
                if (end != null && date.isAfter(end)) return false
                true
            }
            else -> true
        }
    }

    fun weekDatesFromAnchor(anchor: LocalDate): List<LocalDate> {
        val monday = anchor.with(DayOfWeek.MONDAY)
        return (0..6).map { monday.plusDays(it.toLong()) }
    }

    data class MonthGridCell(
        val date: LocalDate,
        val isOutside: Boolean,
        val colIdx: Int,
        val isToday: Boolean,
    )

    data class MonthGridRow(
        val semLabel: String,
        val hasToday: Boolean,
        val allOutside: Boolean,
        val days: List<MonthGridCell>,
    )

    fun buildMonthWeeks(
        year: Int,
        month: Int,
        today: LocalDate,
        settings: AppSettings,
    ): List<MonthGridRow> {
        val ym = YearMonth.of(year, month)
        val first = ym.atDay(1)
        val offset = first.dayOfWeek.value - 1
        val semStart = parseIsoDate(settings.semesterStart)
        val total = settings.totalWeeks.coerceIn(8, 26)
        val rows = mutableListOf<MonthGridRow>()

        // Always return 6 fixed rows (42 cells) for 0dp layout shift across months
        for (r in 0 until 6) {
            val rowMonday = first.plusDays((r * 7 - offset).toLong())
            val wk = semesterWeekNumber(rowMonday, semStart)
            val label = if (wk in 1..total) "S$wk" else "—"
            val cells = (0..6).map { c ->
                val d = rowMonday.plusDays(c.toLong())
                val isOut = d.monthValue != month
                MonthGridCell(
                    date = d,
                    isOutside = isOut,
                    colIdx = c,
                    isToday = !isOut && d == today,
                )
            }
            val allOut = cells.all { it.isOutside }
            rows.add(MonthGridRow(label, cells.any { it.isToday }, allOut, cells))
        }
        return rows
    }

    fun parseMinutes(timeStr: String?, fallback: Int = 9 * 60): Int {
        if (timeStr.isNullOrBlank()) return fallback
        val parts = timeStr.split(":")
        val h = parts.getOrNull(0)?.toIntOrNull() ?: return fallback
        val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
        return h.coerceIn(0, 23) * 60 + m.coerceIn(0, 59)
    }

    fun formatShortDate(date: LocalDate): String =
        "${date.dayOfMonth} ${Defaults.MONTH_SHORT.getOrElse(date.monthValue - 1) { "" }}"

    fun formatDurationLabel(mode: String, startDate: String?, endDate: String?): String =
        when (mode) {
            "semester" -> "Todo el semestre"
            "range" -> {
                val s = startDate?.let { runCatching { formatShortDate(LocalDate.parse(it)) }.getOrNull() }
                val e = endDate?.let { runCatching { formatShortDate(LocalDate.parse(it)) }.getOrNull() }
                when {
                    s != null && e != null -> "$s – $e"
                    s != null -> "Desde $s"
                    e != null -> "Hasta $e"
                    else -> "Para siempre"
                }
            }
            else -> "Para siempre"
        }

    fun buildIcsContent(payload: com.p3calendar.app.data.CalendarStatePayload): String {
        val sb = StringBuilder()
        sb.appendLine("BEGIN:VCALENDAR")
        sb.appendLine("VERSION:2.0")
        sb.appendLine("PRODID:-//P3 Calendar Android//ES")
        sb.appendLine("CALSCALE:GREGORIAN")
        payload.events.forEach { (iso, ev) ->
            val ymd = iso.replace("-", "")
            ev.agenda.forEachIndexed { idx, a ->
                val mins = parseMinutes(a.time)
                val sh = "%02d".format(mins / 60)
                val sm = "%02d".format(mins % 60)
                val eh = "%02d".format(((mins / 60) + 1).coerceAtMost(23))
                sb.appendLine("BEGIN:VEVENT")
                sb.appendLine("UID:p3cal-$ymd-$idx@android")
                sb.appendLine("DTSTART:${ymd}T${sh}${sm}00")
                sb.appendLine("DTEND:${ymd}T${eh}${sm}00")
                sb.appendLine("SUMMARY:${a.title.ifBlank { ev.chip }.replace(Regex("[,;]"), " ")}")
                sb.appendLine("DESCRIPTION:${a.sub.replace(Regex("[,;]"), " ")}")
                sb.appendLine("END:VEVENT")
            }
        }
        sb.appendLine("END:VCALENDAR")
        return sb.toString()
    }
}
