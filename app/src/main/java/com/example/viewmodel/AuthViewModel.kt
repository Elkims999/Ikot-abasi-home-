package com.example.viewmodel

import android.content.Context
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AuthManager
import com.example.data.GoogleSignInResult
import com.example.data.PreferencesRepository
import com.example.data.SessionValidationResult
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

sealed interface AuthSessionState {
    data object CheckingSession : AuthSessionState
    data class Unauthenticated(
        val isSigningIn: Boolean = false,
        val errorMessage: String? = null,
        val lastAccountHint: String = ""
    ) : AuthSessionState

    data class Authenticated(
        val user: FirebaseUser,
        val sessionEpoch: Int,
        val isOfflineSession: Boolean = false
    ) : AuthSessionState
}

/**
 * Root authentication & session coordinator scoped above Navigation Compose and AuthScreen.
 * Keeping sign-in and session-restoration coroutines in this ViewModel ensures sign-in jobs
 * are never cancelled when AuthScreen leaves composition upon authentication.
 */
class AuthViewModel(
    private val prefsRepository: PreferencesRepository,
    private val credentialManager: CredentialManager,
    private val auth: FirebaseAuth = Firebase.auth
) : ViewModel() {

    private var sessionEpochCounter = 0
    private var bootstrapStarted = false

    private val _sessionState = MutableStateFlow<AuthSessionState>(AuthSessionState.CheckingSession)
    val sessionState: StateFlow<AuthSessionState> = _sessionState.asStateFlow()

    init {
        // Observe subsequent external auth state changes (e.g., remote revocation or background sign-out)
        viewModelScope.launch {
            AuthManager.authStateFlow(auth)
                .drop(1)
                .collect { firebaseUser ->
                    if (!bootstrapStarted) return@collect
                    val current = _sessionState.value
                    if (firebaseUser == null) {
                        if (current is AuthSessionState.Authenticated) {
                            val prefs = prefsRepository.getSessionPrefsSnapshot()
                            _sessionState.value = AuthSessionState.Unauthenticated(
                                isSigningIn = false,
                                errorMessage = null,
                                lastAccountHint = prefs.lastDisplayName
                            )
                        }
                    } else if (current !is AuthSessionState.Authenticated || current.user.uid != firebaseUser.uid) {
                        prefsRepository.recordSignIn(
                            uid = firebaseUser.uid,
                            displayName = firebaseUser.displayName ?: ""
                        )
                        _sessionState.value = AuthSessionState.Authenticated(
                            user = firebaseUser,
                            sessionEpoch = ++sessionEpochCounter,
                            isOfflineSession = false
                        )
                    }
                }
        }
    }

    /**
     * Runs once per ViewModel lifetime using the active Activity context so any persisted
     * FirebaseAuth session is restored seamlessly without flashing the sign-in screen.
     */
    fun bootstrapSession(context: Context) {
        if (bootstrapStarted) return
        bootstrapStarted = true

        viewModelScope.launch {
            val prefs = prefsRepository.getSessionPrefsSnapshot()
            val existingUser = auth.currentUser

            if (existingUser != null) {
                when (val validation = AuthManager.validatePersistedSession(existingUser, auth)) {
                    is SessionValidationResult.Valid -> {
                        prefsRepository.recordSignIn(
                            uid = validation.user.uid,
                            displayName = validation.user.displayName ?: prefs.lastDisplayName
                        )
                        _sessionState.value = AuthSessionState.Authenticated(
                            user = validation.user,
                            sessionEpoch = ++sessionEpochCounter,
                            isOfflineSession = validation.isOffline
                        )
                        return@launch
                    }
                    SessionValidationResult.Revoked -> {
                        prefsRepository.recordExplicitSignOut()
                        _sessionState.value = AuthSessionState.Unauthenticated(
                            isSigningIn = false,
                            errorMessage = "Your previous session expired or was revoked. Please sign in again.",
                            lastAccountHint = prefs.lastDisplayName
                        )
                        return@launch
                    }
                }
            }

            if (!prefs.explicitlySignedOut) {
                val restoredUser = AuthManager.attemptAutoSignIn(context, credentialManager, auth)
                if (restoredUser != null) {
                    prefsRepository.recordSignIn(
                        uid = restoredUser.uid,
                        displayName = restoredUser.displayName ?: prefs.lastDisplayName
                    )
                    _sessionState.value = AuthSessionState.Authenticated(
                        user = restoredUser,
                        sessionEpoch = ++sessionEpochCounter,
                        isOfflineSession = false
                    )
                    return@launch
                }
            }

            _sessionState.value = AuthSessionState.Unauthenticated(
                isSigningIn = false,
                errorMessage = null,
                lastAccountHint = prefs.lastDisplayName
            )
        }
    }

    fun signInWithGoogle(context: Context) {
        val current = _sessionState.value
        if (current is AuthSessionState.CheckingSession) return
        if (current is AuthSessionState.Unauthenticated && current.isSigningIn) return
        if (current is AuthSessionState.Authenticated) return

        val lastHint = (current as? AuthSessionState.Unauthenticated)?.lastAccountHint.orEmpty()

        viewModelScope.launch {
            _sessionState.value = AuthSessionState.Unauthenticated(
                isSigningIn = true,
                errorMessage = null,
                lastAccountHint = lastHint
            )

            when (val result = AuthManager.signInWithGoogle(context, credentialManager, auth)) {
                is GoogleSignInResult.Success -> {
                    prefsRepository.recordSignIn(
                        uid = result.user.uid,
                        displayName = result.user.displayName ?: ""
                    )
                    _sessionState.value = AuthSessionState.Authenticated(
                        user = result.user,
                        sessionEpoch = ++sessionEpochCounter,
                        isOfflineSession = false
                    )
                }
                GoogleSignInResult.Cancelled -> {
                    _sessionState.value = AuthSessionState.Unauthenticated(
                        isSigningIn = false,
                        errorMessage = null,
                        lastAccountHint = lastHint
                    )
                }
                is GoogleSignInResult.Error -> {
                    _sessionState.value = AuthSessionState.Unauthenticated(
                        isSigningIn = false,
                        errorMessage = result.message,
                        lastAccountHint = lastHint
                    )
                }
            }
        }
    }

    fun dismissError() {
        val current = _sessionState.value
        if (current is AuthSessionState.Unauthenticated && current.errorMessage != null) {
            _sessionState.value = current.copy(errorMessage = null)
        }
    }

    fun signOut() {
        viewModelScope.launch {
            val prefs = prefsRepository.getSessionPrefsSnapshot()
            prefsRepository.recordExplicitSignOut()
            AuthManager.signOut(credentialManager, auth)
            _sessionState.value = AuthSessionState.Unauthenticated(
                isSigningIn = false,
                errorMessage = null,
                lastAccountHint = prefs.lastDisplayName
            )
        }
    }
}
