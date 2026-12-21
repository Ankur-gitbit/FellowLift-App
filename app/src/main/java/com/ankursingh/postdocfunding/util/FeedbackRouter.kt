package com.ankursingh.postdocfunding.util

import android.content.Context
import android.net.Uri
import android.os.Build
import com.ankursingh.postdocfunding.data.AppVersion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

data class FeedbackEntry(
    val id: String,
    val category: String,
    val title: String,
    val message: String,
    val timestampUtc: String,
    val timestampIst: String,
    val appVersion: String,
    val platform: String,
    val status: String,     // "GitHub Issue #N" | "Opened on GitHub" | "Saved Locally"
    val githubUrl: String,
)

data class FeedbackSubmitResult(
    val entry: FeedbackEntry,
    val openedViaApi: Boolean,
    val note: String,
)

/**
 * Routes timestamped suggestions, bug reports, and feature feedback directly to GitHub Issues
 * (`Ankur-gitbit/FellowLift-App`), with automatic fallback to a pre-filled browser Issue URL
 * when no API token is configured or offline — always persisting local history with timestamps.
 */
object FeedbackRouter {
    private const val PREFS_NAME = "fellowlift_feedback_v1"
    private const val KEY_HISTORY = "history_json"
    private val IST_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss 'IST'")

    fun nowTimestamps(): Pair<String, String> {
        val utc = Instant.now().toString()
        val ist = ZonedDateTime.now(ZoneId.of("Asia/Kolkata")).format(IST_FMT)
        return utc to ist
    }

    fun loadHistory(context: Context): List<FeedbackEntry> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getString(KEY_HISTORY, "[]") ?: "[]"
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        FeedbackEntry(
                            id = o.optString("id"),
                            category = o.optString("category", "Suggestion"),
                            title = o.optString("title"),
                            message = o.optString("message"),
                            timestampUtc = o.optString("timestampUtc"),
                            timestampIst = o.optString("timestampIst"),
                            appVersion = o.optString("appVersion"),
                            platform = o.optString("platform"),
                            status = o.optString("status"),
                            githubUrl = o.optString("githubUrl"),
                        ),
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun saveHistory(context: Context, list: List<FeedbackEntry>) {
        val arr = JSONArray()
        list.take(40).forEach { e ->
            arr.put(
                JSONObject().apply {
                    put("id", e.id)
                    put("category", e.category)
                    put("title", e.title)
                    put("message", e.message)
                    put("timestampUtc", e.timestampUtc)
                    put("timestampIst", e.timestampIst)
                    put("appVersion", e.appVersion)
                    put("platform", e.platform)
                    put("status", e.status)
                    put("githubUrl", e.githubUrl)
                },
            )
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_HISTORY, arr.toString())
            .apply()
    }

    private fun buildIssuePayload(
        category: String,
        title: String,
        message: String,
        utc: String,
        ist: String,
        platform: String,
    ): Pair<String, String> {
        val fullTitle = "[$category] ${title.trim().ifBlank { "App Feedback" }} ($ist)"
        val body = buildString {
            appendLine("### $category")
            appendLine()
            appendLine(message.trim())
            appendLine()
            appendLine("---")
            appendLine("- **Timestamp (IST):** `$ist`")
            appendLine("- **Timestamp (UTC):** `$utc`")
            appendLine("- **App Version:** `FellowLift ${AppVersion.DISPLAY_BADGE}`")
            appendLine("- **Platform:** `$platform`")
        }
        return fullTitle to body
    }

    fun buildPrefilledIssueUrl(repo: String, fullTitle: String, body: String): String =
        "https://github.com/${repo.trim()}/issues/new?title=${Uri.encode(fullTitle)}&body=${Uri.encode(body)}"

    suspend fun submitFeedback(
        context: Context,
        category: String,
        title: String,
        message: String,
    ): FeedbackSubmitResult = withContext(Dispatchers.IO) {
        val upd = GithubUpdater.loadSettings(context)
        val repo = upd.repo.trim().ifBlank { "Ankur-gitbit/FellowLift-App" }
        val (utc, ist) = nowTimestamps()
        val platform = "Android ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT}, ${Build.MODEL})"
        val (fullTitle, body) = buildIssuePayload(category, title, message, utc, ist, platform)
        val prefilledUrl = buildPrefilledIssueUrl(repo, fullTitle, body)

        var status = "Opened on GitHub"
        var resultUrl = prefilledUrl
        var openedViaApi = false
        var note = "Opening pre-filled GitHub Issue with timestamp!"

        if (upd.token.isNotBlank()) {
            val apiRes = runCatching {
                val conn = (URL("https://api.github.com/repos/$repo/issues").openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 9000
                    readTimeout = 9000
                    doOutput = true
                    setRequestProperty("Accept", "application/vnd.github+json")
                    setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                    setRequestProperty("Authorization", "Bearer ${upd.token.trim()}")
                    setRequestProperty("User-Agent", "FellowLift-Android/${AppVersion.VERSION_NAME}")
                }
                val payload = JSONObject().apply {
                    put("title", fullTitle)
                    put("body", body)
                    put("labels", JSONArray().put("feedback").put(category.lowercase().replace(" ", "-")))
                }.toString()
                OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(payload) }
                val code = conn.responseCode
                if (code in 200..299) {
                    val resp = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
                    val num = resp.optInt("number", 0)
                    val html = resp.optString("html_url", prefilledUrl)
                    Triple(true, "GitHub Issue #$num ✓", html)
                } else {
                    Triple(false, "Opened on GitHub (HTTP $code)", prefilledUrl)
                }
            }.getOrElse {
                Triple(false, "Opened on GitHub (offline)", prefilledUrl)
            }
            openedViaApi = apiRes.first
            status = apiRes.second
            resultUrl = apiRes.third
            if (openedViaApi) note = "Posted directly to $repo as $status!"
        }

        val entry = FeedbackEntry(
            id = "fb_${System.currentTimeMillis()}",
            category = category,
            title = title.trim().ifBlank { category },
            message = message.trim(),
            timestampUtc = utc,
            timestampIst = ist,
            appVersion = AppVersion.DISPLAY_BADGE,
            platform = platform,
            status = status,
            githubUrl = resultUrl,
        )
        val history = listOf(entry) + loadHistory(context)
        saveHistory(context, history)
        FeedbackSubmitResult(entry = entry, openedViaApi = openedViaApi, note = note)
    }
}
