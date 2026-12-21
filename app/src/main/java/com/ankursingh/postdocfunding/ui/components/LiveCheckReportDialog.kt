package com.ankursingh.postdocfunding.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.ankursingh.postdocfunding.data.DiscoveredOpportunity
import com.ankursingh.postdocfunding.data.LiveCheckReport
import com.ankursingh.postdocfunding.ui.theme.ScientificColors

@Composable
fun LiveCheckReportDialog(
    report: LiveCheckReport?,
    isChecking: Boolean,
    onRunAgain: () -> Unit,
    onRemoveOutdatedPositions: () -> Unit,
    onAddDiscoveriesToPositions: (List<DiscoveredOpportunity>) -> Unit = {},
    onAddDiscoveriesToPrograms: (List<DiscoveredOpportunity>) -> Unit = {},
    onOpenScannerFeed: () -> Unit,
    onDismiss: () -> Unit,
) {
    var confirmCleanup by remember { mutableStateOf(false) }
    var tickedDiscoveryIds by remember(report) {
        val initial = report?.newDiscoveries?.takeIf { it.isNotEmpty() } ?: report?.allFeedItems.orEmpty()
        mutableStateOf(initial.take(10).map { it.id }.toSet())
    }

    Dialog(onDismissRequest = onDismiss) {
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                    if (isChecking) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.2.dp, color = ScientificColors.Cyan)
                    } else {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = if (report?.status == "Offline") ScientificColors.Amber else ScientificColors.Emerald, modifier = Modifier.size(20.dp))
                    }
                    Column {
                        Text(
                            if (isChecking) "Running Live Check…" else "Live Check Report",
                            color = ScientificColors.TextPrimary,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        if (report != null && !isChecking) {
                            Text(
                                "${report.timestamp} • ${"%.1f".format(report.durationMs / 1000.0)}s • ${report.status}",
                                color = ScientificColors.Cyan,
                                fontSize = 9.5.sp,
                                fontFamily = FontFamily.Monospace,
                            )
                        }
                    }
                }
            }

            if (isChecking) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(ScientificColors.BgCard)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text("Checking live data sources right now…", color = ScientificColors.Cyan, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    Text("• Live FX currency rates (open.er-api.com)\n• Open-Access & public social feeds (OpenAlex, Crossref, Bluesky, Reddit)\n• Connected handles (ORCID, Scholar, Bluesky)\n• Auditing deadlines across all fellowships & tracked positions", color = ScientificColors.TextSecondary, fontSize = 10.sp)
                }
            } else if (report != null) {
                // 2x3 Stats KPI Grid
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    StatTile("DETAILS REFRESHED", "${report.detailsRefreshed}", "FX:${report.fxRatesRefreshed} • H:${report.handlesSyncedCount}", ScientificColors.Cyan, Modifier.weight(1f))
                    StatTile("NEW DATA FOUND", "${report.newItemsFound}", "of ${report.totalFeedItems} live items", ScientificColors.Emerald, Modifier.weight(1f))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    StatTile("OUTDATED FOUND", "${report.outdatedProgramsCount + report.outdatedPositionsCount}", "${report.outdatedProgramsCount} calls • ${report.outdatedPositionsCount} jobs", ScientificColors.Amber, Modifier.weight(1f))
                    StatTile("OUTDATED REMOVED", "${report.outdatedRemovedCount}", "cleaned this session", if (report.outdatedRemovedCount > 0) ScientificColors.Emerald else ScientificColors.TextSecondary, Modifier.weight(1f))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    StatTile("URGENT (≤30d)", "${report.urgentDeadlinesCount}", "eligible calls", ScientificColors.Coral, Modifier.weight(1f))
                    StatTile("APIs REACHABLE", "${report.apisOkCount}/${report.apisTotalCount}", "${report.totalProgramsAudited + report.totalPositionsAudited} records audited", ScientificColors.Violet, Modifier.weight(1f))
                }

                // Cleanup Expired Positions Action (safe confirmation!)
                if (report.outdatedPositionsCount > 0) {
                    OutlinedButton(
                        onClick = { confirmCleanup = true },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Default.DeleteSweep, contentDescription = null, tint = ScientificColors.Coral, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "Remove ${report.outdatedPositionsCount} Expired Position(s)",
                            color = ScientificColors.Coral,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }

                // ALWAYS show fetched feed items with tickboxes + 1-tap Append / Integrate buttons!
                val discList = remember(report) {
                    if (report.allFeedItems.isNotEmpty()) report.allFeedItems
                    else report.newDiscoveries
                }
                val newIdSet = remember(report) { report.newDiscoveries.map { it.id }.toSet() }
                if (discList.isNotEmpty()) {
                    HorizontalDivider(color = ScientificColors.Border)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "LIVE FEED (${discList.size}) — APPEND / INTEGRATE",
                            color = ScientificColors.Emerald,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(
                            onClick = {
                                tickedDiscoveryIds = if (tickedDiscoveryIds.size == discList.size) emptySet() else discList.map { it.id }.toSet()
                            },
                        ) { Text(if (tickedDiscoveryIds.size == discList.size) "Uncheck All" else "Check All", fontSize = 9.sp) }
                    }
                    discList.take(12).forEach { d ->
                        val checked = d.id in tickedDiscoveryIds
                        val isNew = d.id in newIdSet
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(7.dp))
                                .background(if (checked) ScientificColors.EmeraldDim.copy(alpha = 0.35f) else ScientificColors.BgCard)
                                .border(0.5.dp, if (checked) ScientificColors.Emerald else ScientificColors.Border, RoundedCornerShape(7.dp))
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = {
                                    tickedDiscoveryIds = if (checked) tickedDiscoveryIds - d.id else tickedDiscoveryIds + d.id
                                },
                                colors = CheckboxDefaults.colors(checkedColor = ScientificColors.Emerald, checkmarkColor = ScientificColors.BgObsidian),
                                modifier = Modifier.size(24.dp),
                            )
                            Column(modifier = Modifier.weight(1f).padding(start = 6.dp)) {
                                Text(
                                    "${if (isNew) "🆕 " else ""}${d.title}",
                                    color = ScientificColors.TextPrimary,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text("${d.sourceName} • ${d.publishedDate.ifBlank { "Recent" }}", color = ScientificColors.TextMuted, fontSize = 8.sp)
                            }
                            TextButton(
                                onClick = { onAddDiscoveriesToPositions(listOf(d)) },
                                modifier = Modifier.height(26.dp),
                            ) { Text("+Add", color = ScientificColors.Emerald, fontSize = 8.5.sp, fontWeight = FontWeight.Bold) }
                        }
                    }
                    val picked = discList.filter { it.id in tickedDiscoveryIds }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Button(
                            onClick = {
                                onAddDiscoveriesToPositions(picked)
                                tickedDiscoveryIds = emptySet()
                            },
                            enabled = picked.isNotEmpty(),
                            colors = ButtonDefaults.buttonColors(containerColor = ScientificColors.Emerald, contentColor = ScientificColors.BgObsidian),
                            modifier = Modifier.weight(1f).height(34.dp),
                        ) {
                            Icon(Icons.Default.AddCircleOutline, contentDescription = null, modifier = Modifier.size(13.dp))
                            Spacer(Modifier.width(3.dp))
                            Text("＋ Positions (${picked.size})", fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = {
                                onAddDiscoveriesToPrograms(picked)
                                tickedDiscoveryIds = emptySet()
                            },
                            enabled = picked.isNotEmpty(),
                            colors = ButtonDefaults.buttonColors(containerColor = ScientificColors.Cyan, contentColor = ScientificColors.BgObsidian),
                            modifier = Modifier.weight(1f).height(34.dp),
                        ) {
                            Icon(Icons.Default.AddCircleOutline, contentDescription = null, modifier = Modifier.size(13.dp))
                            Spacer(Modifier.width(3.dp))
                            Text("＋ Fellowships (${picked.size})", fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                } else if (report.newItemTitles.isNotEmpty()) {
                    HorizontalDivider(color = ScientificColors.Border)
                    Text("NEW DISCOVERIES PREVIEW (${report.newItemsFound})", color = ScientificColors.Emerald, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                    report.newItemTitles.take(4).forEach { title ->
                        Text(
                            "• $title",
                            color = ScientificColors.TextPrimary,
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                // Source Status Lines
                if (report.sourceLines.isNotEmpty()) {
                    HorizontalDivider(color = ScientificColors.Border)
                    Text("SOURCE BREAKDOWN", color = ScientificColors.Cyan, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                    report.sourceLines.forEach { (src, detail) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(6.dp))
                                .background(ScientificColors.BgCard)
                                .padding(horizontal = 8.dp, vertical = 5.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(src, color = ScientificColors.TextPrimary, fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                            Text(detail, color = ScientificColors.TextSecondary, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                        }
                    }
                }

                Text(
                    "Note: Past-deadline fellowships stay visible in the Outdated tab for next-cycle tracking and are never deleted automatically.",
                    color = ScientificColors.TextMuted,
                    fontSize = 9.sp,
                )
            }

            Spacer(Modifier.height(2.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onOpenScannerFeed,
                    modifier = Modifier.weight(1f),
                ) { Text("View Feed", color = ScientificColors.Violet, fontSize = 11.sp) }
                Button(
                    onClick = onRunAgain,
                    enabled = !isChecking,
                    colors = ButtonDefaults.buttonColors(containerColor = ScientificColors.Cyan, contentColor = ScientificColors.BgObsidian),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Re-check", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
            OutlinedButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                Text("Close")
            }
        }
    }

    if (confirmCleanup && report != null) {
        AlertDialog(
            onDismissRequest = { confirmCleanup = false },
            containerColor = ScientificColors.BgElevated,
            title = { Text("Remove Expired Positions?", color = ScientificColors.TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "This removes ${report.outdatedPositionsCount} job position(s) whose deadline has already passed. Applied / Interview / Offer entries are preserved safely.",
                    color = ScientificColors.TextSecondary,
                    fontSize = 12.sp,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmCleanup = false
                        onRemoveOutdatedPositions()
                    },
                ) { Text("Remove Expired", color = ScientificColors.Coral, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { confirmCleanup = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun StatTile(
    label: String,
    value: String,
    sub: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(9.dp))
            .background(ScientificColors.BgCard)
            .border(0.75.dp, color.copy(alpha = 0.45f), RoundedCornerShape(9.dp))
            .padding(9.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(label, color = ScientificColors.TextMuted, fontSize = 8.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        Text(value, color = color, fontSize = 18.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
        Text(sub, color = ScientificColors.TextSecondary, fontSize = 8.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
