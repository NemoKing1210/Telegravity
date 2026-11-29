package io.github.telegravity.app.shell

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import io.github.telegravity.app.navigation.TelegravityDestination
import io.github.telegravity.app.navigation.TelegravityNavHost
import io.github.telegravity.core.designsystem.theme.GravityColors

/**
 * The shell decides the presentation from the route that is actually on the back stack.
 * Top-level destinations show the labeled rail; the conversation and the player take the full
 * window so video and long message text are never squeezed. Back on a top-level section returns
 * to Home; inside a full-width route the navigation host pops the detail first.
 */
@Composable
fun TelegravityShell(
    navController: NavHostController,
    currentDestination: TelegravityDestination,
    onSignedOut: () -> Unit,
    modifier: Modifier = Modifier,
    demoMode: Boolean = false
) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val route = backStackEntry?.destination?.route
    val mode = ShellPolicy.modeFor(route)
    val selectedRailFocus = remember { FocusRequester() }
    val contentFocus = remember { FocusRequester() }
    val towardRail = if (LocalLayoutDirection.current == LayoutDirection.Ltr) {
        FocusDirection.Left
    } else {
        FocusDirection.Right
    }

    BackHandler(enabled = mode == ShellMode.RAIL && currentDestination != TelegravityDestination.Home) {
        navController.navigate(TelegravityDestination.Home.route) {
            popUpTo(TelegravityDestination.Home.route) { inclusive = false }
            launchSingleTop = true
        }
    }

    // One navigation host for both modes: swapping the host at a second call site would dispose
    // it together with every destination's saved list, scroll and focus state, and returning from
    // a full-window route would land on the first row instead of the one the user left.
    Row(
        modifier = modifier
            .fillMaxSize()
            .background(GravityColors.Background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        if (mode == ShellMode.RAIL) {
            NavigationRail(
                currentDestination = currentDestination,
                demoMode = demoMode,
                selectedFocus = selectedRailFocus,
                contentFocus = contentFocus,
                onDestinationSelected = { destination ->
                    if (destination == currentDestination) {
                        contentFocus.requestFocus()
                    } else {
                        navController.navigate(destination.route) {
                            popUpTo(TelegravityDestination.Home.route) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                }
            )
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .focusProperties {
                    onExit = {
                        if (mode == ShellMode.RAIL && requestedFocusDirection == towardRail) {
                            selectedRailFocus.requestFocus()
                        }
                    }
                }
                .focusGroup()
        ) {
            TelegravityNavHost(
                navController = navController,
                onSignedOut = onSignedOut,
                modifier = Modifier
                    .fillMaxSize()
                    .focusRequester(contentFocus)
                    .focusRestorer()
                    .focusGroup()
            )
        }
    }
}
