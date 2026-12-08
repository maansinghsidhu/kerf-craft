package io.appfactory.kerfcraft.platform

import android.app.Activity
import android.content.Context
import android.os.Build
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FirebaseFirestore
import io.appfactory.kerfcraft.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await

/**
 * Play-flavor Google OAuth (Credential Manager) + Email/Password Firebase Auth +
 * Isolated Tenant & Named Firestore Database repository (`kerf-craft-2xssd` / `kerf-craft`).
 * Local preview session fallback is strictly restricted to [BuildConfig.DEBUG] / Robolectric tests.
 */
class PlatformAccountAuthRepository(private val context: Context) : AccountAuthRepository {
    private val appContext = context.applicationContext
    private val isRobolectric: Boolean
        get() = Build.FINGERPRINT.equals("robolectric", ignoreCase = true)
    private val allowLocalPreview: Boolean
        get() = BuildConfig.DEBUG || isRobolectric

    private val _accountState = MutableStateFlow<AccountState>(AccountState.SignedOut)
    override val accountState: StateFlow<AccountState> = _accountState.asStateFlow()

    private val _syncState = MutableStateFlow(CloudSyncState())
    override val syncState: StateFlow<CloudSyncState> = _syncState.asStateFlow()

    override val supportsCloudAuth: Boolean = true

    override val isFirebaseConfigured: Boolean
        get() = FirebaseApp.getApps(appContext).isNotEmpty()

    private fun resolveWebClientId(): String {
        if (BuildConfig.GOOGLE_WEB_CLIENT_ID.isNotBlank()) return BuildConfig.GOOGLE_WEB_CLIENT_ID
        val resId = appContext.resources.getIdentifier("default_web_client_id", "string", appContext.packageName)
        return if (resId != 0) appContext.getString(resId) else ""
    }

    private fun tenantAuth(): FirebaseAuth = FirebaseAuth.getInstance().apply {
        val configuredTenantId = BuildConfig.FIREBASE_TENANT_ID.ifBlank { DEFAULT_TENANT_ID }.trim()
        if (configuredTenantId.isNotEmpty() && tenantId != configuredTenantId) {
            setTenantId(configuredTenantId)
        }
    }

    private fun tenantFirestore(): FirebaseFirestore {
        val dbId = BuildConfig.FIRESTORE_DATABASE_ID.ifBlank { DEFAULT_DATABASE_ID }.trim()
        return FirebaseFirestore.getInstance(FirebaseApp.getInstance(), dbId)
    }

    init {
        if (isFirebaseConfigured) {
            tenantAuth().currentUser?.let { user ->
                _accountState.value = user.toSignedInState()
            }
        }
    }

    override suspend fun signIn(activity: Activity?): Result<AccountState.SignedIn> {
        val webClientId = resolveWebClientId()
        return if (!isFirebaseConfigured && allowLocalPreview) {
            activatePreviewSession("Google Preview User", "preview@kerfcraft.app", "Google (Preview)")
        } else if (!isFirebaseConfigured || webClientId.isBlank() || activity == null) {
            Result.failure(
                IllegalStateException("Google Sign-In is unavailable right now. Try Email & Password."),
            )
        } else {
            runCatching {
                val googleCred = fetchGoogleIdToken(activity, webClientId)
                val firebaseCred = GoogleAuthProvider.getCredential(googleCred.idToken, null)
                val authResult = tenantAuth().signInWithCredential(firebaseCred).await()
                val user = checkNotNull(authResult.user) { "Sign-in did not return a user profile." }
                user.toSignedInState(googleCred.displayName ?: "Google User").also { _accountState.value = it }
            }.fold(
                onSuccess = { Result.success(it) },
                onFailure = { err ->
                    if (err is CancellationException) throw err
                    Result.failure(IllegalStateException(friendlyAuthErrorMessage(err), err))
                },
            )
        }
    }

