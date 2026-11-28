package io.github.telegravity.feature.settings

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import io.github.telegravity.core.designsystem.theme.GravityTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/**
 * The player reads `resumePlayback` before every start, so the chosen option must reach
 * TalkBack as state and dispatch the opposite value when pressed.
 */
class SettingsPlaybackSectionTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun theActiveChoiceIsExposedAsSelectedState() {
        show(resumePlayback = false)

        composeRule.onNodeWithTag("settings_playback_off").assertIsSelected()
        composeRule.onNodeWithTag("settings_playback_on").assertIsNotSelected()
    }

    @Test
    fun choosingAnOptionDispatchesIt() {
        val values = mutableListOf<Boolean>()
        show(resumePlayback = true, values)

        composeRule.onNodeWithTag("settings_playback_off").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_playback_off").performClick()
        composeRule.onNodeWithTag("settings_playback_on").performClick()

        assertEquals(listOf(false, true), values)
    }

    private fun show(resumePlayback: Boolean, values: MutableList<Boolean> = mutableListOf()) {
        composeRule.setContent {
            GravityTheme {
                PlaybackSection(resumePlayback = resumePlayback, onSetResumePlayback = { values += it })
            }
        }
    }
}
