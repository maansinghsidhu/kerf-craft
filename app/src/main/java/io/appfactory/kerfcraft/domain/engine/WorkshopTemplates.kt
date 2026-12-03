package io.appfactory.kerfcraft.domain.engine

import androidx.annotation.StringRes
import io.appfactory.kerfcraft.R
import io.appfactory.kerfcraft.domain.model.CutPart
import io.appfactory.kerfcraft.domain.model.CutProject
import io.appfactory.kerfcraft.domain.model.EdgeBandingSpec
import io.appfactory.kerfcraft.domain.model.GrainDirection
import io.appfactory.kerfcraft.domain.model.LumberLineItem
import io.appfactory.kerfcraft.domain.model.OffcutItem
import io.appfactory.kerfcraft.domain.model.StockSheetPreset

@get:StringRes
val StockSheetPreset.labelRes: Int?
    get() = when (id) {
        "ply_4x8" -> R.string.preset_ply_4x8
        "baltic_5x5" -> R.string.preset_baltic_5x5
        "metric_2440" -> R.string.preset_metric_2440
        "mdf_4x8" -> R.string.preset_mdf_4x8
        "melamine_4x8" -> R.string.preset_melamine_4x8
        else -> null
    }

/**
 * Bundled standard sheet presets, starter projects, and starter offcuts so
 * KerfCraft delivers instant, genuine workshop utility on cold start with zero sign-up.
 */
object WorkshopTemplates {
    val standardSheets: List<StockSheetPreset> =
        listOf(
            StockSheetPreset(
                id = "ply_4x8",
                name = "4×8 ft Plywood (3/4\")",
                lengthMm = 2438.4,
                widthMm = 1219.2,
                thicknessMm = 18.0,
                costPerSheet = 74.0,
            ),
            StockSheetPreset(
                id = "baltic_5x5",
                name = "5×5 ft Baltic Birch (18mm)",
                lengthMm = 1524.0,
                widthMm = 1524.0,
                thicknessMm = 18.0,
                costPerSheet = 89.0,
            ),
            StockSheetPreset(
                id = "metric_2440",
                name = "2440×1220 mm Birch Ply",
                lengthMm = 2440.0,
                widthMm = 1220.0,
                thicknessMm = 18.0,
                costPerSheet = 72.0,
            ),
            StockSheetPreset(
                id = "mdf_4x8",
                name = "4×8 ft MDF (3/4\")",
                lengthMm = 2438.4,
                widthMm = 1219.2,
                thicknessMm = 19.0,
                costPerSheet = 48.0,
            ),
            StockSheetPreset(
                id = "melamine_4x8",
                name = "4×8 ft White Melamine",
                lengthMm = 2438.4,
                widthMm = 1219.2,
                thicknessMm = 19.0,
                costPerSheet = 54.0,
            ),
        )

    fun starterBookshelfProject(nowMillis: Long): Pair<CutProject, List<CutPart>> {
        val project =
            CutProject(
                id = 1L,
                name = "Baltic Birch Bookshelf",
                materialName = "4×8 ft Plywood (3/4\")",
                stockLengthMm = 2438.4,
                stockWidthMm = 1219.2,
                sheetCost = 74.0,
                kerfMm = 3.175,
                edgeTrimMm = 6.35,
                hardwareCost = 24.50,
                edgeBandingCostPerMeter = 1.40,
                notes = "Dado-joined 4-shelf studio bookcase with 1/4\" rabbet back.",
                updatedAtMillis = nowMillis,
            )
        val parts =
            listOf(
                CutPart(
                    projectId = 1L,
                    label = "Side Panel",
                    lengthMm = 1828.8,
                    widthMm = 304.8,
                    quantity = 2,
                    grainLock = GrainDirection.LENGTH,
                    edgeBanding = EdgeBandingSpec(top = true),
                    colorIndex = 0,
                ),
                CutPart(
                    projectId = 1L,
                    label = "Fixed Shelf",
                    lengthMm = 863.6,
                    widthMm = 298.45,
                    quantity = 4,
                    grainLock = GrainDirection.LENGTH,
                    edgeBanding = EdgeBandingSpec(top = true),
                    colorIndex = 1,
                ),
                CutPart(
                    projectId = 1L,
                    label = "Top / Bottom",
                    lengthMm = 889.0,
                    widthMm = 304.8,
                    quantity = 2,
                    grainLock = GrainDirection.LENGTH,
                    edgeBanding = EdgeBandingSpec(top = true, left = true, right = true),
                    colorIndex = 2,
                ),
                CutPart(
                    projectId = 1L,
                    label = "Toe Kick",
                    lengthMm = 863.6,
                    widthMm = 101.6,
                    quantity = 2,
                    grainLock = GrainDirection.NONE,
                    edgeBanding = EdgeBandingSpec(),
                    colorIndex = 3,
                ),
            )
        return project to parts
    }

