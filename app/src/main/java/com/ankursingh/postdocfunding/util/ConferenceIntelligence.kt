package com.ankursingh.postdocfunding.util

import com.ankursingh.postdocfunding.data.ConferenceResearchProfile
import com.ankursingh.postdocfunding.data.FundingProgram
import com.ankursingh.postdocfunding.data.ProfileItemCategory
import com.ankursingh.postdocfunding.data.UserProfile
import java.net.URL
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.Locale

// ---------- Phase 3: Credibility (evidence-based, NEVER an "accredited" badge) ----------

enum class CredibilityLevel(val label: String) {
    VERIFIED("Verified"),
    UNVERIFIED("Unverified"),
    CAUTION("Caution"),
}

data class CredibilityAssessment(
    val level: CredibilityLevel,
    val evidence: List<String>,
    val warnings: List<String>,
    val reasons: List<String>,
    val societyOrganiser: String,
    val pastEditionsEvidence: String,
    val programmeCommittee: String,
    val reviewProcess: String,
    val proceedingsIndexing: String,
    val fieldRanking: String,
)

// ---------- Phase 4: Matching (strictly separate from Credibility) & User Feedback ----------

data class ConferenceEventFeedback(
    val saved: Boolean = false,
    val dismissed: Boolean = false,
    val rating: Int = 0, // 0 = unrated, 1..5 stars
    val completedTaskIds: Set<String> = emptySet(),
    val reminderEnabled: Boolean = false,
    val linkedTravelGrant: Boolean = false,
)

data class RelevanceMatch(
    val score: Int, // 0..100, independent of credibility
    val citations: List<String>, // exact profile items explaining why it matched
    val feasibilityNotes: List<String>,
    val stageFit: String,
    val ratingAdjustment: Int,
)

// ---------- Phase 5: Planner (backward-counted milestones) ----------

data class ConferencePlanTask(
    val id: String,
    val phase: String, // Abstract | Registration | Travel Grant | Visa | Prep
    val label: String,
    val dueDate: String, // ISO YYYY-MM-DD or "Not found" (never invented)
    val basisNote: String,
)

/**
 * Pure, deterministic Phase 3 (Credibility), Phase 4 (Matching + Feedback),
 * and Phase 5 (Planner + Travel Grant Link) intelligence layer.
 */
object ConferenceIntelligence {
    private const val NOT_FOUND = ConferenceEvent.NOT_FOUND

    private val KNOWN_FLAGSHIP_DOMAINS: Map<String, List<String>> = mapOf(
        "neurips" to listOf("neurips.cc", "nips.cc"),
        "icml" to listOf("icml.cc"),
        "iclr" to listOf("iclr.cc"),
        "cvpr" to listOf("thecvf.com", "ieee.org"),
        "iccv" to listOf("thecvf.com", "ieee.org"),
        "acl " to listOf("aclanthology.org", "aclweb.org"),
        "sosp" to listOf("sigops.org", "acm.org"),
        "chi " to listOf("acm.org", "sigchi.org"),
        "embo" to listOf("embl.org", "embo.org"),
        "biophysical society" to listOf("biophysics.org"),
        "agu fall meeting" to listOf("agu.org"),
        "aea annual meeting" to listOf("aeaweb.org"),
        "joint mathematics meetings" to listOf("jointmathematicsmeetings.org", "ams.org", "maa.org"),
        "aas winter meeting" to listOf("aas.org"),
    )

    private val SOCIETY_HOST_KEYWORDS = listOf(
        "society", "association", "institute", "university", "embl", "ieee", "acm", "springer",
        "elsevier", "wiley", "aaas", "agu", "ams", "aea", "royal", "max planck", "academy",
        "foundation", "congress", "council", "federation", "cvf", "nature", "cell press",
    )

    private val PREDATORY_PHRASES = listOf(
        "guaranteed acceptance", "acceptance in 24", "acceptance within 24", "48-hour review",
        "48 hour review", "rapid acceptance", "accept all papers", "no peer review",
        "instant publication", "fast-track acceptance", "100% acceptance",
    )

