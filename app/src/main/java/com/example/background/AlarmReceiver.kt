package com.example.background

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import com.example.data.AnnouncementLogEntry
import com.example.data.SettingsRepository
import com.example.lunar.HoNgocDucLunarEngine
import com.example.widget.LunarClockWidgetProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Receives exact alarms from AlarmManager, acquires a brief Partial WakeLock, immediately
 * schedules the next interval alarm, checks quiet hours, and hands off to TimeAnnouncementService.
 */
class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        val powerManager = appContext.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val wakeLock = powerManager?.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "gioamlich:AlarmReceiverWakeLock"
        )?.apply {
            setReferenceCounted(false)
            acquire(15_000L)
        }

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val repo = SettingsRepository(appContext)
                val settings = repo.getCurrentSettings()
                if (!settings.autoAnnounceEnabled) {
                    AlarmScheduler.cancel(appContext)
                    return@launch
                }

                // Always chain the next exact alarm first so background schedule never stops
                AlarmScheduler.scheduleNext(appContext, settings)
                LunarClockWidgetProvider.updateAllWidgetsNow(appContext)

                val nowMillis = System.currentTimeMillis()
                val snapshot = HoNgocDucLunarEngine.getSnapshot(nowMillis)
                if (settings.isInQuietHours(snapshot.hour24, snapshot.minute)) {
                    val formattedTime = "%02d:%02d • %s".format(
                        snapshot.hour24,
                        snapshot.minute,
                        snapshot.solarDate.shortDateString
                    )
                    repo.appendLog(
                        AnnouncementLogEntry(
                            timestampMillis = nowMillis,
                            formattedTime = formattedTime,
                            triggerLabel = "Yên lặng",
                            spokenText = "Bỏ qua báo giờ (${settings.quietStartFormatted} – ${settings.quietEndFormatted})",
                            success = true
                        )
                    )
                    return@launch
                }

                TimeAnnouncementService.startAnnouncement(
                    context = appContext,
                    isManual = false
                )
            } finally {
                try {
                    if (wakeLock?.isHeld == true) {
                        wakeLock.release()
                    }
                } catch (_: Throwable) {
                }
                pendingResult.finish()
            }
        }
    }
}
