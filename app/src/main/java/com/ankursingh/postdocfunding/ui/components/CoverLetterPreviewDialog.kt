package com.ankursingh.postdocfunding.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.ankursingh.postdocfunding.ui.theme.ScientificColors
import com.ankursingh.postdocfunding.util.Formatters

data class GeneratedCoverLetterPreview(
    val title: String,
    val fileName: String,
    val filePath: String,
    val folderPath: String,
    val bodyText: String,
)

/**
 * Full-screen Cover Letter Preview, Live Editor, Copy, Save-to-Device & Share Dialog.
 * Pops open immediately whenever the user taps "Gen Cover Letter" or "View Letter"!
 */
@Composable
fun CoverLetterPreviewDialog(
    preview: GeneratedCoverLetterPreview,
    onSaveEdits: (filePath: String, updatedText: String) -> Unit,
    onNotify: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var draftText by remember(preview.filePath, preview.bodyText) { mutableStateOf(preview.bodyText) }

    val saveFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain"),
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use {
                    it.write(draftText.toByteArray(Charsets.UTF_8))
                }
                onNotify("Saved ${preview.fileName} to device!")
            }.onFailure { e ->
                onNotify("Could not save file: ${e.message ?: "error"}")
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.96f)
                .fillMaxHeight(0.90f)
                .border(1.dp, ScientificColors.Cyan.copy(alpha = 0.7f), RoundedCornerShape(16.dp)),
            shape = RoundedCornerShape(16.dp),
            color = ScientificColors.BgObsidian,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "📝 Generated Cover Letter",
                            color = ScientificColors.Cyan,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            preview.title,
                            color = ScientificColors.TextPrimary,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            "Archived: ${preview.filePath}",
                            color = ScientificColors.TextMuted,
                            fontSize = 8.5.sp,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = ScientificColors.TextSecondary)
                    }
                }

                OutlinedTextField(
                    value = draftText,
                    onValueChange = { draftText = it },
                    label = { Text("Edit Cover Letter (auto-ready to copy/share/save)", fontSize = 10.sp) },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(ScientificColors.BgCard, RoundedCornerShape(10.dp)),
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Button(
                        onClick = { onSaveEdits(preview.filePath, draftText) },
                        colors = ButtonDefaults.buttonColors(containerColor = ScientificColors.Emerald, contentColor = ScientificColors.BgObsidian),
                        modifier = Modifier.weight(1f).height(38.dp),
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Save Edits", fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = {
                            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cb.setPrimaryClip(ClipData.newPlainText(preview.fileName, draftText))
                            onNotify("Cover letter copied to clipboard!")
                        },
                        modifier = Modifier.weight(1f).height(38.dp),
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Copy", fontSize = 10.5.sp)
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = {
                            val baseName = preview.fileName.removeSuffix(".txt")
                            saveFileLauncher.launch("${baseName}_${Formatters.backupFileTimestamp()}.txt")
                        },
                        modifier = Modifier.weight(1f).height(38.dp),
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Save File", fontSize = 10.5.sp)
                    }
                    Button(
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent.createChooser(
                                        Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_SUBJECT, preview.fileName.removeSuffix(".txt"))
                                            putExtra(Intent.EXTRA_TEXT, draftText)
                                        },
                                        "Share Cover Letter to Google Docs / Email",
                                    ),
                                )
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ScientificColors.Cyan, contentColor = ScientificColors.BgObsidian),
                        modifier = Modifier.weight(1f).height(38.dp),
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Share / Docs", fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
