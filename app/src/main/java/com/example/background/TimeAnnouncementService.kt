package com.example.background

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.audio.ChimeSynthesizer
import com.example.audio.VietnameseTtsSpeaker
import com.example.data.AnnouncementLogEntry
import com.example.data.SettingsRepository
import com.example.lunar.HoNgocDucLunarEngine
import com.example.lunar.VietnameseTimeSpeechFormatter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Short-lived mediaPlayback ForegroundService that holds a Partial WakeLock, plays the gentle
 * synthesized AudioTrack chime, speaks the Vietnamese Solar & Lunar time via TextToSpeech,
 * records the log entry, and terminates cleanly.
 */
class TimeAnnouncementService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var currentJob: Job? = null
    private var wakeLock: PowerManager.WakeLock? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        ensureNotificationChannel(this)
        val notification = buildNotification(getString(R.string.notif_service_text))
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceCompat.startForeground(
                    this,
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        } catch (_: Throwable) {
            stopSelf(startId)
            return START_NOT_STICKY
        }

        val isManual = intent?.getBooleanExtra(EXTRA_IS_MANUAL, false) ?: false

        acquireWakeLock()
        currentJob?.cancel()
        currentJob = serviceScope.launch {
            _isSpeaking.value = true
            try {
                val repo = SettingsRepository(applicationContext)
                val settings = repo.getCurrentSettings()
                val nowMillis = System.currentTimeMillis()
                val snapshot = HoNgocDucLunarEngine.getSnapshot(nowMillis)

                val spokenText = VietnameseTimeSpeechFormatter.buildAnnouncementText(
                    snapshot = snapshot,
                    settings = settings,
                    forceIncludeLunarDateIfTopOfHour = true
                )

                // Update notification text to show what is being announced
                val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                nm?.notify(NOTIFICATION_ID, buildNotification(spokenText))

                // 1. Play gentle chime via AudioTrack
                ChimeSynthesizer.play(
                    style = settings.chimeStyle,
                    useAlarmStream = settings.useAlarmStream
                )
                delay(160L)

                // 2. Speak Vietnamese announcement via TextToSpeech
                val ttsSuccess = VietnameseTtsSpeaker.speak(
                    context = applicationContext,
                    text = spokenText,
                    speechRate = settings.speechRate,
                    useAlarmStream = settings.useAlarmStream
                )

                // 3. Persist log (max 8 entries)
                val formattedTime = "%02d:%02d • %s".format(
                    snapshot.hour24,
                    snapshot.minute,
                    snapshot.solarDate.shortDateString
                )
                repo.appendLog(
                    AnnouncementLogEntry(
                        timestampMillis = nowMillis,
                        formattedTime = formattedTime,
                        triggerLabel = if (isManual) "Đọc ngay" else "Tự động",
                        spokenText = spokenText,
                        success = ttsSuccess
                    )
                )
            } finally {
                _isSpeaking.value = false
                releaseWakeLock()
                ServiceCompat.stopForeground(
                    this@TimeAnnouncementService,
                    ServiceCompat.STOP_FOREGROUND_REMOVE
                )
                stopSelf(startId)
            }
        }

        return START_NOT_STICKY
    }

    override fun onDestroy() {
        _isSpeaking.value = false
        currentJob?.cancel()
        serviceScope.cancel()
        releaseWakeLock()
        super.onDestroy()
    }

    private fun acquireWakeLock() {
        if (wakeLock?.isHeld == true) return
        val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return
        wakeLock = pm.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "gioamlich:TimeAnnouncementServiceLock"
        ).apply {
            setReferenceCounted(false)
            acquire(40_000L)
        }
    }

    private fun releaseWakeLock() {
        try {
            if (wakeLock?.isHeld == true) {
                wakeLock?.release()
            }
        } catch (_: Throwable) {
        } finally {
            wakeLock = null
        }
    }

    private fun buildNotification(contentText: String): Notification {
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notif_moon_clock)
            .setContentTitle(getString(R.string.notif_service_title))
            .setContentText(contentText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(contentText))
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setSilent(true)
            .setOngoing(true)
            .setContentIntent(pendingIntent)
            .build()
    }

    companion object {
        const val CHANNEL_ID = "gio_am_lich_announcement_channel"
        private const val NOTIFICATION_ID = 7001
        private const val EXTRA_IS_MANUAL = "extra_is_manual"

        private val _isSpeaking = MutableStateFlow(false)
        val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

        fun ensureNotificationChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                    ?: return
                if (nm.getNotificationChannel(CHANNEL_ID) == null) {
                    val channel = NotificationChannel(
                        CHANNEL_ID,
                        context.getString(R.string.notif_channel_name),
                        NotificationManager.IMPORTANCE_LOW
                    ).apply {
                        description = context.getString(R.string.notif_channel_desc)
                        setSound(null, null)
                        enableVibration(false)
                    }
                    nm.createNotificationChannel(channel)
                }
            }
        }

        fun startAnnouncement(context: Context, isManual: Boolean) {
            val intent = Intent(context.applicationContext, TimeAnnouncementService::class.java).apply {
                putExtra(EXTRA_IS_MANUAL, isManual)
            }
            ContextCompat.startForegroundService(context.applicationContext, intent)
        }
    }
}
