package io.appfactory.kerfcraft.platform

import android.app.Activity
import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Zero-GMS, 100% FOSS offline account repository for F-Droid and GitHub Releases.
 * Cloud Auth & Firestore sync are intentionally excluded from the FOSS flavor.
 */
class PlatformAccountAuthRepository() : AccountAuthRepository {
    constructor(
        @Suppress("UNUSED_PARAMETER") context: Context,
    ) : this()

    private val _accountState = MutableStateFlow<AccountState>(AccountState.SignedOut)
    override val accountState: StateFlow<AccountState> = _accountState.asStateFlow()

    private val _syncState = MutableStateFlow(CloudSyncState())
    override val syncState: StateFlow<CloudSyncState> = _syncState.asStateFlow()

    override val isFirebaseConfigured: Boolean = false
    override val supportsCloudAuth: Boolean = false

    override suspend fun signIn(activity: Activity?): Result<AccountState.SignedIn> =
        Result.failure(UnsupportedOperationException(FOSS_OFFLINE_MESSAGE))

    override suspend fun signInWithEmail(email: String, password: String): Result<AccountState.SignedIn> =
        Result.failure(UnsupportedOperationException(FOSS_OFFLINE_MESSAGE))

    override suspend fun signUpWithEmail(
        displayName: String,
        email: String,
        password: String,
    ): Result<AccountState.SignedIn> = Result.failure(UnsupportedOperationException(FOSS_OFFLINE_MESSAGE))

    override suspend fun sendPasswordReset(email: String): Result<Unit> =
        Result.failure(UnsupportedOperationException(FOSS_OFFLINE_MESSAGE))

    override suspend fun syncBackup(payloadJson: String, itemCount: Int, preferences: Map<String, Any>): Result<Long> =
        Result.failure(UnsupportedOperationException(FOSS_OFFLINE_MESSAGE))

    override suspend fun restoreBackup(): Result<CloudRestoreData> =
        Result.failure(UnsupportedOperationException(FOSS_OFFLINE_MESSAGE))

    override suspend fun deleteAccount(reauthPassword: String?, activity: Activity?): DeleteAccountResult {
        _accountState.value = AccountState.SignedOut
        _syncState.value = CloudSyncState()
        return DeleteAccountResult.Success
    }

    override suspend fun signOut() {
        _accountState.value = AccountState.SignedOut
        _syncState.value = CloudSyncState()
    }

    private companion object {
        const val FOSS_OFFLINE_MESSAGE =
            "FOSS build runs 100% offline. Use Local JSON Backup in Settings."
    }
}
