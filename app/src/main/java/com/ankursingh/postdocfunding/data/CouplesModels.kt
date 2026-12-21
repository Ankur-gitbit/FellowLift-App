package com.ankursingh.postdocfunding.data

import kotlin.math.roundToInt

/**
 * Dual-career / Friends & Couples co-location matching models & smart scoring engine.
 * Computes optimal Lab A × Lab B pairings minimizing commute/separation distance
 * while maximizing combined net household savings (using real 1.38× shared living cost).
 */
data class CouplePartnerProfile(
    val label: String,
    val careerLevel: String, // "Postdoc" | "PhD" | "Masters" | "Faculty" | "Industry" | "Startups"
    val domainsText: String, // Comma-separated interests/domains
    val skillsText: String,  // Comma-separated skills/methods
) {
    fun domainTokens(): List<String> = domainsText.split(",", ";", "\n").map { it.trim().lowercase() }.filter { it.length >= 2 }
    fun skillTokens(): List<String> = skillsText.split(",", ";", "\n").map { it.trim().lowercase() }.filter { it.length >= 2 }
}

data class CouplesConfig(
    val partnerA: CouplePartnerProfile = CouplePartnerProfile(
        label = "Partner A",
        careerLevel = "Postdoc",
        domainsText = "Mechanobiology, DNA Nanotech, Cell Biology",
        skillsText = "Confocal Microscopy, BioAFM, Hydrogels",
    ),
    val partnerB: CouplePartnerProfile = CouplePartnerProfile(
        label = "Partner B",
        careerLevel = "PhD",
        domainsText = "Cancer Biology, Organoids, Biophysics",
        skillsText = "Cell Culture, qPCR, Imaging",
    ),
    val maxDistanceKm: Int = 60,        // 10..500 km filter
    val sameCityOnly: Boolean = false,
    val allowSameLab: Boolean = true,   // ON = allow same lab/PI, OFF = different labs/PIs only
    val incomeBiasPct: Int = 50,        // 0 = pure proximity, 100 = pure max net income gain
    val sortBy: String = "Joint Score", // "Joint Score" | "Net Savings" | "Shortest Distance" | "Lowest Tax"
)

data class CoupleMatchPair(
    val id: String,
    val labA: ResearchLab,
    val labB: ResearchLab,
    val countryCode: String,
    val countryName: String,
    val countryFlag: String,
    val distanceKm: Double,
    val sameCity: Boolean,
    val fitA: Int,
    val fitB: Int,
    val combinedGrossInrMo: Double,
    val combinedNetInrMo: Double,
    val sharedLivingInrMo: Double,
    val combinedSavingsInrMo: Double,
    val singleTotalLivingInrMo: Double, // What living apart (2× single) would cost!
    val coLivingBonusInrMo: Double,     // Extra monthly savings by living together!
    val taxPct: Double,
    val dependentVisaScore: Int,        // 0..100
    val dependentVisaNote: String,
    val jointScore: Int,                // 0..100
)

object CouplesMatcher {
    private val visaFriendliness: Map<String, Pair<Int, String>> = mapOf(
        "DEU" to (95 to "EU Blue Card / §18d partner gets immediate full work rights"),
        "SWE" to (95 to "Researcher permit partner receives full work permit"),
        "DNK" to (92 to "Accompanying family permit grants full labor market access"),
        "NLD" to (94 to "Highly skilled/researcher partner gets unrestricted work rights"),
        "GBR" to (90 to "Global Talent / Skilled Worker dependant can work freely"),
        "CAN" to (93 to "Partner Open Work Permit (SOWP) available on research permits"),
        "AUS" to (90 to "Dependent partners on research visas gain full work rights"),
        "CHE" to (88 to "B-permit partner generally allowed to work across Switzerland"),
        "BEL" to (89 to "Family reunification grants work authorization in EU/Belgium"),
        "NOR" to (90 to "Skilled/researcher partner receives unrestricted work permit"),
        "FRA" to (90 to "Talent Passport family visa includes automatic right to work"),
        "ESP" to (86 to "Dependent residence allows work authorization in Spain"),
        "ITA" to (82 to "Family permit convertible to work; slower processing times"),
        "USA" to (78 to "J-2 EAD allows partner work (2–5 mo wait); H-4 depends on I-140"),
        "SGP" to (82 to "EP Dependent Pass eligible for Letter of Consent / own EP"),
        "JPN" to (75 to "Dependent visa limits work to 28h/wk without separate permit"),
        "ISR" to (80 to "Partner visa varies by institute sponsorship; check HR early"),
        "HKG" to (86 to "Dependent visa on talent/academic schemes permits employment"),
        "IND" to (98 to "Citizenship/OCI — zero visa restriction for both partners"),
    )

    private fun typicalNetMonthlyInr(country: Country, level: String): Pair<Double, Double> {
        val baseGrossMo = when (level) {
            "Faculty" -> country.stats.avgGrossAnnualInr / 12.0 * 1.9
            "Industry" -> country.stats.avgGrossAnnualInr / 12.0 * 1.55
            "Startups" -> country.stats.avgGrossAnnualInr / 12.0 * 1.35
            "Postdoc" -> country.stats.avgGrossAnnualInr / 12.0
            "PhD" -> country.stats.avgGrossAnnualInr / 12.0 * 0.62
            "Masters" -> country.stats.avgGrossAnnualInr / 12.0 * 0.30
            else -> country.stats.avgGrossAnnualInr / 12.0 * 0.25
        }
        val taxMult = (1.0 - (country.typicalPostdocTaxPct / 100.0)).coerceIn(0.45, 0.98)
        return baseGrossMo to (baseGrossMo * taxMult)
    }

