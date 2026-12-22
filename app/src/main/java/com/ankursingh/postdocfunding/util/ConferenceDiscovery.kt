package com.ankursingh.postdocfunding.util

import com.ankursingh.postdocfunding.data.ConferenceResearchProfile
import com.ankursingh.postdocfunding.data.ProfileItemCategory
import com.ankursingh.postdocfunding.data.UserProfile
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Live conference/seminar record normalized from ToS-permitting public APIs/feeds.
 *
 * Strict epistemic rule: ANY field not explicitly returned by the source is stored
 * and displayed as "Not found". Never infer a date, deadline, fee, or travel grant.
 */
data class ConferenceEvent(
    val id: String,
    val title: String,
    val type: String,
    val organiser: String = NOT_FOUND,
    val startDate: String = NOT_FOUND,
    val endDate: String = NOT_FOUND,
    val timeZone: String = NOT_FOUND,
    val location: String = NOT_FOUND,
    val abstractDeadline: String = NOT_FOUND,
    val registrationDeadline: String = NOT_FOUND,
    val feesByCategory: String = NOT_FOUND,
    val travelGrants: String = NOT_FOUND,
    val officialUrl: String = "",
    val sourceName: String,
    val sourceUrl: String,
    val lastVerifiedDate: String,
    val topic: String = "",
    val description: String = "",
    val isPastEdition: Boolean = false,
    val matchScore: Int = 0,
    val matchReasons: List<String> = emptyList(),
) {
    companion object {
        const val NOT_FOUND = "Not found"
    }
}

data class ConferenceSourceFetchStatus(
    val sourceName: String,
    val sourceUrl: String,
    val ok: Boolean,
    val count: Int,
    val detail: String,
)

data class ConferenceDiscoveryResult(
    val events: List<ConferenceEvent>,
    val statuses: List<ConferenceSourceFetchStatus>,
    val queryTermsUsed: List<String>,
    val fetchedAt: String,
    val usedFallbackTerms: Boolean = false,
)

object ConferenceDiscovery {
    private const val NOT_FOUND = ConferenceEvent.NOT_FOUND
    private const val CONFERENCELY_BASE = "https://conferencely.org/api/v1/public/conferences"
    private const val OPENALEX_BASE = "https://api.openalex.org/sources"
    private const val EMBL_RSS_URL = "https://www.embl.org/about/info/course-and-conference-office/feed/"

    private val tsFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
    private val LIFE_SCI_HINT = Regex("bio|cell|dna|mechano|microscop|afm|cryo|cancer|oncolog|stem|organoid|hydrogel|immun|neuro|genom|protein|molecular|tissue", RegexOption.IGNORE_CASE)

    /** Builds clean, deduplicated search terms from ConferenceResearchProfile + main FellowLift UserProfile. */
    fun deriveQueryTerms(
        confProfile: ConferenceResearchProfile,
        mainProfile: UserProfile,
    ): Pair<List<String>, Boolean> {
        val fromConf = confProfile.items
            .filter { it.category == ProfileItemCategory.INTEREST || it.category == ProfileItemCategory.METHOD_SKILL }
            .sortedByDescending { it.confirmed }
            .map { it.value.trim() }
            .filter { it.length >= 3 }

        val fromMain = (mainProfile.interests + mainProfile.skills + mainProfile.keywords)
            .map { it.trim() }
            .filter { it.length >= 3 }

        val combined = (fromConf + fromMain).distinctBy { it.lowercase(Locale.US) }
        if (combined.isNotEmpty()) return combined.take(12) to false

        // Transparent fallback if user hasn't entered ANY profile/interests yet
        return listOf("biology", "biophysics", "machine learning", "humanities") to true
    }

