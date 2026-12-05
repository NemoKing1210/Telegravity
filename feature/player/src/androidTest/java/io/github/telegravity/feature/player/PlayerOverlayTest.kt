package io.github.telegravity.feature.player

import android.text.format.DateUtils
import android.view.KeyEvent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import io.github.telegravity.core.designsystem.theme.GravityTheme
import io.github.telegravity.core.model.AccountId
import io.github.telegravity.core.model.AppError
import io.github.telegravity.core.model.ChatId
import io.github.telegravity.core.model.MediaItem
import io.github.telegravity.core.model.MediaKey
import io.github.telegravity.core.model.MediaKind
import io.github.telegravity.core.model.MessageId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Overlay behavior: it retreats during playback, returns on input and asks before resuming. */
class PlayerOverlayTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    @OptIn(ExperimentalTestApi::class)
    fun watchedActionRespondsToOkAndShowsTheStatusWithoutMovingFocus() {
        val state = mutableStateOf(PlayerUiState(loading = false, media = video()))
        var requests = 0
        composeRule.setContent {
            GravityTheme {
                PlayerContent(
                    state = state.value,
                    platformPlayer = null,
                    onAction = {
                        if (it == PlayerAction.MarkWatched) {
                            requests++
                            state.value = state.value.copy(watched = true)
                        }
                    },
                    onBack = {}
                )
            }
        }
        leaveTouchMode()
        val play = composeRule.onNodeWithTag("player_toggle")
        play.performSemanticsAction(SemanticsActions.RequestFocus)
        play.performKeyInput { pressKey(Key.DirectionRight) }
        val mark = composeRule.onNodeWithTag("player_mark_watched")
        mark.assertIsFocused()
        mark.performKeyInput { pressKey(Key.DirectionCenter) }
        mark.assertIsFocused()
        composeRule.onNodeWithTag("player_watch_status").assertIsDisplayed()
        mark.performKeyInput { pressKey(Key.DirectionCenter) }
        composeRule.runOnIdle { assertEquals(1, requests) }
    }

    @Test
    fun theTitleAndCompactTransportLeaveTheMiddleForVideo() {
        show(
            PlayerUiState(loading = false, media = video(), durationMs = 100_000, canSeek = true),
            mutableListOf(),
            modifier = Modifier.size(640.dp, 360.dp)
        )

        val window = composeRule.onRoot().fetchSemanticsNode().boundsInRoot
        val title = composeRule.onNodeWithTag("player_title").fetchSemanticsNode().boundsInRoot
        val play = composeRule.onNodeWithTag("player_toggle").fetchSemanticsNode().boundsInRoot
        val speed = composeRule.onNodeWithTag("player_speed").fetchSemanticsNode().boundsInRoot
        val timeline = composeRule.onNodeWithTag("player_timeline").fetchSemanticsNode().boundsInRoot

        val top = composeRule.onNodeWithTag("player_title_band").fetchSemanticsNode().boundsInRoot
        val dock = composeRule.onNodeWithTag("player_dock").fetchSemanticsNode().boundsInRoot
        assertTrue(with(composeRule.density) { top.height <= 64.dp.toPx() + 1 })
        assertTrue(with(composeRule.density) { dock.height <= 120.dp.toPx() + 1 })
        assertTrue(title.top < window.height / 4)
        assertTrue(timeline.bottom <= play.top)
        assertEquals(play.center.y, speed.center.y, 1f)
        assertTrue(play.left < speed.left)
    }

    @Test
    fun theTransportKeepsBrightFramesReadableAndLeavesTheMiddleClear() {
        composeRule.setContent {
            GravityTheme {
                Box(Modifier.size(640.dp, 360.dp).background(Color.White)) {
                    PlayerOverlay(
                        state = PlayerUiState(loading = false, media = video(), durationMs = 100_000, canSeek = true),
                        onAction = {},
                        primaryFocus = remember { FocusRequester() },
                        seekTargetMs = null,
                        onSeekTargetChange = {},
                        onTimelineFocusChanged = {},
                        onOptionsOpenChanged = {}
                    )
                }
            }
        }

        val dock = composeRule.onNodeWithTag("player_dock").captureToImage().toPixelMap()
        val inset = with(composeRule.density) { 4.dp.roundToPx() }
        val frame = composeRule.onRoot().captureToImage().toPixelMap()

        assertTrue("The top of the dock must be dark over white", dock[dock.width / 2, inset].luminance() < 0.1f)
        assertTrue(
            "The middle of the frame must stay clear",
            frame[frame.width / 2, frame.height / 2].luminance() > 0.9f
        )
    }

    @Test
    fun narrowDockUsesOneOptionsLauncherWithoutHidingTheTimeline() {
        show(
            PlayerUiState(loading = false, media = video(), durationMs = 100_000, canSeek = true),
            mutableListOf(),
            modifier = Modifier.size(320.dp, 360.dp)
        )

        composeRule.onNodeWithTag("player_timeline").assertIsDisplayed()
        composeRule.onNodeWithTag("player_toggle").assertIsDisplayed()
        composeRule.onNodeWithTag("player_speed").assertDoesNotExist()
        composeRule.onNodeWithTag("player_more").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("player_speed").assertIsDisplayed()
        composeRule.onNodeWithTag("player_scale").assertIsDisplayed()
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun upFromTransportWithoutSeekReachesBack() {
        show(PlayerUiState(loading = false, media = video()), mutableListOf())
        leaveTouchMode()
        val play = composeRule.onNodeWithTag("player_toggle")
        play.performSemanticsAction(SemanticsActions.RequestFocus)
        play.performKeyInput { pressKey(Key.DirectionUp) }

        composeRule.onNodeWithTag("player_back").assertIsFocused()
    }

    @Test
    fun knownDurationShowsRemainingTime() {
        show(
            PlayerUiState(loading = false, media = video(), durationMs = 100_000, positionMs = 10_000),
            mutableListOf()
        )

        composeRule.onNodeWithTag("player_time")
            .assertTextContains("−" + DateUtils.formatElapsedTime(90), substring = true)
    }

    @Test
    fun accessibilityCanReadAndSeekWithinAKnownTimeline() {
        val actions = mutableListOf<PlayerAction>()
        show(
            PlayerUiState(
                loading = false,
                media = video(),
                canSeek = true,
                positionMs = 25_000,
                durationMs = 100_000
            ),
            actions
        )

        val timeline = composeRule.onNodeWithTag("player_timeline")
        timeline.assert(
            SemanticsMatcher.expectValue(SemanticsProperties.ProgressBarRangeInfo, ProgressBarRangeInfo(0.25f, 0f..1f))
        )
        timeline.performSemanticsAction(SemanticsActions.SetProgress) { assertTrue(it(0.75f)) }

        assertEquals(listOf(PlayerAction.SeekTo(75_000)), actions)
    }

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

    @Test
    fun aPlaybackFailureMakesRetryAvailableWithoutTheResumePrompt() {
        val actions = mutableListOf<PlayerAction>()
        show(
            PlayerUiState(
                loading = false,
                media = video(),
                error = AppError.Network("Playback failed", retryable = true),
                resumePrompt = ResumePrompt(42_000)
            ),
            actions
        )

        composeRule.onNodeWithTag("player_resume_prompt").assertDoesNotExist()
        composeRule.onNodeWithTag("player_retry").assertIsDisplayed().performClick()
        assertEquals(PlayerAction.Retry, actions.last())
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun theControlsRetreatDuringPlaybackAndReturnOnADpadPress() {
        show(PlayerUiState(loading = false, media = video(), isPlaying = true, durationMs = 100_000), mutableListOf())
        leaveTouchMode()

        composeRule.mainClock.advanceTimeBy(AUTO_HIDE_WAIT_MS)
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

    /** The remote steps the uncommitted target, OK commits it, and the bar follows playback again. */
    @OptIn(ExperimentalTestApi::class)
    @Test
    fun aCommittedSeekReleasesTheAdjustment() {
        val actions = mutableListOf<PlayerAction>()
        show(
            PlayerUiState(
                loading = false,
                media = video(),
                durationMs = 100_000,
                positionMs = 10_000,
                canSeek = true
            ),
            actions
        )
        leaveTouchMode()
        composeRule.onNodeWithTag("player_timeline").performSemanticsAction(SemanticsActions.RequestFocus)
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("player_timeline").performKeyInput { pressKey(Key.DirectionRight) }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("player_seek_hint").assertIsDisplayed()

        composeRule.onNodeWithTag("player_timeline").performKeyInput { pressKey(Key.DirectionCenter) }
        composeRule.waitForIdle()

        assertEquals(PlayerAction.SeekTo(20_000), actions.last())
        composeRule.onNodeWithTag("player_seek_hint").assertDoesNotExist()
    }

    /** A focused timeline is an active control, so the overlay must not retreat under it. */
    @OptIn(ExperimentalTestApi::class)
    @Test
    fun aFocusedTimelineKeepsTheControlsOnScreen() {
        show(
            PlayerUiState(loading = false, media = video(), isPlaying = true, durationMs = 100_000, canSeek = true),
            mutableListOf()
        )
        leaveTouchMode()
        composeRule.onNodeWithTag("player_timeline").performSemanticsAction(SemanticsActions.RequestFocus)
        composeRule.waitForIdle()

        Thread.sleep(AUTO_HIDE_WAIT_MS)
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("player_toggle").assertIsDisplayed()
    }

    /** The visible Back control must do exactly what the remote's Back does. */
    @Test
    fun theBackControlClosesAnOpenPanelBeforeLeavingThePlayer() {
        var backs = 0
        show(
            PlayerUiState(loading = false, media = video(), durationMs = 100_000),
            mutableListOf(),
            onBack = { backs++ }
        )
        composeRule.onNodeWithTag("player_speed").performClick()
        composeRule.onNodeWithTag("player_speed_title").assertIsDisplayed()

        composeRule.onNodeWithTag("player_back").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("player_speed_title").assertDoesNotExist()
        assertEquals(0, backs)
    }

    private fun show(
        state: PlayerUiState,
        actions: MutableList<PlayerAction>,
        onBack: () -> Unit = {},
        modifier: Modifier = Modifier
    ) {
        composeRule.setContent {
            GravityTheme {
                PlayerContent(
                    state = state,
                    platformPlayer = null,
                    onAction = { actions += it },
                    onBack = onBack,
                    modifier = modifier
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
