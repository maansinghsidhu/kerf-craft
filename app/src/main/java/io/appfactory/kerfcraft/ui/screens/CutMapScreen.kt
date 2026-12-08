package io.appfactory.kerfcraft.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.kerfcraft.R
import io.appfactory.kerfcraft.domain.engine.DimensionFormatter
import io.appfactory.kerfcraft.domain.engine.WorkshopTemplates
import io.appfactory.kerfcraft.domain.model.CutPart
import io.appfactory.kerfcraft.domain.model.CutPlanResult
import io.appfactory.kerfcraft.domain.model.CutProject
import io.appfactory.kerfcraft.domain.model.PlacedPart
import io.appfactory.kerfcraft.domain.model.StockSheetPreset
import io.appfactory.kerfcraft.domain.model.UnitSystem
import io.appfactory.kerfcraft.ui.WorkshopUiState
import io.appfactory.kerfcraft.ui.components.CutMapCanvasCard
import io.appfactory.kerfcraft.ui.components.NewProjectDialog
import io.appfactory.kerfcraft.ui.components.PartEditorDialog
import io.appfactory.kerfcraft.ui.components.localizedEdgeBandingSummary
import io.appfactory.kerfcraft.ui.components.localizedStockPresetName
import io.appfactory.kerfcraft.ui.theme.MonoDimensionStyle
import io.appfactory.kerfcraft.ui.theme.MonoMetricStyle
import java.util.Locale

@Composable
fun CutMapScreen(
    state: WorkshopUiState,
    openNewProjectOnLaunch: Boolean,
    onConsumedNewProjectTrigger: () -> Unit,
    onSelectProject: (Long) -> Unit,
    onCreateProject: (String, StockSheetPreset) -> Unit,
    onApplyPreset: (StockSheetPreset) -> Unit,
    onSetEditingPartId: (Long?) -> Unit,
    onSavePart: (CutPart) -> Unit,
    onDeletePart: (Long) -> Unit,
    onSelectSheet: (Int) -> Unit,
    onSelectPlacedPart: (PlacedPart?) -> Unit,
    onDismissOnboarding: () -> Unit,
    onExportText: () -> Unit,
    onExportCsv: () -> Unit,
    onExportPdf: () -> Unit,
    onExportPng: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showNewProjectDialog by rememberSaveable { mutableStateOf(false) }
    var showAddPartDialog by rememberSaveable { mutableStateOf(false) }
    val editingPart = state.editingPartId?.let { id -> state.parts.firstOrNull { it.id == id } }

    LaunchedEffect(state.isLoading, state.editingPartId, editingPart) {
        if (!state.isLoading && state.editingPartId != null && editingPart == null) {
            onSetEditingPartId(null)
        }
    }

    LaunchedEffect(openNewProjectOnLaunch) {
        if (openNewProjectOnLaunch && !showNewProjectDialog) {
            showNewProjectDialog = true
            onConsumedNewProjectTrigger()
        }
    }

    CutMapListBody(
        state = state,
        onSelectProject = onSelectProject,
        onNewProjectClick = { showNewProjectDialog = true },
        onApplyPreset = onApplyPreset,
        onAddPartClick = { showAddPartDialog = true },
        onEditPart = { onSetEditingPartId(it.id) },
        onDeletePart = onDeletePart,
        onSelectSheet = onSelectSheet,
        onSelectPlacedPart = onSelectPlacedPart,
        onDismissOnboarding = onDismissOnboarding,
        onExportText = onExportText,
        onExportCsv = onExportCsv,
        onExportPdf = onExportPdf,
        onExportPng = onExportPng,
        modifier = modifier,
    )

    if (showNewProjectDialog) {
        NewProjectDialog(
            onDismiss = { showNewProjectDialog = false },
            onCreate = { name, preset ->
                showNewProjectDialog = false
                onCreateProject(name, preset)
            },
        )
    }

    val keepEditingMounted = state.editingPartId != null && (editingPart != null || state.isLoading)
    if (showAddPartDialog || keepEditingMounted) {
        PartEditorDialog(
            initialPart = editingPart,
            partKey = state.editingPartId,
            unitSystem = state.preferences.unitSystem,
            defaultGrainLock = state.preferences.defaultGrainLock,
            nextColorIndex = state.parts.size % 6,
            onDismiss = {
                showAddPartDialog = false
                onSetEditingPartId(null)
            },
            onSave = { saved ->
                showAddPartDialog = false
                onSetEditingPartId(null)
                onSavePart(saved)
            },
        )
    }
}

