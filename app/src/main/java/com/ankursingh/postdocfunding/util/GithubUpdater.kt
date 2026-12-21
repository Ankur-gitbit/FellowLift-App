package com.ankursingh.postdocfunding.util

import android.content.Context
import com.ankursingh.postdocfunding.data.AppVersion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.time.Instant

data class GithubReleaseAsset(
    val name: String,
    val url: String,
    val sizeBytes: Long,
)

data class GithubUpdateResult(
    val ok: Boolean,
    val repo: String,
    val latestTag: String = "",
    val latestVersion: String = "",
    val isNewer: Boolean = false,
    val notes: String = "",
    val htmlUrl: String = "",
    val assets: List<GithubReleaseAsset> = emptyList(),
    val error: String = "",
    val checkedAt: String = Instant.now().toString(),
)

data class UpdateSettings(
    val autoCheck: Boolean = true,
    val interval: String = "Daily", // "On Launch" | "Daily" | "Weekly" | "Manual"
    val repo: String = "Ankur-gitbit/FellowLift-App",
    val token: String = "",
    val lastCheckedMs: Long = 0L,
    val lastTag: String = "",
)

/**
 * Zero-dependency GitHub Releases automatic update checker using HttpURLConnection.
 * Supports public repos out-of-the-box and private repos with an optional locally stored token.
 */
object GithubUpdater {
    private const val PREFS_NAME = "fellowlift_updates_v1"

    fun loadSettings(context: Context): UpdateSettings {
        val sp = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return UpdateSettings(
            autoCheck = sp.getBoolean("auto_check", true),
            interval = sp.getString("interval", "Daily") ?: "Daily",
            repo = sp.getString("repo", "Ankur-gitbit/FellowLift-App") ?: "Ankur-gitbit/FellowLift-App",
            token = sp.getString("token", "") ?: "",
            lastCheckedMs = sp.getLong("last_checked_ms", 0L),
            lastTag = sp.getString("last_tag", "") ?: "",
        )
    }

    fun saveSettings(context: Context, settings: UpdateSettings) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putBoolean("auto_check", settings.autoCheck)
            .putString("interval", settings.interval)
            .putString("repo", settings.repo.trim().ifBlank { "Ankur-gitbit/FellowLift-App" })
            .putString("token", settings.token.trim())
            .putLong("last_checked_ms", settings.lastCheckedMs)
            .putString("last_tag", settings.lastTag)
            .apply()
    }

    private fun parseSemver(v: String): Triple<Int, Int, Int> {
        val m = Regex("(\\d+)\\.(\\d+)(?:\\.(\\d+))?").find(v.removePrefix("v").removePrefix("V"))
            ?: return Triple(0, 0, 0)
        return Triple(
            m.groupValues[1].toIntOrNull() ?: 0,
            m.groupValues[2].toIntOrNull() ?: 0,
            m.groupValues[3].toIntOrNull() ?: 0,
        )
    }

    fun isNewerVersion(candidate: String, current: String = AppVersion.VERSION_NAME): Boolean {
        val (a1, a2, a3) = parseSemver(candidate)
        val (b1, b2, b3) = parseSemver(current)
        if (a1 != b1) return a1 > b1
        if (a2 != b2) return a2 > b2
        return a3 > b3
    }

    suspend fun checkLatestRelease(context: Context, override: UpdateSettings? = null): GithubUpdateResult =
        withContext(Dispatchers.IO) {
            val s = override ?: loadSettings(context)
            val repo = s.repo.trim().ifBlank { "Ankur-gitbit/FellowLift-App" }
            val releasePage = "https://github.com/$repo/releases"
            runCatching {
                val conn = (URL("https://api.github.com/repos/$repo/releases/latest").openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 9000
                    readTimeout = 9000
                    setRequestProperty("Accept", "application/vnd.github+json")
                    setRequestProperty("User-Agent", "FellowLift-Android/${AppVersion.VERSION_NAME}")
                    if (s.token.isNotBlank()) {
                        setRequestProperty("Authorization", "Bearer ${s.token.trim()}")
                    }
                }
                val code = conn.responseCode
                if (code == 401 || code == 403 || code == 404) {
                    val msg = if (s.token.isNotBlank()) {
                        "GitHub returned HTTP $code. Check that your token has read access to '$repo'."
                    } else {
                        "Repository appears private (HTTP $code). Add a read-only GitHub token below for automatic API checks, or open Releases directly."
                    }
                    return@withContext GithubUpdateResult(ok = false, repo = repo, htmlUrl = releasePage, error = msg)
                }
                if (code !in 200..299) {
                    return@withContext GithubUpdateResult(ok = false, repo = repo, htmlUrl = releasePage, error = "GitHub returned HTTP $code.")
                }
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                val json = JSONObject(body)
                val tag = json.optString("tag_name", json.optString("name", ""))
                val notes = json.optString("body", "").take(700)
                val htmlUrl = json.optString("html_url", releasePage)
                val assetsArr = json.optJSONArray("assets")
                val assets = mutableListOf<GithubReleaseAsset>()
                if (assetsArr != null) {
                    for (i in 0 until assetsArr.length()) {
                        val a = assetsArr.optJSONObject(i) ?: continue
                        assets.add(
                            GithubReleaseAsset(
                                name = a.optString("name", "asset"),
                                url = a.optString("browser_download_url", htmlUrl),
                                sizeBytes = a.optLong("size", 0L),
                            ),
                        )
                    }
                }
                val newer = isNewerVersion(tag, AppVersion.VERSION_NAME)
                saveSettings(context, s.copy(lastCheckedMs = System.currentTimeMillis(), lastTag = tag))
                GithubUpdateResult(
                    ok = true,
                    repo = repo,
                    latestTag = tag,
                    latestVersion = tag.removePrefix("v").removePrefix("V"),
                    isNewer = newer,
                    notes = notes,
                    htmlUrl = htmlUrl,
                    assets = assets,
                )
            }.getOrElse { e ->
                GithubUpdateResult(
                    ok = false,
                    repo = repo,
                    htmlUrl = releasePage,
                    error = "Could not check GitHub (${e.message ?: "network error"}).",
                )
            }
        }
}
