package io.appfactory.kerfcraft.ui

import android.content.Context
import androidx.glance.appwidget.updateAll
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import io.appfactory.kerfcraft.AppContainer
import io.appfactory.kerfcraft.data.preferences.WorkshopPreferences
import io.appfactory.kerfcraft.domain.engine.BoardFootEngine
import io.appfactory.kerfcraft.domain.model.AdvisorReport
import io.appfactory.kerfcraft.domain.model.CutPart
import io.appfactory.kerfcraft.domain.model.CutProject
import io.appfactory.kerfcraft.domain.model.LumberLineItem
import io.appfactory.kerfcraft.domain.model.OffcutItem
import io.appfactory.kerfcraft.domain.model.PlacedPart
import io.appfactory.kerfcraft.platform.AccountState
import io.appfactory.kerfcraft.platform.ActiveCutListWidget
import io.appfactory.kerfcraft.platform.AppTier
import io.appfactory.kerfcraft.platform.CloudSyncState
import io.appfactory.kerfcraft.platform.DeleteAccountResult
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private data class LocalUiOverrides(
    val selectedSheetIndex: Int = 0,
    val selectedPlacedPart: PlacedPart? = null,
    val completedCutStepIds: Set<String> = emptySet(),
    val advisorReport: AdvisorReport? = null,
    val isAnalyzingAdvisor: Boolean = false,
    val isAuthBusy: Boolean = false,
    val authError: String? = null,
    val authSuccessTick: Int = 0,
    val pendingReauthForDelete: DeleteAccountResult.RequiresRecentLogin? = null,
    val statusMessage: String? = null,
)

private data class CoreSnapshot(
    val projects: List<CutProject>,
    val activeProject: CutProject?,
    val parts: List<CutPart>,
    val offcuts: List<OffcutItem>,
    val lumber: List<LumberLineItem>,
)

private data class AccountSnapshot(
    val account: AccountState,
    val sync: CloudSyncState,
    val overrides: LocalUiOverrides,
)

@OptIn(ExperimentalCoroutinesApi::class)
class WorkshopViewModel(private val deps: WorkshopViewModelDeps) : ViewModel() {
    private val overrides = MutableStateFlow(LocalUiOverrides())

    init {
        viewModelScope.launch {
            deps.repository.ensureSeeded()
            refreshWidgetSafe()
        }
    }

    private val projectsFlow = deps.repository.observeProjects()
    private val offcutsFlow = deps.repository.inventory.observeOffcuts()
    private val lumberFlow = deps.repository.inventory.observeLumberItems()
    private val prefsFlow = deps.preferencesRepository.preferences

    private val activeProjectFlow =
        combine(projectsFlow, prefsFlow) { projects, prefs ->
            projects.firstOrNull { it.id == prefs.activeProjectId } ?: projects.firstOrNull()
        }

    private val activePartsFlow =
        activeProjectFlow.flatMapLatest { project ->
            if (project == null) flowOf(emptyList()) else deps.repository.observeParts(project.id)
        }

    private val coreDataFlow =
        combine(
            projectsFlow,
            activeProjectFlow,
            activePartsFlow,
            offcutsFlow,
            lumberFlow,
        ) { projects, active, parts, offcuts, lumber ->
            CoreSnapshot(projects, active, parts, offcuts, lumber)
        }

    private val accountSnapshotFlow =
        combine(
            deps.accountAuthRepository.accountState,
            deps.accountAuthRepository.syncState,
            overrides,
        ) { account, sync, ov -> AccountSnapshot(account, sync, ov) }

    val uiState: StateFlow<WorkshopUiState> =
        combine(
            coreDataFlow,
            prefsFlow,
            deps.entitlementRepository.tier,
            deps.entitlementRepository.source,
            accountSnapshotFlow,
        ) { core, prefs, tier, source, accSnap ->
            buildUiState(core, prefs, tier, source, accSnap)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = WorkshopUiState(),
        )

