package com.ankursingh.postdocfunding.data

data class AppMeta(
    val appTitle: String,
    val profileOwner: String,
    val profileSummary: String,
    val citizenship: String,
    val referenceDate: String,
    val indiaPppFactor: Double,
    val dataVersion: String,
    val pppFormula: String,
    val sources: List<String>,
)

data class CountryStats(
    val totalPrograms: Int,
    val eligiblePrograms: Int,
    val avgGrossAnnualInr: Double,
    val avgNetMonthlyLocal: Double,
    val avgNetMonthlyInr: Double,
    val avgPppEquivIndiaInrMo: Double,
    val avgSavingsMonthlyInr: Double,
    val avgFitScore: Double,
    val pppPriceRatioVsIndia: Double,
    val nextDeadlineName: String,
    val nextDeadlineDate: String?,
    val nextDeadlineDays: Int?,
)

data class Country(
    val code: String,
    val name: String,
    val shortName: String,
    val flag: String,
    val region: String,
    val tier: String,
    val currency: String,
    val currencySymbol: String,
    val fxToInr: Double,
    val pppLcuPerIntl: Double,
    val avgLivingCostLocalMo: Double,
    val hubCity: String,
    val pastAppsCount: Int,
    val prospectiveLabsCount: Int,
    val ecosystemScore: Int,
    val microscopyStrength: String,
    val domainStrengths: List<String>,
    val visaPathway: String,
    val typicalPostdocTaxPct: Double,
    val keyInstitutes: List<String>,
    val strategicNote: String,
    val stats: CountryStats,
)

data class FundingProgram(
    val id: String,
    val countryCode: String,
    val countryName: String,
    val name: String,
    val funder: String,
    val category: String,
    val currency: String,
    val currencySymbol: String,
    val grossBasis: String,
    val grossAnnualLocal: Double,
    val grossMonthlyLocal: Double,
    val grossAnnualInr: Double,
    val netMonthlyLocal: Double,
    val netAnnualLocal: Double,
    val netMonthlyInr: Double,
    val netAnnualInr: Double,
    val effectiveTaxPct: Double,
    val taxNote: String,
    val avgLivingCostLocalMo: Double,
    val avgLivingCostInrMo: Double,
    val estSavingsMonthlyLocal: Double,
    val estSavingsMonthlyInr: Double,
    val pppLcuPerIntl: Double,
    val pppPriceRatioVsIndia: Double,
    val pppEquivIndiaInrMo: Double,
    val researchGrantAnnualLocal: Double,
    val researchGrantAnnualInr: Double,
    val relocationAllowanceLocal: Double,
    val familyAllowanceMonthlyLocal: Double,
    val durationMonths: Int,
    val status: String,
    val openDate: String?,
    val eoiDate: String?,
    val deadlineDate: String?,
    val interviewDate: String?,
    val resultDate: String?,
    val startDate: String?,
    val daysToDeadline: Int?,
    val cycleNote: String,
    val eligibilityIndian: String,
    val eligibilityNote: String,
    val fitScore: Int,
    val fitReasons: String,
    val portable: Boolean,
    val degreeLevel: String = "Postdoc", // "Postdoc" | "PhD"
    val isCustom: Boolean = false,
    val sourceOrigin: String = "Curated",
    val discoveredDate: String = "",
    val incorporatedDate: String = "",
    val domainTags: List<String>,
    val url: String,
    val matchedLabs: String,
    val priority: String,
    val notes: String,
)

data class ExcludedCountry(
    val country: String,
    val reason: String,
)

data class FundingDataset(
    val meta: AppMeta,
    val fxToInr: Map<String, Double>,
    val countries: List<Country>,
    val programs: List<FundingProgram>,
    val excludedWatchlist: List<ExcludedCountry>,
)

