package com.ankursingh.postdocfunding.data

import android.content.Context
import com.ankursingh.postdocfunding.util.ConferenceDiscoveryResult
import com.ankursingh.postdocfunding.util.ConferenceEvent
import com.ankursingh.postdocfunding.util.ConferenceSourceFetchStatus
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
        prefs.edit()
            .remove(key(profileId))
            .remove("u_${profileId}_conf_events_cache_v1")
            .apply()
    }

    fun loadCachedDiscovery(profileId: String): ConferenceDiscoveryResult? {
        val raw = prefs.getString("u_${profileId}_conf_events_cache_v1", null) ?: return null
        return runCatching {
            val root = JSONObject(raw)
            val evArr = root.optJSONArray("events") ?: JSONArray()
            val events = (0 until evArr.length()).mapNotNull { i ->
                val o = evArr.optJSONObject(i) ?: return@mapNotNull null
                val rArr = o.optJSONArray("matchReasons") ?: JSONArray()
                ConferenceEvent(
                    id = o.optString("id"),
                    title = o.optString("title"),
                    type = o.optString("type", "Conference"),
                    organiser = o.optString("organiser", ConferenceEvent.NOT_FOUND),
                    startDate = o.optString("startDate", ConferenceEvent.NOT_FOUND),
                    endDate = o.optString("endDate", ConferenceEvent.NOT_FOUND),
                    timeZone = o.optString("timeZone", ConferenceEvent.NOT_FOUND),
                    location = o.optString("location", ConferenceEvent.NOT_FOUND),
                    abstractDeadline = o.optString("abstractDeadline", ConferenceEvent.NOT_FOUND),
                    registrationDeadline = o.optString("registrationDeadline", ConferenceEvent.NOT_FOUND),
                    feesByCategory = o.optString("feesByCategory", ConferenceEvent.NOT_FOUND),
                    travelGrants = o.optString("travelGrants", ConferenceEvent.NOT_FOUND),
                    officialUrl = o.optString("officialUrl", ""),
                    sourceName = o.optString("sourceName", ""),
                    sourceUrl = o.optString("sourceUrl", ""),
                    lastVerifiedDate = o.optString("lastVerifiedDate", ""),
                    topic = o.optString("topic", ""),
                    description = o.optString("description", ""),
                    isPastEdition = o.optBoolean("isPastEdition", false),
                    matchScore = o.optInt("matchScore", 0),
                    matchReasons = (0 until rArr.length()).map { rArr.optString(it) },
                )
            }
            val sArr = root.optJSONArray("statuses") ?: JSONArray()
            val statuses = (0 until sArr.length()).mapNotNull { i ->
                val o = sArr.optJSONObject(i) ?: return@mapNotNull null
                ConferenceSourceFetchStatus(
                    sourceName = o.optString("sourceName"),
                    sourceUrl = o.optString("sourceUrl"),
                    ok = o.optBoolean("ok", false),
                    count = o.optInt("count", 0),
                    detail = o.optString("detail"),
                )
            }
            val qArr = root.optJSONArray("queryTermsUsed") ?: JSONArray()
            ConferenceDiscoveryResult(
                events = events,
                statuses = statuses,
                queryTermsUsed = (0 until qArr.length()).map { qArr.optString(it) },
                fetchedAt = root.optString("fetchedAt", ""),
                usedFallbackTerms = root.optBoolean("usedFallbackTerms", false),
            )
        }.getOrNull()
    }

    fun saveCachedDiscovery(profileId: String, res: ConferenceDiscoveryResult) {
        val root = JSONObject().apply {
            put("fetchedAt", res.fetchedAt)
            put("usedFallbackTerms", res.usedFallbackTerms)
            put("queryTermsUsed", JSONArray(res.queryTermsUsed))
            put(
                "statuses",
                JSONArray().apply {
                    res.statuses.forEach { s ->
                        put(
                            JSONObject().apply {
                                put("sourceName", s.sourceName)
                                put("sourceUrl", s.sourceUrl)
                                put("ok", s.ok)
                                put("count", s.count)
                                put("detail", s.detail)
                            },
                        )
                    }
                },
            )
            put(
                "events",
                JSONArray().apply {
                    res.events.forEach { e ->
                        put(
                            JSONObject().apply {
                                put("id", e.id)
                                put("title", e.title)
                                put("type", e.type)
                                put("organiser", e.organiser)
                                put("startDate", e.startDate)
                                put("endDate", e.endDate)
                                put("timeZone", e.timeZone)
                                put("location", e.location)
                                put("abstractDeadline", e.abstractDeadline)
                                put("registrationDeadline", e.registrationDeadline)
                                put("feesByCategory", e.feesByCategory)
                                put("travelGrants", e.travelGrants)
                                put("officialUrl", e.officialUrl)
                                put("sourceName", e.sourceName)
                                put("sourceUrl", e.sourceUrl)
                                put("lastVerifiedDate", e.lastVerifiedDate)
                                put("topic", e.topic)
                                put("description", e.description)
                                put("isPastEdition", e.isPastEdition)
                                put("matchScore", e.matchScore)
                                put("matchReasons", JSONArray(e.matchReasons))
                            },
                        )
                    }
                },
            )
        }
        prefs.edit().putString("u_${profileId}_conf_events_cache_v1", root.toString()).apply()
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