@Composable
private fun CutMapListBody(
    state: WorkshopUiState,
    onSelectProject: (Long) -> Unit,
    onNewProjectClick: () -> Unit,
    onApplyPreset: (StockSheetPreset) -> Unit,
    onAddPartClick: () -> Unit,
    onEditPart: (CutPart) -> Unit,
    onDeletePart: (Long) -> Unit,
    onSelectSheet: (Int) -> Unit,
    onSelectPlacedPart: (PlacedPart?) -> Unit,
    onDismissOnboarding: () -> Unit,
    onExportText: () -> Unit,
    onExportCsv: () -> Unit,
    onExportPdf: () -> Unit,
    onExportPng: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val unitSystem = state.preferences.unitSystem
    val activeProject = state.activeProject
    val plan = state.plan
    val activeSheet = plan?.sheets?.getOrNull(state.selectedSheetIndex)

    LazyColumn(
        modifier = modifier.fillMaxSize().testTag("cutmap_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (!state.preferences.onboardingDismissed) {
            item(key = "onboarding_banner") { WorkshopWelcomeBanner(onDismiss = onDismissOnboarding) }
        }
        item(key = "project_selector") {
            ProjectSelectorBar(
                projects = state.projects,
                activeProjectId = activeProject?.id,
                onSelectProject = onSelectProject,
                onNewProjectClick = onNewProjectClick,
            )
        }
        if (activeProject != null && plan != null) {
            item(key = "kpi_strip") { CutPlanKpiRow(plan = plan, project = activeProject, unitSystem = unitSystem) }
        }
        item(key = "stock_presets") {
            StockPresetStrip(activeMaterial = activeProject?.materialName, onApplyPreset = onApplyPreset)
        }
        if (plan != null && plan.sheets.isNotEmpty() && activeSheet != null) {
            if (plan.sheets.size > 1) {
                item(key = "sheet_tabs") {
                    SheetPaginationStrip(plan.sheets.size, state.selectedSheetIndex, onSelectSheet)
                }
            }
            item(key = "canvas_blueprint") {
                CutMapCanvasCard(
                    sheet = activeSheet,
                    unitSystem = unitSystem,
                    edgeTrimMm = activeProject?.edgeTrimMm ?: 0.0,
                    selectedPart = state.selectedPlacedPart,
                    onSelectPart = onSelectPlacedPart,
                    hapticsEnabled = state.preferences.hapticsEnabled,
                )
            }
            item(key = "export_bar") {
                ExportActionStrip(state.isPro, onExportText, onExportCsv, onExportPdf, onExportPng)
            }
        } else if (!state.isLoading && state.parts.isEmpty()) {
            item(key = "empty_blueprint") { EmptyCutListCard(onAddPart = onAddPartClick) }
        }
        if (plan != null && plan.unplacedParts.isNotEmpty()) {
            item(key = "unplaced_warning") {
                UnplacedPartsWarningCard(
                    unplacedCount = plan.unplacedParts.size,
                    firstLabel = plan.unplacedParts.first().label,
                )
            }
        }
        item(key = "parts_header") {
            PartsSectionHeader(totalCount = state.parts.sumOf { it.quantity }, onAddPart = onAddPartClick)
        }
        items(items = state.parts, key = { it.id }) { part ->
            PartListItemCard(part, unitSystem, onEdit = { onEditPart(part) }, onDelete = { onDeletePart(part.id) })
        }
        item(key = "bottom_spacer") { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun PartsSectionHeader(totalCount: Int, onAddPart: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = stringResource(R.string.cutmap_parts_header, totalCount),
            style = MaterialTheme.typography.titleLarge,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Button(onClick = onAddPart, modifier = Modifier.testTag("add_part_button")) {
            Icon(Icons.Outlined.Add, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.cutmap_add_part), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun WorkshopWelcomeBanner(onDismiss: () -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = Modifier.fillMaxWidth().testTag("onboarding_banner"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.cutmap_welcome_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(R.string.cutmap_welcome_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(onClick = onDismiss, modifier = Modifier.testTag("dismiss_onboarding_button")) {
                Icon(
                    Icons.Outlined.Close,
                    contentDescription = stringResource(R.string.cd_dismiss_welcome),
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        }
    }
}

@Composable
private fun ProjectSelectorBar(
    projects: List<CutProject>,
    activeProjectId: Long?,
    onSelectProject: (Long) -> Unit,
    onNewProjectClick: () -> Unit,
) {
    val listState = rememberLazyListState()
    var anchoredInitialList by remember { mutableStateOf(false) }
    LaunchedEffect(projects.size) {
        if (!anchoredInitialList && projects.isNotEmpty()) {
            listState.scrollToItem(0)
            anchoredInitialList = true
        }
    }
    LazyRow(state = listState, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(projects, key = { it.id }) { project ->
            FilterChip(
                selected = project.id == activeProjectId,
                onClick = { onSelectProject(project.id) },
                label = { Text(project.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                modifier = Modifier.testTag("project_chip_${project.id}"),
            )
        }
        item(key = "new_project_chip") {
            AssistChip(
                onClick = onNewProjectClick,
                label = {
                    Text(stringResource(R.string.cutmap_new_project), maxLines = 1, overflow = TextOverflow.Ellipsis)
                },
                leadingIcon = { Icon(Icons.Outlined.Add, contentDescription = null) },
                modifier = Modifier.testTag("new_project_chip"),
            )
        }
    }
}

@Composable
private fun CutPlanKpiRow(plan: CutPlanResult, project: CutProject, unitSystem: UnitSystem) {
    val highFontScale = LocalDensity.current.fontScale >= 1.25f
    if (highFontScale) {
        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                KpiTile(
                    label = stringResource(R.string.kpi_sheets),
                    value = "${plan.sheets.size}",
                    accent = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f).testTag("kpi_sheets"),
                )
                KpiTile(
                    label = stringResource(R.string.kpi_yield),
                    value = String.format(Locale.US, "%.1f%%", plan.yieldPercent),
                    accent = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.weight(1f).testTag("kpi_yield"),
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                KpiTile(
                    label = stringResource(R.string.kpi_waste),
                    value = String.format(Locale.US, "%.1f%%", plan.wastePercent),
                    accent = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f).testTag("kpi_waste"),
                )
                KpiTile(
                    label = stringResource(R.string.kpi_kerf),
                    value = DimensionFormatter.formatKerf(project.kerfMm, unitSystem),
                    accent = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f).testTag("kpi_kerf"),
                )
            }
        }
    } else {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KpiTile(
                label = stringResource(R.string.kpi_sheets),
                value = "${plan.sheets.size}",
                accent = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f).testTag("kpi_sheets"),
            )
            KpiTile(
                label = stringResource(R.string.kpi_yield),
                value = String.format(Locale.US, "%.1f%%", plan.yieldPercent),
                accent = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.weight(1f).testTag("kpi_yield"),
            )
            KpiTile(
                label = stringResource(R.string.kpi_waste),
                value = String.format(Locale.US, "%.1f%%", plan.wastePercent),
                accent = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.weight(1f).testTag("kpi_waste"),
            )
            KpiTile(
                label = stringResource(R.string.kpi_kerf),
                value = DimensionFormatter.formatKerf(project.kerfMm, unitSystem),
                accent = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f).testTag("kpi_kerf"),
            )
        }
    }
}

@Composable
private fun KpiTile(label: String, value: String, accent: androidx.compose.ui.graphics.Color, modifier: Modifier) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = value,
                style = MonoMetricStyle.copy(fontSize = MaterialTheme.typography.titleMedium.fontSize),
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun StockPresetStrip(activeMaterial: String?, onApplyPreset: (StockSheetPreset) -> Unit) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(WorkshopTemplates.standardSheets, key = { it.id }) { preset ->
            FilterChip(
                selected = activeMaterial == preset.name,
                onClick = { onApplyPreset(preset) },
                label = { Text(localizedStockPresetName(preset), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                modifier = Modifier.testTag("preset_${preset.id}"),
            )
        }
    }
}

@Composable
private fun SheetPaginationStrip(sheetCount: Int, selectedIndex: Int, onSelectSheet: (Int) -> Unit) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        itemsIndexed((0 until sheetCount).toList()) { idx, _ ->
            FilterChip(
                selected = idx == selectedIndex,
                onClick = { onSelectSheet(idx) },
                label = { Text(stringResource(R.string.cutmap_sheet_tab, idx + 1), maxLines = 1) },
                modifier = Modifier.testTag("sheet_tab_${idx + 1}"),
            )
        }
    }
}

