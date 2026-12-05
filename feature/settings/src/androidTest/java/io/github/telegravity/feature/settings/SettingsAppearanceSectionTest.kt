package io.github.telegravity.feature.settings

import android.view.KeyEvent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.pressKey
import androidx.test.platform.app.InstrumentationRegistry
import io.github.telegravity.core.designsystem.R as DsR
import io.github.telegravity.core.designsystem.theme.GravityTheme
import io.github.telegravity.core.model.AppAppearance
import io.github.telegravity.core.model.withChange
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalTestApi::class)
class SettingsAppearanceSectionTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun dpadSelectsAThemeOnlyWithOkAndReturnsFocusToTheOpeningRow() {
        showAppearance()

        val launcher = composeRule.onNodeWithTag("settings_theme_select")
        val cinema = composeRule.onNodeWithTag("settings_theme_dark")
        val black = composeRule.onNodeWithTag("settings_theme_black")
        launcher.assertIsFocused().performKeyInput { pressKey(Key.DirectionCenter) }
        cinema.assertIsFocused().assertIsSelected()
        cinema.performKeyInput { pressKey(Key.DirectionDown) }
        black.assertIsFocused().assertIsNotSelected()

        val context = InstrumentationRegistry.getInstrumentation().targetContext
        composeRule.onNodeWithContentDescription(context.getString(DsR.string.gravity_select_close)).performClick()
        black.assertDoesNotExist()
        launcher.assertIsFocused().performKeyInput { pressKey(Key.DirectionCenter) }
        cinema.assertIsFocused().assertIsSelected()
        cinema.performKeyInput { pressKey(Key.DirectionDown) }
        black.performKeyInput { pressKey(Key.DirectionCenter) }

        black.assertDoesNotExist()
        launcher.assertIsFocused().assertTextContains(
            InstrumentationRegistry.getInstrumentation().targetContext.getString(R.string.settings_theme_black)
        )
    }

    @Test
    fun themePreviewsShowDistinctCanvasesWithoutAddingActions() {
        showAppearance()
        composeRule.onNodeWithTag("settings_theme_select").performKeyInput { pressKey(Key.DirectionCenter) }

        val canvases = listOf("dark", "black", "slate").map { theme ->
            val preview = composeRule.onNodeWithTag("settings_theme_${theme}_preview", useUnmergedTree = true)
            preview.assertHasNoClickAction()
            val pixels = preview.captureToImage().toPixelMap()
            pixels[pixels.width * 4 / 5, pixels.height * 4 / 5].toArgb()
        }

        assertEquals(3, canvases.toSet().size)
    }

    @Test
    fun changingScaleAndResettingKeepsTheActivatedChoiceFocused() {
        showAppearance()

        val scale = composeRule.onNodeWithTag("settings_scale_select")
        scale.performScrollTo().performSemanticsAction(SemanticsActions.RequestFocus)
        scale.assertIsFocused().performKeyInput { pressKey(Key.DirectionCenter) }
        val large = composeRule.onNodeWithTag("settings_scale_extra_large")
        large.performScrollTo().performSemanticsAction(SemanticsActions.RequestFocus)
        large.assertIsNotSelected().performKeyInput { pressKey(Key.DirectionCenter) }
        scale.assertIsFocused()

        val reset = composeRule.onNodeWithTag("settings_appearance_reset")
        reset.performScrollTo().performSemanticsAction(SemanticsActions.RequestFocus)
        reset.assertIsFocused().performKeyInput { pressKey(Key.DirectionCenter) }
        reset.assertIsFocused()
        scale.assertTextContains(
            InstrumentationRegistry.getInstrumentation().targetContext.getString(R.string.settings_scale_percent, 100)
        )
    }

    private fun showAppearance() {
        val requester = FocusRequester()
        composeRule.setContent {
            var appearance by remember { mutableStateOf(AppAppearance()) }
            var focusedOption by remember { mutableStateOf(APPEARANCE_FIRST_OPTION) }
            GravityTheme {
                Column(Modifier.verticalScroll(rememberScrollState())) {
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
    }
}
