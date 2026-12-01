package io.appfactory.kerfcraft.ui

import android.app.Activity
import android.content.Context
import androidx.glance.appwidget.updateAll
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import io.appfactory.kerfcraft.AppContainer
import io.appfactory.kerfcraft.data.export.CutListExporter
import io.appfactory.kerfcraft.data.preferences.ThemeMode
import io.appfactory.kerfcraft.data.preferences.WorkshopPreferences
import io.appfactory.kerfcraft.data.preferences.WorkshopPreferencesRepository
import io.appfactory.kerfcraft.data.repository.WorkshopRepository
import io.appfactory.kerfcraft.domain.engine.BoardFootEngine
import io.appfactory.kerfcraft.domain.engine.GuillotineCutOptimizer
import io.appfactory.kerfcraft.domain.model.AdvisorReport
import io.appfactory.kerfcraft.domain.model.CutPart
import io.appfactory.kerfcraft.domain.model.CutProject
import io.appfactory.kerfcraft.domain.model.GrainDirection
import io.appfactory.kerfcraft.domain.model.LumberLineItem
import io.appfactory.kerfcraft.domain.model.OffcutItem
import io.appfactory.kerfcraft.domain.model.OffcutRect
import io.appfactory.kerfcraft.domain.model.PlacedPart
import io.appfactory.kerfcraft.domain.model.StockSheetPreset
import io.appfactory.kerfcraft.domain.model.UnitSystem
import io.appfactory.kerfcraft.platform.AccountAuthRepository
import io.appfactory.kerfcraft.platform.ActiveCutListWidget
import io.appfactory.kerfcraft.platform.AiAdvisorRepository
import io.appfactory.kerfcraft.platform.AppTier
import io.appfactory.kerfcraft.platform.EntitlementRepository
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

