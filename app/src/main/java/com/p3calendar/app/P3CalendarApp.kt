// Creado: 2026-12-19 00:27
package com.p3calendar.app

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import com.p3calendar.app.notifications.AlarmScheduler

class P3CalendarApp : Application() {
    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = getSystemService(NotificationManager::class.java) ?: return

        val channels = listOf(
            NotificationChannel(
                AlarmScheduler.CHANNEL_EVENTS,
                "Eventos y entregas",
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = "Avisos 1 hora antes y al iniciar eventos puntuales"
            },
            NotificationChannel(
                AlarmScheduler.CHANNEL_PRESENCIAL,
                "Horario presencial",
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = "Avisos 1 hora, 30 min antes y al iniciar actividades presenciales"
            },
            NotificationChannel(
                AlarmScheduler.CHANNEL_VIRTUAL,
                "Horario virtual",
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = "Avisos 1 hora, 10 min antes y al iniciar cursos virtuales"
            },
        )
        channels.forEach { nm.createNotificationChannel(it) }
    }
}