    private fun buildUiState(
        core: CoreSnapshot,
        prefs: WorkshopPreferences,
        tier: AppTier,
        source: io.appfactory.kerfcraft.platform.EntitlementSource,
        accSnap: AccountSnapshot,
    ): WorkshopUiState {
        val ov = accSnap.overrides
        val effectiveUseOffcuts = tier == AppTier.PRO && prefs.useOffcutsFirst
        val plan =
            core.activeProject?.let { project ->
                deps.optimizer.optimize(
                    project = project,
                    parts = core.parts,
                    offcuts = core.offcuts,
                    useOffcutsFirst = effectiveUseOffcuts,
                )
            }
        val safeSheetIdx =
            if (plan == null || plan.sheets.isEmpty()) 0 else ov.selectedSheetIndex.coerceIn(0, plan.sheets.lastIndex)
        return WorkshopUiState(
            isLoading = false,
            projects = core.projects,
            activeProject = core.activeProject,
            parts = core.parts,
            plan = plan,
            selectedSheetIndex = safeSheetIdx,
            selectedPlacedPart = ov.selectedPlacedPart,
            offcuts = core.offcuts,
            lumberItems = core.lumber,
            lumberTotals = BoardFootEngine.calculateTotals(core.lumber),
            completedCutStepIds = ov.completedCutStepIds,
            preferences = prefs,
            tier = tier,
            entitlementSource = source,
            isBillingLive = deps.entitlementRepository.isBillingLive,
            accountState = accSnap.account,
            syncState = accSnap.sync,
            isFirebaseConfigured = deps.accountAuthRepository.isFirebaseConfigured,
            supportsCloudAuth = deps.accountAuthRepository.supportsCloudAuth,
            isAuthBusy = ov.isAuthBusy,
            authError = ov.authError,
            authSuccessTick = ov.authSuccessTick,
            pendingReauthForDelete = ov.pendingReauthForDelete,
            advisorReport = if (tier == AppTier.PRO) ov.advisorReport else null,
            isAnalyzingAdvisor = tier == AppTier.PRO && ov.isAnalyzingAdvisor,
            statusMessage = ov.statusMessage,
        )
    }

    fun onAction(action: WorkshopAction) {
        when (action) {
            is WorkshopAction.SelectProject,
            is WorkshopAction.CreateProject,
            is WorkshopAction.ApplyStockPreset,
            is WorkshopAction.SavePart,
            is WorkshopAction.DeletePart,
            is WorkshopAction.SelectSheet,
            is WorkshopAction.SelectPlacedPart,
            is WorkshopAction.ToggleCutStep,
            -> handleCutPlanAction(action)

            is WorkshopAction.AddOffcut,
            is WorkshopAction.SaveReusableDrop,
            is WorkshopAction.DeleteOffcut,
            is WorkshopAction.AddLumberItem,
            is WorkshopAction.DeleteLumberItem,
            -> handleInventoryAction(action)

            is WorkshopAction.SetUnitSystem,
            is WorkshopAction.SetKerfMm,
            is WorkshopAction.SetEdgeTrimMm,
            is WorkshopAction.SetDefaultGrain,
            is WorkshopAction.SetUseOffcutsFirst,
            -> handleSawSettingsAction(action)

            is WorkshopAction.SetThemeMode,
            is WorkshopAction.SetDynamicColor,
            is WorkshopAction.SetHapticsEnabled,
            WorkshopAction.DismissOnboarding,
            is WorkshopAction.SetPreviewTier,
            WorkshopAction.RestorePurchases,
            -> handleAppSettingsAction(action)

            WorkshopAction.RunAiAdvisor -> runAiAdvisor()
            is WorkshopAction.ExportText,
            is WorkshopAction.ExportCsv,
            is WorkshopAction.ExportPdf,
            is WorkshopAction.ExportPng,
            is WorkshopAction.ExportBackupJson,
            is WorkshopAction.ImportBackupJson,
            is WorkshopAction.ClearExportCache,
            -> handleExportAction(action)

            is WorkshopAction.ShowMessage -> postMessage(action.message)

            is WorkshopAction.SignIn,
            is WorkshopAction.SignInWithEmail,
            is WorkshopAction.SignUpWithEmail,
            is WorkshopAction.SendPasswordReset,
            WorkshopAction.SyncNow,
            WorkshopAction.RestoreFromCloud,
            is WorkshopAction.DeleteAccount,
            WorkshopAction.DismissReauthPrompt,
            WorkshopAction.ClearAuthFeedback,
            WorkshopAction.SignOut,
            -> handleAuthAction(action)

            WorkshopAction.ClearStatusMessage -> overrides.update { it.copy(statusMessage = null) }
        }
    }

