package com.ankursingh.postdocfunding.data

enum class SyncFrequency(val label: String, val intervalMinutes: Long) {
    EVERY_6H("Every 6h", 6 * 60L),
    TWICE_DAILY("Twice Daily", 12 * 60L),
    DAILY("Daily (24h)", 24 * 60L),
    WEEKLY("Weekly (7d)", 7 * 24 * 60L),
    MANUAL_ONLY("Manual Only", 0L),
}

data class AutoSyncConfig(
    val enabled: Boolean = true,
    val frequency: SyncFrequency = SyncFrequency.DAILY,
    val preferredHour: Int = 8,
    val preferredMinute: Int = 0,
    val wifiOnly: Boolean = false,
    val syncOpenAccessFeeds: Boolean = true,
    val syncLiveFxRates: Boolean = true,
    val syncConnectedHandles: Boolean = true,
    val syncOnAppOpenIfStale: Boolean = true,
    val notifyOnNewItems: Boolean = true,
    val notifyUrgentDaysThreshold: Int = 30, // 0 = disabled
    val customKeywords: String = "",
    val lastSyncEpochMs: Long = 0L,
    val lastSyncTimestamp: String = "Never",
    val lastSyncSummary: String = "Tap Sync Now or wait for daily cue",
    val lastSyncItemCount: Int = 0,
) {
    fun formattedCueTime(): String =
        "%02d:%02d".format(preferredHour.coerceIn(0, 23), preferredMinute.coerceIn(0, 59))

    fun isStale(nowMs: Long = System.currentTimeMillis()): Boolean {
        if (frequency == SyncFrequency.MANUAL_ONLY || !syncOnAppOpenIfStale) return false
        if (lastSyncEpochMs <= 0L) return true
        val thresholdMs = frequency.intervalMinutes * 60_000L
        return (nowMs - lastSyncEpochMs) >= thresholdMs
    }
}

data class SyncRunLogEntry(
    val timestamp: String,
    val trigger: String, // "Daily Job" | "App-Open Cue" | "Manual Cue"
    val status: String,  // "OK" | "Partial" | "Offline"
    val itemsFound: Int,
    val fxUpdated: Int,
    val detail: String,
)
