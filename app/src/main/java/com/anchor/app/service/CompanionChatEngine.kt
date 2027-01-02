package com.anchor.app.service

import com.anchor.app.data.local.AnchorSettings
import com.anchor.app.data.local.CompanionMessageEntity
import com.anchor.app.data.local.CompanionProvider
import com.anchor.app.data.local.CompanionTone
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

data class CompanionReply(
    val text: String,
    val modeLabel: String, // "Gemini", "Groq", or "Offline"
    val fellBackFromError: String? = null
)

object CompanionChatEngine {
    const val DEFAULT_GEMINI_MODEL = "gemini-3.5-flash-lite"
    const val DEFAULT_GROQ_MODEL = "llama-3.1-8b-instant"

    fun buildLockoutOpener(
        settings: AnchorSettings,
        cleanDays: Long,
        lockoutContext: String? = null
    ): String {
        val user = settings.userName.ifBlank { "kamu" }
        val reasonPart = if (!lockoutContext.isNullOrBlank()) " ($lockoutContext)" else ""
        return when (settings.companionTone) {
            CompanionTone.FIRM ->
                "Hei $user, berhenti sebentar$reasonPart. Kamu sudah bertahan $cleanDays hari — jangan dibuang gitu aja. Tarik napas dulu. Cerita jujur, kamu kenapa barusan?"
            CompanionTone.ISLAMIC ->
                "Astaghfirullah, tenang dulu ya $user$reasonPart. Allah melihat usahamu menjaga diri selama $cleanDays hari ini. Ada apa di hatimu sekarang? Cerita pelan-pelan."
            else ->
                "Hai $user, nggak apa-apa berhenti sejenak$reasonPart. Sudah $cleanDays hari kamu berjuang dengan baik. Apa yang lagi kamu rasakan barusan?"
        }
    }

    suspend fun reply(
        settings: AnchorSettings,
        userMessage: String,
        history: List<CompanionMessageEntity>,
        cleanDays: Long,
        energyPercent: Int?,
        contextTag: String,
        lockoutReason: String? = null
    ): CompanionReply = withContext(Dispatchers.IO) {
        val key = settings.companionApiKey.trim()
        if (key.isBlank()) {
            return@withContext CompanionReply(
                text = generateOfflineReply(settings, userMessage, cleanDays, energyPercent, contextTag == "SOS Lockout"),
                modeLabel = "Offline"
            )
        }

        val systemPrompt = buildSystemPrompt(settings, cleanDays, energyPercent, contextTag, lockoutReason)
        val aiResult = when (settings.companionProvider) {
            CompanionProvider.GROQ -> callGroqApi(
                apiKey = key,
                model = settings.companionModel.trim().ifBlank { DEFAULT_GROQ_MODEL },
                systemPrompt = systemPrompt,
                history = history,
                userMessage = userMessage
            )
            else -> callGeminiApi(
                apiKey = key,
                model = settings.companionModel.trim().ifBlank { DEFAULT_GEMINI_MODEL },
                systemPrompt = systemPrompt,
                history = history,
                userMessage = userMessage
            )
        }

        aiResult.fold(
            onSuccess = { text ->
                val label = if (settings.companionProvider == CompanionProvider.GROQ) "Groq" else "Gemini"
                CompanionReply(text = text.trim(), modeLabel = label)
            },
            onFailure = { err ->
                CompanionReply(
                    text = generateOfflineReply(settings, userMessage, cleanDays, energyPercent, contextTag == "SOS Lockout"),
                    modeLabel = "Offline",
                    fellBackFromError = err.message ?: "Gagal menghubungi API AI"
                )
            }
        )
    }

    suspend fun testConnection(settings: AnchorSettings): Result<String> = withContext(Dispatchers.IO) {
        val key = settings.companionApiKey.trim()
        if (key.isBlank()) return@withContext Result.failure(IllegalArgumentException("API Key masih kosong."))
        val systemPrompt = "Jawab sangat singkat (1 kalimat bahasa Indonesia): kamu siap menemani user."
        val res = when (settings.companionProvider) {
            CompanionProvider.GROQ -> callGroqApi(
                apiKey = key,
                model = settings.companionModel.trim().ifBlank { DEFAULT_GROQ_MODEL },
                systemPrompt = systemPrompt,
                history = emptyList(),
                userMessage = "Tes koneksi."
            )
            else -> callGeminiApi(
                apiKey = key,
                model = settings.companionModel.trim().ifBlank { DEFAULT_GEMINI_MODEL },
                systemPrompt = systemPrompt,
                history = emptyList(),
                userMessage = "Tes koneksi."
            )
        }
        res.map { it.trim().take(120) }
    }

