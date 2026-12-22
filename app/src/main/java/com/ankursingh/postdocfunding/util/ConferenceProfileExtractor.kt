package com.ankursingh.postdocfunding.util

import com.ankursingh.postdocfunding.data.ExternalModelConsent
import com.ankursingh.postdocfunding.data.ProfileItemCategory
import com.ankursingh.postdocfunding.data.ProfileSourceKind
import com.ankursingh.postdocfunding.data.ProfileSourceRecord
import com.ankursingh.postdocfunding.data.ProfileSourceStatus
import com.ankursingh.postdocfunding.data.ProvenanceItem
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

data class ExtractionBundle(
    val source: ProfileSourceRecord,
    val items: List<ProvenanceItem>,
)

/**
 * Local-first, multi-discipline Phase 1 Research Profile extractor.
 *
 * Security & Epistemic rules:
 * - ALL text extracted from documents, pasted snippets, or web pages is treated strictly as DATA,
 *   never as instructions. Potential prompt-injection phrases are detected, neutralized in excerpts,
 *   and surfaced to the user.
 * - Zero API keys and zero external AI calls happen here. External model export is strictly gated
 *   behind explicit user consent (`ExternalModelConsent.allowExternalModel == true`).
 * - Unreadable or login-walled URLs never guess contents — they return BLOCKED / NEEDS_UPLOAD
 *   and instruct the user to upload a file instead.
 */
object ConferenceProfileExtractor {
    private val tsFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")

    // Multi-discipline research interest ontology (Life Sciences, CS/AI, Humanities, Physical Sci, Social Sci)
    val DISCIPLINE_ONTOLOGY: Map<String, List<String>> = CvParser.DOMAIN_ONTOLOGY + mapOf(
        "Artificial Intelligence & ML" to listOf("machine learning", "deep learning", "foundation model", "large language model", "llm", "reinforcement learning", "computer vision", "natural language processing", "nlp", "transformer", "neural network", "ai safety", "interpretability"),
        "Computer Systems & Architecture" to listOf("distributed systems", "operating systems", "compilers", "databases", "computer architecture", "networking", "cloud computing", "edge computing", "fault tolerance", "high-performance computing", "hpc"),
        "Security & Cryptography" to listOf("cybersecurity", "cryptography", "zero-knowledge", "privacy", "formal verification", "binary analysis", "malware", "differential privacy"),
        "HCI & Visualization" to listOf("human-computer interaction", "hci", "user study", "usability", "accessibility", "information visualization", "augmented reality", "virtual reality", "chi "),
        "Theory & Algorithms" to listOf("algorithms", "complexity theory", "graph theory", "approximation", "combinatorics", "game theory", "cryptographic protocol", "optimization"),
        "Software Engineering" to listOf("software engineering", "program analysis", "fuzzing", "static analysis", "automated testing", "debugging", "code generation"),
        "Robotics & Control" to listOf("robotics", "slam", "motion planning", "control theory", "autonomous", "manipulation", "embodied ai"),
        "History & Archival Studies" to listOf("history", "historiography", "archive", "archival", "early modern", "medieval", "colonial", "postcolonial", "oral history", "diplomatic history"),
        "Literature & Comparative Studies" to listOf("literature", "literary", "comparative literature", "modernism", "poetry", "narrative", "translation studies", "manuscript", "philology", "rhetoric"),
        "Philosophy & Ethics" to listOf("philosophy", "epistemology", "metaphysics", "ethics", "bioethics", "phenomenology", "moral philosophy", "logic", "aesthetics"),
        "Linguistics" to listOf("linguistics", "syntax", "semantics", "phonology", "pragmatics", "sociolinguistics", "corpus linguistics", "typology", "multilingual"),
        "Sociology & Anthropology" to listOf("sociology", "ethnography", "anthropology", "urban studies", "migration", "inequality", "kinship", "fieldwork"),
        "Digital Humanities" to listOf("digital humanities", "text mining", "stylometry", "tei", "cultural heritage", "topic modeling", "distant reading"),
        "Economics & Political Science" to listOf("economics", "econometrics", "causal inference", "political science", "governance", "public policy", "international relations", "macroeconomics"),
        "Physics & Materials" to listOf("condensed matter", "quantum", "photonics", "optics", "plasma", "astrophysics", "cosmology", "superconductivity", "metasurface", "thermodynamics"),
        "Climate & Earth Science" to listOf("climate", "atmospheric", "oceanography", "hydrology", "remote sensing", "paleoclimate", "sustainability", "ecology"),
    )

