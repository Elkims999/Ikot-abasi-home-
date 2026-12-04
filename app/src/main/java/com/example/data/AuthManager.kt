package com.example.data

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialProviderConfigurationException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

sealed interface GoogleSignInResult {
    data class Success(val user: FirebaseUser) : GoogleSignInResult
    data object Cancelled : GoogleSignInResult
    data class Error(val message: String) : GoogleSignInResult
}

sealed interface SessionValidationResult {
    data class Valid(val user: FirebaseUser, val isOffline: Boolean = false) : SessionValidationResult
    data object Revoked : SessionValidationResult
}

object AuthManager {
    private const val TAG = "Auth"
    const val BOOTSTRAPPED_ADMIN_EMAIL = "nsikanalbert247@gmail.com"
    private val credentialMutex = Mutex()

    tailrec fun Context.findActivity(): Activity? = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }

    fun authStateFlow(auth: FirebaseAuth = Firebase.auth): Flow<FirebaseUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            trySend(firebaseAuth.currentUser)
        }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    fun isVerifiedAdmin(user: FirebaseUser?): Boolean {
        if (user == null) return false
        return user.isEmailVerified && user.email?.equals(BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true) == true
    }

    /**
     * Soft-validates a persisted FirebaseAuth user on cold start.
     * - If online token check succeeds -> Valid(user, isOffline = false)
     * - If user was disabled/deleted/revoked -> signs out & returns Revoked
     * - If offline or timed out -> keeps user signed in seamlessly: Valid(user, isOffline = true)
     */
    suspend fun validatePersistedSession(
        user: FirebaseUser,
        auth: FirebaseAuth = Firebase.auth
    ): SessionValidationResult {
        return try {
            val tokenResult = withTimeoutOrNull(3500L) {
                user.getIdToken(false).await()
            }
            if (tokenResult != null) {
                SessionValidationResult.Valid(user, isOffline = false)
            } else {
                // Network timeout on cold start: preserve offline session rather than bouncing to login
                SessionValidationResult.Valid(user, isOffline = true)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseAuthInvalidUserException) {
            Log.w(TAG, "Persisted user account revoked or disabled; clearing session.", e)
            withContext(NonCancellable) { auth.signOut() }
            SessionValidationResult.Revoked
        } catch (e: FirebaseAuthInvalidCredentialsException) {
            Log.w(TAG, "Persisted credentials invalid; forcing token refresh check.", e)
            try {
                val refreshed = withTimeoutOrNull(3500L) { user.getIdToken(true).await() }
                if (refreshed != null) {
                    SessionValidationResult.Valid(user, isOffline = false)
                } else {
                    SessionValidationResult.Valid(user, isOffline = true)
                }
            } catch (refreshError: CancellationException) {
                throw refreshError
            } catch (_: FirebaseNetworkException) {
                SessionValidationResult.Valid(user, isOffline = true)
            } catch (refreshError: Exception) {
                Log.w(TAG, "Token refresh rejected; signing out.", refreshError)
                withContext(NonCancellable) { auth.signOut() }
                SessionValidationResult.Revoked
            }
        } catch (_: FirebaseNetworkException) {
            SessionValidationResult.Valid(user, isOffline = true)
        } catch (e: Exception) {
            Log.w(TAG, "Transient error validating persisted session; keeping offline session.", e)
            SessionValidationResult.Valid(user, isOffline = true)
        }
    }

    /**
     * Silent returning-user Credential Manager check (only invoked when FirebaseAuth.currentUser == null
     * and the user did NOT explicitly sign out). Serialized via [credentialMutex] so it never collides
     * with an interactive sign-in tap.
     */
    suspend fun attemptAutoSignIn(
        context: Context,
        credentialManager: CredentialManager,
        auth: FirebaseAuth = Firebase.auth
    ): FirebaseUser? = credentialMutex.withLock {
        auth.currentUser?.let { return@withLock it }

        val uiContext = context.findActivity() ?: return@withLock null
        val clientId = resolveWebClientId(uiContext) ?: return@withLock null

        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(true)
            .setServerClientId(clientId)
            .setAutoSelectEnabled(true)
            .build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()

        return@withLock try {
            val cred = credentialManager.getCredential(uiContext, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                val result = auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                result.user ?: auth.currentUser
            } else {
                null
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Interactive Google Sign-In using Credential Manager + Firebase Auth.
     * Unwraps the host Activity context cleanly and serializes concurrent requests.
     */
    suspend fun signInWithGoogle(
        context: Context,
        credentialManager: CredentialManager,
        auth: FirebaseAuth = Firebase.auth
    ): GoogleSignInResult = credentialMutex.withLock {
        val uiContext = context.findActivity()
            ?: return@withLock GoogleSignInResult.Error(
                "Unable to open Google Sign-In without an active screen. Please reopen the app."
            )
        val clientId = resolveWebClientId(uiContext)
            ?: return@withLock GoogleSignInResult.Error(
                "Google Sign-In configuration missing: default_web_client_id not found."
            )

        return@withLock try {
            val primaryOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
            val primaryRequest = GetCredentialRequest.Builder()
                .addCredentialOption(primaryOption)
                .build()

            val credential = try {
                credentialManager.getCredential(uiContext, primaryRequest).credential
            } catch (noCred: NoCredentialException) {
                // Fallback for devices where Sign-In-With-Google option yields NoCredentialException
                val fallbackOption = GetGoogleIdOption.Builder()
                    .setFilterByAuthorizedAccounts(false)
                    .setServerClientId(clientId)
                    .setAutoSelectEnabled(false)
                    .build()
                val fallbackRequest = GetCredentialRequest.Builder()
                    .addCredentialOption(fallbackOption)
                    .build()
                credentialManager.getCredential(uiContext, fallbackRequest).credential
            }

            if (credential is CustomCredential && credential.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val idToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
                val authResult = auth.signInWithCredential(
                    GoogleAuthProvider.getCredential(idToken, null)
                ).await()
                val signedInUser = authResult.user ?: auth.currentUser
                if (signedInUser != null) {
                    GoogleSignInResult.Success(signedInUser)
                } else {
                    GoogleSignInResult.Error("Google sign-in completed, but no user session was returned.")
                }
            } else {
                GoogleSignInResult.Error("Unexpected credential type returned by Google Play Services.")
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: GetCredentialCancellationException) {
            Log.i(TAG, "Google Sign-In cancelled by user")
            GoogleSignInResult.Cancelled
        } catch (e: Exception) {
            Log.e(TAG, "Google Sign-In failed", e)
            GoogleSignInResult.Error(mapCredentialError(e))
        }
    }

    suspend fun signOut(
        credentialManager: CredentialManager,
        auth: FirebaseAuth = Firebase.auth
    ) = withContext(NonCancellable) {
        try {
            credentialManager.clearCredentialState(ClearCredentialStateRequest())
        } catch (e: Exception) {
            Log.w(TAG, "Failed to clear credential state: ${e.message}")
        } finally {
            auth.signOut()
        }
    }

    fun mapCredentialError(error: Throwable): String {
        val rawMsg = error.localizedMessage.orEmpty()
        return when {
            error is NoCredentialException ->
                "No Google account is available on this device. Add a Google account in Android Settings and try again."
            error is GetCredentialProviderConfigurationException ->
                "Google Play Services Credential Provider is unavailable or outdated on this device."
            error is FirebaseNetworkException || rawMsg.contains("network error", ignoreCase = true) ->
                "Network connection failed while signing in. Check your internet connection and retry."
            rawMsg.contains("10:") ||
                rawMsg.contains("DEVELOPER_ERROR", ignoreCase = true) ||
                rawMsg.contains("28444") ->
                "Google Sign-In SHA-1 / OAuth mismatch. If you installed a custom release APK, register its signing SHA-1 in Firebase Console."
            rawMsg.isNotBlank() -> rawMsg
            else -> "Google Sign-In failed. Please try again."
        }
    }

    private fun resolveWebClientId(context: Context): String? = try {
        context.getString(R.string.default_web_client_id).takeIf { it.isNotBlank() }
    } catch (_: Exception) {
        null
    }
}
