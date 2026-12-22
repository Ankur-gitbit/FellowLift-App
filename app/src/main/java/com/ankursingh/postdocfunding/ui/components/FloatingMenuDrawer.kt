package com.ankursingh.postdocfunding.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CurrencyExchange
import androidx.compose.material.icons.filled.Feedback
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ankursingh.postdocfunding.ui.theme.ScientificColors

data class FloatingMenuActions(
    val onSearch: () -> Unit,
    val onMap: () -> Unit,
    val onNetwork: () -> Unit,
    val onScanner: () -> Unit,
    val onDatasheet: () -> Unit,
    val onCompare: () -> Unit,
    val onUploadSource: () -> Unit,
    val onImportPositions: () -> Unit,
    val onAutoSync: () -> Unit,
    val onDownloads: () -> Unit,
    val onCurrencyTools: () -> Unit,
    val onProfiles: () -> Unit,
    val onHandles: () -> Unit,
    val onMyTracker: () -> Unit,
    val onLabs: () -> Unit,
    val onConferences: () -> Unit = {},
    val onGoogleAccount: () -> Unit,
    val onHelp: () -> Unit,
    val onFeedback: () -> Unit = {},
    val onSettings: () -> Unit,
)

private data class MenuEntry(
    val label: String,
    val icon: ImageVector,
    val tint: Color,
    val action: () -> Unit,
)

/**
 * Full-screen dim scrim + elevated left-anchored scrollable Quick Menu panel
 * surfacing ALL 18 FellowLift menu options from the left-side floating button!
 */
@Composable
fun FloatingMenuDrawerOverlay(
    visible: Boolean,
    compareCount: Int,
    accountSignedIn: Boolean,
    bottomOffsetDp: Int = 88,
    actions: FloatingMenuActions,
    onDismiss: () -> Unit,
) {
    AnimatedVisibility(visible = visible, enter = fadeIn(), exit = fadeOut()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0x99020612))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                ),
        )
    }

    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 14.dp, bottom = bottomOffsetDp.dp, top = 76.dp),
            contentAlignment = Alignment.BottomStart,
        ) {
            Column(
                modifier = Modifier
                    .width(278.dp)
                    .heightIn(max = 520.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(ScientificColors.BgElevated)
                    .border(1.dp, ScientificColors.Cyan.copy(alpha = 0.65f), RoundedCornerShape(16.dp))
                    .padding(10.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    "FELLOWLIFT QUICK MENU",
                    color = ScientificColors.Cyan,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.7.sp,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                )

                MenuGroupLabel("DISCOVER & VISUALIZE")
                MenuGroup(
                    listOf(
                        MenuEntry("Search & Recently Visited", Icons.Default.Search, ScientificColors.Cyan, actions.onSearch),
                        MenuEntry("Clustered Global Map", Icons.Default.Map, ScientificColors.Emerald, actions.onMap),
                        MenuEntry("Research Network Tree", Icons.Default.Hub, ScientificColors.Violet, actions.onNetwork),
                        MenuEntry("Live Open-Access Scanner", Icons.Default.Radar, ScientificColors.Violet, actions.onScanner),
                    ),
                    onDismiss = onDismiss,
                )

                HorizontalDivider(color = ScientificColors.Border, modifier = Modifier.padding(vertical = 3.dp))
                MenuGroupLabel("DATA, COMPARE & STORAGE")
                MenuGroup(
                    listOf(
                        MenuEntry("Datasheet, CSV & IST Excel", Icons.Default.TableChart, ScientificColors.Emerald, actions.onDatasheet),
                        MenuEntry(
                            if (compareCount > 0) "Side-by-Side Compare ($compareCount/10)" else "Side-by-Side Compare",
                            Icons.AutoMirrored.Filled.CompareArrows,
                            ScientificColors.Cyan,
                            actions.onCompare,
                        ),
                        MenuEntry("Add Fellowship Source", Icons.Default.AddCircleOutline, ScientificColors.Amber, actions.onUploadSource),
                        MenuEntry("Import Positions (XLSX/CSV)", Icons.Default.UploadFile, ScientificColors.Violet, actions.onImportPositions),
                        MenuEntry("Auto-Sync Schedule", Icons.Default.Sync, ScientificColors.Sky, actions.onAutoSync),
                        MenuEntry("Internet Download Center", Icons.Default.CloudDownload, ScientificColors.Sky, actions.onDownloads),
                        MenuEntry("FX Converter & Calculator", Icons.Default.CurrencyExchange, ScientificColors.Amber, actions.onCurrencyTools),
                    ),
                    onDismiss = onDismiss,
                )

                HorizontalDivider(color = ScientificColors.Border, modifier = Modifier.padding(vertical = 3.dp))
                MenuGroupLabel("PROFILES, SOCIAL & LABS")
                MenuGroup(
                    listOf(
                        MenuEntry("User Profiles & CV Upload", Icons.Default.Person, ScientificColors.Cyan, actions.onProfiles),
                        MenuEntry("Connected Social Handles", Icons.Default.Link, ScientificColors.Emerald, actions.onHandles),
                        MenuEntry("My Fellowship Tracker", Icons.Default.Checklist, ScientificColors.Emerald, actions.onMyTracker),
                        MenuEntry("Lab Matcher (40 Labs)", Icons.Default.Science, ScientificColors.Amber, actions.onLabs),
                        MenuEntry("Conferences & Profile", Icons.Default.Checklist, ScientificColors.Violet, actions.onConferences),
                    ),
                    onDismiss = onDismiss,
                )

                HorizontalDivider(color = ScientificColors.Border, modifier = Modifier.padding(vertical = 3.dp))
                MenuGroupLabel("ACCOUNT, HELP & SYSTEM")
                MenuGroup(
                    listOf(
                        MenuEntry(
                            if (accountSignedIn) "Account (Signed In)" else "Google / Email Sign In",
                            Icons.Default.AccountCircle,
                            if (accountSignedIn) ScientificColors.Emerald else ScientificColors.Sky,
                            actions.onGoogleAccount,
                        ),
                        MenuEntry("Help & Parameter Glossary", Icons.AutoMirrored.Filled.HelpOutline, ScientificColors.Amber, actions.onHelp),
                        MenuEntry("Suggestion / Feedback (GitHub)", Icons.Default.Feedback, ScientificColors.Emerald, actions.onFeedback),
                        MenuEntry("Settings, Backup & Auto-Update", Icons.Default.Settings, ScientificColors.TextSecondary, actions.onSettings),
                    ),
                    onDismiss = onDismiss,
                )
            }
        }
    }
}

@Composable
private fun MenuGroupLabel(text: String) {
    Text(
        text,
        color = ScientificColors.TextMuted,
        fontSize = 8.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.6.sp,
        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
    )
}

@Composable
private fun MenuGroup(entries: List<MenuEntry>, onDismiss: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        entries.forEach { e ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(9.dp))
                    .clickable {
                        onDismiss()
                        e.action()
                    }
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(e.icon, contentDescription = e.label, tint = e.tint, modifier = Modifier.size(18.dp))
                Text(e.label, color = ScientificColors.TextPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
