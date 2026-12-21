package com.ankursingh.postdocfunding.data

import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

/**
 * Automated storage schedule configuration:
 * - Weekly CSV archive update on device storage
 * - Daily 12:00 AM IST (Asia/Kolkata) Excel (.xlsx) workbook update
 */
data class StorageScheduleConfig(
    val csvWeeklyEnabled: Boolean = true,
    val lastCsvUpdateEpochMs: Long = 0L,
    val lastCsvTimestamp: String = "Never",
    val lastCsvRowCount: Int = 0,
    val lastCsvFilePath: String = "",
    val lastCsvSizeBytes: Long = 0L,
    val excelDailyIstEnabled: Boolean = true,
    val lastExcelUpdateEpochMs: Long = 0L,
    val lastExcelTimestampIst: String = "Never",
    val lastExcelIstDateKey: String = "", // yyyy-MM-dd in Asia/Kolkata
    val lastExcelRowCount: Int = 0,
    val lastExcelFilePath: String = "",
    val lastExcelSizeBytes: Long = 0L,
) {
    fun isWeeklyCsvStale(nowMs: Long = System.currentTimeMillis()): Boolean {
        if (!csvWeeklyEnabled) return false
        if (lastCsvUpdateEpochMs <= 0L) return true
        val weekMs = 7L * 24L * 60L * 60L * 1000L
        return (nowMs - lastCsvUpdateEpochMs) >= weekMs
    }

    fun isDailyIstExcelStale(nowMs: Long = System.currentTimeMillis()): Boolean {
        if (!excelDailyIstEnabled) return false
        val todayIst = ZonedDateTime.ofInstant(Instant.ofEpochMilli(nowMs), IST_ZONE)
            .toLocalDate()
            .toString()
        return lastExcelIstDateKey != todayIst
    }

    fun nextMidnightIstLabel(nowMs: Long = System.currentTimeMillis()): String {
        val next = nextMidnightIst(nowMs)
        return next.format(DateTimeFormatter.ofPattern("d MMM yyyy, hh:mm a 'IST'"))
    }

    companion object {
        val IST_ZONE: ZoneId = ZoneId.of("Asia/Kolkata")
        const val WEEKLY_CSV_MS: Long = 7L * 24L * 60L * 60L * 1000L

        fun nowIstDateKey(nowMs: Long = System.currentTimeMillis()): String =
            ZonedDateTime.ofInstant(Instant.ofEpochMilli(nowMs), IST_ZONE).toLocalDate().toString()

        fun nowIstFormatted(nowMs: Long = System.currentTimeMillis()): String =
            ZonedDateTime.ofInstant(Instant.ofEpochMilli(nowMs), IST_ZONE)
                .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm 'IST'"))

        fun nextMidnightIst(nowMs: Long = System.currentTimeMillis()): ZonedDateTime {
            val nowIst = ZonedDateTime.ofInstant(Instant.ofEpochMilli(nowMs), IST_ZONE)
            return nowIst.toLocalDate().plusDays(1).atStartOfDay(IST_ZONE)
        }
    }
}

/**
 * Reshufflable datasheet columns covering both Funding Programs and Tracked Positions.
 */
enum class DatasheetColumn(val id: String, val label: String, val widthDp: Int) {
    TITLE("title", "Title / Program", 200),
    KIND("kind", "Type", 84),
    INSTITUTION("institution", "Funder / Institution", 155),
    LOCATION("location", "Location", 125),
    SALARY_INR("salary_inr", "Net/mo (INR)", 118),
    GROSS_ANNUAL_INR("gross_annual_inr", "Gross/yr (INR)", 116),
    SALARY_LOCAL("salary_local", "Net/mo (Local)", 114),
    TAX_PCT("tax_pct", "Tax %", 74),
    DEADLINE("deadline", "Deadline", 108),
    STATUS("status", "Status / Stage", 126),
    MATCH_PCT("match_pct", "Fit / Match %", 86),
    DISCOVERED_DATE("discovered", "Date Discovered", 112),
    INCORPORATED_DATE("incorporated", "Date Incorporated", 118),
    SOURCE("source", "Level / Source", 118);

