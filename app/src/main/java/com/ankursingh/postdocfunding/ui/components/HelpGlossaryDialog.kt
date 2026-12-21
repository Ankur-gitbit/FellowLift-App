package com.ankursingh.postdocfunding.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.ankursingh.postdocfunding.ui.theme.ScientificColors

data class GlossaryEntry(val term: String, val category: String, val explanation: String)

object FellowLiftGlossary {
    val entries: List<GlossaryEntry> = listOf(
        GlossaryEntry("PPP-Equiv India ₹/mo", "Finance", "Purchasing Power Parity equivalent in India: Net Monthly Local × (18.2 / Country PPP factor). Shows how rich your lifestyle feels relative to ₹/mo earned in India (1.00× anchor)."),
        GlossaryEntry("Net Monthly INR", "Finance", "Estimated take-home salary after typical income tax & mandatory social security deductions, converted at live/overridden INR FX rate."),
        GlossaryEntry("Gross Annual INR", "Finance", "Total pre-tax annual stipend or host-institution cost converted into INR per year."),
        GlossaryEntry("Host Cost Basis", "Finance", "Some fellowships (e.g., EMBO/MSCA) state total grant cost paid to the host, including employer payroll taxes—so take-home net is lower than the headline grant."),
        GlossaryEntry("Est. Savings/mo", "Finance", "Net Monthly INR minus typical local living cost (single 1.0× or couple shared 1.38×). Positive = estimated monthly savings."),
        GlossaryEntry("Fit / Match %", "Scoring", "How strongly a program or lab aligns with your active profile's interests, research keywords, and technical skills."),
        GlossaryEntry("Joint Co-Live Score", "Friends & Couples", "0–100 score combining commute proximity (Haversine km), combined household net savings (1.38× shared living), Person A & B fit %, and partner work-permit friendliness."),
        GlossaryEntry("Co-Living Bonus", "Couples", "Extra money saved each month by living together (1.38× living cost) compared to maintaining two separate apartments (2.0× living cost)."),
        GlossaryEntry("Haversine Distance", "Map & Couples", "Accurate great-circle distance in kilometers computed from real latitude/longitude GPS coordinates between two labs."),
        GlossaryEntry("Dependent Visa Score", "Friends & Couples", "0–100 indicator of how smoothly a co-relocating partner or friend can obtain work authorization (e.g., EU Blue Card, Canada SOWP, UK Dependant, J-2 EAD)."),
        GlossaryEntry("Marker Clustering", "Map", "When zoomed out, nearby labs and 100+ job offers combine into a larger numbered circle. Tap a cluster or pinch/zoom in to split it into individual pins."),
        GlossaryEntry("Map Layers", "Map", "Offline Vector, Satellite, Topography, and Traffic visualization styles work instantly with zero API keys. Tap 'Live Maps ↗' to open Google Maps for real-time satellite/traffic tiles."),
        GlossaryEntry("Portable Fellowship", "Funding", "Fellowships you can take to eligible host institutes across multiple countries (e.g., EMBO, HFSP, MSCA)."),
        GlossaryEntry("Outdated vs Upcoming", "Datasheet", "Past-deadline entries are color-coded RED in the Datasheet & Excel (.xlsx). Upcoming/active entries appear in crisp BLACK font."),
        GlossaryEntry("Salary Heatmap", "Datasheet", "Continuous Green (highest salary) → Yellow (median) → Red (lowest salary) scale inside both the in-app Datasheet and exported .xlsx files."),
        GlossaryEntry("Date Discovered", "Provenance", "Date a fellowship or job opportunity was first fetched/entered."),
        GlossaryEntry("Date Incorporated", "Provenance", "Date the entry was saved into FellowLift's local memory / tracking database."),
        GlossaryEntry("Weekly CSV Storage", "Storage", "Persisted background job automatically refreshing fellowlift_master_weekly.csv on device storage every 7 days."),
        GlossaryEntry("Daily 12 AM IST Excel", "Storage", "Background schedule rebuilding your 4-sheet color-coded .xlsx workbook every midnight Asia/Kolkata (with app-open catch-up if asleep)."),
        GlossaryEntry("Live Check & Feed Add", "Sync", "Fetches live FX rates + open-access feeds (OpenAlex/Crossref/Bluesky/Reddit) and displays every item with tickboxes and 1-tap '＋ Positions' / '＋ Fellowships' buttons."),
        GlossaryEntry("Google Sync Bundle", "Sync", "Export/Import a single JSON bundle via Google Drive/iCloud/OneDrive to move your full state across Android, MacBook, iPhone, Windows & Linux. Silent OAuth Drive API requires your own OAuth 2.0 Client ID."),
    )
}

