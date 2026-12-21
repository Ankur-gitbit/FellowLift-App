package com.ankursingh.postdocfunding.util

import com.ankursingh.postdocfunding.data.ComputedProgramFinancials
import com.ankursingh.postdocfunding.data.FundingProgram
import com.ankursingh.postdocfunding.data.ProgramTrackerRecord
import java.text.DecimalFormat
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import kotlin.math.abs

object Formatters {
    private val commaFmt = DecimalFormat("#,##0")
    private val oneDecFmt = DecimalFormat("#,##0.0")
    private val twoDecFmt = DecimalFormat("#,##0.00")
    private val shortDateFmt = DateTimeFormatter.ofPattern("d MMM yy")
    private val monthYearFmt = DateTimeFormatter.ofPattern("MMM ''yy")
    private val backupStampFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss")

    /** Safe filename timestamp including both date and time, e.g. 2026-12-22_03-25-40 */
    fun backupFileTimestamp(): String = LocalDateTime.now().format(backupStampFmt)

    fun currencySymbolFor(code: String): String = when (code) {
        "INR" -> "₹"
        "USD" -> "$"
        "EUR" -> "€"
        "GBP" -> "£"
        "CHF" -> "CHF "
        "SGD" -> "S$"
        "JPY" -> "¥"
        "CAD" -> "C$"
        "AUD" -> "A$"
        "HKD" -> "HK$"
        "ILS" -> "₪"
        "SEK", "DKK", "NOK" -> "kr "
        else -> "$code "
    }

    /** Formats an INR amount converted into the user's chosen Secondary Currency! */
    fun formatInChosenCurrency(inrValue: Double, targetCurrency: String, fxToInr: Map<String, Double>): String {
        if (targetCurrency == "INR") return formatInrLakhs(inrValue)
        val rate = fxToInr[targetCurrency] ?: 1.0
        val converted = inrValue / rate
        return formatLocal(currencySymbolFor(targetCurrency), converted)
    }

    fun formatLocal(symbol: String, value: Double): String {
        val prefix = if (value < 0) "-" else ""
        return "$prefix$symbol${commaFmt.format(abs(value))}"
    }

    fun formatInrLakhs(value: Double): String {
        val sign = if (value < 0) "-" else ""
        val absVal = abs(value)
        return when {
            absVal >= 10_000_000 -> "${sign}₹${twoDecFmt.format(absVal / 10_000_000)} Cr"
            absVal >= 100_000 -> "${sign}₹${twoDecFmt.format(absVal / 100_000)} L"
            absVal >= 1_000 -> "${sign}₹${oneDecFmt.format(absVal / 1_000)}k"
            else -> "${sign}₹${commaFmt.format(absVal)}"
        }
    }

    fun formatInrExact(value: Double): String {
        val sign = if (value < 0) "-" else ""
        return "${sign}₹${commaFmt.format(abs(value))}"
    }

    fun formatShortDate(iso: String?): String {
        if (iso.isNullOrBlank()) return "TBD"
        return try {
            LocalDate.parse(iso).format(shortDateFmt)
        } catch (_: Exception) {
            iso
        }
    }

    fun formatMonthYear(date: LocalDate): String = date.format(monthYearFmt)

    fun daysFromToday(iso: String?, refDate: LocalDate = LocalDate.of(2026, 12, 21)): Long? {
        if (iso.isNullOrBlank()) return null
        return try {
            ChronoUnit.DAYS.between(refDate, LocalDate.parse(iso))
        } catch (_: Exception) {
            null
        }
    }

    fun countdownBadge(days: Int?): String = when {
        days == null -> "Rolling"
        days < 0 -> "${abs(days)}d ago"
        days == 0 -> "TODAY"
        days <= 45 -> "${days}d left!"
        else -> "${days}d left"
    }

    fun buildCsv(
        programs: List<FundingProgram>,
        compute: (FundingProgram) -> ComputedProgramFinancials,
        tracker: (String) -> ProgramTrackerRecord,
    ): String {
        val sb = StringBuilder()
        sb.appendLine(
            "Country,Program,Funder,Category,FitScore,Status,EligibilityIndian,Priority," +
                "Currency,GrossAnnualLocal,GrossAnnualINR,EffectiveTaxPct,NetMonthlyLocal,NetMonthlyINR," +
                "PPP_EquivIndiaINR_Mo,PPP_PriceRatioVsIndia,LivingCostINR_Mo,EstSavingsINR_Mo," +
                "ResearchGrantAnnualINR,DurationMonths,Portable,OpenDate,EoIDate,DeadlineDate,ResultDate,StartDate," +
                "Bookmarked,AppStage,MatchedLabs,URL",
        )
        programs.forEach { p ->
            val f = compute(p)
            val t = tracker(p.id)
            fun esc(s: String) = "\"${s.replace("\"", "\"\"")}\""
            sb.appendLine(
                listOf(
                    esc(p.countryName),
                    esc(p.name),
                    esc(p.funder),
                    esc(p.category),
                    p.fitScore.toString(),
                    esc(p.status),
                    esc(p.eligibilityIndian),
                    esc(p.priority),
                    p.currency,
                    p.grossAnnualLocal.toLong().toString(),
                    f.grossAnnualInr.toLong().toString(),
                    p.effectiveTaxPct.toString(),
                    f.netMonthlyLocal.toLong().toString(),
                    f.netMonthlyInr.toLong().toString(),
                    f.pppEquivIndiaInrMo.toLong().toString(),
                    f.pppPriceRatioVsIndia.toString(),
                    f.livingCostInrMo.toLong().toString(),
                    f.savingsMonthlyInr.toLong().toString(),
                    f.researchGrantAnnualInr.toLong().toString(),
                    p.durationMonths.toString(),
                    if (p.portable) "Yes" else "No",
                    p.openDate ?: "",
                    p.eoiDate ?: "",
                    p.deadlineDate ?: "",
                    p.resultDate ?: "",
                    p.startDate ?: "",
                    if (t.bookmarked) "Yes" else "No",
                    esc(t.stage.label),
                    esc(p.matchedLabs),
                    esc(p.url),
                ).joinToString(","),
            )
        }
        return sb.toString()
    }
}
