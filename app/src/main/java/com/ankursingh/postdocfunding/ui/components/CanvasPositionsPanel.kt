package com.ankursingh.postdocfunding.ui.components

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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ankursingh.postdocfunding.data.ApplicationStage
import com.ankursingh.postdocfunding.data.FundingProgram
import com.ankursingh.postdocfunding.data.OpportunityLevel
import com.ankursingh.postdocfunding.data.ProgramTrackerRecord
import com.ankursingh.postdocfunding.data.TrackedPosition
import com.ankursingh.postdocfunding.data.UserProfile
import com.ankursingh.postdocfunding.ui.theme.ScientificColors
import com.ankursingh.postdocfunding.util.Formatters

/**
 * Clean, toggle-driven Canvas card reflecting ALL career tracks (Postdoc, PhD,
 * Masters, Bachelors, Faculty, Industry, Startups) without repetitive labels.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CanvasOpportunitiesCard(
    profile: UserProfile,
    positions: List<TrackedPosition>,
    enabledTracks: Set<String>,
    compareKeys: Set<String> = emptySet(),
    compareSelectMode: Boolean = false,
    onToggleCompare: ((TrackedPosition) -> Unit)? = null,
    onToggleTrack: (String) -> Unit,
    onSetAllTracks: (Boolean) -> Unit,
    onToggleBookmark: (String) -> Unit,
    onOpenFullTracker: () -> Unit,
) {
    val context = LocalContext.current
    var sectorFilter by remember { mutableStateOf("All") }
    var sortBy by remember { mutableStateOf("Best Match") }
    var expanded by remember { mutableStateOf(false) }

    val trackCounts = remember(positions) {
        OpportunityLevel.entries.associate { lv ->
            lv.label to positions.count { it.level.equals(lv.label, ignoreCase = true) }
        }
    }

    val filtered = remember(positions, enabledTracks, sectorFilter, sortBy, profile) {
        val base = positions.filter { p ->
            val trackOk = enabledTracks.any { it.equals(p.level, ignoreCase = true) }
            val secOk = sectorFilter == "All" || p.sectorLabel().equals(sectorFilter, ignoreCase = true)
            trackOk && secOk
        }
        when (sortBy) {
            "Net INR" -> base.sortedByDescending { it.monthlyNetInr }
            "Deadline" -> base.sortedBy { it.applicationDeadline }
            else -> base.sortedByDescending { it.matchScoreFor(profile) }
        }
    }

    val shown = if (expanded) filtered.take(15) else filtered.take(5)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(ScientificColors.BgCard)
            .border(1.dp, ScientificColors.Violet.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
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
                    "OPPORTUNITIES BY TRACK",
                    color = ScientificColors.Violet,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.6.sp,
                )
                Text(
                    "${filtered.size} shown across ${enabledTracks.size}/${OpportunityLevel.entries.size} active tracks",
                    color = ScientificColors.TextSecondary,
                    fontSize = 9.5.sp,
                )
            }
            Text(
                "Open Tracker →",
                color = ScientificColors.Cyan,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.clickable { onOpenFullTracker() },
            )
        }

        // Toggle-based track pills (Postdoc / PhD / Masters / Bachelors / Faculty / Industry / Startups)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            OpportunityLevel.entries.forEach { lv ->
                val on = enabledTracks.any { it.equals(lv.label, ignoreCase = true) }
                val cnt = trackCounts[lv.label] ?: 0
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(7.dp))
                        .background(if (on) ScientificColors.VioletDim else ScientificColors.BgElevated)
                        .border(0.75.dp, if (on) ScientificColors.Violet else ScientificColors.Border, RoundedCornerShape(7.dp))
                        .clickable { onToggleTrack(lv.label) }
                        .padding(horizontal = 7.dp, vertical = 4.dp),
                ) {
                    Text(
                        "${lv.icon} ${lv.label} ($cnt)",
                        color = if (on) ScientificColors.Violet else ScientificColors.TextMuted,
                        fontSize = 9.5.sp,
                        fontWeight = if (on) FontWeight.Bold else FontWeight.Normal,
                    )
                }
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(7.dp))
                    .background(ScientificColors.BgHeader)
                    .clickable { onSetAllTracks(enabledTracks.size < OpportunityLevel.entries.size) }
                    .padding(horizontal = 7.dp, vertical = 4.dp),
            ) {
                Text(
                    if (enabledTracks.size < OpportunityLevel.entries.size) "All On" else "Clear",
                    color = ScientificColors.TextSecondary,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }

        // Clean Sector & Sort Filter Strip
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            listOf("All", "Academia", "Pharma", "Biotech", "Startup").forEach { sec ->
                FilterChip(
                    selected = sectorFilter == sec,
                    onClick = { sectorFilter = sec },
                    label = { Text(sec, fontSize = 9.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ScientificColors.EmeraldDim,
                        selectedLabelColor = ScientificColors.Emerald,
                    ),
                )
            }
            Text("•", color = ScientificColors.TextMuted, fontSize = 10.sp)
            listOf("Best Match", "Net INR", "Deadline").forEach { s ->
                FilterChip(
                    selected = sortBy == s,
                    onClick = { sortBy = s },
                    label = { Text(s, fontSize = 9.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ScientificColors.CyanDim,
                        selectedLabelColor = ScientificColors.Cyan,
                    ),
                )
            }
        }

        if (shown.isEmpty()) {
            Text(
                "Toggle at least one track above to view matching opportunities.",
                color = ScientificColors.TextMuted,
                fontSize = 10.sp,
            )
        } else {
            shown.forEach { p ->
                val sec = p.sectorLabel()
                val match = p.matchScoreFor(profile)
                val inComp = "pos_${p.id}" in compareKeys
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (compareSelectMode && inComp) ScientificColors.CyanDim.copy(alpha = 0.3f) else ScientificColors.BgElevated)
                        .border(0.75.dp, if (inComp) ScientificColors.Cyan else ScientificColors.Border.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                        .clickable {
                            if (compareSelectMode && onToggleCompare != null) onToggleCompare(p)
                            else runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(p.applicationLink))) }
                        }
                        .padding(horizontal = 9.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    if (compareSelectMode && onToggleCompare != null) {
                        Checkbox(
                            checked = inComp,
                            onCheckedChange = { onToggleCompare(p) },
                            colors = CheckboxDefaults.colors(
                                checkedColor = ScientificColors.Cyan,
                                checkmarkColor = ScientificColors.BgObsidian,
                            ),
                            modifier = Modifier.size(26.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            p.positionTitle,
                            color = ScientificColors.TextPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            "${p.level} • $sec • ${p.country} • Net ${Formatters.formatInrLakhs(p.monthlyNetInr)}/mo • $match%",
                            color = ScientificColors.Cyan,
                            fontSize = 9.sp,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    IconButton(onClick = { onToggleBookmark(p.id) }, modifier = Modifier.size(26.dp)) {
                        Icon(
                            if (p.bookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                            contentDescription = "Save",
                            tint = if (p.bookmarked) ScientificColors.Amber else ScientificColors.TextMuted,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
            if (filtered.size > 5) {
                Text(
                    if (expanded) "Show less ▲" else "Show more (${filtered.size - 5} more) ▼",
                    color = ScientificColors.Violet,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable { expanded = !expanded }.padding(top = 2.dp),
                )
            }
        }
    }
}

/**
 * Unified Canvas panel tracking BOTH:
 * 1. Applied posts & submitted fellowships
 * 2. Outdated / past-deadline entries needing verification or cleanup
 */
