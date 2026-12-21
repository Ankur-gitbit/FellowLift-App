package com.ankursingh.postdocfunding.sync

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import com.ankursingh.postdocfunding.MainActivity
import com.ankursingh.postdocfunding.data.AutoSyncConfig
import com.ankursingh.postdocfunding.data.DiscoveredOpportunity
import com.ankursingh.postdocfunding.data.FundingRepository
import com.ankursingh.postdocfunding.data.FxHistoryEntry
import com.ankursingh.postdocfunding.data.ScanSourceStatus
import com.ankursingh.postdocfunding.data.SyncRunLogEntry
import com.ankursingh.postdocfunding.data.UserPrefsStore
import com.ankursingh.postdocfunding.util.ExternalIntegrations
import com.ankursingh.postdocfunding.util.InternetDownloader
import com.ankursingh.postdocfunding.util.SourceScanner
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

data class FullSyncOutcome(
    val updatedConfig: AutoSyncConfig,
    val logEntry: SyncRunLogEntry,
    val discoveredItems: List<DiscoveredOpportunity>,
    val scanStatuses: List<ScanSourceStatus>,
    val handlePosts: List<DiscoveredOpportunity>,
    val handleStatuses: List<ScanSourceStatus>,
    val fxUpdatedMap: Map<String, Double>?,
    val urgentCount: Int,
)

/**
 * Shared real-time sync engine invoked by:
 * 1. Scheduled OS `JobScheduler` (`AutoSyncJobService`) on daily / custom interval cues
 * 2. Automatic stale catch-up on app open/resume
 * 3. User-triggered `Sync Now` cues inside the UI
 */
object SyncEngine {
    private const val CHANNEL_ID = "fundiq_auto_sync"
    private const val NOTIF_ID = 4104
    private val TS_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")

