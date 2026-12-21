package com.ankursingh.postdocfunding.util

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.ankursingh.postdocfunding.data.ComputedProgramFinancials
import com.ankursingh.postdocfunding.data.Country
import com.ankursingh.postdocfunding.data.DegreeFilter
import com.ankursingh.postdocfunding.data.ExperienceLevel
import com.ankursingh.postdocfunding.data.FundingProgram
import com.ankursingh.postdocfunding.data.ProgramRecommendation
import com.ankursingh.postdocfunding.data.UserProfile
import java.io.ByteArrayOutputStream
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.zip.Inflater
import java.util.zip.ZipInputStream
import kotlin.math.min

data class ParsedCvResult(
    val fileName: String,
    val rawText: String,
    val detectedName: String?,
    val detectedEmail: String?,
    val detectedDegreeTarget: DegreeFilter,
    val detectedDomains: List<String>,
    val detectedKeywords: List<String>,
    val extractionWarning: String? = null,
)

data class ExtractedFellowshipDraft(
    val name: String,
    val funder: String,
    val countryCode: String,
    val degreeLevel: String,
    val grossAnnualLocal: Double,
    val deadlineDate: String?,
    val durationMonths: Int,
    val domains: List<String>,
    val url: String,
    val notes: String,
    val sourceOrigin: String,
)

object CvParser {
    // Rich multi-discipline scientific ontology so ANY researcher (Bio, AI, Physics, Chem, Eng) can upload their CV!
    val DOMAIN_ONTOLOGY: Map<String, List<String>> = mapOf(
        "DNA Nanotech" to listOf("dna origami", "dna hydrogel", "dna nanotech", "nucleic acid", "aptamer", "4wj", "oligonucleotide", "crispr", "self-assembly", "strand displacement"),
        "Mechanobiology" to listOf("mechanobiology", "mechanotransduction", "stiffness", "traction force", "piezo1", "yap", "taz", "focal adhesion", "integrin", "cytoskeleton", "viscoelastic", "rheology"),
        "Cell Biology" to listOf("cell biology", "cell culture", "endocytosis", "mitochondria", "organelle", "microscopy", "western blot", "qpcr", "flow cytometry", "if ", "immunofluorescence", "llps"),
        "Cancer Biology" to listOf("cancer", "tumor", "tumour", "oncology", "metastasis", "glioblastoma", "carcinoma", "breast cancer", "immunotherapy", "microenvironment"),
        "Tissue Regeneration" to listOf("tissue engineering", "regenerative medicine", "wound healing", "scaffold", "bioprinting", "vascular", "bone", "cartilage", "cardiac"),
        "Stem Cells" to listOf("stem cell", "msc", "ipsc", "mesenchymal", "differentiation", "adipogenic", "osteogenic", "chondrogenic", "pluripotent"),
        "Organoids" to listOf("organoid", "spheroid", "organ-on-chip", "microfluidics", "3d culture", "lab-on-chip"),
        "Biomaterials" to listOf("biomaterial", "hydrogel", "polymer", "bioactive", "nanoparticle", "drug delivery", "collagen", "silk", "alginate", "peg"),
        "Biophysics" to listOf("biophysics", "soft matter", "single molecule", "fret", "frap", "laurdan", "membrane", "force spectroscopy", "statistical physics", "molecular dynamics"),
        "Super-Res/Cryo-EM" to listOf("cryo-em", "cryo-tem", "tem", "sem", "airyscan", "confocal", "sted", "storm", "palm", "dna-paint", "super-resolution", "light-sheet", "fluorescence"),
        "BioAFM" to listOf("afm", "bioafm", "atomic force microscopy", "nanowizard", "young's modulus", "cantilever", "qi mode"),
        "Bioinformatics/ML" to listOf("machine learning", "deep learning", "python", "bioinformatics", "genomics", "proteomics", "rna-seq", "single-cell", "neural network", "ai ", "pytorch", "tensorflow", "r ", "matlab", "computational"),
        "Immunology" to listOf("immunology", "t-cell", "macrophage", "cytokine", "antibody", "vaccine", "immune"),
        "Neuroscience" to listOf("neuroscience", "neuron", "brain", "synapse", "neurodegenerative", "electrophysiology", "neural"),
        "Chemistry/Materials" to listOf("organic chemistry", "catalysis", "spectroscopy", "nmr", "electrochemical", "sensor", "biosensor", "quantum dot", "graphene", "mof"),
    )

