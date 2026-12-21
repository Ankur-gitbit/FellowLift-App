package com.ankursingh.postdocfunding.util

import com.ankursingh.postdocfunding.data.DegreeFilter
import com.ankursingh.postdocfunding.data.DiscoveredOpportunity
import com.ankursingh.postdocfunding.data.ScanSourceStatus
import com.ankursingh.postdocfunding.data.UserProfile
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class ScanBatchResult(
    val opportunities: List<DiscoveredOpportunity>,
    val statuses: List<ScanSourceStatus>,
)

data class ManualSearchPortal(
    val name: String,
    val category: String,
    val url: String,
    val note: String,
)

/**
 * Real Open-Access + Public Social API Scanner with honest fallback reporting.
 * - Live HTTP: OpenAlex REST API, Crossref REST API, Bluesky Public Search API, Reddit JSON (graceful fallback on 403/rate-limit)
 * - Manual Deep-Link Launchers: LinkedIn, X/Twitter, EURAXESS, Nature Careers, jobs.ac.uk, FindAPostdoc, ScholarshipsDb
 */
object SourceScanner {
    fun buildQuery(profile: UserProfile): String {
        val stage = when (profile.degreeTarget) {
            DegreeFilter.PHD -> "PhD fellowship"
            DegreeFilter.POSTDOC -> "postdoctoral fellowship"
            DegreeFilter.ALL -> "PhD postdoctoral fellowship"
        }
        val topDomain = profile.interests.firstOrNull() ?: "biophysics"
        return "$stage $topDomain"
    }

