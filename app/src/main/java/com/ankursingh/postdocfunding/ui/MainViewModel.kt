package com.ankursingh.postdocfunding.ui

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ankursingh.postdocfunding.data.AppHub
import com.ankursingh.postdocfunding.data.ApplicationStage
import com.ankursingh.postdocfunding.data.AutoSyncConfig
import com.ankursingh.postdocfunding.data.BiometricCapability
import com.ankursingh.postdocfunding.data.BiometricStatus
import com.ankursingh.postdocfunding.data.CompareItem
import com.ankursingh.postdocfunding.data.ConferenceProfileStore
import com.ankursingh.postdocfunding.data.ConferenceResearchProfile
import com.ankursingh.postdocfunding.data.ComputedProgramFinancials
import com.ankursingh.postdocfunding.data.ConnectedHandles
import com.ankursingh.postdocfunding.data.Country
import com.ankursingh.postdocfunding.data.CoupleMatchPair
import com.ankursingh.postdocfunding.data.CouplesConfig
import com.ankursingh.postdocfunding.data.CustomLanguagePack
import com.ankursingh.postdocfunding.data.DatasheetColumn
import com.ankursingh.postdocfunding.data.DatasheetLayoutPrefs
import com.ankursingh.postdocfunding.data.DatasheetRow
import com.ankursingh.postdocfunding.data.DegreeFilter
import com.ankursingh.postdocfunding.data.DiscoveredOpportunity
import com.ankursingh.postdocfunding.data.DisplaySettings
import com.ankursingh.postdocfunding.data.DownloadedResource
import com.ankursingh.postdocfunding.data.ExperienceLevel
import com.ankursingh.postdocfunding.data.FundingDataset
import com.ankursingh.postdocfunding.data.FundingProgram
import com.ankursingh.postdocfunding.data.FundingRepository
import com.ankursingh.postdocfunding.data.FxHistoryEntry
import com.ankursingh.postdocfunding.data.GoogleSyncConfig
import com.ankursingh.postdocfunding.data.HouseholdMode
import com.ankursingh.postdocfunding.data.LabsRepository
import com.ankursingh.postdocfunding.data.LiveCheckReport
import com.ankursingh.postdocfunding.data.OpportunityLevel
import com.ankursingh.postdocfunding.data.ProfileItemCategory
import com.ankursingh.postdocfunding.data.ProfileSourceKind
import com.ankursingh.postdocfunding.data.ProvenanceItem
import com.ankursingh.postdocfunding.data.ProfileAuthConfig
import com.ankursingh.postdocfunding.data.ProgramRecommendation
import com.ankursingh.postdocfunding.data.ProgramTrackerRecord
import com.ankursingh.postdocfunding.data.ResearchLab
import com.ankursingh.postdocfunding.data.ScanSourceStatus
import com.ankursingh.postdocfunding.data.SecurityAuditEntry
import com.ankursingh.postdocfunding.data.SecuritySettings
import com.ankursingh.postdocfunding.data.SecurityStore
import com.ankursingh.postdocfunding.data.SortColumn
import com.ankursingh.postdocfunding.data.StorageScheduleConfig
import com.ankursingh.postdocfunding.data.SyncRunLogEntry
import com.ankursingh.postdocfunding.data.TableFilterState
import com.ankursingh.postdocfunding.data.TrackedPosition
import com.ankursingh.postdocfunding.data.UserPrefsStore
import com.ankursingh.postdocfunding.data.UserProfile
import com.ankursingh.postdocfunding.data.VisitedItem
import com.ankursingh.postdocfunding.sync.AutoSyncScheduler
import com.ankursingh.postdocfunding.sync.ConferenceReminderScheduler
import com.ankursingh.postdocfunding.sync.StorageSyncScheduler
import com.ankursingh.postdocfunding.sync.SyncEngine
import com.ankursingh.postdocfunding.util.AppStrings
import com.ankursingh.postdocfunding.util.BiometricAuthManager
import com.ankursingh.postdocfunding.ui.components.GeneratedCoverLetterPreview
import com.ankursingh.postdocfunding.util.ConferenceDiscovery
import com.ankursingh.postdocfunding.util.ConferenceDiscoveryResult
import com.ankursingh.postdocfunding.util.ConferenceEvent
import com.ankursingh.postdocfunding.util.ConferenceEventFeedback
import com.ankursingh.postdocfunding.util.ConferenceIntelligence
import com.ankursingh.postdocfunding.util.ConferenceProfileExtractor
import com.ankursingh.postdocfunding.util.CoverLetterGenerator
import com.ankursingh.postdocfunding.util.CvParser
import com.ankursingh.postdocfunding.util.ExternalIntegrations
import com.ankursingh.postdocfunding.util.ExtractedFellowshipDraft
import com.ankursingh.postdocfunding.util.FellowshipPlaybookProvider
import com.ankursingh.postdocfunding.util.Formatters
import com.ankursingh.postdocfunding.util.ImportedPositionDraft
import com.ankursingh.postdocfunding.util.InternetDownloader
import com.ankursingh.postdocfunding.util.ParsedCvResult
import com.ankursingh.postdocfunding.util.PositionImportResult
import com.ankursingh.postdocfunding.util.PositionSourceImporter
import com.ankursingh.postdocfunding.util.SourceScanner
import com.ankursingh.postdocfunding.util.StorageArchiveManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.UUID

