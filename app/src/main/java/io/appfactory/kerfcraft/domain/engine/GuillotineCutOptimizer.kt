package io.appfactory.kerfcraft.domain.engine

import io.appfactory.kerfcraft.domain.model.CutPart
import io.appfactory.kerfcraft.domain.model.CutPlanResult
import io.appfactory.kerfcraft.domain.model.CutProject
import io.appfactory.kerfcraft.domain.model.CutStep
import io.appfactory.kerfcraft.domain.model.GrainDirection
import io.appfactory.kerfcraft.domain.model.OffcutItem
import io.appfactory.kerfcraft.domain.model.OffcutRect
import io.appfactory.kerfcraft.domain.model.PlacedPart
import io.appfactory.kerfcraft.domain.model.SheetLayout
import kotlin.math.max
import kotlin.math.min

/**
 * Pure-Kotlin 2D Guillotine Bin-Packing Cut Optimizer (Best Short Side Fit).
 *
 * Features:
 * - Saw blade kerf deduction on every guillotine split
 * - Configurable perimeter edge-trim margin on full stock sheets
 * - Grain-direction lock enforcement (LENGTH / WIDTH / NONE)
 * - Mixed-stock & reusable shop offcut inventory packing (packs scraps first when enabled)
 * - Deterministic table-saw / track-saw Rip & Crosscut step-by-step sequence generation
 */
class GuillotineCutOptimizer {
    private data class FreeRect(
        val x: Double,
        val y: Double,
        val length: Double,
        val width: Double,
    )

    private data class PartInstance(
        val part: CutPart,
        val instanceIndex: Int,
    )

    private data class FitCandidate(
        val rectIndex: Int,
        val rect: FreeRect,
        val placedLength: Double,
        val placedWidth: Double,
        val rotated: Boolean,
        val shortSideFit: Double,
        val longSideFit: Double,
    )

    private class WorkingSheet(
        val sheetIndex: Int,
        val stockName: String,
        val stockLengthMm: Double,
        val stockWidthMm: Double,
        val isOffcutStock: Boolean,
        val trimMm: Double,
        val sheetCost: Double,
    ) {
        val freeRects =
            mutableListOf(
                FreeRect(
                    x = trimMm,
                    y = trimMm,
                    length = (stockLengthMm - trimMm * 2.0).coerceAtLeast(0.0),
                    width = (stockWidthMm - trimMm * 2.0).coerceAtLeast(0.0),
                ),
            )
        val placedParts = mutableListOf<PlacedPart>()
        val cutSteps = mutableListOf<CutStep>()
        var linearCutMm: Double = 0.0
    }

    fun optimize(
        project: CutProject,
        parts: List<CutPart>,
        offcuts: List<OffcutItem> = emptyList(),
        useOffcutsFirst: Boolean = false,
    ): CutPlanResult {
        val kerf = project.kerfMm.coerceAtLeast(0.0)
        val trim = project.edgeTrimMm.coerceAtLeast(0.0)
        val expanded = expandAndSortParts(parts)
        val workingSheets = mutableListOf<WorkingSheet>()
        val availableOffcuts = if (useOffcutsFirst) expandOffcuts(offcuts) else mutableListOf()
        val unplaced = mutableListOf<CutPart>()

        for (instance in expanded) {
            if (!placeInExistingSheets(workingSheets, instance, kerf)) {
                val opened =
                    openMatchingOffcut(workingSheets, availableOffcuts, instance, kerf) ||
                        openFullSheet(workingSheets, project, trim, instance, kerf)
                if (!opened) {
                    unplaced.add(instance.part)
                }
            }
        }

        val layouts = workingSheets.map { finalizeSheet(it, kerf) }
        return buildPlanResult(project, layouts, unplaced, parts)
    }

    private fun expandAndSortParts(parts: List<CutPart>): List<PartInstance> =
        parts
            .filter { it.lengthMm > 0.0 && it.widthMm > 0.0 && it.quantity > 0 }
            .flatMap { part ->
                (1..part.quantity).map { idx -> PartInstance(part, idx) }
            }.sortedWith(
                compareByDescending<PartInstance> { it.part.lengthMm * it.part.widthMm }
                    .thenByDescending { max(it.part.lengthMm, it.part.widthMm) }
                    .thenBy { it.part.label },
            )

    private fun expandOffcuts(offcuts: List<OffcutItem>): MutableList<OffcutItem> =
        offcuts
            .filter { it.lengthMm > 0.0 && it.widthMm > 0.0 && it.quantity > 0 }
            .flatMap { item -> List(item.quantity) { item.copy(quantity = 1) } }
            .sortedBy { it.lengthMm * it.widthMm }
            .toMutableList()

