package com.ankursingh.postdocfunding.data

/**
 * Open-ended 18-column opportunity record matching Master Sheet `Sheet1!A2:R`:
 * A: Date Discovered | B: Position Title | C: Institution | D: PI / Lab
 * E: Location | F: Research Domain | G: Source Platform | H: Stated Gross Salary
 * I: Tax % | J: Monthly Net Local | K: Monthly Gross INR | L: Monthly Net INR
 * M: Matching Skills | N: Deadline | O: Application Link | P: Status
 * Q: Generated Cover Letter URL/File | R: Folder Path / Drive URL
 */
enum class AppHub(val label: String) {
    FUNDING("Funding & Fellowship Opportunities"),
    TRACKER("Positions Tracker"),
}

data class PositionReqDoc(
    val id: String,
    val label: String,
    val note: String,
    val mandatory: Boolean = true,
)

/**
 * Clean, simple, non-repetitive career tracks.
 * Every view toggles or isolates these cleanly without mixing confusion.
 */
enum class OpportunityLevel(
    val label: String,
    val icon: String,
    val queryHint: String,
    val guidance: String,
) {
    POSTDOC(
        label = "Postdoc",
        icon = "🎓",
        queryHint = "postdoctoral research fellow",
        guidance = "Focus: net pay in INR, tax rate, grant independence, host PI fit & visa (J-1/Blue Card/EP).",
    ),
    PHD(
        label = "PhD",
        icon = "🔬",
        queryHint = "PhD position doctoral fellowship",
        guidance = "Focus: full stipend vs tuition waiver, supervisor match, English waivers & thesis timeline.",
    ),
    MASTERS(
        label = "Masters",
        icon = "📘",
        queryHint = "MSc thesis research internship scholarship",
        guidance = "Focus: stipend/ERASMUS support, lab rotation/thesis scope & credit transfer.",
    ),
    BACHELORS(
        label = "Bachelors",
        icon = "🌱",
        queryHint = "undergraduate BSc summer research internship",
        guidance = "Focus: summer/semester stipends, faculty mentoring, lab skills & reference letters.",
    ),
    FACULTY(
        label = "Faculty",
        icon = "🏛️",
        queryHint = "assistant professor tenure track group leader principal investigator",
        guidance = "Focus: startup package, lab space, core facilities, teaching load, tenure clock & PhD/postdoc lines.",
    ),
    INDUSTRY(
        label = "Industry",
        icon = "🏢",
        queryHint = "scientist R&D pharma biotech research",
        guidance = "Focus: base + bonus + equity, work permit/relocation, IP policy & translational R&D scope.",
    ),
    STARTUP(
        label = "Startups",
        icon = "🚀",
        queryHint = "biotech startup scientist spinout R&D",
        guidance = "Focus: runway/funding stage, equity vesting, salary vs risk, speed of execution & founding scope.",
    );

    companion object {
        fun defaultEnabledSet(): Set<String> = entries.map { it.label }.toSet()

        fun defaultForProfile(profile: UserProfile): OpportunityLevel = when (profile.experienceLevel) {
            ExperienceLevel.UNDERGRAD_MSC -> OpportunityLevel.PHD
            ExperienceLevel.PHD_STUDENT -> if (profile.degreeTarget == DegreeFilter.PHD) OpportunityLevel.PHD else OpportunityLevel.POSTDOC
            ExperienceLevel.RECENT_PHD_0_2,
            ExperienceLevel.POSTDOC_2_5,
            -> OpportunityLevel.POSTDOC
            ExperienceLevel.SENIOR_5_PLUS -> OpportunityLevel.FACULTY
        }

        fun fromLabel(raw: String): OpportunityLevel =
            entries.find { it.label.equals(raw, ignoreCase = true) } ?: POSTDOC

        fun requiredDocsForLevel(level: String): List<PositionReqDoc> = when (fromLabel(level)) {
            POSTDOC -> listOf(
                PositionReqDoc("doc_cl", "Cover Letter", "Tailored [PI_Name]_Cover_Letter"),
                PositionReqDoc("doc_cv", "Academic CV + Publications", "DOIs, preprints, awards & h-index"),
                PositionReqDoc("doc_rs", "Research Statement", "2–5 pages outlining synergy & aims"),
                PositionReqDoc("doc_refs", "3 Referee Letters", "PhD advisor + independent specialists"),
                PositionReqDoc("doc_reprint", "Key Paper PDFs", "Best 1–2 first-author papers", false),
                PositionReqDoc("doc_phd", "PhD Degree / Defense Proof", "Official cert or registrar letter"),
            )
            PHD -> listOf(
                PositionReqDoc("doc_sop", "Statement of Purpose", "1–2 pages tailored to lab & program"),
                PositionReqDoc("doc_cv", "Academic CV", "Education, projects, posters & skills"),
                PositionReqDoc("doc_tr", "BSc & MSc Transcripts", "PDF scans with grading scale"),
                PositionReqDoc("doc_refs", "2–3 Reference Letters", "Thesis mentor / professors"),
                PositionReqDoc("doc_eng", "English Test / Waiver", "IELTS / TOEFL or waiver", false),
                PositionReqDoc("doc_pitch", "Supervisor Fit Note", "Short email pitch to PI"),
            )
            MASTERS -> listOf(
                PositionReqDoc("doc_mot", "Motivation Letter", "1 page thesis / internship fit"),
                PositionReqDoc("doc_cv", "CV / Resume", "Coursework, lab skills & projects"),
                PositionReqDoc("doc_tr", "UG Transcripts", "Latest marksheets & CGPA"),
                PositionReqDoc("doc_refs", "1–2 Reference Letters", "Instructor or project supervisor"),
                PositionReqDoc("doc_eng", "English Waiver / Score", "Verify requirement", false),
                PositionReqDoc("doc_pass", "Passport & Funding Form", "For stipend / visa"),
            )
            BACHELORS -> listOf(
                PositionReqDoc("doc_int", "Statement of Interest", "Concise ½–1 page pitch"),
                PositionReqDoc("doc_cv", "1-Page CV", "Coursework, lab skills & coding"),
                PositionReqDoc("doc_tr", "Transcript / CGPA", "Current enrollment proof"),
                PositionReqDoc("doc_ref", "1 Faculty Reference", "Professor or lab instructor"),
                PositionReqDoc("doc_avail", "Availability Dates", "Summer / semester window"),
            )
            FACULTY -> listOf(
                PositionReqDoc("doc_cl", "Cover Letter", "1–2 pages leadership & dept. fit"),
                PositionReqDoc("doc_cv", "Full Academic CV", "Pubs, grants, mentoring, teaching & talks"),
                PositionReqDoc("doc_rs", "Research Vision (5-Yr)", "3–5 pages, grants & equipment"),
                PositionReqDoc("doc_ts", "Teaching Philosophy", "1–2 pages, proposed courses"),
                PositionReqDoc("doc_refs", "3–5 Reference Letters", "Mentors + external leaders"),
                PositionReqDoc("doc_pubs", "Key Publications (PDF)", "3–5 papers with impact note"),
                PositionReqDoc("doc_div", "Mentoring Statement", "Inclusive lab plan", false),
                PositionReqDoc("doc_chalk", "Job Talk & Chalk-Talk", "Seminar + future strategy", false),
            )
            INDUSTRY -> listOf(
                PositionReqDoc("doc_cv", "Industry Resume (2 Pages)", "Impact metrics, assays, tools & delivery"),
                PositionReqDoc("doc_cl", "Cover Letter", "Align PhD/lab skills to pipeline goals"),
                PositionReqDoc("doc_port", "Portfolio / Publications", "Key DOIs, patents, protocols or code"),
                PositionReqDoc("doc_refs", "2–3 References", "Manager/advisor + collaborators"),
                PositionReqDoc("doc_visa", "Work Authorization Info", "Sponsorship / relocation readiness", false),
            )
            STARTUP -> listOf(
                PositionReqDoc("doc_cv", "Concise Resume (1–2 Pages)", "Builder mindset, execution & hands-on skills"),
                PositionReqDoc("doc_note", "Direct Intro / Pitch Note", "Why this mission & what you'll ship in 90d"),
                PositionReqDoc("doc_work", "Proof of Work / Preprints", "Papers, demos, GitHub or assay data"),
                PositionReqDoc("doc_refs", "2 Backchannel References", "Fast-response mentors/peers", false),
            )
        }

        fun portalsForLevel(level: OpportunityLevel): List<Pair<String, String>> = when (level) {
            FACULTY -> TrackedPosition.FACULTY_PORTALS
            INDUSTRY -> TrackedPosition.INDUSTRY_PORTALS
            STARTUP -> TrackedPosition.STARTUP_PORTALS
            else -> TrackedPosition.CAREER_PORTALS
        }
    }
}

