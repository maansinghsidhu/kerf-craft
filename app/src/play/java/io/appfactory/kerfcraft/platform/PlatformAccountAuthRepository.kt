package io.appfactory.kerfcraft.platform

import android.app.Activity
import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import io.appfactory.kerfcraft.BuildConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await

/**
 * Play-flavor Google OAuth (Credential Manager) + Firebase Auth repository.
 * Automatically falls back to a local Google Sign-In Preview session when
 * `src/play/google-services.json` or `GOOGLE_WEB_CLIENT_ID` is not provisioned yet.
 */
class PlatformAccountAuthRepository(
    private val context: Context,
) : AccountAuthRepository {
    private val _accountState = MutableStateFlow<AccountState>(AccountState.SignedOut)
    override val accountState: StateFlow<AccountState> = _accountState.asStateFlow()

    private fun resolveWebClientId(): String {
        if (BuildConfig.GOOGLE_WEB_CLIENT_ID.isNotBlank()) return BuildConfig.GOOGLE_WEB_CLIENT_ID
        val resId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
        return if (resId != 0) context.getString(resId) else ""
    }

    override val isFirebaseConfigured: Boolean
        get() =
            resolveWebClientId().isNotBlank() &&
                FirebaseApp.getApps(context).isNotEmpty()

    private fun tenantAuth(): FirebaseAuth =
        FirebaseAuth.getInstance().apply {
            val configuredTenantId = BuildConfig.FIREBASE_TENANT_ID.trim()
            if (configuredTenantId.isNotEmpty() && tenantId != configuredTenantId) {
                setTenantId(configuredTenantId)
            }
        }

    init {
        if (FirebaseApp.getApps(context).isNotEmpty()) {
            tenantAuth().currentUser?.let { user ->
                _accountState.value =
                    AccountState.SignedIn(
                        uid = user.uid,
                        displayName = user.displayName ?: "Google User",
                        email = user.email ?: "",
                        provider = "Google + Firebase",
                        isPreviewSession = false,
                    )
            }
        }
    }

    override suspend fun signIn(activity: Activity?): Result<AccountState.SignedIn> {
        if (!isFirebaseConfigured || activity == null) {
            val preview =
                AccountState.SignedIn(
                    uid = "preview-google-user",
                    displayName = "Google Preview User",
                    email = "preview@appfactory.local",
                    provider = "Google OAuth (Preview)",
                    isPreviewSession = true,
                )
            _accountState.value = preview
            return Result.success(preview)
        }

        return runCatching {
            val googleIdOption =
                GetGoogleIdOption
                    .Builder()
                    .setFilterByAuthorizedAccounts(false)
                    .setServerClientId(resolveWebClientId())
                    .build()
            val request = GetCredentialRequest.Builder().addCredentialOption(googleIdOption).build()
            val credentialManager = CredentialManager.create(activity)
            val response = credentialManager.getCredential(activity, request)
            val googleCred = GoogleIdTokenCredential.createFrom(response.credential.data)
            val firebaseCred = GoogleAuthProvider.getCredential(googleCred.idToken, null)
            val authResult = tenantAuth().signInWithCredential(firebaseCred).await()
            val user = checkNotNull(authResult.user) { "Firebase Auth returned null user." }
            val signedIn =
                AccountState.SignedIn(
                    uid = user.uid,
                    displayName = user.displayName ?: googleCred.displayName ?: "Google User",
                    email = user.email ?: googleCred.id,
                    provider = "Google + Firebase",
                    isPreviewSession = false,
                )
            _accountState.value = signedIn
            signedIn
        }
    }

    override suspend fun signOut() {
        if (FirebaseApp.getApps(context).isNotEmpty()) {
            tenantAuth().signOut()
        }
        _accountState.value = AccountState.SignedOut
    }
}