/** Computed program financials respecting user's live FX / Household / Living-cost overrides */
data class ComputedProgramFinancials(
    val fxToInr: Double,
    val grossAnnualInr: Double,
    val netMonthlyLocal: Double,
    val netMonthlyInr: Double,
    val livingCostLocalMo: Double,
    val livingCostInrMo: Double,
    val savingsMonthlyLocal: Double,
    val savingsMonthlyInr: Double,
    val pppEquivIndiaInrMo: Double,
    val pppPriceRatioVsIndia: Double,
    val researchGrantAnnualInr: Double,
    val familyBonusLocalMo: Double,
)

enum class HouseholdMode(val label: String, val livingMultiplier: Double, val includesFamilyAllowance: Boolean) {
    SINGLE("Single Postdoc", 1.0, false),
    WITH_PARTNER("With Partner", 1.38, true),
}

enum class ApplicationStage(val label: String) {
    NOT_STARTED("Not Started"),
    CONTACTING_HOST("Contacting Host"),
    DRAFTING("Drafting Proposal"),
    SUBMITTED("Submitted"),
    INTERVIEW("Interview"),
    AWARDED("Awarded"),
}

enum class SortColumn(val header: String) {
    PROGRAM("Program"),
    FIT("Fit %"),
    STATUS("Status"),
    GROSS_INR("Gross/yr (INR)"),
    NET_LOCAL("Net/mo (Local)"),
    NET_INR("Net/mo (INR)"),
    PPP_INR("PPP India/mo"),
    SAVINGS_INR("Savings/mo"),
    TAX("Tax %"),
    RESEARCH_GRANT("Research/yr"),
    DURATION("Duration"),
    ELIGIBILITY("Indian Elig."),
    DEADLINE("Deadline"),
    PRIORITY("Priority"),
}

data class TableFilterState(
    val searchQuery: String = "",
    val statuses: Set<String> = emptySet(),
    val categories: Set<String> = emptySet(),
    val eligibilities: Set<String> = emptySet(),
    val priorities: Set<String> = emptySet(),
    val domains: Set<String> = emptySet(),
    val portableOnly: Boolean = false,
    val bookmarkedOnly: Boolean = false,
    val minFitScore: Int = 0,
    val minNetInrMo: Double = 0.0,
    val maxTaxPct: Double = 100.0,
    val sortColumn: SortColumn = SortColumn.DEADLINE,
    val sortAscending: Boolean = true,
) {
    val activeFilterCount: Int
        get() = listOf(
            searchQuery.isNotBlank(),
            statuses.isNotEmpty(),
            categories.isNotEmpty(),
            eligibilities.isNotEmpty(),
            priorities.isNotEmpty(),
            domains.isNotEmpty(),
            portableOnly,
            bookmarkedOnly,
            minFitScore > 0,
            minNetInrMo > 0.0,
            maxTaxPct < 100.0,
        ).count { it }
}

enum class DegreeFilter(val label: String) {
    ALL("PhD & Postdoc"),
    POSTDOC("Postdoc Only"),
    PHD("PhD Only"),
}

enum class ExperienceLevel(val label: String, val shortLabel: String) {
    UNDERGRAD_MSC("BSc / MSc Graduate (seeking PhD)", "BSc / MSc"),
    PHD_STUDENT("PhD Student (mid/final stage)", "PhD Student"),
    RECENT_PHD_0_2("Finishing / Recent PhD (0–2 yrs)", "PhD 0–2 yr"),
    POSTDOC_2_5("Experienced Postdoc (2–5 yrs)", "Postdoc 2–5 yr"),
    SENIOR_5_PLUS("Senior Researcher (5+ yrs)", "Senior 5+ yr"),
}

data class ProgramRecommendation(
    val program: FundingProgram,
    val score: Int,
    val reasons: List<String>,
)

