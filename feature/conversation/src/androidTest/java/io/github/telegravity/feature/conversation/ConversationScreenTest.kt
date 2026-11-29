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
        composeRule.onNodeWithTag("conversation_search_media_filter").assertIsDisplayed()
        composeRule.onNodeWithTag("conversation_search_media_filter").performClick()

        composeRule.onNodeWithTag("conversation_search_media_filter").assertIsDisplayed()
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

    private fun setContent(initial: ConversationUiState = initialState, onBack: () -> Unit = {}) {
        composeRule.setContent {
            var state by remember { mutableStateOf(initial) }
            ConversationContent(
                state = state,
                onAction = { action -> state = reduce(state, action) },
                onBack = onBack,
                onOpenMedia = {}
            )
        }
    }

    private fun reduce(state: ConversationUiState, action: ConversationAction): ConversationUiState = when (action) {
        is ConversationAction.SelectTab -> state.copy(
            tab = action.tab,
            selectedMessageId = null
        )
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

        fun mediaMessage(id: Long) = MessageSummary(
            id = MessageId(id),
            chatId = ChatId(42),
            dateEpochMs = 1_700_000_000_000 + id,
            media = listOf(
                MediaItem(
                    key = MediaKey(AccountId(7), ChatId(42), MessageId(id)),
                    kind = MediaKind.VIDEO,
                    fileName = "clip $id.mp4",
                    fileId = 100 + id.toInt(),
                    durationMs = 90_000
                )
            )
        )
    }
}
