package com.cs407.fridgelens.ui.screens.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.cs407.fridgelens.R
import com.cs407.fridgelens.data.auth.AuthError
import com.cs407.fridgelens.data.auth.AuthMode
import com.cs407.fridgelens.data.auth.AuthValidation
import com.cs407.fridgelens.ui.components.ButtonSpinner
import com.cs407.fridgelens.ui.components.GhostButton
import com.cs407.fridgelens.ui.components.GlassCard
import com.cs407.fridgelens.ui.components.LinkButton
import com.cs407.fridgelens.ui.components.PrimaryButton
import com.cs407.fridgelens.ui.components.runwayTextFieldColors
import com.cs407.fridgelens.ui.theme.FridgeLensTheme
import com.cs407.fridgelens.ui.theme.Ink
import com.cs407.fridgelens.ui.theme.InkDeep
import com.cs407.fridgelens.ui.theme.SuccessText
import com.cs407.fridgelens.ui.theme.WarnText
import com.cs407.fridgelens.ui.theme.Paper

/** Sign in or create an account with email, or continue with Google. */
@Composable
fun AuthFormScreen(
    mode: AuthMode,
    onBack: () -> Unit,
    onSwitchMode: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AuthViewModel = viewModel()
) {
    LaunchedEffect(mode) { viewModel.setMode(mode) }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    AuthFormContent(
        uiState = uiState.copy(mode = mode),
        onNameChange = viewModel::onNameChange,
        onEmailChange = viewModel::onEmailChange,
        onPasswordChange = viewModel::onPasswordChange,
        onSubmit = viewModel::submit,
        onGoogle = { viewModel.signInWithGoogle(context) },
        onForgotPassword = viewModel::forgotPassword,
        onBack = onBack,
        onSwitchMode = onSwitchMode,
        modifier = modifier
    )
}

@Composable
private fun AuthFormContent(
    uiState: AuthUiState,
    onNameChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onGoogle: () -> Unit,
    onForgotPassword: () -> Unit,
    onBack: () -> Unit,
    onSwitchMode: () -> Unit,
    modifier: Modifier = Modifier
) {
    val creating = uiState.mode == AuthMode.CreateAccount
    val error = uiState.error
    val enabled = !uiState.isLoading
    val focusManager = LocalFocusManager.current
    var showPassword by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        IconButton(
            onClick = onBack,
            colors = IconButtonDefaults.iconButtonColors(
                containerColor = Paper.copy(alpha = 0.6f),
                contentColor = Ink
            )
        ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.auth_back))
        }
        Text(
            text = stringResource(if (creating) R.string.auth_create_title else R.string.auth_sign_in_title),
            style = MaterialTheme.typography.headlineMedium,
            color = InkDeep
        )
        Text(
            text = stringResource(if (creating) R.string.auth_create_subtitle else R.string.auth_sign_in_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (creating) {
                    OutlinedTextField(
                        colors = runwayTextFieldColors(),
                        value = uiState.name,
                        onValueChange = onNameChange,
                        label = { Text(stringResource(R.string.auth_name_label)) },
                        singleLine = true,
                        enabled = enabled,
                        isError = error?.isNameError == true,
                        supportingText = fieldError(error?.takeIf { it.isNameError }),
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words,
                            imeAction = ImeAction.Next
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                OutlinedTextField(
                    colors = runwayTextFieldColors(),
                    value = uiState.email,
                    onValueChange = onEmailChange,
                    label = { Text(stringResource(R.string.auth_email_label)) },
                    singleLine = true,
                    enabled = enabled,
                    isError = error?.isEmailError == true,
                    supportingText = fieldError(error?.takeIf { it.isEmailError }),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    colors = runwayTextFieldColors(),
                    value = uiState.password,
                    onValueChange = onPasswordChange,
                    label = { Text(stringResource(R.string.auth_password_label)) },
                    singleLine = true,
                    enabled = enabled,
                    isError = error?.isPasswordError == true,
                    supportingText = fieldError(error?.takeIf { it.isPasswordError })
                        ?: if (creating) passwordHint() else null,
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showPassword = !showPassword }) {
                            Icon(
                                imageVector = if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = stringResource(
                                    if (showPassword) R.string.auth_hide_password else R.string.auth_show_password
                                )
                            )
                        }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = {
                        focusManager.clearFocus()
                        onSubmit()
                    }),
                    modifier = Modifier.fillMaxWidth()
                )

                if (!creating) {
                    LinkButton(
                        onClick = onForgotPassword,
                        enabled = enabled,
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text(stringResource(R.string.auth_forgot_password))
                    }
                }

                if (uiState.resetSent) {
                    Text(
                        text = stringResource(R.string.auth_reset_sent),
                        color = SuccessText,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                    )
                }

                if (error != null && error.isFormError) {
                    Text(
                        text = stringResource(error.messageRes()),
                        color = WarnText,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

                PrimaryButton(onClick = onSubmit, enabled = enabled, modifier = Modifier.fillMaxWidth()) {
                    if (uiState.isLoading) {
                        ButtonSpinner()
                    } else {
                        Text(stringResource(if (creating) R.string.auth_create_button else R.string.auth_sign_in_button))
                    }
                }

                OrDivider()

                GhostButton(onClick = onGoogle, enabled = enabled, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.auth_google_button))
                }
            }
        }

        LinkButton(onClick = onSwitchMode, enabled = enabled, modifier = Modifier.align(Alignment.CenterHorizontally)) {
            Text(stringResource(if (creating) R.string.auth_switch_to_sign_in else R.string.auth_switch_to_create))
        }
    }
}

