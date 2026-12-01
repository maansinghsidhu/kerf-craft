package io.appfactory.kerfcraft.platform

import android.content.Context
import io.appfactory.kerfcraft.domain.engine.HeuristicShopAdvisor
import io.appfactory.kerfcraft.domain.model.AdvisorReport
import io.appfactory.kerfcraft.domain.model.CutPart
import io.appfactory.kerfcraft.domain.model.CutPlanResult
import io.appfactory.kerfcraft.domain.model.CutProject
import io.appfactory.kerfcraft.domain.model.OffcutItem
import io.appfactory.kerfcraft.domain.model.UnitSystem

/**
 * FOSS-flavor AI Advisor: 100% offline deterministic Smart Heuristic Engine.
 * Zero Firebase, GMS, or network dependencies.
 */
class PlatformAiAdvisorRepository(
    @Suppress("UNUSED_PARAMETER") context: Context,
    private val heuristicAdvisor: HeuristicShopAdvisor = HeuristicShopAdvisor(),
) : AiAdvisorRepository {
    override val supportsCloudAi: Boolean = false

    override suspend fun analyzeCutPlan(
        project: CutProject,
        parts: List<CutPart>,
        plan: CutPlanResult,
        offcuts: List<OffcutItem>,
        unitSystem: UnitSystem,
    ): AdvisorReport =
        heuristicAdvisor.analyze(
            project = project,
            parts = parts,
            plan = plan,
            offcuts = offcuts,
            unitSystem = unitSystem,
            engineLabel = "Offline Smart Heuristic Engine (FOSS)",
        )
}
