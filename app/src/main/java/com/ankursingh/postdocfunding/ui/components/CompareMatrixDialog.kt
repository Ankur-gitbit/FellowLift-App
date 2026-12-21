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
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.ankursingh.postdocfunding.data.CompareItem
import com.ankursingh.postdocfunding.ui.theme.ScientificColors
import com.ankursingh.postdocfunding.util.Formatters

@Composable
fun CompareMatrixDialog(
    items: List<CompareItem>,
    allCandidates: List<CompareItem>,
    onToggleItem: (CompareItem) -> Unit,
    onClearAll: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var inDepth by remember { mutableStateOf(false) }
    var showPicker by remember { mutableStateOf(items.size < 2) }
    var pickerQuery by remember { mutableStateOf("") }
    var pickerKind by remember { mutableStateOf("All") } // "All" | "Fellowship" | "Position"

    val selectedKeys = remember(items) { items.map { it.key }.toSet() }
    val filteredCandidates = remember(allCandidates, selectedKeys, pickerQuery, pickerKind) {
        val q = pickerQuery.trim().lowercase()
        allCandidates.filter { c ->
            (pickerKind == "All" || c.kind == pickerKind) &&
                (q.isEmpty() || "${c.title} ${c.subtitle} ${c.location} ${c.levelLabel} ${c.sector}".lowercase().contains(q))
        }.take(25)
    }

    // Auto-highlight winners
    val bestNetKey = items.maxByOrNull { it.netMonthlyInr }?.key
    val bestGrossKey = items.maxByOrNull { it.grossAnnualInr }?.key
    val lowestTaxKey = items.minByOrNull { it.taxPct }?.key
    val bestMatchKey = items.maxByOrNull { it.matchScore }?.key
    val bestPppKey = items.filter { it.pppEquivInrMo != null }.maxByOrNull { it.pppEquivInrMo ?: 0.0 }?.key
    val bestSavingsKey = items.filter { it.savingsMonthlyInr != null }.maxByOrNull { it.savingsMonthlyInr ?: Double.NEGATIVE_INFINITY }?.key

    fun shareCsv() {
        fun esc(s: String) = "\"${s.replace("\"", "\"\"")}\""
        val header = listOf("Metric") + items.map { esc("${it.title} (${it.kind})") }
        val rows = mutableListOf(
            header.joinToString(","),
            (listOf("Track / Level") + items.map { esc("${it.levelLabel} • ${it.sector}") }).joinToString(","),
            (listOf("Location") + items.map { esc(it.location) }).joinToString(","),
            (listOf("Net/mo (INR)") + items.map { Formatters.formatInrExact(it.netMonthlyInr) }).joinToString(","),
            (listOf("Net/mo (Local)") + items.map { esc(Formatters.formatLocal(it.currencySymbol, it.netMonthlyLocal)) }).joinToString(","),
            (listOf("Gross/yr (INR)") + items.map { Formatters.formatInrExact(it.grossAnnualInr) }).joinToString(","),
            (listOf("Tax %") + items.map { "${it.taxPct}%" }).joinToString(","),
            (listOf("Match %") + items.map { "${it.matchScore}%" }).joinToString(","),
            (listOf("Deadline") + items.map { esc(it.deadline) }).joinToString(","),
            (listOf("Status") + items.map { esc(it.statusOrStage) }).joinToString(","),
            (listOf("PPP India Equiv/mo") + items.map { it.pppEquivInrMo?.let { v -> Formatters.formatInrExact(v) } ?: "N/A" }).joinToString(","),
            (listOf("Est. Savings/mo") + items.map { it.savingsMonthlyInr?.let { v -> Formatters.formatInrExact(v) } ?: "N/A" }).joinToString(","),
            (listOf("Grant / Pay Note") + items.map { esc(it.grantOrBonusNote) }).joinToString(","),
            (listOf("Docs Ready") + items.map { esc(it.docsReadyLabel) }).joinToString(","),
            (listOf("URL") + items.map { esc(it.url) }).joinToString(","),
        )
        runCatching {
            context.startActivity(
                Intent.createChooser(
                    Intent(Intent.ACTION_SEND).apply {
                        type = "text/csv"
                        putExtra(Intent.EXTRA_SUBJECT, "FellowLift Comparison (${items.size} items)")
                        putExtra(Intent.EXTRA_TEXT, rows.joinToString("\n"))
                    },
                    "Share Comparison Matrix CSV",
                ),
            )
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.96f)
                .clip(RoundedCornerShape(16.dp))
                .background(ScientificColors.BgElevated)
                .border(1.dp, ScientificColors.BorderBright, RoundedCornerShape(16.dp))
                .padding(14.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp), modifier = Modifier.weight(1f)) {
                    Icon(Icons.AutoMirrored.Filled.CompareArrows, contentDescription = null, tint = ScientificColors.Cyan, modifier = Modifier.size(20.dp))
                    Column {
                        Text(
                            "Compare Opportunities (${items.size}/${CompareItem.MAX_COMPARE})",
                            color = ScientificColors.TextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            "Mix fellowships, postdoc, faculty, industry & startup offers (2–10)",
                            color = ScientificColors.TextMuted,
                            fontSize = 9.5.sp,
                        )
                    }
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Default.Close, contentDescription = "Close", tint = ScientificColors.TextSecondary)
                }
            }

            // Action Controls Bar
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilterChip(
                    selected = inDepth,
                    onClick = { inDepth = !inDepth },
                    label = { Text(if (inDepth) "In-Depth View ▲" else "Extend In-Depth ▼", fontSize = 10.sp, fontWeight = FontWeight.Bold) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ScientificColors.VioletDim,
                        selectedLabelColor = ScientificColors.Violet,
                    ),
                )
                FilterChip(
                    selected = showPicker,
                    onClick = { showPicker = !showPicker },
                    label = { Text("+ Add / Edit (${items.size}/10)", fontSize = 10.sp) },
                    leadingIcon = { Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(13.dp)) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ScientificColors.CyanDim,
                        selectedLabelColor = ScientificColors.Cyan,
                    ),
                )
                if (items.size >= 2) {
                    FilterChip(
                        selected = false,
                        onClick = { shareCsv() },
                        label = { Text("Export CSV", fontSize = 10.sp) },
                        leadingIcon = { Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(13.dp)) },
                    )
                }
                if (items.isNotEmpty()) {
                    FilterChip(
                        selected = false,
                        onClick = onClearAll,
                        label = { Text("Clear", color = ScientificColors.Coral, fontSize = 10.sp) },
                    )
                }
            }

            // Quick Winner Highlights (when 2+ items selected)
            if (items.size >= CompareItem.MIN_COMPARE) {
                val topNet = items.maxByOrNull { it.netMonthlyInr }
                val lowTax = items.minByOrNull { it.taxPct }
                val topFit = items.maxByOrNull { it.matchScore }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(9.dp))
                        .background(ScientificColors.EmeraldDim.copy(alpha = 0.5f))
                        .border(0.75.dp, ScientificColors.Emerald.copy(alpha = 0.5f), RoundedCornerShape(9.dp))
                        .padding(9.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text("QUICK WINNERS (GREEN HIGHLIGHTS BELOW)", color = ScientificColors.Emerald, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "• Best Net/mo: ${topNet?.title?.take(26)} (${Formatters.formatInrLakhs(topNet?.netMonthlyInr ?: 0.0)})\n" +
                            "• Lowest Tax: ${lowTax?.title?.take(26)} (${lowTax?.taxPct}%)\n" +
                            "• Top Match: ${topFit?.title?.take(26)} (${topFit?.matchScore}%)",
                        color = ScientificColors.TextPrimary,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(ScientificColors.AmberDim.copy(alpha = 0.55f))
                        .padding(9.dp),
                ) {
                    Text(
                        "Select between 2 and 10 fellowships or job offers below to unlock the side-by-side comparison matrix.",
                        color = ScientificColors.Amber,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            // Side-by-Side Comparison Matrix (Frozen Label Col + Horizontal Scroll)
            if (items.size >= CompareItem.MIN_COMPARE) {
                val hScroll = rememberScrollState()
                val labelW = 114.dp
                val colW = 148.dp

                Row(modifier = Modifier.fillMaxWidth()) {
                    // Frozen left metric column
                    Column {
                        MatrixCell("METRIC", labelW, 56.dp, ScientificColors.BgHeader, ScientificColors.Cyan, bold = true)
                        MatrixCell("Type / Sector", labelW, 38.dp, ScientificColors.BgHeader, ScientificColors.TextSecondary, bold = true)
                        MatrixCell("Location", labelW, 38.dp, ScientificColors.BgHeader, ScientificColors.TextSecondary, bold = true)
                        MatrixCell("Net/mo (INR) ★", labelW, 40.dp, ScientificColors.BgHeader, ScientificColors.Cyan, bold = true)
                        MatrixCell("Net/mo (Local)", labelW, 38.dp, ScientificColors.BgHeader, ScientificColors.TextSecondary, bold = true)
                        MatrixCell("Gross/yr (INR) ★", labelW, 40.dp, ScientificColors.BgHeader, ScientificColors.TextSecondary, bold = true)
                        MatrixCell("Tax % ★", labelW, 36.dp, ScientificColors.BgHeader, ScientificColors.TextSecondary, bold = true)
                        MatrixCell("Match % ★", labelW, 36.dp, ScientificColors.BgHeader, ScientificColors.TextSecondary, bold = true)
                        MatrixCell("Deadline", labelW, 38.dp, ScientificColors.BgHeader, ScientificColors.TextSecondary, bold = true)
                        MatrixCell("Status", labelW, 42.dp, ScientificColors.BgHeader, ScientificColors.TextSecondary, bold = true)
                        if (inDepth) {
                            MatrixCell("PPP India/mo ★", labelW, 40.dp, ScientificColors.BgHeader, ScientificColors.Violet, bold = true)
                            MatrixCell("Savings/mo ★", labelW, 40.dp, ScientificColors.BgHeader, ScientificColors.Emerald, bold = true)
                            MatrixCell("Grant / Bonus", labelW, 48.dp, ScientificColors.BgHeader, ScientificColors.TextSecondary, bold = true)
                            MatrixCell("Duration / Src", labelW, 38.dp, ScientificColors.BgHeader, ScientificColors.TextSecondary, bold = true)
                            MatrixCell("Elig. / Visa", labelW, 42.dp, ScientificColors.BgHeader, ScientificColors.TextSecondary, bold = true)
                            MatrixCell("Portable / Loc", labelW, 38.dp, ScientificColors.BgHeader, ScientificColors.TextSecondary, bold = true)
                            MatrixCell("Docs Ready", labelW, 38.dp, ScientificColors.BgHeader, ScientificColors.TextSecondary, bold = true)
                            MatrixCell("Skills / Fields", labelW, 54.dp, ScientificColors.BgHeader, ScientificColors.TextSecondary, bold = true)
                            MatrixCell("Listing Link", labelW, 38.dp, ScientificColors.BgHeader, ScientificColors.Sky, bold = true)
                        }
                    }

                    // Horizontally scrollable item columns (2..10!)
                    Row(modifier = Modifier.horizontalScroll(hScroll)) {
                        items.forEach { itItem ->
                            Column {
                                // Header cell with Remove button
                                Box(
                                    modifier = Modifier
                                        .width(colW)
                                        .height(56.dp)
                                        .background(ScientificColors.BgCard)
                                        .border(0.5.dp, ScientificColors.BorderBright)
                                        .padding(horizontal = 6.dp, vertical = 4.dp),
                                ) {
                                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(itItem.title, color = ScientificColors.TextPrimary, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                            Text(itItem.subtitle, color = ScientificColors.TextMuted, fontSize = 8.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                        Icon(
                                            Icons.Default.Close,
                                            contentDescription = "Remove",
                                            tint = ScientificColors.Coral,
                                            modifier = Modifier.size(14.dp).clickable { onToggleItem(itItem) },
                                        )
                                    }
                                }
                                MatrixCell("${itItem.kind} • ${itItem.levelLabel}\n${itItem.sector}", colW, 38.dp, ScientificColors.BgCard, ScientificColors.Violet)
                                MatrixCell(itItem.location, colW, 38.dp, ScientificColors.BgCard, ScientificColors.TextPrimary)
                                MatrixCell(
                                    Formatters.formatInrLakhs(itItem.netMonthlyInr),
                                    colW,
                                    40.dp,
                                    if (itItem.key == bestNetKey) ScientificColors.EmeraldDim else ScientificColors.BgCard,
                                    if (itItem.key == bestNetKey) ScientificColors.Emerald else ScientificColors.Cyan,
                                    mono = true,
                                    bold = itItem.key == bestNetKey,
                                )
                                MatrixCell(Formatters.formatLocal(itItem.currencySymbol, itItem.netMonthlyLocal), colW, 38.dp, ScientificColors.BgCard, ScientificColors.TextPrimary, mono = true)
                                MatrixCell(
                                    Formatters.formatInrLakhs(itItem.grossAnnualInr),
                                    colW,
                                    40.dp,
                                    if (itItem.key == bestGrossKey) ScientificColors.EmeraldDim else ScientificColors.BgCard,
                                    if (itItem.key == bestGrossKey) ScientificColors.Emerald else ScientificColors.TextPrimary,
                                    mono = true,
                                    bold = itItem.key == bestGrossKey,
                                )
                                MatrixCell(
                                    "${itItem.taxPct}%",
                                    colW,
                                    36.dp,
                                    if (itItem.key == lowestTaxKey) ScientificColors.EmeraldDim else ScientificColors.BgCard,
                                    if (itItem.key == lowestTaxKey) ScientificColors.Emerald else ScientificColors.Amber,
                                    mono = true,
                                    bold = itItem.key == lowestTaxKey,
                                )
                                MatrixCell(
                                    "${itItem.matchScore}%",
                                    colW,
                                    36.dp,
                                    if (itItem.key == bestMatchKey) ScientificColors.EmeraldDim else ScientificColors.BgCard,
                                    if (itItem.key == bestMatchKey) ScientificColors.Emerald else ScientificColors.Cyan,
                                    mono = true,
                                    bold = itItem.key == bestMatchKey,
                                )
                                MatrixCell(itItem.deadline, colW, 38.dp, ScientificColors.BgCard, ScientificColors.Amber, mono = true)
                                MatrixCell(itItem.statusOrStage, colW, 42.dp, ScientificColors.BgCard, ScientificColors.TextSecondary)

                                if (inDepth) {
                                    MatrixCell(
                                        itItem.pppEquivInrMo?.let { Formatters.formatInrLakhs(it) } ?: "N/A (Job)",
                                        colW,
                                        40.dp,
                                        if (itItem.key == bestPppKey) ScientificColors.EmeraldDim else ScientificColors.BgCard,
                                        if (itItem.key == bestPppKey) ScientificColors.Emerald else ScientificColors.Violet,
                                        mono = true,
                                    )
                                    MatrixCell(
                                        itItem.savingsMonthlyInr?.let { Formatters.formatInrLakhs(it) } ?: "N/A (Job)",
                                        colW,
                                        40.dp,
                                        if (itItem.key == bestSavingsKey) ScientificColors.EmeraldDim else ScientificColors.BgCard,
                                        if (itItem.key == bestSavingsKey) ScientificColors.Emerald else ScientificColors.Emerald,
                                        mono = true,
                                    )
                                    MatrixCell(itItem.grantOrBonusNote, colW, 48.dp, ScientificColors.BgCard, ScientificColors.TextSecondary)
                                    MatrixCell(itItem.durationOrType, colW, 38.dp, ScientificColors.BgCard, ScientificColors.TextSecondary)
                                    MatrixCell(itItem.eligibilityOrVisa, colW, 42.dp, ScientificColors.BgCard, ScientificColors.TextPrimary)
                                    MatrixCell(itItem.portableOrReloc, colW, 38.dp, ScientificColors.BgCard, ScientificColors.TextSecondary)
                                    MatrixCell(itItem.docsReadyLabel, colW, 38.dp, ScientificColors.BgCard, ScientificColors.Emerald, mono = true)
                                    MatrixCell(itItem.skillsOrDomains, colW, 54.dp, ScientificColors.BgCard, ScientificColors.TextSecondary)
                                    Box(
                                        modifier = Modifier
                                            .width(colW)
                                            .height(38.dp)
                                            .background(ScientificColors.BgCard)
                                            .border(0.5.dp, ScientificColors.Border)
                                            .clickable {
                                                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(itItem.url))) }
                                            }
                                            .padding(horizontal = 6.dp),
                                        contentAlignment = Alignment.CenterStart,
                                    ) {
                                        Text("Open Portal ↗", color = ScientificColors.Sky, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }

                // Extend / Collapse Toggle Button right under matrix
                OutlinedButton(
                    onClick = { inDepth = !inDepth },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(if (inDepth) Icons.Default.ExpandLess else Icons.Default.ExpandMore, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(
                        if (inDepth) "Collapse to Core Metrics" else "Extend List — View In-Depth Comparative (+9 Rows)",
                        color = ScientificColors.Violet,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            // Inline Picker to Add/Remove Fellowships or Open Jobs (up to 10!)
            if (showPicker) {
                HorizontalDivider(color = ScientificColors.Border)
                Text("PICK FELLOWSHIPS OR JOB OFFERS (${items.size}/10 SELECTED)", color = ScientificColors.Cyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    listOf("All", "Fellowship", "Position").forEach { k ->
                        FilterChip(selected = pickerKind == k, onClick = { pickerKind = k }, label = { Text(k, fontSize = 9.5.sp) })
                    }
                }
                OutlinedTextField(
                    value = pickerQuery,
                    onValueChange = { pickerQuery = it },
                    placeholder = { Text("Search EMBO, Novartis, ETH, IIT, PhD, Startup…", fontSize = 10.5.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                filteredCandidates.forEach { cand ->
                    val chosen = cand.key in selectedKeys
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (chosen) ScientificColors.CyanDim.copy(alpha = 0.55f) else ScientificColors.BgCard)
                            .border(0.75.dp, if (chosen) ScientificColors.Cyan else ScientificColors.Border, RoundedCornerShape(8.dp))
                            .clickable { onToggleItem(cand) }
                            .padding(horizontal = 9.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(cand.title, color = ScientificColors.TextPrimary, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${cand.kind} • ${cand.levelLabel} • ${cand.sector} • ${cand.location} • ${Formatters.formatInrLakhs(cand.netMonthlyInr)}/mo", color = ScientificColors.TextSecondary, fontSize = 8.5.sp, fontFamily = FontFamily.Monospace, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Text(
                            if (chosen) "✓ Added" else "+ Add",
                            color = if (chosen) ScientificColors.Emerald else ScientificColors.Cyan,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }

            Spacer(Modifier.height(2.dp))
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = ScientificColors.Cyan, contentColor = ScientificColors.BgObsidian),
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Done", fontWeight = FontWeight.Bold) }
        }
    }
}

@Composable
private fun MatrixCell(
    text: String,
    width: Dp,
    height: Dp,
    bg: Color,
    fg: Color,
    mono: Boolean = false,
    bold: Boolean = false,
) {
    Box(
        modifier = Modifier
            .width(width)
            .height(height)
            .background(bg)
            .border(0.5.dp, ScientificColors.Border.copy(alpha = 0.7f))
            .padding(horizontal = 6.dp, vertical = 3.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(
            text = text,
            color = fg,
            fontSize = 9.sp,
            fontFamily = if (mono) FontFamily.Monospace else FontFamily.SansSerif,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium,
            lineHeight = 11.5.sp,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