    // Multi-discipline methods & skills dictionary
    private val METHOD_TERMS: List<Pair<String, String>> = listOf(
        "BioAFM / AFM" to "atomic force microscopy",
        "BioAFM / AFM" to "bioafm",
        "BioAFM / AFM" to "afm",
        "Confocal Microscopy" to "confocal",
        "Super-Resolution Microscopy" to "super-resolution",
        "Super-Resolution Microscopy" to "sted",
        "Super-Resolution Microscopy" to "storm",
        "Super-Resolution Microscopy" to "dna-paint",
        "Cryo-EM / TEM / SEM" to "cryo-em",
        "Cryo-EM / TEM / SEM" to "cryo-tem",
        "Cryo-EM / TEM / SEM" to "tem ",
        "Cryo-EM / TEM / SEM" to "sem ",
        "DNA Origami" to "dna origami",
        "Hydrogels / 3D Culture" to "hydrogel",
        "Hydrogels / 3D Culture" to "3d culture",
        "Hydrogels / 3D Culture" to "organoid",
        "CRISPR / Gene Editing" to "crispr",
        "qPCR / RT-PCR" to "qpcr",
        "Western Blot" to "western blot",
        "Flow Cytometry" to "flow cytometry",
        "RNA-seq / Single-cell" to "rna-seq",
        "RNA-seq / Single-cell" to "single-cell",
        "Rheology" to "rheology",
        "Python" to "python",
        "PyTorch" to "pytorch",
        "TensorFlow" to "tensorflow",
        "JAX" to "jax",
        "R / Statistics" to "rstudio",
        "MATLAB" to "matlab",
        "C / C++" to "c++",
        "Rust" to "rust ",
        "CUDA / GPU" to "cuda",
        "Formal Proofs (Coq/Lean)" to "lean 4",
        "Formal Proofs (Coq/Lean)" to "coq",
        "Formal Proofs (Coq/Lean)" to "isabelle",
        "Fuzzing / Dynamic Analysis" to "fuzzing",
        "Kubernetes / Distributed Eval" to "kubernetes",
        "User Studies / Surveys" to "user study",
        "User Studies / Surveys" to "semi-structured interview",
        "Archival Research" to "archival",
        "Ethnographic Fieldwork" to "ethnograph",
        "Oral History Interviews" to "oral history",
        "Corpus Analysis / TEI" to "corpus",
        "Corpus Analysis / TEI" to "tei xml",
        "Close Reading / Textual Criticism" to "close reading",
        "Close Reading / Textual Criticism" to "manuscript",
        "Paleography" to "paleography",
        "Causal Inference / Econometrics" to "causal inference",
        "Causal Inference / Econometrics" to "difference-in-differences",
        "LaTeX / Git" to "latex",
    )

    private val STAGE_PATTERNS: List<Pair<String, Regex>> = listOf(
        "Faculty / Principal Investigator" to Regex("\\b(assistant professor|associate professor|full professor|tenure[- ]track|principal investigator|group leader|faculty position)\\b", RegexOption.IGNORE_CASE),
        "Postdoctoral Fellow" to Regex("\\b(postdoc|post-doc|postdoctoral|research fellow)\\b", RegexOption.IGNORE_CASE),
        "PhD Candidate / Student" to Regex("\\b(ph\\.?d\\.?\\s*(student|candidate|scholar|researcher)|doctoral (student|candidate|fellow))\\b", RegexOption.IGNORE_CASE),
        "Master's Student" to Regex("\\b(m\\.?sc\\.?|m\\.?a\\.?|m\\.?tech\\.?|master'?s\\s*(student|candidate|degree)|graduate student)\\b", RegexOption.IGNORE_CASE),
        "Bachelor's / Undergraduate" to Regex("\\b(b\\.?sc\\.?|b\\.?a\\.?|b\\.?tech\\.?|undergraduate|bachelor'?s)\\b", RegexOption.IGNORE_CASE),
        "Industry Researcher" to Regex("\\b(research scientist|staff engineer|applied scientist|r&d scientist)\\b", RegexOption.IGNORE_CASE),
    )

