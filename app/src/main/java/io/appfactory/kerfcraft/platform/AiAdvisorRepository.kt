package io.appfactory.kerfcraft.platform

import io.appfactory.kerfcraft.domain.model.AdvisorReport
import io.appfactory.kerfcraft.domain.model.CutPart
import io.appfactory.kerfcraft.domain.model.CutPlanResult
import io.appfactory.kerfcraft.domain.model.CutProject
import io.appfactory.kerfcraft.domain.model.OffcutItem
import io.appfactory.kerfcraft.domain.model.UnitSystem

/**
 * Dual-flavor Pro AI Shop Cut & Joinery Advisor contract.
 * - `src/foss/`: 100% offline rule-based Smart Heuristic Engine (zero Firebase/GMS imports).
 * - `src/play/`: Firebase AI Logic (Gemini) with automatic local heuristic preview fallback
 *   when `google-services.json` is not yet provisioned or the device is offline.
 */
interface AiAdvisorRepository {
    val supportsCloudAi: Boolean

    suspend fun analyzeCutPlan(
        project: CutProject,
        parts: List<CutPart>,
        plan: CutPlanResult,
        offcuts: List<OffcutItem>,
        unitSystem: UnitSystem,
    ): AdvisorReport
}
