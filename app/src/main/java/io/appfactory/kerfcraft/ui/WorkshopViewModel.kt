package io.appfactory.kerfcraft.ui

import android.content.Context
import androidx.annotation.StringRes
import androidx.glance.appwidget.updateAll
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import io.appfactory.kerfcraft.AppContainer
import io.appfactory.kerfcraft.R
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
import io.appfactory.kerfcraft.platform.AppLocaleManager
import io.appfactory.kerfcraft.platform.AppTier
import io.appfactory.kerfcraft.platform.CloudSyncState
import io.appfactory.kerfcraft.platform.DeleteAccountResult
import io.appfactory.kerfcraft.platform.EntitlementSource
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

internal data class LocalUiOverrides(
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
    private val accountExportHandler =
        WorkshopAccountExportHandler(
            deps = deps,
            scope = viewModelScope,
            overrides = overrides,
            stateProvider = { uiState.value },
            refreshWidget = ::refreshWidgetSafe,
        )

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
        source: EntitlementSource,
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
            -> accountExportHandler.handleExportAction(action)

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
            -> accountExportHandler.handleAuthAction(action)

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
                    val msg =
                        resolveWorkshopText(
                            deps.appContext,
                            R.string.msg_saved_offcut,
                            "Saved offcut \"${action.offcut.label}\"",
                            action.offcut.label,
                        )
                    postMessage(msg)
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
                        val msg =
                            resolveWorkshopText(
                                deps.appContext,
                                R.string.msg_banked_drop,
                                "Banked drop panel to Shop Offcuts",
                            )
                        postMessage(msg)
                    }
                }
            is WorkshopAction.DeleteOffcut ->
                viewModelScope.launch { deps.repository.inventory.deleteOffcut(action.offcutId) }
            is WorkshopAction.AddLumberItem ->
                viewModelScope.launch {
                    deps.repository.inventory.addLumberItem(action.item)
                    val msg =
                        resolveWorkshopText(
                            deps.appContext,
                            R.string.msg_added_lumber,
                            "Added ${action.item.label} to lumber tally",
                            action.item.label,
                        )
                    postMessage(msg)
                }
            is WorkshopAction.DeleteLumberItem ->
                viewModelScope.launch { deps.repository.inventory.deleteLumberItem(action.itemId) }
            else -> Unit
        }
    }

    private fun createNewProject(action: WorkshopAction.CreateProject) {
        viewModelScope.launch {
            val prefs = uiState.value.preferences
            val fallbackTitle =
                resolveWorkshopText(deps.appContext, R.string.msg_untitled_project, "Untitled Cut Project")
            val cleanName = action.name.trim().ifBlank { fallbackTitle }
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
                    statusMessage =
                    resolveWorkshopText(
                        deps.appContext,
                        R.string.msg_created_project,
                        "Created project \"$cleanName\"",
                        cleanName,
                    ),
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
                        if (action.tier == AppTier.PRO) {
                            resolveWorkshopText(
                                deps.appContext,
                                R.string.msg_pro_active,
                                "KerfCraft Pro Workshop active",
                            )
                        } else {
                            resolveWorkshopText(deps.appContext, R.string.msg_switched_free, "Switched to Free plan")
                        },
                    )
                }
            WorkshopAction.RestorePurchases ->
                viewModelScope.launch {
                    deps.entitlementRepository.refreshEntitlements()
                    val currentTier = deps.entitlementRepository.tier.value
                    val msg =
                        when {
                            currentTier == AppTier.PRO ->
                                resolveWorkshopText(
                                    deps.appContext,
                                    R.string.msg_plan_restored,
                                    "Pro Workshop plan restored.",
                                )
                            !deps.accountAuthRepository.supportsCloudAuth ->
                                resolveWorkshopText(
                                    deps.appContext,
                                    R.string.msg_offline_free_active,
                                    "Offline Free plan active.",
                                )
                            else ->
                                resolveWorkshopText(
                                    deps.appContext,
                                    R.string.msg_no_active_purchase,
                                    "No active purchase found — currently on Free plan.",
                                )
                        }
                    postMessage(msg)
                }
            else -> Unit
        }
    }

    private fun runAiAdvisor() {
        val state = uiState.value
        val project = state.activeProject
        val plan = state.plan
        if (!state.isPro) {
            postMessage(
                resolveWorkshopText(
                    deps.appContext,
                    R.string.msg_upgrade_for_advisor,
                    "Upgrade to Pro Workshop to run the AI Shop Advisor",
                ),
            )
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

private fun resolveWorkshopText(context: Context?, @StringRes resId: Int, fallback: String, vararg args: Any): String {
    val ctx = context ?: return fallback
    return AppLocaleManager.wrapContext(ctx).getString(resId, *args)
}
