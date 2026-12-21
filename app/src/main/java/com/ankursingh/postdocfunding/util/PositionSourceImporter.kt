package com.ankursingh.postdocfunding.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import com.ankursingh.postdocfunding.data.TrackedPosition
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.File
import java.io.StringReader
import java.time.LocalDate
import java.util.UUID
import java.util.zip.ZipInputStream

data class ImportedPositionDraft(
    val level: String,
    val positionTitle: String,
    val institution: String,
    val piOrLab: String,
    val city: String,
    val country: String,
    val researchDomain: String,
    val sourcePlatform: String,
    val currency: String,
    val grossAnnualLocal: Double,
    val taxDeductionPct: Double,
    val matchingSkills: String,
    val applicationDeadline: String,
    val applicationLink: String,
    val applicationStatus: String = "Discovered",
    val coverLetterHint: String = "",
    val folderHint: String = "",
)

data class PositionImportResult(
    val drafts: List<ImportedPositionDraft>,
    val sourceLabel: String,
    val warning: String? = null,
    val previewImagePath: String? = null,
)

/**
 * Multi-source importer for the open-ended 18-column Positions Tracker (Sheet1!A2:R).
 * Supports (zero extra Gradle deps!):
 * - Excel `.xlsx` (ZIP + XML sharedStrings + sheet1 parser)
 * - CSV / TSV files (RFC-4180 quote-aware, supports exact A–R schema OR flexible headers)
 * - Google Sheets public URL (auto-converts to CSV export URL)
 * - PDF / DOCX / TXT / MD documents (via CvParser text extraction + field heuristics)
 * - Pasted raw text / job descriptions / multi-row TSV/CSV
 * - Web listing URLs (fetches HTML & strips tags)
 * - Images (PNG/JPG/WEBP): saves offline copy, decodes preview thumbnail & lets user annotate
 */
object PositionSourceImporter {

    private val COUNTRY_TAX_DEFAULTS = mapOf(
        "germany" to ("EUR" to 33.0),
        "switzerland" to ("CHF" to 18.0),
        "united kingdom" to ("GBP" to 24.0),
        "uk" to ("GBP" to 24.0),
        "usa" to ("USD" to 26.0),
        "united states" to ("USD" to 26.0),
        "singapore" to ("SGD" to 8.0),
        "france" to ("EUR" to 27.0),
        "netherlands" to ("EUR" to 30.0),
        "sweden" to ("SEK" to 30.0),
        "denmark" to ("DKK" to 32.0),
        "norway" to ("NOK" to 30.0),
        "spain" to ("EUR" to 22.0),
        "italy" to ("EUR" to 24.0),
        "belgium" to ("EUR" to 32.0),
        "canada" to ("CAD" to 24.0),
        "australia" to ("AUD" to 25.0),
        "japan" to ("JPY" to 21.0),
        "israel" to ("ILS" to 24.0),
        "hong kong" to ("HKD" to 12.0),
        "india" to ("INR" to 10.0),
    )

    fun importFromUri(context: Context, uri: Uri): PositionImportResult {
        val fileName = queryFileName(context, uri) ?: "imported_source"
        val mime = context.contentResolver.getType(uri)?.lowercase().orEmpty()
        val low = fileName.lowercase()

        return when {
            mime.startsWith("image/") || low.endsWith(".png") || low.endsWith(".jpg") || low.endsWith(".jpeg") || low.endsWith(".webp") -> {
                handleImageUri(context, uri, fileName)
            }
            low.endsWith(".xlsx") || mime.contains("spreadsheetml") -> {
                runCatching {
                    val rows = parseXlsxRows(context, uri)
                    val drafts = rowsToDrafts(rows, "Excel: $fileName")
                    PositionImportResult(
                        drafts = drafts,
                        sourceLabel = "Excel (.xlsx): $fileName",
                        warning = if (drafts.isEmpty()) "No data rows detected in sheet1. Ensure row 1 has headers or column A–R data." else null,
                    )
                }.getOrElse { e ->
                    PositionImportResult(emptyList(), "Excel: $fileName", "Could not read .xlsx (${e.message}). Try saving as .csv or .tsv.")
                }
            }
            low.endsWith(".xls") -> {
                PositionImportResult(
                    emptyList(),
                    "Legacy Excel (.xls): $fileName",
                    "Legacy binary .xls is not supported offline. Save as .xlsx or .csv in Excel / Google Sheets and import again.",
                )
            }
            low.endsWith(".csv") || mime.contains("csv") -> {
                val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
                val rows = parseDelimited(raw, ',')
                PositionImportResult(rowsToDrafts(rows, "CSV: $fileName"), "CSV: $fileName")
            }
            low.endsWith(".tsv") || mime.contains("tab-separated") -> {
                val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
                val rows = parseDelimited(raw, '\t')
                PositionImportResult(rowsToDrafts(rows, "TSV: $fileName"), "TSV: $fileName")
            }
            else -> {
                // PDF, DOCX, TXT, MD, HTML, JSON, etc.
                val (name, text) = CvParser.extractTextFromUri(context, uri)
                if (text.isBlank()) {
                    PositionImportResult(emptyList(), name, "No readable text found (scanned/image-only PDF?). Use the Image/Text mode to enter details manually.")
                } else {
                    importFromText(text, sourceLabel = "File: $name")
                }
            }
        }
    }

