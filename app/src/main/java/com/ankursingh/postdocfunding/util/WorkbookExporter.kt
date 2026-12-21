package com.ankursingh.postdocfunding.util

import com.ankursingh.postdocfunding.data.CompareItem
import com.ankursingh.postdocfunding.data.DatasheetColumn
import com.ankursingh.postdocfunding.data.DatasheetRow
import com.ankursingh.postdocfunding.data.TrackedPosition
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.math.roundToInt

/**
 * Zero-dependency pure-Kotlin exporter for:
 * 1. RFC-4180 CSV snapshots (Master Datasheet, Positions A–S, Short Compare, Extended Compare)
 * 2. Real OOXML `.xlsx` Excel workbooks with full color-coding:
 *    - Outdated entries: RED font (#C62828) on soft red fill (#FFEBEE)
 *    - Upcoming entries: BLACK font (#000000) on clean white/light zebra fill
 *    - Salary range: smooth 11-step GREEN (highest) -> YELLOW (mid) -> RED (lowest) heatmap
 *    - Custom user column & row orders honored verbatim!
 */
object WorkbookExporter {

    private data class ColorPair(val bgHex: String, val fgHex: String)

    // 11-step salary heatmap: index 0 = lowest (Red), 5 = mid (Yellow), 10 = highest (Green)
    private val SALARY_SCALE: List<ColorPair> = (0..10).map { step ->
        val t = step / 10.0
        val (bgR, bgG, bgB) = if (t <= 0.5) {
            val k = t / 0.5
            Triple(lerp(0xFF, 0xFF, k), lerp(0xCD, 0xF5, k), lerp(0xD2, 0x9D, k))
        } else {
            val k = (t - 0.5) / 0.5
            Triple(lerp(0xFF, 0xA5, k), lerp(0xF5, 0xD6, k), lerp(0x9D, 0xA7, k))
        }
        val (fgR, fgG, fgB) = if (t <= 0.5) {
            val k = t / 0.5
            Triple(lerp(0x9A, 0x6D, k), lerp(0x00, 0x4C, k), lerp(0x07, 0x00, k))
        } else {
            val k = (t - 0.5) / 0.5
            Triple(lerp(0x6D, 0x1B, k), lerp(0x4C, 0x5E, k), lerp(0x00, 0x20, k))
        }
        ColorPair(
            bgHex = "%02X%02X%02X".format(bgR, bgG, bgB),
            fgHex = "%02X%02X%02X".format(fgR, fgG, fgB),
        )
    }

    private fun lerp(a: Int, b: Int, t: Double): Int = (a + (b - a) * t).roundToInt().coerceIn(0, 255)

    fun salaryBucket(value: Double, minSal: Double, maxSal: Double): Int? {
        if (value <= 0.0 || maxSal <= 0.0) return null
        if (maxSal <= minSal) return 5
        val ratio = ((value - minSal) / (maxSal - minSal)).coerceIn(0.0, 1.0)
        return (ratio * 10.0).roundToInt().coerceIn(0, 10)
    }

    /** Returns ARGB Int pair (bgArgb, fgArgb) matching Excel's green-yellow-red salary gradient for Compose UI too! */
    fun salaryColorsArgb(value: Double, minSal: Double, maxSal: Double): Pair<Long, Long>? {
        val bucket = salaryBucket(value, minSal, maxSal) ?: return null
        val pair = SALARY_SCALE[bucket]
        return ("FF" + pair.bgHex).toLong(16) to ("FF" + pair.fgHex).toLong(16)
    }

    // ---------- Style indices in xl/styles.xml ----------
    private const val STYLE_HEADER = 1       // Midnight Navy bg, bold white text
    private const val STYLE_UPCOMING_EVEN = 2 // White bg, BLACK text (#000000)
    private const val STYLE_UPCOMING_ODD = 3  // Soft slate #F8FAFC bg, BLACK text (#000000)
    private const val STYLE_OUTDATED = 4      // Soft red #FFEBEE bg, RED text (#C62828)
    private const val STYLE_SALARY_BASE = 5   // 5..15 = Red(5) -> Yellow(10) -> Green(15)

