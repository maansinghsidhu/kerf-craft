package io.appfactory.kerfcraft.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.kerfcraft.domain.engine.DimensionFormatter
import io.appfactory.kerfcraft.domain.engine.WorkshopTemplates
import io.appfactory.kerfcraft.domain.engine.formatDimensionInputSeed
import io.appfactory.kerfcraft.domain.model.CutPart
import io.appfactory.kerfcraft.domain.model.EdgeBandingSpec
import io.appfactory.kerfcraft.domain.model.GrainDirection
import io.appfactory.kerfcraft.domain.model.OffcutItem
import io.appfactory.kerfcraft.domain.model.StockSheetPreset
import io.appfactory.kerfcraft.domain.model.UnitSystem

private data class PartDraft(
    val label: String,
    val lengthText: String,
    val widthText: String,
    val qtyText: String,
    val grain: GrainDirection,
    val banding: EdgeBandingSpec,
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
): CutPart? {
    val lenMm = DimensionFormatter.parseToMm(draft.lengthText, unitSystem)
    val widMm = DimensionFormatter.parseToMm(draft.widthText, unitSystem)
    val qty = draft.qtyText.toIntOrNull() ?: 0
    val isValid = (lenMm ?: 0.0) > 0.0 && (widMm ?: 0.0) > 0.0 && qty > 0
    return if (isValid && lenMm != null && widMm != null) {
        CutPart(
            id = initialPart?.id ?: 0L,
            projectId = initialPart?.projectId ?: 0L,
            label = draft.label.trim().ifBlank { "Panel" },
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
) {
    val seed = initialDraft(initialPart, unitSystem, defaultGrainLock)
    var label by rememberSaveable(initialPart?.id) { mutableStateOf(seed.label) }
    var lengthText by rememberSaveable(initialPart?.id) { mutableStateOf(seed.lengthText) }
    var widthText by rememberSaveable(initialPart?.id) { mutableStateOf(seed.widthText) }
    var qtyText by rememberSaveable(initialPart?.id) { mutableStateOf(seed.qtyText) }
    var grain by rememberSaveable(initialPart?.id) { mutableStateOf(seed.grain) }
    var bandTop by rememberSaveable(initialPart?.id) { mutableStateOf(seed.banding.top) }
    var bandBottom by rememberSaveable(initialPart?.id) { mutableStateOf(seed.banding.bottom) }
    var bandLeft by rememberSaveable(initialPart?.id) { mutableStateOf(seed.banding.left) }
    var bandRight by rememberSaveable(initialPart?.id) { mutableStateOf(seed.banding.right) }
    var errorText by rememberSaveable(initialPart?.id) { mutableStateOf<String?>(null) }

    val draft =
        PartDraft(
            label = label,
            lengthText = lengthText,
            widthText = widthText,
            qtyText = qtyText,
            grain = grain,
            banding = EdgeBandingSpec(bandTop, bandBottom, bandLeft, bandRight),
        )

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.semantics { testTagsAsResourceId = true },
        title = {
            Text(
                text = if (initialPart == null) "Add Cut Part" else "Edit Cut Part",
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        text = {
            PartEditorForm(
                draft = draft,
                unitSystem = unitSystem,
                errorText = errorText,
                onChange = { next ->
                    label = next.label
                    lengthText = next.lengthText
                    widthText = next.widthText
                    qtyText = next.qtyText
                    grain = next.grain
                    bandTop = next.banding.top
                    bandBottom = next.banding.bottom
                    bandLeft = next.banding.left
                    bandRight = next.banding.right
                },
            )
        },
        confirmButton = {
            TextButton(
                modifier = Modifier.testTag("part_save_button"),
                onClick = {
                    val part = buildValidatedPart(draft, initialPart, unitSystem, nextColorIndex)
                    if (part == null) {
                        errorText = "Enter valid positive dimensions and quantity."
                    } else {
                        onSave(part)
                    }
                },
            ) { Text("Save Part") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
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
    val unitHint = if (unitSystem == UnitSystem.IMPERIAL) "e.g. 24 3/8" else "e.g. 620"
    Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        OutlinedTextField(
            value = draft.label,
            onValueChange = { onChange(draft.copy(label = it)) },
            label = { Text("Part Label") },
            placeholder = { Text("Drawer Front, Shelf...") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("part_label_input"),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = draft.lengthText,
                onValueChange = { onChange(draft.copy(lengthText = it)) },
                label = { Text("Length (${unitSystem.shortLabel})") },
                placeholder = { Text(unitHint) },
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("part_length_input"),
            )
            OutlinedTextField(
                value = draft.widthText,
                onValueChange = { onChange(draft.copy(widthText = it)) },
                label = { Text("Width (${unitSystem.shortLabel})") },
                placeholder = { Text(unitHint) },
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("part_width_input"),
            )
        }
        OutlinedTextField(
            value = draft.qtyText,
            onValueChange = { onChange(draft.copy(qtyText = it.filter(Char::isDigit))) },
            label = { Text("Quantity") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("part_qty_input"),
        )
        Text("Grain Lock", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            GrainDirection.entries.forEach { option ->
                FilterChip(
                    selected = draft.grain == option,
                    onClick = { onChange(draft.copy(grain = option)) },
                    label = { Text(option.label, maxLines = 1) },
                )
            }
        }
        Text("Edge Banding", style = MaterialTheme.typography.labelLarge)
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
            label = { Text("Top") },
        )
        FilterChip(
            selected = banding.bottom,
            onClick = { onChange(banding.copy(bottom = !banding.bottom)) },
            label = { Text("Bottom") },
        )
        FilterChip(
            selected = banding.left,
            onClick = { onChange(banding.copy(left = !banding.left)) },
            label = { Text("Left") },
        )
        FilterChip(
            selected = banding.right,
            onClick = { onChange(banding.copy(right = !banding.right)) },
            label = { Text("Right") },
        )
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun NewProjectDialog(onDismiss: () -> Unit, onCreate: (String, StockSheetPreset) -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    var selectedPresetId by rememberSaveable { mutableStateOf(WorkshopTemplates.standardSheets.first().id) }
    val selectedPreset =
        WorkshopTemplates.standardSheets.firstOrNull { it.id == selectedPresetId }
            ?: WorkshopTemplates.standardSheets.first()

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.semantics { testTagsAsResourceId = true },
        title = { Text("New Cut Project", maxLines = 1) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Project Name") },
                    placeholder = { Text("Kitchen Pantry Carcass") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("new_project_name_input"),
                )
                Text("Stock Sheet Preset", style = MaterialTheme.typography.labelLarge)
                WorkshopTemplates.standardSheets.forEach { preset ->
                    FilterChip(
                        selected = selectedPreset.id == preset.id,
                        onClick = { selectedPresetId = preset.id },
                        label = { Text(preset.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                modifier = Modifier.testTag("new_project_confirm_button"),
                onClick = { onCreate(name.ifBlank { "Shop Cut List" }, selectedPreset) },
            ) { Text("Create") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun AddOffcutDialog(unitSystem: UnitSystem, onDismiss: () -> Unit, onAdd: (OffcutItem) -> Unit) {
    var label by rememberSaveable { mutableStateOf("Shop Scrap") }
    var lengthText by rememberSaveable(unitSystem) {
        mutableStateOf(if (unitSystem == UnitSystem.IMPERIAL) "36" else "915")
    }
    var widthText by rememberSaveable(unitSystem) {
        mutableStateOf(if (unitSystem == UnitSystem.IMPERIAL) "18" else "457")
    }
    var error by rememberSaveable { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.semantics { testTagsAsResourceId = true },
        title = { Text("Add Shop Offcut", maxLines = 1) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("Label") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = lengthText,
                        onValueChange = { lengthText = it },
                        label = { Text("Length (${unitSystem.shortLabel})") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = widthText,
                        onValueChange = { widthText = it },
                        label = { Text("Width (${unitSystem.shortLabel})") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                if (error != null) {
                    Text(
                        text = error.orEmpty(),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val len = DimensionFormatter.parseToMm(lengthText, unitSystem)
                    val wid = DimensionFormatter.parseToMm(widthText, unitSystem)
                    val valid = (len ?: 0.0) > 0.0 && (wid ?: 0.0) > 0.0
                    if (!valid || len == null || wid == null) {
                        error = "Enter valid dimensions."
                    } else {
                        onAdd(
                            OffcutItem(
                                label = label.trim().ifBlank { "Offcut" },
                                materialName = "3/4\" Plywood",
                                lengthMm = len,
                                widthMm = wid,
                            ),
                        )
                    }
                },
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
