package com.ankursingh.postdocfunding.ui.components

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.ankursingh.postdocfunding.data.AutoSyncConfig
import com.ankursingh.postdocfunding.data.SyncFrequency
import com.ankursingh.postdocfunding.data.SyncRunLogEntry
import com.ankursingh.postdocfunding.sync.AutoSyncScheduler
import com.ankursingh.postdocfunding.ui.theme.ScientificColors

@Composable
fun AutoSyncDialog(
    config: AutoSyncConfig,
    runLog: List<SyncRunLogEntry>,
    isSyncing: Boolean,
    onUpdateConfig: (AutoSyncConfig) -> Unit,
    onSyncNow: () -> Unit,
    onOpenScannerResults: () -> Unit,
    onDismiss: () -> Unit,
) {
    var keywordsDraft by remember(config.customKeywords) { mutableStateOf(config.customKeywords) }
    var timeInput by remember(config.preferredHour, config.preferredMinute) { mutableStateOf(config.formattedCueTime()) }

    val notifPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        onUpdateConfig(config.copy(notifyOnNewItems = granted))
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp), modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.Sync, contentDescription = null, tint = ScientificColors.Cyan, modifier = Modifier.size(20.dp))
                    Column {
                        Text("Real-Time Auto-Sync & Cues", color = ScientificColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Text(AutoSyncScheduler.nextCueDescription(config), color = ScientificColors.Cyan, fontSize = 9.5.sp, fontFamily = FontFamily.Monospace)
                    }
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (config.enabled && config.frequency != SyncFrequency.MANUAL_ONLY) ScientificColors.EmeraldDim else ScientificColors.BgCard)
                        .padding(horizontal = 7.dp, vertical = 3.dp),
                ) {
                    Text(
                        if (config.enabled && config.frequency != SyncFrequency.MANUAL_ONLY) "● Active" else "● Manual",
                        color = if (config.enabled && config.frequency != SyncFrequency.MANUAL_ONLY) ScientificColors.Emerald else ScientificColors.TextMuted,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            // Last sync status banner
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(9.dp))
                    .background(ScientificColors.BgCard)
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text("LAST SYNC: ${config.lastSyncTimestamp}", color = ScientificColors.TextMuted, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                Text(config.lastSyncSummary, color = ScientificColors.Emerald, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }

            // Instant Sync Trigger
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onSyncNow,
                    enabled = !isSyncing,
                    colors = ButtonDefaults.buttonColors(containerColor = ScientificColors.Cyan, contentColor = ScientificColors.BgObsidian),
                    modifier = Modifier.weight(1.2f),
                ) {
                    if (isSyncing) {
                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = ScientificColors.BgObsidian)
                        Spacer(Modifier.width(6.dp))
                        Text("Syncing…", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    } else {
                        Text("⚡ Sync All Now", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
                OutlinedButton(
                    onClick = onOpenScannerResults,
                    modifier = Modifier.weight(0.9f),
                ) {
                    Text("View Feed", color = ScientificColors.Violet, fontSize = 10.5.sp)
                }
            }

            HorizontalDivider(color = ScientificColors.Border)

            // Master Schedule Controls
            SyncSwitchRow("Enable Automatic Background Sync", config.enabled) {
                onUpdateConfig(config.copy(enabled = it))
            }

            Text("SYNC SCHEDULE FREQUENCY", color = ScientificColors.Cyan, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                SyncFrequency.entries.forEach { freq ->
                    FilterChip(
                        selected = config.frequency == freq,
                        onClick = { onUpdateConfig(config.copy(frequency = freq, enabled = freq != SyncFrequency.MANUAL_ONLY)) },
                        label = { Text(freq.label, fontSize = 9.5.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ScientificColors.CyanDim,
                            selectedLabelColor = ScientificColors.Cyan,
                        ),
                    )
                }
            }

            Text("USER-SPECIFIED DAILY CUE TIME (24H)", color = ScientificColors.Cyan, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                listOf(6 to 0, 8 to 0, 9 to 30, 12 to 0, 18 to 0, 21 to 0).forEach { (h, m) ->
                    val lbl = "%02d:%02d".format(h, m)
                    FilterChip(
                        selected = config.preferredHour == h && config.preferredMinute == m,
                        onClick = {
                            timeInput = lbl
                            onUpdateConfig(config.copy(preferredHour = h, preferredMinute = m))
                        },
                        label = { Text(lbl, fontSize = 9.5.sp, fontFamily = FontFamily.Monospace) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ScientificColors.AmberDim,
                            selectedLabelColor = ScientificColors.Amber,
                        ),
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = timeInput,
                    onValueChange = { timeInput = it.take(5) },
                    label = { Text("Custom HH:MM", fontSize = 9.5.sp) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedButton(
                    onClick = {
                        val parts = timeInput.split(":")
                        val h = parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: config.preferredHour
                        val m = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: config.preferredMinute
                        timeInput = "%02d:%02d".format(h, m)
                        onUpdateConfig(config.copy(preferredHour = h, preferredMinute = m))
                    },
                ) { Text("Set Cue", fontSize = 10.sp) }
            }

            // What to Sync Toggles
            Text("REAL-TIME DATA STREAMS", color = ScientificColors.Cyan, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
            SyncSwitchRow("Open-Access & Social Feeds (OpenAlex/Crossref/Bluesky/Reddit)", config.syncOpenAccessFeeds) {
                onUpdateConfig(config.copy(syncOpenAccessFeeds = it))
            }
            SyncSwitchRow("Live FX Currency Rates (open.er-api.com)", config.syncLiveFxRates) {
                onUpdateConfig(config.copy(syncLiveFxRates = it))
            }
            SyncSwitchRow("Connected Handles (ORCID / Scholar / Bluesky)", config.syncConnectedHandles) {
                onUpdateConfig(config.copy(syncConnectedHandles = it))
            }
            SyncSwitchRow("Auto-Sync on App Open When Stale", config.syncOnAppOpenIfStale) {
                onUpdateConfig(config.copy(syncOnAppOpenIfStale = it))
            }
            SyncSwitchRow("Wi-Fi Only (Save Mobile Data)", config.wifiOnly) {
                onUpdateConfig(config.copy(wifiOnly = it))
            }
            SyncSwitchRow("Notify on New Items & Urgent Deadlines", config.notifyOnNewItems) { want ->
                if (want && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    onUpdateConfig(config.copy(notifyOnNewItems = want))
                }
            }

            Text("URGENT DEADLINE ALERT WINDOW", color = ScientificColors.Amber, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                listOf(14 to "≤14d", 30 to "≤30d", 45 to "≤45d", 0 to "Off").forEach { (d, lbl) ->
                    FilterChip(
                        selected = config.notifyUrgentDaysThreshold == d,
                        onClick = { onUpdateConfig(config.copy(notifyUrgentDaysThreshold = d)) },
                        label = { Text(lbl, fontSize = 9.5.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ScientificColors.AmberDim,
                            selectedLabelColor = ScientificColors.Amber,
                        ),
                    )
                }
            }

            // Custom Scan Cue Keywords
            OutlinedTextField(
                value = keywordsDraft,
                onValueChange = { keywordsDraft = it },
                label = { Text("Extra Daily Cue Keywords (comma-separated)", fontSize = 9.5.sp) },
                placeholder = { Text("e.g., DNA origami, Piezo1, ETH Zurich, EMBO 2027", fontSize = 9.5.sp) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedButton(
                onClick = { onUpdateConfig(config.copy(customKeywords = keywordsDraft.trim())) },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Save Cue Keywords", fontSize = 10.5.sp) }

            Text(
                "Note: Android Doze mode may window periodic background JobScheduler jobs slightly around your chosen time to preserve battery. Instant real-time pulls always run on \"Sync All Now\" or when reopening the app if stale.",
                color = ScientificColors.TextMuted,
                fontSize = 9.sp,
            )

            // Run History Log
            if (runLog.isNotEmpty()) {
                HorizontalDivider(color = ScientificColors.Border)
                Text("RECENT SYNC RUNS (${runLog.size})", color = ScientificColors.Violet, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                runLog.take(8).forEach { entry ->
                    val col = when (entry.status) {
                        "OK" -> ScientificColors.Emerald
                        "Offline" -> ScientificColors.Amber
                        else -> ScientificColors.Cyan
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(ScientificColors.BgCard)
                            .padding(horizontal = 8.dp, vertical = 5.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${entry.trigger} • ${entry.status}", color = col, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                            Text(entry.detail, color = ScientificColors.TextSecondary, fontSize = 8.5.sp)
                        }
                        Text(entry.timestamp.substringAfter(" "), color = ScientificColors.TextMuted, fontSize = 8.5.sp, fontFamily = FontFamily.Monospace)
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
private fun SyncSwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, color = ScientificColors.TextSecondary, fontSize = 10.sp, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(8.dp))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