    // Curated skillsets, regions & goals for the intuitive No-CV Personalization Wizard
    val SKILL_OPTIONS: List<String> = listOf(
        "Super-Res / Airyscan",
        "Confocal Microscopy",
        "Cryo-TEM / SEM / TEM",
        "BioAFM / Force Spec",
        "DNA Origami / Hydrogels",
        "Cell Culture",
        "Stem Cell Diff.",
        "Organoids / Microfluidics",
        "qPCR / Western Blot",
        "CRISPR / Cloning",
        "Flow Cytometry",
        "Rheology",
        "ImageJ / CellProfiler",
        "Python / ML",
        "RNA-seq / Bioinformatics",
        "Electrochemistry / Biosensing",
        "Animal Models / In Vivo",
        "Chemical Synthesis",
    )

    val REGION_OPTIONS: List<String> = listOf(
        "Europe",
        "North America",
        "Asia-Pacific",
        "Middle East / EMBC",
        "South Asia (Home)",
    )

    val GOAL_OPTIONS: List<String> = listOf(
        "Max Savings",
        "Top Prestige / PI Track",
        "High-End Microscopy",
        "Low Tax Rate",
        "PR / Immigration Path",
        "Work-Life Balance",
        "Industry Translation",
    )

    private val SKILL_MATCH_TERMS: Map<String, List<String>> = mapOf(
        "Super-Res / Airyscan" to listOf("super-res", "airyscan", "sted", "storm", "dna-paint", "minflux", "imaging", "microscopy"),
        "Confocal Microscopy" to listOf("confocal", "microscopy", "imaging", "fluorescence", "light-sheet"),
        "Cryo-TEM / SEM / TEM" to listOf("cryo-em", "cryo-tem", "tem", "sem", "electron microscopy"),
        "BioAFM / Force Spec" to listOf("afm", "bioafm", "force", "nanolsi", "müller", "hoogenboom"),
        "DNA Origami / Hydrogels" to listOf("dna", "hydrogel", "origami", "scaffold", "biomaterial", "crossover"),
        "Cell Culture" to listOf("cell", "mechanobiology", "cytoskeleton"),
        "Stem Cell Diff." to listOf("stem cell", "msc", "ipsc", "regenerative", "tissue"),
        "Organoids / Microfluidics" to listOf("organoid", "microfluidic", "tissue", "cancer"),
        "qPCR / Western Blot" to listOf("cell biology", "molecular", "cancer", "stem"),
        "CRISPR / Cloning" to listOf("cell biology", "cancer", "genetics", "biomedical"),
        "Flow Cytometry" to listOf("immunology", "cancer", "cell biology"),
        "Rheology" to listOf("hydrogel", "soft matter", "viscoelastic", "biomaterial", "mechanobiology"),
        "ImageJ / CellProfiler" to listOf("microscopy", "imaging", "biophysics", "quantitative"),
        "Python / ML" to listOf("bioinformatics", "ml", "computational", "ai", "imaging"),
        "RNA-seq / Bioinformatics" to listOf("bioinformatics", "genomics", "single-cell", "cell biology"),
        "Electrochemistry / Biosensing" to listOf("biosensor", "diagnostics", "nanotech", "chemistry"),
        "Animal Models / In Vivo" to listOf("cancer", "regenerative", "tissue", "in vivo", "biomedical"),
        "Chemical Synthesis" to listOf("chemistry", "biomaterial", "hydrogel", "polymer", "nanoparticle"),
    )