    private fun handleCutPlanAction(action: WorkshopAction) {
        when (action) {
            is WorkshopAction.SelectProject ->
                viewModelScope.launch {
                    deps.preferencesRepository.setActiveProjectId(action.projectId)
                    overrides.update {
                        it.copy(
                            selectedSheetIndex = 0,
                            selectedPlacedPart = null,
                            completedCutStepIds = emptySet(),
                            advisorReport = null,
                        )
                    }
                    refreshWidgetSafe()
                }
            is WorkshopAction.CreateProject -> createNewProject(action)
            is WorkshopAction.ApplyStockPreset ->
                uiState.value.activeProject?.let { project ->
                    viewModelScope.launch {
                        deps.repository.updateProject(
                            project.copy(
                                materialName = action.preset.name,
                                stockLengthMm = action.preset.lengthMm,
                                stockWidthMm = action.preset.widthMm,
                                sheetCost = action.preset.costPerSheet,
                            ),
                        )
                        overrides.update {
                            it.copy(selectedSheetIndex = 0, selectedPlacedPart = null, advisorReport = null)
                        }
                        refreshWidgetSafe()
                    }
                }
            is WorkshopAction.SavePart ->
                uiState.value.activeProject?.id?.let { projectId ->
                    viewModelScope.launch {
                        deps.repository.savePart(action.part.copy(projectId = projectId))
                        overrides.update { it.copy(selectedPlacedPart = null, advisorReport = null) }
                        refreshWidgetSafe()
                    }
                }
            is WorkshopAction.DeletePart ->
                viewModelScope.launch {
                    deps.repository.deletePart(action.partId)
                    overrides.update { it.copy(selectedPlacedPart = null, advisorReport = null) }
                    refreshWidgetSafe()
                }
            is WorkshopAction.SelectSheet ->
                overrides.update {
                    it.copy(selectedSheetIndex = action.index.coerceAtLeast(0), selectedPlacedPart = null)
                }
            is WorkshopAction.SelectPlacedPart -> overrides.update { it.copy(selectedPlacedPart = action.part) }
            is WorkshopAction.ToggleCutStep ->
                overrides.update { cur ->
                    val updated =
                        if (action.stepId in cur.completedCutStepIds) {
                            cur.completedCutStepIds - action.stepId
                        } else {
                            cur.completedCutStepIds + action.stepId
                        }
                    cur.copy(completedCutStepIds = updated)
                }
            else -> Unit
        }
    }

    private fun handleInventoryAction(action: WorkshopAction) {
        when (action) {
            is WorkshopAction.AddOffcut ->
                viewModelScope.launch {
                    deps.repository.inventory.addOffcut(action.offcut)
                    postMessage("Saved offcut \"${action.offcut.label}\"")
                }
            is WorkshopAction.SaveReusableDrop ->
                uiState.value.activeProject?.let { project ->
                    viewModelScope.launch {
                        val sheetArea = (project.stockLengthMm * project.stockWidthMm).coerceAtLeast(1.0)
                        val value = (action.rect.areaMm2 / sheetArea) * project.sheetCost
                        deps.repository.inventory.addOffcut(
                            OffcutItem(
                                label = "${project.name.take(12)} S${action.sheetIndex} Drop",
                                materialName = project.materialName,
                                lengthMm = action.rect.lengthMm,
                                widthMm = action.rect.widthMm,
                                thicknessMm = 18.0,
                                quantity = 1,
                                estimatedValue = value,
                            ),
                        )
                        postMessage("Banked drop panel to Shop Offcuts")
                    }
                }
            is WorkshopAction.DeleteOffcut ->
                viewModelScope.launch { deps.repository.inventory.deleteOffcut(action.offcutId) }
            is WorkshopAction.AddLumberItem ->
                viewModelScope.launch {
                    deps.repository.inventory.addLumberItem(action.item)
                    postMessage("Added ${action.item.label} to lumber tally")
                }
            is WorkshopAction.DeleteLumberItem ->
                viewModelScope.launch { deps.repository.inventory.deleteLumberItem(action.itemId) }
            else -> Unit
        }
    }

