package io.appfactory.kerfcraft.ui.screens

import android.app.Activity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.kerfcraft.BuildConfig
import io.appfactory.kerfcraft.R
import io.appfactory.kerfcraft.platform.AppTier
import io.appfactory.kerfcraft.platform.BillingPlanOption
import io.appfactory.kerfcraft.platform.BillingProductOffer
import io.appfactory.kerfcraft.platform.DistributionInfo
import io.appfactory.kerfcraft.ui.LegalDocumentType
import io.appfactory.kerfcraft.ui.WorkshopUiState
import io.appfactory.kerfcraft.ui.components.LegalDocumentDialog
import io.appfactory.kerfcraft.ui.components.WorkshopBlueprintHero
import io.appfactory.kerfcraft.ui.components.openExternalUrl
import io.appfactory.kerfcraft.ui.findActivity
import io.appfactory.kerfcraft.ui.theme.MonoDimensionStyle

private data class FeatureRowSpec(val featureRes: Int, val freeRes: Int, val proRes: Int)

private val PlanComparisonRows = listOf(
    FeatureRowSpec(R.string.sub_feat_cutmap, R.string.sub_val_unlimited, R.string.sub_val_unlimited),
    FeatureRowSpec(R.string.sub_feat_calculators, R.string.sub_val_included, R.string.sub_val_included),
    FeatureRowSpec(R.string.sub_feat_exports, R.string.sub_val_included, R.string.sub_val_included),
    FeatureRowSpec(R.string.sub_feat_offcuts, R.string.sub_val_dash, R.string.sub_val_included),
    FeatureRowSpec(R.string.sub_feat_sequence, R.string.sub_val_summary, R.string.sub_val_interactive),
    FeatureRowSpec(R.string.sub_feat_cost, R.string.sub_val_dash, R.string.sub_val_included),
    FeatureRowSpec(R.string.sub_feat_pdf, R.string.sub_val_dash, R.string.sub_val_included),
    FeatureRowSpec(R.string.sub_feat_advisor, R.string.sub_val_dash, R.string.sub_val_included),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubscriptionScreen(
    state: WorkshopUiState,
    onSelectPlan: (BillingPlanOption) -> Unit,
    onPurchasePlan: (BillingPlanOption, Activity?) -> Unit,
    onSetTier: (AppTier) -> Unit,
    onRestorePurchases: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var legalDoc by rememberSaveable { mutableStateOf<LegalDocumentType?>(null) }

    Scaffold(
        modifier = modifier.fillMaxSize().testTag("subscription_screen"),
        contentWindowInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout),
        topBar = {
            TopAppBar(
                windowInsets =
                WindowInsets.systemBars
                    .union(WindowInsets.displayCutout)
                    .only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top),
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
            onSelectPlan = onSelectPlan,
            onPurchasePlan = onPurchasePlan,
            onSetTier = onSetTier,
            onRestorePurchases = onRestorePurchases,
            onOpenLegal = { legalDoc = it },
            modifier = Modifier.padding(innerPadding).consumeWindowInsets(innerPadding),
        )
    }

    legalDoc?.let { doc ->
        LegalDocumentDialog(docType = doc, onDismiss = { legalDoc = null })
    }
}