    fun importFromGoogleSheetUrl(rawUrl: String): PositionImportResult {
        val exportUrl = toGoogleSheetCsvUrl(rawUrl)
            ?: return PositionImportResult(
                emptyList(),
                "Google Sheet URL",
                "Could not find a Google Sheet ID in that URL. Paste a link like docs.google.com/spreadsheets/d/.../edit",
            )
        val csvRes = InternetDownloader.downloadTextFromUrl(exportUrl)
        return csvRes.fold(
            onSuccess = { body ->
                if (body.trimStart().startsWith("<!DOCTYPE html", ignoreCase = true) || body.contains("accounts.google.com", ignoreCase = true)) {
                    PositionImportResult(
                        emptyList(),
                        "Google Sheet (Private)",
                        "Sheet appears private / sign-in required. Set sharing to 'Anyone with link can view' OR export as .xlsx/.csv and import via File Picker.",
                    )
                } else {
                    val rows = parseDelimited(body, ',')
                    val drafts = rowsToDrafts(rows, "Google Sheet")
                    PositionImportResult(
                        drafts = drafts,
                        sourceLabel = "Google Sheet (${drafts.size} rows)",
                        warning = if (drafts.isEmpty()) "Downloaded CSV had no readable data rows." else null,
                    )
                }
            },
            onFailure = { e ->
                PositionImportResult(
                    emptyList(),
                    "Google Sheet URL",
                    "Failed to download sheet (${e.message}). Ensure it's shared as 'Anyone with link can view' or download as .xlsx/.csv.",
                )
            },
        )
    }

    fun importFromWebUrl(rawUrl: String): PositionImportResult {
        val norm = InternetDownloader.normalizeUrl(rawUrl)
        if (norm.contains("docs.google.com/spreadsheets/d/")) {
            return importFromGoogleSheetUrl(norm)
        }
        return InternetDownloader.downloadTextFromUrl(norm).fold(
            onSuccess = { body ->
                val clean = body
                    .replace(Regex("(?is)<(script|style).*?>.*?</\\1>"), " ")
                    .replace(Regex("<[^>]+>"), " ")
                    .replace("&amp;", "&")
                    .replace("&nbsp;", " ")
                    .replace(Regex("\\s+"), " ")
                    .trim()
                val res = importFromText(clean, sourceLabel = "Web URL", defaultLink = norm)
                if (res.drafts.isEmpty()) {
                    PositionImportResult(
                        drafts = listOf(extractSingleTextDraft(clean.ifBlank { norm }, "Web URL", norm)),
                        sourceLabel = "Web URL",
                    )
                } else res
            },
            onFailure = { e ->
                PositionImportResult(
                    drafts = listOf(
                        ImportedPositionDraft(
                            level = "Postdoc",
                            positionTitle = "Imported Web Listing (Verify)",
                            institution = "See listing URL",
                            piOrLab = "PI / Hiring Group",
                            city = "Verify",
                            country = "Germany",
                            researchDomain = "Biophysics / Life Sciences",
                            sourcePlatform = "Web URL",
                            currency = "EUR",
                            grossAnnualLocal = 60000.0,
                            taxDeductionPct = 30.0,
                            matchingSkills = "Verify required skills on listing",
                            applicationDeadline = "Rolling / Verify",
                            applicationLink = norm,
                        ),
                    ),
                    sourceLabel = "Web URL (fallback)",
                    warning = "Site blocked automated fetch (${e.message}). Added a pre-filled entry with your URL — edit fields before saving.",
                )
            },
        )
    }

