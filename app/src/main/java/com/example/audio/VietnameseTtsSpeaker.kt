package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import java.util.UUID

/**
 * Offline Vietnamese TextToSpeech speaker with AudioFocus management and Alarm/Media stream routing.
 */
object VietnameseTtsSpeaker {

    private val VIETNAMESE_VN = Locale("vi", "VN")
    private val VIETNAMESE_BASE = Locale("vi")

    suspend fun speak(
        context: Context,
        text: String,
        speechRate: Float,
        useAlarmStream: Boolean
    ): Boolean {
        val appContext = context.applicationContext
        val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val usage = if (useAlarmStream) AudioAttributes.USAGE_ALARM else AudioAttributes.USAGE_MEDIA
        val streamType = if (useAlarmStream) AudioManager.STREAM_ALARM else AudioManager.STREAM_MUSIC

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(usage)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build()

        var focusRequest: AudioFocusRequest? = null
        try {
            if (audioManager != null) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    focusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                        .setAudioAttributes(audioAttributes)
                        .setWillPauseWhenDucked(false)
                        .build()
                    audioManager.requestAudioFocus(focusRequest)
                } else {
                    @Suppress("DEPRECATION")
                    audioManager.requestAudioFocus(
                        null,
                        streamType,
                        AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK
                    )
                }
            }

            val initDeferred = CompletableDeferred<Int>()
            var ttsRef: TextToSpeech? = null
            try {
                ttsRef = TextToSpeech(appContext) { status ->
                    if (!initDeferred.isCompleted) {
                        initDeferred.complete(status)
                    }
                }
                val initStatus = withTimeoutOrNull(6_000L) { initDeferred.await() }
                if (initStatus != TextToSpeech.SUCCESS) {
                    return false
                }

                val tts = ttsRef
                val langResult = tts.setLanguage(VIETNAMESE_VN)
                if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
                    tts.setLanguage(VIETNAMESE_BASE)
                }
                tts.setAudioAttributes(audioAttributes)
                tts.setSpeechRate(speechRate.coerceIn(0.6f, 1.6f))
                tts.setPitch(1.0f)

                val utteranceId = "gio_am_lich_${UUID.randomUUID()}"
                val doneDeferred = CompletableDeferred<Boolean>()

                tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(id: String?) = Unit
                    override fun onDone(id: String?) {
                        if (id == utteranceId && !doneDeferred.isCompleted) {
                            doneDeferred.complete(true)
                        }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(id: String?) {
                        if (id == utteranceId && !doneDeferred.isCompleted) {
                            doneDeferred.complete(false)
                        }
                    }

                    override fun onError(id: String?, errorCode: Int) {
                        if (id == utteranceId && !doneDeferred.isCompleted) {
                            doneDeferred.complete(false)
                        }
                    }
                })

                val params = Bundle().apply {
                    putInt(TextToSpeech.Engine.KEY_PARAM_STREAM, streamType)
                }
                val speakResult = tts.speak(text, TextToSpeech.QUEUE_FLUSH, params, utteranceId)
                if (speakResult != TextToSpeech.SUCCESS) {
                    return false
                }

                return withTimeoutOrNull(25_000L) { doneDeferred.await() } ?: false
            } finally {
                try {
                    ttsRef?.stop()
                } catch (_: Throwable) {
                }
                try {
                    ttsRef?.shutdown()
                } catch (_: Throwable) {
                }
            }
        } finally {
            try {
                if (audioManager != null) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && focusRequest != null) {
                        audioManager.abandonAudioFocusRequest(focusRequest)
                    } else {
                        @Suppress("DEPRECATION")
                        audioManager.abandonAudioFocus(null)
                    }
                }
            } catch (_: Throwable) {
            }
        }
    }
}
