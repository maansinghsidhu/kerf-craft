package io.appfactory.kerfcraft.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.kerfcraft.BuildConfig
import io.appfactory.kerfcraft.R
import io.appfactory.kerfcraft.platform.AppTier
import io.appfactory.kerfcraft.platform.DistributionInfo
import io.appfactory.kerfcraft.ui.LegalDocumentType
import io.appfactory.kerfcraft.ui.WorkshopUiState
import io.appfactory.kerfcraft.ui.components.LegalDocumentDialog
import io.appfactory.kerfcraft.ui.components.WorkshopBlueprintHero
import io.appfactory.kerfcraft.ui.theme.MonoDimensionStyle

private enum class BillingCycle(val titleRes: Int, val priceRes: Int, val badgeRes: Int?, val noteRes: Int) {
    MONTHLY(R.string.plan_monthly_title, R.string.plan_monthly_price, null, R.string.plan_monthly_note),
    YEARLY(
        R.string.plan_yearly_title,
        R.string.plan_yearly_price,
        R.string.plan_yearly_badge,
        R.string.plan_yearly_note,
    ),
    LIFETIME(
        R.string.plan_lifetime_title,
        R.string.plan_lifetime_price,
        R.string.plan_lifetime_badge,
        R.string.plan_lifetime_note,
    ),
}

private data class FeatureRowSpec(val featureRes: Int, val freeRes: Int, val proRes: Int)

