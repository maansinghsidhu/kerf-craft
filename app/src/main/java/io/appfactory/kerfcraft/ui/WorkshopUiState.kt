package io.appfactory.kerfcraft.ui

import io.appfactory.kerfcraft.data.preferences.WorkshopPreferences
import io.appfactory.kerfcraft.domain.engine.BoardFootEngine
import io.appfactory.kerfcraft.domain.engine.BoardFootSummary
import io.appfactory.kerfcraft.domain.model.AdvisorReport
import io.appfactory.kerfcraft.domain.model.CutPart
import io.appfactory.kerfcraft.domain.model.CutPlanResult
import io.appfactory.kerfcraft.domain.model.CutProject
import io.appfactory.kerfcraft.domain.model.LumberLineItem
import io.appfactory.kerfcraft.domain.model.OffcutItem
import io.appfactory.kerfcraft.domain.model.PlacedPart
import io.appfactory.kerfcraft.platform.AccountState
import io.appfactory.kerfcraft.platform.AppTier
import io.appfactory.kerfcraft.platform.EntitlementSource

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
