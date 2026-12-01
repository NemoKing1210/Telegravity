package io.github.telegravity.feature.settings

import android.view.KeyEvent
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.test.platform.app.InstrumentationRegistry
import io.github.telegravity.core.designsystem.theme.GravityTheme
import io.github.telegravity.core.model.AppAppearance
import io.github.telegravity.core.model.withChange
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalTestApi::class)
class SettingsAppearanceSectionTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun dpadSelectsAThemeWithoutMovingFocusAway() {
        val requester = FocusRequester()
        composeRule.setContent {
            var appearance by remember { mutableStateOf(AppAppearance()) }
            var focusedOption by remember { mutableStateOf(APPEARANCE_FIRST_OPTION) }
            GravityTheme {
                Column {
                    AppearanceSection(
                        appearance = appearance,
                        firstFocus = requester,
                        focusedOption = focusedOption,
                        onOptionFocused = { focusedOption = it },
                        onChange = { appearance = appearance.withChange(it) }
                    )
                }
            }
        }
        InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(KeyEvent.KEYCODE_DPAD_DOWN)
        composeRule.waitForIdle()
        composeRule.runOnIdle { requester.requestFocus() }

        val cinema = composeRule.onNodeWithTag(APPEARANCE_FIRST_OPTION)
        val black = composeRule.onNodeWithTag("settings_theme_black")
        cinema.assertIsFocused().assertIsSelected()
        cinema.performKeyInput { pressKey(Key.DirectionRight) }
        black.assertIsFocused().assertIsNotSelected()
        black.performKeyInput { pressKey(Key.DirectionCenter) }

        black.assertIsFocused().assertIsSelected()
        cinema.assertIsNotSelected()
    }
}
