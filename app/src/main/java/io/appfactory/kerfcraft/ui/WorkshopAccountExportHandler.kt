package io.appfactory.kerfcraft.ui

import androidx.annotation.StringRes
import io.appfactory.kerfcraft.R
import io.appfactory.kerfcraft.data.export.clearExportCache
import io.appfactory.kerfcraft.data.export.decodeBackupJson
import io.appfactory.kerfcraft.data.export.encodeBackupJson
import io.appfactory.kerfcraft.data.export.exportBackupJsonFile
import io.appfactory.kerfcraft.data.preferences.applyCloudPreferences
import io.appfactory.kerfcraft.platform.AccountState
import io.appfactory.kerfcraft.platform.AppLocaleManager
import io.appfactory.kerfcraft.platform.DeleteAccountResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal class WorkshopAccountExportHandler(
    private val deps: WorkshopViewModelDeps,
    private val scope: CoroutineScope,
    private val overrides: MutableStateFlow<LocalUiOverrides>,
    private val stateProvider: () -> WorkshopUiState,
    private val refreshWidget: suspend () -> Unit,
) {
    fun handleAuthAction(action: WorkshopAction) {
        when (action) {
            is WorkshopAction.SignIn -> runAuthRequest { deps.accountAuthRepository.signIn(action.activity) }
            is WorkshopAction.SignInWithEmail ->
                runAuthRequest { deps.accountAuthRepository.signInWithEmail(action.email, action.password) }
            is WorkshopAction.SignUpWithEmail ->
                runAuthRequest {
                    deps.accountAuthRepository.signUpWithEmail(action.displayName, action.email, action.password)
                }
            is WorkshopAction.SendPasswordReset -> sendPasswordReset(action.email)
            WorkshopAction.SyncNow -> syncWorkshopToCloud()
            WorkshopAction.RestoreFromCloud -> restoreWorkshopFromCloud()
            is WorkshopAction.DeleteAccount -> performDeleteAccount(action)
            WorkshopAction.DismissReauthPrompt -> overrides.update { it.copy(pendingReauthForDelete = null) }
            WorkshopAction.ClearAuthFeedback -> overrides.update { it.copy(authError = null) }
            WorkshopAction.SignOut -> signOut()
            else -> Unit
        }
    }

    fun handleExportAction(action: WorkshopAction) {
        val state = stateProvider()
        scope.launch {
            runCatching {
                when (action) {
                    is WorkshopAction.ExportBackupJson -> {
                        val payload = deps.repository.exportBackupPayload()
                        val file = deps.exporter.exportBackupJsonFile(action.context, payload)
                        val shareTitle = action.context.getString(R.string.msg_backup_share_title)
                        deps.exporter.shareFile(action.context, file, "application/json", shareTitle)
                        postMessage(
                            resolveText(
                                R.string.msg_exported_backup,
                                "Exported local backup (${payload.projects.size} projects)",
                                payload.projects.size,
                            ),
                        )
                    }
                    is WorkshopAction.ImportBackupJson -> {
                        val count = importWorkshopBackup(deps, overrides, refreshWidget, action.rawJson)
                        if (count != null) {
                            postMessage(
                                resolveText(
                                    R.string.msg_restored_backup,
                                    "Restored $count project(s) from backup",
                                    count,
                                ),
                            )
                        } else {
                            postMessage(
                                resolveText(R.string.msg_backup_empty, "Backup file did not contain any cut projects"),
                            )
                        }
                    }
                    is WorkshopAction.ClearExportCache -> {
                        val removed = deps.exporter.clearExportCache(action.context)
                        postMessage(
                            resolveText(R.string.msg_cleared_cache, "Cleared $removed cached export file(s)", removed),
                        )
                    }
                    else -> {
                        val exported = exportProjectArtifact(deps, action, state)
                        if (exported != null) postMessage(exported)
                    }
                }
            }.onFailure {
                postMessage(
                    resolveText(
                        R.string.msg_file_action_failed,
                        "Could not complete file action. Check file format and storage.",
                    ),
                )
            }
        }
    }

    private fun runAuthRequest(block: suspend () -> Result<AccountState.SignedIn>) {
        scope.launch {
            overrides.update { it.copy(isAuthBusy = true, authError = null) }
            block()
                .onSuccess { signedIn ->
                    overrides.update {
                        it.copy(
                            isAuthBusy = false,
                            authError = null,
                            authSuccessTick = it.authSuccessTick + 1,
                            statusMessage =
                            resolveText(
                                R.string.msg_signed_in_as,
                                "Signed in as ${signedIn.displayName}",
                                signedIn.displayName,
                            ),
                        )
                    }
                }.onFailure { err ->
                    overrides.update {
                        it.copy(
                            isAuthBusy = false,
                            authError =
                            err.message
                                ?: resolveText(R.string.msg_sign_in_cancelled, "Sign-in cancelled or unavailable."),
                        )
                    }
                }
        }
    }

    private fun sendPasswordReset(email: String) {
        scope.launch {
            overrides.update { it.copy(isAuthBusy = true, authError = null) }
            deps.accountAuthRepository
                .sendPasswordReset(email)
                .onSuccess {
                    overrides.update { it.copy(isAuthBusy = false) }
                    postMessage(
                        resolveText(
                            R.string.msg_password_reset_sent,
                            "Password reset instructions sent if an account exists.",
                        ),
                    )
                }.onFailure { err ->
                    overrides.update {
                        it.copy(
                            isAuthBusy = false,
                            authError =
                            err.message
                                ?: resolveText(
                                    R.string.msg_password_reset_failed,
                                    "Could not send password reset email.",
                                ),
                        )
                    }
                }
        }
    }

    private fun signOut() {
        scope.launch {
            deps.accountAuthRepository.signOut()
            overrides.update { it.copy(pendingReauthForDelete = null, authError = null) }
            postMessage(
                resolveText(R.string.msg_signed_out, "Signed out. Your local projects remain safe on-device."),
            )
        }
    }

    private fun syncWorkshopToCloud() {
        scope.launch {
            overrides.update { it.copy(isAuthBusy = true) }
            runCatching {
                val payload = deps.repository.exportBackupPayload()
                val json = deps.exporter.encodeBackupJson(payload)
                val prefs = stateProvider().preferences
                val prefsMap = mapOf(
                    "unitSystem" to prefs.unitSystem.name,
                    "themeMode" to prefs.themeMode.name,
                    "dynamicColor" to prefs.dynamicColor,
                    "hapticsEnabled" to prefs.hapticsEnabled,
                    "defaultKerfMm" to prefs.defaultKerfMm,
                    "defaultEdgeTrimMm" to prefs.defaultEdgeTrimMm,
                    "defaultGrainLock" to prefs.defaultGrainLock.name,
                    "useOffcutsFirst" to prefs.useOffcutsFirst,
                )
                deps.accountAuthRepository.syncBackup(json, payload.totalItemCount, prefsMap).getOrThrow()
            }.onSuccess {
                overrides.update { it.copy(isAuthBusy = false) }
                postMessage(resolveText(R.string.msg_cloud_synced, "Workshop backup synced to cloud."))
            }.onFailure { err ->
                overrides.update { it.copy(isAuthBusy = false) }
                postMessage(err.message ?: resolveText(R.string.msg_cloud_sync_unavailable, "Cloud sync unavailable."))
            }
        }
    }

    private fun restoreWorkshopFromCloud() {
        scope.launch {
            overrides.update { it.copy(isAuthBusy = true) }
            runCatching {
                val restored = deps.accountAuthRepository.restoreBackup().getOrThrow()
                if (restored.preferencesMap.isNotEmpty()) {
                    deps.preferencesRepository.applyCloudPreferences(restored.preferencesMap)
                }
                val raw = restored.payloadJson
                if (!raw.isNullOrBlank()) {
                    val payload = deps.exporter.decodeBackupJson(raw)
                    val firstId = deps.repository.restoreBackupPayload(payload)
                    if (firstId != null) deps.preferencesRepository.setActiveProjectId(firstId)
                    payload.projects.size
                } else {
                    0
                }
            }.onSuccess { projectCount ->
                overrides.update { it.copy(isAuthBusy = false, selectedSheetIndex = 0, selectedPlacedPart = null) }
                refreshWidget()
                val msg =
                    if (projectCount > 0) {
                        resolveText(
                            R.string.msg_cloud_restored,
                            "Restored $projectCount project(s) from cloud.",
                            projectCount,
                        )
                    } else {
                        resolveText(R.string.msg_cloud_no_backup, "No cloud backup found yet.")
                    }
                postMessage(msg)
            }.onFailure { err ->
                overrides.update { it.copy(isAuthBusy = false) }
                postMessage(
                    err.message ?: resolveText(R.string.msg_cloud_restore_failed, "Could not restore cloud backup."),
                )
            }
        }
    }

    private fun performDeleteAccount(action: WorkshopAction.DeleteAccount) {
        scope.launch {
            overrides.update { it.copy(isAuthBusy = true, authError = null) }
            when (val res = deps.accountAuthRepository.deleteAccount(action.reauthPassword, action.activity)) {
                DeleteAccountResult.Success ->
                    overrides.update {
                        it.copy(
                            isAuthBusy = false,
                            pendingReauthForDelete = null,
                            statusMessage =
                            resolveText(
                                R.string.msg_account_deleted,
                                "Account and cloud backups permanently deleted.",
                            ),
                        )
                    }
                is DeleteAccountResult.RequiresRecentLogin ->
                    overrides.update {
                        it.copy(isAuthBusy = false, pendingReauthForDelete = res)
                    }
                is DeleteAccountResult.Failure ->
                    overrides.update {
                        it.copy(
                            isAuthBusy = false,
                            pendingReauthForDelete = null,
                            statusMessage = res.message,
                        )
                    }
            }
        }
    }

    private fun resolveText(@StringRes resId: Int, fallback: String, vararg args: Any): String {
        val ctx = deps.appContext ?: return fallback
        return AppLocaleManager.wrapContext(ctx).getString(resId, *args)
    }

    private fun postMessage(message: String) {
        overrides.update { it.copy(statusMessage = message) }
    }
}