private val PlanComparisonRows = listOf(
    FeatureRowSpec(R.string.sub_feat_cutmap, R.string.sub_val_unlimited, R.string.sub_val_unlimited),
    FeatureRowSpec(R.string.sub_feat_calculators, R.string.sub_val_included, R.string.sub_val_included),
    FeatureRowSpec(R.string.sub_feat_exports, R.string.sub_val_included, R.string.sub_val_included),
    FeatureRowSpec(R.string.sub_feat_offcuts, R.string.sub_val_dash, R.string.sub_val_included),
    FeatureRowSpec(R.string.sub_feat_sequence, R.string.sub_val_preview, R.string.sub_val_interactive),
    FeatureRowSpec(R.string.sub_feat_cost, R.string.sub_val_dash, R.string.sub_val_included),
    FeatureRowSpec(R.string.sub_feat_pdf, R.string.sub_val_dash, R.string.sub_val_included),
    FeatureRowSpec(R.string.sub_feat_advisor, R.string.sub_val_dash, R.string.sub_val_included),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubscriptionScreen(
    state: WorkshopUiState,
    onSetTier: (AppTier) -> Unit,
    onRestorePurchases: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedCycle by rememberSaveable { mutableStateOf(BillingCycle.YEARLY) }
    var legalDoc by rememberSaveable { mutableStateOf<LegalDocumentType?>(null) }

    Scaffold(
        modifier = modifier.fillMaxSize().testTag("subscription_screen"),
        topBar = {
            TopAppBar(
                modifier = Modifier.statusBarsPadding(),
                title = {
                    Text(stringResource(R.string.sub_topbar_title), maxLines = 1, overflow = TextOverflow.Ellipsis)
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("subscription_back_button")) {
                        Icon(
                            Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(R.string.cd_sub_back),
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
            )
        },
    ) { innerPadding ->
        SubscriptionContentList(
            state = state,
            selectedCycle = selectedCycle,
            onSelectCycle = { selectedCycle = it },
            onSetTier = onSetTier,
            onRestorePurchases = onRestorePurchases,
            onOpenLegal = { legalDoc = it },
            modifier = Modifier.padding(innerPadding),
        )
    }

    legalDoc?.let { doc ->
        LegalDocumentDialog(docType = doc, onDismiss = { legalDoc = null })
    }
}

@Composable
private fun SubscriptionContentList(
    state: WorkshopUiState,
    selectedCycle: BillingCycle,
    onSelectCycle: (BillingCycle) -> Unit,
    onSetTier: (AppTier) -> Unit,
    onRestorePurchases: () -> Unit,
    onOpenLegal: (LegalDocumentType) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    LazyColumn(
        modifier = modifier.fillMaxSize().navigationBarsPadding(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "hero") {
            WorkshopBlueprintHero(
                title =
                stringResource(if (state.isPro) R.string.sub_hero_title_pro else R.string.sub_hero_title_free),
                subtitle = stringResource(R.string.sub_hero_subtitle),
                badgeText =
                stringResource(if (state.isPro) R.string.sub_badge_pro_active else R.string.sub_badge_free_plan),
            )
        }
        item(key = "plan_cards") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.sub_choose_plan), style = MaterialTheme.typography.titleMedium)
                BillingCycle.entries.forEach { cycle ->
                    BillingCycleCard(
                        cycle = cycle,
                        selected = selectedCycle == cycle,
                        onSelect = { onSelectCycle(cycle) },
                    )
                }
            }
        }
        item(key = "upgrade_cta") {
            PlanActionBlock(
                isPro = state.isPro,
                isBillingLive = state.isBillingLive,
                isFoss = DistributionInfo.IS_FOSS,
                selectedCycle = selectedCycle,
                onActivatePro = { onSetTier(AppTier.PRO) },
                onSwitchFree = { onSetTier(AppTier.FREE) },
                onRestore = onRestorePurchases,
                onManagePlay = {
                    runCatching {
                        val intent = Intent(
                            Intent.ACTION_VIEW,
                            Uri.parse("https://play.google.com/store/account/subscriptions"),
                        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        context.startActivity(intent)
                    }
                },
            )
        }
        item(key = "comparison_table") { PlanComparisonCard() }
        item(key = "legal_links") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(
                    onClick = { onOpenLegal(LegalDocumentType.TERMS) },
                    modifier = Modifier.testTag("sub_terms_button"),
                ) {
                    Text(stringResource(R.string.settings_terms_service), maxLines = 1)
                }
                Text("·", color = MaterialTheme.colorScheme.onSurfaceVariant)
                TextButton(
                    onClick = { onOpenLegal(LegalDocumentType.PRIVACY) },
                    modifier = Modifier.testTag("sub_privacy_button"),
                ) {
                    Text(stringResource(R.string.settings_privacy_policy), maxLines = 1)
                }
            }
        }
        item(key = "bottom_pad") { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
private fun BillingCycleCard(cycle: BillingCycle, selected: Boolean, onSelect: () -> Unit) {
    val border = if (selected) {
        BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
    } else {
        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    }
    Surface(
        onClick = onSelect,
        shape = MaterialTheme.shapes.medium,
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = border,
        modifier = Modifier.fillMaxWidth().testTag("plan_card_${cycle.name.lowercase()}"),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = if (selected) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(cycle.titleRes),
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (cycle.badgeRes != null) {
                        Surface(
                            shape = MaterialTheme.shapes.extraSmall,
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                        ) {
                            Text(
                                text = stringResource(cycle.badgeRes),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                maxLines = 1,
                            )
                        }
                    }
                }
                Text(
                    text = stringResource(cycle.noteRes),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = stringResource(cycle.priceRes),
                style = MonoDimensionStyle,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun PlanActionBlock(
    isPro: Boolean,
    isBillingLive: Boolean,
    isFoss: Boolean,
    selectedCycle: BillingCycle,
    onActivatePro: () -> Unit,
    onSwitchFree: () -> Unit,
    onRestore: () -> Unit,
    onManagePlay: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (!isPro) {
            if (BuildConfig.DEBUG || isBillingLive) {
                val cycleTitle = stringResource(selectedCycle.titleRes)
                val cyclePrice = stringResource(selectedCycle.priceRes)
                Button(
                    onClick = onActivatePro,
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("subscription_upgrade_button"),
                ) {
                    val ctaLabel = when {
                        isFoss -> stringResource(R.string.sub_cta_foss)
                        isBillingLive -> stringResource(R.string.sub_cta_billing_live, cycleTitle, cyclePrice)
                        else -> stringResource(R.string.sub_cta_preview, cycleTitle)
                    }
                    Text(ctaLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (!isBillingLive) {
                    Text(
                        text = stringResource(if (isFoss) R.string.sub_note_foss else R.string.sub_note_preview),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else if (BuildConfig.DEBUG) {
            OutlinedButton(
                onClick = onSwitchFree,
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("subscription_downgrade_button"),
            ) {
                Text(stringResource(R.string.sub_return_free), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }

        if (!isFoss) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onRestore,
                    modifier = Modifier.weight(1f).testTag("restore_purchases_button"),
                ) {
                    Text(stringResource(R.string.sub_restore_purchases), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = onManagePlay,
                    modifier = Modifier.weight(1f).testTag("manage_subscription_button"),
                ) {
                    Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.sub_manage_plan), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun PlanComparisonCard() {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth().testTag("plan_comparison_card"),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    text = stringResource(R.string.sub_compare_title),
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    stringResource(R.string.sub_compare_col_free),
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.width(68.dp),
                )
                Text(
                    text = stringResource(R.string.sub_compare_col_pro),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.width(72.dp),
                )
            }
            HorizontalDivider()
            PlanComparisonRows.forEach { row ->
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(row.featureRes),
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = stringResource(row.freeRes),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.width(68.dp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = stringResource(row.proRes),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.width(72.dp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
