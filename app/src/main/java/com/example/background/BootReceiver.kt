package com.example.background

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.SettingsRepository
import com.example.widget.LunarClockWidgetProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Restores exact AlarmManager scheduling after device reboot, package update, system time change,
 * or exact alarm permission grant.
 */
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val supported = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED
        )
        if (action !in supported) return

        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val settings = SettingsRepository(appContext).getCurrentSettings()
                if (settings.autoAnnounceEnabled) {
                    AlarmScheduler.scheduleNext(appContext, settings)
                }
                if (LunarClockWidgetProvider.hasActiveWidgets(appContext)) {
                    LunarClockWidgetProvider.updateAllWidgetsNow(appContext)
                    LunarClockWidgetProvider.scheduleNextQuarterHourRefresh(appContext)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
