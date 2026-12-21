package com.ankursingh.postdocfunding.ui.components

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
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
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

            Spacer(Modifier.height(2.dp))
            Text(
                "Build ${AppVersion.DISPLAY_BADGE} • Code #${AppVersion.VERSION_CODE} • ${AppVersion.BUILD_DATE}",
                color = ScientificColors.TextMuted,
                fontSize = 9.5.sp,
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
