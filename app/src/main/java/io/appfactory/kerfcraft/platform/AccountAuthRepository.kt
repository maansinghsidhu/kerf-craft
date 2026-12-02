package io.appfactory.kerfcraft.platform

import android.app.Activity
import kotlinx.coroutines.flow.StateFlow

sealed interface AccountState {
    data object SignedOut : AccountState

    data class SignedIn(
        val uid: String,
        val displayName: String,
        val email: String,
        val provider: String,
        val isPreviewSession: Boolean = false,
    ) : AccountState
}

enum class CloudSyncStatus {
    IDLE,
    SYNCING,
    SYNCED,
    ERROR,
}

data class CloudSyncState(
    val status: CloudSyncStatus = CloudSyncStatus.IDLE,
    val lastSyncedAtMillis: Long = 0L,
    val statusDetail: String = "",
)

sealed interface DeleteAccountResult {
    data object Success : DeleteAccountResult

    data class RequiresRecentLogin(
        val requiresPassword: Boolean,
        val email: String,
    ) : DeleteAccountResult

    data class Failure(val message: String) : DeleteAccountResult
}

data class CloudRestoreData(
    val payloadJson: String?,
    val preferencesMap: Map<String, String> = emptyMap(),
)

/**
 * Optional Google OAuth + Email/Password Firebase Auth & Cloud Backup abstraction.
 * Never blocks offline-first launch; `foss` uses local-only backup storage and
 * `play` uses Credential Manager + isolated Firebase Auth Tenant + Named Firestore DB.
 */
interface AccountAuthRepository {
    val accountState: StateFlow<AccountState>
    val syncState: StateFlow<CloudSyncState>
    val isFirebaseConfigured: Boolean
    val supportsCloudAuth: Boolean

    suspend fun signIn(activity: Activity? = null): Result<AccountState.SignedIn>

    suspend fun signInWithEmail(email: String, password: String): Result<AccountState.SignedIn>

    suspend fun signUpWithEmail(displayName: String, email: String, password: String): Result<AccountState.SignedIn>

    suspend fun sendPasswordReset(email: String): Result<Unit>

    suspend fun syncBackup(payloadJson: String, itemCount: Int, preferences: Map<String, Any>): Result<Long>

    suspend fun restoreBackup(): Result<CloudRestoreData>

    suspend fun deleteAccount(reauthPassword: String? = null, activity: Activity? = null): DeleteAccountResult

    suspend fun signOut()
}
