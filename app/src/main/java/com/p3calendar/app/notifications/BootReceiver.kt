// Creado: 2026-12-19 00:27
package com.p3calendar.app.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.p3calendar.app.data.LocalStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (
            action != Intent.ACTION_BOOT_COMPLETED &&
            action != Intent.ACTION_TIME_CHANGED &&
            action != Intent.ACTION_TIMEZONE_CHANGED &&
            action != "android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED"
        ) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val state = LocalStore(context.applicationContext).loadState()
                if (state != null) {
                    AlarmScheduler.rescheduleAll(context.applicationContext, state)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
