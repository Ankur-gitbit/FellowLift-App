package com.ankursingh.postdocfunding.ui.components

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.ankursingh.postdocfunding.data.AppLanguage
import com.ankursingh.postdocfunding.data.AppVersion
import com.ankursingh.postdocfunding.data.CustomLanguagePack
import com.ankursingh.postdocfunding.data.DisplaySettings
import com.ankursingh.postdocfunding.data.ThemeMode
import com.ankursingh.postdocfunding.ui.theme.ScientificColors
import com.ankursingh.postdocfunding.util.Formatters
import com.ankursingh.postdocfunding.util.GithubUpdateResult
import com.ankursingh.postdocfunding.util.GithubUpdater
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsBackupDialog(
    settings: DisplaySettings,
    customLanguages: List<CustomLanguagePack>,
    autoBackupInfo: String,
    onUpdateSettings: (DisplaySettings) -> Unit,
    onOpenCustomLanguageBuilder: () -> Unit,
    onOpenDownloadsCenter: () -> Unit,
    onOpenSecuritySettings: () -> Unit,
    onExportBackupUri: (Uri) -> Unit,
    onRestoreBackupUri: (Uri) -> Unit,
    onRestoreAutoSnapshot: () -> Unit,
    onOpenFxOverrides: () -> Unit,
    onOpenFeedback: () -> Unit = {},
    onDismiss: () -> Unit,
) {
    val exportPicker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) onExportBackupUri(uri)
    }
    val importPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onRestoreBackupUri(uri)
    }
    val currencies = listOf("INR", "USD", "EUR", "GBP", "CHF", "SGD", "CAD", "AUD", "JPY", "DKK", "SEK", "NOK", "ILS", "HKD")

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
            Text("Display, Language & Device Backup", color = ScientificColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)

            // Theme Mode (Dark / Light / System)
            Text("THEME MODE", color = ScientificColors.Cyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ThemeMode.entries.forEach { tm ->
                    FilterChip(
                        selected = settings.themeMode == tm,
                        onClick = { onUpdateSettings(settings.copy(themeMode = tm)) },
                        label = { Text(tm.label, fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ScientificColors.CyanDim,
                            selectedLabelColor = ScientificColors.Cyan,
                        ),
                    )
                }
            }

            // Font Size Controller
            Column {
                Text(
                    "FONT SIZE SCALE: ${(settings.fontScale * 100).toInt()}%",
                    color = ScientificColors.Cyan,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                )
                Slider(
                    value = settings.fontScale,
                    onValueChange = { onUpdateSettings(settings.copy(fontScale = it)) },
                    valueRange = 0.85f..1.30f,
                    steps = 8,
                    colors = SliderDefaults.colors(
                        thumbColor = ScientificColors.Cyan,
                        activeTrackColor = ScientificColors.Cyan,
                    ),
                )
            }

            // Language Selector (Built-in + User-Specific Custom Languages!)
            Text("UI LANGUAGE", color = ScientificColors.Cyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                AppLanguage.entries.forEach { lang ->
                    FilterChip(
                        selected = settings.customLanguageCode == null && settings.language == lang,
                        onClick = { onUpdateSettings(settings.copy(language = lang, customLanguageCode = null)) },
                        label = { Text(lang.label, fontSize = 10.5.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ScientificColors.EmeraldDim,
                            selectedLabelColor = ScientificColors.Emerald,
                        ),
                    )
                }
                customLanguages.forEach { pack ->
                    FilterChip(
                        selected = settings.customLanguageCode.equals(pack.code, ignoreCase = true),
                        onClick = { onUpdateSettings(settings.copy(customLanguageCode = pack.code)) },
                        label = { Text("${pack.displayName}${if (pack.isRtl) " (RTL)" else ""}", fontSize = 10.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ScientificColors.VioletDim,
                            selectedLabelColor = ScientificColors.Violet,
                        ),
                    )
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onOpenCustomLanguageBuilder, modifier = Modifier.weight(1f)) {
                    Text("+ Custom Language", color = ScientificColors.Emerald, fontSize = 10.5.sp, maxLines = 1)
                }
                OutlinedButton(onClick = onOpenDownloadsCenter, modifier = Modifier.weight(1f)) {
                    Text("⬇ Downloads", color = ScientificColors.Cyan, fontSize = 10.5.sp, maxLines = 1)
                }
            }

            // Secondary Currency
            Text("SECONDARY CURRENCY (DUAL DENOMINATION)", color = ScientificColors.Cyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                currencies.forEach { cur ->
                    FilterChip(
                        selected = settings.secondaryCurrency == cur,
                        onClick = { onUpdateSettings(settings.copy(secondaryCurrency = cur)) },
                        label = { Text(cur, fontSize = 10.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ScientificColors.VioletDim,
                            selectedLabelColor = ScientificColors.Violet,
                        ),
                    )
                }
            }

            OutlinedButton(onClick = onOpenFxOverrides, modifier = Modifier.fillMaxWidth()) {
                Text("Edit Manual FX Rates & Single/Partner Mode", fontSize = 11.sp)
            }
            OutlinedButton(onClick = onOpenSecuritySettings, modifier = Modifier.fillMaxWidth()) {
                Text("🔒 Biometric Login & Multi-User Security", color = ScientificColors.Cyan, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }

            HorizontalDivider(color = ScientificColors.Border)
            // Device Storage Backup & Restore
            Text("DEVICE STORAGE BACKUP & RESTORE", color = ScientificColors.Amber, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Text(
                "Saves ALL user profiles, handles, bookmarks, notes, custom fellowships, FX overrides & settings as a JSON file on your device/SD/Drive storage — zero extra permissions needed.",
                color = ScientificColors.TextSecondary,
                fontSize = 10.5.sp,
            )
            Text(autoBackupInfo, color = ScientificColors.TextMuted, fontSize = 9.5.sp, fontFamily = FontFamily.Monospace)

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { exportPicker.launch("FellowLift_Backup_${Formatters.backupFileTimestamp()}.json") },
                    colors = ButtonDefaults.buttonColors(containerColor = ScientificColors.Emerald, contentColor = ScientificColors.BgObsidian),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Default.Backup, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Save Backup", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = { importPicker.launch(arrayOf("application/json", "*/*")) },
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Restore File", fontSize = 11.sp)
                }
            }
            OutlinedButton(onClick = onRestoreAutoSnapshot, modifier = Modifier.fillMaxWidth()) {
                Text("Restore Latest Local Auto-Snapshot", color = ScientificColors.Amber, fontSize = 11.sp)
            }

            HorizontalDivider(color = ScientificColors.Border)
            // Automatic GitHub Releases Updater
            val updContext = LocalContext.current
            val updScope = rememberCoroutineScope()
            var updSettings by remember { mutableStateOf(GithubUpdater.loadSettings(updContext)) }
            var updChecking by remember { mutableStateOf(false) }
            var updResult by remember { mutableStateOf<GithubUpdateResult?>(null) }

            Text("🚀 AUTOMATIC GITHUB UPDATES", color = ScientificColors.Cyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Auto-check GitHub on launch", color = ScientificColors.TextPrimary, fontSize = 11.sp)
                Switch(
                    checked = updSettings.autoCheck,
                    onCheckedChange = {
                        updSettings = updSettings.copy(autoCheck = it)
                        GithubUpdater.saveSettings(updContext, updSettings)
                    },
                )
            }
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                listOf("On Launch", "Daily", "Weekly", "Manual").forEach { iv ->
                    FilterChip(
                        selected = updSettings.interval == iv,
                        onClick = {
                            updSettings = updSettings.copy(interval = iv)
                            GithubUpdater.saveSettings(updContext, updSettings)
                        },
                        label = { Text(iv, fontSize = 9.5.sp) },
                    )
                }
            }
            OutlinedTextField(
                value = updSettings.repo,
                onValueChange = {
                    updSettings = updSettings.copy(repo = it)
                    GithubUpdater.saveSettings(updContext, updSettings)
                },
                label = { Text("GitHub Repository (owner/repo)", fontSize = 9.5.sp) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = updSettings.token,
                onValueChange = {
                    updSettings = updSettings.copy(token = it)
                    GithubUpdater.saveSettings(updContext, updSettings)
                },
                label = { Text("Optional Read-Only Token (for private repo)", fontSize = 9.5.sp) },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Button(
                    onClick = {
                        updChecking = true
                        updScope.launch {
                            updResult = GithubUpdater.checkLatestRelease(updContext, updSettings)
                            updChecking = false
                        }
                    },
                    enabled = !updChecking,
                    colors = ButtonDefaults.buttonColors(containerColor = ScientificColors.Emerald, contentColor = ScientificColors.BgObsidian),
                    modifier = Modifier.weight(1.3f),
                ) {
                    Text(if (updChecking) "Checking…" else "Check Updates", fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = {
                        runCatching {
                            updContext.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/${updSettings.repo.trim()}/releases")))
                        }
                    },
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Releases ↗", fontSize = 10.sp)
                }
            }
            updResult?.let { res ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(9.dp))
                        .background(ScientificColors.BgCard)
                        .border(0.75.dp, if (res.ok && res.isNewer) ScientificColors.Emerald else ScientificColors.Amber, RoundedCornerShape(9.dp))
                        .padding(9.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (res.ok) {
                        Text(
                            if (res.isNewer) "🎉 Update Available: ${res.latestTag}" else "✅ Up to Date (${res.latestTag})",
                            color = if (res.isNewer) ScientificColors.Emerald else ScientificColors.Cyan,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        if (res.notes.isNotBlank()) {
                            Text(res.notes.take(280), color = ScientificColors.TextSecondary, fontSize = 9.sp)
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            res.assets.forEach { a ->
                                OutlinedButton(
                                    onClick = { runCatching { updContext.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(a.url))) } },
                                    modifier = Modifier.height(28.dp),
                                ) {
                                    Text("⬇ ${a.name.take(26)}", fontSize = 8.5.sp)
                                }
                            }
                        }
                    } else {
                        Text(res.error, color = ScientificColors.Amber, fontSize = 9.5.sp)
                    }
                }
            }

            OutlinedButton(
                onClick = onOpenFeedback,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("💬 Help: Send Suggestion / Feedback to GitHub", color = ScientificColors.Emerald, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }

            Spacer(Modifier.height(2.dp))
            Text(
                "FellowLift ${AppVersion.DISPLAY_BADGE} • ${AppVersion.CREATOR}",
                color = ScientificColors.Cyan,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
            )
            Text(
                "Code #${AppVersion.VERSION_CODE} • ${AppVersion.BUILD_DATE}",
                color = ScientificColors.TextMuted,
                fontSize = 9.sp,
                fontFamily = FontFamily.Monospace,
            )
            Button(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = ScientificColors.Cyan, contentColor = ScientificColors.BgObsidian),
            ) {
                Text("Done", fontWeight = FontWeight.Bold)
            }
        }
    }
}