    fun scanLiveSources(profile: UserProfile): ScanBatchResult {
        val query = buildQuery(profile)
        val enc = URLEncoder.encode(query, "UTF-8")
        val items = mutableListOf<DiscoveredOpportunity>()
        val statuses = mutableListOf<ScanSourceStatus>()

        // 1. OpenAlex (Open Access academic index — no API key!)
        runCatching {
            val url = "https://api.openalex.org/works?search=$enc&per-page=5&sort=publication_date:desc"
            val body = httpGet(url)
            val arr = JSONObject(body).optJSONArray("results")
            var count = 0
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val title = o.optString("title").takeIf { it.isNotBlank() } ?: continue
                    val link = o.optString("doi").takeIf { it.isNotBlank() } ?: o.optString("id")
                    val pubDate = o.optString("publication_date", "")
                    items.add(
                        DiscoveredOpportunity(
                            id = "oa_$i${title.hashCode()}",
                            title = title,
                            sourceName = "OpenAlex",
                            sourceType = "Open Access API",
                            summary = "Recent open-access publication / grant call matched to \"$query\"",
                            url = link,
                            publishedDate = pubDate,
                            matchedKeywords = profile.interests.take(2),
                        ),
                    )
                    count++
                }
            }
            statuses.add(ScanSourceStatus("OpenAlex Open-Access API", "Open Access", "OK", "Live search returned $count items", count))
        }.onFailure { e ->
            statuses.add(ScanSourceStatus("OpenAlex Open-Access API", "Open Access", "Error", e.message ?: "Network unavailable"))
        }

        // 2. Crossref REST API (Open metadata — no API key!)
        runCatching {
            val url = "https://api.crossref.org/works?query=$enc&rows=4&sort=published&order=desc"
            val body = httpGet(url)
            val arr = JSONObject(body).getJSONObject("message").optJSONArray("items")
            var count = 0
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val title = o.optJSONArray("title")?.optString(0)?.takeIf { it.isNotBlank() } ?: continue
                    val link = o.optString("URL", "")
                    items.add(
                        DiscoveredOpportunity(
                            id = "cr_$i${title.hashCode()}",
                            title = title,
                            sourceName = "Crossref",
                            sourceType = "Open Access API",
                            summary = "Publisher/funder record matching \"$query\"",
                            url = link,
                            publishedDate = "",
                            matchedKeywords = profile.interests.take(2),
                        ),
                    )
                    count++
                }
            }
            statuses.add(ScanSourceStatus("Crossref REST API", "Open Access", "OK", "Live search returned $count items", count))
        }.onFailure { e ->
            statuses.add(ScanSourceStatus("Crossref REST API", "Open Access", "Error", e.message ?: "Network unavailable"))
        }

        // 3. Bluesky Public Search API (Open social academic chatter — no key!)
        runCatching {
            val bskyQ = URLEncoder.encode(
                when (profile.degreeTarget) {
                    DegreeFilter.PHD -> "PhD position ${profile.interests.firstOrNull() ?: "biology"}"
                    else -> "postdoc fellowship ${profile.interests.firstOrNull() ?: "mechanobiology"}"
                },
                "UTF-8",
            )
            val url = "https://public.api.bsky.app/xrpc/app.bsky.feed.searchPosts?q=$bskyQ&limit=5"
            val body = httpGet(url)
            val posts = JSONObject(body).optJSONArray("posts")
            var count = 0
            if (posts != null) {
                for (i in 0 until posts.length()) {
                    val p = posts.getJSONObject(i)
                    val rec = p.optJSONObject("record") ?: continue
                    val text = rec.optString("text", "").take(220)
                    val handle = p.optJSONObject("author")?.optString("handle", "user") ?: "user"
                    val rkey = p.optString("uri", "").substringAfterLast("/")
                    items.add(
                        DiscoveredOpportunity(
                            id = "bsky_$i${rkey.hashCode()}",
                            title = "@$handle: ${text.lines().firstOrNull()?.take(80) ?: "Post"}",
                            sourceName = "Bluesky",
                            sourceType = "Social (Public)",
                            summary = text,
                            url = "https://bsky.app/profile/$handle/post/$rkey",
                            publishedDate = rec.optString("createdAt", "").take(10),
                            matchedKeywords = profile.interests.take(2),
                        ),
                    )
                    count++
                }
            }
            statuses.add(ScanSourceStatus("Bluesky Public Academic Feed", "Social Media", "OK", "Scanned $count live public posts", count))
        }.onFailure { e ->
            statuses.add(ScanSourceStatus("Bluesky Public Academic Feed", "Social Media", "Blocked / Auth Required", e.message ?: "Endpoint blocked/unavailable"))
        }

        // 4. Reddit r/postdoc & r/PhD public JSON feed (gracefully reports 403 if rate-limited)
        runCatching {
            val sub = if (profile.degreeTarget == DegreeFilter.PHD) "PhD" else "postdoc"
            val url = "https://www.reddit.com/r/$sub/search.json?q=$enc&restrict_sr=1&sort=new&limit=4"
            val body = httpGet(url)
            val children = JSONObject(body).getJSONObject("data").optJSONArray("children")
            var count = 0
            if (children != null) {
                for (i in 0 until children.length()) {
                    val d = children.getJSONObject(i).getJSONObject("data")
                    val title = d.optString("title", "")
                    val perm = d.optString("permalink", "")
                    if (title.isBlank()) continue
                    items.add(
                        DiscoveredOpportunity(
                            id = "rd_$i${title.hashCode()}",
                            title = title,
                            sourceName = "Reddit r/$sub",
                            sourceType = "Social (Public)",
                            summary = d.optString("selftext", "").take(200),
                            url = "https://www.reddit.com$perm",
                            publishedDate = "",
                            matchedKeywords = profile.interests.take(1),
                        ),
                    )
                    count++
                }
            }
            statuses.add(ScanSourceStatus("Reddit r/$sub", "Social Media", "OK", "Fetched $count recent posts", count))
        }.onFailure {
            statuses.add(
                ScanSourceStatus(
                    "Reddit (r/postdoc, r/PhD)",
                    "Social Media",
                    "Blocked / Auth Required",
                    "Rate-limited/403 without OAuth — use Manual Search or Upload Source below",
                ),
            )
        }

        // Honest protocol notes for login-walled social platforms
        statuses.add(
            ScanSourceStatus(
                "LinkedIn & X (Twitter)",
                "Social Media",
                "Manual Search",
                "Login/ToS blocks automated scraping on mobile without paid API keys — use 1-tap Deep-Link Search or paste any post/link into Upload Source!",
            ),
        )

        return ScanBatchResult(opportunities = items, statuses = statuses)
    }

    /** Attempts lightweight HTTP fetch of a user-pasted URL to extract title & description. */
    fun fetchUrlMetadata(rawUrl: String): Pair<String, String> {
        val body = httpGet(rawUrl)
        val title = Regex("(?is)<title[^>]*>(.*?)</title>").find(body)?.groupValues?.get(1)
            ?.replace(Regex("\\s+"), " ")?.trim().orEmpty()
        val desc = Regex("(?is)<meta[^>]+name=[\"']description[\"'][^>]+content=[\"']([^\"']+)[\"']").find(body)?.groupValues?.get(1)
            ?.replace(Regex("\\s+"), " ")?.trim().orEmpty()
        val stripped = body
            .replace(Regex("(?is)<script.*?</script>"), " ")
            .replace(Regex("(?is)<style.*?</style>"), " ")
            .replace(Regex("<[^>]+>"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(1800)
        return title to (if (desc.isNotBlank()) "$desc\n$stripped" else stripped)
    }

    fun manualSearchPortals(profile: UserProfile): List<ManualSearchPortal> {
        val q = URLEncoder.encode(buildQuery(profile), "UTF-8")
        val dom = URLEncoder.encode(profile.interests.firstOrNull() ?: "biophysics", "UTF-8")
        return listOf(
            ManualSearchPortal("EURAXESS (EU Jobs & MSCA)", "Open Access", "https://euraxess.ec.europa.eu/jobs/search?keywords=$q", "Official EU portal for PhD & Postdoc grants"),
            ManualSearchPortal("Nature Careers", "Open Access", "https://www.nature.com/naturecareers/jobs/search?q=$q", "Leading global life-science/biophysics postings"),
            ManualSearchPortal("AcademicJobsOnline (Faculty / PI)", "Faculty & PI Board", "https://academicjobsonline.org/ajo/jobs?q=$dom", "Tenure-track AP, Group Leader & PI listings"),
            ManualSearchPortal("HigherEdJobs (Faculty)", "Faculty & PI Board", "https://www.higheredjobs.com/search/advanced_action.cfm?Keyword=$dom", "Assistant Professor & university faculty calls"),
            ManualSearchPortal("India Faculty (IIT/IISER/IISc)", "Faculty & PI Board", "https://www.google.com/search?q=faculty+recruitment+IIT+IISER+IISc+NCBS+$dom", "Assistant Professor / PI recruitment in India"),
            ManualSearchPortal("jobs.ac.uk (UK)", "Open Access", "https://www.jobs.ac.uk/search/?keywords=$q", "UK universities, Lecturer, PI, Crick, Cambridge, Oxford"),
            ManualSearchPortal("FindAPostdoc / FindAPhD", "Open Access", if (profile.degreeTarget == DegreeFilter.PHD) "https://www.findaphd.com/phds/?Keywords=$dom" else "https://www.findapostdoc.com/search/postdoc.aspx?Keywords=$dom", "International doctoral & postdoc directory"),
            ManualSearchPortal("LinkedIn Jobs / Posts", "Social Media", "https://www.linkedin.com/search/results/content/?keywords=$q", "Open in LinkedIn app, then paste any call into Upload Source"),
            ManualSearchPortal("X / Twitter Live Search", "Social Media", "https://x.com/search?q=$q&f=live", "Find live PI hiring threads; copy URL/text to Upload Source"),
            ManualSearchPortal("Scholarships / Grants (Google)", "Open Access", "https://www.google.com/search?q=$q+deadline+2027", "Quick web sweep for newly announced calls"),
        )
    }

    private fun httpGet(urlStr: String): String {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 7000
            readTimeout = 7000
            setRequestProperty("User-Agent", "FellowLift/1.16 (Android Academic Funding Comparator)")
            setRequestProperty("Accept", "application/json,text/html,application/xml;q=0.9,*/*;q=0.8")
        }
        val code = conn.responseCode
        if (code !in 200..299) throw IllegalStateException("HTTP $code")
        return conn.inputStream.bufferedReader().use { it.readText() }
    }
}
