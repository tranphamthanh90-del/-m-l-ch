package com.example.background

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.speech.tts.TextToSpeech
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

data class SystemPermissionStatus(
    val exactAlarmGranted: Boolean,
    val ignoringBatteryOptimizations: Boolean,
    val notificationsGranted: Boolean
)

/**
 * Checks runtime/system permission statuses and opens exact Android settings screens
 * using zero-permission Play-compliant Intents.
 */
object SystemPermissionsHelper {

    fun checkStatus(context: Context): SystemPermissionStatus {
        val exactAlarm = AlarmScheduler.canScheduleExactAlarms(context)
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val batteryUnrestricted = pm?.isIgnoringBatteryOptimizations(context.packageName) ?: true

        val notifGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED &&
                NotificationManagerCompat.from(context).areNotificationsEnabled()
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }

        return SystemPermissionStatus(
            exactAlarmGranted = exactAlarm,
            ignoringBatteryOptimizations = batteryUnrestricted,
            notificationsGranted = notifGranted
        )
    }

    fun openExactAlarmSettings(context: Context) {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                data = Uri.parse("package:${context.packageName}")
            }
        } else {
            appDetailsIntent(context)
        }
        launchSafely(context, intent, appDetailsIntent(context))
    }

    fun openBatteryOptimizationSettings(context: Context) {
        val primary = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
        launchSafely(context, primary, appDetailsIntent(context))
    }

    fun openNotificationSettings(context: Context) {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            }
        } else {
            appDetailsIntent(context)
        }
        launchSafely(context, intent, appDetailsIntent(context))
    }

    fun openTtsSettings(context: Context) {
        val primary = Intent("com.android.settings.TTS_SETTINGS")
        val secondary = Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA)
        val fallback = Intent(Settings.ACTION_SETTINGS)
        if (!tryStart(context, primary)) {
            if (!tryStart(context, secondary)) {
                tryStart(context, fallback)
            }
        }
    }

    private fun appDetailsIntent(context: Context): Intent {
        return Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:${context.packageName}")
        }
    }

    private fun launchSafely(context: Context, primary: Intent, fallback: Intent) {
        if (!tryStart(context, primary)) {
            tryStart(context, fallback)
        }
    }

    private fun tryStart(context: Context, intent: Intent): Boolean {
        return try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            true
        } catch (_: Throwable) {
            false
        }
    }
}
