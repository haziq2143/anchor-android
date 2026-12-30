package com.anchor.app.service

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import com.anchor.app.data.local.LocalMediaStorage
import java.io.File

class VoiceNoteManager(private val context: Context) {

    private var recorder: MediaRecorder? = null
    private var player: MediaPlayer? = null
    private var recordingFile: File? = null

    fun startRecording(): String? {
        stopRecording()
        val file = LocalMediaStorage.createVoiceNoteFile(context)
        recordingFile = file
        return runCatching {
            val r = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            r.setAudioSource(MediaRecorder.AudioSource.MIC)
            r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            r.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            r.setAudioEncodingBitRate(96_000)
            r.setAudioSamplingRate(44_100)
            r.setMaxDuration(20_000) // max 20 seconds
            r.setOutputFile(file.absolutePath)
            r.prepare()
            r.start()
            recorder = r
            file.absolutePath
        }.getOrNull()
    }

    fun stopRecording(): String? {
        val path = recordingFile?.absolutePath
        recorder?.let {
            runCatching {
                it.stop()
            }
            runCatching { it.release() }
        }
        recorder = null
        recordingFile = null
        return path?.takeIf { File(it).exists() && File(it).length() > 0L }
    }

    fun play(path: String, onFinished: () -> Unit = {}) {
        stopPlaying()
        val file = File(path)
        if (!file.exists()) {
            onFinished()
            return
        }
        runCatching {
            val mp = MediaPlayer()
            mp.setDataSource(file.absolutePath)
            mp.setOnCompletionListener {
                stopPlaying()
                onFinished()
            }
            mp.setOnErrorListener { _, _, _ ->
                stopPlaying()
                onFinished()
                true
            }
            mp.prepare()
            mp.start()
            player = mp
        }.onFailure {
            onFinished()
        }
    }

    fun stopPlaying() {
        player?.let {
            runCatching {
                if (it.isPlaying) it.stop()
                it.release()
            }
        }
        player = null
    }

    fun release() {
        stopRecording()
        stopPlaying()
    }
}
