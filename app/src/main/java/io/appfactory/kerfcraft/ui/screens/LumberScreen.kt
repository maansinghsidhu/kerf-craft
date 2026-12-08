package io.appfactory.kerfcraft.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.kerfcraft.R
import io.appfactory.kerfcraft.domain.engine.BoardFootEngine
import io.appfactory.kerfcraft.domain.engine.BoardFootSummary
import io.appfactory.kerfcraft.domain.engine.DimensionFormatter
import io.appfactory.kerfcraft.domain.engine.formatDecimalInches
import io.appfactory.kerfcraft.domain.model.LumberLineItem
import io.appfactory.kerfcraft.domain.model.UnitSystem
import io.appfactory.kerfcraft.ui.LumberSubTab
import io.appfactory.kerfcraft.ui.WorkshopUiState
import io.appfactory.kerfcraft.ui.components.localizedSpeciesName
import io.appfactory.kerfcraft.ui.theme.MonoDimensionStyle
import io.appfactory.kerfcraft.ui.theme.MonoMetricStyle
import java.util.Locale

@Composable
fun LumberScreen(
    state: WorkshopUiState,
    initialSubTab: LumberSubTab,
    launchEventId: Int = 0,
    onAddLumberItem: (LumberLineItem) -> Unit,
    onDeleteLumberItem: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    var activeTab by rememberSaveable { mutableStateOf(initialSubTab) }
    var lastConsumedLaunchId by rememberSaveable { androidx.compose.runtime.mutableIntStateOf(launchEventId) }
    LaunchedEffect(launchEventId, initialSubTab) {
        if (launchEventId > 0 && launchEventId != lastConsumedLaunchId) {
            lastConsumedLaunchId = launchEventId
            activeTab = initialSubTab
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize().imePadding().testTag("lumber_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "lumber_mode_switch") {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                LumberSubTab.entries.forEachIndexed { idx, tab ->
                    SegmentedButton(
                        selected = activeTab == tab,
                        onClick = { activeTab = tab },
                        shape = SegmentedButtonDefaults.itemShape(idx, LumberSubTab.entries.size),
                        modifier = Modifier.testTag("lumber_subtab_${tab.name.lowercase(Locale.US)}"),
                        label = {
                            Text(stringResource(tab.labelRes), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        },
                    )
                }
            }
        }

        if (activeTab == LumberSubTab.BOARD_FOOT) {
            item(key = "bf_summary") { BoardFootTotalsBanner(state = state) }
            item(key = "bf_calculator") {
                BoardFootCalculatorCard(unitSystem = state.preferences.unitSystem, onAddItem = onAddLumberItem)
            }
            items(state.lumberItems, key = { it.id }) { item ->
                LumberTallyRow(item, state.preferences.unitSystem, onDelete = { onDeleteLumberItem(item.id) })
            }
        } else {
            item(key = "fraction_converter") { FractionConverterCard() }
        }

        item(key = "lumber_spacer") { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun BoardFootTotalsBanner(state: WorkshopUiState) {
    val totals = state.lumberTotals
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.secondaryContainer,
        modifier = Modifier.fillMaxWidth().testTag("board_foot_totals_card"),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.lumber_gross_bf),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
                Text(
                    text = String.format(Locale.US, stringResource(R.string.lumber_bf_value), totals.grossBoardFeet),
                    style = MonoMetricStyle,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    stringResource(R.string.lumber_est_cost),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
                Text(
                    text = DimensionFormatter.formatCurrency(totals.estimatedCost),
                    style = MonoMetricStyle,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val weightFmt = stringResource(R.string.lumber_est_weight)
                Text(
                    text = String.format(Locale.US, weightFmt, totals.estimatedWeightLbs),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
            }
        }
    }
}

@Composable
private fun rememberUnitDimensionField(
    unitSystem: UnitSystem,
    imperialDefault: String,
    metricDefault: String,
): androidx.compose.runtime.MutableState<String> {
    var lastUnit by rememberSaveable { mutableStateOf(unitSystem) }
    val state =
        rememberSaveable {
            mutableStateOf(if (unitSystem == UnitSystem.IMPERIAL) imperialDefault else metricDefault)
        }
    LaunchedEffect(unitSystem) {
        if (lastUnit != unitSystem) {
            val prevDefault = if (lastUnit == UnitSystem.IMPERIAL) imperialDefault else metricDefault
            if (state.value == prevDefault) {
                state.value = if (unitSystem == UnitSystem.IMPERIAL) imperialDefault else metricDefault
            }
            lastUnit = unitSystem
        }
    }
    return state
}

@Composable
private fun BoardFootCalculatorCard(unitSystem: UnitSystem, onAddItem: (LumberLineItem) -> Unit) {
    val context = LocalContext.current
    val initialLabel = stringResource(R.string.lumber_default_label)
    var label by rememberSaveable { mutableStateOf(initialLabel) }
    var speciesIndex by rememberSaveable { mutableIntStateOf(0) }
    val species = BoardFootEngine.speciesPresets[speciesIndex.coerceIn(0, BoardFootEngine.speciesPresets.lastIndex)]
    var quarters by rememberSaveable { mutableIntStateOf(4) }
    var widthText by rememberUnitDimensionField(unitSystem, imperialDefault = "6", metricDefault = "152")
    var lengthText by rememberUnitDimensionField(unitSystem, imperialDefault = "96", metricDefault = "2440")
    var qtyText by rememberSaveable { mutableStateOf("4") }
    var priceText by rememberSaveable { mutableStateOf(String.format(Locale.US, "%.2f", species.defaultPricePerBf)) }
    var validationError by rememberSaveable { mutableStateOf<String?>(null) }

    val widthMm = DimensionFormatter.parseToMm(widthText, unitSystem) ?: 0.0
    val lengthMm = DimensionFormatter.parseToMm(lengthText, unitSystem) ?: 0.0
    val parsedQty = qtyText.toIntOrNull()?.takeIf { it in 1..500 }
    val parsedPrice =
        priceText.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() && it in 0.0..1_000_000.0 }
    val localizedSpecies = localizedSpeciesName(species.name)
    val previewItem =
        LumberLineItem(
            label = label.ifBlank { stringResource(R.string.lumber_species_board_fallback, localizedSpecies) },
            species = species.name,
            thicknessQuarters = quarters,
            widthMm = widthMm,
            lengthMm = lengthMm,
            quantity = (parsedQty ?: 1).coerceAtLeast(1),
            pricePerBoardFoot = parsedPrice ?: species.defaultPricePerBf,
            wastePercent = 15.0,
        )

    BoardFootCalculatorBody(
        unitSystem = unitSystem,
        speciesName = species.name,
        quarters = quarters,
        label = label,
        widthText = widthText,
        lengthText = lengthText,
        qtyText = qtyText,
        priceText = priceText,
        validationError = validationError,
        preview = BoardFootEngine.calculateItem(previewItem),
        onSelectSpecies = { preset ->
            speciesIndex = BoardFootEngine.speciesPresets.indexOfFirst { it.name == preset.name }.coerceAtLeast(0)
            priceText = String.format(Locale.US, "%.2f", preset.defaultPricePerBf)
        },
        onSelectQuarters = { quarters = it },
        onLabelChange = { label = it },
        onWidthChange = {
            widthText = it
            validationError = null
        },
        onLengthChange = {
            lengthText = it
            validationError = null
        },
        onQtyChange = {
            qtyText = it.filter(Char::isDigit)
            validationError = null
        },
        onPriceChange = {
            priceText = it
            validationError = null
        },
        onAdd = {
            validationError = validateBoardFootInputs(context, widthMm, lengthMm, parsedQty, parsedPrice)
            if (validationError == null) onAddItem(previewItem)
        },
    )
}

private fun validateBoardFootInputs(
    context: android.content.Context,
    widthMm: Double,
    lengthMm: Double,
    parsedQty: Int?,
    parsedPrice: Double?,
): String? = when {
    widthMm <= 0.0 || lengthMm <= 0.0 -> context.getString(R.string.lumber_err_dimensions)
    parsedQty == null || parsedQty <= 0 -> context.getString(R.string.lumber_err_qty)
    parsedPrice == null -> context.getString(R.string.lumber_err_price)
    else -> null
}

@Composable
private fun BoardFootCalculatorBody(
    unitSystem: UnitSystem,
    speciesName: String,
    quarters: Int,
    label: String,
    widthText: String,
    lengthText: String,
    qtyText: String,
    priceText: String,
    validationError: String?,
    preview: BoardFootSummary,
    onSelectSpecies: (io.appfactory.kerfcraft.domain.engine.LumberSpeciesPreset) -> Unit,
    onSelectQuarters: (Int) -> Unit,
    onLabelChange: (String) -> Unit,
    onWidthChange: (String) -> Unit,
    onLengthChange: (String) -> Unit,
    onQtyChange: (String) -> Unit,
    onPriceChange: (String) -> Unit,
    onAdd: () -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = stringResource(R.string.lumber_calc_title),
                style = MaterialTheme.typography.titleLarge,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            SpeciesAndQuarterSelectors(
                selectedSpecies = speciesName,
                selectedQuarters = quarters,
                onSelectSpecies = onSelectSpecies,
                onSelectQuarters = onSelectQuarters,
            )
            BoardFootInputFields(
                unitSystem = unitSystem,
                label = label,
                widthText = widthText,
                lengthText = lengthText,
                qtyText = qtyText,
                priceText = priceText,
                onLabelChange = onLabelChange,
                onWidthChange = onWidthChange,
                onLengthChange = onLengthChange,
                onQtyChange = onQtyChange,
                onPriceChange = onPriceChange,
            )
            if (validationError != null) {
                Text(
                    text = validationError,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            BoardFootPreviewFooter(preview = preview, onAdd = onAdd)
        }
    }
}

@Composable
private fun SpeciesAndQuarterSelectors(
    selectedSpecies: String,
    selectedQuarters: Int,
    onSelectSpecies: (io.appfactory.kerfcraft.domain.engine.LumberSpeciesPreset) -> Unit,
    onSelectQuarters: (Int) -> Unit,
) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        items(BoardFootEngine.speciesPresets, key = { it.name }) { preset ->
            val speciesTag = preset.name.lowercase(Locale.US).replace(' ', '_')
            FilterChip(
                selected = selectedSpecies == preset.name,
                onClick = { onSelectSpecies(preset) },
                modifier = Modifier.testTag("species_chip_$speciesTag"),
                label = {
                    val label = preset.labelRes?.let { stringResource(it) } ?: preset.name
                    Text(label, maxLines = 1)
                },
            )
        }
    }
    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        items(BoardFootEngine.quarterPresets) { q ->
            FilterChip(
                selected = selectedQuarters == q,
                onClick = { onSelectQuarters(q) },
                label = { Text(stringResource(R.string.lumber_quarter_chip, q), maxLines = 1) },
                modifier = Modifier.testTag("quarter_chip_$q"),
            )
        }
    }
}

