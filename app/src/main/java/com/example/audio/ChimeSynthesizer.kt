package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.data.ChimeStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin

/**
 * Pure offline chime synthesizer using Android AudioTrack (16-bit PCM, 44.1kHz).
 * Generates gentle Vietnamese-inspired harmonic chimes without any external media files.
 */
object ChimeSynthesizer {

    private const val SAMPLE_RATE = 44100

    suspend fun play(style: ChimeStyle, useAlarmStream: Boolean) {
        if (style == ChimeStyle.NONE) return
        withContext(Dispatchers.IO) {
            val pcm = synthesizePcm(style)
            if (pcm.isEmpty()) return@withContext

            val usage = if (useAlarmStream) {
                AudioAttributes.USAGE_ALARM
            } else {
                AudioAttributes.USAGE_MEDIA
            }

            val attributes = AudioAttributes.Builder()
                .setUsage(usage)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()

            val format = AudioFormat.Builder()
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setSampleRate(SAMPLE_RATE)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                .build()

            val bufferSizeBytes = pcm.size * 2
            var track: AudioTrack? = null
            try {
                track = AudioTrack.Builder()
                    .setAudioAttributes(attributes)
                    .setAudioFormat(format)
                    .setBufferSizeInBytes(bufferSizeBytes)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                val written = track.write(pcm, 0, pcm.size)
                if (written > 0) {
                    track.play()
                    val durationMs = (pcm.size * 1000L) / SAMPLE_RATE
                    delay(durationMs + 80L)
                }
            } catch (_: Throwable) {
                // Gracefully ignore audio hardware unavailability (e.g. headless test environments)
            } finally {
                try {
                    track?.stop()
                } catch (_: Throwable) {
                }
                try {
                    track?.release()
                } catch (_: Throwable) {
                }
            }
        }
    }

    internal fun synthesizePcm(style: ChimeStyle): ShortArray {
        return when (style) {
            ChimeStyle.TEMPLE_BELL -> buildTempleBell()
            ChimeStyle.BAMBOO_CHIME -> buildBambooChime()
            ChimeStyle.JADE_CHIME -> buildJadeChime()
            ChimeStyle.DOUBLE_PING -> buildDoublePing()
            ChimeStyle.NONE -> ShortArray(0)
        }
    }

    /**
     * Warm bronze temple bell: fundamental 432 Hz + gentle metallic partials with smooth exponential decay.
     */
    private fun buildTempleBell(): ShortArray {
        val durationSec = 1.45
        val totalSamples = (SAMPLE_RATE * durationSec).toInt()
        val samples = ShortArray(totalSamples)
        val f0 = 432.0

        for (i in 0 until totalSamples) {
            val t = i.toDouble() / SAMPLE_RATE
            val attack = min(1.0, t / 0.012)
            val env1 = exp(-2.7 * t)
            val env2 = exp(-5.2 * t)
            val env3 = exp(-8.5 * t)

            val signal =
                0.56 * env1 * sin(2.0 * PI * f0 * t) +
                    0.26 * env2 * sin(2.0 * PI * (f0 * 2.003) * t) +
                    0.12 * env3 * sin(2.0 * PI * (f0 * 2.996) * t) +
                    0.06 * env3 * sin(2.0 * PI * (f0 * 4.18) * t)

            val fadeOut = if (i > totalSamples - 1200) {
                (totalSamples - i).toDouble() / 1200.0
            } else 1.0

            val value = (signal * attack * fadeOut * 0.55 * Short.MAX_VALUE)
                .toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            samples[i] = value.toShort()
        }
        return samples
    }

    /**
     * Airy Vietnamese pentatonic two-note bamboo wind chime (D5 -> A5).
     */
    private fun buildBambooChime(): ShortArray {
        val durationSec = 1.25
        val totalSamples = (SAMPLE_RATE * durationSec).toInt()
        val samples = ShortArray(totalSamples)

        val note1Start = 0.0
        val note2Start = 0.28

        for (i in 0 until totalSamples) {
            val t = i.toDouble() / SAMPLE_RATE
            var mix = 0.0

            if (t >= note1Start) {
                val dt = t - note1Start
                val attack = min(1.0, dt / 0.01)
                val env = exp(-4.8 * dt)
                mix += attack * env * (
                    0.75 * sin(2.0 * PI * 587.33 * dt) +
                        0.25 * sin(2.0 * PI * 1174.66 * dt) * exp(-4.0 * dt)
                    )
            }
            if (t >= note2Start) {
                val dt = t - note2Start
                val attack = min(1.0, dt / 0.01)
                val env = exp(-4.2 * dt)
                mix += attack * env * (
                    0.72 * sin(2.0 * PI * 880.0 * dt) +
                        0.28 * sin(2.0 * PI * 1760.0 * dt) * exp(-4.5 * dt)
                    )
            }

            val fadeOut = if (i > totalSamples - 1000) {
                (totalSamples - i).toDouble() / 1000.0
            } else 1.0

            val value = (mix * fadeOut * 0.45 * Short.MAX_VALUE)
                .toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            samples[i] = value.toShort()
        }
        return samples
    }

    /**
     * Crystalline Jade Chime (C5 - E5 - G5 gentle ascending arpeggio).
     */
    private fun buildJadeChime(): ShortArray {
        val durationSec = 1.35
        val totalSamples = (SAMPLE_RATE * durationSec).toInt()
        val samples = ShortArray(totalSamples)
        val notes = listOf(523.25 to 0.0, 659.25 to 0.18, 783.99 to 0.36)

        for (i in 0 until totalSamples) {
            val t = i.toDouble() / SAMPLE_RATE
            var mix = 0.0
            for ((freq, start) in notes) {
                if (t >= start) {
                    val dt = t - start
                    val attack = min(1.0, dt / 0.008)
                    val env = exp(-4.0 * dt)
                    mix += attack * env * (
                        0.8 * sin(2.0 * PI * freq * dt) +
                            0.2 * sin(2.0 * PI * (freq * 2.0) * dt) * exp(-5.0 * dt)
                        )
                }
            }
            val fadeOut = if (i > totalSamples - 1000) {
                (totalSamples - i).toDouble() / 1000.0
            } else 1.0

            val value = (mix * fadeOut * 0.38 * Short.MAX_VALUE)
                .toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            samples[i] = value.toShort()
        }
        return samples
    }

    /**
     * Soft modern double ping (880 Hz -> 1046.5 Hz).
     */
    private fun buildDoublePing(): ShortArray {
        val durationSec = 0.72
        val totalSamples = (SAMPLE_RATE * durationSec).toInt()
        val samples = ShortArray(totalSamples)

        for (i in 0 until totalSamples) {
            val t = i.toDouble() / SAMPLE_RATE
            var mix = 0.0
            if (t in 0.0..0.24) {
                val attack = min(1.0, t / 0.008)
                val env = exp(-12.0 * t)
                mix += attack * env * sin(2.0 * PI * 880.0 * t)
            }
            if (t >= 0.24) {
                val dt = t - 0.24
                val attack = min(1.0, dt / 0.008)
                val env = exp(-9.5 * dt)
                mix += attack * env * sin(2.0 * PI * 1046.5 * dt)
            }
            val fadeOut = if (i > totalSamples - 800) {
                (totalSamples - i).toDouble() / 800.0
            } else 1.0

            val value = (mix * fadeOut * 0.45 * Short.MAX_VALUE)
                .toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            samples[i] = value.toShort()
        }
        return samples
    }
}
