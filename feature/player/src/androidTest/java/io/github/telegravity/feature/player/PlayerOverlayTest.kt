package io.github.telegravity.feature.player

import android.view.KeyEvent
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.test.platform.app.InstrumentationRegistry
import io.github.telegravity.core.designsystem.theme.GravityTheme
import io.github.telegravity.core.model.AccountId
import io.github.telegravity.core.model.ChatId
import io.github.telegravity.core.model.MediaItem
import io.github.telegravity.core.model.MediaKey
import io.github.telegravity.core.model.MediaKind
import io.github.telegravity.core.model.MessageId
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/** Overlay behavior: it retreats during playback, returns on input and asks before resuming. */
class PlayerOverlayTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun theResumePromptOffersBothAnswersAndDispatchesThem() {
        val actions = mutableListOf<PlayerAction>()
        show(
            PlayerUiState(
                loading = false,
                media = video(),
                durationMs = 100_000,
                resumePrompt = ResumePrompt(42_000)
            ),
            actions
        )

        composeRule.onNodeWithTag("player_resume_prompt").assertIsDisplayed()
        composeRule.onNodeWithTag("player_resume").performClick()
        assertEquals(PlayerAction.ResumeSaved, actions.last())

        composeRule.onNodeWithTag("player_start_over").performClick()
        assertEquals(PlayerAction.StartOver, actions.last())
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun theControlsRetreatDuringPlaybackAndReturnOnADpadPress() {
        show(PlayerUiState(loading = false, media = video(), isPlaying = true, durationMs = 100_000), mutableListOf())
        leaveTouchMode()

        composeRule.waitUntil(timeoutMillis = 8_000) {
            composeRule.onAllNodesWithTag("player_toggle").fetchSemanticsNodes().isEmpty()
        }

        composeRule.onNodeWithTag("player_surface").performKeyInput { pressKey(Key.DirectionDown) }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("player_toggle").assertIsDisplayed()
    }

    @Test
    fun pausedPlaybackKeepsTheControlsOnScreen() {
        show(PlayerUiState(loading = false, media = video(), isPlaying = false, durationMs = 100_000), mutableListOf())

        Thread.sleep(AUTO_HIDE_WAIT_MS)
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("player_toggle").assertIsDisplayed()
    }

    private fun show(state: PlayerUiState, actions: MutableList<PlayerAction>) {
        composeRule.setContent {
            GravityTheme {
                PlayerContent(
                    state = state,
                    platformPlayer = null,
                    onAction = { actions += it },
                    onBack = {}
                )
            }
        }
    }

    /**
     * A phone emulator starts in touch mode, where Compose does not focus nodes. A real key
     * event takes the window out of touch mode, which is the state a TV is always in.
     */
    private fun leaveTouchMode() {
        InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(KeyEvent.KEYCODE_DPAD_DOWN)
        composeRule.waitForIdle()
    }

    private fun video(): MediaItem = MediaItem(
        key = MediaKey(AccountId(1), ChatId(1), MessageId(1)),
        kind = MediaKind.VIDEO,
        fileName = "clip.mp4",
        fileId = 5,
        mimeType = "video/mp4",
        durationMs = 100_000
    )

    private companion object {
        /** Longer than the player's 4 second hide delay. */
        const val AUTO_HIDE_WAIT_MS = 4_500L
    }
}