data class TrackedPosition(
    val id: String,
    val level: String, // "Postdoc" | "PhD" | "Masters" | "Bachelors" | "Faculty" | "Industry" | "Startups"
    val dateDiscovered: String,       // Col A
    val positionTitle: String,        // Col B
    val institution: String,          // Col C
    val piOrLab: String,              // Col D
    val location: String,             // Col E (City, Country)
    val country: String,              // Folder hierarchy Prospective_postdoc/[Country]/[Univ]/[PI]
    val researchDomain: String,       // Col F
    val sourcePlatform: String,       // Col G
    val currency: String,
    val currencySymbol: String,
    val statedGrossSalary: String,    // Col H
    val grossAnnualLocal: Double,
    val taxDeductionPct: Double,      // Col I
    val monthlyNetLocal: Double,      // Col J
    val monthlyGrossInr: Double,      // Col K
    val monthlyNetInr: Double,        // Col L
    val matchingSkills: String,       // Col M
    val applicationDeadline: String,  // Col N
    val applicationLink: String,      // Col O
    val applicationStatus: String,    // Col P ("Discovered", "Shortlisted", "Contacting PI", "Applied", "Interview", "Offer")
    val coverLetterUrlOrPath: String, // Col Q
    val driveFolderUrlOrPath: String, // Col R
    val completenessCount: Int = 18,
    val bookmarked: Boolean = false,
    val readyDocs: Set<String> = emptySet(),
    val extraDocsNote: String = "",
    val submittedUrl: String = "",
    val dateIncorporated: String = "",
) {
    fun isComplete18of18(): Boolean = listOf(
        dateDiscovered, positionTitle, institution, piOrLab, location, researchDomain,
        sourcePlatform, statedGrossSalary, taxDeductionPct.toString(), monthlyNetLocal.toString(),
        monthlyGrossInr.toString(), monthlyNetInr.toString(), matchingSkills,
        applicationDeadline, applicationLink, applicationStatus, coverLetterUrlOrPath,
        driveFolderUrlOrPath,
    ).all { it.isNotBlank() }

    /** Simple sector classifier for clean Industry / Pharma / Biotech / Startup / Academia filtering. */
    fun sectorLabel(): String {
        val hay = "$level $institution $positionTitle $sourcePlatform".lowercase()
        return when {
            level.equals("Startups", true) || hay.contains("startup") || hay.contains("spinout") || hay.contains("wellfound") || hay.contains("founding scientist") -> "Startup"
            hay.contains("pharma") || hay.contains("novartis") || hay.contains("roche") || hay.contains("pfizer") || hay.contains("astra") || hay.contains("sanofi") || hay.contains("merck") || hay.contains("lilly") -> "Pharma"
            level.equals("Industry", true) || hay.contains("biotech") || hay.contains("biontech") || hay.contains("moderna") || hay.contains("illumina") || hay.contains("biospace") -> "Biotech"
            else -> "Academia"
        }
    }

    /** True if ISO deadline date has passed relative to today. */
    fun isDeadlinePast(today: java.time.LocalDate = java.time.LocalDate.now()): Boolean {
        val iso = Regex("(\\d{4}-\\d{2}-\\d{2})").find(applicationDeadline)?.groupValues?.getOrNull(1) ?: return false
        return runCatching { java.time.LocalDate.parse(iso).isBefore(today) }.getOrDefault(false)
    }

    /** True if status represents an active submitted/applied application. */
    fun isApplied(): Boolean = applicationStatus in setOf("Applied", "Interview", "Offer")

    /** Dynamic interest & skill match % tailored to the active user profile! */
    fun matchScoreFor(profile: UserProfile): Int {
        val hay = "$positionTitle $researchDomain $matchingSkills $institution $piOrLab".lowercase()
        val tokens = (profile.interests + profile.skills + profile.keywords)
            .map { it.trim().lowercase() }
            .filter { it.length >= 3 }
            .distinct()
        if (tokens.isEmpty()) return 70
        var hits = 0
        tokens.forEach { t ->
            val words = t.split(Regex("[\\s/,-]+")).filter { it.length >= 3 }
            if (hay.contains(t) || words.any { w -> hay.contains(w) }) hits++
        }
        val ratio = hits.toFloat() / minOf(tokens.size, 10).toFloat()
        return (48 + (ratio * 50f).toInt()).coerceIn(45, 99)
    }

    companion object {
        const val MASTER_SHEET_ID = "1Q7OKEO6kS4dGRxl9Z0EypJsHq_7NhgHd_aak6cyFac8"
        const val MASTER_SHEET_URL = "https://docs.google.com/spreadsheets/d/$MASTER_SHEET_ID/edit#gid=0"
        const val ROOT_FOLDER_NAME = "Prospective_postdoc"

        val CAREER_PORTALS: List<Pair<String, String>> = listOf(
            "Nature Careers" to "https://www.nature.com/naturecareers/jobs/search?q=",
            "Science Careers" to "https://jobs.sciencecareers.org/jobs/?keywords=",
            "JobRxiv" to "https://jobrxiv.org/?s=",
            "Owl Index" to "https://owlindex.com/?s=",
            "AcademicTransfer" to "https://www.academictransfer.com/en/jobs/?q=",
            "EURAXESS" to "https://euraxess.ec.europa.eu/jobs/search?keywords=",
            "LinkedIn" to "https://www.linkedin.com/jobs/search/?keywords=",
            "X / Twitter" to "https://x.com/search?f=live&q=",
        )

        val FACULTY_PORTALS: List<Pair<String, String>> = listOf(
            "HigherEdJobs" to "https://www.higheredjobs.com/search/advanced_action.cfm?Keyword=",
            "AcademicJobsOnline" to "https://academicjobsonline.org/ajo/jobs?q=",
            "Chronicle" to "https://jobs.chronicle.com/jobs/?keywords=",
            "jobs.ac.uk" to "https://www.jobs.ac.uk/search/?keywords=",
            "IIT/IISER/IISc" to "https://www.google.com/search?q=faculty+recruitment+IIT+IISER+IISc+NCBS+",
            "Nature" to "https://www.nature.com/naturecareers/jobs/search?q=",
            "Science" to "https://jobs.sciencecareers.org/jobs/?keywords=",
            "EURAXESS" to "https://euraxess.ec.europa.eu/jobs/search?keywords=",
            "LinkedIn" to "https://www.linkedin.com/jobs/search/?keywords=",
            "X / Twitter" to "https://x.com/search?f=live&q=",
        )

        val INDUSTRY_PORTALS: List<Pair<String, String>> = listOf(
            "BioSpace" to "https://www.biospace.com/jobs/?keywords=",
            "PharmiWeb" to "https://www.pharmiweb.jobs/searchjobs/?Keywords=",
            "LinkedIn" to "https://www.linkedin.com/jobs/search/?keywords=",
            "Nature" to "https://www.nature.com/naturecareers/jobs/search?q=",
            "Science" to "https://jobs.sciencecareers.org/jobs/?keywords=",
            "Glassdoor" to "https://www.glassdoor.com/Job/jobs.htm?sc.keyword=",
            "FierceBiotech" to "https://www.google.com/search?q=site:fiercebiotech.com+OR+site:careers.novartis.com+OR+site:careers.roche.com+",
        )

        val STARTUP_PORTALS: List<Pair<String, String>> = listOf(
            "YC Startups" to "https://www.workatastartup.com/jobs?query=",
            "Wellfound" to "https://wellfound.com/jobs?q=",
            "BioSpace" to "https://www.biospace.com/jobs/?keywords=",
            "LinkedIn" to "https://www.linkedin.com/jobs/search/?keywords=",
            "X / Twitter" to "https://x.com/search?f=live&q=",
        )
    }
}
