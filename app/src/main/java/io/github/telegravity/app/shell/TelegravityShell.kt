package io.github.telegravity.app.shell

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import io.github.telegravity.app.navigation.TelegravityDestination
import io.github.telegravity.app.navigation.TelegravityNavHost
import io.github.telegravity.core.designsystem.theme.GravityColors

@Composable
fun TelegravityShell(
    navController: NavHostController,
    currentDestination: TelegravityDestination,
    onSignedOut: () -> Unit,
    modifier: Modifier = Modifier,
    demoMode: Boolean = false
) {
    BackHandler(enabled = currentDestination != TelegravityDestination.Home) {
        navController.navigate(TelegravityDestination.Home.route) {
            popUpTo(TelegravityDestination.Home.route) { inclusive = false }
            launchSingleTop = true
        }
    }

    Row(
        modifier = modifier
            .fillMaxSize()
            .background(GravityColors.Background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        NavigationRail(
            currentDestination = currentDestination,
            demoMode = demoMode,
            onDestinationSelected = { destination ->
                navController.navigate(destination.route) {
                    popUpTo(TelegravityDestination.Home.route) { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                }
            }
        )
        TelegravityNavHost(
            navController = navController,
            onSignedOut = onSignedOut,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        )
    }
}
