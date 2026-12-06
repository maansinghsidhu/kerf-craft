package io.appfactory.kerfcraft.domain.model

import androidx.annotation.StringRes
import io.appfactory.kerfcraft.R
import kotlinx.serialization.Serializable

@Serializable
enum class UnitSystem(val label: String, val shortLabel: String) {
    IMPERIAL("Imperial (1/16\")", "in"),
    METRIC("Metric (mm)", "mm"),
    ;

    @get:StringRes
    val labelRes: Int
        get() = when (this) {
            IMPERIAL -> R.string.unit_imperial_label
            METRIC -> R.string.unit_metric_label
        }

    @get:StringRes
    val shortLabelRes: Int
        get() = when (this) {
            IMPERIAL -> R.string.unit_imperial_short
            METRIC -> R.string.unit_metric_short
        }
}

@Serializable
enum class GrainDirection(val label: String, val shortCode: String) {
    NONE("Free Rotate", "ANY"),
    LENGTH("Along Length", "LEN"),
    WIDTH("Along Width", "WID"),
    ;

    @get:StringRes
    val labelRes: Int
        get() = when (this) {
            NONE -> R.string.grain_none
            LENGTH -> R.string.grain_length
            WIDTH -> R.string.grain_width
        }
}

@Serializable
data class EdgeBandingSpec(
    val top: Boolean = false,
    val bottom: Boolean = false,
    val left: Boolean = false,
    val right: Boolean = false,
) {
    val activeEdgeCount: Int
        get() = listOf(top, bottom, left, right).count { it }

    fun linearLengthMm(lengthMm: Double, widthMm: Double): Double {
        var total = 0.0
        if (top) total += lengthMm
        if (bottom) total += lengthMm
        if (left) total += widthMm
        if (right) total += widthMm
        return total
    }

    fun summaryCode(): String {
        val codes =
            buildList {
                if (top) add("T")
                if (bottom) add("B")
                if (left) add("L")
                if (right) add("R")
            }
        return if (codes.isEmpty()) "None" else codes.joinToString("+")
    }
}

@Serializable
data class StockSheetPreset(
    val id: String,
    val name: String,
    val lengthMm: Double,
    val widthMm: Double,
    val thicknessMm: Double = 18.0,
    val costPerSheet: Double = 68.0,
    val isOffcut: Boolean = false,
)

@Serializable
data class CutPart(
    val id: Long = 0L,
    val projectId: Long = 1L,
    val label: String,
    val lengthMm: Double,
    val widthMm: Double,
    val quantity: Int = 1,
    val grainLock: GrainDirection = GrainDirection.NONE,
    val edgeBanding: EdgeBandingSpec = EdgeBandingSpec(),
    val colorIndex: Int = 0,
)

@Serializable
data class CutProject(
    val id: Long = 0L,
    val name: String,
    val materialName: String,
    val stockLengthMm: Double = 2438.4,
    val stockWidthMm: Double = 1219.2,
    val sheetCost: Double = 68.0,
    val kerfMm: Double = 3.175,
    val edgeTrimMm: Double = 6.35,
    val hardwareCost: Double = 0.0,
    val edgeBandingCostPerMeter: Double = 1.25,
    val notes: String = "",
    val updatedAtMillis: Long = 0L,
)

@Serializable
data class OffcutItem(
    val id: Long = 0L,
    val label: String,
    val materialName: String,
    val lengthMm: Double,
    val widthMm: Double,
    val thicknessMm: Double = 18.0,
    val quantity: Int = 1,
    val estimatedValue: Double = 0.0,
)

data class PlacedPart(
    val partId: Long,
    val label: String,
    val instanceIndex: Int,
    val xMm: Double,
    val yMm: Double,
    val lengthMm: Double,
    val widthMm: Double,
    val rotated: Boolean,
    val grainLock: GrainDirection,
    val edgeBanding: EdgeBandingSpec,
    val colorIndex: Int,
)

data class OffcutRect(val xMm: Double, val yMm: Double, val lengthMm: Double, val widthMm: Double) {
    val areaMm2: Double get() = lengthMm * widthMm
}

enum class CutStepKind {
    RIP_STRIP,
    CROSSCUT_TO_LENGTH,
    CROSSCUT_BAY,
    RIP_TO_WIDTH,
}

data class CutStep(
    val id: String,
    val sheetIndex: Int,
    val order: Int,
    val isRip: Boolean,
    val fenceSettingMm: Double,
    val cutLengthMm: Double,
    val x1Mm: Double,
    val y1Mm: Double,
    val x2Mm: Double,
    val y2Mm: Double,
    val description: String,
    val kind: CutStepKind? = null,
    val partLabel: String = "",
)

data class SheetLayout(
    val sheetIndex: Int,
    val stockName: String,
    val stockLengthMm: Double,
    val stockWidthMm: Double,
    val isOffcutStock: Boolean,
    val placedParts: List<PlacedPart>,
    val reusableOffcuts: List<OffcutRect>,
    val cutSteps: List<CutStep>,
    val usedAreaMm2: Double,
    val totalAreaMm2: Double,
    val linearCutLengthMm: Double,
    val sheetCost: Double,
) {
    val yieldPercent: Double
        get() = if (totalAreaMm2 > 0.0) (usedAreaMm2 / totalAreaMm2) * 100.0 else 0.0

    val wastePercent: Double
        get() = (100.0 - yieldPercent).coerceIn(0.0, 100.0)
}

data class CutPlanResult(
    val sheets: List<SheetLayout>,
    val unplacedParts: List<CutPart>,
    val totalUsedAreaMm2: Double,
    val totalStockAreaMm2: Double,
    val yieldPercent: Double,
    val wastePercent: Double,
    val totalLinearCutMm: Double,
    val totalEdgeBandingMm: Double,
    val estimatedSheetCost: Double,
    val estimatedEdgeBandingCost: Double,
    val estimatedHardwareCost: Double,
    val estimatedTotalCost: Double,
) {
    val totalCutSteps: List<CutStep>
        get() = sheets.flatMap { it.cutSteps }

    val totalReusableOffcuts: Int
        get() = sheets.sumOf { it.reusableOffcuts.size }
}

@Serializable
data class LumberLineItem(
    val id: Long = 0L,
    val label: String,
    val species: String = "White Oak",
    val thicknessQuarters: Int = 4,
    val widthMm: Double = 152.4,
    val lengthMm: Double = 2438.4,
    val quantity: Int = 1,
    val pricePerBoardFoot: Double = 8.50,
    val wastePercent: Double = 15.0,
)

data class AdvisorRecommendation(
    val title: String,
    val category: String,
    val impactSummary: String,
    val detail: String,
)

data class AdvisorReport(
    val engineLabel: String,
    val isCloudAi: Boolean,
    val headline: String,
    val recommendations: List<AdvisorRecommendation>,
)

@Serializable
data class WorkshopBackupPayload(
    val schemaVersion: Int = 1,
    val exportedAtMillis: Long = 0L,
    val projects: List<CutProject> = emptyList(),
    val parts: List<CutPart> = emptyList(),
    val offcuts: List<OffcutItem> = emptyList(),
    val lumberItems: List<LumberLineItem> = emptyList(),
) {
    val totalItemCount: Int
        get() = projects.size + parts.size + offcuts.size + lumberItems.size
}