    override suspend fun signInWithEmail(email: String, password: String): Result<AccountState.SignedIn> {
        val cleanEmail = email.trim()
        if (cleanEmail.isEmpty() || !cleanEmail.contains("@")) {
            return Result.failure(IllegalArgumentException("Enter a valid email address."))
        }
        if (password.length < MIN_PASSWORD_LEN) {
            return Result.failure(IllegalArgumentException("Password must be at least $MIN_PASSWORD_LEN characters."))
        }
        if (!isFirebaseConfigured) {
            return if (allowLocalPreview) {
                activatePreviewSession(cleanEmail.substringBefore("@"), cleanEmail, "Email (Preview)")
            } else {
                Result.failure(IllegalStateException("Cloud sign-in is unavailable right now."))
            }
        }
        return runCatching {
            val result = tenantAuth().signInWithEmailAndPassword(cleanEmail, password).await()
            val user = checkNotNull(result.user) { "Sign-in did not return a user profile." }
            user.toSignedInState(cleanEmail.substringBefore("@")).also { _accountState.value = it }
        }.fold(
            onSuccess = { Result.success(it) },
            onFailure = { err ->
                if (err is CancellationException) throw err
                Result.failure(IllegalStateException(friendlyAuthErrorMessage(err), err))
            },
        )
    }

    override suspend fun signUpWithEmail(
        displayName: String,
        email: String,
        password: String,
    ): Result<AccountState.SignedIn> {
        val cleanEmail = email.trim()
        val cleanName = displayName.trim().ifBlank { cleanEmail.substringBefore("@") }
        if (cleanEmail.isEmpty() || !cleanEmail.contains("@")) {
            return Result.failure(IllegalArgumentException("Enter a valid email address."))
        }
        if (password.length < MIN_PASSWORD_LEN) {
            return Result.failure(IllegalArgumentException("Password must be at least $MIN_PASSWORD_LEN characters."))
        }
        if (!isFirebaseConfigured) {
            return if (allowLocalPreview) {
                activatePreviewSession(cleanName, cleanEmail, "Email (Preview)")
            } else {
                Result.failure(IllegalStateException("Account creation is unavailable right now."))
            }
        }
        return runCatching {
            val result = tenantAuth().createUserWithEmailAndPassword(cleanEmail, password).await()
            val user = checkNotNull(result.user) { "Account creation did not return a user profile." }
            val profileUpdate = UserProfileChangeRequest.Builder().setDisplayName(cleanName).build()
            runCatching { user.updateProfile(profileUpdate).await() }
                .onFailure { if (it is CancellationException) throw it }
            user.toSignedInState(cleanName).copy(displayName = cleanName).also { _accountState.value = it }
        }.fold(
            onSuccess = { Result.success(it) },
            onFailure = { err ->
                if (err is CancellationException) throw err
                Result.failure(IllegalStateException(friendlyAuthErrorMessage(err), err))
            },
        )
    }

    override suspend fun sendPasswordReset(email: String): Result<Unit> {
        val cleanEmail = email.trim()
        if (cleanEmail.isEmpty() || !cleanEmail.contains("@")) {
            return Result.failure(IllegalArgumentException("Enter your account email address first."))
        }
        if (!isFirebaseConfigured) {
            return if (allowLocalPreview) {
                Result.success(Unit)
            } else {
                Result.failure(IllegalStateException("Password reset is unavailable right now."))
            }
        }
        return runCatching {
            tenantAuth().sendPasswordResetEmail(cleanEmail).await()
            Unit
        }.fold(
            onSuccess = { Result.success(Unit) },
            onFailure = { err ->
                if (err is CancellationException) throw err
                Result.failure(IllegalStateException(friendlyAuthErrorMessage(err), err))
            },
        )
    }

