package io.appfactory.kerfcraft.ui

import android.content.Context
import androidx.annotation.StringRes
import androidx.glance.appwidget.updateAll
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.appfactory.kerfcraft.AppContainer
import io.appfactory.kerfcraft.R
import io.appfactory.kerfcraft.data.preferences.WorkshopPreferences
import io.appfactory.kerfcraft.data.repository.getActiveProject
import io.appfactory.kerfcraft.domain.engine.BoardFootEngine
import io.appfactory.kerfcraft.domain.model.AdvisorReport
import io.appfactory.kerfcraft.domain.model.CutPart
import io.appfactory.kerfcraft.domain.model.CutPlanResult
import io.appfactory.kerfcraft.domain.model.CutProject
import io.appfactory.kerfcraft.domain.model.LumberLineItem
import io.appfactory.kerfcraft.domain.model.OffcutItem
import io.appfactory.kerfcraft.domain.model.PlacedPart
import io.appfactory.kerfcraft.platform.AccountState
import io.appfactory.kerfcraft.platform.ActiveCutListWidget
import io.appfactory.kerfcraft.platform.AppLocaleManager
import io.appfactory.kerfcraft.platform.AppTier
import io.appfactory.kerfcraft.platform.BillingCatalogState
import io.appfactory.kerfcraft.platform.BillingPlanOption
import io.appfactory.kerfcraft.platform.CloudSyncState
import io.appfactory.kerfcraft.platform.DeleteAccountResult
import io.appfactory.kerfcraft.platform.EntitlementSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

private const val KEY_SELECTED_SHEET_INDEX = "selected_sheet_index"
private const val KEY_COMPLETED_CUT_STEP_IDS = "completed_cut_step_ids"
private const val KEY_EDITING_PART_ID = "editing_part_id"
private const val KEY_AUTH_SUCCESS_TICK = "auth_success_tick"
private const val KEY_PENDING_REAUTH_EMAIL = "pending_reauth_email"
private const val KEY_PENDING_REAUTH_NEEDS_PWD = "pending_reauth_needs_pwd"