    private val BROAD_SCOPE_MARKERS = listOf(
        "engineering", "medicine", "arts", "business", "law", "agriculture", "nursing",
        "management", "humanities", "education", "tourism", "fashion",
    )

    // ---------- Phase 3: Credibility ----------

    fun evaluateCredibility(ev: ConferenceEvent): CredibilityAssessment {
        val evidence = mutableListOf<String>()
        val warnings = mutableListOf<String>()
        val hay = "${ev.title} ${ev.description} ${ev.topic} ${ev.organiser}".lowercase(Locale.US)
        val host = runCatching { URL(ev.officialUrl).host.lowercase(Locale.US) }.getOrDefault("")

        // 1. Named society / academic organiser
        val hasNamedSociety = ev.organiser != NOT_FOUND &&
            SOCIETY_HOST_KEYWORDS.any { ev.organiser.lowercase(Locale.US).contains(it) }
        val societyEvidence = when {
            hasNamedSociety -> "Named organiser: ${ev.organiser}"
            ev.organiser != NOT_FOUND -> "Organiser listed: ${ev.organiser} (verify society affiliation)"
            else -> NOT_FOUND
        }
        if (hasNamedSociety) evidence.add(societyEvidence)

        // 2. Official domain check
        val isAcademicDomain = host.endsWith(".edu") || host.endsWith(".org") || host.contains(".ac.") ||
            host.endsWith(".gov") || host.endsWith(".cc") || host.endsWith(".de") ||
            host.contains("embl.") || host.contains("ieee.") || host.contains("acm.")
        if (ev.officialUrl.startsWith("http") && isAcademicDomain) {
            evidence.add("Official domain: $host")
        } else if (ev.officialUrl.isBlank()) {
            warnings.add("Missing official website URL.")
        }

        // 3. Past editions / series indexing
        val editionsText = when {
            ev.worksCount >= 50 -> "Indexed venue with ${ev.worksCount} scholarly works (OpenAlex)"
            ev.worksCount > 0 -> "Indexed venue with ${ev.worksCount} works (OpenAlex)"
            ev.sourceName.contains("EMBL") -> "Official EMBL Course & Conference Office feed"
            ev.sourceName.contains("OpenAlex") -> "Listed in OpenAlex conference registry"
            else -> NOT_FOUND
        }
        if (editionsText != NOT_FOUND) evidence.add(editionsText)

        // 4. Proceedings indexing
        val indexingText = when {
            ev.issn.isNotEmpty() -> "ISSN: ${ev.issn.joinToString(", ")}"
            ev.worksCount > 0 -> "OpenAlex indexed conference venue"
            else -> NOT_FOUND
        }
        if (indexingText != NOT_FOUND) evidence.add(indexingText)

        // 5. Committee, review process & rankings — NEVER invented if source omits them!
        val committeeText = NOT_FOUND
        val reviewText = NOT_FOUND
        val rankingText = NOT_FOUND

        // Warning sign checks
        if (PREDATORY_PHRASES.any { hay.contains(it) }) {
            warnings.add("Guaranteed or ultra-fast acceptance wording detected.")
        }
        val broadHits = BROAD_SCOPE_MARKERS.count { hay.contains(it) }
        if (broadHits >= 4) {
            warnings.add("Very broad multi-disciplinary scope ($broadHits unrelated fields listed).")
        }
        if (ev.organiser == NOT_FOUND && ev.worksCount == 0 && !ev.sourceName.contains("EMBL")) {
            warnings.add("Programme committee and organiser unverifiable from current feed.")
        }

        // Lookalike / copied flagship name check
        val titleLow = ev.title.lowercase(Locale.US)
        KNOWN_FLAGSHIP_DOMAINS.forEach { (flagship, legitDomains) ->
            if (titleLow.contains(flagship) && host.isNotBlank() && legitDomains.none { host.endsWith(it) || host.contains(it) }) {
                warnings.add("Name resembles flagship event '${flagship.trim().uppercase()}' but domain '$host' does not match known host(s).")
            }
        }

        val level = when {
            warnings.any { it.contains("Guaranteed") || it.contains("resembles flagship") } -> CredibilityLevel.CAUTION
            evidence.size >= 2 && warnings.size <= 1 -> CredibilityLevel.VERIFIED
            warnings.size >= 2 -> CredibilityLevel.CAUTION
            else -> CredibilityLevel.UNVERIFIED
        }

        val reasons = buildList {
            if (level == CredibilityLevel.VERIFIED) {
                add("Multiple independent provenance signals present (${evidence.size} verified).")
            } else if (level == CredibilityLevel.CAUTION) {
                add("Flagged warning sign(s) — verify organiser and committee manually before submitting.")
            } else {
                add("Insufficient independent evidence from feed; excluded from Recommended until verified.")
            }
            addAll(warnings.take(2))
        }

        return CredibilityAssessment(
            level = level,
            evidence = evidence,
            warnings = warnings,
            reasons = reasons,
            societyOrganiser = societyEvidence,
            pastEditionsEvidence = editionsText,
            programmeCommittee = committeeText,
            reviewProcess = reviewText,
            proceedingsIndexing = indexingText,
            fieldRanking = rankingText,
        )
    }