    private fun salaryStyleIndex(value: Double, minSal: Double, maxSal: Double, fallbackStyle: Int): Int {
        val b = salaryBucket(value, minSal, maxSal) ?: return fallbackStyle
        return STYLE_SALARY_BASE + b
    }

    // ---------- CSV EXPORTERS ----------

    fun buildMasterCsv(
        rows: List<DatasheetRow>,
        columns: List<DatasheetColumn>,
    ): String {
        val sb = StringBuilder()
        val header = columns.map { it.label } + listOf("Timeline State", "URL")
        sb.appendLine(header.joinToString(",") { csvCell(it) })
        rows.forEach { r ->
            val state = if (r.isOutdated) "Outdated" else if (r.isUpcoming) "Upcoming" else "Active / Rolling"
            val values = columns.map { r.valueFor(it) } + listOf(state, r.url)
            sb.appendLine(values.joinToString(",") { csvCell(it) })
        }
        return sb.toString()
    }

    fun buildPositionsCsv(positions: List<TrackedPosition>): String {
        val sb = StringBuilder()
        val header = listOf(
            "Date Discovered (A)", "Position Title (B)", "Institution (C)", "PI / Lab (D)",
            "Location (E)", "Research Domain (F)", "Source Platform (G)", "Stated Gross Salary (H)",
            "Tax % (I)", "Monthly Net Local (J)", "Monthly Gross INR (K)", "Monthly Net INR (L)",
            "Matching Skills (M)", "Application Deadline (N)", "Application Link (O)",
            "Application Status (P)", "Cover Letter URL (Q)", "Drive Folder URL (R)",
            "Date Incorporated (S)", "Level", "Sector", "Timeline State",
        )
        sb.appendLine(header.joinToString(",") { csvCell(it) })
        positions.forEach { p ->
            val state = if (p.isDeadlinePast()) "Outdated" else "Upcoming"
            val row = listOf(
                p.dateDiscovered, p.positionTitle, p.institution, p.piOrLab,
                p.location, p.researchDomain, p.sourcePlatform, p.statedGrossSalary,
                "%.1f".format(p.taxDeductionPct), "%.0f".format(p.monthlyNetLocal),
                "%.0f".format(p.monthlyGrossInr), "%.0f".format(p.monthlyNetInr),
                p.matchingSkills, p.applicationDeadline, p.applicationLink,
                p.applicationStatus, p.coverLetterUrlOrPath, p.driveFolderUrlOrPath,
                p.dateIncorporated.ifBlank { p.dateDiscovered }, p.level, p.sectorLabel(), state,
            )
            sb.appendLine(row.joinToString(",") { csvCell(it) })
        }
        return sb.toString()
    }

    fun buildCompareCsv(items: List<CompareItem>, extended: Boolean): String {
        val sb = StringBuilder()
        val headers = if (!extended) {
            listOf(
                "Rank #", "Type", "Title", "Location", "Level",
                "Net/mo (INR)", "Gross/yr (INR)", "Tax %", "Match %",
                "Deadline", "Status", "Date Discovered", "Date Incorporated",
            )
        } else {
            listOf(
                "Rank #", "Type", "Title", "Funder / PI & Lab", "Location", "Level", "Sector",
                "Currency", "Gross/yr (Local)", "Gross/yr (INR)", "Tax %",
                "Net/mo (Local)", "Net/mo (INR)", "PPP Equiv India/mo (INR)", "Savings/mo (INR)",
                "Grant / Comp Note", "Duration / Source", "Match %", "Deadline",
                "Status / Stage", "Eligibility / Visa", "Portability / Country",
                "Skills / Domains", "Docs Ready", "Date Discovered", "Date Incorporated",
                "Timeline State", "URL",
            )
        }
        sb.appendLine(headers.joinToString(",") { csvCell(it) })
        items.forEachIndexed { idx, item ->
            val state = if (item.isOutdated()) "Outdated" else "Upcoming"
            val values = if (!extended) {
                listOf(
                    (idx + 1).toString(), item.kind, item.title, item.location, item.levelLabel,
                    if (item.netMonthlyInr > 0) "₹${"%.2f".format(item.netMonthlyInr / 100_000.0)}L" else "TBD",
                    if (item.grossAnnualInr > 0) "₹${"%.2f".format(item.grossAnnualInr / 100_000.0)}L" else "TBD",
                    "${"%.1f".format(item.taxPct)}%", "${item.matchScore}%",
                    item.deadline, item.statusOrStage, item.discoveredDate, item.incorporatedDate,
                )
            } else {
                listOf(
                    (idx + 1).toString(), item.kind, item.title, item.subtitle, item.location, item.levelLabel, item.sector,
                    item.currency, "%.0f".format(item.grossAnnualLocal), "%.0f".format(item.grossAnnualInr),
                    "${"%.1f".format(item.taxPct)}%", "%.0f".format(item.netMonthlyLocal), "%.0f".format(item.netMonthlyInr),
                    item.pppEquivInrMo?.let { "%.0f".format(it) } ?: "—",
                    item.savingsMonthlyInr?.let { "%.0f".format(it) } ?: "—",
                    item.grantOrBonusNote, item.durationOrType, "${item.matchScore}%", item.deadline,
                    item.statusOrStage, item.eligibilityOrVisa, item.portableOrReloc,
                    item.skillsOrDomains, item.docsReadyLabel, item.discoveredDate, item.incorporatedDate,
                    state, item.url,
                )
            }
            sb.appendLine(values.joinToString(",") { csvCell(it) })
        }
        return sb.toString()
    }

