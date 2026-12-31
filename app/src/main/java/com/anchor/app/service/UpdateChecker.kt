package com.anchor.app.service

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

data class UpdateInfo(
    val currentVersion: String,
    val latestVersion: String,
    val hasUpdate: Boolean,
    val releaseUrl: String,
    val apkDownloadUrl: String?,
    val notes: String
)

object UpdateChecker {
    private const val REPO = "haziq2143/anchor-android"
    private const val RELEASES_LATEST_URL = "https://api.github.com/repos/$REPO/releases/latest"
    private const val TAGS_URL = "https://api.github.com/repos/$REPO/tags"
    private const val RELEASES_PAGE = "https://github.com/$REPO/releases"

    suspend fun checkForUpdate(currentVersion: String): Result<UpdateInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val releaseJson = fetchJsonObject(RELEASES_LATEST_URL)
            if (releaseJson != null && releaseJson.has("tag_name")) {
                val tag = releaseJson.optString("tag_name").trim()
                val latest = tag.removePrefix("v").removePrefix("V")
                val htmlUrl = releaseJson.optString("html_url").ifBlank { "$RELEASES_PAGE/tag/$tag" }
                val body = releaseJson.optString("body").trim()
                var apkUrl: String? = null
                val assets = releaseJson.optJSONArray("assets")
                if (assets != null) {
                    for (i in 0 until assets.length()) {
                        val a = assets.optJSONObject(i) ?: continue
                        val name = a.optString("name").lowercase()
                        if (name.endsWith(".apk")) {
                            apkUrl = a.optString("browser_download_url").takeIf { it.isNotBlank() }
                            break
                        }
                    }
                }
                return@runCatching UpdateInfo(
                    currentVersion = currentVersion,
                    latestVersion = latest,
                    hasUpdate = isNewerVersion(latest, currentVersion),
                    releaseUrl = htmlUrl,
                    apkDownloadUrl = apkUrl,
                    notes = body
                )
            }

            // Fallback to tags endpoint if no GitHub Release object is published yet
            val tagsArray = fetchJsonArray(TAGS_URL)
            if (tagsArray != null && tagsArray.length() > 0) {
                var bestTag = ""
                var bestClean = ""
                for (i in 0 until tagsArray.length()) {
                    val t = tagsArray.optJSONObject(i)?.optString("name")?.trim().orEmpty()
                    val clean = t.removePrefix("v").removePrefix("V")
                    if (clean.isNotBlank() && (bestClean.isBlank() || isNewerVersion(clean, bestClean))) {
                        bestTag = t
                        bestClean = clean
                    }
                }
                if (bestClean.isNotBlank()) {
                    return@runCatching UpdateInfo(
                        currentVersion = currentVersion,
                        latestVersion = bestClean,
                        hasUpdate = isNewerVersion(bestClean, currentVersion),
                        releaseUrl = "$RELEASES_PAGE/tag/$bestTag",
                        apkDownloadUrl = null,
                        notes = "Tag $bestTag tersedia di GitHub."
                    )
                }
            }

            error("Tidak dapat membaca versi terbaru dari GitHub.")
        }
    }

    private fun fetchJsonObject(urlStr: String): JSONObject? {
        return runCatching {
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8_000
                readTimeout = 8_000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "Anchor-Android-App")
            }
            val code = conn.responseCode
            if (code !in 200..299) {
                conn.disconnect()
                return null
            }
            val text = BufferedReader(InputStreamReader(conn.inputStream)).use { it.readText() }
            conn.disconnect()
            JSONObject(text)
        }.getOrNull()
    }

    private fun fetchJsonArray(urlStr: String): JSONArray? {
        return runCatching {
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8_000
                readTimeout = 8_000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "Anchor-Android-App")
            }
            val code = conn.responseCode
            if (code !in 200..299) {
                conn.disconnect()
                return null
            }
            val text = BufferedReader(InputStreamReader(conn.inputStream)).use { it.readText() }
            conn.disconnect()
            JSONArray(text)
        }.getOrNull()
    }

    internal fun isNewerVersion(candidate: String, current: String): Boolean {
        val cParts = candidate.split('.', '-', '_').mapNotNull { it.toIntOrNull() }
        val curParts = current.split('.', '-', '_').mapNotNull { it.toIntOrNull() }
        val maxLen = maxOf(cParts.size, curParts.size)
        for (i in 0 until maxLen) {
            val a = cParts.getOrElse(i) { 0 }
            val b = curParts.getOrElse(i) { 0 }
            if (a != b) return a > b
        }
        return false
    }
}
