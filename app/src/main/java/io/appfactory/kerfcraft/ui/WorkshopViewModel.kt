package io.appfactory.kerfcraft.ui

import android.content.Context
import androidx.glance.appwidget.updateAll
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import io.appfactory.kerfcraft.AppContainer
import io.appfactory.kerfcraft.domain.engine.BoardFootEngine
import io.appfactory.kerfcraft.domain.model.AdvisorReport
import io.appfactory.kerfcraft.domain.model.CutPart
import io.appfactory.kerfcraft.domain.model.CutProject
import io.appfactory.kerfcraft.domain.model.LumberLineItem
import io.appfactory.kerfcraft.domain.model.OffcutItem
import io.appfactory.kerfcraft.domain.model.PlacedPart
import io.appfactory.kerfcraft.platform.ActiveCutListWidget
import io.appfactory.kerfcraft.platform.AppTier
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
    val statusMessage: String? = null,
)

private data class CoreSnapshot(
    val projects: List<CutProject>,
    val activeProject: CutProject?,
    val parts: List<CutPart>,
    val offcuts: List<OffcutItem>,
    val lumber: List<LumberLineItem>,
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

    val uiState: StateFlow<WorkshopUiState> =
        combine(
            coreDataFlow,
            prefsFlow,
            deps.entitlementRepository.tier,
            deps.entitlementRepository.source,
            combine(deps.accountAuthRepository.accountState, overrides) { acc, ov -> acc to ov },
        ) { core, prefs, tier, source, (account, ov) ->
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
                if (plan == null || plan.sheets.isEmpty()) {
                    0
                } else {
                    ov.selectedSheetIndex.coerceIn(0, plan.sheets.lastIndex)
                }
            WorkshopUiState(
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
                accountState = account,
                isFirebaseConfigured = deps.accountAuthRepository.isFirebaseConfigured,
                advisorReport = if (tier == AppTier.PRO) ov.advisorReport else null,
                isAnalyzingAdvisor = tier == AppTier.PRO && ov.isAnalyzingAdvisor,
                statusMessage = ov.statusMessage,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = WorkshopUiState(),
        )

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
            WorkshopAction.DismissOnboarding,
            is WorkshopAction.SetPreviewTier,
            -> handleAppSettingsAction(action)

            WorkshopAction.RunAiAdvisor -> runAiAdvisor()
            is WorkshopAction.ExportText,
            is WorkshopAction.ExportCsv,
            is WorkshopAction.ExportPdf,
            is WorkshopAction.ExportPng,
            -> handleExportAction(action)

            is WorkshopAction.SignIn ->
                viewModelScope.launch {
                    deps.accountAuthRepository
                        .signIn(action.activity)
                        .onSuccess { postMessage("Signed in as ${it.displayName}") }
                        .onFailure { postMessage("Sign-in cancelled or unavailable") }
                }
            WorkshopAction.SignOut ->
                viewModelScope.launch {
                    deps.accountAuthRepository.signOut()
                    postMessage("Signed out")
                }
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
                viewModelScope.launch {
                    deps.repository.inventory.deleteOffcut(action.offcutId)
                }
            is WorkshopAction.AddLumberItem ->
                viewModelScope.launch {
                    deps.repository.inventory.addLumberItem(action.item)
                    postMessage("Added ${action.item.label} to lumber tally")
                }
            is WorkshopAction.DeleteLumberItem ->
                viewModelScope.launch {
                    deps.repository.inventory.deleteLumberItem(action.itemId)
                }
            else -> Unit
        }
    }

    private fun createNewProject(action: WorkshopAction.CreateProject) {
        viewModelScope.launch {
            val prefs = uiState.value.preferences
            val newId =
                deps.repository.createProject(
                    CutProject(
                        name = action.name.trim().ifBlank { "Untitled Cut Project" },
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
                    statusMessage = "Created project \"${action.name}\"",
                )
            }
            refreshWidgetSafe()
        }
    }

    private fun handleSawSettingsAction(action: WorkshopAction) {
        when (action) {
            is WorkshopAction.SetUnitSystem ->
                viewModelScope.launch {
                    deps.preferencesRepository.setUnitSystem(action.unitSystem)
                }
            is WorkshopAction.SetKerfMm ->
                viewModelScope.launch {
                    deps.preferencesRepository.setDefaultKerfMm(action.kerfMm)
                    uiState.value.activeProject?.let { deps.repository.updateProject(it.copy(kerfMm = action.kerfMm)) }
                    overrides.update { it.copy(advisorReport = null) }
                    refreshWidgetSafe()
                }
            is WorkshopAction.SetEdgeTrimMm ->
                viewModelScope.launch {
                    deps.preferencesRepository.setDefaultEdgeTrimMm(action.trimMm)
                    uiState.value.activeProject?.let {
                        deps.repository.updateProject(
                            it.copy(edgeTrimMm = action.trimMm),
                        )
                    }
                    overrides.update { it.copy(advisorReport = null) }
                    refreshWidgetSafe()
                }
            is WorkshopAction.SetDefaultGrain ->
                viewModelScope.launch {
                    deps.preferencesRepository.setDefaultGrainLock(action.grain)
                }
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
                viewModelScope.launch {
                    deps.preferencesRepository.setThemeMode(action.mode)
                }
            is WorkshopAction.SetDynamicColor ->
                viewModelScope.launch {
                    deps.preferencesRepository.setDynamicColor(action.enabled)
                }
            WorkshopAction.DismissOnboarding ->
                viewModelScope.launch {
                    deps.preferencesRepository.dismissOnboarding()
                }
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
                    postMessage(if (action.tier == AppTier.PRO) "Pro Preview unlocked" else "Switched to Free tier")
                }
            else -> Unit
        }
    }

    private fun runAiAdvisor() {
        val state = uiState.value
        val project = state.activeProject
        val plan = state.plan
        if (!state.isPro) {
            postMessage("Enable Pro Preview in Settings to run the AI Shop Advisor")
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
        val project = state.activeProject ?: return
        val plan = state.plan ?: return
        val unit = state.preferences.unitSystem
        viewModelScope.launch {
            runCatching {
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
                            postMessage("Blueprint PDF export is a Pro feature — toggle Pro Preview in Settings")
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
                            postMessage("High-Res PNG export is a Pro feature — toggle Pro Preview in Settings")
                        } else if (sheet != null) {
                            val file = deps.exporter.exportCutMapPng(action.context, project, sheet, unit)
                            deps.exporter.shareFile(action.context, file, "image/png", "Share Sheet PNG")
                            postMessage("Exported ${file.name}")
                        }
                    }
                    else -> Unit
                }
            }.onFailure { postMessage("Export failed: ${it.message}") }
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