    fun extractTextFromUri(context: Context, uri: Uri): Pair<String, String> {
        val name = queryFileName(context, uri)
        val lower = name.lowercase(Locale.US)
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: ByteArray(0)
        val text = when {
            lower.endsWith(".docx") -> extractDocxText(bytes)
            lower.endsWith(".pdf") -> extractPdfText(bytes)
            else -> bytes.toString(Charsets.UTF_8)
        }
        return name to cleanWhitespace(text)
    }

    fun parseCvText(fileName: String, rawText: String): ParsedCvResult {
        val lower = rawText.lowercase(Locale.US)
        val matchedDomains = mutableListOf<String>()
        val matchedKeywords = mutableListOf<String>()

        DOMAIN_ONTOLOGY.forEach { (domain, terms) ->
            val hits = terms.filter { t -> lower.contains(t.lowercase(Locale.US)) }
            if (hits.isNotEmpty()) {
                matchedDomains.add(domain)
                matchedKeywords.addAll(hits.map { it.trim() })
            }
        }

        // Detect email
        val emailMatch = Regex("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}").find(rawText)

        // Detect candidate name (first clean non-empty line without email/http)
        val candidateName = rawText.lines()
            .map { it.trim() }
            .firstOrNull { line ->
                line.length in 4..42 &&
                    !line.contains("@") &&
                    !line.contains("http") &&
                    !line.contains("curriculum", ignoreCase = true) &&
                    !line.contains("resume", ignoreCase = true) &&
                    line.count { it.isLetter() } >= line.length * 0.6
            }

        // Detect career stage target (PhD graduate looking for Postdoc vs MSc/BSc looking for PhD!)
        val hasPhdIndicators = listOf("ph.d", "phd scholar", "doctoral candidate", "postdoc", "postdoctoral", "thesis submission", "dissertation")
            .any { lower.contains(it) }
        val degreeTarget = if (hasPhdIndicators) DegreeFilter.POSTDOC else DegreeFilter.PHD

        val warning = if (rawText.length < 80) {
            "Very little readable text found (this may be a scanned/image PDF). Try uploading a text-based PDF, .docx, .txt, or paste your CV summary directly."
        } else null

        return ParsedCvResult(
            fileName = fileName,
            rawText = rawText,
            detectedName = candidateName,
            detectedEmail = emailMatch?.value,
            detectedDegreeTarget = degreeTarget,
            detectedDomains = matchedDomains,
            detectedKeywords = matchedKeywords.distinct().take(30),
            extractionWarning = warning,
        )
    }

    /** Re-scores ANY program dynamically against ANY user's CV domains, skills, experience, publications, regions & goals! */
    fun computeDynamicFitScore(program: FundingProgram, profile: UserProfile): Int =
        buildRecommendation(program, profile, null, null).score

