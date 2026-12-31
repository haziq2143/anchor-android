package com.anchor.app.service

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ProgressCardExporter {

    fun shareProgressCard(
        context: Context,
        userName: String,
        cleanDays: Long,
        cleanHours: Long,
        level: Int,
        totalXp: Int,
        focusMinutes: Int,
        winDays: Int,
        totalDzikir: Int
    ): Result<Unit> = runCatching {
        val file = renderCard(
            context = context,
            userName = userName,
            cleanDays = cleanDays,
            cleanHours = cleanHours,
            level = level,
            totalXp = totalXp,
            focusMinutes = focusMinutes,
            winDays = winDays,
            totalDzikir = totalDzikir
        )
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(
                Intent.EXTRA_TEXT,
                "Update progres Anchor: $cleanDays hari bersih ($cleanHours jam) · Lv.$level · $totalXp XP. Bismillah istiqamah!"
            )
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(
            Intent.createChooser(shareIntent, "Bagikan Kartu Progres Anchor").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        )
    }

    private fun renderCard(
        context: Context,
        userName: String,
        cleanDays: Long,
        cleanHours: Long,
        level: Int,
        totalXp: Int,
        focusMinutes: Int,
        winDays: Int,
        totalDzikir: Int
    ): File {
        val width = 1080
        val height = 1350
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                intArrayOf(
                    Color.parseColor("#F4FBF9"),
                    Color.parseColor("#E3F4F0"),
                    Color.parseColor("#EAF2F6")
                ),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // Subtle decorative orbs
        val orb1 = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#2234C6AA") }
        canvas.drawCircle(180f, 220f, 260f, orb1)
        val orb2 = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#18F0AD43") }
        canvas.drawCircle(920f, 1120f, 300f, orb2)

        // Main white card
        val cardRect = RectF(72f, 96f, width - 72f, height - 96f)
        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#140C3D34")
        }
        canvas.drawRoundRect(RectF(72f, 112f, width - 72f, height - 80f), 64f, 64f, shadowPaint)

        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        canvas.drawRoundRect(cardRect, 64f, 64f, cardPaint)

        // Brand badge
        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#E2F6F2") }
        canvas.drawRoundRect(RectF(360f, 168f, 720f, 232f), 32f, 32f, badgePaint)

        val badgeText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#14967F")
            textSize = 30f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.08f
        }
        canvas.drawText("ANCHOR • PROGRES", width / 2f, 211f, badgeText)

        // Greeting + Date
        val dateStr = SimpleDateFormat("dd MMMM yyyy", Locale.forLanguageTag("id-ID")).format(Date())
        val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#101D22")
            textSize = 46f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(userName.ifBlank { "Sahabat Anchor" }, width / 2f, 310f, namePaint)

        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#6B7F87")
            textSize = 28f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(dateStr, width / 2f, 355f, subPaint)

        // Central streak ring
        val cx = width / 2f
        val cy = 615f
        val radius = 195f
        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#EDF4F2")
            style = Paint.Style.STROKE
            strokeWidth = 32f
        }
        canvas.drawCircle(cx, cy, radius, trackPaint)

        val progressShader = LinearGradient(
            cx - radius, cy - radius, cx + radius, cy + radius,
            Color.parseColor("#14967F"), Color.parseColor("#34C6AA"), Shader.TileMode.CLAMP
        )
        val nextGoal = listOf(1L, 3L, 7L, 14L, 30L, 60L, 90L, 180L, 365L).firstOrNull { cleanDays < it } ?: 365L
        val sweep = ((cleanDays.toFloat() / nextGoal.toFloat()).coerceIn(0.06f, 1f)) * 360f
        val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = progressShader
            style = Paint.Style.STROKE
            strokeWidth = 32f
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawArc(RectF(cx - radius, cy - radius, cx + radius, cy + radius), -90f, sweep, false, arcPaint)

        val bigNumPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#101D22")
            textSize = 136f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("$cleanDays", cx, cy + 28f, bigNumPaint)

        val daysLabel = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#14967F")
            textSize = 36f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("HARI BERSIH", cx, cy + 84f, daysLabel)

        val hoursSub = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#6B7F87")
            textSize = 26f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("+ $cleanHours jam • Target $nextGoal hari", cx, cy + 124f, hoursSub)

        // Stat grid (2x2)
        val stats = listOf(
            Triple("LEVEL & XP", "Lv.$level · $totalXp", "#FFF4E0" to "#D4881C"),
            Triple("TOTAL FOKUS", "${focusMinutes} menit", "#E2F6F2" to "#14967F"),
            Triple("WIN DAYS", "$winDays hari", "#E6F4FD" to "#2D83B8"),
            Triple("TOTAL DZIKIR", "$totalDzikir×", "#F1F5F4" to "#101D22")
        )
        val startX = 128f
        val startY = 880f
        val boxW = 396f
        val boxH = 126f
        val gap = 32f
        val tilePaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val tileLabel = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 22f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            letterSpacing = 0.06f
        }
        val tileVal = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#101D22")
            textSize = 40f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        stats.forEachIndexed { idx, (label, value, colors) ->
            val col = idx % 2
            val row = idx / 2
            val left = startX + col * (boxW + gap)
            val top = startY + row * (boxH + gap)
            tilePaint.color = Color.parseColor(colors.first)
            canvas.drawRoundRect(RectF(left, top, left + boxW, top + boxH), 28f, 28f, tilePaint)
            tileLabel.color = Color.parseColor(colors.second)
            canvas.drawText(label, left + 28f, top + 46f, tileLabel)
            canvas.drawText(value, left + 28f, top + 96f, tileVal)
        }

        // Footer note
        val footPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#8CA0A8")
            textSize = 24f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("Satu langkah kecil setiap hari. Data jurnal pribadi tidak disertakan.", width / 2f, 1200f, footPaint)

        val outFile = File(context.cacheDir, "anchor_progress_card.png")
        FileOutputStream(outFile).use { fos ->
            bmp.compress(Bitmap.CompressFormat.PNG, 95, fos)
        }
        bmp.recycle()
        return outFile
    }
}
