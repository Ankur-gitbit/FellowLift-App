package com.ankursingh.postdocfunding.data

/**
 * Unified comparison item allowing side-by-side evaluation of 2–10
 * Funding/Fellowship Programs AND/OR Open Job Positions (Academia, Faculty, Industry, Startups).
 */
data class CompareItem(
    val key: String,            // "prog_<id>" or "pos_<id>"
    val kind: String,           // "Fellowship" | "Position"
    val title: String,
    val subtitle: String,       // Funder or PI/Lab
    val location: String,
    val levelLabel: String,     // "Postdoc", "PhD", "Faculty", "Industry", "Startups", etc.
    val sector: String,         // "Academia", "Pharma", "Biotech", "Startup"
    val currency: String,
    val currencySymbol: String,
    val grossAnnualLocal: Double,
    val grossAnnualInr: Double,
    val taxPct: Double,
    val netMonthlyLocal: Double,
    val netMonthlyInr: Double,
    val pppEquivInrMo: Double?, // Null if position doesn't have country PPP mapping
    val savingsMonthlyInr: Double?,
    val grantOrBonusNote: String,
    val durationOrType: String,
    val matchScore: Int,
    val deadline: String,
    val statusOrStage: String,
    val eligibilityOrVisa: String,
    val portableOrReloc: String,
    val skillsOrDomains: String,
    val docsReadyLabel: String,
    val url: String,
    val discoveredDate: String = "",
    val incorporatedDate: String = "",
) {
    companion object {
        const val MIN_COMPARE = 2
        const val MAX_COMPARE = 10

        fun fromProgram(
            p: FundingProgram,
            fin: ComputedProgramFinancials,
            tr: ProgramTrackerRecord,
            docsReady: String,
        ): CompareItem = CompareItem(
            key = "prog_${p.id}",
            kind = "Fellowship",
            title = p.name,
            subtitle = p.funder,
            location = p.countryName,
            levelLabel = p.degreeLevel,
            sector = "Academia",
            currency = p.currency,
            currencySymbol = p.currencySymbol,
            grossAnnualLocal = p.grossAnnualLocal,
            grossAnnualInr = fin.grossAnnualInr,
            taxPct = p.effectiveTaxPct,
            netMonthlyLocal = fin.netMonthlyLocal,
            netMonthlyInr = fin.netMonthlyInr,
            pppEquivInrMo = fin.pppEquivIndiaInrMo,
            savingsMonthlyInr = fin.savingsMonthlyInr,
            grantOrBonusNote = if (fin.researchGrantAnnualInr > 0) "Grant/yr: ₹${"%.1f".format(fin.researchGrantAnnualInr / 100_000.0)}L" else "Standard host support",
            durationOrType = "${p.durationMonths} mo",
            matchScore = p.fitScore,
            deadline = p.deadlineDate ?: "Rolling",
            statusOrStage = "${p.status} • ${tr.stage.label}",
            eligibilityOrVisa = p.eligibilityIndian,
            portableOrReloc = if (p.portable) "Portable Global" else "Host-bound",
            skillsOrDomains = p.domainTags.joinToString(", ").ifBlank { p.category },
            docsReadyLabel = docsReady,
            url = p.url,
            discoveredDate = p.discoveredDate.ifBlank { "Curated" },
            incorporatedDate = p.incorporatedDate.ifBlank { p.discoveredDate.ifBlank { "Curated" } },
        )

        fun fromPosition(
            pos: TrackedPosition,
            matchScore: Int,
            docsReady: String,
            fxToInr: Double,
        ): CompareItem = CompareItem(
            key = "pos_${pos.id}",
            kind = "Position",
            title = pos.positionTitle,
            subtitle = "${pos.piOrLab} • ${pos.institution}",
            location = pos.location,
            levelLabel = pos.level,
            sector = pos.sectorLabel(),
            currency = pos.currency,
            currencySymbol = pos.currencySymbol,
            grossAnnualLocal = pos.grossAnnualLocal,
            grossAnnualInr = pos.grossAnnualLocal * fxToInr,
            taxPct = pos.taxDeductionPct,
            netMonthlyLocal = pos.monthlyNetLocal,
            netMonthlyInr = pos.monthlyNetInr,
            pppEquivInrMo = null,
            savingsMonthlyInr = null,
            grantOrBonusNote = pos.statedGrossSalary,
            durationOrType = pos.sourcePlatform,
            matchScore = matchScore,
            deadline = pos.applicationDeadline,
            statusOrStage = pos.applicationStatus,
            eligibilityOrVisa = "Verify on listing",
            portableOrReloc = pos.country,
            skillsOrDomains = pos.matchingSkills.ifBlank { pos.researchDomain },
            docsReadyLabel = docsReady,
            url = pos.applicationLink,
            discoveredDate = pos.dateDiscovered,
            incorporatedDate = pos.dateIncorporated.ifBlank { pos.dateDiscovered },
        )
    }
}