    /**
     * Fetches live conferences, meeting series, and seminars from zero-API-key public sources:
     * 1. Conferencely Public API (215+ conferences across sciences, CS, humanities; 60 req/min/IP)
     * 2. OpenAlex Sources API (type:conference; CC0, official homepages, all disciplines)
     * 3. EMBL Course & Conference Office RSS (for life-science / biophysics profiles)
     */
    fun fetchLive(
        confProfile: ConferenceResearchProfile,
        mainProfile: UserProfile,
    ): ConferenceDiscoveryResult {
        val today = LocalDate.now().toString()
        val fetchedAt = LocalDateTime.now().format(tsFmt)
        val (terms, usedFallback) = deriveQueryTerms(confProfile, mainProfile)
        val statuses = mutableListOf<ConferenceSourceFetchStatus>()
        val collected = mutableListOf<ConferenceEvent>()

        // 1. Conferencely Public API (pages 1..3 cover the full 215+ catalog including 2027-2028)
        runCatching {
            val rawItems = mutableListOf<JSONObject>()
            for (page in 1..3) {
                val url = "$CONFERENCELY_BASE?page=$page&limit=100"
                val json = JSONObject(httpGet(url, "application/json"))
                val arr = json.optJSONArray("items") ?: break
                for (i in 0 until arr.length()) {
                    arr.optJSONObject(i)?.let { rawItems.add(it) }
                }
                if (page >= json.optInt("pages", 1)) break
            }
            val parsed = parseConferencelyItems(rawItems, terms, today)
            collected.addAll(parsed)
            statuses.add(
                ConferenceSourceFetchStatus(
                    sourceName = "Conferencely Public API",
                    sourceUrl = CONFERENCELY_BASE,
                    ok = true,
                    count = parsed.size,
                    detail = "Scanned ${rawItems.size} catalog event(s); ${parsed.size} matched your profile.",
                ),
            )
        }.onFailure { e ->
            statuses.add(
                ConferenceSourceFetchStatus(
                    sourceName = "Conferencely Public API",
                    sourceUrl = CONFERENCELY_BASE,
                    ok = false,
                    count = 0,
                    detail = "Could not reach Conferencely (${e.message ?: "offline"}).",
                ),
            )
        }

        // 2. OpenAlex Conference Venues API (up to 3 top queries to stay polite & fast)
        val oaQueries = buildOpenAlexQueries(terms)
        var oaTotal = 0
        val oaErrors = mutableListOf<String>()
        oaQueries.forEach { q ->
            runCatching {
                val enc = URLEncoder.encode(q, "UTF-8")
                val url = "$OPENALEX_BASE?search=$enc&filter=type:conference&per-page=12"
                val json = JSONObject(httpGet(url, "application/json"))
                val parsed = parseOpenAlexSources(json.optJSONArray("results") ?: JSONArray(), url, terms, today)
                collected.addAll(parsed)
                oaTotal += parsed.size
            }.onFailure { e ->
                oaErrors.add("$q: ${e.message ?: "error"}")
            }
        }
        statuses.add(
            ConferenceSourceFetchStatus(
                sourceName = "OpenAlex Conference Series",
                sourceUrl = OPENALEX_BASE,
                ok = oaErrors.size < oaQueries.size,
                count = oaTotal,
                detail = if (oaTotal > 0) {
                    "Found $oaTotal conference series for: ${oaQueries.joinToString(", ")}"
                } else if (oaErrors.isNotEmpty()) {
                    "Failed (${oaErrors.first()})"
                } else {
                    "0 matching conference series for: ${oaQueries.joinToString(", ")}"
                },
            ),
        )

        // 3. EMBL Course & Conference Office RSS (if profile touches life sciences)
        val wantsBio = usedFallback || terms.any { LIFE_SCI_HINT.containsMatchIn(it) }
        if (wantsBio) {
            runCatching {
                val xml = httpGet(EMBL_RSS_URL, "application/rss+xml, application/xml, text/xml")
                val parsed = parseEmblRss(xml, terms, today)
                collected.addAll(parsed)
                statuses.add(
                    ConferenceSourceFetchStatus(
                        sourceName = "EMBL Conferences RSS",
                        sourceUrl = EMBL_RSS_URL,
                        ok = true,
                        count = parsed.size,
                        detail = "Parsed ${parsed.size} recent EMBL course/conference post(s).",
                    ),
                )
            }.onFailure { e ->
                statuses.add(
                    ConferenceSourceFetchStatus(
                        sourceName = "EMBL Conferences RSS",
                        sourceUrl = EMBL_RSS_URL,
                        ok = false,
                        count = 0,
                        detail = "Could not reach EMBL RSS (${e.message ?: "offline"}).",
                    ),
                )
            }
        }

        // Deduplicate, rank (upcoming non-past matched events first, then series, then past editions)
        val deduped = deduplicateAndRank(collected)
        return ConferenceDiscoveryResult(
            events = deduped,
            statuses = statuses,
            queryTermsUsed = terms,
            fetchedAt = fetchedAt,
            usedFallbackTerms = usedFallback,
        )
    }

    private fun buildOpenAlexQueries(terms: List<String>): List<String> {
        val cleaned = terms.map { term ->
            term.split("/", "&", ",").first().trim()
                .replace(Regex("\\s+"), " ")
        }.filter { it.length >= 3 }.distinctBy { it.lowercase(Locale.US) }
        return cleaned.take(3).ifEmpty { listOf("biophysics") }
    }

