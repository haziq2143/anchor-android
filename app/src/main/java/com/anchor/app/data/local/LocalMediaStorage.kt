package com.anchor.app.data.local

import android.content.Context
import android.net.Uri
import java.io.File
import java.io.FileOutputStream

object LocalMediaStorage {

    private fun mediaDir(context: Context): File {
        return File(context.filesDir, "media").apply { if (!exists()) mkdirs() }
    }

    fun copyUriToInternal(context: Context, uri: Uri, prefix: String, extension: String): String? {
        return runCatching {
            val file = File(mediaDir(context), "${prefix}_${System.currentTimeMillis()}.$extension")
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(file).use { output ->
                    input.copyTo(output)
                }
            } ?: return null
            file.absolutePath
        }.getOrNull()
    }

    fun createVoiceNoteFile(context: Context): File {
        return File(mediaDir(context), "voice_note_${System.currentTimeMillis()}.m4a")
    }

    fun deleteFileIfExists(path: String?) {
        if (path.isNullOrBlank()) return
        runCatching {
            val f = File(path)
            if (f.exists()) f.delete()
        }
    }

    fun saveBackupJson(context: Context, jsonContent: String): File {
        val dir = File(context.filesDir, "backup").apply { if (!exists()) mkdirs() }
        val file = File(dir, "anchor_backup_${System.currentTimeMillis()}.json")
        file.writeText(jsonContent)
        return file
    }
}
