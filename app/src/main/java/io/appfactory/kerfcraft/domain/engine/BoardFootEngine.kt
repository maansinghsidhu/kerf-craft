package io.appfactory.kerfcraft.domain.engine

import androidx.annotation.StringRes
import io.appfactory.kerfcraft.R
import io.appfactory.kerfcraft.domain.model.LumberLineItem

data class LumberSpeciesPreset(val name: String, val defaultPricePerBf: Double, val densityLbsPerBf: Double) {
    @get:StringRes
    val labelRes: Int?
        get() = when (name) {
            "White Oak" -> R.string.species_white_oak
            "Black Walnut" -> R.string.species_black_walnut
            "Hard Maple" -> R.string.species_hard_maple
            "American Cherry" -> R.string.species_american_cherry
            "Poplar" -> R.string.species_poplar
            "Red Oak" -> R.string.species_red_oak
            "Baltic Birch" -> R.string.species_baltic_birch
            "Douglas Fir" -> R.string.species_douglas_fir
            else -> null
        }
}

data class BoardFootSummary(
    val netBoardFeet: Double,
    val grossBoardFeet: Double,
    val estimatedCost: Double,
    val estimatedWeightLbs: Double,
)

/**
 * Pure-Kotlin Board-Foot Lumber Calculator.
 * Standard hardwood formula: BF = (Thickness_in * Width_in * Length_in) / 144.
 */
object BoardFootEngine {
    val speciesPresets: List<LumberSpeciesPreset> =
        listOf(
            LumberSpeciesPreset("White Oak", 9.25, 3.9),
            LumberSpeciesPreset("Black Walnut", 13.50, 3.2),
            LumberSpeciesPreset("Hard Maple", 7.80, 3.7),
            LumberSpeciesPreset("American Cherry", 8.90, 2.9),
            LumberSpeciesPreset("Poplar", 4.40, 2.4),
            LumberSpeciesPreset("Red Oak", 6.50, 3.7),
            LumberSpeciesPreset("Baltic Birch", 7.20, 3.5),
            LumberSpeciesPreset("Douglas Fir", 3.80, 2.8),
        )

    val quarterPresets: List<Int> = listOf(4, 5, 6, 8, 12)

    fun calculateItem(item: LumberLineItem): BoardFootSummary {
        val thicknessIn = (item.thicknessQuarters.coerceAtLeast(1)) / 4.0
        val widthIn = (item.widthMm / DimensionFormatter.MM_PER_INCH).coerceAtLeast(0.0)
        val lengthIn = (item.lengthMm / DimensionFormatter.MM_PER_INCH).coerceAtLeast(0.0)
        val qty = item.quantity.coerceAtLeast(0)
        val netBf = (thicknessIn * widthIn * lengthIn / 144.0) * qty
        val wasteFactor = 1.0 + (item.wastePercent.coerceIn(0.0, 100.0) / 100.0)
        val grossBf = netBf * wasteFactor
        val cost = grossBf * item.pricePerBoardFoot.coerceAtLeast(0.0)
        val density = speciesPresets.firstOrNull { it.name == item.species }?.densityLbsPerBf ?: 3.2
        return BoardFootSummary(
            netBoardFeet = netBf,
            grossBoardFeet = grossBf,
            estimatedCost = cost,
            estimatedWeightLbs = grossBf * density,
        )
    }

    fun calculateTotals(items: List<LumberLineItem>): BoardFootSummary {
        val summaries = items.map { calculateItem(it) }
        return BoardFootSummary(
            netBoardFeet = summaries.sumOf { it.netBoardFeet },
            grossBoardFeet = summaries.sumOf { it.grossBoardFeet },
            estimatedCost = summaries.sumOf { it.estimatedCost },
            estimatedWeightLbs = summaries.sumOf { it.estimatedWeightLbs },
        )
    }
}
