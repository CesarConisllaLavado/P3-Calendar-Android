// Creado: 2026-12-19 00:27
package com.p3calendar.app.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.p3calendar.app.data.CalendarStatePayload
import com.p3calendar.app.util.DateUtils
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

object AlarmScheduler {
    const val CHANNEL_EVENTS = "p3_events"
    const val CHANNEL_PRESENCIAL = "p3_presencial"
    const val CHANNEL_VIRTUAL = "p3_virtual"

    const val EXTRA_TITLE = "extra_title"
    const val EXTRA_BODY = "extra_body"
    const val EXTRA_CHANNEL = "extra_channel"
    const val EXTRA_NOTIF_ID = "extra_notif_id"

    private const val PREFS_IDS = "p3_scheduled_alarm_ids"
    private const val KEY_IDS = "ids"

    fun canScheduleExact(context: Context): Boolean {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            am.canScheduleExactAlarms()
        } else {
            true
        }
    }

    /** Reprograma las notificaciones exactas de los próximos 14 días (aviso previo y hora exacta de inicio). */
    fun rescheduleAll(context: Context, state: CalendarStatePayload) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        cancelAllPrevious(context, am)

        val now = LocalDateTime.now()
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now()
        val newIds = mutableSetOf<String>()

        fun scheduleItem(
            key: String,
            triggerDateTime: LocalDateTime,
            title: String,
            body: String,
            channelId: String,
        ) {
            if (!triggerDateTime.isAfter(now)) return
            val requestCode = key.hashCode() and 0x7FFFFFFF
            val intent = Intent(context, ReminderReceiver::class.java).apply {
                putExtra(EXTRA_TITLE, title)
                putExtra(EXTRA_BODY, body)
                putExtra(EXTRA_CHANNEL, channelId)
                putExtra(EXTRA_NOTIF_ID, requestCode)
            }
            val pending = PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            val triggerMillis = triggerDateTime.atZone(zone).toInstant().toEpochMilli()
            runCatching {
                if (canScheduleExact(context)) {
                    am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pending)
                } else {
                    am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pending)
                }
            }
            newIds.add(requestCode.toString())
        }

        // 1) Eventos puntuales -> 1 hora antes y a la hora exacta de inicio
        val punctualLeads = listOf(60L, 0L)
        for (offset in 0..14) {
            val d = today.plusDays(offset.toLong())
            val iso = with(DateUtils) { d.toIsoKey() }
            val ev = state.events[iso] ?: continue
            ev.agenda.forEachIndexed { idx, item ->
                val mins = DateUtils.parseMinutes(item.time)
                val startDt = LocalDateTime.of(d, LocalTime.of(mins / 60, mins % 60))
                val name = item.title.ifBlank { ev.chip }
                val body = listOf(item.time, item.sub).filter { it.isNotBlank() }.joinToString(" · ")
                punctualLeads.forEach { lead ->
                    val title = if (lead == 0L) "$name empieza ahora" else "$name en 1 hora"
                    scheduleItem(
                        key = "ev|$iso|$idx|${item.time}|$lead",
                        triggerDateTime = startDt.minusMinutes(lead),
                        title = title,
                        body = body,
                        channelId = CHANNEL_EVENTS,
                    )
                }
            }
        }

        // 2) Horario recurrente -> presencial (-60, -30, 0) | virtual (-60, -10, 0)
        for (offset in 0..14) {
            val d = today.plusDays(offset.toLong())
            val wd = DateUtils.weekdayIndex(d)
            state.recurring
                .filter { DateUtils.isRecurringActiveOnDate(it, d, state.settings) }
                .forEach { rec ->
                    val isVirtual = rec.modality == "virtual"
                    val leads = if (isVirtual) listOf(60L, 10L, 0L) else listOf(60L, 30L, 0L)
                    val channel = if (isVirtual) CHANNEL_VIRTUAL else CHANNEL_PRESENCIAL
                    rec.effectiveSlots()
                        .filter { it.weekday == wd }
                        .forEach { slot ->
                            val mins = DateUtils.parseMinutes(slot.time)
                            val startDt = LocalDateTime.of(d, LocalTime.of(mins / 60, mins % 60))
                            val timeRange = if (!slot.endTime.isNullOrBlank()) "${slot.time}–${slot.endTime}" else slot.time
                            val body = listOf(timeRange, rec.sub).filter { it.isNotBlank() }.joinToString(" · ")
                            leads.forEach { lead ->
                                val title = when (lead) {
                                    0L -> "${rec.title} empieza ahora"
                                    60L -> "${rec.title} en 1 hora"
                                    else -> "${rec.title} en $lead min"
                                }
                                scheduleItem(
                                    key = "rec|${rec.id}|$d|${slot.time}|$lead",
                                    triggerDateTime = startDt.minusMinutes(lead),
                                    title = title,
                                    body = body,
                                    channelId = channel,
                                )
                            }
                        }
                }
        }

        context.getSharedPreferences(PREFS_IDS, Context.MODE_PRIVATE)
            .edit()
            .putStringSet(KEY_IDS, newIds)
            .apply()
    }

    private fun cancelAllPrevious(context: Context, am: AlarmManager) {
        val prefs = context.getSharedPreferences(PREFS_IDS, Context.MODE_PRIVATE)
        val oldIds = prefs.getStringSet(KEY_IDS, emptySet()).orEmpty()
        oldIds.forEach { idStr ->
            val code = idStr.toIntOrNull() ?: return@forEach
            val intent = Intent(context, ReminderReceiver::class.java)
            val pending = PendingIntent.getBroadcast(
                context,
                code,
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
            )
            if (pending != null) {
                am.cancel(pending)
                pending.cancel()
            }
        }
    }
}
