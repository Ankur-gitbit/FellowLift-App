package com.ankursingh.postdocfunding.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Link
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.ankursingh.postdocfunding.data.Country
import com.ankursingh.postdocfunding.ui.theme.ScientificColors
import com.ankursingh.postdocfunding.util.CvParser
import com.ankursingh.postdocfunding.util.ExtractedFellowshipDraft

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UploadSourceDialog(
    countries: List<Country>,
    initialDraft: ExtractedFellowshipDraft?,
    isFetchingUrl: Boolean,
    onFetchUrl: (String, (ExtractedFellowshipDraft, String?) -> Unit) -> Unit,
    onPickFile: (Uri, (ExtractedFellowshipDraft) -> Unit) -> Unit,
    onSave: (ExtractedFellowshipDraft) -> Unit,
    onDismiss: () -> Unit,
) {
    var urlInput by remember(initialDraft) { mutableStateOf(initialDraft?.url.orEmpty()) }
    var pasteText by remember { mutableStateOf("") }
    var fetchMsg by remember { mutableStateOf<String?>(null) }

    var name by remember(initialDraft) { mutableStateOf(initialDraft?.name.orEmpty()) }
    var funder by remember(initialDraft) { mutableStateOf(initialDraft?.funder.orEmpty()) }
    var countryCode by remember(initialDraft) { mutableStateOf(initialDraft?.countryCode ?: "DEU") }
    var degreeLevel by remember(initialDraft) { mutableStateOf(initialDraft?.degreeLevel ?: "Postdoc") }
    var grossText by remember(initialDraft) { mutableStateOf(initialDraft?.grossAnnualLocal?.toLong()?.toString() ?: "60000") }
    var deadlineText by remember(initialDraft) { mutableStateOf(initialDraft?.deadlineDate.orEmpty()) }
    var durationText by remember(initialDraft) { mutableStateOf(initialDraft?.durationMonths?.toString() ?: "24") }
    var domains by remember(initialDraft) { mutableStateOf(initialDraft?.domains?.toSet() ?: setOf("Cell Biology")) }
    var notes by remember(initialDraft) { mutableStateOf(initialDraft?.notes.orEmpty()) }
    var sourceOrigin by remember(initialDraft) { mutableStateOf(initialDraft?.sourceOrigin ?: "Manual Upload") }

    fun applyDraft(d: ExtractedFellowshipDraft) {
        if (d.name.isNotBlank()) name = d.name
        if (d.funder.isNotBlank()) funder = d.funder
        countryCode = d.countryCode
        degreeLevel = d.degreeLevel
        grossText = d.grossAnnualLocal.toLong().toString()
        deadlineText = d.deadlineDate.orEmpty()
        durationText = d.durationMonths.toString()
        domains = d.domains.toSet()
        if (d.url.isNotBlank()) urlInput = d.url
        notes = d.notes
        sourceOrigin = d.sourceOrigin
    }

    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            onPickFile(uri) { d ->
                applyDraft(d)
                fetchMsg = "Parsed ${d.sourceOrigin}! Review & tweak fields below before saving."
            }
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
            verticalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            Text(
                "Upload Fellowship / Funding Source",
                color = ScientificColors.TextPrimary,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                "Can't scan a site (login wall, LinkedIn post, X thread, PDF flyer, email)? Supply a link, document (.pdf/.docx/.txt), or pasted text — we auto-extract stipend, deadline & country.",
                color = ScientificColors.TextSecondary,
                fontSize = 10.5.sp,
            )

            // 1. Source Link
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = urlInput,
                    onValueChange = { urlInput = it },
                    label = { Text("Fellowship / Call URL", fontSize = 11.sp) },
                    leadingIcon = { Icon(Icons.Default.Link, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                Button(
                    onClick = {
                        if (urlInput.isNotBlank()) {
                            onFetchUrl(urlInput.trim()) { d, msg ->
                                applyDraft(d)
                                fetchMsg = msg ?: "Fetched link metadata! Review fields below."
                            }
                        }
                    },
                    enabled = !isFetchingUrl && urlInput.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = ScientificColors.Cyan, contentColor = ScientificColors.BgObsidian),
                ) {
                    if (isFetchingUrl) CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                    else Text("Fetch", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }

            // 2. Upload PDF / DOCX / TXT
            OutlinedButton(
                onClick = {
                    filePicker.launch(
                        arrayOf(
                            "application/pdf",
                            "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                            "text/plain",
                            "*/*",
                        ),
                    )
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Default.UploadFile, contentDescription = null, tint = ScientificColors.Amber, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Upload Call PDF / DOCX / TXT / Flyer", color = ScientificColors.Amber, fontSize = 11.5.sp)
            }

            // 3. Paste raw announcement text
            OutlinedTextField(
                value = pasteText,
                onValueChange = { pasteText = it },
                label = { Text("Or paste LinkedIn / X / email announcement", fontSize = 10.5.sp) },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2,
                maxLines = 3,
            )
            if (pasteText.isNotBlank()) {
                OutlinedButton(
                    onClick = {
                        val d = CvParser.extractFellowshipFromSource(pasteText, urlInput, "Pasted Post / Text")
                        applyDraft(d)
                        fetchMsg = "Extracted details from pasted text!"
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Auto-Extract from Pasted Text", fontSize = 11.sp)
                }
            }

            if (fetchMsg != null) {
                Text(fetchMsg!!, color = ScientificColors.Amber, fontSize = 10.5.sp)
            }

            HorizontalDivider(color = ScientificColors.Border)
            Text("REVIEW & EDIT BEFORE SAVING", color = ScientificColors.Cyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)

            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Program / Fellowship Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = funder, onValueChange = { funder = it }, label = { Text("Funder / Host Institution") }, singleLine = true, modifier = Modifier.fillMaxWidth())

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = degreeLevel == "Postdoc",
                    onClick = { degreeLevel = "Postdoc" },
                    label = { Text("Postdoc", fontSize = 10.5.sp) },
                )
                FilterChip(
                    selected = degreeLevel == "PhD",
                    onClick = { degreeLevel = "PhD" },
                    label = { Text("PhD", fontSize = 10.5.sp) },
                )
            }

            Text("Host Country (auto-sets currency, tax est. & PPP)", color = ScientificColors.TextSecondary, fontSize = 10.sp)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                countries.forEach { c ->
                    FilterChip(
                        selected = countryCode == c.code,
                        onClick = { countryCode = c.code },
                        label = { Text("${c.flag} ${c.code}", fontSize = 9.5.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ScientificColors.CyanDim,
                            selectedLabelColor = ScientificColors.Cyan,
                        ),
                    )
                }
            }

            val curSym = countries.find { it.code == countryCode }?.currency ?: "EUR"
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = grossText,
                    onValueChange = { grossText = it },
                    label = { Text("Gross/yr ($curSym)", fontSize = 10.5.sp) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = durationText,
                    onValueChange = { durationText = it },
                    label = { Text("Months", fontSize = 10.5.sp) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(0.7f),
                )
            }
            OutlinedTextField(
                value = deadlineText,
                onValueChange = { deadlineText = it },
                label = { Text("Deadline (YYYY-MM-DD, blank = Rolling)", fontSize = 10.5.sp) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notes / Source Summary", fontSize = 10.5.sp) },
                minLines = 2,
                maxLines = 3,
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(Modifier.height(4.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        onSave(
                            ExtractedFellowshipDraft(
                                name = name,
                                funder = funder,
                                countryCode = countryCode,
                                degreeLevel = degreeLevel,
                                grossAnnualLocal = grossText.toDoubleOrNull() ?: 60000.0,
                                deadlineDate = deadlineText.trim().takeIf { it.matches(Regex("\\d{4}-\\d{2}-\\d{2}")) },
                                durationMonths = durationText.toIntOrNull() ?: 24,
                                domains = domains.toList(),
                                url = urlInput.trim(),
                                notes = notes.trim(),
                                sourceOrigin = sourceOrigin,
                            ),
                        )
                    },
                    enabled = name.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = ScientificColors.Emerald, contentColor = ScientificColors.BgObsidian),
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Save to App", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
