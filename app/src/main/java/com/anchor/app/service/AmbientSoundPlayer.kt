package com.anchor.app.service

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.concurrent.thread
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

enum class AmbientSound(val label: String) {
    NONE("Mati"),
    RAIN("Hujan"),
    WHITE_NOISE("White Noise"),
    LOFI("Lo-fi Drone")
}

class AmbientSoundPlayer {
    @Volatile
    private var playingSound: AmbientSound = AmbientSound.NONE
    @Volatile
    private var isPlaying = false
    private var audioThread: Thread? = null
    private var audioTrack: AudioTrack? = null

    fun current(): AmbientSound = playingSound

    fun play(sound: AmbientSound) {
        stop()
        if (sound == AmbientSound.NONE) return
        playingSound = sound
        isPlaying = true

        audioThread = thread(start = true, isDaemon = true, name = "AnchorAmbientAudio") {
            val sampleRate = 22050
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(4096)

            val track = runCatching {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            }.getOrNull() ?: return@thread

            audioTrack = track
            runCatching { track.play() }

            val buffer = ShortArray(1024)
            var lastOut = 0.0
            var phase1 = 0.0
            var phase2 = 0.0
            var phase3 = 0.0
            var swellPhase = 0.0

            while (isPlaying) {
                for (i in buffer.indices) {
                    val sample = when (sound) {
                        AmbientSound.WHITE_NOISE -> {
                            (Random.nextDouble(-1.0, 1.0) * 0.14)
                        }
                        AmbientSound.RAIN -> {
                            // Filtered brown/pink noise with gentle swell
                            val white = Random.nextDouble(-1.0, 1.0)
                            lastOut = (lastOut + (0.045 * white)) / 1.045
                            swellPhase += 2.0 * PI * 0.12 / sampleRate
                            val swell = 0.72 + 0.28 * sin(swellPhase)
                            (lastOut * 1.45 * swell).coerceIn(-0.4, 0.4)
                        }
                        AmbientSound.LOFI -> {
                            // Warm A-minor 7th soft drone pad
                            phase1 += 2.0 * PI * 110.0 / sampleRate
                            phase2 += 2.0 * PI * 164.81 / sampleRate
                            phase3 += 2.0 * PI * 261.63 / sampleRate
                            swellPhase += 2.0 * PI * 0.18 / sampleRate
                            val amp = 0.09 * (0.8 + 0.2 * sin(swellPhase))
                            val vinyl = Random.nextDouble(-1.0, 1.0) * 0.008
                            (sin(phase1) * 0.5 + sin(phase2) * 0.3 + sin(phase3) * 0.2) * amp + vinyl
                        }
                        AmbientSound.NONE -> 0.0
                    }
                    buffer[i] = (sample * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                }
                runCatching { track.write(buffer, 0, buffer.size) }.onFailure { return@thread }
            }
        }
    }

    fun stop() {
        isPlaying = false
        playingSound = AmbientSound.NONE
        audioTrack?.let {
            runCatching {
                it.pause()
                it.flush()
                it.stop()
                it.release()
            }
        }
        audioTrack = null
        audioThread = null
    }
}
