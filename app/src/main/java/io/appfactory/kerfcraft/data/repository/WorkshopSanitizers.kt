package io.appfactory.kerfcraft.data.repository

import io.appfactory.kerfcraft.domain.engine.DimensionFormatter
import io.appfactory.kerfcraft.domain.model.CutPart
import io.appfactory.kerfcraft.domain.model.CutProject
import io.appfactory.kerfcraft.domain.model.LumberLineItem
import io.appfactory.kerfcraft.domain.model.OffcutItem

private fun Double.isPositiveFinite(): Boolean = isFinite() && this > 0.0

private fun hasValidRectAndQty(lengthMm: Double, widthMm: Double, quantity: Int): Boolean =
    lengthMm.isPositiveFinite() && widthMm.isPositiveFinite() && quantity > 0

internal fun sanitizePositiveDim(value: Double, fallback: Double): Double = if (value.isPositiveFinite()) {
    value.coerceAtMost(DimensionFormatter.MAX_MM)
} else {
    fallback
}

private const val MAX_MONETARY_VALUE = 1_000_000_000.0

internal fun sanitizeNonNegative(value: Double): Double =
    if (value.isFinite()) value.coerceIn(0.0, MAX_MONETARY_VALUE) else 0.0

internal fun sanitizeProject(project: CutProject): CutProject = project.copy(
    name = project.name.trim().take(WorkshopRepository.MAX_TEXT_LENGTH).ifBlank { "Untitled Project" },
    materialName = project.materialName.trim().take(WorkshopRepository.MAX_TEXT_LENGTH).ifBlank { "Standard Sheet" },
    stockLengthMm = sanitizePositiveDim(project.stockLengthMm, 2438.4),
    stockWidthMm = sanitizePositiveDim(project.stockWidthMm, 1219.2),
    sheetCost = sanitizeNonNegative(project.sheetCost),
    kerfMm = sanitizeNonNegative(project.kerfMm).coerceAtMost(50.0),
    edgeTrimMm = sanitizeNonNegative(project.edgeTrimMm).coerceAtMost(200.0),
    hardwareCost = sanitizeNonNegative(project.hardwareCost),
    edgeBandingCostPerMeter = sanitizeNonNegative(project.edgeBandingCostPerMeter),
    notes = project.notes.take(WorkshopRepository.MAX_NOTES_LENGTH),
)

internal fun sanitizePart(part: CutPart): CutPart? {
    if (!hasValidRectAndQty(part.lengthMm, part.widthMm, part.quantity)) {
        return null
    }
    return part.copy(
        label = part.label.trim().take(WorkshopRepository.MAX_TEXT_LENGTH).ifBlank { "Panel" },
        lengthMm = part.lengthMm.coerceAtMost(DimensionFormatter.MAX_MM),
        widthMm = part.widthMm.coerceAtMost(DimensionFormatter.MAX_MM),
        quantity = part.quantity.coerceIn(1, WorkshopRepository.MAX_ITEM_QUANTITY),
    )
}

internal fun sanitizeOffcut(offcut: OffcutItem): OffcutItem? {
    if (!hasValidRectAndQty(offcut.lengthMm, offcut.widthMm, offcut.quantity)) {
        return null
    }
    return offcut.copy(
        label = offcut.label.trim().take(WorkshopRepository.MAX_TEXT_LENGTH).ifBlank { "Offcut" },
        materialName = offcut.materialName.trim().take(WorkshopRepository.MAX_TEXT_LENGTH).ifBlank { "Sheet" },
        lengthMm = offcut.lengthMm.coerceAtMost(DimensionFormatter.MAX_MM),
        widthMm = offcut.widthMm.coerceAtMost(DimensionFormatter.MAX_MM),
        thicknessMm = sanitizePositiveDim(offcut.thicknessMm, 18.0).coerceAtMost(200.0),
        quantity = offcut.quantity.coerceIn(1, WorkshopRepository.MAX_ITEM_QUANTITY),
        estimatedValue = sanitizeNonNegative(offcut.estimatedValue),
    )
}

internal fun sanitizeLumber(item: LumberLineItem): LumberLineItem? {
    if (!hasValidRectAndQty(item.lengthMm, item.widthMm, item.quantity)) {
        return null
    }
    return item.copy(
        label = item.label.trim().take(WorkshopRepository.MAX_TEXT_LENGTH).ifBlank { "Board" },
        species = item.species.trim().take(WorkshopRepository.MAX_TEXT_LENGTH).ifBlank { "White Oak" },
        thicknessQuarters = item.thicknessQuarters.coerceIn(1, 32),
        widthMm = item.widthMm.coerceAtMost(DimensionFormatter.MAX_MM),
        lengthMm = item.lengthMm.coerceAtMost(DimensionFormatter.MAX_MM),
        quantity = item.quantity.coerceIn(1, WorkshopRepository.MAX_ITEM_QUANTITY),
        pricePerBoardFoot = sanitizeNonNegative(item.pricePerBoardFoot),
        wastePercent = if (item.wastePercent.isFinite()) item.wastePercent.coerceIn(0.0, 100.0) else 15.0,
    )
}
