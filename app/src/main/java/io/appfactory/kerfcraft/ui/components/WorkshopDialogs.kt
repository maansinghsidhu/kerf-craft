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
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.kerfcraft.domain.engine.DimensionFormatter
import io.appfactory.kerfcraft.domain.engine.WorkshopTemplates
import io.appfactory.kerfcraft.domain.model.CutPart
import io.appfactory.kerfcraft.domain.model.EdgeBandingSpec
import io.appfactory.kerfcraft.domain.model.GrainDirection
import io.appfactory.kerfcraft.domain.model.OffcutItem
import io.appfactory.kerfcraft.domain.model.StockSheetPreset
import io.appfactory.kerfcraft.domain.model.UnitSystem

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PartEditorDialog(
    initialPart: CutPart?,
    unitSystem: UnitSystem,
    defaultGrainLock: GrainDirection,
    nextColorIndex: Int,
    onDismiss: () -> Unit,
    onSave: (CutPart) -> Unit,
) {
    var label by remember { mutableStateOf(initialPart?.label ?: "") }
    var lengthText by remember {
        mutableStateOf(
            initialPart?.let { DimensionFormatter.formatInputSeed(it.lengthMm, unitSystem) }
                ?: if (unitSystem == UnitSystem.IMPERIAL) "24 3/8" else "620",
        )
    }
    var widthText by remember {
        mutableStateOf(
            initialPart?.let { DimensionFormatter.formatInputSeed(it.widthMm, unitSystem) }
                ?: if (unitSystem == UnitSystem.IMPERIAL) "12" else "305",
        )
    }
    var qtyText by remember { mutableStateOf((initialPart?.quantity ?: 1).toString()) }
    var grain by remember { mutableStateOf(initialPart?.grainLock ?: defaultGrainLock) }
    var bandTop by remember { mutableStateOf(initialPart?.edgeBanding?.top ?: true) }
    var bandBottom by remember { mutableStateOf(initialPart?.edgeBanding?.bottom ?: false) }
    var bandLeft by remember { mutableStateOf(initialPart?.edgeBanding?.left ?: false) }
    var bandRight by remember { mutableStateOf(initialPart?.edgeBanding?.right ?: false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val unitHint = if (unitSystem == UnitSystem.IMPERIAL) "e.g. 24 3/8" else "e.g. 620"

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initialPart == null) "Add Cut Part" else "Edit Cut Part",
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("Part Label") },
                    placeholder = { Text("Drawer Front, Shelf...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("part_label_input"),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = lengthText,
                        onValueChange = { lengthText = it },
                        label = { Text("Length (${unitSystem.shortLabel})") },
                        placeholder = { Text(unitHint) },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("part_length_input"),
                    )
                    OutlinedTextField(
                        value = widthText,
                        onValueChange = { widthText = it },
                        label = { Text("Width (${unitSystem.shortLabel})") },
                        placeholder = { Text(unitHint) },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("part_width_input"),
                    )
                }
                OutlinedTextField(
                    value = qtyText,
                    onValueChange = { qtyText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Quantity") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("part_qty_input"),
                )
                Text("Grain Lock", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    GrainDirection.entries.forEach { option ->
                        FilterChip(
                            selected = grain == option,
                            onClick = { grain = option },
                            label = { Text(option.label, maxLines = 1) },
                        )
                    }
                }
                Text("Edge Banding", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = bandTop, onClick = { bandTop = !bandTop }, label = { Text("Top") })
                    FilterChip(selected = bandBottom, onClick = { bandBottom = !bandBottom }, label = { Text("Bottom") })
                    FilterChip(selected = bandLeft, onClick = { bandLeft = !bandLeft }, label = { Text("Left") })
                    FilterChip(selected = bandRight, onClick = { bandRight = !bandRight }, label = { Text("Right") })
                }
                if (errorText != null) {
                    Text(
                        text = errorText.orEmpty(),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                modifier = Modifier.testTag("part_save_button"),
                onClick = {
                    val lenMm = DimensionFormatter.parseToMm(lengthText, unitSystem)
                    val widMm = DimensionFormatter.parseToMm(widthText, unitSystem)
                    val qty = qtyText.toIntOrNull() ?: 0
                    if (lenMm == null || lenMm <= 0.0 || widMm == null || widMm <= 0.0 || qty <= 0) {
                        errorText = "Enter valid positive dimensions and quantity."
                    } else {
                        onSave(
                            CutPart(
                                id = initialPart?.id ?: 0L,
                                projectId = initialPart?.projectId ?: 0L,
                                label = label.trim().ifBlank { "Panel" },
                                lengthMm = lenMm,
                                widthMm = widMm,
                                quantity = qty.coerceAtMost(99),
                                grainLock = grain,
                                edgeBanding = EdgeBandingSpec(bandTop, bandBottom, bandLeft, bandRight),
                                colorIndex = initialPart?.colorIndex ?: nextColorIndex,
                            ),
                        )
                    }
                },
            ) { Text("Save Part") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
fun NewProjectDialog(
    onDismiss: () -> Unit,
    onCreate: (String, StockSheetPreset) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var selectedPreset by remember { mutableStateOf(WorkshopTemplates.standardSheets.first()) }

    AlertDialog(
        onDismissRequest = onDismiss,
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
                        onClick = { selectedPreset = preset },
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

@Composable
fun AddOffcutDialog(
    unitSystem: UnitSystem,
    onDismiss: () -> Unit,
    onAdd: (OffcutItem) -> Unit,
) {
    var label by remember { mutableStateOf("Shop Scrap") }
    var lengthText by remember { mutableStateOf(if (unitSystem == UnitSystem.IMPERIAL) "36" else "915") }
    var widthText by remember { mutableStateOf(if (unitSystem == UnitSystem.IMPERIAL) "18" else "457") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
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
                    Text(error.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val len = DimensionFormatter.parseToMm(lengthText, unitSystem)
                    val wid = DimensionFormatter.parseToMm(widthText, unitSystem)
                    if (len == null || len <= 0.0 || wid == null || wid <= 0.0) {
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
