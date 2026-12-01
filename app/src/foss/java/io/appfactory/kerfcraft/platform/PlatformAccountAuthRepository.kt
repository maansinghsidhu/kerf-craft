package io.appfactory.kerfcraft.platform

import android.app.Activity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Zero-GMS, 100% FOSS local account repository for F-Droid and GitHub Releases.
 */
class PlatformAccountAuthRepository : AccountAuthRepository {
    private val _accountState = MutableStateFlow<AccountState>(AccountState.SignedOut)
    override val accountState: StateFlow<AccountState> = _accountState.asStateFlow()
    override val isFirebaseConfigured: Boolean = false

    override suspend fun signIn(activity: Activity?): Result<AccountState.SignedIn> {
        val local =
            AccountState.SignedIn(
                uid = "foss-local",
                displayName = "Local Profile",
                email = "offline@local.device",
                provider = "Local (FOSS)",
                isPreviewSession = true,
            )
        _accountState.value = local
        return Result.success(local)
    }

    override suspend fun signOut() {
        _accountState.value = AccountState.SignedOut
    }
}