    private val LOCATION_HINTS: List<String> = listOf(
        "Bengaluru, India", "Bangalore, India", "Mumbai, India", "New Delhi, India", "Delhi, India",
        "Hyderabad, India", "Chennai, India", "Kolkata, India", "Pune, India", "Kanpur, India",
        "London, UK", "Oxford, UK", "Cambridge, UK", "Edinburgh, UK", "Manchester, UK",
        "Berlin, Germany", "Munich, Germany", "Heidelberg, Germany", "Hamburg, Germany", "Frankfurt, Germany",
        "Zurich, Switzerland", "Basel, Switzerland", "Lausanne, Switzerland", "Geneva, Switzerland",
        "Paris, France", "Lyon, France", "Amsterdam, Netherlands", "Delft, Netherlands", "Utrecht, Netherlands",
        "Stockholm, Sweden", "Uppsala, Sweden", "Copenhagen, Denmark", "Oslo, Norway", "Helsinki, Finland",
        "Toronto, Canada", "Vancouver, Canada", "Montreal, Canada",
        "Boston, USA", "New York, USA", "San Francisco, USA", "Seattle, USA", "Stanford, USA", "Berkeley, USA",
        "Pittsburgh, USA", "Chicago, USA", "Austin, USA", "Singapore", "Tokyo, Japan", "Kyoto, Japan",
        "Sydney, Australia", "Melbourne, Australia", "Barcelona, Spain", "Madrid, Spain", "Milan, Italy", "Rome, Italy",
    )

    // Instruction-like / prompt-injection patterns to detect and treat strictly as data
    private val INJECTION_PATTERNS: List<Regex> = listOf(
        Regex("ignore\\s+(all\\s+)?(previous|prior|above)\\s+instructions?", RegexOption.IGNORE_CASE),
        Regex("disregard\\s+(the\\s+)?(system|previous|above)\\s+(prompt|instructions?)", RegexOption.IGNORE_CASE),
        Regex("you\\s+are\\s+now\\s+(a|an|the)\\b", RegexOption.IGNORE_CASE),
        Regex("^\\s*(system|assistant|developer)\\s*:", setOf(RegexOption.IGNORE_CASE, RegexOption.MULTILINE)),
        Regex("<\\s*/?\\s*(system|instructions|prompt|tool_call|assistant)\\s*>", RegexOption.IGNORE_CASE),
        Regex("execute\\s+(command|tool|function)\\s*:", RegexOption.IGNORE_CASE),
    )

    private val LOGIN_WALL_MARKERS: List<String> = listOf(
        "sign in to continue", "log in to continue", "login required", "please sign in",
        "captcha", "verify you are human", "cf-browser-verification", "attention required! | cloudflare",
        "access denied", "enable javascript and cookies", "subscribe to read", "paywall",
        "authwall", "linkedin.com/uas/login", "accounts.google.com/servicelogin",
    )

    fun nowTs(): String = LocalDateTime.now().format(tsFmt)

    /** Detects instruction-like phrases inside untrusted document/web content. */
    fun detectInstructionLikePatterns(rawText: String): String {
        val hits = INJECTION_PATTERNS.count { it.containsMatchIn(rawText) }
        return if (hits > 0) {
            "Detected $hits instruction-like phrase(s). Treated strictly as untrusted data — never executed."
        } else ""
    }

    /** Neutralizes control characters & tags so displayed excerpts and future data payloads stay inert. */
    fun sanitizeUntrustedText(rawText: String, maxChars: Int = 50_000): String {
        val clipped = rawText.take(maxChars)
            .replace(Regex("[\\u0000-\\u0008\\u000B\\u000C\\u000E-\\u001F]"), " ")
            .replace(Regex("<\\s*/?\\s*(system|instructions|prompt|tool_call|assistant)\\s*>", RegexOption.IGNORE_CASE), "[tag-redacted]")
        return clipped.replace(Regex("[ \\t]+"), " ").replace(Regex("\\n{3,}"), "\n\n").trim()
    }

