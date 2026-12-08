package io.appfactory.kerfcraft.domain.engine

import io.appfactory.kerfcraft.domain.model.CutPart
import io.appfactory.kerfcraft.domain.model.CutPlanResult
import io.appfactory.kerfcraft.domain.model.CutProject
import io.appfactory.kerfcraft.domain.model.CutStep
import io.appfactory.kerfcraft.domain.model.CutStepKind
import io.appfactory.kerfcraft.domain.model.GrainDirection
import io.appfactory.kerfcraft.domain.model.OffcutItem
import io.appfactory.kerfcraft.domain.model.OffcutRect
import io.appfactory.kerfcraft.domain.model.PlacedPart
import io.appfactory.kerfcraft.domain.model.SheetLayout
import kotlin.math.max
import kotlin.math.min

private const val OPTIMIZER_EPSILON = 0.01

private data class FreeRect(val x: Double, val y: Double, val length: Double, val width: Double)

private data class PartInstance(val part: CutPart, val instanceIndex: Int)

private data class FitCandidate(
    val rectIndex: Int,
    val rect: FreeRect,
    val placedLength: Double,
    val placedWidth: Double,
    val rotated: Boolean,
    val shortSideFit: Double,
    val longSideFit: Double,
)

private data class StockSpec(
    val name: String,
    val lengthMm: Double,
    val widthMm: Double,
    val isOffcutStock: Boolean,
    val trimMm: Double,
    val sheetCost: Double,
)

private class WorkingSheet(val sheetIndex: Int, val spec: StockSpec) {
    val freeRects =
        mutableListOf(
            FreeRect(
                x = spec.trimMm,
                y = spec.trimMm,
                length = (spec.lengthMm - spec.trimMm * 2.0).coerceAtLeast(0.0),
                width = (spec.widthMm - spec.trimMm * 2.0).coerceAtLeast(0.0),
            ),
        )
    val placedParts = mutableListOf<PlacedPart>()
    val cutSteps = mutableListOf<CutStep>()
    var linearCutMm: Double = 0.0
}

/**
 * Pure-Kotlin 2D Guillotine Bin-Packing Cut Optimizer (Best Short Side Fit).
 */
class GuillotineCutOptimizer {
    fun optimize(
        project: CutProject,
        parts: List<CutPart>,
        offcuts: List<OffcutItem> = emptyList(),
        useOffcutsFirst: Boolean = false,
        checkCancelled: () -> Unit = {},
    ): CutPlanResult {
        checkCancelled()
        val kerf = project.kerfMm.takeIf { it.isFinite() }?.coerceAtLeast(0.0) ?: 0.0
        val trim = project.edgeTrimMm.takeIf { it.isFinite() }?.coerceAtLeast(0.0) ?: 0.0
        val (expanded, overflowParts) = expandAndSortParts(parts, checkCancelled)
        val workingSheets = mutableListOf<WorkingSheet>()
        val availableOffcuts = if (useOffcutsFirst) expandOffcuts(offcuts) else mutableListOf()
        val unplaced = mutableListOf<CutPart>().apply { addAll(overflowParts) }

        for (instance in expanded) {
            checkCancelled()
            if (!placeInExistingSheets(workingSheets, instance, kerf, checkCancelled)) {
                val opened =
                    openMatchingOffcut(workingSheets, availableOffcuts, instance, kerf) ||
                        openFullSheet(workingSheets, project, trim, instance, kerf)
                if (!opened) {
                    unplaced.add(instance.part)
                }
            }
        }

        checkCancelled()
        val layouts = workingSheets.map { finalizeSheet(it, kerf) }
        return buildPlanResult(project, layouts, unplaced, parts)
    }

