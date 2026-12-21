package com.ankursingh.postdocfunding.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.ankursingh.postdocfunding.data.ApplicationStage
import com.ankursingh.postdocfunding.data.FundingProgram
import com.ankursingh.postdocfunding.data.ProgramTrackerRecord
import com.ankursingh.postdocfunding.ui.theme.ScientificColors
import com.ankursingh.postdocfunding.util.FellowshipPlaybookProvider
import com.ankursingh.postdocfunding.util.Formatters

@Composable
fun FellowshipTrackerDialog(
    programs: List<FundingProgram>,
    trackerFor: (String) -> ProgramTrackerRecord,
    onSelectProgram: (FundingProgram) -> Unit,
    onResetProgram: (String) -> Unit,
    onResetAllProgress: () -> Unit,
    onDismiss: () -> Unit,
) {
    var filterMode by remember { mutableStateOf("All Active") }
    var sortMode by remember { mutableStateOf("Progress") }
    var search by remember { mutableStateOf("") }
    var confirmResetAll by remember { mutableStateOf(false) }
    var confirmResetSingle by remember { mutableStateOf<FundingProgram?>(null) }

    val trackedEntries = remember(programs, trackerFor) {
        programs.mapNotNull { p ->
            val tr = trackerFor(p.id)
            if (tr.hasProgress()) {
                val pb = FellowshipPlaybookProvider.forProgram(p)
                val stepDone = pb.steps.count { it.id in tr.completedSteps }
                val docDone = pb.documents.count { it.id in tr.readyDocuments }
                val pct = if (pb.steps.isNotEmpty()) (stepDone * 100) / pb.steps.size else 0
                Triple(p, tr, Triple(pb, stepDone to docDone, pct))
            } else null
        }
    }

    val filtered = remember(trackedEntries, filterMode, sortMode, search) {
        val q = search.trim().lowercase()
        val base = trackedEntries.filter { (p, tr, _) ->
            val okMode = when (filterMode) {
                "Bookmarked" -> tr.bookmarked
                "In Progress" -> tr.stage == ApplicationStage.CONTACTING_HOST || tr.stage == ApplicationStage.DRAFTING || tr.completedSteps.isNotEmpty()
                "Submitted" -> tr.stage == ApplicationStage.SUBMITTED || tr.stage == ApplicationStage.INTERVIEW
                "Awarded" -> tr.stage == ApplicationStage.AWARDED
                else -> true
            }
            val okQ = q.isEmpty() || "${p.name} ${p.countryName} ${p.funder}".lowercase().contains(q)
            okMode && okQ
        }
        when (sortMode) {
            "Soonest DL" -> base.sortedBy { it.first.daysToDeadline?.takeIf { d -> d >= 0 } ?: 9999 }
            "Fit %" -> base.sortedByDescending { it.first.fitScore }
            "Docs Ready" -> base.sortedByDescending { it.third.second.second }
            else -> base.sortedByDescending { it.third.third }
        }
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
            Column {
                Text("🪜 My Fellowship Step Tracker", color = ScientificColors.TextPrimary, fontSize = 15.5.sp, fontWeight = FontWeight.Bold)
                Text(
                    "${trackedEntries.size} active fellowships tracked • Tap any card to open its step ladder & document checklist",
                    color = ScientificColors.TextSecondary,
                    fontSize = 10.sp,
                )
            }

            if (trackedEntries.isNotEmpty()) {
                val totalSteps = trackedEntries.sumOf { it.third.first.steps.size }
                val doneSteps = trackedEntries.sumOf { it.third.second.first }
                val totalDocs = trackedEntries.sumOf { it.third.first.documents.size }
                val doneDocs = trackedEntries.sumOf { it.third.second.second }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(9.dp))
                        .background(ScientificColors.BgCard)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        Text("STEPS CLEARED", color = ScientificColors.TextMuted, fontSize = 8.5.sp)
                        Text("$doneSteps / $totalSteps", color = ScientificColors.Emerald, fontSize = 13.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                    }
                    Column {
                        Text("DOCS READY", color = ScientificColors.TextMuted, fontSize = 8.5.sp)
                        Text("$doneDocs / $totalDocs", color = ScientificColors.Cyan, fontSize = 13.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                    }
                    Column {
                        Text("SUBMITTED+", color = ScientificColors.TextMuted, fontSize = 8.5.sp)
                        val sub = trackedEntries.count { it.second.stage.ordinal >= ApplicationStage.SUBMITTED.ordinal }
                        Text("$sub", color = ScientificColors.Violet, fontSize = 13.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (trackedEntries.size > 5) {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("Filter tracked fellowships…", fontSize = 10.5.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                listOf("All Active", "Bookmarked", "In Progress", "Submitted", "Awarded").forEach { fm ->
                    FilterChip(
                        selected = filterMode == fm,
                        onClick = { filterMode = fm },
                        label = { Text(fm, fontSize = 9.5.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ScientificColors.EmeraldDim,
                            selectedLabelColor = ScientificColors.Emerald,
                        ),
                    )
                }
            }
            if (trackedEntries.size > 1) {
                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Sort:", color = ScientificColors.TextMuted, fontSize = 9.5.sp)
                    listOf("Progress", "Soonest DL", "Docs Ready", "Fit %").forEach { sm ->
                        FilterChip(
                            selected = sortMode == sm,
                            onClick = { sortMode = sm },
                            label = { Text(sm, fontSize = 9.5.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ScientificColors.CyanDim,
                                selectedLabelColor = ScientificColors.Cyan,
                            ),
                        )
                    }
                }
            }

            HorizontalDivider(color = ScientificColors.Border)

            if (filtered.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(ScientificColors.BgCard)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text("No fellowships started yet", color = ScientificColors.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "Tap any fellowship on Canvas or a Country Sub-Sheet to open its multi-step application ladder & required documents checklist. Marking any step, document, or bookmark adds it here automatically!",
                        color = ScientificColors.TextSecondary,
                        fontSize = 10.5.sp,
                    )
                }
            } else {
                filtered.forEach { (p, tr, meta) ->
                    val (pb, counts, pct) = meta
                    val (stepDone, docDone) = counts
                    val nextStep = pb.steps.firstOrNull { it.id !in tr.completedSteps }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(ScientificColors.BgCard)
                            .border(0.75.dp, if (pct == 100) ScientificColors.Emerald else ScientificColors.BorderBright, RoundedCornerShape(10.dp))
                            .clickable { onSelectProgram(p) }
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(p.name, color = ScientificColors.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${p.countryName} • ${tr.stage.label} • DL: ${Formatters.formatShortDate(p.deadlineDate)}", color = ScientificColors.TextSecondary, fontSize = 9.5.sp)
                            }
                            Text(
                                "$pct%",
                                color = if (pct == 100) ScientificColors.Emerald else ScientificColors.Cyan,
                                fontSize = 11.5.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                            )
                        }

                        // Mini Visual Step-Ladder Dots Rail
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            pb.steps.forEachIndexed { idx, step ->
                                val cleared = step.id in tr.completedSteps
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(if (cleared) ScientificColors.Emerald else ScientificColors.BgHeader)
                                        .border(1.dp, if (cleared) ScientificColors.Emerald else ScientificColors.BorderBright, CircleShape),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (cleared) {
                                        Icon(Icons.Default.Check, contentDescription = null, tint = ScientificColors.BgObsidian, modifier = Modifier.size(10.dp))
                                    } else {
                                        Text("${idx + 1}", color = ScientificColors.TextMuted, fontSize = 7.5.sp, fontFamily = FontFamily.Monospace)
                                    }
                                }
                                if (idx < pb.steps.lastIndex) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(2.dp)
                                            .background(if (cleared) ScientificColors.Emerald else ScientificColors.Border),
                                    )
                                }
                            }
                        }

                        LinearProgressIndicator(
                            progress = { if (pb.steps.isNotEmpty()) stepDone.toFloat() / pb.steps.size else 0f },
                            color = ScientificColors.Emerald,
                            trackColor = ScientificColors.BgHeader,
                            modifier = Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp)),
                        )

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                if (nextStep != null) "Next: ${nextStep.title}" else "🎉 All steps cleared!",
                                color = if (nextStep != null) ScientificColors.Amber else ScientificColors.Emerald,
                                fontSize = 9.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                "Docs $docDone/${pb.documents.size}",
                                color = ScientificColors.Cyan,
                                fontSize = 9.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        if (stepDone > 0 || docDone > 0 || tr.stage != ApplicationStage.NOT_STARTED) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                Text(
                                    "↺ Reset",
                                    color = ScientificColors.Coral,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(ScientificColors.CoralDim)
                                        .clickable { confirmResetSingle = p }
                                        .padding(horizontal = 7.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(2.dp))
            if (filtered.isEmpty()) {
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = ScientificColors.Cyan, contentColor = ScientificColors.BgObsidian),
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Explore Fellowships", fontWeight = FontWeight.Bold) }
            } else {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { confirmResetAll = true },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("↺ Reset All", color = ScientificColors.Coral, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                        Text("Close")
                    }
                }
            }
        }
    }

    confirmResetSingle?.let { target ->
        AlertDialog(
            onDismissRequest = { confirmResetSingle = null },
            containerColor = ScientificColors.BgElevated,
            title = { Text("Reset Progress?", color = ScientificColors.TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Clear checked steps, ready docs, and stage for \"${target.name}\"? Bookmark and personal note are kept.",
                    color = ScientificColors.TextSecondary,
                    fontSize = 12.sp,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onResetProgram(target.id)
                        confirmResetSingle = null
                    },
                ) { Text("Reset", color = ScientificColors.Coral, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { confirmResetSingle = null }) { Text("Cancel") }
            },
        )
    }

    if (confirmResetAll) {
        AlertDialog(
            onDismissRequest = { confirmResetAll = false },
            containerColor = ScientificColors.BgElevated,
            title = { Text("Reset All Fellowship Progress?", color = ScientificColors.TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "This clears ALL checked ladder steps, ready documents, and resets stages back to Not Started for every fellowship under the active user. Bookmarks & personal notes will be preserved.",
                    color = ScientificColors.TextSecondary,
                    fontSize = 12.sp,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmResetAll = false
                        onResetAllProgress()
                    },
                ) { Text("Reset All", color = ScientificColors.Coral, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { confirmResetAll = false }) { Text("Cancel") }
            },
        )
    }
}
