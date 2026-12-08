package io.appfactory.kerfcraft.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Recycling
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.kerfcraft.R
import io.appfactory.kerfcraft.domain.engine.DimensionFormatter
import io.appfactory.kerfcraft.domain.model.AdvisorRecommendation
import io.appfactory.kerfcraft.domain.model.CutPlanResult
import io.appfactory.kerfcraft.domain.model.CutStep
import io.appfactory.kerfcraft.domain.model.CutStepKind
import io.appfactory.kerfcraft.domain.model.OffcutItem
import io.appfactory.kerfcraft.domain.model.OffcutRect
import io.appfactory.kerfcraft.domain.model.UnitSystem
import io.appfactory.kerfcraft.ui.ShopSubTab
import io.appfactory.kerfcraft.ui.WorkshopUiState
import io.appfactory.kerfcraft.ui.components.AddOffcutDialog
import io.appfactory.kerfcraft.ui.components.localizedMaterialName
import io.appfactory.kerfcraft.ui.theme.MonoDimensionStyle
import io.appfactory.kerfcraft.ui.theme.MonoMetricStyle
import java.util.Locale

@Composable
fun ShopProScreen(
    state: WorkshopUiState,
    onOpenSubscription: () -> Unit,
    onToggleStepDone: (String) -> Unit,
    onToggleUseOffcutsFirst: (Boolean) -> Unit,
    onAddOffcut: (OffcutItem) -> Unit,
    onSaveReusableDrop: (OffcutRect, Int) -> Unit,
    onDeleteOffcut: (Long) -> Unit,
    onRunAiAdvisor: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var activeTab by rememberSaveable { mutableStateOf(ShopSubTab.SEQUENCE) }
    var showAddOffcutDialog by rememberSaveable { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize().testTag("shop_pro_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (!state.isPro) {
            item(key = "pro_upsell_banner") { ProWorkshopGateCard(onOpenSubscription) }
        }
        item(key = "shop_subtabs") { ShopSubTabRow(activeTab = activeTab, onSelect = { activeTab = it }) }

        when (activeTab) {
            ShopSubTab.SEQUENCE -> shopSequenceItems(state, onToggleStepDone)
            ShopSubTab.OFFCUTS ->
                shopOffcutsItems(
                    state = state,
                    onToggleUseOffcutsFirst = onToggleUseOffcutsFirst,
                    onOpenAddOffcut = { showAddOffcutDialog = true },
                    onSaveReusableDrop = onSaveReusableDrop,
                    onDeleteOffcut = onDeleteOffcut,
                )
            ShopSubTab.ADVISOR -> shopAdvisorItems(state, onRunAiAdvisor, onOpenSubscription)
        }
        item(key = "shop_spacer") { Spacer(Modifier.height(16.dp)) }
    }

    if (showAddOffcutDialog) {
        AddOffcutDialog(
            unitSystem = state.preferences.unitSystem,
            onDismiss = { showAddOffcutDialog = false },
            onAdd = { item ->
                showAddOffcutDialog = false
                onAddOffcut(item)
            },
        )
    }
}

@Composable
private fun ShopSubTabRow(activeTab: ShopSubTab, onSelect: (ShopSubTab) -> Unit) {
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(ShopSubTab.entries, key = { it.name }) { tab ->
            FilterChip(
                selected = activeTab == tab,
                onClick = { onSelect(tab) },
                modifier = Modifier.testTag("shop_subtab_${tab.name.lowercase(Locale.US)}"),
                label = { Text(stringResource(tab.labelRes), maxLines = 1, overflow = TextOverflow.Ellipsis) },
            )
        }
    }
}

private fun LazyListScope.shopSequenceItems(state: WorkshopUiState, onToggleStepDone: (String) -> Unit) {
    val steps = state.plan?.totalCutSteps.orEmpty()
    item(key = "sequence_progress") {
        CutSequenceHeaderCard(
            totalSteps = steps.size,
            doneCount = steps.count { it.id in state.completedCutStepIds },
            isPro = state.isPro,
        )
    }
    if (state.isPro) {
        items(steps, key = { it.id }) { step ->
            CutStepCheckRow(
                step = step,
                unitSystem = state.preferences.unitSystem,
                checked = step.id in state.completedCutStepIds,
                hapticsEnabled = state.preferences.hapticsEnabled,
                onToggle = { onToggleStepDone(step.id) },
            )
        }
    }
}

