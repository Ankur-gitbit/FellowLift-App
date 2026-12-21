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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.ankursingh.postdocfunding.data.ExperienceLevel
import com.ankursingh.postdocfunding.data.UserProfile
import com.ankursingh.postdocfunding.ui.theme.ScientificColors
import com.ankursingh.postdocfunding.util.CvParser

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PersonalizationWizardDialog(
    existingProfile: UserProfile?, // non-null when personalizing active user, null when creating new no-CV user
    onSave: (
        updateExisting: Boolean,
        name: String,
        citizenship: String,
        experienceLevel: ExperienceLevel,
        degreeTarget: DegreeFilter,
        publicationsCount: Int,
        interests: List<String>,
        skills: List<String>,
        preferredRegions: List<String>,
        goals: List<String>,
        customInterestNote: String,
    ) -> Unit,
    onOpenCvUploadInstead: () -> Unit,
    onDismiss: () -> Unit,
) {
    val isUpdating = existingProfile != null
    var step by remember { mutableIntStateOf(0) } // 0..3

    var name by remember { mutableStateOf(existingProfile?.name.orEmpty()) }
    var citizenship by remember { mutableStateOf(existingProfile?.citizenship ?: "India") }
    var experienceLevel by remember { mutableStateOf(existingProfile?.experienceLevel ?: ExperienceLevel.RECENT_PHD_0_2) }
    var degreeTarget by remember { mutableStateOf(existingProfile?.degreeTarget ?: DegreeFilter.POSTDOC) }
    var pubCount by remember { mutableIntStateOf(existingProfile?.publicationsCount ?: 3) }

    var interests by remember { mutableStateOf(existingProfile?.interests?.toSet() ?: emptySet()) }
    var customInterestNote by remember { mutableStateOf(existingProfile?.customInterestNote.orEmpty()) }

    var skills by remember { mutableStateOf(existingProfile?.skills?.toSet() ?: emptySet()) }
    var extraSkillsText by remember { mutableStateOf("") }

    var regions by remember { mutableStateOf(existingProfile?.preferredRegions?.toSet() ?: setOf("Europe", "North America", "Asia-Pacific")) }
    var goals by remember { mutableStateOf(existingProfile?.goals?.toSet() ?: setOf("Top Prestige / PI Track", "Max Savings")) }

    val stepTitles = listOf(
        "1/4 • About You & Experience",
        "2/4 • Specific Research Interests",
        "3/4 • Your Existing Skillsets",
        "4/4 • Regions & Goals",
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
            verticalArrangement = Arrangement.spacedBy(11.dp),
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = ScientificColors.Amber, modifier = Modifier.size(18.dp))
                    Text(
                        if (isUpdating) "Personalize Match" else "60-Sec Skill Guide",
                        color = ScientificColors.TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(7.dp))
                        .background(ScientificColors.CyanDim)
                        .clickable { onOpenCvUploadInstead() }
                        .padding(horizontal = 9.dp, vertical = 5.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Default.UploadFile, contentDescription = null, tint = ScientificColors.Cyan, modifier = Modifier.size(13.dp))
                        Text("Use CV", color = ScientificColors.Cyan, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    }
                }
            }

            // Progress bar
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stepTitles[step], color = ScientificColors.Cyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                LinearProgressIndicator(
                    progress = { (step + 1) / 4f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = ScientificColors.Cyan,
                    trackColor = ScientificColors.Border,
                )
            }

            when (step) {
                0 -> {
                    Text(
                        "Tell us your stage so we only recommend realistic fellowships you qualify for — no CV required.",
                        color = ScientificColors.TextSecondary,
                        fontSize = 11.sp,
                    )
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Your Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = citizenship,
                        onValueChange = { citizenship = it },
                        label = { Text("Citizenship / Home Country") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    WizardLabel("Current Career Stage")
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        ExperienceLevel.entries.forEach { lv ->
                            val sel = experienceLevel == lv
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (sel) ScientificColors.CyanDim else ScientificColors.BgCard)
                                    .border(1.dp, if (sel) ScientificColors.Cyan else ScientificColors.Border, RoundedCornerShape(8.dp))
                                    .clickable {
                                        experienceLevel = lv
                                        degreeTarget = when (lv) {
                                            ExperienceLevel.UNDERGRAD_MSC -> DegreeFilter.PHD
                                            ExperienceLevel.PHD_STUDENT -> DegreeFilter.ALL
                                            else -> DegreeFilter.POSTDOC
                                        }
                                    }
                                    .padding(horizontal = 11.dp, vertical = 9.dp),
                            ) {
                                Text(
                                    lv.label,
                                    color = if (sel) ScientificColors.Cyan else ScientificColors.TextPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                                )
                            }
                        }
                    }

                    WizardLabel("Publications / Preprints (helps gauge flagship fit)")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(0 to "0", 1 to "1–2", 4 to "3–5", 8 to "6–12", 13 to "13+").forEach { (num, lbl) ->
                            FilterChip(
                                selected = pubCount == num || (num == 1 && pubCount in 1..2) || (num == 4 && pubCount in 3..5) || (num == 8 && pubCount in 6..12) || (num == 13 && pubCount >= 13),
                                onClick = { pubCount = num },
                                label = { Text(lbl, fontSize = 10.5.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ScientificColors.EmeraldDim,
                                    selectedLabelColor = ScientificColors.Emerald,
                                ),
                            )
                        }
                    }
                }

                1 -> {
                    Text(
                        "Pick all research areas that excite you. We'll prioritize funding ecosystems and fellowships strong in these domains.",
                        color = ScientificColors.TextSecondary,
                        fontSize = 11.sp,
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        CvParser.DOMAIN_ONTOLOGY.keys.forEach { dom ->
                            val sel = dom in interests
                            FilterChip(
                                selected = sel,
                                onClick = { interests = if (sel) interests - dom else interests + dom },
                                label = { Text(dom, fontSize = 10.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ScientificColors.CyanDim,
                                    selectedLabelColor = ScientificColors.Cyan,
                                ),
                            )
                        }
                    }
                    OutlinedTextField(
                        value = customInterestNote,
                        onValueChange = { customInterestNote = it },
                        label = { Text("Specific topic / dream project (optional)", fontSize = 10.5.sp) },
                        placeholder = { Text("e.g., vascularized tumor organoids, AI protein design…", fontSize = 10.5.sp) },
                        minLines = 2,
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                2 -> {
                    Text(
                        "Select your hands-on techniques & tools. The app boosts programs & labs that directly value your existing skillsets.",
                        color = ScientificColors.TextSecondary,
                        fontSize = 11.sp,
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        CvParser.SKILL_OPTIONS.forEach { sk ->
                            val sel = sk in skills
                            FilterChip(
                                selected = sel,
                                onClick = { skills = if (sel) skills - sk else skills + sk },
                                label = { Text(sk, fontSize = 10.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ScientificColors.VioletDim,
                                    selectedLabelColor = ScientificColors.Violet,
                                ),
                            )
                        }
                    }
                    OutlinedTextField(
                        value = extraSkillsText,
                        onValueChange = { extraSkillsText = it },
                        label = { Text("Other skills (comma-separated, opt.)", fontSize = 10.5.sp) },
                        placeholder = { Text("e.g., patch clamp, NMR, MATLAB, Blender", fontSize = 10.5.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                3 -> {
                    Text(
                        "Finally, tell us where you'd love to move and what matters most so our recommendations match your life goals.",
                        color = ScientificColors.TextSecondary,
                        fontSize = 11.sp,
                    )
                    WizardLabel("Target Opportunities")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        DegreeFilter.entries.forEach { df ->
                            FilterChip(
                                selected = degreeTarget == df,
                                onClick = { degreeTarget = df },
                                label = { Text(df.label, fontSize = 10.5.sp) },
                            )
                        }
                    }

                    WizardLabel("Preferred Regions")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        CvParser.REGION_OPTIONS.forEach { reg ->
                            val sel = reg in regions
                            FilterChip(
                                selected = sel,
                                onClick = { regions = if (sel) regions - reg else regions + reg },
                                label = { Text(reg, fontSize = 10.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ScientificColors.SkyDim,
                                    selectedLabelColor = ScientificColors.Sky,
                                ),
                            )
                        }
                    }

                    WizardLabel("What Matters Most?")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        CvParser.GOAL_OPTIONS.forEach { g ->
                            val sel = g in goals
                            FilterChip(
                                selected = sel,
                                onClick = { goals = if (sel) goals - g else goals + g },
                                label = { Text(g, fontSize = 10.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ScientificColors.AmberDim,
                                    selectedLabelColor = ScientificColors.Amber,
                                ),
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(4.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { if (step > 0) step-- else onDismiss() },
                    modifier = Modifier.weight(1f),
                ) {
                    Text(if (step > 0) "← Back" else "Cancel")
                }
                Button(
                    onClick = {
                        if (step < 3) {
                            step++
                        } else {
                            val extra = extraSkillsText.split(",").map { it.trim() }.filter { it.isNotBlank() }
                            onSave(
                                isUpdating,
                                name.ifBlank { existingProfile?.name ?: "Researcher" },
                                citizenship,
                                experienceLevel,
                                degreeTarget,
                                pubCount,
                                interests.toList(),
                                (skills + extra).distinct(),
                                regions.toList(),
                                goals.toList(),
                                customInterestNote.trim(),
                            )
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (step == 3) ScientificColors.Emerald else ScientificColors.Cyan,
                        contentColor = ScientificColors.BgObsidian,
                    ),
                    modifier = Modifier.weight(1f),
                ) {
                    Text(if (step == 3) "✨ Match Me!" else "Next →", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun WizardLabel(text: String) {
    Text(
        text = text.uppercase(),
        color = ScientificColors.Amber,
        fontSize = 9.5.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.7.sp,
    )
}
