package io.appfactory.kerfcraft.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import io.appfactory.kerfcraft.R
import io.appfactory.kerfcraft.domain.engine.DimensionFormatter
import io.appfactory.kerfcraft.domain.engine.WorkshopTemplates
import io.appfactory.kerfcraft.domain.engine.formatDimensionInputSeed
import io.appfactory.kerfcraft.domain.model.CutPart
import io.appfactory.kerfcraft.domain.model.EdgeBandingSpec
import io.appfactory.kerfcraft.domain.model.GrainDirection
import io.appfactory.kerfcraft.domain.model.OffcutItem
import io.appfactory.kerfcraft.domain.model.StockSheetPreset
import io.appfactory.kerfcraft.domain.model.UnitSystem
import java.util.Locale

private data class PartDraft(
    val label: String,
    val lengthText: String,
    val widthText: String,
    val qtyText: String,
    val grain: GrainDirection,
    val banding: EdgeBandingSpec,
)

private val PartDraftSaver =
    listSaver<PartDraft, Any>(
        save = { d ->
            listOf(
                d.label,
                d.lengthText,
                d.widthText,
                d.qtyText,
                d.grain.name,
                d.banding.top,
                d.banding.bottom,
                d.banding.left,
                d.banding.right,
            )
        },
        restore = { items ->
            PartDraft(
                label = items[0] as String,
                lengthText = items[1] as String,
                widthText = items[2] as String,
                qtyText = items[3] as String,
                grain = GrainDirection.valueOf(items[4] as String),
                banding =
                EdgeBandingSpec(
                    top = items[5] as Boolean,
                    bottom = items[6] as Boolean,
                    left = items[7] as Boolean,
                    right = items[8] as Boolean,
                ),
            )
        },
    )

private fun initialDraft(initialPart: CutPart?, unitSystem: UnitSystem, defaultGrain: GrainDirection): PartDraft {
    val defaultLen = if (unitSystem == UnitSystem.IMPERIAL) "24 3/8" else "620"
    val defaultWid = if (unitSystem == UnitSystem.IMPERIAL) "12" else "305"
    return PartDraft(
        label = initialPart?.label.orEmpty(),
        lengthText = initialPart?.let { formatDimensionInputSeed(it.lengthMm, unitSystem) } ?: defaultLen,
        widthText = initialPart?.let { formatDimensionInputSeed(it.widthMm, unitSystem) } ?: defaultWid,
        qtyText = (initialPart?.quantity ?: 1).toString(),
        grain = initialPart?.grainLock ?: defaultGrain,
        banding = initialPart?.edgeBanding ?: EdgeBandingSpec(top = true),
    )
}

