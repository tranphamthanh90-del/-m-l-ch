package com.example.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.background.TimeAnnouncementService
import com.example.data.SettingsRepository
import com.example.lunar.HoNgocDucLunarEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.GregorianCalendar

/**
 * Home screen widget displaying live Vietnam UTC+7 digital clock (TextClock), Solar Date,
 * Lunar Date (Hồ Ngọc Đức), current Lunar Hour (Can Chi, Khắc 1/8, Hoàng Đạo / Hắc Đạo),
 * Can Chi Ngày, and one-tap Speak Now / Refresh buttons.
 */
class LunarClockWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                updateWidgetsInternal(appContext, appWidgetManager, appWidgetIds)
                scheduleNextQuarterHourRefresh(appContext)
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        scheduleNextQuarterHourRefresh(context.applicationContext)
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        cancelQuarterHourRefresh(context.applicationContext)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val appContext = context.applicationContext
        when (intent.action) {
            ACTION_WIDGET_REFRESH,
            ACTION_WIDGET_TICK,
            Intent.ACTION_DATE_CHANGED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED -> {
                val pendingResult = goAsync()
                CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                    try {
                        updateAllWidgetsNow(appContext)
                        if (hasActiveWidgets(appContext)) {
                            scheduleNextQuarterHourRefresh(appContext)
                        }
                    } finally {
                        pendingResult.finish()
                    }
                }
            }

            ACTION_WIDGET_SPEAK_NOW -> {
                TimeAnnouncementService.startAnnouncement(
                    context = appContext,
                    isManual = true
                )
                val pendingResult = goAsync()
                CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                    try {
                        updateAllWidgetsNow(appContext)
                    } finally {
                        pendingResult.finish()
                    }
                }
            }
        }
    }

    companion object {
        const val ACTION_WIDGET_REFRESH = "com.example.widget.ACTION_REFRESH"
        const val ACTION_WIDGET_SPEAK_NOW = "com.example.widget.ACTION_SPEAK_NOW"
        const val ACTION_WIDGET_TICK = "com.example.widget.ACTION_QUARTER_HOUR_TICK"

        private const val REQUEST_CODE_OPEN_APP = 3001
        private const val REQUEST_CODE_REFRESH = 3002
        private const val REQUEST_CODE_SPEAK = 3003
        private const val REQUEST_CODE_TICK_ALARM = 3004

        fun hasActiveWidgets(context: Context): Boolean {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, LunarClockWidgetProvider::class.java)
            return manager.getAppWidgetIds(component).isNotEmpty()
        }

        fun updateAllWidgetsAsync(context: Context) {
            val appContext = context.applicationContext
            if (!hasActiveWidgets(appContext)) return
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                updateAllWidgetsNow(appContext)
            }
        }

        suspend fun updateAllWidgetsNow(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, LunarClockWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isEmpty()) return
            updateWidgetsInternal(context, manager, ids)
        }

        /**
         * Requests the launcher to pin the Giờ Âm Lịch widget onto the user's home screen (API 26+).
         * Returns true if the system pin dialog was invoked, false if unsupported by the launcher.
         */
        fun requestPinWidget(context: Context): Boolean {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
            val appWidgetManager = AppWidgetManager.getInstance(context)
            if (!appWidgetManager.isRequestPinAppWidgetSupported) return false
            val provider = ComponentName(context, LunarClockWidgetProvider::class.java)
            return try {
                appWidgetManager.requestPinAppWidget(provider, null, null)
            } catch (_: Throwable) {
                false
            }
        }

        /**
         * Aligns a lightweight widget refresh to the next 15-minute Khắc boundary (:00, :15, :30, :45)
         * so Khắc 1/8 and Giờ Âm Lịch stay accurate on the home screen even when voice chimes are off.
         */
        fun scheduleNextQuarterHourRefresh(context: Context) {
            if (!hasActiveWidgets(context)) {
                cancelQuarterHourRefresh(context)
                return
            }
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
                ?: return
            val now = System.currentTimeMillis()
            val cal = GregorianCalendar(HoNgocDucLunarEngine.VIETNAM_TIME_ZONE).apply {
                timeInMillis = now
                set(Calendar.SECOND, 2)
                set(Calendar.MILLISECOND, 0)
            }
            val currentMin = cal.get(Calendar.MINUTE)
            val nextMark = ((currentMin / 15) + 1) * 15
            cal.add(Calendar.MINUTE, nextMark - currentMin)
            if (cal.timeInMillis <= now + 1_000L) {
                cal.add(Calendar.MINUTE, 15)
            }

            val pending = buildTickPendingIntent(context)
            try {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC,
                    cal.timeInMillis,
                    pending
                )
            } catch (_: Throwable) {
            }
        }

        fun cancelQuarterHourRefresh(context: Context) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
                ?: return
            alarmManager.cancel(buildTickPendingIntent(context))
        }

        private fun buildTickPendingIntent(context: Context): PendingIntent {
            val intent = Intent(context.applicationContext, LunarClockWidgetProvider::class.java).apply {
                action = ACTION_WIDGET_TICK
            }
            return PendingIntent.getBroadcast(
                context.applicationContext,
                REQUEST_CODE_TICK_ALARM,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        private suspend fun updateWidgetsInternal(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray
        ) {
            val settings = try {
                SettingsRepository(context).getCurrentSettings()
            } catch (_: Throwable) {
                com.example.data.AppSettings()
            }
            val snapshot = HoNgocDucLunarEngine.getSnapshot()
            val lunar = snapshot.lunarDate
            val lh = snapshot.lunarHour

            val leapLabel = if (lunar.isLeapMonth) " nhuận" else ""
            val specialTag = when {
                lunar.isMung1 -> " • Mùng 1"
                lunar.isRam15 -> " • Rằm"
                else -> ""
            }
            val lunarSummary = "Âm: ${lunar.dayDisplay} thg ${lunar.month}$leapLabel • ${snapshot.canChi.yearCanChi}$specialTag"
            val hourSummary = "Giờ ${lh.canChiName} (${lh.startHour}h–${lh.endHour}h) • ${lh.khacLabel}"
            val solarSummary = "${snapshot.solarDate.vietnameseWeekday}, ${snapshot.solarDate.shortDateString}"
            val dayCanChiSummary = "Ngày ${snapshot.canChi.dayCanChi}"

            val openAppIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openAppPending = PendingIntent.getActivity(
                context,
                REQUEST_CODE_OPEN_APP,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val refreshIntent = Intent(context, LunarClockWidgetProvider::class.java).apply {
                action = ACTION_WIDGET_REFRESH
            }
            val refreshPending = PendingIntent.getBroadcast(
                context,
                REQUEST_CODE_REFRESH,
                refreshIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val speakIntent = Intent(context, LunarClockWidgetProvider::class.java).apply {
                action = ACTION_WIDGET_SPEAK_NOW
            }
            val speakPending = PendingIntent.getBroadcast(
                context,
                REQUEST_CODE_SPEAK,
                speakIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            for (widgetId in appWidgetIds) {
                val views = RemoteViews(context.packageName, R.layout.widget_lunar_clock)

                // Match user's 24h / 12h clock display preference on TextClock
                val clockFormat = if (settings.is24HourDisplay) "HH:mm" else "hh:mm a"
                views.setCharSequence(R.id.widget_text_clock, "setFormat24Hour", clockFormat)
                views.setCharSequence(R.id.widget_text_clock, "setFormat12Hour", clockFormat)

                views.setTextViewText(R.id.widget_solar_date, solarSummary)
                views.setTextViewText(R.id.widget_lunar_date, lunarSummary)
                views.setTextViewText(R.id.widget_lunar_hour, hourSummary)
                views.setTextViewText(R.id.widget_day_canchi, dayCanChiSummary)

                if (lh.isHoangDao) {
                    views.setTextViewText(R.id.widget_dao_badge, "Hoàng Đạo")
                    views.setInt(
                        R.id.widget_dao_badge,
                        "setBackgroundResource",
                        R.drawable.widget_badge_hoang_dao
                    )
                    views.setTextColor(
                        R.id.widget_dao_badge,
                        ContextCompat.getColor(context, R.color.widget_hoang_dao_text)
                    )
                } else {
                    views.setTextViewText(R.id.widget_dao_badge, "Hắc Đạo")
                    views.setInt(
                        R.id.widget_dao_badge,
                        "setBackgroundResource",
                        R.drawable.widget_badge_hac_dao
                    )
                    views.setTextColor(
                        R.id.widget_dao_badge,
                        ContextCompat.getColor(context, R.color.widget_hac_dao_text)
                    )
                }

                views.setOnClickPendingIntent(R.id.widget_root, openAppPending)
                views.setOnClickPendingIntent(R.id.widget_btn_refresh, refreshPending)
                views.setOnClickPendingIntent(R.id.widget_btn_speak, speakPending)

                appWidgetManager.updateAppWidget(widgetId, views)
            }
        }
    }
}