    private fun createNewProject(action: WorkshopAction.CreateProject) {
        viewModelScope.launch {
            val prefs = uiState.value.preferences
            val cleanName = action.name.trim().ifBlank { "Untitled Cut Project" }
            val newId =
                deps.repository.createProject(
                    CutProject(
                        name = cleanName,
                        materialName = action.preset.name,
                        stockLengthMm = action.preset.lengthMm,
                        stockWidthMm = action.preset.widthMm,
                        sheetCost = action.preset.costPerSheet,
                        kerfMm = prefs.defaultKerfMm,
                        edgeTrimMm = prefs.defaultEdgeTrimMm,
                    ),
                )
            deps.preferencesRepository.setActiveProjectId(newId)
            overrides.update {
                it.copy(
                    selectedSheetIndex = 0,
                    selectedPlacedPart = null,
                    completedCutStepIds = emptySet(),
                    advisorReport = null,
                    statusMessage = "Created project \"$cleanName\"",
                )
            }
            refreshWidgetSafe()
        }
    }

    private fun handleSawSettingsAction(action: WorkshopAction) {
        when (action) {
            is WorkshopAction.SetUnitSystem ->
                viewModelScope.launch { deps.preferencesRepository.setUnitSystem(action.unitSystem) }
            is WorkshopAction.SetKerfMm ->
                viewModelScope.launch {
                    deps.preferencesRepository.setDefaultKerfMm(action.kerfMm)
                    uiState.value.activeProject?.let { deps.repository.updateProject(it.copy(kerfMm = action.kerfMm)) }
                    overrides.update { it.copy(selectedPlacedPart = null, advisorReport = null) }
                    refreshWidgetSafe()
                }
            is WorkshopAction.SetEdgeTrimMm ->
                viewModelScope.launch {
                    deps.preferencesRepository.setDefaultEdgeTrimMm(action.trimMm)
                    uiState.value.activeProject?.let {
                        deps.repository.updateProject(it.copy(edgeTrimMm = action.trimMm))
                    }
                    overrides.update { it.copy(selectedPlacedPart = null, advisorReport = null) }
                    refreshWidgetSafe()
                }
            is WorkshopAction.SetDefaultGrain ->
                viewModelScope.launch { deps.preferencesRepository.setDefaultGrainLock(action.grain) }
            is WorkshopAction.SetUseOffcutsFirst ->
                viewModelScope.launch {
                    deps.preferencesRepository.setUseOffcutsFirst(action.enabled)
                    overrides.update {
                        it.copy(selectedSheetIndex = 0, selectedPlacedPart = null, advisorReport = null)
                    }
                }
            else -> Unit
        }
    }

