package io.appfactory.kerfcraft.data.repository

import io.appfactory.kerfcraft.domain.engine.DimensionFormatter
import io.appfactory.kerfcraft.domain.model.CutPart
import io.appfactory.kerfcraft.domain.model.CutProject
import io.appfactory.kerfcraft.domain.model.LumberLineItem
import io.appfactory.kerfcraft.domain.model.OffcutItem

internal fun sanitizePositiveDim(value: Double, fallback: Double): Double = if (value.isFinite() && value > 0.0) {
    value.coerceAtMost(DimensionFormatter.MAX_MM)
} else {
    fallback
}

internal fun sanitizeNonNegative(value: Double): Double = if (value.isFinite()) value.coerceAtLeast(0.0) else 0.0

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
    if (!part.lengthMm.isFinite() ||
        !part.widthMm.isFinite() ||
        part.lengthMm <= 0.0 ||
        part.widthMm <= 0.0 ||
        part.quantity <= 0
    ) {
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
    if (!offcut.lengthMm.isFinite() ||
        !offcut.widthMm.isFinite() ||
        offcut.lengthMm <= 0.0 ||
        offcut.widthMm <= 0.0 ||
        offcut.quantity <= 0
    ) {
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
    if (!item.lengthMm.isFinite() ||
        !item.widthMm.isFinite() ||
        item.lengthMm <= 0.0 ||
        item.widthMm <= 0.0 ||
        item.quantity <= 0
    ) {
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
