package io.github.telegravity.feature.player

import android.graphics.Bitmap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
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
import org.junit.Rule
import org.junit.Test

class PlayerTracksPanelTest {

    @get:Rule
    val composeRule = createComposeRule()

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
                        state = PlayerUiState(loading = false, photoPath = file.absolutePath),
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
