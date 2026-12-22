package com.ankursingh.postdocfunding.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Isolated per-user persistence for Phase 1 Conference Research Profile.
 * Uses dedicated preference keys (`u_<id>_conf_research_profile_v1`) so existing
 * fellowship/position/security keys remain completely untouched.
 */
class ConferenceProfileStore(context: Context) {
    private val prefs = context.getSharedPreferences("postdoc_fundiq_prefs_v2", Context.MODE_PRIVATE)

    private fun key(profileId: String) = "u_${profileId}_conf_research_profile_v1"

    fun load(profileId: String): ConferenceResearchProfile {
        val raw = prefs.getString(key(profileId), null) ?: return ConferenceResearchProfile()
        return runCatching { fromJson(raw) }.getOrDefault(ConferenceResearchProfile())
    }

    fun save(profileId: String, profile: ConferenceResearchProfile) {
        prefs.edit().putString(key(profileId), toJson(profile)).apply()
    }

    fun delete(profileId: String) {
        prefs.edit().remove(key(profileId)).apply()
    }

    companion object {
        fun toJson(p: ConferenceResearchProfile): String {
            val root = JSONObject()
            root.put("isConfirmed", p.isConfirmed)
            root.put("confirmedAt", p.confirmedAt)
            root.put("lastUpdatedAt", p.lastUpdatedAt)
            root.put(
                "consent",
                JSONObject().apply {
                    put("allowExternalModel", p.consent.allowExternalModel)
                    put("consentGrantedAt", p.consent.consentGrantedAt)
                    put("disclosureVersion", p.consent.disclosureVersion)
                    put("note", p.consent.note)
                },
            )
            val sArr = JSONArray()
            p.sources.forEach { s ->
                sArr.put(
                    JSONObject().apply {
                        put("id", s.id)
                        put("kind", s.kind.name)
                        put("label", s.label)
                        put("ref", s.ref)
                        put("status", s.status.name)
                        put("statusDetail", s.statusDetail)
                        put("extractedCount", s.extractedCount)
                        put("instructionWarning", s.instructionWarning)
                        put("importedAt", s.importedAt)
                    },
                )
            }
            root.put("sources", sArr)

            val iArr = JSONArray()
            p.items.forEach { it ->
                iArr.put(
                    JSONObject().apply {
                        put("id", it.id)
                        put("category", it.category.name)
                        put("value", it.value)
                        put("sourceKind", it.sourceKind.name)
                        put("sourceLabel", it.sourceLabel)
                        put("sourceRef", it.sourceRef)
                        put("sourceId", it.sourceId)
                        put("excerpt", it.excerpt)
                        put("confirmed", it.confirmed)
                        put("editedByUser", it.editedByUser)
                        put("addedAt", it.addedAt)
                    },
                )
            }
            root.put("items", iArr)
            return root.toString()
        }

        fun fromJson(raw: String): ConferenceResearchProfile {
            val o = JSONObject(raw)
            val cObj = o.optJSONObject("consent")
            val consent = if (cObj != null) {
                ExternalModelConsent(
                    allowExternalModel = cObj.optBoolean("allowExternalModel", false),
                    consentGrantedAt = cObj.optString("consentGrantedAt", ""),
                    disclosureVersion = cObj.optString("disclosureVersion", "v1"),
                    note = cObj.optString("note", ExternalModelConsent().note),
                )
            } else ExternalModelConsent()

            val sArr = o.optJSONArray("sources") ?: JSONArray()
            val sources = (0 until sArr.length()).mapNotNull { idx ->
                val s = sArr.optJSONObject(idx) ?: return@mapNotNull null
                val kind = runCatching { ProfileSourceKind.valueOf(s.optString("kind")) }.getOrDefault(ProfileSourceKind.DOCUMENT)
                val status = runCatching { ProfileSourceStatus.valueOf(s.optString("status")) }.getOrDefault(ProfileSourceStatus.PARSED)
                ProfileSourceRecord(
                    id = s.optString("id"),
                    kind = kind,
                    label = s.optString("label"),
                    ref = s.optString("ref"),
                    status = status,
                    statusDetail = s.optString("statusDetail"),
                    extractedCount = s.optInt("extractedCount", 0),
                    instructionWarning = s.optString("instructionWarning"),
                    importedAt = s.optString("importedAt"),
                )
            }

            val iArr = o.optJSONArray("items") ?: JSONArray()
            val items = (0 until iArr.length()).mapNotNull { idx ->
                val it = iArr.optJSONObject(idx) ?: return@mapNotNull null
                val cat = runCatching { ProfileItemCategory.valueOf(it.optString("category")) }.getOrNull() ?: return@mapNotNull null
                val kind = runCatching { ProfileSourceKind.valueOf(it.optString("sourceKind")) }.getOrDefault(ProfileSourceKind.MANUAL)
                ProvenanceItem(
                    id = it.optString("id"),
                    category = cat,
                    value = it.optString("value"),
                    sourceKind = kind,
                    sourceLabel = it.optString("sourceLabel"),
                    sourceRef = it.optString("sourceRef"),
                    sourceId = it.optString("sourceId"),
                    excerpt = it.optString("excerpt"),
                    confirmed = it.optBoolean("confirmed", false),
                    editedByUser = it.optBoolean("editedByUser", false),
                    addedAt = it.optString("addedAt"),
                )
            }

            return ConferenceResearchProfile(
                items = items,
                sources = sources,
                consent = consent,
                isConfirmed = o.optBoolean("isConfirmed", false),
                confirmedAt = o.optString("confirmedAt", ""),
                lastUpdatedAt = o.optString("lastUpdatedAt", ""),
            )
        }
    }
}
