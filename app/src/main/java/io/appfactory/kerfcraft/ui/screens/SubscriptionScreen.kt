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
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.OpenInNew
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.kerfcraft.platform.AppTier
import io.appfactory.kerfcraft.platform.DistributionInfo
import io.appfactory.kerfcraft.ui.WorkshopUiState
import io.appfactory.kerfcraft.ui.components.LegalDocumentDialog
import io.appfactory.kerfcraft.ui.components.LegalDocumentType
import io.appfactory.kerfcraft.ui.components.WorkshopBlueprintHero
import io.appfactory.kerfcraft.ui.theme.MonoDimensionStyle

private enum class BillingCycle(val title: String, val price: String, val badge: String?, val note: String) {
    MONTHLY("Monthly", "$2.99 / mo", null, "Flexible workshop access, cancel anytime"),
    YEARLY("Annual", "$19.99 / yr", "SAVE 44%", "Best value for cabinet & furniture makers"),
    LIFETIME("Lifetime", "$39.99 once", "OWN FOREVER", "Single purchase, zero recurring fees"),
}

private data class FeatureRowSpec(val feature: String, val freeLabel: String, val proLabel: String)

private val PlanComparisonRows = listOf(
    FeatureRowSpec("2D Cut-Map & Saw Kerf", "Unlimited", "Unlimited"),
    FeatureRowSpec("Board-Foot & 1/16\" Tools", "Included", "Included"),
    FeatureRowSpec("TXT, CSV & JSON Backup", "Included", "Included"),
    FeatureRowSpec("Offcut-First Scrap Packing", "—", "Included"),
    FeatureRowSpec("Cut Sequence Check-Off", "Preview", "Interactive"),
    FeatureRowSpec("Edge-Banding & Hardware Cost", "—", "Included"),
    FeatureRowSpec("Blueprint PDF & PNG Export", "—", "Included"),
    FeatureRowSpec("AI Shop Cut & Joinery Advisor", "—", "Included"),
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
                title = { Text("KerfCraft Plans", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("subscription_back_button")) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back to Settings")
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
                title = if (state.isPro) "Pro Workshop Active" else "KerfCraft Pro Workshop",
                subtitle =
                "Save sheets with offcut-first packing, interactive cut sequences, and PDF blueprints.",
                badgeText = if (state.isPro) "PRO ACTIVE" else "FREE PLAN",
            )
        }
        item(key = "plan_cards") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Choose Your Plan", style = MaterialTheme.typography.titleMedium)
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
                TextButton(onClick = { onOpenLegal(LegalDocumentType.TERMS) }) {
                    Text("Terms of Service", maxLines = 1)
                }
                Text("·", color = MaterialTheme.colorScheme.onSurfaceVariant)
                TextButton(onClick = { onOpenLegal(LegalDocumentType.PRIVACY) }) {
                    Text("Privacy Policy", maxLines = 1)
                }
            }
        }
        item(key = "bottom_pad") { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
private fun BillingCycleCard(
    cycle: BillingCycle,
    selected: Boolean,
    onSelect: () -> Unit,
) {
    val border =
        if (selected) {
            BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
        } else {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        }
    Surface(
        onClick = onSelect,
        shape = MaterialTheme.shapes.medium,
        color =
        if (selected) {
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
                        text = cycle.title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (cycle.badge != null) {
                        Surface(
                            shape = MaterialTheme.shapes.extraSmall,
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                        ) {
                            Text(
                                text = cycle.badge,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                maxLines = 1,
                            )
                        }
                    }
                }
                Text(
                    text = cycle.note,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = cycle.price,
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
            Button(
                onClick = onActivatePro,
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("subscription_upgrade_button"),
            ) {
                val ctaLabel =
                    when {
                        isFoss -> "Activate Pro Workshop"
                        isBillingLive -> "Continue with ${selectedCycle.title} (${selectedCycle.price})"
                        else -> "Unlock Pro Workshop (${selectedCycle.title})"
                    }
                Text(ctaLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (!isBillingLive) {
                Text(
                    text =
                    if (isFoss) {
                        "FOSS build includes full access to all Pro Workshop tools offline."
                    } else {
                        "Store checkout is coming soon — try all Pro Workshop tools immediately at no charge."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            OutlinedButton(
                onClick = onSwitchFree,
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("subscription_downgrade_button"),
            ) {
                Text("Return to Free Plan", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }

        if (!isFoss) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onRestore,
                    modifier = Modifier.weight(1f).testTag("restore_purchases_button"),
                ) {
                    Text("Restore Purchases", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = onManagePlay,
                    modifier = Modifier.weight(1f).testTag("manage_subscription_button"),
                ) {
                    Icon(Icons.Outlined.OpenInNew, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("Manage Plan", maxLines = 1, overflow = TextOverflow.Ellipsis)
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
                    text = "Free vs Pro Workshop",
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text("Free", style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(68.dp))
                Text(
                    text = "Pro",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.width(72.dp),
                )
            }
            HorizontalDivider()
            PlanComparisonRows.forEach { row ->
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = row.feature,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = row.freeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.width(68.dp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = row.proLabel,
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
