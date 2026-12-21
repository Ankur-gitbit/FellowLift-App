package com.ankursingh.postdocfunding.ui.screens

import android.content.Intent
import android.provider.CalendarContract
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Science
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ankursingh.postdocfunding.data.ComputedProgramFinancials
import com.ankursingh.postdocfunding.data.Country
import com.ankursingh.postdocfunding.data.CustomLanguagePack
import com.ankursingh.postdocfunding.data.DegreeFilter
import com.ankursingh.postdocfunding.data.DisplaySettings
import com.ankursingh.postdocfunding.data.FundingDataset
import com.ankursingh.postdocfunding.data.FundingProgram
import com.ankursingh.postdocfunding.data.HouseholdMode
import com.ankursingh.postdocfunding.data.ProgramRecommendation
import com.ankursingh.postdocfunding.data.ProgramTrackerRecord
import com.ankursingh.postdocfunding.data.TrackedPosition
import com.ankursingh.postdocfunding.data.UserProfile
import com.ankursingh.postdocfunding.ui.components.CanvasOpportunitiesCard
import com.ankursingh.postdocfunding.ui.components.CanvasOutdatedAppliedCard
import com.ankursingh.postdocfunding.ui.components.CollapsibleSectionCard
import com.ankursingh.postdocfunding.ui.components.FinanceBarRow
import com.ankursingh.postdocfunding.ui.components.FinanceComparisonChart
import com.ankursingh.postdocfunding.ui.components.GanttChartCanvas
import com.ankursingh.postdocfunding.ui.components.InfographicsPanel
import com.ankursingh.postdocfunding.ui.theme.ScientificColors
import com.ankursingh.postdocfunding.util.AppStrings
import com.ankursingh.postdocfunding.util.Formatters
import java.time.LocalDate
import java.time.ZoneId

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun OverviewCanvasScreen(
    dataset: FundingDataset,
    activeProfile: UserProfile,
    degreeFilter: DegreeFilter,
    trackedPositions: List<TrackedPosition>,
    canvasEnabledTracks: Set<String>,
    lastLiveCheckLabel: String,
    isLiveChecking: Boolean,
    displaySettings: DisplaySettings,
    customLanguages: List<CustomLanguagePack>,
    effectiveFxToInr: Map<String, Double>,
    recommendations: List<ProgramRecommendation>,
    selectedCountryCode: String,
    householdMode: HouseholdMode,
    ganttMonthsWindow: Int,
    ganttEligibleOnly: Boolean,
    computeFinancials: (FundingProgram) -> ComputedProgramFinancials,
    trackerFor: (String) -> ProgramTrackerRecord,
    onChangeDegreeFilter: (DegreeFilter) -> Unit,
    onToggleCanvasTrack: (String) -> Unit,
    onSetAllCanvasTracks: (Boolean) -> Unit,
    onTogglePositionBookmark: (String) -> Unit,
    onDeletePosition: (String) -> Unit,
    onLiveCheckNow: () -> Unit,
    onOpenPositionsTracker: () -> Unit,
    onOpenProfiles: () -> Unit,
    onOpenWizard: (forNewUser: Boolean) -> Unit,
    onOpenLabs: (countryCode: String) -> Unit,
    onOpenHandles: () -> Unit,
    onQuickSyncHandles: () -> Unit,
    onOpenCurrencyTools: () -> Unit,
    onOpenScanner: () -> Unit,
    onOpenAutoSync: () -> Unit,
    isAutoSyncing: Boolean,
    onOpenDownloads: () -> Unit,
    onOpenMyTracker: () -> Unit,
    activeTrackedCount: Int,
    onOpenCompare: () -> Unit,
    onOpenMap: () -> Unit = {},
    onOpenNetwork: () -> Unit = {},
    onOpenGoogleSync: () -> Unit = {},
    onOpenCouplesHub: () -> Unit = {},
    compareKeys: Set<String> = emptySet(),
    compareSelectMode: Boolean = false,
    onToggleComparePosition: ((TrackedPosition) -> Unit)? = null,
    compareCount: Int,
    onOpenUploadSource: () -> Unit,
    onToggleBookmark: (String) -> Unit,
    onSelectCountry: (String) -> Unit,
    onJumpToCountryTab: (String) -> Unit,
    onChangeGanttWindow: (Int) -> Unit,
    onToggleGanttEligible: () -> Unit,
    onSelectProgram: (FundingProgram) -> Unit,
    onOpenExcluded: () -> Unit,
) {
    val isAll = selectedCountryCode == "ALL"
    val selectedCountry: Country? = if (isAll) null else dataset.countries.find { it.code == selectedCountryCode }

    val countryPrograms = remember(dataset, selectedCountryCode, degreeFilter) {
        val base = dataset.programs.filter { p ->
            when (degreeFilter) {
                DegreeFilter.ALL -> true
                DegreeFilter.POSTDOC -> p.degreeLevel == "Postdoc"
                DegreeFilter.PHD -> p.degreeLevel == "PhD"
            }
        }
        if (isAll) base else base.filter { it.countryCode == selectedCountryCode }
    }
    val eligiblePrograms = remember(countryPrograms) {
        countryPrograms.filter { it.eligibilityIndian == "Eligible" }
    }
    val refPrograms = if (eligiblePrograms.isNotEmpty()) eligiblePrograms else countryPrograms

    val avgGrossInr = refPrograms.map { computeFinancials(it).grossAnnualInr }.average().takeIf { !it.isNaN() } ?: 0.0
    val avgNetInr = refPrograms.map { computeFinancials(it).netMonthlyInr }.average().takeIf { !it.isNaN() } ?: 0.0
    val avgNetLocal = refPrograms.map { computeFinancials(it).netMonthlyLocal }.average().takeIf { !it.isNaN() } ?: 0.0
    val avgPppInr = refPrograms.map { computeFinancials(it).pppEquivIndiaInrMo }.average().takeIf { !it.isNaN() } ?: 0.0
    val avgSavingsInr = refPrograms.map { computeFinancials(it).savingsMonthlyInr }.average().takeIf { !it.isNaN() } ?: 0.0
    val avgFit = refPrograms.map { it.fitScore }.average().takeIf { !it.isNaN() } ?: 0.0

    val context = LocalContext.current
    val countryByCode = remember(dataset) { dataset.countries.associateBy { it.code } }
    var urgentWindowDays by remember { mutableIntStateOf(45) }
    var urgentGroupPortable by remember { mutableStateOf(true) }
    var urgentExpanded by remember { mutableStateOf(false) }
    // Organized Collapsible Canvas Panels (collapsed under normal use, expand smoothly on tap!)
    var secUrgentOpen by remember { mutableStateOf(false) }
    var secInfographicsOpen by remember { mutableStateOf(false) }
    var secTracksOpen by remember { mutableStateOf(false) }
    var secOutdatedOpen by remember { mutableStateOf(false) }
    var secGanttOpen by remember { mutableStateOf(false) }

    // ALWAYS scans ALL countries irrespective of dropdown selection!
    val globalUrgentAll = remember(dataset, urgentWindowDays, degreeFilter) {
        dataset.programs
            .filter {
                val degOk = when (degreeFilter) {
                    DegreeFilter.ALL -> true
                    DegreeFilter.POSTDOC -> it.degreeLevel == "Postdoc"
                    DegreeFilter.PHD -> it.degreeLevel == "PhD"
                }
                degOk && it.eligibilityIndian == "Eligible" &&
                    it.daysToDeadline != null &&
                    it.daysToDeadline in 0..urgentWindowDays
            }
            .sortedWith(compareBy({ it.daysToDeadline }, { -it.fitScore }))
    }
    val emboCountries = remember(globalUrgentAll) {
        globalUrgentAll.filter { it.name.startsWith("EMBO ") }.map { it.countryCode }.distinct()
    }
    val globalUrgentDisplay = remember(globalUrgentAll, urgentGroupPortable) {
        if (urgentGroupPortable) {
            globalUrgentAll.distinctBy { p ->
                when {
                    p.name.startsWith("EMBO ") -> "EMBO-GROUP"
                    p.name.startsWith("MSCA ") -> "MSCA-GROUP"
                    p.name.startsWith("HFSP ") -> "HFSP-GROUP"
                    else -> p.id
                }
            }
        } else {
            globalUrgentAll
        }
    }

    // Sort/filter states for every section that can exceed 5 entries
    var recSort by remember { mutableStateOf("Match %") }
    var recRegion by remember { mutableStateOf("All") }
    var ganttSort by remember { mutableStateOf("Soonest") }
    var ganttStatus by remember { mutableStateOf("All") }
    var finSort by remember { mutableStateOf("PPP India") }
    var finPortableOnly by remember { mutableStateOf(false) }
    var lbSearch by remember { mutableStateOf("") }
    var lbRegion by remember { mutableStateOf("All") }
    var lbSort by remember { mutableStateOf("Eco Score") }

    val filteredRecommendations = remember(recommendations, recSort, recRegion) {
        val regFiltered = if (recRegion == "All") recommendations else recommendations.filter { r ->
            countryByCode[r.program.countryCode]?.region == recRegion
        }
        when (recSort) {
            "Soonest DL" -> regFiltered.sortedBy { r -> r.program.daysToDeadline?.takeIf { it >= 0 } ?: 9999 }
            "Highest Net" -> regFiltered.sortedByDescending { computeFinancials(it.program).netMonthlyInr }
            "Savings" -> regFiltered.sortedByDescending { computeFinancials(it.program).savingsMonthlyInr }
            else -> regFiltered.sortedByDescending { it.score }
        }
    }

    val ganttPrograms = remember(countryPrograms, ganttEligibleOnly, isAll, ganttSort, ganttStatus) {
        val base = countryPrograms.filter { p ->
            (!ganttEligibleOnly || p.eligibilityIndian == "Eligible") &&
                (ganttStatus == "All" || p.status == ganttStatus)
        }
        val deduped = if (isAll) {
            base.distinctBy { p ->
                when {
                    p.name.startsWith("EMBO ") -> "EMBO-ALL"
                    p.name.startsWith("MSCA ") -> "MSCA-ALL"
                    p.name.startsWith("HFSP ") -> "HFSP-ALL"
                    else -> p.id
                }
            }
        } else {
            base
        }
        val sorted = when (ganttSort) {
            "Fit %" -> deduped.sortedByDescending { it.fitScore }
            "Net INR" -> deduped.sortedByDescending { computeFinancials(it).netMonthlyInr }
            "Country" -> deduped.sortedBy { it.countryName }
            else -> deduped.sortedWith(compareBy({ if (it.daysToDeadline == null || it.daysToDeadline < 0) 9999 else it.daysToDeadline }, { -it.fitScore }))
        }
        sorted.take(if (isAll) 18 else 15)
    }

    val financeRows = remember(refPrograms, householdMode, selectedCountryCode, finSort, finPortableOnly) {
        val base = if (finPortableOnly) refPrograms.filter { it.portable } else refPrograms
        val sorted = when (finSort) {
            "Net INR" -> base.sortedByDescending { computeFinancials(it).netMonthlyInr }
            "Savings" -> base.sortedByDescending { computeFinancials(it).savingsMonthlyInr }
            "Fit %" -> base.sortedByDescending { it.fitScore }
            "Low Tax" -> base.sortedBy { it.effectiveTaxPct }
            else -> base.sortedByDescending { computeFinancials(it).pppEquivIndiaInrMo }
        }
        sorted
            .take(if (isAll) 10 else 12)
            .map { p ->
                val f = computeFinancials(p)
                FinanceBarRow(
                    id = p.id,
                    label = if (isAll) "${p.countryCode} • ${p.name}" else p.name,
                    subLabel = "${Formatters.formatLocal(p.currencySymbol, f.netMonthlyLocal)}/mo",
                    netInrMo = f.netMonthlyInr,
                    savingsInrMo = f.savingsMonthlyInr,
                    pppIndiaInrMo = f.pppEquivIndiaInrMo,
                )
            }
    }

    var dropdownExpanded by remember { mutableStateOf(false) }
    val strings = AppStrings.resolve(displaySettings, customLanguages)
    val secCur = displaySettings.secondaryCurrency
    fun fmtChoice(inrVal: Double): String = Formatters.formatInChosenCurrency(inrVal, secCur, effectiveFxToInr)

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 720.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
        // Active User Profile + CV / Scanner / Upload Quick-Action Strip
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(ScientificColors.BgCard)
                .border(1.dp, ScientificColors.Border, RoundedCornerShape(12.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.Science, contentDescription = null, tint = ScientificColors.Cyan, modifier = Modifier.size(16.dp))
                    Text(
                        "CANVAS • ${activeProfile.name.uppercase()}",
                        color = ScientificColors.Cyan,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.7.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    "Switch / CV",
                    color = ScientificColors.Emerald,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable { onOpenProfiles() },
                )
            }
            Text(
                activeProfile.cvSnippet.ifBlank { "Upload a CV/Resume to automatically scan research interests & score PhD/Postdoc calls." },
                color = ScientificColors.TextSecondary,
                fontSize = 10.5.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            // Track selector (PhD & Postdoc / Postdoc Only / PhD Only)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                DegreeFilter.entries.forEach { df ->
                    FilterChip(
                        selected = degreeFilter == df,
                        onClick = { onChangeDegreeFilter(df) },
                        label = { Text(df.label, fontSize = 9.5.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ScientificColors.CyanDim,
                            selectedLabelColor = ScientificColors.Cyan,
                        ),
                    )
                }
            }
            // Horizontally scrollable quick-tool strip: Guide | CV | Labs | Handles | FX/Calc | Scan | Add
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                QuickToolPill(strings.guideBtn, ScientificColors.Emerald, ScientificColors.EmeraldDim) { onOpenWizard(false) }
                QuickToolPill(strings.cvBtn, ScientificColors.Cyan, ScientificColors.CyanDim, onClick = onOpenProfiles)
                QuickToolPill(strings.labsBtn, ScientificColors.Sky, ScientificColors.SkyDim) { onOpenLabs(selectedCountryCode) }
                QuickToolPill(strings.handlesBtn, ScientificColors.Violet, ScientificColors.VioletDim, onClick = onOpenHandles)
                QuickToolPill(strings.fxCalcBtn, ScientificColors.Amber, ScientificColors.AmberDim, onClick = onOpenCurrencyTools)
                QuickToolPill(strings.scanBtn, ScientificColors.Violet, ScientificColors.VioletDim, onClick = onOpenScanner)
                QuickToolPill(
                    if (isAutoSyncing) "↻ Syncing…" else "⏰ Auto-Sync",
                    ScientificColors.Cyan,
                    ScientificColors.CyanDim,
                    onClick = onOpenAutoSync,
                )
                QuickToolPill(strings.downloadsBtn, ScientificColors.Sky, ScientificColors.SkyDim, onClick = onOpenDownloads)
                QuickToolPill(
                    if (activeTrackedCount > 0) "🪜 Tracker ($activeTrackedCount)" else "🪜 Tracker",
                    ScientificColors.Emerald,
                    ScientificColors.EmeraldDim,
                    onClick = onOpenMyTracker,
                )
                QuickToolPill(
                    when {
                        compareSelectMode -> "☑ Selecting ($compareCount)"
                        compareCount > 0 -> "⚖️ Compare ($compareCount)"
                        else -> "⚖️ Compare"
                    },
                    if (compareSelectMode) ScientificColors.Cyan else ScientificColors.Violet,
                    if (compareSelectMode) ScientificColors.CyanDim else ScientificColors.VioletDim,
                    onClick = onOpenCompare,
                )
                QuickToolPill("🗺 Map", ScientificColors.Cyan, ScientificColors.CyanDim, onClick = onOpenMap)
                QuickToolPill("🕸 Network", ScientificColors.Violet, ScientificColors.VioletDim, onClick = onOpenNetwork)
                QuickToolPill("💑 Couples", ScientificColors.Coral, ScientificColors.CoralDim, onClick = onOpenCouplesHub)
                QuickToolPill("☁ Google Sync", ScientificColors.Emerald, ScientificColors.EmeraldDim, onClick = onOpenGoogleSync)
                QuickToolPill(strings.addBtn, ScientificColors.Amber, ScientificColors.AmberDim, onClick = onOpenUploadSource)
            }
            // Organize Canvas: Expand All / Collapse All strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "ORGANIZED PANELS (TAP ANY TO EXPAND)",
                    color = ScientificColors.TextMuted,
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Expand All",
                        color = ScientificColors.Cyan,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable {
                            secUrgentOpen = true; secInfographicsOpen = true; secTracksOpen = true; secOutdatedOpen = true; secGanttOpen = true
                        },
                    )
                    Text(
                        "Collapse All",
                        color = ScientificColors.TextSecondary,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.clickable {
                            secUrgentOpen = false; secInfographicsOpen = false; secTracksOpen = false; secOutdatedOpen = false; secGanttOpen = false
                        },
                    )
                }
            }
            // Active / Logged-In Social & Scientific Handles Badge Bar + 1-Tap Sync
            val activeHandles = activeProfile.handles.activeHandleBadges()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Active Handles:", color = ScientificColors.TextMuted, fontSize = 9.5.sp)
                if (activeHandles.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .background(ScientificColors.AmberDim)
                            .clickable { onOpenHandles() }
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    ) {
                        Text("+ Connect Handles", color = ScientificColors.Amber, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                } else {
                    activeHandles.forEach { h ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(5.dp))
                                .background(ScientificColors.EmeraldDim)
                                .clickable { onOpenHandles() }
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                        ) {
                            Text("● $h", color = ScientificColors.Emerald, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .background(ScientificColors.CyanDim)
                            .clickable { onQuickSyncHandles() }
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    ) {
                        Text("↻ Sync", color = ScientificColors.Cyan, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Dual-pane adaptive row on Landscape / Tablet / Foldable / Desktop!
        if (isWide) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(modifier = Modifier.weight(1f)) {
                    GlobalUrgentRadarCard(
                        titleText = strings.urgentRadarTitle,
                        urgentDisplay = globalUrgentDisplay,
                        totalMatchingCount = globalUrgentAll.size,
                        emboCountries = emboCountries,
                        windowDays = urgentWindowDays,
                        groupPortable = urgentGroupPortable,
                        expanded = urgentExpanded,
                        countryByCode = countryByCode,
                        computeFinancials = computeFinancials,
                        trackerFor = trackerFor,
                        onChangeWindow = { urgentWindowDays = it },
                        onToggleGroupPortable = { urgentGroupPortable = !urgentGroupPortable },
                        onToggleExpanded = { urgentExpanded = !urgentExpanded },
                        onToggleBookmark = onToggleBookmark,
                        onJumpToCountryTab = onJumpToCountryTab,
                        onSelectProgram = onSelectProgram,
                        onAddToCalendar = { p ->
                            val dl = p.deadlineDate ?: return@GlobalUrgentRadarCard
                            runCatching {
                                val epoch = LocalDate.parse(dl).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
                                context.startActivity(
                                    Intent(Intent.ACTION_INSERT).apply {
                                        data = CalendarContract.Events.CONTENT_URI
                                        putExtra(CalendarContract.Events.TITLE, "DEADLINE: ${p.name}")
                                        putExtra(CalendarContract.Events.DESCRIPTION, "${p.funder} • ${p.countryName}\n${p.url}")
                                        putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, epoch)
                                        putExtra(CalendarContract.EXTRA_EVENT_END_TIME, epoch + 3_600_000L)
                                        putExtra(CalendarContract.EXTRA_EVENT_ALL_DAY, true)
                                    },
                                )
                            }
                        },
                    )
                }
                if (recommendations.isNotEmpty()) {
                    Box(modifier = Modifier.weight(1f)) {
                        RecommendedForYouCard(
                            titlePrefix = strings.recommendedTitle,
                            profile = activeProfile,
                            recommendations = filteredRecommendations,
                            totalCount = recommendations.size,
                            recSort = recSort,
                            recRegion = recRegion,
                            onChangeSort = { recSort = it },
                            onChangeRegion = { recRegion = it },
                            countryByCode = countryByCode,
                            computeFinancials = computeFinancials,
                            trackerFor = trackerFor,
                            onEditPreferences = { onOpenWizard(false) },
                            onToggleBookmark = onToggleBookmark,
                            onJumpToCountryTab = onJumpToCountryTab,
                            onSelectProgram = onSelectProgram,
                        )
                    }
                }
            }
        } else {
            // Single-column phone layout — organized inside smooth CollapsibleSectionCards!
            CollapsibleSectionCard(
                title = "🚨 ${strings.urgentRadarTitle}",
                summary = "${globalUrgentDisplay.size} urgent eligible calls ≤${urgentWindowDays}d (all countries)",
                expanded = secUrgentOpen,
                onToggle = { secUrgentOpen = !secUrgentOpen },
                accent = ScientificColors.Coral,
            ) {
                GlobalUrgentRadarCard(
                    titleText = strings.urgentRadarTitle,
                    urgentDisplay = globalUrgentDisplay,
                    totalMatchingCount = globalUrgentAll.size,
                    emboCountries = emboCountries,
                    windowDays = urgentWindowDays,
                    groupPortable = urgentGroupPortable,
                    expanded = urgentExpanded,
                    countryByCode = countryByCode,
                    computeFinancials = computeFinancials,
                    trackerFor = trackerFor,
                    onChangeWindow = { urgentWindowDays = it },
                    onToggleGroupPortable = { urgentGroupPortable = !urgentGroupPortable },
                    onToggleExpanded = { urgentExpanded = !urgentExpanded },
                    onToggleBookmark = onToggleBookmark,
                    onJumpToCountryTab = onJumpToCountryTab,
                    onSelectProgram = onSelectProgram,
                    onAddToCalendar = { p ->
                        val dl = p.deadlineDate ?: return@GlobalUrgentRadarCard
                        runCatching {
                            val epoch = LocalDate.parse(dl).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
                            context.startActivity(
                                Intent(Intent.ACTION_INSERT).apply {
                                    data = CalendarContract.Events.CONTENT_URI
                                    putExtra(CalendarContract.Events.TITLE, "DEADLINE: ${p.name}")
                                    putExtra(CalendarContract.Events.DESCRIPTION, "${p.funder} • ${p.countryName}\n${p.url}")
                                    putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, epoch)
                                    putExtra(CalendarContract.EXTRA_EVENT_END_TIME, epoch + 3_600_000L)
                                    putExtra(CalendarContract.EXTRA_EVENT_ALL_DAY, true)
                                },
                            )
                        }
                    },
                )
            }

            if (recommendations.isNotEmpty()) {
                RecommendedForYouCard(
                    titlePrefix = strings.recommendedTitle,
                    profile = activeProfile,
                    recommendations = filteredRecommendations,
                    totalCount = recommendations.size,
                    recSort = recSort,
                    recRegion = recRegion,
                    onChangeSort = { recSort = it },
                    onChangeRegion = { recRegion = it },
                    countryByCode = countryByCode,
                    computeFinancials = computeFinancials,
                    trackerFor = trackerFor,
                    onEditPreferences = { onOpenWizard(false) },
                    onToggleBookmark = onToggleBookmark,
                    onJumpToCountryTab = onJumpToCountryTab,
                    onSelectProgram = onSelectProgram,
                )
            }
        }

        // Visual Infographics (Income vs Savings, PPP Rings, Tax × Ecosystem Bubble, Urgency Bar)
        CollapsibleSectionCard(
            title = "📊 Visual Infographics & Smart Insights",
            summary = "Stacked income bars • PPP rings • Tax sweet-spot • Urgency bar",
            expanded = secInfographicsOpen,
            onToggle = { secInfographicsOpen = !secInfographicsOpen },
            accent = ScientificColors.Violet,
        ) {
            InfographicsPanel(countries = dataset.countries, programs = dataset.programs)
        }

        // Cross-Track Opportunities Snapshot (Postdoc / PhD / Masters / Bachelors / Faculty / Industry / Startups)
        CollapsibleSectionCard(
            title = "🧭 Career Tracks & Positions",
            summary = "${trackedPositions.size} positions • ${canvasEnabledTracks.size}/7 tracks enabled",
            expanded = secTracksOpen,
            onToggle = { secTracksOpen = !secTracksOpen },
            accent = ScientificColors.Cyan,
        ) {
            CanvasOpportunitiesCard(
                profile = activeProfile,
                positions = trackedPositions,
                enabledTracks = canvasEnabledTracks,
                compareKeys = compareKeys,
                compareSelectMode = compareSelectMode,
                onToggleCompare = onToggleComparePosition,
                onToggleTrack = onToggleCanvasTrack,
                onSetAllTracks = onSetAllCanvasTracks,
                onToggleBookmark = onTogglePositionBookmark,
                onOpenFullTracker = onOpenPositionsTracker,
            )
        }

        // Applied & Outdated Information Tracker + 1-Tap Live Check
        val outdatedQuick = trackedPositions.count { it.isDeadlinePast() && !it.isApplied() }
        CollapsibleSectionCard(
            title = "🗂️ Applied & Outdated Tracker",
            summary = "$outdatedQuick outdated positions • Last check: $lastLiveCheckLabel",
            expanded = secOutdatedOpen,
            onToggle = { secOutdatedOpen = !secOutdatedOpen },
            accent = ScientificColors.Amber,
        ) {
            CanvasOutdatedAppliedCard(
                programs = dataset.programs,
                trackerFor = trackerFor,
                positions = trackedPositions,
                lastCheckLabel = lastLiveCheckLabel,
                isChecking = isLiveChecking,
                onLiveCheck = onLiveCheckNow,
                onSelectProgram = onSelectProgram,
                onDeletePosition = onDeletePosition,
            )
        }

        // Interactive Country Dropdown Selector
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                strings.selectCountryTitle,
                color = ScientificColors.TextSecondary,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
            )
            ExposedDropdownMenuBox(
                expanded = dropdownExpanded,
                onExpandedChange = { dropdownExpanded = it },
            ) {
                OutlinedTextField(
                    value = if (isAll) {
                        "🌍  All ${dataset.countries.size} Countries (Global Compare)"
                    } else {
                        "${selectedCountry?.flag ?: ""}  ${selectedCountry?.name ?: selectedCountryCode} (${selectedCountry?.currency ?: ""}) • ${selectedCountry?.stats?.eligiblePrograms ?: 0} Eligible"
                    },
                    onValueChange = {},
                    readOnly = true,
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = dropdownExpanded) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
                )
                ExposedDropdownMenu(
                    expanded = dropdownExpanded,
                    onDismissRequest = { dropdownExpanded = false },
                    modifier = Modifier.background(ScientificColors.BgElevated),
                ) {
                    DropdownMenuItem(
                        text = { Text("🌍  All Countries (Global Compare)", fontWeight = FontWeight.SemiBold, color = ScientificColors.Cyan) },
                        onClick = {
                            onSelectCountry("ALL")
                            dropdownExpanded = false
                        },
                    )
                    dataset.countries.forEach { c ->
                        DropdownMenuItem(
                            text = {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text("${c.flag}  ${c.name}", color = ScientificColors.TextPrimary, fontSize = 13.sp)
                                    Text(
                                        "${c.stats.eligiblePrograms} elig • ${c.currency}",
                                        color = ScientificColors.TextMuted,
                                        fontSize = 11.sp,
                                        fontFamily = FontFamily.Monospace,
                                    )
                                }
                            },
                            onClick = {
                                onSelectCountry(c.code)
                                dropdownExpanded = false
                            },
                        )
                    }
                }
            }

            if (selectedCountry != null) {
                OutlinedButton(
                    onClick = { onJumpToCountryTab(selectedCountry.code) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Open Full ${selectedCountry.shortName} Data Table Sub-Sheet", fontSize = 12.sp, color = ScientificColors.Cyan)
                    Spacer(Modifier.width(6.dp))
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = ScientificColors.Cyan, modifier = Modifier.size(15.dp))
                }
            }
        }

        // KPI Grid (2 columns × 3 rows)
        Text(
            if (isAll) "GLOBAL AVERAGE SNAPSHOT (ELIGIBLE)" else "${selectedCountry?.flag} ${selectedCountry?.name?.uppercase()} FINANCIAL & RESEARCH STATS",
            color = ScientificColors.TextSecondary,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp,
        )
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                KpiTile(
                    label = "Avg Gross / yr ($secCur)",
                    value = fmtChoice(avgGrossInr),
                    sub = if (selectedCountry != null) "FX: ₹${"%.2f".format(selectedCountry.fxToInr)}/${selectedCountry.currency}" else "Across 19 countries",
                    accent = ScientificColors.TextPrimary,
                    modifier = Modifier.weight(1f),
                )
                KpiTile(
                    label = "Avg Net / mo ($secCur)",
                    value = fmtChoice(avgNetInr),
                    sub = if (selectedCountry != null) "${Formatters.formatLocal(selectedCountry.currencySymbol, avgNetLocal)}/mo local" else "After est. tax",
                    accent = ScientificColors.Cyan,
                    modifier = Modifier.weight(1f),
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                KpiTile(
                    label = "PPP India Equiv. / mo",
                    value = Formatters.formatInrLakhs(avgPppInr),
                    sub = if (selectedCountry != null) "${selectedCountry.stats.pppPriceRatioVsIndia}× India price lvl" else "India baseline = 1.00×",
                    accent = ScientificColors.Violet,
                    modifier = Modifier.weight(1f),
                )
                KpiTile(
                    label = "Est. Savings / mo ($secCur)",
                    value = fmtChoice(avgSavingsInr),
                    sub = if (selectedCountry != null) "Cost: ${Formatters.formatLocal(selectedCountry.currencySymbol, selectedCountry.avgLivingCostLocalMo * householdMode.livingMultiplier)}/mo" else "After avg living cost",
                    accent = ScientificColors.Emerald,
                    modifier = Modifier.weight(1f),
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                KpiTile(
                    label = "Avg Research Fit",
                    value = "${"%.1f".format(avgFit)}%",
                    sub = if (selectedCountry != null) "${selectedCountry.prospectiveLabsCount} prosp. labs • ${selectedCountry.stats.eligiblePrograms} elig." else "Tailored to Active Profile",
                    accent = ScientificColors.Amber,
                    modifier = Modifier.weight(1f),
                )
                KpiTile(
                    label = "Eligible Programs",
                    value = "${eligiblePrograms.size} / ${countryPrograms.size}",
                    sub = if (selectedCountry != null) "Tax typ. ${selectedCountry.typicalPostdocTaxPct}%" else "Global open calls",
                    accent = ScientificColors.Sky,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // Visual Gantt Chart Timeline Preview
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                strings.ganttTitle,
                color = ScientificColors.TextSecondary,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf(6, 12, 18).forEach { m ->
                    FilterChip(
                        selected = ganttMonthsWindow == m,
                        onClick = { onChangeGanttWindow(m) },
                        label = { Text("${m}M", fontSize = 9.5.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ScientificColors.CyanDim,
                            selectedLabelColor = ScientificColors.Cyan,
                        ),
                    )
                }
                FilterChip(
                    selected = ganttEligibleOnly,
                    onClick = onToggleGanttEligible,
                    label = { Text("Elig.", fontSize = 9.5.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ScientificColors.EmeraldDim,
                        selectedLabelColor = ScientificColors.Emerald,
                    ),
                )
            }
        }
        if (ganttPrograms.size > 5 || ganttStatus != "All") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Sort:", color = ScientificColors.TextMuted, fontSize = 9.5.sp)
                listOf("Soonest", "Fit %", "Net INR", "Country").forEach { s ->
                    FilterChip(
                        selected = ganttSort == s,
                        onClick = { ganttSort = s },
                        label = { Text(s, fontSize = 9.5.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ScientificColors.CyanDim,
                            selectedLabelColor = ScientificColors.Cyan,
                        ),
                    )
                }
                Text("Status:", color = ScientificColors.TextMuted, fontSize = 9.5.sp)
                listOf("All", "Open Now", "Upcoming", "Rolling").forEach { st ->
                    FilterChip(
                        selected = ganttStatus == st,
                        onClick = { ganttStatus = st },
                        label = { Text(st, fontSize = 9.5.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ScientificColors.EmeraldDim,
                            selectedLabelColor = ScientificColors.Emerald,
                        ),
                    )
                }
            }
        }
        CollapsibleSectionCard(
            title = "📅 Interactive Gantt Deadline Timeline",
            summary = "${ganttPrograms.size} calls in next ${ganttMonthsWindow}M window",
            expanded = secGanttOpen,
            onToggle = { secGanttOpen = !secGanttOpen },
            accent = ScientificColors.Emerald,
        ) {
            GanttChartCanvas(
                programs = ganttPrograms,
                referenceDateIso = dataset.meta.referenceDate,
                monthsWindow = ganttMonthsWindow,
                onSelectProgram = onSelectProgram,
            )
        }

        // Finance Comparison Chart (Net INR vs Savings INR vs PPP-Adjusted INR)
        Text(
            if (isAll) "TOP 10 ${strings.financeTitle} ($finSort)" else "${strings.financeTitle} • ${selectedCountry?.shortName?.uppercase()}",
            color = ScientificColors.TextSecondary,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp,
        )
        if (refPrograms.size > 5 || finPortableOnly) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Sort:", color = ScientificColors.TextMuted, fontSize = 9.5.sp)
                listOf("PPP India", "Net INR", "Savings", "Fit %", "Low Tax").forEach { s ->
                    FilterChip(
                        selected = finSort == s,
                        onClick = { finSort = s },
                        label = { Text(s, fontSize = 9.5.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ScientificColors.VioletDim,
                            selectedLabelColor = ScientificColors.Violet,
                        ),
                    )
                }
                FilterChip(
                    selected = finPortableOnly,
                    onClick = { finPortableOnly = !finPortableOnly },
                    label = { Text("Portable", fontSize = 9.5.sp) },
                )
            }
        }
        FinanceComparisonChart(
            rows = financeRows,
            onRowClick = { id ->
                dataset.programs.find { it.id == id }?.let(onSelectProgram)
            },
        )

        // Country Ecosystem, Microscopy & Visa Card (or Top Country Comparison in ALL mode)
        if (selectedCountry != null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(ScientificColors.BgCard)
                    .border(1.dp, ScientificColors.Border, RoundedCornerShape(12.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    "ECOSYSTEM, MICROSCOPY & VISA (${selectedCountry.tier})",
                    color = ScientificColors.Cyan,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text("Research Hubs: ${selectedCountry.hubCity}", color = ScientificColors.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                Text("Microscopy Cores: ${selectedCountry.microscopyStrength}", color = ScientificColors.TextSecondary, fontSize = 11.5.sp)
                Text("Visa Pathway: ${selectedCountry.visaPathway}", color = ScientificColors.Emerald, fontSize = 11.5.sp)
                Text("Strategic Takeaway: ${selectedCountry.strategicNote}", color = ScientificColors.TextPrimary, fontSize = 11.5.sp)
                Text("Target Institutes (from your Drive):", color = ScientificColors.Amber, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    selectedCountry.keyInstitutes.forEach { inst ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(ScientificColors.BgHeader)
                                .padding(horizontal = 7.dp, vertical = 3.dp),
                        ) {
                            Text(inst, color = ScientificColors.TextSecondary, fontSize = 10.sp)
                        }
                    }
                }
            }
        } else {
            // Quick Country Leaderboard in Global mode (19 countries → full Search + Filter + Sort!)
            Text(
                "COUNTRY LEADERBOARD (${dataset.countries.size} COUNTRIES — TAP TO DRILL DOWN)",
                color = ScientificColors.TextSecondary,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
            )
            OutlinedTextField(
                value = lbSearch,
                onValueChange = { lbSearch = it },
                placeholder = { Text("Filter countries, cities, institutes…", fontSize = 11.5.sp) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Sort:", color = ScientificColors.TextMuted, fontSize = 9.5.sp)
                listOf("Eco Score", "Net INR", "PPP Equiv.", "Savings", "Past Apps", "Prosp. Labs").forEach { s ->
                    FilterChip(
                        selected = lbSort == s,
                        onClick = { lbSort = s },
                        label = { Text(s, fontSize = 9.5.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ScientificColors.CyanDim,
                            selectedLabelColor = ScientificColors.Cyan,
                        ),
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Filter:", color = ScientificColors.TextMuted, fontSize = 9.5.sp)
                listOf("All", "Tier 1", "Tier 2", "Europe", "Asia-Pacific", "North America").forEach { f ->
                    FilterChip(
                        selected = lbRegion == f,
                        onClick = { lbRegion = f },
                        label = { Text(f, fontSize = 9.5.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ScientificColors.EmeraldDim,
                            selectedLabelColor = ScientificColors.Emerald,
                        ),
                    )
                }
            }
            val lbCountries = remember(dataset.countries, lbSearch, lbRegion, lbSort) {
                val q = lbSearch.trim().lowercase()
                val filtered = dataset.countries.filter { c ->
                    val matchReg = when (lbRegion) {
                        "All" -> true
                        "Tier 1", "Tier 2" -> c.tier == lbRegion
                        else -> c.region == lbRegion
                    }
                    val matchQ = q.isEmpty() || "${c.name} ${c.hubCity} ${c.keyInstitutes.joinToString(" ")}".lowercase().contains(q)
                    matchReg && matchQ
                }
                when (lbSort) {
                    "Net INR" -> filtered.sortedByDescending { it.stats.avgNetMonthlyInr }
                    "PPP Equiv." -> filtered.sortedByDescending { it.stats.avgPppEquivIndiaInrMo }
                    "Savings" -> filtered.sortedByDescending { it.stats.avgSavingsMonthlyInr }
                    "Past Apps" -> filtered.sortedByDescending { it.pastAppsCount }
                    "Prosp. Labs" -> filtered.sortedByDescending { it.prospectiveLabsCount }
                    else -> filtered.sortedByDescending { it.ecosystemScore }
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(ScientificColors.BgElevated)
                    .border(1.dp, ScientificColors.Border, RoundedCornerShape(12.dp)),
            ) {
                lbCountries
                    .forEach { c ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectCountry(c.code) }
                                .border(0.5.dp, ScientificColors.Border.copy(alpha = 0.5f))
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Text(c.flag, fontSize = 16.sp)
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Text("${c.shortName} • Eco ${c.ecosystemScore}", color = ScientificColors.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                    Text("${c.pastAppsCount} past • ${c.prospectiveLabsCount} prosp • ${c.stats.eligiblePrograms} elig.", color = ScientificColors.TextMuted, fontSize = 10.sp)
                                }
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Net ${Formatters.formatInrLakhs(c.stats.avgNetMonthlyInr)}", color = ScientificColors.Cyan, fontSize = 11.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.SemiBold)
                                Text("PPP ${Formatters.formatInrLakhs(c.stats.avgPppEquivIndiaInrMo)} | Sav ${Formatters.formatInrLakhs(c.stats.avgSavingsMonthlyInr)}", color = ScientificColors.Emerald, fontSize = 9.5.sp, fontFamily = FontFamily.Monospace)
                            }
                        }
                    }
            }
        }

        // Excluded / Methodology CTA
        OutlinedButton(
            onClick = onOpenExcluded,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(Icons.Default.Info, contentDescription = null, tint = ScientificColors.Amber, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Excluded Countries, Watchlist & PPP Sources", color = ScientificColors.Amber, fontSize = 11.5.sp)
        }

        Spacer(Modifier.height(14.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RecommendedForYouCard(
    titlePrefix: String,
    profile: UserProfile,
    recommendations: List<ProgramRecommendation>,
    totalCount: Int,
    recSort: String,
    recRegion: String,
    onChangeSort: (String) -> Unit,
    onChangeRegion: (String) -> Unit,
    countryByCode: Map<String, Country>,
    computeFinancials: (FundingProgram) -> ComputedProgramFinancials,
    trackerFor: (String) -> ProgramTrackerRecord,
    onEditPreferences: () -> Unit,
    onToggleBookmark: (String) -> Unit,
    onJumpToCountryTab: (String) -> Unit,
    onSelectProgram: (FundingProgram) -> Unit,
) {
    var showAllRecs by remember { mutableStateOf(false) }
    val visibleRecs = if (showAllRecs) recommendations else recommendations.take(5)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(ScientificColors.BgElevated)
            .border(1.dp, ScientificColors.Emerald.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "$titlePrefix ${profile.name.uppercase()}",
                    color = ScientificColors.Emerald,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    "Matched to ${profile.experienceLevel.shortLabel} • ${profile.interests.size} interests • ${profile.skills.size} skills",
                    color = ScientificColors.TextSecondary,
                    fontSize = 9.5.sp,
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(ScientificColors.EmeraldDim)
                    .clickable { onEditPreferences() }
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            ) {
                Text("Refine Quiz", color = ScientificColors.Emerald, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
            }
        }

        // Sort & Filter controls when > 5 recommendations!
        if (totalCount > 5 || recRegion != "All") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                listOf("Match %", "Soonest DL", "Highest Net", "Savings").forEach { s ->
                    FilterChip(
                        selected = recSort == s,
                        onClick = { onChangeSort(s) },
                        label = { Text(s, fontSize = 9.5.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ScientificColors.EmeraldDim,
                            selectedLabelColor = ScientificColors.Emerald,
                        ),
                    )
                }
                listOf("All", "Europe", "North America", "Asia-Pacific").forEach { r ->
                    FilterChip(
                        selected = recRegion == r,
                        onClick = { onChangeRegion(r) },
                        label = { Text(r, fontSize = 9.5.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ScientificColors.CyanDim,
                            selectedLabelColor = ScientificColors.Cyan,
                        ),
                    )
                }
            }
        }

        visibleRecs.forEach { rec ->
            val p = rec.program
            val c = countryByCode[p.countryCode]
            val fin = computeFinancials(p)
            val tr = trackerFor(p.id)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(9.dp))
                    .background(ScientificColors.BgCard)
                    .border(0.75.dp, ScientificColors.BorderBright.copy(alpha = 0.55f), RoundedCornerShape(9.dp))
                    .clickable { onSelectProgram(p) }
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(p.name, color = ScientificColors.TextPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            "${c?.flag ?: ""} ${p.countryName} • ${p.degreeLevel} • Net ${Formatters.formatInrLakhs(fin.netMonthlyInr)}/mo • ${Formatters.countdownBadge(p.daysToDeadline)}",
                            color = ScientificColors.TextSecondary,
                            fontSize = 9.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(ScientificColors.EmeraldDim)
                            .padding(horizontal = 7.dp, vertical = 3.dp),
                    ) {
                        Text("${rec.score}%", color = ScientificColors.Emerald, fontSize = 11.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                    }
                }

                // Explainable Match Reasons ("Why it fits you")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    rec.reasons.forEach { reason ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(5.dp))
                                .background(ScientificColors.BgHeader)
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                        ) {
                            Text(reason, color = ScientificColors.Cyan, fontSize = 9.sp)
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(5.dp))
                                .background(ScientificColors.CyanDim)
                                .clickable { onSelectProgram(p) }
                                .padding(horizontal = 7.dp, vertical = 3.dp),
                        ) {
                            Text("View Details", color = ScientificColors.Cyan, fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(5.dp))
                                .background(ScientificColors.BgHeader)
                                .clickable { onJumpToCountryTab(p.countryCode) }
                                .padding(horizontal = 7.dp, vertical = 3.dp),
                        ) {
                            Text("${c?.flag ?: ""} ${c?.shortName ?: p.countryCode} →", color = ScientificColors.TextPrimary, fontSize = 9.5.sp)
                        }
                    }
                    IconButton(onClick = { onToggleBookmark(p.id) }, modifier = Modifier.size(26.dp)) {
                        Icon(
                            imageVector = if (tr.bookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                            contentDescription = "Save match",
                            tint = if (tr.bookmarked) ScientificColors.Amber else ScientificColors.TextMuted,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }
        if (recommendations.size > 5) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(7.dp))
                    .background(ScientificColors.BgCard)
                    .clickable { showAllRecs = !showAllRecs }
                    .padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.Center,
            ) {
                Text(
                    if (showAllRecs) "Show Top 5" else "Show All ${recommendations.size} Matches",
                    color = ScientificColors.Emerald,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun QuickToolPill(
    label: String,
    fg: Color,
    bg: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(7.dp))
            .background(bg)
            .clickable { onClick() }
            .padding(vertical = 7.dp, horizontal = 11.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = fg, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
private fun GlobalUrgentRadarCard(
    titleText: String,
    urgentDisplay: List<FundingProgram>,
    totalMatchingCount: Int,
    emboCountries: List<String>,
    windowDays: Int,
    groupPortable: Boolean,
    expanded: Boolean,
    countryByCode: Map<String, Country>,
    computeFinancials: (FundingProgram) -> ComputedProgramFinancials,
    trackerFor: (String) -> ProgramTrackerRecord,
    onChangeWindow: (Int) -> Unit,
    onToggleGroupPortable: () -> Unit,
    onToggleExpanded: () -> Unit,
    onToggleBookmark: (String) -> Unit,
    onJumpToCountryTab: (String) -> Unit,
    onSelectProgram: (FundingProgram) -> Unit,
    onAddToCalendar: (FundingProgram) -> Unit,
) {
    val visibleItems = if (expanded) urgentDisplay else urgentDisplay.take(4)
    var radarSort by remember { mutableStateOf("Soonest") }
    var radarPriority by remember { mutableStateOf("All") }
    val processed = remember(urgentDisplay, radarSort, radarPriority) {
        val fil = if (radarPriority == "All") urgentDisplay else urgentDisplay.filter { it.priority == radarPriority }
        when (radarSort) {
            "Fit %" -> fil.sortedByDescending { it.fitScore }
            "Net INR" -> fil.sortedByDescending { computeFinancials(it).netMonthlyInr }
            "Savings" -> fil.sortedByDescending { computeFinancials(it).savingsMonthlyInr }
            "Country" -> fil.sortedBy { it.countryName }
            else -> fil.sortedBy { it.daysToDeadline ?: 9999 }
        }
    }
    val itemsToRender = if (expanded) processed else processed.take(4)
    val accentColor = if (windowDays <= 45) ScientificColors.Coral else ScientificColors.Amber
    val bgTint = if (windowDays <= 45) ScientificColors.CoralDim.copy(alpha = 0.6f) else ScientificColors.AmberDim.copy(alpha = 0.45f)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(bgTint)
            .border(1.dp, accentColor.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f),
            ) {
                Icon(Icons.Default.Bolt, contentDescription = null, tint = accentColor, modifier = Modifier.size(17.dp))
                Column {
                    Text(
                        titleText,
                        color = accentColor,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp,
                    )
                    Text(
                        "${urgentDisplay.size} distinct (${totalMatchingCount} total) eligible calls ≤${windowDays}d — ignores dropdown",
                        color = ScientificColors.TextSecondary,
                        fontSize = 9.5.sp,
                    )
                }
            }
        }

        // Window & grouping chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            listOf(45 to "≤45d", 90 to "≤90d", 120 to "≤120d").forEach { (days, label) ->
                FilterChip(
                    selected = windowDays == days,
                    onClick = { onChangeWindow(days) },
                    label = { Text(label, fontSize = 10.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = accentColor.copy(alpha = 0.25f),
                        selectedLabelColor = accentColor,
                    ),
                )
            }
            FilterChip(
                selected = groupPortable,
                onClick = onToggleGroupPortable,
                label = { Text(if (groupPortable) "Grouped Portable" else "All Countries Listed", fontSize = 10.sp) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = ScientificColors.VioletDim,
                    selectedLabelColor = ScientificColors.Violet,
                ),
            )
        }

        // Sort & Priority filter when > 5 urgent calls!
        if (urgentDisplay.size > 5 || radarPriority != "All") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Sort:", color = ScientificColors.TextMuted, fontSize = 9.5.sp)
                listOf("Soonest", "Fit %", "Net INR", "Savings", "Country").forEach { s ->
                    FilterChip(
                        selected = radarSort == s,
                        onClick = { radarSort = s },
                        label = { Text(s, fontSize = 9.5.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ScientificColors.CyanDim,
                            selectedLabelColor = ScientificColors.Cyan,
                        ),
                    )
                }
                Text("Pri:", color = ScientificColors.TextMuted, fontSize = 9.5.sp)
                listOf("All", "Critical", "High").forEach { pr ->
                    FilterChip(
                        selected = radarPriority == pr,
                        onClick = { radarPriority = pr },
                        label = { Text(pr, fontSize = 9.5.sp) },
                    )
                }
            }
        }

        // Urgent program quick-action cards
        if (itemsToRender.isEmpty()) {
            Text(
                "No eligible calls closing within $windowDays days.",
                color = ScientificColors.TextSecondary,
                fontSize = 11.5.sp,
                modifier = Modifier.padding(vertical = 4.dp),
            )
        } else {
            itemsToRender.forEach { p ->
                val c = countryByCode[p.countryCode]
                val fin = computeFinancials(p)
                val tr = trackerFor(p.id)
                val isCritical = p.daysToDeadline != null && p.daysToDeadline <= 45
                val dColor = if (isCritical) ScientificColors.Coral else ScientificColors.Amber
                val isGroupedEmbo = groupPortable && p.name.startsWith("EMBO ") && emboCountries.size > 1

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(9.dp))
                        .background(ScientificColors.BgObsidian.copy(alpha = 0.72f))
                        .border(0.75.dp, ScientificColors.BorderBright.copy(alpha = 0.6f), RoundedCornerShape(9.dp))
                        .clickable { onSelectProgram(p) }
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isGroupedEmbo) "EMBO Postdoctoral Fellowship (${emboCountries.size} EMBC countries)" else p.name,
                                color = ScientificColors.TextPrimary,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = if (isGroupedEmbo) {
                                    "Top: ${emboCountries.take(7).joinToString(", ")}${if (emboCountries.size > 7) " +${emboCountries.size - 7}" else ""}"
                                } else {
                                    "${c?.flag ?: ""} ${p.countryName} • Fit ${p.fitScore}% • Net ${Formatters.formatInrLakhs(fin.netMonthlyInr)}/mo"
                                },
                                color = ScientificColors.TextSecondary,
                                fontSize = 9.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = Formatters.formatShortDate(p.deadlineDate),
                                color = dColor,
                                fontSize = 10.5.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = Formatters.countdownBadge(p.daysToDeadline),
                                color = dColor,
                                fontSize = 9.5.sp,
                                fontFamily = FontFamily.Monospace,
                            )
                        }
                    }

                    // Quick Action Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(ScientificColors.CyanDim)
                                    .clickable { onSelectProgram(p) }
                                    .padding(horizontal = 7.dp, vertical = 3.dp),
                            ) {
                                Text("Quick View", color = ScientificColors.Cyan, fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold)
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(ScientificColors.BgCard)
                                    .border(0.5.dp, ScientificColors.BorderBright, RoundedCornerShape(5.dp))
                                    .clickable { onJumpToCountryTab(p.countryCode) }
                                    .padding(horizontal = 7.dp, vertical = 3.dp),
                            ) {
                                Text("${c?.flag ?: ""} ${c?.shortName ?: p.countryCode} Sheet →", color = ScientificColors.TextPrimary, fontSize = 9.5.sp)
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { onAddToCalendar(p) },
                                modifier = Modifier.size(28.dp),
                            ) {
                                Icon(
                                    Icons.Default.CalendarMonth,
                                    contentDescription = "Add to Calendar",
                                    tint = ScientificColors.Emerald,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                            IconButton(
                                onClick = { onToggleBookmark(p.id) },
                                modifier = Modifier.size(28.dp),
                            ) {
                                Icon(
                                    imageVector = if (tr.bookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                    contentDescription = "Save opportunity",
                                    tint = if (tr.bookmarked) ScientificColors.Amber else ScientificColors.TextMuted,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        if (urgentDisplay.size > 4) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(7.dp))
                    .background(ScientificColors.BgObsidian.copy(alpha = 0.45f))
                    .clickable { onToggleExpanded() }
                    .padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = if (expanded) "Show Top 4" else "Show All ${urgentDisplay.size} Urgent Deadlines",
                    color = accentColor,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@Composable
private fun KpiTile(
    label: String,
    value: String,
    sub: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(ScientificColors.BgCard)
            .border(1.dp, ScientificColors.Border, RoundedCornerShape(10.dp))
            .padding(11.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(label, color = ScientificColors.TextMuted, fontSize = 10.sp, maxLines = 1)
        Text(value, color = accent, fontSize = 16.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
        Text(sub, color = ScientificColors.TextSecondary, fontSize = 9.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