private suspend fun importWorkshopBackup(
    deps: WorkshopViewModelDeps,
    overrides: MutableStateFlow<LocalUiOverrides>,
    refreshWidget: suspend () -> Unit,
    rawJson: String,
): Int? {
    val payload = deps.exporter.decodeBackupJson(rawJson)
    val firstId = deps.repository.restoreBackupPayload(payload) ?: return null
    deps.preferencesRepository.setActiveProjectId(firstId)
    overrides.update { it.copy(selectedSheetIndex = 0, selectedPlacedPart = null) }
    refreshWidget()
    return payload.projects.size
}

private suspend fun exportProjectArtifact(
    deps: WorkshopViewModelDeps,
    action: WorkshopAction,
    state: WorkshopUiState,
): String? {
    val project = state.activeProject
    val plan = state.plan
    val unit = state.preferences.unitSystem
    return if (project == null || plan == null) {
        null
    } else {
        when (action) {
            is WorkshopAction.ExportText -> {
                val file = deps.exporter.exportTextFile(action.context, project, state.parts, plan, unit)
                val title = action.context.getString(R.string.msg_share_txt_title)
                deps.exporter.shareFile(action.context, file, "text/plain", title)
                action.context.getString(R.string.msg_exported_file, file.name)
            }
            is WorkshopAction.ExportCsv -> {
                val file = deps.exporter.exportCsvFile(action.context, project, state.parts, unit)
                val title = action.context.getString(R.string.msg_share_csv_title)
                deps.exporter.shareFile(action.context, file, "text/csv", title)
                action.context.getString(R.string.msg_exported_file, file.name)
            }
            is WorkshopAction.ExportPdf -> exportPdfArtifact(action.context, deps, state)
            is WorkshopAction.ExportPng -> exportPngArtifact(action.context, deps, state)
            else -> null
        }
    }
}

