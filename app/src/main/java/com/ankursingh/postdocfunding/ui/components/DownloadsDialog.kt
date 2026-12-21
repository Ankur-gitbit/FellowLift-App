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
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.ankursingh.postdocfunding.data.DownloadedResource
import com.ankursingh.postdocfunding.ui.theme.ScientificColors
import com.ankursingh.postdocfunding.util.InternetDownloader

@Composable
fun DownloadsDialog(
    downloads: List<DownloadedResource>,
    isDownloading: Boolean,
    statusMessage: String?,
    onDownloadUrl: (url: String, customName: String?) -> Unit,
    onDownloadFeedSnapshot: () -> Unit,
    onRefreshLiveFx: () -> Unit,
    onInstallLanguageFromUrl: (url: String) -> Unit,
    onImportResourceToFunding: (DownloadedResource) -> Unit,
    onImportResourceToTracker: (DownloadedResource) -> Unit,
    onInstallLanguageResource: (DownloadedResource) -> Unit,
    onDeleteResource: (DownloadedResource) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val online = remember { InternetDownloader.isOnline(context) }
    var urlInput by remember { mutableStateOf("") }
    var nameInput by remember { mutableStateOf("") }
    var search by remember { mutableStateOf("") }
    var kindFilter by remember { mutableStateOf("All") }

    val totalBytes = remember(downloads) { downloads.sumOf { it.sizeBytes } }
    val filtered = remember(downloads, search, kindFilter) {
        val q = search.trim().lowercase()
        downloads.filter { r ->
            (kindFilter == "All" || r.detectedKind == kindFilter) &&
                (q.isEmpty() || "${r.fileName} ${r.detectedKind} ${r.previewSnippet} ${r.sourceUrl}".lowercase().contains(q))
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
            // Title + Online/Offline indicator
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp), modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.CloudDownload, contentDescription = null, tint = ScientificColors.Cyan, modifier = Modifier.size(20.dp))
                    Column {
                        Text("Internet Download Center", color = ScientificColors.TextPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
                        Text(
                            "${downloads.size} cached • ${InternetDownloader.formatSize(totalBytes)} offline",
                            color = ScientificColors.TextMuted,
                            fontSize = 9.5.sp,
                            fontFamily = FontFamily.Monospace,
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (online) ScientificColors.EmeraldDim else ScientificColors.AmberDim)
                        .padding(horizontal = 7.dp, vertical = 3.dp),
                ) {
                    Text(
                        if (online) "● Online" else "● Offline",
                        color = if (online) ScientificColors.Emerald else ScientificColors.Amber,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            Text(
                "Download PDFs, DOCX calls, web pages, CSV/JSON datasets, or custom language pack JSON files straight into app storage for offline viewing & 1-tap import.",
                color = ScientificColors.TextSecondary,
                fontSize = 10.sp,
            )

            // URL Download Form
            OutlinedTextField(
                value = urlInput,
                onValueChange = { urlInput = it },
                label = { Text("Direct URL (PDF / HTML / JSON / CSV / TXT)", fontSize = 10.5.sp) },
                placeholder = { Text("https://example.org/fellowship-call.pdf", fontSize = 10.sp) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = nameInput,
                onValueChange = { nameInput = it },
                label = { Text("Optional filename (auto-detected if blank)", fontSize = 10.sp) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        if (urlInput.isNotBlank()) {
                            onDownloadUrl(urlInput.trim(), nameInput.trim().ifBlank { null })
                            urlInput = ""
                            nameInput = ""
                        }
                    },
                    enabled = !isDownloading && urlInput.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = ScientificColors.Cyan, contentColor = ScientificColors.BgObsidian),
                    modifier = Modifier.weight(1f),
                ) {
                    if (isDownloading) {
                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = ScientificColors.BgObsidian)
                        Spacer(Modifier.width(5.dp))
                        Text("Downloading…", fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    } else {
                        Text("⬇ Download", fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }
                OutlinedButton(
                    onClick = {
                        if (urlInput.isNotBlank()) {
                            onInstallLanguageFromUrl(urlInput.trim())
                            urlInput = ""
                        }
                    },
                    enabled = !isDownloading && urlInput.isNotBlank(),
                    modifier = Modifier.weight(1f),
                ) {
                    Text("🌐 Lang Pack", color = ScientificColors.Violet, fontSize = 10.5.sp, maxLines = 1)
                }
            }

            // 1-Tap Quick Internet Actions
            Text("1-TAP OFFLINE PACKS", color = ScientificColors.Amber, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                DlQuickChip("📡 Save Live Feed Snapshot", ScientificColors.Emerald, ScientificColors.EmeraldDim) {
                    if (!isDownloading) onDownloadFeedSnapshot()
                }
                DlQuickChip("💱 Refresh Live FX", ScientificColors.Amber, ScientificColors.AmberDim) {
                    onRefreshLiveFx()
                }
            }

            if (!statusMessage.isNullOrBlank()) {
                Text(statusMessage, color = ScientificColors.Cyan, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
            }

            HorizontalDivider(color = ScientificColors.Border)
            Text("DOWNLOADED LIBRARY (${filtered.size}/${downloads.size})", color = ScientificColors.TextPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold)

            if (downloads.size > 5) {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("Search downloaded files…", fontSize = 10.5.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    listOf("All", "Research Call", "Feed Snapshot", "Language Pack", "Funding Dataset", "Document").forEach { k ->
                        FilterChip(
                            selected = kindFilter == k,
                            onClick = { kindFilter = k },
                            label = { Text(k, fontSize = 9.5.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ScientificColors.CyanDim,
                                selectedLabelColor = ScientificColors.Cyan,
                            ),
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                Text(
                    "No downloaded files yet. Paste any URL above or tap \"Save Live Feed Snapshot\" to cache research calls offline.",
                    color = ScientificColors.TextMuted,
                    fontSize = 10.sp,
                )
            } else {
                filtered.forEach { r ->
                    val kindColor = when (r.detectedKind) {
                        "Language Pack" -> ScientificColors.Violet
                        "Funding Dataset" -> ScientificColors.Amber
                        "Feed Snapshot" -> ScientificColors.Emerald
                        "Research Call" -> ScientificColors.Cyan
                        else -> ScientificColors.Sky
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(9.dp))
                            .background(ScientificColors.BgCard)
                            .border(0.5.dp, ScientificColors.BorderBright, RoundedCornerShape(9.dp))
                            .padding(9.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(r.fileName, color = ScientificColors.TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "${r.detectedKind} • ${r.contentType} • ${InternetDownloader.formatSize(r.sizeBytes)} • ${r.downloadedAt}",
                                    color = kindColor,
                                    fontSize = 9.sp,
                                    fontFamily = FontFamily.Monospace,
                                )
                            }
                            IconButton(onClick = { onDeleteResource(r) }, modifier = Modifier.size(24.dp)) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = ScientificColors.Coral, modifier = Modifier.size(15.dp))
                            }
                        }
                        if (r.previewSnippet.isNotBlank()) {
                            Text(r.previewSnippet, color = ScientificColors.TextSecondary, fontSize = 9.5.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (r.detectedKind == "Language Pack") {
                                DlQuickChip("🌐 Install Language", ScientificColors.Violet, ScientificColors.VioletDim) {
                                    onInstallLanguageResource(r)
                                }
                            } else {
                                DlQuickChip("→ Funding", ScientificColors.Emerald, ScientificColors.EmeraldDim) {
                                    onImportResourceToFunding(r)
                                }
                                DlQuickChip("→ A–R Tracker", ScientificColors.Violet, ScientificColors.VioletDim) {
                                    onImportResourceToTracker(r)
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(ScientificColors.BgHeader)
                                    .clickable {
                                        val txt = InternetDownloader.readFileText(r.localPath).ifBlank { "${r.fileName}\n${r.sourceUrl}" }
                                        runCatching {
                                            context.startActivity(
                                                Intent.createChooser(
                                                    Intent(Intent.ACTION_SEND).apply {
                                                        type = "text/plain"
                                                        putExtra(Intent.EXTRA_SUBJECT, r.fileName)
                                                        putExtra(Intent.EXTRA_TEXT, txt.take(25_000))
                                                    },
                                                    "Share Downloaded Resource",
                                                ),
                                            )
                                        }
                                    }
                                    .padding(horizontal = 7.dp, vertical = 4.dp),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Icon(Icons.Default.Share, contentDescription = null, tint = ScientificColors.TextSecondary, modifier = Modifier.size(11.dp))
                                    Text("Share", color = ScientificColors.TextSecondary, fontSize = 9.sp)
                                }
                            }
                            if (r.sourceUrl.startsWith("http")) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(ScientificColors.BgHeader)
                                        .clickable {
                                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(r.sourceUrl))) }
                                        }
                                        .padding(horizontal = 7.dp, vertical = 4.dp),
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Icon(Icons.Default.OpenInBrowser, contentDescription = null, tint = ScientificColors.Sky, modifier = Modifier.size(11.dp))
                                        Text("URL", color = ScientificColors.Sky, fontSize = 9.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(2.dp))
            OutlinedButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                Text("Close")
            }
        }
    }
}

@Composable
private fun DlQuickChip(label: String, fg: Color, bg: Color, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(bg)
            .clickable { onClick() }
            .padding(horizontal = 8.dp, vertical = 5.dp),
    ) {
        Text(label, color = fg, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}