    private fun handleAppSettingsAction(action: WorkshopAction) {
        when (action) {
            is WorkshopAction.SetThemeMode ->
                viewModelScope.launch { deps.preferencesRepository.setThemeMode(action.mode) }
            is WorkshopAction.SetDynamicColor ->
                viewModelScope.launch { deps.preferencesRepository.setDynamicColor(action.enabled) }
            is WorkshopAction.SetHapticsEnabled ->
                viewModelScope.launch { deps.preferencesRepository.setHapticsEnabled(action.enabled) }
            WorkshopAction.DismissOnboarding ->
                viewModelScope.launch { deps.preferencesRepository.dismissOnboarding() }
            is WorkshopAction.SetPreviewTier ->
                viewModelScope.launch {
                    deps.entitlementRepository.setPreviewTier(action.tier)
                    if (action.tier == AppTier.FREE) {
                        overrides.update {
                            it.copy(
                                advisorReport = null,
                                isAnalyzingAdvisor = false,
                                selectedSheetIndex = 0,
                                selectedPlacedPart = null,
                            )
                        }
                    }
                    postMessage(
                        if (action.tier == AppTier.PRO) "KerfCraft Pro Workshop active" else "Switched to Free plan",
                    )
                }
            WorkshopAction.RestorePurchases ->
                viewModelScope.launch {
                    deps.entitlementRepository.refreshEntitlements()
                    val currentTier = deps.entitlementRepository.tier.value
                    val msg =
                        when {
                            currentTier == AppTier.PRO -> "Pro Workshop plan restored."
                            !deps.accountAuthRepository.supportsCloudAuth -> "Offline Free plan active."
                            else -> "No active purchase found — currently on Free plan."
                        }
                    postMessage(msg)
                }
            else -> Unit
        }
    }

    private fun handleAuthAction(action: WorkshopAction) {
        when (action) {
            is WorkshopAction.SignIn -> runAuthRequest { deps.accountAuthRepository.signIn(action.activity) }
            is WorkshopAction.SignInWithEmail ->
                runAuthRequest { deps.accountAuthRepository.signInWithEmail(action.email, action.password) }
            is WorkshopAction.SignUpWithEmail ->
                runAuthRequest {
                    deps.accountAuthRepository.signUpWithEmail(action.displayName, action.email, action.password)
                }
            is WorkshopAction.SendPasswordReset ->
                viewModelScope.launch {
                    overrides.update { it.copy(isAuthBusy = true, authError = null) }
                    deps.accountAuthRepository.sendPasswordReset(action.email)
                        .onSuccess {
                            overrides.update { it.copy(isAuthBusy = false) }
                            postMessage("Password reset instructions sent if an account exists.")
                        }.onFailure { err ->
                            overrides.update {
                                it.copy(
                                    isAuthBusy = false,
                                    authError = err.message ?: "Could not send password reset email.",
                                )
                            }
                        }
                }
            WorkshopAction.SyncNow -> syncWorkshopToCloud()
            WorkshopAction.RestoreFromCloud -> restoreWorkshopFromCloud()
            is WorkshopAction.DeleteAccount -> performDeleteAccount(action)
            WorkshopAction.DismissReauthPrompt -> overrides.update { it.copy(pendingReauthForDelete = null) }
            WorkshopAction.ClearAuthFeedback -> overrides.update { it.copy(authError = null) }
            WorkshopAction.SignOut ->
                viewModelScope.launch {
                    deps.accountAuthRepository.signOut()
                    overrides.update { it.copy(pendingReauthForDelete = null, authError = null) }
                    postMessage("Signed out. Your local projects remain safe on-device.")
                }
            else -> Unit
        }
    }

    private fun runAuthRequest(block: suspend () -> Result<AccountState.SignedIn>) {
        viewModelScope.launch {
            overrides.update { it.copy(isAuthBusy = true, authError = null) }
            block()
                .onSuccess { signedIn ->
                    overrides.update {
                        it.copy(
                            isAuthBusy = false,
                            authError = null,
                            authSuccessTick = it.authSuccessTick + 1,
                            statusMessage = "Signed in as ${signedIn.displayName}",
                        )
                    }
                }.onFailure { err ->
                    overrides.update {
                        it.copy(
                            isAuthBusy = false,
                            authError = err.message ?: "Sign-in cancelled or unavailable.",
                        )
                    }
                }
        }
    }