data class ConnectedHandles(
    val orcid: String = "",
    val googleScholarId: String = "",
    val linkedinHandle: String = "",
    val xHandle: String = "",
    val instagramHandle: String = "",
    val blueskyHandle: String = "",
    val githubHandle: String = "",
    val personalWebsite: String = "",
    val lastSyncedAt: String = "",
    val scholarWorksCount: Int = 0,
    val scholarCitations: Int = 0,
    val scholarHIndex: Int = 0,
) {
    /** Lists every active / connected handle for live badge display! */
    fun activeHandleBadges(): List<String> = buildList {
        if (orcid.isNotBlank()) add("ORCID")
        if (googleScholarId.isNotBlank()) add("Scholar")
        if (blueskyHandle.isNotBlank()) add("Bluesky")
        if (linkedinHandle.isNotBlank()) add("LinkedIn")
        if (xHandle.isNotBlank()) add("X")
        if (instagramHandle.isNotBlank()) add("Instagram")
        if (githubHandle.isNotBlank() || personalWebsite.isNotBlank()) add("Web/GitHub")
    }
}

data class ResearchLab(
    val id: String,
    val name: String,
    val piName: String,
    val institution: String,
    val city: String,
    val countryCode: String,
    val email: String,
    val websiteUrl: String,
    val domains: List<String>,
    val skills: List<String>,
    val openStatus: String,
    val highlights: String,
)

data class LabMatchResult(
    val lab: ResearchLab,
    val score: Int,
    val reasons: List<String>,
)

enum class ThemeMode(val label: String) {
    DARK("Dark"),
    LIGHT("Light"),
    SYSTEM("System"),
}

enum class AppLanguage(val code: String, val label: String) {
    EN("en", "English"),
    HI("hi", "हिन्दी"),
    DE("de", "Deutsch"),
    FR("fr", "Français"),
    ES("es", "Español"),
}

data class DisplaySettings(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val fontScale: Float = 1.0f,
    val language: AppLanguage = AppLanguage.EN,
    val customLanguageCode: String? = null,
    val secondaryCurrency: String = "INR",
)

data class FxHistoryEntry(
    val timestamp: String,
    val source: String,
    val ratesToInr: Map<String, Double>,
)

data class UserProfile(
    val id: String,
    val name: String,
    val email: String = "",
    val degreeTarget: DegreeFilter = DegreeFilter.POSTDOC,
    val citizenship: String = "India",
    val cvFileName: String = "",
    val cvSnippet: String = "",
    val interests: List<String> = emptyList(),
    val keywords: List<String> = emptyList(),
    val skills: List<String> = emptyList(),
    val experienceLevel: ExperienceLevel = ExperienceLevel.RECENT_PHD_0_2,
    val publicationsCount: Int = 0,
    val preferredRegions: List<String> = emptyList(),
    val goals: List<String> = emptyList(),
    val customInterestNote: String = "",
    val handles: ConnectedHandles = ConnectedHandles(),
    val isDefault: Boolean = false,
)

data class DiscoveredOpportunity(
    val id: String,
    val title: String,
    val sourceName: String,
    val sourceType: String, // "Open Access API" | "Social (Public)" | "RSS Feed"
    val summary: String,
    val url: String,
    val publishedDate: String = "",
    val matchedKeywords: List<String> = emptyList(),
)

data class ScanSourceStatus(
    val sourceName: String,
    val category: String,
    val status: String, // "OK" | "Blocked / Auth Required" | "Error" | "Manual Search"
    val detail: String,
    val itemCount: Int = 0,
)

data class ProgramTrackerRecord(
    val bookmarked: Boolean = false,
    val stage: ApplicationStage = ApplicationStage.NOT_STARTED,
    val personalNote: String = "",
    val completedSteps: Set<String> = emptySet(),
    val readyDocuments: Set<String> = emptySet(),
) {
    fun hasProgress(): Boolean = bookmarked || stage != ApplicationStage.NOT_STARTED ||
        personalNote.isNotBlank() || completedSteps.isNotEmpty() || readyDocuments.isNotEmpty()
}
