package io.github.telegravity.app.shell

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.telegravity.app.MainActivity
import io.github.telegravity.app.R
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ShellNavigationTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun homeIsTheInitialDestination() {
        composeRule.onNodeWithTag("home_title").assertIsDisplayed()
        composeRule.onNodeWithTag("rail_home").assertIsDisplayed()
    }

    @Test
    fun railNavigatesBetweenAllTopLevelDestinations() {
        val destinations = listOf("chats", "library", "search", "settings", "home")
        destinations.forEach { route ->
            composeRule.onNodeWithTag("rail_$route").performScrollTo().performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("${route}_title").assertIsDisplayed()
        }
    }

    @Test
    fun everyRailItemHasALocalizedLabel() {
        val routes = listOf("home", "chats", "library", "search", "settings")
        val labels = routes.map { composeRule.activity.getString(labelFor(it)) }
        labels.forEach { label ->
            require(label.isNotBlank())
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
