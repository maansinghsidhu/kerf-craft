package io.appfactory.kerfcraft.ui

import android.app.Activity
import android.content.Context
import android.net.Uri
import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.DashboardCustomize
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Straighten
import androidx.compose.ui.graphics.vector.ImageVector
import io.appfactory.kerfcraft.R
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
import io.appfactory.kerfcraft.platform.BillingCatalogState
import io.appfactory.kerfcraft.platform.BillingPlanOption
import io.appfactory.kerfcraft.platform.CloudSyncState
import io.appfactory.kerfcraft.platform.DeleteAccountResult
import io.appfactory.kerfcraft.platform.EntitlementRepository
import io.appfactory.kerfcraft.platform.EntitlementSource

enum class KerfDestination(val label: String, val icon: ImageVector, val testTag: String) {
    CUT_MAP("Cut-Map", Icons.Outlined.DashboardCustomize, "nav_cutmap"),
    LUMBER("Lumber", Icons.Outlined.Straighten, "nav_lumber"),
    SHOP("Shop", Icons.Outlined.Build, "nav_shop"),
    SETTINGS("Settings", Icons.Outlined.Settings, "nav_settings"),
    ;

    @get:StringRes
    val labelRes: Int
        get() = when (this) {
            CUT_MAP -> R.string.nav_cutmap
            LUMBER -> R.string.nav_lumber
            SHOP -> R.string.nav_shop
            SETTINGS -> R.string.nav_settings
        }
}

enum class WorkshopModalRoute {
    NONE,
    AUTH,
    SUBSCRIPTION,
}

enum class LegalDocumentType {
    PRIVACY,
    TERMS,
    LICENSES,
}

enum class LumberSubTab(val label: String) {
    BOARD_FOOT("Board-Foot"),
    FRACTIONS("1/16\" ↔ mm"),
    ;

    @get:StringRes
    val labelRes: Int
        get() = when (this) {
            BOARD_FOOT -> R.string.lumber_tab_board_foot
            FRACTIONS -> R.string.lumber_tab_fractions
        }
}

enum class ShopSubTab(val label: String) {
    SEQUENCE("Cut Steps"),
    OFFCUTS("Offcuts & Cost"),
    ADVISOR("AI Advisor"),
    ;

    @get:StringRes
    val labelRes: Int
        get() = when (this) {
            SEQUENCE -> R.string.shop_tab_sequence
            OFFCUTS -> R.string.shop_tab_offcuts
            ADVISOR -> R.string.shop_tab_advisor
        }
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
    data class SelectProject(val projectId: Long) : WorkshopAction

    data class CreateProject(val name: String, val preset: StockSheetPreset) : WorkshopAction

    data class ApplyStockPreset(val preset: StockSheetPreset) : WorkshopAction

    data class SavePart(val part: CutPart) : WorkshopAction

    data class DeletePart(val partId: Long) : WorkshopAction

    data class SetEditingPartId(val partId: Long?) : WorkshopAction

    data class SelectSheet(val index: Int) : WorkshopAction

    data class SelectPlacedPart(val part: PlacedPart?) : WorkshopAction

    data class ToggleCutStep(val stepId: String) : WorkshopAction

    data class AddOffcut(val offcut: OffcutItem) : WorkshopAction

    data class SaveReusableDrop(val rect: OffcutRect, val sheetIndex: Int) : WorkshopAction

    data class DeleteOffcut(val offcutId: Long) : WorkshopAction

    data class AddLumberItem(val item: LumberLineItem) : WorkshopAction

    data class DeleteLumberItem(val itemId: Long) : WorkshopAction

    data class SetUnitSystem(val unitSystem: UnitSystem) : WorkshopAction

    data class SetThemeMode(val mode: ThemeMode) : WorkshopAction

    data class SetDynamicColor(val enabled: Boolean) : WorkshopAction

    data class SetHapticsEnabled(val enabled: Boolean) : WorkshopAction

    data class SetKerfMm(val kerfMm: Double) : WorkshopAction

    data class SetEdgeTrimMm(val trimMm: Double) : WorkshopAction

    data class SetDefaultGrain(val grain: GrainDirection) : WorkshopAction

    data class SetUseOffcutsFirst(val enabled: Boolean) : WorkshopAction

    data object DismissOnboarding : WorkshopAction

    data class SetPreviewTier(val tier: AppTier) : WorkshopAction

    data class SelectBillingPlan(val plan: BillingPlanOption) : WorkshopAction

    data class PurchasePlan(val plan: BillingPlanOption, val activity: Activity?) : WorkshopAction

    data object RestorePurchases : WorkshopAction

    data object RunAiAdvisor : WorkshopAction

    data class ExportText(val context: Context) : WorkshopAction

    data class ExportCsv(val context: Context) : WorkshopAction

    data class ExportPdf(val context: Context) : WorkshopAction

    data class ExportPng(val context: Context) : WorkshopAction

    data class ExportBackupJson(val context: Context) : WorkshopAction

    data class ImportBackupUri(val uri: Uri) : WorkshopAction

    data class ClearExportCache(val context: Context) : WorkshopAction

    data class ShowMessage(val message: String) : WorkshopAction

    data class SignIn(val activity: Activity?) : WorkshopAction

    data class SignInWithEmail(val email: String, val password: String) : WorkshopAction

    data class SignUpWithEmail(val displayName: String, val email: String, val password: String) : WorkshopAction

    data class SendPasswordReset(val email: String) : WorkshopAction

    data object SyncNow : WorkshopAction

    data object RestoreFromCloud : WorkshopAction

    data class DeleteAccount(val reauthPassword: String? = null, val activity: Activity? = null) : WorkshopAction

    data object DismissReauthPrompt : WorkshopAction

    data object ClearAuthFeedback : WorkshopAction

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
    val editingPartId: Long? = null,
    val offcuts: List<OffcutItem> = emptyList(),
    val lumberItems: List<LumberLineItem> = emptyList(),
    val lumberTotals: BoardFootSummary = BoardFootEngine.calculateTotals(emptyList()),
    val completedCutStepIds: Set<String> = emptySet(),
    val preferences: WorkshopPreferences = WorkshopPreferences(),
    val tier: AppTier = AppTier.FREE,
    val entitlementSource: EntitlementSource = EntitlementSource.DEFAULT_FREE,
    val selectedBillingPlan: BillingPlanOption = BillingPlanOption.YEARLY,
    val billingCatalog: BillingCatalogState = BillingCatalogState(),
    val isBillingLive: Boolean = false,
    val accountState: AccountState = AccountState.SignedOut,
    val syncState: CloudSyncState = CloudSyncState(),
    val isFirebaseConfigured: Boolean = false,
    val supportsCloudAuth: Boolean = false,
    val isAuthBusy: Boolean = false,
    val authError: String? = null,
    val authSuccessTick: Int = 0,
    val pendingReauthForDelete: DeleteAccountResult.RequiresRecentLogin? = null,
    val advisorReport: AdvisorReport? = null,
    val isAnalyzingAdvisor: Boolean = false,
    val statusMessage: String? = null,
) {
    val isPro: Boolean get() = tier == AppTier.PRO
}