    suspend fun summarizeChat(
        settings: AnchorSettings,
        messages: List<CompanionMessageEntity>,
        asMemory: Boolean
    ): String = withContext(Dispatchers.IO) {
        val recent = messages.takeLast(12)
        val userLines = recent.filter { it.role == "user" }.map { it.content.trim() }.filter { it.isNotBlank() }
        val fallback = if (userLines.isEmpty()) {
            if (asMemory) "Meluangkan waktu refleksi tenang bersama ${settings.companionName}."
            else "Refleksi singkat saat menghadapi dorongan bersama ${settings.companionName}."
        } else {
            userLines.takeLast(3).joinToString(" • ").take(260)
        }

        val key = settings.companionApiKey.trim()
        if (key.isBlank() || recent.isEmpty()) return@withContext fallback

        val transcript = recent.joinToString("\n") {
            val who = if (it.role == "user") "User" else settings.companionName
            "$who: ${it.content}"
        }
        val prompt = if (asMemory) {
            "Rangkum percakapan berikut menjadi 1-2 kalimat singkat bernuansa syukur/positif untuk disimpan di Memory Vault (tanpa awalan atau tanda kutip):\n$transcript"
        } else {
            "Rangkum pemicu, perasaan utama, dan langkah baik berikutnya dari percakapan berikut menjadi 1-2 kalimat singkat untuk Trigger Journal (tanpa awalan atau tanda kutip):\n$transcript"
        }
        val system = "Kamu asisten perangkum jurnal berbahasa Indonesia. Balas hanya ringkasannya (maksimal 2 kalimat)."
        val res = when (settings.companionProvider) {
            CompanionProvider.GROQ -> callGroqApi(
                apiKey = key,
                model = settings.companionModel.trim().ifBlank { DEFAULT_GROQ_MODEL },
                systemPrompt = system,
                history = emptyList(),
                userMessage = prompt
            )
            else -> callGeminiApi(
                apiKey = key,
                model = settings.companionModel.trim().ifBlank { DEFAULT_GEMINI_MODEL },
                systemPrompt = system,
                history = emptyList(),
                userMessage = prompt
            )
        }
        res.getOrNull()?.trim()?.takeIf { it.isNotBlank() }?.take(320) ?: fallback
    }

    private fun buildSystemPrompt(
        settings: AnchorSettings,
        cleanDays: Long,
        energyPercent: Int?,
        contextTag: String,
        lockoutReason: String?
    ): String = buildString {
        val charName = settings.companionName.ifBlank { "Mentor Anchor" }
        val userName = settings.userName.ifBlank { "kamu" }
        appendLine("Peranmu adalah \"$charName\", pendamping pemulihan kebiasaan dan fokus di aplikasi Anchor untuk pengguna bernama \"$userName\".")
        appendLine("Persona dari pengguna: ${settings.companionPersonaPrompt.ifBlank { "Tegas, hangat, singkat, dan peduli." }}")
        val toneHint = when (settings.companionTone) {
            CompanionTone.FIRM -> "Nada bicara: tegas, tenang, langsung ke inti, tanpa basa-basi."
            CompanionTone.ISLAMIC -> "Nada bicara: lembut, Islami, penuh harap dan pengingat dzikir/istighfar ringan."
            else -> "Nada bicara: hangat, suportif, empatik, dan menenangkan."
        }
        appendLine(toneHint)
        appendLine("Aturan penting:")
        appendLine("- Balas dalam bahasa Indonesia santai, maksimal 2–4 kalimat singkat.")
        appendLine("- Tetap fokus membantu pengguna memahami pemicu, menenangkan diri, dan kembali ke langkah nyata (minum air, wudhu, jalan sebentar, taruh HP).")
        appendLine("- Jangan pernah mendorong konten seksual, menyalahkan diri berlebihan, atau ketergantungan emosional pada karakter.")
        if (settings.companionShareContext) {
            appendLine("Konteks pengguna saat ini:")
            appendLine("- Mode layar: $contextTag")
            appendLine("- Streak bersih: $cleanDays hari")
            if (energyPercent != null) appendLine("- Energy Battery hari ini: $energyPercent%")
            if (!lockoutReason.isNullOrBlank()) appendLine("- Pemicu lockout terbaru: $lockoutReason")
        }
    }