    override suspend fun syncBackup(payloadJson: String, itemCount: Int, preferences: Map<String, Any>): Result<Long> {
        val current = _accountState.value as? AccountState.SignedIn
            ?: return Result.failure(IllegalStateException("Sign in first to sync to the cloud."))
        if (payloadJson.toByteArray(Charsets.UTF_8).size > MAX_BACKUP_BYTES) {
            return Result.failure(IllegalStateException("Workshop backup exceeds 500 KB cloud limit."))
        }
        val nowMs = System.currentTimeMillis()
        _syncState.value = _syncState.value.copy(status = CloudSyncStatus.SYNCING, statusDetail = "Syncing...")
        if ((!isFirebaseConfigured || current.isPreviewSession) && allowLocalPreview) {
            _syncState.value = CloudSyncState(CloudSyncStatus.SYNCED, nowMs, "Preview sync complete")
            return Result.success(nowMs)
        }
        if (!isFirebaseConfigured || current.isPreviewSession) {
            return Result.failure(IllegalStateException("Cloud sync is unavailable right now."))
        }
        return runCatching {
            val db = tenantFirestore()
            val backupDoc = mapOf(
                "updatedAtMs" to nowMs,
                "payloadJson" to payloadJson,
                "itemCount" to itemCount.coerceIn(0, MAX_ITEM_COUNT),
            )
            val userDoc = db.collection("users").document(current.uid)
            userDoc.collection("backups").document(BACKUP_DOC_ID).set(backupDoc).await()
            val prefsDoc = preferences.toMutableMap().apply { put("updatedAtMs", nowMs) }
            userDoc.collection("preferences").document(PREFS_DOC_ID).set(prefsDoc).await()
            _syncState.value = CloudSyncState(CloudSyncStatus.SYNCED, nowMs, "Synced $itemCount workshop items")
            nowMs
        }.fold(
            onSuccess = { Result.success(it) },
            onFailure = { err ->
                if (err is CancellationException) throw err
                val friendly = friendlyAuthErrorMessage(err)
                _syncState.value = _syncState.value.copy(status = CloudSyncStatus.ERROR, statusDetail = friendly)
                Result.failure(IllegalStateException(friendly, err))
            },
        )
    }

    override suspend fun restoreBackup(): Result<CloudRestoreData> {
        val current = _accountState.value as? AccountState.SignedIn
            ?: return Result.failure(IllegalStateException("Sign in first to restore from the cloud."))
        if ((!isFirebaseConfigured || current.isPreviewSession) && allowLocalPreview) {
            return Result.success(CloudRestoreData(payloadJson = null))
        }
        if (!isFirebaseConfigured || current.isPreviewSession) {
            return Result.failure(IllegalStateException("Cloud restore is unavailable right now."))
        }
        return runCatching {
            val db = tenantFirestore()
            val userDoc = db.collection("users").document(current.uid)
            val backupSnap = userDoc.collection("backups").document(BACKUP_DOC_ID).get().await()
            val prefsSnap = userDoc.collection("preferences").document(PREFS_DOC_ID).get().await()
            val prefsMap = prefsSnap.data?.mapValues { (_, v) -> v?.toString().orEmpty() }.orEmpty()
            CloudRestoreData(payloadJson = backupSnap.getString("payloadJson"), preferencesMap = prefsMap)
        }.fold(
            onSuccess = { Result.success(it) },
            onFailure = { err ->
                if (err is CancellationException) throw err
                Result.failure(IllegalStateException(friendlyAuthErrorMessage(err), err))
            },
        )
    }

    override suspend fun deleteAccount(reauthPassword: String?, activity: Activity?): DeleteAccountResult {
        val current = _accountState.value as? AccountState.SignedIn
            ?: return DeleteAccountResult.Failure("No signed-in account to delete.")
        if ((!isFirebaseConfigured || current.isPreviewSession) && allowLocalPreview) {
            resetLocalSession()
            return DeleteAccountResult.Success
        }
        if (!isFirebaseConfigured || current.isPreviewSession) {
            return DeleteAccountResult.Failure("Cloud account deletion is unavailable right now.")
        }
        val user = tenantAuth().currentUser
        if (user == null) {
            clearCredentialsSafely()
            resetLocalSession()
            return DeleteAccountResult.Success
        }
        val usesGoogle = user.providerData.any { it.providerId == GoogleAuthProvider.PROVIDER_ID }
        val precheck = verifyOrReauthenticate(user, usesGoogle, reauthPassword, activity)
        if (precheck != null) return precheck

        return runCatching {
            deleteUserFirestoreDocs(user.uid)
            user.delete().await()
            clearCredentialsSafely()
            resetLocalSession()
            DeleteAccountResult.Success
        }.getOrElse { err ->
            if (err is CancellationException) throw err
            if (err is FirebaseAuthRecentLoginRequiredException) {
                DeleteAccountResult.RequiresRecentLogin(requiresPassword = !usesGoogle, email = user.email.orEmpty())
            } else {
                DeleteAccountResult.Failure(friendlyAuthErrorMessage(err))
            }
        }
    }

