package io.github.telegravity.app.shell

import android.view.KeyEvent
import androidx.compose.runtime.getValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.pressKey
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import io.github.telegravity.app.HiltTestActivity
import io.github.telegravity.app.R
import io.github.telegravity.app.navigation.TelegravityDestination
import io.github.telegravity.core.designsystem.theme.GravityTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class ShellNavigationTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<HiltTestActivity>()

    @Test
    fun homeIsTheInitialDestination() {
        showShell()
        composeRule.onNodeWithTag("home_title").assertIsDisplayed()
        composeRule.onNodeWithTag("rail_home").assertIsDisplayed()
    }

    @Test
    fun railNavigatesBetweenAllTopLevelDestinations() {
        showShell()
        val destinations = listOf("chats", "library", "search", "settings", "home")
        destinations.forEach { route ->
            composeRule.onNodeWithTag("rail_$route").performScrollTo().performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("${route}_title").assertIsDisplayed()
        }
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun dpadMovesFocusAlongTheRail() {
        showShell()
        leaveTouchMode()

        composeRule.onNodeWithTag("rail_home").assertIsFocused()
        composeRule.onNodeWithTag("rail_home").performKeyInput { pressKey(Key.DirectionDown) }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("rail_chats").assertIsFocused()

        composeRule.onNodeWithTag("rail_chats").performKeyInput { pressKey(Key.DirectionUp) }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("rail_home").assertIsFocused()
    }

    /**
     * Compose gives a `Modifier.clickable` node focus only when the window is not in touch mode,
     * and a phone emulator starts in touch mode. A key event delivered through the
     * instrumentation takes the window out of touch mode, which is the state every TV is in.
     */
    private fun leaveTouchMode() {
        InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(KeyEvent.KEYCODE_DPAD_DOWN)
        composeRule.waitForIdle()
    }

    @Test
    fun everyRailItemHasALocalizedLabel() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val routes = listOf("home", "chats", "library", "search", "settings")
        val labels = routes.map { context.getString(labelFor(it)) }
        labels.forEach { label ->
            require(label.isNotBlank())
        }
    }

    @Test
    fun demoBadgeIsShownWhenDemoIsActive() {
        showShell(demoMode = true)
        composeRule.onNodeWithTag("demo_badge").assertIsDisplayed()
    }

    @Test
    fun demoBadgeIsHiddenWhenDemoIsInactive() {
        showShell(demoMode = false)
        composeRule.onNodeWithTag("demo_badge").assertDoesNotExist()
    }

    private fun showShell(demoMode: Boolean = false) {
        composeRule.setContent {
            GravityTheme {
                val navController = rememberNavController()
                val backStackEntry by navController.currentBackStackEntryAsState()
                val destination = TelegravityDestination.fromRoute(backStackEntry?.destination?.route)
                    ?: TelegravityDestination.Home
                TelegravityShell(
                    navController = navController,
                    currentDestination = destination,
                    onSignedOut = {},
                    demoMode = demoMode
                )
            }
        }
    }

    private fun labelFor(route: String): Int = when (route) {
        "home" -> R.string.destination_home
        "chats" -> R.string.destination_chats
        "library" -> R.string.destination_library
        "search" -> R.string.destination_search
        "settings" -> R.string.destination_settings
        else -> error("Unknown route $route")
    }
}
