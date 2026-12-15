package org.lsposed.lsprivilege.data.update

import android.content.Context
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** A newer GitHub release whose APK (or release page) can be opened by the user. */
data class AvailableUpdate(
    val version: String,
    val releaseUrl: String,
    val downloadUrl: String,
)

sealed interface UpdateCheckResult {
    data object UpToDate : UpdateCheckResult
    data class Available(val update: AvailableUpdate) : UpdateCheckResult
    data class Failed(val reason: String) : UpdateCheckResult
}

/**
 * Reads the newest public release from this project's GitHub repository.
 * Updates are optional: callers only show a dismissible prompt, never force
 * an install. The release tag version is compared with the installed
 * versionName, so publishing a new release is enough to notify existing apps.
 */
class GitHubUpdateChecker(context: Context) {
    private val preferences = context.applicationContext
        .getSharedPreferences("lsprivilege_prefs", Context.MODE_PRIVATE)

    var autoCheckEnabled: Boolean
        get() = preferences.getBoolean(PREF_AUTO_CHECK, true)
        set(value) {
            preferences.edit().putBoolean(PREF_AUTO_CHECK, value).apply()
        }

    suspend fun check(currentVersion: String): UpdateCheckResult = withContext(Dispatchers.IO) {
        var connection: HttpURLConnection? = null
        try {
            connection = (URL(RELEASES_LATEST).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 8000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "LSPrivilege-Updater")
            }
            if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                return@withContext UpdateCheckResult.Failed("HTTP ${connection.responseCode}")
            }
            val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val release = JSONObject(body)
            val version = releaseTagVersion(release.optString("tag_name"))
            if (version.isEmpty() || !isNewer(version, currentVersion)) {
                return@withContext UpdateCheckResult.UpToDate
            }
            val releaseUrl = release.optString("html_url").trim()
            var downloadUrl = ""
            val assets = release.optJSONArray("assets")
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    if (!asset.optString("name").endsWith(".apk", ignoreCase = true)) continue
                    downloadUrl = asset.optString("browser_download_url").trim()
                    if (downloadUrl.isNotEmpty()) break
                }
            }
            if (downloadUrl.isEmpty()) downloadUrl = releaseUrl
            if (releaseUrl.isEmpty() || downloadUrl.isEmpty()) {
                return@withContext UpdateCheckResult.Failed("release has no download URL")
            }
            UpdateCheckResult.Available(AvailableUpdate(version, releaseUrl, downloadUrl))
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            UpdateCheckResult.Failed(error.message ?: error.javaClass.simpleName)
        } finally {
            connection?.disconnect()
        }
    }

    private fun releaseTagVersion(tag: String): String =
        tag.trim().removePrefix("v").removePrefix("V")
            .substringBefore('-').substringBefore('+')

    private fun isNewer(remote: String, current: String): Boolean {
        val remoteParts = versionParts(remote)
        val currentParts = versionParts(current)
        for (index in 0 until maxOf(remoteParts.size, currentParts.size)) {
            val remotePart = remoteParts.getOrElse(index) { 0 }
            val currentPart = currentParts.getOrElse(index) { 0 }
            if (remotePart != currentPart) return remotePart > currentPart
        }
        return false
    }

    private fun versionParts(version: String): List<Int> =
        version.substringBefore('-').substringBefore('+').split('.').map { part ->
            part.takeWhile { it.isDigit() }.toIntOrNull() ?: 0
        }

    private companion object {
        const val PREF_AUTO_CHECK = "auto_update_check"
        const val REPO = "qaq77w/LSPrivilege-vr-merge"
        const val RELEASES_LATEST = "https://api.github.com/repos/$REPO/releases/latest"
    }
}
