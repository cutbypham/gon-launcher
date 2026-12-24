package com.cutbypham.gon.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

sealed class UpdateState {
    data object Idle : UpdateState()
    data object Checking : UpdateState()
    data class UpToDate(val version: String) : UpdateState()
    data class Available(val latestVersion: String, val downloadUrl: String) : UpdateState()
    data object Error : UpdateState()
}

/**
 * Manual-only, zero-dependency GitHub Releases update checker.
 * Never runs in the background or sends any user data.
 */
object UpdateChecker {
    private const val LATEST_RELEASE_API =
        "https://api.github.com/repos/cutbypham/gon-launcher/releases/latest"

    suspend fun check(currentVersion: String): UpdateState = withContext(Dispatchers.IO) {
        var conn: HttpURLConnection? = null
        try {
            conn = (URL(LATEST_RELEASE_API).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 5000
                readTimeout = 5000
                setRequestProperty("Accept", "application/vnd.github+json")
            }

            if (conn.responseCode !in 200..299) {
                return@withContext UpdateState.Error
            }

            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(body)
            val tag = json.optString("tag_name").removePrefix("v").trim()
            val htmlUrl = json.optString("html_url")

            // Prefer direct .apk asset URL when present, else fall back to release page.
            var downloadUrl = htmlUrl
            val assets = json.optJSONArray("assets")
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    val name = asset.optString("name")
                    val url = asset.optString("browser_download_url")
                    if (name.endsWith(".apk", ignoreCase = true) && url.isNotBlank()) {
                        downloadUrl = url
                        break
                    }
                }
            }

            if (tag.isBlank() || downloadUrl.isBlank()) {
                return@withContext UpdateState.Error
            }

            if (isNewer(tag, currentVersion)) {
                UpdateState.Available(latestVersion = tag, downloadUrl = downloadUrl)
            } else {
                UpdateState.UpToDate(version = currentVersion)
            }
        } catch (_: Exception) {
            UpdateState.Error
        } finally {
            conn?.disconnect()
        }
    }

    private fun isNewer(latest: String, current: String): Boolean {
        val a = latest.split(".").map { it.toIntOrNull() ?: 0 }
        val b = current.split(".").map { it.toIntOrNull() ?: 0 }
        val max = maxOf(a.size, b.size)
        for (i in 0 until max) {
            val av = a.getOrElse(i) { 0 }
            val bv = b.getOrElse(i) { 0 }
            if (av != bv) return av > bv
        }
        return false
    }
}
