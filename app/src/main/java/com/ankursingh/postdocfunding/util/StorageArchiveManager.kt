package com.ankursingh.postdocfunding.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.ankursingh.postdocfunding.data.CompareItem
import com.ankursingh.postdocfunding.data.DatasheetColumn
import com.ankursingh.postdocfunding.data.DatasheetRow
import com.ankursingh.postdocfunding.data.ExportArtifactType
import com.ankursingh.postdocfunding.data.FundingRepository
import com.ankursingh.postdocfunding.data.StorageScheduleConfig
import com.ankursingh.postdocfunding.data.TrackedPosition
import com.ankursingh.postdocfunding.data.UserPrefsStore
import java.io.File
import java.time.LocalDate

/**
 * Manages FellowLift's persistent on-device CSV & color-coded Excel (.xlsx) archives:
 * - Weekly rolling CSV (`fellowlift_storage/fellowlift_master_weekly.csv`)
 * - Daily 12:00 AM IST Excel workbook (`fellowlift_storage/fellowlift_daily_ist.xlsx`)
 * - On-demand Short/Extended Comparative & Master exports via SAF or FileProvider Share Sheet
 */
object StorageArchiveManager {
    private const val DIR_NAME = "fellowlift_storage"
    private const val WEEKLY_CSV_FILE = "fellowlift_master_weekly.csv"
    private const val DAILY_EXCEL_FILE = "fellowlift_daily_ist.xlsx"
    private const val SHORT_CMP_CSV_FILE = "fellowlift_compare_short.csv"
    private const val EXT_CMP_CSV_FILE = "fellowlift_compare_extended.csv"

    fun storageDir(context: Context): File = File(context.filesDir, DIR_NAME).apply { mkdirs() }
    fun weeklyCsvFile(context: Context): File = File(storageDir(context), WEEKLY_CSV_FILE)
    fun dailyExcelFile(context: Context): File = File(storageDir(context), DAILY_EXCEL_FILE)