@Composable
private fun BoardFootInputFields(
    unitSystem: UnitSystem,
    label: String,
    widthText: String,
    lengthText: String,
    qtyText: String,
    priceText: String,
    onLabelChange: (String) -> Unit,
    onWidthChange: (String) -> Unit,
    onLengthChange: (String) -> Unit,
    onQtyChange: (String) -> Unit,
    onPriceChange: (String) -> Unit,
) {
    val unitShort = stringResource(unitSystem.shortLabelRes)
    OutlinedTextField(
        value = label,
        onValueChange = onLabelChange,
        label = { Text(stringResource(R.string.lumber_line_item_label)) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("bf_label_input"),
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = widthText,
            onValueChange = onWidthChange,
            label = { Text(stringResource(R.string.label_width_unit, unitShort)) },
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("bf_width_input"),
        )
        OutlinedTextField(
            value = lengthText,
            onValueChange = onLengthChange,
            label = { Text(stringResource(R.string.label_length_unit, unitShort)) },
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("bf_length_input"),
        )
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = qtyText,
            onValueChange = onQtyChange,
            label = { Text(stringResource(R.string.lumber_qty_short)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("bf_qty_input"),
        )
        OutlinedTextField(
            value = priceText,
            onValueChange = onPriceChange,
            label = { Text(stringResource(R.string.lumber_price_per_bf)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("bf_price_input"),
        )
    }
}

@Composable
private fun BoardFootPreviewFooter(preview: BoardFootSummary, onAdd: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text =
                String.format(
                    Locale.US,
                    stringResource(R.string.lumber_preview_bf),
                    preview.netBoardFeet,
                    preview.grossBoardFeet,
                ),
                style = MonoDimensionStyle,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            val formattedCost = DimensionFormatter.formatCurrency(preview.estimatedCost)
            Text(
                text = stringResource(R.string.lumber_line_total, formattedCost),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Button(onClick = onAdd, modifier = Modifier.testTag("bf_add_tally_button")) {
            Icon(Icons.Outlined.Add, contentDescription = null)
            Spacer(Modifier.width(4.dp))
            Text(stringResource(R.string.action_add), maxLines = 1)
        }
    }
}

@Composable
private fun LumberTallyRow(item: LumberLineItem, unitSystem: UnitSystem, onDelete: () -> Unit) {
    val summary = BoardFootEngine.calculateItem(item)
    val dimText = DimensionFormatter.formatPair(item.lengthMm, item.widthMm, unitSystem)
    val speciesLabel = localizedSpeciesName(item.species)
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text =
                    stringResource(
                        R.string.lumber_tally_title,
                        item.label,
                        speciesLabel,
                        item.thicknessQuarters,
                    ),
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(R.string.lumber_tally_dims, dimText, item.quantity),
                    style = MonoDimensionStyle,
                    color = MaterialTheme.colorScheme.secondary,
                    maxLines = 1,
                )
                Text(
                    text =
                    String.format(
                        Locale.US,
                        stringResource(R.string.lumber_tally_summary),
                        summary.grossBoardFeet,
                        DimensionFormatter.formatCurrency(summary.estimatedCost),
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onDelete, modifier = Modifier.testTag("delete_lumber_${item.id}")) {
                Icon(
                    Icons.Outlined.DeleteOutline,
                    contentDescription = stringResource(R.string.cd_remove_lumber, item.label),
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FractionConverterCard() {
    var inputText by rememberSaveable { mutableStateOf("24 3/8") }
    var parseAsMetric by rememberSaveable { mutableStateOf(false) }

    val parsedMm =
        DimensionFormatter.parseToMm(
            raw = inputText,
            unitSystem = if (parseAsMetric) UnitSystem.METRIC else UnitSystem.IMPERIAL,
        ) ?: 0.0
    val (_, remNum, remDen) = DimensionFormatter.splitImperialSixteenths(parsedMm)
    val fractionRatio = if (remDen > 0) remNum.toFloat() / remDen.toFloat() else 0f
    val fieldLabel =
        stringResource(if (parseAsMetric) R.string.fraction_label_mm else R.string.fraction_label_in)

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth().testTag("fraction_converter_card"),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = stringResource(R.string.fraction_card_title),
                style = MaterialTheme.typography.titleLarge,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            @OptIn(ExperimentalLayoutApi::class)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                FilterChip(
                    selected = !parseAsMetric,
                    onClick = { parseAsMetric = false },
                    modifier = Modifier.testTag("fraction_mode_inches"),
                    label = {
                        Text(
                            stringResource(R.string.fraction_input_inches),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                )
                FilterChip(
                    selected = parseAsMetric,
                    onClick = { parseAsMetric = true },
                    modifier = Modifier.testTag("fraction_mode_mm"),
                    label = {
                        Text(
                            stringResource(R.string.fraction_input_mm),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                )
            }
            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                label = { Text(fieldLabel) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("fraction_input"),
            )
            FractionResultBox(parsedMm = parsedMm)
            RulerSixteenthGauge(fractionRatio = fractionRatio)
            FractionQuickChips(
                selectedInput = inputText.trim(),
                onSelect = { chip ->
                    parseAsMetric = false
                    inputText = chip
                },
            )
        }
    }
}

@Composable
private fun FractionResultBox(parsedMm: Double) {
    Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surface) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text =
                stringResource(
                    R.string.fraction_snap_result,
                    DimensionFormatter.formatDimension(parsedMm, UnitSystem.IMPERIAL),
                ),
                style = MonoMetricStyle,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text =
                stringResource(
                    R.string.fraction_decimal_metric,
                    formatDecimalInches(parsedMm),
                    DimensionFormatter.formatMillimeters(parsedMm),
                ),
                style = MonoDimensionStyle,
                color = MaterialTheme.colorScheme.secondary,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FractionQuickChips(selectedInput: String, onSelect: (String) -> Unit) {
    val quickChips = listOf("1/8", "3/16", "1/4", "3/8", "1/2", "5/8", "3/4", "7/8")
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        quickChips.forEach { chip ->
            FilterChip(
                selected = selectedInput == chip,
                onClick = { onSelect(chip) },
                modifier = Modifier.testTag("fraction_quick_${chip.replace('/', '_')}"),
                label = { Text("$chip\"") },
            )
        }
    }
}

@Composable
private fun RulerSixteenthGauge(fractionRatio: Float) {
    val tickColor = MaterialTheme.colorScheme.onSurfaceVariant
    val markerColor = MaterialTheme.colorScheme.primary
    Canvas(modifier = Modifier.fillMaxWidth().height(44.dp)) {
        val pad = 12f
        val span = (size.width - pad * 2f).coerceAtLeast(1f)
        drawLine(tickColor, Offset(pad, size.height - 6f), Offset(size.width - pad, size.height - 6f), 2f)
        for (i in 0..16) {
            val x = pad + (i / 16f) * span
            val tickHeight =
                when {
                    i % 8 == 0 -> 26f
                    i % 4 == 0 -> 20f
                    i % 2 == 0 -> 14f
                    else -> 9f
                }
            drawLine(tickColor, Offset(x, size.height - 6f), Offset(x, size.height - 6f - tickHeight), 2f)
        }
        val markerX = pad + fractionRatio.coerceIn(0f, 1f) * span
        drawLine(markerColor, Offset(markerX, 2f), Offset(markerX, size.height - 4f), 4f)
    }
}
