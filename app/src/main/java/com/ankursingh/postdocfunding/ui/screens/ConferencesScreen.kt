package com.ankursingh.postdocfunding.ui.screens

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ankursingh.postdocfunding.data.ConferenceResearchProfile
import com.ankursingh.postdocfunding.data.ProfileItemCategory
import com.ankursingh.postdocfunding.data.ProfileSourceKind
import com.ankursingh.postdocfunding.data.ProfileSourceRecord
import com.ankursingh.postdocfunding.data.ProfileSourceStatus
import com.ankursingh.postdocfunding.data.ProvenanceItem
import com.ankursingh.postdocfunding.data.UserProfile
import com.ankursingh.postdocfunding.ui.theme.ScientificColors
import com.ankursingh.postdocfunding.util.ConferenceDiscovery
import com.ankursingh.postdocfunding.util.ConferenceDiscoveryResult
import com.ankursingh.postdocfunding.util.ConferenceEvent
import com.ankursingh.postdocfunding.util.ConferenceEventFeedback
import com.ankursingh.postdocfunding.util.ConferenceIntelligence
import com.ankursingh.postdocfunding.util.CredibilityAssessment
import com.ankursingh.postdocfunding.util.CredibilityLevel
import com.ankursingh.postdocfunding.util.IcsExporter
import com.ankursingh.postdocfunding.util.RelevanceMatch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

private enum class ConfView(val label: String) {
    RECOMMENDED("Recommended"),
    ALL("All"),
    SAVED("Saved"),
    CALENDAR("Calendar"),
    PROFILE("Profile"),
}

private data class EnrichedEvent(
    val event: ConferenceEvent,
    val credibility: CredibilityAssessment,
    val relevance: RelevanceMatch,
    val feedback: ConferenceEventFeedback,
)