    /** Returns an explainable recommendation with human-readable match reasons! */
    fun buildRecommendation(
        program: FundingProgram,
        profile: UserProfile,
        country: Country?,
        fin: ComputedProgramFinancials?,
    ): ProgramRecommendation {
        val reasons = mutableListOf<String>()

        val haystack = buildString {
            append(program.name).append(' ')
            append(program.funder).append(' ')
            append(program.fitReasons).append(' ')
            append(program.matchedLabs).append(' ')
            append(program.notes).append(' ')
            append(program.domainTags.joinToString(" ")).append(' ')
            if (country != null) {
                append(country.microscopyStrength).append(' ')
                append(country.domainStrengths.joinToString(" ")).append(' ')
            }
        }.lowercase(Locale.US)

        // 1. Domain / Interest overlap
        val userDomains = profile.interests.map { it.lowercase(Locale.US) }.toSet()
        val matchedDomains = program.domainTags.filter { it.lowercase(Locale.US) in userDomains }
        if (matchedDomains.isNotEmpty()) {
            reasons.add("Interest: ${matchedDomains.take(2).joinToString(", ")}")
        }

        // 2. Skillset overlap
        val matchedSkills = profile.skills.filter { sk ->
            val terms = SKILL_MATCH_TERMS[sk] ?: listOf(sk.lowercase(Locale.US))
            terms.any { haystack.contains(it) }
        }
        if (matchedSkills.isNotEmpty()) {
            reasons.add("Skill: ${matchedSkills.take(2).joinToString(", ")}")
        }

        // 3. Free-text custom interest note / CV keywords
        val freeTokens = (profile.keywords + profile.customInterestNote.split(Regex("[^A-Za-z0-9-]+")))
            .map { it.trim().lowercase(Locale.US) }
            .filter { it.length >= 4 }
            .distinct()
        val kwHits = freeTokens.count { haystack.contains(it) }

        // 4. Career Stage / Experience Fit
        var stageScore = 0
        when (profile.experienceLevel) {
            ExperienceLevel.UNDERGRAD_MSC -> if (program.degreeLevel == "PhD") {
                stageScore = 10
                reasons.add("Ideal for BSc/MSc → PhD")
            } else {
                stageScore = -18
            }
            ExperienceLevel.PHD_STUDENT -> if (program.degreeLevel == "PhD" || program.category.contains("Flagship")) {
                stageScore = 6
                if (program.degreeLevel == "Postdoc") reasons.add("Next-step postdoc target")
            }
            ExperienceLevel.RECENT_PHD_0_2 -> if (program.degreeLevel == "Postdoc") {
                stageScore = 10
                reasons.add("Fits PhD (0–2 yr) window")
            } else stageScore = -14
            ExperienceLevel.POSTDOC_2_5 -> {
                if (program.degreeLevel == "Postdoc") {
                    stageScore = if (program.name.contains("K99") || program.name.contains("Wellcome") || program.name.contains("DECRA") || program.name.contains("Veni") || program.name.contains("Ramalingaswami")) {
                        reasons.add("Great 2–5 yr transition grant")
                        12
                    } else 6
                } else stageScore = -18
            }
            ExperienceLevel.SENIOR_5_PLUS -> {
                if (program.name.contains("Wellcome") || program.name.contains("Ramalingaswami") || program.name.contains("Humboldt")) {
                    stageScore = 10
                    reasons.add("Senior/independent fit")
                } else if (program.degreeLevel == "PhD") stageScore = -20
            }
        }

        // 5. Publications competitiveness alignment
        var pubBonus = 0
        val isFlagship = program.category.contains("Flagship") || program.portable
        if (profile.publicationsCount >= 6 && isFlagship) {
            pubBonus = 5
            reasons.add("Strong pub profile (${profile.publicationsCount}+)")
        } else if (profile.publicationsCount <= 2 && program.category in listOf("Institutional", "National Scheme", "Flagship PhD")) {
            pubBonus = 4
            reasons.add("Accessible early track")
        }

        // 6. Preferred region match
        var regionBonus = 0
        if (country != null && profile.preferredRegions.isNotEmpty() && country.region in profile.preferredRegions) {
            regionBonus = 6
            reasons.add("Region: ${country.region}")
        }

        // 7. Personal goals alignment
        var goalBonus = 0
        if ("Max Savings" in profile.goals && fin != null && fin.savingsMonthlyInr >= 200_000) {
            goalBonus += 6
            reasons.add("High savings")
        }
        if ("Low Tax Rate" in profile.goals && program.effectiveTaxPct <= 12.0) {
            goalBonus += 5
            reasons.add("Low tax (${program.effectiveTaxPct}%)")
        }
        if ("Top Prestige / PI Track" in profile.goals && isFlagship) {
            goalBonus += 5
            reasons.add("Flagship prestige")
        }
        if ("High-End Microscopy" in profile.goals && country != null && country.ecosystemScore >= 90) {
            goalBonus += 4
            reasons.add("Top microscopy core")
        }
        if ("PR / Immigration Path" in profile.goals && country?.code in listOf("GBR", "CAN", "AUS", "DEU", "SGP")) {
            goalBonus += 5
            reasons.add("Strong PR/visa path")
        }
        if ("Work-Life Balance" in profile.goals && country?.code in listOf("DNK", "SWE", "NOR", "NLD", "CHE", "DEU")) {
            goalBonus += 4
            reasons.add("Work-life balance")
        }
        if ("Industry Translation" in profile.goals && country?.code in listOf("CHE", "USA", "GBR", "SGP", "DNK")) {
            goalBonus += 4
            reasons.add("Biotech translation hub")
        }

        // Base calculation (keep Ankur's curated baseline high while still adding live reasons!)
        val baseScore = if (profile.isDefault && profile.skills.size >= 8 && profile.interests.size >= 8) {
            program.fitScore
        } else {
            val domPts = matchedDomains.size * 9
            val skPts = min(matchedSkills.size * 5, 18)
            val kwPts = min(kwHits * 2, 10)
            val degAdj = when {
                profile.degreeTarget == DegreeFilter.ALL -> 3
                profile.degreeTarget == DegreeFilter.PHD && program.degreeLevel == "PhD" -> 6
                profile.degreeTarget == DegreeFilter.POSTDOC && program.degreeLevel == "Postdoc" -> 6
                else -> -12
            }
            44 + domPts + skPts + kwPts + stageScore + pubBonus + regionBonus + goalBonus + degAdj
        }

        return ProgramRecommendation(
            program = program,
            score = baseScore.coerceIn(30, 98),
            reasons = reasons.distinct().take(4).ifEmpty { listOf("Curated global ecosystem") },
        )
    }

