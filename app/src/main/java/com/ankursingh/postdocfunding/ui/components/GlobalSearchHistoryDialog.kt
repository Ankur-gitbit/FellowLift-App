package com.ankursingh.postdocfunding.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.window.DialogProperties
import com.ankursingh.postdocfunding.data.Country
import com.ankursingh.postdocfunding.data.FundingProgram
import com.ankursingh.postdocfunding.data.ResearchLab
import com.ankursingh.postdocfunding.data.TrackedPosition
import com.ankursingh.postdocfunding.data.VisitedItem
import com.ankursingh.postdocfunding.ui.theme.ScientificColors

/**
 * Global Search & Recently Visited History Navigator.
 * Search or jump straight back to any previously visited Fellowship, Lab, Position, or Country!
 */
@Composable
fun GlobalSearchHistoryDialog(
    programs: List<FundingProgram>,
    positions: List<TrackedPosition>,
    labs: List<ResearchLab>,
    countries: List<Country>,
    recentlyVisited: List<VisitedItem>,
    onOpenProgram: (FundingProgram) -> Unit,
    onOpenCountry: (String) -> Unit,
    onOpenLabOnMap: (ResearchLab) -> Unit,
    onJumpToPositionsTrack: (String) -> Unit,
    onClearHistory: () -> Unit,
    onDismiss: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var scopeFilter by remember { mutableStateOf("All") }

    val hits = remember(query, scopeFilter, programs, positions, labs, countries) {
        val q = query.trim().lowercase()
        val out = mutableListOf<VisitedItem>()
        if (scopeFilter in listOf("All", "Fellowships")) {
            programs.filter {
                q.isEmpty() || it.name.lowercase().contains(q) || it.funder.lowercase().contains(q) || it.countryName.lowercase().contains(q)
            }.take(if (q.isEmpty()) 5 else 25).forEach {
                out.add(VisitedItem("prog_${it.id}", "Fellowship", it.name, "${it.countryName} • Fit ${it.fitScore}%", ""))
            }
        }
        if (scopeFilter in listOf("All", "Labs")) {
            labs.filter {
                q.isEmpty() || it.name.lowercase().contains(q) || it.piName.lowercase().contains(q) || it.institution.lowercase().contains(q) || it.city.lowercase().contains(q)
            }.take(if (q.isEmpty()) 5 else 25).forEach {
                out.add(VisitedItem("lab_${it.id}", "Lab", it.name, "${it.piName} • ${it.city}", ""))
            }
        }
        if (scopeFilter in listOf("All", "Positions")) {
            positions.filter {
                q.isEmpty() || it.positionTitle.lowercase().contains(q) || it.institution.lowercase().contains(q) || it.piOrLab.lowercase().contains(q) || it.location.lowercase().contains(q)
            }.take(if (q.isEmpty()) 5 else 25).forEach {
                out.add(VisitedItem("pos_${it.id}", "Position", it.positionTitle, "${it.level} • ${it.institution}", ""))
            }
        }
        if (scopeFilter in listOf("All", "Countries")) {
            countries.filter {
                q.isEmpty() || it.name.lowercase().contains(q) || it.hubCity.lowercase().contains(q)
            }.take(if (q.isEmpty()) 4 else 19).forEach {
                out.add(VisitedItem("country_${it.code}", "Country", "${it.flag} ${it.name}", "${it.hubCity} • ${it.stats.eligiblePrograms} elig.", ""))
            }
        }
        out
    }

    fun activate(item: VisitedItem) {
        when (item.kind) {
            "Fellowship" -> {
                val id = item.key.removePrefix("prog_")
                programs.find { it.id == id }?.let { onOpenProgram(it); onDismiss() }
            }
            "Lab" -> {
                val id = item.key.removePrefix("lab_")
                labs.find { it.id == id }?.let { onOpenLabOnMap(it); onDismiss() }
            }
            "Country" -> {
                onOpenCountry(item.key.removePrefix("country_"))
                onDismiss()
            }
            "Position" -> {
                val id = item.key.removePrefix("pos_")
                positions.find { it.id == id }?.let { onJumpToPositionsTrack(it.level); onDismiss() }
            }
        }
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.96f)
                .fillMaxHeight(0.88f)
                .border(1.dp, ScientificColors.Cyan.copy(alpha = 0.6f), RoundedCornerShape(16.dp)),
            shape = RoundedCornerShape(16.dp),
            color = ScientificColors.BgObsidian,
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        Icon(Icons.Default.Search, contentDescription = null, tint = ScientificColors.Cyan)
                        Column {
                            Text("Search & Recently Visited", color = ScientificColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            Text("Jump to any lab, fellowship, position, or country you explored", color = ScientificColors.TextMuted, fontSize = 9.5.sp)
                        }
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = ScientificColors.TextSecondary)
                    }
                }
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search labs, PIs, cities, fellowships, jobs…", fontSize = 11.sp) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("All", "Labs", "Fellowships", "Positions", "Countries").forEach { s ->
                        FilterChip(selected = scopeFilter == s, onClick = { scopeFilter = s }, label = { Text(s, fontSize = 9.5.sp) })
                    }
                }

                LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (query.isBlank() && recentlyVisited.isNotEmpty()) {
                        item {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(Icons.Default.History, contentDescription = null, tint = ScientificColors.Amber, modifier = Modifier.size(14.dp))
                                    Text("RECENTLY VISITED (${recentlyVisited.size})", color = ScientificColors.Amber, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                                }
                                TextButton(onClick = onClearHistory) {
                                    Icon(Icons.Default.DeleteSweep, contentDescription = null, tint = ScientificColors.Coral, modifier = Modifier.size(13.dp))
                                    Text(" Clear", color = ScientificColors.Coral, fontSize = 9.sp)
                                }
                            }
                        }
                        items(recentlyVisited.take(12), key = { "rec_${it.key}" }) { r ->
                            SearchResultRow(r, highlight = true, onClick = { activate(r) })
                        }
                    }

                    item {
                        Text(
                            if (query.isBlank()) "QUICK JUMP" else "RESULTS (${hits.size})",
                            color = ScientificColors.Cyan,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                    items(hits, key = { "hit_${it.key}" }) { h ->
                        SearchResultRow(h, highlight = false, onClick = { activate(h) })
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchResultRow(item: VisitedItem, highlight: Boolean, onClick: () -> Unit) {
    val badgeColor = when (item.kind) {
        "Lab" -> ScientificColors.Cyan
        "Fellowship" -> ScientificColors.Emerald
        "Position" -> ScientificColors.Violet
        else -> ScientificColors.Amber
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(9.dp))
            .background(if (highlight) ScientificColors.AmberDim.copy(alpha = 0.25f) else ScientificColors.BgCard)
            .border(0.75.dp, if (highlight) ScientificColors.Amber.copy(alpha = 0.5f) else ScientificColors.Border, RoundedCornerShape(9.dp))
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(item.title, color = ScientificColors.TextPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(item.subtitle, color = ScientificColors.TextSecondary, fontSize = 9.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(item.kind, color = badgeColor, fontSize = 8.5.sp, fontWeight = FontWeight.Bold)
            if (item.timestamp.isNotBlank()) {
                Text(item.timestamp, color = ScientificColors.TextMuted, fontSize = 7.5.sp, fontFamily = FontFamily.Monospace)
            }
        }
    }
}
