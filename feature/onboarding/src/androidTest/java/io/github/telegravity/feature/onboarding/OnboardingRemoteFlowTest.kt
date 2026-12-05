package io.github.telegravity.feature.onboarding

import android.view.KeyEvent
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import io.github.telegravity.core.designsystem.theme.GravityTheme
import io.github.telegravity.core.model.AppError
import io.github.telegravity.core.model.AuthState
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class OnboardingRemoteFlowTest {
    @get:Rule
    val composeRule = createComposeRule()

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun tvWelcomeKeepsSignInActionsAndPrivacyInSeparateRegions() {
        composeRule.setContent {
            GravityTheme {
                OnboardingContent(
                    state = OnboardingUiState(authState = AuthState.WaitPhoneNumber),
                    onAction = {},
                    modifier = Modifier.size(640.dp, 360.dp)
                )
            }
        }
        InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(KeyEvent.KEYCODE_DPAD_DOWN)

        val qr = composeRule.onNodeWithTag("onboarding_sign_in_qr")
        val phone = composeRule.onNodeWithTag("onboarding_sign_in_phone")
        val proxy = composeRule.onNodeWithTag("onboarding_open_proxy")
        val privacy = composeRule.onNodeWithTag("onboarding_privacy_panel").fetchSemanticsNode().boundsInRoot
        assertTrue(privacy.left > qr.fetchSemanticsNode().boundsInRoot.right)
        qr.performSemanticsAction(SemanticsActions.RequestFocus)
        qr.assertIsFocused().performKeyInput { pressKey(Key.DirectionDown) }
        phone.assertIsFocused().performKeyInput { pressKey(Key.DirectionDown) }
        proxy.assertIsFocused()
    }

    @Test
    fun narrowQrScreenKeepsTheBackControlAboveTheCode() {
        composeRule.setContent {
            GravityTheme {
                OnboardingContent(
                    state = OnboardingUiState(
                        authState = AuthState.WaitQrConfirmation("tg://login?token=fixture"),
                        pane = OnboardingPane.QR
                    ),
                    onAction = {},
                    modifier = Modifier.size(480.dp, 360.dp)
                )
            }
        }

        val back = composeRule.onNodeWithTag("onboarding_back").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val frame = composeRule.onNodeWithTag("onboarding_qr_frame").assertIsDisplayed()
            .fetchSemanticsNode().boundsInRoot
        assertTrue(back.bottom < frame.top)
    }

    @Test
    fun eachCredentialStepFocusesItsInputAndACodeErrorKeepsFocus() {
        val state = mutableStateOf(
            OnboardingUiState(authState = AuthState.WaitPhoneNumber, pane = OnboardingPane.PHONE)
        )
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        composeRule.setContent {
            GravityTheme { OnboardingContent(state.value, onAction = {}) }
        }
        instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_DPAD_DOWN)
        composeRule.onNodeWithContentDescription(context.getString(R.string.onboarding_phone_label)).assertIsFocused()

        composeRule.runOnIdle { state.value = state.value.copy(authState = AuthState.WaitCode(codeLength = 6)) }
        val code = composeRule.onNodeWithContentDescription(context.getString(R.string.onboarding_code_label))
        code.assertIsFocused()

        composeRule.runOnIdle {
            state.value = state.value.copy(error = AppError.Authentication(400, "Invalid test code"))
        }
        composeRule.onNodeWithTag("onboarding_error").assertIsDisplayed()
        code.assertIsFocused()

        composeRule.runOnIdle { state.value = state.value.copy(authState = AuthState.WaitPassword(), error = null) }
        composeRule.onNodeWithContentDescription(context.getString(R.string.onboarding_password_label))
            .assertIsFocused()
    }
}
