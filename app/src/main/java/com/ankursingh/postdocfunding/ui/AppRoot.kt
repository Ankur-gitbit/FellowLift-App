package com.ankursingh.postdocfunding.ui

import android.content.Intent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CurrencyExchange
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FabPosition
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SecondaryScrollableTabRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ankursingh.postdocfunding.R
import com.ankursingh.postdocfunding.data.AppHub
import com.ankursingh.postdocfunding.data.AppVersion
import com.ankursingh.postdocfunding.ui.components.AssumptionsDialog
import com.ankursingh.postdocfunding.ui.components.AutoSyncDialog
import com.ankursingh.postdocfunding.ui.components.CompareMatrixDialog
import com.ankursingh.postdocfunding.ui.components.CoverLetterPreviewDialog
import com.ankursingh.postdocfunding.ui.components.CurrencyToolsDialog
import com.ankursingh.postdocfunding.ui.components.CustomLanguageDialog
import com.ankursingh.postdocfunding.ui.components.DatasheetStorageDialog
import com.ankursingh.postdocfunding.ui.components.DownloadsDialog
import com.ankursingh.postdocfunding.ui.components.ExcludedCountriesDialog
import com.ankursingh.postdocfunding.ui.components.FellowshipTrackerDialog
import com.ankursingh.postdocfunding.ui.components.FeedbackDialog
import com.ankursingh.postdocfunding.ui.components.FloatingMenuActions
import com.ankursingh.postdocfunding.ui.components.FloatingMenuDrawerOverlay
import com.ankursingh.postdocfunding.ui.components.GlobalSearchHistoryDialog
import com.ankursingh.postdocfunding.ui.components.GoogleSyncDialog
import com.ankursingh.postdocfunding.ui.components.HelpGlossaryDialog
import com.ankursingh.postdocfunding.ui.components.ImportPositionsDialog
import com.ankursingh.postdocfunding.ui.components.LabMapDialog
import com.ankursingh.postdocfunding.ui.components.LabMatcherDialog
import com.ankursingh.postdocfunding.ui.components.LiveCheckReportDialog
import com.ankursingh.postdocfunding.ui.components.LiveScannerDialog
import com.ankursingh.postdocfunding.ui.components.LockScreenOverlay
import com.ankursingh.postdocfunding.ui.components.PersonalizationWizardDialog
import com.ankursingh.postdocfunding.ui.components.ProfilesCvDialog
import com.ankursingh.postdocfunding.ui.components.ProgramDetailSheet
import com.ankursingh.postdocfunding.ui.components.ResearchNetworkDialog
import com.ankursingh.postdocfunding.ui.components.SecuritySettingsDialog
import com.ankursingh.postdocfunding.ui.components.SettingsBackupDialog
import com.ankursingh.postdocfunding.ui.components.SocialHandlesDialog
import com.ankursingh.postdocfunding.ui.components.UploadSourceDialog
import com.ankursingh.postdocfunding.ui.screens.ConferencesScreen
import com.ankursingh.postdocfunding.ui.screens.CountrySheetScreen
import com.ankursingh.postdocfunding.ui.screens.CouplesHubScreen
import com.ankursingh.postdocfunding.ui.screens.OverviewCanvasScreen
import com.ankursingh.postdocfunding.ui.screens.PositionsTrackerScreen
import com.ankursingh.postdocfunding.ui.theme.ScientificColors
import com.ankursingh.postdocfunding.util.AppStrings
import com.ankursingh.postdocfunding.util.Formatters

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppRoot(vm: MainViewModel = viewModel()) {
    val state by vm.uiState.collectAsState()
    val context = LocalContext.current
    val ds = state.dataset

    if (ds == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ScientificColors.BgObsidian),
            contentAlignment = Alignment.Center,
        ) {
            if (state.error != null) {
                Text("Error: ${state.error}", color = ScientificColors.Coral)
            } else {
                CircularProgressIndicator(color = ScientificColors.Cyan)
            }
        }
        return
    }

    val countries = ds.countries
    val tabCount = 1 + countries.size // 0 = Canvas Overview, 1..N = Country Sub-Sheets
    val snackbarHostState = remember { SnackbarHostState() }
    val strings = AppStrings.resolve(state.displaySettings, state.customLanguages)

    // Opaque full-screen biometric/PIN lock overlay (zero data leaks while locked!)
    if (state.isAppLocked) {
        val lockTargetId = state.pendingSwitchProfileId ?: state.activeProfile.id
        val lockTarget = state.profiles.find { it.id == lockTargetId } ?: state.activeProfile
        val lockCfg = state.authConfigs[lockTarget.id] ?: com.ankursingh.postdocfunding.data.ProfileAuthConfig(lockTarget.id)
        LockScreenOverlay(
            targetProfile = lockTarget,
            targetAuth = lockCfg,
            allProfiles = state.profiles,
            authConfigs = state.authConfigs,
            biometricStatus = state.biometricStatus,
            isSwitchingMode = state.pendingSwitchProfileId != null,
            errorMessage = state.lockErrorMsg,
            onTriggerBiometric = { vm.triggerBiometricUnlock(context) },
            onSubmitPin = vm::submitPinUnlock,
            onSelectOtherProfile = vm::onSelectProfileFromLockScreen,
            onCancelSwitch = if (state.pendingSwitchProfileId != null) ({ vm.cancelPendingSwitch() }) else null,
        )
        return
    }

    LaunchedEffect(state.statusToast) {
        state.statusToast?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            vm.clearToast()
        }
    }

    var showFloatingMenu by remember { mutableStateOf(false) }
    var showFeedbackDialog by remember { mutableStateOf(false) }
    val showCompareTray = state.compareKeys.isNotEmpty() || state.compareSelectMode

    Box(modifier = Modifier.fillMaxSize()) {
    Scaffold(
        containerColor = ScientificColors.BgObsidian,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButtonPosition = FabPosition.Center,
        floatingActionButton = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // LEFT: Floating Menu Button with ALL 18 options!
                ExtendedFloatingActionButton(
                    onClick = { showFloatingMenu = !showFloatingMenu },
                    containerColor = if (showFloatingMenu) ScientificColors.Amber else ScientificColors.BgElevated,
                    contentColor = if (showFloatingMenu) ScientificColors.BgObsidian else ScientificColors.Cyan,
                    modifier = Modifier.border(
                        1.dp,
                        if (showFloatingMenu) ScientificColors.Amber else ScientificColors.Cyan.copy(alpha = 0.7f),
                        RoundedCornerShape(16.dp),
                    ),
                    icon = {
                        Icon(
                            if (showFloatingMenu) Icons.Default.Close else Icons.Default.Menu,
                            contentDescription = "All Menu Options",
                            modifier = Modifier.size(19.dp),
                        )
                    },
                    text = {
                        Text(
                            if (showFloatingMenu) "Close" else "Menu",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    },
                )

                // RIGHT: Existing Live Check Floating Button
                ExtendedFloatingActionButton(
                    onClick = {
                        showFloatingMenu = false
                        vm.runLiveCheckWithReport()
                    },
                    containerColor = ScientificColors.Cyan,
                    contentColor = ScientificColors.BgObsidian,
                    icon = {
                        if (state.isAutoSyncing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = ScientificColors.BgObsidian,
                            )
                        } else {
                            Icon(Icons.Default.Refresh, contentDescription = "Live Check", modifier = Modifier.size(19.dp))
                        }
                    },
                    text = {
                        Text(
                            if (state.isAutoSyncing) "Checking…" else "Live Check",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    },
                )
            }
        },
        bottomBar = {
            if (state.compareKeys.isNotEmpty() || state.compareSelectMode) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ScientificColors.BgElevated)
                        .border(0.75.dp, ScientificColors.Cyan.copy(alpha = 0.65f))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        when {
                            state.compareSelectMode && state.compareKeys.size < 2 -> "☑ Tick 2–10 items (${state.compareKeys.size}/10)"
                            state.compareSelectMode -> "☑ ${state.compareKeys.size}/10 ticked — ready!"
                            state.compareKeys.size < 2 -> "⚖️ 1/10 selected — tick 1 more"
                            else -> "⚖️ ${state.compareKeys.size}/10 ready to compare"
                        },
                        color = if (state.compareKeys.size >= 2) ScientificColors.Cyan else ScientificColors.Amber,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (state.compareSelectMode) {
                            Text(
                                "Exit",
                                color = ScientificColors.TextSecondary,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.clickable { vm.setCompareSelectMode(false) }.padding(horizontal = 4.dp),
                            )
                        }
                        if (state.compareKeys.isNotEmpty()) {
                            Text(
                                "Clear",
                                color = ScientificColors.Coral,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.clickable { vm.clearCompare() }.padding(horizontal = 4.dp),
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(7.dp))
                                .background(if (state.compareKeys.size >= 2) ScientificColors.Cyan else ScientificColors.BgCard)
                                .clickable { vm.setShowCompareDialog(true) }
                                .padding(horizontal = 11.dp, vertical = 6.dp),
                        ) {
                            Text(
                                if (state.compareKeys.size >= 2) "Compare (${state.compareKeys.size})" else "Picker",
                                color = if (state.compareKeys.size >= 2) ScientificColors.BgObsidian else ScientificColors.TextPrimary,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = ScientificColors.BgElevated,
                    titleContentColor = ScientificColors.TextPrimary,
                ),
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        Image(
                            painter = painterResource(id = R.drawable.fellowlift_logo),
                            contentDescription = "FellowLift Logo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(7.dp))
                                .border(0.75.dp, ScientificColors.Amber.copy(alpha = 0.6f), RoundedCornerShape(7.dp)),
                        )
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    "FellowLift",
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = ScientificColors.TextPrimary,
                                    maxLines = 1,
                                )
                                Text(
                                    "v${AppVersion.VERSION_NAME}",
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = ScientificColors.Amber,
                                    maxLines = 1,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(ScientificColors.AmberDim)
                                        .padding(horizontal = 3.5.dp, vertical = 1.dp),
                                )
                            }
                            Text(
                                "${state.activeProfile.name} • ${ds.programs.size} • ${AppVersion.DRAFT_TAG}",
                                fontSize = 8.5.sp,
                                color = ScientificColors.Cyan,
                                maxLines = 1,
                            )
                        }
                    }
                },
                actions = {
                    IconButton(onClick = { vm.setShowSearchHistoryDialog(true) }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Search, contentDescription = "Global Search & Recently Visited", tint = ScientificColors.Cyan, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = { vm.setShowLabMapDialog(true, null) }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Map, contentDescription = "Clustered Global Map (Labs & Jobs)", tint = ScientificColors.Emerald, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = { vm.setShowGoogleSyncDialog(true) }, modifier = Modifier.size(32.dp)) {
                        Icon(
                            Icons.Default.CloudDone,
                            contentDescription = "Google Sign-In & Multi-Device Sync",
                            tint = if (state.googleSyncConfig.isConnected) ScientificColors.Emerald else ScientificColors.Sky,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    IconButton(onClick = { vm.setShowHelpGlossaryDialog(true) }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.AutoMirrored.Filled.HelpOutline, contentDescription = "Help & Parameter Glossary", tint = ScientificColors.Amber, modifier = Modifier.size(17.dp))
                    }
                    IconButton(onClick = { vm.setShowProfilesDialog(true) }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Person, contentDescription = "User Profiles & CV Upload", tint = ScientificColors.Cyan, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = { vm.setShowDatasheetDialog(true, initialTab = 0) }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.TableChart, contentDescription = "Datasheet, Weekly CSV & Daily 12 AM IST Excel", tint = ScientificColors.Emerald, modifier = Modifier.size(17.dp))
                    }
                    IconButton(onClick = { vm.setShowSettingsBackupDialog(true) }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Settings, contentDescription = "Theme, Font, Language & Backup", tint = ScientificColors.TextSecondary, modifier = Modifier.size(17.dp))
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            // Seamless Multi-User Toggle Switcher Strip (with Biometric/Lock status!)
            if (state.securitySettings.allowQuickToggleSwitch && (state.profiles.size > 1 || state.securitySettings.biometricLoginEnabled)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ScientificColors.BgElevated)
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("USERS:", color = ScientificColors.TextMuted, fontSize = 8.5.sp, fontWeight = FontWeight.Bold)
                    state.profiles.forEach { p ->
                        val isAct = p.id == state.activeProfile.id
                        val isProt = state.authConfigs[p.id]?.isProtected == true
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (isAct) ScientificColors.CyanDim else ScientificColors.BgCard)
                                .border(0.75.dp, if (isAct) ScientificColors.Cyan else ScientificColors.Border, RoundedCornerShape(6.dp))
                                .clickable { vm.switchProfile(p.id) }
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                        ) {
                            Text(
                                "${if (isProt) "🔒 " else "👤 "}${p.name.substringBefore(" ")}",
                                color = if (isAct) ScientificColors.Cyan else ScientificColors.TextSecondary,
                                fontSize = 9.5.sp,
                                fontWeight = if (isAct) FontWeight.Bold else FontWeight.Normal,
                                maxLines = 1,
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(ScientificColors.EmeraldDim)
                            .clickable { vm.setShowSecurityDialog(true) }
                            .padding(horizontal = 7.dp, vertical = 3.dp),
                    ) {
                        Text("🛡️ Security", color = ScientificColors.Emerald, fontSize = 9.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                    if (state.securitySettings.biometricLoginEnabled) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(ScientificColors.AmberDim)
                                .clickable { vm.lockNow() }
                                .padding(horizontal = 7.dp, vertical = 3.dp),
                        ) {
                            Text("🔒 Lock", color = ScientificColors.Amber, fontSize = 9.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }
            }

            // Top-Level 2-Button App Hub Switcher!
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ScientificColors.BgObsidian)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val fSel = state.activeHub == AppHub.FUNDING
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(9.dp))
                        .background(if (fSel) ScientificColors.CyanDim else ScientificColors.BgCard)
                        .border(1.dp, if (fSel) ScientificColors.Cyan else ScientificColors.Border, RoundedCornerShape(9.dp))
                        .clickable { vm.selectHub(AppHub.FUNDING) }
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        strings.hubFunding,
                        color = if (fSel) ScientificColors.Cyan else ScientificColors.TextSecondary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }
                val tSel = state.activeHub == AppHub.TRACKER
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(9.dp))
                        .background(if (tSel) ScientificColors.VioletDim else ScientificColors.BgCard)
                        .border(1.dp, if (tSel) ScientificColors.Violet else ScientificColors.Border, RoundedCornerShape(9.dp))
                        .clickable { vm.selectHub(AppHub.TRACKER) }
                        .padding(horizontal = 6.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        "${strings.hubTracker} (${state.trackedPositions.size})",
                        color = if (tSel) ScientificColors.Violet else ScientificColors.TextSecondary,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }
                val cSel = state.activeHub == AppHub.COUPLES
                Box(
                    modifier = Modifier
                        .weight(0.85f)
                        .clip(RoundedCornerShape(9.dp))
                        .background(if (cSel) ScientificColors.CoralDim else ScientificColors.BgCard)
                        .border(1.dp, if (cSel) ScientificColors.Coral else ScientificColors.Border, RoundedCornerShape(9.dp))
                        .clickable { vm.selectHub(AppHub.COUPLES) }
                        .padding(horizontal = 4.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        "💑 Co-Live",
                        color = if (cSel) ScientificColors.Coral else ScientificColors.TextSecondary,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }
                val cfSel = state.activeHub == AppHub.CONFERENCES
                Box(
                    modifier = Modifier
                        .weight(0.85f)
                        .clip(RoundedCornerShape(9.dp))
                        .background(if (cfSel) ScientificColors.EmeraldDim else ScientificColors.BgCard)
                        .border(1.dp, if (cfSel) ScientificColors.Emerald else ScientificColors.Border, RoundedCornerShape(9.dp))
                        .clickable { vm.selectHub(AppHub.CONFERENCES) }
                        .padding(horizontal = 4.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        "🎤 Events",
                        color = if (cfSel) ScientificColors.Emerald else ScientificColors.TextSecondary,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }
            }

            if (state.activeHub == AppHub.CONFERENCES) {
                ConferencesScreen(
                    profile = state.conferenceProfile,
                    mainProfile = state.activeProfile,
                    discovery = state.conferenceDiscovery,
                    feedbackMap = state.conferenceFeedback,
                    enabledSourceIds = state.conferenceEnabledSources,
                    backendUrl = state.conferenceBackendUrl,
                    isFetchingConferences = state.isFetchingConferences,
                    isImporting = state.isImportingConfSource,
                    bannerMessage = state.confSourceBanner,
                    defaultOrcid = state.activeProfile.handles.orcid,
                    onFetchLiveConferences = vm::fetchLiveConferences,
                    onToggleSave = vm::toggleSaveConference,
                    onToggleDismiss = vm::toggleDismissConference,
                    onRate = vm::rateConference,
                    onToggleTask = vm::toggleConferenceTask,
                    onToggleReminder = vm::toggleConferenceReminder,
                    onLinkTravelGrant = vm::linkConferenceTravelGrantToFunding,
                    onToggleSource = vm::toggleConferenceSource,
                    onSaveBackendUrl = vm::saveConferenceBackendUrl,
                    onImportDocUri = vm::importConferenceDocUri,
                    onImportText = vm::importConferenceText,
                    onImportUrl = vm::importConferenceUrl,
                    onImportOrcid = vm::importConferenceOrcid,
                    onAddManualItem = vm::addManualConferenceItem,
                    onUpdateItem = vm::updateConferenceItem,
                    onToggleConfirmItem = vm::toggleConfirmConferenceItem,
                    onDeleteItem = vm::deleteConferenceItem,
                    onDeleteSource = vm::deleteConferenceSource,
                    onConfirmProfile = vm::confirmConferenceProfile,
                    onSetExternalConsent = vm::setConferenceExternalConsent,
                    onWipeProfile = vm::wipeConferenceProfile,
                    onDismissBanner = vm::clearConferenceBanner,
                )
            } else if (state.activeHub == AppHub.COUPLES) {
                CouplesHubScreen(
                    labs = state.labs,
                    countries = ds.countries,
                    fxToInr = vm.effectiveFxMap(),
                    config = state.couplesConfig,
                    onUpdateConfig = vm::updateCouplesConfig,
                    onOpenPairOnMap = { pair -> vm.setShowLabMapDialog(true, pair) },
                    onOpenFullMap = { vm.setShowLabMapDialog(true, null) },
                    onOpenHelp = { vm.setShowHelpGlossaryDialog(true) },
                )
            } else if (state.activeHub == AppHub.TRACKER) {
                PositionsTrackerScreen(
                    profile = state.activeProfile,
                    positions = state.trackedPositions,
                    fxToInr = vm.effectiveFxMap(),
                    compareKeys = state.compareKeys,
                    compareSelectMode = state.compareSelectMode,
                    onToggleCompareSelectMode = vm::toggleCompareSelectMode,
                    onToggleCompare = vm::toggleComparePosition,
                    onGenerateCoverLetter = vm::generateCoverLetterForPosition,
                    onViewCoverLetter = vm::openExistingCoverLetter,
                    onAddPosition = vm::addTrackedPosition,
                    onUpdateStatus = vm::updateTrackedPositionStatus,
                    onToggleBookmark = vm::toggleTrackedPositionBookmark,
                    onToggleDoc = vm::toggleTrackedPositionDoc,
                    onUpdateLinksAndDocs = vm::updateTrackedPositionLinksAndDocs,
                    onDeletePosition = vm::deleteTrackedPosition,
                    onOpenProfiles = { vm.setShowProfilesDialog(true) },
                    onOpenHandles = { vm.setShowHandlesDialog(true) },
                    onOpenAutoSync = { vm.setShowAutoSyncDialog(true) },
                    onOpenImport = { vm.setShowImportPositionsDialog(true) },
                    onOpenMap = { vm.setShowLabMapDialog(true, null) },
                    onOpenHelp = { vm.setShowHelpGlossaryDialog(true) },
                    onNotify = vm::notify,
                )
            } else {
            // Sub-Sheet Scrollable Tab Bar (Tab 0 = Canvas, Tabs 1..19 = Each Country!)
            SecondaryScrollableTabRow(
                selectedTabIndex = state.selectedTabIndex.coerceIn(0, tabCount - 1),
                containerColor = ScientificColors.BgElevated,
                contentColor = ScientificColors.Cyan,
                edgePadding = 8.dp,
                indicator = {
                    TabRowDefaults.SecondaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(state.selectedTabIndex.coerceIn(0, tabCount - 1)),
                        color = ScientificColors.Cyan,
                    )
                },
            ) {
                Tab(
                    selected = state.selectedTabIndex == 0,
                    onClick = { vm.selectTab(0) },
                    text = {
                        Text(
                            strings.canvasTab,
                            fontSize = 12.sp,
                            fontWeight = if (state.selectedTabIndex == 0) FontWeight.Bold else FontWeight.Medium,
                            color = if (state.selectedTabIndex == 0) ScientificColors.Cyan else ScientificColors.TextSecondary,
                        )
                    },
                )
                countries.forEachIndexed { i, c ->
                    val tabIdx = i + 1
                    val selected = state.selectedTabIndex == tabIdx
                    Tab(
                        selected = selected,
                        onClick = { vm.selectTab(tabIdx) },
                        text = {
                            Text(
                                "${c.flag} ${c.shortName}",
                                fontSize = 11.5.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                color = if (selected) ScientificColors.Cyan else ScientificColors.TextSecondary,
                            )
                        },
                    )
                }
            }

            // Active Sub-Sheet Content
            if (state.selectedTabIndex == 0) {
                OverviewCanvasScreen(
                    dataset = ds,
                    activeProfile = state.activeProfile,
                    degreeFilter = state.degreeFilter,
                    trackedPositions = state.trackedPositions,
                    canvasEnabledTracks = state.canvasEnabledTracks,
                    lastLiveCheckLabel = state.autoSyncConfig.lastSyncTimestamp,
                    isLiveChecking = state.isAutoSyncing,
                    displaySettings = state.displaySettings,
                    customLanguages = state.customLanguages,
                    effectiveFxToInr = vm.effectiveFxMap(),
                    recommendations = vm.getRecommendations(10),
                    selectedCountryCode = state.overviewCountryCode,
                    householdMode = state.householdMode,
                    ganttMonthsWindow = state.ganttMonthsWindow,
                    ganttEligibleOnly = state.ganttEligibleOnly,
                    computeFinancials = vm::computeFinancials,
                    trackerFor = vm::trackerFor,
                    onChangeDegreeFilter = vm::setDegreeFilter,
                    onToggleCanvasTrack = vm::toggleCanvasTrack,
                    onSetAllCanvasTracks = vm::setAllCanvasTracks,
                    onTogglePositionBookmark = vm::toggleTrackedPositionBookmark,
                    onDeletePosition = vm::deleteTrackedPosition,
                    onLiveCheckNow = { vm.runLiveCheckWithReport() },
                    onOpenPositionsTracker = { vm.selectHub(AppHub.TRACKER) },
                    onOpenProfiles = { vm.setShowProfilesDialog(true) },
                    onOpenWizard = vm::openPersonalizationWizard,
                    onOpenLabs = { cc -> vm.openLabsExplorer(cc) },
                    onOpenHandles = { vm.setShowHandlesDialog(true) },
                    onQuickSyncHandles = {
                        vm.setShowHandlesDialog(true)
                        vm.saveAndSyncHandles(state.activeProfile.handles)
                    },
                    onOpenCurrencyTools = { vm.setShowCurrencyToolsDialog(true) },
                    onOpenScanner = { vm.setShowScannerDialog(true) },
                    onOpenAutoSync = { vm.setShowAutoSyncDialog(true) },
                    isAutoSyncing = state.isAutoSyncing,
                    onOpenDownloads = { vm.setShowDownloadsDialog(true) },
                    onOpenMyTracker = { vm.setShowMyTrackerDialog(true) },
                    activeTrackedCount = state.trackers.values.count { it.hasProgress() },
                    onOpenCompare = {
                        if (state.compareKeys.size >= 2) vm.setShowCompareDialog(true)
                        else vm.toggleCompareSelectMode()
                    },
                    onOpenMap = { vm.setShowLabMapDialog(true, null) },
                    onOpenNetwork = { vm.setShowNetworkDialog(true) },
                    onOpenGoogleSync = { vm.setShowGoogleSyncDialog(true) },
                    onOpenCouplesHub = { vm.selectHub(AppHub.COUPLES) },
                    compareKeys = state.compareKeys,
                    compareSelectMode = state.compareSelectMode,
                    onToggleComparePosition = vm::toggleComparePosition,
                    compareCount = state.compareKeys.size,
                    onOpenUploadSource = { vm.setShowUploadSourceDialog(true) },
                    onToggleBookmark = vm::toggleBookmark,
                    onSelectCountry = vm::selectOverviewCountry,
                    onJumpToCountryTab = { code ->
                        val idx = countries.indexOfFirst { it.code == code }
                        if (idx >= 0) vm.selectTab(idx + 1)
                    },
                    onChangeGanttWindow = vm::setGanttWindow,
                    onToggleGanttEligible = vm::toggleGanttEligibleOnly,
                    onSelectProgram = vm::openProgramDetail,
                    onOpenExcluded = { vm.setShowExcludedDialog(true) },
                )
            } else {
                val c = countries[(state.selectedTabIndex - 1).coerceIn(0, countries.lastIndex)]
                val raw = ds.programs.filter { it.countryCode == c.code }
                val filter = vm.filterForCountry(c.code)
                val filtered = vm.applyFilterAndSort(raw, filter)

                CountrySheetScreen(
                    country = c,
                    allPrograms = raw,
                    filteredPrograms = filtered,
                    filter = filter,
                    cardViewMode = state.cardViewMode,
                    computeFinancials = vm::computeFinancials,
                    trackerFor = vm::trackerFor,
                    compareKeys = state.compareKeys,
                    compareSelectMode = state.compareSelectMode,
                    onToggleCompare = vm::toggleCompareProgram,
                    onToggleCardView = vm::toggleCardViewMode,
                    onUpdateFilter = { transform -> vm.updateCountryFilter(c.code, transform) },
                    onResetFilter = { vm.resetCountryFilter(c.code) },
                    onToggleSort = { col -> vm.toggleSort(c.code, col) },
                    onToggleBookmark = vm::toggleBookmark,
                    onSelectProgram = vm::openProgramDetail,
                )
            }
            }
        }
    }

    // Program Detail Modal Bottom Sheet
    state.selectedProgram?.let { p ->
        ProgramDetailSheet(
            program = p,
            financials = vm.computeFinancials(p),
            tracker = vm.trackerFor(p.id),
            secondaryCurrency = state.displaySettings.secondaryCurrency,
            effectiveFxToInr = vm.effectiveFxMap(),
            onToggleBookmark = { vm.toggleBookmark(p.id) },
            isInCompare = "prog_${p.id}" in state.compareKeys,
            onToggleCompare = { vm.toggleCompareProgram(p) },
            onUpdateStage = { st -> vm.updateStage(p.id, st) },
            onToggleStep = { stepId -> vm.toggleFellowshipStep(p, stepId) },
            onToggleDoc = { docId -> vm.toggleFellowshipDoc(p.id, docId) },
            onResetProgress = { vm.resetFellowshipProgress(p.id) },
            onUpdateNote = { n -> vm.updatePersonalNote(p.id, n) },
            onExploreLabs = { vm.openLabsExplorer(p.countryCode, p.name) },
            onDeleteCustom = if (p.isCustom) ({ vm.deleteCustomProgram(p.id) }) else null,
            onDismiss = { vm.openProgramDetail(null) },
        )
    }

    if (state.showHandlesDialog) {
        SocialHandlesDialog(
            profileName = state.activeProfile.name,
            handles = state.activeProfile.handles,
            isSyncing = state.isSyncingHandles,
            syncStatuses = state.handleSyncStatuses,
            syncPosts = state.handleSyncPosts,
            onSaveAndSync = vm::saveAndSyncHandles,
            onSaveOnly = vm::saveHandlesOnly,
            onImportPost = vm::importDiscoveredItem,
            onImportPostToTracker = vm::importDiscoveredToTracker,
            onSyncOpportunities = {
                vm.setShowHandlesDialog(false)
                vm.setShowScannerDialog(true)
                vm.runLiveDiscoveryScan()
            },
            onDismiss = { vm.setShowHandlesDialog(false) },
        )
    }

    if (state.showLabsDialog) {
        LabMatcherDialog(
            labs = state.labs,
            countries = ds.countries,
            profile = state.activeProfile,
            initialCountryCode = state.labsCountryFilter,
            contextProgramName = state.labsContextProgram,
            onDismiss = vm::dismissLabsDialog,
        )
    }

    if (state.showCurrencyToolsDialog) {
        CurrencyToolsDialog(
            effectiveFxToInr = vm.effectiveFxMap(),
            secondaryCurrency = state.displaySettings.secondaryCurrency,
            fxHistory = state.fxHistory,
            isFetchingFx = state.isFetchingFx,
            fxStatusMsg = state.fxStatusMsg,
            onChangeSecondaryCurrency = vm::setSecondaryCurrency,
            onFetchLiveFx = vm::fetchLiveFxRates,
            onDismiss = { vm.setShowCurrencyToolsDialog(false) },
        )
    }

    if (state.showSettingsBackupDialog) {
        SettingsBackupDialog(
            settings = state.displaySettings,
            customLanguages = state.customLanguages,
            autoBackupInfo = vm.autoBackupInfo(),
            onUpdateSettings = vm::updateDisplaySettings,
            onOpenCustomLanguageBuilder = {
                vm.setShowSettingsBackupDialog(false)
                vm.setShowCustomLanguageDialog(true)
            },
            onOpenDownloadsCenter = {
                vm.setShowSettingsBackupDialog(false)
                vm.setShowDownloadsDialog(true)
            },
            onOpenSecuritySettings = {
                vm.setShowSettingsBackupDialog(false)
                vm.setShowSecurityDialog(true)
            },
            onExportBackupUri = vm::exportBackupToUri,
            onRestoreBackupUri = vm::restoreBackupFromUri,
            onRestoreAutoSnapshot = vm::restoreAutoSnapshot,
            onOpenFxOverrides = {
                vm.setShowSettingsBackupDialog(false)
                vm.setShowAssumptionsDialog(true)
            },
            onOpenFeedback = {
                vm.setShowSettingsBackupDialog(false)
                showFeedbackDialog = true
            },
            onDismiss = { vm.setShowSettingsBackupDialog(false) },
        )
    }

    if (state.showDownloadsDialog) {
        DownloadsDialog(
            downloads = state.downloads,
            isDownloading = state.isDownloading,
            statusMessage = state.downloadStatusMsg,
            onDownloadUrl = vm::downloadFromUrl,
            onDownloadFeedSnapshot = vm::downloadFeedSnapshot,
            onRefreshLiveFx = vm::fetchLiveFxRates,
            onInstallLanguageFromUrl = { url -> vm.installLanguageFromUrl(url) },
            onImportResourceToFunding = vm::importDownloadedToFunding,
            onImportResourceToTracker = vm::importDownloadedToTracker,
            onInstallLanguageResource = vm::installLanguageFromResource,
            onDeleteResource = vm::deleteDownloadedResource,
            onDismiss = { vm.setShowDownloadsDialog(false) },
        )
    }

    if (state.showCustomLanguageDialog) {
        CustomLanguageDialog(
            customPacks = state.customLanguages,
            activeCustomCode = state.displaySettings.customLanguageCode,
            isTranslating = state.isTranslating,
            translationStatus = state.translationStatusMsg,
            onAutoTranslate = vm::autoTranslateLanguage,
            onDownloadPackFromUrl = { url, onDone -> vm.installLanguageFromUrl(url, onDone) },
            onImportPackFromUri = vm::importLanguageFromUri,
            onSaveAndActivate = vm::saveAndActivateCustomLanguage,
            onDeletePack = vm::deleteCustomLanguage,
            onNotify = vm::notify,
            onDismiss = { vm.setShowCustomLanguageDialog(false) },
        )
    }

    if (state.showSecurityDialog) {
        SecuritySettingsDialog(
            securitySettings = state.securitySettings,
            biometricStatus = state.biometricStatus,
            profiles = state.profiles,
            authConfigs = state.authConfigs,
            auditLog = state.auditLog,
            onUpdateSettings = vm::updateSecuritySettings,
            onToggleProtectProfile = vm::toggleProtectProfile,
            onSetProfilePin = vm::setProfilePin,
            onBindBiometricKey = vm::bindBiometricKeyForProfile,
            onClearProfileLock = vm::clearProfileLock,
            onLockNow = vm::lockNow,
            onNotify = vm::notify,
            onDismiss = { vm.setShowSecurityDialog(false) },
        )
    }

    if (state.showProfilesDialog) {
        ProfilesCvDialog(
            profiles = state.profiles,
            activeProfile = state.activeProfile,
            authConfigs = state.authConfigs,
            lastParsedCv = state.lastParsedCv,
            onSwitchProfile = vm::switchProfile,
            onDeleteProfile = vm::deleteProfile,
            onOpenSecurity = {
                vm.setShowProfilesDialog(false)
                vm.setShowSecurityDialog(true)
            },
            onPickCvFile = vm::parseCvFile,
            onApplyCvToActive = vm::updateActiveProfileFromCv,
            onOpenWizard = vm::openPersonalizationWizard,
            onCreateProfile = vm::createProfile,
            onDismiss = { vm.setShowProfilesDialog(false) },
        )
    }

    if (state.showWizardDialog) {
        PersonalizationWizardDialog(
            existingProfile = if (state.wizardForNewUser) null else state.activeProfile,
            onSave = vm::saveWizardProfile,
            onOpenCvUploadInstead = {
                vm.dismissWizard()
                vm.setShowProfilesDialog(true)
            },
            onDismiss = vm::dismissWizard,
        )
    }

    if (state.showScannerDialog) {
        LiveScannerDialog(
            profile = state.activeProfile,
            isScanning = state.isScanning,
            scanBanner = state.scanBanner,
            statuses = state.scanStatuses,
            items = state.discoveredItems,
            onRunScan = vm::runLiveDiscoveryScan,
            onImportItem = vm::importDiscoveredItem,
            onImportToTracker = vm::importDiscoveredToTracker,
            onOpenUploadFallback = {
                vm.setShowScannerDialog(false)
                vm.setShowUploadSourceDialog(true)
            },
            onDismiss = { vm.setShowScannerDialog(false) },
        )
    }

    if (state.showUploadSourceDialog) {
        UploadSourceDialog(
            countries = ds.countries,
            initialDraft = state.pendingDraft,
            isFetchingUrl = state.isFetchingUrl,
            onFetchUrl = vm::fetchUrlIntoDraft,
            onPickFile = vm::parseFellowshipFileIntoDraft,
            onSave = vm::saveCustomProgram,
            onDismiss = { vm.setShowUploadSourceDialog(false) },
        )
    }

    if (state.showLiveCheckReportDialog) {
        LiveCheckReportDialog(
            report = state.lastLiveCheckReport,
            isChecking = state.isAutoSyncing,
            onRunAgain = { vm.runLiveCheckWithReport() },
            onRemoveOutdatedPositions = vm::removeExpiredPositionsFromReport,
            onAddDiscoveriesToPositions = vm::addDiscoveriesToPositions,
            onAddDiscoveriesToPrograms = vm::addDiscoveriesToPrograms,
            onOpenScannerFeed = {
                vm.setShowLiveCheckReportDialog(false)
                vm.setShowScannerDialog(true)
            },
            onDismiss = { vm.setShowLiveCheckReportDialog(false) },
        )
    }

    if (state.showLabMapDialog) {
        LabMapDialog(
            labs = state.labs,
            positions = state.trackedPositions,
            highlightCouplePair = state.mapCouplePair,
            initialFocusLab = state.mapFocusLab,
            initialFocusCountry = state.overviewCountryCode,
            onRecordLabVisit = { lab ->
                vm.recordVisit("lab_${lab.id}", "Lab", lab.name, "${lab.piName} • ${lab.city}")
            },
            onDismiss = { vm.setShowLabMapDialog(false) },
        )
    }

    if (state.showSearchHistoryDialog) {
        GlobalSearchHistoryDialog(
            programs = ds.programs,
            positions = state.trackedPositions,
            labs = state.labs,
            countries = ds.countries,
            recentlyVisited = state.recentlyVisited,
            onOpenProgram = vm::openProgramDetail,
            onOpenCountry = { code ->
                vm.recordVisit("country_$code", "Country", ds.countries.find { it.code == code }?.name ?: code, "Country sub-sheet")
                vm.selectHub(AppHub.FUNDING)
                val idx = countries.indexOfFirst { it.code == code }
                if (idx >= 0) vm.selectTab(idx + 1)
            },
            onOpenLabOnMap = { lab ->
                vm.recordVisit("lab_${lab.id}", "Lab", lab.name, "${lab.piName} • ${lab.city}")
                vm.setShowLabMapDialog(true, null, lab)
            },
            onJumpToPositionsTrack = { _ ->
                vm.selectHub(AppHub.TRACKER)
            },
            onClearHistory = vm::clearVisitHistory,
            onDismiss = { vm.setShowSearchHistoryDialog(false) },
        )
    }

    state.coverLetterPreview?.let { preview ->
        CoverLetterPreviewDialog(
            preview = preview,
            onSaveEdits = vm::saveEditedCoverLetter,
            onNotify = vm::notify,
            onDismiss = vm::dismissCoverLetterPreview,
        )
    }

    if (state.showHelpGlossaryDialog) {
        HelpGlossaryDialog(
            onOpenFeedback = { showFeedbackDialog = true },
            onDismiss = { vm.setShowHelpGlossaryDialog(false) },
        )
    }

    if (showFeedbackDialog) {
        FeedbackDialog(
            onNotify = vm::notify,
            onDismiss = { showFeedbackDialog = false },
        )
    }

    if (state.showNetworkDialog) {
        ResearchNetworkDialog(
            labs = state.labs,
            programs = ds.programs,
            onDismiss = { vm.setShowNetworkDialog(false) },
        )
    }

    if (state.showGoogleSyncDialog) {
        GoogleSyncDialog(
            config = state.googleSyncConfig,
            onSaveConfig = vm::updateGoogleSyncConfig,
            onExportSyncBundle = vm::exportCloudSyncBundle,
            onImportSyncBundle = vm::importCloudSyncBundle,
            onShareSyncBundle = vm::shareCloudSyncBundle,
            onDismiss = { vm.setShowGoogleSyncDialog(false) },
        )
    }

    if (state.showCompareDialog) {
        CompareMatrixDialog(
            items = vm.buildSelectedCompareItems(),
            allCandidates = vm.buildAllCompareCandidates(),
            onToggleItem = { itItem -> vm.toggleCompareKey(itItem.key, itItem.title.take(26)) },
            onClearAll = vm::clearCompare,
            onStartTickboxMode = { vm.setCompareSelectMode(true) },
            onDismiss = { vm.setShowCompareDialog(false) },
        )
    }

    if (state.showDatasheetDialog) {
        DatasheetStorageDialog(
            initialTab = state.datasheetInitialTab,
            rows = vm.buildDatasheetRows(),
            positions = state.trackedPositions,
            compareItems = vm.buildSelectedCompareItems(),
            layoutPrefs = state.datasheetLayout,
            storageConfig = state.storageScheduleConfig,
            isBusy = state.isUpdatingStorage,
            onMoveColumn = vm::moveDatasheetColumn,
            onMoveRow = vm::moveDatasheetRow,
            onResetLayout = vm::resetDatasheetLayout,
            onUpdateScheduleConfig = vm::updateStorageScheduleConfig,
            onRefreshWeeklyCsvNow = vm::refreshWeeklyCsvNow,
            onRefreshDailyExcelNow = vm::refreshDailyExcelNow,
            onToast = vm::showToast,
            onDismiss = { vm.setShowDatasheetDialog(false) },
        )
    }

    if (state.showAutoSyncDialog) {
        AutoSyncDialog(
            config = state.autoSyncConfig,
            runLog = state.syncRunLog,
            isSyncing = state.isAutoSyncing,
            onUpdateConfig = vm::updateAutoSyncConfig,
            onSyncNow = { vm.triggerFullSyncNow("Manual Cue") },
            onOpenScannerResults = {
                vm.setShowAutoSyncDialog(false)
                vm.setShowScannerDialog(true)
            },
            onDismiss = { vm.setShowAutoSyncDialog(false) },
        )
    }

    if (state.showMyTrackerDialog) {
        FellowshipTrackerDialog(
            programs = ds.programs,
            trackerFor = vm::trackerFor,
            onSelectProgram = { prog ->
                vm.setShowMyTrackerDialog(false)
                vm.openProgramDetail(prog)
            },
            onResetProgram = vm::resetFellowshipProgress,
            onResetAllProgress = vm::resetAllFellowshipProgress,
            onDismiss = { vm.setShowMyTrackerDialog(false) },
        )
    }

    if (state.showImportPositionsDialog) {
        ImportPositionsDialog(
            isImporting = state.isImportingPositions,
            lastResult = state.lastPositionImportResult,
            onImportUri = vm::importPositionsFromUri,
            onImportGoogleSheetUrl = vm::importPositionsFromGoogleSheetUrl,
            onImportWebUrl = vm::importPositionsFromWebUrl,
            onImportText = vm::importPositionsFromText,
            onCommitDrafts = vm::commitImportedPositions,
            onClearResult = vm::clearPositionImportResult,
            onDismiss = { vm.setShowImportPositionsDialog(false) },
        )
    }

    if (state.showExcludedDialog) {
        ExcludedCountriesDialog(
            excluded = ds.excludedWatchlist,
            meta = ds.meta,
            onDismiss = { vm.setShowExcludedDialog(false) },
        )
    }

    if (state.showAssumptionsDialog) {
        AssumptionsDialog(
            householdMode = state.householdMode,
            baseFx = ds.fxToInr,
            fxOverrides = state.fxOverrides,
            onChangeHousehold = vm::setHouseholdMode,
            onSetFxOverride = vm::setFxOverride,
            onResetFx = vm::resetAllFxOverrides,
            onDismiss = { vm.setShowAssumptionsDialog(false) },
        )
    }

    // Left-Side Floating Quick Menu Drawer Overlay (ALL 18 options!)
    FloatingMenuDrawerOverlay(
        visible = showFloatingMenu,
        compareCount = state.compareKeys.size,
        accountSignedIn = state.googleSyncConfig.isConnected,
        bottomOffsetDp = if (showCompareTray) 136 else 92,
        actions = FloatingMenuActions(
            onSearch = { vm.setShowSearchHistoryDialog(true) },
            onMap = { vm.setShowLabMapDialog(true, null) },
            onNetwork = { vm.setShowNetworkDialog(true) },
            onScanner = { vm.setShowScannerDialog(true) },
            onDatasheet = { vm.setShowDatasheetDialog(true, initialTab = 0) },
            onCompare = { vm.setShowCompareDialog(true) },
            onUploadSource = { vm.setShowUploadSourceDialog(true) },
            onImportPositions = { vm.setShowImportPositionsDialog(true) },
            onAutoSync = { vm.setShowAutoSyncDialog(true) },
            onDownloads = { vm.setShowDownloadsDialog(true) },
            onCurrencyTools = { vm.setShowCurrencyToolsDialog(true) },
            onProfiles = { vm.setShowProfilesDialog(true) },
            onHandles = { vm.setShowHandlesDialog(true) },
            onMyTracker = { vm.setShowMyTrackerDialog(true) },
            onLabs = { vm.openLabsExplorer("ALL") },
            onConferences = { vm.selectHub(AppHub.CONFERENCES) },
            onGoogleAccount = { vm.setShowGoogleSyncDialog(true) },
            onHelp = { vm.setShowHelpGlossaryDialog(true) },
            onFeedback = { showFeedbackDialog = true },
            onSettings = { vm.setShowSettingsBackupDialog(true) },
        ),
        onDismiss = { showFloatingMenu = false },
    )
    } // end root Box
}
