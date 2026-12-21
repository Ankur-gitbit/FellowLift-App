package com.ankursingh.postdocfunding.ui.screens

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ankursingh.postdocfunding.data.ComputedProgramFinancials
import com.ankursingh.postdocfunding.data.Country
import com.ankursingh.postdocfunding.data.FundingProgram
import com.ankursingh.postdocfunding.data.ProgramTrackerRecord
import com.ankursingh.postdocfunding.data.SortColumn
import com.ankursingh.postdocfunding.data.TableFilterState
import com.ankursingh.postdocfunding.ui.components.ColumnFilterDialog
import com.ankursingh.postdocfunding.ui.components.ColumnHeaderCell
import com.ankursingh.postdocfunding.ui.components.HorizontalScrollWheelBar
import com.ankursingh.postdocfunding.ui.theme.ScientificColors
import com.ankursingh.postdocfunding.util.FellowshipPlaybookProvider
import com.ankursingh.postdocfunding.util.Formatters

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CountrySheetScreen(
    country: Country,
    allPrograms: List<FundingProgram>,
    filteredPrograms: List<FundingProgram>,
    filter: TableFilterState,
    cardViewMode: Boolean,
    computeFinancials: (FundingProgram) -> ComputedProgramFinancials,
    trackerFor: (String) -> ProgramTrackerRecord,
    compareKeys: Set<String> = emptySet(),
    compareSelectMode: Boolean = false,
    onToggleCompare: ((FundingProgram) -> Unit)? = null,
    onToggleCardView: () -> Unit,
    onUpdateFilter: ((TableFilterState) -> TableFilterState) -> Unit,
    onResetFilter: () -> Unit,
    onToggleSort: (SortColumn) -> Unit,
    onToggleBookmark: (String) -> Unit,
    onSelectProgram: (FundingProgram) -> Unit,
) {
    var filterDialogColumn by remember { mutableStateOf<SortColumn?>(null) }
    var showFilterDialog by remember { mutableStateOf(false) }

    val availableDomains = remember(allPrograms) {
        allPrograms.flatMap { it.domainTags }.distinct().sorted()
    }

    if (showFilterDialog) {
        ColumnFilterDialog(
            initialColumn = filterDialogColumn,
            filter = filter,
            availableDomains = availableDomains,
            onApply = { updated -> onUpdateFilter { updated } },
            onReset = onResetFilter,
            onDismiss = { showFilterDialog = false },
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Country Header Strip (compact sheet summary)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(ScientificColors.BgElevated)
                .border(0.5.dp, ScientificColors.Border)
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "${country.flag}  ${country.name} (${country.tier})",
                    color = ScientificColors.TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    "1 ${country.currency} = ₹${"%.2f".format(country.fxToInr)}  |  PPP ${"%.2f".format(country.stats.pppPriceRatioVsIndia)}× India",
                    color = ScientificColors.Cyan,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    maxLines = 1,
                )
            }
            Text(
                "${country.hubCity} • ${country.pastAppsCount} past apps • ${country.prospectiveLabsCount} prosp. labs • Eco ${country.ecosystemScore}/100",
                color = ScientificColors.TextSecondary,
                fontSize = 10.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                "🔬 ${country.microscopyStrength}",
                color = ScientificColors.TextMuted,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        // Search + View Toggle + Active Filter Chips Toolbar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(ScientificColors.BgObsidian)
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            OutlinedTextField(
                value = filter.searchQuery,
                onValueChange = { q -> onUpdateFilter { it.copy(searchQuery = q) } },
                placeholder = { Text("Search programs, PIs, labs…", fontSize = 11.5.sp) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(16.dp)) },
                trailingIcon = {
                    if (filter.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onUpdateFilter { it.copy(searchQuery = "") } }) {
                            Icon(Icons.Default.Clear, contentDescription = "Clear", modifier = Modifier.size(15.dp))
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (filter.activeFilterCount > 0) ScientificColors.AmberDim else ScientificColors.BgCard)
                    .border(1.dp, if (filter.activeFilterCount > 0) ScientificColors.Amber else ScientificColors.Border, RoundedCornerShape(8.dp))
                    .clickable {
                        filterDialogColumn = null
                        showFilterDialog = true
                    }
                    .padding(horizontal = 9.dp, vertical = 10.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(
                        Icons.Default.FilterList,
                        contentDescription = "Filters",
                        tint = if (filter.activeFilterCount > 0) ScientificColors.Amber else ScientificColors.TextSecondary,
                        modifier = Modifier.size(16.dp),
                    )
                    if (filter.activeFilterCount > 0) {
                        Text("${filter.activeFilterCount}", color = ScientificColors.Amber, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(ScientificColors.BgCard)
                    .border(1.dp, ScientificColors.Border, RoundedCornerShape(8.dp))
                    .clickable { onToggleCardView() }
                    .padding(10.dp),
            ) {
                Icon(
                    imageVector = if (cardViewMode) Icons.Default.TableChart else Icons.Default.ViewAgenda,
                    contentDescription = "Toggle table/card view",
                    tint = ScientificColors.Cyan,
                    modifier = Modifier.size(16.dp),
                )
            }
        }

        // Quick-filter chip bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "${filteredPrograms.size}/${allPrograms.size} rows",
                color = ScientificColors.TextMuted,
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace,
            )
            val openOnly = "Open Now" in filter.statuses
            FilterChip(
                selected = openOnly,
                onClick = {
                    onUpdateFilter {
                        it.copy(statuses = if (openOnly) it.statuses - "Open Now" else it.statuses + "Open Now")
                    }
                },
                label = { Text("Open Now", fontSize = 10.sp) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = ScientificColors.EmeraldDim,
                    selectedLabelColor = ScientificColors.Emerald,
                ),
            )
            val eligOnly = "Eligible" in filter.eligibilities
            FilterChip(
                selected = eligOnly,
                onClick = {
                    onUpdateFilter {
                        it.copy(eligibilities = if (eligOnly) it.eligibilities - "Eligible" else it.eligibilities + "Eligible")
                    }
                },
                label = { Text("Indian Eligible", fontSize = 10.sp) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = ScientificColors.CyanDim,
                    selectedLabelColor = ScientificColors.Cyan,
                ),
            )
            FilterChip(
                selected = filter.portableOnly,
                onClick = { onUpdateFilter { it.copy(portableOnly = !it.portableOnly) } },
                label = { Text("Portable", fontSize = 10.sp) },
            )
            FilterChip(
                selected = filter.bookmarkedOnly,
                onClick = { onUpdateFilter { it.copy(bookmarkedOnly = !it.bookmarkedOnly) } },
                label = { Text("Saved", fontSize = 10.sp) },
            )
            if (filter.activeFilterCount > 0) {
                FilterChip(
                    selected = false,
                    onClick = onResetFilter,
                    label = { Text("Clear", color = ScientificColors.Coral, fontSize = 10.sp) },
                )
            }
        }

        Spacer(Modifier.height(4.dp))

        if (filteredPrograms.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "No programs match your active column filters. Tap Clear to reset.",
                    color = ScientificColors.TextSecondary,
                    fontSize = 12.5.sp,
                )
            }
        } else if (cardViewMode) {
            // Clean Mobile Card View
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(filteredPrograms, key = { it.id }) { p ->
                    val f = computeFinancials(p)
                    val tr = trackerFor(p.id)
                    ProgramCard(
                        program = p,
                        fin = f,
                        tracker = tr,
                        inCompare = "prog_${p.id}" in compareKeys,
                        showCheckbox = compareSelectMode,
                        onToggleCompare = onToggleCompare?.let { cb -> { cb(p) } },
                        onBookmark = { onToggleBookmark(p.id) },
                        onClick = { onSelectProgram(p) },
                    )
                }
                item { Spacer(Modifier.height(16.dp)) }
            }
        } else {
            // Spreadsheet Data Table with Frozen First Column + Per-Column Sort & Filter Headers
            val hScroll = rememberScrollState()
            val vScroll = rememberScrollState()
            val rowHeight = 56.dp
            val frozenWidth = 165.dp

            val scrollableCols: List<Pair<SortColumn, Dp>> = listOf(
                SortColumn.FIT to 72.dp,
                SortColumn.STATUS to 98.dp,
                SortColumn.DEADLINE to 108.dp,
                SortColumn.NET_LOCAL to 106.dp,
                SortColumn.NET_INR to 102.dp,
                SortColumn.PPP_INR to 104.dp,
                SortColumn.SAVINGS_INR to 102.dp,
                SortColumn.GROSS_INR to 108.dp,
                SortColumn.TAX to 74.dp,
                SortColumn.RESEARCH_GRANT to 100.dp,
                SortColumn.DURATION to 78.dp,
                SortColumn.ELIGIBILITY to 96.dp,
                SortColumn.PRIORITY to 86.dp,
            )

            HorizontalScrollWheelBar(
                scrollState = hScroll,
                label = "Cols",
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp),
            )
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(vScroll),
            ) {
                // Frozen Column 1: Program Name + Funder
                Column(modifier = Modifier.width(frozenWidth)) {
                    ColumnHeaderCell(
                        column = SortColumn.PROGRAM,
                        width = frozenWidth,
                        activeSort = filter.sortColumn,
                        ascending = filter.sortAscending,
                        hasFilter = filter.searchQuery.isNotBlank() || filter.categories.isNotEmpty(),
                        onSort = { onToggleSort(SortColumn.PROGRAM) },
                        onFilter = {
                            filterDialogColumn = SortColumn.PROGRAM
                            showFilterDialog = true
                        },
                    )
                    filteredPrograms.forEachIndexed { idx, p ->
                        val bg = if (idx % 2 == 0) ScientificColors.BgElevated else ScientificColors.BgCard
                        val tr = trackerFor(p.id)
                        val inCmp = "prog_${p.id}" in compareKeys
                        Row(
                            modifier = Modifier
                                .width(frozenWidth)
                                .height(rowHeight)
                                .background(if (inCmp && compareSelectMode) ScientificColors.CyanDim.copy(alpha = 0.45f) else bg)
                                .border(0.5.dp, if (inCmp && compareSelectMode) ScientificColors.Cyan else ScientificColors.Border.copy(alpha = 0.65f))
                                .clickable {
                                    if (compareSelectMode && onToggleCompare != null) onToggleCompare(p) else onSelectProgram(p)
                                }
                                .padding(horizontal = 7.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (compareSelectMode && onToggleCompare != null) {
                                Checkbox(
                                    checked = inCmp,
                                    onCheckedChange = { onToggleCompare(p) },
                                    modifier = Modifier.size(24.dp).padding(end = 2.dp),
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = ScientificColors.Cyan,
                                        uncheckedColor = ScientificColors.TextSecondary,
                                        checkmarkColor = ScientificColors.BgObsidian,
                                    ),
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = p.name,
                                    color = ScientificColors.TextPrimary,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 2,
                                    lineHeight = 13.sp,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${if (p.isCustom) "📎 " else ""}${p.degreeLevel} • ${if (p.portable) "Global" else p.funder}",
                                    color = if (p.isCustom) ScientificColors.Violet else if (p.degreeLevel == "PhD") ScientificColors.Sky else ScientificColors.TextMuted,
                                    fontSize = 9.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (tr.bookmarked) {
                                Icon(
                                    Icons.Default.Bookmark,
                                    contentDescription = "Saved",
                                    tint = ScientificColors.Amber,
                                    modifier = Modifier.size(13.dp),
                                )
                            }
                        }
                    }
                }

                // Horizontally Scrollable Columns
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(hScroll),
                ) {
                    // Header row
                    Row {
                        scrollableCols.forEach { (col, width) ->
                            val hasColFilter = when (col) {
                                SortColumn.FIT -> filter.minFitScore > 0
                                SortColumn.STATUS -> filter.statuses.isNotEmpty()
                                SortColumn.NET_INR -> filter.minNetInrMo > 0
                                SortColumn.TAX -> filter.maxTaxPct < 100.0
                                SortColumn.ELIGIBILITY -> filter.eligibilities.isNotEmpty()
                                SortColumn.PRIORITY -> filter.priorities.isNotEmpty()
                                else -> false
                            }
                            ColumnHeaderCell(
                                column = col,
                                width = width,
                                activeSort = filter.sortColumn,
                                ascending = filter.sortAscending,
                                hasFilter = hasColFilter,
                                onSort = { onToggleSort(col) },
                                onFilter = {
                                    filterDialogColumn = col
                                    showFilterDialog = true
                                },
                            )
                        }
                    }

                    // Data rows
                    filteredPrograms.forEachIndexed { idx, p ->
                        val f = computeFinancials(p)
                        val inCmp = "prog_${p.id}" in compareKeys
                        val bg = if (inCmp && compareSelectMode) {
                            ScientificColors.CyanDim.copy(alpha = 0.35f)
                        } else if (idx % 2 == 0) {
                            ScientificColors.BgElevated
                        } else {
                            ScientificColors.BgCard
                        }
                        Row(
                            modifier = Modifier
                                .clickable {
                                    if (compareSelectMode && onToggleCompare != null) onToggleCompare(p) else onSelectProgram(p)
                                },
                        ) {
                            scrollableCols.forEach { (col, width) ->
                                DataCell(col, width, rowHeight, bg, p, f)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DataCell(
    col: SortColumn,
    width: Dp,
    height: Dp,
    bg: Color,
    p: FundingProgram,
    f: ComputedProgramFinancials,
) {
    val (text, color, mono) = when (col) {
        SortColumn.FIT -> Triple("${p.fitScore}%", if (p.fitScore >= 90) ScientificColors.Emerald else ScientificColors.Cyan, true)
        SortColumn.STATUS -> Triple(
            p.status,
            when (p.status) {
                "Open Now" -> ScientificColors.Emerald
                "Rolling" -> ScientificColors.Sky
                "Upcoming" -> ScientificColors.Cyan
                else -> ScientificColors.TextMuted
            },
            false,
        )
        SortColumn.DEADLINE -> Triple(
            "${Formatters.formatShortDate(p.deadlineDate)}\n${Formatters.countdownBadge(p.daysToDeadline)}",
            if (p.daysToDeadline != null && p.daysToDeadline in 0..45) ScientificColors.Coral else ScientificColors.TextPrimary,
            true,
        )
        SortColumn.NET_LOCAL -> Triple(Formatters.formatLocal(p.currencySymbol, f.netMonthlyLocal), ScientificColors.TextPrimary, true)
        SortColumn.NET_INR -> Triple(Formatters.formatInrLakhs(f.netMonthlyInr), ScientificColors.Cyan, true)
        SortColumn.PPP_INR -> Triple(Formatters.formatInrLakhs(f.pppEquivIndiaInrMo), ScientificColors.Violet, true)
        SortColumn.SAVINGS_INR -> Triple(
            Formatters.formatInrLakhs(f.savingsMonthlyInr),
            if (f.savingsMonthlyInr >= 0) ScientificColors.Emerald else ScientificColors.Coral,
            true,
        )
        SortColumn.GROSS_INR -> Triple(
            "${Formatters.formatInrLakhs(f.grossAnnualInr)}\n${if (p.grossBasis.contains("Host")) "(Host Cost)" else ""}".trim(),
            ScientificColors.TextSecondary,
            true,
        )
        SortColumn.TAX -> Triple("${p.effectiveTaxPct}%", if (p.effectiveTaxPct <= 10.0) ScientificColors.Emerald else ScientificColors.TextSecondary, true)
        SortColumn.RESEARCH_GRANT -> Triple(
            if (f.researchGrantAnnualInr > 0) Formatters.formatInrLakhs(f.researchGrantAnnualInr) else "—",
            ScientificColors.Sky,
            true,
        )
        SortColumn.DURATION -> Triple("${p.durationMonths} mo", ScientificColors.TextSecondary, true)
        SortColumn.ELIGIBILITY -> Triple(
            p.eligibilityIndian,
            when (p.eligibilityIndian) {
                "Eligible" -> ScientificColors.Emerald
                "Conditional" -> ScientificColors.Amber
                else -> ScientificColors.Coral
            },
            false,
        )
        SortColumn.PRIORITY -> Triple(
            p.priority,
            when (p.priority) {
                "Critical" -> ScientificColors.Coral
                "High" -> ScientificColors.Amber
                else -> ScientificColors.TextSecondary
            },
            false,
        )
        SortColumn.PROGRAM -> Triple(p.name, ScientificColors.TextPrimary, false)
    }

    Box(
        modifier = Modifier
            .width(width)
            .height(height)
            .background(bg)
            .border(0.5.dp, ScientificColors.Border.copy(alpha = 0.65f))
            .padding(horizontal = 6.dp, vertical = 4.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(
            text = text,
            color = color,
            fontSize = 10.sp,
            fontFamily = if (mono) FontFamily.Monospace else FontFamily.SansSerif,
            fontWeight = FontWeight.Medium,
            lineHeight = 13.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProgramCard(
    program: FundingProgram,
    fin: ComputedProgramFinancials,
    tracker: ProgramTrackerRecord,
    inCompare: Boolean = false,
    showCheckbox: Boolean = false,
    onToggleCompare: (() -> Unit)? = null,
    onBookmark: () -> Unit,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (inCompare && showCheckbox) ScientificColors.CyanDim.copy(alpha = 0.25f) else ScientificColors.BgCard)
            .border(
                width = if (inCompare && showCheckbox) 1.5.dp else 1.dp,
                color = if (inCompare && showCheckbox) ScientificColors.Cyan else ScientificColors.Border,
                shape = RoundedCornerShape(12.dp),
            )
            .clickable { if (showCheckbox && onToggleCompare != null) onToggleCompare() else onClick() }
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            if (showCheckbox && onToggleCompare != null) {
                Checkbox(
                    checked = inCompare,
                    onCheckedChange = { onToggleCompare() },
                    modifier = Modifier.size(28.dp).padding(end = 6.dp),
                    colors = CheckboxDefaults.colors(
                        checkedColor = ScientificColors.Cyan,
                        uncheckedColor = ScientificColors.TextSecondary,
                        checkmarkColor = ScientificColors.BgObsidian,
                    ),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(program.name, color = ScientificColors.TextPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                Text("${program.funder} • ${program.category}", color = ScientificColors.TextSecondary, fontSize = 10.5.sp)
            }
            IconButton(onClick = onBookmark, modifier = Modifier.size(28.dp)) {
                Icon(
                    imageVector = if (tracker.bookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                    contentDescription = "Save",
                    tint = if (tracker.bookmarked) ScientificColors.Amber else ScientificColors.TextMuted,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            MiniStat("Net/mo", "${Formatters.formatLocal(program.currencySymbol, fin.netMonthlyLocal)}\n${Formatters.formatInrLakhs(fin.netMonthlyInr)}", ScientificColors.Cyan)
            MiniStat("PPP India", Formatters.formatInrLakhs(fin.pppEquivIndiaInrMo), ScientificColors.Violet)
            MiniStat("Savings/mo", Formatters.formatInrLakhs(fin.savingsMonthlyInr), ScientificColors.Emerald)
            MiniStat("Deadline", "${Formatters.formatShortDate(program.deadlineDate)}\n${Formatters.countdownBadge(program.daysToDeadline)}", if (program.daysToDeadline != null && program.daysToDeadline in 0..45) ScientificColors.Coral else ScientificColors.Amber)
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            CardBadge("Fit ${program.fitScore}%", ScientificColors.Cyan, ScientificColors.CyanDim)
            CardBadge(program.status, ScientificColors.Emerald, ScientificColors.EmeraldDim)
            CardBadge("India: ${program.eligibilityIndian}", if (program.eligibilityIndian == "Eligible") ScientificColors.Emerald else ScientificColors.Amber, ScientificColors.BgHeader)
            CardBadge("Tax ${program.effectiveTaxPct}%", ScientificColors.TextSecondary, ScientificColors.BgHeader)
            if (program.portable) CardBadge("Portable", ScientificColors.Violet, ScientificColors.VioletDim)
            if (tracker.completedSteps.isNotEmpty() || tracker.readyDocuments.isNotEmpty()) {
                val pb = remember(program.id) { FellowshipPlaybookProvider.forProgram(program) }
                val sDone = pb.steps.count { it.id in tracker.completedSteps }
                val dDone = pb.documents.count { it.id in tracker.readyDocuments }
                CardBadge("🪜 $sDone/${pb.steps.size} • Docs $dDone/${pb.documents.size}", ScientificColors.Emerald, ScientificColors.EmeraldDim)
            }
            if (onToggleCompare != null) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(5.dp))
                        .background(if (inCompare) ScientificColors.CyanDim else ScientificColors.VioletDim)
                        .clickable { onToggleCompare() }
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                ) {
                    Text(
                        if (inCompare) "✓ Compare" else "+ Compare",
                        color = if (inCompare) ScientificColors.Cyan else ScientificColors.Violet,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniStat(label: String, value: String, color: Color) {
    Column {
        Text(label, color = ScientificColors.TextMuted, fontSize = 9.sp)
        Text(value, color = color, fontSize = 10.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.SemiBold, lineHeight = 13.sp)
    }
}

@Composable
private fun CardBadge(text: String, fg: Color, bg: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(5.dp))
            .background(bg)
            .padding(horizontal = 6.dp, vertical = 2.dp),
    ) {
        Text(text, color = fg, fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold)
    }
}