internal data class LocalUiOverrides(
    val selectedSheetIndex: Int = 0,
    val selectedPlacedPart: PlacedPart? = null,
    val editingPartId: Long? = null,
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

private data class PlanInputs(
    val activeProject: CutProject?,
    val parts: List<CutPart>,
    val offcuts: List<OffcutItem>,
    val useOffcutsFirst: Boolean,
)

private data class PlannedCoreSnapshot(val core: CoreSnapshot, val plan: CutPlanResult?)

private data class SettingsTierSnapshot(
    val prefs: WorkshopPreferences,
    val tier: AppTier,
    val source: EntitlementSource,
    val selectedPlan: BillingPlanOption,
    val billingCatalog: BillingCatalogState,
)

private data class AccountSnapshot(
    val account: AccountState,
    val sync: CloudSyncState,
    val overrides: LocalUiOverrides,
    val isLoading: Boolean = false,
)

private class CutPlanDispatchContext(
    val deps: WorkshopViewModelDeps,
    val stateProvider: () -> WorkshopUiState,
    val projectMutationMutex: Mutex,
    val launchSafe: (suspend () -> Unit) -> Unit,
    val updateOverrides: ((LocalUiOverrides) -> LocalUiOverrides) -> Unit,
    val cancelAdvisor: () -> Unit,
)

@OptIn(ExperimentalCoroutinesApi::class)
class WorkshopViewModel(
    private val deps: WorkshopViewModelDeps,
    private val savedStateHandle: SavedStateHandle = SavedStateHandle(),
) : ViewModel() {
    private val projectMutationMutex = Mutex()
    private val seedingComplete = MutableStateFlow(false)
    private var advisorJob: Job? = null
    private val overrides =
        MutableStateFlow(
            LocalUiOverrides(
                selectedSheetIndex = (savedStateHandle.get<Any?>(KEY_SELECTED_SHEET_INDEX) as? Number)?.toInt() ?: 0,
                editingPartId = (savedStateHandle.get<Any?>(KEY_EDITING_PART_ID) as? Number)?.toLong(),
                authSuccessTick = (savedStateHandle.get<Any?>(KEY_AUTH_SUCCESS_TICK) as? Number)?.toInt() ?: 0,
                pendingReauthForDelete =
                savedStateHandle.get<String>(KEY_PENDING_REAUTH_EMAIL)?.let { email ->
                    DeleteAccountResult.RequiresRecentLogin(
                        requiresPassword = savedStateHandle.get<Boolean>(KEY_PENDING_REAUTH_NEEDS_PWD) == true,
                        email = email,
                    )
                },
                completedCutStepIds =
                savedStateHandle
                    .get<List<String>>(KEY_COMPLETED_CUT_STEP_IDS)
                    ?.toSet()
                    .orEmpty(),
            ),
        )

    private val exceptionHandler =
        CoroutineExceptionHandler { _, throwable ->
            if (throwable is CancellationException) throw throwable
            updateOverrides {
                it.copy(
                    isAnalyzingAdvisor = false,
                    isAuthBusy = false,
                    statusMessage =
                    throwable.message
                        ?: resolveWorkshopText(
                            deps.appContext,
                            R.string.msg_file_action_failed,
                            "Workshop operation failed.",
                        ),
                )
            }
        }

    private val accountExportHandler =
        WorkshopAccountExportHandler(
            deps = deps,
            scope = viewModelScope,
            updateOverrides = ::updateOverrides,
            stateProvider = { uiState.value },
            refreshWidget = { refreshWorkshopWidget(deps.appContext) },
        )

    private val cutPlanContext =
        CutPlanDispatchContext(
            deps = deps,
            stateProvider = { uiState.value },
            projectMutationMutex = projectMutationMutex,
            launchSafe = ::launchSafe,
            updateOverrides = ::updateOverrides,
            cancelAdvisor = ::cancelAdvisorJob,
        )

    init {
        launchSafe {
            try {
                deps.repository.ensureSeeded()
                refreshWorkshopWidget(deps.appContext)
            } finally {
                seedingComplete.value = true
            }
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
        }.catch { err ->
            if (err is CancellationException) throw err
            postStreamError(err)
            emit(CoreSnapshot(emptyList(), null, emptyList(), emptyList(), emptyList()))
        }

    private val planFlow: Flow<CutPlanResult?> =
        combine(
            activeProjectFlow,
            activePartsFlow,
            offcutsFlow,
            prefsFlow.map { it.useOffcutsFirst }.distinctUntilChanged(),
            deps.entitlementRepository.tier,
        ) { project, parts, offcuts, useOffcutsPref, tier ->
            PlanInputs(
                activeProject = project,
                parts = parts,
                offcuts = offcuts,
                useOffcutsFirst = tier == AppTier.PRO && useOffcutsPref,
            )
        }.distinctUntilChanged()
            .mapLatest { inputs ->
                val ctx = currentCoroutineContext()
                inputs.activeProject?.let { project ->
                    runSuspendCatching {
                        deps.optimizer.optimize(
                            project = project,
                            parts = inputs.parts,
                            offcuts = inputs.offcuts,
                            useOffcutsFirst = inputs.useOffcutsFirst,
                            checkCancelled = { ctx.ensureActive() },
                        )
                    }.getOrElse { err ->
                        withContext(Dispatchers.Main.immediate) { postStreamError(err) }
                        null
                    }
                }
            }.flowOn(Dispatchers.Default)
            .catch { err ->
                if (err is CancellationException) throw err
                postStreamError(err)
                emit(null)
            }

    private val plannedCoreFlow = combine(coreDataFlow, planFlow, ::PlannedCoreSnapshot)

    private val settingsTierFlow =
        combine(
            prefsFlow,
            deps.entitlementRepository.tier,
            deps.entitlementRepository.source,
            deps.entitlementRepository.selectedPlan,
            deps.entitlementRepository.billingCatalog,
            ::SettingsTierSnapshot,
        )

    private val accountSnapshotFlow =
        combine(
            deps.accountAuthRepository.accountState,
            deps.accountAuthRepository.syncState,
            overrides,
            seedingComplete,
        ) { account, sync, ov, seeded -> AccountSnapshot(account, sync, ov, isLoading = !seeded) }

    val uiState: StateFlow<WorkshopUiState> =
        combine(
            plannedCoreFlow,
            settingsTierFlow,
            accountSnapshotFlow,
        ) { planned, settings, accSnap ->
            buildWorkshopUiState(planned, settings, accSnap, deps)
        }.catch { err ->
            if (err is CancellationException) throw err
            postStreamError(err)
            emit(WorkshopUiState(isLoading = false, statusMessage = err.message))
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue =
            WorkshopUiState(
                selectedSheetIndex = overrides.value.selectedSheetIndex,
                editingPartId = overrides.value.editingPartId,
                authSuccessTick = overrides.value.authSuccessTick,
                pendingReauthForDelete = overrides.value.pendingReauthForDelete,
            ),
        )

    private fun cancelAdvisorJob() {
        advisorJob?.cancel()
        advisorJob = null
    }

    private fun updateOverrides(transform: (LocalUiOverrides) -> LocalUiOverrides) {
        var updatedState: LocalUiOverrides? = null
        overrides.update { cur ->
            val next = transform(cur)
            updatedState = next
            next
        }
        updatedState?.let { next ->
            savedStateHandle[KEY_SELECTED_SHEET_INDEX] = next.selectedSheetIndex
            savedStateHandle[KEY_COMPLETED_CUT_STEP_IDS] = ArrayList(next.completedCutStepIds)
            savedStateHandle[KEY_EDITING_PART_ID] = next.editingPartId
            savedStateHandle[KEY_AUTH_SUCCESS_TICK] = next.authSuccessTick
            savedStateHandle[KEY_PENDING_REAUTH_EMAIL] = next.pendingReauthForDelete?.email
            savedStateHandle[KEY_PENDING_REAUTH_NEEDS_PWD] = next.pendingReauthForDelete?.requiresPassword
        }
    }

    private fun postStreamError(err: Throwable) {
        val fallback =
            resolveWorkshopText(deps.appContext, R.string.msg_file_action_failed, "Workshop operation failed.")
        updateOverrides { it.copy(statusMessage = err.message ?: fallback) }
    }

    private fun launchSafe(block: suspend () -> Unit) {
        viewModelScope.launch(exceptionHandler) {
            runSuspendCatching { block() }.onFailure { err ->
                updateOverrides {
                    it.copy(
                        isAnalyzingAdvisor = false,
                        statusMessage =
                        err.message
                            ?: resolveWorkshopText(
                                deps.appContext,
                                R.string.msg_file_action_failed,
                                "Workshop operation failed.",
                            ),
                    )
                }
            }
        }
    }

    fun onAction(action: WorkshopAction) {
        when (action) {
            is WorkshopAction.SelectProject,
            is WorkshopAction.CreateProject,
            is WorkshopAction.ApplyStockPreset,
            -> handleProjectAction(cutPlanContext, action)

            is WorkshopAction.SavePart,
            is WorkshopAction.DeletePart,
            is WorkshopAction.SetEditingPartId,
            is WorkshopAction.SelectSheet,
            is WorkshopAction.SelectPlacedPart,
            is WorkshopAction.ToggleCutStep,
            -> handlePartAndStepAction(cutPlanContext, action)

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
            is WorkshopAction.SelectBillingPlan,
            is WorkshopAction.PurchasePlan,
            WorkshopAction.RestorePurchases,
            -> handleAppSettingsAction(action)

            WorkshopAction.RunAiAdvisor -> runAiAdvisor()
            is WorkshopAction.ExportText,
            is WorkshopAction.ExportCsv,
            is WorkshopAction.ExportPdf,
            is WorkshopAction.ExportPng,
            is WorkshopAction.ExportBackupJson,
            is WorkshopAction.ImportBackupUri,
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

            WorkshopAction.ClearStatusMessage -> updateOverrides { it.copy(statusMessage = null) }
        }
    }

    private fun handleInventoryAction(action: WorkshopAction) {
        when (action) {
            is WorkshopAction.AddOffcut ->
                launchSafe {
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
                    launchSafe {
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
                launchSafe { deps.repository.inventory.deleteOffcut(action.offcutId) }
            is WorkshopAction.AddLumberItem ->
                launchSafe {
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
                launchSafe { deps.repository.inventory.deleteLumberItem(action.itemId) }
            else -> Unit
        }
    }

    private fun handleSawSettingsAction(action: WorkshopAction) {
        when (action) {
            is WorkshopAction.SetUnitSystem ->
                launchSafe { deps.preferencesRepository.setUnitSystem(action.unitSystem) }
            is WorkshopAction.SetKerfMm ->
                launchSafe {
                    cancelAdvisorJob()
                    projectMutationMutex.withLock {
                        deps.preferencesRepository.setDefaultKerfMm(action.kerfMm)
                        val activeId = deps.preferencesRepository.preferences.first().activeProjectId
                        deps.repository.getActiveProject(activeId)?.let {
                            deps.repository.updateProject(it.copy(kerfMm = action.kerfMm))
                        }
                    }
                    updateOverrides {
                        it.copy(selectedPlacedPart = null, advisorReport = null, isAnalyzingAdvisor = false)
                    }
                    refreshWorkshopWidget(deps.appContext)
                }
            is WorkshopAction.SetEdgeTrimMm ->
                launchSafe {
                    cancelAdvisorJob()
                    projectMutationMutex.withLock {
                        deps.preferencesRepository.setDefaultEdgeTrimMm(action.trimMm)
                        val activeId = deps.preferencesRepository.preferences.first().activeProjectId
                        deps.repository.getActiveProject(activeId)?.let {
                            deps.repository.updateProject(it.copy(edgeTrimMm = action.trimMm))
                        }
                    }
                    updateOverrides {
                        it.copy(selectedPlacedPart = null, advisorReport = null, isAnalyzingAdvisor = false)
                    }
                    refreshWorkshopWidget(deps.appContext)
                }
            is WorkshopAction.SetDefaultGrain ->
                launchSafe { deps.preferencesRepository.setDefaultGrainLock(action.grain) }
            is WorkshopAction.SetUseOffcutsFirst ->
                launchSafe {
                    cancelAdvisorJob()
                    deps.preferencesRepository.setUseOffcutsFirst(action.enabled)
                    updateOverrides {
                        it.copy(
                            selectedSheetIndex = 0,
                            selectedPlacedPart = null,
                            advisorReport = null,
                            isAnalyzingAdvisor = false,
                        )
                    }
                }
            else -> Unit
        }
    }

    private fun handleAppSettingsAction(action: WorkshopAction) {
        when (action) {
            is WorkshopAction.SetThemeMode ->
                launchSafe { deps.preferencesRepository.setThemeMode(action.mode) }
            is WorkshopAction.SetDynamicColor ->
                launchSafe { deps.preferencesRepository.setDynamicColor(action.enabled) }
            is WorkshopAction.SetHapticsEnabled ->
                launchSafe { deps.preferencesRepository.setHapticsEnabled(action.enabled) }
            WorkshopAction.DismissOnboarding ->
                launchSafe { deps.preferencesRepository.dismissOnboarding() }
            is WorkshopAction.SetPreviewTier,
            is WorkshopAction.SelectBillingPlan,
            is WorkshopAction.PurchasePlan,
            WorkshopAction.RestorePurchases,
            -> handleEntitlementAction(cutPlanContext, action, ::postMessage)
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
            cancelAdvisorJob()
            advisorJob =
                viewModelScope.launch(exceptionHandler) {
                    runSuspendCatching {
                        updateOverrides { it.copy(isAnalyzingAdvisor = true) }
                        val report =
                            deps.aiAdvisorRepository.analyzeCutPlan(
                                project = project,
                                parts = state.parts,
                                plan = plan,
                                offcuts = state.offcuts,
                                unitSystem = state.preferences.unitSystem,
                            )
                        updateOverrides {
                            it.copy(
                                isAnalyzingAdvisor = false,
                                advisorReport =
                                if (uiState.value.isPro && uiState.value.activeProject?.id == project.id) {
                                    report
                                } else {
                                    null
                                },
                            )
                        }
                    }.onFailure { err ->
                        updateOverrides {
                            it.copy(
                                isAnalyzingAdvisor = false,
                                statusMessage =
                                err.message
                                    ?: resolveWorkshopText(
                                        deps.appContext,
                                        R.string.msg_file_action_failed,
                                        "Workshop operation failed.",
                                    ),
                            )
                        }
                    }
                }
        }
    }

    private fun postMessage(message: String) {
        updateOverrides { it.copy(statusMessage = message) }
    }

    companion object {
        fun factory(container: AppContainer, appContext: Context): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                WorkshopViewModel(
                    deps =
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
                    savedStateHandle = createSavedStateHandle(),
                )
            }
        }
    }
}

private fun buildWorkshopUiState(
    planned: PlannedCoreSnapshot,
    settings: SettingsTierSnapshot,
    accSnap: AccountSnapshot,
    deps: WorkshopViewModelDeps,
): WorkshopUiState {
    val core = planned.core
    val plan = planned.plan
    val ov = accSnap.overrides
    val safeSheetIdx =
        if (plan == null || plan.sheets.isEmpty()) 0 else ov.selectedSheetIndex.coerceIn(0, plan.sheets.lastIndex)
    return WorkshopUiState(
        isLoading = accSnap.isLoading,
        projects = core.projects,
        activeProject = core.activeProject,
        parts = core.parts,
        plan = plan,
        selectedSheetIndex = safeSheetIdx,
        selectedPlacedPart = ov.selectedPlacedPart,
        editingPartId = ov.editingPartId,
        offcuts = core.offcuts,
        lumberItems = core.lumber,
        lumberTotals = BoardFootEngine.calculateTotals(core.lumber),
        completedCutStepIds = ov.completedCutStepIds,
        preferences = settings.prefs,
        tier = settings.tier,
        entitlementSource = settings.source,
        selectedBillingPlan = settings.selectedPlan,
        billingCatalog = settings.billingCatalog,
        isBillingLive = deps.entitlementRepository.isBillingLive,
        accountState = accSnap.account,
        syncState = accSnap.sync,
        isFirebaseConfigured = deps.accountAuthRepository.isFirebaseConfigured,
        supportsCloudAuth = deps.accountAuthRepository.supportsCloudAuth,
        isAuthBusy = ov.isAuthBusy,
        authError = ov.authError,
        authSuccessTick = ov.authSuccessTick,
        pendingReauthForDelete = ov.pendingReauthForDelete,
        advisorReport = if (settings.tier == AppTier.PRO) ov.advisorReport else null,
        isAnalyzingAdvisor = settings.tier == AppTier.PRO && ov.isAnalyzingAdvisor,
        statusMessage = ov.statusMessage,
    )
}

private fun handleProjectAction(ctx: CutPlanDispatchContext, action: WorkshopAction) {
    when (action) {
        is WorkshopAction.SelectProject ->
            ctx.launchSafe {
                ctx.cancelAdvisor()
                ctx.deps.preferencesRepository.setActiveProjectId(action.projectId)
                ctx.updateOverrides {
                    it.copy(
                        selectedSheetIndex = 0,
                        selectedPlacedPart = null,
                        editingPartId = null,
                        completedCutStepIds = emptySet(),
                        advisorReport = null,
                        isAnalyzingAdvisor = false,
                    )
                }
                refreshWorkshopWidget(ctx.deps.appContext)
            }
        is WorkshopAction.CreateProject -> createNewWorkshopProject(ctx, action)
        is WorkshopAction.ApplyStockPreset ->
            ctx.launchSafe {
                ctx.cancelAdvisor()
                ctx.projectMutationMutex.withLock {
                    val activeId = ctx.deps.preferencesRepository.preferences.first().activeProjectId
                    val project = ctx.deps.repository.getActiveProject(activeId) ?: return@withLock
                    ctx.deps.repository.updateProject(
                        project.copy(
                            materialName = action.preset.name,
                            stockLengthMm = action.preset.lengthMm,
                            stockWidthMm = action.preset.widthMm,
                            sheetCost = action.preset.costPerSheet,
                        ),
                    )
                }
                ctx.updateOverrides {
                    it.copy(
                        selectedSheetIndex = 0,
                        selectedPlacedPart = null,
                        advisorReport = null,
                        isAnalyzingAdvisor = false,
                    )
                }
                refreshWorkshopWidget(ctx.deps.appContext)
            }
        else -> Unit
    }
}

private fun createNewWorkshopProject(ctx: CutPlanDispatchContext, action: WorkshopAction.CreateProject) {
    ctx.launchSafe {
        ctx.cancelAdvisor()
        val prefs = ctx.stateProvider().preferences
        val fallbackTitle =
            resolveWorkshopText(ctx.deps.appContext, R.string.msg_untitled_project, "Untitled Cut Project")
        val cleanName = action.name.trim().ifBlank { fallbackTitle }
        val newId =
            ctx.deps.repository.createProject(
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
        ctx.deps.preferencesRepository.setActiveProjectId(newId)
        ctx.updateOverrides {
            it.copy(
                selectedSheetIndex = 0,
                selectedPlacedPart = null,
                editingPartId = null,
                completedCutStepIds = emptySet(),
                advisorReport = null,
                isAnalyzingAdvisor = false,
                statusMessage =
                resolveWorkshopText(
                    ctx.deps.appContext,
                    R.string.msg_created_project,
                    "Created project \"$cleanName\"",
                    cleanName,
                ),
            )
        }
        refreshWorkshopWidget(ctx.deps.appContext)
    }
}

private fun handlePartAndStepAction(ctx: CutPlanDispatchContext, action: WorkshopAction) {
    when (action) {
        is WorkshopAction.SavePart ->
            ctx.stateProvider().activeProject?.id?.let { projectId ->
                ctx.launchSafe {
                    ctx.cancelAdvisor()
                    ctx.deps.repository.savePart(action.part.copy(projectId = projectId))
                    ctx.updateOverrides {
                        it.copy(
                            selectedPlacedPart = null,
                            editingPartId = null,
                            advisorReport = null,
                            isAnalyzingAdvisor = false,
                        )
                    }
                    refreshWorkshopWidget(ctx.deps.appContext)
                }
            }
        is WorkshopAction.DeletePart ->
            ctx.launchSafe {
                ctx.cancelAdvisor()
                ctx.deps.repository.deletePart(action.partId)
                ctx.updateOverrides {
                    it.copy(
                        selectedPlacedPart = null,
                        editingPartId = if (it.editingPartId == action.partId) null else it.editingPartId,
                        advisorReport = null,
                        isAnalyzingAdvisor = false,
                    )
                }
                refreshWorkshopWidget(ctx.deps.appContext)
            }
        is WorkshopAction.SetEditingPartId -> ctx.updateOverrides { it.copy(editingPartId = action.partId) }
        is WorkshopAction.SelectSheet ->
            ctx.updateOverrides {
                it.copy(selectedSheetIndex = action.index.coerceAtLeast(0), selectedPlacedPart = null)
            }
        is WorkshopAction.SelectPlacedPart -> ctx.updateOverrides { it.copy(selectedPlacedPart = action.part) }
        is WorkshopAction.ToggleCutStep ->
            ctx.updateOverrides { cur ->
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

private fun handleEntitlementAction(
    ctx: CutPlanDispatchContext,
    action: WorkshopAction,
    postMessage: (String) -> Unit,
) {
    when (action) {
        is WorkshopAction.SetPreviewTier ->
            ctx.launchSafe {
                if (action.tier == AppTier.FREE) {
                    ctx.cancelAdvisor()
                }
                ctx.deps.entitlementRepository.setPreviewTier(action.tier)
                if (action.tier == AppTier.FREE) {
                    ctx.updateOverrides {
                        it.copy(
                            advisorReport = null,
                            isAnalyzingAdvisor = false,
                            selectedSheetIndex = 0,
                            selectedPlacedPart = null,
                        )
                    }
                }
                val (resId, fallback) =
                    if (action.tier == AppTier.PRO) {
                        R.string.msg_pro_active to "KerfCraft Pro Workshop active"
                    } else {
                        R.string.msg_switched_free to "Switched to Free plan"
                    }
                postMessage(resolveWorkshopText(ctx.deps.appContext, resId, fallback))
            }
        is WorkshopAction.SelectBillingPlan ->
            ctx.launchSafe { ctx.deps.entitlementRepository.selectPlan(action.plan) }
        is WorkshopAction.PurchasePlan -> purchaseBillingPlan(ctx, action, postMessage)
        WorkshopAction.RestorePurchases -> restoreBillingPurchases(ctx, postMessage)
        else -> Unit
    }
}

private fun purchaseBillingPlan(
    ctx: CutPlanDispatchContext,
    action: WorkshopAction.PurchasePlan,
    postMessage: (String) -> Unit,
) {
    ctx.launchSafe {
        ctx.deps.entitlementRepository
            .purchaseOrPreviewUpgrade(action.plan, action.activity)
            .onSuccess { activatedTier ->
                if (activatedTier == AppTier.PRO) {
                    postMessage(
                        resolveWorkshopText(
                            ctx.deps.appContext,
                            R.string.sub_pro_unlocked,
                            "KerfCraft Pro Workshop is now active.",
                        ),
                    )
                }
            }.onFailure { err ->
                val fallback =
                    resolveWorkshopText(
                        ctx.deps.appContext,
                        R.string.msg_purchase_unavailable,
                        "Could not complete purchase.",
                    )
                postMessage(err.message ?: fallback)
            }
    }
}

private fun restoreBillingPurchases(ctx: CutPlanDispatchContext, postMessage: (String) -> Unit) {
    ctx.launchSafe {
        ctx.deps.entitlementRepository
            .restorePurchases()
            .onSuccess { currentTier -> postMessage(resolveRestoreMessage(ctx, currentTier)) }
            .onFailure { err ->
                val fallback =
                    resolveWorkshopText(
                        ctx.deps.appContext,
                        R.string.msg_no_active_purchase,
                        "No active purchase found — currently on Free plan.",
                    )
                postMessage(err.message ?: fallback)
            }
    }
}

private fun resolveRestoreMessage(ctx: CutPlanDispatchContext, currentTier: AppTier): String = when {
    currentTier == AppTier.PRO ->
        resolveWorkshopText(ctx.deps.appContext, R.string.msg_plan_restored, "Pro Workshop plan restored.")
    !ctx.deps.accountAuthRepository.supportsCloudAuth ->
        resolveWorkshopText(ctx.deps.appContext, R.string.msg_offline_free_active, "Offline Free plan active.")
    else ->
        resolveWorkshopText(
            ctx.deps.appContext,
            R.string.msg_no_active_purchase,
            "No active purchase found — currently on Free plan.",
        )
}

private suspend fun refreshWorkshopWidget(appContext: Context?) {
    val ctx = appContext ?: return
    runSuspendCatching { ActiveCutListWidget().updateAll(ctx) }
}

private fun resolveWorkshopText(context: Context?, @StringRes resId: Int, fallback: String, vararg args: Any): String {
    val ctx = context ?: return fallback
    return AppLocaleManager.wrapContext(ctx).getString(resId, *args)
}
