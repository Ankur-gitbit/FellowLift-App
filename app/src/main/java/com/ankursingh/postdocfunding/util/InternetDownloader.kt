package com.ankursingh.postdocfunding.util

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import com.ankursingh.postdocfunding.data.CustomLanguagePack
import com.ankursingh.postdocfunding.data.DownloadedResource
import com.ankursingh.postdocfunding.data.UserProfile
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.UUID

data class AutoTranslateResult(
    val pack: CustomLanguagePack,
    val translatedCount: Int,
    val totalCount: Int,
    val warning: String? = null,
)

/**
 * Full on-device Internet Download & Offline Cache Manager:
 * - Downloads PDFs, DOCX, HTML, CSV, JSON datasets, and custom Language Packs from any HTTP(S) URL.
 * - Saves offline snapshots of live OpenAlex/Crossref/Bluesky/Reddit feeds.
 * - Supports optional auto-translation of UI strings via the free no-key MyMemory public REST API.
 */
object InternetDownloader {
    private const val MAX_BYTES = 15L * 1024L * 1024L // 15 MB safety limit
    private const val USER_AGENT = "FellowLift-Android/1.16 (+Research-Funding-Comparator)"
    private val TS_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")

    fun isOnline(context: Context): Boolean = runCatching {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val net = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(net) ?: return false
        caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }.getOrDefault(false)

    fun downloadsDir(context: Context): File {
        val dir = File(context.filesDir, "downloads")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun formatSize(bytes: Long): String = when {
        bytes < 1024L -> "$bytes B"
        bytes < 1024L * 1024L -> "${"%.1f".format(bytes / 1024.0)} KB"
        else -> "${"%.2f".format(bytes / (1024.0 * 1024.0))} MB"
    }

    private fun openWithRedirects(rawUrl: String): Pair<HttpURLConnection, String> {
        var current = normalizeUrl(rawUrl)
        repeat(5) {
            val conn = (URL(current).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = 15_000
                readTimeout = 25_000
                setRequestProperty("User-Agent", USER_AGENT)
                setRequestProperty("Accept", "*/*")
            }
            val code = conn.responseCode
            if (code in listOf(301, 302, 303, 307, 308)) {
                val loc = conn.getHeaderField("Location") ?: return conn to current
                val nextUrl = if (loc.startsWith("http://") || loc.startsWith("https://")) {
                    loc
                } else {
                    URL(URL(current), loc).toString()
                }
                conn.disconnect()
                current = nextUrl
            } else {
                return conn to current
            }
        }
        error("Too many redirects while downloading $rawUrl")
    }

    fun normalizeUrl(rawUrl: String): String {
        val trimmed = rawUrl.trim()
        return if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) trimmed else "https://$trimmed"
    }

    fun downloadTextFromUrl(rawUrl: String): Result<String> = runCatching {
        val (conn, finalUrl) = openWithRedirects(rawUrl)
        try {
            val code = conn.responseCode
            if (code !in 200..299) error("HTTP $code from $finalUrl")
            val bos = ByteArrayOutputStream()
            conn.inputStream.use { input ->
                val buf = ByteArray(8192)
                var total = 0L
                while (true) {
                    val n = input.read(buf)
                    if (n <= 0) break
                    total += n
                    if (total > MAX_BYTES) error("File exceeds 15 MB limit")
                    bos.write(buf, 0, n)
                }
            }
            bos.toString(Charsets.UTF_8.name())
        } finally {
            conn.disconnect()
        }
    }

    fun downloadToStorage(
        context: Context,
        rawUrl: String,
        customFileName: String? = null,
    ): Result<DownloadedResource> = runCatching {
        val (conn, finalUrl) = openWithRedirects(rawUrl)
        try {
            val code = conn.responseCode
            if (code !in 200..299) error("HTTP $code — check URL or site access")
            val ct = conn.contentType?.substringBefore(";")?.trim()?.lowercase().orEmpty()
            val disp = conn.getHeaderField("Content-Disposition").orEmpty()
            val suggested = extractFileName(customFileName, disp, finalUrl, ct)
            val safeName = sanitizeFileName(suggested)
            val target = File(downloadsDir(context), "${System.currentTimeMillis() / 1000}_$safeName")

            var totalBytes = 0L
            conn.inputStream.use { input ->
                target.outputStream().use { out ->
                    val buf = ByteArray(8192)
                    while (true) {
                        val n = input.read(buf)
                        if (n <= 0) break
                        totalBytes += n
                        if (totalBytes > MAX_BYTES) {
                            target.delete()
                            error("File exceeds 15 MB download safety cap")
                        }
                        out.write(buf, 0, n)
                    }
                }
            }

            val friendlyType = classifyContentType(ct, safeName)
            val rawPreview = extractPreview(context, target, friendlyType)
            val kind = detectKind(friendlyType, safeName, rawPreview)

            DownloadedResource(
                id = "dl_${UUID.randomUUID().toString().take(8)}",
                fileName = safeName,
                localPath = target.absolutePath,
                sourceUrl = finalUrl,
                contentType = friendlyType,
                detectedKind = kind,
                sizeBytes = totalBytes,
                downloadedAt = LocalDateTime.now().format(TS_FMT),
                previewSnippet = rawPreview.replace(Regex("\\s+"), " ").trim().take(240),
            )
        } finally {
            conn.disconnect()
        }
    }