    /** Builds unified datasheet rows directly from persisted preferences (safe for background jobs & receivers!). */
    fun buildSnapshotFromPrefs(context: Context): Triple<List<DatasheetRow>, List<DatasheetColumn>, Pair<List<TrackedPosition>, List<CompareItem>>> {
        val prefs = UserPrefsStore(context)
        val profileId = prefs.loadActiveProfileId()
        val dataset = FundingRepository.loadDataset(context)
        val customPrograms = prefs.loadCustomPrograms(profileId)
        val allPrograms = dataset.programs + customPrograms
        val trackers = prefs.loadTrackers(profileId)
        val positions = prefs.loadTrackedPositions(profileId)
        val layout = prefs.loadDatasheetLayout(profileId)
        val progIncDates = prefs.loadProgramIncorporatedDates(profileId)
        val defaultInc = dataset.meta.referenceDate.ifBlank { LocalDate.now().toString() }
        val fxOverrides = prefs.loadFxOverrides(profileId)
        val compareKeys = prefs.loadCompareKeys(profileId)
        val profile = prefs.loadProfiles().find { it.id == profileId } ?: prefs.loadProfiles().first()

        val today = LocalDate.now()
        val rows = mutableListOf<DatasheetRow>()
        val compareItems = mutableListOf<CompareItem>()

        allPrograms.forEach { p ->
            val fx = fxOverrides[p.currency] ?: dataset.fxToInr[p.currency] ?: 1.0
            val netMoInr = p.netMonthlyLocal * fx
            val grossYrInr = p.grossAnnualLocal * fx
            val iso = p.deadlineDate
            val isOutdated = !iso.isNullOrBlank() && runCatching { LocalDate.parse(iso).isBefore(today) }.getOrDefault(false)
            val isUpcoming = !iso.isNullOrBlank() && !isOutdated
            val tr = trackers[p.id]
            val discDate = p.discoveredDate.ifBlank { defaultInc }
            val incDate = progIncDates[p.id] ?: p.incorporatedDate.ifBlank { discDate }

            val row = DatasheetRow(
                rowKey = "prog_${p.id}",
                kind = "Fellowship",
                title = p.name,
                institution = p.funder,
                location = p.countryName,
                netMonthlyInr = netMoInr,
                grossAnnualInr = grossYrInr,
                netMonthlyLocalFormatted = "${p.currencySymbol}${"%.0f".format(p.netMonthlyLocal)}/mo",
                taxPct = p.effectiveTaxPct,
                deadline = iso ?: "Rolling",
                status = "${p.status}${if (tr != null && tr.stage.label != "Not Started") " • ${tr.stage.label}" else ""}",
                matchPct = p.fitScore,
                discoveredDate = discDate,
                incorporatedDate = incDate,
                sourceOrLevel = "${p.degreeLevel} • ${p.sourceOrigin}",
                isOutdated = isOutdated,
                isUpcoming = isUpcoming,
                url = p.url,
            )
            rows.add(row)

            if ("prog_${p.id}" in compareKeys) {
                compareItems.add(
                    CompareItem(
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
                        grossAnnualInr = grossYrInr,
                        taxPct = p.effectiveTaxPct,
                        netMonthlyLocal = p.netMonthlyLocal,
                        netMonthlyInr = netMoInr,
                        pppEquivInrMo = p.pppEquivIndiaInrMo,
                        savingsMonthlyInr = p.estSavingsMonthlyInr,
                        grantOrBonusNote = if (p.researchGrantAnnualInr > 0) "Grant/yr: ₹${"%.1f".format(p.researchGrantAnnualInr / 100_000.0)}L" else "Standard host support",
                        durationOrType = "${p.durationMonths} mo",
                        matchScore = p.fitScore,
                        deadline = iso ?: "Rolling",
                        statusOrStage = row.status,
                        eligibilityOrVisa = p.eligibilityIndian,
                        portableOrReloc = if (p.portable) "Portable Global" else "Host-bound",
                        skillsOrDomains = p.domainTags.joinToString(", ").ifBlank { p.category },
                        docsReadyLabel = "See Playbook",
                        url = p.url,
                        discoveredDate = discDate,
                        incorporatedDate = incDate,
                    ),
                )
            }
        }

        positions.forEach { pos ->
            val fx = fxOverrides[pos.currency] ?: dataset.fxToInr[pos.currency] ?: 1.0
            val outdated = pos.isDeadlinePast(today)
            val discDate = pos.dateDiscovered.ifBlank { defaultInc }
            val incDate = pos.dateIncorporated.ifBlank { discDate }
            val match = pos.matchScoreFor(profile)
            rows.add(
                DatasheetRow(
                    rowKey = "pos_${pos.id}",
                    kind = "Position",
                    title = pos.positionTitle,
                    institution = "${pos.piOrLab} • ${pos.institution}",
                    location = pos.location,
                    netMonthlyInr = pos.monthlyNetInr,
                    grossAnnualInr = pos.grossAnnualLocal * fx,
                    netMonthlyLocalFormatted = if (pos.monthlyNetLocal > 0) "${pos.currencySymbol}${"%.0f".format(pos.monthlyNetLocal)}/mo" else pos.statedGrossSalary,
                    taxPct = pos.taxDeductionPct,
                    deadline = pos.applicationDeadline,
                    status = pos.applicationStatus,
                    matchPct = match,
                    discoveredDate = discDate,
                    incorporatedDate = incDate,
                    sourceOrLevel = "${pos.level} • ${pos.sourcePlatform}",
                    isOutdated = outdated,
                    isUpcoming = !outdated,
                    url = pos.applicationLink,
                ),
            )
            if ("pos_${pos.id}" in compareKeys) {
                compareItems.add(
                    CompareItem.fromPosition(
                        pos = pos,
                        matchScore = match,
                        docsReady = "${pos.readyDocs.size} docs ready",
                        fxToInr = fx,
                    ).copy(discoveredDate = discDate, incorporatedDate = incDate),
                )
            }
        }

        // Apply custom row order if user reshuffled
        val orderedRows = applyRowOrder(rows, layout.rowOrder)
        val orderedCols = DatasheetColumn.orderedFrom(layout.columnOrder)
        return Triple(orderedRows, orderedCols, positions to compareItems)
    }

    fun applyRowOrder(rows: List<DatasheetRow>, savedOrder: List<String>): List<DatasheetRow> {
        if (savedOrder.isEmpty()) return rows
        val idxMap = savedOrder.withIndex().associate { it.value to it.index }
        return rows.sortedWith(compareBy { idxMap[it.rowKey] ?: Int.MAX_VALUE })
    }

