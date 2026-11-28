package io.github.telegravity.feature.player

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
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

/** Speed and frame mode are remote-only controls, so they must dispatch from the controls row. */
class PlayerSpeedScaleTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun speedAndScaleControlsDispatchTheirCycleActions() {
        val actions = mutableListOf<PlayerAction>()
        show(PlayerUiState(loading = false, media = video(), speed = 1.5f, scale = PlayerScale.FILL), actions)

        composeRule.onNodeWithTag("player_speed").assertIsDisplayed().performClick()
        assertEquals(PlayerAction.CycleSpeed, actions.last())

        composeRule.onNodeWithTag("player_scale").assertIsDisplayed().performClick()
        assertEquals(PlayerAction.CycleScale, actions.last())
    }

    @Test
    fun theControlsAreHiddenWhenNothingIsPlayable() {
        show(PlayerUiState(loading = false), mutableListOf())

        composeRule.onNodeWithTag("player_speed").assertDoesNotExist()
        composeRule.onNodeWithTag("player_scale").assertDoesNotExist()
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

    private fun video() = MediaItem(
        key = MediaKey(AccountId(1), ChatId(10), MessageId(20)),
        kind = MediaKind.VIDEO,
        fileName = "clip.mp4",
        fileId = 77,
        durationMs = 100_000
    )
}
