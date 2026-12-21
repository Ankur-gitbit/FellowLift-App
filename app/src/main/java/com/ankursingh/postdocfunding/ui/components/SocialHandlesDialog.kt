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
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import com.ankursingh.postdocfunding.data.ConnectedHandles
import com.ankursingh.postdocfunding.data.DiscoveredOpportunity
import com.ankursingh.postdocfunding.data.ScanSourceStatus
import com.ankursingh.postdocfunding.ui.theme.ScientificColors

@Composable
fun SocialHandlesDialog(
    profileName: String,
    handles: ConnectedHandles,
    isSyncing: Boolean,
    syncStatuses: List<ScanSourceStatus>,
    syncPosts: List<DiscoveredOpportunity>,
    onSaveAndSync: (ConnectedHandles) -> Unit,
    onSaveOnly: (ConnectedHandles) -> Unit,
    onImportPost: (DiscoveredOpportunity) -> Unit,
    onImportPostToTracker: (DiscoveredOpportunity) -> Unit,
    onSyncOpportunities: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var orcid by remember(handles) { mutableStateOf(handles.orcid) }
    var scholar by remember(handles) { mutableStateOf(handles.googleScholarId) }
    var bluesky by remember(handles) { mutableStateOf(handles.blueskyHandle) }
    var linkedin by remember(handles) { mutableStateOf(handles.linkedinHandle) }
    var xHandle by remember(handles) { mutableStateOf(handles.xHandle) }
    var instagram by remember(handles) { mutableStateOf(handles.instagramHandle) }
    var github by remember(handles) { mutableStateOf(handles.githubHandle) }
    var website by remember(handles) { mutableStateOf(handles.personalWebsite) }

    fun current() = handles.copy(
        orcid = orcid.trim(),
        googleScholarId = scholar.trim(),
        blueskyHandle = bluesky.trim(),
        linkedinHandle = linkedin.trim(),
        xHandle = xHandle.trim(),
        instagramHandle = instagram.trim(),
        githubHandle = github.trim(),
        personalWebsite = website.trim(),
    )

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(ScientificColors.BgElevated)
                .border(1.dp, ScientificColors.BorderBright, RoundedCornerShape(16.dp))
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            Text("Connected Scientific & Social Handles", color = ScientificColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Text(
                "Saved under $profileName. Open APIs (ORCID, OpenAlex/Scholar metrics, Bluesky) sync live; LinkedIn/X/Instagram link cleanly for 1-tap lookup.",
                color = ScientificColors.TextSecondary,
                fontSize = 10.5.sp,
            )

            if (handles.scholarWorksCount > 0 || handles.scholarCitations > 0) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(ScientificColors.EmeraldDim)
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        "Works: ${handles.scholarWorksCount}  •  Citations: ${handles.scholarCitations}  •  h-index: ${handles.scholarHIndex}",
                        color = ScientificColors.Emerald,
                        fontSize = 10.5.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                    )
                    if (handles.lastSyncedAt.isNotBlank()) {
                        Text(handles.lastSyncedAt, color = ScientificColors.TextSecondary, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                    }
                }
            }

            HandleInput("ORCID iD (live sync)", orcid, "0000-0000-0000-0000", { orcid = it }, orcid.takeIf { it.isNotBlank() }?.let { "https://orcid.org/$it" }) { url ->
                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
            }
            HandleInput("Google Scholar ID", scholar, "YourScholarID", { scholar = it }, scholar.takeIf { it.isNotBlank() }?.let { "https://scholar.google.com/citations?user=$it" }) { url ->
                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
            }
            HandleInput("Bluesky Handle (live feed)", bluesky, "name.bsky.social", { bluesky = it }, bluesky.takeIf { it.isNotBlank() }?.let { "https://bsky.app/profile/${it.removePrefix("@")}" }) { url ->
                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
            }
            HandleInput("LinkedIn (handle or URL)", linkedin, "in/your-name", { linkedin = it }, linkedin.takeIf { it.isNotBlank() }?.let { if (it.startsWith("http")) it else "https://www.linkedin.com/${it.trimStart('/')}" }) { url ->
                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
            }
            HandleInput("X / Twitter (@handle)", xHandle, "@yourhandle", { xHandle = it }, xHandle.takeIf { it.isNotBlank() }?.let { "https://x.com/${it.removePrefix("@")}" }) { url ->
                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
            }
            HandleInput("Instagram (@handle)", instagram, "@yourhandle", { instagram = it }, instagram.takeIf { it.isNotBlank() }?.let { "https://www.instagram.com/${it.removePrefix("@")}" }) { url ->
                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
            }
            HandleInput("GitHub / Personal Site", website, "https://...", { website = it }, website.takeIf { it.startsWith("http") }) { url ->
                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
            }

            val activeBadges = current().activeHandleBadges()
            if (activeBadges.isNotEmpty()) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Active: ${activeBadges.joinToString(" • ")}",
                        color = ScientificColors.Emerald,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "Sync Opportunities ↗",
                        color = ScientificColors.Violet,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable { onSyncOpportunities() },
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { onSaveOnly(current()) },
                    modifier = Modifier.weight(0.85f),
                ) {
                    Text("Save Only", fontSize = 11.sp)
                }
                Button(
                    onClick = { onSaveAndSync(current()) },
                    enabled = !isSyncing,
                    colors = ButtonDefaults.buttonColors(containerColor = ScientificColors.Cyan, contentColor = ScientificColors.BgObsidian),
                    modifier = Modifier.weight(1.15f),
                ) {
                    if (isSyncing) {
                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = ScientificColors.BgObsidian)
                        Spacer(Modifier.width(5.dp))
                        Text("Syncing…", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    } else {
                        Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Save & Sync Live", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (syncStatuses.isNotEmpty()) {
                HorizontalDivider(color = ScientificColors.Border)
                Text("SYNC STATUS", color = ScientificColors.Cyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                syncStatuses.forEach { st ->
                    val col = when (st.status) {
                        "OK" -> ScientificColors.Emerald
                        "Manual Search" -> ScientificColors.Sky
                        else -> ScientificColors.Amber
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(7.dp))
                            .background(ScientificColors.BgCard)
                            .padding(8.dp),
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(st.sourceName, color = ScientificColors.TextPrimary, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                            Text(st.status, color = col, fontSize = 9.5.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                        }
                        Text(st.detail, color = ScientificColors.TextMuted, fontSize = 9.5.sp)
                    }
                }
            }

            if (syncPosts.isNotEmpty()) {
                Text("POSTS FROM CONNECTED HANDLES (${syncPosts.size})", color = ScientificColors.Emerald, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                syncPosts.forEach { item ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(ScientificColors.BgCard)
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Text(item.title, color = ScientificColors.TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(ScientificColors.EmeraldDim)
                                    .clickable { onImportPost(item) }
                                    .padding(horizontal = 7.dp, vertical = 3.dp),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(Icons.Default.AddCircleOutline, contentDescription = null, tint = ScientificColors.Emerald, modifier = Modifier.size(12.dp))
                                    Text("Import Funding", color = ScientificColors.Emerald, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(ScientificColors.VioletDim)
                                    .clickable { onImportPostToTracker(item) }
                                    .padding(horizontal = 7.dp, vertical = 3.dp),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(Icons.Default.AddCircleOutline, contentDescription = null, tint = ScientificColors.Violet, modifier = Modifier.size(12.dp))
                                    Text("Add to A–R Tracker", color = ScientificColors.Violet, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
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
private fun HandleInput(
    label: String,
    value: String,
    placeholder: String,
    onChange: (String) -> Unit,
    openUrl: String?,
    onOpen: (String) -> Unit,
) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(
            value = value,
            onValueChange = onChange,
            label = { Text(label, fontSize = 10.5.sp) },
            placeholder = { Text(placeholder, fontSize = 10.5.sp) },
            singleLine = true,
            modifier = Modifier.weight(1f),
        )
        if (!openUrl.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(ScientificColors.BgCard)
                    .border(1.dp, ScientificColors.BorderBright, RoundedCornerShape(8.dp))
                    .clickable { onOpen(openUrl) },
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Default.OpenInBrowser, contentDescription = "Open profile", tint = ScientificColors.Cyan, modifier = Modifier.size(18.dp))
            }
        }
    }
}