    // ---------- OOXML .XLSX WORKBOOK EXPORTERS ----------

    private data class StyledCell(val text: String, val styleIdx: Int)
    private data class SheetData(val name: String, val headers: List<String>, val rows: List<List<StyledCell>>, val colWidths: List<Int>)

    fun buildFullWorkbookXlsx(
        datasheetRows: List<DatasheetRow>,
        columns: List<DatasheetColumn>,
        positions: List<TrackedPosition>,
        compareItems: List<CompareItem>,
        metaTimestampIst: String,
    ): ByteArray {
        val sheets = mutableListOf<SheetData>()
        sheets.add(buildMasterSheetData(datasheetRows, columns, metaTimestampIst))
        sheets.add(buildPositionsSheetData(positions))
        sheets.add(buildCompareSheetData("Compare_Short", compareItems, extended = false))
        sheets.add(buildCompareSheetData("Compare_Extended", compareItems, extended = true))
        return writeXlsx(sheets)
    }

    fun buildCompareOnlyXlsx(items: List<CompareItem>, extended: Boolean): ByteArray {
        val name = if (extended) "Compare_Extended" else "Compare_Short"
        return writeXlsx(listOf(buildCompareSheetData(name, items, extended)))
    }

    private fun buildMasterSheetData(
        rows: List<DatasheetRow>,
        columns: List<DatasheetColumn>,
        metaTimestampIst: String,
    ): SheetData {
        val salaries = rows.map { it.netMonthlyInr }.filter { it > 0.0 }
        val minSal = salaries.minOrNull() ?: 0.0
        val maxSal = salaries.maxOrNull() ?: 0.0

        val headers = columns.map { it.label } + listOf("Timeline State", "URL", "Updated (IST)")
        val widths = columns.map { (it.widthDp / 6).coerceIn(12, 38) } + listOf(16, 36, 22)

        val styledRows = rows.mapIndexed { idx, r ->
            val baseStyle = when {
                r.isOutdated -> STYLE_OUTDATED
                idx % 2 == 0 -> STYLE_UPCOMING_EVEN
                else -> STYLE_UPCOMING_ODD
            }
            val salStyle = salaryStyleIndex(r.netMonthlyInr, minSal, maxSal, baseStyle)
            val state = if (r.isOutdated) "OUTDATED" else if (r.isUpcoming) "Upcoming" else "Active / Rolling"
            val cells = columns.map { col ->
                val sIdx = if (col == DatasheetColumn.SALARY_INR || col == DatasheetColumn.GROSS_ANNUAL_INR) salStyle else baseStyle
                StyledCell(r.valueFor(col), sIdx)
            } + listOf(
                StyledCell(state, baseStyle),
                StyledCell(r.url, baseStyle),
                StyledCell(metaTimestampIst, baseStyle),
            )
            cells
        }
        return SheetData("Master_Datasheet", headers, styledRows, widths)
    }

