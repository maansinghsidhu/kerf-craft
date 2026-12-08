package io.appfactory.kerfcraft

import io.appfactory.kerfcraft.data.repository.sanitizeProject
import io.appfactory.kerfcraft.domain.engine.GuillotineCutOptimizer
import io.appfactory.kerfcraft.domain.engine.WorkshopTemplates
import io.appfactory.kerfcraft.domain.model.CutPart
import io.appfactory.kerfcraft.domain.model.CutProject
import io.appfactory.kerfcraft.domain.model.GrainDirection
import io.appfactory.kerfcraft.domain.model.OffcutItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GuillotineCutOptimizerTest {
    private val optimizer = GuillotineCutOptimizer()

    @Test
    fun optimize_starterBookshelfPacksAllPartsWithValidYieldAndWaste() {
        val (project, parts) = WorkshopTemplates.starterBookshelfProject(0L)
        val plan = optimizer.optimize(project, parts)

        assertTrue(plan.unplacedParts.isEmpty())
        assertTrue(plan.sheets.isNotEmpty())
        assertEquals(parts.sumOf { it.quantity }, plan.sheets.sumOf { it.placedParts.size })
        assertTrue(plan.yieldPercent > 0.0 && plan.yieldPercent < 100.0)
        assertEquals(100.0, plan.yieldPercent + plan.wastePercent, 1e-6)
        assertTrue(plan.totalEdgeBandingMm > 0.0)
    }

    @Test
    fun optimize_kerfDeductionPreventsTightFitOverlap() {
        val baseProject =
            CutProject(
                id = 1L,
                name = "Kerf Check",
                materialName = "Custom Sheet",
                stockLengthMm = 1000.0,
                stockWidthMm = 500.0,
                kerfMm = 0.0,
                edgeTrimMm = 0.0,
            )
        val parts =
            listOf(
                CutPart(
                    id = 1L,
                    label = "Half Panel",
                    lengthMm = 500.0,
                    widthMm = 500.0,
                    quantity = 2,
                    grainLock = GrainDirection.LENGTH,
                ),
            )

        val zeroKerfPlan = optimizer.optimize(baseProject, parts)
        assertEquals(1, zeroKerfPlan.sheets.size)

        val kerfPlan = optimizer.optimize(baseProject.copy(kerfMm = 3.175), parts)
        assertEquals(2, kerfPlan.sheets.size)
        assertTrue(kerfPlan.unplacedParts.isEmpty())

        val twoSmallerParts =
            listOf(
                CutPart(
                    id = 2L,
                    label = "Twin",
                    lengthMm = 400.0,
                    widthMm = 500.0,
                    quantity = 2,
                    grainLock = GrainDirection.LENGTH,
                ),
            )
        val spacedPlan = optimizer.optimize(baseProject.copy(kerfMm = 3.175), twoSmallerParts)
        assertEquals(1, spacedPlan.sheets.size)
        val placed =
            spacedPlan.sheets
                .first()
                .placedParts
                .sortedBy { it.xMm }
        assertEquals(2, placed.size)
        assertTrue(placed[1].xMm - (placed[0].xMm + placed[0].lengthMm) >= 3.174)
    }

    @Test
    fun optimize_grainLockControlsAllowedRotation() {
        val project =
            CutProject(
                id = 1L,
                name = "Grain Test",
                materialName = "Ply",
                stockLengthMm = 1000.0,
                stockWidthMm = 600.0,
                kerfMm = 0.0,
                edgeTrimMm = 0.0,
            )
        val anchor =
            CutPart(
                id = 1L,
                label = "Anchor",
                lengthMm = 700.0,
                widthMm = 600.0,
                grainLock = GrainDirection.LENGTH,
            )
        val lockedFit =
            CutPart(
                id = 2L,
                label = "Long Strip",
                lengthMm = 500.0,
                widthMm = 250.0,
                grainLock = GrainDirection.LENGTH,
            )

        val lockedPlan = optimizer.optimize(project, listOf(anchor, lockedFit))
        assertEquals(2, lockedPlan.sheets.size)

        val unlockedPlan = optimizer.optimize(project, listOf(anchor, lockedFit.copy(grainLock = GrainDirection.NONE)))
        assertEquals(1, unlockedPlan.sheets.size)
        val rotatedPart =
            unlockedPlan.sheets
                .first()
                .placedParts
                .first { it.label == "Long Strip" }
        assertTrue(rotatedPart.rotated)
        assertEquals(250.0, rotatedPart.lengthMm, 1e-4)
        assertEquals(500.0, rotatedPart.widthMm, 1e-4)

        val widthLocked =
            CutPart(
                id = 3L,
                label = "Width Grain",
                lengthMm = 400.0,
                widthMm = 200.0,
                grainLock = GrainDirection.WIDTH,
            )
        val widthPlan = optimizer.optimize(project, listOf(widthLocked))
        val placedWidth =
            widthPlan.sheets
                .first()
                .placedParts
                .first()
        assertTrue(placedWidth.rotated)
        assertEquals(200.0, placedWidth.lengthMm, 1e-4)
        assertEquals(400.0, placedWidth.widthMm, 1e-4)
    }

    @Test
    fun optimize_oversizedPartReportedInUnplacedParts() {
        val project =
            CutProject(
                id = 1L,
                name = "Oversized Test",
                materialName = "4x8 Ply",
                stockLengthMm = 2438.4,
                stockWidthMm = 1219.2,
                kerfMm = 3.175,
                edgeTrimMm = 6.35,
            )
        val oversized =
            listOf(
                CutPart(id = 1L, label = "Too Long", lengthMm = 2500.0, widthMm = 300.0),
                CutPart(id = 2L, label = "Trim Exceeded", lengthMm = 2438.4, widthMm = 1219.2),
            )

        val plan = optimizer.optimize(project, oversized)
        assertTrue(plan.sheets.isEmpty())
        assertEquals(2, plan.unplacedParts.size)
        assertEquals(setOf("Too Long", "Trim Exceeded"), plan.unplacedParts.map { it.label }.toSet())
    }

    @Test
    fun optimize_reusableOffcutsDetectedAboveThreshold() {
        val project =
            CutProject(
                id = 1L,
                name = "Offcut Detection",
                materialName = "Ply",
                stockLengthMm = 1000.0,
                stockWidthMm = 500.0,
                kerfMm = 0.0,
                edgeTrimMm = 0.0,
            )

        val withReusable =
            optimizer.optimize(
                project,
                listOf(
                    CutPart(
                        id = 1L,
                        label = "Half",
                        lengthMm = 500.0,
                        widthMm = 300.0,
                        grainLock = GrainDirection.LENGTH,
                    ),
                ),
            )
        val offcuts = withReusable.sheets.first().reusableOffcuts
        assertEquals(2, offcuts.size)
        assertTrue(
            offcuts.all {
                it.lengthMm >= GuillotineCutOptimizer.MIN_REUSABLE_OFFCUT_MM &&
                    it.widthMm >= GuillotineCutOptimizer.MIN_REUSABLE_OFFCUT_MM
            },
        )
        assertTrue(offcuts[0].areaMm2 >= offcuts[1].areaMm2)

        val belowThreshold =
            optimizer.optimize(
                project,
                listOf(CutPart(id = 2L, label = "Large", lengthMm = 900.0, widthMm = 400.0)),
            )
        assertTrue(
            belowThreshold.sheets
                .first()
                .reusableOffcuts
                .isEmpty(),
        )
    }

    @Test
    fun optimize_offcutFirstPackingReducesFullSheets() {
        val project =
            CutProject(
                id = 1L,
                name = "Offcut Reuse",
                materialName = "Ply",
                stockLengthMm = 1000.0,
                stockWidthMm = 500.0,
                sheetCost = 70.0,
                kerfMm = 3.175,
                edgeTrimMm = 0.0,
            )
        val parts =
            listOf(
                CutPart(id = 1L, label = "Panel", lengthMm = 800.0, widthMm = 400.0, quantity = 2),
            )
        val shopOffcuts =
            listOf(
                OffcutItem(
                    id = 1L,
                    label = "Scrap A",
                    materialName = "Ply",
                    lengthMm = 900.0,
                    widthMm = 450.0,
                    estimatedValue = 15.0,
                ),
            )

        val withoutOffcuts = optimizer.optimize(project, parts, shopOffcuts, useOffcutsFirst = false)
        assertEquals(2, withoutOffcuts.sheets.count { !it.isOffcutStock })
        assertEquals(140.0, withoutOffcuts.estimatedSheetCost, 1e-4)

        val withOffcuts = optimizer.optimize(project, parts, shopOffcuts, useOffcutsFirst = true)
        assertEquals(1, withOffcuts.sheets.count { it.isOffcutStock })
        assertEquals(1, withOffcuts.sheets.count { !it.isOffcutStock })
        assertEquals(85.0, withOffcuts.estimatedSheetCost, 1e-4)
    }

    @Test
    fun optimize_generatesDeterministicRipAndCrosscutSequence() {
        val project =
            CutProject(
                id = 1L,
                name = "Cut Sequence",
                materialName = "Ply",
                stockLengthMm = 1000.0,
                stockWidthMm = 500.0,
                kerfMm = 3.175,
                edgeTrimMm = 0.0,
            )
        val part = CutPart(id = 1L, label = "Shelf", lengthMm = 600.0, widthMm = 200.0)
        val plan = optimizer.optimize(project, listOf(part))

        val steps = plan.totalCutSteps
        assertEquals(2, steps.size)
        assertEquals(listOf(1, 2), steps.map { it.order })
        assertFalse(steps[0].isRip)
        assertEquals(600.0, steps[0].fenceSettingMm, 1e-4)
        assertEquals(500.0, steps[0].cutLengthMm, 1e-4)
        assertTrue(steps[1].isRip)
        assertEquals(200.0, steps[1].fenceSettingMm, 1e-4)
        assertEquals(600.0, steps[1].cutLengthMm, 1e-4)
        assertTrue(plan.totalLinearCutMm > 1100.0)
    }

    @Test
    fun optimize_capsHugeQuantityAndFiltersNonFinitePartsAndOffcuts() {
        val project =
            CutProject(
                id = 1L,
                name = "Bounds Check",
                materialName = "Ply",
                stockLengthMm = 1000.0,
                stockWidthMm = 500.0,
                kerfMm = Double.NaN,
                edgeTrimMm = Double.POSITIVE_INFINITY,
            )
        val parts =
            listOf(
                CutPart(id = 1L, label = "HugeQty", lengthMm = 200.0, widthMm = 200.0, quantity = 2_000_000_000),
                CutPart(id = 2L, label = "NaNPart", lengthMm = Double.NaN, widthMm = 100.0, quantity = 2),
                CutPart(id = 3L, label = "InfPart", lengthMm = 100.0, widthMm = Double.POSITIVE_INFINITY, quantity = 1),
                CutPart(id = 4L, label = "NegPart", lengthMm = -50.0, widthMm = 100.0, quantity = 1),
            )
        val offcuts =
            listOf(
                OffcutItem(
                    id = 1L,
                    label = "HugeOffcut",
                    materialName = "Ply",
                    lengthMm = 500.0,
                    widthMm = 300.0,
                    quantity = 2_000_000_000,
                ),
                OffcutItem(id = 2L, label = "BadOffcut", materialName = "Ply", lengthMm = Double.NaN, widthMm = 200.0),
            )

        val plan = optimizer.optimize(project, parts, offcuts, useOffcutsFirst = true)
        val totalPlaced = plan.sheets.sumOf { it.placedParts.size }
        assertEquals(GuillotineCutOptimizer.MAX_ITEM_QUANTITY, totalPlaced + plan.unplacedParts.size)
        assertTrue(plan.yieldPercent.isFinite())
        assertTrue(plan.wastePercent.isFinite())
    }

    @Test
    fun optimize_coercesNegativeAndNonFiniteCosts() {
        val project =
            CutProject(
                id = 1L,
                name = "Cost Clamp",
                materialName = "Ply",
                stockLengthMm = 1000.0,
                stockWidthMm = 500.0,
                sheetCost = Double.NaN,
                hardwareCost = -25.0,
                edgeBandingCostPerMeter = -10.0,
            )
        val part =
            CutPart(
                id = 1L,
                label = "Banded",
                lengthMm = 400.0,
                widthMm = 300.0,
                quantity = 2,
            )
        val plan = optimizer.optimize(project, listOf(part))
        assertEquals(0.0, plan.estimatedSheetCost, 1e-6)
        assertEquals(0.0, plan.estimatedEdgeBandingCost, 1e-6)
        assertEquals(0.0, plan.estimatedHardwareCost, 1e-6)
        assertEquals(0.0, plan.estimatedTotalCost, 1e-6)
    }

    @Test
    fun optimize_reportsOverflowPartsBeyondMaxTotalInstancesInUnplacedParts() {
        val project =
            CutProject(
                id = 1L,
                name = "Instance Cap Overflow",
                materialName = "Ply",
                stockLengthMm = 2438.4,
                stockWidthMm = 1219.2,
                sheetCost = 1e308,
                hardwareCost = 1e308,
                kerfMm = 3.175,
                edgeTrimMm = 0.0,
            )
        val sanitizedProject = sanitizeProject(project)
        val parts =
            (1..12).map { idx ->
                CutPart(
                    id = idx.toLong(),
                    label = "Batch-$idx",
                    lengthMm = 150.0,
                    widthMm = 100.0,
                    quantity = 99,
                )
            }
        val plan = optimizer.optimize(sanitizedProject, parts)
        val placedCount = plan.sheets.sumOf { it.placedParts.size }
        val unplacedQtySum = plan.unplacedParts.sumOf { it.quantity }

        assertEquals(GuillotineCutOptimizer.MAX_TOTAL_INSTANCES, placedCount)
        assertEquals(12 * 99 - GuillotineCutOptimizer.MAX_TOTAL_INSTANCES, unplacedQtySum)
        assertTrue(plan.unplacedParts.isNotEmpty())
        assertTrue(plan.estimatedTotalCost.isFinite())
    }
}