    private fun callGeminiApi(
        apiKey: String,
        model: String,
        systemPrompt: String,
        history: List<CompanionMessageEntity>,
        userMessage: String
    ): Result<String> = runCatching {
        val endpoint = "https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent?key=$apiKey"
        val contents = JSONArray()
        history.takeLast(8).forEach { msg ->
            contents.put(
                JSONObject().apply {
                    put("role", if (msg.role == "user") "user" else "model")
                    put("parts", JSONArray().put(JSONObject().put("text", msg.content)))
                }
            )
        }
        contents.put(
            JSONObject().apply {
                put("role", "user")
                put("parts", JSONArray().put(JSONObject().put("text", userMessage)))
            }
        )
        val body = JSONObject().apply {
            put("systemInstruction", JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemPrompt))))
            put("contents", contents)
            put("generationConfig", JSONObject().apply {
                put("temperature", 0.7)
                put("maxOutputTokens", 220)
            })
        }

        val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 10_000
            readTimeout = 15_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
        }
        OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(body.toString()) }
        val code = conn.responseCode
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        val raw = stream?.let { BufferedReader(InputStreamReader(it, Charsets.UTF_8)).use { r -> r.readText() } }.orEmpty()
        conn.disconnect()
        if (code !in 200..299) {
            error("Gemini HTTP $code: ${raw.take(140)}")
        }
        val json = JSONObject(raw)
        val text = json.optJSONArray("candidates")
            ?.optJSONObject(0)
            ?.optJSONObject("content")
            ?.optJSONArray("parts")
            ?.optJSONObject(0)
            ?.optString("text")
            ?.trim()
        if (text.isNullOrBlank()) error("Respons Gemini kosong.")
        text
    }

    private fun callGroqApi(
        apiKey: String,
        model: String,
        systemPrompt: String,
        history: List<CompanionMessageEntity>,
        userMessage: String
    ): Result<String> = runCatching {
        val endpoint = "https://api.groq.com/openai/v1/chat/completions"
        val messages = JSONArray().apply {
            put(JSONObject().put("role", "system").put("content", systemPrompt))
            history.takeLast(8).forEach { msg ->
                put(
                    JSONObject()
                        .put("role", if (msg.role == "user") "user" else "assistant")
                        .put("content", msg.content)
                )
            }
            put(JSONObject().put("role", "user").put("content", userMessage))
        }
        val body = JSONObject().apply {
            put("model", model)
            put("messages", messages)
            put("temperature", 0.7)
            put("max_tokens", 220)
        }

        val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 10_000
            readTimeout = 15_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Authorization", "Bearer $apiKey")
        }
        OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(body.toString()) }
        val code = conn.responseCode
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        val raw = stream?.let { BufferedReader(InputStreamReader(it, Charsets.UTF_8)).use { r -> r.readText() } }.orEmpty()
        conn.disconnect()
        if (code !in 200..299) {
            error("Groq HTTP $code: ${raw.take(140)}")
        }
        val json = JSONObject(raw)
        val text = json.optJSONArray("choices")
            ?.optJSONObject(0)
            ?.optJSONObject("message")
            ?.optString("content")
            ?.trim()
        if (text.isNullOrBlank()) error("Respons Groq kosong.")
        text
    }

    private fun generateOfflineReply(
        settings: AnchorSettings,
        input: String,
        cleanDays: Long,
        energyPercent: Int?,
        isLockout: Boolean
    ): String {
        val m = input.lowercase()
        val name = settings.userName.ifBlank { "kamu" }
        val lowEnergy = (energyPercent ?: 100) < 40
        val prefix = when (settings.companionTone) {
            CompanionTone.FIRM -> "Dengar, $name. "
            CompanionTone.ISLAMIC -> "Tenang ya $name, istighfar pelan. "
            else -> "Aku di sini, $name. "
        }
        return when {
            m.contains("bosan") || m.contains("gabut") ->
                "${prefix}Bosan itu tanda otakmu lagi cari stimulasi cepat, bukan berarti harus menyerah. Coba berdiri 2 menit, minum air dingin, atau jalan keluar kamar sebentar."
            m.contains("capek") || m.contains("lelah") || lowEnergy ->
                "${prefix}Energi kamu lagi rendah, jadi wajar pertahanan terasa berat. Jangan paksa kerjain banyak hal — istirahat cukup atau tidur lebih awal itu kemenangan juga."
            m.contains("stres") || m.contains("cemas") || m.contains("panik") || m.contains("overthink") ->
                "${prefix}Tarik napas 4 detik, tahan 4 detik, hembuskan 4 detik. Masalahmu nggak harus selesai detik ini — selesaikan satu hal kecil dulu."
            m.contains("sendiri") || m.contains("sepi") || m.contains("kesepian") ->
                "${prefix}Perasaan sepi sering jadi pemicu paling licin. Coba kirim pesan ke teman, keluarga, atau Partner kamu — jangan dipendam sendirian."
            m.contains("gagal") || m.contains("relapse") || m.contains("kalah") || m.contains("menyesal") ->
                "${prefix}Satu jatuh nggak menghapus semua pelajaranmu. Yang penting sekarang bukan nyalahin diri terus, tapi catat pemicunya lalu bangkit lagi detik ini."
            m.contains("goyah") || m.contains("nafsu") || m.contains("urge") || m.contains("kepikiran") || isLockout ->
                "${prefix}Dorongan ini cuma gelombang sementara — biasanya mereda dalam 5–10 menit kalau nggak dikasih makan. Kamu sudah bertahan $cleanDays hari, jaga itu!"
            m.contains("makasih") || m.contains("terima kasih") || m.contains("oke") || m.contains("siap") ->
                "${prefix}Bagus. Sekarang taruh HP pelan-pelan dan lakukan satu langkah kecil yang bikin kamu bangga hari ini."
            else ->
                "${prefix}Aku paham rasanya. Di hari ke-$cleanDays ini, coba tanya dirimu: \"Apa yang sebenarnya lagi aku butuhkan sekarang — istirahat, tenang, atau ditemani?\" Kalau mau, ceritakan lebih lanjut."
        }
    }
}