    private fun buildPositionsSheetData(positions: List<TrackedPosition>): SheetData {
        val salaries = positions.map { it.monthlyNetInr }.filter { it > 0.0 }
        val minSal = salaries.minOrNull() ?: 0.0
        val maxSal = salaries.maxOrNull() ?: 0.0

        val headers = listOf(
            "Date Discovered (A)", "Title (B)", "Institution (C)", "PI / Lab (D)", "Location (E)",
            "Domain (F)", "Source (G)", "Gross Stated (H)", "Tax % (I)", "Net Local/mo (J)",
            "Gross INR/mo (K)", "Net INR/mo (L)", "Skills (M)", "Deadline (N)", "Link (O)",
            "Status (P)", "Cover Letter (Q)", "Folder (R)", "Date Incorporated (S)", "Level", "State",
        )
        val widths = listOf(14, 28, 22, 18, 16, 20, 14, 18, 9, 14, 14, 14, 24, 14, 28, 14, 24, 24, 16, 12, 12)
        val styledRows = positions.mapIndexed { idx, p ->
            val outdated = p.isDeadlinePast()
            val baseStyle = when {
                outdated -> STYLE_OUTDATED
                idx % 2 == 0 -> STYLE_UPCOMING_EVEN
                else -> STYLE_UPCOMING_ODD
            }
            val salStyle = salaryStyleIndex(p.monthlyNetInr, minSal, maxSal, baseStyle)
            listOf(
                StyledCell(p.dateDiscovered, baseStyle),
                StyledCell(p.positionTitle, baseStyle),
                StyledCell(p.institution, baseStyle),
                StyledCell(p.piOrLab, baseStyle),
                StyledCell(p.location, baseStyle),
                StyledCell(p.researchDomain, baseStyle),
                StyledCell(p.sourcePlatform, baseStyle),
                StyledCell(p.statedGrossSalary, baseStyle),
                StyledCell("%.1f%%".format(p.taxDeductionPct), baseStyle),
                StyledCell("%.0f".format(p.monthlyNetLocal), baseStyle),
                StyledCell("%.0f".format(p.monthlyGrossInr), salStyle),
                StyledCell("%.0f".format(p.monthlyNetInr), salStyle),
                StyledCell(p.matchingSkills, baseStyle),
                StyledCell(p.applicationDeadline, baseStyle),
                StyledCell(p.applicationLink, baseStyle),
                StyledCell(p.applicationStatus, baseStyle),
                StyledCell(p.coverLetterUrlOrPath, baseStyle),
                StyledCell(p.driveFolderUrlOrPath, baseStyle),
                StyledCell(p.dateIncorporated.ifBlank { p.dateDiscovered }, baseStyle),
                StyledCell(p.level, baseStyle),
                StyledCell(if (outdated) "OUTDATED" else "Upcoming", baseStyle),
            )
        }
        return SheetData("Positions_A_R", headers, styledRows, widths)
    }

