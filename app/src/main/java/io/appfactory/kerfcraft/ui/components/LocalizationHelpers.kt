package io.appfactory.kerfcraft.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.appfactory.kerfcraft.R
import io.appfactory.kerfcraft.domain.engine.BoardFootEngine
import io.appfactory.kerfcraft.domain.engine.WorkshopTemplates
import io.appfactory.kerfcraft.domain.engine.labelRes
import io.appfactory.kerfcraft.domain.model.EdgeBandingSpec
import io.appfactory.kerfcraft.domain.model.StockSheetPreset

@Composable
internal fun localizedEdgeBandingSummary(spec: EdgeBandingSpec): String {
    val codes =
        buildList {
            if (spec.top) add(stringResource(R.string.edge_top_short))
            if (spec.bottom) add(stringResource(R.string.edge_bottom_short))
            if (spec.left) add(stringResource(R.string.edge_left_short))
            if (spec.right) add(stringResource(R.string.edge_right_short))
        }
    return if (codes.isEmpty()) stringResource(R.string.edge_none) else codes.joinToString("+")
}

@Composable
internal fun localizedStockPresetName(preset: StockSheetPreset): String =
    preset.labelRes?.let { stringResource(it) } ?: preset.name

@Composable
internal fun localizedMaterialName(rawName: String): String {
    val match = WorkshopTemplates.standardSheets.firstOrNull { it.name == rawName }
    return match?.labelRes?.let { stringResource(it) } ?: rawName
}

@Composable
internal fun localizedSpeciesName(rawSpecies: String): String {
    val match = BoardFootEngine.speciesPresets.firstOrNull { it.name == rawSpecies }
    return match?.labelRes?.let { stringResource(it) } ?: rawSpecies
}
