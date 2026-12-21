package com.ankursingh.postdocfunding.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.UploadFile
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.ankursingh.postdocfunding.data.DegreeFilter
import com.ankursingh.postdocfunding.data.ProfileAuthConfig
import com.ankursingh.postdocfunding.data.UserProfile
import com.ankursingh.postdocfunding.ui.theme.ScientificColors
import com.ankursingh.postdocfunding.util.CvParser
import com.ankursingh.postdocfunding.util.ParsedCvResult

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfilesCvDialog(
    profiles: List<UserProfile>,
    activeProfile: UserProfile,
    authConfigs: Map<String, ProfileAuthConfig>,
    lastParsedCv: ParsedCvResult?,
    onSwitchProfile: (String) -> Unit,
    onDeleteProfile: (String) -> Unit,
    onOpenSecurity: () -> Unit,
    onPickCvFile: (Uri, (ParsedCvResult) -> Unit) -> Unit,
    onApplyCvToActive: (ParsedCvResult) -> Unit,
    onOpenWizard: (forNewUser: Boolean) -> Unit,
    onCreateProfile: (
        name: String,
        email: String,
        degreeTarget: DegreeFilter,
        citizenship: String,
        interests: List<String>,
        keywords: List<String>,
        cvFileName: String,
        cvSnippet: String,
    ) -> Unit,
    onDismiss: () -> Unit,
) {
    var modeCreate by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }
    var newEmail by remember { mutableStateOf("") }
    var newCitizenship by remember { mutableStateOf("India") }
    var newDegree by remember { mutableStateOf(DegreeFilter.ALL) }
    var pastedCv by remember { mutableStateOf("") }
    var selectedDomains by remember { mutableStateOf<Set<String>>(emptySet()) }
    var detectedKeywords by remember { mutableStateOf<List<String>>(emptyList()) }
    var uploadedFileName by remember { mutableStateOf("") }
    var parseWarning by remember { mutableStateOf<String?>(null) }

    val cvPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            onPickCvFile(uri) { res ->
                if (modeCreate) {
                    if (newName.isBlank() && !res.detectedName.isNullOrBlank()) newName = res.detectedName
                    if (newEmail.isBlank() && !res.detectedEmail.isNullOrBlank()) newEmail = res.detectedEmail
                    newDegree = res.detectedDegreeTarget
                    selectedDomains = res.detectedDomains.toSet()
                    detectedKeywords = res.detectedKeywords
                    uploadedFileName = res.fileName
                    pastedCv = res.rawText.take(400)
                    parseWarning = res.extractionWarning
                } else {
                    onApplyCvToActive(res)
                    parseWarning = res.extractionWarning
                }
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
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                "User Profiles & CV / Resume Scanner",
                color = ScientificColors.TextPrimary,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                "Each user retains their own saved fellowships, notes, stage tracker, FX settings, uploaded sources & dynamic CV-matched Fit %.",
                color = ScientificColors.TextSecondary,
                fontSize = 11.sp,
            )

            OutlinedButton(
                onClick = { onOpenWizard(true) },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("✨ No CV Ready? Take the 60-Second Skill & Interest Guide!", color = ScientificColors.Amber, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
            OutlinedButton(
                onClick = onOpenSecurity,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("🔒 Biometric Login & Multi-User Security", color = ScientificColors.Emerald, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(
                    selected = !modeCreate,
                    onClick = { modeCreate = false },
                    label = { Text("Saved Users (${profiles.size})", fontSize = 11.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ScientificColors.CyanDim,
                        selectedLabelColor = ScientificColors.Cyan,
                    ),
                )
                FilterChip(
                    selected = modeCreate,
                    onClick = { modeCreate = true },
                    label = { Text("+ New User via CV", fontSize = 11.sp) },
                    leadingIcon = { Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(14.dp)) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ScientificColors.EmeraldDim,
                        selectedLabelColor = ScientificColors.Emerald,
                    ),
                )
            }

            if (!modeCreate) {
                profiles.forEach { p ->
                    val isActive = p.id == activeProfile.id
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isActive) ScientificColors.CyanDim.copy(alpha = 0.45f) else ScientificColors.BgCard)
                            .border(1.dp, if (isActive) ScientificColors.Cyan else ScientificColors.Border, RoundedCornerShape(10.dp))
                            .clickable { onSwitchProfile(p.id) }
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                                if (isActive) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = "Active", tint = ScientificColors.Cyan, modifier = Modifier.size(16.dp))
                                }
                                Column {
                                    val isProt = authConfigs[p.id]?.isProtected == true
                                    Text("${if (isProt) "🔒 " else ""}${p.name}", color = ScientificColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    Text("${p.degreeTarget.label} • ${p.citizenship}${if (p.email.isNotBlank()) " • ${p.email}" else ""}", color = ScientificColors.TextSecondary, fontSize = 10.sp)
                                }
                            }
                            if (!p.isDefault) {
                                IconButton(onClick = { onDeleteProfile(p.id) }, modifier = Modifier.size(28.dp)) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete profile", tint = ScientificColors.Coral, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                        if (p.interests.isNotEmpty()) {
                            Text("Domains: ${p.interests.take(5).joinToString(", ")}", color = ScientificColors.Cyan, fontSize = 10.sp)
                        }
                        if (p.cvFileName.isNotBlank()) {
                            Text("CV: ${p.cvFileName}", color = ScientificColors.TextMuted, fontSize = 9.5.sp)
                        }
                    }
                }

                HorizontalDivider(color = ScientificColors.Border)
                Text("UPDATE ACTIVE USER'S CV (${activeProfile.name})", color = ScientificColors.Amber, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                OutlinedButton(
                    onClick = {
                        cvPicker.launch(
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
                    Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Upload New CV / Resume (.pdf / .docx / .txt)", fontSize = 11.5.sp)
                }

                if (parseWarning != null) {
                    Text(parseWarning!!, color = ScientificColors.Amber, fontSize = 10.5.sp)
                }
                if (lastParsedCv != null) {
                    Text(
                        "Last scan: ${lastParsedCv.fileName} → ${lastParsedCv.detectedDomains.joinToString(", ").ifBlank { "General STEM" }}",
                        color = ScientificColors.Emerald,
                        fontSize = 10.5.sp,
                    )
                }

                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = ScientificColors.Cyan, contentColor = ScientificColors.BgObsidian),
                ) {
                    Text("Done", fontWeight = FontWeight.Bold)
                }
            } else {
                // Create New User via CV / Resume Upload or Paste
                OutlinedButton(
                    onClick = {
                        cvPicker.launch(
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
                    Icon(Icons.Default.UploadFile, contentDescription = null, tint = ScientificColors.Cyan, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        if (uploadedFileName.isBlank()) "Upload CV / Resume to Auto-Scan" else "Loaded: $uploadedFileName",
                        color = ScientificColors.Cyan,
                        fontSize = 11.5.sp,
                    )
                }
                if (parseWarning != null) {
                    Text(parseWarning!!, color = ScientificColors.Amber, fontSize = 10.5.sp)
                }

                OutlinedTextField(
                    value = pastedCv,
                    onValueChange = { pastedCv = it },
                    label = { Text("Or paste CV / research abstract text here", fontSize = 11.sp) },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                    maxLines = 4,
                )
                OutlinedButton(
                    onClick = {
                        if (pastedCv.isNotBlank()) {
                            val res = CvParser.parseCvText("pasted_cv.txt", pastedCv)
                            if (newName.isBlank() && !res.detectedName.isNullOrBlank()) newName = res.detectedName
                            if (newEmail.isBlank() && !res.detectedEmail.isNullOrBlank()) newEmail = res.detectedEmail
                            newDegree = res.detectedDegreeTarget
                            selectedDomains = res.detectedDomains.toSet()
                            detectedKeywords = res.detectedKeywords
                            uploadedFileName = "pasted_cv.txt"
                            parseWarning = res.extractionWarning
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Scan Pasted Text for Domains & Keywords", fontSize = 11.sp)
                }

                OutlinedTextField(value = newName, onValueChange = { newName = it }, label = { Text("Full Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = newEmail, onValueChange = { newEmail = it }, label = { Text("Email (opt.)") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = newCitizenship, onValueChange = { newCitizenship = it }, label = { Text("Citizenship") }, singleLine = true, modifier = Modifier.weight(1f))
                }

                Text("TARGET CAREER TRACK", color = ScientificColors.Cyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    DegreeFilter.entries.forEach { df ->
                        FilterChip(
                            selected = newDegree == df,
                            onClick = { newDegree = df },
                            label = { Text(df.label, fontSize = 10.5.sp) },
                        )
                    }
                }

                Text("RESEARCH DOMAINS (auto-detected or tap to customize)", color = ScientificColors.Cyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    CvParser.DOMAIN_ONTOLOGY.keys.forEach { dom ->
                        val sel = dom in selectedDomains
                        FilterChip(
                            selected = sel,
                            onClick = { selectedDomains = if (sel) selectedDomains - dom else selectedDomains + dom },
                            label = { Text(dom, fontSize = 9.5.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ScientificColors.EmeraldDim,
                                selectedLabelColor = ScientificColors.Emerald,
                            ),
                        )
                    }
                }

                Spacer(Modifier.height(4.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { modeCreate = false }, modifier = Modifier.weight(1f)) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = {
                            onCreateProfile(
                                newName,
                                newEmail,
                                newDegree,
                                newCitizenship,
                                selectedDomains.toList(),
                                detectedKeywords.ifEmpty { selectedDomains.map { it.lowercase() } },
                                uploadedFileName,
                                pastedCv,
                            )
                        },
                        enabled = newName.isNotBlank() || selectedDomains.isNotEmpty(),
                        colors = ButtonDefaults.buttonColors(containerColor = ScientificColors.Emerald, contentColor = ScientificColors.BgObsidian),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Save & Score", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
