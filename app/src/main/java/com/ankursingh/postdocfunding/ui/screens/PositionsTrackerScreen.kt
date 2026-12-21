package com.ankursingh.postdocfunding.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.ankursingh.postdocfunding.data.OpportunityLevel
import com.ankursingh.postdocfunding.data.TrackedPosition
import com.ankursingh.postdocfunding.data.UserProfile
import com.ankursingh.postdocfunding.ui.theme.ScientificColors
import com.ankursingh.postdocfunding.ui.components.PanelInfoTag
import com.ankursingh.postdocfunding.util.CoverLetterGenerator
import com.ankursingh.postdocfunding.util.Formatters
import java.io.File
import java.net.URLEncoder

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PositionsTrackerScreen(
    profile: UserProfile,
    positions: List<TrackedPosition>,
    fxToInr: Map<String, Double>,
    compareKeys: Set<String> = emptySet(),
    compareSelectMode: Boolean = false,
    onToggleCompareSelectMode: (() -> Unit)? = null,
    onToggleCompare: ((TrackedPosition) -> Unit)? = null,
    onGenerateCoverLetter: (TrackedPosition) -> Unit,
    onViewCoverLetter: (TrackedPosition) -> Unit = onGenerateCoverLetter,
    onAddPosition: (
        level: String,
        title: String,
        institution: String,
        pi: String,
        city: String,
        country: String,
        domain: String,
        source: String,
        currency: String,
        grossAnnual: Double,
        taxPct: Double,
        skills: String,
        deadline: String,
        url: String,
    ) -> Unit,
    onUpdateStatus: (String, String) -> Unit,
    onToggleBookmark: (String) -> Unit,
    onToggleDoc: (id: String, docId: String) -> Unit,
    onUpdateLinksAndDocs: (id: String, submittedUrl: String, extraDocsNote: String) -> Unit,
    onDeletePosition: (String) -> Unit,
    onOpenProfiles: () -> Unit,
    onOpenHandles: () -> Unit,
    onOpenAutoSync: () -> Unit,
    onOpenImport: () -> Unit,
    onOpenMap: () -> Unit = {},
    onOpenHelp: () -> Unit = {},
    onNotify: (String) -> Unit,
) {
    val context = LocalContext.current
    // Strict SINGLE education track — NEVER mixes Postdoc, PhD, Masters, and Bachelors!
    var activeLevel by remember(profile.id, profile.experienceLevel, profile.degreeTarget) {
        mutableStateOf(OpportunityLevel.defaultForProfile(profile))
    }
    var statusFilter by remember { mutableStateOf("All") }
    var sectorFilter by remember { mutableStateOf("All") }
    var bookmarkedOnly by remember { mutableStateOf(false) }
    var sortBy by remember { mutableStateOf("Best Match") }
    var search by remember { mutableStateOf("") }
    var visibleLimit by remember(activeLevel, statusFilter, sectorFilter, bookmarkedOnly, search) { mutableStateOf(25) }
    var showAddDialog by remember { mutableStateOf(false) }
    var showSummaryDialog by remember { mutableStateOf(false) }

    val activeKeywords = remember(profile, activeLevel) {
        val core = if (profile.isDefault) {
            "DNA nanotechnology, DNA hydrogels, origami, mechanobiology, mechanotransduction, BioAFM, super-resolution, confocal, 3D cell culture"
        } else {
            (profile.interests + profile.skills).take(7).joinToString(", ").ifBlank { "research, laboratory" }
        }
        "${activeLevel.queryHint}, $core"
    }

    // Strictly ONLY entries matching the single selected education level!
    val levelPositions = remember(positions, activeLevel) {
        positions.filter { it.level.equals(activeLevel.label, ignoreCase = true) }
    }
    val levelCounts = remember(positions) {
        OpportunityLevel.entries.associateWith { lv ->
            positions.count { it.level.equals(lv.label, ignoreCase = true) }
        }
    }

    val filtered = remember(levelPositions, statusFilter, sectorFilter, bookmarkedOnly, sortBy, search, profile) {
        val q = search.trim().lowercase()
        val base = levelPositions.filter { p ->
            val okSt = statusFilter == "All" || p.applicationStatus == statusFilter
            val okSec = sectorFilter == "All" || p.sectorLabel().equals(sectorFilter, ignoreCase = true)
            val okBm = !bookmarkedOnly || p.bookmarked
            val okQ = q.isEmpty() || "${p.positionTitle} ${p.institution} ${p.piOrLab} ${p.location} ${p.researchDomain} ${p.matchingSkills} ${p.sourcePlatform}".lowercase().contains(q)
            okSt && okSec && okBm && okQ
        }
        when (sortBy) {
            "Net INR" -> base.sortedByDescending { it.monthlyNetInr }
            "Gross INR" -> base.sortedByDescending { it.monthlyGrossInr }
            "Deadline" -> base.sortedBy { it.applicationDeadline }
            "PI A–Z" -> base.sortedBy { it.piOrLab.lowercase() }
            "Status" -> base.sortedBy { it.applicationStatus }
            "Date" -> base.sortedByDescending { it.dateDiscovered }
            else -> base.sortedByDescending { it.matchScoreFor(profile) }
        }
    }

    val completeCount = levelPositions.count { it.isComplete18of18() }
    val savedCount = levelPositions.count { it.bookmarked }

    if (showAddDialog) {
        AddTrackedPositionDialog(
            defaultLevel = activeLevel.label,
            defaultDomain = profile.interests.take(2).joinToString(", ").ifBlank { "Mechanobiology, Biophysics" },
            defaultSkills = profile.skills.take(4).joinToString(", ").ifBlank { "Confocal, Cell Culture" },
            fxToInr = fxToInr,
            onSave = { lvl, title, inst, pi, city, country, dom, src, cur, gross, tax, sk, dl, url ->
                onAddPosition(lvl, title, inst, pi, city, country, dom, src, cur, gross, tax, sk, dl, url)
                activeLevel = OpportunityLevel.fromLabel(lvl)
                showAddDialog = false
            },
            onOpenImport = {
                showAddDialog = false
                onOpenImport()
            },
            onDismiss = { showAddDialog = false },
        )
    }

    if (showSummaryDialog) {
        val summaryText = remember(filtered, profile, activeLevel) {
            "[${activeLevel.label.uppercase()} TRACK ONLY]\n" +
                CoverLetterGenerator.buildDailyChatSummary(filtered, profile)
        }
        Dialog(onDismissRequest = { showSummaryDialog = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(ScientificColors.BgElevated)
                    .border(1.dp, ScientificColors.BorderBright, RoundedCornerShape(16.dp))
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("${activeLevel.icon} ${activeLevel.label} Daily Summary (INR)", color = ScientificColors.Cyan, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Text(summaryText, color = ScientificColors.TextPrimary, fontSize = 10.5.sp, fontFamily = FontFamily.Monospace)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cb.setPrimaryClip(ClipData.newPlainText("${activeLevel.label} Summary", summaryText))
                            onNotify("Copied ${activeLevel.label} summary!")
                        },
                        modifier = Modifier.weight(1f),
                    ) { Text("Copy") }
                    Button(
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent.createChooser(
                                        Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, summaryText)
                                        },
                                        "Share ${activeLevel.label} Summary",
                                    ),
                                )
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ScientificColors.Cyan, contentColor = ScientificColors.BgObsidian),
                        modifier = Modifier.weight(1f),
                    ) { Text("Share", fontWeight = FontWeight.Bold) }
                }
                OutlinedButton(onClick = { showSummaryDialog = false }, modifier = Modifier.fillMaxWidth()) { Text("Close") }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Strict Single-Track Education Level Switcher (NO Mixing!)
        PanelInfoTag(
            text = "Tracks job openings strictly by career level (Postdoc, PhD, Masters, Bachelors, Faculty, Industry, Startups) with 18-column A–R tracking & map clustering.",
            accent = ScientificColors.Violet,
            onMoreHelp = onOpenHelp,
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedButton(onClick = onOpenMap, modifier = Modifier.weight(1f).height(34.dp)) {
                Text("🗺 Map (${positions.size} jobs)", color = ScientificColors.Cyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
            OutlinedButton(onClick = onOpenHelp, modifier = Modifier.height(34.dp)) {
                Text("? Help", color = ScientificColors.Amber, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(ScientificColors.BgCard)
                .border(1.dp, ScientificColors.Violet.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("SELECT SINGLE TRACK (NO MIXING)", color = ScientificColors.Violet, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.6.sp)
                Text("Auto: ${OpportunityLevel.defaultForProfile(profile).label}", color = ScientificColors.Emerald, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
            }
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                OpportunityLevel.entries.forEach { lv ->
                    val sel = activeLevel == lv
                    val cnt = levelCounts[lv] ?: 0
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (sel) ScientificColors.VioletDim else ScientificColors.BgElevated)
                            .border(1.dp, if (sel) ScientificColors.Violet else ScientificColors.Border, RoundedCornerShape(8.dp))
                            .clickable {
                                activeLevel = lv
                                statusFilter = "All"
                                sectorFilter = "All"
                                bookmarkedOnly = false
                            }
                            .padding(vertical = 7.dp, horizontal = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${lv.icon} ${lv.label}", color = if (sel) ScientificColors.Violet else ScientificColors.TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            Text("$cnt item${if (cnt == 1) "" else "s"}", color = if (sel) ScientificColors.TextPrimary else ScientificColors.TextMuted, fontSize = 8.sp, fontFamily = FontFamily.Monospace)
                        }
                    }
                }
            }
            Text(activeLevel.guidance, color = ScientificColors.TextSecondary, fontSize = 9.5.sp)
        }

        // Header Card: Active User Keywords + Master Sheet Sync Guardrail
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(ScientificColors.BgCard)
                .border(1.dp, ScientificColors.Border, RoundedCornerShape(12.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("${activeLevel.icon} ${activeLevel.label.uppercase()} TRACK • ${profile.name.uppercase()}", color = ScientificColors.Cyan, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                Text("Switch / CV", color = ScientificColors.Emerald, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clickable { onOpenProfiles() })
            }
            Text("Tailored Query: $activeKeywords", color = ScientificColors.TextSecondary, fontSize = 10.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)

            // Active Social Handles Row
            val activeHandles = profile.handles.activeHandleBadges()
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Active:", color = ScientificColors.TextMuted, fontSize = 9.5.sp)
                if (activeHandles.isEmpty()) {
                    Text("No handles connected", color = ScientificColors.Amber, fontSize = 9.5.sp, modifier = Modifier.clickable { onOpenHandles() })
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
                }
            }

            HorizontalDivider(color = ScientificColors.Border)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Master Sheet: Sheet1!A2:R • ${activeLevel.label} only", color = ScientificColors.TextPrimary, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
                    Text("ID: ${TrackedPosition.MASTER_SHEET_ID.take(18)}… • Folder: ${TrackedPosition.ROOT_FOLDER_NAME}/", color = ScientificColors.TextMuted, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(ScientificColors.EmeraldDim)
                        .padding(horizontal = 7.dp, vertical = 3.dp),
                ) {
                    Text("$completeCount/${levelPositions.size} A–R ✓", color = ScientificColors.Emerald, fontSize = 9.5.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                }
            }

            // Action Row
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                ActionChip("➕ Add ${activeLevel.label}", ScientificColors.Emerald, ScientificColors.EmeraldDim) { showAddDialog = true }
                ActionChip("⏰ Auto-Sync", ScientificColors.Cyan, ScientificColors.CyanDim) { onOpenAutoSync() }
                ActionChip("📥 Import Data", ScientificColors.Amber, ScientificColors.AmberDim) { onOpenImport() }
                if (onToggleCompareSelectMode != null) {
                    ActionChip(
                        if (compareSelectMode) "☑ Selecting (${compareKeys.size}/10)" else "☑ Compare",
                        if (compareSelectMode) ScientificColors.Cyan else ScientificColors.Violet,
                        if (compareSelectMode) ScientificColors.CyanDim else ScientificColors.VioletDim,
                    ) { onToggleCompareSelectMode() }
                }
                ActionChip("📋 Copy A–R TSV", ScientificColors.Cyan, ScientificColors.CyanDim) {
                    val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cb.setPrimaryClip(ClipData.newPlainText("${activeLevel.label} A–R TSV", CoverLetterGenerator.buildSheet1AtoRTsv(filtered)))
                    onNotify("Copied ${filtered.size} ${activeLevel.label} A–R rows (TSV)!")
                }
                ActionChip("↗ Export CSV", ScientificColors.Violet, ScientificColors.VioletDim) {
                    val csv = CoverLetterGenerator.buildSheet1AtoRCsv(filtered)
                    runCatching {
                        context.startActivity(
                            Intent.createChooser(
                                Intent(Intent.ACTION_SEND).apply {
                                    type = "text/csv"
                                    putExtra(Intent.EXTRA_SUBJECT, "${activeLevel.label} Positions Tracker — Sheet1!A2:R")
                                    putExtra(Intent.EXTRA_TEXT, csv)
                                },
                                "Export ${activeLevel.label} CSV",
                            ),
                        )
                    }
                }
                ActionChip("📊 Summary", ScientificColors.Amber, ScientificColors.AmberDim) { showSummaryDialog = true }
                ActionChip("🔗 Master Sheet", ScientificColors.Sky, ScientificColors.SkyDim) {
                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(TrackedPosition.MASTER_SHEET_URL))) }
                }
            }
        }

        // Career / Faculty Portals Deep-Link Scan Row (strictly tailored to activeLevel + user interests!)
        val activePortals = remember(activeLevel) { OpportunityLevel.portalsForLevel(activeLevel) }
        Text("SCAN ${activePortals.size} PORTALS FOR ${activeLevel.label.uppercase()} + YOUR INTERESTS", color = ScientificColors.TextSecondary, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            val topKw = URLEncoder.encode(
                "${profile.interests.take(2).joinToString(" ").ifBlank { "biology biophysics" }} ${activeLevel.queryHint}",
                "UTF-8",
            )
            activePortals.forEach { (portal, base) ->
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(7.dp))
                        .background(ScientificColors.BgCard)
                        .border(0.75.dp, ScientificColors.BorderBright, RoundedCornerShape(7.dp))
                        .clickable {
                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("$base$topKw"))) }
                        }
                        .padding(horizontal = 9.dp, vertical = 6.dp),
                ) {
                    Text("$portal ↗", color = ScientificColors.Sky, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        // Search, Sort & Filter Row
        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            placeholder = { Text("Search ${activeLevel.label} PI, university, skill, platform…", fontSize = 11.5.sp) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FilterChip(
                selected = bookmarkedOnly,
                onClick = { bookmarkedOnly = !bookmarkedOnly },
                label = { Text("★ Saved ($savedCount)", fontSize = 9.5.sp) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = ScientificColors.AmberDim,
                    selectedLabelColor = ScientificColors.Amber,
                ),
            )
            Text("Sort:", color = ScientificColors.TextMuted, fontSize = 9.5.sp)
            listOf("Best Match", "Net INR", "Gross INR", "Deadline", "PI A–Z", "Status", "Date").forEach { s ->
                FilterChip(
                    selected = sortBy == s,
                    onClick = { sortBy = s },
                    label = { Text(s, fontSize = 9.5.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ScientificColors.CyanDim,
                        selectedLabelColor = ScientificColors.Cyan,
                    ),
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Sector:", color = ScientificColors.TextMuted, fontSize = 9.5.sp)
            listOf("All", "Academia", "Pharma", "Biotech", "Startup").forEach { sec ->
                FilterChip(
                    selected = sectorFilter == sec,
                    onClick = { sectorFilter = sec },
                    label = { Text(sec, fontSize = 9.5.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ScientificColors.VioletDim,
                        selectedLabelColor = ScientificColors.Violet,
                    ),
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Status:", color = ScientificColors.TextMuted, fontSize = 9.5.sp)
            listOf("All", "Discovered", "Shortlisted", "Contacting PI", "Applied", "Interview", "Offer").forEach { st ->
                FilterChip(
                    selected = statusFilter == st,
                    onClick = { statusFilter = st },
                    label = { Text(st, fontSize = 9.5.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ScientificColors.EmeraldDim,
                        selectedLabelColor = ScientificColors.Emerald,
                    ),
                )
            }
        }

        Text(
            "${filtered.size} / ${levelPositions.size} ${activeLevel.label.uppercase()} POSITIONS (NO OTHER LEVELS MIXED)",
            color = ScientificColors.TextMuted,
            fontSize = 9.5.sp,
            fontFamily = FontFamily.Monospace,
        )

        if (filtered.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(ScientificColors.BgCard)
                    .border(1.dp, ScientificColors.Border, RoundedCornerShape(12.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text("${activeLevel.icon} No ${activeLevel.label} entries match", color = ScientificColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Text(
                    "Only ${activeLevel.label} positions are shown here so tracks never mix. Tap \"➕ Add ${activeLevel.label}\" or \"📥 Import Data\" (Excel/Sheets/PDF/Image/Text) to populate this track.",
                    color = ScientificColors.TextSecondary,
                    fontSize = 10.5.sp,
                )
            }
        }

        filtered.take(visibleLimit).forEach { pos ->
            PositionCard(
                pos = pos,
                profile = profile,
                context = context,
                inCompare = "pos_${pos.id}" in compareKeys,
                showCheckbox = compareSelectMode,
                onToggleCompare = onToggleCompare?.let { cb -> { cb(pos) } },
                onGenerateCoverLetter = { onGenerateCoverLetter(pos) },
                onViewCoverLetter = { onViewCoverLetter(pos) },
                onUpdateStatus = { st -> onUpdateStatus(pos.id, st) },
                onToggleBookmark = { onToggleBookmark(pos.id) },
                onToggleDoc = { docId -> onToggleDoc(pos.id, docId) },
                onSaveLinksAndDocs = { subUrl, extra -> onUpdateLinksAndDocs(pos.id, subUrl, extra) },
                onDelete = { onDeletePosition(pos.id) },
                onNotify = onNotify,
            )
        }
        if (filtered.size > visibleLimit) {
            OutlinedButton(
                onClick = { visibleLimit += 25 },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    "Load More (+25) • Showing $visibleLimit of ${filtered.size}",
                    color = ScientificColors.Cyan,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
        Spacer(Modifier.height(14.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PositionCard(
    pos: TrackedPosition,
    profile: UserProfile,
    context: Context,
    inCompare: Boolean = false,
    showCheckbox: Boolean = false,
    onToggleCompare: (() -> Unit)? = null,
    onGenerateCoverLetter: () -> Unit,
    onViewCoverLetter: () -> Unit = onGenerateCoverLetter,
    onUpdateStatus: (String) -> Unit,
    onToggleBookmark: () -> Unit,
    onToggleDoc: (String) -> Unit,
    onSaveLinksAndDocs: (submittedUrl: String, extraDocsNote: String) -> Unit,
    onDelete: () -> Unit,
    onNotify: (String) -> Unit,
) {
    var showDocs by remember(pos.id) { mutableStateOf(false) }
    var submittedUrlDraft by remember(pos.id, pos.submittedUrl) { mutableStateOf(pos.submittedUrl) }
    var extraDocsDraft by remember(pos.id, pos.extraDocsNote) { mutableStateOf(pos.extraDocsNote) }

    val reqDocs = remember(pos.level) { OpportunityLevel.requiredDocsForLevel(pos.level) }
    val docsReady = reqDocs.count { it.id in pos.readyDocs }
    val matchPct = remember(pos, profile) { pos.matchScoreFor(profile) }

    fun sharePositionBrief() {
        val readyList = reqDocs.filter { it.id in pos.readyDocs }.joinToString(", ") { it.label }.ifBlank { "None yet" }
        val missingList = reqDocs.filter { it.id !in pos.readyDocs }.joinToString(", ") { it.label }.ifBlank { "All ready!" }
        val text = buildString {
            appendLine("${OpportunityLevel.fromLabel(pos.level).icon} [${pos.level}] ${pos.positionTitle}")
            appendLine("PI / Lab: ${pos.piOrLab}")
            appendLine("Institution: ${pos.institution} (${pos.location})")
            appendLine("Domain: ${pos.researchDomain} • Match: $matchPct%")
            appendLine("Compensation: ${pos.statedGrossSalary} | Gross INR/mo: ${Formatters.formatInrExact(pos.monthlyGrossInr)} | Est. Net INR/mo: ${Formatters.formatInrExact(pos.monthlyNetInr)} (Tax ${pos.taxDeductionPct}%)")
            appendLine("Deadline: ${pos.applicationDeadline} | Status: ${pos.applicationStatus}")
            appendLine("Listing URL: ${pos.applicationLink}")
            if (pos.submittedUrl.isNotBlank()) appendLine("Applied / Receipt Link: ${pos.submittedUrl}")
            appendLine("Cover Letter: ${pos.coverLetterUrlOrPath}")
            appendLine("Folder: ${pos.driveFolderUrlOrPath}")
            appendLine("Required Docs Ready ($docsReady/${reqDocs.size}): $readyList")
            appendLine("Missing Docs: $missingList")
            if (pos.extraDocsNote.isNotBlank()) appendLine("Extra Docs / Notes: ${pos.extraDocsNote}")
        }
        runCatching {
            context.startActivity(
                Intent.createChooser(
                    Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, "[${pos.level}] ${pos.positionTitle}")
                        putExtra(Intent.EXTRA_TEXT, text)
                    },
                    "Share Position & Required Docs",
                ),
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (showCheckbox && inCompare) ScientificColors.CyanDim.copy(alpha = 0.25f) else ScientificColors.BgCard)
            .border(1.dp, if (inCompare) ScientificColors.Cyan else if (pos.bookmarked) ScientificColors.Amber.copy(alpha = 0.65f) else ScientificColors.Border, RoundedCornerShape(12.dp))
            .then(if (showCheckbox && onToggleCompare != null) Modifier.clickable { onToggleCompare() } else Modifier)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
            if (showCheckbox && onToggleCompare != null) {
                Checkbox(
                    checked = inCompare,
                    onCheckedChange = { onToggleCompare() },
                    colors = CheckboxDefaults.colors(
                        checkedColor = ScientificColors.Cyan,
                        checkmarkColor = ScientificColors.BgObsidian,
                    ),
                    modifier = Modifier.size(28.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    MiniBadge("Match $matchPct%", ScientificColors.Cyan, ScientificColors.CyanDim)
                    MiniBadge(pos.sourcePlatform, ScientificColors.Sky, ScientificColors.SkyDim)
                    if (pos.isComplete18of18()) MiniBadge("18/18 ✓", ScientificColors.Emerald, ScientificColors.EmeraldDim)
                    MiniBadge("Docs $docsReady/${reqDocs.size}", if (docsReady == reqDocs.size) ScientificColors.Emerald else ScientificColors.Amber, if (docsReady == reqDocs.size) ScientificColors.EmeraldDim else ScientificColors.AmberDim)
                }
                Spacer(Modifier.height(4.dp))
                Text(pos.positionTitle, color = ScientificColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Text("${pos.piOrLab} • ${pos.institution} (${pos.location})", color = ScientificColors.TextSecondary, fontSize = 10.5.sp)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                val isApplied = pos.applicationStatus in setOf("Applied", "Interview", "Offer")
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isApplied) ScientificColors.Emerald else androidx.compose.ui.graphics.Color.Transparent)
                        .border(
                            1.dp,
                            if (isApplied) ScientificColors.Emerald else ScientificColors.TextMuted.copy(alpha = 0.55f),
                            RoundedCornerShape(14.dp),
                        )
                        .clickable {
                            val next = if (isApplied) "Discovered" else "Applied"
                            onUpdateStatus(next)
                            onNotify(if (isApplied) "Marked as Not Applied yet" else "✎ Marked as Applied ✓")
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Default.Edit,
                        contentDescription = if (isApplied) "Applied" else "Not Applied Yet",
                        tint = if (isApplied) ScientificColors.BgObsidian else ScientificColors.TextMuted,
                        modifier = Modifier.size(14.dp),
                    )
                }
                IconButton(onClick = onToggleBookmark, modifier = Modifier.size(28.dp)) {
                    Icon(
                        if (pos.bookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                        contentDescription = "Bookmark",
                        tint = if (pos.bookmarked) ScientificColors.Amber else ScientificColors.TextMuted,
                        modifier = Modifier.size(18.dp),
                    )
                }
                IconButton(onClick = { sharePositionBrief() }, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Default.Share, contentDescription = "Share", tint = ScientificColors.Cyan, modifier = Modifier.size(16.dp))
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(26.dp)) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = ScientificColors.Coral, modifier = Modifier.size(16.dp))
                }
            }
        }

        // Compensation Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(7.dp))
                .background(ScientificColors.BgElevated)
                .padding(horizontal = 9.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            CompCol("Gross/mo INR", Formatters.formatInrLakhs(pos.monthlyGrossInr), ScientificColors.TextPrimary)
            CompCol("Est. Net/mo INR", Formatters.formatInrLakhs(pos.monthlyNetInr), ScientificColors.Cyan)
            CompCol("Net Local", Formatters.formatLocal(pos.currencySymbol, pos.monthlyNetLocal), ScientificColors.Emerald)
            CompCol("Tax / DL", "${pos.taxDeductionPct}% • ${pos.applicationDeadline}", ScientificColors.Amber)
        }

        Text("Domain (F): ${pos.researchDomain}", color = ScientificColors.TextSecondary, fontSize = 10.sp)
        Text("Skills (M): ${pos.matchingSkills}", color = ScientificColors.Cyan, fontSize = 10.sp)
        Text(
            "Discovered: ${pos.dateDiscovered.ifBlank { "—" }}  •  Incorporated: ${pos.dateIncorporated.ifBlank { pos.dateDiscovered.ifBlank { "—" } }}",
            color = ScientificColors.TextMuted,
            fontSize = 9.sp,
            fontFamily = FontFamily.Monospace,
        )

        // Status Switcher Row (Col P)
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            listOf("Discovered", "Shortlisted", "Contacting PI", "Applied", "Interview", "Offer").forEach { st ->
                val sel = pos.applicationStatus == st
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(5.dp))
                        .background(if (sel) ScientificColors.EmeraldDim else ScientificColors.BgElevated)
                        .border(0.5.dp, if (sel) ScientificColors.Emerald else ScientificColors.Border, RoundedCornerShape(5.dp))
                        .clickable { onUpdateStatus(st) }
                        .padding(horizontal = 7.dp, vertical = 3.dp),
                ) {
                    Text(st, color = if (sel) ScientificColors.Emerald else ScientificColors.TextMuted, fontSize = 9.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal)
                }
            }
        }

        // Expandable Required Documents & Applied Links Panel
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(7.dp))
                .background(ScientificColors.BgElevated)
                .clickable { showDocs = !showDocs }
                .padding(horizontal = 9.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "📄 ${pos.level} Required Documents & Applied Links ($docsReady/${reqDocs.size} ready)",
                color = ScientificColors.Emerald,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
            )
            Icon(
                if (showDocs) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = null,
                tint = ScientificColors.TextSecondary,
                modifier = Modifier.size(16.dp),
            )
        }

        if (showDocs) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(ScientificColors.BgElevated)
                    .padding(9.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                reqDocs.forEach { doc ->
                    val ready = doc.id in pos.readyDocs
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (ready) ScientificColors.EmeraldDim.copy(alpha = 0.5f) else ScientificColors.BgCard)
                            .clickable { onToggleDoc(doc.id) }
                            .padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(17.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(if (ready) ScientificColors.Emerald else ScientificColors.BgHeader),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (ready) {
                                Icon(Icons.Default.Check, contentDescription = null, tint = ScientificColors.BgObsidian, modifier = Modifier.size(11.dp))
                            } else {
                                Icon(Icons.Default.Description, contentDescription = null, tint = ScientificColors.TextMuted, modifier = Modifier.size(10.dp))
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "${doc.label} ${if (doc.mandatory) "(REQ)" else "(OPT)"}",
                                color = if (ready) ScientificColors.Emerald else ScientificColors.TextPrimary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(doc.note, color = ScientificColors.TextMuted, fontSize = 9.sp)
                        }
                    }
                }
                OutlinedTextField(
                    value = submittedUrlDraft,
                    onValueChange = { submittedUrlDraft = it },
                    label = { Text("Applied Portal / Confirmation Receipt URL", fontSize = 9.5.sp) },
                    placeholder = { Text("https://portal.uni.edu/application/123", fontSize = 9.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = extraDocsDraft,
                    onValueChange = { extraDocsDraft = it },
                    label = { Text("Specific Extra Docs / Submission Notes", fontSize = 9.5.sp) },
                    placeholder = { Text("e.g., Ethics form, 2-min video pitch, referee reminders…", fontSize = 9.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Button(
                    onClick = { onSaveLinksAndDocs(submittedUrlDraft, extraDocsDraft) },
                    colors = ButtonDefaults.buttonColors(containerColor = ScientificColors.Emerald, contentColor = ScientificColors.BgObsidian),
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Save Applied Link & Doc Notes", fontSize = 10.5.sp, fontWeight = FontWeight.Bold) }
            }
        }

        Text("Folder (R): ${pos.driveFolderUrlOrPath}", color = ScientificColors.TextMuted, fontSize = 9.sp, fontFamily = FontFamily.Monospace, maxLines = 1, overflow = TextOverflow.Ellipsis)

        // Document & Portal Actions (Col O, Q, R + Applied Link + Share!)
        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            val hasLetter = pos.coverLetterUrlOrPath.startsWith("/") && File(pos.coverLetterUrlOrPath).exists()
            ActionChip(if (hasLetter) "Regen Letter" else "📝 Gen Cover Letter", ScientificColors.Cyan, ScientificColors.CyanDim) { onGenerateCoverLetter() }
            if (hasLetter) {
                ActionChip("View / Edit Letter", ScientificColors.Emerald, ScientificColors.EmeraldDim) { onViewCoverLetter() }
            }
            ActionChip("Listing ↗", ScientificColors.Sky, ScientificColors.SkyDim) {
                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(pos.applicationLink))) }
                    .onFailure { onNotify("Invalid listing URL") }
            }
            if (pos.submittedUrl.startsWith("http")) {
                ActionChip("Applied Link ↗", ScientificColors.Emerald, ScientificColors.EmeraldDim) {
                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(pos.submittedUrl))) }
                }
            }
            ActionChip("↗ Share Card", ScientificColors.Violet, ScientificColors.VioletDim) { sharePositionBrief() }
            if (onToggleCompare != null) {
                ActionChip(
                    if (inCompare) "✓ Compare" else "⚖️ + Compare",
                    if (inCompare) ScientificColors.Cyan else ScientificColors.Amber,
                    if (inCompare) ScientificColors.CyanDim else ScientificColors.AmberDim,
                ) { onToggleCompare() }
            }
        }
    }
}

@Composable
private fun CompCol(label: String, valTxt: String, color: Color) {
    Column {
        Text(label, color = ScientificColors.TextMuted, fontSize = 8.5.sp)
        Text(valTxt, color = color, fontSize = 9.5.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun MiniBadge(text: String, fg: Color, bg: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(bg)
            .padding(horizontal = 5.dp, vertical = 2.dp),
    ) {
        Text(text, color = fg, fontSize = 9.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun ActionChip(label: String, fg: Color, bg: Color, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(bg)
            .clickable { onClick() }
            .padding(horizontal = 8.dp, vertical = 5.dp),
    ) {
        Text(label, color = fg, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddTrackedPositionDialog(
    defaultLevel: String,
    defaultDomain: String,
    defaultSkills: String,
    fxToInr: Map<String, Double>,
    onSave: (
        level: String, title: String, institution: String, pi: String,
        city: String, country: String, domain: String, source: String,
        currency: String, grossAnnual: Double, taxPct: Double,
        skills: String, deadline: String, url: String,
    ) -> Unit,
    onOpenImport: () -> Unit = {},
    onDismiss: () -> Unit,
) {
    var level by remember { mutableStateOf(defaultLevel) }
    var title by remember { mutableStateOf("") }
    var inst by remember { mutableStateOf("") }
    var pi by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("") }
    var country by remember { mutableStateOf("Germany") }
    var domain by remember { mutableStateOf(defaultDomain) }
    var source by remember { mutableStateOf("Nature Careers") }
    var currency by remember { mutableStateOf("EUR") }
    var grossTxt by remember { mutableStateOf("60000") }
    var taxTxt by remember { mutableStateOf("28") }
    var skills by remember { mutableStateOf(defaultSkills) }
    var deadline by remember { mutableStateOf("2027-03-31") }
    var url by remember { mutableStateOf("https://") }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(ScientificColors.BgElevated)
                .border(1.dp, ScientificColors.BorderBright, RoundedCornerShape(16.dp))
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("Add $level Opportunity (A–R)", color = ScientificColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Text("Enforces Completeness Rule: all 18 columns (A–R), nested folder & cover letter path auto-populated!", color = ScientificColors.Emerald, fontSize = 10.sp)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(onClick = onOpenImport, modifier = Modifier.weight(1f).height(34.dp)) {
                    Text("📄 Excel / CSV", fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = ScientificColors.Emerald)
                }
                OutlinedButton(onClick = onOpenImport, modifier = Modifier.weight(1f).height(34.dp)) {
                    Text("🔗 Google Sheet URL", fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = ScientificColors.Cyan)
                }
            }

            FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                OpportunityLevel.entries.forEach { lv ->
                    FilterChip(selected = level == lv.label, onClick = { level = lv.label }, label = { Text("${lv.icon} ${lv.label}", fontSize = 10.sp) })
                }
            }
            OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Position Title (Col B)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = inst, onValueChange = { inst = it }, label = { Text("Institution / University (Col C)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = pi, onValueChange = { pi = it }, label = { Text("PI / Lab Group (Col D)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("City", fontSize = 10.sp) }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = country, onValueChange = { country = it }, label = { Text("Country", fontSize = 10.sp) }, singleLine = true, modifier = Modifier.weight(1f))
            }
            OutlinedTextField(value = domain, onValueChange = { domain = it }, label = { Text("Research Domain (Col F)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = source, onValueChange = { source = it }, label = { Text("Source Platform (Col G)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(value = currency, onValueChange = { currency = it.uppercase() }, label = { Text("Curr.", fontSize = 10.sp) }, singleLine = true, modifier = Modifier.weight(0.6f))
                OutlinedTextField(value = grossTxt, onValueChange = { grossTxt = it }, label = { Text("Gross/yr", fontSize = 10.sp) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = taxTxt, onValueChange = { taxTxt = it }, label = { Text("Tax %", fontSize = 10.sp) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(0.7f))
            }
            OutlinedTextField(value = skills, onValueChange = { skills = it }, label = { Text("Matching Skills (Col M)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = deadline, onValueChange = { deadline = it }, label = { Text("Deadline (Col N)", fontSize = 10.sp) }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = url, onValueChange = { url = it }, label = { Text("Application URL (Col O)") }, singleLine = true, modifier = Modifier.fillMaxWidth())

            val previewFx = fxToInr[currency] ?: 95.0
            val gMoInr = ((grossTxt.toDoubleOrNull() ?: 0.0) / 12.0) * previewFx
            Text("Auto-calc INR Gross/mo: ${Formatters.formatInrExact(gMoInr)}", color = ScientificColors.Cyan, fontSize = 10.sp, fontFamily = FontFamily.Monospace)

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancel") }
                Button(
                    onClick = {
                        onSave(
                            level,
                            title.ifBlank { "Research Position" },
                            inst.ifBlank { "Host University" },
                            pi.ifBlank { "PI Group" },
                            city.ifBlank { "City" },
                            country.ifBlank { "Germany" },
                            domain.ifBlank { "Biophysics" },
                            source.ifBlank { "Manual" },
                            currency.ifBlank { "EUR" },
                            grossTxt.toDoubleOrNull() ?: 50000.0,
                            taxTxt.toDoubleOrNull() ?: 25.0,
                            skills.ifBlank { "Verify on listing" },
                            deadline.ifBlank { "Rolling" },
                            url.ifBlank { "https://euraxess.ec.europa.eu" },
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ScientificColors.Emerald, contentColor = ScientificColors.BgObsidian),
                    modifier = Modifier.weight(1f),
                ) { Text("Save A–R", fontWeight = FontWeight.Bold) }
            }
        }
    }
}
