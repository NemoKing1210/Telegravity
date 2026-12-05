package io.github.telegravity.feature.onboarding

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.platform.app.InstrumentationRegistry
import io.github.telegravity.core.designsystem.theme.GravityTheme
import io.github.telegravity.core.model.AuthState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** The sign-in link is a credential: it may only ever reach the screen as a QR image. */
class QrCodeImageTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun aWaitingQrKeepsLanguageAndProxyReachable() {
        val actions = mutableListOf<OnboardingAction>()
        showWaitingQr(expiry = null, actions = actions)

        composeRule.onNodeWithTag("onboarding_qr_frame").assertIsDisplayed()
        composeRule.onNodeWithTag("onboarding_qr_waiting").assertIsDisplayed()
        composeRule.onNodeWithTag("onboarding_qr_phone").assertIsNotEnabled()
        composeRule.onNodeWithTag("onboarding_language_select").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("onboarding_qr_proxy").performScrollTo().performClick()
        assertEquals(OnboardingAction.OpenProxy, actions.last())
    }

    @Test
    fun anExpiredQrIsReplacedByStatusWithoutExposingTheLink() {
        showWaitingQr(expiry = 0L, actions = mutableListOf())
        val context = InstrumentationRegistry.getInstrumentation().targetContext

        composeRule.onNodeWithTag("onboarding_qr_frame").assertIsDisplayed()
        composeRule.onNodeWithTag("onboarding_qr_expired").assertIsDisplayed()
        composeRule.onNodeWithContentDescription(context.getString(R.string.onboarding_qr_content_description))
            .assertDoesNotExist()
    }

    private fun showWaitingQr(expiry: Long?, actions: MutableList<OnboardingAction>) {
        composeRule.setContent {
            GravityTheme {
                OnboardingContent(
                    state = OnboardingUiState(
                        authState = AuthState.WaitQrConfirmation("tg://login?token=fixture", expiry),
                        pane = OnboardingPane.QR
                    ),
                    onAction = { actions += it }
                )
            }
        }
    }

    @Test
    fun aCodeThatCannotBeDrawnReportsTheFailureInsteadOfTheLink() {
        // Long enough that the encoder rejects it, so the failure branch is the one rendered.
        val link = "tg://login?token=" + "a".repeat(10_000)
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        composeRule.setContent {
            GravityTheme { QrCodeImage(link = link) }
        }

        val linkNodes = composeRule.onAllNodesWithText(link, substring = true)
            .fetchSemanticsNodes()
        assertTrue("The sign-in link must never be rendered as text", linkNodes.isEmpty())
        composeRule.onNodeWithText(context.getString(R.string.onboarding_qr_unavailable))
            .assertIsDisplayed()
    }
}