    fun downloadFeedSnapshot(context: Context, profile: UserProfile): Result<Pair<DownloadedResource, Int>> = runCatching {
        val result = SourceScanner.scanLiveSources(profile)
        val arr = JSONArray()
        result.opportunities.forEach { itItem ->
            arr.put(
                JSONObject().apply {
                    put("id", itItem.id)
                    put("title", itItem.title)
                    put("sourceName", itItem.sourceName)
                    put("sourceType", itItem.sourceType)
                    put("summary", itItem.summary)
                    put("url", itItem.url)
                    put("publishedDate", itItem.publishedDate)
                    put("matchedKeywords", JSONArray(itItem.matchedKeywords))
                },
            )
        }
        val statusArr = JSONArray()
        result.statuses.forEach { s ->
            statusArr.put(
                JSONObject().apply {
                    put("sourceName", s.sourceName)
                    put("status", s.status)
                    put("detail", s.detail)
                    put("itemCount", s.itemCount)
                },
            )
        }
        val payload = JSONObject().apply {
            put("savedAt", LocalDateTime.now().format(TS_FMT))
            put("profile", profile.name)
            put("query", SourceScanner.buildQuery(profile))
            put("statuses", statusArr)
            put("opportunities", arr)
        }.toString(2)

        val safeUser = sanitizeFileName(profile.name.take(18))
        val name = "feed_${safeUser}_${System.currentTimeMillis() / 1000}.json"
        val file = File(downloadsDir(context), name)
        file.writeText(payload, Charsets.UTF_8)

        val okCount = result.statuses.count { it.status == "OK" }
        val res = DownloadedResource(
            id = "dl_${UUID.randomUUID().toString().take(8)}",
            fileName = name,
            localPath = file.absolutePath,
            sourceUrl = "Live Open-Access & Public Social APIs",
            contentType = "JSON",
            detectedKind = "Feed Snapshot",
            sizeBytes = file.length(),
            downloadedAt = LocalDateTime.now().format(TS_FMT),
            previewSnippet = "Saved ${result.opportunities.size} live items ($okCount/${result.statuses.size} APIs reachable) for query \"${SourceScanner.buildQuery(profile)}\".",
        )
        res to result.opportunities.size
    }

    /**
     * Optional internet translation helper using the free no-key MyMemory public REST API.
     * Preserves leading emojis/symbols & falls back gracefully to English for any failed/limited key.
     */
    fun autoTranslatePack(
        targetCode: String,
        displayName: String,
        isRtl: Boolean,
    ): Result<AutoTranslateResult> = runCatching {
        val cleanCode = targetCode.trim().lowercase().substringBefore("-")
        if (cleanCode.isBlank()) error("Enter a valid language code (e.g. bn, ta, ja, ar, it)")
        val translated = mutableMapOf<String, String>()
        var okCount = 0
        var lastError: String? = null

        AppStrings.STRING_KEYS.forEach { (key, enText) ->
            // Split leading non-ASCII emoji/symbol prefix if present so UI icons stay crisp
            val spaceIdx = enText.indexOf(' ')
            val hasIconPrefix = spaceIdx in 1..4 && enText.substring(0, spaceIdx).any { it.code > 127 || it == '↓' || it == '⬇' || it == '➕' }
            val prefix = if (hasIconPrefix) enText.substring(0, spaceIdx + 1) else ""
            val core = if (hasIconPrefix) enText.substring(spaceIdx + 1) else enText
            val hasArrow = core.endsWith("→")
            val queryText = core.removeSuffix("→").trim()

            if (queryText.isBlank()) {
                translated[key] = enText
                return@forEach
            }

            runCatching {
                val q = URLEncoder.encode(queryText, "UTF-8")
                val url = "https://api.mymemory.translated.net/get?q=$q&langpair=en|$cleanCode"
                val raw = downloadTextFromUrl(url).getOrThrow()
                val obj = JSONObject(raw)
                val status = obj.optInt("responseStatus", 200)
                val txt = obj.optJSONObject("responseData")?.optString("translatedText")?.trim().orEmpty()
                if (status == 200 && txt.isNotBlank() && !txt.contains("MYMEMORY WARNING", ignoreCase = true)) {
                    translated[key] = "$prefix$txt${if (hasArrow) " →" else ""}".trim()
                    okCount++
                } else {
                    translated[key] = enText
                    if (txt.contains("WARNING", ignoreCase = true)) lastError = "MyMemory daily quota reached — remaining labels kept in English."
                }
            }.onFailure { e ->
                translated[key] = enText
                lastError = e.message
            }
        }

        val pack = CustomLanguagePack(
            code = cleanCode,
            displayName = displayName.trim().ifBlank { cleanCode.uppercase() },
            isRtl = isRtl,
            source = "MyMemory Auto-Translate",
            translations = translated,
        )
        AutoTranslateResult(
            pack = pack,
            translatedCount = okCount,
            totalCount = AppStrings.STRING_KEYS.size,
            warning = if (okCount < AppStrings.STRING_KEYS.size) lastError else null,
        )
    }

