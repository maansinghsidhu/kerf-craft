package io.appfactory.kerfcraft.ui.screens

import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Feedback
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.kerfcraft.BuildConfig
import io.appfactory.kerfcraft.R
import io.appfactory.kerfcraft.data.preferences.ThemeMode
import io.appfactory.kerfcraft.data.preferences.WorkshopPreferences
import io.appfactory.kerfcraft.domain.engine.DimensionFormatter
import io.appfactory.kerfcraft.domain.model.GrainDirection
import io.appfactory.kerfcraft.domain.model.UnitSystem
import io.appfactory.kerfcraft.platform.AccountState
import io.appfactory.kerfcraft.platform.AppTier
import io.appfactory.kerfcraft.platform.CloudSyncState
import io.appfactory.kerfcraft.platform.CloudSyncStatus
import io.appfactory.kerfcraft.platform.DistributionInfo
import io.appfactory.kerfcraft.ui.LegalDocumentType
import io.appfactory.kerfcraft.ui.WorkshopAction
import io.appfactory.kerfcraft.ui.WorkshopUiState
import io.appfactory.kerfcraft.ui.components.ClearCacheConfirmationDialog
import io.appfactory.kerfcraft.ui.components.DeleteAccountStepOneDialog
import io.appfactory.kerfcraft.ui.components.DeleteAccountStepTwoDialog
import io.appfactory.kerfcraft.ui.components.LanguagePickerDialog
import io.appfactory.kerfcraft.ui.components.LanguageSectionCard
import io.appfactory.kerfcraft.ui.components.LegalDocumentDialog
import io.appfactory.kerfcraft.ui.components.LogoutConfirmationDialog
import io.appfactory.kerfcraft.ui.components.ReauthenticateForDeleteDialog
import io.appfactory.kerfcraft.ui.components.openExternalUrl
import io.appfactory.kerfcraft.ui.findActivity
import io.appfactory.kerfcraft.ui.theme.MonoDimensionStyle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

private val KerfPresetsMm = listOf(1.5875, 2.38125, 3.175, 4.0)
private val TrimPresetsMm = listOf(0.0, 6.35, 12.7)

@Composable
fun SettingsScreen(
    state: WorkshopUiState,
    onAction: (WorkshopAction) -> Unit,
    onOpenAuth: () -> Unit,
    onOpenSubscription: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var showLogoutDialog by rememberSaveable { mutableStateOf(false) }
    var deleteStep by rememberSaveable { mutableIntStateOf(0) }
    var showClearCacheDialog by rememberSaveable { mutableStateOf(false) }
    var showLanguageDialog by rememberSaveable { mutableStateOf(false) }
    var legalDoc by rememberSaveable { mutableStateOf<LegalDocumentType?>(null) }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onAction(WorkshopAction.ImportBackupUri(uri))
    }

    SettingsLazyList(
        state = state,
        context = context,
        onAction = onAction,
        onOpenAuth = onOpenAuth,
        onOpenSubscription = onOpenSubscription,
        onRequestLogout = { showLogoutDialog = true },
        onRequestDelete = { deleteStep = 1 },
        onRequestClearCache = { showClearCacheDialog = true },
        onLaunchImport = { importLauncher.launch(arrayOf("application/json", "text/*")) },
        onOpenLanguagePicker = { showLanguageDialog = true },
        onOpenLegal = { legalDoc = it },
        modifier = modifier,
    )

    SettingsDialogsHost(
        state = state,
        context = context,
        showLogoutDialog = showLogoutDialog,
        deleteStep = deleteStep,
        showClearCacheDialog = showClearCacheDialog,
        showLanguageDialog = showLanguageDialog,
        legalDoc = legalDoc,
        onDismissLogout = { showLogoutDialog = false },
        onSetDeleteStep = { deleteStep = it },
        onDismissClearCache = { showClearCacheDialog = false },
        onDismissLanguage = { showLanguageDialog = false },
        onDismissLegal = { legalDoc = null },
        onAction = onAction,
    )
}

