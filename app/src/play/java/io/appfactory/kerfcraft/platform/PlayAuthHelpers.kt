package io.appfactory.kerfcraft.platform

import android.app.Activity
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FirebaseFirestoreException

internal suspend fun fetchGoogleIdToken(activity: Activity, webClientId: String): GoogleIdTokenCredential {
    val googleIdOption =
        GetGoogleIdOption
            .Builder()
            .setFilterByAuthorizedAccounts(false)
            .setServerClientId(webClientId)
            .build()
    val request = GetCredentialRequest.Builder().addCredentialOption(googleIdOption).build()
    val response = CredentialManager.create(activity).getCredential(activity, request)
    return GoogleIdTokenCredential.createFrom(response.credential.data)
}

internal fun FirebaseUser.toSignedInState(fallbackName: String = "Woodworker"): AccountState.SignedIn {
    val usesGoogle = providerData.any { it.providerId == GoogleAuthProvider.PROVIDER_ID }
    return AccountState.SignedIn(
        uid = uid,
        displayName = displayName?.takeIf { it.isNotBlank() } ?: fallbackName,
        email = email.orEmpty(),
        provider = if (usesGoogle) "Google" else "Email",
        isPreviewSession = false,
    )
}

internal fun friendlyAuthErrorMessage(error: Throwable): String = when (error) {
    is GetCredentialCancellationException -> "Google Sign-In was cancelled."
    is NoCredentialException -> "No Google account found on this device. Try Email & Password."
    is FirebaseAuthWeakPasswordException -> "Password must be at least 6 characters long."
    is FirebaseAuthInvalidCredentialsException -> "Check your email address and password, then try again."
    is FirebaseAuthInvalidUserException -> "No account found with that email address."
    is FirebaseAuthUserCollisionException -> "An account already exists with that email. Try signing in."
    is FirebaseAuthRecentLoginRequiredException ->
        "For your security, please re-authenticate before deleting your account."
    is FirebaseNetworkException -> "You appear to be offline. Connect to the internet and try again."
    is FirebaseFirestoreException -> "Cloud sync is temporarily unavailable. Your local data is safe."
    is IllegalArgumentException -> error.message ?: "Please check your inputs and try again."
    else -> error.message?.takeIf { !it.contains("Exception") && it.length <= 120 }
        ?: "Could not complete request. Please try again."
}
