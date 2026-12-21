package com.ankursingh.postdocfunding.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.Image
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.ankursingh.postdocfunding.ui.theme.ScientificColors
import com.ankursingh.postdocfunding.util.ImportedPositionDraft
import com.ankursingh.postdocfunding.util.PositionImportResult
import com.ankursingh.postdocfunding.util.PositionSourceImporter

@Composable
fun ImportPositionsDialog(
    isImporting: Boolean,
    lastResult: PositionImportResult?,
    onImportUri: (Uri) -> Unit,
    onImportGoogleSheetUrl: (String) -> Unit,
    onImportWebUrl: (String) -> Unit,
    onImportText: (String) -> Unit,
    onCommitDrafts: (List<ImportedPositionDraft>) -> Unit,
    onClearResult: () -> Unit,
    onDismiss: () -> Unit,
) {
    var mode by remember { mutableStateOf("File / Excel") } // "File / Excel" | "Google Sheet" | "Text / TSV" | "Web URL" | "Image"
    var urlInput by remember { mutableStateOf("") }
    var textInput by remember { mutableStateOf("") }
    var editedTitle by remember(lastResult) { mutableStateOf(lastResult?.drafts?.firstOrNull()?.positionTitle.orEmpty()) }
    var editedInst by remember(lastResult) { mutableStateOf(lastResult?.drafts?.firstOrNull()?.institution.orEmpty()) }
    var editedPi by remember(lastResult) { mutableStateOf(lastResult?.drafts?.firstOrNull()?.piOrLab.orEmpty()) }
    var editedCountry by remember(lastResult) { mutableStateOf(lastResult?.drafts?.firstOrNull()?.country.orEmpty()) }
    var editedDeadline by remember(lastResult) { mutableStateOf(lastResult?.drafts?.firstOrNull()?.applicationDeadline.orEmpty()) }

    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onImportUri(uri)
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
            Text("📥 Import Positions (Any Source)", color = ScientificColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Text(
                "Populate your A–R Positions Tracker from Excel (.xlsx), Google Sheets URL, CSV/TSV, PDF/DOCX, pasted text, web links, or screenshots. Auto-fills all 18/18 columns!",
                color = ScientificColors.TextSecondary,
                fontSize = 10.sp,
            )

            // Source Mode Chips
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                listOf("File / Excel", "Google Sheet", "Text / TSV", "Web URL", "Image").forEach { m ->
                    FilterChip(
                        selected = mode == m,
                        onClick = { mode = m; onClearResult() },
                        label = { Text(m, fontSize = 9.5.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ScientificColors.VioletDim,
                            selectedLabelColor = ScientificColors.Violet,
                        ),
                    )
                }
            }

            when (mode) {
                "File / Excel" -> {
                    Text(
                        "Supports Excel (.xlsx), CSV, TSV, PDF, DOCX, TXT, MD & HTML. Headers are matched flexibly — works with your own custom spreadsheets OR exact Sheet1!A2:R exports!",
                        color = ScientificColors.TextMuted,
                        fontSize = 9.5.sp,
                    )
                    Button(
                        onClick = {
                            filePicker.launch(
                                arrayOf(
                                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                                    "text/csv",
                                    "text/tab-separated-values",
                                    "application/pdf",
                                    "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                                    "text/plain",
                                    "*/*",
                                ),
                            )
                        },
                        enabled = !isImporting,
                        colors = ButtonDefaults.buttonColors(containerColor = ScientificColors.Cyan, contentColor = ScientificColors.BgObsidian),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Pick Excel / CSV / TSV / PDF / DOCX", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
                "Google Sheet" -> {
                    Text(
                        "Paste any Google Sheets link (shared as 'Anyone with link can view'). Auto-converts to CSV export and parses every row into A–R!",
                        color = ScientificColors.TextMuted,
                        fontSize = 9.5.sp,
                    )
                    OutlinedTextField(
                        value = urlInput,
                        onValueChange = { urlInput = it },
                        label = { Text("Google Sheets URL", fontSize = 10.sp) },
                        placeholder = { Text("https://docs.google.com/spreadsheets/d/…/edit", fontSize = 9.5.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Button(
                        onClick = { if (urlInput.isNotBlank()) onImportGoogleSheetUrl(urlInput.trim()) },
                        enabled = !isImporting && urlInput.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = ScientificColors.Emerald, contentColor = ScientificColors.BgObsidian),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Fetch & Parse Google Sheet", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
                "Text / TSV" -> {
                    Text(
                        "Paste a job ad, email, LinkedIn/X post, OR copy-pasted rows straight from Excel / Google Sheets (TSV or CSV auto-detected!).",
                        color = ScientificColors.TextMuted,
                        fontSize = 9.5.sp,
                    )
                    OutlinedTextField(
                        value = textInput,
                        onValueChange = { textInput = it },
                        label = { Text("Paste text, TSV rows, or CSV rows", fontSize = 10.sp) },
                        minLines = 3,
                        maxLines = 6,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Button(
                        onClick = { if (textInput.isNotBlank()) onImportText(textInput) },
                        enabled = !isImporting && textInput.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = ScientificColors.Cyan, contentColor = ScientificColors.BgObsidian),
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Parse Pasted Data", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                }
                "Web URL" -> {
                    Text(
                        "Paste any career portal, university lab page, or Nature/EURAXESS job URL (also supports Google Sheets URLs!).",
                        color = ScientificColors.TextMuted,
                        fontSize = 9.5.sp,
                    )
                    OutlinedTextField(
                        value = urlInput,
                        onValueChange = { urlInput = it },
                        label = { Text("Listing URL (https://…)", fontSize = 10.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Button(
                        onClick = { if (urlInput.isNotBlank()) onImportWebUrl(urlInput.trim()) },
                        enabled = !isImporting && urlInput.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = ScientificColors.Sky, contentColor = ScientificColors.BgObsidian),
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Fetch Listing & Extract", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                }
                "Image" -> {
                    Text(
                        "Upload a screenshot/photo of a job flyer, email, or LinkedIn/X post. It is stored offline with a preview so you can verify & add it cleanly (plus paste text from Google Lens / Live Text if desired!).",
                        color = ScientificColors.TextMuted,
                        fontSize = 9.5.sp,
                    )
                    Button(
                        onClick = { filePicker.launch(arrayOf("image/*")) },
                        enabled = !isImporting,
                        colors = ButtonDefaults.buttonColors(containerColor = ScientificColors.Amber, contentColor = ScientificColors.BgObsidian),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Pick Screenshot / Flyer Image", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (isImporting) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = ScientificColors.Cyan)
                    Text("Reading & parsing source…", color = ScientificColors.Cyan, fontSize = 11.sp)
                }
            }

            // Parsed Preview Section
            if (lastResult != null) {
                HorizontalDivider(color = ScientificColors.Border)
                Text("PREVIEW • ${lastResult.sourceLabel}", color = ScientificColors.Emerald, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                if (!lastResult.warning.isNullOrBlank()) {
                    Text(lastResult.warning, color = ScientificColors.Amber, fontSize = 9.5.sp)
                }

                // Image thumbnail preview when importing a screenshot
                lastResult.previewImagePath?.let { path ->
                    val bmp = remember(path) { PositionSourceImporter.decodeThumbnail(path) }
                    if (bmp != null) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Uploaded screenshot preview",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(140.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .border(1.dp, ScientificColors.BorderBright, RoundedCornerShape(8.dp)),
                        )
                    }
                }

                if (lastResult.drafts.size == 1) {
                    val d = lastResult.drafts.first()
                    OutlinedTextField(value = editedTitle, onValueChange = { editedTitle = it }, label = { Text("Position Title (Col B)", fontSize = 9.5.sp) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = editedInst, onValueChange = { editedInst = it }, label = { Text("Institution (Col C)", fontSize = 9.5.sp) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(value = editedPi, onValueChange = { editedPi = it }, label = { Text("PI / Lab", fontSize = 9.5.sp) }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = editedCountry, onValueChange = { editedCountry = it }, label = { Text("Country", fontSize = 9.5.sp) }, singleLine = true, modifier = Modifier.weight(0.9f))
                    }
                    OutlinedTextField(value = editedDeadline, onValueChange = { editedDeadline = it }, label = { Text("Deadline (Col N)", fontSize = 9.5.sp) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = {
                            onCommitDrafts(
                                listOf(
                                    d.copy(
                                        positionTitle = editedTitle.ifBlank { d.positionTitle },
                                        institution = editedInst.ifBlank { d.institution },
                                        piOrLab = editedPi.ifBlank { d.piOrLab },
                                        country = editedCountry.ifBlank { d.country },
                                        applicationDeadline = editedDeadline.ifBlank { d.applicationDeadline },
                                    ),
                                ),
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ScientificColors.Emerald, contentColor = ScientificColors.BgObsidian),
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Add 1 Complete A–R Entry", fontWeight = FontWeight.Bold) }
                } else if (lastResult.drafts.size > 1) {
                    Text(
                        "Found ${lastResult.drafts.size} rows ready to import (all 18 columns A–R auto-completed):",
                        color = ScientificColors.TextSecondary,
                        fontSize = 10.sp,
                    )
                    lastResult.drafts.take(6).forEachIndexed { idx, d ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(7.dp))
                                .background(ScientificColors.BgCard)
                                .padding(horizontal = 8.dp, vertical = 5.dp),
                        ) {
                            Column {
                                Text("${idx + 1}. [${d.level}] ${d.positionTitle}", color = ScientificColors.TextPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${d.piOrLab} • ${d.institution} • ${d.country} • ${d.currency} ${d.grossAnnualLocal.toInt()}/yr", color = ScientificColors.Cyan, fontSize = 8.5.sp, fontFamily = FontFamily.Monospace, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                    if (lastResult.drafts.size > 6) {
                        Text("… and ${lastResult.drafts.size - 6} more rows", color = ScientificColors.TextMuted, fontSize = 9.5.sp)
                    }
                    Button(
                        onClick = { onCommitDrafts(lastResult.drafts) },
                        colors = ButtonDefaults.buttonColors(containerColor = ScientificColors.Emerald, contentColor = ScientificColors.BgObsidian),
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Import All ${lastResult.drafts.size} A–R Entries", fontWeight = FontWeight.Bold) }
                }
            }

            Spacer(Modifier.height(2.dp))
            OutlinedButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) { Text("Close") }
        }
    }
}
