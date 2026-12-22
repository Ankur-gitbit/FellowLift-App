package com.ankursingh.postdocfunding.data

import java.util.UUID

/**
 * Phase 1 data models for the Conferences & Seminars Research Profile.
 *
 * Design rules:
 * - Every extracted item carries explicit source provenance.
 * - Unreviewed items remain unconfirmed until the user edits/confirms them.
 * - External AI/model usage is strictly opt-in (default OFF).
 * - Unreadable or login-walled URLs are explicitly flagged, never guessed.
 */
enum class ProfileSourceKind(val label: String, val badge: String) {
    CV_PDF("CV (PDF)", "PDF"),
    CV_DOCX("CV (DOCX)", "DOCX"),
    DOCUMENT("Uploaded Document", "DOC"),
    WEBSITE_URL("Website URL", "URL"),
    ORCID("ORCID iD", "ORCID"),
    PASTED_TEXT("Pasted Text", "TEXT"),
    MANUAL("Manual Entry", "MANUAL"),
}

enum class ProfileItemCategory(val label: String, val shortLabel: String) {
    INTEREST("Research Interests", "Interests"),
    METHOD_SKILL("Methods & Skills", "Methods"),
    LAB_PROJECT("Lab / Research Projects", "Projects"),
    PUBLICATION("Publications", "Publications"),
    CAREER_STAGE("Career Stage", "Stage"),
    LOCATION("Location", "Location"),
}

enum class ProfileSourceStatus(val label: String) {
    PARSED("Parsed"),
    PARTIAL("Partial"),
    BLOCKED("Blocked / Login Wall"),
    NEEDS_UPLOAD("Unreadable — Upload Needed"),
    ERROR("Fetch Error"),
}

data class ProvenanceItem(
    val id: String = "pi_${UUID.randomUUID().toString().take(8)}",
    val category: ProfileItemCategory,
    val value: String,
    val sourceKind: ProfileSourceKind,
    val sourceLabel: String,
    val sourceRef: String = "",
    val sourceId: String = "",
    val excerpt: String = "",
    val confirmed: Boolean = false,
    val editedByUser: Boolean = false,
    val addedAt: String = "",
)

data class ProfileSourceRecord(
    val id: String = "src_${UUID.randomUUID().toString().take(8)}",
    val kind: ProfileSourceKind,
    val label: String,
    val ref: String = "",
    val status: ProfileSourceStatus,
    val statusDetail: String = "",
    val extractedCount: Int = 0,
    val instructionWarning: String = "",
    val importedAt: String = "",
)

data class ExternalModelConsent(
    val allowExternalModel: Boolean = false,
    val consentGrantedAt: String = "",
    val disclosureVersion: String = "v1",
    val note: String = "Off by default. Documents stay on-device unless you explicitly allow sending sanitized text to a configured server-side model.",
)

data class ConferenceResearchProfile(
    val items: List<ProvenanceItem> = emptyList(),
    val sources: List<ProfileSourceRecord> = emptyList(),
    val consent: ExternalModelConsent = ExternalModelConsent(),
    val isConfirmed: Boolean = false,
    val confirmedAt: String = "",
    val lastUpdatedAt: String = "",
) {
    fun confirmedItems(): List<ProvenanceItem> = items.filter { it.confirmed }

    fun itemsIn(category: ProfileItemCategory): List<ProvenanceItem> =
        items.filter { it.category == category }

    fun readyForMatching(): Boolean = isConfirmed && confirmedItems().isNotEmpty()

    fun unconfirmedCount(): Int = items.count { !it.confirmed }
}