    fun starterWallCabinetProject(nowMillis: Long): Pair<CutProject, List<CutPart>> {
        val project =
            CutProject(
                id = 2L,
                name = "Shop Wall Cabinet",
                materialName = "5×5 ft Baltic Birch (18mm)",
                stockLengthMm = 1524.0,
                stockWidthMm = 1524.0,
                sheetCost = 89.0,
                kerfMm = 3.175,
                edgeTrimMm = 6.35,
                hardwareCost = 36.00,
                edgeBandingCostPerMeter = 1.25,
                notes = "French-cleat hung tool cabinet with twin slab doors.",
                updatedAtMillis = nowMillis - 3_600_000L,
            )
        val parts =
            listOf(
                CutPart(
                    projectId = 2L,
                    label = "Cabinet Side",
                    lengthMm = 762.0,
                    widthMm = 304.8,
                    quantity = 2,
                    grainLock = GrainDirection.LENGTH,
                    edgeBanding = EdgeBandingSpec(top = true),
                    colorIndex = 0,
                ),
                CutPart(
                    projectId = 2L,
                    label = "Top & Bottom",
                    lengthMm = 685.8,
                    widthMm = 304.8,
                    quantity = 2,
                    grainLock = GrainDirection.LENGTH,
                    edgeBanding = EdgeBandingSpec(top = true),
                    colorIndex = 1,
                ),
                CutPart(
                    projectId = 2L,
                    label = "Interior Shelf",
                    lengthMm = 647.7,
                    widthMm = 285.75,
                    quantity = 2,
                    grainLock = GrainDirection.NONE,
                    edgeBanding = EdgeBandingSpec(top = true),
                    colorIndex = 2,
                ),
                CutPart(
                    projectId = 2L,
                    label = "Slab Door",
                    lengthMm = 755.65,
                    widthMm = 339.725,
                    quantity = 2,
                    grainLock = GrainDirection.LENGTH,
                    edgeBanding = EdgeBandingSpec(top = true, bottom = true, left = true, right = true),
                    colorIndex = 4,
                ),
                CutPart(
                    projectId = 2L,
                    label = "French Cleat",
                    lengthMm = 647.7,
                    widthMm = 101.6,
                    quantity = 2,
                    grainLock = GrainDirection.NONE,
                    edgeBanding = EdgeBandingSpec(),
                    colorIndex = 5,
                ),
            )
        return project to parts
    }

    fun starterOffcuts(): List<OffcutItem> = listOf(
        OffcutItem(
            label = "Birch Scrap #1",
            materialName = "3/4\" Birch Ply",
            lengthMm = 1219.2,
            widthMm = 457.2,
            thicknessMm = 18.0,
            quantity = 1,
            estimatedValue = 18.0,
        ),
        OffcutItem(
            label = "Shop Cutoff #2",
            materialName = "3/4\" Birch Ply",
            lengthMm = 914.4,
            widthMm = 355.6,
            thicknessMm = 18.0,
            quantity = 2,
            estimatedValue = 11.0,
        ),
    )

    fun starterLumberItems(): List<LumberLineItem> = listOf(
        LumberLineItem(
            label = "Face Frame Stiles",
            species = "White Oak",
            thicknessQuarters = 4,
            widthMm = 152.4,
            lengthMm = 2438.4,
            quantity = 2,
            pricePerBoardFoot = 9.25,
            wastePercent = 15.0,
        ),
        LumberLineItem(
            label = "Workbench Apron",
            species = "Hard Maple",
            thicknessQuarters = 8,
            widthMm = 177.8,
            lengthMm = 1828.8,
            quantity = 2,
            pricePerBoardFoot = 7.80,
            wastePercent = 15.0,
        ),
    )
}