@Composable
private fun ExportActionStrip(
    isPro: Boolean,
    onExportText: () -> Unit,
    onExportCsv: () -> Unit,
    onExportPdf: () -> Unit,
    onExportPng: () -> Unit,
) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            AssistChip(
                onClick = onExportText,
                label = { Text(stringResource(R.string.export_txt), maxLines = 1) },
                leadingIcon = { Icon(Icons.Outlined.Description, contentDescription = null) },
                modifier = Modifier.testTag("export_txt_button"),
            )
        }
        item {
            AssistChip(
                onClick = onExportCsv,
                label = { Text(stringResource(R.string.export_csv), maxLines = 1) },
                leadingIcon = { Icon(Icons.Outlined.TableChart, contentDescription = null) },
                modifier = Modifier.testTag("export_csv_button"),
            )
        }
        item {
            AssistChip(
                onClick = onExportPdf,
                label = {
                    Text(
                        stringResource(if (isPro) R.string.export_pdf_pro else R.string.export_pdf_locked),
                        maxLines = 1,
                    )
                },
                leadingIcon = { Icon(Icons.Outlined.PictureAsPdf, contentDescription = null) },
                modifier = Modifier.testTag("export_pdf_button"),
            )
        }
        item {
            AssistChip(
                onClick = onExportPng,
                label = {
                    Text(
                        stringResource(if (isPro) R.string.export_png_pro else R.string.export_png_locked),
                        maxLines = 1,
                    )
                },
                leadingIcon = { Icon(Icons.Outlined.Image, contentDescription = null) },
                modifier = Modifier.testTag("export_png_button"),
            )
        }
    }
}