    private fun placeInExistingSheets(
        sheets: List<WorkingSheet>,
        instance: PartInstance,
        kerf: Double,
        checkCancelled: () -> Unit,
    ): Boolean {
        var bestSheet: WorkingSheet? = null
        var bestCandidate: FitCandidate? = null

        for (sheet in sheets) {
            checkCancelled()
            val candidate = findBestFit(sheet.freeRects, instance.part) ?: continue
            if (bestCandidate == null || isBetterCandidate(candidate, bestCandidate)) {
                bestSheet = sheet
                bestCandidate = candidate
            }
        }

        if (bestSheet != null && bestCandidate != null) {
            commitPlacement(bestSheet, instance, bestCandidate, kerf)
            return true
        }
        return false
    }

    private fun openMatchingOffcut(
        sheets: MutableList<WorkingSheet>,
        availableOffcuts: MutableList<OffcutItem>,
        instance: PartInstance,
        kerf: Double,
    ): Boolean {
        val iterator = availableOffcuts.iterator()
        while (iterator.hasNext()) {
            val offcut = iterator.next()
            val candidateSheet =
                WorkingSheet(
                    sheetIndex = sheets.size + 1,
                    spec =
                    StockSpec(
                        name = "Offcut: ${offcut.label}",
                        lengthMm = offcut.lengthMm,
                        widthMm = offcut.widthMm,
                        isOffcutStock = true,
                        trimMm = 0.0,
                        sheetCost = offcut.estimatedValue.takeIf { it.isFinite() }?.coerceAtLeast(0.0) ?: 0.0,
                    ),
                )
            val fit = findBestFit(candidateSheet.freeRects, instance.part)
            if (fit != null) {
                iterator.remove()
                commitPlacement(candidateSheet, instance, fit, kerf)
                sheets.add(candidateSheet)
                return true
            }
        }
        return false
    }

    private fun openFullSheet(
        sheets: MutableList<WorkingSheet>,
        project: CutProject,
        trim: Double,
        instance: PartInstance,
        kerf: Double,
    ): Boolean {
        val sheet = createFullWorkingSheet(sheets.size + 1, project, trim)
        val fit = sheet?.let { findBestFit(it.freeRects, instance.part) }
        return if (sheet != null && fit != null) {
            commitPlacement(sheet, instance, fit, kerf)
            sheets.add(sheet)
            true
        } else {
            false
        }
    }

    private fun findBestFit(freeRects: List<FreeRect>, part: CutPart): FitCandidate? {
        var best: FitCandidate? = null
        val orientations = allowedOrientations(part)

        freeRects.forEachIndexed { index, rect ->
            for ((len, wid, rotated) in orientations) {
                if (len <= rect.length + OPTIMIZER_EPSILON && wid <= rect.width + OPTIMIZER_EPSILON) {
                    val leftoverX = (rect.length - len).coerceAtLeast(0.0)
                    val leftoverY = (rect.width - wid).coerceAtLeast(0.0)
                    val candidate =
                        FitCandidate(
                            rectIndex = index,
                            rect = rect,
                            placedLength = len,
                            placedWidth = wid,
                            rotated = rotated,
                            shortSideFit = min(leftoverX, leftoverY),
                            longSideFit = max(leftoverX, leftoverY),
                        )
                    if (best == null || isBetterCandidate(candidate, best)) {
                        best = candidate
                    }
                }
            }
        }
        return best
    }

    private fun commitPlacement(sheet: WorkingSheet, instance: PartInstance, fit: FitCandidate, kerf: Double) {
        val rect = sheet.freeRects.removeAt(fit.rectIndex)
        val placed =
            PlacedPart(
                partId = instance.part.id,
                label = instance.part.label,
                instanceIndex = instance.instanceIndex,
                xMm = rect.x,
                yMm = rect.y,
                lengthMm = fit.placedLength,
                widthMm = fit.placedWidth,
                rotated = fit.rotated,
                grainLock = instance.part.grainLock,
                edgeBanding = instance.part.edgeBanding,
                colorIndex = instance.part.colorIndex,
            )
        sheet.placedParts.add(placed)
        splitGuillotine(sheet, rect, placed, kerf)
    }