    fun importFromText(rawText: String, sourceLabel: String = "Pasted Text", defaultLink: String = ""): PositionImportResult {
        val trimmed = rawText.trim()
        if (trimmed.isBlank()) {
            return PositionImportResult(emptyList(), sourceLabel, "Paste text, TSV rows, or CSV rows first.")
        }
        val lines = trimmed.lines().filter { it.isNotBlank() }
        // Auto-detect TSV (copy-pasted directly from Excel or Google Sheets!)
        if (lines.any { it.count { ch -> ch == '\t' } >= 2 }) {
            val rows = parseDelimited(trimmed, '\t')
            val drafts = rowsToDrafts(rows, sourceLabel)
            if (drafts.isNotEmpty()) {
                return PositionImportResult(drafts, "$sourceLabel (TSV • ${drafts.size} rows)")
            }
        }
        // Auto-detect CSV (at least 2 lines or header+data with 3+ commas)
        if (lines.size >= 2 && lines.first().count { it == ',' } >= 3) {
            val rows = parseDelimited(trimmed, ',')
            val drafts = rowsToDrafts(rows, sourceLabel)
            if (drafts.isNotEmpty()) {
                return PositionImportResult(drafts, "$sourceLabel (CSV • ${drafts.size} rows)")
            }
        }
        // Single unstructured posting text (job ad, email, LinkedIn/X post, PDF excerpt)
        return PositionImportResult(
            drafts = listOf(extractSingleTextDraft(trimmed, sourceLabel, defaultLink)),
            sourceLabel = sourceLabel,
        )
    }

    fun toGoogleSheetCsvUrl(rawUrl: String): String? {
        val id = Regex("/spreadsheets/d/([a-zA-Z0-9-_]+)").find(rawUrl)?.groupValues?.getOrNull(1) ?: return null
        val gid = Regex("[?&#]gid=(\\d+)").find(rawUrl)?.groupValues?.getOrNull(1) ?: "0"
        return "https://docs.google.com/spreadsheets/d/$id/export?format=csv&gid=$gid"
    }

    private fun handleImageUri(context: Context, uri: Uri, fileName: String): PositionImportResult {
        val safeName = fileName.replace(Regex("[^A-Za-z0-9._-]+"), "_").take(50).ifBlank { "screenshot.png" }
        val dir = File(context.filesDir, "position_sources").apply { if (!exists()) mkdirs() }
        val dest = File(dir, "${System.currentTimeMillis() / 1000}_$safeName")
        val saved = runCatching {
            context.contentResolver.openInputStream(uri)?.use { input ->
                dest.outputStream().use { out -> input.copyTo(out) }
            }
            dest.exists() && dest.length() > 0L
        }.getOrDefault(false)

        val dims = if (saved) {
            runCatching {
                val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(dest.absolutePath, opts)
                if (opts.outWidth > 0) "${opts.outWidth}×${opts.outHeight}px" else ""
            }.getOrDefault("")
        } else ""

        val draft = ImportedPositionDraft(
            level = detectLevel(fileName),
            positionTitle = fileName.substringBeforeLast(".").replace("_", " ").ifBlank { "Screenshot Position" },
            institution = "Verify from image",
            piOrLab = "PI / Lab (from image)",
            city = "Verify",
            country = "Germany",
            researchDomain = "Biophysics / Life Sciences",
            sourcePlatform = "Image Screenshot",
            currency = "EUR",
            grossAnnualLocal = 60000.0,
            taxDeductionPct = 30.0,
            matchingSkills = "Review attached screenshot ($dims)",
            applicationDeadline = "Verify on image",
            applicationLink = if (saved) "file://${dest.absolutePath}" else TrackedPosition.MASTER_SHEET_URL,
            coverLetterHint = "Pending — verify details from screenshot",
            folderHint = dest.parent ?: "",
        )
        return PositionImportResult(
            drafts = listOf(draft),
            sourceLabel = "Image: $fileName${if (dims.isNotBlank()) " ($dims)" else ""}",
            warning = "Image saved offline! On-device OCR is not bundled offline — use the preview below and paste/edit the text from the screenshot (e.g., via Android Google Lens / Live Text) before importing.",
            previewImagePath = if (saved) dest.absolutePath else null,
        )
    }

