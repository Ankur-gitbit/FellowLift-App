package com.ankursingh.postdocfunding.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

object FundingRepository {
    fun loadDataset(context: Context): FundingDataset {
        val raw = context.assets.open("funding_data.json").bufferedReader().use { it.readText() }
        val root = JSONObject(raw)

        val metaObj = root.getJSONObject("meta")
        val meta = AppMeta(
            appTitle = metaObj.getString("appTitle"),
            profileOwner = metaObj.getString("profileOwner"),
            profileSummary = metaObj.getString("profileSummary"),
            citizenship = metaObj.getString("citizenship"),
            referenceDate = metaObj.getString("referenceDate"),
            indiaPppFactor = metaObj.getDouble("indiaPppFactorLcuPerIntlUsd"),
            dataVersion = metaObj.getString("dataVersion"),
            pppFormula = metaObj.getString("pppFormula"),
            sources = metaObj.getJSONArray("sources").toStringList(),
        )

        val fxObj = root.getJSONObject("fxToInr")
        val fxMap = mutableMapOf<String, Double>()
        fxObj.keys().forEach { key -> fxMap[key] = fxObj.getDouble(key) }

        val countriesArr = root.getJSONArray("countries")
        val countries = (0 until countriesArr.length()).map { i ->
            val obj = countriesArr.getJSONObject(i)
            val s = obj.getJSONObject("stats")
            Country(
                code = obj.getString("code"),
                name = obj.getString("name"),
                shortName = obj.getString("shortName"),
                flag = obj.getString("flag"),
                region = obj.getString("region"),
                tier = obj.getString("tier"),
                currency = obj.getString("currency"),
                currencySymbol = obj.getString("currencySymbol"),
                fxToInr = obj.getDouble("fxToInr"),
                pppLcuPerIntl = obj.getDouble("pppLcuPerIntl"),
                avgLivingCostLocalMo = obj.getDouble("avgLivingCostLocalMo"),
                hubCity = obj.getString("hubCity"),
                pastAppsCount = obj.getInt("pastAppsCount"),
                prospectiveLabsCount = obj.getInt("prospectiveLabsCount"),
                ecosystemScore = obj.getInt("ecosystemScore"),
                microscopyStrength = obj.getString("microscopyStrength"),
                domainStrengths = obj.getJSONArray("domainStrengths").toStringList(),
                visaPathway = obj.getString("visaPathway"),
                typicalPostdocTaxPct = obj.getDouble("typicalPostdocTaxPct"),
                keyInstitutes = obj.getJSONArray("keyInstitutes").toStringList(),
                strategicNote = obj.getString("strategicNote"),
                stats = CountryStats(
                    totalPrograms = s.getInt("totalPrograms"),
                    eligiblePrograms = s.getInt("eligiblePrograms"),
                    avgGrossAnnualInr = s.getDouble("avgGrossAnnualInr"),
                    avgNetMonthlyLocal = s.getDouble("avgNetMonthlyLocal"),
                    avgNetMonthlyInr = s.getDouble("avgNetMonthlyInr"),
                    avgPppEquivIndiaInrMo = s.getDouble("avgPppEquivIndiaInrMo"),
                    avgSavingsMonthlyInr = s.getDouble("avgSavingsMonthlyInr"),
                    avgFitScore = s.getDouble("avgFitScore"),
                    pppPriceRatioVsIndia = s.getDouble("pppPriceRatioVsIndia"),
                    nextDeadlineName = s.getString("nextDeadlineName"),
                    nextDeadlineDate = s.optStringOrNull("nextDeadlineDate"),
                    nextDeadlineDays = if (s.isNull("nextDeadlineDays")) null else s.getInt("nextDeadlineDays"),
                ),
            )
        }

        val programsArr = root.getJSONArray("programs")
        val programs = (0 until programsArr.length()).map { i ->
            val obj = programsArr.getJSONObject(i)
            FundingProgram(
                id = obj.getString("id"),
                countryCode = obj.getString("countryCode"),
                countryName = obj.getString("countryName"),
                name = obj.getString("name"),
                funder = obj.getString("funder"),
                category = obj.getString("category"),
                currency = obj.getString("currency"),
                currencySymbol = obj.getString("currencySymbol"),
                grossBasis = obj.optString("grossBasis", "Employee Gross Salary / Stipend"),
                grossAnnualLocal = obj.getDouble("grossAnnualLocal"),
                grossMonthlyLocal = obj.getDouble("grossMonthlyLocal"),
                grossAnnualInr = obj.getDouble("grossAnnualInr"),
                netMonthlyLocal = obj.getDouble("netMonthlyLocal"),
                netAnnualLocal = obj.getDouble("netAnnualLocal"),
                netMonthlyInr = obj.getDouble("netMonthlyInr"),
                netAnnualInr = obj.getDouble("netAnnualInr"),
                effectiveTaxPct = obj.getDouble("effectiveTaxPct"),
                taxNote = obj.getString("taxNote"),
                avgLivingCostLocalMo = obj.getDouble("avgLivingCostLocalMo"),
                avgLivingCostInrMo = obj.getDouble("avgLivingCostInrMo"),
                estSavingsMonthlyLocal = obj.getDouble("estSavingsMonthlyLocal"),
                estSavingsMonthlyInr = obj.getDouble("estSavingsMonthlyInr"),
                pppLcuPerIntl = obj.getDouble("pppLcuPerIntl"),
                pppPriceRatioVsIndia = obj.getDouble("pppPriceRatioVsIndia"),
                pppEquivIndiaInrMo = obj.getDouble("pppEquivIndiaInrMo"),
                researchGrantAnnualLocal = obj.getDouble("researchGrantAnnualLocal"),
                researchGrantAnnualInr = obj.getDouble("researchGrantAnnualInr"),
                relocationAllowanceLocal = obj.getDouble("relocationAllowanceLocal"),
                familyAllowanceMonthlyLocal = obj.getDouble("familyAllowanceMonthlyLocal"),
                durationMonths = obj.getInt("durationMonths"),
                status = obj.getString("status"),
                openDate = obj.optStringOrNull("openDate"),
                eoiDate = obj.optStringOrNull("eoiDate"),
                deadlineDate = obj.optStringOrNull("deadlineDate"),
                interviewDate = obj.optStringOrNull("interviewDate"),
                resultDate = obj.optStringOrNull("resultDate"),
                startDate = obj.optStringOrNull("startDate"),
                daysToDeadline = if (obj.isNull("daysToDeadline")) null else obj.getInt("daysToDeadline"),
                cycleNote = obj.getString("cycleNote"),
                eligibilityIndian = obj.getString("eligibilityIndian"),
                eligibilityNote = obj.getString("eligibilityNote"),
                fitScore = obj.getInt("fitScore"),
                fitReasons = obj.getString("fitReasons"),
                portable = obj.getBoolean("portable"),
                degreeLevel = obj.optString("degreeLevel", "Postdoc"),
                isCustom = obj.optBoolean("isCustom", false),
                sourceOrigin = obj.optString("sourceOrigin", "Curated"),
                discoveredDate = obj.optString("discoveredDate", "").ifBlank { meta.referenceDate },
                incorporatedDate = obj.optString("incorporatedDate", "").ifBlank { meta.referenceDate },
                domainTags = obj.getJSONArray("domainTags").toStringList(),
                url = obj.getString("url"),
                matchedLabs = obj.getString("matchedLabs"),
                priority = obj.getString("priority"),
                notes = obj.getString("notes"),
            )
        }

        val exclArr = root.getJSONArray("excludedWatchlist")
        val excluded = (0 until exclArr.length()).map { i ->
            val obj = exclArr.getJSONObject(i)
            ExcludedCountry(
                country = obj.getString("country"),
                reason = obj.getString("reason"),
            )
        }

        return FundingDataset(
            meta = meta,
            fxToInr = fxMap,
            countries = countries,
            programs = programs,
            excludedWatchlist = excluded,
        )
    }

    private fun JSONArray.toStringList(): List<String> =
        (0 until length()).map { getString(it) }

    private fun JSONObject.optStringOrNull(key: String): String? =
        if (isNull(key)) null else optString(key).takeIf { it.isNotBlank() && it != "null" }
}