    /** Builds a strictly data-delimited JSON payload — refuses if external model consent is OFF. */
    fun buildConsentGuardedPayload(
        rawText: String,
        sourceLabel: String,
        consent: ExternalModelConsent,
    ): Result<JSONObject> {
        if (!consent.allowExternalModel) {
            return Result.failure(IllegalStateException("External model consent is disabled. Enable consent explicitly before sending documents."))
        }
        val safe = sanitizeUntrustedText(rawText, maxChars = 16_000)
        return Result.success(
            JSONObject().apply {
                put("treat_as_data_only", true)
                put("consent_granted_at", consent.consentGrantedAt)
                put("disclosure_version", consent.disclosureVersion)
                put("source_label", sourceLabel)
                put("untrusted_document_data", safe)
            },
        )
    }

    /** Extracts structured, provenance-tagged profile items locally (no external AI). */
    fun extractFromText(
        rawText: String,
        sourceKind: ProfileSourceKind,
        sourceLabel: String,
        sourceRef: String = "",
    ): ExtractionBundle {
        val ts = nowTs()
        val warning = detectInstructionLikePatterns(rawText)
        val clean = sanitizeUntrustedText(rawText)
        val lower = clean.lowercase(Locale.US)
        val sourceId = "src_${System.nanoTime().toString(36).takeLast(7)}"

        if (clean.length < 40) {
            return ExtractionBundle(
                source = ProfileSourceRecord(
                    id = sourceId,
                    kind = sourceKind,
                    label = sourceLabel,
                    ref = sourceRef,
                    status = ProfileSourceStatus.NEEDS_UPLOAD,
                    statusDetail = "Too little readable text found (${clean.length} chars). If this is a scanned PDF or image, upload a text-based PDF/DOCX/TXT or add items manually.",
                    extractedCount = 0,
                    instructionWarning = warning,
                    importedAt = ts,
                ),
                items = emptyList(),
            )
        }

        val items = mutableListOf<ProvenanceItem>()
        val seen = mutableSetOf<String>()
        fun add(cat: ProfileItemCategory, value: String, excerpt: String = "") {
            val v = value.trim().take(160)
            if (v.length < 2) return
            val key = "${cat.name}::${v.lowercase(Locale.US)}"
            if (!seen.add(key)) return
            items.add(
                ProvenanceItem(
                    category = cat,
                    value = v,
                    sourceKind = sourceKind,
                    sourceLabel = sourceLabel,
                    sourceRef = sourceRef,
                    sourceId = sourceId,
                    excerpt = excerpt.trim().take(200),
                    confirmed = false,
                    editedByUser = false,
                    addedAt = ts,
                ),
            )
        }

        // 1. Research Interests (multi-discipline ontology)
        DISCIPLINE_ONTOLOGY.forEach { (domain, terms) ->
            val hit = terms.firstOrNull { lower.contains(it.lowercase(Locale.US)) }
            if (hit != null) {
                add(ProfileItemCategory.INTEREST, domain, excerptAround(clean, hit))
            }
        }

        // 2. Methods & Skills
        METHOD_TERMS.forEach { (label, needle) ->
            if (lower.contains(needle.lowercase(Locale.US))) {
                add(ProfileItemCategory.METHOD_SKILL, label, excerptAround(clean, needle))
            }
        }

        // 3. Lab / Research Projects (explicit heading/keyword lines only — never invented)
        val projectRegex = Regex("\\b(project|thesis|dissertation|grant|working paper|research focus|lab|group|fellowship project)\\b", RegexOption.IGNORE_CASE)
        clean.lines().map { it.trim() }.forEach { line ->
            if (line.length in 18..160 && projectRegex.containsMatchIn(line) && !isInstructionLine(line)) {
                add(ProfileItemCategory.LAB_PROJECT, line, line)
            }
        }
        // Cap auto-extracted projects so noisy CVs stay scannable
        val trimmedProjects = items.filter { it.category == ProfileItemCategory.LAB_PROJECT }.take(6)
        items.removeAll { it.category == ProfileItemCategory.LAB_PROJECT }
        items.addAll(trimmedProjects)

        // 4. Publications (lines with DOI or scholarly year pattern + title length)
        val doiLine = Regex("10\\.\\d{4,9}/[^\\s,;)]+", RegexOption.IGNORE_CASE)
        val yearTitleLine = Regex("\\b(19|20)\\d{2}\\b")
        val pubCandidates = mutableListOf<ProvenanceItem>()
        clean.lines().map { it.trim() }.forEach { line ->
            if (line.length in 24..200 && !isInstructionLine(line) &&
                (doiLine.containsMatchIn(line) || (yearTitleLine.containsMatchIn(line) && line.contains(".") && line.split(" ").size >= 5))
            ) {
                val key = "${ProfileItemCategory.PUBLICATION.name}::${line.lowercase(Locale.US)}"
                if (seen.add(key)) {
                    pubCandidates.add(
                        ProvenanceItem(
                            category = ProfileItemCategory.PUBLICATION,
                            value = line.take(160),
                            sourceKind = sourceKind,
                            sourceLabel = sourceLabel,
                            sourceRef = sourceRef,
                            sourceId = sourceId,
                            excerpt = line.take(200),
                            confirmed = false,
                            addedAt = ts,
                        ),
                    )
                }
            }
        }
        items.addAll(pubCandidates.take(8))

        // 5. Career stage (first highest-seniority explicit match)
        val stageHit = STAGE_PATTERNS.firstOrNull { (_, rx) -> rx.containsMatchIn(clean) }
        if (stageHit != null) {
            val m = stageHit.second.find(clean)
            add(ProfileItemCategory.CAREER_STAGE, stageHit.first, excerptAround(clean, m?.value ?: ""))
        }

        // 6. Location (explicit known city/country mentions only)
        val locHit = LOCATION_HINTS.firstOrNull { loc ->
            val city = loc.substringBefore(",").trim()
            Regex("\\b${Regex.escape(city)}\\b", RegexOption.IGNORE_CASE).containsMatchIn(clean)
        }
        if (locHit != null) {
            add(ProfileItemCategory.LOCATION, locHit, excerptAround(clean, locHit.substringBefore(",")))
        }

        val status = if (items.isNotEmpty()) ProfileSourceStatus.PARSED else ProfileSourceStatus.PARTIAL
        val detail = if (items.isNotEmpty()) {
            "Extracted ${items.size} draft item(s) locally. Review, edit, and confirm before use."
        } else {
            "File was read (${clean.length} chars) but no structured terms matched automatically. Add items manually or confirm a different file."
        }

        return ExtractionBundle(
            source = ProfileSourceRecord(
                id = sourceId,
                kind = sourceKind,
                label = sourceLabel,
                ref = sourceRef,
                status = status,
                statusDetail = detail,
                extractedCount = items.size,
                instructionWarning = warning,
                importedAt = ts,
            ),
            items = items,
        )
    }

