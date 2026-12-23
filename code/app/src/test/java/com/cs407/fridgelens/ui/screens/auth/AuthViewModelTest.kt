package com.cs407.fridgelens.ui.screens.auth

import com.cs407.fridgelens.data.auth.AuthError
import com.cs407.fridgelens.data.auth.AuthMode
import com.cs407.fridgelens.data.auth.PasswordResetResult
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AuthViewModelTest {

    private val sent = mutableListOf<String>()
    private var outcome = PasswordResetResult.Sent

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel() = AuthViewModel(
        sendPasswordReset = { email ->
            sent += email
            outcome
        }
    )

    @Test
    fun forgotPassword_withAValidEmail_sendsItAndShowsTheConfirmation() {
        val vm = viewModel()
        vm.onEmailChange("user@example.com")

        vm.forgotPassword()

        assertEquals(listOf("user@example.com"), sent)
        assertTrue(vm.uiState.value.resetSent)
        assertNull(vm.uiState.value.error)
        assertFalse(vm.uiState.value.isLoading)
    }

    @Test
    fun forgotPassword_withABlankEmail_showsTheEmailErrorAndSendsNothing() {
        val vm = viewModel()

        vm.forgotPassword()

        assertEquals(AuthError.InvalidEmail, vm.uiState.value.error)
        assertFalse(vm.uiState.value.resetSent)
        assertTrue(sent.isEmpty())
    }

    @Test
    fun forgotPassword_withAMalformedEmail_showsTheEmailErrorAndSendsNothing() {
        val vm = viewModel()
        vm.onEmailChange("user@wisc")

        vm.forgotPassword()

        assertEquals(AuthError.InvalidEmail, vm.uiState.value.error)
        assertTrue(vm.uiState.value.error?.isEmailError == true)
        assertTrue(sent.isEmpty())
    }

    @Test
    fun forgotPassword_whenFirebaseRejectsTheAddress_showsTheEmailError() {
        outcome = PasswordResetResult.InvalidEmail
        val vm = viewModel()
        vm.onEmailChange("user@example.com")

        vm.forgotPassword()

        assertEquals(AuthError.InvalidEmail, vm.uiState.value.error)
        assertFalse(vm.uiState.value.resetSent)
    }

    @Test
    fun forgotPassword_withNoConnection_showsTheNetworkErrorInsteadOfTheConfirmation() {
        outcome = PasswordResetResult.Network
        val vm = viewModel()
        vm.onEmailChange("user@example.com")

        vm.forgotPassword()

        assertEquals(AuthError.Network, vm.uiState.value.error)
        assertFalse(vm.uiState.value.resetSent)
        assertFalse(vm.uiState.value.isLoading)
    }

    @Test
    fun forgotPassword_whenSomethingElseFails_showsTheGenericError() {
        outcome = PasswordResetResult.Failed
        val vm = viewModel()
        vm.onEmailChange("user@example.com")

        vm.forgotPassword()

        assertEquals(AuthError.Unknown, vm.uiState.value.error)
        assertFalse(vm.uiState.value.resetSent)
    }

    @Test
    fun forgotPassword_whileASendIsRunning_doesNotSendASecondEmail() {
        val gate = CompletableDeferred<PasswordResetResult>()
        val vm = AuthViewModel(sendPasswordReset = { email ->
            sent += email
            gate.await()
        })
        vm.onEmailChange("user@example.com")

        vm.forgotPassword()
        assertTrue(vm.uiState.value.isLoading)
        vm.forgotPassword()
        gate.complete(PasswordResetResult.Sent)

        assertEquals(1, sent.size)
        assertTrue(vm.uiState.value.resetSent)
    }

    @Test
    fun editingTheEmailOrSwitchingMode_clearsTheConfirmation() {
        val vm = viewModel()
        vm.onEmailChange("user@example.com")
        vm.forgotPassword()
        assertTrue(vm.uiState.value.resetSent)

        vm.onEmailChange("roommate@example.com")
        assertFalse(vm.uiState.value.resetSent)

        vm.forgotPassword()
        assertTrue(vm.uiState.value.resetSent)
        vm.setMode(AuthMode.CreateAccount)
        assertFalse(vm.uiState.value.resetSent)
    }

    @Test
    fun aFailedSendClearsAfterTheNextEdit() {
        outcome = PasswordResetResult.Network
        val vm = viewModel()
        vm.onEmailChange("user@example.com")
        vm.forgotPassword()
        assertEquals(AuthError.Network, vm.uiState.value.error)

        vm.onEmailChange("user@example.com ")

        assertNull(vm.uiState.value.error)
    }
}
