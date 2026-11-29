package io.github.telegravity.app.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import io.github.telegravity.app.shell.TelegravityShell
import io.github.telegravity.core.model.AuthState
import io.github.telegravity.feature.onboarding.OnboardingScreen

/**
 * Root navigation: onboarding until Telegram reports an authorized session, then the shell.
 * The shell is a nested graph so its rail state survives authentication and logout.
 *
 * Authorization is observed here rather than only through callbacks, because an account
 * switch replaces the running session underneath the shell: switching to a slot without a
 * session must land on sign-in, and its completion must return to the shell.
 */
@Composable
fun TelegravityRoot(modifier: Modifier = Modifier, rootViewModel: RootViewModel = viewModel()) {
    val authState by rootViewModel.authState.collectAsStateWithLifecycle()
    val activeSlot by rootViewModel.activeSlot.collectAsStateWithLifecycle()
    val rootNavController = rememberNavController()
    val backStackEntry by rootNavController.currentBackStackEntryAsState()
    val route = backStackEntry?.destination?.route

    LaunchedEffect(authState, route) {
        when {
            authState is AuthState.Ready && route == RootRoutes.ONBOARDING ->
                rootNavController.navigateToShell()
            authState.requiresSignIn() && route == RootRoutes.SHELL ->
                rootNavController.navigateToOnboarding()
        }
    }

    NavHost(
        navController = rootNavController,
        startDestination = RootRoutes.ONBOARDING,
        modifier = modifier
    ) {
        composable(RootRoutes.ONBOARDING) {
            OnboardingScreen(onAuthenticated = { rootNavController.navigateToShell() })
        }
        composable(RootRoutes.SHELL) {
            activeSlot?.let { slot ->
                key(slot) {
                    AccountShell(
                        onSignedOut = { rootNavController.navigateToOnboarding() },
                        demoMode = rootViewModel.demoMode
                    )
                }
            }
        }
    }
}

@Composable
private fun AccountShell(onSignedOut: () -> Unit, demoMode: Boolean) {
    val shellNavController = rememberNavController()
    val shellBackStackEntry by shellNavController.currentBackStackEntryAsState()
    val currentDestination = TelegravityDestination.fromRoute(shellBackStackEntry?.destination?.route)
        ?: TelegravityDestination.Home
    TelegravityShell(
        navController = shellNavController,
        currentDestination = currentDestination,
        onSignedOut = onSignedOut,
        demoMode = demoMode
    )
}

private fun NavHostController.navigateToShell() {
    navigate(RootRoutes.SHELL) {
        popUpTo(RootRoutes.ONBOARDING) { inclusive = true }
        launchSingleTop = true
    }
}

private fun NavHostController.navigateToOnboarding() {
    navigate(RootRoutes.ONBOARDING) {
        popUpTo(RootRoutes.SHELL) { inclusive = true }
        launchSingleTop = true
    }
}

private object RootRoutes {
    const val ONBOARDING = "onboarding"
    const val SHELL = "shell"
}
