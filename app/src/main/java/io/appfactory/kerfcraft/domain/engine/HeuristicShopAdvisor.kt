package io.appfactory.kerfcraft.domain.engine

import io.appfactory.kerfcraft.domain.model.AdvisorRecommendation
import io.appfactory.kerfcraft.domain.model.AdvisorReport
import io.appfactory.kerfcraft.domain.model.CutPart
import io.appfactory.kerfcraft.domain.model.CutPlanResult
import io.appfactory.kerfcraft.domain.model.CutProject
import io.appfactory.kerfcraft.domain.model.GrainDirection
import io.appfactory.kerfcraft.domain.model.OffcutItem
import io.appfactory.kerfcraft.domain.model.UnitSystem
import java.util.Locale

/**
 * 100% offline deterministic woodworking heuristic advisor.
 * Used directly in the `foss` flavor and as an automatic offline fallback in `play`
 * whenever Firebase AI Logic (Gemini) is unprovisioned or offline.
 */
class HeuristicShopAdvisor(
    private val optimizer: GuillotineCutOptimizer = GuillotineCutOptimizer(),
) {
    fun analyze(
        project: CutProject,
        parts: List<CutPart>,
        plan: CutPlanResult,
        offcuts: List<OffcutItem>,
        unitSystem: UnitSystem,
        engineLabel: String = "Offline Smart Heuristic Engine",
    ): AdvisorReport {
        val recommendations = mutableListOf<AdvisorRecommendation>()

        addUnplacedCheck(plan, project, unitSystem, recommendations)
        addGrainUnlockSimulation(project, parts, plan, recommendations)
        addThinKerfComparison(project, parts, plan, unitSystem, recommendations)
        addOffcutReuseCheck(project, parts, plan, offcuts, unitSystem, recommendations)
        addJoineryAndBandingTip(parts, plan, unitSystem, recommendations)

        val headline =
            when {
                plan.unplacedParts.isNotEmpty() ->
                    "${plan.unplacedParts.size} part(s) exceed stock dimensions — resize or switch sheet stock."
                plan.wastePercent <= 18.0 ->
                    String.format(
                        Locale.US,
                        "Strong %.1f%% yield across %d sheet(s) — layout is shop-ready.",
                        plan.yieldPercent,
                        plan.sheets.size,
                    )
                else ->
                    String.format(
                        Locale.US,
                        "%.1f%% waste across %d sheet(s) — %d actionable savings found.",
                        plan.wastePercent,
                        plan.sheets.size,
                        recommendations.size,
                    )
            }

        return AdvisorReport(
            engineLabel = engineLabel,
            isCloudAi = false,
            headline = headline,
            recommendations = recommendations,
        )
    }

    private fun addUnplacedCheck(
        plan: CutPlanResult,
        project: CutProject,
        unitSystem: UnitSystem,
        out: MutableList<AdvisorRecommendation>,
    ) {
        if (plan.unplacedParts.isEmpty()) return
        val first = plan.unplacedParts.first()
        val usableLen = (project.stockLengthMm - project.edgeTrimMm * 2.0).coerceAtLeast(0.0)
        val usableWid = (project.stockWidthMm - project.edgeTrimMm * 2.0).coerceAtLeast(0.0)
        out.add(
            AdvisorRecommendation(
                title = "Oversized Part Detected",
                category = "Fit Alert",
                impactSummary = "${plan.unplacedParts.size} unplaced",
                detail =
                "\"${first.label}\" (${DimensionFormatter.formatPair(first.lengthMm, first.widthMm, unitSystem)}) " +
                    "exceeds usable stock (${DimensionFormatter.formatPair(usableLen, usableWid, unitSystem)}). " +
                    "Reduce edge trim or split into scarf/biscuit-joined sections.",
            ),
        )
    }

    private fun addGrainUnlockSimulation(
        project: CutProject,
        parts: List<CutPart>,
        plan: CutPlanResult,
        out: MutableList<AdvisorRecommendation>,
    ) {
        val lockedParts = parts.filter { it.grainLock != GrainDirection.NONE }
        if (lockedParts.isEmpty()) return
        val unlockedParts = parts.map { it.copy(grainLock = GrainDirection.NONE) }
        val simulated = optimizer.optimize(project, unlockedParts)
        val sheetsSaved = plan.sheets.size - simulated.sheets.size
        val wasteDrop = plan.wastePercent - simulated.wastePercent

        if (sheetsSaved > 0 || wasteDrop >= 3.0) {
            out.add(
                AdvisorRecommendation(
                    title = "Relax Grain Lock on Hidden Parts",
                    category = "Yield Boost",
                    impactSummary =
                    if (sheetsSaved > 0) {
                        "Save $sheetsSaved sheet(s)"
                    } else {
                        String.format(Locale.US, "-%.1f%% waste", wasteDrop)
                    },
                    detail =
                    "Unlocking grain on concealed cleats, backs, or toe-kicks improves yield from " +
                        String.format(Locale.US, "%.1f%% to %.1f%%", plan.yieldPercent, simulated.yieldPercent) +
                        " without affecting show-face wood grain.",
                ),
            )
        }
    }

    private fun addThinKerfComparison(
        project: CutProject,
        parts: List<CutPart>,
        plan: CutPlanResult,
        unitSystem: UnitSystem,
        out: MutableList<AdvisorRecommendation>,
    ) {
        if (project.kerfMm <= 2.45) return
        val thinKerfProject = project.copy(kerfMm = 2.38125) // 3/32" thin-kerf blade
        val simulated = optimizer.optimize(thinKerfProject, parts)
        if (simulated.sheets.size < plan.sheets.size) {
            out.add(
                AdvisorRecommendation(
                    title = "Switch to 3/32\" Thin-Kerf Blade",
                    category = "Saw Setup",
                    impactSummary = "Save ${plan.sheets.size - simulated.sheets.size} sheet",
                    detail =
                    "Dropping kerf from ${DimensionFormatter.formatKerf(project.kerfMm, unitSystem)} to " +
                        "${DimensionFormatter.formatKerf(2.38125, unitSystem)} recovers enough clearance to " +
                        "eliminate a full stock sheet.",
                ),
            )
        }
    }

    private fun addOffcutReuseCheck(
        project: CutProject,
        parts: List<CutPart>,
        plan: CutPlanResult,
        offcuts: List<OffcutItem>,
        unitSystem: UnitSystem,
        out: MutableList<AdvisorRecommendation>,
    ) {
        if (offcuts.isNotEmpty()) {
            val withOffcuts = optimizer.optimize(project, parts, offcuts, useOffcutsFirst = true)
            val fullSheetsBefore = plan.sheets.count { !it.isOffcutStock }
            val fullSheetsAfter = withOffcuts.sheets.count { !it.isOffcutStock }
            if (fullSheetsAfter < fullSheetsBefore) {
                out.add(
                    AdvisorRecommendation(
                        title = "Pack Shop Offcuts First",
                        category = "Scrap Reuse",
                        impactSummary = "Save ${fullSheetsBefore - fullSheetsAfter} full sheet",
                        detail =
                        "Your saved shop scraps can absorb smaller panels, saving " +
                            DimensionFormatter.formatCurrency(
                                (fullSheetsBefore - fullSheetsAfter) * project.sheetCost,
                            ) +
                            " in fresh plywood.",
                    ),
                )
            }
        }
        val biggestOffcut = plan.sheets.flatMap { it.reusableOffcuts }.maxByOrNull { it.areaMm2 }
        if (biggestOffcut != null) {
            out.add(
                AdvisorRecommendation(
                    title = "Bank Reusable Drop Panel",
                    category = "Scrap Reuse",
                    impactSummary = DimensionFormatter.formatPair(
                        biggestOffcut.lengthMm,
                        biggestOffcut.widthMm,
                        unitSystem,
                    ),
                    detail =
                    "Save this " +
                        DimensionFormatter.formatPair(biggestOffcut.lengthMm, biggestOffcut.widthMm, unitSystem) +
                        " offcut to your Shop Inventory for jigs, drawer dividers, or French cleats.",
                ),
            )
        }
    }

    private fun addJoineryAndBandingTip(
        parts: List<CutPart>,
        plan: CutPlanResult,
        unitSystem: UnitSystem,
        out: MutableList<AdvisorRecommendation>,
    ) {
        val bandedCount = parts.count { it.edgeBanding.activeEdgeCount > 0 }
        val bandingText =
            if (plan.totalEdgeBandingMm > 0.0) {
                "Order at least ${DimensionFormatter.formatLinearLength(plan.totalEdgeBandingMm * 1.12, unitSystem)} " +
                    "of iron-on or PVC edge banding (+12% trim margin) across $bandedCount part group(s)."
            } else {
                "Batch identical rip widths before changing the table-saw fence to guarantee dead-even cabinet reveals."
            }
        out.add(
            AdvisorRecommendation(
                title = "Shop Cut & Joinery Sequence",
                category = "Joinery Tip",
                impactSummary = "${plan.totalCutSteps.size} planned cuts",
                detail =
                "$bandingText Cut 1/4\" dados across paired side panels together while clamped edge-to-edge " +
                    "so shelf alignment stays locked.",
            ),
        )
    }
}