    // ---------- Phase 4: Matching (strictly separate from Credibility) ----------

    fun scoreRelevance(
        ev: ConferenceEvent,
        confProfile: ConferenceResearchProfile,
        mainProfile: UserProfile,
        feedbackMap: Map<String, ConferenceEventFeedback>,
        allEvents: List<ConferenceEvent>,
        todayIso: String = LocalDate.now().toString(),
    ): RelevanceMatch {
        val hay = "${ev.title} ${ev.description} ${ev.topic} ${ev.organiser} ${ev.type}".lowercase(Locale.US)
        val citations = mutableListOf<String>()
        var score = 0

        val interests = (confProfile.items.filter { it.category == ProfileItemCategory.INTEREST }.map { it.value } + mainProfile.interests)
            .distinctBy { it.lowercase(Locale.US) }
        val methods = (confProfile.items.filter { it.category == ProfileItemCategory.METHOD_SKILL }.map { it.value } + mainProfile.skills)
            .distinctBy { it.lowercase(Locale.US) }
        val projectsAndPubs = confProfile.items
            .filter { it.category == ProfileItemCategory.LAB_PROJECT || it.category == ProfileItemCategory.PUBLICATION }
            .map { it.value }

        // Topic / interest match (max 42) — expands multi-discipline ontology labels
        val ont = ConferenceProfileExtractor.DISCIPLINE_ONTOLOGY
        var topicPts = 0
        interests.forEach { term ->
            val clean = term.lowercase(Locale.US).trim()
            val tokens = clean.split(Regex("[^a-z0-9]+")).filter { it.length >= 4 && it !in STOP_WORDS }
            val ontHit = ont[term]?.firstOrNull { hay.contains(it.lowercase(Locale.US)) }
            if (clean.length >= 3 && hay.contains(clean)) {
                topicPts += 22
                citations.add("Interest: $term")
            } else if (ontHit != null) {
                topicPts += 18
                citations.add("Interest ($ontHit): $term")
            } else if (tokens.any { hay.contains(it) }) {
                topicPts += 11
                citations.add("Interest (related): $term")
            }
        }
        score += topicPts.coerceAtMost(42)

        // Methods & skills match (max 24)
        var methodPts = 0
        methods.forEach { m ->
            val tokens = m.lowercase(Locale.US).split(Regex("[^a-z0-9]+")).filter { it.length >= 4 && it !in STOP_WORDS }
            if (tokens.any { hay.contains(it) }) {
                methodPts += 12
                citations.add("Method: $m")
            }
        }
        score += methodPts.coerceAtMost(24)

        // Project / publication keyword match (max 16)
        var projPts = 0
        projectsAndPubs.forEach { p ->
            val tokens = p.lowercase(Locale.US).split(Regex("[^a-z0-9]+")).filter { it.length >= 5 && it !in STOP_WORDS }
            val hit = tokens.firstOrNull { hay.contains(it) }
            if (hit != null && projPts < 16) {
                projPts += 8
                citations.add("Project/Pub ($hit): ${p.take(40)}")
            }
        }
        score += projPts.coerceAtMost(16)

        // Career stage fit (max 10)
        val stageVal = confProfile.items.firstOrNull { it.category == ProfileItemCategory.CAREER_STAGE }?.value
            ?: mainProfile.experienceLevel.label
        val stageFit = when {
            hay.contains("student") || hay.contains("early career") || hay.contains("young professional") -> {
                score += 6
                "Open to early-career / student researchers"
            }
            ev.type.contains("Workshop", true) || ev.type.contains("Symposium", true) -> {
                score += 8
                "Fits $stageVal (focused symposium/workshop)"
            }
            else -> {
                score += 6
                "General academic audience (check CFP for $stageVal)"
            }
        }

        // Feasibility (deadline lead time, visa lead time, cost transparency) — max 8
        val feasibilityNotes = mutableListOf<String>()
        val refDeadline = when {
            ev.abstractDeadline != NOT_FOUND -> ev.abstractDeadline
            ev.registrationDeadline != NOT_FOUND -> ev.registrationDeadline
            ev.startDate != NOT_FOUND -> ev.startDate
            else -> ""
        }
        if (refDeadline.matches(Regex("\\d{4}-\\d{2}-\\d{2}"))) {
            val days = runCatching {
                ChronoUnit.DAYS.between(LocalDate.parse(todayIso), LocalDate.parse(refDeadline))
            }.getOrNull()
            if (days != null) {
                when {
                    days < 0 -> {
                        feasibilityNotes.add("Past date (${-days}d ago)")
                        score = (score - 12).coerceAtLeast(0)
                    }
                    days in 0..29 -> {
                        feasibilityNotes.add("Tight lead time (${days}d — verify visa if international)")
                        score += 2
                    }
                    days in 30..89 -> {
                        feasibilityNotes.add("Moderate lead time (${days}d — good for abstract & visa)")
                        score += 6
                    }
                    else -> {
                        feasibilityNotes.add("Ample lead time (${days}d)")
                        score += 8
                    }
                }
            }
        } else {
            feasibilityNotes.add("Lead time: Not found (verify on Official Website)")
        }

        val userLoc = (confProfile.items.firstOrNull { it.category == ProfileItemCategory.LOCATION }?.value ?: mainProfile.citizenship).lowercase(Locale.US)
        if (ev.location != NOT_FOUND && userLoc.isNotBlank() && ev.location.lowercase(Locale.US).contains(userLoc.substringAfterLast(",").trim())) {
            feasibilityNotes.add("Local/domestic travel likely")
        } else if (ev.location != NOT_FOUND && !ev.mode.equals("Online", true)) {
            feasibilityNotes.add("International travel — plan ≥60d visa lead time")
        }
        if (ev.feesByCategory == NOT_FOUND) {
            feasibilityNotes.add("Cost/fees: Not found (verify before budgeting)")
        }

        // Feedback rating adjustment based on user's 1–5 star ratings on matching topics/organisers
        var ratingAdj = 0
        val selfRating = feedbackMap[ev.id]?.rating ?: 0
        if (selfRating > 0) {
            ratingAdj += (selfRating - 3) * 6 // 5★ -> +12, 1★ -> -12
        } else {
            val evTopicLow = ev.topic.lowercase(Locale.US)
            if (evTopicLow.isNotBlank()) {
                val peerRatings = allEvents.filter { it.id != ev.id && it.topic.equals(ev.topic, true) }
                    .mapNotNull { feedbackMap[it.id]?.rating?.takeIf { r -> r > 0 } }
                if (peerRatings.isNotEmpty()) {
                    ratingAdj += ((peerRatings.average() - 3.0) * 4.0).toInt()
                    citations.add("Adjusted by your ${ev.topic} ratings (${String.format(Locale.US, "%.1f", peerRatings.average())}★)")
                }
            }
        }

        return RelevanceMatch(
            score = (score + ratingAdj).coerceIn(0, 100),
            citations = citations.distinct().take(4),
            feasibilityNotes = feasibilityNotes.distinct(),
            stageFit = stageFit,
            ratingAdjustment = ratingAdj,
        )
    }