    private fun syncWorkshopToCloud() {
        viewModelScope.launch {
            overrides.update { it.copy(isAuthBusy = true) }
            runCatching {
                val payload = deps.repository.exportBackupPayload()
                val json = deps.exporter.encodeBackupJson(payload)
                val prefs = uiState.value.preferences
                val prefsMap = mapOf(
                    "unitSystem" to prefs.unitSystem.name,
                    "themeMode" to prefs.themeMode.name,
                    "dynamicColor" to prefs.dynamicColor,
                    "hapticsEnabled" to prefs.hapticsEnabled,
                    "defaultKerfMm" to prefs.defaultKerfMm,
                    "defaultEdgeTrimMm" to prefs.defaultEdgeTrimMm,
                    "defaultGrainLock" to prefs.defaultGrainLock.name,
                    "useOffcutsFirst" to prefs.useOffcutsFirst,
                )
                deps.accountAuthRepository.syncBackup(json, payload.totalItemCount, prefsMap).getOrThrow()
            }.onSuccess {
                overrides.update { it.copy(isAuthBusy = false) }
                postMessage("Workshop backup synced to cloud.")
            }.onFailure { err ->
                overrides.update { it.copy(isAuthBusy = false) }
                postMessage(err.message ?: "Cloud sync unavailable.")
            }
        }
    }

    private fun restoreWorkshopFromCloud() {
        viewModelScope.launch {
            overrides.update { it.copy(isAuthBusy = true) }
            runCatching {
                val restored = deps.accountAuthRepository.restoreBackup().getOrThrow()
                if (restored.preferencesMap.isNotEmpty()) {
                    deps.preferencesRepository.applyCloudPreferences(restored.preferencesMap)
                }
                val raw = restored.payloadJson
                if (!raw.isNullOrBlank()) {
                    val payload = deps.exporter.decodeBackupJson(raw)
                    val firstId = deps.repository.restoreBackupPayload(payload)
                    if (firstId != null) deps.preferencesRepository.setActiveProjectId(firstId)
                    payload.projects.size
                } else {
                    0
                }
            }.onSuccess { projectCount ->
                overrides.update { it.copy(isAuthBusy = false, selectedSheetIndex = 0, selectedPlacedPart = null) }
                refreshWidgetSafe()
                val msg =
                    if (projectCount > 0) {
                        "Restored $projectCount project(s) from cloud."
                    } else {
                        "No cloud backup found yet."
                    }
                postMessage(msg)
            }.onFailure { err ->
                overrides.update { it.copy(isAuthBusy = false) }
                postMessage(err.message ?: "Could not restore cloud backup.")
            }
        }
    }

    private fun performDeleteAccount(action: WorkshopAction.DeleteAccount) {
        viewModelScope.launch {
            overrides.update { it.copy(isAuthBusy = true, authError = null) }
            when (val res = deps.accountAuthRepository.deleteAccount(action.reauthPassword, action.activity)) {
                DeleteAccountResult.Success ->
                    overrides.update {
                        it.copy(
                            isAuthBusy = false,
                            pendingReauthForDelete = null,
                            statusMessage = "Account and cloud backups permanently deleted.",
                        )
                    }
                is DeleteAccountResult.RequiresRecentLogin ->
                    overrides.update {
                        it.copy(
                            isAuthBusy = false,
                            pendingReauthForDelete = res,
                        )
                    }
                is DeleteAccountResult.Failure ->
                    overrides.update {
                        it.copy(
                            isAuthBusy = false,
                            pendingReauthForDelete = null,
                            statusMessage = res.message,
                        )
                    }
            }
        }
    }

    private fun runAiAdvisor() {
        val state = uiState.value
        val project = state.activeProject
        val plan = state.plan
        if (!state.isPro) {
            postMessage("Upgrade to Pro Workshop to run the AI Shop Advisor")
        } else if (project != null && plan != null) {
            viewModelScope.launch {
                overrides.update { it.copy(isAnalyzingAdvisor = true) }
                val report =
                    deps.aiAdvisorRepository.analyzeCutPlan(
                        project = project,
                        parts = state.parts,
                        plan = plan,
                        offcuts = state.offcuts,
                        unitSystem = state.preferences.unitSystem,
                    )
                overrides.update {
                    it.copy(
                        isAnalyzingAdvisor = false,
                        advisorReport = if (uiState.value.isPro) report else null,
                    )
                }
            }
        }
    }