    /** Auto-extract fellowship fields from ANY pasted text, URL metadata, or uploaded call PDF! */
    fun extractFellowshipFromSource(text: String, url: String, sourceOrigin: String): ExtractedFellowshipDraft {
        val lower = text.lowercase(Locale.US)
        val lines = text.lines().map { it.trim() }.filter { it.length in 5..110 }
        val title = lines.firstOrNull {
            it.contains("fellowship", true) || it.contains("postdoc", true) ||
                it.contains("phd", true) || it.contains("grant", true) || it.contains("scholarship", true)
        } ?: lines.firstOrNull() ?: "Imported Funding Opportunity"

        val degree = if (lower.contains("postdoc") || lower.contains("post-doc") || lower.contains("early career")) {
            "Postdoc"
        } else if (lower.contains("phd") || lower.contains("doctoral") || lower.contains("graduate award")) {
            "PhD"
        } else {
            "Postdoc"
        }

        // Country inference
        val countryMap = mapOf(
            "USA" to listOf("united states", "u.s.", "usa", "boston", "nih", "mit", "stanford", "harvard", "usd", "$"),
            "DEU" to listOf("germany", "deutschland", "heidelberg", "munich", "berlin", "humboldt", "dfg", "max planck", "embl"),
            "GBR" to listOf("united kingdom", "uk", "london", "oxford", "cambridge", "royal society", "wellcome", "ukri", "£", "gbp"),
            "CHE" to listOf("switzerland", "swiss", "zurich", "basel", "epfl", "eth", "chf", "snsf"),
            "FRA" to listOf("france", "paris", "cnrs", "curie", "montpellier", "frm"),
            "SWE" to listOf("sweden", "stockholm", "karolinska", "uppsala", "lund", "sek"),
            "DNK" to listOf("denmark", "copenhagen", "aarhus", "novo nordisk", "lundbeck", "dkk"),
            "NLD" to listOf("netherlands", "dutch", "delft", "amsterdam", "nwo", "euraxess"),
            "SGP" to listOf("singapore", "nus", "ntu", "a*star", "mbi", "sgd"),
            "JPN" to listOf("japan", "tokyo", "kyoto", "osaka", "jsps", "mext", "jpy", "¥"),
            "ESP" to listOf("spain", "barcelona", "madrid", "ibec", "la caixa"),
            "CAN" to listOf("canada", "toronto", "vancouver", "ubc", "cihr", "nserc", "banting", "cad"),
            "AUS" to listOf("australia", "sydney", "melbourne", "brisbane", "arc", "decra", "aud"),
            "BEL" to listOf("belgium", "flanders", "fwo", "leuven", "ghent", "mons"),
            "NOR" to listOf("norway", "oslo", "ntnu", "trondheim", "nok"),
            "ITA" to listOf("italy", "milan", "rome", "genoa", "iit", "airc"),
            "ISR" to listOf("israel", "weizmann", "technion", "azrieli", "ils"),
            "HKG" to listOf("hong kong", "hku", "cuhk", "hkust", "rgc", "hkd", "hkpfs"),
            "IND" to listOf("india", "iisc", "iit", "dbt", "anrf", "serb", "inr", "₹"),
        )
        val countryCode = countryMap.entries
            .maxByOrNull { (_, kws) -> kws.count { lower.contains(it) } }
            ?.takeIf { (_, kws) -> kws.any { lower.contains(it) } }
            ?.key ?: "DEU"

        // Detect stipend / salary amount
        val moneyRegex = Regex("(?i)(?:€|£|\\$|chf|usd|eur|gbp|sgd|cad|aud|hkd|sek|dkk|nok|₹|rs\\.?|inr)\\s*([0-9]{1,3}(?:,[0-9]{3})+|[0-9]{4,7})")
        val rawNum = moneyRegex.find(text)?.groupValues?.get(1)?.replace(",", "")?.toDoubleOrNull() ?: 60000.0
        val grossAnnual = if (rawNum in 1000.0..12000.0 && (lower.contains("per month") || lower.contains("/mo") || lower.contains("monthly"))) {
            rawNum * 12.0
        } else {
            rawNum
        }

        // Detect deadline date (ISO YYYY-MM-DD or "15 March 2027" / "March 15, 2027")
        val deadline = findDeadlineIso(text)

        // Domains
        val domains = DOMAIN_ONTOLOGY.entries
            .filter { (_, terms) -> terms.any { lower.contains(it.lowercase(Locale.US)) } }
            .map { it.key }
            .take(5)
            .ifEmpty { listOf("Cell Biology", "Biophysics") }

        val duration = when {
            lower.contains("5 year") || lower.contains("60 month") -> 60
            lower.contains("4 year") || lower.contains("48 month") -> 48
            lower.contains("3 year") || lower.contains("36 month") -> 36
            else -> 24
        }

        return ExtractedFellowshipDraft(
            name = title.take(90),
            funder = sourceOrigin.ifBlank { "External Funder" },
            countryCode = countryCode,
            degreeLevel = degree,
            grossAnnualLocal = grossAnnual,
            deadlineDate = deadline,
            durationMonths = duration,
            domains = domains,
            url = url,
            notes = text.take(400),
            sourceOrigin = sourceOrigin,
        )
    }

