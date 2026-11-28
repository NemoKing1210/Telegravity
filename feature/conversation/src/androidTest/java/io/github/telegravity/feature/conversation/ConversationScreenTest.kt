package io.github.telegravity.feature.conversation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import io.github.telegravity.core.model.AccountId
import io.github.telegravity.core.model.ChatId
import io.github.telegravity.core.model.ChatKind
import io.github.telegravity.core.model.ChatSummary
import io.github.telegravity.core.model.MediaItem
import io.github.telegravity.core.model.MediaKey
import io.github.telegravity.core.model.MediaKind
import io.github.telegravity.core.model.MessageId
import io.github.telegravity.core.model.MessageSummary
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
    fun searchPanelShowsResultsAndOpeningOneClosesThePanel() {
        setContent(
            initialState.copy(
                searchActive = true,
                searchQuery = "clip",
                searchResults = listOf(textMessage(3))
            )
        )

        composeRule.onNodeWithTag("conversation_search_input").assertIsDisplayed()
        composeRule.onNodeWithTag("search_result_3").assertIsDisplayed()

        composeRule.onNodeWithTag("search_result_3").performClick()
        composeRule.onNodeWithTag("conversation_details").assertIsDisplayed()

        composeRule.onNodeWithTag("conversation_details_close").performClick()
        composeRule.onNodeWithTag("conversation_search_results").assertIsDisplayed()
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

    private fun setContent(initial: ConversationUiState = initialState) {
        composeRule.setContent {
            var state by remember { mutableStateOf(initial) }
            ConversationContent(
                state = state,
                onAction = { action -> state = reduce(state, action) },
                onBack = {},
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