    fun runFullSync(
        context: Context,
        triggerLabel: String,
    ): FullSyncOutcome {
        val prefs = UserPrefsStore(context)
        val cfg = prefs.loadAutoSyncConfig()
        val nowMs = System.currentTimeMillis()
        val ts = LocalDateTime.now().format(TS_FMT)

        val profiles = prefs.loadProfiles()
        val activeId = prefs.loadActiveProfileId()
        val activeProfile = profiles.find { it.id == activeId } ?: profiles.first()

        // Inject user's custom cue keywords cleanly into temporary query profile
        val extraKws = cfg.customKeywords
            .split(",", ";", "\n")
            .map { it.trim() }
            .filter { it.isNotBlank() }
        val scanProfile = if (extraKws.isNotEmpty()) {
            activeProfile.copy(interests = (extraKws + activeProfile.interests).distinct())
        } else activeProfile

        if (!InternetDownloader.isOnline(context)) {
            val detail = "Device offline — cached data retained."
            val log = SyncRunLogEntry(ts, triggerLabel, "Offline", 0, 0, detail)
            prefs.appendSyncRunLog(log)
            val updatedCfg = cfg.copy(lastSyncSummary = "Offline at $ts (cached)")
            prefs.saveAutoSyncConfig(updatedCfg)
            return FullSyncOutcome(
                updatedConfig = updatedCfg,
                logEntry = log,
                discoveredItems = prefs.loadLatestSyncedItems(),
                scanStatuses = emptyList(),
                handlePosts = emptyList(),
                handleStatuses = emptyList(),
                fxUpdatedMap = null,
                urgentCount = countUrgentDeadlines(context, cfg.notifyUrgentDaysThreshold),
            )
        }

        val collectedItems = mutableListOf<DiscoveredOpportunity>()
        val scanStatuses = mutableListOf<ScanSourceStatus>()
        val handlePosts = mutableListOf<DiscoveredOpportunity>()
        val handleStatuses = mutableListOf<ScanSourceStatus>()
        var fxMap: Map<String, Double>? = null
        var fxCount = 0
        var errorCount = 0

        // 1. Live Currency FX Rates
        if (cfg.syncLiveFxRates) {
            runCatching { ExternalIntegrations.fetchLiveFxToInr() }
                .onSuccess { live ->
                    fxMap = live.ratesToInr
                    fxCount = live.ratesToInr.size
                    prefs.saveFxOverrides(activeProfile.id, live.ratesToInr)
                    prefs.appendFxHistory(FxHistoryEntry(live.timestamp, live.source, live.ratesToInr))
                }
                .onFailure { errorCount++ }
        }

        // 2. Live Open-Access & Public Social Feeds
        if (cfg.syncOpenAccessFeeds) {
            runCatching { SourceScanner.scanLiveSources(scanProfile) }
                .onSuccess { res ->
                    collectedItems.addAll(res.opportunities)
                    scanStatuses.addAll(res.statuses)
                    if (res.statuses.none { it.status == "OK" }) errorCount++
                }
                .onFailure { errorCount++ }
        }

        // 3. Connected Scientific & Social Handles
        if (cfg.syncConnectedHandles) {
            val h = activeProfile.handles
            val hasAnyLive = h.orcid.isNotBlank() || h.googleScholarId.isNotBlank() || h.blueskyHandle.isNotBlank()
            if (hasAnyLive) {
                runCatching { ExternalIntegrations.syncConnectedHandles(activeProfile) }
                    .onSuccess { res ->
                        handlePosts.addAll(res.discoveredPosts)
                        handleStatuses.addAll(res.statuses)
                        collectedItems.addAll(res.discoveredPosts)
                        val updatedProf = activeProfile.copy(
                            handles = res.updatedHandles,
                            publicationsCount = maxOf(activeProfile.publicationsCount, res.updatedHandles.scholarWorksCount),
                        )
                        val nextProfs = profiles.map { if (it.id == updatedProf.id) updatedProf else it }
                        prefs.saveProfiles(nextProfs)
                    }
                    .onFailure { errorCount++ }
            }
        }

        val deduped = collectedItems.distinctBy { it.title.lowercase().take(60) }
        if (deduped.isNotEmpty()) {
            prefs.saveLatestSyncedItems(deduped)
        }

        val urgentCount = countUrgentDeadlines(context, cfg.notifyUrgentDaysThreshold)
        val statusLabel = when {
            errorCount == 0 -> "OK"
            deduped.isNotEmpty() || fxCount > 0 -> "Partial"
            else -> "Partial"
        }
        val summary = buildString {
            append("${deduped.size} items")
            if (fxCount > 0) append(" • $fxCount FX")
            if (urgentCount > 0) append(" • $urgentCount urgent")
        }
        val detail = "$triggerLabel synced $summary ($statusLabel)"
        val log = SyncRunLogEntry(ts, triggerLabel, statusLabel, deduped.size, fxCount, detail)
        prefs.appendSyncRunLog(log)

        val updatedCfg = cfg.copy(
            lastSyncEpochMs = nowMs,
            lastSyncTimestamp = ts,
            lastSyncSummary = summary,
            lastSyncItemCount = deduped.size,
        )
        prefs.saveAutoSyncConfig(updatedCfg)

        if (cfg.notifyOnNewItems && (deduped.isNotEmpty() || urgentCount > 0)) {
            postSyncNotification(
                context = context,
                title = "FellowLift Synced: $summary",
                body = if (urgentCount > 0) {
                    "$urgentCount eligible deadline(s) ≤${cfg.notifyUrgentDaysThreshold}d. Tap to review real-time updates."
                } else {
                    "Fresh open-access & handle updates are ready to import."
                },
            )
        }

        return FullSyncOutcome(
            updatedConfig = updatedCfg,
            logEntry = log,
            discoveredItems = if (deduped.isNotEmpty()) deduped else prefs.loadLatestSyncedItems(),
            scanStatuses = scanStatuses,
            handlePosts = handlePosts,
            handleStatuses = handleStatuses,
            fxUpdatedMap = fxMap,
            urgentCount = urgentCount,
        )
    }

    private fun countUrgentDeadlines(context: Context, thresholdDays: Int): Int {
        if (thresholdDays <= 0) return 0
        return runCatching {
            val ds = FundingRepository.loadDataset(context)
            ds.programs.count {
                it.eligibilityIndian == "Eligible" &&
                    it.daysToDeadline != null &&
                    it.daysToDeadline in 0..thresholdDays
            }
        }.getOrDefault(0)
    }

    private fun postSyncNotification(context: Context, title: String, body: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }
        runCatching {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val ch = NotificationChannel(
                CHANNEL_ID,
                "FellowLift Real-Time Sync & Deadlines",
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = "Alerts when daily or custom-cue syncs find fresh opportunities or urgent deadlines."
            }
            nm.createNotificationChannel(ch)

            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pi = PendingIntent.getActivity(
                context,
                0,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

            val notif = android.app.Notification.Builder(context, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_popup_sync)
                .setContentTitle(title)
                .setContentText(body)
                .setContentIntent(pi)
                .setAutoCancel(true)
                .build()
            nm.notify(NOTIF_ID, notif)
        }
    }
}