@Composable
private fun UnplacedPartsWarningCard(unplacedCount: Int, firstLabel: String) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.errorContainer,
        modifier = Modifier.fillMaxWidth().testTag("unplaced_parts_warning"),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                Icons.Outlined.WarningAmber,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onErrorContainer,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.unplaced_warning_title, unplacedCount),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(R.string.unplaced_warning_body, firstLabel),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun EmptyCutListCard(onAddPart: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().testTag("empty_cutlist_card"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(R.string.empty_cutlist_title),
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(R.string.empty_cutlist_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(onClick = onAddPart, modifier = Modifier.testTag("empty_add_part_button")) {
                Icon(Icons.Outlined.Add, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.cutmap_add_first_part))
            }
        }
    }
}

@Composable
private fun PartListItemCard(part: CutPart, unitSystem: UnitSystem, onEdit: () -> Unit, onDelete: () -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.part_quantity_suffix, part.label, part.quantity),
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = DimensionFormatter.formatPair(part.lengthMm, part.widthMm, unitSystem),
                    style = MonoDimensionStyle,
                    color = MaterialTheme.colorScheme.secondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text =
                    stringResource(
                        R.string.part_grain_banding,
                        stringResource(part.grainLock.labelRes),
                        localizedEdgeBandingSummary(part.edgeBanding),
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(onClick = onEdit, modifier = Modifier.testTag("edit_part_${part.id}")) {
                Icon(Icons.Outlined.Edit, contentDescription = stringResource(R.string.cd_edit_part, part.label))
            }
            IconButton(onClick = onDelete, modifier = Modifier.testTag("delete_part_${part.id}")) {
                Icon(
                    Icons.Outlined.DeleteOutline,
                    contentDescription = stringResource(R.string.cd_delete_part, part.label),
                )
            }
        }
    }
}
