package io.github.telegravity.feature.onboarding

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import io.github.telegravity.core.designsystem.theme.GravityTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/**
 * The welcome screen is the only UI while the active slot has no session, so the other accounts
 * must be reachable there without signing in again.
 */
class OnboardingOtherAccountsTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun nothingIsShownForTheOnlyAccount() {
        show(OnboardingUiState())

        composeRule.onNodeWithTag("onboarding_account_1").assertDoesNotExist()
    }

    @Test
    fun anotherAccountDispatchesASwitch() {
        val actions = mutableListOf<OnboardingAction>()
        show(OnboardingUiState(otherAccounts = listOf("account-1")), actions)

        composeRule.onNodeWithTag("onboarding_account_1").assertIsDisplayed()
        composeRule.onNodeWithTag("onboarding_account_1").performClick()

        assertEquals(OnboardingAction.SwitchAccount("account-1"), actions.last())
    }

    private fun show(state: OnboardingUiState, actions: MutableList<OnboardingAction> = mutableListOf()) {
        composeRule.setContent {
            GravityTheme {
                OtherAccounts(state = state, onAction = { actions += it })
            }
        }
    }
}
