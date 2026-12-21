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
 * Strict, non-mixed opportunity tracks: each view shows ONLY ONE career/education level
 * catered specifically to the active user's stage & research interests.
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
        guidance = "Focus: salary/net pay in INR, tax bracket, grant independence, host PI synergy & visa (J-1/Blue Card/EP).",
    ),
    PHD(
        label = "PhD",
        icon = "🔬",
        queryHint = "PhD position doctoral fellowship",
        guidance = "Focus: full stipend vs tuition waiver, supervisor match, IELTS/TOEFL waivers & thesis timelines.",
    ),
    MASTERS(
        label = "Masters",
        icon = "📘",
        queryHint = "MSc thesis research internship scholarship",
        guidance = "Focus: monthly stipend/ERASMUS support, lab rotation/thesis scope & graduation credit transfer.",
    ),
    BACHELORS(
        label = "Bachelors",
        icon = "🌱",
        queryHint = "undergraduate BSc summer research internship",
        guidance = "Focus: summer/semester stipends, faculty mentoring, lab fundamentals & recommendation letters.",
    ),
    FACULTY(
        label = "Faculty",
        icon = "🏛️",
        queryHint = "assistant professor tenure track group leader principal investigator",
        guidance = "Focus: startup package, lab space & core facilities, teaching load, tenure clock, PhD/postdoc lines & dual-career support.",
    );

    companion object {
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
                PositionReqDoc("doc_cl", "Tailored Cover Letter", "[PI_Name]_Cover_Letter matching active lab focus"),
                PositionReqDoc("doc_cv", "Academic CV + Publications", "Include DOIs, preprints, awards & h-index"),
                PositionReqDoc("doc_rs", "Research Statement / Proposal", "2–5 pages outlining synergy & future aims"),
                PositionReqDoc("doc_refs", "3 Referee Contacts / Letters", "PhD advisor + independent specialists"),
                PositionReqDoc("doc_reprint", "Key Publication PDFs", "Best 1–2 first-author papers", false),
                PositionReqDoc("doc_phd", "PhD Degree / Defense Proof", "Official cert or registrar letter"),
            )
            PHD -> listOf(
                PositionReqDoc("doc_sop", "Statement of Purpose (SOP)", "1–2 pages tailored to lab & doctoral program"),
                PositionReqDoc("doc_cv", "Academic CV", "Education, projects, posters/pubs & technical skills"),
                PositionReqDoc("doc_tr", "BSc & MSc Official Transcripts", "PDF scans with grading scale"),
                PositionReqDoc("doc_refs", "2–3 Academic Reference Letters", "From thesis mentor / professors"),
                PositionReqDoc("doc_eng", "English Test / Waiver (IELTS/TOEFL)", "Check medium-of-instruction waiver", false),
                PositionReqDoc("doc_pitch", "Lab Fit / Project Summary", "Short email note to prospective supervisor"),
            )
            MASTERS -> listOf(
                PositionReqDoc("doc_mot", "Motivation Letter", "1 page explaining thesis / internship fit"),
                PositionReqDoc("doc_cv", "Academic CV / Resume", "Coursework, lab skills, projects & GitHub/DOIs"),
                PositionReqDoc("doc_tr", "Undergraduate Transcripts", "Latest semester marksheets & CGPA"),
                PositionReqDoc("doc_refs", "1–2 Recommendation Letters", "Course instructor or project supervisor"),
                PositionReqDoc("doc_eng", "English Proficiency / Waiver", "Verify institutional requirement", false),
                PositionReqDoc("doc_pass", "Passport & Funding Form", "For stipend / scholarship / visa processing"),
            )
            BACHELORS -> listOf(
                PositionReqDoc("doc_int", "Statement of Interest", "Concise ½–1 page pitch showing curiosity"),
                PositionReqDoc("doc_cv", "1-Page Student CV", "Coursework, lab techniques & coding/analysis"),
                PositionReqDoc("doc_tr", "Latest Academic Transcript", "Current CGPA / enrollment proof"),
                PositionReqDoc("doc_ref", "1 Faculty Recommendation Letter", "From professor or lab instructor"),
                PositionReqDoc("doc_avail", "Availability & Dates Confirmation", "Start/end dates for summer/semester stint"),
            )
            FACULTY -> listOf(
                PositionReqDoc("doc_cl", "Cover Letter (Leadership & Fit)", "1–2 pages highlighting department synergy & vision"),
                PositionReqDoc("doc_cv", "Full Academic CV", "Pubs, grants, mentoring, teaching, invited talks & service"),
                PositionReqDoc("doc_rs", "Research Statement (5-Yr Vision)", "3–5 pages: independent program, funding plan & equipment"),
                PositionReqDoc("doc_ts", "Teaching Philosophy & Courses", "1–2 pages: UG/PG courses proposed & mentoring approach"),
                PositionReqDoc("doc_refs", "3–5 Confidential Reference Letters", "PhD/postdoc mentors + independent external leaders"),
                PositionReqDoc("doc_pubs", "3–5 Significant Publications (PDF)", "Include 1-paragraph impact annotation each"),
                PositionReqDoc("doc_div", "Mentoring / Leadership Statement", "Optional inclusive lab & diversity plan", false),
                PositionReqDoc("doc_chalk", "Job Talk & Chalk-Talk Deck", "45-min seminar + 30-min future funding strategy", false),
            )
        }

        fun portalsForLevel(level: OpportunityLevel): List<Pair<String, String>> =
            if (level == FACULTY) TrackedPosition.FACULTY_PORTALS else TrackedPosition.CAREER_PORTALS
    }
}

data class TrackedPosition(
    val id: String,
    val level: String, // "Postdoc" | "PhD" | "Masters" | "Bachelors" | "Faculty"
    val dateDiscovered: String,       // Col A
    val positionTitle: String,        // Col B
    val institution: String,          // Col C
    val piOrLab: String,              // Col D
    val location: String,             // Col E (City, Country)
    val country: String,              // For folder hierarchy Prospective_postdoc/[Country]/[Univ]/[PI]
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
    // User-side tracking enrichments (persisted locally per user!)
    val bookmarked: Boolean = false,
    val readyDocs: Set<String> = emptySet(),
    val extraDocsNote: String = "",
    val submittedUrl: String = "",
) {
    fun isComplete18of18(): Boolean = listOf(
        dateDiscovered, positionTitle, institution, piOrLab, location, researchDomain,
        sourcePlatform, statedGrossSalary, taxDeductionPct.toString(), monthlyNetLocal.toString(),
        monthlyGrossInr.toString(), monthlyNetInr.toString(), matchingSkills,
        applicationDeadline, applicationLink, applicationStatus, coverLetterUrlOrPath,
        driveFolderUrlOrPath,
    ).all { it.isNotBlank() }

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
            "Nature Faculty" to "https://www.nature.com/naturecareers/jobs/search?q=",
            "Science Faculty" to "https://jobs.sciencecareers.org/jobs/?keywords=",
            "EURAXESS PI" to "https://euraxess.ec.europa.eu/jobs/search?keywords=",
            "LinkedIn PI" to "https://www.linkedin.com/jobs/search/?keywords=",
            "X / Twitter PI" to "https://x.com/search?f=live&q=",
        )
    }
}
