package io.github.telegravity.feature.home

import io.github.telegravity.core.domain.ChatRepository
import io.github.telegravity.core.domain.MessageRepository
import io.github.telegravity.core.domain.Outcome
import io.github.telegravity.core.domain.PlaybackProgressRepository
import io.github.telegravity.core.model.AccountId
import io.github.telegravity.core.model.AppError
import io.github.telegravity.core.model.ChatFilter
import io.github.telegravity.core.model.ChatId
import io.github.telegravity.core.model.ChatKind
import io.github.telegravity.core.model.ChatSummary
import io.github.telegravity.core.model.MediaItem
import io.github.telegravity.core.model.MediaKey
import io.github.telegravity.core.model.MediaKind
import io.github.telegravity.core.model.MessageId
import io.github.telegravity.core.model.MessageSummary
import io.github.telegravity.core.model.PlaybackProgress
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestWatcher
import org.junit.runner.Description

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

    @get:Rule
    val dispatcherRule = MainDispatcherRule()

    private val chats = FakeChatRepository()
    private val progress = FakeProgressRepository()
    private val messages = FakeHomeMessages()

    @Test
    fun mapsRecentProgressToChatTitles() = runTest {
        chats.chats.value = listOf(chat(5, "Documentaries"))
        progress.recent = listOf(progress(chatId = 5, messageId = 9, position = 50_000))
        val viewModel = HomeViewModel(chats, progress, messages)
        collect(viewModel)
        advanceUntilIdle()

        val state = viewModel.state.value
        assertEquals(1, state.continueWatching.size)
        assertEquals("Documentaries", state.continueWatching.first().title)
        assertFalse(state.loading)
        assertEquals(1, chats.refreshCalls)
    }

    @Test
    fun showsMainChannelsAndOnlyUnfinishedPlaybackOnHome() = runTest {
        chats.chats.value = listOf(
            chat(5, "Documentaries"),
            chat(6, "Group").copy(kind = ChatKind.GROUP),
            chat(7, "Archive").copy(isArchived = true)
        )
        progress.recent = listOf(
            progress(chatId = 5, messageId = 9, position = 50_000),
            progress(chatId = 5, messageId = 10, position = 95_000),
            progress(chatId = 5, messageId = 11, position = 0)
        )
        val viewModel = HomeViewModel(chats, progress, messages)
        collect(viewModel)
        advanceUntilIdle()

        assertEquals(listOf(ChatId(5)), viewModel.state.value.channels.map { it.id })
        assertEquals(listOf(9L), viewModel.state.value.continueWatching.map { it.messageId })
    }

    @Test
    fun recentMediaExcludesResumeDuplicatesProtectedMediaAndUnlistedChats() = runTest {
        chats.chats.value = listOf(chat(5, "Documentaries"))
        progress.recent = listOf(progress(chatId = 5, messageId = 9, position = 50_000))
        messages.recent.value = listOf(media(5, 9), media(5, 10), media(5, 11).copy(canBeSaved = false), media(6, 12))
        val viewModel = HomeViewModel(chats, progress, messages)
        collect(viewModel)
        advanceUntilIdle()

        assertEquals(listOf(RecentHomeMedia(media(5, 10), "Documentaries")), viewModel.state.value.recentMedia)
    }

    @Test
    fun hidesProgressForChatsThatAreNotLoaded() = runTest {
        chats.chats.value = listOf(chat(5, "Documentaries"))
        progress.recent = listOf(
            progress(chatId = 5, messageId = 9, position = 50_000),
            progress(chatId = 6, messageId = 10, position = 10_000)
        )
        val viewModel = HomeViewModel(chats, progress, messages)
        collect(viewModel)
        advanceUntilIdle()

        assertEquals(1, viewModel.state.value.continueWatching.size)
        assertEquals(9L, viewModel.state.value.continueWatching.first().messageId)
    }

    @Test
    fun mapsPositionDurationAndPercentForTheCard() = runTest {
        chats.chats.value = listOf(chat(5, "Documentaries"))
        progress.recent = listOf(progress(chatId = 5, messageId = 9, position = 42_500))
        val viewModel = HomeViewModel(chats, progress, messages)
        collect(viewModel)
        advanceUntilIdle()

        val item = viewModel.state.value.continueWatching.single()
        assertEquals(42_500L, item.positionMs)
        assertEquals(100_000L, item.durationMs)
        assertEquals(43, item.percentWatched)
    }

    @Test
    fun cachedProgressSurvivesARefreshFailure() = runTest {
        chats.chats.value = listOf(chat(5, "Documentaries"))
        progress.recent = listOf(progress(chatId = 5, messageId = 9, position = 50_000))
        chats.refreshResult = Outcome.Failure(AppError.Network("offline"))
        val viewModel = HomeViewModel(chats, progress, messages)
        collect(viewModel)
        advanceUntilIdle()

        val state = viewModel.state.value
        assertTrue(state.hasContent)
        assertEquals(null, state.blockingError)
        assertTrue(state.error is AppError.Network)
    }

    @Test
    fun aRefreshFailureWithNoCachedContentBlocksTheScreen() = runTest {
        chats.refreshResult = Outcome.Failure(AppError.Network("offline"))
        val viewModel = HomeViewModel(chats, progress, messages)
        collect(viewModel)
        advanceUntilIdle()

        assertFalse(viewModel.state.value.hasContent)
        assertTrue(viewModel.state.value.blockingError is AppError.Network)
    }

    @Test
    fun refreshFailureIsReportedAndLoadingStops() = runTest {
        chats.refreshResult = Outcome.Failure(AppError.Network("offline"))
        val viewModel = HomeViewModel(chats, progress, messages)
        collect(viewModel)
        advanceUntilIdle()

        assertTrue(viewModel.state.value.error is AppError.Network)
        assertFalse(viewModel.state.value.loading)
    }

    @Test
    fun dismissErrorClearsIt() = runTest {
        chats.refreshResult = Outcome.Failure(AppError.Network("offline"))
        val viewModel = HomeViewModel(chats, progress, messages)
        collect(viewModel)
        advanceUntilIdle()

        viewModel.onAction(HomeAction.DismissError)
        advanceUntilIdle()

        assertEquals(null, viewModel.state.value.error)
    }

    private fun TestScope.collect(viewModel: HomeViewModel) {
        backgroundScope.launch { viewModel.state.collect {} }
    }

    private fun chat(id: Long, title: String) = ChatSummary(
        id = ChatId(id),
        title = title,
        kind = ChatKind.CHANNEL
    )

    private fun progress(chatId: Long, messageId: Long, position: Long) = PlaybackProgress(
        accountId = AccountId(1),
        chatId = ChatId(chatId),
        messageId = MessageId(messageId),
        positionMs = position,
        durationMs = 100_000,
        updatedAtEpochMs = 0
    )

    private fun media(chatId: Long, messageId: Long) = MediaItem(
        key = MediaKey(AccountId(1), ChatId(chatId), MessageId(messageId)),
        kind = MediaKind.VIDEO,
        fileName = "clip.mp4"
    )
}