    private fun placeInExistingSheets(
        sheets: List<WorkingSheet>,
        instance: PartInstance,
        kerf: Double,
    ): Boolean {
        var bestSheet: WorkingSheet? = null
        var bestCandidate: FitCandidate? = null

        for (sheet in sheets) {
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
                    stockName = "Offcut: ${offcut.label}",
                    stockLengthMm = offcut.lengthMm,
                    stockWidthMm = offcut.widthMm,
                    isOffcutStock = true,
                    trimMm = 0.0,
                    sheetCost = offcut.estimatedValue,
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
        val sheet =
            WorkingSheet(
                sheetIndex = sheets.size + 1,
                stockName = project.materialName.ifBlank { "Standard Sheet" },
                stockLengthMm = project.stockLengthMm,
                stockWidthMm = project.stockWidthMm,
                isOffcutStock = false,
                trimMm = trim,
                sheetCost = project.sheetCost,
            )
        val fit = findBestFit(sheet.freeRects, instance.part) ?: return false
        commitPlacement(sheet, instance, fit, kerf)
        sheets.add(sheet)
        return true
    }

    private fun findBestFit(freeRects: List<FreeRect>, part: CutPart): FitCandidate? {
        var best: FitCandidate? = null
        val orientations = allowedOrientations(part)

        freeRects.forEachIndexed { index, rect ->
            for ((len, wid, rotated) in orientations) {
                if (len <= rect.length + EPSILON && wid <= rect.width + EPSILON) {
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

    private fun allowedOrientations(part: CutPart): List<Triple<Double, Double, Boolean>> =
        when (part.grainLock) {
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

    private fun isBetterCandidate(a: FitCandidate, b: FitCandidate): Boolean =
        when {
            a.shortSideFit < b.shortSideFit - EPSILON -> true
            a.shortSideFit > b.shortSideFit + EPSILON -> false
            else -> a.longSideFit < b.longSideFit - EPSILON
        }

    private fun commitPlacement(
        sheet: WorkingSheet,
        instance: PartInstance,
        fit: FitCandidate,
        kerf: Double,
    ) {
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
        splitGuillotine(sheet, rect, fit.placedLength, fit.placedWidth, kerf, instance.part.label)
    }

    private fun splitGuillotine(
        sheet: WorkingSheet,
        rect: FreeRect,
        placedLength: Double,
        placedWidth: Double,
        kerf: Double,
        label: String,
    ) {
        val remainRight = rect.length - placedLength - kerf
        val remainBottom = rect.width - placedWidth - kerf
        val splitHorizontalFirst = remainBottom >= remainRight

        if (splitHorizontalFirst) {
            if (remainBottom > EPSILON) {
                val cutY = rect.y + placedWidth + kerf / 2.0
                recordCut(sheet, isRip = true, fenceMm = placedWidth, lengthMm = rect.length,
                    x1 = rect.x, y1 = cutY, x2 = rect.x + rect.length, y2 = cutY,
                    desc = "Rip strip for $label")
                sheet.freeRects.add(FreeRect(rect.x, rect.y + placedWidth + kerf, rect.length, remainBottom))
            }
            if (remainRight > EPSILON) {
                val cutX = rect.x + placedLength + kerf / 2.0
                recordCut(sheet, isRip = false, fenceMm = placedLength, lengthMm = placedWidth,
                    x1 = cutX, y1 = rect.y, x2 = cutX, y2 = rect.y + placedWidth,
                    desc = "Crosscut $label to length")
                sheet.freeRects.add(FreeRect(rect.x + placedLength + kerf, rect.y, remainRight, placedWidth))
            }
        } else {
            if (remainRight > EPSILON) {
                val cutX = rect.x + placedLength + kerf / 2.0
                recordCut(sheet, isRip = false, fenceMm = placedLength, lengthMm = rect.width,
                    x1 = cutX, y1 = rect.y, x2 = cutX, y2 = rect.y + rect.width,
                    desc = "Crosscut bay for $label")
                sheet.freeRects.add(FreeRect(rect.x + placedLength + kerf, rect.y, remainRight, rect.width))
            }
            if (remainBottom > EPSILON) {
                val cutY = rect.y + placedWidth + kerf / 2.0
                recordCut(sheet, isRip = true, fenceMm = placedWidth, lengthMm = placedLength,
                    x1 = rect.x, y1 = cutY, x2 = rect.x + placedLength, y2 = cutY,
                    desc = "Rip $label to width")
                sheet.freeRects.add(FreeRect(rect.x, rect.y + placedWidth + kerf, placedLength, remainBottom))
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
            ),
        )
    }

    private fun finalizeSheet(sheet: WorkingSheet, kerf: Double): SheetLayout {
        val usedArea = sheet.placedParts.sumOf { it.lengthMm * it.widthMm }
        val totalArea = sheet.stockLengthMm * sheet.stockWidthMm
        val reusableOffcuts =
            sheet.freeRects
                .filter { it.length >= MIN_REUSABLE_OFFCUT_MM && it.width >= MIN_REUSABLE_OFFCUT_MM }
                .map { OffcutRect(it.x, it.y, it.length, it.width) }
                .sortedByDescending { it.areaMm2 }
        val trimCutLength =
            if (!sheet.isOffcutStock && sheet.trimMm > 0.0) {
                (sheet.stockLengthMm + sheet.stockWidthMm) * 2.0
            } else {
                0.0
            }
        return SheetLayout(
            sheetIndex = sheet.sheetIndex,
            stockName = sheet.stockName,
            stockLengthMm = sheet.stockLengthMm,
            stockWidthMm = sheet.stockWidthMm,
            isOffcutStock = sheet.isOffcutStock,
            placedParts = sheet.placedParts.toList(),
            reusableOffcuts = reusableOffcuts,
            cutSteps = sheet.cutSteps.toList(),
            usedAreaMm2 = usedArea,
            totalAreaMm2 = totalArea,
            linearCutLengthMm = sheet.linearCutMm + trimCutLength + (sheet.placedParts.size * kerf),
            sheetCost = sheet.sheetCost,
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
            allParts.sumOf { part ->
                part.edgeBanding.linearLengthMm(part.lengthMm, part.widthMm) * part.quantity
            }
        val sheetCost = layouts.sumOf { it.sheetCost }
        val edgeBandingCost = (totalEdgeBandingMm / 1000.0) * project.edgeBandingCostPerMeter
        val hardwareCost = project.hardwareCost.coerceAtLeast(0.0)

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
        private const val EPSILON = 0.01
        const val MIN_REUSABLE_OFFCUT_MM = 150.0
    }
}