    private fun buildCompareSheetData(name: String, items: List<CompareItem>, extended: Boolean): SheetData {
        val salaries = items.map { it.netMonthlyInr }.filter { it > 0.0 }
        val minSal = salaries.minOrNull() ?: 0.0
        val maxSal = salaries.maxOrNull() ?: 0.0

        val headers = if (!extended) {
            listOf(
                "#", "Type", "Title", "Location", "Level", "Net/mo (INR)",
                "Gross/yr (INR)", "Tax %", "Match %", "Deadline", "Status",
                "Date Discovered", "Date Incorporated", "State",
            )
        } else {
            listOf(
                "#", "Type", "Title", "Funder / PI & Lab", "Location", "Level", "Sector",
                "Gross/yr (INR)", "Tax %", "Net/mo (Local)", "Net/mo (INR)", "PPP Equiv/mo",
                "Savings/mo", "Grant / Comp", "Duration / Source", "Match %", "Deadline",
                "Status", "Eligibility / Visa", "Skills / Domains", "Docs Ready",
                "Date Discovered", "Date Incorporated", "State", "URL",
            )
        }
        val widths = headers.map { (it.length + 8).coerceIn(10, 32) }
        val styledRows = if (items.isEmpty()) {
            listOf(
                listOf(StyledCell("No items currently ticked for comparison (select 2–10 items inside FellowLift).", STYLE_UPCOMING_EVEN)),
            )
        } else {
            items.mapIndexed { idx, item ->
                val outdated = item.isOutdated()
                val baseStyle = when {
                    outdated -> STYLE_OUTDATED
                    idx % 2 == 0 -> STYLE_UPCOMING_EVEN
                    else -> STYLE_UPCOMING_ODD
                }
                val salStyle = salaryStyleIndex(item.netMonthlyInr, minSal, maxSal, baseStyle)
                val stateLabel = if (outdated) "OUTDATED" else "Upcoming"
                if (!extended) {
                    listOf(
                        StyledCell((idx + 1).toString(), baseStyle),
                        StyledCell(item.kind, baseStyle),
                        StyledCell(item.title, baseStyle),
                        StyledCell(item.location, baseStyle),
                        StyledCell(item.levelLabel, baseStyle),
                        StyledCell(if (item.netMonthlyInr > 0) "₹${"%.2f".format(item.netMonthlyInr / 100_000.0)}L" else "TBD", salStyle),
                        StyledCell(if (item.grossAnnualInr > 0) "₹${"%.2f".format(item.grossAnnualInr / 100_000.0)}L" else "TBD", salStyle),
                        StyledCell("${"%.1f".format(item.taxPct)}%", baseStyle),
                        StyledCell("${item.matchScore}%", baseStyle),
                        StyledCell(item.deadline, baseStyle),
                        StyledCell(item.statusOrStage, baseStyle),
                        StyledCell(item.discoveredDate, baseStyle),
                        StyledCell(item.incorporatedDate, baseStyle),
                        StyledCell(stateLabel, baseStyle),
                    )
                } else {
                    listOf(
                        StyledCell((idx + 1).toString(), baseStyle),
                        StyledCell(item.kind, baseStyle),
                        StyledCell(item.title, baseStyle),
                        StyledCell(item.subtitle, baseStyle),
                        StyledCell(item.location, baseStyle),
                        StyledCell(item.levelLabel, baseStyle),
                        StyledCell(item.sector, baseStyle),
                        StyledCell(if (item.grossAnnualInr > 0) "₹${"%.2f".format(item.grossAnnualInr / 100_000.0)}L" else "TBD", salStyle),
                        StyledCell("${"%.1f".format(item.taxPct)}%", baseStyle),
                        StyledCell("${item.currencySymbol}${"%.0f".format(item.netMonthlyLocal)}", baseStyle),
                        StyledCell(if (item.netMonthlyInr > 0) "₹${"%.2f".format(item.netMonthlyInr / 100_000.0)}L" else "TBD", salStyle),
                        StyledCell(item.pppEquivInrMo?.let { "₹${"%.2f".format(it / 100_000.0)}L" } ?: "—", baseStyle),
                        StyledCell(item.savingsMonthlyInr?.let { "₹${"%.2f".format(it / 100_000.0)}L" } ?: "—", baseStyle),
                        StyledCell(item.grantOrBonusNote, baseStyle),
                        StyledCell(item.durationOrType, baseStyle),
                        StyledCell("${item.matchScore}%", baseStyle),
                        StyledCell(item.deadline, baseStyle),
                        StyledCell(item.statusOrStage, baseStyle),
                        StyledCell(item.eligibilityOrVisa, baseStyle),
                        StyledCell(item.skillsOrDomains, baseStyle),
                        StyledCell(item.docsReadyLabel, baseStyle),
                        StyledCell(item.discoveredDate, baseStyle),
                        StyledCell(item.incorporatedDate, baseStyle),
                        StyledCell(stateLabel, baseStyle),
                        StyledCell(item.url, baseStyle),
                    )
                }
            }
        }
        return SheetData(name, headers, styledRows, widths)
    }