@Suppress("LongParameterList")
@Composable
private fun SubscriptionContentList(
    state: WorkshopUiState,
    onSelectPlan: (BillingPlanOption) -> Unit,
    onPurchasePlan: (BillingPlanOption, Activity?) -> Unit,
    onSetTier: (AppTier) -> Unit,
    onRestorePurchases: () -> Unit,
    onOpenLegal: (LegalDocumentType) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val selectedPlan = state.selectedBillingPlan
    val selectedOffer = state.billingCatalog.offers[selectedPlan]

    LazyColumn(
        modifier = modifier.fillMaxSize(),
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
        if (!DistributionInfo.IS_FOSS) {
            item(key = "plan_cards") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.sub_choose_plan), style = MaterialTheme.typography.titleMedium)
                    BillingPlanOption.entries.forEach { option ->
                        BillingPlanCard(
                            option = option,
                            offer = state.billingCatalog.offers[option],
                            selected = selectedPlan == option,
                            onSelect = { onSelectPlan(option) },
                        )
                    }
                }
            }
        }
        item(key = "upgrade_cta") {
            PlanActionBlock(
                isPro = state.isPro,
                isBillingLive = state.isBillingLive,
                isFoss = DistributionInfo.IS_FOSS,
                hasPendingPurchase = state.billingCatalog.hasPendingPurchase,
                selectedPlan = selectedPlan,
                selectedOffer = selectedOffer,
                onActivatePro = { onPurchasePlan(selectedPlan, context.findActivity()) },
                onSwitchFree = { onSetTier(AppTier.FREE) },
                onRestore = onRestorePurchases,
                onManagePlay = {
                    openExternalUrl(context, "https://play.google.com/store/account/subscriptions")
                },
            )
        }
        item(key = "comparison_table") { PlanComparisonCard() }
        item(key = "legal_links") {
            SubscriptionLegalRow(
                onTerms = { onOpenLegal(LegalDocumentType.TERMS) },
                onPrivacy = { onOpenLegal(LegalDocumentType.PRIVACY) },
            )
        }
        item(key = "bottom_pad") { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
private fun BillingPlanCard(
    option: BillingPlanOption,
    offer: BillingProductOffer?,
    selected: Boolean,
    onSelect: () -> Unit,
) {
    val priceText = offer?.formattedPrice ?: stringResource(option.priceRes)
    val subtitleText =
        if (offer?.hasIntroOffer == true) {
            stringResource(
                R.string.plan_intro_then_cycle,
                offer.introFormattedPrice.orEmpty(),
                formatOfferCyclePrice(option, offer.formattedPrice),
            )
        } else {
            stringResource(option.subtitleRes)
        }
    val border =
        BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        )
    Surface(
        shape = MaterialTheme.shapes.medium,
        color =
        if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = border,
        modifier =
        Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onSelect)
            .testTag(option.tag),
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
            BillingPlanLabelColumn(option = option, subtitleText = subtitleText, modifier = Modifier.weight(1f))
            Text(
                text = priceText,
                style = MonoDimensionStyle,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun BillingPlanLabelColumn(option: BillingPlanOption, subtitleText: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(option.titleRes),
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (option.badgeRes != null) {
                Surface(
                    shape = MaterialTheme.shapes.extraSmall,
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                ) {
                    Text(
                        text = stringResource(option.badgeRes),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        maxLines = 1,
                    )
                }
            }
        }
        Text(
            text = subtitleText,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Suppress("LongParameterList")
@Composable
private fun PlanActionBlock(
    isPro: Boolean,
    isBillingLive: Boolean,
    isFoss: Boolean,
    hasPendingPurchase: Boolean,
    selectedPlan: BillingPlanOption,
    selectedOffer: BillingProductOffer?,
    onActivatePro: () -> Unit,
    onSwitchFree: () -> Unit,
    onRestore: () -> Unit,
    onManagePlay: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (!isPro) {
            UpgradeActionSection(
                isBillingLive = isBillingLive,
                isFoss = isFoss,
                selectedPlan = selectedPlan,
                selectedOffer = selectedOffer,
                onActivatePro = onActivatePro,
            )
        } else if (BuildConfig.DEBUG || isFoss) {
            OutlinedButton(
                onClick = onSwitchFree,
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("subscription_downgrade_button"),
            ) {
                Text(stringResource(R.string.sub_return_free), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }

        PlanDisclosureNotice(
            isPro = isPro,
            isBillingLive = isBillingLive,
            hasPendingPurchase = hasPendingPurchase,
            selectedPlan = selectedPlan,
            selectedOffer = selectedOffer,
        )

        if (!isFoss) {
            PlayRestoreManageRow(onRestore = onRestore, onManagePlay = onManagePlay)
        }
    }
}

@Composable
private fun UpgradeActionSection(
    isBillingLive: Boolean,
    isFoss: Boolean,
    selectedPlan: BillingPlanOption,
    selectedOffer: BillingProductOffer?,
    onActivatePro: () -> Unit,
) {
    if (!isBillingLive && !isFoss && !BuildConfig.DEBUG) return
    val cycleTitle = stringResource(selectedPlan.titleRes)
    val priceLabel = selectedOffer?.formattedPrice ?: stringResource(selectedPlan.priceRes)
    val ctaLabel =
        when {
            isFoss -> stringResource(R.string.sub_cta_foss)
            isBillingLive && selectedOffer?.hasIntroOffer == true ->
                stringResource(R.string.cta_start_intro_7d, selectedOffer.introFormattedPrice.orEmpty())
            isBillingLive -> stringResource(R.string.sub_cta_billing_live, cycleTitle, priceLabel)
            else -> stringResource(R.string.sub_cta_preview, cycleTitle)
        }
    Button(
        onClick = onActivatePro,
        modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("subscription_upgrade_button"),
    ) {
        Text(ctaLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
    if (!isBillingLive && (isFoss || BuildConfig.DEBUG)) {
        Text(
            text = stringResource(if (isFoss) R.string.sub_note_foss else R.string.sub_note_preview),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun PlayRestoreManageRow(onRestore: () -> Unit, onManagePlay: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(
            onClick = onRestore,
            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("restore_purchases_button"),
        ) {
            Text(stringResource(R.string.sub_restore_purchases), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        OutlinedButton(
            onClick = onManagePlay,
            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("manage_subscription_button"),
        ) {
            Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null)
            Spacer(Modifier.width(4.dp))
            Text(stringResource(R.string.sub_manage_plan), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun PlanDisclosureNotice(
    isPro: Boolean,
    isBillingLive: Boolean,
    hasPendingPurchase: Boolean,
    selectedPlan: BillingPlanOption,
    selectedOffer: BillingProductOffer?,
) {
    if (hasPendingPurchase) {
        Text(
            text = stringResource(R.string.sub_pending_notice),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.secondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().testTag("sub_pending_notice"),
        )
    } else if (isBillingLive && !isPro && selectedOffer?.hasIntroOffer == true) {
        Text(
            text =
            stringResource(
                R.string.sub_disclosure_renewal,
                selectedOffer.introFormattedPrice.orEmpty(),
                formatOfferCyclePrice(selectedPlan, selectedOffer.formattedPrice),
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().testTag("sub_renewal_disclosure"),
        )
    } else if (isBillingLive && !isPro && selectedPlan.isSubscription) {
        val displayPrice =
            selectedOffer?.formattedPrice?.let { formatOfferCyclePrice(selectedPlan, it) }
                ?: stringResource(selectedPlan.priceRes)
        Text(
            text = stringResource(R.string.sub_disclosure_renewal_standard, displayPrice),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().testTag("sub_renewal_disclosure"),
        )
    }
}

@Composable
private fun formatOfferCyclePrice(plan: BillingPlanOption, formattedPrice: String): String = when (plan) {
    BillingPlanOption.MONTHLY -> formattedPrice + stringResource(R.string.cycle_short_monthly)
    BillingPlanOption.YEARLY -> formattedPrice + stringResource(R.string.cycle_short_yearly)
    BillingPlanOption.LIFETIME -> formattedPrice
}

@Composable
private fun PlanComparisonCard() {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth().testTag("plan_comparison_card"),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.sub_compare_title),
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1.35f),
                )
                Text(
                    stringResource(R.string.sub_compare_col_free),
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(0.6f),
                )
                Text(
                    text = stringResource(R.string.sub_compare_col_pro),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(0.65f),
                )
            }
            HorizontalDivider()
            PlanComparisonRows.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(row.featureRes),
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1.35f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = stringResource(row.freeRes),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(0.6f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = stringResource(row.proRes),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(0.65f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun SubscriptionLegalRow(onTerms: () -> Unit, onPrivacy: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TextButton(
            onClick = onTerms,
            modifier = Modifier.heightIn(min = 48.dp).testTag("sub_terms_button"),
        ) {
            Text(stringResource(R.string.settings_terms_service), maxLines = 1)
        }
        Text("·", color = MaterialTheme.colorScheme.onSurfaceVariant)
        TextButton(
            onClick = onPrivacy,
            modifier = Modifier.heightIn(min = 48.dp).testTag("sub_privacy_button"),
        ) {
            Text(stringResource(R.string.settings_privacy_policy), maxLines = 1)
        }
    }
}
