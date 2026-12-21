package com.ankursingh.postdocfunding.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import com.ankursingh.postdocfunding.data.GoogleSyncConfig
import com.ankursingh.postdocfunding.data.SyncConflictStrategy
import com.ankursingh.postdocfunding.ui.theme.ScientificColors
import java.time.LocalDate

/**
 * Google Sign-In & Cross-Device Sync Hub.
 * - Immediately works today via Cross-Device Cloud Sync Bundle (Google Drive / iCloud / OneDrive / Email).
 * - Ready for direct silent Google Drive API sync once user supplies a Google Cloud OAuth 2.0 Client ID.
 */
@Composable
fun GoogleSyncDialog(
    config: GoogleSyncConfig,
    onSaveConfig: (GoogleSyncConfig) -> Unit,
    onExportSyncBundle: (android.net.Uri) -> Unit,
    onImportSyncBundle: (android.net.Uri) -> Unit,
    onShareSyncBundle: () -> Unit,
    onDismiss: () -> Unit,
) {
    var email by remember(config) { mutableStateOf(config.signedInEmail) }
    var displayName by remember(config) { mutableStateOf(config.displayName) }
    var clientId by remember(config) { mutableStateOf(config.oauthClientId) }
    var autoOnOpen by remember(config) { mutableStateOf(config.autoSyncOnOpen) }
    var strategy by remember(config) { mutableStateOf(config.conflictStrategy) }

    val saveLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) onExportSyncBundle(uri)
    }
    val openLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onImportSyncBundle(uri)
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, ScientificColors.Cyan.copy(alpha = 0.6f), RoundedCornerShape(16.dp)),
            shape = RoundedCornerShape(16.dp),
            color = ScientificColors.BgElevated,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.CloudDone, contentDescription = null, tint = if (config.isConnected) ScientificColors.Emerald else ScientificColors.Cyan)
                        Column {
                            Text("Google Account & Multi-Device Sync", color = ScientificColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            Text(
                                if (config.isConnected) "Linked: ${config.signedInEmail}" else "Cross-device sync ready",
                                color = if (config.isConnected) ScientificColors.Emerald else ScientificColors.TextMuted,
                                fontSize = 9.5.sp,
                            )
                        }
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = ScientificColors.TextSecondary)
                    }
                }

                // Instant Zero-Setup Cross-Device Sync Bundle (works today!)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(ScientificColors.BgCard)
                        .border(1.dp, ScientificColors.Emerald.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text("⚡ Instant Cross-Device Sync (Android ↔ Mac ↔ iPhone ↔ Win/Linux)", color = ScientificColors.Emerald, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "Save your full FellowLift state (profiles, fellowships, positions, couples config, compare list & layout) straight to Google Drive / iCloud Drive / OneDrive and open it on any other device.",
                        color = ScientificColors.TextSecondary,
                        fontSize = 9.5.sp,
                        lineHeight = 13.sp,
                    )
                    Text("Last Sync: ${config.lastSyncedTimestamp}", color = ScientificColors.Cyan, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Button(
                            onClick = { saveLauncher.launch("FellowLift_CloudSync_${LocalDate.now()}.json") },
                            colors = ButtonDefaults.buttonColors(containerColor = ScientificColors.Emerald, contentColor = ScientificColors.BgObsidian),
                            modifier = Modifier.weight(1f).height(34.dp),
                        ) {
                            Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Push Bundle", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = { openLauncher.launch(arrayOf("application/json", "*/*")) },
                            modifier = Modifier.weight(1f).height(34.dp),
                        ) {
                            Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Pull Bundle", fontSize = 10.sp)
                        }
                    }
                    OutlinedButton(onClick = onShareSyncBundle, modifier = Modifier.fillMaxWidth().height(34.dp)) {
                        Text("Share Sync Bundle to Google Drive / AirDrop / Email", fontSize = 10.sp)
                    }
                }

                // Google Account & OAuth 2.0 Config
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(ScientificColors.BgCard)
                        .border(0.75.dp, ScientificColors.Border, RoundedCornerShape(10.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text("🔐 Google Account Link (Drive API Setup)", color = ScientificColors.Cyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    OutlinedTextField(value = displayName, onValueChange = { displayName = it }, label = { Text("Display Name", fontSize = 10.sp) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Google Account Email (you@gmail.com)", fontSize = 10.sp) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = clientId, onValueChange = { clientId = it }, label = { Text("Google Cloud OAuth 2.0 Client ID (optional)", fontSize = 10.sp) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Prompt sync on app open", color = ScientificColors.TextSecondary, fontSize = 10.sp)
                        Switch(checked = autoOnOpen, onCheckedChange = { autoOnOpen = it })
                    }
                    Text("Conflict Strategy:", color = ScientificColors.TextMuted, fontSize = 9.5.sp)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        SyncConflictStrategy.entries.forEach { st ->
                            FilterChip(
                                selected = strategy == st,
                                onClick = { strategy = st },
                                label = { Text(st.label.substringBefore(" ("), fontSize = 8.5.sp) },
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                onSaveConfig(
                                    config.copy(
                                        displayName = displayName.trim(),
                                        signedInEmail = email.trim(),
                                        oauthClientId = clientId.trim(),
                                        autoSyncOnOpen = autoOnOpen,
                                        conflictStrategy = strategy,
                                    ),
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ScientificColors.Cyan, contentColor = ScientificColors.BgObsidian),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Save Account", fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                        }
                        if (config.isConnected) {
                            OutlinedButton(
                                onClick = {
                                    email = ""
                                    displayName = ""
                                    onSaveConfig(config.copy(signedInEmail = "", displayName = ""))
                                },
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Disconnect", modifier = Modifier.size(14.dp))
                            }
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(ScientificColors.AmberDim)
                        .border(0.75.dp, ScientificColors.Amber, RoundedCornerShape(8.dp))
                        .padding(8.dp),
                ) {
                    Text(
                        "Honesty Note: Automated silent Google OAuth Sign-In requires attaching your own Google Cloud OAuth 2.0 Client ID + SHA-1 fingerprint (`google-services.json`). Until then, use 'Push Bundle' / 'Pull Bundle' to Google Drive for instant multi-device sync across every OS.",
                        color = ScientificColors.TextPrimary,
                        fontSize = 9.sp,
                        lineHeight = 12.5.sp,
                    )
                }
            }
        }
    }
}