private fun LazyListScope.shopOffcutsItems(
    state: WorkshopUiState,
    onToggleUseOffcutsFirst: (Boolean) -> Unit,
    onOpenAddOffcut: () -> Unit,
    onSaveReusableDrop: (OffcutRect, Int) -> Unit,
    onDeleteOffcut: (Long) -> Unit,
) {
    item(key = "cost_breakdown") {
        if (state.isPro) {
            state.plan?.let { plan -> CostAndEdgeBandingCard(plan, state.preferences.unitSystem) }
        }
    }
    item(key = "offcut_toggle") {
        OffcutPackingControlCard(
            isPro = state.isPro,
            useOffcutsFirst = state.preferences.useOffcutsFirst,
            onToggleUseOffcutsFirst = onToggleUseOffcutsFirst,
            onAddOffcut = onOpenAddOffcut,
        )
    }
    val topDrop =
        state.plan
            ?.sheets
            ?.firstOrNull()
            ?.reusableOffcuts
            ?.firstOrNull()
    if (state.isPro && topDrop != null) {
        item(key = "bank_drop_banner") {
            BankSheetDropCard(
                drop = topDrop,
                unitSystem = state.preferences.unitSystem,
                onBank = {
                    onSaveReusableDrop(
                        topDrop,
                        state.plan.sheets
                            .first()
                            .sheetIndex,
                    )
                },
            )
        }
    }
    items(state.offcuts, key = { it.id }) { offcut ->
        OffcutInventoryRow(
            offcut = offcut,
            unitSystem = state.preferences.unitSystem,
            canDelete = state.isPro,
            onDelete = { onDeleteOffcut(offcut.id) },
        )
    }
}

private fun LazyListScope.shopAdvisorItems(
    state: WorkshopUiState,
    onRunAiAdvisor: () -> Unit,
    onUnlockProPreview: () -> Unit,
) {
    item(key = "advisor_panel") {
        AiAdvisorControlCard(state = state, onRunAdvisor = onRunAiAdvisor, onUnlockPro = onUnlockProPreview)
    }
    val recs = state.advisorReport?.recommendations.orEmpty()
    itemsIndexed(recs, key = { idx, rec -> "${idx}_${rec.category}_${rec.title}" }) { _, rec ->
        AdvisorRecommendationCard(rec = rec)
    }
}

@Composable
private fun ProWorkshopGateCard(onOpenSubscription: () -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = Modifier.fillMaxWidth().testTag("pro_gate_card"),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(R.string.shop_pro_gate_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Text(
                text = stringResource(R.string.shop_pro_gate_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Button(onClick = onOpenSubscription, modifier = Modifier.testTag("unlock_pro_preview_button")) {
                Icon(Icons.Outlined.LockOpen, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.shop_pro_gate_cta), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun CutSequenceHeaderCard(totalSteps: Int, doneCount: Int, isPro: Boolean) {
    val progress = if (totalSteps > 0) doneCount.toFloat() / totalSteps.toFloat() else 0f
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth().testTag("cut_sequence_header"),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    text = stringResource(R.string.shop_sequence_title),
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.shop_sequence_progress, doneCount, totalSteps),
                    style = MonoDimensionStyle,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                )
            }
            val animatedProgress by animateFloatAsState(targetValue = progress, label = "cut_progress")
            LinearProgressIndicator(progress = { animatedProgress }, modifier = Modifier.fillMaxWidth())
            if (!isPro) {
                Text(
                    text = stringResource(R.string.shop_sequence_locked_note, totalSteps),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun CutStepCheckRow(
    step: CutStep,
    unitSystem: UnitSystem,
    checked: Boolean,
    hapticsEnabled: Boolean,
    onToggle: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val bgColor by animateColorAsState(
        targetValue =
        if (checked) {
            MaterialTheme.colorScheme.tertiaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        label = "cut_step_bg",
    )
    val cutKind = stringResource(if (step.isRip) R.string.shop_cut_rip else R.string.shop_cut_crosscut)
    val fenceStr = DimensionFormatter.formatDimension(step.fenceSettingMm, unitSystem)
    val stepDesc =
        when (step.kind) {
            CutStepKind.RIP_STRIP -> stringResource(R.string.cut_desc_rip_strip, step.partLabel)
            CutStepKind.CROSSCUT_TO_LENGTH -> stringResource(R.string.cut_desc_crosscut_length, step.partLabel)
            CutStepKind.CROSSCUT_BAY -> stringResource(R.string.cut_desc_crosscut_bay, step.partLabel)
            CutStepKind.RIP_TO_WIDTH -> stringResource(R.string.cut_desc_rip_width, step.partLabel)
            null -> step.description
        }
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = bgColor,
        modifier =
        Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .toggleable(
                value = checked,
                role = Role.Checkbox,
                onValueChange = {
                    if (hapticsEnabled) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                    onToggle()
                },
            ).testTag("cut_step_${step.id}"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(
                checked = checked,
                onCheckedChange = null,
            )
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.shop_cut_step_line, step.sheetIndex, step.order, cutKind, fenceStr),
                    style = MonoDimensionStyle,
                    color = MaterialTheme.colorScheme.primary,
                    textDecoration = if (checked) TextDecoration.LineThrough else TextDecoration.None,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stepDesc,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun CostAndEdgeBandingCard(plan: CutPlanResult, unitSystem: UnitSystem) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth().testTag("cost_estimator_card"),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(R.string.shop_cost_title),
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            CostLine(
                stringResource(R.string.shop_cost_sheets, plan.sheets.size),
                DimensionFormatter.formatCurrency(plan.estimatedSheetCost),
            )
            CostLine(
                stringResource(
                    R.string.shop_cost_banding,
                    DimensionFormatter.formatLinearLength(plan.totalEdgeBandingMm, unitSystem),
                ),
                DimensionFormatter.formatCurrency(plan.estimatedEdgeBandingCost),
            )
            CostLine(
                stringResource(R.string.shop_cost_hardware),
                DimensionFormatter.formatCurrency(plan.estimatedHardwareCost),
            )
            HorizontalDivider()
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    text = stringResource(R.string.shop_cost_total),
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = DimensionFormatter.formatCurrency(plan.estimatedTotalCost),
                    style = MonoMetricStyle,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun CostLine(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Text(text = value, style = MonoDimensionStyle, maxLines = 1)
    }
}

@Composable
private fun OffcutPackingControlCard(
    isPro: Boolean,
    useOffcutsFirst: Boolean,
    onToggleUseOffcutsFirst: (Boolean) -> Unit,
    onAddOffcut: () -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .toggleable(
                        value = isPro && useOffcutsFirst,
                        enabled = isPro,
                        role = Role.Switch,
                        onValueChange = onToggleUseOffcutsFirst,
                    ).testTag("use_offcuts_first_switch"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.shop_offcut_toggle_title),
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = stringResource(R.string.shop_offcut_toggle_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = isPro && useOffcutsFirst,
                    enabled = isPro,
                    onCheckedChange = null,
                )
            }
            OutlinedButton(
                onClick = onAddOffcut,
                enabled = isPro,
                modifier = Modifier.testTag("add_offcut_button"),
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.shop_add_scrap), maxLines = 1)
            }
        }
    }
}

@Composable
private fun BankSheetDropCard(drop: OffcutRect, unitSystem: UnitSystem, onBank: () -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.tertiaryContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.shop_reusable_drop_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                )
                Text(
                    text = DimensionFormatter.formatPair(drop.lengthMm, drop.widthMm, unitSystem),
                    style = MonoDimensionStyle,
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                )
            }
            OutlinedButton(onClick = onBank, modifier = Modifier.testTag("bank_drop_button")) {
                Icon(Icons.Outlined.Recycling, contentDescription = null)
                Spacer(Modifier.width(4.dp))
                Text(stringResource(R.string.action_save), maxLines = 1)
            }
        }
    }
}

