package com.ankursingh.postdocfunding.ui.components

import android.content.Intent
import android.net.Uri
import android.provider.CalendarContract
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ankursingh.postdocfunding.data.ApplicationStage
import com.ankursingh.postdocfunding.data.ComputedProgramFinancials
import com.ankursingh.postdocfunding.data.FundingProgram
import com.ankursingh.postdocfunding.data.ProgramTrackerRecord
import com.ankursingh.postdocfunding.ui.theme.ScientificColors
import com.ankursingh.postdocfunding.util.FellowshipPlaybookProvider
import com.ankursingh.postdocfunding.util.Formatters
import java.time.LocalDate
import java.time.ZoneId

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProgramDetailSheet(
    program: FundingProgram,
    financials: ComputedProgramFinancials,
    tracker: ProgramTrackerRecord,
    secondaryCurrency: String = "INR",
    effectiveFxToInr: Map<String, Double> = emptyMap(),
    onToggleBookmark: () -> Unit,
    isInCompare: Boolean = false,
    onToggleCompare: (() -> Unit)? = null,
    onUpdateStage: (ApplicationStage) -> Unit,
    onToggleStep: (stepId: String) -> Unit,
    onToggleDoc: (docId: String) -> Unit,
    onResetProgress: () -> Unit,
    onUpdateNote: (String) -> Unit,
    onExploreLabs: (() -> Unit)? = null,
    onDeleteCustom: (() -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var noteDraft by remember(program.id) { mutableStateOf(tracker.personalNote) }
    var confirmReset by remember { mutableStateOf(false) }
    val playbook = remember(program.id, program.name, program.countryCode) { FellowshipPlaybookProvider.forProgram(program) }
    val clearedCount = playbook.steps.count { it.id in tracker.completedSteps }
    val docsReadyCount = playbook.documents.count { it.id in tracker.readyDocuments }
    val mandatoryDocs = playbook.documents.count { it.mandatory }
    val mandatoryReady = playbook.documents.count { it.mandatory && it.id in tracker.readyDocuments }
    val stepFraction = if (playbook.steps.isNotEmpty()) clearedCount.toFloat() / playbook.steps.size else 0f

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ScientificColors.BgElevated,
        contentColor = ScientificColors.TextPrimary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "${program.countryName} • ${program.category}",
                        color = ScientificColors.Cyan,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        program.name,
                        color = ScientificColors.TextPrimary,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        program.funder,
                        color = ScientificColors.TextSecondary,
                        fontSize = 12.sp,
                    )
                }
                IconButton(onClick = onToggleBookmark) {
                    Icon(
                        imageVector = if (tracker.bookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                        contentDescription = "Bookmark",
                        tint = if (tracker.bookmarked) ScientificColors.Amber else ScientificColors.TextSecondary,
                    )
                }
            }

            // Key Badges
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                DetailPill("Fit ${program.fitScore}%", ScientificColors.Cyan, ScientificColors.CyanDim)
                DetailPill(
                    program.status,
                    if (program.status == "Open Now") ScientificColors.Emerald else ScientificColors.Sky,
                    if (program.status == "Open Now") ScientificColors.EmeraldDim else ScientificColors.SkyDim,
                )
                DetailPill(
                    "India: ${program.eligibilityIndian}",
                    when (program.eligibilityIndian) {
                        "Eligible" -> ScientificColors.Emerald
                        "Conditional" -> ScientificColors.Amber
                        else -> ScientificColors.Coral
                    },
                    when (program.eligibilityIndian) {
                        "Eligible" -> ScientificColors.EmeraldDim
                        "Conditional" -> ScientificColors.AmberDim
                        else -> ScientificColors.CoralDim
                    },
                )
                DetailPill(program.priority, ScientificColors.Amber, ScientificColors.AmberDim)
                DetailPill(program.degreeLevel, ScientificColors.Sky, ScientificColors.SkyDim)
                if (program.isCustom) {
                    DetailPill("Uploaded Source", ScientificColors.Violet, ScientificColors.VioletDim)
                }
                if (program.portable) {
                    DetailPill("Portable Global", ScientificColors.Violet, ScientificColors.VioletDim)
                }
                DetailPill("${program.durationMonths} mo", ScientificColors.TextSecondary, ScientificColors.BgCard)
            }
            Text(
                "Discovered: ${program.discoveredDate.ifBlank { "Curated" }}  •  Incorporated into memory: ${program.incorporatedDate.ifBlank { program.discoveredDate.ifBlank { "Curated" } }}",
                color = ScientificColors.TextMuted,
                fontSize = 9.5.sp,
                fontFamily = FontFamily.Monospace,
            )

            // Financial Breakdown Card
            SectionBox("Financial Breakdown (Gross → Net → Savings → PPP)") {
                Text(
                    "Dual Denomination: ${program.currency} (Target) & $secondaryCurrency (Choice) • FX: 1 ${program.currency} = ₹${"%.2f".format(financials.fxToInr)}",
                    color = ScientificColors.TextMuted,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                )
                Spacer(Modifier.height(6.dp))
                MoneyRow("Gross Annual", Formatters.formatLocal(program.currencySymbol, program.grossAnnualLocal), Formatters.formatInChosenCurrency(financials.grossAnnualInr, secondaryCurrency, effectiveFxToInr), ScientificColors.TextPrimary)
                MoneyRow("Est. Tax / Social", "${program.effectiveTaxPct}%", "effective rate", ScientificColors.Coral)
                MoneyRow("Net Monthly In-Hand", Formatters.formatLocal(program.currencySymbol, financials.netMonthlyLocal), Formatters.formatInChosenCurrency(financials.netMonthlyInr, secondaryCurrency, effectiveFxToInr), ScientificColors.Cyan)
                if (financials.familyBonusLocalMo > 0) {
                    MoneyRow("  ↳ incl. Family Allow.", "+${Formatters.formatLocal(program.currencySymbol, financials.familyBonusLocalMo)}", "+${Formatters.formatInChosenCurrency(financials.familyBonusLocalMo * financials.fxToInr, secondaryCurrency, effectiveFxToInr)}", ScientificColors.Amber)
                }
                MoneyRow("Avg. Living Cost/mo", Formatters.formatLocal(program.currencySymbol, financials.livingCostLocalMo), Formatters.formatInChosenCurrency(financials.livingCostInrMo, secondaryCurrency, effectiveFxToInr), ScientificColors.TextSecondary)
                HorizontalDivider(color = ScientificColors.Border, modifier = Modifier.padding(vertical = 4.dp))
                MoneyRow("Est. Monthly Savings", Formatters.formatLocal(program.currencySymbol, financials.savingsMonthlyLocal), Formatters.formatInChosenCurrency(financials.savingsMonthlyInr, secondaryCurrency, effectiveFxToInr), ScientificColors.Emerald)
                MoneyRow("PPP India Equiv./mo", "${"%.2f".format(financials.pppPriceRatioVsIndia)}× India prices", Formatters.formatInrLakhs(financials.pppEquivIndiaInrMo), ScientificColors.Violet)
                MoneyRow("Research Grant/yr", Formatters.formatLocal(program.currencySymbol, program.researchGrantAnnualLocal), Formatters.formatInChosenCurrency(financials.researchGrantAnnualInr, secondaryCurrency, effectiveFxToInr), ScientificColors.Sky)
                if (program.relocationAllowanceLocal > 0) {
                    MoneyRow("Relocation / Travel", Formatters.formatLocal(program.currencySymbol, program.relocationAllowanceLocal), "one-time", ScientificColors.Amber)
                }
                Spacer(Modifier.height(4.dp))
                Text(program.taxNote, color = ScientificColors.TextSecondary, fontSize = 11.sp)
            }

            // Crucial Deadlines & Milestones Stepper
            SectionBox("Crucial Deadlines & Milestones") {
                Text(program.cycleNote, color = ScientificColors.Amber, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(6.dp))
                MilestoneRow("Call Opens", program.openDate, ScientificColors.Cyan)
                MilestoneRow("Internal EoI / LOI", program.eoiDate, ScientificColors.Amber)
                MilestoneRow("Hard Submission Deadline", program.deadlineDate, ScientificColors.Coral)
                MilestoneRow("Shortlist / Interview", program.interviewDate, ScientificColors.Violet)
                MilestoneRow("Result Notification", program.resultDate, ScientificColors.Emerald)
                MilestoneRow("Earliest Start Window", program.startDate, ScientificColors.Sky)
            }

            // Research Fit & Matched Labs from User's Drive
            SectionBox("Research Fit & Target Labs (from your Drive)") {
                Text(program.fitReasons, color = ScientificColors.TextPrimary, fontSize = 12.sp)
                Spacer(Modifier.height(4.dp))
                Text("Matched Host Labs: ${program.matchedLabs}", color = ScientificColors.Cyan, fontSize = 11.5.sp)
                if (onExploreLabs != null) {
                    Spacer(Modifier.height(6.dp))
                    OutlinedButton(onClick = onExploreLabs, modifier = Modifier.fillMaxWidth()) {
                        Text("🔬 Explore & Score Matching Labs in ${program.countryName}", color = ScientificColors.Cyan, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                Spacer(Modifier.height(4.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    program.domainTags.forEach { tag ->
                        DetailPill(tag, ScientificColors.TextSecondary, ScientificColors.BgHeader)
                    }
                }
            }

            // Eligibility & Strategic Notes
            SectionBox("Eligibility & Strategy Notes") {
                Text(program.eligibilityNote, color = ScientificColors.TextPrimary, fontSize = 12.sp)
                Spacer(Modifier.height(4.dp))
                Text(program.notes, color = ScientificColors.TextSecondary, fontSize = 11.5.sp)
            }

            // Interactive Multi-Step Application Ladder + Progress Bar
            SectionBox("🪜 Application Step Ladder ($clearedCount/${playbook.steps.size} cleared)") {
                Text(playbook.schemeLabel, color = ScientificColors.TextPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                Text(playbook.keyRuleNote, color = ScientificColors.Amber, fontSize = 10.sp)
                Spacer(Modifier.height(4.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "${(stepFraction * 100).toInt()}% complete — tap each step as you clear it",
                        color = if (clearedCount == playbook.steps.size) ScientificColors.Emerald else ScientificColors.TextSecondary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        "$clearedCount/${playbook.steps.size}",
                        color = ScientificColors.Emerald,
                        fontSize = 10.5.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                    )
                }
                if (clearedCount > 0 || docsReadyCount > 0 || tracker.stage != ApplicationStage.NOT_STARTED) {
                    TextButton(
                        onClick = { confirmReset = true },
                        modifier = Modifier.align(Alignment.End),
                    ) {
                        Text("↺ Reset Step & Doc Progress", color = ScientificColors.Coral, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
                LinearProgressIndicator(
                    progress = { stepFraction },
                    color = ScientificColors.Emerald,
                    trackColor = ScientificColors.BgHeader,
                    modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)),
                )
                Spacer(Modifier.height(6.dp))

                playbook.steps.forEachIndexed { idx, step ->
                    val cleared = step.id in tracker.completedSteps
                    val isLast = idx == playbook.steps.lastIndex
                    val prevCleared = idx == 0 || playbook.steps[idx - 1].id in tracker.completedSteps
                    val isCurrent = !cleared && prevCleared

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                when {
                                    cleared -> ScientificColors.EmeraldDim.copy(alpha = 0.45f)
                                    isCurrent -> ScientificColors.CyanDim.copy(alpha = 0.35f)
                                    else -> Color.Transparent
                                },
                            )
                            .clickable { onToggleStep(step.id) }
                            .padding(horizontal = 6.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            cleared -> ScientificColors.Emerald
                                            isCurrent -> ScientificColors.CyanDim
                                            else -> ScientificColors.BgHeader
                                        },
                                    )
                                    .border(
                                        1.5.dp,
                                        when {
                                            cleared -> ScientificColors.Emerald
                                            isCurrent -> ScientificColors.Cyan
                                            else -> ScientificColors.BorderBright
                                        },
                                        CircleShape,
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (cleared) {
                                    Icon(Icons.Default.Check, contentDescription = "Cleared", tint = ScientificColors.BgObsidian, modifier = Modifier.size(14.dp))
                                } else {
                                    Text(
                                        "${step.order}",
                                        color = if (isCurrent) ScientificColors.Cyan else ScientificColors.TextMuted,
                                        fontSize = 10.sp,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                            if (!isLast) {
                                Box(
                                    modifier = Modifier
                                        .width(2.dp)
                                        .height(22.dp)
                                        .background(if (cleared) ScientificColors.Emerald else ScientificColors.Border),
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    step.title,
                                    color = if (cleared) ScientificColors.Emerald else if (isCurrent) ScientificColors.Cyan else ScientificColors.TextPrimary,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                                if (isCurrent) {
                                    DetailPill("NEXT", ScientificColors.Cyan, ScientificColors.CyanDim)
                                }
                            }
                            Text(step.subtitle, color = ScientificColors.TextSecondary, fontSize = 10.sp)
                            if (step.tip.isNotBlank()) {
                                Text("Tip: ${step.tip}", color = ScientificColors.TextMuted, fontSize = 9.5.sp)
                            }
                        }
                    }
                }
            }

            // Required Documents Checklist (Specific to this Fellowship!)
            SectionBox("📄 Required Documents ($docsReadyCount/${playbook.documents.size} ready • $mandatoryReady/$mandatoryDocs mandatory)") {
                Text("Tap each document once drafted, signed, or uploaded:", color = ScientificColors.TextSecondary, fontSize = 10.sp)
                Spacer(Modifier.height(3.dp))
                playbook.documents.forEach { doc ->
                    val ready = doc.id in tracker.readyDocuments
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (ready) ScientificColors.EmeraldDim.copy(alpha = 0.45f) else ScientificColors.BgElevated)
                            .border(0.75.dp, if (ready) ScientificColors.Emerald else ScientificColors.Border, RoundedCornerShape(8.dp))
                            .clickable { onToggleDoc(doc.id) }
                            .padding(horizontal = 9.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(9.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(if (ready) ScientificColors.Emerald else ScientificColors.BgHeader)
                                .border(1.dp, if (ready) ScientificColors.Emerald else ScientificColors.BorderBright, RoundedCornerShape(5.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (ready) {
                                Icon(Icons.Default.Check, contentDescription = "Ready", tint = ScientificColors.BgObsidian, modifier = Modifier.size(13.dp))
                            } else {
                                Icon(Icons.Default.Description, contentDescription = null, tint = ScientificColors.TextMuted, modifier = Modifier.size(11.dp))
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    doc.name,
                                    color = if (ready) ScientificColors.Emerald else ScientificColors.TextPrimary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                DetailPill(
                                    if (doc.mandatory) "REQ" else "OPT",
                                    if (doc.mandatory) ScientificColors.Coral else ScientificColors.Sky,
                                    if (doc.mandatory) ScientificColors.CoralDim else ScientificColors.SkyDim,
                                )
                            }
                            Text(doc.formatNote, color = ScientificColors.TextSecondary, fontSize = 9.5.sp)
                        }
                    }
                }
            }

            // Application Stage Tracker (Persisted & Auto-Synced with Ladder!)
            SectionBox("Application Stage Summary & Notes") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ApplicationStage.entries.forEach { st ->
                        val selected = tracker.stage == st
                        FilterChip(
                            selected = selected,
                            onClick = { onUpdateStage(st) },
                            label = { Text(st.label, fontSize = 10.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ScientificColors.EmeraldDim,
                                selectedLabelColor = ScientificColors.Emerald,
                            ),
                        )
                    }
                }
                OutlinedTextField(
                    value = noteDraft,
                    onValueChange = {
                        noteDraft = it
                        onUpdateNote(it)
                    },
                    label = { Text("Personal note / PI contact status", fontSize = 11.sp) },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                    maxLines = 4,
                )
            }

            // Actions: Add to Calendar + Open Official Portal
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        val dl = program.deadlineDate ?: return@OutlinedButton
                        try {
                            val epoch = LocalDate.parse(dl).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
                            val intent = Intent(Intent.ACTION_INSERT).apply {
                                data = CalendarContract.Events.CONTENT_URI
                                putExtra(CalendarContract.Events.TITLE, "DEADLINE: ${program.name}")
                                putExtra(CalendarContract.Events.DESCRIPTION, "${program.funder}\n${program.cycleNote}\n${program.url}")
                                putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, epoch)
                                putExtra(CalendarContract.EXTRA_EVENT_END_TIME, epoch + 3_600_000L)
                                putExtra(CalendarContract.EXTRA_EVENT_ALL_DAY, true)
                            }
                            context.startActivity(intent)
                        } catch (_: Exception) {
                        }
                    },
                    enabled = !program.deadlineDate.isNullOrBlank(),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Add Deadline", fontSize = 11.5.sp)
                }

                if (onToggleCompare != null) {
                    OutlinedButton(
                        onClick = onToggleCompare,
                        modifier = Modifier.weight(0.95f),
                    ) {
                        Text(
                            if (isInCompare) "✓ Compare" else "+ Compare",
                            color = if (isInCompare) ScientificColors.Emerald else ScientificColors.Violet,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                    }
                }

                Button(
                    onClick = {
                        try {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(program.url)))
                        } catch (_: Exception) {
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ScientificColors.Cyan, contentColor = ScientificColors.BgObsidian),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Default.OpenInBrowser, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Official Portal", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                }
            }
            if (onDeleteCustom != null) {
                Spacer(Modifier.height(6.dp))
                OutlinedButton(
                    onClick = onDeleteCustom,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Remove Uploaded Opportunity", color = ScientificColors.Coral, fontSize = 11.5.sp)
                }
            }
            Spacer(Modifier.height(18.dp))
        }
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            containerColor = ScientificColors.BgElevated,
            title = { Text("Reset Progress?", color = ScientificColors.TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "This clears all checked steps ($clearedCount), ready documents ($docsReadyCount), and resets the stage for \"${program.name}\" back to Not Started. Your bookmark and personal note will be kept.",
                    color = ScientificColors.TextSecondary,
                    fontSize = 12.sp,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmReset = false
                        onResetProgress()
                    },
                ) { Text("Reset", color = ScientificColors.Coral, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { confirmReset = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun SectionBox(title: String, content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(ScientificColors.BgCard)
            .border(1.dp, ScientificColors.Border, RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = title.uppercase(),
            color = ScientificColors.Cyan,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.7.sp,
        )
        Spacer(Modifier.height(2.dp))
        content()
    }
}

@Composable
private fun MoneyRow(label: String, left: String, right: String, color: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, color = ScientificColors.TextSecondary, fontSize = 11.5.sp, modifier = Modifier.weight(1f))
        Text(left, color = color, fontSize = 11.5.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.width(10.dp))
        Text(right, color = color.copy(alpha = 0.9f), fontSize = 11.sp, fontFamily = FontFamily.Monospace, modifier = Modifier.width(86.dp))
    }
}

@Composable
private fun MilestoneRow(label: String, dateIso: String?, color: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(color),
            )
            Text(label, color = ScientificColors.TextSecondary, fontSize = 11.5.sp)
        }
        Text(
            Formatters.formatShortDate(dateIso),
            color = ScientificColors.TextPrimary,
            fontSize = 11.5.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
private fun DetailPill(text: String, fg: Color, bg: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(bg)
            .padding(horizontal = 7.dp, vertical = 3.dp),
    ) {
        Text(text, color = fg, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
    }
}
