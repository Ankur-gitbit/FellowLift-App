package com.ankursingh.postdocfunding.data

enum class SyncConflictStrategy(val label: String) {
    MERGE_LATEST("Merge Both (Recommended)"),
    PREFER_CLOUD("Prefer Cloud Bundle"),
    KEEP_LOCAL("Keep This Device"),
}

/**
 * Google Sign-In & Cross-Device Sync configuration.
 * Note: Silent Google Drive API sync requires supplying your own Google Cloud OAuth 2.0 Client ID
 * and `google-services.json`. The Cross-Device Sync Bundle export/import works immediately across
 * Android, MacBook, iPhone, Windows & Linux via Google Drive / iCloud / OneDrive with zero setup!
 */
data class GoogleSyncConfig(
    val signedInEmail: String = "",
    val displayName: String = "",
    val oauthClientId: String = "",
    val autoSyncOnOpen: Boolean = false,
    val syncPositions: Boolean = true,
    val syncPrograms: Boolean = true,
    val syncCouplesConfig: Boolean = true,
    val syncLayoutAndCompare: Boolean = true,
    val conflictStrategy: SyncConflictStrategy = SyncConflictStrategy.MERGE_LATEST,
    val lastSyncedTimestamp: String = "Never",
    val lastSyncSummary: String = "Connect a Google account or export/import a Cross-Device Sync Bundle.",
) {
    val isConnected: Boolean get() = signedInEmail.isNotBlank()
}
