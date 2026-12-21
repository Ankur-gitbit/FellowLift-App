package com.ankursingh.postdocfunding.ui.screens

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ankursingh.postdocfunding.data.Country
import com.ankursingh.postdocfunding.data.CoupleMatchPair
import com.ankursingh.postdocfunding.data.CouplesConfig
import com.ankursingh.postdocfunding.data.CouplesMatcher
import com.ankursingh.postdocfunding.data.ResearchLab
import com.ankursingh.postdocfunding.ui.components.CollapsibleSectionCard
import com.ankursingh.postdocfunding.ui.components.PanelInfoTag
import com.ankursingh.postdocfunding.ui.components.ParamInfoIcon
import com.ankursingh.postdocfunding.ui.theme.ScientificColors
import androidx.compose.ui.platform.LocalContext
import com.ankursingh.postdocfunding.util.Formatters
import com.ankursingh.postdocfunding.util.LabLinks

private val CouplePink = Color(0xFFF472B6)
private val CouplePinkDim = Color(0xFF3E1830)
private val CAREER_LEVELS = listOf("Postdoc", "PhD", "Masters", "Faculty", "Industry", "Startups")

/**
 * Dedicated 3rd Hub: Friends & Couples Co-Location Matcher.
 * Co-selects Lab A × Lab B pairings across 40 curated institutes & 19 countries,
 * minimizing commute distance (Haversine km) while maximizing combined net household
 * savings (real 1.38× shared living vs 2.0× living apart) and partner visa friendliness!
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CouplesHubScreen(
    labs: List<ResearchLab>,
    countries: List<Country>,
    fxToInr: Map<String, Double>,
    config: CouplesConfig,
    onUpdateConfig: (CouplesConfig) -> Unit,
    onOpenPairOnMap: (CoupleMatchPair) -> Unit,
    onOpenFullMap: () -> Unit = {},
    onOpenHelp: () -> Unit = {},
) {
    var expandPartners by remember { mutableStateOf(false) }
    var expandFilters by remember { mutableStateOf(true) }

    val matches = remember(labs, countries, fxToInr, config) {
        CouplesMatcher.findMatches(labs, countries, config, fxToInr, limit = 30)
    }
    val topPair = matches.firstOrNull()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 10.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        // Hero Strip
        item {
            Spacer(Modifier.height(4.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(CouplePinkDim)
                    .border(1.dp, CouplePink.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.Favorite, contentDescription = null, tint = CouplePink, modifier = Modifier.size(18.dp))
                        Text("Friends & Couples Co-Location Hub", color = ScientificColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                    ParamInfoIcon(
                        "Joint Co-Live Score & Co-Living Bonus",
                        "Matches Lab A × Lab B within your chosen Haversine distance (km). Shared living uses 1.38× single cost vs 2.0× living apart—showing your real monthly Co-Living Bonus alongside partner visa work rights.",
                        tint = CouplePink,
                    )
                }
                PanelInfoTag(
                    text = "Co-select labs/cities for two partners so both work nearby with minimum commute and maximum combined net savings.",
                    accent = CouplePink,
                    onMoreHelp = onOpenHelp,
                )
                OutlinedButton(onClick = onOpenFullMap, modifier = Modifier.fillMaxWidth().height(32.dp)) {
                    Text("🗺 Open Global Clustered Map (All Labs & Jobs)", color = ScientificColors.Cyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
                Text(
                    "Co-match labs & cities for ${config.partnerA.careerLevel} + ${config.partnerB.careerLevel}. Minimizes commute/separation while biasing combined net savings (1.38× shared living vs 2.0× living apart).",
                    color = ScientificColors.TextSecondary,
                    fontSize = 10.sp,
                    lineHeight = 13.5.sp,
                )
                if (topPair != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(ScientificColors.BgObsidian.copy(alpha = 0.55f))
                            .padding(horizontal = 9.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        CoupleMiniKpi("Top Hub", "${topPair.countryFlag} ${topPair.labA.city}", CouplePink)
                        CoupleMiniKpi("Distance", "${"%.1f".format(topPair.distanceKm)} km", ScientificColors.Cyan)
                        CoupleMiniKpi("Net Gain/mo", Formatters.formatInrLakhs(topPair.combinedSavingsInrMo), ScientificColors.Emerald)
                        CoupleMiniKpi("Joint Score", "${topPair.jointScore}/100", ScientificColors.Amber)
                    }
                }
            }
        }

        // Collapsible Partner A & Partner B Profiles
        item {
            CollapsibleSectionCard(
                title = "👥 Partner A & Partner B Preferences",
                summary = "${config.partnerA.careerLevel} + ${config.partnerB.careerLevel} • Tap to customize domains & skills",
                expanded = expandPartners,
                onToggle = { expandPartners = !expandPartners },
                accent = CouplePink,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    PartnerEditor(
                        title = "Partner A",
                        accent = ScientificColors.Cyan,
                        level = config.partnerA.careerLevel,
                        domains = config.partnerA.domainsText,
                        skills = config.partnerA.skillsText,
                        onChange = { lv, dom, sk ->
                            onUpdateConfig(config.copy(partnerA = config.partnerA.copy(careerLevel = lv, domainsText = dom, skillsText = sk)))
                        },
                    )
                    PartnerEditor(
                        title = "Partner B",
                        accent = CouplePink,
                        level = config.partnerB.careerLevel,
                        domains = config.partnerB.domainsText,
                        skills = config.partnerB.skillsText,
                        onChange = { lv, dom, sk ->
                            onUpdateConfig(config.copy(partnerB = config.partnerB.copy(careerLevel = lv, domainsText = dom, skillsText = sk)))
                        },
                    )
                }
            }
        }

        // Collapsible Distance, Income Bias & Sort Controls
        item {
            CollapsibleSectionCard(
                title = "🎚️ Smart Filters & Proximity ↔ Income Bias",
                summary = "Max ${if (config.maxDistanceKm >= 500) "Any" else "${config.maxDistanceKm} km"} • Income bias ${config.incomeBiasPct}% • Sort: ${config.sortBy}",
                expanded = expandFilters,
                onToggle = { expandFilters = !expandFilters },
                accent = ScientificColors.Cyan,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text("Max Distance Between Labs (Haversine km):", color = ScientificColors.TextSecondary, fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold)
                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(15 to "≤15 km", 40 to "≤40 km", 80 to "≤80 km", 150 to "≤150 km", 500 to "Any").forEach { (km, label) ->
                            FilterChip(
                                selected = config.maxDistanceKm == km,
                                onClick = { onUpdateConfig(config.copy(maxDistanceKm = km)) },
                                label = { Text(label, fontSize = 9.5.sp) },
                            )
                        }
                        FilterChip(
                            selected = config.sameCityOnly,
                            onClick = { onUpdateConfig(config.copy(sameCityOnly = !config.sameCityOnly)) },
                            label = { Text("Same City Only", fontSize = 9.5.sp) },
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(9.dp))
                            .background(ScientificColors.BgCard)
                            .border(0.75.dp, ScientificColors.Border, RoundedCornerShape(9.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Allow Same Lab / PI", color = ScientificColors.TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            Text(
                                if (config.allowSameLab) "ON — Person A & B can share the same lab / PI"
                                else "OFF — matched only to different labs / PIs",
                                color = ScientificColors.TextMuted,
                                fontSize = 8.5.sp,
                            )
                        }
                        Switch(
                            checked = config.allowSameLab,
                            onCheckedChange = { onUpdateConfig(config.copy(allowSameLab = it)) },
                        )
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("📍 Proximity", color = CouplePink, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        Text("Bias: ${config.incomeBiasPct}% Income", color = ScientificColors.Amber, fontSize = 9.5.sp, fontFamily = FontFamily.Monospace)
                        Text("💰 Net Gain", color = ScientificColors.Emerald, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                    Slider(
                        value = config.incomeBiasPct.toFloat(),
                        onValueChange = { onUpdateConfig(config.copy(incomeBiasPct = it.toInt())) },
                        valueRange = 0f..100f,
                        colors = SliderDefaults.colors(thumbColor = CouplePink, activeTrackColor = ScientificColors.Emerald, inactiveTrackColor = CouplePink),
                    )

                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Joint Score", "Net Savings", "Shortest Distance", "Lowest Tax").forEach { s ->
                            FilterChip(
                                selected = config.sortBy == s,
                                onClick = { onUpdateConfig(config.copy(sortBy = s)) },
                                label = { Text("Sort: $s", fontSize = 9.sp) },
                            )
                        }
                    }
                }
            }
        }

        item {
            Text(
                "${matches.size} Optimal Couple Pairings Found",
                color = ScientificColors.TextSecondary,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 2.dp),
            )
        }

        if (matches.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(ScientificColors.BgCard)
                        .padding(18.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        "No lab pairs within ${config.maxDistanceKm} km. Try widening Max Distance or turning off Same City Only.",
                        color = ScientificColors.TextSecondary,
                        fontSize = 11.sp,
                    )
                }
            }
        } else {
            items(matches, key = { it.id }) { pair ->
                CouplePairCard(pair = pair, onOpenMap = { onOpenPairOnMap(pair) })
            }
        }

        item { Spacer(Modifier.height(80.dp)) }
    }
}

@Composable
private fun PartnerEditor(
    title: String,
    accent: Color,
    level: String,
    domains: String,
    skills: String,
    onChange: (String, String, String) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(9.dp))
            .background(ScientificColors.BgElevated)
            .border(0.75.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(9.dp))
            .padding(9.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Text(title, color = accent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            CAREER_LEVELS.forEach { lv ->
                FilterChip(selected = level == lv, onClick = { onChange(lv, domains, skills) }, label = { Text(lv, fontSize = 8.5.sp) })
            }
        }
        OutlinedTextField(value = domains, onValueChange = { onChange(level, it, skills) }, label = { Text("Research Interests / Domains", fontSize = 9.5.sp) }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = skills, onValueChange = { onChange(level, domains, it) }, label = { Text("Key Skills / Methods", fontSize = 9.5.sp) }, singleLine = true, modifier = Modifier.fillMaxWidth())
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CouplePairCard(pair: CoupleMatchPair, onOpenMap: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(ScientificColors.BgCard)
            .border(1.dp, if (pair.sameCity) CouplePink.copy(alpha = 0.55f) else ScientificColors.Border, RoundedCornerShape(12.dp))
            .padding(11.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.weight(1f)) {
                Text("${pair.countryFlag} ${pair.countryName}", color = ScientificColors.TextPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                Box(modifier = Modifier.clip(RoundedCornerShape(4.dp)).background(if (pair.sameCity) ScientificColors.EmeraldDim else ScientificColors.AmberDim).padding(horizontal = 5.dp, vertical = 1.dp)) {
                    Text(
                        if (pair.sameCity) "Same City ✓ (${"%.1f".format(pair.distanceKm)} km)" else "${"%.0f".format(pair.distanceKm)} km apart",
                        color = if (pair.sameCity) ScientificColors.Emerald else ScientificColors.Amber,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            Box(modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(CouplePinkDim).padding(horizontal = 7.dp, vertical = 3.dp)) {
                Text("${pair.jointScore}/100", color = CouplePink, fontSize = 10.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
            }
        }

        // Side-by-side Lab A & Lab B with accession email, websites & Scholar links
        val context = LocalContext.current
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(
                Triple("PERSON A • Fit ${pair.fitA}%", pair.labA, ScientificColors.Cyan),
                Triple("PERSON B • Fit ${pair.fitB}%", pair.labB, CouplePink),
            ).forEach { (hdr, lab, accent) ->
                Column(
                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(7.dp)).background(ScientificColors.BgElevated).padding(7.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(hdr, color = accent, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                    Text(lab.piName, color = ScientificColors.TextPrimary, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    Text("${lab.institution} (${lab.city})", color = ScientificColors.TextSecondary, fontSize = 8.5.sp, maxLines = 2)
                    Text(lab.email, color = ScientificColors.Cyan, fontSize = 7.5.sp, fontFamily = FontFamily.Monospace, maxLines = 1)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            "Copy",
                            color = ScientificColors.Emerald,
                            fontSize = 7.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.clickable {
                                val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cb.setPrimaryClip(ClipData.newPlainText("Lab Email", lab.email))
                                Toast.makeText(context, "Copied: ${lab.email}", Toast.LENGTH_SHORT).show()
                            },
                        )
                        Text("Lab↗", color = ScientificColors.Sky, fontSize = 7.5.sp, modifier = Modifier.clickable { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(lab.websiteUrl))) } })
                        Text("Inst↗", color = ScientificColors.TextPrimary, fontSize = 7.5.sp, modifier = Modifier.clickable { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(LabLinks.instituteUrl(lab)))) } })
                        Text("Sch↗", color = ScientificColors.Violet, fontSize = 7.5.sp, modifier = Modifier.clickable { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(LabLinks.googleScholarUrl(lab)))) } })
                    }
                }
            }
        }

        // Financial Smart Comparison Strip
        Row(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(7.dp)).background(ScientificColors.BgObsidian.copy(alpha = 0.6f)).padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            CoupleMiniKpi("Comb. Net/mo", Formatters.formatInrLakhs(pair.combinedNetInrMo), ScientificColors.Cyan)
            CoupleMiniKpi("Shared Living", Formatters.formatInrLakhs(pair.sharedLivingInrMo), ScientificColors.Amber)
            CoupleMiniKpi("Savings/mo", Formatters.formatInrLakhs(pair.combinedSavingsInrMo), ScientificColors.Emerald)
            CoupleMiniKpi("Co-Live Bonus", "+${Formatters.formatInrLakhs(pair.coLivingBonusInrMo)}", CouplePink)
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(
                "🛂 Visa ${pair.dependentVisaScore}/100: ${pair.dependentVisaNote}",
                color = ScientificColors.TextMuted,
                fontSize = 8.5.sp,
                modifier = Modifier.weight(1f).padding(end = 6.dp),
                maxLines = 2,
            )
            OutlinedButton(onClick = onOpenMap, modifier = Modifier.height(30.dp)) {
                Icon(Icons.Default.Map, contentDescription = null, modifier = Modifier.size(13.dp))
                Spacer(Modifier.width(3.dp))
                Text("Map", fontSize = 9.sp)
            }
        }
    }
}

@Composable
private fun CoupleMiniKpi(label: String, value: String, color: Color) {
    Column {
        Text(label, color = ScientificColors.TextMuted, fontSize = 7.5.sp)
        Text(value, color = color, fontSize = 9.5.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
    }
}