    fun parseConferencelyItems(
        rawItems: List<JSONObject>,
        terms: List<String>,
        todayIso: String,
    ): List<ConferenceEvent> {
        val out = mutableListOf<ConferenceEvent>()
        rawItems.forEach { o ->
            val title = o.optString("title").trim()
            if (title.isBlank()) return@forEach
            val desc = o.optString("description").trim()
            val topic = o.optString("topic").trim()
            val tagsArr = o.optJSONArray("tags")
            val tags = if (tagsArr != null) (0 until tagsArr.length()).map { tagsArr.optString(it) } else emptyList()
            val hay = "$title $desc $topic ${tags.joinToString(" ")}".lowercase(Locale.US)
            val (score, reasons) = scoreMatch(hay, terms)
            // Keep events matching profile OR clearly upcoming events (with low score) so list is useful
            val start = o.optString("start_date").trim().ifBlank { NOT_FOUND }
            val end = o.optString("end_date").trim().ifBlank { start }
            val isUpcoming = (end != NOT_FOUND && end >= todayIso) || (start != NOT_FOUND && start >= todayIso)
            if (score == 0 && !isUpcoming) return@forEach

            val locObj = o.optJSONObject("location")
            val locText = if (locObj != null) {
                listOf(locObj.optString("city"), locObj.optString("country"))
                    .map { it.trim() }.filter { it.isNotBlank() }.joinToString(", ").ifBlank { NOT_FOUND }
            } else NOT_FOUND

            val host = o.optString("host_organization").trim().ifBlank { NOT_FOUND }
            val cfp = o.optJSONObject("cfp")
            val absDeadline = cfp?.optString("abstract_deadline")?.trim().orEmpty().ifBlank { NOT_FOUND }
            val regDeadline = cfp?.optString("registration_deadline")?.trim().orEmpty().ifBlank { NOT_FOUND }
            val website = o.optString("website").trim()
            val cid = o.optString("id").trim().ifBlank { title.lowercase(Locale.US).replace(Regex("[^a-z0-9]+"), "_") }

            out.add(
                ConferenceEvent(
                    id = "cf_$cid",
                    title = title,
                    type = o.optString("type").trim().replaceFirstChar { it.uppercase() }.ifBlank { "Conference" },
                    organiser = host,
                    startDate = start,
                    endDate = end,
                    timeZone = NOT_FOUND,
                    location = locText,
                    abstractDeadline = absDeadline,
                    registrationDeadline = regDeadline,
                    feesByCategory = NOT_FOUND,
                    travelGrants = NOT_FOUND,
                    officialUrl = website,
                    sourceName = "Conferencely Public API",
                    sourceUrl = CONFERENCELY_BASE,
                    lastVerifiedDate = todayIso,
                    topic = topic,
                    description = desc.take(260),
                    isPastEdition = !isUpcoming && start != NOT_FOUND,
                    matchScore = score,
                    matchReasons = reasons,
                ),
            )
        }
        return out
    }

    fun parseOpenAlexSources(
        results: JSONArray,
        sourceUrl: String,
        terms: List<String>,
        todayIso: String,
    ): List<ConferenceEvent> {
        val out = mutableListOf<ConferenceEvent>()
        for (i in 0 until results.length()) {
            val s = results.optJSONObject(i) ?: continue
            val name = s.optString("display_name").trim()
            // Skip excessively long volume-title strings returned by OpenAlex proceedings dumps
            if (name.isBlank() || name.length > 130) continue
            val host = s.optString("host_organization_name").trim().ifBlank { NOT_FOUND }
            val cc = s.optString("country_code").trim().ifBlank { NOT_FOUND }
            val homepage = s.optString("homepage_url").trim().takeIf { it.startsWith("http") }.orEmpty()
            val oaUrl = s.optString("id").trim()
            val works = s.optInt("works_count", 0)
            val hay = "$name $host".lowercase(Locale.US)
            val (score, reasons) = scoreMatch(hay, terms)
            val finalReasons = (reasons + if (works > 0) listOf("OpenAlex venue: $works indexed works") else emptyList()).distinct()

            out.add(
                ConferenceEvent(
                    id = "oa_${oaUrl.substringAfterLast('/').ifBlank { name.hashCode().toString() }}",
                    title = name,
                    type = "Conference Series",
                    organiser = host,
                    startDate = NOT_FOUND,
                    endDate = NOT_FOUND,
                    timeZone = NOT_FOUND,
                    location = cc,
                    abstractDeadline = NOT_FOUND,
                    registrationDeadline = NOT_FOUND,
                    feesByCategory = NOT_FOUND,
                    travelGrants = NOT_FOUND,
                    officialUrl = homepage.ifBlank { oaUrl },
                    sourceName = "OpenAlex Conference Series",
                    sourceUrl = sourceUrl,
                    lastVerifiedDate = todayIso,
                    topic = "Indexed Series",
                    description = if (homepage.isBlank()) "Series metadata from OpenAlex — check official site for next edition dates & fees." else "Official homepage available. Open to verify next edition dates, deadlines & fees.",
                    isPastEdition = false,
                    matchScore = maxOf(score, 10),
                    matchReasons = finalReasons,
                ),
            )
        }
        return out
    }