@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherRule(
    private val dispatcher: TestDispatcher = StandardTestDispatcher()
) : TestWatcher() {
    override fun starting(description: Description) {
        Dispatchers.setMain(dispatcher)
    }

    override fun finished(description: Description) {
        Dispatchers.resetMain()
    }
}

private class FakeChatRepository : ChatRepository {
    val chats = MutableStateFlow<List<ChatSummary>>(emptyList())
    var refreshResult: Outcome<Unit> = Outcome.Success(Unit)
    var refreshCalls = 0

    override fun observeChats(filter: ChatFilter): Flow<List<ChatSummary>> = chats

    override fun observeChat(id: ChatId): Flow<ChatSummary?> = chats.map { list ->
        list.firstOrNull { it.id == id }
    }

    override suspend fun refresh(filter: ChatFilter): Outcome<Unit> {
        refreshCalls++
        return refreshResult
    }

    override suspend fun loadMore(filter: ChatFilter): Outcome<Boolean> = Outcome.Success(false)
}

private class FakeProgressRepository : PlaybackProgressRepository {
    var recent: List<PlaybackProgress> = emptyList()

    override fun observe(key: MediaKey): Flow<PlaybackProgress?> = flowOf(null)
    override fun observeForChat(chatId: ChatId): Flow<List<PlaybackProgress>> =
        flowOf(recent.filter { it.chatId == chatId })
    override fun observeRecent(limit: Int): Flow<List<PlaybackProgress>> = flowOf(recent)
    override suspend fun save(progress: PlaybackProgress) = Unit
    override suspend fun clear(accountId: AccountId) = Unit
}

private class FakeHomeMessages : MessageRepository {
    val recent = MutableStateFlow<List<MediaItem>>(emptyList())

    override fun observeRecentCachedMedia(chatIds: Set<ChatId>, limit: Int): Flow<List<MediaItem>> = recent
    override fun observeMessages(chatId: ChatId): Flow<List<MessageSummary>> = error("Unused")
    override fun observeMedia(chatId: ChatId): Flow<List<MediaItem>> = error("Unused")
    override suspend fun refresh(chatId: ChatId): Outcome<Unit> = error("Unused")
    override suspend fun loadOlder(chatId: ChatId): Outcome<Boolean> = error("Unused")
    override suspend fun markRead(chatId: ChatId, messageIds: List<MessageId>): Outcome<Unit> = error("Unused")
    override suspend fun search(chatId: ChatId, query: String, mediaOnly: Boolean): Outcome<List<MessageSummary>> =
        error("Unused")
}
