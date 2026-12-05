package io.appfactory.kerfcraft.ui

import android.content.Context
import android.net.Uri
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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

private const val MAX_IMPORT_BYTES = 2 * 1024 * 1024

internal suspend inline fun <T> runSuspendCatching(crossinline block: suspend () -> T): Result<T> =
    runCatching { block() }.onFailure { err ->
        if (err is CancellationException) throw err
    }

internal class WorkshopAccountExportHandler(
    private val deps: WorkshopViewModelDeps,
    private val scope: CoroutineScope,
    private val updateOverrides: ((LocalUiOverrides) -> LocalUiOverrides) -> Unit,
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
            WorkshopAction.DismissReauthPrompt -> updateOverrides { it.copy(pendingReauthForDelete = null) }
            WorkshopAction.ClearAuthFeedback -> updateOverrides { it.copy(authError = null) }
            WorkshopAction.SignOut -> signOut()
            else -> Unit
        }
    }

    fun handleExportAction(action: WorkshopAction) {
        val state = stateProvider()
        scope.launch {
            runSuspendCatching {
                when (action) {
                    is WorkshopAction.ExportBackupJson -> exportBackupJson(action.context.applicationContext)
                    is WorkshopAction.ImportBackupUri -> importBackupFromUri(action.uri)
                    is WorkshopAction.ClearExportCache -> clearExportCacheFiles(action.context.applicationContext)
                    else -> {
                        val exported = exportProjectArtifact(deps, action, state)
                        if (exported != null) postMessage(exported)
                    }
                }
            }.onFailure { err ->
                postMessage(
                    err.message
                        ?: resolveText(
                            R.string.msg_file_action_failed,
                            "Could not complete file action. Check file format and storage.",
                        ),
                )
            }
        }
    }

    private suspend fun exportBackupJson(context: Context) {
        val ioContext = deps.appContext ?: context.applicationContext
        val payload = deps.repository.exportBackupPayload()
        val file = deps.exporter.exportBackupJsonFile(ioContext, payload)
        val shareTitle = AppLocaleManager.wrapContext(ioContext).getString(R.string.msg_backup_share_title)
        deps.exporter.shareFile(ioContext, file, "application/json", shareTitle)
        postMessage(
            resolveText(
                R.string.msg_exported_backup,
                "Exported local backup (${payload.projects.size} projects)",
                payload.projects.size,
            ),
        )
    }

    private suspend fun importBackupFromUri(uri: Uri) {
        val ioContext = checkNotNull(deps.appContext) { "Application context unavailable." }
        val rawJson = readBackupJsonFromUri(ioContext, uri)
        val count = importWorkshopBackup(deps, updateOverrides, refreshWidget, rawJson)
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

    private suspend fun clearExportCacheFiles(context: Context) {
        val ioContext = deps.appContext ?: context.applicationContext
        val removed = deps.exporter.clearExportCache(ioContext)
        postMessage(
            resolveText(R.string.msg_cleared_cache, "Cleared $removed cached export file(s)", removed),
        )
    }

    private fun runAuthRequest(block: suspend () -> Result<AccountState.SignedIn>) {
        scope.launch {
            updateOverrides { it.copy(isAuthBusy = true, authError = null) }
            runSuspendCatching { block().getOrThrow() }
                .onSuccess { signedIn ->
                    updateOverrides {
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
                    updateOverrides {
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
            updateOverrides { it.copy(isAuthBusy = true, authError = null) }
            runSuspendCatching { deps.accountAuthRepository.sendPasswordReset(email).getOrThrow() }
                .onSuccess {
                    updateOverrides { it.copy(isAuthBusy = false) }
                    postMessage(
                        resolveText(
                            R.string.msg_password_reset_sent,
                            "Password reset instructions sent if an account exists.",
                        ),
                    )
                }.onFailure { err ->
                    updateOverrides {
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
            runSuspendCatching { deps.accountAuthRepository.signOut() }
                .onSuccess {
                    updateOverrides { it.copy(pendingReauthForDelete = null, authError = null) }
                    postMessage(
                        resolveText(R.string.msg_signed_out, "Signed out. Your local projects remain safe on-device."),
                    )
                }.onFailure { err ->
                    postMessage(err.message ?: resolveText(R.string.msg_file_action_failed, "Sign-out failed."))
                }
        }
    }

    private fun syncWorkshopToCloud() {
        scope.launch {
            updateOverrides { it.copy(isAuthBusy = true) }
            runSuspendCatching {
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
                updateOverrides { it.copy(isAuthBusy = false) }
                postMessage(resolveText(R.string.msg_cloud_synced, "Workshop backup synced to cloud."))
            }.onFailure { err ->
                updateOverrides { it.copy(isAuthBusy = false) }
                postMessage(err.message ?: resolveText(R.string.msg_cloud_sync_unavailable, "Cloud sync unavailable."))
            }
        }
    }

    private fun restoreWorkshopFromCloud() {
        scope.launch {
            updateOverrides { it.copy(isAuthBusy = true) }
            runSuspendCatching {
                val restored = deps.accountAuthRepository.restoreBackup().getOrThrow()
                if (restored.preferencesMap.isNotEmpty()) {
                    deps.preferencesRepository.applyCloudPreferences(restored.preferencesMap)
                }
                val raw = restored.payloadJson
                if (!raw.isNullOrBlank()) {
                    val payload = withContext(Dispatchers.Default) { deps.exporter.decodeBackupJson(raw) }
                    val firstId = deps.repository.restoreBackupPayload(payload)
                    if (firstId != null) deps.preferencesRepository.setActiveProjectId(firstId)
                    payload.projects.size
                } else {
                    0
                }
            }.onSuccess { projectCount ->
                updateOverrides {
                    it.copy(
                        isAuthBusy = false,
                        selectedSheetIndex = 0,
                        selectedPlacedPart = null,
                        completedCutStepIds = emptySet(),
                        advisorReport = null,
                        isAnalyzingAdvisor = false,
                        editingPartId = null,
                    )
                }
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
                updateOverrides { it.copy(isAuthBusy = false) }
                postMessage(
                    err.message ?: resolveText(R.string.msg_cloud_restore_failed, "Could not restore cloud backup."),
                )
            }
        }
    }

    private fun performDeleteAccount(action: WorkshopAction.DeleteAccount) {
        scope.launch {
            updateOverrides { it.copy(isAuthBusy = true, authError = null) }
            runSuspendCatching { deps.accountAuthRepository.deleteAccount(action.reauthPassword, action.activity) }
                .onSuccess { res ->
                    when (res) {
                        DeleteAccountResult.Success ->
                            updateOverrides {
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
                            updateOverrides {
                                it.copy(isAuthBusy = false, pendingReauthForDelete = res)
                            }
                        is DeleteAccountResult.Failure ->
                            updateOverrides {
                                it.copy(
                                    isAuthBusy = false,
                                    pendingReauthForDelete = null,
                                    statusMessage = res.message,
                                )
                            }
                    }
                }.onFailure { err ->
                    updateOverrides {
                        it.copy(
                            isAuthBusy = false,
                            pendingReauthForDelete = null,
                            statusMessage = err.message ?: resolveText(
                                R.string.msg_file_action_failed,
                                "Account deletion failed.",
                            ),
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
        updateOverrides { it.copy(statusMessage = message) }
    }
}

private suspend fun readBackupJsonFromUri(context: Context, uri: Uri): String = withContext(Dispatchers.IO) {
    val localized = AppLocaleManager.wrapContext(context)
    context.contentResolver.openInputStream(uri)?.use { stream ->
        val output = ByteArrayOutputStream()
        val chunk = ByteArray(DEFAULT_BUFFER_SIZE)
        var count = stream.read(chunk)
        while (count != -1) {
            if (output.size() + count > MAX_IMPORT_BYTES) {
                error(localized.getString(R.string.backup_too_large))
            }
            output.write(chunk, 0, count)
            count = stream.read(chunk)
        }
        output.toByteArray().toString(Charsets.UTF_8)
    } ?: error(localized.getString(R.string.backup_unable_open))
}

private suspend fun importWorkshopBackup(
    deps: WorkshopViewModelDeps,
    updateOverrides: ((LocalUiOverrides) -> LocalUiOverrides) -> Unit,
    refreshWidget: suspend () -> Unit,
    rawJson: String,
): Int? {
    val payload = withContext(Dispatchers.Default) { deps.exporter.decodeBackupJson(rawJson) }
    val firstId = deps.repository.restoreBackupPayload(payload) ?: return null
    deps.preferencesRepository.setActiveProjectId(firstId)
    updateOverrides {
        it.copy(
            selectedSheetIndex = 0,
            selectedPlacedPart = null,
            completedCutStepIds = emptySet(),
            advisorReport = null,
            isAnalyzingAdvisor = false,
            editingPartId = null,
        )
    }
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
                val ioContext = deps.appContext ?: action.context.applicationContext
                val localized = AppLocaleManager.wrapContext(ioContext)
                val file = deps.exporter.exportTextFile(ioContext, project, state.parts, plan, unit)
                val title = localized.getString(R.string.msg_share_txt_title)
                deps.exporter.shareFile(ioContext, file, "text/plain", title)
                localized.getString(R.string.msg_exported_file, file.name)
            }
            is WorkshopAction.ExportCsv -> {
                val ioContext = deps.appContext ?: action.context.applicationContext
                val localized = AppLocaleManager.wrapContext(ioContext)
                val file = deps.exporter.exportCsvFile(ioContext, project, state.parts, unit)
                val title = localized.getString(R.string.msg_share_csv_title)
                deps.exporter.shareFile(ioContext, file, "text/csv", title)
                localized.getString(R.string.msg_exported_file, file.name)
            }
            is WorkshopAction.ExportPdf ->
                exportPdfArtifact(deps.appContext ?: action.context.applicationContext, deps, state)
            is WorkshopAction.ExportPng ->
                exportPngArtifact(deps.appContext ?: action.context.applicationContext, deps, state)
            else -> null
        }
    }
}

private suspend fun exportPdfArtifact(
    context: Context,
    deps: WorkshopViewModelDeps,
    state: WorkshopUiState,
): String? {
    val project = state.activeProject
    val plan = state.plan
    val localized = AppLocaleManager.wrapContext(context)
    return when {
        project == null || plan == null -> null
        !state.isPro -> localized.getString(R.string.msg_pdf_requires_pro)
        plan.sheets.isEmpty() -> localized.getString(R.string.msg_pdf_needs_part)
        else -> {
            val file = deps.exporter.exportBlueprintPdf(context, project, plan, state.preferences.unitSystem)
            deps.exporter.shareFile(context, file, "application/pdf", localized.getString(R.string.msg_share_pdf_title))
            localized.getString(R.string.msg_exported_file, file.name)
        }
    }
}

private suspend fun exportPngArtifact(
    context: Context,
    deps: WorkshopViewModelDeps,
    state: WorkshopUiState,
): String? {
    val project = state.activeProject
    val sheet = state.plan?.sheets?.getOrNull(state.selectedSheetIndex)
    val localized = AppLocaleManager.wrapContext(context)
    return when {
        project == null || sheet == null -> null
        !state.isPro -> localized.getString(R.string.msg_png_requires_pro)
        else -> {
            val file = deps.exporter.exportCutMapPng(context, project, sheet, state.preferences.unitSystem)
            deps.exporter.shareFile(context, file, "image/png", localized.getString(R.string.msg_share_png_title))
            localized.getString(R.string.msg_exported_file, file.name)
        }
    }
}