    // ---------- Phase 5: Backward-Counted Planner & Travel Grant Link ----------

    fun buildPlannerTasks(ev: ConferenceEvent): List<ConferencePlanTask> {
        fun minusDays(iso: String, days: Long): String =
            if (iso.matches(Regex("\\d{4}-\\d{2}-\\d{2}"))) {
                runCatching { LocalDate.parse(iso).minusDays(days).toString() }.getOrDefault(NOT_FOUND)
            } else NOT_FOUND

        val absBase = if (ev.abstractDeadline != NOT_FOUND) ev.abstractDeadline else NOT_FOUND
        val regBase = if (ev.registrationDeadline != NOT_FOUND) ev.registrationDeadline else ev.startDate
        val startBase = ev.startDate

        return listOf(
            ConferencePlanTask(
                id = "abs_draft",
                phase = "Abstract",
                label = "Draft abstract & confirm co-authors",
                dueDate = minusDays(absBase, 14),
                basisNote = if (absBase != NOT_FOUND) "14d before abstract deadline ($absBase)" else "Abstract deadline Not found — verify on Official Website",
            ),
            ConferencePlanTask(
                id = "abs_submit",
                phase = "Abstract",
                label = "Submit abstract",
                dueDate = absBase,
                basisNote = if (absBase != NOT_FOUND) "Abstract deadline ($absBase)" else "Abstract deadline Not found — verify on Official Website",
            ),
            ConferencePlanTask(
                id = "grant_apply",
                phase = "Travel Grant",
                label = "Apply for conference travel grant / society bursary",
                dueDate = if (absBase != NOT_FOUND) minusDays(absBase, 7) else minusDays(startBase, 45),
                basisNote = if (absBase != NOT_FOUND) "7d before abstract deadline" else if (startBase != NOT_FOUND) "45d before start ($startBase)" else "Date Not found — check Official Website",
            ),
            ConferencePlanTask(
                id = "visa_check",
                phase = "Visa",
                label = "Check visa requirement & book appointment",
                dueDate = minusDays(startBase, 60),
                basisNote = if (startBase != NOT_FOUND) "60d before start ($startBase)" else "Start date Not found — check Official Website",
            ),
            ConferencePlanTask(
                id = "reg_done",
                phase = "Registration",
                label = "Complete registration (early-bird if available)",
                dueDate = if (ev.registrationDeadline != NOT_FOUND) ev.registrationDeadline else minusDays(startBase, 21),
                basisNote = if (ev.registrationDeadline != NOT_FOUND) "Registration deadline ($regBase)" else if (startBase != NOT_FOUND) "21d before start ($startBase)" else "Date Not found — verify on Official Website",
            ),
            ConferencePlanTask(
                id = "prep_poster",
                phase = "Prep",
                label = "Finalize poster / talk slides & rehearse",
                dueDate = minusDays(startBase, 10),
                basisNote = if (startBase != NOT_FOUND) "10d before start ($startBase)" else "Start date Not found — verify on Official Website",
            ),
        )
    }