/**
 * Brief inline info tag placed under panel headers to explain what each panel does.
 */
@Composable
fun PanelInfoTag(
    text: String,
    accent: Color = ScientificColors.Cyan,
    onMoreHelp: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(7.dp))
            .background(accent.copy(alpha = 0.09f))
            .border(0.5.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(7.dp))
            .then(if (onMoreHelp != null) Modifier.clickable { onMoreHelp() } else Modifier)
            .padding(horizontal = 8.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(Icons.Default.Info, contentDescription = "Info", tint = accent, modifier = Modifier.size(13.dp))
        Text(text, color = ScientificColors.TextSecondary, fontSize = 9.sp, lineHeight = 12.sp, modifier = Modifier.weight(1f))
        if (onMoreHelp != null) {
            Text("Help?", color = accent, fontSize = 9.sp, fontWeight = FontWeight.Bold)
        }
    }
}

/**
 * Compact right-side info key ('?') supporting BOTH tap and long-press
 * to explain any key metric or UI parameter cleanly!
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ParamInfoIcon(
    title: String,
    explanation: String,
    tint: Color = ScientificColors.TextMuted,
) {
    var open by remember { mutableStateOf(false) }
    Box(
        modifier = Modifier
            .size(18.dp)
            .clip(RoundedCornerShape(9.dp))
            .combinedClickable(onClick = { open = true }, onLongClick = { open = true }),
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.AutoMirrored.Filled.HelpOutline, contentDescription = "Info: $title", tint = tint, modifier = Modifier.size(13.dp))
    }
    if (open) {
        AlertDialog(
            onDismissRequest = { open = false },
            containerColor = ScientificColors.BgElevated,
            title = { Text(title, color = ScientificColors.Cyan, fontSize = 14.sp, fontWeight = FontWeight.Bold) },
            text = { Text(explanation, color = ScientificColors.TextPrimary, fontSize = 12.sp, lineHeight = 17.sp) },
            confirmButton = { TextButton(onClick = { open = false }) { Text("Got it") } },
        )
    }
}

/**
 * Full searchable Help & Parameter Glossary dialog accessible from TopAppBar '?' icon.
 */
@Composable
fun HelpGlossaryDialog(
    onOpenFeedback: () -> Unit = {},
    onDismiss: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) FellowLiftGlossary.entries
        else FellowLiftGlossary.entries.filter {
            it.term.lowercase().contains(q) || it.category.lowercase().contains(q) || it.explanation.lowercase().contains(q)
        }
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.88f)
                .border(1.dp, ScientificColors.Cyan.copy(alpha = 0.6f), RoundedCornerShape(16.dp)),
            shape = RoundedCornerShape(16.dp),
            color = ScientificColors.BgObsidian,
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        Icon(Icons.AutoMirrored.Filled.HelpOutline, contentDescription = null, tint = ScientificColors.Cyan)
                        Column {
                            Text("Help & Parameter Glossary", color = ScientificColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            Text("Tap or long-press any '?' icon across FellowLift for quick explanations", color = ScientificColors.TextMuted, fontSize = 9.5.sp)
                        }
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = ScientificColors.TextSecondary)
                    }
                }
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search PPP, Haversine, Tax, Clustering…", fontSize = 11.sp) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    items(filtered, key = { it.term }) { e ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(ScientificColors.BgCard)
                                .border(0.75.dp, ScientificColors.Border, RoundedCornerShape(10.dp))
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(e.term, color = ScientificColors.Cyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                Text(e.category, color = ScientificColors.Amber, fontSize = 8.5.sp, fontWeight = FontWeight.SemiBold)
                            }
                            Text(e.explanation, color = ScientificColors.TextSecondary, fontSize = 10.5.sp, lineHeight = 14.5.sp)
                        }
                    }
                }
                Spacer(Modifier.height(2.dp))
                Button(
                    onClick = {
                        onDismiss()
                        onOpenFeedback()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ScientificColors.Emerald, contentColor = ScientificColors.BgObsidian),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("💬 Send Suggestion / Feedback to GitHub", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
