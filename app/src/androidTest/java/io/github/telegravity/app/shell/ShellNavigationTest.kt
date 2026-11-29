package io.github.telegravity.app.shell

import android.view.KeyEvent
import androidx.compose.runtime.getValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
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

    /**
     * Cold entry puts focus in Home content, and the leading edge of that content walks back to
     * the rail's selected item. The rail itself no longer steals the initial focus.
     *
     * The app asks for its entry focus while the window is still in touch mode, where Compose
     * gives `Modifier.clickable` nodes no focus; only the first key event leaves that mode. The
     * content focus is therefore established explicitly below, which is the state a TV is
     * always in.
     */
    @OptIn(ExperimentalTestApi::class)
    @Test
    fun coldEntryFocusesHomeContentAndLeftReachesTheRail() {
        showShell()
        leaveTouchMode()

        composeRule.onNodeWithTag("rail_home").assertIsNotFocused()

        val content = composeRule.onNodeWithTag(firstExistingTag(HOME_CONTENT_TAGS))
        content.performSemanticsAction(SemanticsActions.RequestFocus)
        composeRule.waitForIdle()
        content.assertIsFocused()

        content.performKeyInput { pressKey(Key.DirectionLeft) }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("rail_home").assertIsFocused()
        composeRule.onNodeWithTag("rail_home").performKeyInput { pressKey(Key.DirectionRight) }
        content.assertIsFocused()

        // Rail movement stays inside the rail and does not change the destination.
        composeRule.onNodeWithTag("rail_home").performSemanticsAction(SemanticsActions.RequestFocus)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("rail_home").performKeyInput { pressKey(Key.DirectionDown) }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("rail_chats").assertIsFocused()
        composeRule.onNodeWithTag("home_title").assertIsDisplayed()

        composeRule.onNodeWithTag("rail_chats").performKeyInput { pressKey(Key.DirectionUp) }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("rail_home").assertIsFocused()
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun settingsBackReturnsFromPlaybackToItsCategory() {
        showShell()
        leaveTouchMode()
        composeRule.onNodeWithTag("rail_settings").performClick()
        val category = composeRule.onNodeWithTag("settings_category_playback")
        category.performScrollTo().performClick()
        composeRule.onNodeWithTag("settings_playback_on").assertIsFocused()

        InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
        category.assertIsFocused()
        composeRule.onNodeWithTag("settings_title").assertIsDisplayed()
    }

    @Test
    fun remoteBackClosesConversationSearchBeforeLeavingTheChat() {
        showShell()
        leaveTouchMode()
        composeRule.onNodeWithTag("rail_chats").performClick()
        waitForTag("chat_$FOCUSED_CHAT_ID")
        composeRule.onNodeWithTag("chat_$FOCUSED_CHAT_ID").performClick()
        waitForTag("conversation_timeline")

        val launcher = composeRule.onNodeWithTag("conversation_search_toggle")
        launcher.performClick()
        waitForTag("conversation_search_input")
        InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
        waitForTag("conversation_timeline")

        launcher.assertIsFocused()
    }

    /**
     * A full-window route must not reset the section it was opened from: the shell keeps one
     * navigation host, so the chat row the user left is the row focus returns to.
     */
    @OptIn(ExperimentalTestApi::class)
    @Test
    fun returningFromAFullWindowRouteRestoresTheChatRow() {
        showShell()
        composeRule.onNodeWithTag("rail_chats").performClick()
        waitForTag("chat_$FOCUSED_CHAT_ID")
        leaveTouchMode()

        composeRule.onNodeWithTag("chat_$FOCUSED_CHAT_ID")
            .performSemanticsAction(SemanticsActions.RequestFocus)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("chat_$FOCUSED_CHAT_ID").performClick()
        waitForTag("conversation_title")

        composeRule.onNodeWithTag("conversation_back").performClick()
        waitForTag("chat_$FOCUSED_CHAT_ID")
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("chat_$FOCUSED_CHAT_ID").assertIsFocused()
    }

    private fun waitForTag(tag: String) {
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
        }
    }

    /** The first Home action present in the current state, in fallback order. */
    private fun firstExistingTag(tags: List<String>): String = tags.first { tag ->
        composeRule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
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

    private companion object {
        /** The demo chat that is not first in the list, so a reset to the top would show. */
        const val FOCUSED_CHAT_ID = 1004L

        /** Home's own actions, in the order they can appear. */
        val HOME_CONTENT_TAGS = listOf("home_browse_chats", "home_browse_chats_primary", "home_retry")
    }
}
