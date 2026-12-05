package io.github.telegravity.app.shell

import android.os.ParcelFileDescriptor
import android.view.KeyEvent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.unit.dp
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
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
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
    fun headerAndRailMeetAtTheTopOfTheContentPane() {
        showShell()
        val rail = composeRule.onNodeWithTag("navigation_rail").fetchSemanticsNode().boundsInRoot
        val header = composeRule.onNodeWithTag("home_header").fetchSemanticsNode().boundsInRoot
        val safe = composeRule.onNodeWithTag("shell_safe_area").fetchSemanticsNode().boundsInRoot

        assertEquals(safe.left, rail.left, 1f)
        assertEquals(safe.top, rail.top, 1f)
        assertEquals(rail.right, header.left, 1f)
        assertEquals(rail.top, header.top, 1f)
        assertEquals(safe.right, header.right, 1f)
    }

    @Test
    fun compactShellUsesItsOwnWidthAndKeepsEveryDestinationReachable() {
        showShell(modifier = Modifier.width(640.dp))
        val rail = composeRule.onNodeWithTag("navigation_rail").fetchSemanticsNode().boundsInRoot
        assertEquals(with(composeRule.density) { 112.dp.toPx() }, rail.width, 1f)
        TelegravityDestination.railDestinations.forEach { destination ->
            composeRule.onNodeWithTag("rail_${destination.route}").performScrollTo().assertIsDisplayed()
        }
    }

    @Test
    fun settingsOccupiesTheBottomOfTheRailInDemoMode() {
        showShell(demoMode = true)

        val rail = composeRule.onNodeWithTag("navigation_rail").fetchSemanticsNode().boundsInRoot
        val settings = composeRule.onNodeWithTag("rail_settings").fetchSemanticsNode().boundsInRoot
        val demo = composeRule.onNodeWithTag("demo_badge").fetchSemanticsNode().boundsInRoot
        assertTrue(demo.bottom < settings.top)
        assertEquals(with(composeRule.density) { 8.dp.toPx() }, rail.bottom - settings.bottom, 2f)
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

        composeRule.onNodeWithTag("rail_home").performKeyInput {
            pressKey(Key.DirectionDown)
            pressKey(Key.DirectionCenter)
        }
        composeRule.onNodeWithTag("chats_title").assertIsDisplayed()
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun settingsBackReturnsFromPlaybackToItsCategory() {
        showShell()
        leaveTouchMode()
        composeRule.onNodeWithTag("rail_settings").performClick()
        val category = composeRule.onNodeWithTag("settings_category_playback")
        category.performScrollTo().performClick()
        composeRule.onNodeWithTag("settings_playback_resume").assertIsFocused()

        InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
        category.assertIsFocused()
        composeRule.onNodeWithTag("settings_title").assertIsDisplayed()
    }

    @Test
    fun settingsKeepsTheFocusedAppearanceOptionWhenLargerScaleSwitchesToCompact() {
        val scale = mutableFloatStateOf(1f)
        showShell(windowModifier = Modifier.width(920.dp), scale = { scale.floatValue })
        leaveTouchMode()
        composeRule.onNodeWithTag("rail_settings").performClick()
        val category = composeRule.onNodeWithTag("settings_category_appearance")
        category.performScrollTo().performClick()
        val detail = composeRule.onNodeWithTag("settings_detail").fetchSemanticsNode().boundsInRoot
        assertTrue(with(composeRule.density) { detail.width >= 480.dp.toPx() - 1 })
        val scaleChoice = composeRule.onNodeWithTag("settings_scale_select")
        scaleChoice.performScrollTo().performSemanticsAction(SemanticsActions.RequestFocus)
        scaleChoice.assertIsFocused()

        composeRule.runOnIdle { scale.floatValue = 1.2f }

        composeRule.onNodeWithTag("settings_back").assertExists()
        scaleChoice.assertIsFocused()
        val heading = composeRule.onNodeWithTag("settings_detail_title").fetchSemanticsNode().boundsInRoot
        assertTrue(with(composeRule.density) { heading.height >= 20.dp.toPx() })
        InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
        category.assertIsFocused()
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun settingsLanguageBackClosesOnlyTheMenuAndKeepsTheAppliedLanguage() {
        showShell()
        leaveTouchMode()
        composeRule.onNodeWithTag("rail_settings").performClick()
        composeRule.onNodeWithTag("settings_category_language").performScrollTo().performClick()
        val language = composeRule.onNodeWithTag("settings_language_select")
        val system = composeRule.onNodeWithTag("settings_language_system")
        language.assertIsFocused().performKeyInput { pressKey(Key.DirectionCenter) }
        system.assertIsFocused().assertIsSelected().performKeyInput { pressKey(Key.DirectionDown) }
        composeRule.onNodeWithTag("settings_language_english").assertIsFocused()

        val back = InstrumentationRegistry.getInstrumentation().uiAutomation
            .executeShellCommand("input keyevent KEYCODE_BACK")
        ParcelFileDescriptor.AutoCloseInputStream(back).use { it.readBytes() }

        composeRule.waitUntilDoesNotExist(hasTestTag("gravity_select_sheet"), timeoutMillis = 2_500)
        language.assertIsFocused().performKeyInput { pressKey(Key.DirectionCenter) }
        system.assertIsFocused().assertIsSelected()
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
        composeRule.onNodeWithTag("navigation_rail").assertDoesNotExist()

        composeRule.onNodeWithTag("conversation_back").performClick()
        waitForTag("chat_$FOCUSED_CHAT_ID")
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("navigation_rail").assertIsDisplayed()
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

    private fun showShell(
        demoMode: Boolean = false,
        modifier: Modifier = Modifier,
        windowModifier: Modifier = Modifier,
        scale: () -> Float = { 1f }
    ) {
        composeRule.setContent {
            Box(windowModifier) {
                GravityTheme(interfaceScale = scale()) {
                    val navController = rememberNavController()
                    val backStackEntry by navController.currentBackStackEntryAsState()
                    val destination = TelegravityDestination.fromRoute(backStackEntry?.destination?.route)
                        ?: TelegravityDestination.Home
                    TelegravityShell(
                        navController = navController,
                        currentDestination = destination,
                        onSignedOut = {},
                        modifier = modifier,
                        demoMode = demoMode
                    )
                }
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
