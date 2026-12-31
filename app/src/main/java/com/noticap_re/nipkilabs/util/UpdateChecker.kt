package com.noticap_re.nipkilabs.util

import com.noticap_re.nipkilabs.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

sealed interface UpdateCheckResult {
    data object Idle : UpdateCheckResult
    data object Checking : UpdateCheckResult
    data class UpToDate(val currentVersion: String, val checkedAtMs: Long) : UpdateCheckResult
    data class UpdateAvailable(
        val latestVersion: String,
        val releaseNotes: String,
        val releaseUrl: String,
        val checkedAtMs: Long,
    ) : UpdateCheckResult
    data class Error(val message: String, val checkedAtMs: Long) : UpdateCheckResult
}

object UpdateChecker {

    private const val RELEASES_API_URL =
        "https://api.github.com/repos/tonyhoopsMAX/Noticap/releases/latest"
    const val RELEASES_PAGE_URL =
        "https://github.com/tonyhoopsMAX/Noticap/releases"

    suspend fun checkLatestRelease(
        currentVersion: String = BuildConfig.VERSION_NAME,
    ): UpdateCheckResult = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        var conn: HttpURLConnection? = null
        try {
            val url = URL(RELEASES_API_URL)
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8_000
                readTimeout = 8_000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "NotiCapOG/$currentVersion")
            }
            val code = conn.responseCode
            if (code == HttpURLConnection.HTTP_NOT_FOUND) {
                return@withContext UpdateCheckResult.UpToDate(
                    currentVersion = currentVersion,
                    checkedAtMs = now,
                )
            }
            if (code !in 200..299) {
                return@withContext UpdateCheckResult.Error(
                    message = "GitHub returned HTTP $code. Try again later.",
                    checkedAtMs = now,
                )
            }
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(body)
            val tag = json.optString("tag_name").removePrefix("v").removePrefix("V").trim()
            val htmlUrl = json.optString("html_url").ifBlank { RELEASES_PAGE_URL }
            val notes = json.optString("body").trim().ifBlank { "No release notes provided." }

            if (tag.isNotBlank() && isVersionNewer(candidate = tag, current = currentVersion)) {
                UpdateCheckResult.UpdateAvailable(
                    latestVersion = tag,
                    releaseNotes = notes.take(400),
                    releaseUrl = htmlUrl,
                    checkedAtMs = now,
                )
            } else {
                UpdateCheckResult.UpToDate(
                    currentVersion = currentVersion,
                    checkedAtMs = now,
                )
            }
        } catch (e: Exception) {
            UpdateCheckResult.Error(
                message = "Couldn't check GitHub Releases (${e.localizedMessage ?: "no network"}).",
                checkedAtMs = now,
            )
        } finally {
            conn?.disconnect()
        }
    }

    internal fun isVersionNewer(candidate: String, current: String): Boolean {
        val cParts = extractNumericParts(candidate)
        val curParts = extractNumericParts(current)
        val maxLen = maxOf(cParts.size, curParts.size)
        for (i in 0 until maxLen) {
            val a = cParts.getOrElse(i) { 0 }
            val b = curParts.getOrElse(i) { 0 }
            if (a != b) return a > b
        }
        return false
    }

    private fun extractNumericParts(version: String): List<Int> {
        val core = version.substringBefore('-').substringBefore('+')
        return core.split('.').mapNotNull { it.trim().toIntOrNull() }
    }
}
