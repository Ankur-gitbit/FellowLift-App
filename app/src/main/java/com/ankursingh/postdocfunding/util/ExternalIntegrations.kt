package com.ankursingh.postdocfunding.util

import com.ankursingh.postdocfunding.data.ConnectedHandles
import com.ankursingh.postdocfunding.data.DiscoveredOpportunity
import com.ankursingh.postdocfunding.data.ScanSourceStatus
import com.ankursingh.postdocfunding.data.UserProfile
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

data class HandleSyncResult(
    val updatedHandles: ConnectedHandles,
    val extractedTopics: List<String>,
    val discoveredPosts: List<DiscoveredOpportunity>,
    val statuses: List<ScanSourceStatus>,
)

data class LiveFxResult(
    val ratesToInr: Map<String, Double>,
    val timestamp: String,
    val source: String,
)

object ExternalIntegrations {
    private val supportedCurrencies = listOf("USD", "EUR", "GBP", "CHF", "SEK", "DKK", "SGD", "JPY", "CAD", "AUD", "NOK", "ILS", "HKD", "INR")

    /** Fetches real live mid-market exchange rates relative to INR from open.er-api.com (no API key!) */
    fun fetchLiveFxToInr(): LiveFxResult {
        val body = httpGet("https://open.er-api.com/v6/latest/INR", accept = "application/json")
        val json = JSONObject(body)
        val ratesObj = json.getJSONObject("rates")
        val out = mutableMapOf<String, Double>()
        supportedCurrencies.forEach { code ->
            if (code == "INR") {
                out["INR"] = 1.0
            } else if (ratesObj.has(code)) {
                val perInr = ratesObj.getDouble(code)
                if (perInr > 0.0) out[code] = 1.0 / perInr
            }
        }
        val ts = LocalDateTime.now().format(DateTimeFormatter.ofPattern("d MMM HH:mm"))
        return LiveFxResult(ratesToInr = out, timestamp = ts, source = "open.er-api.com (live)")
    }