private suspend fun exportPdfArtifact(
    context: android.content.Context,
    deps: WorkshopViewModelDeps,
    state: WorkshopUiState,
): String? {
    val project = state.activeProject
    val plan = state.plan
    return when {
        project == null || plan == null -> null
        !state.isPro -> context.getString(R.string.msg_pdf_requires_pro)
        plan.sheets.isEmpty() -> context.getString(R.string.msg_pdf_needs_part)
        else -> {
            val file = deps.exporter.exportBlueprintPdf(context, project, plan, state.preferences.unitSystem)
            deps.exporter.shareFile(context, file, "application/pdf", context.getString(R.string.msg_share_pdf_title))
            context.getString(R.string.msg_exported_file, file.name)
        }
    }
}

private suspend fun exportPngArtifact(
    context: android.content.Context,
    deps: WorkshopViewModelDeps,
    state: WorkshopUiState,
): String? {
    val project = state.activeProject
    val sheet = state.plan?.sheets?.getOrNull(state.selectedSheetIndex)
    return when {
        project == null || sheet == null -> null
        !state.isPro -> context.getString(R.string.msg_png_requires_pro)
        else -> {
            val file = deps.exporter.exportCutMapPng(context, project, sheet, state.preferences.unitSystem)
            deps.exporter.shareFile(context, file, "image/png", context.getString(R.string.msg_share_png_title))
            context.getString(R.string.msg_exported_file, file.name)
        }
    }
}
