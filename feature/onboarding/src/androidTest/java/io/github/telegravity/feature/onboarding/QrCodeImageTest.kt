package io.github.telegravity.feature.onboarding

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.test.platform.app.InstrumentationRegistry
import io.github.telegravity.core.designsystem.theme.GravityTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** The sign-in link is a credential: it may only ever reach the screen as a QR image. */
class QrCodeImageTest {

    @get:Rule
    val composeRule = createComposeRule()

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