    /** Creates a clean FundingProgram entry to track a conference's travel grant without inventing amounts. */
    fun buildTravelGrantFundingProgram(ev: ConferenceEvent): FundingProgram {
        val code = inferCountryCode(ev.location)
        val deadline = when {
            ev.abstractDeadline != NOT_FOUND -> ev.abstractDeadline
            ev.registrationDeadline != NOT_FOUND -> ev.registrationDeadline
            else -> null
        }
        return FundingProgram(
            id = "conf_grant_${ev.id}",
            countryCode = code,
            countryName = ev.location.takeIf { it != NOT_FOUND } ?: "International",
            name = "${ev.title.take(60)} — Travel Grant",
            funder = ev.organiser.takeIf { it != NOT_FOUND } ?: ev.sourceName,
            category = "Travel Grant",
            currency = "USD",
            currencySymbol = "$",
            grossBasis = "Reimbursement / Bursary (verify on portal)",
            grossAnnualLocal = 0.0,
            grossMonthlyLocal = 0.0,
            grossAnnualInr = 0.0,
            netMonthlyLocal = 0.0,
            netAnnualLocal = 0.0,
            netMonthlyInr = 0.0,
            netAnnualInr = 0.0,
            effectiveTaxPct = 0.0,
            taxNote = "Verify on official conference portal",
            avgLivingCostLocalMo = 0.0,
            avgLivingCostInrMo = 0.0,
            estSavingsMonthlyLocal = 0.0,
            estSavingsMonthlyInr = 0.0,
            pppLcuPerIntl = 1.0,
            pppPriceRatioVsIndia = 1.0,
            pppEquivIndiaInrMo = 0.0,
            researchGrantAnnualLocal = 0.0,
            researchGrantAnnualInr = 0.0,
            relocationAllowanceLocal = 0.0,
            familyAllowanceMonthlyLocal = 0.0,
            durationMonths = 1,
            status = if (ev.isPastEdition) "Closed" else "Verify",
            openDate = null,
            eoiDate = null,
            deadlineDate = deadline,
            interviewDate = null,
            resultDate = null,
            startDate = ev.startDate.takeIf { it != NOT_FOUND },
            daysToDeadline = null,
            cycleNote = "Linked from Conferences & Seminars",
            eligibilityIndian = "Verify",
            eligibilityNote = "Check organiser travel grant eligibility directly on official portal.",
            degreeLevel = "All Levels",
            portable = false,
            domainTags = listOfNotNull("Travel Grant", "Conference", ev.topic.takeIf { it.isNotBlank() }),
            fitScore = ev.matchScore.coerceAtLeast(50),
            fitReasons = "Linked from Conferences & Seminars. Fees/grant amounts: ${ev.travelGrants} (verify on official site).",
            matchedLabs = "",
            url = ev.officialUrl.ifBlank { ev.sourceUrl },
            priority = if (deadline != null) "High" else "Medium",
            notes = "Source: ${ev.sourceName} (Last verified ${ev.lastVerifiedDate}). Travel grant amount: ${ev.travelGrants}. Fees: ${ev.feesByCategory}.",
            isCustom = true,
        )
    }

    private fun inferCountryCode(location: String): String {
        val low = location.lowercase(Locale.US)
        return when {
            low.contains("united states") || low.contains("usa") -> "USA"
            low.contains("germany") -> "DEU"
            low.contains("united kingdom") || low.contains("uk") -> "GBR"
            low.contains("switzerland") -> "CHE"
            low.contains("france") -> "FRA"
            low.contains("netherlands") -> "NLD"
            low.contains("sweden") -> "SWE"
            low.contains("denmark") -> "DNK"
            low.contains("canada") -> "CAN"
            low.contains("australia") -> "AUS"
            low.contains("japan") -> "JPN"
            low.contains("singapore") -> "SGP"
            low.contains("india") -> "IND"
            low.contains("italy") -> "ITA"
            low.contains("spain") -> "ESP"
            else -> "DEU"
        }
    }

    private val STOP_WORDS = setOf(
        "with", "from", "into", "over", "study", "studies", "research", "science",
        "sciences", "analysis", "methods", "skill", "skills", "engineering", "technology",
    )
}