@Composable
fun CanvasOutdatedAppliedCard(
    programs: List<FundingProgram>,
    trackerFor: (String) -> ProgramTrackerRecord,
    positions: List<TrackedPosition>,
    lastCheckLabel: String,
    isChecking: Boolean,
    onLiveCheck: () -> Unit,
    onSelectProgram: (FundingProgram) -> Unit,
    onDeletePosition: (String) -> Unit,
) {
    val context = LocalContext.current
    var tab by remember { mutableStateOf("Applied") } // "Applied" | "Outdated"

    val appliedProgs = remember(programs, trackerFor) {
        programs.filter { trackerFor(it.id).stage.ordinal >= ApplicationStage.SUBMITTED.ordinal }
    }
    val appliedPos = remember(positions) {
        positions.filter { it.isApplied() }
    }
    val outdatedProgs = remember(programs) {
        programs.filter { (it.daysToDeadline != null && it.daysToDeadline < 0) || it.status.contains("Closed", true) }
    }
    val outdatedPos = remember(positions) {
        positions.filter { it.isDeadlinePast() }
    }

    val appliedTotal = appliedProgs.size + appliedPos.size
    val outdatedTotal = outdatedProgs.size + outdatedPos.size

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(ScientificColors.BgCard)
            .border(1.dp, if (tab == "Outdated" && outdatedTotal > 0) ScientificColors.Amber.copy(alpha = 0.55f) else ScientificColors.Border, RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("APPLIED & OUTDATED CHECK", color = ScientificColors.Amber, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.6.sp)
                Text("Last checked: $lastCheckLabel", color = ScientificColors.TextMuted, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(ScientificColors.CyanDim)
                    .clickable(enabled = !isChecking) { onLiveCheck() }
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            ) {
                Text(
                    if (isChecking) "Checking…" else "↻ Live Check",
                    color = ScientificColors.Cyan,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(
                selected = tab == "Applied",
                onClick = { tab = "Applied" },
                label = { Text("Applied ($appliedTotal)", fontSize = 10.sp) },
                leadingIcon = { Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(13.dp)) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = ScientificColors.EmeraldDim,
                    selectedLabelColor = ScientificColors.Emerald,
                ),
            )
            FilterChip(
                selected = tab == "Outdated",
                onClick = { tab = "Outdated" },
                label = { Text("Outdated ($outdatedTotal)", fontSize = 10.sp) },
                leadingIcon = { Icon(Icons.Default.Warning, contentDescription = null, modifier = Modifier.size(13.dp)) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = ScientificColors.AmberDim,
                    selectedLabelColor = ScientificColors.Amber,
                ),
            )
        }

        if (tab == "Applied") {
            if (appliedTotal == 0) {
                Text(
                    "No submitted applications yet. Mark a fellowship step as Submitted or set a position status to Applied/Interview/Offer to track them here.",
                    color = ScientificColors.TextMuted,
                    fontSize = 10.sp,
                )
            } else {
                appliedProgs.take(6).forEach { p ->
                    val tr = trackerFor(p.id)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(7.dp))
                            .background(ScientificColors.EmeraldDim.copy(alpha = 0.45f))
                            .clickable { onSelectProgram(p) }
                            .padding(horizontal = 9.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(p.name, color = ScientificColors.TextPrimary, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("Fellowship • ${p.countryName} • ${tr.stage.label}", color = ScientificColors.Emerald, fontSize = 9.sp)
                        }
                        Text("Open →", color = ScientificColors.Emerald, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                }
                appliedPos.take(6).forEach { pos ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(7.dp))
                            .background(ScientificColors.BgElevated)
                            .clickable {
                                val target = pos.submittedUrl.takeIf { it.startsWith("http") } ?: pos.applicationLink
                                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(target))) }
                            }
                            .padding(horizontal = 9.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(pos.positionTitle, color = ScientificColors.TextPrimary, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${pos.level} • ${pos.institution} • ${pos.applicationStatus}", color = ScientificColors.Cyan, fontSize = 9.sp)
                        }
                        Text("Link ↗", color = ScientificColors.Sky, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        } else {
            if (outdatedTotal == 0) {
                Text(
                    "All tracked deadlines look current! Tap \"↻ Live Check\" to re-scan real-time feeds and verify links.",
                    color = ScientificColors.Emerald,
                    fontSize = 10.sp,
                )
            } else {
                outdatedProgs.take(6).forEach { p ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(7.dp))
                            .background(ScientificColors.AmberDim.copy(alpha = 0.4f))
                            .clickable { onSelectProgram(p) }
                            .padding(horizontal = 9.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(p.name, color = ScientificColors.TextPrimary, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("Closed / Next Cycle • ${p.countryName} • DL: ${Formatters.formatShortDate(p.deadlineDate)}", color = ScientificColors.Amber, fontSize = 9.sp)
                        }
                        Text("Verify ↗", color = ScientificColors.Amber, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                }
                outdatedPos.take(6).forEach { pos ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(7.dp))
                            .background(ScientificColors.BgElevated)
                            .padding(horizontal = 9.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(pos.applicationLink))) }
                                },
                        ) {
                            Text(pos.positionTitle, color = ScientificColors.TextPrimary, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${pos.level} • Past DL: ${pos.applicationDeadline} • ${pos.institution}", color = ScientificColors.Coral, fontSize = 9.sp)
                        }
                        IconButton(onClick = { onDeletePosition(pos.id) }, modifier = Modifier.size(24.dp)) {
                            Icon(Icons.Default.Delete, contentDescription = "Remove outdated", tint = ScientificColors.Coral, modifier = Modifier.size(15.dp))
                        }
                    }
                }
            }
        }
    }
}
