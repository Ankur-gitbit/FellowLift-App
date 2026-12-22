package com.ankursingh.postdocfunding.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Feedback
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.ankursingh.postdocfunding.ui.theme.ScientificColors
import com.ankursingh.postdocfunding.util.FeedbackRouter
import com.ankursingh.postdocfunding.util.GithubUpdater
import kotlinx.coroutines.launch

/**
 * Timestamped Suggestion & Feedback dialog routed straight to GitHub Issues
 * (`Ankur-gitbit/FellowLift-App`), with direct API posting (when token configured)
 * or pre-filled browser Issue launch + local history log.
 */
@Composable
fun FeedbackDialog(
    onNotify: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val categories = listOf("Suggestion", "Feature Request", "Bug Report", "Data Issue", "General")
    var category by remember { mutableStateOf("Suggestion") }
    var title by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var submitting by remember { mutableStateOf(false) }
    var history by remember { mutableStateOf(FeedbackRouter.loadHistory(context)) }
    val updSettings = remember { GithubUpdater.loadSettings(context) }
    val (_, previewIst) = remember(category, title) { FeedbackRouter.nowTimestamps() }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 640.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(ScientificColors.BgElevated)
                .border(1.dp, ScientificColors.BorderBright, RoundedCornerShape(16.dp))
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    Icon(Icons.Default.Feedback, contentDescription = null, tint = ScientificColors.Cyan, modifier = Modifier.size(19.dp))
                    Column {
                        Text("Suggestion & Feedback", color = ScientificColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Text("made by- Ankur Singh • ${updSettings.repo}", color = ScientificColors.Cyan, fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Default.Close, contentDescription = "Close", tint = ScientificColors.TextSecondary)
                }
            }

            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                categories.forEach { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text(cat, fontSize = 9.5.sp) },
                    )
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Short Title", fontSize = 10.sp) },
                placeholder = { Text("e.g. Add salary tax toggle for Switzerland", fontSize = 10.sp) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = message,
                onValueChange = { message = it },
                label = { Text("Suggestion / Feedback Details *", fontSize = 10.sp) },
                minLines = 3,
                maxLines = 6,
                modifier = Modifier.fillMaxWidth(),
            )

            Text(
                "Timestamp preview: $previewIst • ${if (updSettings.token.isNotBlank()) "Direct GitHub API POST enabled" else "Opens pre-filled GitHub Issue"}",
                color = ScientificColors.TextMuted,
                fontSize = 8.5.sp,
                fontFamily = FontFamily.Monospace,
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/${updSettings.repo.trim()}/issues")))
                        }
                    },
                    modifier = Modifier.weight(0.9f),
                ) { Text("Issues ↗", fontSize = 10.sp) }
                Button(
                    onClick = {
                        if (message.trim().length < 4) {
                            onNotify("Please enter your suggestion or feedback first.")
                            return@Button
                        }
                        submitting = true
                        scope.launch {
                            val res = FeedbackRouter.submitFeedback(context, category, title, message)
                            history = FeedbackRouter.loadHistory(context)
                            submitting = false
                            title = ""
                            message = ""
                            onNotify(res.note)
                            if (!res.openedViaApi) {
                                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(res.entry.githubUrl))) }
                            }
                        }
                    },
                    enabled = !submitting,
                    colors = ButtonDefaults.buttonColors(containerColor = ScientificColors.Emerald, contentColor = ScientificColors.BgObsidian),
                    modifier = Modifier.weight(1.3f),
                ) {
                    Text(if (submitting) "Sending…" else "Send to GitHub", fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                }
            }

            HorizontalDivider(color = ScientificColors.Border)
            Text("SUBMITTED HISTORY (${history.size})", color = ScientificColors.Amber, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
            if (history.isEmpty()) {
                Text("No feedback submitted yet on this device.", color = ScientificColors.TextMuted, fontSize = 10.sp)
            } else {
                history.take(10).forEach { e ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(9.dp))
                            .background(ScientificColors.BgCard)
                            .border(0.75.dp, ScientificColors.Border, RoundedCornerShape(9.dp))
                            .clickable {
                                if (e.githubUrl.startsWith("http")) {
                                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(e.githubUrl))) }
                                }
                            }
                            .padding(9.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("[${e.category}] ${e.title}", color = ScientificColors.TextPrimary, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            Spacer(Modifier.width(6.dp))
                            Text(e.status, color = ScientificColors.Emerald, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                        }
                        Text(e.message, color = ScientificColors.TextSecondary, fontSize = 9.5.sp, maxLines = 2)
                        Text("${e.timestampIst} • ${e.appVersion}", color = ScientificColors.TextMuted, fontSize = 8.sp, fontFamily = FontFamily.Monospace)
                    }
                }
            }
            Spacer(Modifier.height(2.dp))
        }
    }
}