/** Error text for a field's supportingText slot, or null to leave the slot empty. */
private fun fieldError(error: AuthError?): (@Composable () -> Unit)? {
    if (error == null) return null
    return { Text(stringResource(error.messageRes())) }
}

private fun passwordHint(): @Composable () -> Unit = {
    Text(stringResource(R.string.auth_password_hint, AuthValidation.MIN_PASSWORD_LENGTH))
}

@Composable
private fun OrDivider() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        HorizontalDivider(modifier = Modifier.weight(1f))
        Text(
            text = stringResource(R.string.auth_or),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 12.dp)
        )
        HorizontalDivider(modifier = Modifier.weight(1f))
    }
}

private fun AuthError.messageRes(): Int = when (this) {
    AuthError.BlankName -> R.string.auth_error_blank_name
    AuthError.InvalidEmail -> R.string.auth_error_invalid_email
    AuthError.BlankPassword -> R.string.auth_error_blank_password
    AuthError.ShortPassword -> R.string.auth_error_short_password
    AuthError.WrongCredentials -> R.string.auth_error_wrong_credentials
    AuthError.EmailInUse -> R.string.auth_error_email_in_use
    AuthError.NoGoogleAccount -> R.string.auth_error_no_google_account
    AuthError.GoogleFailed -> R.string.auth_error_google_failed
    AuthError.Network -> R.string.auth_error_network
    AuthError.Unknown -> R.string.auth_error_unknown
}

@Preview(showBackground = true)
@Composable
private fun SignInPreview() {
    FridgeLensTheme {
        AuthFormContent(
            uiState = AuthUiState(mode = AuthMode.SignIn, email = "user@example.com"),
            onNameChange = {}, onEmailChange = {}, onPasswordChange = {},
            onSubmit = {}, onGoogle = {}, onForgotPassword = {}, onBack = {}, onSwitchMode = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun CreateAccountErrorPreview() {
    FridgeLensTheme {
        AuthFormContent(
            uiState = AuthUiState(
                mode = AuthMode.CreateAccount,
                name = "Arnav",
                email = "user@example.com",
                password = "123",
                error = AuthError.ShortPassword
            ),
            onNameChange = {}, onEmailChange = {}, onPasswordChange = {},
            onSubmit = {}, onGoogle = {}, onForgotPassword = {}, onBack = {}, onSwitchMode = {}
        )
    }
}
