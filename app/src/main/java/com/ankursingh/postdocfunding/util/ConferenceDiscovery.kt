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
 * Phase 2 normalized conference/seminar record.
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
    val mode: String = "Unknown", // In-person | Online | Hybrid | Unknown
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
    val issn: List<String> = emptyList(),
    val worksCount: Int = 0,
    val seriesKey: String = "",
    val editionYear: Int? = null,
    val deadlineChangedFlag: Boolean = false,
    val previousDeadline: String = "",
    val isPastEdition: Boolean = false,
    val matchScore: Int = 0,
    val matchReasons: List<String> = emptyList(),
) {
    companion object {
        const val NOT_FOUND = "Not found"
    }
}

data class ConfigurableConfSource(
    val id: String,
    val name: String,
    val discipline: String,
    val accessMethod: String,
    val cost: String,
    val rateLimit: String,
    val url: String,
    val enabledByDefault: Boolean = true,
)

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
    val usedBackendUrl: String = "",
)

object ConferenceDiscovery {
    private const val NOT_FOUND = ConferenceEvent.NOT_FOUND
    private const val CONFERENCELY_BASE = "https://conferencely.org/api/v1/public/conferences"
    private const val OPENALEX_BASE = "https://api.openalex.org/sources"
    private const val EMBL_RSS_URL = "https://www.embl.org/about/info/course-and-conference-office/feed/"
    private const val INDICO_CERN_URL = "https://indico.cern.ch/export/categ/1.json"

    val DEFAULT_SOURCES: List<ConfigurableConfSource> = listOf(
        ConfigurableConfSource("conferencely", "Conferencely Public API", "All", "REST JSON", "Free", "60 req/min/IP", CONFERENCELY_BASE, true),
        ConfigurableConfSource("openalex_confs", "OpenAlex Conference Series", "All", "REST JSON", "Free (CC0)", "Shared free pool", OPENALEX_BASE, true),
        ConfigurableConfSource("embl_rss", "EMBL Conferences RSS", "Biology / Life Sci", "RSS XML", "Free", "Polite GET", EMBL_RSS_URL, true),
        ConfigurableConfSource("indico_cern", "CERN Indico Seminars", "Physics / CS", "REST JSON", "Free", "Polite GET", INDICO_CERN_URL, false),
    )

    private val tsFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
    private val LIFE_SCI_HINT = Regex("bio|cell|dna|mechano|microscop|afm|cryo|cancer|oncolog|stem|organoid|hydrogel|immun|neuro|genom|protein|molecular|tissue", RegexOption.IGNORE_CASE)

    fun normalizeSeriesKey(title: String): String =
        title.lowercase(Locale.US)
            .replace(Regex("\\b(19|20)\\d{2}\\b"), "")
            .replace(Regex("\\b\\d+(st|nd|rd|th)\\b"), "")
            .replace(Regex("[^a-z0-9]+"), " ")
            .trim()
            .replace(Regex("\\s+"), "_")

