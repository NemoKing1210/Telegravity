package io.github.telegravity.feature.home

import android.view.KeyEvent
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import io.github.telegravity.core.designsystem.theme.GravityTheme
import io.github.telegravity.core.model.AccountId
import io.github.telegravity.core.model.ChatId
import io.github.telegravity.core.model.ChatKind
import io.github.telegravity.core.model.ChatSummary
import io.github.telegravity.core.model.MediaItem
import io.github.telegravity.core.model.MediaKey
import io.github.telegravity.core.model.MediaKind
import io.github.telegravity.core.model.MessageId
import io.github.telegravity.core.model.PlaybackProgress
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalTestApi::class)
class HomeScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun pageTitleIsExposedAsAHeading() {
        composeRule.setContent {
            GravityTheme {
                HomeContent(HomeUiState(loading = false), {}, { _, _ -> }, {})
            }
        }

        composeRule.onNodeWithTag("home_title").assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
    }

    @Test
    fun emptyHomeOffersBrowseChatsAsItsPrimaryRemoteAction() {
        var opened = false
        composeRule.setContent {
            GravityTheme {
                HomeContent(HomeUiState(loading = false), {}, { _, _ -> }, { opened = true })
            }
        }

        InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(KeyEvent.KEYCODE_DPAD_DOWN)
        val browse = composeRule.onNodeWithTag("home_browse_chats_primary")
        browse.assertIsFocused()
        browse.performKeyInput { pressKey(Key.DirectionCenter) }

        composeRule.runOnIdle { assertEquals(true, opened) }
        composeRule.onNodeWithTag("home_continue_title").assertDoesNotExist()
        composeRule.onNodeWithTag("home_recent_title").assertDoesNotExist()
        composeRule.onNodeWithTag("home_channels_title").assertDoesNotExist()
    }

    @Test
    fun channelCardOpensTheChatWithTheDpad() {
        val channel = ChatSummary(ChatId(5), "Documentaries", ChatKind.CHANNEL, unreadCount = 2)
        val opened = mutableListOf<ChatId>()
        composeRule.setContent {
            GravityTheme {
                HomeContent(
                    state = HomeUiState(loading = false, channels = listOf(channel)),
                    onAction = {},
                    onOpenMedia = { _, _ -> },
                    onBrowseChats = {},
                    onOpenChannel = { opened += it }
                )
            }
        }
        InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(KeyEvent.KEYCODE_DPAD_DOWN)
        composeRule.onNodeWithTag("home_channels_title").assertIsDisplayed()
        val card = composeRule.onNodeWithTag("home_channel_5")
        card.performSemanticsAction(SemanticsActions.RequestFocus)
        card.assertIsFocused()
        card.performKeyInput { pressKey(Key.DirectionCenter) }

        assertEquals(listOf(channel.id), opened)
    }

    @Test
    fun newestMediaIsTheWideFirstActionAndOpensWithTheDpad() {
        val account = AccountId(1)
        val chatId = ChatId(5)
        val newest = MediaItem(MediaKey(account, chatId, MessageId(3)), MediaKind.VIDEO, "New clip")
        val earlier = newest.copy(key = newest.key.copy(messageId = MessageId(2)), fileName = "Earlier clip")
        val opened = mutableListOf<Pair<Long, Long>>()
        composeRule.setContent {
            GravityTheme {
                HomeContent(
                    state = HomeUiState(
                        loading = false,
                        recentMedia = listOf(RecentHomeMedia(newest, "Channel"), RecentHomeMedia(earlier, "Channel"))
                    ),
                    onAction = {},
                    onOpenMedia = { chat, message -> opened += chat to message },
                    onBrowseChats = {},
                    modifier = Modifier.width(540.dp)
                )
            }
        }
        InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(KeyEvent.KEYCODE_DPAD_DOWN)

        val newestTile = composeRule.onNodeWithTag("home_recent_3")
        val earlierTile = composeRule.onNodeWithTag("home_recent_2")
        val newestWidth = newestTile.fetchSemanticsNode().boundsInRoot.width
        val earlierWidth = earlierTile.fetchSemanticsNode().boundsInRoot.width
        assertTrue(newestWidth > earlierWidth)
        newestTile.performSemanticsAction(SemanticsActions.RequestFocus)
        newestTile.assertIsFocused()
        newestTile.performKeyInput { pressKey(Key.DirectionCenter) }
        composeRule.runOnIdle { assertEquals(listOf(5L to 3L), opened) }
    }

    @Test
    fun shelvesAppearInOrderAndFocusFollowsMediaMovingToContinueWatching() {
        val chat = ChatSummary(ChatId(5), "Documentaries", ChatKind.CHANNEL)
        val account = AccountId(1)
        val resume = ContinueWatchingItem(
            chatId = 5,
            messageId = 1,
            title = "Resume",
            progress = PlaybackProgress(account, chat.id, MessageId(1), 2_000, 10_000, 0)
        )
        val item = MediaItem(MediaKey(account, chat.id, MessageId(2)), MediaKind.VIDEO, "Recent clip")
        val state = mutableStateOf(
            HomeUiState(
                loading = false,
                continueWatching = listOf(resume),
                recentMedia = listOf(RecentHomeMedia(item, chat.title)),
                channels = listOf(chat)
            )
        )
        composeRule.setContent {
            GravityTheme { HomeContent(state.value, {}, { _, _ -> }, {}, Modifier.width(540.dp)) }
        }
        InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(KeyEvent.KEYCODE_DPAD_DOWN)
        val resumeHeading = composeRule.onNodeWithTag("home_continue_title").fetchSemanticsNode().boundsInRoot
        val recentHeading = composeRule.onNodeWithTag("home_recent_title").fetchSemanticsNode().boundsInRoot
        val channelHeading = composeRule.onNodeWithTag("home_channels_title").fetchSemanticsNode().boundsInRoot
        assertTrue(resumeHeading.top < recentHeading.top)
        assertTrue(recentHeading.top < channelHeading.top)

        val recent = composeRule.onNodeWithTag("home_recent_2")
        recent.performSemanticsAction(SemanticsActions.RequestFocus)
        recent.assertIsFocused()
        composeRule.runOnIdle {
            val progress = resume.progress.copy(messageId = MessageId(2))
            state.value = state.value.copy(
                continueWatching = listOf(
                    resume,
                    resume.copy(messageId = 2, title = item.fileName, progress = progress)
                ),
                recentMedia = emptyList()
            )
        }

        composeRule.onNodeWithTag("home_recent_title").assertDoesNotExist()
        composeRule.onNodeWithTag("home_item_2").assertIsFocused()
    }

    @Test
    fun removingTheFocusedChannelRecoversFocusOnTheRemainingCard() {
        val channel = ChatSummary(ChatId(5), "Documentaries", ChatKind.CHANNEL)
        val next = channel.copy(id = ChatId(6), title = "News")
        val last = channel.copy(id = ChatId(7), title = "Music")
        val channels = mutableStateOf(listOf(channel, next, last))
        composeRule.setContent {
            GravityTheme {
                HomeContent(
                    state = HomeUiState(loading = false, channels = channels.value),
                    onAction = {},
                    onOpenMedia = { _, _ -> },
                    onBrowseChats = {}
                )
            }
        }
        InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(KeyEvent.KEYCODE_DPAD_DOWN)
        val middle = composeRule.onNodeWithTag("home_channel_6")
        middle.performSemanticsAction(SemanticsActions.RequestFocus)
        middle.assertIsFocused()

        composeRule.runOnIdle { channels.value = listOf(channel, last) }

        composeRule.onNodeWithTag("home_channel_7").assertIsFocused()
    }
}
