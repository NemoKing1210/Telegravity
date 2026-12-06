package io.github.telegravity.feature.chats

import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import io.github.telegravity.core.designsystem.theme.GravityTheme
import io.github.telegravity.core.model.ChatFilter
import io.github.telegravity.core.model.ChatFolder
import io.github.telegravity.core.model.ChatFolders
import io.github.telegravity.core.model.ChatId
import io.github.telegravity.core.model.ChatKind
import io.github.telegravity.core.model.ChatSummary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalTestApi::class)
class ChatFoldersScreenTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun chatCardsLeaveRoomForLongTitlesAndSeparateAdjacentTargets() {
        val first = ChatSummary(ChatId(5), "Documentaries and archival recordings", ChatKind.CHANNEL, unreadCount = 2)
        val second = ChatSummary(ChatId(6), "News", ChatKind.GROUP)
        composeRule.setContent {
            GravityTheme {
                ChatsContent(
                    state = ChatsUiState(loading = false, chats = listOf(first, second)),
                    onAction = {},
                    onOpenChat = {},
                    modifier = Modifier.width(400.dp)
                )
            }
        }

        val titleLayout = mutableListOf<TextLayoutResult>()
        composeRule.onNodeWithText(first.title, useUnmergedTree = true)
            .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(titleLayout) }
        assertEquals(2, titleLayout.single().lineCount)
        assertTrue(!titleLayout.single().hasVisualOverflow)

        val firstCard = composeRule.onNodeWithTag("chat_5").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val secondCard = composeRule.onNodeWithTag("chat_6").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        assertTrue(secondCard.top > firstCard.bottom)
    }

    @Test
    fun dpadSelectsAFolderAndMovesDownToItsChannel() {
        val mainChat = ChatSummary(ChatId(5), "Outside this folder", ChatKind.GROUP)
        val channel = ChatSummary(ChatId(6), "Documentaries", ChatKind.CHANNEL)
        var state by mutableStateOf(
            ChatsUiState(
                loading = false,
                chats = listOf(mainChat),
                folders = ChatFolders(listOf(ChatFolder(1, "Watch")))
            )
        )
        val opened = mutableListOf<ChatId>()
        composeRule.setContent {
            GravityTheme {
                ChatsContent(
                    state = state,
                    onAction = { action ->
                        if (action is ChatsAction.SelectFolder) {
                            state = state.copy(folderId = action.id, chats = listOf(channel))
                        }
                    },
                    onOpenChat = { opened += it }
                )
            }
        }
        sendRemote(KeyEvent.KEYCODE_DPAD_DOWN)
        val main = composeRule.onNodeWithTag("chats_folder_main")
        val folder = composeRule.onNodeWithTag("chats_folder_1")
        main.assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)).assertIsSelected()
        main.performSemanticsAction(SemanticsActions.RequestFocus)
        main.performKeyInput { pressKey(Key.DirectionRight) }
        folder.assertIsFocused().assertIsNotSelected()
        main.assertIsSelected()
        folder.performKeyInput { pressKey(Key.DirectionCenter) }
        folder.assertIsSelected()
        composeRule.onNodeWithTag("chat_5").assertDoesNotExist()
        val row = composeRule.onNodeWithTag("chat_6").assertIsDisplayed()
        folder.performKeyInput { pressKey(Key.DirectionDown) }
        val filter = composeRule.onNode(isFocused())
        val filterTag = filter.fetchSemanticsNode().config.getOrNull(SemanticsProperties.TestTag)
        assertTrue("Expected a chat filter, found $filterTag", filterTag?.startsWith("chats_filter_") == true)
        filter.performKeyInput { pressKey(Key.DirectionDown) }
        row.assertIsFocused()
        row.performKeyInput { pressKey(Key.DirectionCenter) }
        assertEquals(listOf(channel.id), opened)
        row.performKeyInput { pressKey(Key.DirectionDown) }
        composeRule.onNodeWithTag("chats_load_more").assertIsFocused()
    }

    @Test
    fun filteredEmptyFolderResetsInPlaceAndReturnsFocusToTheFolder() {
        val channel = ChatSummary(ChatId(6), "Documentaries", ChatKind.CHANNEL)
        var state by mutableStateOf(
            ChatsUiState(
                loading = false,
                filter = ChatFilter.CHANNELS,
                unreadOnly = true,
                folderId = 1,
                folders = ChatFolders(listOf(ChatFolder(1, "Watch")))
            )
        )
        composeRule.setContent {
            GravityTheme {
                ChatsContent(
                    state = state,
                    onAction = {
                        if (it == ChatsAction.ResetFilters) {
                            state = state.copy(filter = ChatFilter.ALL, unreadOnly = false, chats = listOf(channel))
                        }
                    },
                    onOpenChat = {}
                )
            }
        }
        sendRemote(KeyEvent.KEYCODE_DPAD_DOWN)

        val channels = composeRule.onNodeWithTag("chats_filter_channels")
        channels.performSemanticsAction(SemanticsActions.RequestFocus)
        channels.assertIsFocused().performKeyInput { pressKey(Key.DirectionDown) }
        val reset = composeRule.onNodeWithTag("chats_reset_filters").assertIsDisplayed()
        reset.assertIsFocused().performKeyInput { pressKey(Key.DirectionCenter) }
        reset.assertDoesNotExist()
        composeRule.onNodeWithTag("chats_folder_1").assertIsSelected().assertIsFocused()
        composeRule.onNodeWithTag("chat_6").assertIsDisplayed()
    }

    @Test
    fun dpadCanScrollToFoldersBeyondTheVisibleStrip() {
        val folders = (1L..15L).map { ChatFolder(it, "Documentaries ${it.toString().padStart(2, '0')}") }
        composeRule.setContent {
            GravityTheme {
                ChatsContent(
                    ChatsUiState(loading = false, folders = ChatFolders(folders)),
                    onAction = {},
                    onOpenChat = {}
                )
            }
        }
        sendRemote(KeyEvent.KEYCODE_DPAD_DOWN)
        composeRule.onNodeWithTag("chats_folder_main").performSemanticsAction(SemanticsActions.RequestFocus)
        repeat(folders.size) { index ->
            val name = if (index == 0) "main" else index.toString()
            composeRule.onNodeWithTag("chats_folder_$name").assertIsFocused().performKeyInput {
                pressKey(Key.DirectionRight)
            }
        }

        composeRule.onNodeWithTag("chats_folder_15").assertIsFocused().assertIsDisplayed()
    }

    @Test
    fun backDispatcherClosesSearchAndReturnsFocusToTheLauncher() {
        composeRule.setContent {
            GravityTheme {
                ChatsContent(ChatsUiState(loading = false), onAction = {}, onOpenChat = {})
            }
        }
        sendRemote(KeyEvent.KEYCODE_DPAD_DOWN)
        val launcher = composeRule.onNodeWithTag("chats_search_toggle")
        launcher.performSemanticsAction(SemanticsActions.RequestFocus)
        launcher.performKeyInput { pressKey(Key.DirectionCenter) }
        composeRule.onNodeWithTag("chats_search_input").assertIsFocused()
        composeRule.runOnIdle { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
        composeRule.onNodeWithTag("chats_search_input").assertDoesNotExist()
        launcher.assertIsFocused()
    }

    @Test
    fun removingTheFocusedChatAndItsNeighborReturnsFocusToTheFilter() {
        val first = ChatSummary(ChatId(5), "Documentaries", ChatKind.CHANNEL)
        val second = first.copy(id = ChatId(6), title = "News")
        val state = mutableStateOf(ChatsUiState(loading = false, chats = listOf(first, second)))
        composeRule.setContent {
            GravityTheme { ChatsContent(state.value, onAction = {}, onOpenChat = {}) }
        }
        sendRemote(KeyEvent.KEYCODE_DPAD_DOWN)
        val firstRow = composeRule.onNodeWithTag("chat_5")
        firstRow.performSemanticsAction(SemanticsActions.RequestFocus)
        firstRow.assertIsFocused()

        composeRule.runOnIdle { state.value = state.value.copy(chats = listOf(second)) }
        composeRule.onNodeWithTag("chat_6").assertIsFocused()

        composeRule.runOnIdle { state.value = state.value.copy(chats = emptyList()) }
        composeRule.onNodeWithTag("chats_filter_all").assertIsFocused()
    }

    private fun sendRemote(code: Int) {
        InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(code)
        composeRule.waitForIdle()
    }
}
