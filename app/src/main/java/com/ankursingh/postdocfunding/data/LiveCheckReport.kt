package com.ankursingh.postdocfunding.data

/**
 * Detailed snapshot returned after every Live Check button tap.
 * Powers the LiveCheckReportDialog stats dashboard cleanly.
 */
data class LiveCheckReport(
    val timestamp: String,
    val durationMs: Long,
    val status: String, // "OK" | "Partial" | "Offline"
    val totalProgramsAudited: Int,
    val totalPositionsAudited: Int,
    val fxRatesRefreshed: Int,
    val handlesSyncedCount: Int,
    val detailsRefreshed: Int,
    val newItemsFound: Int,
    val totalFeedItems: Int,
    val outdatedProgramsCount: Int,
    val outdatedPositionsCount: Int,
    val outdatedRemovedCount: Int,
    val urgentDeadlinesCount: Int,
    val apisOkCount: Int,
    val apisTotalCount: Int,
    val sourceLines: List<Pair<String, String>>, // sourceName -> status/detail
    val newItemTitles: List<String>,
    val newDiscoveries: List<DiscoveredOpportunity> = emptyList(),
    val allFeedItems: List<DiscoveredOpportunity> = emptyList(),
)
