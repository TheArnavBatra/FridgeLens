package com.cs407.fridgelens.ui.screens.auth

import android.content.Context
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cs407.fridgelens.data.auth.AuthError
import com.cs407.fridgelens.data.auth.AuthMode
import com.cs407.fridgelens.data.auth.AuthRepository
import com.cs407.fridgelens.data.auth.AuthValidation
import com.cs407.fridgelens.data.auth.PasswordResetResult
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** State for the sign-in and create-account form. */
data class AuthUiState(
    val mode: AuthMode = AuthMode.SignIn,
    val name: String = "",
    val email: String = "",
    val password: String = "",
    val isLoading: Boolean = false,
    val error: AuthError? = null,
    /** True once a password-reset email has been requested for [email]. */
    val resetSent: Boolean = false
)

/**
 * Holds the sign-in and create-account form. On success it does not navigate:
 * FridgeLensApp watches the signed-in user and swaps to the main app.
 *
 * [sendPasswordReset] is a parameter so tests can replace Firebase; the repository is created
 * only when something needs it.
 */
class AuthViewModel(
    repository: Lazy<AuthRepository> = lazy { AuthRepository() },
    private val sendPasswordReset: suspend (String) -> PasswordResetResult = { repository.value.sendPasswordReset(it) }
) : ViewModel() {

    private val auth by repository

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    fun setMode(mode: AuthMode) {
        _uiState.update { if (it.mode == mode) it else it.copy(mode = mode, error = null, resetSent = false) }
    }

    fun onNameChange(value: String) = _uiState.update { it.copy(name = value, error = null, resetSent = false) }
    fun onEmailChange(value: String) = _uiState.update { it.copy(email = value, error = null, resetSent = false) }
    fun onPasswordChange(value: String) = _uiState.update { it.copy(password = value, error = null, resetSent = false) }

    /**
     * Emails a reset link to the typed address. A blank or malformed address shows the email
     * error and sends nothing. An address with no account gets the same confirmation as one
     * with an account, so the screen never reveals who has signed up.
     */
    fun forgotPassword() {
        val state = _uiState.value
        if (state.isLoading) return
        if (!AuthValidation.isValidEmail(state.email)) {
            _uiState.update { it.copy(error = AuthError.InvalidEmail, resetSent = false) }
            return
        }
        _uiState.update { it.copy(isLoading = true, error = null, resetSent = false) }
        viewModelScope.launch {
            val result = sendPasswordReset(state.email)
            _uiState.update {
                when (result) {
                    PasswordResetResult.Sent -> it.copy(isLoading = false, resetSent = true)
                    PasswordResetResult.InvalidEmail -> it.copy(isLoading = false, error = AuthError.InvalidEmail)
                    PasswordResetResult.Network -> it.copy(isLoading = false, error = AuthError.Network)
                    PasswordResetResult.Failed -> it.copy(isLoading = false, error = AuthError.Unknown)
                }
            }
        }
    }

    fun submit() {
        val state = _uiState.value
        if (state.isLoading) return
        AuthValidation.validate(state.mode, state.name, state.email, state.password)?.let { error ->
            _uiState.update { it.copy(error = error) }
            return
        }
        launchAuth {
            when (state.mode) {
                AuthMode.SignIn -> auth.signInWithEmail(state.email, state.password)
                AuthMode.CreateAccount -> auth.signUpWithEmail(state.name, state.email, state.password)
            }
        }
    }

    /** [activityContext] must be an Activity; it is only used for the account picker. */
    fun signInWithGoogle(activityContext: Context) {
        if (_uiState.value.isLoading) return
        launchAuth { auth.signInWithGoogle(activityContext) }
    }

    private fun launchAuth(block: suspend () -> Result<*>) {
        _uiState.update { it.copy(isLoading = true, error = null, resetSent = false) }
        viewModelScope.launch {
            val error = block().exceptionOrNull()?.toAuthError()
            _uiState.update { it.copy(isLoading = false, error = error) }
        }
    }

    /** Null means "nothing to show", e.g. the user closed the Google account picker. */
    private fun Throwable.toAuthError(): AuthError? = when (this) {
        is GetCredentialCancellationException -> null
        is NoCredentialException -> AuthError.NoGoogleAccount
        is GetCredentialException -> AuthError.GoogleFailed
        is FirebaseAuthUserCollisionException -> AuthError.EmailInUse
        // Weak-password is a subclass of invalid-credentials, so it must come first.
        is FirebaseAuthWeakPasswordException -> AuthError.ShortPassword
        is FirebaseAuthInvalidUserException,
        is FirebaseAuthInvalidCredentialsException -> AuthError.WrongCredentials
        is FirebaseNetworkException -> AuthError.Network
        else -> AuthError.Unknown
    }
}
