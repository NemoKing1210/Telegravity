package io.github.telegravity.app.navigation

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import io.github.telegravity.app.HiltTestActivity
import io.github.telegravity.core.designsystem.theme.GravityTheme
import io.github.telegravity.core.navigation.ConversationRoute
import io.github.telegravity.core.navigation.PlayerRoute
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The conversation and player view models read their identifiers from `SavedStateHandle` as
 * `Long`. Navigation only converts the route segment when the destination declares its
 * argument type; otherwise the value stays a `String` and the view model construction fails.
 */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class NavigationArgumentsTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<HiltTestActivity>()

    @Test
    fun conversationRouteDeliversALongChatId() {
        lateinit var controller: NavHostController
        composeRule.setContent {
            GravityTheme {
                controller = rememberNavController()
                TelegravityNavHost(navController = controller, onSignedOut = {})
                LaunchedEffect(Unit) { controller.navigate(ConversationRoute.route(CHAT_ID)) }
            }
        }
        composeRule.waitForIdle()

        val entry = controller.currentBackStackEntry
        assertEquals(ConversationRoute.PATTERN, entry?.destination?.route)
        assertEquals(CHAT_ID, entry?.arguments?.getLong(ConversationRoute.CHAT_ID_ARG))
    }

    @Test
    fun playerRouteDeliversLongIdentifiers() {
        lateinit var controller: NavHostController
        composeRule.setContent {
            GravityTheme {
                controller = rememberNavController()
                TelegravityNavHost(navController = controller, onSignedOut = {})
                LaunchedEffect(Unit) {
                    controller.navigate(PlayerRoute.route(CHAT_ID, MESSAGE_ID))
                }
            }
        }
        composeRule.waitForIdle()

        val entry = controller.currentBackStackEntry
        assertEquals(PlayerRoute.PATTERN, entry?.destination?.route)
        assertEquals(CHAT_ID, entry?.arguments?.getLong(PlayerRoute.CHAT_ID_ARG))
        assertEquals(MESSAGE_ID, entry?.arguments?.getLong(PlayerRoute.MESSAGE_ID_ARG))
    }

    private companion object {
        const val CHAT_ID = 1001L
        const val MESSAGE_ID = 100201L
    }
}