private fun buildValidatedPart(
    draft: PartDraft,
    initialPart: CutPart?,
    unitSystem: UnitSystem,
    nextColorIndex: Int,
    defaultLabel: String,
): CutPart? {
    val lenMm = DimensionFormatter.parseToMm(draft.lengthText, unitSystem)
    val widMm = DimensionFormatter.parseToMm(draft.widthText, unitSystem)
    val qty = draft.qtyText.toIntOrNull() ?: 0
    val isValid = (lenMm ?: 0.0) > 0.0 && (widMm ?: 0.0) > 0.0 && qty > 0
    return if (isValid && lenMm != null && widMm != null) {
        CutPart(
            id = initialPart?.id ?: 0L,
            projectId = initialPart?.projectId ?: 0L,
            label = draft.label.trim().ifBlank { defaultLabel },
            lengthMm = lenMm,
            widthMm = widMm,
            quantity = qty.coerceAtMost(99),
            grainLock = draft.grain,
            edgeBanding = draft.banding,
            colorIndex = initialPart?.colorIndex ?: nextColorIndex,
        )
    } else {
        null
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun PartEditorDialog(
    initialPart: CutPart?,
    unitSystem: UnitSystem,
    defaultGrainLock: GrainDirection,
    nextColorIndex: Int,
    onDismiss: () -> Unit,
    onSave: (CutPart) -> Unit,
    partKey: Long? = initialPart?.id,
) {
    val context = LocalContext.current
    var draft by rememberSaveable(partKey, stateSaver = PartDraftSaver) {
        mutableStateOf(initialDraft(initialPart, unitSystem, defaultGrainLock))
    }
    var errorText by rememberSaveable(partKey) { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(decorFitsSystemWindows = false),
        modifier = Modifier.systemBarsPadding().imePadding().semantics { testTagsAsResourceId = true },
        title = {
            Text(
                text =
                stringResource(
                    if (initialPart == null) R.string.dialog_add_part_title else R.string.dialog_edit_part_title,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        text = {
            PartEditorForm(
                draft = draft,
                unitSystem = unitSystem,
                errorText = errorText,
                onChange = { draft = it },
            )
        },
        confirmButton = {
            TextButton(
                modifier = Modifier.testTag("part_save_button"),
                onClick = {
                    val part =
                        buildValidatedPart(
                            draft = draft,
                            initialPart = initialPart,
                            unitSystem = unitSystem,
                            nextColorIndex = nextColorIndex,
                            defaultLabel = context.getString(R.string.dialog_part_default_label),
                        )
                    if (part == null) {
                        errorText = context.getString(R.string.dialog_part_validation_error)
                    } else {
                        onSave(part)
                    }
                },
            ) { Text(stringResource(R.string.dialog_save_part)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.testTag("part_cancel_button")) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PartEditorForm(
    draft: PartDraft,
    unitSystem: UnitSystem,
    errorText: String?,
    onChange: (PartDraft) -> Unit,
) {
    val unitHint =
        stringResource(if (unitSystem == UnitSystem.IMPERIAL) R.string.hint_imperial else R.string.hint_metric)
    val unitShort = stringResource(unitSystem.shortLabelRes)
    Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        OutlinedTextField(
            value = draft.label,
            onValueChange = { onChange(draft.copy(label = it)) },
            label = { Text(stringResource(R.string.label_part_label)) },
            placeholder = { Text(stringResource(R.string.placeholder_part_label)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("part_label_input"),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = draft.lengthText,
                onValueChange = { onChange(draft.copy(lengthText = it)) },
                label = { Text(stringResource(R.string.label_length_unit, unitShort)) },
                placeholder = { Text(unitHint) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("part_length_input"),
            )
            OutlinedTextField(
                value = draft.widthText,
                onValueChange = { onChange(draft.copy(widthText = it)) },
                label = { Text(stringResource(R.string.label_width_unit, unitShort)) },
                placeholder = { Text(unitHint) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("part_width_input"),
            )
        }
        OutlinedTextField(
            value = draft.qtyText,
            onValueChange = { onChange(draft.copy(qtyText = it.filter(Char::isDigit))) },
            label = { Text(stringResource(R.string.label_quantity)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("part_qty_input"),
        )
        Text(stringResource(R.string.label_grain_lock), style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            GrainDirection.entries.forEach { option ->
                FilterChip(
                    selected = draft.grain == option,
                    onClick = { onChange(draft.copy(grain = option)) },
                    modifier = Modifier.testTag("part_grain_${option.name.lowercase(Locale.US)}"),
                    label = { Text(stringResource(option.labelRes), maxLines = 1) },
                )
            }
        }
        Text(stringResource(R.string.label_edge_banding), style = MaterialTheme.typography.labelLarge)
        EdgeBandingChips(
            banding = draft.banding,
            onChange = { onChange(draft.copy(banding = it)) },
        )
        if (errorText != null) {
            Text(text = errorText, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EdgeBandingChips(banding: EdgeBandingSpec, onChange: (EdgeBandingSpec) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        FilterChip(
            selected = banding.top,
            onClick = { onChange(banding.copy(top = !banding.top)) },
            modifier = Modifier.testTag("part_edge_top"),
            label = { Text(stringResource(R.string.edge_top)) },
        )
        FilterChip(
            selected = banding.bottom,
            onClick = { onChange(banding.copy(bottom = !banding.bottom)) },
            modifier = Modifier.testTag("part_edge_bottom"),
            label = { Text(stringResource(R.string.edge_bottom)) },
        )
        FilterChip(
            selected = banding.left,
            onClick = { onChange(banding.copy(left = !banding.left)) },
            modifier = Modifier.testTag("part_edge_left"),
            label = { Text(stringResource(R.string.edge_left)) },
        )
        FilterChip(
            selected = banding.right,
            onClick = { onChange(banding.copy(right = !banding.right)) },
            modifier = Modifier.testTag("part_edge_right"),
            label = { Text(stringResource(R.string.edge_right)) },
        )
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun NewProjectDialog(onDismiss: () -> Unit, onCreate: (String, StockSheetPreset) -> Unit) {
    val defaultName = stringResource(R.string.default_new_project_name)
    var name by rememberSaveable { mutableStateOf("") }
    var selectedPresetId by rememberSaveable { mutableStateOf(WorkshopTemplates.standardSheets.first().id) }
    val selectedPreset =
        WorkshopTemplates.standardSheets.firstOrNull { it.id == selectedPresetId }
            ?: WorkshopTemplates.standardSheets.first()

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(decorFitsSystemWindows = false),
        modifier = Modifier.systemBarsPadding().imePadding().semantics { testTagsAsResourceId = true },
        title = { Text(stringResource(R.string.dialog_new_project_title), maxLines = 1) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.label_project_name)) },
                    placeholder = { Text(stringResource(R.string.placeholder_project_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("new_project_name_input"),
                )
                Text(stringResource(R.string.label_stock_sheet_preset), style = MaterialTheme.typography.labelLarge)
                WorkshopTemplates.standardSheets.forEach { preset ->
                    FilterChip(
                        selected = selectedPreset.id == preset.id,
                        onClick = { selectedPresetId = preset.id },
                        label = {
                            Text(localizedStockPresetName(preset), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        },
                        modifier = Modifier.fillMaxWidth().testTag("new_project_preset_${preset.id}"),
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                modifier = Modifier.testTag("new_project_confirm_button"),
                onClick = { onCreate(name.ifBlank { defaultName }, selectedPreset) },
            ) { Text(stringResource(R.string.action_create)) }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("new_project_cancel_button"),
            ) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun AddOffcutDialog(unitSystem: UnitSystem, onDismiss: () -> Unit, onAdd: (OffcutItem) -> Unit) {
    val context = LocalContext.current
    val initialLabel = stringResource(R.string.default_offcut_label)
    var label by rememberSaveable { mutableStateOf(initialLabel) }
    var lastUnit by rememberSaveable { mutableStateOf(unitSystem) }
    var lengthText by rememberSaveable {
        mutableStateOf(if (unitSystem == UnitSystem.IMPERIAL) "36" else "915")
    }
    var widthText by rememberSaveable {
        mutableStateOf(if (unitSystem == UnitSystem.IMPERIAL) "18" else "457")
    }
    LaunchedEffect(unitSystem) {
        if (lastUnit != unitSystem) {
            if (lengthText == (if (lastUnit == UnitSystem.IMPERIAL) "36" else "915")) {
                lengthText = if (unitSystem == UnitSystem.IMPERIAL) "36" else "915"
            }
            if (widthText == (if (lastUnit == UnitSystem.IMPERIAL) "18" else "457")) {
                widthText = if (unitSystem == UnitSystem.IMPERIAL) "18" else "457"
            }
            lastUnit = unitSystem
        }
    }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    val unitShort = stringResource(unitSystem.shortLabelRes)

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(decorFitsSystemWindows = false),
        modifier = Modifier.systemBarsPadding().imePadding().semantics { testTagsAsResourceId = true },
        title = { Text(stringResource(R.string.dialog_add_offcut_title), maxLines = 1) },
        text = {
            AddOffcutForm(
                label = label,
                lengthText = lengthText,
                widthText = widthText,
                unitShort = unitShort,
                error = error,
                onLabelChange = { label = it },
                onLengthChange = { lengthText = it },
                onWidthChange = { widthText = it },
            )
        },
        confirmButton = {
            TextButton(
                modifier = Modifier.testTag("offcut_save_button"),
                onClick = {
                    val item = buildValidatedOffcut(context, label, lengthText, widthText, unitSystem)
                    if (item == null) {
                        error = context.getString(R.string.dialog_offcut_validation_error)
                    } else {
                        onAdd(item)
                    }
                },
            ) { Text(stringResource(R.string.action_save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.testTag("offcut_cancel_button")) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

private fun buildValidatedOffcut(
    context: android.content.Context,
    label: String,
    lengthText: String,
    widthText: String,
    unitSystem: UnitSystem,
): OffcutItem? {
    val len = DimensionFormatter.parseToMm(lengthText, unitSystem)
    val wid = DimensionFormatter.parseToMm(widthText, unitSystem)
    val valid = (len ?: 0.0) > 0.0 && (wid ?: 0.0) > 0.0
    if (!valid || len == null || wid == null) return null
    val fallbackLabel = context.getString(R.string.default_offcut_fallback_label)
    return OffcutItem(
        label = label.trim().ifBlank { fallbackLabel },
        materialName = context.getString(R.string.default_offcut_material),
        lengthMm = len,
        widthMm = wid,
    )
}

@Composable
private fun AddOffcutForm(
    label: String,
    lengthText: String,
    widthText: String,
    unitShort: String,
    error: String?,
    onLabelChange: (String) -> Unit,
    onLengthChange: (String) -> Unit,
    onWidthChange: (String) -> Unit,
) {
    Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        OutlinedTextField(
            value = label,
            onValueChange = onLabelChange,
            label = { Text(stringResource(R.string.label_generic)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("offcut_label_input"),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = lengthText,
                onValueChange = onLengthChange,
                label = { Text(stringResource(R.string.label_length_unit, unitShort)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("offcut_length_input"),
            )
            OutlinedTextField(
                value = widthText,
                onValueChange = onWidthChange,
                label = { Text(stringResource(R.string.label_width_unit, unitShort)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("offcut_width_input"),
            )
        }
        if (error != null) {
            Text(text = error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
    }
}