    companion object {
        fun defaultOrder(): List<String> = entries.map { it.id }

        fun orderedFrom(saved: List<String>): List<DatasheetColumn> {
            val byId = entries.associateBy { it.id }
            val result = mutableListOf<DatasheetColumn>()
            saved.forEach { id -> byId[id]?.let { if (it !in result) result.add(it) } }
            entries.forEach { if (it !in result) result.add(it) }
            return result
        }
    }
}

/**
 * Unified row inside the interactive reshufflable Datasheet & color-coded CSV/Excel exports.
 */
data class DatasheetRow(
    val rowKey: String,          // "prog_<id>" or "pos_<id>"
    val kind: String,            // "Fellowship" | "Position"
    val title: String,
    val institution: String,
    val location: String,
    val netMonthlyInr: Double,
    val grossAnnualInr: Double,
    val netMonthlyLocalFormatted: String,
    val taxPct: Double,
    val deadline: String,
    val status: String,
    val matchPct: Int,
    val discoveredDate: String,
    val incorporatedDate: String,
    val sourceOrLevel: String,
    val isOutdated: Boolean,
    val isUpcoming: Boolean,
    val url: String,
) {
    fun valueFor(col: DatasheetColumn): String = when (col) {
        DatasheetColumn.TITLE -> title
        DatasheetColumn.KIND -> kind
        DatasheetColumn.INSTITUTION -> institution
        DatasheetColumn.LOCATION -> location
        DatasheetColumn.SALARY_INR -> if (netMonthlyInr > 0) "₹${"%.2f".format(netMonthlyInr / 100_000.0)} L/mo" else "TBD"
        DatasheetColumn.GROSS_ANNUAL_INR -> if (grossAnnualInr > 0) "₹${"%.2f".format(grossAnnualInr / 100_000.0)} L/yr" else "TBD"
        DatasheetColumn.SALARY_LOCAL -> netMonthlyLocalFormatted
        DatasheetColumn.TAX_PCT -> "${"%.1f".format(taxPct)}%"
        DatasheetColumn.DEADLINE -> deadline
        DatasheetColumn.STATUS -> status
        DatasheetColumn.MATCH_PCT -> "$matchPct%"
        DatasheetColumn.DISCOVERED_DATE -> discoveredDate
        DatasheetColumn.INCORPORATED_DATE -> incorporatedDate
        DatasheetColumn.SOURCE -> sourceOrLevel
    }
}

data class DatasheetLayoutPrefs(
    val columnOrder: List<String> = DatasheetColumn.defaultOrder(),
    val rowOrder: List<String> = emptyList(),
)

enum class ExportArtifactType(
    val id: String,
    val label: String,
    val extension: String,
    val mimeType: String,
    val description: String,
) {
    FULL_XLSX(
        "full_xlsx",
        "Full Color-Coded Excel Workbook",
        "xlsx",
        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
        "4 sheets: Master Datasheet, Positions A–R+S, Short Compare, Extended Compare (Red=Outdated, Black=Upcoming, Green→Yellow→Red salaries)",
    ),
    MASTER_CSV(
        "master_csv",
        "Master Datasheet CSV",
        "csv",
        "text/csv",
        "All Fellowships + Positions in your custom column/row order with Discovered & Incorporated dates",
    ),
    COMPARE_SHORT_CSV(
        "cmp_short_csv",
        "Short Comparative CSV",
        "csv",
        "text/csv",
        "Concise side-by-side summary of your ticked compare items (2–10)",
    ),
    COMPARE_SHORT_XLSX(
        "cmp_short_xlsx",
        "Short Comparative Excel (.xlsx)",
        "xlsx",
        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
        "Color-coded short side-by-side comparison table",
    ),
    COMPARE_EXTENDED_CSV(
        "cmp_ext_csv",
        "Extended Comparative CSV",
        "csv",
        "text/csv",
        "Full in-depth comparison metrics, eligibility, skills, docs & provenance dates",
    ),
    COMPARE_EXTENDED_XLSX(
        "cmp_ext_xlsx",
        "Extended Comparative Excel (.xlsx)",
        "xlsx",
        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
        "Color-coded extended comparison workbook with salary heatmap",
    ),
    POSITIONS_CSV(
        "positions_csv",
        "Positions Tracker CSV (A–S)",
        "csv",
        "text/csv",
        "All 7 tracks matching Sheet1!A2:R + Date Incorporated (Col S)",
    ),
}
