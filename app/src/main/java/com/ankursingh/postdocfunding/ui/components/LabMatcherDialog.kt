package com.ankursingh.postdocfunding.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Science
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.ankursingh.postdocfunding.data.Country
import com.ankursingh.postdocfunding.data.LabsRepository
import com.ankursingh.postdocfunding.data.ResearchLab
import com.ankursingh.postdocfunding.data.UserProfile
import com.ankursingh.postdocfunding.ui.theme.ScientificColors
import com.ankursingh.postdocfunding.util.LabLinks

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LabMatcherDialog(
    labs: List<ResearchLab>,
    countries: List<Country>,
    profile: UserProfile,
    initialCountryCode: String = "ALL",
    contextProgramName: String? = null,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var countryFilter by remember(initialCountryCode) { mutableStateOf(initialCountryCode) }
    var openOnly by remember { mutableStateOf(false) }
    var domainFilter by remember { mutableStateOf("All") }
    var sortBy by remember { mutableStateOf("Match %") }
    var query by remember { mutableStateOf("") }

    val countryMap = remember(countries) { countries.associateBy { it.code } }
    val allDomains = remember(labs) { labs.flatMap { it.domains }.distinct().sorted() }
    val matched = remember(labs, profile, countryFilter, openOnly, domainFilter, sortBy, query) {
        val base = LabsRepository.matchLabs(labs, profile, countryFilter, openOnly, query)
        val domFiltered = if (domainFilter == "All") base else base.filter { mr -> domainFilter in mr.lab.domains }
        when (sortBy) {
            "Open First" -> domFiltered.sortedWith(compareBy({ !it.lab.openStatus.contains("Open", ignoreCase = true) }, { -it.score }))
            "Country" -> domFiltered.sortedBy { it.lab.countryCode }
            "PI Name" -> domFiltered.sortedBy { it.lab.piName }
            else -> domFiltered.sortedByDescending { it.score }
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
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Default.Science, contentDescription = null, tint = ScientificColors.Cyan, modifier = Modifier.size(19.dp))
                Column {
                    Text("Ideal Matching Labs Explorer", color = ScientificColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Text(
                        if (!contextProgramName.isNullOrBlank()) "For $contextProgramName • Scored vs ${profile.name}"
                        else "40 curated global labs • Scored vs ${profile.name}'s skills & interests",
                        color = ScientificColors.Cyan,
                        fontSize = 10.sp,
                    )
                }
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search PI, institute, BioAFM, organoids…", fontSize = 11.5.sp) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                FilterChip(
                    selected = openOnly,
                    onClick = { openOnly = !openOnly },
                    label = { Text("Open Positions Only", fontSize = 10.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ScientificColors.EmeraldDim,
                        selectedLabelColor = ScientificColors.Emerald,
                    ),
                )
                FilterChip(
                    selected = countryFilter == "ALL",
                    onClick = { countryFilter = "ALL" },
                    label = { Text("All", fontSize = 10.sp) },
                )
                countries.filter { c -> labs.any { it.countryCode == c.code } }.forEach { c ->
                    FilterChip(
                        selected = countryFilter == c.code,
                        onClick = { countryFilter = c.code },
                        label = { Text("${c.flag} ${c.code}", fontSize = 9.5.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ScientificColors.CyanDim,
                            selectedLabelColor = ScientificColors.Cyan,
                        ),
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Sort:", color = ScientificColors.TextMuted, fontSize = 9.5.sp)
                listOf("Match %", "Open First", "Country", "PI Name").forEach { s ->
                    FilterChip(
                        selected = sortBy == s,
                        onClick = { sortBy = s },
                        label = { Text(s, fontSize = 9.5.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ScientificColors.VioletDim,
                            selectedLabelColor = ScientificColors.Violet,
                        ),
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Domain:", color = ScientificColors.TextMuted, fontSize = 9.5.sp)
                (listOf("All") + allDomains).forEach { dom ->
                    FilterChip(
                        selected = domainFilter == dom,
                        onClick = { domainFilter = dom },
                        label = { Text(dom, fontSize = 9.5.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ScientificColors.EmeraldDim,
                            selectedLabelColor = ScientificColors.Emerald,
                        ),
                    )
                }
            }

            Text("${matched.size} matching lab(s)", color = ScientificColors.TextMuted, fontSize = 10.sp, fontFamily = FontFamily.Monospace)

            matched.forEach { mr ->
                val lab = mr.lab
                val c = countryMap[lab.countryCode]
                val isOpen = lab.openStatus.contains("Open", ignoreCase = true)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(ScientificColors.BgCard)
                        .border(0.75.dp, ScientificColors.BorderBright.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(lab.piName, color = ScientificColors.TextPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                            Text("${lab.name} • ${lab.institution}", color = ScientificColors.TextSecondary, fontSize = 10.5.sp)
                            Text("${c?.flag ?: ""} ${lab.city}, ${c?.shortName ?: lab.countryCode}", color = ScientificColors.TextMuted, fontSize = 9.5.sp)
                        }
                        Spacer(Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(ScientificColors.EmeraldDim)
                                .padding(horizontal = 7.dp, vertical = 3.dp),
                        ) {
                            Text("${mr.score}%", color = ScientificColors.Emerald, fontSize = 11.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                        }
                    }

                    Text(lab.highlights, color = ScientificColors.TextSecondary, fontSize = 10.sp)

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(5.dp))
                                .background(if (isOpen) ScientificColors.EmeraldDim else ScientificColors.AmberDim)
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                        ) {
                            Text(lab.openStatus, color = if (isOpen) ScientificColors.Emerald else ScientificColors.Amber, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        }
                        mr.reasons.filter { it != lab.openStatus && it != "Cold pitch welcome" }.forEach { r ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(ScientificColors.BgHeader)
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                            ) {
                                Text(r, color = ScientificColors.Cyan, fontSize = 9.sp)
                            }
                        }
                    }

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        LabActionChip("Email PI", ScientificColors.Cyan, ScientificColors.CyanDim) {
                            val subj = Uri.encode("Prospective ${profile.degreeTarget.label} Inquiry — ${profile.name}")
                            runCatching { context.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${lab.email}?subject=$subj"))) }
                        }
                        LabActionChip("Copy Email", ScientificColors.Emerald, ScientificColors.EmeraldDim) {
                            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cb.setPrimaryClip(ClipData.newPlainText("PI Email", lab.email))
                            Toast.makeText(context, "Copied: ${lab.email}", Toast.LENGTH_SHORT).show()
                        }
                        LabActionChip("Lab Site ↗", ScientificColors.Sky, ScientificColors.BgHeader) {
                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(lab.websiteUrl))) }
                        }
                        LabActionChip("Institute ↗", ScientificColors.TextPrimary, ScientificColors.BgHeader) {
                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(LabLinks.instituteUrl(lab)))) }
                        }
                        LabActionChip("Maps ↗", ScientificColors.Amber, ScientificColors.BgHeader) {
                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(LabLinks.googleMapsUrl(lab)))) }
                        }
                        LabActionChip("Scholar ↗", ScientificColors.Violet, ScientificColors.BgHeader) {
                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(LabLinks.googleScholarUrl(lab)))) }
                        }
                        LabActionChip("PubMed ↗", ScientificColors.TextSecondary, ScientificColors.BgHeader) {
                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(LabLinks.pubmedUrl(lab)))) }
                        }
                        LabActionChip("ORCID ↗", ScientificColors.TextSecondary, ScientificColors.BgHeader) {
                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(LabLinks.orcidUrl(lab)))) }
                        }
                        LabActionChip("OpenAlex ↗", ScientificColors.TextSecondary, ScientificColors.BgHeader) {
                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(LabLinks.openAlexUrl(lab)))) }
                        }
                        LabActionChip("LinkedIn ↗", ScientificColors.TextSecondary, ScientificColors.BgHeader) {
                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(LabLinks.linkedInUrl(lab)))) }
                        }
                        LabActionChip("X ↗", ScientificColors.TextSecondary, ScientificColors.BgHeader) {
                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(LabLinks.xSearchUrl(lab)))) }
                        }
                    }
                    Text(
                        "✉ ${lab.email}",
                        color = ScientificColors.Cyan,
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace,
                    )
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
private fun LabActionChip(
    label: String,
    textColor: androidx.compose.ui.graphics.Color,
    bgColor: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(5.dp))
            .background(bgColor)
            .clickable { onClick() }
            .padding(horizontal = 7.dp, vertical = 3.5.dp),
    ) {
        Text(label, color = textColor, fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
    }
}
