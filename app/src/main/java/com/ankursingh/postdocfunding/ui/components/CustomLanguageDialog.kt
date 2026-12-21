package com.ankursingh.postdocfunding.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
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
import com.ankursingh.postdocfunding.data.CustomLanguagePack
import com.ankursingh.postdocfunding.ui.theme.ScientificColors
import com.ankursingh.postdocfunding.util.AppStrings

@Composable
fun CustomLanguageDialog(
    customPacks: List<CustomLanguagePack>,
    activeCustomCode: String?,
    isTranslating: Boolean,
    translationStatus: String?,
    onAutoTranslate: (code: String, displayName: String, isRtl: Boolean, onDone: (CustomLanguagePack) -> Unit) -> Unit,
    onDownloadPackFromUrl: (url: String, onDone: (CustomLanguagePack) -> Unit) -> Unit,
    onImportPackFromUri: (uri: Uri, onDone: (CustomLanguagePack) -> Unit) -> Unit,
    onSaveAndActivate: (CustomLanguagePack) -> Unit,
    onDeletePack: (String) -> Unit,
    onNotify: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var code by remember { mutableStateOf("bn") }
    var displayName by remember { mutableStateOf("বাংলা (Bengali)") }
    var isRtl by remember { mutableStateOf(false) }
    var sourceTag by remember { mutableStateOf("Manual") }
    var urlInput by remember { mutableStateOf("") }

    val values = remember {
        mutableStateMapOf<String, String>().apply {
            AppStrings.STRING_KEYS.forEach { (k, def) -> put(k, def) }
        }
    }

    fun loadPackIntoEditor(pack: CustomLanguagePack) {
        code = pack.code
        displayName = pack.displayName
        isRtl = pack.isRtl
        sourceTag = pack.source
        AppStrings.STRING_KEYS.forEach { (k, def) ->
            values[k] = pack.translations[k]?.takeIf { it.isNotBlank() } ?: def
        }
    }

    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            onImportPackFromUri(uri) { pack -> loadPackIntoEditor(pack) }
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
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                Icon(Icons.Default.Translate, contentDescription = null, tint = ScientificColors.Emerald, modifier = Modifier.size(20.dp))
                Column {
                    Text("Custom Language Builder", color = ScientificColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Text("Add any language manually, auto-translate online, or import JSON", color = ScientificColors.TextMuted, fontSize = 9.5.sp)
                }
            }

            // Saved custom packs (quick edit / delete)
            if (customPacks.isNotEmpty()) {
                Text("YOUR SAVED CUSTOM LANGUAGES (${customPacks.size})", color = ScientificColors.Cyan, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                customPacks.forEach { p ->
                    val isActive = activeCustomCode.equals(p.code, ignoreCase = true)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isActive) ScientificColors.EmeraldDim else ScientificColors.BgCard)
                            .border(0.5.dp, if (isActive) ScientificColors.Emerald else ScientificColors.Border, RoundedCornerShape(8.dp))
                            .clickable { loadPackIntoEditor(p) }
                            .padding(horizontal = 9.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${p.displayName} (${p.code})${if (p.isRtl) " • RTL" else ""}", color = ScientificColors.TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text("${p.source} • Tap to edit${if (isActive) " • ACTIVE" else ""}", color = if (isActive) ScientificColors.Emerald else ScientificColors.TextMuted, fontSize = 9.sp)
                        }
                        IconButton(onClick = { onDeletePack(p.code) }, modifier = Modifier.size(24.dp)) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = ScientificColors.Coral, modifier = Modifier.size(15.dp))
                        }
                    }
                }
            }

            // Quick-select presets
            Text("QUICK PRESET", color = ScientificColors.Amber, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                AppStrings.PRESET_LANGUAGES.forEach { (c, n, rtl) ->
                    FilterChip(
                        selected = code.equals(c, ignoreCase = true),
                        onClick = {
                            code = c
                            displayName = n
                            isRtl = rtl
                            sourceTag = "Manual"
                        },
                        label = { Text("$c • ${n.substringBefore(" ")}", fontSize = 9.5.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ScientificColors.CyanDim,
                            selectedLabelColor = ScientificColors.Cyan,
                        ),
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it.trim().lowercase().take(10) },
                    label = { Text("Code (ISO/custom)", fontSize = 10.sp) },
                    singleLine = true,
                    modifier = Modifier.weight(0.75f),
                )
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it },
                    label = { Text("Display Name", fontSize = 10.sp) },
                    singleLine = true,
                    modifier = Modifier.weight(1.25f),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Right-to-Left layout (RTL: Arabic, Hebrew, Urdu)", color = ScientificColors.TextSecondary, fontSize = 10.5.sp, modifier = Modifier.weight(1f))
                Switch(checked = isRtl, onCheckedChange = { isRtl = it })
            }

            // Auto-translate via Internet (MyMemory public REST API)
            Button(
                onClick = {
                    onAutoTranslate(code, displayName, isRtl) { pack -> loadPackIntoEditor(pack) }
                },
                enabled = !isTranslating && code.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = ScientificColors.Violet, contentColor = ScientificColors.BgObsidian),
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (isTranslating) {
                    CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = ScientificColors.BgObsidian)
                    Spacer(Modifier.width(6.dp))
                    Text("Translating online…", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                } else {
                    Text("🌐 Auto-Translate from Internet (MyMemory API)", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
            if (!translationStatus.isNullOrBlank()) {
                Text(translationStatus, color = ScientificColors.Cyan, fontSize = 10.sp)
            }

            // Download / Import / Copy Template JSON
            OutlinedTextField(
                value = urlInput,
                onValueChange = { urlInput = it },
                label = { Text("Download Language Pack JSON from URL", fontSize = 10.sp) },
                placeholder = { Text("https://.../lang_bn.json", fontSize = 9.5.sp) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(
                    onClick = {
                        if (urlInput.isNotBlank()) {
                            onDownloadPackFromUrl(urlInput.trim()) { pack -> loadPackIntoEditor(pack) }
                            urlInput = ""
                        }
                    },
                    enabled = !isTranslating && urlInput.isNotBlank(),
                ) { Text("⬇ Fetch URL", fontSize = 10.sp) }
                OutlinedButton(onClick = { filePicker.launch(arrayOf("application/json", "*/*")) }) {
                    Text("📂 Import JSON", fontSize = 10.sp)
                }
                OutlinedButton(
                    onClick = {
                        val json = AppStrings.templateJson(code.ifBlank { "bn" }, displayName.ifBlank { "Custom" }, isRtl)
                        val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cb.setPrimaryClip(ClipData.newPlainText("FellowLift Language Template", json))
                        onNotify("Copied JSON template to clipboard!")
                    },
                ) { Text("📋 Template", fontSize = 10.sp) }
                OutlinedButton(
                    onClick = {
                        val json = AppStrings.packToJson(
                            CustomLanguagePack(code, displayName, isRtl, sourceTag, values.toMap()),
                        )
                        runCatching {
                            context.startActivity(
                                Intent.createChooser(
                                    Intent(Intent.ACTION_SEND).apply {
                                        type = "application/json"
                                        putExtra(Intent.EXTRA_SUBJECT, "FellowLift_Lang_${code}.json")
                                        putExtra(Intent.EXTRA_TEXT, json)
                                    },
                                    "Share Language Pack JSON",
                                ),
                            )
                        }
                    },
                ) { Text("↗ Share Pack", fontSize = 10.sp) }
            }

            HorizontalDivider(color = ScientificColors.Border)
            Text("EDIT UI LABELS (REVIEW BEFORE SAVING)", color = ScientificColors.Cyan, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
            AppStrings.STRING_KEYS.forEach { (key, enDefault) ->
                OutlinedTextField(
                    value = values[key].orEmpty(),
                    onValueChange = { values[key] = it },
                    label = { Text("$key • EN: $enDefault", fontSize = 9.sp, fontFamily = FontFamily.Monospace) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Spacer(Modifier.height(2.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Close") }
                Button(
                    onClick = {
                        val cleanCode = code.trim().lowercase()
                        val cleanName = displayName.trim().ifBlank { cleanCode.uppercase() }
                        if (cleanCode.isBlank()) {
                            onNotify("Please enter a language code first.")
                        } else {
                            onSaveAndActivate(
                                CustomLanguagePack(
                                    code = cleanCode,
                                    displayName = cleanName,
                                    isRtl = isRtl,
                                    source = sourceTag,
                                    translations = values.toMap(),
                                ),
                            )
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ScientificColors.Emerald, contentColor = ScientificColors.BgObsidian),
                    modifier = Modifier.weight(1.2f),
                ) {
                    Text("Save & Activate", fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }
        }
    }
}
