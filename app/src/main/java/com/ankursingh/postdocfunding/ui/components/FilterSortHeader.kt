package com.ankursingh.postdocfunding.ui.components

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.ankursingh.postdocfunding.data.SortColumn
import com.ankursingh.postdocfunding.data.TableFilterState
import com.ankursingh.postdocfunding.ui.theme.ScientificColors

/** Clickable spreadsheet-style column header with sort arrow + filter trigger icon */
@Composable
fun ColumnHeaderCell(
    column: SortColumn,
    width: Dp,
    activeSort: SortColumn,
    ascending: Boolean,
    hasFilter: Boolean,
    onSort: () -> Unit,
    onFilter: () -> Unit,
) {
    val isSorted = activeSort == column
    Row(
        modifier = Modifier
            .width(width)
            .height(40.dp)
            .background(if (isSorted) ScientificColors.CyanDim.copy(alpha = 0.7f) else ScientificColors.BgHeader)
            .border(0.5.dp, ScientificColors.Border)
            .clickable { onSort() }
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = column.header,
                color = if (isSorted) ScientificColors.Cyan else ScientificColors.TextSecondary,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                lineHeight = 12.sp,
            )
            if (isSorted) {
                Icon(
                    imageVector = if (ascending) Icons.Default.ArrowUpward else Icons.Default.ArrowDownward,
                    contentDescription = "Sort direction",
                    tint = ScientificColors.Cyan,
                    modifier = Modifier.size(12.dp),
                )
            }
        }
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(if (hasFilter) ScientificColors.AmberDim else ScientificColors.BgCard.copy(alpha = 0.5f))
                .clickable { onFilter() },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Default.FilterList,
                contentDescription = "Filter ${column.header}",
                tint = if (hasFilter) ScientificColors.Amber else ScientificColors.TextMuted,
                modifier = Modifier.size(13.dp),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ColumnFilterDialog(
    initialColumn: SortColumn?,
    filter: TableFilterState,
    availableDomains: List<String>,
    onApply: (TableFilterState) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(ScientificColors.BgElevated)
                .border(1.dp, ScientificColors.BorderBright, RoundedCornerShape(16.dp))
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (initialColumn != null) "Filter • ${initialColumn.header}" else "Column Filters & Sort",
                    color = ScientificColors.TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                )
                TextButton(onClick = {
                    onReset()
                    onDismiss()
                }) {
                    Text("Reset All", color = ScientificColors.Coral, fontSize = 12.sp)
                }
            }

            // Status filter
            FilterSectionLabel("Call Status")
            val statuses = listOf("Open Now", "Upcoming", "Rolling", "Closed (Next Cycle)")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                statuses.forEach { st ->
                    val sel = st in filter.statuses
                    FilterChip(
                        selected = sel,
                        onClick = {
                            val next = if (sel) filter.statuses - st else filter.statuses + st
                            onApply(filter.copy(statuses = next))
                        },
                        label = { Text(st, fontSize = 10.5.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ScientificColors.CyanDim,
                            selectedLabelColor = ScientificColors.Cyan,
                        ),
                    )
                }
            }

            // Indian Citizenship Eligibility
            FilterSectionLabel("Indian Citizen Eligibility")
            val eligs = listOf("Eligible", "Conditional", "Restricted")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                eligs.forEach { el ->
                    val sel = el in filter.eligibilities
                    FilterChip(
                        selected = sel,
                        onClick = {
                            val next = if (sel) filter.eligibilities - el else filter.eligibilities + el
                            onApply(filter.copy(eligibilities = next))
                        },
                        label = { Text(el, fontSize = 10.5.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ScientificColors.EmeraldDim,
                            selectedLabelColor = ScientificColors.Emerald,
                        ),
                    )
                }
            }

            // Priority
            FilterSectionLabel("Priority Tier")
            val priorities = listOf("Critical", "High", "Medium", "Watchlist")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                priorities.forEach { pr ->
                    val sel = pr in filter.priorities
                    FilterChip(
                        selected = sel,
                        onClick = {
                            val next = if (sel) filter.priorities - pr else filter.priorities + pr
                            onApply(filter.copy(priorities = next))
                        },
                        label = { Text(pr, fontSize = 10.5.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ScientificColors.AmberDim,
                            selectedLabelColor = ScientificColors.Amber,
                        ),
                    )
                }
            }

            // Category
            FilterSectionLabel("Program Category")
            val cats = listOf("Flagship Fellowship", "Portable Global", "National Scheme", "Institutional", "Re-Entry/Return")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                cats.forEach { cat ->
                    val sel = cat in filter.categories
                    FilterChip(
                        selected = sel,
                        onClick = {
                            val next = if (sel) filter.categories - cat else filter.categories + cat
                            onApply(filter.copy(categories = next))
                        },
                        label = { Text(cat, fontSize = 10.sp) },
                    )
                }
            }

            // Research Domain Tags
            FilterSectionLabel("Research Domain")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                availableDomains.take(10).forEach { dom ->
                    val sel = dom in filter.domains
                    FilterChip(
                        selected = sel,
                        onClick = {
                            val next = if (sel) filter.domains - dom else filter.domains + dom
                            onApply(filter.copy(domains = next))
                        },
                        label = { Text(dom, fontSize = 10.sp) },
                    )
                }
            }

            // Min Fit Score slider
            Column {
                Text(
                    "Minimum Fit Score: ${filter.minFitScore}%",
                    color = ScientificColors.TextSecondary,
                    fontSize = 11.5.sp,
                )
                Slider(
                    value = filter.minFitScore.toFloat(),
                    onValueChange = { onApply(filter.copy(minFitScore = it.toInt())) },
                    valueRange = 0f..95f,
                    colors = SliderDefaults.colors(
                        thumbColor = ScientificColors.Cyan,
                        activeTrackColor = ScientificColors.Cyan,
                    ),
                )
            }

            // Min Net Monthly INR slider
            Column {
                Text(
                    "Minimum Net Income/mo: ₹${"%.1f".format(filter.minNetInrMo / 100_000)} L",
                    color = ScientificColors.TextSecondary,
                    fontSize = 11.5.sp,
                )
                Slider(
                    value = (filter.minNetInrMo / 100_000).toFloat(),
                    onValueChange = { onApply(filter.copy(minNetInrMo = (it * 100_000).toDouble())) },
                    valueRange = 0f..7f,
                    colors = SliderDefaults.colors(
                        thumbColor = ScientificColors.Emerald,
                        activeTrackColor = ScientificColors.Emerald,
                    ),
                )
            }

            // Max effective tax slider
            Column {
                Text(
                    "Max Effective Tax Rate: ${filter.maxTaxPct.toInt()}%",
                    color = ScientificColors.TextSecondary,
                    fontSize = 11.5.sp,
                )
                Slider(
                    value = filter.maxTaxPct.toFloat(),
                    onValueChange = { onApply(filter.copy(maxTaxPct = it.toDouble())) },
                    valueRange = 0f..100f,
                    colors = SliderDefaults.colors(
                        thumbColor = ScientificColors.Violet,
                        activeTrackColor = ScientificColors.Violet,
                    ),
                )
            }

            // Toggles
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Portable / Global Only (EMBO, MSCA, HFSP)", color = ScientificColors.TextPrimary, fontSize = 11.5.sp)
                Switch(
                    checked = filter.portableOnly,
                    onCheckedChange = { onApply(filter.copy(portableOnly = it)) },
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Bookmarked Only", color = ScientificColors.TextPrimary, fontSize = 11.5.sp)
                Switch(
                    checked = filter.bookmarkedOnly,
                    onCheckedChange = { onApply(filter.copy(bookmarkedOnly = it)) },
                )
            }

            Spacer(Modifier.height(4.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                    Text("Close")
                }
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = ScientificColors.Cyan, contentColor = ScientificColors.BgObsidian),
                ) {
                    Text("Done", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun FilterSectionLabel(text: String) {
    Text(
        text = text.uppercase(),
        color = ScientificColors.Cyan,
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.8.sp,
    )
}