    private fun scoreLabFit(lab: ResearchLab, partner: CouplePartnerProfile): Int {
        val hay = "${lab.domains.joinToString(" ")} ${lab.skills.joinToString(" ")} ${lab.highlights} ${lab.name} ${lab.institution}".lowercase()
        val tokens = (partner.domainTokens() + partner.skillTokens()).distinct()
        if (tokens.isEmpty()) return 72
        var hits = 0
        tokens.forEach { t ->
            if (hay.contains(t) || t.split(" ").any { w -> w.length >= 4 && hay.contains(w) }) hits++
        }
        val ratio = hits.toDouble() / tokens.size.coerceAtMost(8).toDouble()
        return (50 + (ratio * 48.0).roundToInt()).coerceIn(45, 99)
    }

    fun findMatches(
        labs: List<ResearchLab>,
        countries: List<Country>,
        cfg: CouplesConfig,
        fxToInr: Map<String, Double>,
        limit: Int = 30,
    ): List<CoupleMatchPair> {
        val countryByCode = countries.associateBy { it.code }
        val results = mutableListOf<CoupleMatchPair>()

        for (i in labs.indices) {
            val a = labs[i]
            val ptA = LabGeoCoordinates.forLab(a)
            val country = countryByCode[a.countryCode] ?: continue
            val fx = fxToInr[country.currency] ?: country.fxToInr
            val fitA = scoreLabFit(a, cfg.partnerA)

            for (j in labs.indices) {
                val b = labs[j]
                if (b.countryCode != a.countryCode) continue
                val isSameLab = a.id == b.id || a.piName.equals(b.piName, ignoreCase = true)
                if (!cfg.allowSameLab && isSameLab) continue
                // Avoid exact reverse duplicates when both partners have identical labs in same country (keep a.id <= b.id unless A/B differ)
                if (i > j) continue

                val ptB = LabGeoCoordinates.forLab(b)
                val distKm = LabGeoCoordinates.haversineKm(ptA, ptB)
                val sameCity = distKm <= 15.0 || a.city.equals(b.city, ignoreCase = true)
                if (cfg.sameCityOnly && !sameCity) continue
                if (cfg.maxDistanceKm < 500 && distKm > cfg.maxDistanceKm) continue

                val fitB = scoreLabFit(b, cfg.partnerB)
                val (gA, nA) = typicalNetMonthlyInr(country, cfg.partnerA.careerLevel)
                val (gB, nB) = typicalNetMonthlyInr(country, cfg.partnerB.careerLevel)
                val singleLivingInr = country.avgLivingCostLocalMo * fx
                val sharedLivingInr = singleLivingInr * 1.38
                val apartLivingInr = singleLivingInr * 2.0
                val netSum = nA + nB
                val savings = netSum - sharedLivingInr
                val coLivingBonus = apartLivingInr - sharedLivingInr

                val distScore = when {
                    distKm <= 5.0 -> 100.0
                    distKm <= 15.0 -> 93.0
                    distKm <= 35.0 -> 82.0
                    distKm <= 75.0 -> 66.0
                    distKm <= 150.0 -> 48.0
                    else -> 25.0
                }
                val incomeScore = ((savings / 700_000.0) * 100.0).coerceIn(10.0, 100.0)
                val fitScore = (fitA + fitB) / 2.0
                val (visaScore, visaNote) = visaFriendliness[country.code] ?: (75 to "Verify dependent work permit rules")

                val incWeight = (cfg.incomeBiasPct.coerceIn(0, 100) / 100.0) * 0.48
                val proxWeight = (1.0 - (cfg.incomeBiasPct.coerceIn(0, 100) / 100.0)) * 0.48
                val joint = (distScore * proxWeight + incomeScore * incWeight + fitScore * 0.36 + visaScore * 0.16)
                    .roundToInt().coerceIn(0, 100)

                results.add(
                    CoupleMatchPair(
                        id = "${a.id}__${b.id}",
                        labA = a,
                        labB = b,
                        countryCode = country.code,
                        countryName = country.name,
                        countryFlag = country.flag,
                        distanceKm = distKm,
                        sameCity = sameCity,
                        fitA = fitA,
                        fitB = fitB,
                        combinedGrossInrMo = gA + gB,
                        combinedNetInrMo = netSum,
                        sharedLivingInrMo = sharedLivingInr,
                        combinedSavingsInrMo = savings,
                        singleTotalLivingInrMo = apartLivingInr,
                        coLivingBonusInrMo = coLivingBonus,
                        taxPct = country.typicalPostdocTaxPct,
                        dependentVisaScore = visaScore,
                        dependentVisaNote = visaNote,
                        jointScore = joint,
                    ),
                )
            }
        }

        val sorted = when (cfg.sortBy) {
            "Net Savings" -> results.sortedByDescending { it.combinedSavingsInrMo }
            "Shortest Distance" -> results.sortedBy { it.distanceKm }
            "Lowest Tax" -> results.sortedBy { it.taxPct }
            else -> results.sortedByDescending { it.jointScore }
        }
        return sorted.take(limit)
    }
}