    private fun splitGuillotine(sheet: WorkingSheet, rect: FreeRect, placed: PlacedPart, kerf: Double) {
        val remainRight = rect.length - placed.lengthMm - kerf
        val remainBottom = rect.width - placed.widthMm - kerf
        val splitHorizontalFirst = remainBottom >= remainRight

        if (splitHorizontalFirst) {
            if (remainBottom > OPTIMIZER_EPSILON) {
                val cutY = rect.y + placed.widthMm + kerf / 2.0
                recordCut(
                    sheet,
                    true,
                    placed.widthMm,
                    rect.length,
                    rect.x,
                    cutY,
                    rect.x + rect.length,
                    cutY,
                    "Rip strip for ${placed.label}",
                    CutStepKind.RIP_STRIP,
                    placed.label,
                )
                sheet.freeRects.add(FreeRect(rect.x, rect.y + placed.widthMm + kerf, rect.length, remainBottom))
            }
            if (remainRight > OPTIMIZER_EPSILON) {
                val cutX = rect.x + placed.lengthMm + kerf / 2.0
                recordCut(
                    sheet,
                    false,
                    placed.lengthMm,
                    placed.widthMm,
                    cutX,
                    rect.y,
                    cutX,
                    rect.y + placed.widthMm,
                    "Crosscut ${placed.label} to length",
                    CutStepKind.CROSSCUT_TO_LENGTH,
                    placed.label,
                )
                sheet.freeRects.add(FreeRect(rect.x + placed.lengthMm + kerf, rect.y, remainRight, placed.widthMm))
            }
        } else {
            if (remainRight > OPTIMIZER_EPSILON) {
                val cutX = rect.x + placed.lengthMm + kerf / 2.0
                recordCut(
                    sheet,
                    false,
                    placed.lengthMm,
                    rect.width,
                    cutX,
                    rect.y,
                    cutX,
                    rect.y + rect.width,
                    "Crosscut bay for ${placed.label}",
                    CutStepKind.CROSSCUT_BAY,
                    placed.label,
                )
                sheet.freeRects.add(FreeRect(rect.x + placed.lengthMm + kerf, rect.y, remainRight, rect.width))
            }
            if (remainBottom > OPTIMIZER_EPSILON) {
                val cutY = rect.y + placed.widthMm + kerf / 2.0
                recordCut(
                    sheet,
                    true,
                    placed.widthMm,
                    placed.lengthMm,
                    rect.x,
                    cutY,
                    rect.x + placed.lengthMm,
                    cutY,
                    "Rip ${placed.label} to width",
                    CutStepKind.RIP_TO_WIDTH,
                    placed.label,
                )
                sheet.freeRects.add(FreeRect(rect.x, rect.y + placed.widthMm + kerf, placed.lengthMm, remainBottom))
            }
        }
    }

    @Suppress("LongParameterList")
    private fun recordCut(
        sheet: WorkingSheet,
        isRip: Boolean,
        fenceMm: Double,
        lengthMm: Double,
        x1: Double,
        y1: Double,
        x2: Double,
        y2: Double,
        desc: String,
        kind: CutStepKind,
        partLabel: String,
    ) {
        val nextOrder = sheet.cutSteps.size + 1
        sheet.linearCutMm += lengthMm
        sheet.cutSteps.add(
            CutStep(
                id = "S${sheet.sheetIndex}-C$nextOrder",
                sheetIndex = sheet.sheetIndex,
                order = nextOrder,
                isRip = isRip,
                fenceSettingMm = fenceMm,
                cutLengthMm = lengthMm,
                x1Mm = x1,
                y1Mm = y1,
                x2Mm = x2,
                y2Mm = y2,
                description = desc,
                kind = kind,
                partLabel = partLabel,
            ),
        )
    }