data class MainUiState(
    val dataset: FundingDataset? = null,
    val activeHub: AppHub = AppHub.FUNDING,
    val trackedPositions: List<TrackedPosition> = emptyList(),
    val canvasEnabledTracks: Set<String> = OpportunityLevel.defaultEnabledSet(),
    val labs: List<ResearchLab> = emptyList(),
    val displaySettings: DisplaySettings = DisplaySettings(),
    val customLanguages: List<CustomLanguagePack> = emptyList(),
    val downloads: List<DownloadedResource> = emptyList(),
    val fxHistory: List<FxHistoryEntry> = emptyList(),
    val isFetchingFx: Boolean = false,
    val fxStatusMsg: String? = null,
    val error: String? = null,
    // Multi-user state
    val profiles: List<UserProfile> = emptyList(),
    val activeProfile: UserProfile = UserPrefsStore.defaultNewUserProfile(),
    val customPrograms: List<FundingProgram> = emptyList(),
    val degreeFilter: DegreeFilter = DegreeFilter.ALL,
    // Navigation & filters
    val selectedTabIndex: Int = 0, // 0 = Overview Canvas, 1..N = Country Sub-Sheets
    val overviewCountryCode: String = "ALL",
    val householdMode: HouseholdMode = HouseholdMode.SINGLE,
    val fxOverrides: Map<String, Double> = emptyMap(),
    val trackers: Map<String, ProgramTrackerRecord> = emptyMap(),
    val countryFilters: Map<String, TableFilterState> = emptyMap(),
    // Dialogs & sheets
    val selectedProgram: FundingProgram? = null,
    val showExcludedDialog: Boolean = false,
    val showAssumptionsDialog: Boolean = false,
    val showProfilesDialog: Boolean = false,
    val showWizardDialog: Boolean = false,
    val wizardForNewUser: Boolean = false,
    val showScannerDialog: Boolean = false,
    val showUploadSourceDialog: Boolean = false,
    val showHandlesDialog: Boolean = false,
    val showLabsDialog: Boolean = false,
    val labsCountryFilter: String = "ALL",
    val labsContextProgram: String? = null,
    val showCurrencyToolsDialog: Boolean = false,
    val showSettingsBackupDialog: Boolean = false,
    val showDownloadsDialog: Boolean = false,
    val showCustomLanguageDialog: Boolean = false,
    val showSecurityDialog: Boolean = false,
    val showMyTrackerDialog: Boolean = false,
    val showImportPositionsDialog: Boolean = false,
    val isImportingPositions: Boolean = false,
    val lastPositionImportResult: PositionImportResult? = null,
    // Daily & user-specified Auto-Sync state
    val autoSyncConfig: AutoSyncConfig = AutoSyncConfig(),
    val syncRunLog: List<SyncRunLogEntry> = emptyList(),
    val showAutoSyncDialog: Boolean = false,
    val isAutoSyncing: Boolean = false,
    val showLiveCheckReportDialog: Boolean = false,
    val lastLiveCheckReport: LiveCheckReport? = null,
    // Side-by-side Compare Matrix state (2..10 items, mixing Fellowships & Positions!)
    val compareKeys: Set<String> = emptySet(),
    val compareSelectMode: Boolean = false,
    val showCompareDialog: Boolean = false,
    // Interactive Datasheet, Weekly CSV Storage & Daily 12:00 AM IST Excel (.xlsx) Sync
    val storageScheduleConfig: StorageScheduleConfig = StorageScheduleConfig(),
    val datasheetLayout: DatasheetLayoutPrefs = DatasheetLayoutPrefs(),
    val programIncorporatedDates: Map<String, String> = emptyMap(),
    val showDatasheetDialog: Boolean = false,
    val datasheetInitialTab: Int = 0,
    val isUpdatingStorage: Boolean = false,
    // v1.23.0: Map, ResearchRabbit Network Tree, Google Sync & Married/Couples Hub
    val showLabMapDialog: Boolean = false,
    val mapCouplePair: CoupleMatchPair? = null,
    val mapFocusLab: ResearchLab? = null,
    val showNetworkDialog: Boolean = false,
    val showGoogleSyncDialog: Boolean = false,
    val googleSyncConfig: GoogleSyncConfig = GoogleSyncConfig(),
    val couplesConfig: CouplesConfig = CouplesConfig(),
    // v1.24.0: Global Search & Recently Visited + Help Glossary
    val showSearchHistoryDialog: Boolean = false,
    val showHelpGlossaryDialog: Boolean = false,
    val recentlyVisited: List<VisitedItem> = emptyList(),
    // v1.27.0: Immediate Cover Letter Preview / Editor Dialog
    val coverLetterPreview: GeneratedCoverLetterPreview? = null,
    // Conferences & Seminars (Phases 1–5): Profile, discovery cache, feedback, sources, backend URL
    val conferenceProfile: ConferenceResearchProfile = ConferenceResearchProfile(),
    val conferenceDiscovery: ConferenceDiscoveryResult? = null,
    val conferenceFeedback: Map<String, ConferenceEventFeedback> = emptyMap(),
    val conferenceEnabledSources: Set<String> = ConferenceDiscovery.DEFAULT_SOURCES.filter { it.enabledByDefault }.map { it.id }.toSet(),
    val conferenceBackendUrl: String = "",
    val isFetchingConferences: Boolean = false,
    val isImportingConfSource: Boolean = false,
    val confSourceBanner: String? = null,
    // Biometric & Multi-User Security state
    val securitySettings: SecuritySettings = SecuritySettings(),
    val authConfigs: Map<String, ProfileAuthConfig> = emptyMap(),
    val auditLog: List<SecurityAuditEntry> = emptyList(),
    val biometricStatus: BiometricStatus = BiometricStatus(BiometricCapability.UNAVAILABLE, "Checking…", ""),
    val isAppLocked: Boolean = false,
    val pendingSwitchProfileId: String? = null,
    val lockErrorMsg: String? = null,
    // Internet downloads & custom language translation state
    val isDownloading: Boolean = false,
    val downloadStatusMsg: String? = null,
    val isTranslating: Boolean = false,
    val translationStatusMsg: String? = null,
    // Handle sync state
    val isSyncingHandles: Boolean = false,
    val handleSyncStatuses: List<ScanSourceStatus> = emptyList(),
    val handleSyncPosts: List<DiscoveredOpportunity> = emptyList(),
    // Scanner state
    val isScanning: Boolean = false,
    val discoveredItems: List<DiscoveredOpportunity> = emptyList(),
    val scanStatuses: List<ScanSourceStatus> = emptyList(),
    val scanBanner: String? = null,
    // CV upload feedback
    val lastParsedCv: ParsedCvResult? = null,
    val statusToast: String? = null,
    // Upload source draft pre-fill (e.g. from Scanner -> Import)
    val pendingDraft: ExtractedFellowshipDraft? = null,
    val isFetchingUrl: Boolean = false,
    // Visual toggles
    val ganttMonthsWindow: Int = 12,
    val ganttEligibleOnly: Boolean = true,
    val cardViewMode: Boolean = false,
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = UserPrefsStore(application)
    private val confProfileStore = ConferenceProfileStore(application)
    private val securityStore = SecurityStore(application)
    private val authTsFmt = DateTimeFormatter.ofPattern("MM-dd HH:mm")
    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    private fun load() {
        try {
            val baseDs = FundingRepository.loadDataset(getApplication())
            val labs = runCatching { LabsRepository.loadLabs(getApplication()) }.getOrDefault(emptyList())
            val settings = prefs.loadDisplaySettings()
            val customLangs = prefs.loadCustomLanguages()
            val downloads = prefs.loadDownloadedResources()
            val fxHist = prefs.loadFxHistory()
            val profiles = prefs.loadProfiles()
            val savedActiveId = prefs.loadActiveProfileId()
            val active = profiles.find { it.id == savedActiveId } ?: profiles.first()
            val secSettings = securityStore.loadSettings()
            val authCfgs = securityStore.loadAllAuthConfigs()
            val audit = securityStore.loadAuditLog()
            val bioStatus = BiometricAuthManager.checkCapability(getApplication())
            val syncCfg = prefs.loadAutoSyncConfig()
            val syncLog = prefs.loadSyncRunLog()
            val cachedItems = prefs.loadLatestSyncedItems()
            val storageCfg = prefs.loadStorageScheduleConfig()
            val gSyncCfg = prefs.loadGoogleSyncConfig()
            AutoSyncScheduler.schedule(getApplication(), syncCfg)
            StorageSyncScheduler.scheduleAll(getApplication(), storageCfg)
            val lockOnStart = secSettings.biometricLoginEnabled &&
                secSettings.requireAuthOnLaunch &&
                (authCfgs[active.id]?.isProtected == true)
            _uiState.update {
                it.copy(
                    labs = labs,
                    displaySettings = settings,
                    customLanguages = customLangs,
                    downloads = downloads,
                    fxHistory = fxHist,
                    securitySettings = secSettings,
                    authConfigs = authCfgs,
                    auditLog = audit,
                    biometricStatus = bioStatus,
                    autoSyncConfig = syncCfg,
                    syncRunLog = syncLog,
                    storageScheduleConfig = storageCfg,
                    googleSyncConfig = gSyncCfg,
                    discoveredItems = if (cachedItems.isNotEmpty()) cachedItems else it.discoveredItems,
                    isAppLocked = lockOnStart,
                )
            }
            // Smart app-open cue if last real-time sync is stale
            if (syncCfg.enabled && syncCfg.isStale()) {
                triggerFullSyncNow("App-Open Cue", silentIfOffline = true)
            }
            // Background catch-up for Weekly CSV storage & Daily 12:00 AM IST Excel (.xlsx)
            // Delayed slightly so first frame renders instantaneously with zero CPU contention.
            if (storageCfg.isWeeklyCsvStale() || storageCfg.isDailyIstExcelStale()) {
                viewModelScope.launch(Dispatchers.IO) {
                    delay(12_000L)
                    var latest = storageCfg
                    if (storageCfg.isWeeklyCsvStale()) {
                        runCatching { latest = StorageArchiveManager.updateWeeklyCsvArchive(getApplication()) }
                    }
                    if (storageCfg.isDailyIstExcelStale()) {
                        runCatching { latest = StorageArchiveManager.updateDailyIstExcelArchive(getApplication()) }
                    }
                    _uiState.update { it.copy(storageScheduleConfig = latest) }
                }
            }
            applyActiveProfileState(baseDs, profiles, active)
        } catch (e: Exception) {
            _uiState.update { it.copy(error = e.message ?: "Failed to load funding_data.json") }
        }
    }

    private fun applyActiveProfileState(
        baseDs: FundingDataset,
        profiles: List<UserProfile>,
        active: UserProfile,
    ) {
        val customs = prefs.loadCustomPrograms(active.id)
        val mergedPrograms = scoreAndMergePrograms(baseDs.programs, customs, active)
        val updatedCountries = recomputeCountries(baseDs.countries, mergedPrograms, baseDs.meta.indiaPppFactor)
        val mergedDs = baseDs.copy(countries = updatedCountries, programs = mergedPrograms)

        _uiState.update {
            it.copy(
                dataset = mergedDs,
                profiles = profiles,
                activeProfile = active,
                customPrograms = customs,
                trackedPositions = prefs.loadTrackedPositions(active.id),
                canvasEnabledTracks = prefs.loadCanvasEnabledTracks(active.id),
                degreeFilter = active.degreeTarget,
                trackers = prefs.loadTrackers(active.id),
                householdMode = prefs.loadHouseholdMode(active.id),
                fxOverrides = prefs.loadFxOverrides(active.id),
                compareKeys = prefs.loadCompareKeys(active.id),
                datasheetLayout = prefs.loadDatasheetLayout(active.id),
                programIncorporatedDates = prefs.loadProgramIncorporatedDates(active.id),
                couplesConfig = prefs.loadCouplesConfig(active.id),
                conferenceProfile = confProfileStore.load(active.id),
                conferenceDiscovery = confProfileStore.loadCachedDiscovery(active.id),
                conferenceFeedback = confProfileStore.loadFeedback(active.id),
                conferenceEnabledSources = confProfileStore.loadEnabledSources(active.id),
                conferenceBackendUrl = confProfileStore.loadBackendUrl(active.id),
                confSourceBanner = null,
                recentlyVisited = prefs.loadRecentlyVisited(active.id),
                selectedProgram = null,
            )
        }
    }

    /** Re-scores every program dynamically against the active user's CV domains & keywords! */
    private fun scoreAndMergePrograms(
        base: List<FundingProgram>,
        customs: List<FundingProgram>,
        profile: UserProfile,
    ): List<FundingProgram> = (customs + base).map { p ->
        val score = if (p.isCustom) p.fitScore else CvParser.computeDynamicFitScore(p, profile)
        p.copy(fitScore = score)
    }

    private fun recomputeCountries(
        countries: List<Country>,
        programs: List<FundingProgram>,
        indiaPpp: Double,
    ): List<Country> = countries.map { c ->
        val cProgs = programs.filter { it.countryCode == c.code }
        val elig = cProgs.filter { it.eligibilityIndian == "Eligible" }
        val ref = if (elig.isNotEmpty()) elig else cProgs
        if (ref.isEmpty()) c else c.copy(
            stats = c.stats.copy(
                totalPrograms = cProgs.size,
                eligiblePrograms = elig.size,
                avgFitScore = ref.map { it.fitScore }.average(),
                pppPriceRatioVsIndia = kotlin.math.round((c.fxToInr / (indiaPpp / c.pppLcuPerIntl)) * 100.0) / 100.0,
            ),
        )
    }

    private fun reloadFromBase(profiles: List<UserProfile>, active: UserProfile) {
        val baseDs = FundingRepository.loadDataset(getApplication())
        prefs.saveProfiles(profiles)
        prefs.saveActiveProfileId(active.id)
        applyActiveProfileState(baseDs, profiles, active)
    }

    // ---------- Multi-User Profile Actions ----------

    fun switchProfile(profileId: String) {
        val state = _uiState.value
        val target = state.profiles.find { it.id == profileId } ?: return
        val needsAuth = state.securitySettings.biometricLoginEnabled &&
            state.securitySettings.requireAuthOnSwitch &&
            (state.authConfigs[profileId]?.isProtected == true) &&
            (state.isAppLocked || profileId != state.activeProfile.id)
        if (needsAuth) {
            _uiState.update {
                it.copy(
                    showProfilesDialog = false,
                    isAppLocked = true,
                    pendingSwitchProfileId = profileId,
                    lockErrorMsg = null,
                )
            }
            return
        }
        performProfileSwitch(target, "Direct Toggle")
    }

    private fun performProfileSwitch(target: UserProfile, method: String) {
        reloadFromBase(_uiState.value.profiles, target)
        val updatedLog = securityStore.appendAudit("Profile Switch", target.name, method)
        _uiState.update {
            it.copy(
                isAppLocked = false,
                pendingSwitchProfileId = null,
                lockErrorMsg = null,
                auditLog = updatedLog,
                statusToast = "Switched to ${target.name} • Fit scores updated!",
            )
        }
    }

    fun createProfile(
        name: String,
        email: String,
        degreeTarget: DegreeFilter,
        citizenship: String,
        interests: List<String>,
        keywords: List<String>,
        cvFileName: String,
        cvSnippet: String,
    ) {
        val cleanName = name.trim().ifBlank { "New Researcher" }
        val newProfile = UserProfile(
            id = "usr_${UUID.randomUUID().toString().take(8)}",
            name = cleanName,
            email = email.trim(),
            degreeTarget = degreeTarget,
            citizenship = citizenship.trim().ifBlank { "India" },
            cvFileName = cvFileName,
            cvSnippet = cvSnippet.take(260),
            interests = interests.distinct(),
            keywords = keywords.distinct(),
            isDefault = false,
        )
        val updated = _uiState.value.profiles + newProfile
        reloadFromBase(updated, newProfile)
        _uiState.update {
            it.copy(
                showProfilesDialog = false,
                lastParsedCv = null,
                statusToast = "Created profile for $cleanName & rescored ${it.dataset?.programs?.size ?: 0} calls!",
            )
        }
    }

    fun updateActiveProfileFromCv(parsed: ParsedCvResult) {
        val cur = _uiState.value.activeProfile
        val updatedProfile = cur.copy(
            cvFileName = parsed.fileName,
            cvSnippet = parsed.rawText.take(260),
            interests = if (parsed.detectedDomains.isNotEmpty()) parsed.detectedDomains else cur.interests,
            keywords = if (parsed.detectedKeywords.isNotEmpty()) parsed.detectedKeywords else cur.keywords,
            degreeTarget = parsed.detectedDegreeTarget,
            email = cur.email.ifBlank { parsed.detectedEmail.orEmpty() },
        )
        val list = _uiState.value.profiles.map { if (it.id == cur.id) updatedProfile else it }
        reloadFromBase(list, updatedProfile)
        _uiState.update {
            it.copy(
                lastParsedCv = parsed,
                statusToast = "Scanned ${parsed.fileName}: found ${parsed.detectedDomains.size} domains!",
            )
        }
    }

    fun deleteProfile(profileId: String) {
        if (profileId == UserPrefsStore.DEFAULT_PROFILE_ID) return
        val remaining = _uiState.value.profiles.filterNot { it.id == profileId }
        if (remaining.isEmpty()) return
        BiometricAuthManager.deleteUserKey(profileId)
        securityStore.removeAuthConfig(profileId)
        val nextActive = if (_uiState.value.activeProfile.id == profileId) remaining.first() else _uiState.value.activeProfile
        reloadFromBase(remaining, nextActive)
        _uiState.update {
            it.copy(
                authConfigs = securityStore.loadAllAuthConfigs(),
                statusToast = "Deleted profile & purged its security keys",
            )
        }
    }

    fun parseCvFile(uri: Uri, onParsed: (ParsedCvResult) -> Unit) {
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) {
                val (name, text) = CvParser.extractTextFromUri(getApplication(), uri)
                CvParser.parseCvText(name, text)
            }
            _uiState.update { it.copy(lastParsedCv = res) }
            onParsed(res)
        }
    }

    fun showToast(msg: String) {
        _uiState.update { it.copy(statusToast = msg) }
    }

    fun clearToast() {
        _uiState.update { it.copy(statusToast = null) }
    }

    // ---------- Live Open-Access & Social Scanner ----------

    fun runLiveDiscoveryScan() {
        val profile = _uiState.value.activeProfile
        _uiState.update { it.copy(isScanning = true, scanBanner = "Scanning OpenAlex, Crossref, Bluesky & Reddit…") }
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                SourceScanner.scanLiveSources(profile)
            }
            _uiState.update {
                it.copy(
                    isScanning = false,
                    discoveredItems = result.opportunities,
                    scanStatuses = result.statuses,
                    scanBanner = "Found ${result.opportunities.size} live items • ${result.statuses.count { s -> s.status == "OK" }}/${result.statuses.size} APIs reachable",
                )
            }
        }
    }

    fun importDiscoveredItem(item: DiscoveredOpportunity) {
        val draft = CvParser.extractFellowshipFromSource(
            text = "${item.title}\n${item.summary}",
            url = item.url,
            sourceOrigin = "${item.sourceName} (${item.sourceType})",
        )
        _uiState.update {
            it.copy(
                showScannerDialog = false,
                pendingDraft = draft,
                showUploadSourceDialog = true,
            )
        }
    }

    fun importDiscoveredToTracker(item: DiscoveredOpportunity) {
        val ds = _uiState.value.dataset
        val draft = CvParser.extractFellowshipFromSource(
            text = "${item.title}\n${item.summary}",
            url = item.url,
            sourceOrigin = "${item.sourceName} (${item.sourceType})",
        )
        val countryObj = ds?.countries?.find { it.code == draft.countryCode }
        val countryName = countryObj?.name ?: "Germany"
        val city = countryObj?.hubCity ?: "Verify on listing"
        val currency = countryObj?.currency ?: "EUR"
        val taxPct = countryObj?.typicalPostdocTaxPct ?: 28.0
        val grossAnnual = if (draft.grossAnnualLocal > 0.0) draft.grossAnnualLocal else 60000.0
        val skillsList = item.matchedKeywords.ifEmpty { _uiState.value.activeProfile.skills.take(4) }
        val skillsStr = skillsList.joinToString(", ").ifBlank { "Verify required skills on listing" }
        val domainStr = draft.domains.joinToString(", ").ifBlank { "Biophysics / Life Sciences" }
        val piName = draft.funder.takeIf { it.isNotBlank() && it != "User Source" } ?: "Hiring PI / Group"
        val instName = countryObj?.keyInstitutes?.firstOrNull() ?: "See listing (${item.sourceName})"
        val dl = draft.deadlineDate ?: "Rolling / Verify"
        val link = item.url.ifBlank { TrackedPosition.MASTER_SHEET_URL }

        addTrackedPosition(
            level = draft.degreeLevel.ifBlank { "Postdoc" },
            title = item.title.take(90).ifBlank { draft.name },
            institution = instName,
            pi = piName,
            city = city,
            country = countryName,
            domain = domainStr,
            source = item.sourceName.ifBlank { "Open-Access Sync" },
            currency = currency,
            grossAnnual = grossAnnual,
            taxPct = taxPct,
            skills = skillsStr,
            deadline = dl,
            url = link,
        )
        _uiState.update {
            it.copy(
                showScannerDialog = false,
                showHandlesDialog = false,
                activeHub = AppHub.TRACKER,
                statusToast = "🧭 Added \"${item.title.take(36)}\" (18/18 A–R) to Positions Tracker!",
            )
        }
    }

    // ---------- Manual Source Upload (Link / PDF / DOCX / Paste) ----------

    fun fetchUrlIntoDraft(rawUrl: String, onDraft: (ExtractedFellowshipDraft, String?) -> Unit) {
        val normalized = if (rawUrl.startsWith("http://") || rawUrl.startsWith("https://")) rawUrl else "https://$rawUrl"
        _uiState.update { it.copy(isFetchingUrl = true) }
        viewModelScope.launch {
            val pair = withContext(Dispatchers.IO) {
                runCatching { SourceScanner.fetchUrlMetadata(normalized) }
            }
            _uiState.update { it.copy(isFetchingUrl = false) }
            pair.onSuccess { (title, body) ->
                val draft = CvParser.extractFellowshipFromSource("$title\n$body", normalized, "Web URL Import")
                onDraft(draft, null)
            }.onFailure { e ->
                val fallback = ExtractedFellowshipDraft(
                    name = "",
                    funder = "Imported Web Link",
                    countryCode = "DEU",
                    degreeLevel = if (_uiState.value.activeProfile.degreeTarget == DegreeFilter.PHD) "PhD" else "Postdoc",
                    grossAnnualLocal = 60000.0,
                    deadlineDate = null,
                    durationMonths = 24,
                    domains = _uiState.value.activeProfile.interests.take(3).ifEmpty { listOf("Cell Biology") },
                    url = normalized,
                    notes = "",
                    sourceOrigin = "Manual URL (Site blocked/login-walled)",
                )
                onDraft(fallback, "Site could not be scanned automatically (${e.message}). Please paste the text or fill key fields below — URL is saved!")
            }
        }
    }

    fun parseFellowshipFileIntoDraft(uri: Uri, onDraft: (ExtractedFellowshipDraft) -> Unit) {
        viewModelScope.launch {
            val draft = withContext(Dispatchers.IO) {
                val (fileName, text) = CvParser.extractTextFromUri(getApplication(), uri)
                CvParser.extractFellowshipFromSource(text, "", "Uploaded: $fileName")
            }
            onDraft(draft)
        }
    }

    fun saveCustomProgram(draft: ExtractedFellowshipDraft) {
        val ds = _uiState.value.dataset ?: return
        val country = ds.countries.find { it.code == draft.countryCode } ?: ds.countries.first()
        val fx = _uiState.value.fxOverrides[country.currency] ?: country.fxToInr
        val taxPct = country.typicalPostdocTaxPct
        val grossAnnual = draft.grossAnnualLocal.coerceAtLeast(0.0)
        val grossMonthly = grossAnnual / 12.0
        val netMonthlyLocal = grossMonthly * (1.0 - taxPct / 100.0)
        val livingLocal = country.avgLivingCostLocalMo
        val pppToIndia = ds.meta.indiaPppFactor / country.pppLcuPerIntl
        val pppEquiv = netMonthlyLocal * pppToIndia
        val pppRatio = fx / pppToIndia
        val refDate = LocalDate.parse(ds.meta.referenceDate)
        val dlDays = draft.deadlineDate?.let {
            runCatching { ChronoUnit.DAYS.between(refDate, LocalDate.parse(it)).toInt() }.getOrNull()
        }
        val status = when {
            dlDays == null -> "Rolling"
            dlDays < 0 -> "Closed (Next Cycle)"
            dlDays <= 90 -> "Open Now"
            else -> "Upcoming"
        }

        val custom = FundingProgram(
            id = "custom_${UUID.randomUUID().toString().take(8)}",
            countryCode = country.code,
            countryName = country.name,
            name = draft.name.trim().ifBlank { "Custom Opportunity" },
            funder = draft.funder.trim().ifBlank { "User Source" },
            category = "Uploaded Source",
            currency = country.currency,
            currencySymbol = country.currencySymbol,
            grossBasis = "User-Provided Gross Estimate",
            grossAnnualLocal = grossAnnual,
            grossMonthlyLocal = grossMonthly,
            grossAnnualInr = grossAnnual * fx,
            netMonthlyLocal = netMonthlyLocal,
            netAnnualLocal = netMonthlyLocal * 12.0,
            netMonthlyInr = netMonthlyLocal * fx,
            netAnnualInr = netMonthlyLocal * fx * 12.0,
            effectiveTaxPct = taxPct,
            taxNote = "Estimated using ${country.name} typical postdoc tax ($taxPct%). Edit if stipend is tax-free.",
            avgLivingCostLocalMo = livingLocal,
            avgLivingCostInrMo = livingLocal * fx,
            estSavingsMonthlyLocal = netMonthlyLocal - livingLocal,
            estSavingsMonthlyInr = (netMonthlyLocal - livingLocal) * fx,
            pppLcuPerIntl = country.pppLcuPerIntl,
            pppPriceRatioVsIndia = pppRatio,
            pppEquivIndiaInrMo = pppEquiv,
            researchGrantAnnualLocal = 0.0,
            researchGrantAnnualInr = 0.0,
            relocationAllowanceLocal = 0.0,
            familyAllowanceMonthlyLocal = 0.0,
            durationMonths = draft.durationMonths.coerceAtLeast(6),
            status = status,
            openDate = ds.meta.referenceDate,
            eoiDate = null,
            deadlineDate = draft.deadlineDate,
            interviewDate = null,
            resultDate = null,
            startDate = null,
            daysToDeadline = dlDays,
            cycleNote = "Imported from ${draft.sourceOrigin}",
            eligibilityIndian = "Eligible",
            eligibilityNote = "Verify exact citizenship rules on the linked call/source document.",
            fitScore = 88,
            fitReasons = "User-uploaded match: ${draft.domains.joinToString(", ")}",
            portable = false,
            degreeLevel = draft.degreeLevel,
            isCustom = true,
            sourceOrigin = draft.sourceOrigin,
            domainTags = draft.domains,
            url = draft.url.ifBlank { "https://google.com" },
            matchedLabs = "User-specified host / institution",
            priority = if (dlDays != null && dlDays in 0..45) "Critical" else "High",
            notes = draft.notes,
        )

        val profileId = _uiState.value.activeProfile.id
        val updatedCustoms = listOf(custom) + _uiState.value.customPrograms
        prefs.saveCustomPrograms(profileId, updatedCustoms)
        reloadFromBase(_uiState.value.profiles, _uiState.value.activeProfile)
        _uiState.update {
            it.copy(
                showUploadSourceDialog = false,
                pendingDraft = null,
                statusToast = "Added \"${custom.name}\" to ${country.shortName} & Canvas!",
            )
        }
    }

    fun deleteCustomProgram(programId: String) {
        val profileId = _uiState.value.activeProfile.id
        val updated = _uiState.value.customPrograms.filterNot { it.id == programId }
        prefs.saveCustomPrograms(profileId, updated)
        reloadFromBase(_uiState.value.profiles, _uiState.value.activeProfile)
        _uiState.update { it.copy(selectedProgram = null, statusToast = "Removed custom opportunity") }
    }

    // ---------- Existing Controls ----------

    fun setDegreeFilter(filter: DegreeFilter) {
        val cur = _uiState.value.activeProfile
        val updatedProfile = cur.copy(degreeTarget = filter)
        val list = _uiState.value.profiles.map { if (it.id == cur.id) updatedProfile else it }
        prefs.saveProfiles(list)
        _uiState.update { it.copy(degreeFilter = filter, activeProfile = updatedProfile, profiles = list) }
    }

    fun selectTab(index: Int) {
        _uiState.update { it.copy(selectedTabIndex = index) }
    }

    fun toggleCanvasTrack(trackLabel: String) {
        val cur = _uiState.value.canvasEnabledTracks
        val next = if (trackLabel in cur) cur - trackLabel else cur + trackLabel
        prefs.saveCanvasEnabledTracks(_uiState.value.activeProfile.id, next)
        _uiState.update { it.copy(canvasEnabledTracks = next) }
    }

    fun setAllCanvasTracks(enableAll: Boolean) {
        val next = if (enableAll) OpportunityLevel.defaultEnabledSet() else emptySet()
        prefs.saveCanvasEnabledTracks(_uiState.value.activeProfile.id, next)
        _uiState.update { it.copy(canvasEnabledTracks = next) }
    }

    fun selectHub(hub: AppHub) {
        _uiState.update { it.copy(activeHub = hub) }
    }

    fun notify(msg: String) {
        _uiState.update { it.copy(statusToast = msg) }
    }

    fun addTrackedPosition(
        level: String, title: String, institution: String, pi: String,
        city: String, country: String, domain: String, source: String,
        currency: String, grossAnnual: Double, taxPct: Double,
        skills: String, deadline: String, url: String,
    ) {
        val fxMap = effectiveFxMap()
        val fx = fxMap[currency] ?: 95.0
        val sym = Formatters.currencySymbolFor(currency)
        val grossMo = grossAnnual / 12.0
        val netMoLocal = grossMo * (1.0 - taxPct / 100.0)
        val folder = CoverLetterGenerator.ensureLabFolder(getApplication(), country, institution, pi)
        val pos = TrackedPosition(
            id = "tp_${UUID.randomUUID().toString().take(8)}",
            level = level,
            dateDiscovered = LocalDate.now().toString(),
            positionTitle = title,
            institution = institution,
            piOrLab = pi,
            location = "$city, $country",
            country = country,
            researchDomain = domain,
            sourcePlatform = source,
            currency = currency,
            currencySymbol = sym,
            statedGrossSalary = "${Formatters.formatLocal(sym, grossAnnual)}/yr",
            grossAnnualLocal = grossAnnual,
            taxDeductionPct = taxPct,
            monthlyNetLocal = netMoLocal,
            monthlyGrossInr = grossMo * fx,
            monthlyNetInr = netMoLocal * fx,
            matchingSkills = skills,
            applicationDeadline = deadline,
            applicationLink = url,
            applicationStatus = "Discovered",
            coverLetterUrlOrPath = "Pending — tap Gen Cover Letter",
            driveFolderUrlOrPath = folder.absolutePath,
        )
        val updated = listOf(pos) + _uiState.value.trackedPositions
        prefs.saveTrackedPositions(_uiState.value.activeProfile.id, updated)
        _uiState.update { it.copy(trackedPositions = updated, statusToast = "✅ Added 18/18 complete A–R entry for $pi!") }
    }

    fun generateCoverLetterForPosition(pos: TrackedPosition) {
        runCatching {
            val (letterFile, folder) = CoverLetterGenerator.generateCoverLetter(getApplication(), _uiState.value.activeProfile, pos)
            val bodyText = letterFile.readText(Charsets.UTF_8)
            val updated = _uiState.value.trackedPositions.map {
                if (it.id == pos.id) {
                    it.copy(
                        coverLetterUrlOrPath = letterFile.absolutePath,
                        driveFolderUrlOrPath = folder.absolutePath,
                    )
                } else it
            }
            prefs.saveTrackedPositions(_uiState.value.activeProfile.id, updated)
            _uiState.update {
                it.copy(
                    trackedPositions = updated,
                    coverLetterPreview = GeneratedCoverLetterPreview(
                        title = "${pos.piOrLab} • ${pos.institution}",
                        fileName = letterFile.name,
                        filePath = letterFile.absolutePath,
                        folderPath = folder.absolutePath,
                        bodyText = bodyText,
                    ),
                    statusToast = "📝 Generated ${letterFile.name}",
                )
            }
        }.onFailure { e ->
            _uiState.update { it.copy(statusToast = "Cover letter error: ${e.message ?: "could not generate"}") }
        }
    }

    fun openExistingCoverLetter(pos: TrackedPosition) {
        val f = java.io.File(pos.coverLetterUrlOrPath)
        if (f.exists()) {
            runCatching {
                _uiState.update {
                    it.copy(
                        coverLetterPreview = GeneratedCoverLetterPreview(
                            title = "${pos.piOrLab} • ${pos.institution}",
                            fileName = f.name,
                            filePath = f.absolutePath,
                            folderPath = f.parent ?: pos.driveFolderUrlOrPath,
                            bodyText = f.readText(Charsets.UTF_8),
                        ),
                    )
                }
            }.onFailure { generateCoverLetterForPosition(pos) }
        } else {
            generateCoverLetterForPosition(pos)
        }
    }

    fun saveEditedCoverLetter(filePath: String, updatedText: String) {
        runCatching {
            java.io.File(filePath).writeText(updatedText, Charsets.UTF_8)
            _uiState.update { cur ->
                cur.copy(
                    coverLetterPreview = cur.coverLetterPreview?.copy(bodyText = updatedText),
                    statusToast = "✅ Saved edits to cover letter!",
                )
            }
        }.onFailure { e ->
            _uiState.update { it.copy(statusToast = "Save failed: ${e.message ?: "unknown error"}") }
        }
    }

    fun dismissCoverLetterPreview() {
        _uiState.update { it.copy(coverLetterPreview = null) }
    }

    fun updateTrackedPositionStatus(id: String, newStatus: String) {
        val updated = _uiState.value.trackedPositions.map {
            if (it.id == id) it.copy(applicationStatus = newStatus) else it
        }
        prefs.saveTrackedPositions(_uiState.value.activeProfile.id, updated)
        _uiState.update { it.copy(trackedPositions = updated) }
    }

    fun toggleTrackedPositionBookmark(id: String) {
        val updated = _uiState.value.trackedPositions.map {
            if (it.id == id) it.copy(bookmarked = !it.bookmarked) else it
        }
        prefs.saveTrackedPositions(_uiState.value.activeProfile.id, updated)
        _uiState.update { it.copy(trackedPositions = updated) }
    }

    fun toggleTrackedPositionDoc(id: String, docId: String) {
        val updated = _uiState.value.trackedPositions.map { p ->
            if (p.id == id) {
                val nextDocs = p.readyDocs.toMutableSet().apply {
                    if (!add(docId)) remove(docId)
                }
                p.copy(readyDocs = nextDocs)
            } else p
        }
        prefs.saveTrackedPositions(_uiState.value.activeProfile.id, updated)
        _uiState.update { it.copy(trackedPositions = updated) }
    }

    fun updateTrackedPositionLinksAndDocs(id: String, submittedUrl: String, extraDocsNote: String) {
        val updated = _uiState.value.trackedPositions.map { p ->
            if (p.id == id) p.copy(submittedUrl = submittedUrl.trim(), extraDocsNote = extraDocsNote.trim()) else p
        }
        prefs.saveTrackedPositions(_uiState.value.activeProfile.id, updated)
        _uiState.update { it.copy(trackedPositions = updated, statusToast = "Saved application link & document notes!") }
    }

    fun deleteTrackedPosition(id: String) {
        val updated = _uiState.value.trackedPositions.filterNot { it.id == id }
        prefs.saveTrackedPositions(_uiState.value.activeProfile.id, updated)
        _uiState.update { it.copy(trackedPositions = updated, statusToast = "Removed tracked position") }
    }

    fun selectOverviewCountry(code: String) {
        _uiState.update { it.copy(overviewCountryCode = code) }
    }

    fun setHouseholdMode(mode: HouseholdMode) {
        prefs.saveHouseholdMode(_uiState.value.activeProfile.id, mode)
        _uiState.update { it.copy(householdMode = mode) }
    }

    fun setFxOverride(currency: String, rate: Double?) {
        _uiState.update { state ->
            val updated = state.fxOverrides.toMutableMap()
            if (rate == null || rate <= 0.0) updated.remove(currency) else updated[currency] = rate
            prefs.saveFxOverrides(state.activeProfile.id, updated)
            state.copy(fxOverrides = updated)
        }
    }

    fun resetAllFxOverrides() {
        prefs.saveFxOverrides(_uiState.value.activeProfile.id, emptyMap())
        _uiState.update { it.copy(fxOverrides = emptyMap()) }
    }

    fun setGanttWindow(months: Int) {
        _uiState.update { it.copy(ganttMonthsWindow = months) }
    }

    fun toggleGanttEligibleOnly() {
        _uiState.update { it.copy(ganttEligibleOnly = !it.ganttEligibleOnly) }
    }

    fun toggleCardViewMode() {
        _uiState.update { it.copy(cardViewMode = !it.cardViewMode) }
    }

    fun openProgramDetail(program: FundingProgram?) {
        if (program != null) {
            recordVisit("prog_${program.id}", "Fellowship", program.name, "${program.countryName} • Fit ${program.fitScore}%")
        }
        _uiState.update { it.copy(selectedProgram = program) }
    }

    fun setShowExcludedDialog(show: Boolean) {
        _uiState.update { it.copy(showExcludedDialog = show) }
    }

    fun setShowAssumptionsDialog(show: Boolean) {
        _uiState.update { it.copy(showAssumptionsDialog = show) }
    }

    fun setShowProfilesDialog(show: Boolean) {
        _uiState.update { it.copy(showProfilesDialog = show) }
    }

    fun openPersonalizationWizard(forNewUser: Boolean) {
        _uiState.update {
            it.copy(
                showProfilesDialog = false,
                showWizardDialog = true,
                wizardForNewUser = forNewUser,
            )
        }
    }

    fun dismissWizard() {
        _uiState.update { it.copy(showWizardDialog = false) }
    }

    fun saveWizardProfile(
        updateExisting: Boolean,
        name: String,
        citizenship: String,
        experienceLevel: ExperienceLevel,
        degreeTarget: DegreeFilter,
        publicationsCount: Int,
        interests: List<String>,
        skills: List<String>,
        preferredRegions: List<String>,
        goals: List<String>,
        customInterestNote: String,
    ) {
        val snippet = buildString {
            append(experienceLevel.shortLabel)
            if (publicationsCount > 0) append(" • $publicationsCount+ pubs")
            if (interests.isNotEmpty()) append(" • ").append(interests.take(3).joinToString(", "))
            if (skills.isNotEmpty()) append(" • Skills: ").append(skills.take(3).joinToString(", "))
        }
        val autoKeywords = (interests + skills + customInterestNote.split(Regex("[^A-Za-z0-9-]+")))
            .map { it.trim().lowercase() }
            .filter { it.length >= 3 }
            .distinct()

        if (updateExisting) {
            val cur = _uiState.value.activeProfile
            val updatedProfile = cur.copy(
                name = name.trim().ifBlank { cur.name },
                citizenship = citizenship.trim().ifBlank { cur.citizenship },
                experienceLevel = experienceLevel,
                degreeTarget = degreeTarget,
                publicationsCount = publicationsCount,
                interests = interests,
                skills = skills,
                preferredRegions = preferredRegions,
                goals = goals,
                customInterestNote = customInterestNote,
                keywords = autoKeywords,
                cvSnippet = snippet,
            )
            val list = _uiState.value.profiles.map { if (it.id == cur.id) updatedProfile else it }
            reloadFromBase(list, updatedProfile)
            _uiState.update {
                it.copy(
                    showWizardDialog = false,
                    statusToast = "✨ Updated recommendations for ${updatedProfile.name}!",
                )
            }
        } else {
            val cleanName = name.trim().ifBlank { "New Researcher" }
            val newProfile = UserProfile(
                id = "usr_${UUID.randomUUID().toString().take(8)}",
                name = cleanName,
                degreeTarget = degreeTarget,
                citizenship = citizenship.trim().ifBlank { "India" },
                cvSnippet = snippet,
                interests = interests,
                keywords = autoKeywords,
                skills = skills,
                experienceLevel = experienceLevel,
                publicationsCount = publicationsCount,
                preferredRegions = preferredRegions,
                goals = goals,
                customInterestNote = customInterestNote,
                isDefault = false,
            )
            val list = _uiState.value.profiles + newProfile
            reloadFromBase(list, newProfile)
            _uiState.update {
                it.copy(
                    showWizardDialog = false,
                    statusToast = "✨ Profile ready for $cleanName — top matches updated!",
                )
            }
        }
    }

    fun getRecommendations(limit: Int = 5): List<ProgramRecommendation> {
        val state = _uiState.value
        val ds = state.dataset ?: return emptyList()
        val countryMap = ds.countries.associateBy { it.code }
        return ds.programs
            .filter { matchesDegree(it, state.degreeFilter) && it.eligibilityIndian == "Eligible" }
            .map { p ->
                val c = countryMap[p.countryCode]
                val fin = computeFinancials(p)
                CvParser.buildRecommendation(p, state.activeProfile, c, fin)
            }
            .distinctBy { r ->
                when {
                    r.program.name.startsWith("EMBO ") -> "EMBO-REC"
                    r.program.name.startsWith("MSCA ") -> "MSCA-REC"
                    r.program.name.startsWith("HFSP ") -> "HFSP-REC"
                    else -> r.program.id
                }
            }
            .sortedByDescending { it.score }
            .take(limit)
    }

    fun setShowScannerDialog(show: Boolean) {
        _uiState.update { it.copy(showScannerDialog = show) }
    }

    fun setShowUploadSourceDialog(show: Boolean) {
        _uiState.update { it.copy(showUploadSourceDialog = show, pendingDraft = if (!show) null else it.pendingDraft) }
    }

    fun setShowHandlesDialog(show: Boolean) {
        _uiState.update { it.copy(showHandlesDialog = show) }
    }

    fun openLabsExplorer(countryCode: String = "ALL", contextProgram: String? = null) {
        _uiState.update {
            it.copy(
                showLabsDialog = true,
                labsCountryFilter = countryCode,
                labsContextProgram = contextProgram,
                selectedProgram = null,
            )
        }
    }

    fun dismissLabsDialog() {
        _uiState.update { it.copy(showLabsDialog = false) }
    }

    fun setShowCurrencyToolsDialog(show: Boolean) {
        _uiState.update { it.copy(showCurrencyToolsDialog = show) }
    }

    fun setShowSettingsBackupDialog(show: Boolean) {
        _uiState.update { it.copy(showSettingsBackupDialog = show) }
    }

    fun setShowDownloadsDialog(show: Boolean) {
        _uiState.update { it.copy(showDownloadsDialog = show) }
    }

    fun setShowCustomLanguageDialog(show: Boolean) {
        _uiState.update { it.copy(showCustomLanguageDialog = show, translationStatusMsg = if (!show) null else it.translationStatusMsg) }
    }

    // ---------- Biometric & Multi-User Security Protocol Actions ----------

    fun setShowSecurityDialog(show: Boolean) {
        val bio = BiometricAuthManager.checkCapability(getApplication())
        _uiState.update { it.copy(showSecurityDialog = show, biometricStatus = bio) }
    }

    fun updateSecuritySettings(settings: SecuritySettings) {
        securityStore.saveSettings(settings)
        _uiState.update { it.copy(securitySettings = settings) }
    }

    fun toggleProtectProfile(profileId: String, protect: Boolean) {
        val cur = _uiState.value.authConfigs[profileId] ?: ProfileAuthConfig(profileId)
        val bioStatus = BiometricAuthManager.checkCapability(getApplication())
        if (protect && !cur.hasPin() && bioStatus.capability != BiometricCapability.READY_STRONG && bioStatus.capability != BiometricCapability.READY_DEVICE_CREDENTIAL) {
            _uiState.update { it.copy(statusToast = "Set a PIN or enroll Android biometrics before locking this user.") }
            return
        }
        val nextCfg = cur.copy(isProtected = protect)
        securityStore.saveAuthConfig(nextCfg)
        val pName = _uiState.value.profiles.find { it.id == profileId }?.name ?: profileId
        val nextLog = securityStore.appendAudit(if (protect) "Profile Protected" else "Protection Disabled", pName, "User Settings")
        val nextSec = if (protect && !_uiState.value.securitySettings.biometricLoginEnabled) {
            _uiState.value.securitySettings.copy(biometricLoginEnabled = true).also { securityStore.saveSettings(it) }
        } else _uiState.value.securitySettings
        _uiState.update {
            it.copy(
                securitySettings = nextSec,
                authConfigs = securityStore.loadAllAuthConfigs(),
                auditLog = nextLog,
                statusToast = if (protect) "🔒 Protection enabled for $pName" else "Protection disabled for $pName",
            )
        }
    }

    fun setProfilePin(profileId: String, pin: String) {
        val (salt, hash) = BiometricAuthManager.generateSaltAndHash(pin)
        val cur = _uiState.value.authConfigs[profileId] ?: ProfileAuthConfig(profileId)
        val nextCfg = cur.copy(
            isProtected = true,
            pinSaltB64 = salt,
            pinHashB64 = hash,
            pinLength = pin.length,
            failedAttempts = 0,
            lockoutUntilEpochMs = 0L,
        )
        securityStore.saveAuthConfig(nextCfg)
        val nextSec = _uiState.value.securitySettings.copy(biometricLoginEnabled = true)
        securityStore.saveSettings(nextSec)
        val pName = _uiState.value.profiles.find { it.id == profileId }?.name ?: profileId
        val nextLog = securityStore.appendAudit("PIN Configured", pName, "PBKDF2-SHA256 (120k)")
        _uiState.update {
            it.copy(
                securitySettings = nextSec,
                authConfigs = securityStore.loadAllAuthConfigs(),
                auditLog = nextLog,
                statusToast = "🔐 PIN saved & protection enabled for $pName",
            )
        }
    }

    fun bindBiometricKeyForProfile(profileId: String) {
        val ok = BiometricAuthManager.createOrResetUserKey(profileId)
        val pName = _uiState.value.profiles.find { it.id == profileId }?.name ?: profileId
        if (ok) {
            val cur = _uiState.value.authConfigs[profileId] ?: ProfileAuthConfig(profileId)
            val nextCfg = cur.copy(isProtected = true, biometricBound = true)
            securityStore.saveAuthConfig(nextCfg)
            val nextSec = _uiState.value.securitySettings.copy(biometricLoginEnabled = true)
            securityStore.saveSettings(nextSec)
            val nextLog = securityStore.appendAudit("Biometric Key Bound", pName, "KeyStore AES-256-GCM")
            _uiState.update {
                it.copy(
                    securitySettings = nextSec,
                    authConfigs = securityStore.loadAllAuthConfigs(),
                    auditLog = nextLog,
                    statusToast = "🛡️ Hardware AES-256-GCM biometric key bound for $pName!",
                )
            }
        } else {
            _uiState.update { it.copy(statusToast = "Could not bind KeyStore biometric key — check device lock.") }
        }
    }

    fun clearProfileLock(profileId: String) {
        BiometricAuthManager.deleteUserKey(profileId)
        securityStore.removeAuthConfig(profileId)
        val pName = _uiState.value.profiles.find { it.id == profileId }?.name ?: profileId
        val nextLog = securityStore.appendAudit("Lock Reset", pName, "User Settings")
        _uiState.update {
            it.copy(
                authConfigs = securityStore.loadAllAuthConfigs(),
                auditLog = nextLog,
                statusToast = "Reset lock & deleted KeyStore key for $pName",
            )
        }
    }

    fun lockNow() {
        val active = _uiState.value.activeProfile
        val cfg = _uiState.value.authConfigs[active.id]
        val nextLog = securityStore.appendAudit("Manual Lock", active.name, "User Trigger")
        _uiState.update {
            it.copy(
                showSecurityDialog = false,
                showProfilesDialog = false,
                isAppLocked = cfg?.isProtected == true || it.securitySettings.biometricLoginEnabled,
                pendingSwitchProfileId = null,
                lockErrorMsg = null,
                auditLog = nextLog,
            )
        }
    }

    fun cancelPendingSwitch() {
        val activeProtected = _uiState.value.authConfigs[_uiState.value.activeProfile.id]?.isProtected == true
        _uiState.update {
            it.copy(
                pendingSwitchProfileId = null,
                lockErrorMsg = null,
                isAppLocked = if (it.pendingSwitchProfileId != null && !activeProtected) false else it.isAppLocked,
            )
        }
    }

    fun onSelectProfileFromLockScreen(profileId: String) {
        val target = _uiState.value.profiles.find { it.id == profileId } ?: return
        val cfg = _uiState.value.authConfigs[profileId]
        if (cfg?.isProtected != true) {
            performProfileSwitch(target, "Unlocked Toggle")
        } else {
            _uiState.update { it.copy(pendingSwitchProfileId = profileId, lockErrorMsg = null) }
        }
    }

    fun triggerBiometricUnlock(activityContext: Context) {
        val state = _uiState.value
        val targetId = state.pendingSwitchProfileId ?: state.activeProfile.id
        val target = state.profiles.find { it.id == targetId } ?: state.activeProfile
        val cfg = state.authConfigs[targetId] ?: ProfileAuthConfig(targetId)

        BiometricAuthManager.promptBiometric(
            context = activityContext,
            profileId = target.id,
            title = "Unlock ${target.name}",
            subtitle = if (state.pendingSwitchProfileId != null) "Authenticate to switch FellowLift user" else "Authenticate to access FellowLift",
            allowDeviceCredentialFallback = state.securitySettings.allowDeviceCredentialFallback,
            biometricBound = cfg.biometricBound,
            onSuccess = { method ->
                val updatedCfg = cfg.copy(
                    failedAttempts = 0,
                    lockoutUntilEpochMs = 0L,
                    lastAuthAt = LocalDateTime.now().format(authTsFmt),
                )
                securityStore.saveAuthConfig(updatedCfg)
                val log = securityStore.appendAudit("Biometric Unlock", target.name, method)
                _uiState.update {
                    it.copy(
                        authConfigs = securityStore.loadAllAuthConfigs(),
                        auditLog = log,
                        lockErrorMsg = null,
                    )
                }
                if (target.id != state.activeProfile.id) {
                    performProfileSwitch(target, method)
                } else {
                    _uiState.update { it.copy(isAppLocked = false, pendingSwitchProfileId = null) }
                }
            },
            onKeyInvalidated = {
                val updatedCfg = cfg.copy(biometricBound = false)
                securityStore.saveAuthConfig(updatedCfg)
                val log = securityStore.appendAudit("Key Invalidated", target.name, "Biometrics Changed")
                _uiState.update {
                    it.copy(
                        authConfigs = securityStore.loadAllAuthConfigs(),
                        auditLog = log,
                        lockErrorMsg = "Device biometrics changed — KeyStore key invalidated for safety. Use PIN & re-bind key.",
                    )
                }
            },
            onFallbackToPin = {
                _uiState.update {
                    it.copy(lockErrorMsg = if (cfg.hasPin()) "Enter your App PIN below." else "Biometric cancelled — tap Biometric again to unlock.")
                }
            },
            onError = { err ->
                _uiState.update { it.copy(lockErrorMsg = err) }
            },
        )
    }

    fun submitPinUnlock(pin: String) {
        val state = _uiState.value
        val targetId = state.pendingSwitchProfileId ?: state.activeProfile.id
        val target = state.profiles.find { it.id == targetId } ?: state.activeProfile
        val cfg = state.authConfigs[targetId] ?: ProfileAuthConfig(targetId)
        val now = System.currentTimeMillis()

        if (cfg.isLockedOut(now)) {
            _uiState.update { it.copy(lockErrorMsg = "Locked out for ${cfg.remainingLockoutSec(now)}s due to failed attempts.") }
            return
        }
        if (BiometricAuthManager.verifyPin(pin, cfg.pinSaltB64, cfg.pinHashB64)) {
            val okCfg = cfg.copy(
                failedAttempts = 0,
                lockoutUntilEpochMs = 0L,
                lastAuthAt = LocalDateTime.now().format(authTsFmt),
            )
            securityStore.saveAuthConfig(okCfg)
            val log = securityStore.appendAudit("PIN Unlock", target.name, "PBKDF2-SHA256")
            _uiState.update { it.copy(authConfigs = securityStore.loadAllAuthConfigs(), auditLog = log, lockErrorMsg = null) }
            if (target.id != state.activeProfile.id) {
                performProfileSwitch(target, "PIN (PBKDF2-SHA256)")
            } else {
                _uiState.update { it.copy(isAppLocked = false, pendingSwitchProfileId = null) }
            }
        } else {
            val fails = cfg.failedAttempts + 1
            val lockMs = BiometricAuthManager.computeLockoutMs(fails)
            val until = if (lockMs > 0L) now + lockMs else 0L
            securityStore.saveAuthConfig(cfg.copy(failedAttempts = fails, lockoutUntilEpochMs = until))
            val ev = if (lockMs > 0L) "Lockout Triggered" else "Failed PIN"
            val log = securityStore.appendAudit(ev, target.name, "Attempt #$fails")
            _uiState.update {
                it.copy(
                    authConfigs = securityStore.loadAllAuthConfigs(),
                    auditLog = log,
                    lockErrorMsg = if (lockMs > 0L) {
                        "Incorrect PIN ($fails attempts). Locked out for ${lockMs / 1000}s."
                    } else {
                        "Incorrect PIN (attempt $fails/5 before lockout)."
                    },
                )
            }
        }
    }

    fun onAppBackgrounded() {
        securityStore.saveLastBackgroundAtMs(System.currentTimeMillis())
    }

    fun onAppResumed() {
        val state = _uiState.value
        val bioStatus = BiometricAuthManager.checkCapability(getApplication())
        val sec = state.securitySettings
        val lastBg = securityStore.loadLastBackgroundAtMs()
        if (sec.biometricLoginEnabled && sec.autoLockMinutes >= 0 && lastBg > 0L &&
            (state.authConfigs[state.activeProfile.id]?.isProtected == true)
        ) {
            val elapsed = System.currentTimeMillis() - lastBg
            val threshold = sec.autoLockMinutes * 60_000L
            if (elapsed >= threshold && !state.isAppLocked) {
                val log = securityStore.appendAudit("Auto-Lock", state.activeProfile.name, "Background Timeout (${sec.autoLockMinutes}m)")
                _uiState.update { it.copy(isAppLocked = true, biometricStatus = bioStatus, auditLog = log, lockErrorMsg = null) }
                return
            }
        }
        _uiState.update { it.copy(biometricStatus = bioStatus) }
    }

    // ---------- Internet Download Center Actions ----------

    fun downloadFromUrl(rawUrl: String, customName: String?) {
        _uiState.update { it.copy(isDownloading = true, downloadStatusMsg = "Downloading from internet…") }
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) {
                InternetDownloader.downloadToStorage(getApplication(), rawUrl, customName)
            }
            res.onSuccess { item ->
                val updated = listOf(item) + _uiState.value.downloads
                prefs.saveDownloadedResources(updated)
                _uiState.update {
                    it.copy(
                        isDownloading = false,
                        downloads = updated,
                        downloadStatusMsg = "✅ Saved \"${item.fileName}\" (${InternetDownloader.formatSize(item.sizeBytes)}) as ${item.detectedKind}",
                        statusToast = "⬇ Downloaded ${item.fileName}!",
                    )
                }
            }.onFailure { e ->
                _uiState.update {
                    it.copy(
                        isDownloading = false,
                        downloadStatusMsg = "Download failed: ${e.message}",
                    )
                }
            }
        }
    }

    fun downloadFeedSnapshot() {
        val profile = _uiState.value.activeProfile
        _uiState.update { it.copy(isDownloading = true, downloadStatusMsg = "Fetching & caching live OpenAlex/Crossref/Bluesky/Reddit feed…") }
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) {
                InternetDownloader.downloadFeedSnapshot(getApplication(), profile)
            }
            res.onSuccess { (item, count) ->
                val updated = listOf(item) + _uiState.value.downloads
                prefs.saveDownloadedResources(updated)
                _uiState.update {
                    it.copy(
                        isDownloading = false,
                        downloads = updated,
                        downloadStatusMsg = "✅ Cached $count live items offline (${item.fileName})",
                        statusToast = "📡 Cached $count live research items offline!",
                    )
                }
            }.onFailure { e ->
                _uiState.update {
                    it.copy(
                        isDownloading = false,
                        downloadStatusMsg = "Feed download failed: ${e.message}",
                    )
                }
            }
        }
    }

    fun deleteDownloadedResource(item: DownloadedResource) {
        InternetDownloader.deleteFile(item.localPath)
        val updated = _uiState.value.downloads.filterNot { it.id == item.id }
        prefs.saveDownloadedResources(updated)
        _uiState.update { it.copy(downloads = updated, statusToast = "Deleted ${item.fileName}") }
    }

    fun importDownloadedToFunding(item: DownloadedResource) {
        val text = InternetDownloader.readFileText(item.localPath).ifBlank { item.previewSnippet }
        val draft = CvParser.extractFellowshipFromSource(
            text = "${item.fileName}\n$text",
            url = item.sourceUrl,
            sourceOrigin = "Downloaded: ${item.fileName}",
        )
        _uiState.update {
            it.copy(
                showDownloadsDialog = false,
                pendingDraft = draft,
                showUploadSourceDialog = true,
            )
        }
    }

    fun importDownloadedToTracker(item: DownloadedResource) {
        val text = InternetDownloader.readFileText(item.localPath).ifBlank { item.previewSnippet }
        val fakeDiscovered = DiscoveredOpportunity(
            id = item.id,
            title = item.fileName.substringBeforeLast(".").replace("_", " "),
            sourceName = "Downloaded (${item.contentType})",
            sourceType = "Offline Download",
            summary = text.take(400),
            url = item.sourceUrl,
            publishedDate = item.downloadedAt.substringBefore(" "),
            matchedKeywords = _uiState.value.activeProfile.skills.take(4),
        )
        _uiState.update { it.copy(showDownloadsDialog = false) }
        importDiscoveredToTracker(fakeDiscovered)
    }

    fun installLanguageFromResource(item: DownloadedResource) {
        val raw = InternetDownloader.readFileText(item.localPath)
        val pack = AppStrings.parsePackJson(raw, "Downloaded: ${item.fileName}")
        if (pack == null) {
            _uiState.update { it.copy(downloadStatusMsg = "Invalid language pack JSON (needs code, displayName & translations).") }
            return
        }
        saveAndActivateCustomLanguage(pack)
        _uiState.update { it.copy(showDownloadsDialog = false) }
    }

    // ---------- User-Specific Custom Language Actions ----------

    fun installLanguageFromUrl(rawUrl: String, onDone: ((CustomLanguagePack) -> Unit)? = null) {
        _uiState.update { it.copy(isDownloading = true, isTranslating = true, translationStatusMsg = "Downloading language pack…", downloadStatusMsg = "Downloading language pack…") }
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) {
                InternetDownloader.downloadTextFromUrl(rawUrl)
            }
            res.onSuccess { body ->
                val pack = AppStrings.parsePackJson(body, "URL Download")
                if (pack == null) {
                    _uiState.update {
                        it.copy(
                            isDownloading = false,
                            isTranslating = false,
                            translationStatusMsg = "Invalid JSON: needs code, displayName & translations object.",
                            downloadStatusMsg = "Invalid language pack JSON.",
                        )
                    }
                } else {
                    _uiState.update { it.copy(isDownloading = false, isTranslating = false, translationStatusMsg = "✅ Loaded ${pack.displayName} (${pack.code})!") }
                    if (onDone != null) {
                        onDone(pack)
                    } else {
                        saveAndActivateCustomLanguage(pack)
                        _uiState.update { it.copy(showDownloadsDialog = false) }
                    }
                }
            }.onFailure { e ->
                _uiState.update {
                    it.copy(
                        isDownloading = false,
                        isTranslating = false,
                        translationStatusMsg = "Download failed: ${e.message}",
                        downloadStatusMsg = "Language download failed: ${e.message}",
                    )
                }
            }
        }
    }

    fun importLanguageFromUri(uri: Uri, onDone: (CustomLanguagePack) -> Unit) {
        viewModelScope.launch {
            val pack = withContext(Dispatchers.IO) {
                val raw = getApplication<Application>().contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
                AppStrings.parsePackJson(raw, "File Import")
            }
            if (pack != null) {
                _uiState.update { it.copy(translationStatusMsg = "✅ Imported ${pack.displayName} (${pack.code})!") }
                onDone(pack)
            } else {
                _uiState.update { it.copy(translationStatusMsg = "Invalid language pack JSON file.") }
            }
        }
    }

    fun autoTranslateLanguage(
        code: String,
        displayName: String,
        isRtl: Boolean,
        onDone: (CustomLanguagePack) -> Unit,
    ) {
        _uiState.update { it.copy(isTranslating = true, translationStatusMsg = "Translating ${AppStrings.STRING_KEYS.size} UI labels via MyMemory API…") }
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) {
                InternetDownloader.autoTranslatePack(code, displayName, isRtl)
            }
            res.onSuccess { out ->
                val warn = out.warning?.let { " • $it" }.orEmpty()
                _uiState.update {
                    it.copy(
                        isTranslating = false,
                        translationStatusMsg = "✅ Translated ${out.translatedCount}/${out.totalCount} labels!$warn Review & tap Save & Activate.",
                    )
                }
                onDone(out.pack)
            }.onFailure { e ->
                _uiState.update {
                    it.copy(
                        isTranslating = false,
                        translationStatusMsg = "Translation failed (${e.message}). Edit labels manually or import JSON.",
                    )
                }
            }
        }
    }

    fun saveAndActivateCustomLanguage(pack: CustomLanguagePack) {
        val clean = pack.copy(code = pack.code.trim().lowercase())
        val updated = (_uiState.value.customLanguages.filterNot { it.code.equals(clean.code, ignoreCase = true) } + clean)
            .sortedBy { it.displayName.lowercase() }
        prefs.saveCustomLanguages(updated)
        val nextSettings = _uiState.value.displaySettings.copy(customLanguageCode = clean.code)
        prefs.saveDisplaySettings(nextSettings)
        _uiState.update {
            it.copy(
                customLanguages = updated,
                displaySettings = nextSettings,
                showCustomLanguageDialog = false,
                statusToast = "🌐 Switched UI language to ${clean.displayName}!",
            )
        }
    }

    fun deleteCustomLanguage(code: String) {
        val updated = _uiState.value.customLanguages.filterNot { it.code.equals(code, ignoreCase = true) }
        prefs.saveCustomLanguages(updated)
        val curSettings = _uiState.value.displaySettings
        val nextSettings = if (curSettings.customLanguageCode.equals(code, ignoreCase = true)) {
            curSettings.copy(customLanguageCode = null)
        } else curSettings
        prefs.saveDisplaySettings(nextSettings)
        _uiState.update {
            it.copy(
                customLanguages = updated,
                displaySettings = nextSettings,
                statusToast = "Removed custom language '$code'",
            )
        }
    }

    fun updateDisplaySettings(settings: DisplaySettings) {
        prefs.saveDisplaySettings(settings)
        _uiState.update { it.copy(displaySettings = settings) }
    }

    fun setSecondaryCurrency(code: String) {
        val next = _uiState.value.displaySettings.copy(secondaryCurrency = code)
        updateDisplaySettings(next)
    }

    fun effectiveFxMap(): Map<String, Double> {
        val base = _uiState.value.dataset?.fxToInr.orEmpty()
        return base + _uiState.value.fxOverrides
    }

    fun fetchLiveFxRates() {
        _uiState.update { it.copy(isFetchingFx = true, fxStatusMsg = "Fetching live mid-market rates…") }
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) { runCatching { ExternalIntegrations.fetchLiveFxToInr() } }
            res.onSuccess { live ->
                prefs.saveFxOverrides(_uiState.value.activeProfile.id, live.ratesToInr)
                prefs.appendFxHistory(FxHistoryEntry(live.timestamp, live.source, live.ratesToInr))
                _uiState.update {
                    it.copy(
                        isFetchingFx = false,
                        fxOverrides = live.ratesToInr,
                        fxHistory = prefs.loadFxHistory(),
                        fxStatusMsg = "Updated ${live.ratesToInr.size} currencies at ${live.timestamp} (${live.source})",
                        statusToast = "💱 Live FX rates updated!",
                    )
                }
            }.onFailure { e ->
                _uiState.update {
                    it.copy(
                        isFetchingFx = false,
                        fxStatusMsg = "Offline / unreachable (${e.message}) — keeping saved rates.",
                    )
                }
            }
        }
    }

    fun saveHandlesOnly(handles: ConnectedHandles) {
        val cur = _uiState.value.activeProfile
        val updated = cur.copy(handles = handles)
        val list = _uiState.value.profiles.map { if (it.id == cur.id) updated else it }
        reloadFromBase(list, updated)
        _uiState.update { it.copy(statusToast = "Saved scientific & social handles!") }
    }

    fun saveAndSyncHandles(handles: ConnectedHandles) {
        val cur = _uiState.value.activeProfile.copy(handles = handles)
        val preList = _uiState.value.profiles.map { if (it.id == cur.id) cur else it }
        prefs.saveProfiles(preList)
        _uiState.update { it.copy(activeProfile = cur, profiles = preList, isSyncingHandles = true) }
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) { ExternalIntegrations.syncConnectedHandles(cur) }
            val mergedKw = (cur.keywords + res.extractedTopics.map { it.lowercase() }).distinct().take(40)
            val syncedProfile = cur.copy(
                handles = res.updatedHandles,
                publicationsCount = maxOf(cur.publicationsCount, res.updatedHandles.scholarWorksCount),
                keywords = mergedKw,
            )
            val list = _uiState.value.profiles.map { if (it.id == cur.id) syncedProfile else it }
            reloadFromBase(list, syncedProfile)
            _uiState.update {
                it.copy(
                    isSyncingHandles = false,
                    handleSyncStatuses = res.statuses,
                    handleSyncPosts = res.discoveredPosts,
                    statusToast = "Synced handles • ${res.discoveredPosts.size} posts, ${res.updatedHandles.scholarWorksCount} works!",
                )
            }
        }
    }

    fun exportBackupToUri(uri: Uri) {
        val ok = prefs.writeBackupToUri(uri)
        _uiState.update {
            it.copy(statusToast = if (ok) "✅ Full backup saved to device storage!" else "Backup save failed.")
        }
    }

    fun restoreBackupFromUri(uri: Uri) {
        val ok = prefs.restoreBackupFromUri(uri)
        if (ok) {
            load()
            _uiState.update { it.copy(showSettingsBackupDialog = false, statusToast = "✅ Restored all users, notes & settings!") }
        } else {
            _uiState.update { it.copy(statusToast = "Invalid backup JSON file.") }
        }
    }

    fun restoreAutoSnapshot() {
        val ok = prefs.restoreAutoBackupSnapshot()
        if (ok) {
            load()
            _uiState.update { it.copy(showSettingsBackupDialog = false, statusToast = "✅ Restored local auto-snapshot!") }
        } else {
            _uiState.update { it.copy(statusToast = "No local snapshot found yet.") }
        }
    }

    fun autoBackupInfo(): String = prefs.autoBackupInfo()

    fun trackerFor(programId: String): ProgramTrackerRecord =
        _uiState.value.trackers[programId] ?: ProgramTrackerRecord()

    fun toggleBookmark(programId: String) {
        _uiState.update { state ->
            val updated = state.trackers.toMutableMap()
            val cur = updated[programId] ?: ProgramTrackerRecord()
            updated[programId] = cur.copy(bookmarked = !cur.bookmarked)
            prefs.saveTrackers(state.activeProfile.id, updated)
            state.copy(trackers = updated)
        }
    }

    fun updateStage(programId: String, stage: ApplicationStage) {
        _uiState.update { state ->
            val updated = state.trackers.toMutableMap()
            val cur = updated[programId] ?: ProgramTrackerRecord()
            updated[programId] = cur.copy(stage = stage)
            prefs.saveTrackers(state.activeProfile.id, updated)
            state.copy(trackers = updated)
        }
    }

    fun setShowMyTrackerDialog(show: Boolean) {
        _uiState.update { it.copy(showMyTrackerDialog = show) }
    }

    // ---------- Side-by-Side Compare Matrix (2–10 Items) ----------

    fun setShowCompareDialog(show: Boolean) {
        _uiState.update { it.copy(showCompareDialog = show) }
    }

    fun setCompareSelectMode(enabled: Boolean) {
        _uiState.update {
            it.copy(
                compareSelectMode = enabled,
                statusToast = if (enabled) "Tickbox Select ON — tick 2–10 items to compare!" else null,
            )
        }
    }

    fun toggleCompareSelectMode() {
        setCompareSelectMode(!_uiState.value.compareSelectMode)
    }

    fun toggleCompareKey(key: String, label: String = "item") {
        val cur = _uiState.value.compareKeys
        val profileId = _uiState.value.activeProfile.id
        if (key in cur) {
            val next = cur - key
            prefs.saveCompareKeys(profileId, next)
            _uiState.update { it.copy(compareKeys = next, statusToast = "Removed from Compare (${next.size}/${CompareItem.MAX_COMPARE})") }
        } else {
            if (cur.size >= CompareItem.MAX_COMPARE) {
                _uiState.update { it.copy(statusToast = "Compare limit reached (max ${CompareItem.MAX_COMPARE} items). Remove one first.") }
                return
            }
            val next = cur + key
            prefs.saveCompareKeys(profileId, next)
            _uiState.update { it.copy(compareKeys = next, statusToast = "Added \"$label\" to Compare (${next.size}/${CompareItem.MAX_COMPARE})") }
        }
    }

    fun toggleCompareProgram(p: FundingProgram) = toggleCompareKey("prog_${p.id}", p.name.take(26))

    fun toggleComparePosition(pos: TrackedPosition) = toggleCompareKey("pos_${pos.id}", pos.positionTitle.take(26))

    fun clearCompare() {
        prefs.saveCompareKeys(_uiState.value.activeProfile.id, emptySet())
        _uiState.update { it.copy(compareKeys = emptySet(), compareSelectMode = false, statusToast = "Cleared comparison list") }
    }

    fun buildAllCompareCandidates(): List<CompareItem> {
        val state = _uiState.value
        val fxMap = effectiveFxMap()
        val incMap = state.programIncorporatedDates
        val defaultDate = state.dataset?.meta?.referenceDate?.ifBlank { LocalDate.now().toString() } ?: LocalDate.now().toString()
        val progItems = state.dataset?.programs.orEmpty().map { p ->
            val fin = computeFinancials(p)
            val tr = trackerFor(p.id)
            val pb = FellowshipPlaybookProvider.forProgram(p)
            val dDone = pb.documents.count { it.id in tr.readyDocuments }
            val disc = p.discoveredDate.ifBlank { defaultDate }
            val inc = incMap[p.id] ?: p.incorporatedDate.ifBlank { disc }
            CompareItem.fromProgram(p.copy(discoveredDate = disc, incorporatedDate = inc), fin, tr, "$dDone/${pb.documents.size}")
        }
        val posItems = state.trackedPositions.map { pos ->
            val reqDocs = OpportunityLevel.requiredDocsForLevel(pos.level)
            val dDone = reqDocs.count { it.id in pos.readyDocs }
            val fx = fxMap[pos.currency] ?: 95.0
            CompareItem.fromPosition(pos, pos.matchScoreFor(state.activeProfile), "$dDone/${reqDocs.size}", fx)
        }
        return progItems + posItems
    }

    // ---------- Interactive Reshufflable Datasheet, Weekly CSV & Daily 12 AM IST Excel ----------

    fun setShowDatasheetDialog(show: Boolean, initialTab: Int = 0) {
        _uiState.update { it.copy(showDatasheetDialog = show, datasheetInitialTab = initialTab) }
    }

    fun buildDatasheetRows(): List<DatasheetRow> {
        val state = _uiState.value
        val ds = state.dataset ?: return emptyList()
        val fxMap = effectiveFxMap()
        val incMap = state.programIncorporatedDates
        val defaultDate = ds.meta.referenceDate.ifBlank { LocalDate.now().toString() }
        val today = LocalDate.now()
        val list = mutableListOf<DatasheetRow>()

        ds.programs.forEach { p ->
            val fin = computeFinancials(p)
            val iso = p.deadlineDate
            val isOutdated = !iso.isNullOrBlank() && runCatching { LocalDate.parse(iso).isBefore(today) }.getOrDefault(false)
            val isUpcoming = !iso.isNullOrBlank() && !isOutdated
            val tr = trackerFor(p.id)
            val disc = p.discoveredDate.ifBlank { defaultDate }
            val inc = incMap[p.id] ?: p.incorporatedDate.ifBlank { disc }
            list.add(
                DatasheetRow(
                    rowKey = "prog_${p.id}",
                    kind = "Fellowship",
                    title = p.name,
                    institution = p.funder,
                    location = p.countryName,
                    netMonthlyInr = fin.netMonthlyInr,
                    grossAnnualInr = fin.grossAnnualInr,
                    netMonthlyLocalFormatted = Formatters.formatLocal(p.currencySymbol, fin.netMonthlyLocal) + "/mo",
                    taxPct = p.effectiveTaxPct,
                    deadline = iso ?: "Rolling",
                    status = "${p.status}${if (tr.stage != ApplicationStage.NOT_STARTED) " • ${tr.stage.label}" else ""}",
                    matchPct = p.fitScore,
                    discoveredDate = disc,
                    incorporatedDate = inc,
                    sourceOrLevel = "${p.degreeLevel} • ${p.sourceOrigin}",
                    isOutdated = isOutdated,
                    isUpcoming = isUpcoming,
                    url = p.url,
                ),
            )
        }

        state.trackedPositions.forEach { pos ->
            val fx = fxMap[pos.currency] ?: 95.0
            val outdated = pos.isDeadlinePast(today)
            val disc = pos.dateDiscovered.ifBlank { defaultDate }
            val inc = pos.dateIncorporated.ifBlank { disc }
            list.add(
                DatasheetRow(
                    rowKey = "pos_${pos.id}",
                    kind = "Position",
                    title = pos.positionTitle,
                    institution = "${pos.piOrLab} • ${pos.institution}",
                    location = pos.location,
                    netMonthlyInr = pos.monthlyNetInr,
                    grossAnnualInr = pos.grossAnnualLocal * fx,
                    netMonthlyLocalFormatted = if (pos.monthlyNetLocal > 0) "${Formatters.formatLocal(pos.currencySymbol, pos.monthlyNetLocal)}/mo" else pos.statedGrossSalary,
                    taxPct = pos.taxDeductionPct,
                    deadline = pos.applicationDeadline,
                    status = pos.applicationStatus,
                    matchPct = pos.matchScoreFor(state.activeProfile),
                    discoveredDate = disc,
                    incorporatedDate = inc,
                    sourceOrLevel = "${pos.level} • ${pos.sourcePlatform}",
                    isOutdated = outdated,
                    isUpcoming = !outdated,
                    url = pos.applicationLink,
                ),
            )
        }

        return StorageArchiveManager.applyRowOrder(list, state.datasheetLayout.rowOrder)
    }

    fun moveDatasheetColumn(fromIdx: Int, toIdx: Int) {
        val state = _uiState.value
        val cur = DatasheetColumn.orderedFrom(state.datasheetLayout.columnOrder).map { it.id }.toMutableList()
        if (fromIdx !in cur.indices || toIdx !in cur.indices) return
        val item = cur.removeAt(fromIdx)
        cur.add(toIdx, item)
        val updated = state.datasheetLayout.copy(columnOrder = cur)
        prefs.saveDatasheetLayout(state.activeProfile.id, updated)
        _uiState.update { it.copy(datasheetLayout = updated) }
    }

    fun moveDatasheetRow(rowKey: String, delta: Int) {
        val state = _uiState.value
        val curKeys = buildDatasheetRows().map { it.rowKey }.toMutableList()
        val idx = curKeys.indexOf(rowKey)
        val target = idx + delta
        if (idx < 0 || target !in curKeys.indices) return
        val moved = curKeys.removeAt(idx)
        curKeys.add(target, moved)
        val updated = state.datasheetLayout.copy(rowOrder = curKeys)
        prefs.saveDatasheetLayout(state.activeProfile.id, updated)
        _uiState.update { it.copy(datasheetLayout = updated) }
    }

    fun resetDatasheetLayout() {
        val state = _uiState.value
        val reset = DatasheetLayoutPrefs()
        prefs.saveDatasheetLayout(state.activeProfile.id, reset)
        _uiState.update { it.copy(datasheetLayout = reset, statusToast = "Reset column & row order to defaults") }
    }

    fun updateStorageScheduleConfig(cfg: StorageScheduleConfig) {
        prefs.saveStorageScheduleConfig(cfg)
        StorageSyncScheduler.scheduleAll(getApplication(), cfg)
        _uiState.update {
            it.copy(
                storageScheduleConfig = cfg,
                statusToast = "Storage schedule updated (CSV weekly: ${if (cfg.csvWeeklyEnabled) "ON" else "OFF"}, Excel 12 AM IST: ${if (cfg.excelDailyIstEnabled) "ON" else "OFF"})",
            )
        }
    }

    fun refreshWeeklyCsvNow() {
        _uiState.update { it.copy(isUpdatingStorage = true) }
        viewModelScope.launch {
            val updated = withContext(Dispatchers.IO) { StorageArchiveManager.updateWeeklyCsvArchive(getApplication()) }
            _uiState.update {
                it.copy(
                    isUpdatingStorage = false,
                    storageScheduleConfig = updated,
                    statusToast = "Weekly CSV updated (${updated.lastCsvRowCount} rows, ${StorageArchiveManager.formatBytes(updated.lastCsvSizeBytes)})",
                )
            }
        }
    }

    fun refreshDailyExcelNow() {
        _uiState.update { it.copy(isUpdatingStorage = true) }
        viewModelScope.launch {
            val updated = withContext(Dispatchers.IO) { StorageArchiveManager.updateDailyIstExcelArchive(getApplication()) }
            _uiState.update {
                it.copy(
                    isUpdatingStorage = false,
                    storageScheduleConfig = updated,
                    statusToast = "Daily IST Excel (.xlsx) rebuilt (${updated.lastExcelRowCount} rows, ${StorageArchiveManager.formatBytes(updated.lastExcelSizeBytes)})",
                )
            }
        }
    }

    // ---------- v1.23.0: Map, Network Tree, Google Sync, Couples Hub & Live Check Add ----------

    fun setShowLabMapDialog(show: Boolean, pair: CoupleMatchPair? = null, focusLab: ResearchLab? = null) {
        _uiState.update { it.copy(showLabMapDialog = show, mapCouplePair = if (show) pair else null, mapFocusLab = if (show) focusLab else null) }
    }

    fun setShowSearchHistoryDialog(show: Boolean) {
        _uiState.update { it.copy(showSearchHistoryDialog = show) }
    }

    fun setShowHelpGlossaryDialog(show: Boolean) {
        _uiState.update { it.copy(showHelpGlossaryDialog = show) }
    }

    fun recordVisit(key: String, kind: String, title: String, subtitle: String) {
        val ts = LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm • dd MMM"))
        val entry = VisitedItem(key, kind, title, subtitle, ts)
        val cur = _uiState.value.recentlyVisited.filterNot { it.key == key }
        val next = (listOf(entry) + cur).take(30)
        prefs.saveRecentlyVisited(_uiState.value.activeProfile.id, next)
        _uiState.update { it.copy(recentlyVisited = next) }
    }

    fun clearVisitHistory() {
        prefs.saveRecentlyVisited(_uiState.value.activeProfile.id, emptyList())
        _uiState.update { it.copy(recentlyVisited = emptyList(), statusToast = "Cleared visit history") }
    }

    fun setShowNetworkDialog(show: Boolean) {
        _uiState.update { it.copy(showNetworkDialog = show) }
    }

    fun setShowGoogleSyncDialog(show: Boolean) {
        _uiState.update { it.copy(showGoogleSyncDialog = show) }
    }

    fun updateCouplesConfig(cfg: CouplesConfig) {
        prefs.saveCouplesConfig(_uiState.value.activeProfile.id, cfg)
        _uiState.update { it.copy(couplesConfig = cfg) }
    }

    fun updateGoogleSyncConfig(cfg: GoogleSyncConfig) {
        prefs.saveGoogleSyncConfig(cfg)
        _uiState.update {
            it.copy(
                googleSyncConfig = cfg,
                statusToast = if (cfg.isConnected) "Linked Google account: ${cfg.signedInEmail}" else "Google sync settings saved",
            )
        }
    }

    fun exportCloudSyncBundle(uri: Uri) {
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) { prefs.writeBackupToUri(uri) }
            val ts = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))
            if (ok) {
                val nextCfg = _uiState.value.googleSyncConfig.copy(lastSyncedTimestamp = ts, lastSyncSummary = "Pushed cloud sync bundle at $ts")
                prefs.saveGoogleSyncConfig(nextCfg)
                _uiState.update { it.copy(googleSyncConfig = nextCfg, statusToast = "Cloud sync bundle saved!") }
            } else {
                _uiState.update { it.copy(statusToast = "Could not write cloud sync bundle.") }
            }
        }
    }

    fun importCloudSyncBundle(uri: Uri) {
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) { prefs.restoreBackupFromUri(uri) }
            if (ok) {
                load()
                val ts = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))
                val nextCfg = _uiState.value.googleSyncConfig.copy(lastSyncedTimestamp = ts, lastSyncSummary = "Pulled cloud sync bundle at $ts")
                prefs.saveGoogleSyncConfig(nextCfg)
                _uiState.update { it.copy(googleSyncConfig = nextCfg, statusToast = "Cloud sync bundle imported & merged!") }
            } else {
                _uiState.update { it.copy(statusToast = "Invalid or unreadable sync bundle.") }
            }
        }
    }

    fun shareCloudSyncBundle() {
        runCatching {
            val json = prefs.exportFullBackupJson().toByteArray(Charsets.UTF_8)
            StorageArchiveManager.shareBytes(
                context = getApplication(),
                fileName = "FellowLift_CloudSync_${Formatters.backupFileTimestamp()}.json",
                mimeType = "application/json",
                bytes = json,
                chooserTitle = "Share FellowLift Cloud Sync Bundle",
            )
        }.onFailure { e ->
            _uiState.update { it.copy(statusToast = "Share failed: ${e.message ?: "unknown error"}") }
        }
    }

    fun addDiscoveriesToPositions(items: List<DiscoveredOpportunity>) {
        if (items.isEmpty()) return
        val today = LocalDate.now().toString()
        val state = _uiState.value
        val existingTitles = state.trackedPositions.map { it.positionTitle.lowercase() }.toSet()
        val added = items.filter { it.title.lowercase() !in existingTitles }.map { d ->
            TrackedPosition(
                id = "pos_lc_${UUID.randomUUID().toString().take(8)}",
                level = OpportunityLevel.defaultForProfile(state.activeProfile).label,
                dateDiscovered = d.publishedDate.ifBlank { today },
                dateIncorporated = today,
                positionTitle = d.title.take(120),
                institution = d.sourceName,
                piOrLab = "Verify PI on portal",
                location = "Verify location",
                country = "Global",
                researchDomain = d.summary.take(90).ifBlank { "Biophysics / Life Sciences" },
                sourcePlatform = d.sourceName,
                currency = "USD",
                currencySymbol = "$",
                statedGrossSalary = "Verify on listing",
                grossAnnualLocal = 0.0,
                taxDeductionPct = 25.0,
                monthlyNetLocal = 0.0,
                monthlyGrossInr = 0.0,
                monthlyNetInr = 0.0,
                matchingSkills = d.summary.take(100),
                applicationDeadline = "Rolling",
                applicationLink = d.url.ifBlank { "https://openalex.org" },
                applicationStatus = "Discovered",
                coverLetterUrlOrPath = "Pending Generation",
                driveFolderUrlOrPath = "Prospective_postdoc/",
            )
        }
        val next = added + state.trackedPositions
        prefs.saveTrackedPositions(state.activeProfile.id, next)
        _uiState.update { it.copy(trackedPositions = next, statusToast = "Added ${added.size} new item(s) to Positions Tracker!") }
    }

    fun addDiscoveriesToPrograms(items: List<DiscoveredOpportunity>) {
        if (items.isEmpty()) return
        val today = LocalDate.now().toString()
        val state = _uiState.value
        val existingNames = state.customPrograms.map { it.name.lowercase() }.toSet()
        val added = items.filter { it.title.lowercase() !in existingNames }.map { d ->
            FundingProgram(
                id = "cust_lc_${UUID.randomUUID().toString().take(8)}",
                countryCode = "USA",
                countryName = "Global / Verify Country",
                name = d.title.take(110),
                funder = d.sourceName,
                category = "Live Discovery",
                currency = "USD",
                currencySymbol = "$",
                grossBasis = "Verify on portal",
                grossAnnualLocal = 60000.0,
                grossMonthlyLocal = 5000.0,
                grossAnnualInr = 60000.0 * 93.0,
                netMonthlyLocal = 3900.0,
                netAnnualLocal = 46800.0,
                netMonthlyInr = 3900.0 * 93.0,
                netAnnualInr = 46800.0 * 93.0,
                effectiveTaxPct = 22.0,
                taxNote = "Estimate — verify official call",
                avgLivingCostLocalMo = 2200.0,
                avgLivingCostInrMo = 2200.0 * 93.0,
                estSavingsMonthlyLocal = 1700.0,
                estSavingsMonthlyInr = 1700.0 * 93.0,
                pppLcuPerIntl = 1.0,
                pppPriceRatioVsIndia = 5.0,
                pppEquivIndiaInrMo = 70000.0,
                researchGrantAnnualLocal = 0.0,
                researchGrantAnnualInr = 0.0,
                relocationAllowanceLocal = 0.0,
                familyAllowanceMonthlyLocal = 0.0,
                durationMonths = 24,
                status = "Open Now",
                openDate = today,
                eoiDate = null,
                deadlineDate = null,
                interviewDate = null,
                resultDate = null,
                startDate = null,
                daysToDeadline = null,
                cycleNote = "Discovered via Live Check on $today",
                eligibilityIndian = "Conditional",
                eligibilityNote = "Verify citizenship rules on official portal.",
                fitScore = 80,
                fitReasons = d.summary.take(160),
                portable = false,
                degreeLevel = "Postdoc",
                isCustom = true,
                sourceOrigin = "Live Check (${d.sourceName})",
                discoveredDate = d.publishedDate.ifBlank { today },
                incorporatedDate = today,
                domainTags = listOf("Live Discovery"),
                url = d.url.ifBlank { "https://openalex.org" },
                matchedLabs = "Explore in Lab Map",
                priority = "High",
                notes = d.summary.take(260),
            )
        }
        val nextCustoms = added + state.customPrograms
        prefs.saveCustomPrograms(state.activeProfile.id, nextCustoms)
        reloadFromBase(state.profiles, state.activeProfile)
        _uiState.update { it.copy(statusToast = "Added ${added.size} new item(s) to Funding & Fellowships!") }
    }

    fun buildSelectedCompareItems(): List<CompareItem> {
        val keys = _uiState.value.compareKeys
        if (keys.isEmpty()) return emptyList()
        return buildAllCompareCandidates().filter { it.key in keys }
    }

    // ---------- Daily & User-Specified Real-Time Auto-Sync ----------

    fun setShowAutoSyncDialog(show: Boolean) {
        _uiState.update { it.copy(showAutoSyncDialog = show) }
    }

    fun setShowLiveCheckReportDialog(show: Boolean) {
        _uiState.update { it.copy(showLiveCheckReportDialog = show) }
    }

    /** Full live check with rich stats report: refreshed details, new discoveries, outdated & removed counts! */
    fun runLiveCheckWithReport() {
        if (_uiState.value.isAutoSyncing) {
            _uiState.update { it.copy(showLiveCheckReportDialog = true) }
            return
        }
        val prevTitles = _uiState.value.discoveredItems.map { it.title.lowercase().take(60) }.toSet()
        val prevRemoved = _uiState.value.lastLiveCheckReport?.outdatedRemovedCount ?: 0
        val startMs = System.currentTimeMillis()
        _uiState.update { it.copy(isAutoSyncing = true, showLiveCheckReportDialog = true) }

        viewModelScope.launch {
            val out = withContext(Dispatchers.IO) {
                SyncEngine.runFullSync(getApplication(), "Live Check")
            }
            val elapsed = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
            val newItems = out.discoveredItems.filter { it.title.lowercase().take(60) !in prevTitles }
            val stateSnap = _uiState.value
            val progs = stateSnap.dataset?.programs.orEmpty()
            val pos = stateSnap.trackedPositions

            val outdatedProgs = progs.count { (it.daysToDeadline != null && it.daysToDeadline < 0) || it.status.contains("Closed", true) }
            val outdatedPos = pos.count { it.isDeadlinePast() && !it.isApplied() }
            val fxCount = out.fxUpdatedMap?.size ?: 0
            val handleCount = out.handlePosts.size
            val detailsRefreshed = fxCount + handleCount + out.scanStatuses.count { it.status == "OK" }
            val apisOk = (if (fxCount > 0) 1 else 0) + out.scanStatuses.count { it.status == "OK" }
            val apisTotal = 1 + out.scanStatuses.count { it.status != "Manual Search" }.coerceAtLeast(if (out.logEntry.status == "Offline") 3 else 0)

            val sourceLines = buildList {
                add("Live FX (open.er-api.com)" to if (fxCount > 0) "$fxCount rates OK" else if (out.logEntry.status == "Offline") "Offline" else "Cached")
                out.scanStatuses.forEach { st ->
                    add(st.sourceName to if (st.status == "OK") "${st.itemCount} items OK" else st.status)
                }
                if (out.handleStatuses.isNotEmpty()) {
                    out.handleStatuses.forEach { st -> add(st.sourceName to st.status) }
                }
            }

            val report = LiveCheckReport(
                timestamp = out.updatedConfig.lastSyncTimestamp,
                durationMs = elapsed,
                status = out.logEntry.status,
                totalProgramsAudited = progs.size,
                totalPositionsAudited = pos.size,
                fxRatesRefreshed = fxCount,
                handlesSyncedCount = handleCount,
                detailsRefreshed = detailsRefreshed,
                newItemsFound = newItems.size,
                totalFeedItems = out.discoveredItems.size,
                outdatedProgramsCount = outdatedProgs,
                outdatedPositionsCount = outdatedPos,
                outdatedRemovedCount = prevRemoved,
                urgentDeadlinesCount = out.urgentCount,
                apisOkCount = apisOk,
                apisTotalCount = apisTotal.coerceAtLeast(1),
                sourceLines = sourceLines,
                newItemTitles = newItems.map { it.title },
                newDiscoveries = newItems,
                allFeedItems = out.discoveredItems,
            )

            _uiState.update { cur ->
                val nextFx = out.fxUpdatedMap ?: cur.fxOverrides
                cur.copy(
                    isAutoSyncing = false,
                    autoSyncConfig = out.updatedConfig,
                    syncRunLog = prefs.loadSyncRunLog(),
                    discoveredItems = if (out.discoveredItems.isNotEmpty()) out.discoveredItems else cur.discoveredItems,
                    scanStatuses = if (out.scanStatuses.isNotEmpty()) out.scanStatuses else cur.scanStatuses,
                    handleSyncPosts = if (out.handlePosts.isNotEmpty()) out.handlePosts else cur.handleSyncPosts,
                    handleSyncStatuses = if (out.handleStatuses.isNotEmpty()) out.handleStatuses else cur.handleSyncStatuses,
                    fxOverrides = nextFx,
                    fxHistory = prefs.loadFxHistory(),
                    lastLiveCheckReport = report,
                    scanBanner = "Live Check: ${out.updatedConfig.lastSyncSummary}",
                )
            }
        }
    }

    fun removeExpiredPositionsFromReport() {
        val state = _uiState.value
        val toRemove = state.trackedPositions.filter { it.isDeadlinePast() && !it.isApplied() }
        if (toRemove.isEmpty()) return
        val remaining = state.trackedPositions.filterNot { it.isDeadlinePast() && !it.isApplied() }
        prefs.saveTrackedPositions(state.activeProfile.id, remaining)
        val prevReport = state.lastLiveCheckReport
        val updatedReport = prevReport?.copy(
            outdatedPositionsCount = 0,
            outdatedRemovedCount = prevReport.outdatedRemovedCount + toRemove.size,
            totalPositionsAudited = remaining.size,
        )
        _uiState.update {
            it.copy(
                trackedPositions = remaining,
                lastLiveCheckReport = updatedReport,
                statusToast = "🧹 Removed ${toRemove.size} expired position(s) — applied items kept safe!",
            )
        }
    }

    fun updateAutoSyncConfig(cfg: AutoSyncConfig) {
        prefs.saveAutoSyncConfig(cfg)
        AutoSyncScheduler.schedule(getApplication(), cfg)
        _uiState.update {
            it.copy(
                autoSyncConfig = cfg,
                statusToast = "Saved sync cue: ${AutoSyncScheduler.nextCueDescription(cfg)}",
            )
        }
    }

    fun triggerFullSyncNow(triggerLabel: String = "Manual Cue", silentIfOffline: Boolean = false) {
        if (_uiState.value.isAutoSyncing) return
        _uiState.update { it.copy(isAutoSyncing = true) }
        viewModelScope.launch {
            val out = withContext(Dispatchers.IO) {
                SyncEngine.runFullSync(getApplication(), triggerLabel)
            }
            _uiState.update { cur ->
                val nextFx = out.fxUpdatedMap ?: cur.fxOverrides
                cur.copy(
                    isAutoSyncing = false,
                    autoSyncConfig = out.updatedConfig,
                    syncRunLog = prefs.loadSyncRunLog(),
                    discoveredItems = if (out.discoveredItems.isNotEmpty()) out.discoveredItems else cur.discoveredItems,
                    scanStatuses = if (out.scanStatuses.isNotEmpty()) out.scanStatuses else cur.scanStatuses,
                    handleSyncPosts = if (out.handlePosts.isNotEmpty()) out.handlePosts else cur.handleSyncPosts,
                    handleSyncStatuses = if (out.handleStatuses.isNotEmpty()) out.handleStatuses else cur.handleSyncStatuses,
                    fxOverrides = nextFx,
                    fxHistory = prefs.loadFxHistory(),
                    scanBanner = if (out.discoveredItems.isNotEmpty()) "Synced ${out.updatedConfig.lastSyncSummary} (${out.updatedConfig.lastSyncTimestamp})" else cur.scanBanner,
                    statusToast = if (silentIfOffline && out.logEntry.status == "Offline") null else "↻ ${out.logEntry.detail}",
                )
            }
        }
    }

    fun resetFellowshipProgress(programId: String) {
        _uiState.update { state ->
            val updated = state.trackers.toMutableMap()
            val cur = updated[programId] ?: return@update state
            updated[programId] = cur.copy(
                stage = ApplicationStage.NOT_STARTED,
                completedSteps = emptySet(),
                readyDocuments = emptySet(),
            )
            prefs.saveTrackers(state.activeProfile.id, updated)
            state.copy(trackers = updated, statusToast = "↺ Progress reset (bookmark & note kept)")
        }
    }

    fun resetAllFellowshipProgress() {
        _uiState.update { state ->
            val updated = state.trackers.mapValues { (_, cur) ->
                cur.copy(
                    stage = ApplicationStage.NOT_STARTED,
                    completedSteps = emptySet(),
                    readyDocuments = emptySet(),
                )
            }
            prefs.saveTrackers(state.activeProfile.id, updated)
            state.copy(trackers = updated, statusToast = "↺ Reset step & doc progress for all fellowships")
        }
    }

    // ---------- Multi-Source Positions Tracker Importer (XLSX/CSV/Sheets/PDF/Text/URL/Image) ----------

    fun setShowImportPositionsDialog(show: Boolean) {
        _uiState.update {
            it.copy(
                showImportPositionsDialog = show,
                lastPositionImportResult = if (!show) null else it.lastPositionImportResult,
            )
        }
    }

    fun clearPositionImportResult() {
        _uiState.update { it.copy(lastPositionImportResult = null) }
    }

    fun importPositionsFromUri(uri: Uri) {
        _uiState.update { it.copy(isImportingPositions = true, lastPositionImportResult = null) }
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) {
                PositionSourceImporter.importFromUri(getApplication(), uri)
            }
            _uiState.update { it.copy(isImportingPositions = false, lastPositionImportResult = res) }
        }
    }

    fun importPositionsFromGoogleSheetUrl(url: String) {
        _uiState.update { it.copy(isImportingPositions = true, lastPositionImportResult = null) }
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) {
                PositionSourceImporter.importFromGoogleSheetUrl(url)
            }
            _uiState.update { it.copy(isImportingPositions = false, lastPositionImportResult = res) }
        }
    }

    fun importPositionsFromWebUrl(url: String) {
        _uiState.update { it.copy(isImportingPositions = true, lastPositionImportResult = null) }
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) {
                PositionSourceImporter.importFromWebUrl(url)
            }
            _uiState.update { it.copy(isImportingPositions = false, lastPositionImportResult = res) }
        }
    }

    fun importPositionsFromText(text: String) {
        val res = PositionSourceImporter.importFromText(text)
        _uiState.update { it.copy(lastPositionImportResult = res) }
    }

    fun commitImportedPositions(drafts: List<ImportedPositionDraft>) {
        if (drafts.isEmpty()) return
        val fxMap = effectiveFxMap()
        val today = LocalDate.now().toString()
        val created = drafts.map { d ->
            val fx = fxMap[d.currency] ?: 95.0
            val sym = Formatters.currencySymbolFor(d.currency)
            val grossMo = d.grossAnnualLocal / 12.0
            val netMoLocal = grossMo * (1.0 - d.taxDeductionPct / 100.0)
            val folder = CoverLetterGenerator.ensureLabFolder(getApplication(), d.country, d.institution, d.piOrLab)
            TrackedPosition(
                id = "tp_${UUID.randomUUID().toString().take(8)}",
                level = d.level,
                dateDiscovered = today,
                positionTitle = d.positionTitle.ifBlank { "Research Position" },
                institution = d.institution.ifBlank { "Verify Institution" },
                piOrLab = d.piOrLab.ifBlank { "PI / Lab Group" },
                location = "${d.city}, ${d.country}".trim().trim(',').ifBlank { d.country },
                country = d.country.ifBlank { "Germany" },
                researchDomain = d.researchDomain.ifBlank { "Life Sciences / Biophysics" },
                sourcePlatform = d.sourcePlatform.ifBlank { "Imported" },
                currency = d.currency.ifBlank { "EUR" },
                currencySymbol = sym,
                statedGrossSalary = "${Formatters.formatLocal(sym, d.grossAnnualLocal)}/yr",
                grossAnnualLocal = d.grossAnnualLocal,
                taxDeductionPct = d.taxDeductionPct,
                monthlyNetLocal = netMoLocal,
                monthlyGrossInr = grossMo * fx,
                monthlyNetInr = netMoLocal * fx,
                matchingSkills = d.matchingSkills.ifBlank { "Verify required skills on listing" },
                applicationDeadline = d.applicationDeadline.ifBlank { "Rolling / Verify" },
                applicationLink = d.applicationLink.ifBlank { TrackedPosition.MASTER_SHEET_URL },
                applicationStatus = d.applicationStatus.ifBlank { "Discovered" },
                coverLetterUrlOrPath = d.coverLetterHint.ifBlank { "Pending — tap Gen Cover Letter" },
                driveFolderUrlOrPath = d.folderHint.ifBlank { folder.absolutePath },
            )
        }
        val updated = created + _uiState.value.trackedPositions
        prefs.saveTrackedPositions(_uiState.value.activeProfile.id, updated)
        _uiState.update {
            it.copy(
                trackedPositions = updated,
                showImportPositionsDialog = false,
                lastPositionImportResult = null,
                statusToast = "✅ Imported ${created.size} complete 18/18 A–R entries!",
            )
        }
    }

    fun toggleFellowshipStep(program: FundingProgram, stepId: String) {
        val playbook = FellowshipPlaybookProvider.forProgram(program)
        _uiState.update { state ->
            val updated = state.trackers.toMutableMap()
            val cur = updated[program.id] ?: ProgramTrackerRecord()
            val nextSteps = cur.completedSteps.toMutableSet().apply {
                if (!add(stepId)) remove(stepId)
            }
            // Smartly sync the highest cleared step's stage
            val highestStage = playbook.steps
                .filter { it.id in nextSteps }
                .maxByOrNull { it.order }
                ?.suggestedStage
                ?: ApplicationStage.NOT_STARTED
            updated[program.id] = cur.copy(
                completedSteps = nextSteps,
                stage = if (nextSteps.isEmpty()) cur.stage else highestStage,
            )
            prefs.saveTrackers(state.activeProfile.id, updated)
            state.copy(trackers = updated)
        }
    }

    fun toggleFellowshipDoc(programId: String, docId: String) {
        _uiState.update { state ->
            val updated = state.trackers.toMutableMap()
            val cur = updated[programId] ?: ProgramTrackerRecord()
            val nextDocs = cur.readyDocuments.toMutableSet().apply {
                if (!add(docId)) remove(docId)
            }
            updated[programId] = cur.copy(readyDocuments = nextDocs)
            prefs.saveTrackers(state.activeProfile.id, updated)
            state.copy(trackers = updated)
        }
    }

    fun updatePersonalNote(programId: String, note: String) {
        _uiState.update { state ->
            val updated = state.trackers.toMutableMap()
            val cur = updated[programId] ?: ProgramTrackerRecord()
            updated[programId] = cur.copy(personalNote = note)
            prefs.saveTrackers(state.activeProfile.id, updated)
            state.copy(trackers = updated)
        }
    }

    fun filterForCountry(code: String): TableFilterState =
        _uiState.value.countryFilters[code] ?: TableFilterState()

    fun updateCountryFilter(code: String, transform: (TableFilterState) -> TableFilterState) {
        _uiState.update { state ->
            val cur = state.countryFilters[code] ?: TableFilterState()
            val updated = state.countryFilters.toMutableMap()
            updated[code] = transform(cur)
            state.copy(countryFilters = updated)
        }
    }

    fun resetCountryFilter(code: String) {
        _uiState.update { state ->
            val updated = state.countryFilters.toMutableMap()
            updated[code] = TableFilterState()
            state.copy(countryFilters = updated)
        }
    }

    fun toggleSort(countryCode: String, column: SortColumn) {
        updateCountryFilter(countryCode) { cur ->
            if (cur.sortColumn == column) {
                cur.copy(sortAscending = !cur.sortAscending)
            } else {
                val defaultAsc = when (column) {
                    SortColumn.PROGRAM, SortColumn.STATUS, SortColumn.ELIGIBILITY,
                    SortColumn.DEADLINE, SortColumn.PRIORITY, SortColumn.TAX,
                    -> true
                    else -> false
                }
                cur.copy(sortColumn = column, sortAscending = defaultAsc)
            }
        }
    }

    fun matchesDegree(p: FundingProgram, filter: DegreeFilter): Boolean = when (filter) {
        DegreeFilter.ALL -> true
        DegreeFilter.POSTDOC -> p.degreeLevel == "Postdoc"
        DegreeFilter.PHD -> p.degreeLevel == "PhD"
    }

    fun computeFinancials(p: FundingProgram): ComputedProgramFinancials {
        val state = _uiState.value
        val ds = state.dataset ?: return ComputedProgramFinancials(
            fxToInr = 1.0,
            grossAnnualInr = p.grossAnnualInr,
            netMonthlyLocal = p.netMonthlyLocal,
            netMonthlyInr = p.netMonthlyInr,
            livingCostLocalMo = p.avgLivingCostLocalMo,
            livingCostInrMo = p.avgLivingCostInrMo,
            savingsMonthlyLocal = p.estSavingsMonthlyLocal,
            savingsMonthlyInr = p.estSavingsMonthlyInr,
            pppEquivIndiaInrMo = p.pppEquivIndiaInrMo,
            pppPriceRatioVsIndia = p.pppPriceRatioVsIndia,
            researchGrantAnnualInr = p.researchGrantAnnualInr,
            familyBonusLocalMo = 0.0,
        )

        val baseFx = ds.fxToInr[p.currency] ?: 1.0
        val fx = state.fxOverrides[p.currency] ?: baseFx
        val indiaPpp = ds.meta.indiaPppFactor

        val familyBonus = if (state.householdMode.includesFamilyAllowance) p.familyAllowanceMonthlyLocal else 0.0
        val netLocal = p.netMonthlyLocal + familyBonus
        val netInr = netLocal * fx
        val livingLocal = p.avgLivingCostLocalMo * state.householdMode.livingMultiplier
        val livingInr = livingLocal * fx
        val savingsLocal = netLocal - livingLocal
        val savingsInr = savingsLocal * fx
        val pppToIndia = indiaPpp / p.pppLcuPerIntl
        val pppEquivInr = netLocal * pppToIndia
        val pppPriceRatio = fx / pppToIndia

        return ComputedProgramFinancials(
            fxToInr = fx,
            grossAnnualInr = p.grossAnnualLocal * fx,
            netMonthlyLocal = netLocal,
            netMonthlyInr = netInr,
            livingCostLocalMo = livingLocal,
            livingCostInrMo = livingInr,
            savingsMonthlyLocal = savingsLocal,
            savingsMonthlyInr = savingsInr,
            pppEquivIndiaInrMo = pppEquivInr,
            pppPriceRatioVsIndia = pppPriceRatio,
            researchGrantAnnualInr = p.researchGrantAnnualLocal * fx,
            familyBonusLocalMo = familyBonus,
        )
    }

    fun applyFilterAndSort(programs: List<FundingProgram>, filter: TableFilterState): List<FundingProgram> {
        val q = filter.searchQuery.trim().lowercase()
        val trackers = _uiState.value.trackers
        val degFilter = _uiState.value.degreeFilter
        val filtered = programs.filter { p ->
            val fin = computeFinancials(p)
            val tr = trackers[p.id]
            val matchesDeg = matchesDegree(p, degFilter)
            val matchesQuery = q.isEmpty() ||
                p.name.lowercase().contains(q) ||
                p.funder.lowercase().contains(q) ||
                p.countryName.lowercase().contains(q) ||
                p.matchedLabs.lowercase().contains(q) ||
                p.domainTags.any { it.lowercase().contains(q) }
            val matchesStatus = filter.statuses.isEmpty() || p.status in filter.statuses
            val matchesCat = filter.categories.isEmpty() || p.category in filter.categories
            val matchesElig = filter.eligibilities.isEmpty() || p.eligibilityIndian in filter.eligibilities
            val matchesPri = filter.priorities.isEmpty() || p.priority in filter.priorities
            val matchesDomain = filter.domains.isEmpty() || p.domainTags.any { it in filter.domains }
            val matchesPortable = !filter.portableOnly || p.portable
            val matchesBookmarked = !filter.bookmarkedOnly || (tr?.bookmarked == true)
            val matchesFit = p.fitScore >= filter.minFitScore
            val matchesNet = fin.netMonthlyInr >= filter.minNetInrMo
            val matchesTax = p.effectiveTaxPct <= filter.maxTaxPct

            matchesDeg && matchesQuery && matchesStatus && matchesCat && matchesElig &&
                matchesPri && matchesDomain && matchesPortable && matchesBookmarked &&
                matchesFit && matchesNet && matchesTax
        }

        val refDate = try {
            LocalDate.parse(_uiState.value.dataset?.meta?.referenceDate ?: "2026-12-21")
        } catch (_: Exception) {
            LocalDate.of(2026, 12, 21)
        }

        val comparator: Comparator<FundingProgram> = when (filter.sortColumn) {
            SortColumn.PROGRAM -> compareBy { it.name.lowercase() }
            SortColumn.FIT -> compareBy { it.fitScore }
            SortColumn.STATUS -> compareBy { statusRank(it.status) }
            SortColumn.GROSS_INR -> compareBy { computeFinancials(it).grossAnnualInr }
            SortColumn.NET_LOCAL -> compareBy { computeFinancials(it).netMonthlyLocal }
            SortColumn.NET_INR -> compareBy { computeFinancials(it).netMonthlyInr }
            SortColumn.PPP_INR -> compareBy { computeFinancials(it).pppEquivIndiaInrMo }
            SortColumn.SAVINGS_INR -> compareBy { computeFinancials(it).savingsMonthlyInr }
            SortColumn.TAX -> compareBy { it.effectiveTaxPct }
            SortColumn.RESEARCH_GRANT -> compareBy { computeFinancials(it).researchGrantAnnualInr }
            SortColumn.DURATION -> compareBy { it.durationMonths }
            SortColumn.ELIGIBILITY -> compareBy { eligibilityRank(it.eligibilityIndian) }
            SortColumn.PRIORITY -> compareBy { priorityRank(it.priority) }
            SortColumn.DEADLINE -> compareBy { p ->
                val d = p.deadlineDate?.let {
                    try {
                        ChronoUnit.DAYS.between(refDate, LocalDate.parse(it))
                    } catch (_: Exception) {
                        9999L
                    }
                } ?: 9999L
                if (d < 0) 5000L + kotlin.math.abs(d) else d
            }
        }
        return if (filter.sortAscending) filtered.sortedWith(comparator) else filtered.sortedWith(comparator.reversed())
    }

    private fun statusRank(s: String): Int = when (s) {
        "Open Now" -> 0
        "Rolling" -> 1
        "Upcoming" -> 2
        else -> 3
    }

    private fun eligibilityRank(s: String): Int = when (s) {
        "Eligible" -> 0
        "Conditional" -> 1
        else -> 2
    }

    private fun priorityRank(s: String): Int = when (s) {
        "Critical" -> 0
        "High" -> 1
        "Medium" -> 2
        else -> 3
    }

    // ---------- Phase 1: Conferences & Seminars Research Profile ----------

    private fun saveConfProfile(updated: ConferenceResearchProfile, banner: String? = null) {
        val pid = _uiState.value.activeProfile.id
        confProfileStore.save(pid, updated)
        _uiState.update {
            it.copy(
                conferenceProfile = updated,
                confSourceBanner = banner ?: it.confSourceBanner,
            )
        }
    }

    private fun mergeConfBundle(bundle: com.ankursingh.postdocfunding.util.ExtractionBundle) {
        val cur = _uiState.value.conferenceProfile
        val existingKeys = cur.items.map { "${it.category.name}::${it.value.lowercase()}" }.toSet()
        val freshItems = bundle.items.filter { "${it.category.name}::${it.value.lowercase()}" !in existingKeys }
        val updated = cur.copy(
            sources = listOf(bundle.source) + cur.sources,
            items = freshItems + cur.items,
            isConfirmed = false,
            lastUpdatedAt = ConferenceProfileExtractor.nowTs(),
        )
        val msg = buildString {
            append("${bundle.source.label}: ${bundle.source.statusDetail}")
            if (bundle.source.instructionWarning.isNotBlank()) append(" • ${bundle.source.instructionWarning}")
        }
        saveConfProfile(updated, banner = msg)
    }

    fun clearConferenceBanner() {
        _uiState.update { it.copy(confSourceBanner = null) }
    }

    fun importConferenceDocUri(uri: Uri) {
        _uiState.update { it.copy(isImportingConfSource = true, confSourceBanner = null) }
        viewModelScope.launch {
            val bundle = withContext(Dispatchers.IO) {
                runCatching {
                    val (name, text) = CvParser.extractTextFromUri(getApplication(), uri)
                    val lower = name.lowercase()
                    val kind = when {
                        lower.endsWith(".pdf") -> ProfileSourceKind.CV_PDF
                        lower.endsWith(".docx") -> ProfileSourceKind.CV_DOCX
                        else -> ProfileSourceKind.DOCUMENT
                    }
                    ConferenceProfileExtractor.extractFromText(text, kind, name, uri.toString())
                }.getOrElse { err ->
                    com.ankursingh.postdocfunding.util.ExtractionBundle(
                        source = com.ankursingh.postdocfunding.data.ProfileSourceRecord(
                            kind = ProfileSourceKind.DOCUMENT,
                            label = "Uploaded Document",
                            ref = uri.toString(),
                            status = com.ankursingh.postdocfunding.data.ProfileSourceStatus.ERROR,
                            statusDetail = "Could not read file (${err.message ?: "unknown error"}). Try a text-based PDF, DOCX, TXT, or paste text.",
                            importedAt = ConferenceProfileExtractor.nowTs(),
                        ),
                        items = emptyList(),
                    )
                }
            }
            _uiState.update { it.copy(isImportingConfSource = false) }
            mergeConfBundle(bundle)
        }
    }

    fun importConferenceText(label: String, text: String) {
        val bundle = ConferenceProfileExtractor.extractFromText(
            rawText = text,
            sourceKind = ProfileSourceKind.PASTED_TEXT,
            sourceLabel = label.trim().ifBlank { "Pasted Text" },
        )
        mergeConfBundle(bundle)
    }

    fun importConferenceUrl(rawUrl: String) {
        _uiState.update { it.copy(isImportingConfSource = true, confSourceBanner = null) }
        viewModelScope.launch {
            val bundle = withContext(Dispatchers.IO) { ConferenceProfileExtractor.fetchAndExtractFromUrl(rawUrl) }
            _uiState.update { it.copy(isImportingConfSource = false) }
            mergeConfBundle(bundle)
        }
    }

    fun importConferenceOrcid(rawOrcid: String) {
        _uiState.update { it.copy(isImportingConfSource = true, confSourceBanner = null) }
        viewModelScope.launch {
            val bundle = withContext(Dispatchers.IO) { ConferenceProfileExtractor.fetchFromOrcid(rawOrcid) }
            _uiState.update { it.copy(isImportingConfSource = false) }
            mergeConfBundle(bundle)
        }
    }

    fun addManualConferenceItem(category: ProfileItemCategory, value: String) {
        val clean = ConferenceProfileExtractor.sanitizeUntrustedText(value, maxChars = 160)
        if (clean.isBlank()) return
        val cur = _uiState.value.conferenceProfile
        val item = ProvenanceItem(
            category = category,
            value = clean,
            sourceKind = ProfileSourceKind.MANUAL,
            sourceLabel = "Manual Entry",
            excerpt = clean,
            confirmed = true,
            editedByUser = true,
            addedAt = ConferenceProfileExtractor.nowTs(),
        )
        saveConfProfile(
            cur.copy(
                items = listOf(item) + cur.items,
                isConfirmed = false,
                lastUpdatedAt = ConferenceProfileExtractor.nowTs(),
            ),
            banner = "Added manual ${category.shortLabel} item. Tap Confirm Profile when ready.",
        )
    }

    fun updateConferenceItem(id: String, newValue: String) {
        val clean = ConferenceProfileExtractor.sanitizeUntrustedText(newValue, maxChars = 160)
        if (clean.isBlank()) return
        val cur = _uiState.value.conferenceProfile
        val updatedItems = cur.items.map { item ->
            if (item.id == id) item.copy(value = clean, editedByUser = true, confirmed = false) else item
        }
        saveConfProfile(
            cur.copy(items = updatedItems, isConfirmed = false, lastUpdatedAt = ConferenceProfileExtractor.nowTs()),
            banner = "Item updated. Re-confirm profile before matching.",
        )
    }

    fun toggleConfirmConferenceItem(id: String) {
        val cur = _uiState.value.conferenceProfile
        val updatedItems = cur.items.map { item ->
            if (item.id == id) item.copy(confirmed = !item.confirmed) else item
        }
        saveConfProfile(cur.copy(items = updatedItems, lastUpdatedAt = ConferenceProfileExtractor.nowTs()))
    }

    fun deleteConferenceItem(id: String) {
        val cur = _uiState.value.conferenceProfile
        val remaining = cur.items.filterNot { it.id == id }
        saveConfProfile(
            cur.copy(
                items = remaining,
                isConfirmed = if (remaining.none { it.confirmed }) false else cur.isConfirmed,
                lastUpdatedAt = ConferenceProfileExtractor.nowTs(),
            ),
            banner = "Deleted profile item.",
        )
    }

    fun deleteConferenceSource(sourceId: String) {
        val cur = _uiState.value.conferenceProfile
        val remainingSources = cur.sources.filterNot { it.id == sourceId }
        val remainingItems = cur.items.filterNot { it.sourceId == sourceId }
        saveConfProfile(
            cur.copy(
                sources = remainingSources,
                items = remainingItems,
                isConfirmed = if (remainingItems.none { it.confirmed }) false else cur.isConfirmed,
                lastUpdatedAt = ConferenceProfileExtractor.nowTs(),
            ),
            banner = "Removed source and its extracted items.",
        )
    }

    fun confirmConferenceProfile() {
        val cur = _uiState.value.conferenceProfile
        if (cur.items.isEmpty()) return
        val ts = ConferenceProfileExtractor.nowTs()
        val confirmedItems = cur.items.map { it.copy(confirmed = true) }
        saveConfProfile(
            cur.copy(
                items = confirmedItems,
                isConfirmed = true,
                confirmedAt = ts,
                lastUpdatedAt = ts,
            ),
            banner = "Profile confirmed (${confirmedItems.size} items) at $ts.",
        )
    }

    fun setConferenceExternalConsent(allow: Boolean) {
        val cur = _uiState.value.conferenceProfile
        val ts = if (allow) ConferenceProfileExtractor.nowTs() else ""
        saveConfProfile(
            cur.copy(
                consent = cur.consent.copy(allowExternalModel = allow, consentGrantedAt = ts),
                lastUpdatedAt = ConferenceProfileExtractor.nowTs(),
            ),
            banner = if (allow) {
                "External model consent recorded (still local-only in Phase 1)."
            } else {
                "External model consent revoked. Local-only extraction enforced."
            },
        )
    }

    fun wipeConferenceProfile() {
        confProfileStore.delete(_uiState.value.activeProfile.id)
        _uiState.update {
            it.copy(
                conferenceProfile = ConferenceResearchProfile(),
                conferenceDiscovery = null,
                confSourceBanner = "Research profile permanently deleted.",
            )
        }
    }

    fun fetchLiveConferences() {
        if (_uiState.value.isFetchingConferences) return
        val snap = _uiState.value
        _uiState.update { it.copy(isFetchingConferences = true, confSourceBanner = null) }
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                ConferenceDiscovery.fetchLive(
                    confProfile = snap.conferenceProfile,
                    mainProfile = snap.activeProfile,
                    enabledSourceIds = snap.conferenceEnabledSources,
                    backendBaseUrl = snap.conferenceBackendUrl,
                    previousEvents = snap.conferenceDiscovery?.events.orEmpty(),
                )
            }
            confProfileStore.saveCachedDiscovery(snap.activeProfile.id, result)
            val okCount = result.statuses.count { it.ok }
            val changed = result.events.count { it.deadlineChangedFlag }
            val msg = buildString {
                append("Fetched ${result.events.size} event(s)/series from $okCount/${result.statuses.size} source(s).")
                if (changed > 0) append(" $changed deadline(s) changed!")
            }
            _uiState.update {
                it.copy(
                    isFetchingConferences = false,
                    conferenceDiscovery = result,
                    confSourceBanner = msg,
                )
            }
        }
    }

    private fun updateConfFeedback(eventId: String, transform: (ConferenceEventFeedback) -> ConferenceEventFeedback): Map<String, ConferenceEventFeedback> {
        val pid = _uiState.value.activeProfile.id
        val cur = _uiState.value.conferenceFeedback
        val next = cur + (eventId to transform(cur[eventId] ?: ConferenceEventFeedback()))
        confProfileStore.saveFeedback(pid, next)
        _uiState.update { it.copy(conferenceFeedback = next) }
        return next
    }

    fun toggleSaveConference(eventId: String) {
        updateConfFeedback(eventId) { it.copy(saved = !it.saved, dismissed = false) }
    }

    fun toggleDismissConference(eventId: String) {
        updateConfFeedback(eventId) { it.copy(dismissed = !it.dismissed, saved = if (!it.dismissed) false else it.saved) }
    }

    fun rateConference(eventId: String, stars: Int) {
        val safe = stars.coerceIn(0, 5)
        updateConfFeedback(eventId) { it.copy(rating = if (it.rating == safe) 0 else safe) }
    }

    fun toggleConferenceTask(eventId: String, taskId: String) {
        updateConfFeedback(eventId) { fb ->
            val set = if (taskId in fb.completedTaskIds) fb.completedTaskIds - taskId else fb.completedTaskIds + taskId
            fb.copy(completedTaskIds = set)
        }
    }

    fun toggleConferenceReminder(ev: ConferenceEvent) {
        val cur = _uiState.value.conferenceFeedback[ev.id]?.reminderEnabled == true
        val msg = if (!cur) {
            val status = ConferenceReminderScheduler.scheduleForEvent(getApplication(), ev)
            updateConfFeedback(ev.id) { it.copy(reminderEnabled = true, saved = true) }
            status
        } else {
            ConferenceReminderScheduler.cancelForEvent(getApplication(), ev.id)
            updateConfFeedback(ev.id) { it.copy(reminderEnabled = false) }
            "Reminder cancelled for ${ev.title.take(30)}"
        }
        _uiState.update { it.copy(confSourceBanner = msg, statusToast = msg) }
    }

    fun linkConferenceTravelGrantToFunding(ev: ConferenceEvent) {
        val pid = _uiState.value.activeProfile.id
        val curCustoms = prefs.loadCustomPrograms(pid)
        val grantProg = ConferenceIntelligence.buildTravelGrantFundingProgram(ev)
        if (curCustoms.any { it.id == grantProg.id }) {
            _uiState.update { it.copy(statusToast = "Travel grant already linked in Funding tracker.") }
            return
        }
        val updated = listOf(grantProg) + curCustoms
        prefs.saveCustomPrograms(pid, updated)
        updateConfFeedback(ev.id) { it.copy(linkedTravelGrant = true, saved = true) }
        val baseDs = FundingRepository.loadDataset(getApplication())
        applyActiveProfileState(baseDs, _uiState.value.profiles, _uiState.value.activeProfile)
        _uiState.update {
            it.copy(
                confSourceBanner = "Added '${grantProg.name}' to Funding & Fellowship Opportunities (amounts marked Verify).",
                statusToast = "Travel grant added to Funding tracker!",
            )
        }
    }

    fun toggleConferenceSource(sourceId: String) {
        val pid = _uiState.value.activeProfile.id
        val cur = _uiState.value.conferenceEnabledSources
        val next = if (sourceId in cur) cur - sourceId else cur + sourceId
        confProfileStore.saveEnabledSources(pid, next)
        _uiState.update { it.copy(conferenceEnabledSources = next) }
    }

    fun saveConferenceBackendUrl(url: String) {
        val pid = _uiState.value.activeProfile.id
        val clean = url.trim()
        confProfileStore.saveBackendUrl(pid, clean)
        _uiState.update {
            it.copy(
                conferenceBackendUrl = clean,
                confSourceBanner = if (clean.isBlank()) "Cleared backend URL — using direct zero-key public APIs." else "Saved backend URL: $clean",
            )
        }
    }
}
