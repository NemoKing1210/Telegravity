package io.github.telegravity.app.shell

import android.content.res.Configuration
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import io.github.telegravity.app.HiltTestActivity
import io.github.telegravity.app.locale.GravityLocale
import io.github.telegravity.app.navigation.TelegravityDestination
import io.github.telegravity.core.designsystem.theme.GravityTheme
import io.github.telegravity.core.model.AppLanguage
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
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
        val rail = composeRule.onNodeWithTag("navigation_rail").fetchSemanticsNode().boundsInRoot
        val header = composeRule.onNodeWithTag("home_header").fetchSemanticsNode().boundsInRoot
        assertTrue(header.left < rail.left)
        assertEquals(rail.left, header.right, 1f)
    }

    @Test
    fun compactRussianRailKeepsEachLabelOnOneLineAt120Percent() {
        showShell(language = AppLanguage.RUSSIAN, scale = 1.2f, windowModifier = Modifier.width(640.dp))

        val context = composeRule.activity
        val russian = Configuration(context.resources.configuration).apply { setLocale(Locale.forLanguageTag("ru")) }
        val resources = context.createConfigurationContext(russian).resources
        TelegravityDestination.railDestinations.forEach { destination ->
            val label = resources.getString(destination.labelRes)
            val layout = mutableListOf<TextLayoutResult>()
            composeRule.onNode(hasText(label) and hasAnyAncestor(hasTestTag("navigation_rail")), useUnmergedTree = true)
                .performScrollTo()
                .assertIsDisplayed()
                .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layout) }
            assertEquals(label, 1, layout.single().lineCount)
            assertTrue(label, !layout.single().hasVisualOverflow)
        }
    }

    private fun showShell(
        layoutDirection: LayoutDirection = LayoutDirection.Ltr,
        language: AppLanguage = AppLanguage.SYSTEM,
        scale: Float = 1f,
        windowModifier: Modifier = Modifier
    ) {
        composeRule.setContent {
            Box(windowModifier) {
                CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
                    GravityLocale(language) {
                        GravityTheme(interfaceScale = scale) {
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
    }
}