    override suspend fun signOut() {
        if (isFirebaseConfigured) {
            runCatching { tenantAuth().signOut() }.onFailure { if (it is CancellationException) throw it }
        }
        clearCredentialsSafely()
        resetLocalSession()
    }

    private suspend fun verifyOrReauthenticate(
        user: FirebaseUser,
        usesGoogle: Boolean,
        reauthPassword: String?,
        activity: Activity?,
    ): DeleteAccountResult? {
        if (reauthPassword != null) {
            return runCatching {
                val cred = EmailAuthProvider.getCredential(user.email.orEmpty(), reauthPassword)
                user.reauthenticate(cred).await()
                null
            }.getOrElse { err ->
                if (err is CancellationException) throw err
                DeleteAccountResult.Failure(friendlyAuthErrorMessage(err))
            }
        }
        if (usesGoogle && activity != null) {
            val webClientId = resolveWebClientId()
            if (webClientId.isBlank()) {
                return DeleteAccountResult.Failure(
                    "Google re-authentication is unavailable in this build. Please sign out and contact support.",
                )
            }
            return runCatching {
                val googleCred = fetchGoogleIdToken(activity, webClientId)
                val cred = GoogleAuthProvider.getCredential(googleCred.idToken, null)
                user.reauthenticate(cred).await()
                null
            }.getOrElse { err ->
                if (err is CancellationException) throw err
                DeleteAccountResult.Failure(friendlyAuthErrorMessage(err))
            }
        }
        val tokenAuthSec =
            runCatching { user.getIdToken(false).await().authTimestamp }
                .onFailure { if (it is CancellationException) throw it }
                .getOrNull()
        val authEpochSec = tokenAuthSec ?: (user.metadata?.lastSignInTimestamp?.div(1000L) ?: 0L)
        val nowSec = System.currentTimeMillis() / 1000L
        val isStale = authEpochSec <= 0L || (nowSec - authEpochSec) > RECENT_LOGIN_WINDOW_SEC
        return if (isStale) {
            DeleteAccountResult.RequiresRecentLogin(requiresPassword = !usesGoogle, email = user.email.orEmpty())
        } else {
            null
        }
    }

    private suspend fun deleteUserFirestoreDocs(uid: String) {
        val db = tenantFirestore()
        val userDoc = db.collection("users").document(uid)
        val backups = userDoc.collection("backups").get().await()
        backups.documents.forEach { it.reference.delete().await() }
        val prefs = userDoc.collection("preferences").get().await()
        prefs.documents.forEach { it.reference.delete().await() }
    }

    private suspend fun clearCredentialsSafely() {
        if (!isRobolectric) {
            runCatching {
                CredentialManager.create(appContext).clearCredentialState(ClearCredentialStateRequest())
            }.onFailure { if (it is CancellationException) throw it }
        }
    }

    private fun activatePreviewSession(name: String, email: String, provider: String): Result<AccountState.SignedIn> {
        val preview = AccountState.SignedIn(
            uid = "preview-${email.hashCode()}",
            displayName = name,
            email = email,
            provider = provider,
            isPreviewSession = true,
        )
        _accountState.value = preview
        return Result.success(preview)
    }

    private fun resetLocalSession() {
        _accountState.value = AccountState.SignedOut
        _syncState.value = CloudSyncState()
    }

    private companion object {
        const val DEFAULT_TENANT_ID = "kerf-craft-2xssd"
        const val DEFAULT_DATABASE_ID = "kerf-craft"
        const val BACKUP_DOC_ID = "workshop_snapshot"
        const val PREFS_DOC_ID = "workshop_prefs"
        const val MIN_PASSWORD_LEN = 6
        const val MAX_BACKUP_BYTES = 512_000
        const val MAX_ITEM_COUNT = 100_000
        const val RECENT_LOGIN_WINDOW_SEC = 240L
    }
}
