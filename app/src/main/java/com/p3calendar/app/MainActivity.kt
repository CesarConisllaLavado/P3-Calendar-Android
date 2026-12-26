// Creado: 2026-12-19 00:27
package com.p3calendar.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.p3calendar.app.data.ActiveSheet
import com.p3calendar.app.data.CalendarRepository
import com.p3calendar.app.data.Defaults
import com.p3calendar.app.data.NavTab
import com.p3calendar.app.ui.components.P3BottomNav
import com.p3calendar.app.ui.components.P3ToastOverlay
import com.p3calendar.app.ui.components.P3TopBar
import com.p3calendar.app.ui.screens.CalendarScreen
import com.p3calendar.app.ui.screens.P3SheetHost
import com.p3calendar.app.ui.screens.ScheduleScreen
import com.p3calendar.app.ui.screens.SemesterScreen
import com.p3calendar.app.ui.screens.SubjectsScreen
import com.p3calendar.app.ui.screens.TasksScreen
import com.p3calendar.app.ui.theme.P3Backdrop
import com.p3calendar.app.util.DateUtils

class MainActivity : ComponentActivity() {
    private lateinit var repository: CalendarRepository

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* Permiso solicitado; la UI consulta el estado real al abrir Ajustes */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        requestNotificationPermissionIfNeeded()
        repository = CalendarRepository(applicationContext)
        intent?.dataString?.let { repository.handleAuthDeepLink(it) }

        setContent {
            val ui by repository.ui.collectAsState()
            val watermark = when (ui.tab) {
                NavTab.CALENDAR -> Defaults.MONTH_NAMES.getOrElse(ui.currentMonth - 1) { "OCTUBRE" }
                else -> ui.tab.watermark
            }
            val scheduleWeekLabel = DateUtils.semesterWeekNumber(
                ui.selectedDate,
                DateUtils.parseIsoDate(ui.state.settings.semesterStart),
            ).let { wk ->
                if (wk in 1..ui.state.settings.totalWeeks.coerceIn(8, 26)) "S$wk" else ""
            }
            val (topTitle, topAccent) = when (ui.tab) {
                NavTab.CALENDAR -> Defaults.MONTH_NAMES.getOrElse(ui.currentMonth - 1) { "OCTUBRE" } to "${ui.currentYear}"
                NavTab.SCHEDULE -> "HORARIO" to scheduleWeekLabel
                NavTab.SUBJECTS -> "MATERIAS" to "%02d".format(ui.state.subjects.size)
                NavTab.TASKS -> "PENDIENTES" to "%02d".format(ui.state.tasks.count { !it.done })
                NavTab.SEMESTER -> ui.state.settings.semesterName.uppercase() to "${DateUtilsYear(ui.state.settings.semesterStart)}"
            }
            val initials = ui.session?.user?.name?.trim()
                ?.split(Regex("\\s+"))
                ?.filter { it.isNotBlank() }
                ?.let { parts ->
                    when {
                        parts.size >= 2 -> "${parts[0].first()}${parts[1].first()}".uppercase()
                        parts.isNotEmpty() -> parts[0].take(2).uppercase()
                        else -> "P3"
                    }
                } ?: "P3"

            P3Backdrop(watermark = watermark) {
                Column(modifier = Modifier.fillMaxSize()) {
                    P3TopBar(
                        title = topTitle,
                        accent = topAccent,
                        initials = initials,
                        onAvatarClick = { repository.openSheet(ActiveSheet.AccountSettings) },
                    )

                    Box(modifier = Modifier.weight(1f)) {
                        when (ui.tab) {
                            NavTab.CALENDAR -> CalendarScreen(ui, repository)
                            NavTab.SCHEDULE -> ScheduleScreen(ui, repository)
                            NavTab.SUBJECTS -> SubjectsScreen(ui, repository)
                            NavTab.TASKS -> TasksScreen(ui, repository)
                            NavTab.SEMESTER -> SemesterScreen(ui, repository)
                        }

                        P3ToastOverlay(
                            notices = ui.toasts,
                            onDismiss = { repository.dismissToast(it) },
                            modifier = Modifier.align(Alignment.BottomCenter),
                        )
                    }

                    P3BottomNav(
                        activeTab = ui.tab,
                        onSelect = { repository.switchTab(it) },
                    )
                }

                P3SheetHost(ui = ui, repo = repository)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intent.dataString?.let { repository.handleAuthDeepLink(it) }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    private fun DateUtilsYear(iso: String): Int =
        iso.take(4).toIntOrNull() ?: 2026
}