    fun extractEditionYear(title: String, startDate: String): Int? {
        Regex("^((?:19|20)\\d{2})-").find(startDate)?.let { return it.groupValues[1].toIntOrNull() }
        Regex("\\b((?:19|20)\\d{2})\\b").find(title)?.let { return it.groupValues[1].toIntOrNull() }
        return null
    }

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
        return listOf("biology", "biophysics", "machine learning", "humanities") to true
    }

    fun detectDeadlineChanges(
        nextEvents: List<ConferenceEvent>,
        prevEvents: List<ConferenceEvent>,
    ): List<ConferenceEvent> {
        val prevById = prevEvents.associateBy { it.id }
        return nextEvents.map { ev ->
            val prev = prevById[ev.id]
            val changed = prev != null && (
                (prev.abstractDeadline != NOT_FOUND && prev.abstractDeadline != ev.abstractDeadline) ||
                    (prev.registrationDeadline != NOT_FOUND && prev.registrationDeadline != ev.registrationDeadline) ||
                    (prev.startDate != NOT_FOUND && prev.startDate != ev.startDate)
                )
            val prevD = when {
                !changed || prev == null -> ""
                prev.abstractDeadline != ev.abstractDeadline && prev.abstractDeadline != NOT_FOUND -> prev.abstractDeadline
                prev.registrationDeadline != ev.registrationDeadline && prev.registrationDeadline != NOT_FOUND -> prev.registrationDeadline
                else -> prev.startDate
            }
            ev.copy(
                seriesKey = ev.seriesKey.ifBlank { normalizeSeriesKey(ev.title) },
                editionYear = ev.editionYear ?: extractEditionYear(ev.title, ev.startDate),
                deadlineChangedFlag = changed,
                previousDeadline = prevD,
            )
        }
    }

    fun fetchLive(
        confProfile: ConferenceResearchProfile,
        mainProfile: UserProfile,
        enabledSourceIds: Set<String> = DEFAULT_SOURCES.filter { it.enabledByDefault }.map { it.id }.toSet(),
        backendBaseUrl: String = "",
        previousEvents: List<ConferenceEvent> = emptyList(),
    ): ConferenceDiscoveryResult {
        val today = LocalDate.now().toString()
        val fetchedAt = LocalDateTime.now().format(tsFmt)
        val (terms, usedFallback) = deriveQueryTerms(confProfile, mainProfile)
        val statuses = mutableListOf<ConferenceSourceFetchStatus>()
        val collected = mutableListOf<ConferenceEvent>()
        var usedBackend = ""

        // Optional server-side Cloudflare Worker backend first (zero API keys in client code!)
        val cleanBackend = backendBaseUrl.trim().trimEnd('/')
        if (cleanBackend.startsWith("http://") || cleanBackend.startsWith("https://")) {
            val workerRes = runCatching {
                val q = URLEncoder.encode(terms.take(3).joinToString(" "), "UTF-8")
                val url = "$cleanBackend/v1/events?q=$q"
                val json = JSONObject(httpGet(url, "application/json"))
                val arr = json.optJSONArray("events") ?: JSONArray()
                val out = mutableListOf<ConferenceEvent>()
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val issnArr = o.optJSONArray("issn") ?: JSONArray()
                    val title = o.optString("title").trim()
                    if (title.isBlank()) continue
                    out.add(
                        ConferenceEvent(
                            id = o.optString("id"),
                            title = title,
                            type = o.optString("type", "Conference"),
                            organiser = o.optString("organiser", NOT_FOUND),
                            startDate = o.optString("startDate", NOT_FOUND),
                            endDate = o.optString("endDate", NOT_FOUND),
                            timeZone = o.optString("timeZone", NOT_FOUND),
                            location = o.optString("location", NOT_FOUND),
                            mode = o.optString("mode", "Unknown"),
                            abstractDeadline = o.optString("abstractDeadline", NOT_FOUND),
                            registrationDeadline = o.optString("registrationDeadline", NOT_FOUND),
                            feesByCategory = o.optString("feesByCategory", NOT_FOUND),
                            travelGrants = o.optString("travelGrants", NOT_FOUND),
                            officialUrl = o.optString("officialUrl", ""),
                            sourceName = o.optString("sourceName", "Conference Worker"),
                            sourceUrl = o.optString("sourceUrl", url),
                            lastVerifiedDate = o.optString("lastVerifiedDate", today),
                            topic = o.optString("topic", ""),
                            description = o.optString("description", ""),
                            issn = (0 until issnArr.length()).map { issnArr.optString(it) },
                            worksCount = o.optInt("worksCount", 0),
                            seriesKey = o.optString("seriesKey", normalizeSeriesKey(title)),
                            editionYear = if (o.has("editionYear") && !o.isNull("editionYear")) o.optInt("editionYear") else extractEditionYear(title, o.optString("startDate")),
                            deadlineChangedFlag = o.optBoolean("deadlineChangedFlag", false),
                            previousDeadline = o.optString("previousDeadline", ""),
                            isPastEdition = o.optBoolean("isPastEdition", false),
                        ),
                    )
                }
                out
            }.getOrNull()

            if (workerRes != null && workerRes.isNotEmpty()) {
                collected.addAll(workerRes)
                usedBackend = cleanBackend
                statuses.add(ConferenceSourceFetchStatus("Conference Worker Backend", cleanBackend, true, workerRes.size, "Server-side cached feed returned ${workerRes.size} record(s)."))
            } else {
                statuses.add(ConferenceSourceFetchStatus("Conference Worker Backend", cleanBackend, false, 0, "Backend unreachable — falling back to direct zero-key public APIs."))
            }
        }

        // Direct zero-key public API fallback / primary mode
        if (usedBackend.isBlank()) {
            if ("conferencely" in enabledSourceIds) {
                runCatching {
                    val rawItems = mutableListOf<JSONObject>()
                    for (page in 1..3) {
                        val json = JSONObject(httpGet("$CONFERENCELY_BASE?page=$page&limit=100", "application/json"))
                        val arr = json.optJSONArray("items") ?: break
                        for (i in 0 until arr.length()) arr.optJSONObject(i)?.let { rawItems.add(it) }
                        if (page >= json.optInt("pages", 1)) break
                    }
                    val parsed = parseConferencelyItems(rawItems, terms, today)
                    collected.addAll(parsed)
                    statuses.add(ConferenceSourceFetchStatus("Conferencely Public API", CONFERENCELY_BASE, true, parsed.size, "Scanned ${rawItems.size} catalog events; ${parsed.size} kept."))
                }.onFailure { e ->
                    statuses.add(ConferenceSourceFetchStatus("Conferencely Public API", CONFERENCELY_BASE, false, 0, "Unreachable (${e.message ?: "offline"})."))
                }
            }

            if ("openalex_confs" in enabledSourceIds) {
                val oaQueries = buildOpenAlexQueries(terms)
                var oaTotal = 0
                val oaErrs = mutableListOf<String>()
                oaQueries.forEach { q ->
                    runCatching {
                        val enc = URLEncoder.encode(q, "UTF-8")
                        val url = "$OPENALEX_BASE?search=$enc&filter=type:conference&per-page=12"
                        val json = JSONObject(httpGet(url, "application/json"))
                        val parsed = parseOpenAlexSources(json.optJSONArray("results") ?: JSONArray(), url, terms, today)
                        collected.addAll(parsed)
                        oaTotal += parsed.size
                    }.onFailure { e -> oaErrs.add("$q: ${e.message}") }
                }
                statuses.add(
                    ConferenceSourceFetchStatus(
                        "OpenAlex Conference Series",
                        OPENALEX_BASE,
                        oaErrs.size < oaQueries.size,
                        oaTotal,
                        if (oaTotal > 0) "Found $oaTotal series for: ${oaQueries.joinToString(", ")}" else (oaErrs.firstOrNull() ?: "0 matches"),
                    ),
                )
            }

            val wantsBio = usedFallback || terms.any { LIFE_SCI_HINT.containsMatchIn(it) }
            if ("embl_rss" in enabledSourceIds && wantsBio) {
                runCatching {
                    val xml = httpGet(EMBL_RSS_URL, "application/rss+xml, application/xml, text/xml")
                    val parsed = parseEmblRss(xml, terms, today)
                    collected.addAll(parsed)
                    statuses.add(ConferenceSourceFetchStatus("EMBL Conferences RSS", EMBL_RSS_URL, true, parsed.size, "Parsed ${parsed.size} recent EMBL post(s)."))
                }.onFailure { e ->
                    statuses.add(ConferenceSourceFetchStatus("EMBL Conferences RSS", EMBL_RSS_URL, false, 0, "Unreachable (${e.message ?: "offline"})."))
                }
            }

            if ("indico_cern" in enabledSourceIds) {
                runCatching {
                    val toDate = LocalDate.now().plusDays(90).toString()
                    val url = "$INDICO_CERN_URL?from=$today&to=$toDate&limit=10"
                    val json = JSONObject(httpGet(url, "application/json"))
                    val arr = json.optJSONArray("results") ?: JSONArray()
                    var cnt = 0
                    for (i in 0 until arr.length()) {
                        val ev = arr.optJSONObject(i) ?: continue
                        val cat = ev.optString("category")
                        if (cat.contains("TEST", true)) continue
                        val title = ev.optString("title").trim()
                        if (title.isBlank()) continue
                        val sd = ev.optJSONObject("startDate")
                        val ed = ev.optJSONObject("endDate")
                        val loc = ev.optString("location").trim().ifBlank { NOT_FOUND }
                        collected.add(
                            ConferenceEvent(
                                id = "indico_${ev.optString("id")}",
                                title = title,
                                type = ev.optString("type").replaceFirstChar { it.uppercase() }.ifBlank { "Seminar" },
                                organiser = "CERN Indico ($cat)",
                                startDate = sd?.optString("date").orEmpty().ifBlank { NOT_FOUND },
                                endDate = ed?.optString("date").orEmpty().ifBlank { NOT_FOUND },
                                timeZone = sd?.optString("tz").orEmpty().ifBlank { NOT_FOUND },
                                location = loc,
                                mode = if (loc.equals("Online", true)) "Online" else "In-person",
                                officialUrl = ev.optString("url"),
                                sourceName = "CERN Indico Seminars",
                                sourceUrl = url,
                                lastVerifiedDate = today,
                                topic = "Physics / Computing",
                                description = ev.optString("description").replace(Regex("<[^>]+>"), "").trim().take(240),
                            ),
                        )
                        cnt++
                    }
                    statuses.add(ConferenceSourceFetchStatus("CERN Indico Seminars", INDICO_CERN_URL, true, cnt, "Fetched $cnt upcoming public seminar(s)."))
                }.onFailure { e ->
                    statuses.add(ConferenceSourceFetchStatus("CERN Indico Seminars", INDICO_CERN_URL, false, 0, "Unreachable (${e.message ?: "offline"})."))
                }
            }
        }

        val withChanges = detectDeadlineChanges(collected, previousEvents)
        val deduped = deduplicateAndRank(withChanges)
        return ConferenceDiscoveryResult(
            events = deduped,
            statuses = statuses,
            queryTermsUsed = terms,
            fetchedAt = fetchedAt,
            usedFallbackTerms = usedFallback,
            usedBackendUrl = usedBackend,
        )
    }

    private fun buildOpenAlexQueries(terms: List<String>): List<String> =
        terms.map { it.split("/", "&", ",").first().trim().replace(Regex("\\s+"), " ") }
            .filter { it.length >= 3 }
            .distinctBy { it.lowercase(Locale.US) }
            .take(3)
            .ifEmpty { listOf("biophysics") }

    fun parseConferencelyItems(rawItems: List<JSONObject>, terms: List<String>, todayIso: String): List<ConferenceEvent> {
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
            val start = o.optString("start_date").trim().ifBlank { NOT_FOUND }
            val end = o.optString("end_date").trim().ifBlank { start }
            val isUpcoming = (end != NOT_FOUND && end >= todayIso) || (start != NOT_FOUND && start >= todayIso)
            // Keep matched OR upcoming events (so user can always explore All/Recommended)
            if (score == 0 && !isUpcoming) return@forEach

            val locObj = o.optJSONObject("location")
            val locText = if (locObj != null) {
                listOf(locObj.optString("city"), locObj.optString("country"))
                    .map { it.trim() }.filter { it.isNotBlank() }.joinToString(", ").ifBlank { NOT_FOUND }
            } else NOT_FOUND
            val mode = when {
                hay.contains("hybrid") -> "Hybrid"
                locText.contains("online", true) || locText.contains("virtual", true) -> "Online"
                locText != NOT_FOUND -> "In-person"
                else -> "Unknown"
            }
            val issnArr = o.optJSONArray("issn")
            val issns = if (issnArr != null) (0 until issnArr.length()).map { issnArr.optString(it) }.filter { it.isNotBlank() } else emptyList()
            val cfp = o.optJSONObject("cfp")
            val cid = o.optString("id").trim().ifBlank { normalizeSeriesKey(title) }
            out.add(
                ConferenceEvent(
                    id = "cf_$cid",
                    title = title,
                    type = o.optString("type").trim().replaceFirstChar { it.uppercase() }.ifBlank { "Conference" },
                    organiser = o.optString("host_organization").trim().ifBlank { NOT_FOUND },
                    startDate = start,
                    endDate = end,
                    timeZone = NOT_FOUND,
                    location = locText,
                    mode = mode,
                    abstractDeadline = cfp?.optString("abstract_deadline")?.trim().orEmpty().ifBlank { NOT_FOUND },
                    registrationDeadline = cfp?.optString("registration_deadline")?.trim().orEmpty().ifBlank { NOT_FOUND },
                    feesByCategory = NOT_FOUND,
                    travelGrants = NOT_FOUND,
                    officialUrl = o.optString("website").trim(),
                    sourceName = "Conferencely Public API",
                    sourceUrl = CONFERENCELY_BASE,
                    lastVerifiedDate = todayIso,
                    topic = topic,
                    description = desc.take(260),
                    issn = issns,
                    seriesKey = normalizeSeriesKey(title),
                    editionYear = extractEditionYear(title, start),
                    isPastEdition = !isUpcoming && start != NOT_FOUND,
                    matchScore = score,
                    matchReasons = reasons,
                ),
            )
        }
        return out
    }

    fun parseOpenAlexSources(results: JSONArray, sourceUrl: String, terms: List<String>, todayIso: String): List<ConferenceEvent> {
        val out = mutableListOf<ConferenceEvent>()
        for (i in 0 until results.length()) {
            val s = results.optJSONObject(i) ?: continue
            val name = s.optString("display_name").trim()
            if (name.isBlank() || name.length > 130) continue
            val host = s.optString("host_organization_name").trim().ifBlank { NOT_FOUND }
            val cc = s.optString("country_code").trim().ifBlank { NOT_FOUND }
            val homepage = s.optString("homepage_url").trim().takeIf { it.startsWith("http") }.orEmpty()
            val oaUrl = s.optString("id").trim()
            val works = s.optInt("works_count", 0)
            val issnArr = s.optJSONArray("issn")
            val issns = if (issnArr != null) (0 until issnArr.length()).map { issnArr.optString(it) }.filter { it.isNotBlank() } else emptyList()
            val (score, reasons) = scoreMatch("$name $host".lowercase(Locale.US), terms)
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
                    mode = "Unknown",
                    abstractDeadline = NOT_FOUND,
                    registrationDeadline = NOT_FOUND,
                    feesByCategory = NOT_FOUND,
                    travelGrants = NOT_FOUND,
                    officialUrl = homepage.ifBlank { oaUrl },
                    sourceName = "OpenAlex Conference Series",
                    sourceUrl = sourceUrl,
                    lastVerifiedDate = todayIso,
                    topic = "Indexed Series",
                    description = if (homepage.isBlank()) "Series metadata from OpenAlex — verify dates & fees externally." else "Official homepage available. Open to verify next edition dates, deadlines & fees.",
                    issn = issns,
                    worksCount = works,
                    seriesKey = normalizeSeriesKey(name),
                    editionYear = extractEditionYear(name, ""),
                    isPastEdition = false,
                    matchScore = maxOf(score, 10),
                    matchReasons = (reasons + if (works > 0) listOf("OpenAlex venue: $works indexed works") else emptyList()).distinct(),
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
                    location = "Heidelberg / Virtual",
                    mode = "Hybrid",
                    officialUrl = link,
                    sourceName = "EMBL Conferences RSS",
                    sourceUrl = EMBL_RSS_URL,
                    lastVerifiedDate = todayIso,
                    topic = "Life Sciences / EMBL",
                    description = if (pub.isNotBlank()) "Feed post: $pub — open link to verify dates & fees." else "Open official EMBL link for details.",
                    seriesKey = normalizeSeriesKey(title),
                    editionYear = extractEditionYear(title, ""),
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
            val tokens = clean.split(Regex("[^a-z0-9]+")).filter { it.length >= 4 && it !in STOP_WORDS }
            if (haystack.contains(clean)) {
                score += 22; reasons.add("Matches: $term")
            } else if (tokens.any { haystack.contains(it) }) {
                score += 11; reasons.add("Related: $term")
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
            val key = "${ev.seriesKey.ifBlank { normalizeSeriesKey(ev.title) }}::${ev.editionYear ?: "na"}::${ev.startDate}"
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
