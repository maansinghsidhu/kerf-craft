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

data class AdvisorInput(
    val project: CutProject,
    val parts: List<CutPart>,
    val plan: CutPlanResult,
    val offcuts: List<OffcutItem>,
    val unitSystem: UnitSystem,
)

/**
 * 100% offline deterministic woodworking heuristic advisor.
 * Used directly in `foss` and as automatic offline fallback in `play`.
 */
class HeuristicShopAdvisor(
    private val optimizer: GuillotineCutOptimizer = GuillotineCutOptimizer(),
) {
    fun analyze(
        input: AdvisorInput,
        engineLabel: String = "Offline Smart Heuristic Engine",
    ): AdvisorReport {
        val recommendations = mutableListOf<AdvisorRecommendation>()

        addUnplacedCheck(input, recommendations)
        addGrainUnlockSimulation(input, recommendations)
        addThinKerfComparison(input, recommendations)
        addOffcutReuseCheck(input, recommendations)
        addJoineryAndBandingTip(input, recommendations)

        val plan = input.plan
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
        input: AdvisorInput,
        out: MutableList<AdvisorRecommendation>,
    ) {
        if (input.plan.unplacedParts.isEmpty()) return
        val first = input.plan.unplacedParts.first()
        val usableLen = (input.project.stockLengthMm - input.project.edgeTrimMm * 2.0).coerceAtLeast(0.0)
        val usableWid = (input.project.stockWidthMm - input.project.edgeTrimMm * 2.0).coerceAtLeast(0.0)
        val partDims = DimensionFormatter.formatPair(first.lengthMm, first.widthMm, input.unitSystem)
        val stockDims = DimensionFormatter.formatPair(usableLen, usableWid, input.unitSystem)
        out.add(
            AdvisorRecommendation(
                title = "Oversized Part Detected",
                category = "Fit Alert",
                impactSummary = "${input.plan.unplacedParts.size} unplaced",
                detail =
                    "\"${first.label}\" ($partDims) exceeds usable stock ($stockDims). " +
                        "Reduce edge trim or split into scarf/biscuit-joined sections.",
            ),
        )
    }

    private fun addGrainUnlockSimulation(
        input: AdvisorInput,
        out: MutableList<AdvisorRecommendation>,
    ) {
        val lockedParts = input.parts.filter { it.grainLock != GrainDirection.NONE }
        if (lockedParts.isEmpty()) return
        val unlockedParts = input.parts.map { it.copy(grainLock = GrainDirection.NONE) }
        val simulated = optimizer.optimize(input.project, unlockedParts)
        val sheetsSaved = input.plan.sheets.size - simulated.sheets.size
        val wasteDrop = input.plan.wastePercent - simulated.wastePercent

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
                            String.format(
                                Locale.US,
                                "%.1f%% to %.1f%%",
                                input.plan.yieldPercent,
                                simulated.yieldPercent,
                            ) +
                            " without affecting show-face wood grain.",
                ),
            )
        }
    }

    private fun addThinKerfComparison(
        input: AdvisorInput,
        out: MutableList<AdvisorRecommendation>,
    ) {
        if (input.project.kerfMm <= 2.45) return
        val thinKerfProject = input.project.copy(kerfMm = 2.38125)
        val simulated = optimizer.optimize(thinKerfProject, input.parts)
        if (simulated.sheets.size < input.plan.sheets.size) {
            out.add(
                AdvisorRecommendation(
                    title = "Switch to 3/32\" Thin-Kerf Blade",
                    category = "Saw Setup",
                    impactSummary = "Save ${input.plan.sheets.size - simulated.sheets.size} sheet",
                    detail =
                        "Dropping kerf from ${DimensionFormatter.formatKerf(
                            input.project.kerfMm,
                            input.unitSystem,
                        )} to " +
                            "${DimensionFormatter.formatKerf(
                                2.38125,
                                input.unitSystem,
                            )} recovers enough clearance to " +
                            "eliminate a full stock sheet.",
                ),
            )
        }
    }

    private fun addOffcutReuseCheck(
        input: AdvisorInput,
        out: MutableList<AdvisorRecommendation>,
    ) {
        if (input.offcuts.isNotEmpty()) {
            val withOffcuts = optimizer.optimize(input.project, input.parts, input.offcuts, useOffcutsFirst = true)
            val fullSheetsBefore = input.plan.sheets.count { !it.isOffcutStock }
            val fullSheetsAfter = withOffcuts.sheets.count { !it.isOffcutStock }
            if (fullSheetsAfter < fullSheetsBefore) {
                val savedDollars =
                    DimensionFormatter.formatCurrency((fullSheetsBefore - fullSheetsAfter) * input.project.sheetCost)
                out.add(
                    AdvisorRecommendation(
                        title = "Pack Shop Offcuts First",
                        category = "Scrap Reuse",
                        impactSummary = "Save ${fullSheetsBefore - fullSheetsAfter} full sheet",
                        detail =
                            "Your saved shop scraps can absorb smaller panels, saving $savedDollars in fresh plywood.",
                    ),
                )
            }
        }
        val biggestOffcut =
            input.plan.sheets
                .flatMap { it.reusableOffcuts }
                .maxByOrNull { it.areaMm2 }
        if (biggestOffcut != null) {
            val dims = DimensionFormatter.formatPair(biggestOffcut.lengthMm, biggestOffcut.widthMm, input.unitSystem)
            out.add(
                AdvisorRecommendation(
                    title = "Bank Reusable Drop Panel",
                    category = "Scrap Reuse",
                    impactSummary = dims,
                    detail =
                        "Save this $dims offcut to your Shop Inventory for jigs, drawer dividers, or French cleats.",
                ),
            )
        }
    }

    private fun addJoineryAndBandingTip(
        input: AdvisorInput,
        out: MutableList<AdvisorRecommendation>,
    ) {
        val bandedCount = input.parts.count { it.edgeBanding.activeEdgeCount > 0 }
        val bandingText =
            if (input.plan.totalEdgeBandingMm > 0.0) {
                val len = DimensionFormatter.formatLinearLength(input.plan.totalEdgeBandingMm * 1.12, input.unitSystem)
                "Order at least $len of iron-on or PVC edge banding (+12% trim) across $bandedCount part group(s)."
            } else {
                "Batch identical rip widths before changing the table-saw fence to guarantee dead-even cabinet reveals."
            }
        out.add(
            AdvisorRecommendation(
                title = "Shop Cut & Joinery Sequence",
                category = "Joinery Tip",
                impactSummary = "${input.plan.totalCutSteps.size} planned cuts",
                detail =
                    "$bandingText Cut 1/4\" dados across paired side panels together while clamped edge-to-edge " +
                        "so shelf alignment stays locked.",
            ),
        )
    }
}