    private fun finalizeSheet(sheet: WorkingSheet, kerf: Double): SheetLayout {
        val usedArea = sheet.placedParts.sumOf { it.lengthMm * it.widthMm }
        val totalArea = sheet.spec.lengthMm * sheet.spec.widthMm
        val reusableOffcuts =
            sheet.freeRects
                .filter { it.length >= MIN_REUSABLE_OFFCUT_MM && it.width >= MIN_REUSABLE_OFFCUT_MM }
                .map { OffcutRect(it.x, it.y, it.length, it.width) }
                .sortedByDescending { it.areaMm2 }
        val trimCutLength =
            if (!sheet.spec.isOffcutStock && sheet.spec.trimMm > 0.0) {
                (sheet.spec.lengthMm + sheet.spec.widthMm) * 2.0
            } else {
                0.0
            }
        return SheetLayout(
            sheetIndex = sheet.sheetIndex,
            stockName = sheet.spec.name,
            stockLengthMm = sheet.spec.lengthMm,
            stockWidthMm = sheet.spec.widthMm,
            isOffcutStock = sheet.spec.isOffcutStock,
            placedParts = sheet.placedParts.toList(),
            reusableOffcuts = reusableOffcuts,
            cutSteps = sheet.cutSteps.toList(),
            usedAreaMm2 = usedArea,
            totalAreaMm2 = totalArea,
            linearCutLengthMm = sheet.linearCutMm + trimCutLength + (sheet.placedParts.size * kerf),
            sheetCost = sheet.spec.sheetCost,
        )
    }

    private fun buildPlanResult(
        project: CutProject,
        layouts: List<SheetLayout>,
        unplaced: List<CutPart>,
        allParts: List<CutPart>,
    ): CutPlanResult {
        val totalUsed = layouts.sumOf { it.usedAreaMm2 }
        val totalStock = layouts.sumOf { it.totalAreaMm2 }
        val yieldPct = if (totalStock > 0.0) (totalUsed / totalStock) * 100.0 else 0.0
        val wastePct = (100.0 - yieldPct).coerceIn(0.0, 100.0)
        val totalLinearCut = layouts.sumOf { it.linearCutLengthMm }
        val totalEdgeBandingMm =
            allParts
                .filter { it.lengthMm.isPositiveDimension() && it.widthMm.isPositiveDimension() && it.quantity > 0 }
                .sumOf { part ->
                    val safeQty = part.quantity.coerceAtMost(MAX_ITEM_QUANTITY)
                    part.edgeBanding.linearLengthMm(part.lengthMm, part.widthMm) * safeQty
                }
        val sheetCost = layouts.sumOf { it.sheetCost.takeIf { c -> c.isFinite() }?.coerceAtLeast(0.0) ?: 0.0 }
        val bandingRate = project.edgeBandingCostPerMeter.takeIf { it.isFinite() }?.coerceAtLeast(0.0) ?: 0.0
        val edgeBandingCost = (totalEdgeBandingMm / 1000.0) * bandingRate
        val hardwareCost = project.hardwareCost.takeIf { it.isFinite() }?.coerceAtLeast(0.0) ?: 0.0

        return CutPlanResult(
            sheets = layouts,
            unplacedParts = unplaced,
            totalUsedAreaMm2 = totalUsed,
            totalStockAreaMm2 = totalStock,
            yieldPercent = yieldPct,
            wastePercent = wastePct,
            totalLinearCutMm = totalLinearCut,
            totalEdgeBandingMm = totalEdgeBandingMm,
            estimatedSheetCost = sheetCost,
            estimatedEdgeBandingCost = edgeBandingCost,
            estimatedHardwareCost = hardwareCost,
            estimatedTotalCost = sheetCost + edgeBandingCost + hardwareCost,
        )
    }

    companion object {
        const val MIN_REUSABLE_OFFCUT_MM = 150.0
        const val MAX_ITEM_QUANTITY = 500
        const val MAX_TOTAL_INSTANCES = 1_000
    }
}

private fun Double.isPositiveDimension(): Boolean = isFinite() && this > 0.0