    /** Syncs real open scientific handles (ORCID v3, OpenAlex Author API, Bluesky public feed) + honest status for login-walled social handles */
    fun syncConnectedHandles(profile: UserProfile): HandleSyncResult {
        val h = profile.handles
        var worksCount = h.scholarWorksCount
        var citations = h.scholarCitations
        var hIndex = h.scholarHIndex
        val topics = mutableListOf<String>()
        val posts = mutableListOf<DiscoveredOpportunity>()
        val statuses = mutableListOf<ScanSourceStatus>()

        // 1. ORCID Public API v3.0 (no API key!)
        val cleanOrcid = h.orcid.trim().removePrefix("https://orcid.org/").removePrefix("http://orcid.org/")
        if (cleanOrcid.matches(Regex("\\d{4}-\\d{4}-\\d{4}-\\d{3}[0-9X]"))) {
            runCatching {
                val body = httpGet("https://pub.orcid.org/v3.0/$cleanOrcid/works", accept = "application/json")
                val groups = JSONObject(body).optJSONArray("group")
                val count = groups?.length() ?: 0
                if (count > 0) worksCount = maxOf(worksCount, count)
                if (groups != null) {
                    for (i in 0 until minOf(count, 8)) {
                        val summary = groups.getJSONObject(i).optJSONArray("work-summary")?.optJSONObject(0)
                        val title = summary?.optJSONObject("title")?.optJSONObject("title")?.optString("value").orEmpty()
                        if (title.isNotBlank()) {
                            topics.addAll(title.split(Regex("[^A-Za-z0-9-]+")).filter { it.length >= 5 })
                        }
                    }
                }
                statuses.add(ScanSourceStatus("ORCID ($cleanOrcid)", "Scientific Handle", "OK", "Synced $count public works from pub.orcid.org", count))
            }.onFailure { e ->
                statuses.add(ScanSourceStatus("ORCID ($cleanOrcid)", "Scientific Handle", "Error", e.message ?: "Could not reach pub.orcid.org"))
            }
        } else {
            statuses.add(ScanSourceStatus("ORCID", "Scientific Handle", "Manual Search", "Add a valid 0000-0000-0000-0000 iD to auto-sync publications"))
        }

        // 2. OpenAlex Author lookup (open Google Scholar alternative — no API key!)
        if (profile.name.isNotBlank() || cleanOrcid.isNotBlank()) {
            runCatching {
                val query = if (cleanOrcid.isNotBlank()) "orcid:$cleanOrcid" else profile.name
                val enc = URLEncoder.encode(query, "UTF-8")
                val body = httpGet("https://api.openalex.org/authors?search=$enc&per-page=1", accept = "application/json")
                val results = JSONObject(body).optJSONArray("results")
                if (results != null && results.length() > 0) {
                    val a = results.getJSONObject(0)
                    worksCount = maxOf(worksCount, a.optInt("works_count", 0))
                    citations = maxOf(citations, a.optInt("cited_by_count", 0))
                    val stats = a.optJSONObject("summary_stats")
                    if (stats != null) hIndex = maxOf(hIndex, stats.optInt("h_index", 0))
                    val concepts = a.optJSONArray("topics")
                    if (concepts != null) {
                        for (i in 0 until minOf(concepts.length(), 6)) {
                            concepts.optJSONObject(i)?.optString("display_name")?.let { if (it.isNotBlank()) topics.add(it) }
                        }
                    }
                    statuses.add(ScanSourceStatus("OpenAlex / Scholar Metrics", "Scientific Handle", "OK", "Works: $worksCount • Citations: $citations • h-index: $hIndex", worksCount))
                } else {
                    statuses.add(ScanSourceStatus("OpenAlex / Scholar Metrics", "Scientific Handle", "Manual Search", "No exact author match yet — open Google Scholar link directly"))
                }
            }.onFailure { e ->
                statuses.add(ScanSourceStatus("OpenAlex / Scholar Metrics", "Scientific Handle", "Error", e.message ?: "Offline / unreachable"))
            }
        }

        // 3. Bluesky Public Author Feed (no API key!)
        val bsky = h.blueskyHandle.trim().removePrefix("@")
        if (bsky.isNotBlank()) {
            runCatching {
                val enc = URLEncoder.encode(bsky, "UTF-8")
                val body = httpGet("https://public.api.bsky.app/xrpc/app.bsky.feed.getAuthorFeed?actor=$enc&limit=5", accept = "application/json")
                val feed = JSONObject(body).optJSONArray("feed")
                var count = 0
                if (feed != null) {
                    for (i in 0 until feed.length()) {
                        val post = feed.getJSONObject(i).optJSONObject("post") ?: continue
                        val rec = post.optJSONObject("record") ?: continue
                        val text = rec.optString("text", "")
                        val rkey = post.optString("uri", "").substringAfterLast("/")
                        posts.add(
                            DiscoveredOpportunity(
                                id = "bsky_h_$i${rkey.hashCode()}",
                                title = "@$bsky: ${text.lines().firstOrNull()?.take(80) ?: "Post"}",
                                sourceName = "Bluesky (@$bsky)",
                                sourceType = "Social Handle",
                                summary = text.take(220),
                                url = "https://bsky.app/profile/$bsky/post/$rkey",
                                publishedDate = rec.optString("createdAt", "").take(10),
                            ),
                        )
                        count++
                    }
                }
                statuses.add(ScanSourceStatus("Bluesky (@$bsky)", "Social Handle", "OK", "Fetched $count recent public posts", count))
            }.onFailure { e ->
                statuses.add(ScanSourceStatus("Bluesky (@$bsky)", "Social Handle", "Blocked / Auth Required", e.message ?: "Handle unreachable"))
            }
        }

        // 4. Honest status for login-walled social handles
        val walled = listOfNotNull(
            h.linkedinHandle.takeIf { it.isNotBlank() }?.let { "LinkedIn" },
            h.xHandle.takeIf { it.isNotBlank() }?.let { "X/Twitter" },
            h.instagramHandle.takeIf { it.isNotBlank() }?.let { "Instagram" },
        )
        if (walled.isNotEmpty()) {
            statuses.add(
                ScanSourceStatus(
                    walled.joinToString(", "),
                    "Social Handle",
                    "Manual Search",
                    "Connected for 1-tap launch — private API/login walls prevent unauthenticated scraping; copy any post/link into Add Source!",
                ),
            )
        }

        val ts = LocalDateTime.now().format(DateTimeFormatter.ofPattern("d MMM HH:mm"))
        val updated = h.copy(
            lastSyncedAt = ts,
            scholarWorksCount = worksCount,
            scholarCitations = citations,
            scholarHIndex = hIndex,
        )
        return HandleSyncResult(
            updatedHandles = updated,
            extractedTopics = topics.distinct().take(18),
            discoveredPosts = posts,
            statuses = statuses,
        )
    }

    private fun httpGet(urlStr: String, accept: String): String {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 7000
            readTimeout = 7000
            setRequestProperty("User-Agent", "FellowLift/1.16 (Android Academic Funding Comparator)")
            setRequestProperty("Accept", accept)
        }
        val code = conn.responseCode
        if (code !in 200..299) throw IllegalStateException("HTTP $code")
        return conn.inputStream.bufferedReader().use { it.readText() }
    }
}