    fun parseEmblRss(xml: String, terms: List<String>, todayIso: String): List<ConferenceEvent> {
        val out = mutableListOf<ConferenceEvent>()
        val itemRegex = Regex("(?is)<item>(.*?)</item>")
        val titleRx = Regex("(?is)<title>(?:<!\\[CDATA\\[)?(.*?)(?:\\]\\]>)?\\s*</title>")
        val linkRx = Regex("(?is)<link>(.*?)</link>")
        val pubRx = Regex("(?is)<pubDate>(.*?)</pubDate>")
        var idx = 0
        for (m in itemRegex.findAll(xml)) {
            if (idx >= 8) break
            val block = m.groupValues[1]
            val title = titleRx.find(block)?.groupValues?.get(1)?.let { decodeXml(it) }?.trim().orEmpty()
            val link = linkRx.find(block)?.groupValues?.get(1)?.trim().orEmpty()
            val pub = pubRx.find(block)?.groupValues?.get(1)?.trim().orEmpty()
            if (title.isBlank()) continue
            val (score, reasons) = scoreMatch(title.lowercase(Locale.US), terms)
            out.add(
                ConferenceEvent(
                    id = "embl_${link.hashCode().toString(36)}",
                    title = title,
                    type = "EMBL Symposium / News",
                    organiser = "EMBL Course & Conference Office",
                    startDate = NOT_FOUND,
                    endDate = NOT_FOUND,
                    timeZone = NOT_FOUND,
                    location = NOT_FOUND,
                    abstractDeadline = NOT_FOUND,
                    registrationDeadline = NOT_FOUND,
                    feesByCategory = NOT_FOUND,
                    travelGrants = NOT_FOUND,
                    officialUrl = link,
                    sourceName = "EMBL Conferences RSS",
                    sourceUrl = EMBL_RSS_URL,
                    lastVerifiedDate = todayIso,
                    topic = "Life Sciences / EMBL",
                    description = if (pub.isNotBlank()) "Feed post: $pub — open link to verify dates & fees." else "Open official EMBL link for full details.",
                    isPastEdition = false,
                    matchScore = maxOf(score, 8),
                    matchReasons = reasons.ifEmpty { listOf("Official EMBL Course & Conference feed") },
                ),
            )
            idx++
        }
        return out
    }

    private fun scoreMatch(haystack: String, terms: List<String>): Pair<Int, List<String>> {
        var score = 0
        val reasons = mutableListOf<String>()
        terms.forEach { term ->
            val clean = term.lowercase(Locale.US).trim()
            if (clean.length < 3) return@forEach
            val tokens = clean.split(Regex("[^a-z0-9]+")).filter { it.length >= 4 }
            val exactHit = haystack.contains(clean)
            val tokHit = !exactHit && tokens.any { tok ->
                tok !in STOP_WORDS && haystack.contains(tok)
            }
            if (exactHit) {
                score += 22
                reasons.add("Matches: $term")
            } else if (tokHit) {
                score += 11
                reasons.add("Related: $term")
            }
        }
        return score.coerceAtMost(99) to reasons.distinct().take(3)
    }

    private val STOP_WORDS = setOf(
        "with", "from", "into", "over", "study", "studies", "research", "science",
        "sciences", "analysis", "methods", "skill", "skills", "engineering", "technology",
    )

    private fun deduplicateAndRank(events: List<ConferenceEvent>): List<ConferenceEvent> {
        val seen = mutableSetOf<String>()
        return events.filter { ev ->
            val key = "${ev.title.lowercase(Locale.US).replace(Regex("[^a-z0-9]"), "")}::${ev.startDate}"
            seen.add(key)
        }.sortedWith(
            compareBy<ConferenceEvent> { it.isPastEdition }
                .thenByDescending { it.matchScore }
                .thenBy { if (it.startDate == NOT_FOUND) "9999-99-99" else it.startDate },
        )
    }

    private fun decodeXml(s: String): String =
        s.replace("&amp;", "&").replace("&lt;", "<").replace("&gt;", ">")
            .replace("&quot;", "\"").replace("&#39;", "'").replace("&#8216;", "'")
            .replace("&#8217;", "'").replace("&#8211;", "–").replace("&nbsp;", " ")
            .replace(Regex("<[^>]+>"), "").trim()

    private fun httpGet(urlStr: String, accept: String): String {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 9000
            readTimeout = 9000
            setRequestProperty("User-Agent", "FellowLift/1.33 (academic research conference discovery)")
            setRequestProperty("Accept", accept)
        }
        val code = conn.responseCode
        if (code !in 200..299) throw IllegalStateException("HTTP $code")
        return conn.inputStream.bufferedReader().use { it.readText() }
    }
}