    private fun handleExportAction(action: WorkshopAction) {
        val state = uiState.value
        viewModelScope.launch {
            runCatching {
                when (action) {
                    is WorkshopAction.ExportBackupJson -> {
                        val payload = deps.repository.exportBackupPayload()
                        val file = deps.exporter.exportBackupJsonFile(action.context, payload)
                        deps.exporter.shareFile(action.context, file, "application/json", "Backup KerfCraft Data")
                        postMessage("Exported local backup (${payload.projects.size} projects)")
                    }
                    is WorkshopAction.ImportBackupJson -> {
                        val payload = deps.exporter.decodeBackupJson(action.rawJson)
                        val firstId = deps.repository.restoreBackupPayload(payload)
                        if (firstId != null) {
                            deps.preferencesRepository.setActiveProjectId(firstId)
                            overrides.update { it.copy(selectedSheetIndex = 0, selectedPlacedPart = null) }
                            refreshWidgetSafe()
                            postMessage("Restored ${payload.projects.size} project(s) from backup")
                        } else {
                            postMessage("Backup file did not contain any cut projects")
                        }
                    }
                    is WorkshopAction.ClearExportCache -> {
                        val removed = deps.exporter.clearExportCache(action.context)
                        postMessage("Cleared $removed cached export file(s)")
                    }
                    else -> handleProjectFileExport(action, state)
                }
            }.onFailure { postMessage("Could not complete file action. Check file format and storage.") }
        }
    }

    private suspend fun handleProjectFileExport(action: WorkshopAction, state: WorkshopUiState) {
        val project = state.activeProject ?: return
        val plan = state.plan ?: return
        val unit = state.preferences.unitSystem
        when (action) {
            is WorkshopAction.ExportText -> {
                val file = deps.exporter.exportTextFile(action.context, project, state.parts, plan, unit)
                deps.exporter.shareFile(action.context, file, "text/plain", "Share Cut List (TXT)")
                postMessage("Exported ${file.name}")
            }
            is WorkshopAction.ExportCsv -> {
                val file = deps.exporter.exportCsvFile(action.context, project, state.parts, unit)
                deps.exporter.shareFile(action.context, file, "text/csv", "Share Cut List (CSV)")
                postMessage("Exported ${file.name}")
            }
            is WorkshopAction.ExportPdf -> {
                if (!state.isPro) {
                    postMessage("Blueprint PDF export requires Pro Workshop")
                } else if (plan.sheets.isEmpty()) {
                    postMessage("Add at least one part before exporting PDF")
                } else {
                    val file = deps.exporter.exportBlueprintPdf(action.context, project, plan, unit)
                    deps.exporter.shareFile(action.context, file, "application/pdf", "Share Blueprint PDF")
                    postMessage("Exported ${file.name}")
                }
            }
            is WorkshopAction.ExportPng -> {
                val sheet = plan.sheets.getOrNull(state.selectedSheetIndex)
                if (!state.isPro) {
                    postMessage("High-Res PNG export requires Pro Workshop")
                } else if (sheet != null) {
                    val file = deps.exporter.exportCutMapPng(action.context, project, sheet, unit)
                    deps.exporter.shareFile(action.context, file, "image/png", "Share Sheet PNG")
                    postMessage("Exported ${file.name}")
                }
            }
            else -> Unit
        }
    }

    private fun postMessage(message: String) {
        overrides.update { it.copy(statusMessage = message) }
    }

    private suspend fun refreshWidgetSafe() {
        val ctx = deps.appContext ?: return
        runCatching { ActiveCutListWidget().updateAll(ctx) }
    }

    companion object {
        fun factory(container: AppContainer, appContext: Context): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T = WorkshopViewModel(
                    WorkshopViewModelDeps(
                        repository = container.repository,
                        preferencesRepository = container.preferencesRepository,
                        entitlementRepository = container.entitlementRepository,
                        accountAuthRepository = container.accountAuthRepository,
                        aiAdvisorRepository = container.aiAdvisorRepository,
                        optimizer = container.optimizer,
                        exporter = container.exporter,
                        appContext = appContext.applicationContext,
                    ),
                ) as T
            }
    }
}
