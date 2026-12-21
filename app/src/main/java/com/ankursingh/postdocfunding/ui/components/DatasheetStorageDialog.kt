package com.ankursingh.postdocfunding.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.ankursingh.postdocfunding.data.CompareItem
import com.ankursingh.postdocfunding.data.DatasheetColumn
import com.ankursingh.postdocfunding.data.DatasheetLayoutPrefs
import com.ankursingh.postdocfunding.data.DatasheetRow
import com.ankursingh.postdocfunding.data.ExportArtifactType
import com.ankursingh.postdocfunding.data.StorageScheduleConfig
import com.ankursingh.postdocfunding.data.TrackedPosition
import com.ankursingh.postdocfunding.ui.theme.ScientificColors
import com.ankursingh.postdocfunding.util.Formatters
import com.ankursingh.postdocfunding.util.StorageArchiveManager
import com.ankursingh.postdocfunding.util.WorkbookExporter
import java.time.LocalDate

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DatasheetStorageDialog(
    initialTab: Int = 0,
    rows: List<DatasheetRow>,
    positions: List<TrackedPosition>,
    compareItems: List<CompareItem>,
    layoutPrefs: DatasheetLayoutPrefs,
    storageConfig: StorageScheduleConfig,
    isBusy: Boolean,
    onMoveColumn: (Int, Int) -> Unit,
    onMoveRow: (String, Int) -> Unit,
    onResetLayout: () -> Unit,
    onUpdateScheduleConfig: (StorageScheduleConfig) -> Unit,
    onRefreshWeeklyCsvNow: () -> Unit,
    onRefreshDailyExcelNow: () -> Unit,
    onToast: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var activeTab by remember { mutableIntStateOf(initialTab) }
    var search by remember { mutableStateOf("") }
    var filterMode by remember { mutableStateOf("All") } // "All" | "Upcoming" | "Outdated"
    var reorderMode by remember { mutableStateOf(false) }
    var pendingSaveType by remember { mutableStateOf<ExportArtifactType?>(null) }
    var displayLimit by remember { mutableIntStateOf(40) }

    val orderedCols = remember(layoutPrefs.columnOrder) { DatasheetColumn.orderedFrom(layoutPrefs.columnOrder) }

    val filteredRows = remember(rows, search, filterMode) {
        rows.filter { r ->
            val modeOk = when (filterMode) {
                "Upcoming" -> !r.isOutdated
                "Outdated" -> r.isOutdated
                else -> true
            }
            val q = search.trim().lowercase()
            val qOk = q.isEmpty() ||
                r.title.lowercase().contains(q) ||
                r.institution.lowercase().contains(q) ||
                r.location.lowercase().contains(q) ||
                r.sourceOrLevel.lowercase().contains(q)
            modeOk && qOk
        }
    }

    val salaries = remember(rows) { rows.map { it.netMonthlyInr }.filter { it > 0.0 } }
    val minSal = remember(salaries) { salaries.minOrNull() ?: 0.0 }
    val maxSal = remember(salaries) { salaries.maxOrNull() ?: 0.0 }
    val outdatedCount = remember(rows) { rows.count { it.isOutdated } }
    val upcomingCount = remember(rows) { rows.count { !it.isOutdated } }

    val saveLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("*/*"),
    ) { uri ->
        val t = pendingSaveType
        if (uri != null && t != null) {
            runCatching {
                val bytes = StorageArchiveManager.generateExportBytes(t, rows, orderedCols, positions, compareItems)
                val ok = StorageArchiveManager.writeBytesToUri(context, uri, bytes)
                onToast(if (ok) "Saved ${t.label} (${StorageArchiveManager.formatBytes(bytes.size.toLong())})" else "Could not write file.")
            }.onFailure { e ->
                onToast("Export failed: ${e.message ?: "unknown error"}")
            }
        }
        pendingSaveType = null
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.97f)
                .fillMaxHeight(0.94f)
                .border(1.dp, ScientificColors.Cyan.copy(alpha = 0.55f), RoundedCornerShape(16.dp)),
            shape = RoundedCornerShape(16.dp),
            color = ScientificColors.BgObsidian,
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ScientificColors.BgElevated)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.TableChart, contentDescription = null, tint = ScientificColors.Emerald, modifier = Modifier.size(20.dp))
                        Column {
                            Text(
                                "Datasheet, CSV & Daily IST Excel",
                                color = ScientificColors.TextPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                "${rows.size} entries • $upcomingCount upcoming (Black) • $outdatedCount outdated (Red) • ${compareItems.size} ticked compare",
                                color = ScientificColors.TextSecondary,
                                fontSize = 9.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = ScientificColors.TextSecondary)
                    }
                }

                PrimaryTabRow(
                    selectedTabIndex = activeTab,
                    containerColor = ScientificColors.BgCard,
                    contentColor = ScientificColors.Cyan,
                ) {
                    Tab(selected = activeTab == 0, onClick = { activeTab = 0 }, text = { Text("Datasheet", fontSize = 11.sp, fontWeight = FontWeight.SemiBold) })
                    Tab(selected = activeTab == 1, onClick = { activeTab = 1 }, text = { Text("Export & Compare", fontSize = 11.sp, fontWeight = FontWeight.SemiBold) })
                    Tab(selected = activeTab == 2, onClick = { activeTab = 2 }, text = { Text("Auto-Storage", fontSize = 11.sp, fontWeight = FontWeight.SemiBold) })
                }

                when (activeTab) {
                    0 -> {
                        // TAB 1: Interactive Color-Coded Reshufflable Datasheet
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            // Color Legend Strip
                            ColorLegendStrip()

                            // Toolbar
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                OutlinedTextField(
                                    value = search,
                                    onValueChange = {
                                        search = it
                                        displayLimit = 40
                                    },
                                    placeholder = { Text("Filter title, lab, country…", fontSize = 10.5.sp) },
                                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(15.dp)) },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                )
                                FilterChip(
                                    selected = reorderMode,
                                    onClick = { reorderMode = !reorderMode },
                                    label = { Text(if (reorderMode) "Done" else "Reorder", fontSize = 10.sp) },
                                    leadingIcon = { Icon(Icons.Default.SwapVert, contentDescription = null, modifier = Modifier.size(14.dp)) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = ScientificColors.AmberDim,
                                        selectedLabelColor = ScientificColors.Amber,
                                    ),
                                )
                                IconButton(
                                    onClick = onResetLayout,
                                    modifier = Modifier.size(34.dp),
                                ) {
                                    Icon(Icons.Default.RestartAlt, contentDescription = "Reset column & row order", tint = ScientificColors.TextSecondary, modifier = Modifier.size(18.dp))
                                }
                            }

                            // Status Filter Chips
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                listOf("All" to rows.size, "Upcoming" to upcomingCount, "Outdated" to outdatedCount).forEach { (label, cnt) ->
                                    FilterChip(
                                        selected = filterMode == label,
                                        onClick = { filterMode = label },
                                        label = { Text("$label ($cnt)", fontSize = 9.5.sp) },
                                    )
                                }
                                if (reorderMode) {
                                    Text(
                                        "Use ◀ ▶ on headers & ▲ ▼ on rows — saved automatically!",
                                        color = ScientificColors.Amber,
                                        fontSize = 9.sp,
                                    )
                                }
                            }

                            // Column Reorder Strip when reorderMode is active
                            if (reorderMode) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(ScientificColors.BgCard)
                                        .border(0.75.dp, ScientificColors.Amber.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                                        .horizontalScroll(rememberScrollState())
                                        .padding(horizontal = 6.dp, vertical = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text("COLS:", color = ScientificColors.Amber, fontSize = 8.5.sp, fontWeight = FontWeight.Bold)
                                    orderedCols.forEachIndexed { idx, col ->
                                        Row(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(ScientificColors.BgElevated)
                                                .border(0.5.dp, ScientificColors.Border, RoundedCornerShape(6.dp))
                                                .padding(horizontal = 4.dp, vertical = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            if (idx > 0) {
                                                Icon(
                                                    Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                                    contentDescription = "Move column left",
                                                    tint = ScientificColors.Cyan,
                                                    modifier = Modifier
                                                        .size(16.dp)
                                                        .clickable { onMoveColumn(idx, idx - 1) },
                                                )
                                            }
                                            Text(col.label, color = ScientificColors.TextPrimary, fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
                                            if (idx < orderedCols.lastIndex) {
                                                Icon(
                                                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                                    contentDescription = "Move column right",
                                                    tint = ScientificColors.Cyan,
                                                    modifier = Modifier
                                                        .size(16.dp)
                                                        .clickable { onMoveColumn(idx, idx + 1) },
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // Color-Coded Horizontally & Vertically Scrollable Grid
                            val hScroll = rememberScrollState()
                            val shownRows = filteredRows.take(displayLimit)

                            HorizontalScrollWheelBar(scrollState = hScroll, label = "Cols")

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .border(1.dp, ScientificColors.Border, RoundedCornerShape(8.dp)),
                            ) {
                                // Sticky Header synced to hScroll
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(Color(0xFF0B1930))
                                        .horizontalScroll(hScroll)
                                        .padding(vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(modifier = Modifier.width(if (reorderMode) 64.dp else 34.dp).padding(horizontal = 4.dp)) {
                                        Text("#", color = Color.White, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                                    }
                                    orderedCols.forEach { col ->
                                        Box(modifier = Modifier.width(col.widthDp.dp).padding(horizontal = 6.dp)) {
                                            Text(
                                                col.label,
                                                color = Color.White,
                                                fontSize = 9.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }

                                // Rows
                                LazyColumn(modifier = Modifier.fillMaxSize()) {
                                    itemsIndexed(shownRows, key = { _, r -> r.rowKey }) { idx, r ->
                                        val rowBg = when {
                                            r.isOutdated -> Color(0xFFFFEBEE) // Soft red bg for outdated
                                            idx % 2 == 0 -> Color(0xFFFFFFFF) // White bg so upcoming BLACK font pops
                                            else -> Color(0xFFF4F6F9)
                                        }
                                        val rowFg = if (r.isOutdated) Color(0xFFC62828) else Color(0xFF000000)
                                        val salPair = WorkbookExporter.salaryColorsArgb(r.netMonthlyInr, minSal, maxSal)

                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(rowBg)
                                                .border(0.4.dp, Color(0xFFD0D7DE))
                                                .horizontalScroll(hScroll)
                                                .padding(vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Row(
                                                modifier = Modifier.width(if (reorderMode) 64.dp else 34.dp).padding(horizontal = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(1.dp),
                                            ) {
                                                Text("${idx + 1}", color = rowFg, fontSize = 9.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                                                if (reorderMode) {
                                                    Column {
                                                        Icon(
                                                            Icons.Default.KeyboardArrowUp,
                                                            contentDescription = "Move row up",
                                                            tint = Color(0xFF0B1930),
                                                            modifier = Modifier.size(14.dp).clickable { onMoveRow(r.rowKey, -1) },
                                                        )
                                                        Icon(
                                                            Icons.Default.KeyboardArrowDown,
                                                            contentDescription = "Move row down",
                                                            tint = Color(0xFF0B1930),
                                                            modifier = Modifier.size(14.dp).clickable { onMoveRow(r.rowKey, +1) },
                                                        )
                                                    }
                                                }
                                            }
                                            orderedCols.forEach { col ->
                                                val isSalCol = col == DatasheetColumn.SALARY_INR || col == DatasheetColumn.GROSS_ANNUAL_INR
                                                val cellBg = if (isSalCol && salPair != null) Color(salPair.first) else Color.Transparent
                                                val cellFg = if (isSalCol && salPair != null) Color(salPair.second) else rowFg
                                                Box(
                                                    modifier = Modifier
                                                        .width(col.widthDp.dp)
                                                        .padding(horizontal = 4.dp)
                                                        .clip(RoundedCornerShape(4.dp))
                                                        .background(cellBg)
                                                        .padding(horizontal = 4.dp, vertical = 2.dp),
                                                ) {
                                                    Text(
                                                        r.valueFor(col),
                                                        color = cellFg,
                                                        fontSize = 9.5.sp,
                                                        fontWeight = if (isSalCol || col == DatasheetColumn.TITLE || r.isOutdated) FontWeight.SemiBold else FontWeight.Normal,
                                                        fontFamily = if (isSalCol || col == DatasheetColumn.DISCOVERED_DATE || col == DatasheetColumn.INCORPORATED_DATE) FontFamily.Monospace else FontFamily.SansSerif,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    if (filteredRows.size > shownRows.size) {
                                        item {
                                            Box(
                                                modifier = Modifier.fillMaxWidth().padding(10.dp),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                OutlinedButton(onClick = { displayLimit += 50 }) {
                                                    Text("Load +50 rows (${shownRows.size}/${filteredRows.size})", fontSize = 11.sp)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        // TAB 2: Export & Short / Extended Comparative Exports
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            item {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(ScientificColors.CyanDim)
                                        .border(0.75.dp, ScientificColors.Cyan, RoundedCornerShape(10.dp))
                                        .padding(10.dp),
                                ) {
                                    Text(
                                        "Export all gathered Fellowships, Positions, and your Short & Extended Comparative tables (${compareItems.size} ticked items). Color-coded .xlsx files open directly in Microsoft Excel, LibreOffice Calc & Google Sheets (via Drive/Sheets).",
                                        color = ScientificColors.TextPrimary,
                                        fontSize = 10.5.sp,
                                        lineHeight = 14.sp,
                                    )
                                }
                            }
                            itemsIndexed(ExportArtifactType.entries) { _, artifact ->
                                val isCompareArtifact = artifact.id.startsWith("cmp_")
                                val needsCompareHint = isCompareArtifact && compareItems.isEmpty()
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(ScientificColors.BgCard)
                                        .border(1.dp, if (artifact == ExportArtifactType.FULL_XLSX) ScientificColors.Emerald else ScientificColors.Border, RoundedCornerShape(10.dp))
                                        .padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(artifact.label, color = ScientificColors.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                        Text(
                                            ".${artifact.extension.uppercase()}",
                                            color = if (artifact.extension == "xlsx") ScientificColors.Emerald else ScientificColors.Cyan,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(if (artifact.extension == "xlsx") ScientificColors.EmeraldDim else ScientificColors.CyanDim)
                                                .padding(horizontal = 5.dp, vertical = 2.dp),
                                        )
                                    }
                                    Text(artifact.description, color = ScientificColors.TextSecondary, fontSize = 9.5.sp, lineHeight = 13.sp)
                                    if (needsCompareHint) {
                                        Text("Tip: Tick 2–10 items via Compare Mode first so this sheet is populated.", color = ScientificColors.Amber, fontSize = 9.sp)
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = {
                                                pendingSaveType = artifact
                                                saveLauncher.launch("FellowLift_${artifact.id}_${Formatters.backupFileTimestamp()}.${artifact.extension}")
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = ScientificColors.Emerald, contentColor = ScientificColors.BgObsidian),
                                            modifier = Modifier.height(34.dp),
                                        ) {
                                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(14.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Save File", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                runCatching {
                                                    val stamp = Formatters.backupFileTimestamp()
                                                    val bytes = StorageArchiveManager.generateExportBytes(artifact, rows, orderedCols, positions, compareItems)
                                                    StorageArchiveManager.shareBytes(
                                                        context = context,
                                                        fileName = "FellowLift_${artifact.id}_$stamp.${artifact.extension}",
                                                        mimeType = artifact.mimeType,
                                                        bytes = bytes,
                                                        chooserTitle = "Share ${artifact.label}",
                                                    )
                                                }.onFailure { e ->
                                                    onToast("Share failed: ${e.message ?: "unknown error"}")
                                                }
                                            },
                                            modifier = Modifier.height(34.dp),
                                        ) {
                                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(14.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Share / Sheets", fontSize = 10.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    2 -> {
                        // TAB 3: Weekly CSV Storage & Daily 12:00 AM IST Excel Schedule
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            item { ColorLegendStrip() }

                            item {
                                ScheduleCard(
                                    title = "Weekly CSV Device Storage",
                                    subtitle = "Automatically records all Fellowships, Positions & dates into CSV on device storage every 7 days.",
                                    enabled = storageConfig.csvWeeklyEnabled,
                                    onToggle = { onUpdateScheduleConfig(storageConfig.copy(csvWeeklyEnabled = it)) },
                                    stats = listOf(
                                        "Schedule" to "Every 7 days (persisted JobScheduler)",
                                        "Last Updated" to storageConfig.lastCsvTimestamp,
                                        "Records Stored" to "${storageConfig.lastCsvRowCount} rows",
                                        "File Size" to StorageArchiveManager.formatBytes(storageConfig.lastCsvSizeBytes),
                                        "Path" to "fellowlift_storage/fellowlift_master_weekly.csv",
                                    ),
                                    actionLabel = if (isBusy) "Updating…" else "Update CSV Now",
                                    onAction = onRefreshWeeklyCsvNow,
                                    accent = ScientificColors.Cyan,
                                    enabledAction = !isBusy,
                                )
                            }

                            item {
                                ScheduleCard(
                                    title = "Daily 12:00 AM IST Excel (.xlsx) Sync",
                                    subtitle = "Rebuilds the color-coded 4-sheet Excel workbook every night at 12:00 AM IST (Asia/Kolkata). Outdated = Red, Upcoming = Black font, Salaries = Green→Yellow→Red.",
                                    enabled = storageConfig.excelDailyIstEnabled,
                                    onToggle = { onUpdateScheduleConfig(storageConfig.copy(excelDailyIstEnabled = it)) },
                                    stats = listOf(
                                        "Next Run" to storageConfig.nextMidnightIstLabel(),
                                        "Last Run (IST)" to storageConfig.lastExcelTimestampIst,
                                        "Records Stored" to "${storageConfig.lastExcelRowCount} rows (4 sheets)",
                                        "File Size" to StorageArchiveManager.formatBytes(storageConfig.lastExcelSizeBytes),
                                        "Path" to "fellowlift_storage/fellowlift_daily_ist.xlsx",
                                    ),
                                    actionLabel = if (isBusy) "Building .xlsx…" else "Update Excel Now",
                                    onAction = onRefreshDailyExcelNow,
                                    accent = ScientificColors.Emerald,
                                    enabledAction = !isBusy,
                                )
                            }

                            item {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(ScientificColors.AmberDim)
                                        .border(0.75.dp, ScientificColors.Amber, RoundedCornerShape(10.dp))
                                        .padding(10.dp),
                                ) {
                                    Text(
                                        "Honesty Note: Standalone Android writes a real color-coded .xlsx Excel file locally on-device every day at 12:00 AM IST (with catch-up on app open if asleep). For cloud Google Sheets live sync without local upload, use 'Share / Sheets' in Export Tab.",
                                        color = ScientificColors.TextPrimary,
                                        fontSize = 9.5.sp,
                                        lineHeight = 13.5.sp,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColorLegendStrip() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(ScientificColors.BgCard)
            .border(0.5.dp, ScientificColors.Border, RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(modifier = Modifier.size(10.dp).clip(RoundedCornerShape(2.dp)).background(Color(0xFFC62828)))
                Text("Outdated (Red)", color = Color(0xFFEF5350), fontSize = 9.sp, fontWeight = FontWeight.Bold)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(modifier = Modifier.size(10.dp).clip(RoundedCornerShape(2.dp)).background(Color.White).border(0.5.dp, Color.Gray, RoundedCornerShape(2.dp)))
                Text("Upcoming (Black Font)", color = ScientificColors.TextPrimary, fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Salary:", color = ScientificColors.TextMuted, fontSize = 9.sp)
                Box(
                    modifier = Modifier
                        .width(68.dp)
                        .height(10.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFFA5D6A7), Color(0xFFFFF59D), Color(0xFFFFCDD2)),
                            ),
                        ),
                )
                Text("High → Mid → Low", color = ScientificColors.TextSecondary, fontSize = 8.5.sp)
            }
        }
    }
}

@Composable
private fun ScheduleCard(
    title: String,
    subtitle: String,
    enabled: Boolean,
    onToggle: (Boolean) -> Unit,
    stats: List<Pair<String, String>>,
    actionLabel: String,
    onAction: () -> Unit,
    accent: Color,
    enabledAction: Boolean,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(ScientificColors.BgCard)
            .border(1.dp, accent.copy(alpha = if (enabled) 0.7f else 0.25f), RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = ScientificColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Text(subtitle, color = ScientificColors.TextSecondary, fontSize = 9.5.sp, lineHeight = 13.sp)
            }
            Switch(checked = enabled, onCheckedChange = onToggle)
        }
        stats.forEach { (k, v) ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(k, color = ScientificColors.TextMuted, fontSize = 9.5.sp)
                Text(v, color = ScientificColors.TextPrimary, fontSize = 9.5.sp, fontFamily = FontFamily.Monospace, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Button(
            onClick = onAction,
            enabled = enabledAction,
            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = ScientificColors.BgObsidian),
            modifier = Modifier.fillMaxWidth().height(36.dp),
        ) {
            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(6.dp))
            Text(actionLabel, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
    }
}