    /** Writes/updates the weekly CSV archive on device storage and persists stats. */
    fun updateWeeklyCsvArchive(context: Context): StorageScheduleConfig {
        val prefs = UserPrefsStore(context)
        val (rows, cols, extra) = buildSnapshotFromPrefs(context)
        val compareItems = extra.second
        val csv = WorkbookExporter.buildMasterCsv(rows, cols)
        val f = weeklyCsvFile(context)
        f.writeText(csv, Charsets.UTF_8)

        // Keep short & extended comparative CSVs mirrored too
        if (compareItems.isNotEmpty()) {
            File(storageDir(context), SHORT_CMP_CSV_FILE).writeText(WorkbookExporter.buildCompareCsv(compareItems, false), Charsets.UTF_8)
            File(storageDir(context), EXT_CMP_CSV_FILE).writeText(WorkbookExporter.buildCompareCsv(compareItems, true), Charsets.UTF_8)
        }

        val nowMs = System.currentTimeMillis()
        val updated = prefs.loadStorageScheduleConfig().copy(
            lastCsvUpdateEpochMs = nowMs,
            lastCsvTimestamp = StorageScheduleConfig.nowIstFormatted(nowMs),
            lastCsvRowCount = rows.size,
            lastCsvFilePath = f.absolutePath,
            lastCsvSizeBytes = f.length(),
        )
        prefs.saveStorageScheduleConfig(updated)
        return updated
    }

    /** Writes/updates the daily 12:00 AM IST color-coded Excel (.xlsx) workbook on device storage. */
    fun updateDailyIstExcelArchive(context: Context): StorageScheduleConfig {
        val prefs = UserPrefsStore(context)
        val (rows, cols, extra) = buildSnapshotFromPrefs(context)
        val (positions, compareItems) = extra
        val nowMs = System.currentTimeMillis()
        val tsIst = StorageScheduleConfig.nowIstFormatted(nowMs)
        val dateKeyIst = StorageScheduleConfig.nowIstDateKey(nowMs)

        val bytes = WorkbookExporter.buildFullWorkbookXlsx(
            datasheetRows = rows,
            columns = cols,
            positions = positions,
            compareItems = compareItems,
            metaTimestampIst = tsIst,
        )
        val f = dailyExcelFile(context)
        f.writeBytes(bytes)

        val updated = prefs.loadStorageScheduleConfig().copy(
            lastExcelUpdateEpochMs = nowMs,
            lastExcelTimestampIst = tsIst,
            lastExcelIstDateKey = dateKeyIst,
            lastExcelRowCount = rows.size,
            lastExcelFilePath = f.absolutePath,
            lastExcelSizeBytes = f.length(),
        )
        prefs.saveStorageScheduleConfig(updated)
        return updated
    }

    fun generateExportBytes(
        type: ExportArtifactType,
        rows: List<DatasheetRow>,
        cols: List<DatasheetColumn>,
        positions: List<TrackedPosition>,
        compareItems: List<CompareItem>,
    ): ByteArray {
        val tsIst = StorageScheduleConfig.nowIstFormatted()
        return when (type) {
            ExportArtifactType.FULL_XLSX -> WorkbookExporter.buildFullWorkbookXlsx(rows, cols, positions, compareItems, tsIst)
            ExportArtifactType.MASTER_CSV -> WorkbookExporter.buildMasterCsv(rows, cols).toByteArray(Charsets.UTF_8)
            ExportArtifactType.COMPARE_SHORT_CSV -> WorkbookExporter.buildCompareCsv(compareItems, extended = false).toByteArray(Charsets.UTF_8)
            ExportArtifactType.COMPARE_SHORT_XLSX -> WorkbookExporter.buildCompareOnlyXlsx(compareItems, extended = false)
            ExportArtifactType.COMPARE_EXTENDED_CSV -> WorkbookExporter.buildCompareCsv(compareItems, extended = true).toByteArray(Charsets.UTF_8)
            ExportArtifactType.COMPARE_EXTENDED_XLSX -> WorkbookExporter.buildCompareOnlyXlsx(compareItems, extended = true)
            ExportArtifactType.POSITIONS_CSV -> WorkbookExporter.buildPositionsCsv(positions).toByteArray(Charsets.UTF_8)
        }
    }

    fun writeBytesToUri(context: Context, uri: Uri, bytes: ByteArray): Boolean = runCatching {
        context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) } ?: return false
        true
    }.getOrDefault(false)

    fun shareBytes(context: Context, fileName: String, mimeType: String, bytes: ByteArray, chooserTitle: String) {
        val cacheDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(cacheDir, fileName)
        file.writeBytes(bytes)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, fileName)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, chooserTitle))
    }

    fun formatBytes(bytes: Long): String = when {
        bytes <= 0L -> "0 B"
        bytes < 1024L -> "$bytes B"
        bytes < 1024L * 1024L -> "${"%.1f".format(bytes / 1024.0)} KB"
        else -> "${"%.2f".format(bytes / (1024.0 * 1024.0))} MB"
    }
}