@OptIn(ExperimentalCoroutinesApi::class)
class WorkshopViewModel(
    private val repository: WorkshopRepository,
    private val preferencesRepository: WorkshopPreferencesRepository,
    private val entitlementRepository: EntitlementRepository,
    private val accountAuthRepository: AccountAuthRepository,
    private val aiAdvisorRepository: AiAdvisorRepository,
    private val optimizer: GuillotineCutOptimizer,
    private val exporter: CutListExporter,
    private val appContext: Context? = null,
) : ViewModel() {
    private val overrides = MutableStateFlow(LocalUiOverrides())

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            refreshWidgetSafe()
        }
    }

    private val projectsFlow = repository.observeProjects()
    private val offcutsFlow = repository.observeOffcuts()
    private val lumberFlow = repository.observeLumberItems()
    private val prefsFlow = preferencesRepository.preferences

    private val activeProjectFlow =
        combine(projectsFlow, prefsFlow) { projects, prefs ->
            projects.firstOrNull { it.id == prefs.activeProjectId } ?: projects.firstOrNull()
        }

    private val activePartsFlow =
        activeProjectFlow.flatMapLatest { project ->
            if (project == null) flowOf(emptyList()) else repository.observeParts(project.id)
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
            entitlementRepository.tier,
            entitlementRepository.source,
            combine(accountAuthRepository.accountState, overrides) { acc, ov -> acc to ov },
        ) { core, prefs, tier, source, (account, ov) ->
            val effectiveUseOffcuts = tier == AppTier.PRO && prefs.useOffcutsFirst
            val plan =
                core.activeProject?.let { project ->
                    optimizer.optimize(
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
                isFirebaseConfigured = accountAuthRepository.isFirebaseConfigured,
                advisorReport = if (tier == AppTier.PRO) ov.advisorReport else null,
                isAnalyzingAdvisor = ov.isAnalyzingAdvisor,
                statusMessage = ov.statusMessage,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = WorkshopUiState(),
        )

    private data class CoreSnapshot(
        val projects: List<CutProject>,
        val activeProject: CutProject?,
        val parts: List<CutPart>,
        val offcuts: List<OffcutItem>,
        val lumber: List<LumberLineItem>,
    )

    fun selectProject(projectId: Long) {
        viewModelScope.launch {
            preferencesRepository.setActiveProjectId(projectId)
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
    }

    fun createProject(name: String, preset: StockSheetPreset) {
        val prefs = uiState.value.preferences
        viewModelScope.launch {
            val newId =
                repository.createProject(
                    CutProject(
                        name = name.trim().ifBlank { "Untitled Cut Project" },
                        materialName = preset.name,
                        stockLengthMm = preset.lengthMm,
                        stockWidthMm = preset.widthMm,
                        sheetCost = preset.costPerSheet,
                        kerfMm = prefs.defaultKerfMm,
                        edgeTrimMm = prefs.defaultEdgeTrimMm,
                    ),
                )
            preferencesRepository.setActiveProjectId(newId)
            overrides.update {
                it.copy(
                    selectedSheetIndex = 0,
                    selectedPlacedPart = null,
                    completedCutStepIds = emptySet(),
                    advisorReport = null,
                    statusMessage = "Created project \"$name\"",
                )
            }
            refreshWidgetSafe()
        }
    }

    fun applyStockPreset(preset: StockSheetPreset) {
        val project = uiState.value.activeProject ?: return
        viewModelScope.launch {
            repository.updateProject(
                project.copy(
                    materialName = preset.name,
                    stockLengthMm = preset.lengthMm,
                    stockWidthMm = preset.widthMm,
                    sheetCost = preset.costPerSheet,
                ),
            )
            overrides.update { it.copy(selectedSheetIndex = 0, selectedPlacedPart = null, advisorReport = null) }
            refreshWidgetSafe()
        }
    }

    fun updateProjectCosts(sheetCost: Double, hardwareCost: Double, edgeBandingCostPerMeter: Double) {
        val project = uiState.value.activeProject ?: return
        viewModelScope.launch {
            repository.updateProject(
                project.copy(
                    sheetCost = sheetCost.coerceAtLeast(0.0),
                    hardwareCost = hardwareCost.coerceAtLeast(0.0),
                    edgeBandingCostPerMeter = edgeBandingCostPerMeter.coerceAtLeast(0.0),
                ),
            )
            postMessage("Updated material & hardware pricing")
        }
    }

    fun savePart(part: CutPart) {
        val projectId = uiState.value.activeProject?.id ?: return
        viewModelScope.launch {
            repository.savePart(part.copy(projectId = projectId))
            overrides.update { it.copy(selectedPlacedPart = null, advisorReport = null) }
            refreshWidgetSafe()
        }
    }

    fun deletePart(partId: Long) {
        viewModelScope.launch {
            repository.deletePart(partId)
            overrides.update { it.copy(selectedPlacedPart = null, advisorReport = null) }
            refreshWidgetSafe()
        }
    }

    fun selectSheet(index: Int) {
        overrides.update { it.copy(selectedSheetIndex = index.coerceAtLeast(0), selectedPlacedPart = null) }
    }

    fun selectPlacedPart(part: PlacedPart?) {
        overrides.update { it.copy(selectedPlacedPart = part) }
    }

    fun toggleCutStepCompleted(stepId: String) {
        overrides.update { current ->
            val updated =
                if (stepId in current.completedCutStepIds) {
                    current.completedCutStepIds - stepId
                } else {
                    current.completedCutStepIds + stepId
                }
            current.copy(completedCutStepIds = updated)
        }
    }

    fun addOffcut(offcut: OffcutItem) {
        viewModelScope.launch {
            repository.addOffcut(offcut)
            postMessage("Saved offcut \"${offcut.label}\"")
        }
    }

    fun saveReusableDropAsOffcut(rect: OffcutRect, sheetIndex: Int) {
        val project = uiState.value.activeProject ?: return
        viewModelScope.launch {
            repository.addOffcut(
                OffcutItem(
                    label = "${project.name.take(12)} S$sheetIndex Drop",
                    materialName = project.materialName,
                    lengthMm = rect.lengthMm,
                    widthMm = rect.widthMm,
                    thicknessMm = 18.0,
                    quantity = 1,
                    estimatedValue = (rect.areaMm2 / (project.stockLengthMm * project.stockWidthMm)) * project.sheetCost,
                ),
            )
            postMessage("Banked drop panel to Shop Offcuts")
        }
    }

    fun deleteOffcut(offcutId: Long) {
        viewModelScope.launch { repository.deleteOffcut(offcutId) }
    }

    fun addLumberItem(item: LumberLineItem) {
        viewModelScope.launch {
            repository.addLumberItem(item)
            postMessage("Added ${item.label} to lumber tally")
        }
    }

    fun deleteLumberItem(itemId: Long) {
        viewModelScope.launch { repository.deleteLumberItem(itemId) }
    }

    fun setUnitSystem(unitSystem: UnitSystem) {
        viewModelScope.launch { preferencesRepository.setUnitSystem(unitSystem) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferencesRepository.setThemeMode(mode) }
    }

    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setDynamicColor(enabled) }
    }

    fun setDefaultKerfMm(kerfMm: Double) {
        viewModelScope.launch {
            preferencesRepository.setDefaultKerfMm(kerfMm)
            uiState.value.activeProject?.let { project ->
                repository.updateProject(project.copy(kerfMm = kerfMm))
            }
            overrides.update { it.copy(advisorReport = null) }
            refreshWidgetSafe()
        }
    }

    fun setDefaultEdgeTrimMm(trimMm: Double) {
        viewModelScope.launch {
            preferencesRepository.setDefaultEdgeTrimMm(trimMm)
            uiState.value.activeProject?.let { project ->
                repository.updateProject(project.copy(edgeTrimMm = trimMm))
            }
            overrides.update { it.copy(advisorReport = null) }
            refreshWidgetSafe()
        }
    }

    fun setDefaultGrainLock(grain: GrainDirection) {
        viewModelScope.launch { preferencesRepository.setDefaultGrainLock(grain) }
    }

    fun setUseOffcutsFirst(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setUseOffcutsFirst(enabled)
            overrides.update { it.copy(selectedSheetIndex = 0, advisorReport = null) }
        }
    }

    fun dismissOnboarding() {
        viewModelScope.launch { preferencesRepository.dismissOnboarding() }
    }

    fun setPreviewTier(tier: AppTier) {
        viewModelScope.launch {
            entitlementRepository.setPreviewTier(tier)
            if (tier == AppTier.FREE) {
                overrides.update { it.copy(advisorReport = null, selectedSheetIndex = 0) }
            }
            postMessage(if (tier == AppTier.PRO) "Pro Preview unlocked" else "Switched to Free tier")
        }
    }

    fun runAiAdvisor() {
        val state = uiState.value
        if (!state.isPro) {
            postMessage("Enable Pro Preview in Settings to run the AI Shop Advisor")
            return
        }
        val project = state.activeProject ?: return
        val plan = state.plan ?: return
        viewModelScope.launch {
            overrides.update { it.copy(isAnalyzingAdvisor = true) }
            val report =
                aiAdvisorRepository.analyzeCutPlan(
                    project = project,
                    parts = state.parts,
                    plan = plan,
                    offcuts = state.offcuts,
                    unitSystem = state.preferences.unitSystem,
                )
            overrides.update { it.copy(isAnalyzingAdvisor = false, advisorReport = report) }
        }
    }

    fun exportCutListText(context: Context) {
        val state = uiState.value
        val project = state.activeProject ?: return
        val plan = state.plan ?: return
        viewModelScope.launch {
            runCatching {
                val file = exporter.exportTextFile(context, project, state.parts, plan, state.preferences.unitSystem)
                exporter.shareFile(context, file, "text/plain", "Share Cut List (TXT)")
                postMessage("Exported ${file.name}")
            }.onFailure { postMessage("Export failed: ${it.message}") }
        }
    }

    fun exportCutListCsv(context: Context) {
        val state = uiState.value
        val project = state.activeProject ?: return
        viewModelScope.launch {
            runCatching {
                val file = exporter.exportCsvFile(context, project, state.parts, state.preferences.unitSystem)
                exporter.shareFile(context, file, "text/csv", "Share Cut List (CSV)")
                postMessage("Exported ${file.name}")
            }.onFailure { postMessage("CSV export failed: ${it.message}") }
        }
    }

    fun exportBlueprintPdf(context: Context) {
        val state = uiState.value
        if (!state.isPro) {
            postMessage("Blueprint PDF export is a Pro feature — toggle Pro Preview in Settings")
            return
        }
        val project = state.activeProject ?: return
        val plan = state.plan ?: return
        viewModelScope.launch {
            runCatching {
                val file = exporter.exportBlueprintPdf(context, project, plan, state.preferences.unitSystem)
                exporter.shareFile(context, file, "application/pdf", "Share Shop Blueprint PDF")
                postMessage("Exported ${file.name}")
            }.onFailure { postMessage("PDF export failed: ${it.message}") }
        }
    }

    fun exportSheetPng(context: Context) {
        val state = uiState.value
        if (!state.isPro) {
            postMessage("High-Res PNG export is a Pro feature — toggle Pro Preview in Settings")
            return
        }
        val project = state.activeProject ?: return
        val sheet = state.plan?.sheets?.getOrNull(state.selectedSheetIndex) ?: return
        viewModelScope.launch {
            runCatching {
                val file = exporter.exportCutMapPng(context, project, sheet, state.preferences.unitSystem)
                exporter.shareFile(context, file, "image/png", "Share Sheet Cut-Map PNG")
                postMessage("Exported ${file.name}")
            }.onFailure { postMessage("PNG export failed: ${it.message}") }
        }
    }

    fun signIn(activity: Activity?) {
        viewModelScope.launch {
            accountAuthRepository
                .signIn(activity)
                .onSuccess { postMessage("Signed in as ${it.displayName}") }
                .onFailure { postMessage("Sign-in cancelled or unavailable") }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            accountAuthRepository.signOut()
            postMessage("Signed out")
        }
    }

    fun clearStatusMessage() {
        overrides.update { it.copy(statusMessage = null) }
    }

    private fun postMessage(message: String) {
        overrides.update { it.copy(statusMessage = message) }
    }

    private suspend fun refreshWidgetSafe() {
        val ctx = appContext ?: return
        runCatching { ActiveCutListWidget().updateAll(ctx) }
    }

    companion object {
        fun factory(container: AppContainer, appContext: Context): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    WorkshopViewModel(
                        repository = container.repository,
                        preferencesRepository = container.preferencesRepository,
                        entitlementRepository = container.entitlementRepository,
                        accountAuthRepository = container.accountAuthRepository,
                        aiAdvisorRepository = container.aiAdvisorRepository,
                        optimizer = container.optimizer,
                        exporter = container.exporter,
                        appContext = appContext.applicationContext,
                    ) as T
            }
    }
}
