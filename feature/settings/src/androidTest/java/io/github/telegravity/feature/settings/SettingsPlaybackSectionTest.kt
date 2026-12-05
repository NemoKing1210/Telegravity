package io.github.telegravity.feature.settings

import android.view.KeyEvent
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.pressKey
import androidx.test.platform.app.InstrumentationRegistry
import io.github.telegravity.core.designsystem.theme.GravityTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/**
 * The player reads `resumePlayback` before every start. The switch exposes this value and
 * dispatches the opposite value on OK without moving remote focus.
 */
class SettingsPlaybackSectionTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun theCurrentValueIsExposedAsSwitchState() {
        show(resumePlayback = false)

        composeRule.onNodeWithTag("settings_playback_resume")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Switch))
            .assertIsOff()
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun remoteOkTogglesTheValueAndKeepsFocus() {
        val values = mutableListOf<Boolean>()
        show(resumePlayback = true, values)

        InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(KeyEvent.KEYCODE_DPAD_DOWN)
        val resume = composeRule.onNodeWithTag("settings_playback_resume")
        resume.performSemanticsAction(SemanticsActions.RequestFocus)
        resume.assertIsFocused().assertIsOn().performKeyInput { pressKey(Key.DirectionCenter) }
        resume.assertIsFocused().assertIsOff().performKeyInput { pressKey(Key.DirectionCenter) }
        resume.assertIsFocused().assertIsOn()

        assertEquals(listOf(false, true), values)
    }

    private fun show(resumePlayback: Boolean, values: MutableList<Boolean> = mutableListOf()) {
        val current = mutableStateOf(resumePlayback)
        composeRule.setContent {
            GravityTheme {
                PlaybackSection(
                    resumePlayback = current.value,
                    onSetResumePlayback = {
                        current.value = it
                        values += it
                    }
                )
            }
        }
    }
}
