package com.cs407.fridgelens.data.auth

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AuthValidationTest {

    @Test
    fun isValidEmail_acceptsNormalAddresses() {
        assertTrue(AuthValidation.isValidEmail("user@example.com"))
        assertTrue(AuthValidation.isValidEmail("  tejal.k@gmail.com  "))
    }

    @Test
    fun isValidEmail_rejectsMalformedAddresses() {
        listOf("", "user", "user@", "@example.com", "user@wisc", "a b@example.com").forEach {
            assertFalse(it, AuthValidation.isValidEmail(it))
        }
    }

    @Test
    fun signIn_validForm_hasNoError() {
        assertNull(AuthValidation.validate(AuthMode.SignIn, "", "user@example.com", "x"))
    }

    @Test
    fun signIn_ignoresNameAndPasswordLength() {
        // Existing accounts may predate the length rule, so sign-in only needs a password.
        assertNull(AuthValidation.validate(AuthMode.SignIn, "", "user@example.com", "123"))
    }

    @Test
    fun signIn_blankPassword_isRejected() {
        assertEquals(
            AuthError.BlankPassword,
            AuthValidation.validate(AuthMode.SignIn, "", "user@example.com", "")
        )
    }

    @Test
    fun createAccount_blankName_isRejectedFirst() {
        assertEquals(
            AuthError.BlankName,
            AuthValidation.validate(AuthMode.CreateAccount, "   ", "bad", "")
        )
    }

    @Test
    fun createAccount_shortPassword_isRejected() {
        assertEquals(
            AuthError.ShortPassword,
            AuthValidation.validate(AuthMode.CreateAccount, "Arnav", "user@example.com", "12345")
        )
    }

    @Test
    fun createAccount_validForm_hasNoError() {
        assertNull(AuthValidation.validate(AuthMode.CreateAccount, "Arnav", "user@example.com", "123456"))
    }

    @Test
    fun errorGroups_coverEveryErrorExactlyOnce() {
        AuthError.entries.forEach { error ->
            val groups = listOf(error.isNameError, error.isEmailError, error.isPasswordError, error.isFormError)
            assertEquals(error.name, 1, groups.count { it })
        }
    }
}
