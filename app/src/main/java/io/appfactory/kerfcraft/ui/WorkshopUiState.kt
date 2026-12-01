package io.appfactory.kerfcraft.ui

import android.app.Activity
import android.content.Context
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.DashboardCustomize
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Straighten
import androidx.compose.ui.graphics.vector.ImageVector
import io.appfactory.kerfcraft.data.export.CutListExporter
import io.appfactory.kerfcraft.data.preferences.ThemeMode
import io.appfactory.kerfcraft.data.preferences.WorkshopPreferences
import io.appfactory.kerfcraft.data.preferences.WorkshopPreferencesRepository
import io.appfactory.kerfcraft.data.repository.WorkshopRepository
import io.appfactory.kerfcraft.domain.engine.BoardFootEngine
import io.appfactory.kerfcraft.domain.engine.BoardFootSummary
import io.appfactory.kerfcraft.domain.engine.GuillotineCutOptimizer
import io.appfactory.kerfcraft.domain.model.AdvisorReport
import io.appfactory.kerfcraft.domain.model.CutPart
import io.appfactory.kerfcraft.domain.model.CutPlanResult
import io.appfactory.kerfcraft.domain.model.CutProject
import io.appfactory.kerfcraft.domain.model.GrainDirection
import io.appfactory.kerfcraft.domain.model.LumberLineItem
import io.appfactory.kerfcraft.domain.model.OffcutItem
import io.appfactory.kerfcraft.domain.model.OffcutRect
import io.appfactory.kerfcraft.domain.model.PlacedPart
import io.appfactory.kerfcraft.domain.model.StockSheetPreset
import io.appfactory.kerfcraft.domain.model.UnitSystem
import io.appfactory.kerfcraft.platform.AccountAuthRepository
import io.appfactory.kerfcraft.platform.AccountState
import io.appfactory.kerfcraft.platform.AiAdvisorRepository
import io.appfactory.kerfcraft.platform.AppTier
import io.appfactory.kerfcraft.platform.EntitlementRepository
import io.appfactory.kerfcraft.platform.EntitlementSource

enum class KerfDestination(
    val label: String,
    val icon: ImageVector,
    val testTag: String,
) {
    CUT_MAP("Cut-Map", Icons.Outlined.DashboardCustomize, "nav_cutmap"),
    LUMBER("Lumber", Icons.Outlined.Straighten, "nav_lumber"),
    SHOP("Shop", Icons.Outlined.Build, "nav_shop"),
    SETTINGS("Settings", Icons.Outlined.Settings, "nav_settings"),
}

enum class LumberSubTab(
    val label: String,
) {
    BOARD_FOOT("Board-Foot"),
    FRACTIONS("1/16\" ↔ mm"),
}

enum class ShopSubTab(
    val label: String,
) {
    SEQUENCE("Cut Steps"),
    OFFCUTS("Offcuts & Cost"),
    ADVISOR("AI Advisor"),
}

data class WorkshopViewModelDeps(
    val repository: WorkshopRepository,
    val preferencesRepository: WorkshopPreferencesRepository,
    val entitlementRepository: EntitlementRepository,
    val accountAuthRepository: AccountAuthRepository,
    val aiAdvisorRepository: AiAdvisorRepository,
    val optimizer: GuillotineCutOptimizer = GuillotineCutOptimizer(),
    val exporter: CutListExporter = CutListExporter(),
    val appContext: Context? = null,
)

sealed interface WorkshopAction {
    data class SelectProject(
        val projectId: Long,
    ) : WorkshopAction

    data class CreateProject(
        val name: String,
        val preset: StockSheetPreset,
    ) : WorkshopAction

    data class ApplyStockPreset(
        val preset: StockSheetPreset,
    ) : WorkshopAction

    data class SavePart(
        val part: CutPart,
    ) : WorkshopAction

    data class DeletePart(
        val partId: Long,
    ) : WorkshopAction

    data class SelectSheet(
        val index: Int,
    ) : WorkshopAction

    data class SelectPlacedPart(
        val part: PlacedPart?,
    ) : WorkshopAction

    data class ToggleCutStep(
        val stepId: String,
    ) : WorkshopAction

    data class AddOffcut(
        val offcut: OffcutItem,
    ) : WorkshopAction

    data class SaveReusableDrop(
        val rect: OffcutRect,
        val sheetIndex: Int,
    ) : WorkshopAction

    data class DeleteOffcut(
        val offcutId: Long,
    ) : WorkshopAction

    data class AddLumberItem(
        val item: LumberLineItem,
    ) : WorkshopAction

    data class DeleteLumberItem(
        val itemId: Long,
    ) : WorkshopAction

    data class SetUnitSystem(
        val unitSystem: UnitSystem,
    ) : WorkshopAction

    data class SetThemeMode(
        val mode: ThemeMode,
    ) : WorkshopAction

    data class SetDynamicColor(
        val enabled: Boolean,
    ) : WorkshopAction

    data class SetKerfMm(
        val kerfMm: Double,
    ) : WorkshopAction

    data class SetEdgeTrimMm(
        val trimMm: Double,
    ) : WorkshopAction

    data class SetDefaultGrain(
        val grain: GrainDirection,
    ) : WorkshopAction

    data class SetUseOffcutsFirst(
        val enabled: Boolean,
    ) : WorkshopAction

    data object DismissOnboarding : WorkshopAction

    data class SetPreviewTier(
        val tier: AppTier,
    ) : WorkshopAction

    data object RunAiAdvisor : WorkshopAction

    data class ExportText(
        val context: Context,
    ) : WorkshopAction

    data class ExportCsv(
        val context: Context,
    ) : WorkshopAction

    data class ExportPdf(
        val context: Context,
    ) : WorkshopAction

    data class ExportPng(
        val context: Context,
    ) : WorkshopAction

    data class SignIn(
        val activity: Activity?,
    ) : WorkshopAction

    data object SignOut : WorkshopAction

    data object ClearStatusMessage : WorkshopAction
}

data class WorkshopUiState(
    val isLoading: Boolean = true,
    val projects: List<CutProject> = emptyList(),
    val activeProject: CutProject? = null,
    val parts: List<CutPart> = emptyList(),
    val plan: CutPlanResult? = null,
    val selectedSheetIndex: Int = 0,
    val selectedPlacedPart: PlacedPart? = null,
    val offcuts: List<OffcutItem> = emptyList(),
    val lumberItems: List<LumberLineItem> = emptyList(),
    val lumberTotals: BoardFootSummary = BoardFootEngine.calculateTotals(emptyList()),
    val completedCutStepIds: Set<String> = emptySet(),
    val preferences: WorkshopPreferences = WorkshopPreferences(),
    val tier: AppTier = AppTier.FREE,
    val entitlementSource: EntitlementSource = EntitlementSource.DEFAULT_FREE,
    val accountState: AccountState = AccountState.SignedOut,
    val isFirebaseConfigured: Boolean = false,
    val advisorReport: AdvisorReport? = null,
    val isAnalyzingAdvisor: Boolean = false,
    val statusMessage: String? = null,
) {
    val isPro: Boolean get() = tier == AppTier.PRO
}
