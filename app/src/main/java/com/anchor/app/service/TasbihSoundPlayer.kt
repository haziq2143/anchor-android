package com.anchor.app.service

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.concurrent.thread
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * 100% offline procedural tasbih click & soft completion chime using AudioTrack.
 */
class TasbihSoundPlayer {

    private val sampleRate = 22050

    fun playBeadClick() {
        thread(start = true, isDaemon = true, name = "AnchorTasbihClick") {
            val count = (sampleRate * 0.045).toInt()
            val samples = ShortArray(count)
            for (i in 0 until count) {
                val t = i.toDouble() / sampleRate
                // Soft warm wooden click (short decaying low-mid sine + harmonic)
                val env = exp(-t * 95.0)
                val wave = sin(2.0 * PI * 420.0 * t) * 0.65 + sin(2.0 * PI * 860.0 * t) * 0.35
                samples[i] = (wave * env * 0.42 * Short.MAX_VALUE).toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
            playOnce(samples)
        }
    }

    fun playStageChime() {
        thread(start = true, isDaemon = true, name = "AnchorTasbihChime") {
            val count = (sampleRate * 0.72).toInt()
            val samples = ShortArray(count)
            for (i in 0 until count) {
                val t = i.toDouble() / sampleRate
                // Calm resonant fifth chime (C5 + G5)
                val env1 = exp(-t * 4.5)
                val env2 = exp(-(t - 0.08).coerceAtLeast(0.0) * 5.0) * if (t >= 0.08) 1.0 else 0.0
                val wave = sin(2.0 * PI * 523.25 * t) * env1 * 0.55 +
                    sin(2.0 * PI * 783.99 * t) * env2 * 0.40 +
                    sin(2.0 * PI * 1046.50 * t) * env2 * 0.15
                samples[i] = (wave * 0.35 * Short.MAX_VALUE).toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
            playOnce(samples)
        }
    }

    private fun playOnce(samples: ShortArray) {
        val byteSize = samples.size * 2
        val track = runCatching {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(byteSize.coerceAtLeast(1024))
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
        }.getOrNull() ?: return

        runCatching {
            track.write(samples, 0, samples.size)
            track.play()
            Thread.sleep((samples.size * 1000L / sampleRate) + 80L)
        }
        runCatching { track.release() }
    }
}
