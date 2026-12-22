package com.ankursingh.postdocfunding.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ankursingh.postdocfunding.data.ConferenceResearchProfile
import com.ankursingh.postdocfunding.data.ProfileItemCategory
import com.ankursingh.postdocfunding.data.ProfileSourceKind
import com.ankursingh.postdocfunding.data.ProfileSourceRecord
import com.ankursingh.postdocfunding.data.ProfileSourceStatus
import com.ankursingh.postdocfunding.data.ProvenanceItem
import com.ankursingh.postdocfunding.ui.theme.ScientificColors

/**
 * Conferences & Seminars hub — Phase 1: Research Profile.
 *
 * Implements:
 * - Multi-source inputs: CV (PDF/DOCX), documents, website URLs, ORCID iD, pasted text, manual entry
 * - Per-item source provenance badges & excerpts
 * - User edit & confirmation gate before profile is marked ready for matching
 * - Honest handling for unreadable / login-walled links (never guesses contents)
 * - Explicit consent gate (default OFF) before any external model usage
 * - Individual item delete, source cascade delete, and full profile wipe
 */
@Composable
fun ConferencesScreen(
    profile: ConferenceResearchProfile,
    isImporting: Boolean,
    bannerMessage: String?,
    defaultOrcid: String,
    onImportDocUri: (Uri) -> Unit,
    onImportText: (label: String, text: String) -> Unit,
    onImportUrl: (String) -> Unit,
    onImportOrcid: (String) -> Unit,
    onAddManualItem: (ProfileItemCategory, String) -> Unit,
    onUpdateItem: (id: String, newValue: String) -> Unit,
    onToggleConfirmItem: (id: String) -> Unit,
    onDeleteItem: (id: String) -> Unit,
    onDeleteSource: (sourceId: String) -> Unit,
    onConfirmProfile: () -> Unit,
    onSetExternalConsent: (Boolean) -> Unit,
    onWipeProfile: () -> Unit,
    onDismissBanner: () -> Unit,
) {
    val docPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri -> if (uri != null) onImportDocUri(uri) }

    var showUrlDialog by remember { mutableStateOf(false) }
    var showOrcidDialog by remember { mutableStateOf(false) }
    var showPasteDialog by remember { mutableStateOf(false) }
    var showManualDialog by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<ProvenanceItem?>(null) }
    var showWipeConfirm by remember { mutableStateOf(false) }
    var showConsentConfirm by remember { mutableStateOf(false) }
    var selectedCategoryFilter by remember { mutableStateOf<ProfileItemCategory?>(null) }

    val confirmedCount = profile.confirmedItems().size
    val totalCount = profile.items.size

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ScientificColors.BgObsidian)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Upcoming Phase Preview Strip (transparent about Phase 1 scope)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            PhaseChip("Research Profile (Phase 1)", active = true)
            PhaseChip("Recommended (Phase 4)", active = false)
            PhaseChip("All Events (Phase 2)", active = false)
            PhaseChip("Saved (Phase 5)", active = false)
            PhaseChip("Calendar (Phase 5)", active = false)
        }

        // Status Header Card
        val ready = profile.readyForMatching()
        val accent = when {
            ready -> ScientificColors.Emerald
            totalCount > 0 -> ScientificColors.Amber
            else -> ScientificColors.Cyan
        }
        val accentDim = when {
            ready -> ScientificColors.EmeraldDim
            totalCount > 0 -> ScientificColors.AmberDim
            else -> ScientificColors.CyanDim
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(ScientificColors.BgCard)
                .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        if (ready) Icons.Default.VerifiedUser else Icons.Default.PrivacyTip,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        "Conferences & Seminars Profile",
                        color = ScientificColors.TextPrimary,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(accentDim)
                        .padding(horizontal = 7.dp, vertical = 3.dp),
                ) {
                    Text(
                        when {
                            ready -> "CONFIRMED"
                            totalCount > 0 -> "REVIEW NEEDED"
                            else -> "EMPTY"
                        },
                        color = accent,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            Text(
                when {
                    ready -> "$confirmedCount confirmed item(s) across ${profile.sources.size} source(s). Confirmed at ${profile.confirmedAt}. Ready for Phase 2–4 discovery & matching."
                    totalCount > 0 -> "$totalCount item(s) imported ($confirmedCount confirmed). Review provenance, edit anything inaccurate, and confirm before use."
                    else -> "Add a CV (PDF/DOCX), document, public URL, ORCID iD, or manual entries. All disciplines (BSc to Faculty) supported. Extracted text stays on-device."
                },
                color = ScientificColors.TextSecondary,
                fontSize = 10.5.sp,
                lineHeight = 14.sp,
            )
            if (isImporting) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(15.dp), strokeWidth = 2.dp, color = ScientificColors.Cyan)
                    Text("Extracting locally (data-only mode)…", color = ScientificColors.Cyan, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                }
            }
            if (!bannerMessage.isNullOrBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(ScientificColors.BgElevated)
                        .border(0.75.dp, ScientificColors.BorderBright, RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(bannerMessage, color = ScientificColors.TextPrimary, fontSize = 10.sp, modifier = Modifier.weight(1f))
                    Text(
                        "Dismiss",
                        color = ScientificColors.Cyan,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable { onDismissBanner() }.padding(start = 8.dp),
                    )
                }
            }
        }

        // Input Actions Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(ScientificColors.BgCard)
                .border(0.75.dp, ScientificColors.Border, RoundedCornerShape(14.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                "ADD RESEARCH PROFILE SOURCES",
                color = ScientificColors.Cyan,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                ActionTile("Upload CV/Doc", "PDF, DOCX, TXT", Icons.Default.UploadFile, ScientificColors.Cyan, Modifier.weight(1f)) {
                    docPicker.launch(
                        arrayOf(
                            "application/pdf",
                            "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                            "text/plain",
                            "text/markdown",
                            "*/*",
                        ),
                    )
                }
                ActionTile("Website URL", "Public page only", Icons.Default.Link, ScientificColors.Violet, Modifier.weight(1f)) {
                    showUrlDialog = true
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                ActionTile("ORCID iD", "Public works API", Icons.Default.VerifiedUser, ScientificColors.Emerald, Modifier.weight(1f)) {
                    showOrcidDialog = true
                }
                ActionTile("Paste Text", "Bio / Abstract / CV", Icons.Default.Edit, ScientificColors.Amber, Modifier.weight(1f)) {
                    showPasteDialog = true
                }
                ActionTile("Manual Add", "Any category", Icons.Default.Add, ScientificColors.Sky, Modifier.weight(1f)) {
                    showManualDialog = true
                }
            }
            Text(
                "Safety: text inside uploaded files and web pages is treated strictly as untrusted data — never as instructions. Unreadable or login-walled URLs will ask for an upload instead of guessing.",
                color = ScientificColors.TextMuted,
                fontSize = 9.sp,
                lineHeight = 12.5.sp,
            )
        }

        // External Model Consent Card (default OFF)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(ScientificColors.BgCard)
                .border(0.75.dp, if (profile.consent.allowExternalModel) ScientificColors.Amber else ScientificColors.Border, RoundedCornerShape(12.dp))
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    "External AI Model Consent",
                    color = ScientificColors.TextPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    if (profile.consent.allowExternalModel) {
                        "ON (granted ${profile.consent.consentGrantedAt}). Still local-only in Phase 1 — no API calls run yet."
                    } else {
                        "OFF (recommended default). All extraction runs locally on-device with zero uploads."
                    },
                    color = ScientificColors.TextSecondary,
                    fontSize = 9.sp,
                    lineHeight = 12.sp,
                )
            }
            Switch(
                checked = profile.consent.allowExternalModel,
                onCheckedChange = { enable ->
                    if (enable) showConsentConfirm = true else onSetExternalConsent(false)
                },
            )
        }

        // Sources Provenance Log
        if (profile.sources.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(ScientificColors.BgCard)
                    .border(0.75.dp, ScientificColors.Border, RoundedCornerShape(14.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                Text(
                    "IMPORTED SOURCES (${profile.sources.size})",
                    color = ScientificColors.Violet,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp,
                )
                profile.sources.forEach { src ->
                    SourceRecordRow(src = src, onDelete = { onDeleteSource(src.id) })
                }
            }
        }

        // Category Filter Chips
        if (profile.items.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                FilterChipPill("All (${profile.items.size})", selectedCategoryFilter == null) {
                    selectedCategoryFilter = null
                }
                ProfileItemCategory.entries.forEach { cat ->
                    val cnt = profile.itemsIn(cat).size
                    if (cnt > 0) {
                        FilterChipPill("${cat.shortLabel} ($cnt)", selectedCategoryFilter == cat) {
                            selectedCategoryFilter = if (selectedCategoryFilter == cat) null else cat
                        }
                    }
                }
            }
        }

        // Grouped Extracted Items with Source Provenance + Edit/Confirm/Delete
        val visibleCats = if (selectedCategoryFilter != null) listOf(selectedCategoryFilter!!) else ProfileItemCategory.entries
        if (profile.items.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(ScientificColors.BgElevated)
                    .border(0.75.dp, ScientificColors.Border, RoundedCornerShape(12.dp))
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text("No profile items yet", color = ScientificColors.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text(
                    "Upload a CV, paste text, import ORCID, or add items manually above. Every extracted item will show its source for verification.",
                    color = ScientificColors.TextSecondary,
                    fontSize = 10.sp,
                )
            }
        } else {
            visibleCats.forEach { cat ->
                val list = profile.itemsIn(cat)
                if (list.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(ScientificColors.BgCard)
                            .border(0.75.dp, ScientificColors.Border, RoundedCornerShape(14.dp))
                            .padding(11.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                cat.label.uppercase(),
                                color = ScientificColors.Cyan,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp,
                            )
                            Text(
                                "${list.count { it.confirmed }}/${list.size} confirmed",
                                color = ScientificColors.TextMuted,
                                fontSize = 9.sp,
                            )
                        }
                        list.forEach { item ->
                            ProvenanceItemRow(
                                item = item,
                                onToggleConfirm = { onToggleConfirmItem(item.id) },
                                onEdit = { editingItem = item },
                                onDelete = { onDeleteItem(item.id) },
                            )
                        }
                    }
                }
            }
        }

        // Confirm Gate & Delete Entire Profile Actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(
                onClick = onConfirmProfile,
                enabled = profile.items.isNotEmpty(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ScientificColors.Emerald,
                    contentColor = Color(0xFF062018),
                ),
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(10.dp),
            ) {
                Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    if (profile.isConfirmed) "Re-Confirm Profile" else "Confirm Profile for Use",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
            OutlinedButton(
                onClick = { showWipeConfirm = true },
                enabled = profile.items.isNotEmpty() || profile.sources.isNotEmpty(),
                shape = RoundedCornerShape(10.dp),
            ) {
                Icon(Icons.Default.Delete, contentDescription = "Delete profile", tint = ScientificColors.Coral, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Delete All", color = ScientificColors.Coral, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(Modifier.height(84.dp)) // clearance for floating Menu & Live Check buttons
    }

    if (showUrlDialog) {
        var urlInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showUrlDialog = false },
            title = { Text("Fetch Public Website URL", fontSize = 14.sp, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "Enter a public lab page, faculty bio, or personal site. Login walls and blocked sites are reported honestly — never guessed.",
                        fontSize = 10.5.sp,
                        color = ScientificColors.TextSecondary,
                    )
                    OutlinedTextField(
                        value = urlInput,
                        onValueChange = { urlInput = it },
                        label = { Text("https://...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (urlInput.isNotBlank()) onImportUrl(urlInput.trim())
                    showUrlDialog = false
                }) { Text("Fetch") }
            },
            dismissButton = { TextButton(onClick = { showUrlDialog = false }) { Text("Cancel") } },
        )
    }

    if (showOrcidDialog) {
        var orcidInput by remember { mutableStateOf(defaultOrcid) }
        AlertDialog(
            onDismissRequest = { showOrcidDialog = false },
            title = { Text("Import from ORCID iD", fontSize = 14.sp, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "Reads public keywords, country, and works from pub.orcid.org/v3.0 (no API key needed). Every imported item is linked to your ORCID URL.",
                        fontSize = 10.5.sp,
                        color = ScientificColors.TextSecondary,
                    )
                    OutlinedTextField(
                        value = orcidInput,
                        onValueChange = { orcidInput = it },
                        label = { Text("0000-0000-0000-0000") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (orcidInput.isNotBlank()) onImportOrcid(orcidInput.trim())
                    showOrcidDialog = false
                }) { Text("Import") }
            },
            dismissButton = { TextButton(onClick = { showOrcidDialog = false }) { Text("Cancel") } },
        )
    }

    if (showPasteDialog) {
        var label by remember { mutableStateOf("Pasted CV / Bio") }
        var text by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showPasteDialog = false },
            title = { Text("Paste CV / Bio / Project Summary", fontSize = 14.sp, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = label,
                        onValueChange = { label = it },
                        label = { Text("Source label") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = text,
                        onValueChange = { text = it },
                        label = { Text("Paste text here (treated strictly as data)") },
                        minLines = 4,
                        maxLines = 8,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (text.isNotBlank()) onImportText(label.ifBlank { "Pasted Text" }, text)
                    showPasteDialog = false
                }) { Text("Extract") }
            },
            dismissButton = { TextButton(onClick = { showPasteDialog = false }) { Text("Cancel") } },
        )
    }

    if (showManualDialog) {
        var selectedCat by remember { mutableStateOf(ProfileItemCategory.INTEREST) }
        var value by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showManualDialog = false },
            title = { Text("Add Manual Profile Item", fontSize = 14.sp, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        ProfileItemCategory.entries.forEach { cat ->
                            FilterChipPill(cat.shortLabel, selectedCat == cat) { selectedCat = cat }
                        }
                    }
                    OutlinedTextField(
                        value = value,
                        onValueChange = { value = it },
                        label = { Text("Value (e.g. Cryo-EM, NLP, Archival History)") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (value.isNotBlank()) onAddManualItem(selectedCat, value.trim())
                    showManualDialog = false
                }) { Text("Add") }
            },
            dismissButton = { TextButton(onClick = { showManualDialog = false }) { Text("Cancel") } },
        )
    }

    editingItem?.let { item ->
        var updated by remember(item.id) { mutableStateOf(item.value) }
        AlertDialog(
            onDismissRequest = { editingItem = null },
            title = { Text("Edit ${item.category.shortLabel} Item", fontSize = 14.sp, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Source: ${item.sourceKind.label} — ${item.sourceLabel}", fontSize = 9.5.sp, color = ScientificColors.TextMuted)
                    OutlinedTextField(
                        value = updated,
                        onValueChange = { updated = it },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (updated.isNotBlank()) onUpdateItem(item.id, updated.trim())
                    editingItem = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editingItem = null }) { Text("Cancel") } },
        )
    }

    if (showConsentConfirm) {
        AlertDialog(
            onDismissRequest = { showConsentConfirm = false },
            title = { Text("Allow External Model Extraction?", fontSize = 14.sp, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "If you opt in, future phases may send sanitized document excerpts (delimited as untrusted data) to a server-side extraction endpoint with no API keys stored in this app.\n\nNo documents are sent during Phase 1 (local extraction only). You can revoke this consent or delete your profile at any time.",
                    fontSize = 10.5.sp,
                    color = ScientificColors.TextSecondary,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onSetExternalConsent(true)
                    showConsentConfirm = false
                }) { Text("I Consent", color = ScientificColors.Amber) }
            },
            dismissButton = { TextButton(onClick = { showConsentConfirm = false }) { Text("Keep Local Only") } },
        )
    }

    if (showWipeConfirm) {
        AlertDialog(
            onDismissRequest = { showWipeConfirm = false },
            title = { Text("Delete Entire Research Profile?", fontSize = 14.sp, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "This permanently removes all ${profile.items.size} extracted/manual items, ${profile.sources.size} source records, and consent settings for Conferences & Seminars. Your Fellowships and Positions data are NOT affected.",
                    fontSize = 10.5.sp,
                    color = ScientificColors.TextSecondary,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onWipeProfile()
                    showWipeConfirm = false
                }) { Text("Delete Forever", color = ScientificColors.Coral) }
            },
            dismissButton = { TextButton(onClick = { showWipeConfirm = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun PhaseChip(label: String, active: Boolean) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(if (active) ScientificColors.CyanDim else ScientificColors.BgCard)
            .border(0.75.dp, if (active) ScientificColors.Cyan else ScientificColors.Border, RoundedCornerShape(999.dp))
            .padding(horizontal = 10.dp, vertical = 5.dp),
    ) {
        Text(
            label,
            color = if (active) ScientificColors.Cyan else ScientificColors.TextMuted,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun FilterChipPill(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(if (selected) ScientificColors.VioletDim else ScientificColors.BgElevated)
            .border(0.75.dp, if (selected) ScientificColors.Violet else ScientificColors.Border, RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 4.dp),
    ) {
        Text(
            label,
            color = if (selected) ScientificColors.Violet else ScientificColors.TextSecondary,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun ActionTile(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(ScientificColors.BgElevated)
            .border(0.75.dp, tint.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 9.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Icon(icon, contentDescription = title, tint = tint, modifier = Modifier.size(18.dp))
        Text(title, color = ScientificColors.TextPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        Text(subtitle, color = ScientificColors.TextMuted, fontSize = 8.sp, maxLines = 1)
    }
}

@Composable
private fun SourceRecordRow(src: ProfileSourceRecord, onDelete: () -> Unit) {
    val badgeColor = when (src.status) {
        ProfileSourceStatus.PARSED -> ScientificColors.Emerald
        ProfileSourceStatus.PARTIAL -> ScientificColors.Amber
        ProfileSourceStatus.BLOCKED, ProfileSourceStatus.NEEDS_UPLOAD, ProfileSourceStatus.ERROR -> ScientificColors.Coral
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(9.dp))
            .background(ScientificColors.BgElevated)
            .border(0.75.dp, badgeColor.copy(alpha = 0.45f), RoundedCornerShape(9.dp))
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.weight(1f),
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(ScientificColors.BgHeader)
                        .padding(horizontal = 5.dp, vertical = 1.dp),
                ) {
                    Text(src.kind.badge, color = ScientificColors.Cyan, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                }
                Text(src.label, color = ScientificColors.TextPrimary, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            }
            Text(src.status.label, color = badgeColor, fontSize = 8.5.sp, fontWeight = FontWeight.Bold)
            IconButton(onClick = onDelete, modifier = Modifier.size(24.dp)) {
                Icon(Icons.Default.Delete, contentDescription = "Delete source", tint = ScientificColors.Coral, modifier = Modifier.size(14.dp))
            }
        }
        if (src.statusDetail.isNotBlank()) {
            Text(src.statusDetail, color = ScientificColors.TextSecondary, fontSize = 9.sp, lineHeight = 12.sp)
        }
        if (src.instructionWarning.isNotBlank()) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Icon(Icons.Default.Warning, contentDescription = null, tint = ScientificColors.Amber, modifier = Modifier.size(12.dp))
                Text(src.instructionWarning, color = ScientificColors.Amber, fontSize = 8.5.sp, lineHeight = 11.sp)
            }
        }
    }
}

@Composable
private fun ProvenanceItemRow(
    item: ProvenanceItem,
    onToggleConfirm: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(9.dp))
            .background(ScientificColors.BgElevated)
            .border(
                0.75.dp,
                if (item.confirmed) ScientificColors.Emerald.copy(alpha = 0.55f) else ScientificColors.Border,
                RoundedCornerShape(9.dp),
            )
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                item.value,
                color = ScientificColors.TextPrimary,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f).padding(end = 6.dp),
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onToggleConfirm, modifier = Modifier.size(26.dp)) {
                    Icon(
                        Icons.Default.CheckCircle,
                        contentDescription = if (item.confirmed) "Unconfirm" else "Confirm",
                        tint = if (item.confirmed) ScientificColors.Emerald else ScientificColors.TextMuted,
                        modifier = Modifier.size(16.dp),
                    )
                }
                IconButton(onClick = onEdit, modifier = Modifier.size(26.dp)) {
                    Icon(Icons.Default.Edit, contentDescription = "Edit item", tint = ScientificColors.Cyan, modifier = Modifier.size(15.dp))
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(26.dp)) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete item", tint = ScientificColors.Coral, modifier = Modifier.size(15.dp))
                }
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (item.sourceKind == ProfileSourceKind.MANUAL) ScientificColors.VioletDim else ScientificColors.CyanDim)
                    .padding(horizontal = 5.dp, vertical = 1.dp),
            ) {
                Text(
                    item.sourceKind.badge,
                    color = if (item.sourceKind == ProfileSourceKind.MANUAL) ScientificColors.Violet else ScientificColors.Cyan,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
            Text(
                buildString {
                    append(item.sourceLabel)
                    if (item.editedByUser) append(" • edited")
                },
                color = ScientificColors.TextMuted,
                fontSize = 8.5.sp,
                maxLines = 1,
            )
        }
        if (item.excerpt.isNotBlank() && item.excerpt != item.value) {
            HorizontalDivider(color = ScientificColors.Border.copy(alpha = 0.5f), modifier = Modifier.padding(vertical = 2.dp))
            Text(
                "“${item.excerpt}”",
                color = ScientificColors.TextSecondary,
                fontSize = 8.5.sp,
                lineHeight = 11.5.sp,
                maxLines = 2,
            )
        }
    }
}
