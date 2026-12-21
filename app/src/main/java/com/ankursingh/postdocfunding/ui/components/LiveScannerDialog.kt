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
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.ankursingh.postdocfunding.data.DiscoveredOpportunity
import com.ankursingh.postdocfunding.data.ScanSourceStatus
import com.ankursingh.postdocfunding.data.UserProfile
import com.ankursingh.postdocfunding.ui.theme.ScientificColors
import com.ankursingh.postdocfunding.util.SourceScanner

@Composable
fun LiveScannerDialog(
    profile: UserProfile,
    isScanning: Boolean,
    scanBanner: String?,
    statuses: List<ScanSourceStatus>,
    items: List<DiscoveredOpportunity>,
    onRunScan: () -> Unit,
    onImportItem: (DiscoveredOpportunity) -> Unit,
    onImportToTracker: (DiscoveredOpportunity) -> Unit,
    onOpenUploadFallback: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val portals = SourceScanner.manualSearchPortals(profile)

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
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Radar, contentDescription = null, tint = ScientificColors.Cyan, modifier = Modifier.size(20.dp))
                Column {
                    Text("Open-Access & Social Discovery Protocol", color = ScientificColors.TextPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
                    Text("Query: \"${SourceScanner.buildQuery(profile)}\"", color = ScientificColors.Cyan, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                }
            }

            // Protocol Transparency Note
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(ScientificColors.BgCard)
                    .border(0.5.dp, ScientificColors.Border, RoundedCornerShape(8.dp))
                    .padding(9.dp),
            ) {
                Text(
                    "Live API scan checks OpenAlex, Crossref, Bluesky public search, and Reddit JSON (no API keys required). Login-walled platforms (LinkedIn, X/Twitter) cannot be scraped automatically on Android without official API keys — use the 1-tap Deep-Link Searches or Upload Source fallback below.",
                    color = ScientificColors.TextSecondary,
                    fontSize = 10.5.sp,
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onRunScan,
                    enabled = !isScanning,
                    colors = ButtonDefaults.buttonColors(containerColor = ScientificColors.Cyan, contentColor = ScientificColors.BgObsidian),
                    modifier = Modifier.weight(1f),
                ) {
                    if (isScanning) {
                        CircularProgressIndicator(modifier = Modifier.size(15.dp), strokeWidth = 2.dp, color = ScientificColors.BgObsidian)
                        Spacer(Modifier.width(6.dp))
                        Text("Scanning…", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    } else {
                        Text("Run Live Scan", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
                OutlinedButton(
                    onClick = onOpenUploadFallback,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Default.UploadFile, contentDescription = null, tint = ScientificColors.Amber, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Upload Source", color = ScientificColors.Amber, fontSize = 11.sp)
                }
            }

            if (scanBanner != null) {
                Text(scanBanner, color = ScientificColors.Emerald, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }

            // Source Status Log
            if (statuses.isNotEmpty()) {
                Text("SCAN STATUS PER PLATFORM", color = ScientificColors.Cyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                statuses.forEach { st ->
                    val sColor = when (st.status) {
                        "OK" -> ScientificColors.Emerald
                        "Manual Search" -> ScientificColors.Sky
                        else -> ScientificColors.Amber
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(7.dp))
                            .background(ScientificColors.BgCard)
                            .padding(horizontal = 9.dp, vertical = 6.dp),
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${st.sourceName} (${st.category})", color = ScientificColors.TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                            Text(st.status, color = sColor, fontSize = 9.5.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                        }
                        Text(st.detail, color = ScientificColors.TextMuted, fontSize = 9.5.sp)
                    }
                }
            }

            // Live Discovered Items (with Search, Source Filter & Sort when > 5!)
            if (items.isNotEmpty()) {
                var itemSearch by remember { mutableStateOf("") }
                var sourceFilter by remember { mutableStateOf("All") }
                var sortMode by remember { mutableStateOf("Default") }
                val sourcesList = remember(items) { listOf("All") + items.map { it.sourceName }.distinct() }
                val shownItems = remember(items, itemSearch, sourceFilter, sortMode) {
                    val q = itemSearch.trim().lowercase()
                    val fil = items.filter { itItem ->
                        (sourceFilter == "All" || itItem.sourceName == sourceFilter) &&
                            (q.isEmpty() || "${itItem.title} ${itItem.summary}".lowercase().contains(q))
                    }
                    when (sortMode) {
                        "Newest" -> fil.sortedByDescending { it.publishedDate }
                        "Title A–Z" -> fil.sortedBy { it.title.lowercase() }
                        else -> fil
                    }
                }
                HorizontalDivider(color = ScientificColors.Border)
                Text("LIVE DISCOVERED ITEMS (${shownItems.size}/${items.size})", color = ScientificColors.Emerald, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                if (items.size > 5) {
                    OutlinedTextField(
                        value = itemSearch,
                        onValueChange = { itemSearch = it },
                        placeholder = { Text("Search discovered posts/papers…", fontSize = 11.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        sourcesList.forEach { src ->
                            FilterChip(
                                selected = sourceFilter == src,
                                onClick = { sourceFilter = src },
                                label = { Text(src, fontSize = 9.5.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ScientificColors.CyanDim,
                                    selectedLabelColor = ScientificColors.Cyan,
                                ),
                            )
                        }
                        listOf("Default", "Newest", "Title A–Z").forEach { sm ->
                            FilterChip(
                                selected = sortMode == sm,
                                onClick = { sortMode = sm },
                                label = { Text(sm, fontSize = 9.5.sp) },
                            )
                        }
                    }
                }
                shownItems.forEach { itItem ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(ScientificColors.BgCard)
                            .border(0.5.dp, ScientificColors.BorderBright, RoundedCornerShape(8.dp))
                            .padding(9.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text("${itItem.sourceName} • ${itItem.sourceType}", color = ScientificColors.Cyan, fontSize = 9.5.sp, fontFamily = FontFamily.Monospace)
                        Text(itItem.title, color = ScientificColors.TextPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        if (itItem.summary.isNotBlank()) {
                            Text(itItem.summary, color = ScientificColors.TextSecondary, fontSize = 10.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(ScientificColors.EmeraldDim)
                                    .clickable { onImportItem(itItem) }
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(Icons.Default.AddCircleOutline, contentDescription = null, tint = ScientificColors.Emerald, modifier = Modifier.size(13.dp))
                                    Text("Import Funding", color = ScientificColors.Emerald, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(ScientificColors.VioletDim)
                                    .clickable { onImportToTracker(itItem) }
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(Icons.Default.AddCircleOutline, contentDescription = null, tint = ScientificColors.Violet, modifier = Modifier.size(13.dp))
                                    Text("Add to A–R Tracker", color = ScientificColors.Violet, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            if (itItem.url.isNotBlank()) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(ScientificColors.BgHeader)
                                        .clickable {
                                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(itItem.url))) }
                                        }
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Icon(Icons.Default.OpenInBrowser, contentDescription = null, tint = ScientificColors.Sky, modifier = Modifier.size(13.dp))
                                        Text("Open Link", color = ScientificColors.Sky, fontSize = 9.5.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = ScientificColors.Border)
            Text("1-TAP DEEP-LINK SEARCH (SOCIAL & OPEN PORTALS)", color = ScientificColors.Amber, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            portals.forEach { portal ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(7.dp))
                        .background(ScientificColors.BgCard)
                        .clickable {
                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(portal.url))) }
                        }
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(portal.name, color = ScientificColors.TextPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                        Text("${portal.category} • ${portal.note}", color = ScientificColors.TextMuted, fontSize = 9.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Icon(Icons.Default.OpenInBrowser, contentDescription = null, tint = ScientificColors.Cyan, modifier = Modifier.size(16.dp))
                }
            }

            Spacer(Modifier.height(2.dp))
            OutlinedButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                Text("Close")
            }
        }
    }
}