@Composable
private fun SettingsLazyList(
    state: WorkshopUiState,
    context: Context,
    onAction: (WorkshopAction) -> Unit,
    onOpenAuth: () -> Unit,
    onOpenSubscription: () -> Unit,
    onRequestLogout: () -> Unit,
    onRequestDelete: () -> Unit,
    onRequestClearCache: () -> Unit,
    onLaunchImport: () -> Unit,
    onOpenLanguagePicker: () -> Unit,
    onOpenLegal: (LegalDocumentType) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize().testTag("settings_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "account_card") {
            AccountOrOfflineCard(
                state = state,
                onOpenAuth = onOpenAuth,
                onSyncNow = { onAction(WorkshopAction.SyncNow) },
                onRestoreCloud = { onAction(WorkshopAction.RestoreFromCloud) },
                onRequestLogout = onRequestLogout,
                onRequestDelete = onRequestDelete,
                onExportJson = { onAction(WorkshopAction.ExportBackupJson(context.applicationContext)) },
                onImportJson = onLaunchImport,
            )
        }
        item(key = "subscription_card") {
            SubscriptionSummaryCard(state = state, onOpenSubscription = onOpenSubscription)
        }
        item(key = "units_kerf_card") {
            UnitsAndKerfCard(
                prefs = state.preferences,
                onSetUnitSystem = { onAction(WorkshopAction.SetUnitSystem(it)) },
                onSetKerfMm = { onAction(WorkshopAction.SetKerfMm(it)) },
                onSetEdgeTrimMm = { onAction(WorkshopAction.SetEdgeTrimMm(it)) },
                onSetDefaultGrain = { onAction(WorkshopAction.SetDefaultGrain(it)) },
            )
        }
        item(key = "appearance_card") {
            AppearanceSettingsCard(
                prefs = state.preferences,
                onSetThemeMode = { onAction(WorkshopAction.SetThemeMode(it)) },
                onSetDynamicColor = { onAction(WorkshopAction.SetDynamicColor(it)) },
                onSetHaptics = { onAction(WorkshopAction.SetHapticsEnabled(it)) },
            )
        }
        item(key = "language_card") {
            LanguageSectionCard(onOpenLanguagePicker = onOpenLanguagePicker)
        }
        item(key = "data_privacy_card") {
            DataPrivacyCard(
                onExportJson = { onAction(WorkshopAction.ExportBackupJson(context.applicationContext)) },
                onImportJson = onLaunchImport,
                onClearCache = onRequestClearCache,
                onOpenPrivacy = { onOpenLegal(LegalDocumentType.PRIVACY) },
                onOpenTerms = { onOpenLegal(LegalDocumentType.TERMS) },
            )
        }
        item(key = "about_growth_card") {
            AboutAndGrowthCard(context = context, onOpenLicenses = { onOpenLegal(LegalDocumentType.LICENSES) })
        }
        if (BuildConfig.DEBUG) {
            item(key = "developer_preview_card") {
                DeveloperPreviewSection(
                    isPro = state.isPro,
                    onSetPreviewTier = { onAction(WorkshopAction.SetPreviewTier(it)) },
                )
            }
        }
        item(key = "settings_spacer") { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun SettingsDialogsHost(
    state: WorkshopUiState,
    context: Context,
    showLogoutDialog: Boolean,
    deleteStep: Int,
    showClearCacheDialog: Boolean,
    showLanguageDialog: Boolean,
    legalDoc: LegalDocumentType?,
    onDismissLogout: () -> Unit,
    onSetDeleteStep: (Int) -> Unit,
    onDismissClearCache: () -> Unit,
    onDismissLanguage: () -> Unit,
    onDismissLegal: () -> Unit,
    onAction: (WorkshopAction) -> Unit,
) {
    val activity = context.findActivity()
    if (showLogoutDialog) {
        LogoutConfirmationDialog(
            onDismiss = onDismissLogout,
            onConfirm = {
                onDismissLogout()
                onAction(WorkshopAction.SignOut)
            },
        )
    }

    val signedIn = state.accountState as? AccountState.SignedIn
    if (deleteStep == 1 && signedIn != null) {
        DeleteAccountStepOneDialog(
            email = signedIn.email.ifBlank { signedIn.displayName },
            onDismiss = { onSetDeleteStep(0) },
            onContinue = { onSetDeleteStep(2) },
        )
    } else if (deleteStep == 2) {
        DeleteAccountStepTwoDialog(
            onDismiss = { onSetDeleteStep(0) },
            onConfirmPermanentDelete = {
                onSetDeleteStep(0)
                onAction(WorkshopAction.DeleteAccount())
            },
        )
    }

    state.pendingReauthForDelete?.let { reauthReq ->
        ReauthenticateForDeleteDialog(
            request = reauthReq,
            activity = activity,
            onDismiss = { onAction(WorkshopAction.DismissReauthPrompt) },
            onReauthWithPassword = { pwd -> onAction(WorkshopAction.DeleteAccount(reauthPassword = pwd)) },
            onReauthWithGoogle = { act -> onAction(WorkshopAction.DeleteAccount(activity = act)) },
        )
    }

    if (showClearCacheDialog) {
        ClearCacheConfirmationDialog(
            onDismiss = onDismissClearCache,
            onConfirm = {
                onDismissClearCache()
                onAction(WorkshopAction.ClearExportCache(context.applicationContext))
            },
        )
    }

    if (showLanguageDialog) {
        LanguagePickerDialog(onDismiss = onDismissLanguage)
    }

    legalDoc?.let { doc -> LegalDocumentDialog(docType = doc, onDismiss = onDismissLegal) }
}

@Composable
private fun AccountOrOfflineCard(
    state: WorkshopUiState,
    onOpenAuth: () -> Unit,
    onSyncNow: () -> Unit,
    onRestoreCloud: () -> Unit,
    onRequestLogout: () -> Unit,
    onRequestDelete: () -> Unit,
    onExportJson: () -> Unit,
    onImportJson: () -> Unit,
) {
    if (!state.supportsCloudAuth) {
        SettingsCard(title = stringResource(R.string.settings_offline_title)) {
            Text(
                text = stringResource(R.string.settings_offline_channel, DistributionInfo.CHANNEL),
                style = MonoDimensionStyle,
                color = MaterialTheme.colorScheme.tertiary,
            )
            Text(
                text = stringResource(R.string.settings_offline_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onExportJson,
                    modifier = Modifier.weight(1f).testTag("offline_export_backup_button"),
                ) {
                    Text(
                        stringResource(R.string.settings_export_backup),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                OutlinedButton(
                    onClick = onImportJson,
                    modifier = Modifier.weight(1f).testTag("offline_import_backup_button"),
                ) {
                    Text(stringResource(R.string.settings_import), maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        return
    }

    SettingsCard(title = stringResource(R.string.settings_account_title)) {
        when (val acc = state.accountState) {
            AccountState.SignedOut -> {
                Text(
                    text = stringResource(R.string.settings_account_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(
                    onClick = onOpenAuth,
                    modifier = Modifier.fillMaxWidth().testTag("open_auth_button"),
                ) {
                    Text(stringResource(R.string.settings_sign_in_cta), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            is AccountState.SignedIn -> SignedInAccountSection(
                account = acc,
                syncState = state.syncState,
                isBusy = state.isAuthBusy,
                onSyncNow = onSyncNow,
                onRestoreCloud = onRestoreCloud,
                onRequestLogout = onRequestLogout,
                onRequestDelete = onRequestDelete,
            )
        }
        if (!DistributionInfo.IS_FOSS) {
            AccountLegalLinks()
        }
    }
}

@Composable
private fun AccountLegalLinks() {
    val context = LocalContext.current
    val privacyUrl = stringResource(R.string.url_privacy_policy)
    val deletionUrl = stringResource(R.string.url_account_deletion)

    HorizontalDivider()
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        TextButton(
            onClick = { openExternalUrl(context, privacyUrl) },
            modifier = Modifier.heightIn(min = 48.dp).testTag("account_privacy_link_button"),
        ) {
            Text(stringResource(R.string.label_privacy_portal))
        }
        TextButton(
            onClick = { openExternalUrl(context, deletionUrl) },
            modifier = Modifier.heightIn(min = 48.dp).testTag("account_delete_portal_link_button"),
        ) {
            Text(stringResource(R.string.label_account_deletion_portal))
        }
    }
}

@Composable
private fun SignedInAccountSection(
    account: AccountState.SignedIn,
    syncState: CloudSyncState,
    isBusy: Boolean,
    onSyncNow: () -> Unit,
    onRestoreCloud: () -> Unit,
    onRequestLogout: () -> Unit,
    onRequestDelete: () -> Unit,
) {
    val initials = account.displayName
        .split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercaseChar().toString() }
        .ifBlank { "KC" }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier.size(44.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = initials,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = account.displayName,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${account.email} · ${account.provider}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
    CloudSyncStatusBanner(syncState = syncState)
    AccountSyncActionButtons(
        isBusy = isBusy,
        onSyncNow = onSyncNow,
        onRestoreCloud = onRestoreCloud,
        onRequestLogout = onRequestLogout,
        onRequestDelete = onRequestDelete,
    )
}

@Composable
private fun CloudSyncStatusBanner(syncState: CloudSyncState) {
    val syncLabel = when (syncState.status) {
        CloudSyncStatus.IDLE -> stringResource(R.string.settings_sync_idle)
        CloudSyncStatus.SYNCING -> stringResource(R.string.settings_sync_syncing)
        CloudSyncStatus.SYNCED -> {
            val fmt = SimpleDateFormat("MMM d, HH:mm", Locale.getDefault())
            val timeStr = fmt.format(Date(syncState.lastSyncedAtMillis))
            stringResource(R.string.settings_sync_last, timeStr)
        }
        CloudSyncStatus.ERROR -> syncState.statusDetail.ifBlank { stringResource(R.string.settings_sync_paused) }
    }
    Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(Icons.Outlined.CloudSync, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
            Text(syncLabel, style = MonoDimensionStyle, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun AccountSyncActionButtons(
    isBusy: Boolean,
    onSyncNow: () -> Unit,
    onRestoreCloud: () -> Unit,
    onRequestLogout: () -> Unit,
    onRequestDelete: () -> Unit,
) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
            onClick = onSyncNow,
            enabled = !isBusy,
            modifier = Modifier.weight(1f).testTag("sync_now_button"),
        ) {
            Icon(Icons.Outlined.CloudSync, contentDescription = null)
            Spacer(Modifier.width(4.dp))
            Text(stringResource(R.string.settings_sync_now), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        OutlinedButton(
            onClick = onRestoreCloud,
            enabled = !isBusy,
            modifier = Modifier.weight(1f).testTag("restore_cloud_button"),
        ) {
            Icon(Icons.Outlined.CloudDownload, contentDescription = null)
            Spacer(Modifier.width(4.dp))
            Text(stringResource(R.string.settings_restore), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
    @OptIn(ExperimentalLayoutApi::class)
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        OutlinedButton(
            onClick = onRequestLogout,
            enabled = !isBusy,
            modifier = Modifier.testTag("logout_button"),
        ) {
            Text(stringResource(R.string.settings_log_out), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        TextButton(
            onClick = onRequestDelete,
            enabled = !isBusy,
            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
            modifier = Modifier.testTag("delete_account_button"),
        ) {
            Icon(Icons.Outlined.DeleteForever, contentDescription = null)
            Spacer(Modifier.width(4.dp))
            Text(stringResource(R.string.settings_delete_account), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun SubscriptionSummaryCard(state: WorkshopUiState, onOpenSubscription: () -> Unit) {
    SettingsCard(title = stringResource(R.string.settings_subscription_title)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text =
                    stringResource(
                        if (state.isPro) R.string.settings_plan_pro_title else R.string.settings_plan_free_title,
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text =
                    stringResource(
                        if (state.isPro) R.string.settings_plan_pro_desc else R.string.settings_plan_free_desc,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
            Surface(
                shape = MaterialTheme.shapes.extraSmall,
                color = if (state.isPro) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                },
            ) {
                Text(
                    text = stringResource(if (state.isPro) R.string.badge_pro else R.string.badge_free),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (state.isPro) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
        }
        OutlinedButton(
            onClick = onOpenSubscription,
            modifier = Modifier.fillMaxWidth().testTag("open_subscription_button"),
        ) {
            Icon(Icons.Outlined.WorkspacePremium, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.settings_manage_plan_cta), maxLines = 1, overflow = TextOverflow.Ellipsis)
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
    SettingsCard(title = stringResource(R.string.settings_units_kerf_title)) {
        Text(stringResource(R.string.settings_measurement_units), style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            UnitSystem.entries.forEach { unit ->
                FilterChip(
                    selected = prefs.unitSystem == unit,
                    onClick = { onSetUnitSystem(unit) },
                    label = {
                        Text(stringResource(unit.labelRes), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    },
                    modifier = Modifier.testTag("unit_chip_${unit.name.lowercase(Locale.US)}"),
                )
            }
        }
        Text(
            text =
            stringResource(
                R.string.settings_saw_blade_kerf,
                DimensionFormatter.formatKerf(prefs.defaultKerfMm, prefs.unitSystem),
            ),
            style = MaterialTheme.typography.labelLarge,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KerfPresetsMm.forEachIndexed { idx, kerfMm ->
                val label = DimensionFormatter.formatKerf(kerfMm, prefs.unitSystem)
                FilterChip(
                    selected = abs(prefs.defaultKerfMm - kerfMm) < 0.1,
                    onClick = { onSetKerfMm(kerfMm) },
                    label = {
                        Text(label, style = MonoDimensionStyle, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    },
                    modifier = Modifier.testTag("kerf_preset_$idx"),
                )
            }
        }
        Text(stringResource(R.string.settings_edge_trim_margin), style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TrimPresetsMm.forEachIndexed { idx, trimMm ->
                val label = DimensionFormatter.formatDimension(trimMm, prefs.unitSystem)
                FilterChip(
                    selected = abs(prefs.defaultEdgeTrimMm - trimMm) < 0.1,
                    onClick = { onSetEdgeTrimMm(trimMm) },
                    label = {
                        Text(label, style = MonoDimensionStyle, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    },
                    modifier = Modifier.testTag("trim_preset_$idx"),
                )
            }
        }
        Text(stringResource(R.string.settings_default_grain_lock), style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GrainDirection.entries.forEach { grain ->
                FilterChip(
                    selected = prefs.defaultGrainLock == grain,
                    onClick = { onSetDefaultGrain(grain) },
                    modifier = Modifier.testTag("settings_grain_${grain.name.lowercase(Locale.US)}"),
                    label = {
                        Text(stringResource(grain.labelRes), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    },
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
    onSetHaptics: (Boolean) -> Unit,
) {
    SettingsCard(title = stringResource(R.string.settings_appearance_title)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ThemeMode.entries.forEach { mode ->
                FilterChip(
                    selected = prefs.themeMode == mode,
                    onClick = { onSetThemeMode(mode) },
                    label = {
                        Text(stringResource(mode.labelRes), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    },
                    modifier = Modifier.testTag("theme_chip_${mode.name.lowercase(Locale.US)}"),
                )
            }
        }
        SettingsToggleRow(
            title = stringResource(R.string.settings_dynamic_color_title),
            subtitle = stringResource(R.string.settings_dynamic_color_subtitle),
            checked = prefs.dynamicColor,
            onCheckedChange = onSetDynamicColor,
            testTag = "dynamic_color_switch",
        )
        SettingsToggleRow(
            title = stringResource(R.string.settings_haptics_title),
            subtitle = stringResource(R.string.settings_haptics_subtitle),
            checked = prefs.hapticsEnabled,
            onCheckedChange = onSetHaptics,
            testTag = "haptics_switch",
        )
    }
}

@Composable
private fun DataPrivacyCard(
    onExportJson: () -> Unit,
    onImportJson: () -> Unit,
    onClearCache: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenTerms: () -> Unit,
) {
    SettingsCard(title = stringResource(R.string.settings_data_privacy_title)) {
        SettingsActionRow(
            icon = Icons.Outlined.Download,
            label = stringResource(R.string.settings_export_json),
            onClick = onExportJson,
            testTag = "export_json_backup_row",
        )
        HorizontalDivider()
        SettingsActionRow(
            icon = Icons.Outlined.UploadFile,
            label = stringResource(R.string.settings_import_json),
            onClick = onImportJson,
            testTag = "import_json_backup_row",
        )
        HorizontalDivider()
        SettingsActionRow(
            icon = Icons.Outlined.DeleteForever,
            label = stringResource(R.string.settings_clear_cache),
            onClick = onClearCache,
            testTag = "clear_cache_row",
        )
        HorizontalDivider()
        SettingsActionRow(
            icon = Icons.Outlined.Lock,
            label = stringResource(R.string.settings_privacy_policy),
            onClick = onOpenPrivacy,
            testTag = "privacy_policy_row",
        )
        HorizontalDivider()
        SettingsActionRow(
            icon = Icons.Outlined.Description,
            label = stringResource(R.string.settings_terms_service),
            onClick = onOpenTerms,
            testTag = "terms_service_row",
        )
    }
}

@Composable
private fun AboutAndGrowthCard(context: Context, onOpenLicenses: () -> Unit) {
    val shareTitle = stringResource(R.string.settings_share_app)
    val shareText = stringResource(R.string.settings_share_text)
    SettingsCard(title = stringResource(R.string.settings_about_title)) {
        SettingsActionRow(
            icon = Icons.Outlined.StarOutline,
            label = stringResource(R.string.settings_rate_app),
            onClick = {
                val target = if (DistributionInfo.IS_FOSS) {
                    "https://github.com/maansinghsidhu/kerf-craft"
                } else {
                    "https://play.google.com/store/apps/details?id=${context.packageName}"
                }
                openExternalUrl(context, target)
            },
            testTag = "rate_app_row",
        )
        HorizontalDivider()
        SettingsActionRow(
            icon = Icons.Outlined.Share,
            label = shareTitle,
            onClick = {
                val share = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, shareText)
                }
                runCatching {
                    context.startActivity(
                        Intent.createChooser(share, shareTitle).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    )
                }
            },
            testTag = "share_app_row",
        )
        HorizontalDivider()
        SettingsActionRow(
            icon = Icons.Outlined.Feedback,
            label = stringResource(R.string.settings_send_feedback),
            onClick = { openExternalUrl(context, "https://github.com/maansinghsidhu/kerf-craft/issues") },
            testTag = "feedback_row",
        )
        HorizontalDivider()
        SettingsActionRow(
            icon = Icons.Outlined.Description,
            label = stringResource(R.string.settings_open_source_licenses),
            onClick = onOpenLicenses,
            testTag = "licenses_row",
        )
        Text(
            text =
            stringResource(
                R.string.settings_version_format,
                BuildConfig.VERSION_NAME,
                BuildConfig.VERSION_CODE,
                DistributionInfo.CHANNEL,
            ),
            style = MonoDimensionStyle,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun DeveloperPreviewSection(isPro: Boolean, onSetPreviewTier: (AppTier) -> Unit) {
    var expanded by rememberSaveable { mutableStateOf(false) }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable { expanded = !expanded }
                    .padding(vertical = 4.dp)
                    .testTag("developer_tools_toggle"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.settings_preview_controls_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Icon(
                    imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription =
                    stringResource(
                        if (expanded) R.string.cd_collapse_preview else R.string.cd_expand_preview,
                    ),
                )
            }
            AnimatedVisibility(visible = expanded) {
                SettingsToggleRow(
                    title = stringResource(R.string.settings_pro_tier_title),
                    subtitle = stringResource(R.string.settings_pro_tier_subtitle),
                    checked = isPro,
                    onCheckedChange = { enabled -> onSetPreviewTier(if (enabled) AppTier.PRO else AppTier.FREE) },
                    testTag = "tier_pro_switch",
                )
            }
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
) {
    Row(
        modifier =
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
            .padding(vertical = 4.dp)
            .testTag(testTag),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(8.dp))
        Switch(checked = checked, onCheckedChange = null)
    }
}

@Composable
private fun SettingsActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Icon(
            Icons.AutoMirrored.Outlined.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun SettingsCard(title: String, content: @Composable () -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.titleLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
            content()
        }
    }
}