    private fun writeXlsx(sheets: List<SheetData>): ByteArray {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zos ->
            fun put(path: String, xml: String) {
                zos.putNextEntry(ZipEntry(path))
                zos.write(xml.toByteArray(Charsets.UTF_8))
                zos.closeEntry()
            }

            put("[Content_Types].xml", buildContentTypesXml(sheets.size))
            put("_rels/.rels", ROOT_RELS_XML)
            put("xl/workbook.xml", buildWorkbookXml(sheets))
            put("xl/_rels/workbook.xml.rels", buildWorkbookRelsXml(sheets.size))
            put("xl/styles.xml", buildStylesXml())
            sheets.forEachIndexed { idx, s ->
                put("xl/worksheets/sheet${idx + 1}.xml", buildWorksheetXml(s))
            }
        }
        return out.toByteArray()
    }

    private fun buildContentTypesXml(sheetCount: Int): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">""")
        append("""<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>""")
        append("""<Default Extension="xml" ContentType="application/xml"/>""")
        append("""<Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>""")
        append("""<Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>""")
        for (i in 1..sheetCount) {
            append("""<Override PartName="/xl/worksheets/sheet$i.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>""")
        }
        append("</Types>")
    }

    private const val ROOT_RELS_XML = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>"""

    private fun buildWorkbookXml(sheets: List<SheetData>): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">""")
        append("<sheets>")
        sheets.forEachIndexed { idx, s ->
            val safeName = xmlEsc(s.name.take(31).replace(Regex("[:\\\\/?*\\[\\]]"), "_"))
            append("""<sheet name="$safeName" sheetId="${idx + 1}" r:id="rId${idx + 1}"/>""")
        }
        append("</sheets></workbook>")
    }

    private fun buildWorkbookRelsXml(sheetCount: Int): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""")
        for (i in 1..sheetCount) {
            append("""<Relationship Id="rId$i" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet$i.xml"/>""")
        }
        append("""<Relationship Id="rId${sheetCount + 1}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>""")
        append("</Relationships>")
    }

    private fun buildStylesXml(): String = buildString {
        // Fonts: 0=default black, 1=header bold white, 2=outdated red, 3..13=salary scale bold tinted
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""")
        append("""<fonts count="${3 + SALARY_SCALE.size}">""")
        append("""<font><sz val="10"/><color rgb="FF000000"/><name val="Calibri"/></font>""")
        append("""<font><b/><sz val="10"/><color rgb="FFFFFFFF"/><name val="Calibri"/></font>""")
        append("""<font><b/><sz val="10"/><color rgb="FFC62828"/><name val="Calibri"/></font>""")
        SALARY_SCALE.forEach { c ->
            append("""<font><b/><sz val="10"/><color rgb="FF${c.fgHex}"/><name val="Calibri"/></font>""")
        }
        append("</fonts>")

        // Fills: 0=none, 1=gray125 (OOXML req), 2=navy header, 3=zebra #F8FAFC, 4=outdated #FFEBEE, 5..15=salary heatmap
        append("""<fills count="${5 + SALARY_SCALE.size}">""")
        append("""<fill><patternFill patternType="none"/></fill>""")
        append("""<fill><patternFill patternType="gray125"/></fill>""")
        append("""<fill><patternFill patternType="solid"><fgColor rgb="FF0B1930"/></patternFill></fill>""")
        append("""<fill><patternFill patternType="solid"><fgColor rgb="FFF8FAFC"/></patternFill></fill>""")
        append("""<fill><patternFill patternType="solid"><fgColor rgb="FFFFEBEE"/></patternFill></fill>""")
        SALARY_SCALE.forEach { c ->
            append("""<fill><patternFill patternType="solid"><fgColor rgb="FF${c.bgHex}"/></patternFill></fill>""")
        }
        append("</fills>")

        // Borders: 0=none, 1=thin light gray grid
        append("""<borders count="2">""")
        append("""<border><left/><right/><top/><bottom/><diagonal/></border>""")
        append("""<border><left style="thin"><color rgb="FFD0D7DE"/></left><right style="thin"><color rgb="FFD0D7DE"/></right><top style="thin"><color rgb="FFD0D7DE"/></top><bottom style="thin"><color rgb="FFD0D7DE"/></bottom><diagonal/></border>""")
        append("</borders>")

        append("""<cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>""")

        // cellXfs matching STYLE_* constants above
        val totalXfs = 5 + SALARY_SCALE.size
        append("""<cellXfs count="$totalXfs">""")
        // 0: default
        append("""<xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>""")
        // 1: header (navy bg, white bold)
        append("""<xf numFmtId="0" fontId="1" fillId="2" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment vertical="center" wrapText="1"/></xf>""")
        // 2: upcoming even (white bg, BLACK font)
        append("""<xf numFmtId="0" fontId="0" fillId="0" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment vertical="center" wrapText="1"/></xf>""")
        // 3: upcoming odd (slate #F8FAFC bg, BLACK font)
        append("""<xf numFmtId="0" fontId="0" fillId="3" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment vertical="center" wrapText="1"/></xf>""")
        // 4: outdated (soft red #FFEBEE bg, RED font)
        append("""<xf numFmtId="0" fontId="2" fillId="4" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment vertical="center" wrapText="1"/></xf>""")
        // 5..15: salary heatmap (red -> yellow -> green)
        SALARY_SCALE.indices.forEach { i ->
            append("""<xf numFmtId="0" fontId="${3 + i}" fillId="${5 + i}" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment vertical="center" horizontal="center"/></xf>""")
        }
        append("</cellXfs></styleSheet>")
    }

    private fun buildWorksheetXml(sheet: SheetData): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""")
        append("""<sheetViews><sheetView workbookViewId="0"><pane ySplit="1" topLeftCell="A2" activePane="bottomLeft" state="frozen"/></sheetView></sheetViews>""")
        append("<cols>")
        sheet.colWidths.forEachIndexed { idx, w ->
            append("""<col min="${idx + 1}" max="${idx + 1}" width="$w" customWidth="1"/>""")
        }
        append("</cols><sheetData>")
        // Header row
        append("""<row r="1" ht="24" customHeight="1">""")
        sheet.headers.forEachIndexed { colIdx, text ->
            val ref = "${colLetter(colIdx)}1"
            append("""<c r="$ref" t="inlineStr" s="$STYLE_HEADER"><is><t xml:space="preserve">${xmlEsc(text)}</t></is></c>""")
        }
        append("</row>")
        // Data rows
        sheet.rows.forEachIndexed { rowIdx, cells ->
            val rNum = rowIdx + 2
            append("""<row r="$rNum">""")
            cells.forEachIndexed { colIdx, c ->
                val ref = "${colLetter(colIdx)}$rNum"
                append("""<c r="$ref" t="inlineStr" s="${c.styleIdx}"><is><t xml:space="preserve">${xmlEsc(c.text)}</t></is></c>""")
            }
            append("</row>")
        }
        append("</sheetData></worksheet>")
    }

    private fun colLetter(zeroBased: Int): String {
        var n = zeroBased + 1
        val sb = StringBuilder()
        while (n > 0) {
            val rem = (n - 1) % 26
            sb.append(('A' + rem))
            n = (n - 1) / 26
        }
        return sb.reverse().toString()
    }

    private fun xmlEsc(raw: String): String = buildString(raw.length + 12) {
        raw.forEach { ch ->
            when (ch) {
                '&' -> append("&amp;")
                '<' -> append("&lt;")
                '>' -> append("&gt;")
                '"' -> append("&quot;")
                '\'' -> append("&apos;")
                else -> if (ch.code >= 0x20 || ch == '\n' || ch == '\t' || ch == '\r') append(ch)
            }
        }
    }

    private fun csvCell(raw: String): String {
        val clean = raw.replace("\r\n", " ").replace("\n", " ")
        return if (clean.contains(',') || clean.contains('"') || clean.contains('\n')) {
            "\"" + clean.replace("\"", "\"\"") + "\""
        } else clean
    }

    private fun CompareItem.isOutdated(): Boolean {
        val iso = Regex("(\\d{4}-\\d{2}-\\d{2})").find(deadline)?.groupValues?.getOrNull(1) ?: return false
        return runCatching { java.time.LocalDate.parse(iso).isBefore(java.time.LocalDate.now()) }.getOrDefault(false)
    }
}