    private fun extractFileName(custom: String?, disposition: String, finalUrl: String, ct: String): String {
        if (!custom.isNullOrBlank()) return custom.trim()
        Regex("filename\\*?=(?:UTF-8'')?\"?([^\";]+)\"?", RegexOption.IGNORE_CASE)
            .find(disposition)?.groupValues?.getOrNull(1)?.trim()?.takeIf { it.isNotBlank() }?.let { return it }
        val seg = runCatching { Uri.parse(finalUrl).lastPathSegment }.getOrNull()?.takeIf { it.isNotBlank() && it.length <= 60 }
        if (seg != null && seg.contains(".")) return seg
        val ext = when {
            ct.contains("pdf") -> ".pdf"
            ct.contains("json") -> ".json"
            ct.contains("csv") -> ".csv"
            ct.contains("word") || ct.contains("officedocument") -> ".docx"
            ct.contains("html") -> ".html"
            ct.contains("plain") -> ".txt"
            else -> ".dat"
        }
        return (seg ?: "downloaded_file") + ext
    }

    private fun sanitizeFileName(raw: String): String =
        raw.replace(Regex("[^A-Za-z0-9._-]+"), "_").trim('_').take(60).ifBlank { "file.txt" }

    private fun classifyContentType(ct: String, fileName: String): String {
        val low = fileName.lowercase()
        return when {
            ct.contains("pdf") || low.endsWith(".pdf") -> "PDF"
            ct.contains("json") || low.endsWith(".json") -> "JSON"
            ct.contains("csv") || low.endsWith(".csv") -> "CSV"
            ct.contains("officedocument") || low.endsWith(".docx") -> "DOCX"
            ct.contains("html") || low.endsWith(".html") || low.endsWith(".htm") -> "HTML"
            ct.contains("plain") || low.endsWith(".txt") || low.endsWith(".md") -> "Text"
            else -> "File"
        }
    }

    private fun extractPreview(context: Context, file: File, friendlyType: String): String = runCatching {
        when (friendlyType) {
            "JSON", "CSV", "Text" -> file.readText(Charsets.UTF_8).take(1500)
            "HTML" -> file.readText(Charsets.UTF_8)
                .replace(Regex("(?is)<(script|style).*?>.*?</\\1>"), " ")
                .replace(Regex("<[^>]+>"), " ")
                .take(1500)
            "PDF", "DOCX" -> CvParser.extractTextFromUri(context, Uri.fromFile(file)).second.take(1500)
            else -> "Binary file saved offline (${formatSize(file.length())})."
        }
    }.getOrDefault("")

    private fun detectKind(friendlyType: String, fileName: String, preview: String): String {
        val low = (fileName + " " + preview).lowercase()
        if (friendlyType == "JSON") {
            if (preview.contains("\"translations\"") && preview.contains("\"code\"")) return "Language Pack"
            if (preview.contains("\"programs\"") && preview.contains("\"countryCode\"")) return "Funding Dataset"
            if (preview.contains("\"opportunities\"") && preview.contains("\"savedAt\"")) return "Feed Snapshot"
        }
        val callHits = listOf("postdoc", "phd", "fellowship", "deadline", "stipend", "scholarship", "grant", "apply").count { low.contains(it) }
        return if (callHits >= 2) "Research Call" else "Document"
    }

    fun readFileText(path: String): String = runCatching {
        val f = File(path)
        if (f.exists()) f.readText(Charsets.UTF_8) else ""
    }.getOrDefault("")

    fun deleteFile(path: String) {
        runCatching { File(path).delete() }
    }
}
