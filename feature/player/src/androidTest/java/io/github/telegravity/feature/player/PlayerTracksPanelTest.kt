package io.github.telegravity.feature.player

import android.graphics.Bitmap
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import io.github.telegravity.core.designsystem.theme.GravityTheme
import io.github.telegravity.core.media.PlaybackTrack
import io.github.telegravity.core.media.PlaybackTrackKind
import io.github.telegravity.core.model.AccountId
import io.github.telegravity.core.model.ChatId
import io.github.telegravity.core.model.MediaItem
import io.github.telegravity.core.model.MediaKey
import io.github.telegravity.core.model.MediaKind
import io.github.telegravity.core.model.MessageId
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class PlayerTracksPanelTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun tracksPanelListsAudioAndSubtitleChoices() {
        val actions = mutableListOf<PlayerAction>()
        composeRule.setContent {
            GravityTheme {
                PlayerContent(
                    state = PlayerUiState(
                        loading = false,
                        tracksVisible = true,
                        audioTracks = listOf(
                            track("0:0", PlaybackTrackKind.AUDIO, "en", selected = true),
                            track("0:1", PlaybackTrackKind.AUDIO, "ru")
                        ),
                        textTracks = listOf(track("1:0", PlaybackTrackKind.TEXT, "en"))
                    ),
                    platformPlayer = null,
                    onAction = { actions += it },
                    onBack = {}
                )
            }
        }

        composeRule.onNodeWithTag("player_tracks").assertIsDisplayed()
        composeRule.onNodeWithTag("player_track_audio_0:1").assertIsDisplayed()
        composeRule.onNodeWithTag("player_track_text_off").assertIsDisplayed()

        composeRule.onNodeWithTag("player_track_audio_0:1").performClick()
        assertEquals(PlayerAction.SelectAudioTrack("0:1"), actions.last())

        composeRule.onNodeWithTag("player_track_text_off").performClick()
        assertEquals(PlayerAction.SelectTextTrack(null), actions.last())
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun openingTracksFocusesTheSelectedChoiceAndBackReturnsToTheLauncher() {
        val state = mutableStateOf(tracksState())
        showTracks(state)

        val launcher = composeRule.onNodeWithTag("player_tracks_toggle")
        launcher.performSemanticsAction(SemanticsActions.RequestFocus)
        launcher.assertIsFocused().performKeyInput { pressKey(Key.DirectionCenter) }
        composeRule.onNodeWithTag("player_track_audio_en").assertIsFocused()
        composeRule.runOnIdle { composeRule.activity.onBackPressedDispatcher.onBackPressed() }

        launcher.assertIsFocused()
        composeRule.onNodeWithTag("player_tracks").assertDoesNotExist()
    }

    @Test
    fun disappearingTrackChoicesCloseThePanelAndRefocusTransport() {
        val state = mutableStateOf(tracksState())
        showTracks(state, width = 300, height = 300)
        composeRule.onNodeWithTag("player_more").performSemanticsAction(SemanticsActions.OnClick)
        val launcher = composeRule.onNodeWithTag("player_tracks_toggle")
        launcher.performSemanticsAction(SemanticsActions.RequestFocus)
        launcher.assertIsFocused()
        launcher.performSemanticsAction(SemanticsActions.OnClick)
        composeRule.onNodeWithTag("player_track_audio_en").assertIsFocused()
        val title = composeRule.onNodeWithTag("player_title_band").fetchSemanticsNode().boundsInRoot
        val tracks = composeRule.onNodeWithTag("player_tracks").fetchSemanticsNode().boundsInRoot
        val play = composeRule.onNodeWithTag("player_toggle").fetchSemanticsNode().boundsInRoot
        assertTrue(tracks.top >= title.bottom)
        assertTrue(with(composeRule.density) { play.height >= 48.dp.toPx() - 1 })

        composeRule.runOnIdle { state.value = state.value.copy(audioTracks = emptyList()) }

        composeRule.onNodeWithTag("player_tracks").assertDoesNotExist()
        composeRule.onNodeWithTag("player_toggle").assertIsFocused()
    }

    private fun showTracks(state: MutableState<PlayerUiState>, width: Int = 640, height: Int = 360) {
        composeRule.setContent {
            GravityTheme {
                Box(Modifier.size(width.dp, height.dp)) {
                    PlayerContent(
                        state = state.value,
                        platformPlayer = null,
                        onAction = {
                            if (it == PlayerAction.ToggleTracks) {
                                state.value = state.value.copy(tracksVisible = !state.value.tracksVisible)
                            }
                        },
                        onBack = {}
                    )
                }
            }
        }
        pressRemote(KeyEvent.KEYCODE_DPAD_DOWN)
    }

    private fun pressRemote(keyCode: Int) {
        InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(keyCode)
    }

    private fun tracksState() = PlayerUiState(
        media = protectedDocument().copy(kind = MediaKind.VIDEO),
        loading = false,
        durationMs = 60_000L,
        canSeek = true,
        audioTracks = listOf(
            track("en", PlaybackTrackKind.AUDIO, "en", selected = true),
            track("ru", PlaybackTrackKind.AUDIO, "ru")
        )
    )

    @Test
    fun tracksToggleAppearsOnlyWhenTheEngineReportsTracks() {
        composeRule.setContent {
            GravityTheme {
                PlayerContent(
                    state = PlayerUiState(loading = false),
                    platformPlayer = null,
                    onAction = {},
                    onBack = {}
                )
            }
        }

        composeRule.onNodeWithTag("player_tracks_toggle").assertDoesNotExist()
    }

    @Test
    fun photoPathRendersTheDecodedImage() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val file = File(context.cacheDir, "player-photo-test.png")
        val bitmap = Bitmap.createBitmap(8, 8, Bitmap.Config.ARGB_8888)
        try {
            file.outputStream().use { output ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)
            }
        } finally {
            bitmap.recycle()
        }
        try {
            composeRule.setContent {
                GravityTheme {
                    PlayerContent(
                        state = PlayerUiState(
                            loading = false,
                            media = protectedDocument().copy(kind = MediaKind.PHOTO, canBeSaved = true),
                            photoPath = file.absolutePath
                        ),
                        platformPlayer = null,
                        onAction = {},
                        onBack = {}
                    )
                }
            }

            composeRule.waitUntil(timeoutMillis = 5_000) {
                composeRule.onAllNodesWithTag("player_photo").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithTag("player_photo").assertIsDisplayed()
            val back = composeRule.onNodeWithTag("player_back").fetchSemanticsNode().boundsInRoot
            val favorite = composeRule.onNodeWithTag("player_favorite").fetchSemanticsNode().boundsInRoot
            assertEquals(back.center.y, favorite.center.y, 1f)
            composeRule.onNodeWithTag("photo_gallery_next").assertDoesNotExist()
        } finally {
            file.delete()
        }
    }

    @Test
    fun documentPaneOffersAnExternalOpenAndReportsWhenNoAppCanHandleIt() {
        composeRule.setContent {
            GravityTheme {
                PlayerContent(
                    state = PlayerUiState(
                        loading = false,
                        media = null,
                        documentPath = "/nonexistent/report.pdf"
                    ),
                    platformPlayer = null,
                    onAction = {},
                    onBack = {}
                )
            }
        }

        composeRule.onNodeWithTag("player_document_name").assertIsDisplayed()
        composeRule.onNodeWithTag("player_document_open").performClick()

        composeRule.onNodeWithTag("player_document_error").assertIsDisplayed()
    }

    @Test
    fun protectedDocumentsOfferNoExport() {
        composeRule.setContent {
            GravityTheme {
                PlayerContent(
                    state = PlayerUiState(
                        loading = false,
                        media = protectedDocument(),
                        documentPath = "/nonexistent/report.pdf"
                    ),
                    platformPlayer = null,
                    onAction = {},
                    onBack = {}
                )
            }
        }

        composeRule.onNodeWithTag("player_document_name").assertIsDisplayed()
        composeRule.onNodeWithTag("player_protected").assertIsDisplayed()
        composeRule.onNodeWithTag("player_document_open").assertDoesNotExist()
        composeRule.onNodeWithTag("player_favorite").assertDoesNotExist()
    }

    private fun protectedDocument(): MediaItem = MediaItem(
        key = MediaKey(AccountId(1), ChatId(42), MessageId(7)),
        kind = MediaKind.DOCUMENT,
        fileName = "report.pdf",
        fileId = 9,
        mimeType = "application/pdf",
        canBeSaved = false
    )

    private fun track(id: String, kind: PlaybackTrackKind, language: String, selected: Boolean = false) =
        PlaybackTrack(id = id, kind = kind, language = language, selected = selected)
}
