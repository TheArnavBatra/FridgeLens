package com.cs407.fridgelens.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.cs407.fridgelens.data.auth.AuthMode
import com.cs407.fridgelens.ui.screens.auth.AuthFormScreen
import com.cs407.fridgelens.ui.screens.auth.WelcomeScreen

/**
 * Signed-out flow: Welcome, then Sign in or Create account. There is no
 * success navigation here; FridgeLensApp switches to the main app once
 * Firebase reports a signed-in user.
 */
@Composable
fun AuthNavHost(
    navController: NavHostController,
    modifier: Modifier = Modifier
) {
    NavHost(
        navController = navController,
        startDestination = AuthRoutes.WELCOME,
        modifier = modifier
    ) {
        composable(AuthRoutes.WELCOME) {
            WelcomeScreen(
                onCreateAccount = { navController.navigate(AuthRoutes.CREATE_ACCOUNT) },
                onSignIn = { navController.navigate(AuthRoutes.SIGN_IN) }
            )
        }
        composable(AuthRoutes.SIGN_IN) {
            AuthFormScreen(
                mode = AuthMode.SignIn,
                onBack = { navController.popBackStack() },
                onSwitchMode = { navController.switchTo(AuthRoutes.CREATE_ACCOUNT) }
            )
        }
        composable(AuthRoutes.CREATE_ACCOUNT) {
            AuthFormScreen(
                mode = AuthMode.CreateAccount,
                onBack = { navController.popBackStack() },
                onSwitchMode = { navController.switchTo(AuthRoutes.SIGN_IN) }
            )
        }
    }
}

/** Swaps sign-in and create-account so Back always returns to Welcome. */
private fun NavHostController.switchTo(route: String) {
    navigate(route) {
        popUpTo(AuthRoutes.WELCOME)
        launchSingleTop = true
    }
}
