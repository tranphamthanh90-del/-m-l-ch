package com.example.background

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.data.AppSettings

/**
 * Schedules exact wake-up alarms using AlarmManager.setExactAndAllowWhileIdle so time announcements
 * fire reliably even in Doze mode, screen off, or after the app is swiped away.
 */
object AlarmScheduler {

    private const val REQUEST_CODE_TIME_ALARM = 1007
    const val ACTION_TIME_ALARM = "com.example.action.TIME_ANNOUNCEMENT_ALARM"

    fun canScheduleExactAlarms(context: Context): Boolean {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
            ?: return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    fun scheduleNext(context: Context, settings: AppSettings, nowMillis: Long = System.currentTimeMillis()): Long? {
        if (!settings.autoAnnounceEnabled) {
            cancel(context)
            return null
        }

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
            ?: return null
        val triggerAtMillis = settings.computeNextTriggerMillis(nowMillis)
        val pendingIntent = buildAlarmPendingIntent(context)

        try {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            } else {
                // Graceful fallback if user has not granted SCHEDULE_EXACT_ALARM yet
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        }

        return triggerAtMillis
    }

    fun cancel(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        alarmManager.cancel(buildAlarmPendingIntent(context))
    }

    private fun buildAlarmPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context.applicationContext, AlarmReceiver::class.java).apply {
            action = ACTION_TIME_ALARM
        }
        return PendingIntent.getBroadcast(
            context.applicationContext,
            REQUEST_CODE_TIME_ALARM,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