private fun CutProject.hasValidStockBounds(): Boolean =
    stockLengthMm.isPositiveDimension() && stockWidthMm.isPositiveDimension()

private fun createFullWorkingSheet(sheetIndex: Int, project: CutProject, trim: Double): WorkingSheet? =
    if (!project.hasValidStockBounds()) {
        null
    } else {
        val safeSheetCost = project.sheetCost.takeIf { it.isFinite() }?.coerceAtLeast(0.0) ?: 0.0
        WorkingSheet(
            sheetIndex = sheetIndex,
            spec =
            StockSpec(
                name = project.materialName.ifBlank { "Standard Sheet" },
                lengthMm = project.stockLengthMm,
                widthMm = project.stockWidthMm,
                isOffcutStock = false,
                trimMm = trim,
                sheetCost = safeSheetCost,
            ),
        )
    }

private fun expandAndSortParts(
    parts: List<CutPart>,
    checkCancelled: () -> Unit,
): Pair<List<PartInstance>, List<CutPart>> {
    val estimatedCap = minOf(parts.sumOf { it.quantity.coerceIn(0, 64) }, GuillotineCutOptimizer.MAX_TOTAL_INSTANCES)
    val result = ArrayList<PartInstance>(estimatedCap)
    val overflowParts = mutableListOf<CutPart>()
    for (part in parts) {
        checkCancelled()
        val isUsable =
            part.lengthMm.isPositiveDimension() &&
                part.widthMm.isPositiveDimension() &&
                part.quantity > 0
        if (!isUsable) continue
        val safeQty = part.quantity.coerceAtMost(GuillotineCutOptimizer.MAX_ITEM_QUANTITY)
        val remainingBudget = (GuillotineCutOptimizer.MAX_TOTAL_INSTANCES - result.size).coerceAtLeast(0)
        val cappedQty = minOf(safeQty, remainingBudget)
        for (idx in 1..cappedQty) {
            result.add(PartInstance(part, idx))
        }
        if (safeQty > cappedQty) {
            overflowParts.add(part.copy(quantity = safeQty - cappedQty))
        }
    }
    val sorted =
        result.sortedWith(
            compareByDescending<PartInstance> { it.part.lengthMm * it.part.widthMm }
                .thenByDescending { max(it.part.lengthMm, it.part.widthMm) }
                .thenBy { it.part.label },
        )
    return sorted to overflowParts
}

private fun expandOffcuts(offcuts: List<OffcutItem>): MutableList<OffcutItem> = offcuts
    .filter { it.lengthMm.isPositiveDimension() && it.widthMm.isPositiveDimension() && it.quantity > 0 }
    .flatMap { item ->
        val safeQty = item.quantity.coerceAtMost(GuillotineCutOptimizer.MAX_ITEM_QUANTITY)
        List(safeQty) { item.copy(quantity = 1) }
    }
    .sortedBy { it.lengthMm * it.widthMm }
    .toMutableList()

private fun allowedOrientations(part: CutPart): List<Triple<Double, Double, Boolean>> = when (part.grainLock) {
    GrainDirection.LENGTH -> listOf(Triple(part.lengthMm, part.widthMm, false))
    GrainDirection.WIDTH -> listOf(Triple(part.widthMm, part.lengthMm, true))
    GrainDirection.NONE ->
        if (part.lengthMm == part.widthMm) {
            listOf(Triple(part.lengthMm, part.widthMm, false))
        } else {
            listOf(
                Triple(part.lengthMm, part.widthMm, false),
                Triple(part.widthMm, part.lengthMm, true),
            )
        }
}

private fun isBetterCandidate(a: FitCandidate, b: FitCandidate): Boolean = when {
    a.shortSideFit < b.shortSideFit - OPTIMIZER_EPSILON -> true
    a.shortSideFit > b.shortSideFit + OPTIMIZER_EPSILON -> false
    else -> a.longSideFit < b.longSideFit - OPTIMIZER_EPSILON
}