@Composable
fun ConferencesScreen(
    profile: ConferenceResearchProfile,
    mainProfile: UserProfile,
    discovery: ConferenceDiscoveryResult?,
    feedbackMap: Map<String, ConferenceEventFeedback>,
    enabledSourceIds: Set<String>,
    backendUrl: String,
    isFetchingConferences: Boolean,
    isImporting: Boolean,
    bannerMessage: String?,
    defaultOrcid: String,
    onFetchLiveConferences: () -> Unit,
    onToggleSave: (String) -> Unit,
    onToggleDismiss: (String) -> Unit,
    onRate: (String, Int) -> Unit,
    onToggleTask: (eventId: String, taskId: String) -> Unit,
    onToggleReminder: (ConferenceEvent) -> Unit,
    onLinkTravelGrant: (ConferenceEvent) -> Unit,
    onToggleSource: (String) -> Unit,
    onSaveBackendUrl: (String) -> Unit,
    onImportDocUri: (Uri) -> Unit,
    onImportText: (label: String, text: String) -> Unit,
    onImportUrl: (String) -> Unit,
    onImportOrcid: (String) -> Unit,
    onAddManualItem: (ProfileItemCategory, String) -> Unit,
    onUpdateItem: (id: String, newValue: String) -> Unit,
    onToggleConfirmItem: (id: String) -> Unit,
    onDeleteItem: (id: String) -> Unit,
    onDeleteSource: (sourceId: String) -> Unit,
    onConfirmProfile: () -> Unit,
    onSetExternalConsent: (Boolean) -> Unit,
    onWipeProfile: () -> Unit,
    onDismissBanner: () -> Unit,
) {
    val context = LocalContext.current
    var activeView by remember { mutableStateOf(ConfView.RECOMMENDED) }
    var showFilters by remember { mutableStateOf(false) }
    var showSourcesDialog by remember { mutableStateOf(false) }
    var expandedIds by remember { mutableStateOf<Set<String>>(emptySet()) }

    // Filter state (type, field, dates, mode, location, cost, grant available, credibility)
    var fType by remember { mutableStateOf("All") }
    var fField by remember { mutableStateOf("") }
    var fDateMode by remember { mutableStateOf("Upcoming") } // Upcoming | All | Past
    var fMode by remember { mutableStateOf("All") } // All | In-person | Online | Hybrid | Unknown
    var fLocation by remember { mutableStateOf("") }
    var fCost by remember { mutableStateOf("All") } // All | Known | Not found
    var fGrantOnly by remember { mutableStateOf(false) }
    var fCred by remember { mutableStateOf("All") } // All | Verified | Unverified | Caution

    val allEvents = discovery?.events.orEmpty()
    val enriched = remember(allEvents, profile, mainProfile, feedbackMap) {
        allEvents.map { ev ->
            EnrichedEvent(
                event = ev,
                credibility = ConferenceIntelligence.evaluateCredibility(ev),
                relevance = ConferenceIntelligence.scoreRelevance(ev, profile, mainProfile, feedbackMap, allEvents),
                feedback = feedbackMap[ev.id] ?: ConferenceEventFeedback(),
            )
        }
    }

    val isStale = remember(discovery?.fetchedAt) {
        val raw = discovery?.fetchedAt.orEmpty()
        if (raw.isBlank()) false else runCatching {
            val dt = LocalDateTime.parse(raw, DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))
            ChronoUnit.HOURS.between(dt, LocalDateTime.now()) >= 24
        }.getOrDefault(false)
    }

    val allFailed = discovery != null && discovery.statuses.isNotEmpty() && discovery.statuses.none { it.ok }

    val availableTypes = remember(allEvents) {
        listOf("All") + allEvents.map { it.type }.distinct().sorted()
    }

    val filtered = remember(enriched, fType, fField, fDateMode, fMode, fLocation, fCost, fGrantOnly, fCred, activeView) {
        enriched.filter { item ->
            val ev = item.event
            // Hard Phase 3 rule: NEVER show Unverified or Caution events in Recommended!
            if (activeView == ConfView.RECOMMENDED) {
                if (item.credibility.level != CredibilityLevel.VERIFIED) return@filter false
                if (item.feedback.dismissed) return@filter false
            }
            if (activeView == ConfView.SAVED && !item.feedback.saved) return@filter false
            if (activeView == ConfView.CALENDAR && ev.startDate == ConferenceEvent.NOT_FOUND && ev.abstractDeadline == ConferenceEvent.NOT_FOUND) return@filter false
            if (fType != "All" && !ev.type.equals(fType, true)) return@filter false
            if (fField.isNotBlank() && !"${ev.topic} ${ev.title} ${ev.description}".contains(fField, true)) return@filter false
            if (fDateMode == "Upcoming" && ev.isPastEdition) return@filter false
            if (fDateMode == "Past" && !ev.isPastEdition) return@filter false
            if (fMode != "All" && !ev.mode.equals(fMode, true)) return@filter false
            if (fLocation.isNotBlank() && !ev.location.contains(fLocation, true)) return@filter false
            if (fCost == "Known" && ev.feesByCategory == ConferenceEvent.NOT_FOUND) return@filter false
            if (fCost == "Not found" && ev.feesByCategory != ConferenceEvent.NOT_FOUND) return@filter false
            if (fGrantOnly && ev.travelGrants == ConferenceEvent.NOT_FOUND) return@filter false
            if (fCred != "All" && !item.credibility.level.label.equals(fCred, true)) return@filter false
            true
        }.sortedWith(
            compareByDescending<EnrichedEvent> { it.feedback.saved }
                .thenBy { it.event.isPastEdition }
                .thenByDescending { it.relevance.score },
        )
    }

    val savedCount = enriched.count { it.feedback.saved }
    val recCount = enriched.count { it.credibility.level == CredibilityLevel.VERIFIED && !it.feedback.dismissed && !it.event.isPastEdition }

    fun openUrl(url: String) {
        if (url.startsWith("http://") || url.startsWith("https://")) {
            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ScientificColors.BgObsidian)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Primary View Tabs: Recommended | All | Saved | Calendar | Profile
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            ViewTabChip("Recommended ($recCount)", activeView == ConfView.RECOMMENDED) { activeView = ConfView.RECOMMENDED }
            ViewTabChip("All (${enriched.size})", activeView == ConfView.ALL) { activeView = ConfView.ALL }
            ViewTabChip("Saved ($savedCount)", activeView == ConfView.SAVED) { activeView = ConfView.SAVED }
            ViewTabChip("Calendar", activeView == ConfView.CALENDAR) { activeView = ConfView.CALENDAR }
            ViewTabChip("Profile (${profile.items.size})", activeView == ConfView.PROFILE) { activeView = ConfView.PROFILE }
        }

        // Top Action Bar (Fetch Live + Sources/Backend + Filters)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(ScientificColors.BgCard)
                .border(0.75.dp, ScientificColors.Border, RoundedCornerShape(12.dp))
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "Conferences & Seminars",
                    color = ScientificColors.TextPrimary,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    when {
                        isFetchingConferences -> "Fetching from enabled sources…"
                        discovery == null -> "Tap Fetch to discover events"
                        isStale -> "Stale cache (${discovery.fetchedAt}) — refresh recommended"
                        discovery.usedBackendUrl.isNotBlank() -> "Worker cache • ${discovery.fetchedAt}"
                        else -> "Updated ${discovery.fetchedAt} • ${allEvents.size} cached"
                    },
                    color = if (isStale) ScientificColors.Amber else ScientificColors.TextSecondary,
                    fontSize = 8.8.sp,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { showSourcesDialog = true }, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.Tune, contentDescription = "Sources & backend", tint = ScientificColors.Violet, modifier = Modifier.size(18.dp))
                }
                if (activeView != ConfView.PROFILE) {
                    IconButton(onClick = { showFilters = !showFilters }, modifier = Modifier.size(32.dp)) {
                        Icon(
                            Icons.Default.FilterList,
                            contentDescription = "Filters",
                            tint = if (showFilters) ScientificColors.Cyan else ScientificColors.TextSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                Button(
                    onClick = onFetchLiveConferences,
                    enabled = !isFetchingConferences,
                    colors = ButtonDefaults.buttonColors(containerColor = ScientificColors.Emerald, contentColor = Color(0xFF062018)),
                    shape = RoundedCornerShape(8.dp),
                ) {
                    if (isFetchingConferences) {
                        CircularProgressIndicator(modifier = Modifier.size(13.dp), strokeWidth = 2.dp, color = Color(0xFF062018))
                    } else {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(14.dp))
                    }
                    Spacer(Modifier.width(4.dp))
                    Text(if (isFetchingConferences) "…" else "Fetch", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Status / Error / Stale / Banner notices
        if (!bannerMessage.isNullOrBlank()) {
            NoticeStrip(bannerMessage, ScientificColors.Cyan, onDismiss = onDismissBanner)
        }
        if (allFailed) {
            NoticeStrip("Offline or all sources failed. Showing cached results (if any). Check connection or tap Fetch to retry.", ScientificColors.Coral)
        } else if (isStale) {
            NoticeStrip("Data is over 24 hours old. Deadlines may have changed — tap Fetch to re-verify.", ScientificColors.Amber)
        }

        // Collapsible Filters Panel
        if (showFilters && activeView != ConfView.PROFILE) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(ScientificColors.BgCard)
                    .border(0.75.dp, ScientificColors.Cyan.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                Text("FILTERS", color = ScientificColors.Cyan, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = fField, onValueChange = { fField = it }, label = { Text("Field / topic", fontSize = 9.sp) }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = fLocation, onValueChange = { fLocation = it }, label = { Text("Location", fontSize = 9.sp) }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    listOf("Upcoming", "All", "Past").forEach { d -> FilterChipPill(d, fDateMode == d) { fDateMode = d } }
                    Spacer(Modifier.width(4.dp))
                    listOf("All", "In-person", "Online", "Hybrid", "Unknown").forEach { m -> FilterChipPill("Mode: $m", fMode == m) { fMode = m } }
                }
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    availableTypes.take(6).forEach { t -> FilterChipPill("Type: $t", fType == t) { fType = t } }
                }
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    listOf("All", "Verified", "Unverified", "Caution").forEach { c -> FilterChipPill("Cred: $c", fCred == c) { fCred = c } }
                    listOf("All", "Known", "Not found").forEach { c -> FilterChipPill("Cost: $c", fCost == c) { fCost = c } }
                    FilterChipPill("Grant Only", fGrantOnly) { fGrantOnly = !fGrantOnly }
                }
                TextButton(onClick = {
                    fType = "All"; fField = ""; fDateMode = "Upcoming"; fMode = "All"; fLocation = ""; fCost = "All"; fGrantOnly = false; fCred = "All"
                }) { Text("Reset Filters", fontSize = 10.sp) }
            }
        }

        when (activeView) {
            ConfView.PROFILE -> ProfileSection(
                profile = profile,
                isImporting = isImporting,
                defaultOrcid = defaultOrcid,
                onImportDocUri = onImportDocUri,
                onImportText = onImportText,
                onImportUrl = onImportUrl,
                onImportOrcid = onImportOrcid,
                onAddManualItem = onAddManualItem,
                onUpdateItem = onUpdateItem,
                onToggleConfirmItem = onToggleConfirmItem,
                onDeleteItem = onDeleteItem,
                onDeleteSource = onDeleteSource,
                onConfirmProfile = onConfirmProfile,
                onSetExternalConsent = onSetExternalConsent,
                onWipeProfile = onWipeProfile,
            )

            ConfView.CALENDAR -> {
                val dated = filtered.filter { it.event.startDate != ConferenceEvent.NOT_FOUND || it.event.abstractDeadline != ConferenceEvent.NOT_FOUND }
                    .sortedBy {
                        val a = it.event.abstractDeadline
                        if (a != ConferenceEvent.NOT_FOUND) a else it.event.startDate
                    }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "UPCOMING TIMELINE (${dated.size})",
                        color = ScientificColors.Violet,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    val savedEvents = enriched.filter { it.feedback.saved }.map { it.event }
                    if (savedEvents.isNotEmpty()) {
                        OutlinedButton(
                            onClick = { IcsExporter.shareIcs(context, "FellowLift_Saved_Conferences.ics", savedEvents) },
                            shape = RoundedCornerShape(8.dp),
                        ) {
                            Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Export Saved .ics", fontSize = 9.5.sp)
                        }
                    }
                }
                Text(
                    "Time zones are displayed explicitly on every row. Missing time zones are labeled \"Not found\".",
                    color = ScientificColors.TextMuted,
                    fontSize = 8.5.sp,
                )
                if (dated.isEmpty()) {
                    EmptyCard(if (discovery == null) "Tap Fetch to load conference dates." else "No dated events match your current filters.")
                } else {
                    dated.forEach { item ->
                        val ev = item.event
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
                                Text(ev.title, color = ScientificColors.TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                Text(if (ev.isPastEdition) "PAST" else "TZ: ${ev.timeZone}", color = if (ev.timeZone == ConferenceEvent.NOT_FOUND) ScientificColors.Amber else ScientificColors.Cyan, fontSize = 8.2.sp, fontWeight = FontWeight.Bold)
                            }
                            Text("Event: ${ev.startDate} → ${ev.endDate} • ${ev.location}", color = ScientificColors.TextSecondary, fontSize = 9.sp)
                            Text("Abstract: ${ev.abstractDeadline} | Reg: ${ev.registrationDeadline}", color = ScientificColors.TextMuted, fontSize = 8.6.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(onClick = { IcsExporter.shareIcs(context, "${ev.id}.ics", listOf(ev)) }) {
                                    Text("Export .ics", fontSize = 9.5.sp)
                                }
                                if (ev.officialUrl.startsWith("http")) {
                                    TextButton(onClick = { openUrl(ev.officialUrl) }) {
                                        Text("Official Site ↗", fontSize = 9.5.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                if (activeView == ConfView.RECOMMENDED) {
                    Text(
                        "Only Verified events appear here (Unverified & Caution are shown under All, never recommended). Credibility and Relevance are scored separately.",
                        color = ScientificColors.TextMuted,
                        fontSize = 8.5.sp,
                        lineHeight = 11.5.sp,
                    )
                }
                if (activeView == ConfView.SAVED && savedCount > 0) {
                    val savedEvents = enriched.filter { it.feedback.saved }.map { it.event }
                    OutlinedButton(
                        onClick = { IcsExporter.shareIcs(context, "FellowLift_Saved_Conferences.ics", savedEvents) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(9.dp),
                    ) {
                        Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Export All $savedCount Saved Event(s) to .ics Calendar", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
                if (isFetchingConferences && filtered.isEmpty()) {
                    Row(modifier = Modifier.fillMaxWidth().padding(20.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = ScientificColors.Cyan)
                        Spacer(Modifier.width(8.dp))
                        Text("Scanning public conference APIs…", color = ScientificColors.Cyan, fontSize = 11.sp)
                    }
                } else if (filtered.isEmpty()) {
                    EmptyCard(
                        when {
                            discovery == null -> "No conference data fetched yet. Tap Fetch above to discover conferences and seminars matching your profile."
                            activeView == ConfView.SAVED -> "No saved events yet. Bookmark any event from Recommended or All to generate a backward-counted planner."
                            activeView == ConfView.RECOMMENDED -> "No Verified events matched these filters. Switch to All to inspect Unverified / Caution entries or relax filters."
                            else -> "No events match your current filters."
                        },
                    )
                } else {
                    filtered.take(40).forEach { item ->
                        EnrichedEventCard(
                            item = item,
                            expanded = item.event.id in expandedIds,
                            showPlanner = activeView == ConfView.SAVED,
                            onToggleExpand = {
                                expandedIds = if (item.event.id in expandedIds) expandedIds - item.event.id else expandedIds + item.event.id
                            },
                            onToggleSave = { onToggleSave(item.event.id) },
                            onToggleDismiss = { onToggleDismiss(item.event.id) },
                            onRate = { s -> onRate(item.event.id, s) },
                            onToggleTask = { tid -> onToggleTask(item.event.id, tid) },
                            onToggleReminder = { onToggleReminder(item.event) },
                            onLinkTravelGrant = { onLinkTravelGrant(item.event) },
                            onExportIcs = { IcsExporter.shareIcs(context, "${item.event.id}.ics", listOf(item.event)) },
                            onOpenUrl = ::openUrl,
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(84.dp))
    }

    if (showSourcesDialog) {
        var backendDraft by remember(backendUrl) { mutableStateOf(backendUrl) }
        AlertDialog(
            onDismissRequest = { showSourcesDialog = false },
            title = { Text("Sources & Backend", fontSize = 14.sp, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text("Configurable per-discipline sources (zero API keys in client code):", fontSize = 9.5.sp, color = ScientificColors.TextSecondary)
                    ConferenceDiscovery.DEFAULT_SOURCES.forEach { src ->
                        val on = src.id in enabledSourceIds
                        Row(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(ScientificColors.BgElevated).padding(7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(src.name, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = ScientificColors.TextPrimary)
                                Text("${src.discipline} • ${src.accessMethod} • ${src.cost} • ${src.rateLimit}", fontSize = 8.sp, color = ScientificColors.TextMuted)
                            }
                            Switch(checked = on, onCheckedChange = { onToggleSource(src.id) })
                        }
                    }
                    HorizontalDivider(color = ScientificColors.Border)
                    Text("Optional Cloudflare Worker Backend URL (for server-side caching & deadline-change tracking):", fontSize = 9.sp, color = ScientificColors.TextSecondary)
                    OutlinedTextField(
                        value = backendDraft,
                        onValueChange = { backendDraft = it },
                        label = { Text("https://...workers.dev (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (discovery != null && discovery.statuses.isNotEmpty()) {
                        HorizontalDivider(color = ScientificColors.Border)
                        Text("Last Fetch Status:", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = ScientificColors.Cyan)
                        discovery.statuses.forEach { st ->
                            Text("• ${st.sourceName}: ${if (st.ok) "OK (${st.count})" else "ERR"} — ${st.detail}", fontSize = 8.2.sp, color = if (st.ok) ScientificColors.Emerald else ScientificColors.Coral)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onSaveBackendUrl(backendDraft)
                    showSourcesDialog = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showSourcesDialog = false }) { Text("Close") } },
        )
    }
}

@Composable
private fun EnrichedEventCard(
    item: EnrichedEvent,
    expanded: Boolean,
    showPlanner: Boolean,
    onToggleExpand: () -> Unit,
    onToggleSave: () -> Unit,
    onToggleDismiss: () -> Unit,
    onRate: (Int) -> Unit,
    onToggleTask: (String) -> Unit,
    onToggleReminder: () -> Unit,
    onLinkTravelGrant: () -> Unit,
    onExportIcs: () -> Unit,
    onOpenUrl: (String) -> Unit,
) {
    val ev = item.event
    val cred = item.credibility
    val rel = item.relevance
    val fb = item.feedback

    val credColor = when (cred.level) {
        CredibilityLevel.VERIFIED -> ScientificColors.Emerald
        CredibilityLevel.UNVERIFIED -> ScientificColors.Amber
        CredibilityLevel.CAUTION -> ScientificColors.Coral
    }
    val credBg = when (cred.level) {
        CredibilityLevel.VERIFIED -> ScientificColors.EmeraldDim
        CredibilityLevel.UNVERIFIED -> ScientificColors.AmberDim
        CredibilityLevel.CAUTION -> ScientificColors.CoralDim
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(ScientificColors.BgCard)
            .border(0.85.dp, if (expanded) ScientificColors.Cyan else if (fb.saved) ScientificColors.Emerald.copy(alpha = 0.55f) else ScientificColors.Border, RoundedCornerShape(12.dp))
            .clickable(onClick = onToggleExpand)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
            Text(
                "${if (expanded) "▾" else "▸"} ${ev.title}",
                color = ScientificColors.TextPrimary,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f).padding(end = 6.dp),
            )
            IconButton(onClick = onToggleSave, modifier = Modifier.size(26.dp)) {
                Icon(
                    if (fb.saved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                    contentDescription = "Save",
                    tint = if (fb.saved) ScientificColors.Emerald else ScientificColors.TextMuted,
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        // STRICT SEPARATION: Credibility badge vs Relevance score badge
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            BadgePill("Credibility: ${cred.level.label}", credColor, credBg)
            BadgePill("Relevance: ${rel.score}/100", ScientificColors.Cyan, ScientificColors.CyanDim)
            if (ev.isPastEdition) BadgePill("PAST", ScientificColors.TextMuted, ScientificColors.BgHeader)
            if (ev.deadlineChangedFlag) BadgePill("DEADLINE CHANGED", ScientificColors.Coral, ScientificColors.CoralDim)
        }

        Text(
            "${ev.type} • ${ev.startDate}${if (ev.endDate != ev.startDate && ev.endDate != ConferenceEvent.NOT_FOUND) " → ${ev.endDate}" else ""} • ${ev.location} • ${ev.mode}",
            color = ScientificColors.TextSecondary,
            fontSize = 9.2.sp,
        )

        if (rel.citations.isNotEmpty()) {
            Text("Why matched: ${rel.citations.joinToString(" • ")}", color = ScientificColors.Cyan, fontSize = 8.6.sp, lineHeight = 11.5.sp)
        }

        // Interactive 1–5 star rating + Dismiss row
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(1.dp)) {
                for (s in 1..5) {
                    Icon(
                        Icons.Default.Star,
                        contentDescription = "Rate $s stars",
                        tint = if (s <= fb.rating) ScientificColors.Amber else ScientificColors.BorderBright,
                        modifier = Modifier.size(17.dp).clickable { onRate(s) },
                    )
                }
            }
            Text(
                if (fb.dismissed) "Dismissed (tap to restore)" else "Dismiss",
                color = if (fb.dismissed) ScientificColors.Amber else ScientificColors.TextMuted,
                fontSize = 8.8.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.clickable { onToggleDismiss() }.padding(horizontal = 4.dp),
            )
        }

        if (expanded || showPlanner) {
            HorizontalDivider(color = ScientificColors.Border.copy(alpha = 0.6f), modifier = Modifier.padding(vertical = 2.dp))
            EventKv("Organiser", ev.organiser)
            EventKv("Dates", "${ev.startDate}${if (ev.endDate != ConferenceEvent.NOT_FOUND) " to ${ev.endDate}" else ""}")
            EventKv("Time Zone", ev.timeZone)
            EventKv("Location / Mode", "${ev.location} (${ev.mode})")
            EventKv("Abstract Deadline", if (ev.deadlineChangedFlag && ev.previousDeadline.isNotBlank()) "${ev.abstractDeadline} (was ${ev.previousDeadline})" else ev.abstractDeadline)
            EventKv("Registration Deadline", ev.registrationDeadline)
            EventKv("Fees by Category", ev.feesByCategory)
            EventKv("Travel Grants", ev.travelGrants)
            EventKv("Source", ev.sourceName)
            EventKv("Last Verified", ev.lastVerifiedDate)

            // Phase 3: Credibility Evidence Block
            Column(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(ScientificColors.BgElevated).padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text("CREDIBILITY EVIDENCE (${cred.level.label.uppercase()})", color = credColor, fontSize = 8.5.sp, fontWeight = FontWeight.Bold)
                cred.reasons.forEach { r -> Text("• $r", color = ScientificColors.TextSecondary, fontSize = 8.3.sp, lineHeight = 11.sp) }
                EventKv("Society / Organiser", cred.societyOrganiser)
                EventKv("Past Editions", cred.pastEditionsEvidence)
                EventKv("Programme Committee", cred.programmeCommittee)
                EventKv("Review Process", cred.reviewProcess)
                EventKv("Proceedings Indexing", cred.proceedingsIndexing)
                EventKv("Field Ranking", cred.fieldRanking)
            }

            // Phase 4: Feasibility & Stage Fit
            Column(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(ScientificColors.BgElevated).padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text("FIT & FEASIBILITY", color = ScientificColors.Cyan, fontSize = 8.5.sp, fontWeight = FontWeight.Bold)
                Text("Stage: ${rel.stageFit}", color = ScientificColors.TextSecondary, fontSize = 8.3.sp)
                rel.feasibilityNotes.forEach { n -> Text("• $n", color = ScientificColors.TextSecondary, fontSize = 8.3.sp, lineHeight = 11.sp) }
            }

            // Phase 5: Backward-Counted Planner (always shown in Saved or when saved+expanded)
            if (fb.saved || showPlanner) {
                val tasks = ConferenceIntelligence.buildPlannerTasks(ev)
                Column(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(ScientificColors.BgElevated).padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text("PLANNER (BACKWARD-COUNTED MILESTONES)", color = ScientificColors.Violet, fontSize = 8.5.sp, fontWeight = FontWeight.Bold)
                    tasks.forEach { t ->
                        val done = t.id in fb.completedTaskIds
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable { onToggleTask(t.id) }.padding(vertical = 2.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = if (done) ScientificColors.Emerald else ScientificColors.TextMuted,
                                modifier = Modifier.size(14.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text("[${t.phase}] ${t.label}", color = if (done) ScientificColors.TextMuted else ScientificColors.TextPrimary, fontSize = 8.8.sp, fontWeight = FontWeight.SemiBold)
                                Text("Due: ${t.dueDate} • ${t.basisNote}", color = if (t.dueDate == ConferenceEvent.NOT_FOUND) ScientificColors.Amber else ScientificColors.TextMuted, fontSize = 7.9.sp)
                            }
                        }
                    }
                }
            }

            // Action chips: Official URL, Reminder, .ics, Link Travel Grant to Funding
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (ev.officialUrl.startsWith("http")) {
                    ActionChip("Official Site", Icons.AutoMirrored.Filled.OpenInNew, ScientificColors.Cyan) { onOpenUrl(ev.officialUrl) }
                }
                ActionChip(
                    if (fb.reminderEnabled) "Reminder ON" else "Remind Me",
                    if (fb.reminderEnabled) Icons.Default.Notifications else Icons.Default.NotificationsOff,
                    if (fb.reminderEnabled) ScientificColors.Emerald else ScientificColors.Amber,
                    onToggleReminder,
                )
                ActionChip("Export .ics", Icons.Default.CalendarMonth, ScientificColors.Violet, onExportIcs)
                ActionChip(
                    if (fb.linkedTravelGrant) "Grant Linked ✓" else "Track Travel Grant",
                    Icons.Default.Add,
                    ScientificColors.Emerald,
                    onLinkTravelGrant,
                )
            }
        }
    }
}

@Composable
private fun ProfileSection(
    profile: ConferenceResearchProfile,
    isImporting: Boolean,
    defaultOrcid: String,
    onImportDocUri: (Uri) -> Unit,
    onImportText: (label: String, text: String) -> Unit,
    onImportUrl: (String) -> Unit,
    onImportOrcid: (String) -> Unit,
    onAddManualItem: (ProfileItemCategory, String) -> Unit,
    onUpdateItem: (id: String, newValue: String) -> Unit,
    onToggleConfirmItem: (id: String) -> Unit,
    onDeleteItem: (id: String) -> Unit,
    onDeleteSource: (sourceId: String) -> Unit,
    onConfirmProfile: () -> Unit,
    onSetExternalConsent: (Boolean) -> Unit,
    onWipeProfile: () -> Unit,
) {
    val docPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> if (uri != null) onImportDocUri(uri) }
    var showUrlDialog by remember { mutableStateOf(false) }
    var showOrcidDialog by remember { mutableStateOf(false) }
    var showPasteDialog by remember { mutableStateOf(false) }
    var showManualDialog by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<ProvenanceItem?>(null) }
    var showWipeConfirm by remember { mutableStateOf(false) }
    var showConsentConfirm by remember { mutableStateOf(false) }
    var selectedCategoryFilter by remember { mutableStateOf<ProfileItemCategory?>(null) }

    val confirmedCount = profile.confirmedItems().size
    val totalCount = profile.items.size
    val ready = profile.readyForMatching()
    val accent = when { ready -> ScientificColors.Emerald; totalCount > 0 -> ScientificColors.Amber; else -> ScientificColors.Cyan }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Column(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(ScientificColors.BgCard).border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(12.dp)).padding(11.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Icon(if (ready) Icons.Default.VerifiedUser else Icons.Default.PrivacyTip, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                    Text("Research Profile", color = ScientificColors.TextPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                }
                BadgePill(when { ready -> "CONFIRMED"; totalCount > 0 -> "REVIEW NEEDED"; else -> "EMPTY" }, accent, ScientificColors.BgElevated)
            }
            Text(
                when {
                    ready -> "$confirmedCount confirmed item(s) across ${profile.sources.size} source(s) (${profile.confirmedAt})."
                    totalCount > 0 -> "$totalCount item(s) ($confirmedCount confirmed). Review provenance, edit, and confirm before use."
                    else -> "Add a CV (PDF/DOCX), document, public URL, ORCID iD, or manual entries. All disciplines (BSc → Faculty) supported."
                },
                color = ScientificColors.TextSecondary, fontSize = 9.8.sp, lineHeight = 13.sp,
            )
            if (isImporting) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = ScientificColors.Cyan)
                    Text("Extracting locally (data-only mode)…", color = ScientificColors.Cyan, fontSize = 9.5.sp)
                }
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(ScientificColors.BgCard).border(0.75.dp, ScientificColors.Border, RoundedCornerShape(12.dp)).padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text("ADD SOURCES", color = ScientificColors.Cyan, fontSize = 9.sp, fontWeight = FontWeight.Bold)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ActionTile("Upload CV/Doc", "PDF, DOCX, TXT", Icons.Default.UploadFile, ScientificColors.Cyan, Modifier.weight(1f)) {
                    docPicker.launch(arrayOf("application/pdf", "application/vnd.openxmlformats-officedocument.wordprocessingml.document", "text/plain", "text/markdown", "*/*"))
                }
                ActionTile("Website URL", "Public only", Icons.Default.Link, ScientificColors.Violet, Modifier.weight(1f)) { showUrlDialog = true }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ActionTile("ORCID iD", "Public works", Icons.Default.VerifiedUser, ScientificColors.Emerald, Modifier.weight(1f)) { showOrcidDialog = true }
                ActionTile("Paste Text", "Bio / Abstract", Icons.Default.Edit, ScientificColors.Amber, Modifier.weight(1f)) { showPasteDialog = true }
                ActionTile("Manual Add", "Any field", Icons.Default.Add, ScientificColors.Sky, Modifier.weight(1f)) { showManualDialog = true }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(11.dp)).background(ScientificColors.BgCard).border(0.75.dp, if (profile.consent.allowExternalModel) ScientificColors.Amber else ScientificColors.Border, RoundedCornerShape(11.dp)).padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("External AI Model Consent", color = ScientificColors.TextPrimary, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                Text(if (profile.consent.allowExternalModel) "ON (${profile.consent.consentGrantedAt}) — backend secret required" else "OFF (default) — local-only extraction", color = ScientificColors.TextSecondary, fontSize = 8.5.sp)
            }
            Switch(checked = profile.consent.allowExternalModel, onCheckedChange = { if (it) showConsentConfirm = true else onSetExternalConsent(false) })
        }

        if (profile.sources.isNotEmpty()) {
            Column(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(ScientificColors.BgCard).border(0.75.dp, ScientificColors.Border, RoundedCornerShape(12.dp)).padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text("IMPORTED SOURCES (${profile.sources.size})", color = ScientificColors.Violet, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                profile.sources.forEach { src -> SourceRecordRow(src = src, onDelete = { onDeleteSource(src.id) }) }
            }
        }

        if (profile.items.isNotEmpty()) {
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                FilterChipPill("All (${profile.items.size})", selectedCategoryFilter == null) { selectedCategoryFilter = null }
                ProfileItemCategory.entries.forEach { cat ->
                    val cnt = profile.itemsIn(cat).size
                    if (cnt > 0) FilterChipPill("${cat.shortLabel} ($cnt)", selectedCategoryFilter == cat) { selectedCategoryFilter = if (selectedCategoryFilter == cat) null else cat }
                }
            }
            val cats = if (selectedCategoryFilter != null) listOf(selectedCategoryFilter!!) else ProfileItemCategory.entries
            cats.forEach { cat ->
                val list = profile.itemsIn(cat)
                if (list.isNotEmpty()) {
                    Column(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(ScientificColors.BgCard).border(0.75.dp, ScientificColors.Border, RoundedCornerShape(12.dp)).padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Text(cat.label.uppercase(), color = ScientificColors.Cyan, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        list.forEach { item ->
                            ProvenanceItemRow(item, { onToggleConfirmItem(item.id) }, { editingItem = item }, { onDeleteItem(item.id) })
                        }
                    }
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = onConfirmProfile,
                enabled = profile.items.isNotEmpty(),
                colors = ButtonDefaults.buttonColors(containerColor = ScientificColors.Emerald, contentColor = Color(0xFF062018)),
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(9.dp),
            ) {
                Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(5.dp))
                Text(if (profile.isConfirmed) "Re-Confirm Profile" else "Confirm Profile", fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
            }
            OutlinedButton(onClick = { showWipeConfirm = true }, enabled = profile.items.isNotEmpty() || profile.sources.isNotEmpty(), shape = RoundedCornerShape(9.dp)) {
                Text("Delete All", color = ScientificColors.Coral, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
        }
    }

    if (showUrlDialog) {
        var u by remember { mutableStateOf("") }
        AlertDialog(onDismissRequest = { showUrlDialog = false }, title = { Text("Fetch Public Website URL", fontSize = 13.5.sp, fontWeight = FontWeight.Bold) },
            text = { OutlinedTextField(u, { u = it }, label = { Text("https://...") }, singleLine = true, modifier = Modifier.fillMaxWidth()) },
            confirmButton = { TextButton(onClick = { if (u.isNotBlank()) onImportUrl(u.trim()); showUrlDialog = false }) { Text("Fetch") } },
            dismissButton = { TextButton(onClick = { showUrlDialog = false }) { Text("Cancel") } })
    }
    if (showOrcidDialog) {
        var oid by remember { mutableStateOf(defaultOrcid) }
        AlertDialog(onDismissRequest = { showOrcidDialog = false }, title = { Text("Import from ORCID iD", fontSize = 13.5.sp, fontWeight = FontWeight.Bold) },
            text = { OutlinedTextField(oid, { oid = it }, label = { Text("0000-0000-0000-0000") }, singleLine = true, modifier = Modifier.fillMaxWidth()) },
            confirmButton = { TextButton(onClick = { if (oid.isNotBlank()) onImportOrcid(oid.trim()); showOrcidDialog = false }) { Text("Import") } },
            dismissButton = { TextButton(onClick = { showOrcidDialog = false }) { Text("Cancel") } })
    }
    if (showPasteDialog) {
        var lbl by remember { mutableStateOf("Pasted CV / Bio") }
        var txt by remember { mutableStateOf("") }
        AlertDialog(onDismissRequest = { showPasteDialog = false }, title = { Text("Paste CV / Bio", fontSize = 13.5.sp, fontWeight = FontWeight.Bold) },
            text = { Column(verticalArrangement = Arrangement.spacedBy(6.dp)) { OutlinedTextField(lbl, { lbl = it }, label = { Text("Source label") }, singleLine = true, modifier = Modifier.fillMaxWidth()); OutlinedTextField(txt, { txt = it }, label = { Text("Text (data only)") }, minLines = 4, modifier = Modifier.fillMaxWidth()) } },
            confirmButton = { TextButton(onClick = { if (txt.isNotBlank()) onImportText(lbl, txt); showPasteDialog = false }) { Text("Extract") } },
            dismissButton = { TextButton(onClick = { showPasteDialog = false }) { Text("Cancel") } })
    }
    if (showManualDialog) {
        var cat by remember { mutableStateOf(ProfileItemCategory.INTEREST) }
        var v by remember { mutableStateOf("") }
        AlertDialog(onDismissRequest = { showManualDialog = false }, title = { Text("Add Manual Item", fontSize = 13.5.sp, fontWeight = FontWeight.Bold) },
            text = { Column(verticalArrangement = Arrangement.spacedBy(6.dp)) { Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) { ProfileItemCategory.entries.forEach { c -> FilterChipPill(c.shortLabel, cat == c) { cat = c } } }; OutlinedTextField(v, { v = it }, label = { Text("Value") }, modifier = Modifier.fillMaxWidth()) } },
            confirmButton = { TextButton(onClick = { if (v.isNotBlank()) onAddManualItem(cat, v.trim()); showManualDialog = false }) { Text("Add") } },
            dismissButton = { TextButton(onClick = { showManualDialog = false }) { Text("Cancel") } })
    }
    editingItem?.let { it ->
        var v by remember(it.id) { mutableStateOf(it.value) }
        AlertDialog(onDismissRequest = { editingItem = null }, title = { Text("Edit ${it.category.shortLabel}", fontSize = 13.5.sp, fontWeight = FontWeight.Bold) },
            text = { OutlinedTextField(v, { v = it }, modifier = Modifier.fillMaxWidth()) },
            confirmButton = { TextButton(onClick = { if (v.isNotBlank()) onUpdateItem(it.id, v.trim()); editingItem = null }) { Text("Save") } },
            dismissButton = { TextButton(onClick = { editingItem = null }) { Text("Cancel") } })
    }
    if (showConsentConfirm) {
        AlertDialog(onDismissRequest = { showConsentConfirm = false }, title = { Text("Allow External Model Extraction?", fontSize = 13.5.sp, fontWeight = FontWeight.Bold) },
            text = { Text("Sanitized excerpts (marked as untrusted data) may be sent to your configured server-side Worker endpoint. Zero API keys live in this app. Revoke anytime.", fontSize = 10.sp) },
            confirmButton = { TextButton(onClick = { onSetExternalConsent(true); showConsentConfirm = false }) { Text("I Consent", color = ScientificColors.Amber) } },
            dismissButton = { TextButton(onClick = { showConsentConfirm = false }) { Text("Keep Local") } })
    }
    if (showWipeConfirm) {
        AlertDialog(onDismissRequest = { showWipeConfirm = false }, title = { Text("Delete Entire Research Profile?", fontSize = 13.5.sp, fontWeight = FontWeight.Bold) },
            text = { Text("Permanently removes profile items, sources, and cached conference data. Fellowships & Positions are untouched.", fontSize = 10.sp) },
            confirmButton = { TextButton(onClick = { onWipeProfile(); showWipeConfirm = false }) { Text("Delete", color = ScientificColors.Coral) } },
            dismissButton = { TextButton(onClick = { showWipeConfirm = false }) { Text("Cancel") } })
    }
}

@Composable
private fun ViewTabChip(label: String, active: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(if (active) ScientificColors.CyanDim else ScientificColors.BgCard)
            .border(0.85.dp, if (active) ScientificColors.Cyan else ScientificColors.Border, RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
    ) {
        Text(label, color = if (active) ScientificColors.Cyan else ScientificColors.TextSecondary, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun BadgePill(label: String, color: Color, bg: Color) {
    Box(modifier = Modifier.clip(RoundedCornerShape(5.dp)).background(bg).padding(horizontal = 6.dp, vertical = 2.dp)) {
        Text(label, color = color, fontSize = 8.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun ActionChip(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, tint: Color, onClick: () -> Unit) {
    Row(
        modifier = Modifier.clip(RoundedCornerShape(7.dp)).background(ScientificColors.BgElevated).border(0.75.dp, tint.copy(alpha = 0.5f), RoundedCornerShape(7.dp)).clickable(onClick = onClick).padding(horizontal = 8.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(12.dp))
        Text(label, color = tint, fontSize = 8.5.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun NoticeStrip(text: String, color: Color, onDismiss: (() -> Unit)? = null) {
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(ScientificColors.BgElevated).border(0.75.dp, color.copy(alpha = 0.55f), RoundedCornerShape(8.dp)).padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(text, color = ScientificColors.TextPrimary, fontSize = 9.2.sp, modifier = Modifier.weight(1f))
        if (onDismiss != null) {
            Icon(Icons.Default.Close, contentDescription = "Dismiss", tint = color, modifier = Modifier.size(14.dp).clickable { onDismiss() })
        }
    }
}

@Composable
private fun EmptyCard(text: String) {
    Box(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(ScientificColors.BgElevated).border(0.75.dp, ScientificColors.Border, RoundedCornerShape(12.dp)).padding(16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = ScientificColors.TextSecondary, fontSize = 10.sp)
    }
}

@Composable
private fun FilterChipPill(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier.clip(RoundedCornerShape(999.dp)).background(if (selected) ScientificColors.VioletDim else ScientificColors.BgElevated).border(0.75.dp, if (selected) ScientificColors.Violet else ScientificColors.Border, RoundedCornerShape(999.dp)).clickable(onClick = onClick).padding(horizontal = 9.dp, vertical = 4.dp),
    ) {
        Text(label, color = if (selected) ScientificColors.Violet else ScientificColors.TextSecondary, fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun ActionTile(title: String, subtitle: String, icon: androidx.compose.ui.graphics.vector.ImageVector, tint: Color, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Column(
        modifier = modifier.clip(RoundedCornerShape(10.dp)).background(ScientificColors.BgElevated).border(0.75.dp, tint.copy(alpha = 0.4f), RoundedCornerShape(10.dp)).clickable(onClick = onClick).padding(horizontal = 6.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Icon(icon, contentDescription = title, tint = tint, modifier = Modifier.size(16.dp))
        Text(title, color = ScientificColors.TextPrimary, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        Text(subtitle, color = ScientificColors.TextMuted, fontSize = 7.8.sp, maxLines = 1)
    }
}

@Composable
private fun SourceRecordRow(src: ProfileSourceRecord, onDelete: () -> Unit) {
    val badgeColor = when (src.status) {
        ProfileSourceStatus.PARSED -> ScientificColors.Emerald
        ProfileSourceStatus.PARTIAL -> ScientificColors.Amber
        else -> ScientificColors.Coral
    }
    Column(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(9.dp)).background(ScientificColors.BgElevated).border(0.75.dp, badgeColor.copy(alpha = 0.45f), RoundedCornerShape(9.dp)).padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text("[${src.kind.badge}] ${src.label}", color = ScientificColors.TextPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), maxLines = 1)
            Text(src.status.label, color = badgeColor, fontSize = 8.2.sp, fontWeight = FontWeight.Bold)
            IconButton(onClick = onDelete, modifier = Modifier.size(22.dp)) {
                Icon(Icons.Default.Delete, contentDescription = "Delete source", tint = ScientificColors.Coral, modifier = Modifier.size(13.dp))
            }
        }
        if (src.statusDetail.isNotBlank()) Text(src.statusDetail, color = ScientificColors.TextSecondary, fontSize = 8.5.sp)
        if (src.instructionWarning.isNotBlank()) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Icon(Icons.Default.Warning, contentDescription = null, tint = ScientificColors.Amber, modifier = Modifier.size(11.dp))
                Text(src.instructionWarning, color = ScientificColors.Amber, fontSize = 8.2.sp)
            }
        }
    }
}

@Composable
private fun ProvenanceItemRow(item: ProvenanceItem, onToggleConfirm: () -> Unit, onEdit: () -> Unit, onDelete: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(9.dp)).background(ScientificColors.BgElevated).border(0.75.dp, if (item.confirmed) ScientificColors.Emerald.copy(alpha = 0.55f) else ScientificColors.Border, RoundedCornerShape(9.dp)).padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.SpaceBetween) {
            Text(item.value, color = ScientificColors.TextPrimary, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f).padding(end = 4.dp))
            Row {
                IconButton(onClick = onToggleConfirm, modifier = Modifier.size(24.dp)) { Icon(Icons.Default.CheckCircle, null, tint = if (item.confirmed) ScientificColors.Emerald else ScientificColors.TextMuted, modifier = Modifier.size(15.dp)) }
                IconButton(onClick = onEdit, modifier = Modifier.size(24.dp)) { Icon(Icons.Default.Edit, null, tint = ScientificColors.Cyan, modifier = Modifier.size(14.dp)) }
                IconButton(onClick = onDelete, modifier = Modifier.size(24.dp)) { Icon(Icons.Default.Delete, null, tint = ScientificColors.Coral, modifier = Modifier.size(14.dp)) }
            }
        }
        Text("[${item.sourceKind.badge}] ${item.sourceLabel}${if (item.editedByUser) " • edited" else ""}", color = ScientificColors.TextMuted, fontSize = 8.2.sp)
        if (item.excerpt.isNotBlank() && item.excerpt != item.value) Text("“${item.excerpt}”", color = ScientificColors.TextSecondary, fontSize = 8.2.sp, maxLines = 2)
    }
}

@Composable
private fun EventKv(label: String, value: String) {
    val missing = value == ConferenceEvent.NOT_FOUND
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = ScientificColors.TextMuted, fontSize = 8.3.sp, fontWeight = FontWeight.SemiBold)
        Text(value, color = if (missing) ScientificColors.Amber else ScientificColors.TextPrimary, fontSize = 8.3.sp, fontWeight = if (missing) FontWeight.Normal else FontWeight.SemiBold, maxLines = 2)
    }
}
