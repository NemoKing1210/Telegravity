package io.github.telegravity.app.shell

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import io.github.telegravity.app.navigation.TelegravityDestination
import io.github.telegravity.app.navigation.TelegravityNavHost
import io.github.telegravity.core.designsystem.theme.GravityColors
import io.github.telegravity.core.designsystem.theme.GravityDimens
import io.github.telegravity.core.designsystem.theme.GravityLayout
import io.github.telegravity.core.designsystem.theme.isGravityMotionEnabled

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
    val railVisible = ShellPolicy.modeFor(route) == ShellMode.RAIL
    val selectedRailFocus = remember { FocusRequester() }
    val contentFocus = remember { FocusRequester() }
    val towardRail = if (LocalLayoutDirection.current == LayoutDirection.Ltr) {
        FocusDirection.Left
    } else {
        FocusDirection.Right
    }

    BackHandler(enabled = railVisible && currentDestination != TelegravityDestination.Home) {
        navController.navigate(TelegravityDestination.Home.route) {
            popUpTo(TelegravityDestination.Home.route) { inclusive = false }
            launchSingleTop = true
        }
    }

    // One navigation host for both modes: swapping the host at a second call site would dispose
    // it together with every destination's saved list, scroll and focus state, and returning from
    // a full-window route would land on the first row instead of the one the user left.
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(GravityColors.Background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        val railWidth = GravityLayout.railWidthDp(maxWidth.value.toInt()).dp
        Box(Modifier.fillMaxSize().clipToBounds().testTag("shell_safe_area")) {
            Row(Modifier.fillMaxSize()) {
                if (railVisible) Spacer(Modifier.width(railWidth))
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .focusProperties {
                            onExit = {
                                if (railVisible && requestedFocusDirection == towardRail) {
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
            SlidingRail(
                visible = railVisible,
                currentDestination = currentDestination,
                width = railWidth,
                demoMode = demoMode,
                selectedFocus = selectedRailFocus,
                contentFocus = contentFocus,
                modifier = Modifier.align(Alignment.CenterStart),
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
    }
}

@Composable
private fun SlidingRail(
    visible: Boolean,
    currentDestination: TelegravityDestination,
    width: Dp,
    demoMode: Boolean,
    selectedFocus: FocusRequester,
    contentFocus: FocusRequester,
    modifier: Modifier,
    onDestinationSelected: (TelegravityDestination) -> Unit
) {
    val motion = isGravityMotionEnabled()
    val direction = if (LocalLayoutDirection.current == LayoutDirection.Ltr) -1 else 1
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = if (motion) {
            slideInHorizontally(tween(GravityDimens.motionStandardMs)) { direction * it }
        } else {
            EnterTransition.None
        },
        exit = if (motion) {
            slideOutHorizontally(tween(GravityDimens.motionStandardMs)) { direction * it }
        } else {
            ExitTransition.None
        }
    ) {
        NavigationRail(
            currentDestination = currentDestination,
            width = width,
            demoMode = demoMode,
            selectedFocus = selectedFocus,
            contentFocus = contentFocus,
            visible = visible,
            onDestinationSelected = onDestinationSelected
        )
    }
}
