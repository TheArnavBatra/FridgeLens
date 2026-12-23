package com.cs407.fridgelens.data.auth

/** Which form the sign-in screen shows. */
enum class AuthMode { SignIn, CreateAccount }

/** Everything that can go wrong on the sign-in screens, so the UI picks the message. */
enum class AuthError {
    // Field errors, shown under the field they belong to.
    BlankName, InvalidEmail, BlankPassword, ShortPassword,

    // Form errors, shown above the main button.
    WrongCredentials, EmailInUse, NoGoogleAccount, GoogleFailed, Network, Unknown;

    val isNameError get() = this == BlankName
    val isEmailError get() = this == InvalidEmail
    val isPasswordError get() = this == BlankPassword || this == ShortPassword
    val isFormError get() = !isNameError && !isEmailError && !isPasswordError
}

/** Checks the form before anything is sent to Firebase. */
object AuthValidation {

    /** Firebase Authentication rejects shorter passwords. */
    const val MIN_PASSWORD_LENGTH = 6

    private val EMAIL = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")

    fun isValidEmail(email: String): Boolean = EMAIL.matches(email.trim())

    /** Returns the first problem, top to bottom in the form, or null if it can be submitted. */
    fun validate(mode: AuthMode, name: String, email: String, password: String): AuthError? = when {
        mode == AuthMode.CreateAccount && name.isBlank() -> AuthError.BlankName
        !isValidEmail(email) -> AuthError.InvalidEmail
        password.isEmpty() -> AuthError.BlankPassword
        mode == AuthMode.CreateAccount && password.length < MIN_PASSWORD_LENGTH -> AuthError.ShortPassword
        else -> null
    }
}
