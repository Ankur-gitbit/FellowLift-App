package com.ankursingh.postdocfunding.data

/**
 * Metadata for files, web pages, feeds, or language packs downloaded from the internet
 * and cached locally in `filesDir/downloads/` for offline access & import.
 */
data class DownloadedResource(
    val id: String,
    val fileName: String,
    val localPath: String,
    val sourceUrl: String,
    val contentType: String,
    val detectedKind: String, // "Language Pack" | "Funding Dataset" | "Feed Snapshot" | "Research Call" | "Document"
    val sizeBytes: Long,
    val downloadedAt: String,
    val previewSnippet: String = "",
)

/**
 * User-defined or internet-downloaded UI language pack.
 * Any missing/blank key automatically falls back to English.
 */
data class CustomLanguagePack(
    val code: String,
    val displayName: String,
    val isRtl: Boolean = false,
    val source: String = "Manual", // "Manual" | "MyMemory Auto-Translate" | "URL Download" | "File Import"
    val translations: Map<String, String> = emptyMap(),
)