    fun decodeThumbnail(path: String, maxPx: Int = 600): Bitmap? = runCatching {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, opts)
        var sample = 1
        while (opts.outWidth / sample > maxPx || opts.outHeight / sample > maxPx) sample *= 2
        BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample })
    }.getOrNull()

    // ---------- Pure-Kotlin .xlsx ZIP/XML Reader ----------

    private fun parseXlsxRows(context: Context, uri: Uri): List<List<String>> {
        val sharedStrings = mutableListOf<String>()
        var sheetXml: String? = null

        context.contentResolver.openInputStream(uri)?.use { raw ->
            ZipInputStream(raw).use { zip ->
                var entry = zip.nextEntry
                while (entry != null) {
                    val nm = entry.name.lowercase()
                    when {
                        nm == "xl/sharedstrings.xml" -> {
                            val xml = zip.bufferedReader(Charsets.UTF_8).readText()
                            sharedStrings.addAll(parseSharedStrings(xml))
                        }
                        nm == "xl/worksheets/sheet1.xml" -> {
                            sheetXml = zip.bufferedReader(Charsets.UTF_8).readText()
                        }
                        sheetXml == null && nm.startsWith("xl/worksheets/sheet") && nm.endsWith(".xml") -> {
                            sheetXml = zip.bufferedReader(Charsets.UTF_8).readText()
                        }
                    }
                    zip.closeEntry()
                    entry = zip.nextEntry
                }
            }
        }
        val xml = sheetXml ?: return emptyList()
        return parseSheetXml(xml, sharedStrings)
    }

    private fun parseSharedStrings(xml: String): List<String> {
        val out = mutableListOf<String>()
        val factory = XmlPullParserFactory.newInstance()
        val parser = factory.newPullParser()
        parser.setInput(StringReader(xml))
        var inSi = false
        var inT = false
        val buf = StringBuilder()
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    when (parser.name) {
                        "si" -> { inSi = true; buf.setLength(0) }
                        "t" -> if (inSi) inT = true
                    }
                }
                XmlPullParser.TEXT -> if (inSi && inT) buf.append(parser.text)
                XmlPullParser.END_TAG -> {
                    when (parser.name) {
                        "t" -> inT = false
                        "si" -> { inSi = false; out.add(buf.toString()) }
                    }
                }
            }
            event = parser.next()
        }
        return out
    }

    private fun parseSheetXml(xml: String, sharedStrings: List<String>): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val factory = XmlPullParserFactory.newInstance()
        val parser = factory.newPullParser()
        parser.setInput(StringReader(xml))

        var currentRow = mutableMapOf<Int, String>()
        var currentColIdx = -1
        var currentType = ""
        var inValue = false
        val buf = StringBuilder()

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    when (parser.name) {
                        "row" -> currentRow = mutableMapOf()
                        "c" -> {
                            val ref = parser.getAttributeValue(null, "r").orEmpty()
                            currentColIdx = colRefToIndex(ref)
                            currentType = parser.getAttributeValue(null, "t").orEmpty()
                            buf.setLength(0)
                        }
                        "v", "t" -> { inValue = true; buf.setLength(0) }
                    }
                }
                XmlPullParser.TEXT -> if (inValue) buf.append(parser.text)
                XmlPullParser.END_TAG -> {
                    when (parser.name) {
                        "v", "t" -> {
                            inValue = false
                            if (currentColIdx >= 0) {
                                val raw = buf.toString()
                                val decoded = if (currentType == "s") {
                                    raw.toIntOrNull()?.let { sharedStrings.getOrNull(it) }.orEmpty()
                                } else raw
                                currentRow[currentColIdx] = decoded
                            }
                        }
                        "row" -> {
                            if (currentRow.isNotEmpty()) {
                                val maxCol = currentRow.keys.maxOrNull() ?: 0
                                val list = (0..maxCol).map { currentRow[it].orEmpty().trim() }
                                if (list.any { it.isNotBlank() }) rows.add(list)
                            }
                        }
                    }
                }
            }
            event = parser.next()
        }
        return rows
    }

    private fun colRefToIndex(ref: String): Int {
        val letters = ref.takeWhile { it.isLetter() }.uppercase()
        if (letters.isEmpty()) return 0
        var idx = 0
        letters.forEach { ch -> idx = idx * 26 + (ch - 'A' + 1) }
        return idx - 1
    }

    // ---------- RFC-4180 Quote-Aware CSV / TSV Parser ----------

    fun parseDelimited(raw: String, delimiter: Char): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val curRow = mutableListOf<String>()
        val field = StringBuilder()
        var inQuotes = false
        var i = 0
        val clean = raw.removePrefix("\uFEFF")
        while (i < clean.length) {
            val ch = clean[i]
            when {
                ch == '"' -> {
                    if (inQuotes && i + 1 < clean.length && clean[i + 1] == '"') {
                        field.append('"'); i++
                    } else {
                        inQuotes = !inQuotes
                    }
                }
                ch == delimiter && !inQuotes -> {
                    curRow.add(field.toString().trim()); field.setLength(0)
                }
                (ch == '\n' || ch == '\r') && !inQuotes -> {
                    if (ch == '\r' && i + 1 < clean.length && clean[i + 1] == '\n') i++
                    curRow.add(field.toString().trim()); field.setLength(0)
                    if (curRow.any { it.isNotBlank() }) rows.add(curRow.toList())
                    curRow.clear()
                }
                else -> field.append(ch)
            }
            i++
        }
        if (field.isNotEmpty() || curRow.isNotEmpty()) {
            curRow.add(field.toString().trim())
            if (curRow.any { it.isNotBlank() }) rows.add(curRow.toList())
        }
        return rows
    }

    // ---------- Flexible Spreadsheet Rows → 18-Column Drafts ----------

    private fun rowsToDrafts(rows: List<List<String>>, defaultSource: String): List<ImportedPositionDraft> {
        if (rows.isEmpty()) return emptyList()
        val first = rows.first().map { it.lowercase() }
        val looksLikeHeader = first.any { h ->
            h.contains("title") || h.contains("position") || h.contains("institution") ||
                h.contains("university") || h.contains("pi") || h.contains("salary") || h.contains("deadline")
        }

        val headerMap = if (looksLikeHeader) {
            first.mapIndexed { idx, h -> h to idx }.toMap()
        } else emptyMap()

        fun findCol(vararg keywords: String, fallbackIdx: Int = -1): Int {
            if (headerMap.isNotEmpty()) {
                headerMap.entries.firstOrNull { (k, _) -> keywords.any { kw -> k.contains(kw) } }?.let { return it.value }
            }
            return fallbackIdx
        }

        val colTitle = findCol("position", "title", "role", fallbackIdx = 1)
        val colInst = findCol("institution", "university", "org", "institute", fallbackIdx = 2)
        val colPi = findCol("pi", "lab", "group", "supervisor", "mentor", fallbackIdx = 3)
        val colLoc = findCol("location", "city", "country", fallbackIdx = 4)
        val colDomain = findCol("domain", "field", "topic", "research", fallbackIdx = 5)
        val colSrc = findCol("source", "platform", "board", fallbackIdx = 6)
        val colGross = findCol("stated gross", "gross salary", "salary", "stipend", "pay", fallbackIdx = 7)
        val colTax = findCol("tax", "deduction", fallbackIdx = 8)
        val colSkills = findCol("skill", "keyword", "requirement", fallbackIdx = 12)
        val colDl = findCol("deadline", "due", "close", fallbackIdx = 13)
        val colUrl = findCol("application link", "link", "url", "portal", fallbackIdx = 14)
        val colStatus = findCol("status", "stage", fallbackIdx = 15)
        val colCover = findCol("cover letter", fallbackIdx = 16)
        val colFolder = findCol("folder", "drive", fallbackIdx = 17)
        val colLevel = findCol("level", "degree", "track", fallbackIdx = -1)

        val dataRows = if (looksLikeHeader) rows.drop(1) else rows
        return dataRows.mapNotNull { row ->
            fun at(i: Int) = if (i in row.indices) row[i].trim() else ""
            val title = at(colTitle).ifBlank { at(0) }
            if (title.isBlank()) return@mapNotNull null

            val locRaw = at(colLoc).ifBlank { "Munich, Germany" }
            val parts = locRaw.split(",").map { it.trim() }.filter { it.isNotBlank() }
            val city = if (parts.size >= 2) parts.dropLast(1).joinToString(", ") else parts.firstOrNull() ?: "City"
            val country = parts.lastOrNull() ?: "Germany"
            val (defCur, defTax) = COUNTRY_TAX_DEFAULTS[country.lowercase()] ?: ("EUR" to 28.0)

            val grossRaw = at(colGross)
            val (parsedCur, parsedGross) = parseSalary(grossRaw, defCur)
            val parsedTax = Regex("(\\d+(?:\\.\\d+)?)").find(at(colTax))?.groupValues?.getOrNull(1)?.toDoubleOrNull() ?: defTax

            val lvl = when {
                colLevel >= 0 && at(colLevel).isNotBlank() -> normalizeLevel(at(colLevel))
                else -> detectLevel(title)
            }

            ImportedPositionDraft(
                level = lvl,
                positionTitle = title,
                institution = at(colInst).ifBlank { "Verify Institution" },
                piOrLab = at(colPi).ifBlank { "PI / Lab Group" },
                city = city,
                country = country,
                researchDomain = at(colDomain).ifBlank { "Life Sciences / Biophysics" },
                sourcePlatform = at(colSrc).ifBlank { defaultSource },
                currency = parsedCur,
                grossAnnualLocal = parsedGross,
                taxDeductionPct = parsedTax.coerceIn(0.0, 60.0),
                matchingSkills = at(colSkills).ifBlank { "Verify required skills on listing" },
                applicationDeadline = at(colDl).ifBlank { "Rolling / Verify" },
                applicationLink = at(colUrl).ifBlank { TrackedPosition.MASTER_SHEET_URL },
                applicationStatus = at(colStatus).ifBlank { "Discovered" },
                coverLetterHint = at(colCover),
                folderHint = at(colFolder),
            )
        }
    }

    private fun extractSingleTextDraft(text: String, sourceLabel: String, defaultLink: String): ImportedPositionDraft {
        val low = text.lowercase()
        val url = defaultLink.ifBlank {
            Regex("https?://[^\\s)\\]>\"']+").find(text)?.value ?: TrackedPosition.MASTER_SHEET_URL
        }
        val pi = Regex("(?:Prof\\.?\\s*(?:Dr\\.?)?|Dr\\.?|PI\\s*[:\\-])\\s*([A-Z][A-Za-z.\\-]+(?:\\s+[A-Z][A-Za-z.\\-]+){0,2})")
            .find(text)?.value?.trim()?.take(48) ?: "Hiring PI / Group"
        val inst = Regex("([A-Z][A-Za-z&.,'\\- ]{3,45}(?:University|Institute|ETH|EPFL|EMBL|MPI|Max Planck|MIT|NUS|CNRS|College))")
            .find(text)?.value?.trim()?.take(60) ?: "See listing (${sourceLabel.take(24)})"
        val countryMatch = COUNTRY_TAX_DEFAULTS.keys.firstOrNull { low.contains(it) } ?: "germany"
        val countryName = countryMatch.replaceFirstChar { it.uppercase() }
        val (defCur, defTax) = COUNTRY_TAX_DEFAULTS[countryMatch] ?: ("EUR" to 28.0)
        val (cur, gross) = parseSalary(text, defCur)
        val dl = Regex("(\\d{4}-\\d{2}-\\d{2}|(?:Jan|Feb|Mar|Apr|May|Jun|Jul|Aug|Sep|Oct|Nov|Dec)[a-z]*\\s+\\d{1,2},?\\s+\\d{4})", RegexOption.IGNORE_CASE)
            .find(text)?.value ?: "Rolling / Verify"
        val title = text.lines().firstOrNull { it.trim().length in 10..110 }?.trim()
            ?: "Imported ${detectLevel(text)} Position"
        val detectedDomains = CvParser.DOMAIN_ONTOLOGY.entries
            .filter { (_, kws) -> kws.any { kw -> low.contains(kw) } }
            .map { it.key }
            .take(4)
            .ifEmpty { listOf("Biophysics / Life Sciences") }

        return ImportedPositionDraft(
            level = detectLevel(text),
            positionTitle = title,
            institution = inst,
            piOrLab = pi,
            city = countryName,
            country = countryName,
            researchDomain = detectedDomains.joinToString(", "),
            sourcePlatform = sourceLabel.take(32),
            currency = cur,
            grossAnnualLocal = gross,
            taxDeductionPct = defTax,
            matchingSkills = detectedDomains.joinToString(", "),
            applicationDeadline = dl,
            applicationLink = url,
        )
    }

    private fun parseSalary(raw: String, defaultCurrency: String): Pair<String, Double> {
        val cur = when {
            raw.contains("CHF", true) -> "CHF"
            raw.contains("S$") || raw.contains("SGD", true) -> "SGD"
            raw.contains("£") || raw.contains("GBP", true) -> "GBP"
            raw.contains("€") || raw.contains("EUR", true) -> "EUR"
            raw.contains("US$") || raw.contains("$") || raw.contains("USD", true) -> "USD"
            raw.contains("¥") || raw.contains("JPY", true) -> "JPY"
            raw.contains("₹") || raw.contains("INR", true) -> "INR"
            else -> defaultCurrency
        }
        val numMatch = Regex("(\\d{1,3}(?:,\\d{3})+|\\d+(?:\\.\\d+)?)\\s*([kKmM])?").find(raw)
        var v = numMatch?.groupValues?.getOrNull(1)?.replace(",", "")?.toDoubleOrNull() ?: 60000.0
        val suffix = numMatch?.groupValues?.getOrNull(2)?.lowercase().orEmpty()
        if (suffix == "k") v *= 1000.0
        if (suffix == "m") v *= 1_000_000.0
        // If looks like monthly pay (e.g., €2,500–€9,000), convert to annual
        if (raw.contains("/mo", true) || raw.contains("month", true) || (v in 500.0..12000.0 && cur != "INR")) {
            if (cur != "JPY") v *= 12.0
        }
        return cur to if (v > 0) v else 60000.0
    }

    private fun detectLevel(text: String): String {
        val low = text.lowercase()
        return when {
            low.contains("startup") || low.contains("spinout") || low.contains("founding scientist") ||
                low.contains("seed stage") || low.contains("series a") || low.contains("wellfound") -> "Startups"
            low.contains("pharma") || low.contains("biotech") || low.contains("novartis") ||
                low.contains("roche") || low.contains("pfizer") || low.contains("biontech") ||
                low.contains("illumina") || low.contains("senior scientist") || low.contains("r&d scientist") -> "Industry"
            low.contains("assistant professor") || low.contains("associate professor") ||
                low.contains("tenure") || low.contains("group leader") ||
                low.contains("principal investigator") || low.contains("faculty position") ||
                low.contains("lecturer") || low.contains("reader") -> "Faculty"
            low.contains("postdoc") || low.contains("research fellow") || low.contains("research associate") -> "Postdoc"
            low.contains("phd") || low.contains("doctoral") -> "PhD"
            low.contains("master") || low.contains("msc") -> "Masters"
            low.contains("bachelor") || low.contains("bsc") || low.contains("btech") || low.contains("undergrad") -> "Bachelors"
            else -> "Postdoc"
        }
    }

    private fun normalizeLevel(raw: String): String = when {
        raw.contains("start", true) || raw.contains("spin", true) -> "Startups"
        raw.contains("ind", true) || raw.contains("pharma", true) || raw.contains("bio", true) -> "Industry"
        raw.contains("fac", true) || raw.contains("prof", true) || raw.contains("pi", true) || raw.contains("group leader", true) || raw.contains("tenure", true) -> "Faculty"
        raw.contains("phd", true) || raw.contains("doc", true) -> "PhD"
        raw.contains("msc", true) || raw.contains("master", true) -> "Masters"
        raw.contains("bsc", true) || raw.contains("bach", true) || raw.contains("under", true) -> "Bachelors"
        else -> "Postdoc"
    }

    private fun queryFileName(context: Context, uri: Uri): String? = runCatching {
        context.contentResolver.query(uri, null, null, null, null)?.use { c ->
            val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0 && c.moveToFirst()) c.getString(idx) else null
        }
    }.getOrNull()
}