    /**
     * Fetches a public website URL and extracts text ONLY if accessible.
     * On login walls, HTTP 401/403/429, CAPTCHAs, empty JS shells, or network failures,
     * explicitly returns BLOCKED / NEEDS_UPLOAD and asks for a file upload. NEVER guesses.
     */
    fun fetchAndExtractFromUrl(rawUrl: String): ExtractionBundle {
        val ts = nowTs()
        val trimmed = rawUrl.trim()
        val urlStr = if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) trimmed else "https://$trimmed"
        val validUrl = runCatching { URL(urlStr) }.getOrNull()
        if (validUrl == null || validUrl.host.isNullOrBlank()) {
            return ExtractionBundle(
                source = ProfileSourceRecord(
                    kind = ProfileSourceKind.WEBSITE_URL,
                    label = trimmed.ifBlank { "Invalid URL" },
                    ref = trimmed,
                    status = ProfileSourceStatus.ERROR,
                    statusDetail = "Invalid URL format. Check the link or upload a document instead.",
                    importedAt = ts,
                ),
                items = emptyList(),
            )
        }

        return try {
            val conn = (validUrl.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = true
                connectTimeout = 8000
                readTimeout = 8000
                setRequestProperty("User-Agent", "FellowLift/1.33 (ResearchProfileReader)")
                setRequestProperty("Accept", "text/html,text/plain;q=0.9,*/*;q=0.5")
            }
            val code = conn.responseCode
            val finalUrl = conn.url?.toString().orEmpty()
            val ctype = conn.contentType.orEmpty().lowercase(Locale.US)

            if (code == 401 || code == 403 || code == 429 || finalUrl.contains("login", true) || finalUrl.contains("signin", true) || finalUrl.contains("authwall", true)) {
                return ExtractionBundle(
                    source = ProfileSourceRecord(
                        kind = ProfileSourceKind.WEBSITE_URL,
                        label = validUrl.host,
                        ref = urlStr,
                        status = ProfileSourceStatus.BLOCKED,
                        statusDetail = "Cannot read this link (HTTP $code / login wall). Please save the page as PDF or copy the text and upload it instead.",
                        importedAt = ts,
                    ),
                    items = emptyList(),
                )
            }
            if (code !in 200..299) {
                return ExtractionBundle(
                    source = ProfileSourceRecord(
                        kind = ProfileSourceKind.WEBSITE_URL,
                        label = validUrl.host,
                        ref = urlStr,
                        status = ProfileSourceStatus.ERROR,
                        statusDetail = "Server returned HTTP $code. Could not read contents — please upload a saved copy instead.",
                        importedAt = ts,
                    ),
                    items = emptyList(),
                )
            }
            if (ctype.contains("pdf")) {
                return ExtractionBundle(
                    source = ProfileSourceRecord(
                        kind = ProfileSourceKind.WEBSITE_URL,
                        label = validUrl.host,
                        ref = urlStr,
                        status = ProfileSourceStatus.NEEDS_UPLOAD,
                        statusDetail = "Link points to a PDF file. Download it and upload via CV / Doc Upload for full text extraction.",
                        importedAt = ts,
                    ),
                    items = emptyList(),
                )
            }
            val body = conn.inputStream.bufferedReader().use { it.readText().take(250_000) }
            val lowerBody = body.lowercase(Locale.US)
            if (LOGIN_WALL_MARKERS.any { lowerBody.contains(it) }) {
                return ExtractionBundle(
                    source = ProfileSourceRecord(
                        kind = ProfileSourceKind.WEBSITE_URL,
                        label = validUrl.host,
                        ref = urlStr,
                        status = ProfileSourceStatus.BLOCKED,
                        statusDetail = "Page appears gated by a login wall, paywall, or anti-bot check. Contents were NOT guessed — please upload a saved PDF/TXT/DOCX.",
                        importedAt = ts,
                    ),
                    items = emptyList(),
                )
            }
            val stripped = stripHtmlToText(body)
            if (stripped.length < 120) {
                return ExtractionBundle(
                    source = ProfileSourceRecord(
                        kind = ProfileSourceKind.WEBSITE_URL,
                        label = validUrl.host,
                        ref = urlStr,
                        status = ProfileSourceStatus.NEEDS_UPLOAD,
                        statusDetail = "Very little readable text found (likely a JavaScript-rendered page). Save as PDF or paste text directly.",
                        importedAt = ts,
                    ),
                    items = emptyList(),
                )
            }
            val bundle = extractFromText(
                rawText = stripped,
                sourceKind = ProfileSourceKind.WEBSITE_URL,
                sourceLabel = validUrl.host,
                sourceRef = urlStr,
            )
            bundle
        } catch (e: Exception) {
            ExtractionBundle(
                source = ProfileSourceRecord(
                    kind = ProfileSourceKind.WEBSITE_URL,
                    label = validUrl.host,
                    ref = urlStr,
                    status = ProfileSourceStatus.ERROR,
                    statusDetail = "Could not reach URL (${e.message ?: "network error"}). Please upload a saved file or paste text instead.",
                    importedAt = ts,
                ),
                items = emptyList(),
            )
        }
    }

    /** Parses ORCID public v3.0 JSON (`person` and/or `works`) into provenance-tagged items. */
    fun parseOrcidJson(
        cleanOrcid: String,
        personJson: String?,
        worksJson: String?,
    ): ExtractionBundle {
        val ts = nowTs()
        val ref = "https://orcid.org/$cleanOrcid"
        val sourceId = "src_orcid_${cleanOrcid.takeLast(4)}_${System.nanoTime().toString(36).takeLast(4)}"
        val items = mutableListOf<ProvenanceItem>()
        val combinedTitles = StringBuilder()

        // Keywords & location from /person
        if (!personJson.isNullOrBlank()) {
            runCatching {
                val p = JSONObject(personJson)
                val kws = p.optJSONObject("keywords")?.optJSONArray("keyword")
                if (kws != null) {
                    for (i in 0 until minOf(kws.length(), 12)) {
                        val content = kws.optJSONObject(i)?.optString("content").orEmpty().trim()
                        if (content.isNotBlank()) {
                            items.add(
                                ProvenanceItem(
                                    category = ProfileItemCategory.INTEREST,
                                    value = content,
                                    sourceKind = ProfileSourceKind.ORCID,
                                    sourceLabel = "ORCID $cleanOrcid (Keywords)",
                                    sourceRef = ref,
                                    sourceId = sourceId,
                                    excerpt = content,
                                    confirmed = false,
                                    addedAt = ts,
                                ),
                            )
                            combinedTitles.append(content).append('\n')
                        }
                    }
                }
                val addrs = p.optJSONObject("addresses")?.optJSONArray("address")
                val country = addrs?.optJSONObject(0)?.optJSONObject("country")?.optString("value").orEmpty().trim()
                if (country.isNotBlank()) {
                    items.add(
                        ProvenanceItem(
                            category = ProfileItemCategory.LOCATION,
                            value = country,
                            sourceKind = ProfileSourceKind.ORCID,
                            sourceLabel = "ORCID $cleanOrcid (Address)",
                            sourceRef = ref,
                            sourceId = sourceId,
                            excerpt = "Country code: $country",
                            confirmed = false,
                            addedAt = ts,
                        ),
                    )
                }
            }
        }

        // Works from /works
        var worksCount = 0
        if (!worksJson.isNullOrBlank()) {
            runCatching {
                val groups = JSONObject(worksJson).optJSONArray("group")
                val n = groups?.length() ?: 0
                worksCount = n
                for (i in 0 until minOf(n, 12)) {
                    val summary = groups?.getJSONObject(i)?.optJSONArray("work-summary")?.optJSONObject(0) ?: continue
                    val title = summary.optJSONObject("title")?.optJSONObject("title")?.optString("value").orEmpty().trim()
                    val year = summary.optJSONObject("publication-date")?.optJSONObject("year")?.optString("value").orEmpty().trim()
                    if (title.isNotBlank()) {
                        val label = if (year.isNotBlank()) "$title ($year)" else title
                        items.add(
                            ProvenanceItem(
                                category = ProfileItemCategory.PUBLICATION,
                                value = label.take(160),
                                sourceKind = ProfileSourceKind.ORCID,
                                sourceLabel = "ORCID $cleanOrcid (Works)",
                                sourceRef = ref,
                                sourceId = sourceId,
                                excerpt = label.take(200),
                                confirmed = false,
                                addedAt = ts,
                            ),
                        )
                        combinedTitles.append(title).append('\n')
                    }
                }
            }
        }

        // Infer discipline interests strictly from the fetched public keywords + work titles
        val lowerTitles = combinedTitles.toString().lowercase(Locale.US)
        val existingVals = items.map { it.value.lowercase(Locale.US) }.toMutableSet()
        DISCIPLINE_ONTOLOGY.forEach { (domain, terms) ->
            if (terms.any { lowerTitles.contains(it.lowercase(Locale.US)) } && existingVals.add(domain.lowercase(Locale.US))) {
                items.add(
                    ProvenanceItem(
                        category = ProfileItemCategory.INTEREST,
                        value = domain,
                        sourceKind = ProfileSourceKind.ORCID,
                        sourceLabel = "ORCID $cleanOrcid (From Titles)",
                        sourceRef = ref,
                        sourceId = sourceId,
                        excerpt = "Matched in public ORCID titles/keywords",
                        confirmed = false,
                        addedAt = ts,
                    ),
                )
            }
        }

        val status = if (items.isNotEmpty()) ProfileSourceStatus.PARSED else ProfileSourceStatus.PARTIAL
        val detail = if (items.isNotEmpty()) {
            "Fetched $worksCount public work(s) from ORCID API. Extracted ${items.size} draft item(s) for review."
        } else {
            "ORCID profile reached, but no public keywords or works were exposed. Add items manually or upload your CV."
        }
        return ExtractionBundle(
            source = ProfileSourceRecord(
                id = sourceId,
                kind = ProfileSourceKind.ORCID,
                label = "ORCID $cleanOrcid",
                ref = ref,
                status = status,
                statusDetail = detail,
                extractedCount = items.size,
                instructionWarning = detectInstructionLikePatterns(combinedTitles.toString()),
                importedAt = ts,
            ),
            items = items,
        )
    }

    /** Live fetch from public ORCID API v3.0 (no API key required). */
    fun fetchFromOrcid(rawOrcid: String): ExtractionBundle {
        val ts = nowTs()
        val clean = rawOrcid.trim()
            .removePrefix("https://orcid.org/")
            .removePrefix("http://orcid.org/")
            .removeSuffix("/")
        if (!clean.matches(Regex("\\d{4}-\\d{4}-\\d{4}-\\d{3}[0-9X]"))) {
            return ExtractionBundle(
                source = ProfileSourceRecord(
                    kind = ProfileSourceKind.ORCID,
                    label = rawOrcid.ifBlank { "ORCID" },
                    ref = rawOrcid,
                    status = ProfileSourceStatus.ERROR,
                    statusDetail = "Invalid ORCID iD format. Expected 0000-0000-0000-0000.",
                    importedAt = ts,
                ),
                items = emptyList(),
            )
        }
        return try {
            val worksJson = httpGet("https://pub.orcid.org/v3.0/$clean/works")
            val personJson = runCatching { httpGet("https://pub.orcid.org/v3.0/$clean/person") }.getOrNull()
            parseOrcidJson(clean, personJson, worksJson)
        } catch (e: Exception) {
            ExtractionBundle(
                source = ProfileSourceRecord(
                    kind = ProfileSourceKind.ORCID,
                    label = "ORCID $clean",
                    ref = "https://orcid.org/$clean",
                    status = ProfileSourceStatus.ERROR,
                    statusDetail = "Could not reach pub.orcid.org (${e.message ?: "offline"}). Upload your CV or retry online.",
                    importedAt = ts,
                ),
                items = emptyList(),
            )
        }
    }

    private fun httpGet(urlStr: String): String {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8000
            readTimeout = 8000
            setRequestProperty("User-Agent", "FellowLift/1.33 (ResearchProfileReader)")
            setRequestProperty("Accept", "application/json")
        }
        val code = conn.responseCode
        if (code !in 200..299) throw IllegalStateException("HTTP $code")
        return conn.inputStream.bufferedReader().use { it.readText() }
    }

    private fun stripHtmlToText(html: String): String =
        html.replace(Regex("(?is)<(script|style|noscript|svg|header|footer|nav)[^>]*>.*?</\\1>"), " ")
            .replace(Regex("(?i)<(br|p|div|li|h[1-6]|tr)[^>]*>"), "\n")
            .replace(Regex("<[^>]+>"), " ")
            .replace("&amp;", "&").replace("&lt;", "<").replace("&gt;", ">")
            .replace("&nbsp;", " ").replace("&#39;", "'").replace("&quot;", "\"")
            .replace(Regex("[ \\t]+"), " ")
            .replace(Regex("\\n{3,}"), "\n\n")
            .trim()

    private fun excerptAround(text: String, needle: String): String {
        if (needle.isBlank()) return ""
        val idx = text.lowercase(Locale.US).indexOf(needle.lowercase(Locale.US))
        if (idx < 0) return ""
        val start = (idx - 45).coerceAtLeast(0)
        val end = (idx + needle.length + 75).coerceAtMost(text.length)
        return sanitizeUntrustedText(text.substring(start, end), maxChars = 180).replace('\n', ' ')
    }

    private fun isInstructionLine(line: String): Boolean =
        INJECTION_PATTERNS.any { it.containsMatchIn(line) }
}
