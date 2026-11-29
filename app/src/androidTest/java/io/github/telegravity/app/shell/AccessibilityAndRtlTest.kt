package io.github.telegravity.app.shell

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import io.github.telegravity.app.HiltTestActivity
import io.github.telegravity.app.navigation.TelegravityDestination
import io.github.telegravity.core.designsystem.theme.GravityTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Accessibility and RTL checks for the TV shell. Every clickable surface must expose a text
 * or content-description label for TalkBack, and the shell must render when the layout
 * direction is mirrored.
 */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class AccessibilityAndRtlTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<HiltTestActivity>()

    @Test
    fun everyClickableNodeExposesATextLabel() {
        showShell()

        val unlabeled = composeRule
            .onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.OnClick))
            .fetchSemanticsNodes()
            .filter { node ->
                node.config.getOrNull(SemanticsProperties.Text).isNullOrEmpty() &&
                    node.config.getOrNull(SemanticsProperties.ContentDescription).isNullOrEmpty()
            }
            .map { node -> node.config.getOrNull(SemanticsProperties.TestTag) ?: node.id.toString() }

        assertEquals("Clickable nodes without a TalkBack label: $unlabeled", emptyList<String>(), unlabeled)
    }

    @Test
    fun shellRendersInRightToLeftLayoutDirection() {
        showShell(layoutDirection = LayoutDirection.Rtl)

        composeRule.onNodeWithTag("home_title").assertIsDisplayed()
        composeRule.onNodeWithTag("rail_home").assertIsDisplayed()
        composeRule.onNodeWithTag("rail_settings").assertIsDisplayed()
    }

    private fun showShell(layoutDirection: LayoutDirection = LayoutDirection.Ltr) {
        composeRule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
                GravityTheme {
                    val navController = rememberNavController()
                    val backStackEntry by navController.currentBackStackEntryAsState()
                    val destination = TelegravityDestination.fromRoute(backStackEntry?.destination?.route)
                        ?: TelegravityDestination.Home
                    TelegravityShell(
                        navController = navController,
                        currentDestination = destination,
                        onSignedOut = {},
                        demoMode = false
                    )
                }
            }
        }
    }
}
