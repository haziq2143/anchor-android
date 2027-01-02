package com.anchor.app.data.local

import android.util.Base64
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

data class BlocklistPreset(
    val id: String,
    val title: String,
    val description: String,
    val urlKeywords: List<String>,
    val storeKeywords: List<String>
)

@Serializable
private data class ShareableBlocklistPayload(
    val v: Int = 1,
    val url: List<String> = emptyList(),
    val store: List<String> = emptyList()
)

object BlocklistPresets {
    private const val PREFIX = "ANCHOR-BLK:"
    private val json = Json { ignoreUnknownKeys = true }

    val all: List<BlocklistPreset> = listOf(
        BlocklistPreset(
            id = "dating_live",
            title = "Dating & Live App",
            description = "MiChat, Tantan, Bigo, Omegle, OmeTV, dll.",
            urlKeywords = listOf("omegle", "ometv", "chaturbate", "stripchat", "bongacams", "onlyfans"),
            storeKeywords = listOf(
                "michat", "tantan", "badoo", "omegle", "ometv", "azar",
                "bigo", "bigo live", "litmatch", "chamet", "mango live",
                "sugarbook", "tinder", "bumble", "grindr", "onlyfans", "holla", "paltalk"
            )
        ),
        BlocklistPreset(
            id = "judol",
            title = "Judi Online / Slot",
            description = "Kata kunci slot gacor, judol, togel, maxwin, dll.",
            urlKeywords = listOf(
                "slot gacor", "judol", "judi online", "maxwin", "togel",
                "pragmatic play", "scatter hitam", "zeus slot", "deposit pulsa"
            ),
            storeKeywords = listOf(
                "higgs domino", "slot", "casino", "poker", "togel", "judol"
            )
        ),
        BlocklistPreset(
            id = "adult_18",
            title = "Konten 18+ / NSFW",
            description = "Situs & kata kunci dewasa/komik 18+.",
            urlKeywords = listOf(
                "pornhub", "xvideos", "xnxx", "xhamster", "redtube", "onlyfans",
                "chaturbate", "brazzers", "nhentai", "rule34", "hentai",
                "spankbang", "youporn", "tube8", "bokep", "avtub", "nekopoi", "doujin"
            ),
            storeKeywords = listOf("onlyfans", "nekopoi", "hentai")
        ),
        BlocklistPreset(
            id = "short_video",
            title = "Short Video / Distraksi",
            description = "TikTok, Snack Video, Likee, Kwai.",
            urlKeywords = listOf("tiktok.com", "snackvideo", "likee.video"),
            storeKeywords = listOf("tiktok", "snack video", "likee", "kwai", "reels")
        )
    )

    fun encodeShareCode(urlKeywords: List<String>, storeKeywords: List<String>): String {
        val payload = ShareableBlocklistPayload(
            url = urlKeywords.map { it.trim().lowercase() }.filter { it.isNotBlank() }.distinct(),
            store = storeKeywords.map { it.trim().lowercase() }.filter { it.isNotBlank() }.distinct()
        )
        val raw = json.encodeToString(payload).toByteArray(Charsets.UTF_8)
        val b64 = Base64.encodeToString(raw, Base64.NO_WRAP or Base64.URL_SAFE)
        return "$PREFIX$b64"
    }

    fun decodeShareCode(input: String): Result<Pair<List<String>, List<String>>> = runCatching {
        val trimmed = input.trim()
        val body = if (trimmed.startsWith(PREFIX, ignoreCase = true)) {
            trimmed.substring(PREFIX.length).trim()
        } else {
            error("Format kode tidak valid. Harus diawali $PREFIX")
        }
        val decoded = String(Base64.decode(body, Base64.NO_WRAP or Base64.URL_SAFE), Charsets.UTF_8)
        val payload = json.decodeFromString<ShareableBlocklistPayload>(decoded)
        val urls = payload.url.map { it.trim().lowercase() }.filter { it.isNotBlank() }.distinct()
        val stores = payload.store.map { it.trim().lowercase() }.filter { it.isNotBlank() }.distinct()
        urls to stores
    }

    /**
     * Dry-run keyword matcher using the exact same word-boundary / substring rules
     * as AnchorAccessibilityService so users can test keywords safely without opening blocked sites.
     */
    fun testKeywordMatch(
        sampleInput: String,
        urlKeywords: List<String>,
        storeKeywords: List<String>
    ): Pair<String, String>? {
        val text = sampleInput.trim().lowercase()
        if (text.length < 2) return null
        fun findHit(list: List<String>): String? = list.firstOrNull { raw ->
            val kw = raw.trim().lowercase()
            if (kw.length < 2) false
            else if (kw.contains(".") || kw.length >= 5) text.contains(kw)
            else Regex("(?<![a-z0-9])${Regex.escape(kw)}(?![a-z0-9])").containsMatchIn(text)
        }
        findHit(storeKeywords)?.let { return "Play Store / App Store" to it }
        findHit(urlKeywords)?.let { return "Browser / URL" to it }
        return null
    }
}