@Composable
private fun OffcutInventoryRow(offcut: OffcutItem, unitSystem: UnitSystem, canDelete: Boolean, onDelete: () -> Unit) {
    val sizeText = DimensionFormatter.formatPair(offcut.lengthMm, offcut.widthMm, unitSystem)
    val matName = localizedMaterialName(offcut.materialName)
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
                    text = offcut.label,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "$sizeText · $matName",
                    style = MonoDimensionStyle,
                    color = MaterialTheme.colorScheme.secondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (canDelete) {
                IconButton(onClick = onDelete, modifier = Modifier.testTag("delete_offcut_${offcut.id}")) {
                    Icon(
                        Icons.Outlined.DeleteOutline,
                        contentDescription = stringResource(R.string.cd_delete_offcut, offcut.label),
                    )
                }
            }
        }
    }
}

@Composable
private fun AiAdvisorControlCard(state: WorkshopUiState, onRunAdvisor: () -> Unit, onUnlockPro: () -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth().testTag("ai_advisor_card"),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(
                    text = stringResource(R.string.shop_advisor_title),
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = stringResource(R.string.shop_advisor_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (state.isAnalyzingAdvisor) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    CircularProgressIndicator(modifier = Modifier.height(20.dp).width(20.dp), strokeWidth = 2.dp)
                    Text(stringResource(R.string.shop_advisor_analyzing), style = MaterialTheme.typography.bodyMedium)
                }
            } else if (state.isPro) {
                Button(onClick = onRunAdvisor, modifier = Modifier.testTag("run_ai_advisor_button")) {
                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.shop_advisor_run), maxLines = 1)
                }
            } else {
                OutlinedButton(onClick = onUnlockPro, modifier = Modifier.testTag("advisor_unlock_button")) {
                    Text(
                        stringResource(R.string.shop_advisor_unlock),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            state.advisorReport?.let { report ->
                Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.secondaryContainer) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = report.engineLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                        Text(
                            text = report.headline,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AdvisorRecommendationCard(rec: AdvisorRecommendation) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth().testTag("advisor_rec_card"),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = rec.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = rec.impactSummary,
                    style = MonoDimensionStyle,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                )
            }
            Text(
                text = rec.detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