    private fun findDeadlineIso(text: String): String? {
        // 1. ISO date
        Regex("(202[6-9]-\\d{2}-\\d{2})").find(text)?.let { return it.groupValues[1] }

        // 2. "15 March 2027" or "15 Mar 2027"
        val dmy = Regex("(?i)(\\d{1,2})\\s+(jan|feb|mar|apr|may|jun|jul|aug|sep|oct|nov|dec)[a-z]*\\s+(202[6-9])").find(text)
        if (dmy != null) {
            return runCatching {
                val d = dmy.groupValues[1].padStart(2, '0')
                val m = dmy.groupValues[2].lowercase(Locale.US).replaceFirstChar { it.uppercase() }
                val y = dmy.groupValues[3]
                LocalDate.parse("$d $m $y", DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.US)).toString()
            }.getOrNull()
        }

        // 3. "March 15, 2027"
        val mdy = Regex("(?i)(jan|feb|mar|apr|may|jun|jul|aug|sep|oct|nov|dec)[a-z]*\\s+(\\d{1,2}),?\\s+(202[6-9])").find(text)
        if (mdy != null) {
            return runCatching {
                val m = mdy.groupValues[1].lowercase(Locale.US).replaceFirstChar { it.uppercase() }
                val d = mdy.groupValues[2].padStart(2, '0')
                val y = mdy.groupValues[3]
                LocalDate.parse("$d $m $y", DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.US)).toString()
            }.getOrNull()
        }
        return null
    }

    private fun extractDocxText(bytes: ByteArray): String {
        val sb = StringBuilder()
        runCatching {
            ZipInputStream(bytes.inputStream()).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    if (entry.name == "word/document.xml") {
                        val xml = zis.readBytes().toString(Charsets.UTF_8)
                        val stripped = xml
                            .replace(Regex("</w:p>"), "\n")
                            .replace(Regex("<[^>]+>"), " ")
                        sb.append(stripped)
                        break
                    }
                    entry = zis.nextEntry
                }
            }
        }
        return sb.toString()
    }

    private fun extractPdfText(bytes: ByteArray): String {
        val rawLatin = String(bytes, Charsets.ISO_8859_1)
        val out = StringBuilder()

        // Try decompressing FlateDecode PDF streams for real PDF text extraction!
        var pos = 0
        val streamMarker = "stream"
        val endMarker = "endstream"
        while (pos < rawLatin.length && out.length < 40_000) {
            val sIdx = rawLatin.indexOf(streamMarker, pos)
            if (sIdx < 0) break
            var dataStart = sIdx + streamMarker.length
            if (dataStart < rawLatin.length && rawLatin[dataStart] == '\r') dataStart++
            if (dataStart < rawLatin.length && rawLatin[dataStart] == '\n') dataStart++
            val eIdx = rawLatin.indexOf(endMarker, dataStart)
            if (eIdx < 0) break
            val header = rawLatin.substring((sIdx - 220).coerceAtLeast(0), sIdx)
            val slice = bytes.copyOfRange(dataStart.coerceAtMost(bytes.size), eIdx.coerceAtMost(bytes.size))
            if (header.contains("FlateDecode")) {
                val inflated = tryInflate(slice)
                if (inflated != null) {
                    val s = String(inflated, Charsets.ISO_8859_1)
                    if (s.contains("Tj") || s.contains("TJ")) {
                        extractPdfLiterals(s, out)
                    }
                }
            } else {
                val s = String(slice, Charsets.ISO_8859_1)
                if (s.contains("Tj") || s.contains("TJ")) extractPdfLiterals(s, out)
            }
            pos = eIdx + endMarker.length
        }

        // Fallback to raw ASCII runs if no FlateDecode text blocks found
        if (out.length < 60) {
            Regex("[A-Za-z0-9@.,:;()/'+-]{4,}").findAll(rawLatin).forEach {
                val tok = it.value
                if (!tok.contains("obj") && !tok.contains("xref") && !tok.contains("Filter")) {
                    out.append(tok).append(' ')
                }
            }
        }
        return out.toString()
    }

    private fun extractPdfLiterals(streamStr: String, out: StringBuilder) {
        Regex("\\(([^()\\\\]{2,180})\\)").findAll(streamStr).forEach { m ->
            val chunk = m.groupValues[1]
            if (chunk.any { it.isLetter() }) {
                out.append(chunk).append(' ')
            }
        }
        out.append('\n')
    }

    private fun tryInflate(data: ByteArray): ByteArray? = runCatching {
        val inflater = Inflater()
        inflater.setInput(data)
        val bos = ByteArrayOutputStream()
        val buf = ByteArray(4096)
        while (!inflater.finished() && bos.size() < 200_000) {
            val count = inflater.inflate(buf)
            if (count == 0) {
                if (inflater.needsInput() || inflater.needsDictionary()) break
            }
            bos.write(buf, 0, count)
        }
        inflater.end()
        bos.toByteArray()
    }.getOrNull()

    private fun queryFileName(context: Context, uri: Uri): String {
        runCatching {
            context.contentResolver.query(uri, null, null, null, null)?.use { c ->
                val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0 && c.moveToFirst()) return c.getString(idx)
            }
        }
        return uri.lastPathSegment ?: "uploaded_document"
    }

    private fun cleanWhitespace(s: String): String =
        s.replace(Regex("[ \\t\\r]+"), " ")
            .replace(Regex("\\n{3,}"), "\n\n")
            .trim()
}
