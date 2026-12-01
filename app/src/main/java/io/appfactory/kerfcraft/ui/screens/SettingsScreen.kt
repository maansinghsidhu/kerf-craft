package io.appfactory.kerfcraft.ui.screens

import android.app.Activity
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.kerfcraft.BuildConfig
import io.appfactory.kerfcraft.data.preferences.ThemeMode
import io.appfactory.kerfcraft.data.preferences.WorkshopPreferences
import io.appfactory.kerfcraft.domain.engine.DimensionFormatter
import io.appfactory.kerfcraft.domain.model.GrainDirection
import io.appfactory.kerfcraft.domain.model.UnitSystem
import io.appfactory.kerfcraft.platform.AccountState
import io.appfactory.kerfcraft.platform.AppTier
import io.appfactory.kerfcraft.platform.DistributionInfo
import io.appfactory.kerfcraft.ui.WorkshopUiState
import io.appfactory.kerfcraft.ui.theme.MonoDimensionStyle
import java.util.Locale
import kotlin.math.abs

private val KerfPresetsMm = listOf(1.5875, 2.38125, 3.175, 4.0)
private val TrimPresetsMm = listOf(0.0, 6.35, 12.7)

@Composable
fun SettingsScreen(
    state: WorkshopUiState,
    onSetUnitSystem: (UnitSystem) -> Unit,
    onSetKerfMm: (Double) -> Unit,
    onSetEdgeTrimMm: (Double) -> Unit,
    onSetDefaultGrain: (GrainDirection) -> Unit,
    onSetPreviewTier: (AppTier) -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetDynamicColor: (Boolean) -> Unit,
    onSignIn: (Activity?) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val activity = LocalContext.current as? Activity

    LazyColumn(
        modifier = modifier.fillMaxSize().testTag("settings_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "tier_card") {
            EntitlementSettingsCard(state = state, onSetPreviewTier = onSetPreviewTier)
        }
        item(key = "units_kerf_card") {
            UnitsAndKerfCard(
                prefs = state.preferences,
                onSetUnitSystem = onSetUnitSystem,
                onSetKerfMm = onSetKerfMm,
                onSetEdgeTrimMm = onSetEdgeTrimMm,
                onSetDefaultGrain = onSetDefaultGrain,
            )
        }
        item(key = "appearance_card") {
            AppearanceSettingsCard(
                prefs = state.preferences,
                onSetThemeMode = onSetThemeMode,
                onSetDynamicColor = onSetDynamicColor,
            )
        }
        item(key = "account_card") {
            AccountSettingsCard(
                accountState = state.accountState,
                onSignIn = { onSignIn(activity) },
                onSignOut = onSignOut,
            )
        }
        item(key = "settings_spacer") { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun EntitlementSettingsCard(
    state: WorkshopUiState,
    onSetPreviewTier: (AppTier) -> Unit,
) {
    SettingsCard(title = "Entitlement & Pro Preview") {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = "Pro Preview Mode", style = MaterialTheme.typography.titleMedium, maxLines = 1)
                Text(
                    text = "Current: ${state.tier.name} · Billing Live: ${BuildConfig.BILLING_ENABLED}",
                    style = MonoDimensionStyle,
                    color = MaterialTheme.colorScheme.secondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Switch(
                checked = state.isPro,
                onCheckedChange = { enabled -> onSetPreviewTier(if (enabled) AppTier.PRO else AppTier.FREE) },
                modifier = Modifier.testTag("tier_pro_switch"),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun UnitsAndKerfCard(
    prefs: WorkshopPreferences,
    onSetUnitSystem: (UnitSystem) -> Unit,
    onSetKerfMm: (Double) -> Unit,
    onSetEdgeTrimMm: (Double) -> Unit,
    onSetDefaultGrain: (GrainDirection) -> Unit,
) {
    SettingsCard(title = "Units, Blade Kerf & Trim") {
        Text("Measurement Units", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            UnitSystem.entries.forEach { unit ->
                FilterChip(
                    selected = prefs.unitSystem == unit,
                    onClick = { onSetUnitSystem(unit) },
                    label = { Text(unit.label, maxLines = 1) },
                    modifier = Modifier.testTag("unit_chip_${unit.name.lowercase(Locale.US)}"),
                )
            }
        }
        Text(
            text = "Saw Blade Kerf (${DimensionFormatter.formatKerf(prefs.defaultKerfMm, prefs.unitSystem)})",
            style = MaterialTheme.typography.labelLarge,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KerfPresetsMm.forEachIndexed { idx, kerfMm ->
                val label = DimensionFormatter.formatKerf(kerfMm, prefs.unitSystem)
                FilterChip(
                    selected = abs(prefs.defaultKerfMm - kerfMm) < 0.1,
                    onClick = { onSetKerfMm(kerfMm) },
                    label = { Text(label, maxLines = 1) },
                    modifier = Modifier.testTag("kerf_preset_$idx"),
                )
            }
        }
        Text("Perimeter Edge Trim Margin", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TrimPresetsMm.forEachIndexed { idx, trimMm ->
                val label = DimensionFormatter.formatDimension(trimMm, prefs.unitSystem)
                FilterChip(
                    selected = abs(prefs.defaultEdgeTrimMm - trimMm) < 0.1,
                    onClick = { onSetEdgeTrimMm(trimMm) },
                    label = { Text(label, maxLines = 1) },
                    modifier = Modifier.testTag("trim_preset_$idx"),
                )
            }
        }
        Text("Default Grain Lock", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GrainDirection.entries.forEach { grain ->
                FilterChip(
                    selected = prefs.defaultGrainLock == grain,
                    onClick = { onSetDefaultGrain(grain) },
                    label = { Text(grain.label, maxLines = 1) },
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppearanceSettingsCard(
    prefs: WorkshopPreferences,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetDynamicColor: (Boolean) -> Unit,
) {
    SettingsCard(title = "Workshop Appearance") {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ThemeMode.entries.forEach { mode ->
                FilterChip(
                    selected = prefs.themeMode == mode,
                    onClick = { onSetThemeMode(mode) },
                    label = { Text(mode.label, maxLines = 1) },
                    modifier = Modifier.testTag("theme_chip_${mode.name.lowercase(Locale.US)}"),
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Material You Dynamic Color", style = MaterialTheme.typography.titleSmall)
                Text(
                    text = "Off by default to preserve KerfCraft's birch & blueprint palette.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(
                checked = prefs.dynamicColor,
                onCheckedChange = onSetDynamicColor,
                modifier = Modifier.testTag("dynamic_color_switch"),
            )
        }
    }
}

@Composable
private fun AccountSettingsCard(
    accountState: AccountState,
    onSignIn: () -> Unit,
    onSignOut: () -> Unit,
) {
    SettingsCard(title = "Optional Profile & Distribution") {
        Text(
            text = "Channel: ${DistributionInfo.CHANNEL.uppercase(Locale.US)} · 100% Offline Core",
            style = MonoDimensionStyle,
            color = MaterialTheme.colorScheme.secondary,
        )
        when (accountState) {
            AccountState.SignedOut -> {
                Text(
                    text = "No sign-in required. Optionally connect a local or Google profile.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedButton(onClick = onSignIn) { Text("Sign In (Optional)") }
            }
            is AccountState.SignedIn -> {
                Text(
                    text = "${accountState.displayName} (${accountState.provider})",
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(
                    accountState.email,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(onClick = onSignOut) { Text("Sign Out") }
            }
        }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    content: @Composable () -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            content()
        }
    }
}
