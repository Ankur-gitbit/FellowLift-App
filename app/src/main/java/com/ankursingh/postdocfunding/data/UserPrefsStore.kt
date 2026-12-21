package com.ankursingh.postdocfunding.data

import android.content.Context
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class UserPrefsStore(private val context: Context) {
    private val prefs = context.getSharedPreferences("postdoc_fundiq_prefs_v2", Context.MODE_PRIVATE)
    private val legacyPrefs = context.getSharedPreferences("postdoc_fundiq_prefs", Context.MODE_PRIVATE)

    companion object {
        const val DEFAULT_PROFILE_ID = "default_user"

        /** Brand-new, blank default profile for fresh installs (zero pre-existing personal data). */
        fun defaultNewUserProfile(): UserProfile = UserProfile(
            id = DEFAULT_PROFILE_ID,
            name = "New Researcher",
            email = "",
            degreeTarget = DegreeFilter.ALL,
            citizenship = "India",
            cvFileName = "",
            cvSnippet = "",
            interests = emptyList(),
            keywords = emptyList(),
            skills = emptyList(),
            experienceLevel = ExperienceLevel.RECENT_PHD_0_2,
            publicationsCount = 0,
            preferredRegions = emptyList(),
            goals = emptyList(),
            customInterestNote = "",
            handles = ConnectedHandles(),
            isDefault = true,
        )
    }

    fun loadActiveProfileId(): String =
        prefs.getString("active_profile_id", DEFAULT_PROFILE_ID) ?: DEFAULT_PROFILE_ID

    fun saveActiveProfileId(id: String) {
        prefs.edit().putString("active_profile_id", id).apply()
    }

    fun loadProfiles(): List<UserProfile> {
        val raw = prefs.getString("profiles_json", null)
        if (raw.isNullOrBlank()) return listOf(defaultNewUserProfile())
        return try {
            val arr = JSONArray(raw)
            val list = (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                val deg = DegreeFilter.entries.find { it.name == o.optString("degreeTarget") } ?: DegreeFilter.ALL
                val exp = ExperienceLevel.entries.find { it.name == o.optString("experienceLevel") } ?: ExperienceLevel.RECENT_PHD_0_2
                val isDef = o.optBoolean("isDefault", false)
                val loadedSkills = o.optJSONArray("skills")?.toStrings().orEmpty()
                val loadedPubs = o.optInt("publicationsCount", 0)
                val loadedRegions = o.optJSONArray("preferredRegions")?.toStrings().orEmpty()
                val loadedGoals = o.optJSONArray("goals")?.toStrings().orEmpty()
                val loadedNote = o.optString("customInterestNote", "")
                val hObj = o.optJSONObject("handles")
                val seed = if (isDef && (loadedSkills.isEmpty() || hObj == null)) defaultNewUserProfile() else null
                val handles = if (hObj != null) {
                    ConnectedHandles(
                        orcid = hObj.optString("orcid", ""),
                        googleScholarId = hObj.optString("googleScholarId", ""),
                        linkedinHandle = hObj.optString("linkedinHandle", ""),
                        xHandle = hObj.optString("xHandle", ""),
                        instagramHandle = hObj.optString("instagramHandle", ""),
                        blueskyHandle = hObj.optString("blueskyHandle", ""),
                        githubHandle = hObj.optString("githubHandle", ""),
                        personalWebsite = hObj.optString("personalWebsite", ""),
                        lastSyncedAt = hObj.optString("lastSyncedAt", ""),
                        scholarWorksCount = hObj.optInt("scholarWorksCount", 0),
                        scholarCitations = hObj.optInt("scholarCitations", 0),
                        scholarHIndex = hObj.optInt("scholarHIndex", 0),
                    )
                } else seed?.handles ?: ConnectedHandles()
                UserProfile(
                    id = o.getString("id"),
                    name = o.getString("name"),
                    email = o.optString("email", ""),
                    degreeTarget = deg,
                    citizenship = o.optString("citizenship", "India"),
                    cvFileName = o.optString("cvFileName", ""),
                    cvSnippet = o.optString("cvSnippet", ""),
                    interests = o.optJSONArray("interests")?.toStrings().orEmpty(),
                    keywords = o.optJSONArray("keywords")?.toStrings().orEmpty(),
                    skills = if (seed != null && loadedSkills.isEmpty()) seed.skills else loadedSkills,
                    experienceLevel = exp,
                    publicationsCount = if (seed != null && loadedPubs == 0) seed.publicationsCount else loadedPubs,
                    preferredRegions = if (seed != null && loadedRegions.isEmpty()) seed.preferredRegions else loadedRegions,
                    goals = if (seed != null && loadedGoals.isEmpty()) seed.goals else loadedGoals,
                    customInterestNote = if (seed != null && loadedNote.isBlank()) seed.customInterestNote else loadedNote,
                    handles = handles,
                    isDefault = isDef,
                )
            }
            if (list.isEmpty()) listOf(defaultNewUserProfile()) else list
        } catch (_: Exception) {
            listOf(defaultNewUserProfile())
        }
    }

    fun saveProfiles(profiles: List<UserProfile>) {
        val arr = JSONArray()
        profiles.forEach { p ->
            arr.put(
                JSONObject().apply {
                    put("id", p.id)
                    put("name", p.name)
                    put("email", p.email)
                    put("degreeTarget", p.degreeTarget.name)
                    put("citizenship", p.citizenship)
                    put("cvFileName", p.cvFileName)
                    put("cvSnippet", p.cvSnippet)
                    put("interests", JSONArray(p.interests))
                    put("keywords", JSONArray(p.keywords))
                    put("skills", JSONArray(p.skills))
                    put("experienceLevel", p.experienceLevel.name)
                    put("publicationsCount", p.publicationsCount)
                    put("preferredRegions", JSONArray(p.preferredRegions))
                    put("goals", JSONArray(p.goals))
                    put("customInterestNote", p.customInterestNote)
                    put(
                        "handles",
                        JSONObject().apply {
                            put("orcid", p.handles.orcid)
                            put("googleScholarId", p.handles.googleScholarId)
                            put("linkedinHandle", p.handles.linkedinHandle)
                            put("xHandle", p.handles.xHandle)
                            put("instagramHandle", p.handles.instagramHandle)
                            put("blueskyHandle", p.handles.blueskyHandle)
                            put("githubHandle", p.handles.githubHandle)
                            put("personalWebsite", p.handles.personalWebsite)
                            put("lastSyncedAt", p.handles.lastSyncedAt)
                            put("scholarWorksCount", p.handles.scholarWorksCount)
                            put("scholarCitations", p.handles.scholarCitations)
                            put("scholarHIndex", p.handles.scholarHIndex)
                        },
                    )
                    put("isDefault", p.isDefault)
                },
            )
        }
        prefs.edit().putString("profiles_json", arr.toString()).apply()
    }

    private fun pKey(profileId: String, suffix: String) = "u_${profileId}_$suffix"

    fun loadTrackers(profileId: String): Map<String, ProgramTrackerRecord> {
        val raw = prefs.getString(pKey(profileId, "trackers"), null)
            ?: if (profileId == DEFAULT_PROFILE_ID) legacyPrefs.getString("trackers_json", "{}") else "{}"
        val root = JSONObject(raw ?: "{}")
        val map = mutableMapOf<String, ProgramTrackerRecord>()
        root.keys().forEach { id ->
            val obj = root.getJSONObject(id)
            val stageName = obj.optString("stage", ApplicationStage.NOT_STARTED.name)
            val stage = ApplicationStage.entries.find { it.name == stageName } ?: ApplicationStage.NOT_STARTED
            map[id] = ProgramTrackerRecord(
                bookmarked = obj.optBoolean("bookmarked", false),
                stage = stage,
                personalNote = obj.optString("note", ""),
                completedSteps = obj.optJSONArray("completedSteps")?.toStrings()?.toSet().orEmpty(),
                readyDocuments = obj.optJSONArray("readyDocuments")?.toStrings()?.toSet().orEmpty(),
            )
        }
        return map
    }

    fun saveTrackers(profileId: String, trackers: Map<String, ProgramTrackerRecord>) {
        val root = JSONObject()
        trackers.forEach { (id, rec) ->
            root.put(
                id,
                JSONObject().apply {
                    put("bookmarked", rec.bookmarked)
                    put("stage", rec.stage.name)
                    put("note", rec.personalNote)
                    put("completedSteps", JSONArray(rec.completedSteps.toList()))
                    put("readyDocuments", JSONArray(rec.readyDocuments.toList()))
                },
            )
        }
        prefs.edit().putString(pKey(profileId, "trackers"), root.toString()).apply()
    }

    fun loadHouseholdMode(profileId: String): HouseholdMode {
        val raw = prefs.getString(pKey(profileId, "household"), null)
            ?: if (profileId == DEFAULT_PROFILE_ID) legacyPrefs.getString("household_mode", HouseholdMode.SINGLE.name) else HouseholdMode.SINGLE.name
        return HouseholdMode.entries.find { it.name == raw } ?: HouseholdMode.SINGLE
    }

    fun saveHouseholdMode(profileId: String, mode: HouseholdMode) {
        prefs.edit().putString(pKey(profileId, "household"), mode.name).apply()
    }

    fun loadFxOverrides(profileId: String): Map<String, Double> {
        val raw = prefs.getString(pKey(profileId, "fx"), null)
            ?: if (profileId == DEFAULT_PROFILE_ID) legacyPrefs.getString("fx_overrides_json", "{}") else "{}"
        val root = JSONObject(raw ?: "{}")
        val map = mutableMapOf<String, Double>()
        root.keys().forEach { key -> map[key] = root.getDouble(key) }
        return map
    }

    fun saveFxOverrides(profileId: String, overrides: Map<String, Double>) {
        val root = JSONObject()
        overrides.forEach { (k, v) -> root.put(k, v) }
        prefs.edit().putString(pKey(profileId, "fx"), root.toString()).apply()
    }

    fun loadCustomPrograms(profileId: String): List<FundingProgram> {
        val raw = prefs.getString(pKey(profileId, "custom_programs"), "[]") ?: "[]"
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i -> parseProgram(arr.getJSONObject(i)) }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveCustomPrograms(profileId: String, list: List<FundingProgram>) {
        val arr = JSONArray()
        list.forEach { p -> arr.put(serializeProgram(p)) }
        prefs.edit().putString(pKey(profileId, "custom_programs"), arr.toString()).apply()
        writeAutoBackupSnapshot()
    }

    // ---------- Open-Ended 18-Column Positions Tracker (Sheet1!A2:R) ----------

    fun loadCanvasEnabledTracks(profileId: String): Set<String> {
        val raw = prefs.getString(pKey(profileId, "canvas_enabled_tracks"), null)
            ?: return OpportunityLevel.defaultEnabledSet()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { arr.getString(it) }.toSet()
        }.getOrDefault(OpportunityLevel.defaultEnabledSet())
    }

    fun saveCanvasEnabledTracks(profileId: String, tracks: Set<String>) {
        prefs.edit().putString(pKey(profileId, "canvas_enabled_tracks"), JSONArray(tracks.toList()).toString()).apply()
    }

    fun loadTrackedPositions(profileId: String): List<TrackedPosition> {
        val raw = prefs.getString(pKey(profileId, "tracked_positions_a_r"), null)
        // Fresh, brand-new installs always start completely empty (no pre-populated personal rows).
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i -> parseTrackedPosition(arr.getJSONObject(i)) }
        }.getOrDefault(emptyList())
    }

    fun saveTrackedPositions(profileId: String, list: List<TrackedPosition>) {
        val arr = JSONArray()
        list.forEach { p ->
            arr.put(
                JSONObject().apply {
                    put("id", p.id)
                    put("level", p.level)
                    put("dateDiscovered", p.dateDiscovered)
                    put("positionTitle", p.positionTitle)
                    put("institution", p.institution)
                    put("piOrLab", p.piOrLab)
                    put("location", p.location)
                    put("country", p.country)
                    put("researchDomain", p.researchDomain)
                    put("sourcePlatform", p.sourcePlatform)
                    put("currency", p.currency)
                    put("currencySymbol", p.currencySymbol)
                    put("statedGrossSalary", p.statedGrossSalary)
                    put("grossAnnualLocal", p.grossAnnualLocal)
                    put("taxDeductionPct", p.taxDeductionPct)
                    put("monthlyNetLocal", p.monthlyNetLocal)
                    put("monthlyGrossInr", p.monthlyGrossInr)
                    put("monthlyNetInr", p.monthlyNetInr)
                    put("matchingSkills", p.matchingSkills)
                    put("applicationDeadline", p.applicationDeadline)
                    put("applicationLink", p.applicationLink)
                    put("applicationStatus", p.applicationStatus)
                    put("coverLetterUrlOrPath", p.coverLetterUrlOrPath)
                    put("driveFolderUrlOrPath", p.driveFolderUrlOrPath)
                    put("bookmarked", p.bookmarked)
                    put("readyDocs", JSONArray(p.readyDocs.toList()))
                    put("extraDocsNote", p.extraDocsNote)
                    put("submittedUrl", p.submittedUrl)
                    put("dateIncorporated", p.dateIncorporated.ifBlank { p.dateDiscovered })
                },
            )
        }
        prefs.edit().putString(pKey(profileId, "tracked_positions_a_r"), arr.toString()).apply()
        writeAutoBackupSnapshot()
    }

    private fun parseTrackedPosition(o: JSONObject): TrackedPosition = TrackedPosition(
        id = o.getString("id"),
        level = o.optString("level", "Postdoc"),
        dateDiscovered = o.optString("dateDiscovered", "2026-12-21"),
        positionTitle = o.optString("positionTitle", "Research Position"),
        institution = o.optString("institution", "Verify on Portal"),
        piOrLab = o.optString("piOrLab", "Lab Group"),
        location = o.optString("location", "Verify Location"),
        country = o.optString("country", "Germany"),
        researchDomain = o.optString("researchDomain", "Biophysics"),
        sourcePlatform = o.optString("sourcePlatform", "Manual"),
        currency = o.optString("currency", "EUR"),
        currencySymbol = o.optString("currencySymbol", "€"),
        statedGrossSalary = o.optString("statedGrossSalary", "TBD"),
        grossAnnualLocal = o.optDouble("grossAnnualLocal", 0.0),
        taxDeductionPct = o.optDouble("taxDeductionPct", 25.0),
        monthlyNetLocal = o.optDouble("monthlyNetLocal", 0.0),
        monthlyGrossInr = o.optDouble("monthlyGrossInr", 0.0),
        monthlyNetInr = o.optDouble("monthlyNetInr", 0.0),
        matchingSkills = o.optString("matchingSkills", "DNA nanotech, mechanobiology"),
        applicationDeadline = o.optString("applicationDeadline", "Rolling"),
        applicationLink = o.optString("applicationLink", "https://euraxess.ec.europa.eu"),
        applicationStatus = o.optString("applicationStatus", "Discovered"),
        coverLetterUrlOrPath = o.optString("coverLetterUrlOrPath", "Pending Generation"),
        driveFolderUrlOrPath = o.optString("driveFolderUrlOrPath", "Prospective_postdoc/"),
        bookmarked = o.optBoolean("bookmarked", false),
        readyDocs = o.optJSONArray("readyDocs")?.toStrings()?.toSet().orEmpty(),
        extraDocsNote = o.optString("extraDocsNote", ""),
        submittedUrl = o.optString("submittedUrl", ""),
        dateIncorporated = o.optString("dateIncorporated", "").ifBlank { o.optString("dateDiscovered", "2026-12-21") },
    )

    fun loadDisplaySettings(): DisplaySettings {
        val raw = prefs.getString("display_settings_json", null) ?: return DisplaySettings()
        return runCatching {
            val o = JSONObject(raw)
            DisplaySettings(
                themeMode = ThemeMode.entries.find { it.name == o.optString("themeMode") } ?: ThemeMode.DARK,
                fontScale = o.optDouble("fontScale", 1.0).toFloat().coerceIn(0.85f, 1.35f),
                language = AppLanguage.entries.find { it.name == o.optString("language") } ?: AppLanguage.EN,
                customLanguageCode = o.optString("customLanguageCode").takeIf { it.isNotBlank() && it != "null" },
                secondaryCurrency = o.optString("secondaryCurrency", "INR"),
            )
        }.getOrDefault(DisplaySettings())
    }

    fun saveDisplaySettings(ds: DisplaySettings) {
        val o = JSONObject().apply {
            put("themeMode", ds.themeMode.name)
            put("fontScale", ds.fontScale.toDouble())
            put("language", ds.language.name)
            put("customLanguageCode", ds.customLanguageCode ?: JSONObject.NULL)
            put("secondaryCurrency", ds.secondaryCurrency)
        }
        prefs.edit().putString("display_settings_json", o.toString()).apply()
    }

    // ---------- Custom User-Specific Language Packs ----------

    fun loadCustomLanguages(): List<CustomLanguagePack> {
        val raw = prefs.getString("custom_languages_json", "[]") ?: "[]"
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.getJSONObject(i)
                val code = o.optString("code").trim().lowercase()
                val name = o.optString("displayName").trim()
                if (code.isBlank() || name.isBlank()) return@mapNotNull null
                val tObj = o.optJSONObject("translations") ?: JSONObject()
                val tMap = mutableMapOf<String, String>()
                tObj.keys().forEach { k -> tMap[k] = tObj.optString(k) }
                CustomLanguagePack(
                    code = code,
                    displayName = name,
                    isRtl = o.optBoolean("isRtl", false),
                    source = o.optString("source", "Manual"),
                    translations = tMap,
                )
            }
        }.getOrDefault(emptyList())
    }

    fun saveCustomLanguages(packs: List<CustomLanguagePack>) {
        val arr = JSONArray()
        packs.forEach { p ->
            val tObj = JSONObject()
            p.translations.forEach { (k, v) -> tObj.put(k, v) }
            arr.put(
                JSONObject().apply {
                    put("code", p.code.trim().lowercase())
                    put("displayName", p.displayName.trim())
                    put("isRtl", p.isRtl)
                    put("source", p.source)
                    put("translations", tObj)
                },
            )
        }
        prefs.edit().putString("custom_languages_json", arr.toString()).apply()
        writeAutoBackupSnapshot()
    }

    // ---------- Offline Downloaded Resources Library ----------

    fun loadDownloadedResources(): List<DownloadedResource> {
        val raw = prefs.getString("downloaded_resources_json", "[]") ?: "[]"
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.getJSONObject(i)
                val path = o.optString("localPath")
                if (path.isBlank() || !File(path).exists()) return@mapNotNull null
                DownloadedResource(
                    id = o.optString("id"),
                    fileName = o.optString("fileName"),
                    localPath = path,
                    sourceUrl = o.optString("sourceUrl"),
                    contentType = o.optString("contentType", "File"),
                    detectedKind = o.optString("detectedKind", "Document"),
                    sizeBytes = o.optLong("sizeBytes", File(path).length()),
                    downloadedAt = o.optString("downloadedAt", ""),
                    previewSnippet = o.optString("previewSnippet", ""),
                )
            }
        }.getOrDefault(emptyList())
    }

    fun saveDownloadedResources(items: List<DownloadedResource>) {
        val arr = JSONArray()
        items.forEach { r ->
            arr.put(
                JSONObject().apply {
                    put("id", r.id)
                    put("fileName", r.fileName)
                    put("localPath", r.localPath)
                    put("sourceUrl", r.sourceUrl)
                    put("contentType", r.contentType)
                    put("detectedKind", r.detectedKind)
                    put("sizeBytes", r.sizeBytes)
                    put("downloadedAt", r.downloadedAt)
                    put("previewSnippet", r.previewSnippet)
                },
            )
        }
        prefs.edit().putString("downloaded_resources_json", arr.toString()).apply()
    }

    // ---------- Daily & Custom-Cue Auto-Sync Config & History ----------

    fun loadAutoSyncConfig(): AutoSyncConfig {
        val raw = prefs.getString("auto_sync_config_json", null) ?: return AutoSyncConfig()
        return runCatching {
            val o = JSONObject(raw)
            val freq = SyncFrequency.entries.find { it.name == o.optString("frequency") } ?: SyncFrequency.DAILY
            AutoSyncConfig(
                enabled = o.optBoolean("enabled", true),
                frequency = freq,
                preferredHour = o.optInt("preferredHour", 8),
                preferredMinute = o.optInt("preferredMinute", 0),
                wifiOnly = o.optBoolean("wifiOnly", false),
                syncOpenAccessFeeds = o.optBoolean("syncOpenAccessFeeds", true),
                syncLiveFxRates = o.optBoolean("syncLiveFxRates", true),
                syncConnectedHandles = o.optBoolean("syncConnectedHandles", true),
                syncOnAppOpenIfStale = o.optBoolean("syncOnAppOpenIfStale", true),
                notifyOnNewItems = o.optBoolean("notifyOnNewItems", true),
                notifyUrgentDaysThreshold = o.optInt("notifyUrgentDaysThreshold", 30),
                customKeywords = o.optString("customKeywords", ""),
                lastSyncEpochMs = o.optLong("lastSyncEpochMs", 0L),
                lastSyncTimestamp = o.optString("lastSyncTimestamp", "Never"),
                lastSyncSummary = o.optString("lastSyncSummary", "Tap Sync Now or wait for daily cue"),
                lastSyncItemCount = o.optInt("lastSyncItemCount", 0),
            )
        }.getOrDefault(AutoSyncConfig())
    }

    fun saveAutoSyncConfig(cfg: AutoSyncConfig) {
        val o = JSONObject().apply {
            put("enabled", cfg.enabled)
            put("frequency", cfg.frequency.name)
            put("preferredHour", cfg.preferredHour)
            put("preferredMinute", cfg.preferredMinute)
            put("wifiOnly", cfg.wifiOnly)
            put("syncOpenAccessFeeds", cfg.syncOpenAccessFeeds)
            put("syncLiveFxRates", cfg.syncLiveFxRates)
            put("syncConnectedHandles", cfg.syncConnectedHandles)
            put("syncOnAppOpenIfStale", cfg.syncOnAppOpenIfStale)
            put("notifyOnNewItems", cfg.notifyOnNewItems)
            put("notifyUrgentDaysThreshold", cfg.notifyUrgentDaysThreshold)
            put("customKeywords", cfg.customKeywords)
            put("lastSyncEpochMs", cfg.lastSyncEpochMs)
            put("lastSyncTimestamp", cfg.lastSyncTimestamp)
            put("lastSyncSummary", cfg.lastSyncSummary)
            put("lastSyncItemCount", cfg.lastSyncItemCount)
        }
        prefs.edit().putString("auto_sync_config_json", o.toString()).apply()
    }

    fun loadSyncRunLog(): List<SyncRunLogEntry> {
        val raw = prefs.getString("sync_run_log_json", "[]") ?: "[]"
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                SyncRunLogEntry(
                    timestamp = o.optString("timestamp", ""),
                    trigger = o.optString("trigger", ""),
                    status = o.optString("status", "OK"),
                    itemsFound = o.optInt("itemsFound", 0),
                    fxUpdated = o.optInt("fxUpdated", 0),
                    detail = o.optString("detail", ""),
                )
            }
        }.getOrDefault(emptyList())
    }

    fun appendSyncRunLog(entry: SyncRunLogEntry): List<SyncRunLogEntry> {
        val next = (listOf(entry) + loadSyncRunLog()).take(20)
        val arr = JSONArray()
        next.forEach { e ->
            arr.put(
                JSONObject().apply {
                    put("timestamp", e.timestamp)
                    put("trigger", e.trigger)
                    put("status", e.status)
                    put("itemsFound", e.itemsFound)
                    put("fxUpdated", e.fxUpdated)
                    put("detail", e.detail)
                },
            )
        }
        prefs.edit().putString("sync_run_log_json", arr.toString()).apply()
        return next
    }

    fun loadLatestSyncedItems(): List<DiscoveredOpportunity> {
        val raw = prefs.getString("latest_synced_items_json", "[]") ?: "[]"
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                DiscoveredOpportunity(
                    id = o.optString("id"),
                    title = o.optString("title"),
                    sourceName = o.optString("sourceName"),
                    sourceType = o.optString("sourceType"),
                    summary = o.optString("summary"),
                    url = o.optString("url"),
                    publishedDate = o.optString("publishedDate"),
                    matchedKeywords = o.optJSONArray("matchedKeywords")?.toStrings().orEmpty(),
                )
            }
        }.getOrDefault(emptyList())
    }

    fun saveLatestSyncedItems(items: List<DiscoveredOpportunity>) {
        val arr = JSONArray()
        items.take(40).forEach { itItem ->
            arr.put(
                JSONObject().apply {
                    put("id", itItem.id)
                    put("title", itItem.title)
                    put("sourceName", itItem.sourceName)
                    put("sourceType", itItem.sourceType)
                    put("summary", itItem.summary)
                    put("url", itItem.url)
                    put("publishedDate", itItem.publishedDate)
                    put("matchedKeywords", JSONArray(itItem.matchedKeywords))
                },
            )
        }
        prefs.edit().putString("latest_synced_items_json", arr.toString()).apply()
    }

    // ---------- FX Rate Tracker History ----------

    fun loadFxHistory(): List<FxHistoryEntry> {
        val raw = prefs.getString("fx_history_json", "[]") ?: "[]"
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                val rObj = o.getJSONObject("ratesToInr")
                val rMap = mutableMapOf<String, Double>()
                rObj.keys().forEach { k -> rMap[k] = rObj.getDouble(k) }
                FxHistoryEntry(o.getString("timestamp"), o.getString("source"), rMap)
            }
        }.getOrDefault(emptyList())
    }

    fun appendFxHistory(entry: FxHistoryEntry) {
        val cur = (listOf(entry) + loadFxHistory()).take(10)
        val arr = JSONArray()
        cur.forEach { e ->
            val rObj = JSONObject()
            e.ratesToInr.forEach { (k, v) -> rObj.put(k, v) }
            arr.put(
                JSONObject().apply {
                    put("timestamp", e.timestamp)
                    put("source", e.source)
                    put("ratesToInr", rObj)
                },
            )
        }
        prefs.edit().putString("fx_history_json", arr.toString()).apply()
    }

    // ---------- Device Storage Full Backup & Restore ----------

    fun exportFullBackupJson(): String {
        val root = JSONObject()
        root.put("backupVersion", 2)
        root.put("activeProfileId", loadActiveProfileId())
        val allMap = JSONObject()
        prefs.all.forEach { (k, v) ->
            when (v) {
                is String -> allMap.put(k, v)
                is Boolean -> allMap.put(k, v)
                is Int -> allMap.put(k, v)
                is Long -> allMap.put(k, v)
                is Float -> allMap.put(k, v.toDouble())
            }
        }
        root.put("prefs", allMap)
        return root.toString(2)
    }

    fun importFullBackupJson(raw: String): Boolean = runCatching {
        val root = JSONObject(raw)
        val map = root.getJSONObject("prefs")
        val ed = prefs.edit().clear()
        map.keys().forEach { k ->
            when (val v = map.get(k)) {
                is String -> ed.putString(k, v)
                is Boolean -> ed.putBoolean(k, v)
                is Int -> ed.putInt(k, v)
                is Long -> ed.putLong(k, v)
                is Double -> ed.putFloat(k, v.toFloat())
            }
        }
        ed.commit()
    }.getOrDefault(false)

    fun writeBackupToUri(uri: Uri): Boolean = runCatching {
        val json = exportFullBackupJson()
        context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray(Charsets.UTF_8)) } ?: return false
        writeAutoBackupSnapshot()
        true
    }.getOrDefault(false)

    fun restoreBackupFromUri(uri: Uri): Boolean = runCatching {
        val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: return false
        importFullBackupJson(raw)
    }.getOrDefault(false)

    fun writeAutoBackupSnapshot() {
        runCatching {
            File(context.filesDir, "auto_backup_latest.json").writeText(exportFullBackupJson())
        }
    }

    fun restoreAutoBackupSnapshot(): Boolean = runCatching {
        val f = File(context.filesDir, "auto_backup_latest.json")
        if (!f.exists()) return false
        importFullBackupJson(f.readText())
    }.getOrDefault(false)

    fun autoBackupInfo(): String {
        val f = File(context.filesDir, "auto_backup_latest.json")
        return if (f.exists()) "Local snapshot: ${f.length() / 1024} KB (internal storage)" else "No snapshot yet — tap Save Backup"
    }

    private fun serializeProgram(p: FundingProgram): JSONObject = JSONObject().apply {
        put("id", p.id)
        put("countryCode", p.countryCode)
        put("countryName", p.countryName)
        put("name", p.name)
        put("funder", p.funder)
        put("category", p.category)
        put("currency", p.currency)
        put("currencySymbol", p.currencySymbol)
        put("grossBasis", p.grossBasis)
        put("grossAnnualLocal", p.grossAnnualLocal)
        put("grossMonthlyLocal", p.grossMonthlyLocal)
        put("grossAnnualInr", p.grossAnnualInr)
        put("netMonthlyLocal", p.netMonthlyLocal)
        put("netAnnualLocal", p.netAnnualLocal)
        put("netMonthlyInr", p.netMonthlyInr)
        put("netAnnualInr", p.netAnnualInr)
        put("effectiveTaxPct", p.effectiveTaxPct)
        put("taxNote", p.taxNote)
        put("avgLivingCostLocalMo", p.avgLivingCostLocalMo)
        put("avgLivingCostInrMo", p.avgLivingCostInrMo)
        put("estSavingsMonthlyLocal", p.estSavingsMonthlyLocal)
        put("estSavingsMonthlyInr", p.estSavingsMonthlyInr)
        put("pppLcuPerIntl", p.pppLcuPerIntl)
        put("pppPriceRatioVsIndia", p.pppPriceRatioVsIndia)
        put("pppEquivIndiaInrMo", p.pppEquivIndiaInrMo)
        put("researchGrantAnnualLocal", p.researchGrantAnnualLocal)
        put("researchGrantAnnualInr", p.researchGrantAnnualInr)
        put("relocationAllowanceLocal", p.relocationAllowanceLocal)
        put("familyAllowanceMonthlyLocal", p.familyAllowanceMonthlyLocal)
        put("durationMonths", p.durationMonths)
        put("status", p.status)
        put("openDate", p.openDate ?: JSONObject.NULL)
        put("eoiDate", p.eoiDate ?: JSONObject.NULL)
        put("deadlineDate", p.deadlineDate ?: JSONObject.NULL)
        put("interviewDate", p.interviewDate ?: JSONObject.NULL)
        put("resultDate", p.resultDate ?: JSONObject.NULL)
        put("startDate", p.startDate ?: JSONObject.NULL)
        put("daysToDeadline", p.daysToDeadline ?: JSONObject.NULL)
        put("cycleNote", p.cycleNote)
        put("eligibilityIndian", p.eligibilityIndian)
        put("eligibilityNote", p.eligibilityNote)
        put("fitScore", p.fitScore)
        put("fitReasons", p.fitReasons)
        put("portable", p.portable)
        put("degreeLevel", p.degreeLevel)
        put("isCustom", p.isCustom)
        put("sourceOrigin", p.sourceOrigin)
        put("discoveredDate", p.discoveredDate)
        put("incorporatedDate", p.incorporatedDate)
        put("domainTags", JSONArray(p.domainTags))
        put("url", p.url)
        put("matchedLabs", p.matchedLabs)
        put("priority", p.priority)
        put("notes", p.notes)
    }

    private fun parseProgram(o: JSONObject): FundingProgram = FundingProgram(
        id = o.getString("id"),
        countryCode = o.getString("countryCode"),
        countryName = o.getString("countryName"),
        name = o.getString("name"),
        funder = o.getString("funder"),
        category = o.getString("category"),
        currency = o.getString("currency"),
        currencySymbol = o.getString("currencySymbol"),
        grossBasis = o.optString("grossBasis", "Employee Gross Salary / Stipend"),
        grossAnnualLocal = o.getDouble("grossAnnualLocal"),
        grossMonthlyLocal = o.getDouble("grossMonthlyLocal"),
        grossAnnualInr = o.getDouble("grossAnnualInr"),
        netMonthlyLocal = o.getDouble("netMonthlyLocal"),
        netAnnualLocal = o.getDouble("netAnnualLocal"),
        netMonthlyInr = o.getDouble("netMonthlyInr"),
        netAnnualInr = o.getDouble("netAnnualInr"),
        effectiveTaxPct = o.getDouble("effectiveTaxPct"),
        taxNote = o.getString("taxNote"),
        avgLivingCostLocalMo = o.getDouble("avgLivingCostLocalMo"),
        avgLivingCostInrMo = o.getDouble("avgLivingCostInrMo"),
        estSavingsMonthlyLocal = o.getDouble("estSavingsMonthlyLocal"),
        estSavingsMonthlyInr = o.getDouble("estSavingsMonthlyInr"),
        pppLcuPerIntl = o.getDouble("pppLcuPerIntl"),
        pppPriceRatioVsIndia = o.getDouble("pppPriceRatioVsIndia"),
        pppEquivIndiaInrMo = o.getDouble("pppEquivIndiaInrMo"),
        researchGrantAnnualLocal = o.getDouble("researchGrantAnnualLocal"),
        researchGrantAnnualInr = o.getDouble("researchGrantAnnualInr"),
        relocationAllowanceLocal = o.getDouble("relocationAllowanceLocal"),
        familyAllowanceMonthlyLocal = o.getDouble("familyAllowanceMonthlyLocal"),
        durationMonths = o.getInt("durationMonths"),
        status = o.getString("status"),
        openDate = if (o.isNull("openDate")) null else o.optString("openDate"),
        eoiDate = if (o.isNull("eoiDate")) null else o.optString("eoiDate"),
        deadlineDate = if (o.isNull("deadlineDate")) null else o.optString("deadlineDate"),
        interviewDate = if (o.isNull("interviewDate")) null else o.optString("interviewDate"),
        resultDate = if (o.isNull("resultDate")) null else o.optString("resultDate"),
        startDate = if (o.isNull("startDate")) null else o.optString("startDate"),
        daysToDeadline = if (o.isNull("daysToDeadline")) null else o.optInt("daysToDeadline"),
        cycleNote = o.getString("cycleNote"),
        eligibilityIndian = o.getString("eligibilityIndian"),
        eligibilityNote = o.getString("eligibilityNote"),
        fitScore = o.getInt("fitScore"),
        fitReasons = o.getString("fitReasons"),
        portable = o.getBoolean("portable"),
        degreeLevel = o.optString("degreeLevel", "Postdoc"),
        isCustom = true,
        sourceOrigin = o.optString("sourceOrigin", "Uploaded Source"),
        discoveredDate = o.optString("discoveredDate", java.time.LocalDate.now().toString()),
        incorporatedDate = o.optString("incorporatedDate", java.time.LocalDate.now().toString()),
        domainTags = o.optJSONArray("domainTags")?.toStrings().orEmpty(),
        url = o.getString("url"),
        matchedLabs = o.getString("matchedLabs"),
        priority = o.getString("priority"),
        notes = o.getString("notes"),
    )

    fun loadStorageScheduleConfig(): StorageScheduleConfig {
        val raw = prefs.getString("storage_schedule_config_v1", null) ?: return StorageScheduleConfig()
        return runCatching {
            val o = JSONObject(raw)
            StorageScheduleConfig(
                csvWeeklyEnabled = o.optBoolean("csvWeeklyEnabled", true),
                lastCsvUpdateEpochMs = o.optLong("lastCsvUpdateEpochMs", 0L),
                lastCsvTimestamp = o.optString("lastCsvTimestamp", "Never"),
                lastCsvRowCount = o.optInt("lastCsvRowCount", 0),
                lastCsvFilePath = o.optString("lastCsvFilePath", ""),
                lastCsvSizeBytes = o.optLong("lastCsvSizeBytes", 0L),
                excelDailyIstEnabled = o.optBoolean("excelDailyIstEnabled", true),
                lastExcelUpdateEpochMs = o.optLong("lastExcelUpdateEpochMs", 0L),
                lastExcelTimestampIst = o.optString("lastExcelTimestampIst", "Never"),
                lastExcelIstDateKey = o.optString("lastExcelIstDateKey", ""),
                lastExcelRowCount = o.optInt("lastExcelRowCount", 0),
                lastExcelFilePath = o.optString("lastExcelFilePath", ""),
                lastExcelSizeBytes = o.optLong("lastExcelSizeBytes", 0L),
            )
        }.getOrDefault(StorageScheduleConfig())
    }

    fun saveStorageScheduleConfig(cfg: StorageScheduleConfig) {
        val o = JSONObject().apply {
            put("csvWeeklyEnabled", cfg.csvWeeklyEnabled)
            put("lastCsvUpdateEpochMs", cfg.lastCsvUpdateEpochMs)
            put("lastCsvTimestamp", cfg.lastCsvTimestamp)
            put("lastCsvRowCount", cfg.lastCsvRowCount)
            put("lastCsvFilePath", cfg.lastCsvFilePath)
            put("lastCsvSizeBytes", cfg.lastCsvSizeBytes)
            put("excelDailyIstEnabled", cfg.excelDailyIstEnabled)
            put("lastExcelUpdateEpochMs", cfg.lastExcelUpdateEpochMs)
            put("lastExcelTimestampIst", cfg.lastExcelTimestampIst)
            put("lastExcelIstDateKey", cfg.lastExcelIstDateKey)
            put("lastExcelRowCount", cfg.lastExcelRowCount)
            put("lastExcelFilePath", cfg.lastExcelFilePath)
            put("lastExcelSizeBytes", cfg.lastExcelSizeBytes)
        }
        prefs.edit().putString("storage_schedule_config_v1", o.toString()).apply()
    }

    fun loadDatasheetLayout(profileId: String): DatasheetLayoutPrefs {
        val raw = prefs.getString(pKey(profileId, "datasheet_layout_v1"), null) ?: return DatasheetLayoutPrefs()
        return runCatching {
            val o = JSONObject(raw)
            DatasheetLayoutPrefs(
                columnOrder = o.optJSONArray("columnOrder")?.toStrings() ?: DatasheetColumn.defaultOrder(),
                rowOrder = o.optJSONArray("rowOrder")?.toStrings().orEmpty(),
            )
        }.getOrDefault(DatasheetLayoutPrefs())
    }

    fun saveDatasheetLayout(profileId: String, layout: DatasheetLayoutPrefs) {
        val o = JSONObject().apply {
            put("columnOrder", JSONArray(layout.columnOrder))
            put("rowOrder", JSONArray(layout.rowOrder))
        }
        prefs.edit().putString(pKey(profileId, "datasheet_layout_v1"), o.toString()).apply()
    }

    fun loadProgramIncorporatedDates(profileId: String): Map<String, String> {
        val raw = prefs.getString(pKey(profileId, "prog_incorporated_dates_v1"), null) ?: return emptyMap()
        return runCatching {
            val o = JSONObject(raw)
            val m = mutableMapOf<String, String>()
            o.keys().forEach { k -> m[k] = o.optString(k, "") }
            m.filterValues { it.isNotBlank() }
        }.getOrDefault(emptyMap())
    }

    fun saveProgramIncorporatedDates(profileId: String, map: Map<String, String>) {
        val o = JSONObject()
        map.forEach { (k, v) -> o.put(k, v) }
        prefs.edit().putString(pKey(profileId, "prog_incorporated_dates_v1"), o.toString()).apply()
    }

    fun loadCompareKeys(profileId: String): Set<String> =
        prefs.getStringSet(pKey(profileId, "compare_keys_v1"), emptySet())?.toSet().orEmpty()

    fun saveCompareKeys(profileId: String, keys: Set<String>) {
        prefs.edit().putStringSet(pKey(profileId, "compare_keys_v1"), keys.toSet()).apply()
    }

    fun loadRecentlyVisited(profileId: String): List<VisitedItem> {
        val raw = prefs.getString(pKey(profileId, "recently_visited_v1"), null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                VisitedItem(
                    key = o.optString("key"),
                    kind = o.optString("kind"),
                    title = o.optString("title"),
                    subtitle = o.optString("subtitle"),
                    timestamp = o.optString("timestamp"),
                )
            }
        }.getOrDefault(emptyList())
    }

    fun saveRecentlyVisited(profileId: String, items: List<VisitedItem>) {
        val arr = JSONArray()
        items.take(30).forEach { v ->
            arr.put(JSONObject().apply {
                put("key", v.key)
                put("kind", v.kind)
                put("title", v.title)
                put("subtitle", v.subtitle)
                put("timestamp", v.timestamp)
            })
        }
        prefs.edit().putString(pKey(profileId, "recently_visited_v1"), arr.toString()).apply()
    }

    fun loadCouplesConfig(profileId: String): CouplesConfig {
        val raw = prefs.getString(pKey(profileId, "couples_config_v1"), null) ?: return CouplesConfig()
        return runCatching {
            val o = JSONObject(raw)
            val a = o.optJSONObject("partnerA")
            val b = o.optJSONObject("partnerB")
            CouplesConfig(
                partnerA = CouplePartnerProfile(
                    label = a?.optString("label", "Partner A") ?: "Partner A",
                    careerLevel = a?.optString("careerLevel", "Postdoc") ?: "Postdoc",
                    domainsText = a?.optString("domainsText", "Mechanobiology, DNA Nanotech, Cell Biology") ?: "Mechanobiology, DNA Nanotech, Cell Biology",
                    skillsText = a?.optString("skillsText", "Confocal Microscopy, BioAFM, Hydrogels") ?: "Confocal Microscopy, BioAFM, Hydrogels",
                ),
                partnerB = CouplePartnerProfile(
                    label = b?.optString("label", "Partner B") ?: "Partner B",
                    careerLevel = b?.optString("careerLevel", "PhD") ?: "PhD",
                    domainsText = b?.optString("domainsText", "Cancer Biology, Organoids, Biophysics") ?: "Cancer Biology, Organoids, Biophysics",
                    skillsText = b?.optString("skillsText", "Cell Culture, qPCR, Imaging") ?: "Cell Culture, qPCR, Imaging",
                ),
                maxDistanceKm = o.optInt("maxDistanceKm", 60),
                sameCityOnly = o.optBoolean("sameCityOnly", false),
                incomeBiasPct = o.optInt("incomeBiasPct", 50),
                sortBy = o.optString("sortBy", "Joint Score"),
            )
        }.getOrDefault(CouplesConfig())
    }

    fun saveCouplesConfig(profileId: String, cfg: CouplesConfig) {
        val o = JSONObject().apply {
            put("partnerA", JSONObject().apply {
                put("label", cfg.partnerA.label)
                put("careerLevel", cfg.partnerA.careerLevel)
                put("domainsText", cfg.partnerA.domainsText)
                put("skillsText", cfg.partnerA.skillsText)
            })
            put("partnerB", JSONObject().apply {
                put("label", cfg.partnerB.label)
                put("careerLevel", cfg.partnerB.careerLevel)
                put("domainsText", cfg.partnerB.domainsText)
                put("skillsText", cfg.partnerB.skillsText)
            })
            put("maxDistanceKm", cfg.maxDistanceKm)
            put("sameCityOnly", cfg.sameCityOnly)
            put("incomeBiasPct", cfg.incomeBiasPct)
            put("sortBy", cfg.sortBy)
        }
        prefs.edit().putString(pKey(profileId, "couples_config_v1"), o.toString()).apply()
    }

    fun loadGoogleSyncConfig(): GoogleSyncConfig {
        val raw = prefs.getString("google_sync_config_v1", null) ?: return GoogleSyncConfig()
        return runCatching {
            val o = JSONObject(raw)
            GoogleSyncConfig(
                signedInEmail = o.optString("signedInEmail", ""),
                displayName = o.optString("displayName", ""),
                oauthClientId = o.optString("oauthClientId", ""),
                autoSyncOnOpen = o.optBoolean("autoSyncOnOpen", false),
                syncPositions = o.optBoolean("syncPositions", true),
                syncPrograms = o.optBoolean("syncPrograms", true),
                syncCouplesConfig = o.optBoolean("syncCouplesConfig", true),
                syncLayoutAndCompare = o.optBoolean("syncLayoutAndCompare", true),
                conflictStrategy = runCatching { SyncConflictStrategy.valueOf(o.optString("conflictStrategy", "MERGE_LATEST")) }.getOrDefault(SyncConflictStrategy.MERGE_LATEST),
                lastSyncedTimestamp = o.optString("lastSyncedTimestamp", "Never"),
                lastSyncSummary = o.optString("lastSyncSummary", ""),
            )
        }.getOrDefault(GoogleSyncConfig())
    }

    fun saveGoogleSyncConfig(cfg: GoogleSyncConfig) {
        val o = JSONObject().apply {
            put("signedInEmail", cfg.signedInEmail)
            put("displayName", cfg.displayName)
            put("oauthClientId", cfg.oauthClientId)
            put("autoSyncOnOpen", cfg.autoSyncOnOpen)
            put("syncPositions", cfg.syncPositions)
            put("syncPrograms", cfg.syncPrograms)
            put("syncCouplesConfig", cfg.syncCouplesConfig)
            put("syncLayoutAndCompare", cfg.syncLayoutAndCompare)
            put("conflictStrategy", cfg.conflictStrategy.name)
            put("lastSyncedTimestamp", cfg.lastSyncedTimestamp)
            put("lastSyncSummary", cfg.lastSyncSummary)
        }
        prefs.edit().putString("google_sync_config_v1", o.toString()).apply()
    }

    private fun JSONArray.toStrings(): List<String> = (0 until length()).map { getString(it) }
}
