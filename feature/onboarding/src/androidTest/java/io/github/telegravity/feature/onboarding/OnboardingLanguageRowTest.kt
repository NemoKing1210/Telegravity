package io.github.telegravity.feature.onboarding

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import io.github.telegravity.core.designsystem.theme.GravityTheme
import io.github.telegravity.core.model.AppLanguage
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/**
 * The language row is the first thing a new user meets and the only place the language can be
 * chosen before sign-in. The active choice must reach TalkBack as state, not only as colour.
 */
class OnboardingLanguageRowTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun theActiveLanguageIsExposedAsSelectedState() {
        show(AppLanguage.RUSSIAN)

        composeRule.onNodeWithTag("onboarding_language_russian").assertIsSelected()
        composeRule.onNodeWithTag("onboarding_language_english").assertIsNotSelected()
        composeRule.onNodeWithTag("onboarding_language_system").assertIsNotSelected()
    }

    @Test
    fun choosingALanguageDispatchesTheSelection() {
        val actions = mutableListOf<OnboardingAction>()
        show(AppLanguage.SYSTEM, actions)

        composeRule.onNodeWithTag("onboarding_language_system").assertIsDisplayed()
        composeRule.onNodeWithTag("onboarding_language_english").performClick()
        assertEquals(OnboardingAction.SetLanguage(AppLanguage.ENGLISH), actions.last())

        composeRule.onNodeWithTag("onboarding_language_russian").performClick()
        assertEquals(OnboardingAction.SetLanguage(AppLanguage.RUSSIAN), actions.last())
    }

    private fun show(language: AppLanguage, actions: MutableList<OnboardingAction> = mutableListOf()) {
        composeRule.setContent {
            GravityTheme {
                OnboardingLanguageRow(language = language, onAction = { actions += it })
            }
        }
    }
}
