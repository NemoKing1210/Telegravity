package io.github.telegravity.feature.conversation

import android.view.KeyEvent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.pressKey
import androidx.test.platform.app.InstrumentationRegistry
import io.github.telegravity.core.model.AccountId
import io.github.telegravity.core.model.ChatId
import io.github.telegravity.core.model.ChatKind
import io.github.telegravity.core.model.ChatSummary
import io.github.telegravity.core.model.MediaItem
import io.github.telegravity.core.model.MediaKey
import io.github.telegravity.core.model.MediaKind
import io.github.telegravity.core.model.MessageId
import io.github.telegravity.core.model.MessageSummary
import io.github.telegravity.core.model.PlaybackProgress
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class ConversationScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun mediaTabShowsTheMediaGrid() {
        setContent()

        composeRule.onNodeWithTag("conversation_timeline").assertIsDisplayed()
        composeRule.onNodeWithTag("conversation_tab_media").performClick()

        composeRule.onNodeWithTag("conversation_media_grid").assertIsDisplayed()
        composeRule.onNodeWithTag("media_grid_2_0").assertIsDisplayed()
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun videoWatchStatusUpdatesInPlaceAndKeepsTheTileFocused() {
        val video = mediaMessage(2).media.single()
        val progress = PlaybackProgress(video.key.accountId, video.key.chatId, video.key.messageId, 45_000, 90_000, 1)
        val state = mutableStateOf(
            initialState.copy(tab = ConversationTab.MEDIA, videoProgress = mapOf(video.key to progress))
        )
        val opened = mutableListOf<MediaKey>()
        composeRule.setContent {
            ConversationContent(state.value, {}, {}, { opened += it })
        }
        leaveTouchMode()
        val tile = composeRule.onNodeWithTag("media_grid_2_0")
        tile.assertTextContains("50% watched")
        tile.performSemanticsAction(SemanticsActions.RequestFocus)
        composeRule.runOnIdle {
            state.value = state.value.copy(videoProgress = mapOf(video.key to progress.copy(completed = true)))
        }
        tile.assertIsFocused().assertTextContains("Watched")
        tile.performKeyInput { pressKey(Key.DirectionCenter) }
        composeRule.runOnIdle { assertEquals(listOf(video.key), opened) }
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun dpadFiltersAudioAndOpensItsRow() {
        val opened = mutableListOf<MediaKey>()
        val audio = mediaMessage(3, MediaKind.AUDIO)
        val file = mediaMessage(4, MediaKind.DOCUMENT)
        setContent(
            initial = initialState.copy(tab = ConversationTab.MEDIA, messages = initialState.messages + audio + file),
            onOpenMedia = { opened += it }
        )
        leaveTouchMode()
        val videoFilter = composeRule.onNodeWithTag("conversation_media_filter_video")
        val audioFilter = composeRule.onNodeWithTag("conversation_media_filter_audio")
        videoFilter.performSemanticsAction(SemanticsActions.RequestFocus)
        videoFilter.performKeyInput { pressKey(Key.DirectionRight) }
        audioFilter.assertIsFocused()
        audioFilter.performKeyInput { pressKey(Key.DirectionCenter) }

        composeRule.onNodeWithTag("media_grid_2_0").assertDoesNotExist()
        audioFilter.performKeyInput { pressKey(Key.DirectionDown) }
        val row = composeRule.onNodeWithTag("media_grid_3_0").assertIsFocused()
        row.performKeyInput { pressKey(Key.DirectionUp) }
        audioFilter.assertIsFocused().performKeyInput { pressKey(Key.DirectionDown) }
        row.performKeyInput { pressKey(Key.DirectionCenter) }
        assertEquals(listOf(audio.media.single().key), opened)
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun pagingFromAnEmptyFilesFilterFocusesTheLoadedFile() {
        setContent(
            initial = initialState.copy(tab = ConversationTab.MEDIA, mediaFilter = ConversationMediaFilter.FILES),
            olderMedia = mediaMessage(4, MediaKind.DOCUMENT)
        )
        leaveTouchMode()
        val more = composeRule.onNodeWithTag("conversation_media_load_older")
        more.performSemanticsAction(SemanticsActions.RequestFocus)
        more.performKeyInput { pressKey(Key.DirectionCenter) }

        composeRule.onNodeWithTag("media_grid_4_0").assertIsFocused()
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun dpadOpensOnlyPhotosFromTheGallery() {
        val opened = mutableListOf<MediaKey>()
        val photo = mediaMessage(3, MediaKind.PHOTO)
        setContent(
            initial = initialState.copy(messages = initialState.messages + photo),
            onOpenMedia = { opened += it }
        )
        leaveTouchMode()
        val photosTab = composeRule.onNodeWithTag("conversation_tab_photos")
        photosTab.performSemanticsAction(SemanticsActions.RequestFocus)
        photosTab.performKeyInput { pressKey(Key.DirectionCenter) }

        composeRule.onNodeWithTag("conversation_photo_grid").assertIsDisplayed()
        composeRule.onNodeWithTag("media_grid_2_0").assertDoesNotExist()
        photosTab.performKeyInput { pressKey(Key.DirectionDown) }
        val tile = composeRule.onNodeWithTag("media_grid_3_0")
        tile.assertIsFocused()
        tile.performKeyInput { pressKey(Key.DirectionCenter) }

        assertEquals(listOf(photo.media.single().key), opened)
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun pagingFromAnEmptyGalleryMovesFocusToTheFirstPhoto() {
        setContent(
            initial = initialState.copy(tab = ConversationTab.PHOTOS),
            olderMedia = mediaMessage(3, MediaKind.PHOTO)
        )
        leaveTouchMode()
        val more = composeRule.onNodeWithTag("conversation_media_load_older")
        more.performSemanticsAction(SemanticsActions.RequestFocus)
        more.performKeyInput { pressKey(Key.DirectionCenter) }

        composeRule.onNodeWithTag("media_grid_3_0").assertIsFocused()
    }

    @Test
    fun selectingAMessageOpensDetailsAndClosingReturnsToTheTimeline() {
        setContent()

        composeRule.onNodeWithTag("message_details_1").performClick()

        composeRule.onNodeWithTag("conversation_details").assertIsDisplayed()
        composeRule.onNodeWithTag("conversation_details_text").assertIsDisplayed()
        composeRule.onNodeWithTag("conversation_details_close").performClick()

        composeRule.onNodeWithTag("conversation_timeline").assertIsDisplayed()
    }

    @Test
    fun backFromSearchDetailsRestoresTheResultThenTheSearchLauncher() {
        setContent(
            initialState.copy(
                searchActive = true,
                searchQuery = "clip",
                searchResults = listOf(textMessage(3))
            )
        )

        composeRule.onNodeWithTag("conversation_search_input").assertIsDisplayed()
        composeRule.onNodeWithTag("search_result_3").assertIsDisplayed()

        leaveTouchMode()
        composeRule.onNodeWithTag("search_result_3").performSemanticsAction(SemanticsActions.RequestFocus)
        composeRule.onNodeWithTag("search_result_3").performClick()
        composeRule.onNodeWithTag("conversation_details").assertIsDisplayed()

        composeRule.onNodeWithTag("conversation_details_close").performClick()
        composeRule.onNodeWithTag("conversation_search_results").assertIsDisplayed()
        composeRule.onNodeWithTag("search_result_3").assertIsFocused()

        composeRule.onNodeWithTag("conversation_back").performClick()
        composeRule.onNodeWithTag("conversation_search_toggle").assertIsFocused()
    }

    @Test
    fun searchToggleOpensAndClosesTheSearchPanel() {
        setContent()

        composeRule.onNodeWithTag("conversation_search_toggle").performClick()
        composeRule.onNodeWithTag("conversation_search_hint").assertIsDisplayed()

        composeRule.onNodeWithTag("conversation_search_toggle").performClick()
        composeRule.onNodeWithTag("conversation_timeline").assertIsDisplayed()
    }

    @Test
    fun searchMediaFilterTogglesTheMediaOnlyState() {
        setContent()

        composeRule.onNodeWithTag("conversation_search_toggle").performClick()
        val filter = composeRule.onNodeWithTag("conversation_search_media_filter")
        filter.assertIsOff().performClick()
        filter.assertIsOn()
    }

    @Test
    fun openingSearchFocusesTheQueryFieldSoARemoteCanTypeImmediately() {
        setContent()

        composeRule.onNodeWithTag("conversation_search_toggle").performClick()

        composeRule.onNodeWithTag("conversation_search_input").assertIsFocused()
    }

    /** Opening details must hand focus to a real control, never drop it on the floor. */
    @OptIn(ExperimentalTestApi::class)
    @Test
    fun detailsOpenOnAControl() {
        setContent()
        leaveTouchMode()

        composeRule.onNodeWithTag("message_details_1").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("conversation_details_close").assertIsFocused()
    }

    /** The visible Back control must do exactly what the remote's Back does. */
    @Test
    fun theBackControlClosesDetailsInsteadOfLeavingTheConversation() {
        var backs = 0
        setContent(onBack = { backs++ })

        composeRule.onNodeWithTag("message_details_1").performClick()
        composeRule.onNodeWithTag("conversation_back").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("conversation_timeline").assertIsDisplayed()
        assertEquals(0, backs)
    }

    /** Text that fits is decoration; it must not stand between the header and the media action. */
    @OptIn(ExperimentalTestApi::class)
    @Test
    fun downFromTheDetailsHeaderReachesTheMediaActionWhenTheTextFits() {
        setContent(
            initialState.copy(
                messages = listOf(textMessage(1), mediaMessage(2).copy(text = "Short caption"))
            )
        )
        leaveTouchMode()

        composeRule.onNodeWithTag("message_details_2").performClick()
        composeRule.onNodeWithTag("conversation_details_close")
            .performSemanticsAction(SemanticsActions.RequestFocus)
        composeRule.onNodeWithTag("conversation_details_close")
            .performKeyInput { pressKey(Key.DirectionDown) }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("conversation_details_media_0").assertIsFocused()
    }

    /** Long text scrolls with the remote and still lets focus leave at the top. */
    @OptIn(ExperimentalTestApi::class)
    @Test
    fun upFromTheTopOfLongDetailsTextReturnsToTheControls() {
        setContent(
            initialState.copy(
                messages = listOf(
                    textMessage(1).copy(text = (1..200).joinToString(" ") { "line $it" })
                )
            )
        )
        leaveTouchMode()
        composeRule.onNodeWithTag("message_details_1").performClick()
        composeRule.onNodeWithTag("conversation_details_close")
            .performSemanticsAction(SemanticsActions.RequestFocus)
        composeRule.onNodeWithTag("conversation_details_close")
            .performKeyInput { pressKey(Key.DirectionDown) }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("conversation_details_text").assertIsFocused()

        composeRule.onNodeWithTag("conversation_details_text")
            .performKeyInput { pressKey(Key.DirectionUp) }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("conversation_details_close").assertIsFocused()
    }

    /** Coming back from details puts focus on the row the user left, not on the newest one. */
    @OptIn(ExperimentalTestApi::class)
    @Test
    fun returningFromDetailsRestoresTheMessageRow() {
        setContent()
        leaveTouchMode()
        composeRule.onNodeWithTag("message_details_2")
            .performSemanticsAction(SemanticsActions.RequestFocus)
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("message_details_2").performClick()
        composeRule.onNodeWithTag("conversation_details_close").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("message_details_2").assertIsFocused()
    }

    /**
     * A phone emulator starts in touch mode, where Compose does not focus nodes. A real key
     * event takes the window out of touch mode, which is the state a TV is always in.
     */
    private fun leaveTouchMode() {
        InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(KeyEvent.KEYCODE_DPAD_DOWN)
        composeRule.waitForIdle()
    }

    private fun setContent(
        initial: ConversationUiState = initialState,
        onOpenMedia: (MediaKey) -> Unit = {},
        olderMedia: MessageSummary? = null,
        onBack: () -> Unit = {}
    ) {
        composeRule.setContent {
            var state by remember { mutableStateOf(initial) }
            ConversationContent(
                state = state,
                onAction = { action ->
                    state = if (action == ConversationAction.LoadOlder && olderMedia != null) {
                        state.copy(messages = state.messages + olderMedia)
                    } else {
                        reduce(state, action)
                    }
                },
                onBack = onBack,
                onOpenMedia = onOpenMedia
            )
        }
    }

    private fun reduce(state: ConversationUiState, action: ConversationAction): ConversationUiState = when (action) {
        is ConversationAction.SelectTab -> state.copy(
            tab = action.tab,
            selectedMessageId = null
        )
        is ConversationAction.SelectMediaFilter -> state.copy(mediaFilter = action.filter)
        is ConversationAction.SelectMessage -> state.copy(selectedMessageId = action.messageId)
        ConversationAction.CloseDetails -> state.copy(selectedMessageId = null)
        ConversationAction.OpenSearch -> state.copy(searchActive = true, selectedMessageId = null)
        ConversationAction.CloseSearch -> state.copy(
            searchActive = false,
            searchQuery = "",
            searchResults = emptyList(),
            selectedMessageId = null
        )
        is ConversationAction.SearchQueryChanged -> state.copy(
            searchQuery = action.query,
            searchResults = if (action.query.trim().length >= 2) listOf(textMessage(3)) else emptyList(),
            searching = false
        )
        ConversationAction.ToggleSearchMediaOnly -> state.copy(searchMediaOnly = !state.searchMediaOnly)
        else -> state
    }

    private companion object {
        val initialState = ConversationUiState(
            chatId = ChatId(42),
            chat = ChatSummary(id = ChatId(42), title = "Channel", kind = ChatKind.CHANNEL),
            messages = listOf(textMessage(1), mediaMessage(2)),
            loading = false
        )

        fun textMessage(id: Long) = MessageSummary(
            id = MessageId(id),
            chatId = ChatId(42),
            dateEpochMs = 1_700_000_000_000 + id,
            senderName = "Author",
            text = "Message $id"
        )

        fun mediaMessage(id: Long, kind: MediaKind = MediaKind.VIDEO) = MessageSummary(
            id = MessageId(id),
            chatId = ChatId(42),
            dateEpochMs = 1_700_000_000_000 + id,
            media = listOf(
                MediaItem(
                    key = MediaKey(AccountId(7), ChatId(42), MessageId(id)),
                    kind = kind,
                    fileName = "clip $id.mp4",
                    fileId = 100 + id.toInt(),
                    durationMs = 90_000
                )
            )
        )
    }
}
