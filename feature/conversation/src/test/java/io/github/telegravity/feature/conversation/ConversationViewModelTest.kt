package io.github.telegravity.feature.conversation

import androidx.lifecycle.SavedStateHandle
import io.github.telegravity.core.domain.ChatRepository
import io.github.telegravity.core.domain.MessageRepository
import io.github.telegravity.core.domain.Outcome
import io.github.telegravity.core.domain.PlaybackProgressRepository
import io.github.telegravity.core.model.AccountId
import io.github.telegravity.core.model.AppError
import io.github.telegravity.core.model.ChatId
import io.github.telegravity.core.model.ChatSummary
import io.github.telegravity.core.model.MediaItem
import io.github.telegravity.core.model.MediaKey
import io.github.telegravity.core.model.MediaKind
import io.github.telegravity.core.model.MessageId
import io.github.telegravity.core.model.MessageSummary
import io.github.telegravity.core.model.PlaybackProgress
import io.github.telegravity.core.navigation.ConversationRoute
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
import kotlinx.coroutines.test.runCurrent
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
class ConversationViewModelTest {

    @get:Rule
    val dispatcherRule = MainDispatcherRule()

    @Test
    fun loadsMessagesAndChatTitleOnStart() = runTest {
        val repository = FakeMessageRepository()
        repository.messages.value = listOf(message(2), message(1))
        val viewModel = viewModel(repository)
        collect(viewModel)
        advanceUntilIdle()

        val state = viewModel.state.value
        assertEquals(2, state.messages.size)
        assertEquals("Channel", state.chat?.title)
        assertFalse(state.loading)
        assertEquals(1, repository.refreshCalls)
        assertEquals(ChatId(42), repository.lastChatId)
    }

    @Test
    fun openingAConversationMarksTheShownPageRead() = runTest {
        val repository = FakeMessageRepository()
        repository.messages.value = listOf(message(2), message(1))
        viewModel(repository).also { collect(it) }
        advanceUntilIdle()

        assertEquals(1, repository.markReadCalls)
        assertEquals(listOf(MessageId(2), MessageId(1)), repository.markedIds)
    }

    @Test
    fun missingChatIdFailsWithoutRepositoryCalls() = runTest {
        val repository = FakeMessageRepository()
        val viewModel = ConversationViewModel(SavedStateHandle(), FakeChatRepository(), repository, FakeChatProgress())
        collect(viewModel)
        advanceUntilIdle()

        val state = viewModel.state.value
        assertFalse(state.loading)
        assertTrue(state.error is AppError.InvalidInput)
        assertEquals(0, repository.refreshCalls)
    }

    @Test
    fun loadOlderMarksEndWhenNoOlderMessagesExist() = runTest {
        val repository = FakeMessageRepository()
        repository.loadOlderResult = Outcome.Success(false)
        val viewModel = viewModel(repository)
        collect(viewModel)
        advanceUntilIdle()

        viewModel.onAction(ConversationAction.LoadOlder)
        advanceUntilIdle()

        assertTrue(viewModel.state.value.endReached)
        assertFalse(viewModel.state.value.loadingOlder)
        assertEquals(1, repository.loadOlderCalls)
    }

    @Test
    fun refreshFailureShowsErrorAndKeepsMessages() = runTest {
        val repository = FakeMessageRepository()
        repository.messages.value = listOf(message(1))
        repository.refreshResult = Outcome.Failure(AppError.Network("offline"))
        val viewModel = viewModel(repository)
        collect(viewModel)
        advanceUntilIdle()

        val state = viewModel.state.value
        assertEquals(1, state.messages.size)
        assertTrue(state.error is AppError.Network)
        assertFalse(state.loading)
    }

    @Test
    fun loadOlderFailureKeepsTimelineAndReportsError() = runTest {
        val repository = FakeMessageRepository()
        repository.messages.value = listOf(message(1))
        repository.loadOlderResult = Outcome.Failure(AppError.RateLimit(10))
        val viewModel = viewModel(repository)
        collect(viewModel)
        advanceUntilIdle()

        viewModel.onAction(ConversationAction.LoadOlder)
        advanceUntilIdle()

        val state = viewModel.state.value
        assertEquals(1, state.messages.size)
        assertTrue(state.error is AppError.RateLimit)
        assertFalse(state.endReached)
    }

    @Test
    fun mediaTabListsOnlyMessagesWithMedia() = runTest {
        val repository = FakeMessageRepository()
        repository.messages.value = listOf(message(3), messageWithMedia(2), message(1))
        val viewModel = viewModel(repository)
        collect(viewModel)
        advanceUntilIdle()

        viewModel.onAction(ConversationAction.SelectTab(ConversationTab.MEDIA))
        advanceUntilIdle()

        val state = viewModel.state.value
        assertEquals(ConversationTab.MEDIA, state.tab)
        assertEquals(listOf(MessageId(2)), state.visibleMedia.map { it.key.messageId })
    }

    @Test
    fun audioFilterPersistsAcrossTabsAndReactsToNewHistory() = runTest {
        val repository = FakeMessageRepository()
        val video = messageWithMedia(2)
        val source = messageWithMedia(3)
        val audio = source.copy(media = source.media.map { it.copy(kind = MediaKind.AUDIO) })
        val viewModel = viewModel(repository)
        repository.messages.value = listOf(video)
        collect(viewModel)
        advanceUntilIdle()

        viewModel.onAction(ConversationAction.SelectTab(ConversationTab.MEDIA))
        viewModel.onAction(ConversationAction.SelectMediaFilter(ConversationMediaFilter.AUDIO))
        advanceUntilIdle()
        assertTrue(viewModel.state.value.visibleMedia.isEmpty())

        viewModel.onAction(ConversationAction.SelectTab(ConversationTab.PHOTOS))
        repository.messages.value = listOf(video, audio)
        viewModel.onAction(ConversationAction.SelectTab(ConversationTab.MEDIA))
        advanceUntilIdle()

        assertEquals(ConversationMediaFilter.AUDIO, viewModel.state.value.mediaFilter)
        assertEquals(audio.media, viewModel.state.value.visibleMedia)
    }

    @Test
    fun selectingAMessageShowsItsDetails() = runTest {
        val repository = FakeMessageRepository()
        repository.messages.value = listOf(message(1), message(2))
        val viewModel = viewModel(repository)
        collect(viewModel)
        advanceUntilIdle()

        viewModel.onAction(ConversationAction.SelectMessage(MessageId(2)))
        advanceUntilIdle()

        val state = viewModel.state.value
        assertEquals(MessageId(2), state.selectedMessageId)
        assertEquals("message 2", state.selectedMessage?.text)

        viewModel.onAction(ConversationAction.CloseDetails)
        advanceUntilIdle()

        assertEquals(null, viewModel.state.value.selectedMessageId)
    }

    @Test
    fun selectingAnUnknownMessageShowsNoDetails() = runTest {
        val repository = FakeMessageRepository()
        repository.messages.value = listOf(message(1))
        val viewModel = viewModel(repository)
        collect(viewModel)
        advanceUntilIdle()

        viewModel.onAction(ConversationAction.SelectMessage(MessageId(99)))
        advanceUntilIdle()

        assertEquals(null, viewModel.state.value.selectedMessage)
    }

    @Test
    fun switchingTabsClosesOpenDetails() = runTest {
        val repository = FakeMessageRepository()
        repository.messages.value = listOf(message(1))
        val viewModel = viewModel(repository)
        collect(viewModel)
        advanceUntilIdle()

        viewModel.onAction(ConversationAction.SelectMessage(MessageId(1)))
        viewModel.onAction(ConversationAction.SelectTab(ConversationTab.MEDIA))
        advanceUntilIdle()

        val state = viewModel.state.value
        assertEquals(null, state.selectedMessageId)
        assertEquals(ConversationTab.MEDIA, state.tab)
    }

    @Test
    fun refreshClosesOpenDetails() = runTest {
        val repository = FakeMessageRepository()
        repository.messages.value = listOf(message(1))
        val viewModel = viewModel(repository)
        collect(viewModel)
        advanceUntilIdle()

        viewModel.onAction(ConversationAction.SelectMessage(MessageId(1)))
        advanceUntilIdle()
        viewModel.onAction(ConversationAction.Refresh)
        advanceUntilIdle()

        assertEquals(null, viewModel.state.value.selectedMessageId)
    }

    @Test
    fun searchAsksTheRepositoryForTheTrimmedQuery() = runTest {
        val repository = FakeMessageRepository()
        repository.searchResult = Outcome.Success(listOf(message(7)))
        val viewModel = viewModel(repository)
        collect(viewModel)
        advanceUntilIdle()

        viewModel.onAction(ConversationAction.OpenSearch)
        viewModel.onAction(ConversationAction.SearchQueryChanged("  clip  "))
        runCurrent()
        assertTrue(viewModel.state.value.searching)
        advanceUntilIdle()

        val state = viewModel.state.value
        assertTrue(state.searchActive)
        assertFalse(state.searching)
        assertEquals(1, repository.searchCalls)
        assertEquals("clip", repository.lastSearchQuery)
        assertEquals(listOf(MessageId(7)), state.searchResults.map { it.id })
    }

    @Test
    fun shortQueriesNeverReachTheRepository() = runTest {
        val repository = FakeMessageRepository()
        val viewModel = viewModel(repository)
        collect(viewModel)
        advanceUntilIdle()

        viewModel.onAction(ConversationAction.OpenSearch)
        viewModel.onAction(ConversationAction.SearchQueryChanged("c"))
        advanceUntilIdle()

        val state = viewModel.state.value
        assertTrue(state.searchTooShort)
        assertFalse(state.searching)
        assertTrue(state.searchResults.isEmpty())
        assertEquals(0, repository.searchCalls)
    }

    @Test
    fun searchFailureIsReportedNextToTheTimeline() = runTest {
        val repository = FakeMessageRepository()
        repository.messages.value = listOf(message(1))
        repository.searchResult = Outcome.Failure(AppError.RateLimit(5))
        val viewModel = viewModel(repository)
        collect(viewModel)
        advanceUntilIdle()

        viewModel.onAction(ConversationAction.OpenSearch)
        viewModel.onAction(ConversationAction.SearchQueryChanged("clip"))
        advanceUntilIdle()

        val state = viewModel.state.value
        assertTrue(state.searchError is AppError.RateLimit)
        assertFalse(state.searching)
        assertEquals(1, state.messages.size)
        assertEquals(null, state.error)
    }

    @Test
    fun newQueriesCancelThePreviousSearch() = runTest {
        val repository = FakeMessageRepository()
        repository.searchResult = Outcome.Success(listOf(message(7)))
        val viewModel = viewModel(repository)
        collect(viewModel)
        advanceUntilIdle()

        viewModel.onAction(ConversationAction.OpenSearch)
        viewModel.onAction(ConversationAction.SearchQueryChanged("cl"))
        viewModel.onAction(ConversationAction.SearchQueryChanged("clip"))
        advanceUntilIdle()

        assertEquals(1, repository.searchCalls)
        assertEquals("clip", repository.lastSearchQuery)
    }

    @Test
    fun mediaOnlyFilterIsForwardedAndRerunsTheSearch() = runTest {
        val repository = FakeMessageRepository()
        repository.searchResult = Outcome.Success(listOf(messageWithMedia(7)))
        val viewModel = viewModel(repository)
        collect(viewModel)
        advanceUntilIdle()

        viewModel.onAction(ConversationAction.OpenSearch)
        viewModel.onAction(ConversationAction.SearchQueryChanged("clip"))
        advanceUntilIdle()
        assertEquals(false, repository.lastMediaOnly)

        viewModel.onAction(ConversationAction.ToggleSearchMediaOnly)
        advanceUntilIdle()

        val state = viewModel.state.value
        assertTrue(state.searchMediaOnly)
        assertEquals(2, repository.searchCalls)
        assertEquals(true, repository.lastMediaOnly)
        assertEquals("clip", repository.lastSearchQuery)
        assertEquals(listOf(MessageId(7)), state.searchResults.map { it.id })
    }

    @Test
    fun closingSearchClearsQueryResultsAndSelection() = runTest {
        val repository = FakeMessageRepository()
        repository.searchResult = Outcome.Success(listOf(message(7)))
        val viewModel = viewModel(repository)
        collect(viewModel)
        advanceUntilIdle()

        viewModel.onAction(ConversationAction.OpenSearch)
        viewModel.onAction(ConversationAction.SearchQueryChanged("clip"))
        advanceUntilIdle()
        viewModel.onAction(ConversationAction.SelectMessage(MessageId(7)))
        advanceUntilIdle()
        viewModel.onAction(ConversationAction.CloseSearch)
        advanceUntilIdle()

        val state = viewModel.state.value
        assertFalse(state.searchActive)
        assertEquals("", state.searchQuery)
        assertTrue(state.searchResults.isEmpty())
        assertEquals(null, state.selectedMessageId)
    }

    @Test
    fun searchResultsOutsideTheLoadedPageCanBeOpened() = runTest {
        val repository = FakeMessageRepository()
        repository.messages.value = listOf(message(1))
        repository.searchResult = Outcome.Success(listOf(message(7)))
        val viewModel = viewModel(repository)
        collect(viewModel)
        advanceUntilIdle()

        viewModel.onAction(ConversationAction.OpenSearch)
        viewModel.onAction(ConversationAction.SearchQueryChanged("clip"))
        advanceUntilIdle()
        viewModel.onAction(ConversationAction.SelectMessage(MessageId(7)))
        advanceUntilIdle()

        val state = viewModel.state.value
        assertEquals(1, state.messages.size)
        assertEquals("message 7", state.selectedMessage?.text)
    }

    private fun viewModel(repository: FakeMessageRepository): ConversationViewModel = ConversationViewModel(
        SavedStateHandle(mapOf(ConversationRoute.CHAT_ID_ARG to 42L)),
        FakeChatRepository(),
        repository,
        FakeChatProgress()
    )

    private fun TestScope.collect(viewModel: ConversationViewModel) {
        backgroundScope.launch { viewModel.state.collect {} }
    }

    private fun message(id: Long): MessageSummary = MessageSummary(
        id = MessageId(id),
        chatId = ChatId(42),
        dateEpochMs = id * 1000,
        text = "message $id"
    )

    private fun messageWithMedia(id: Long): MessageSummary = message(id).copy(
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
    override fun observeChats(filter: io.github.telegravity.core.model.ChatFilter): Flow<List<ChatSummary>> =
        MutableStateFlow(emptyList())

    override fun observeChat(id: ChatId): Flow<ChatSummary?> = MutableStateFlow(
        ChatSummary(id = id, title = "Channel", kind = io.github.telegravity.core.model.ChatKind.CHANNEL)
    )

    override suspend fun refresh(filter: io.github.telegravity.core.model.ChatFilter): Outcome<Unit> =
        Outcome.Success(Unit)

    override suspend fun loadMore(filter: io.github.telegravity.core.model.ChatFilter): Outcome<Boolean> =
        Outcome.Success(false)
}

private class FakeChatProgress : PlaybackProgressRepository {
    override fun observe(key: MediaKey): Flow<PlaybackProgress?> = flowOf(null)
    override fun observeForChat(chatId: ChatId): Flow<List<PlaybackProgress>> = flowOf(emptyList())
    override fun observeRecent(limit: Int): Flow<List<PlaybackProgress>> = flowOf(emptyList())
    override suspend fun save(progress: PlaybackProgress) = Unit
    override suspend fun clear(accountId: AccountId) = Unit
}

private class FakeMessageRepository : MessageRepository {
    val messages = MutableStateFlow<List<MessageSummary>>(emptyList())
    var refreshResult: Outcome<Unit> = Outcome.Success(Unit)
    var loadOlderResult: Outcome<Boolean> = Outcome.Success(false)
    var searchResult: Outcome<List<MessageSummary>> = Outcome.Success(emptyList())
    var refreshCalls = 0
    var loadOlderCalls = 0
    var searchCalls = 0
    var markReadCalls = 0
    var markedIds: List<MessageId> = emptyList()
    var lastChatId: ChatId? = null
    var lastSearchQuery: String? = null
    var lastMediaOnly: Boolean? = null

    override fun observeMessages(chatId: ChatId): Flow<List<MessageSummary>> = messages

    override fun observeMedia(chatId: ChatId): Flow<List<MediaItem>> = messages.map { list ->
        list.flatMap { it.media }
    }

    override suspend fun refresh(chatId: ChatId): Outcome<Unit> {
        refreshCalls++
        lastChatId = chatId
        return refreshResult
    }

    override suspend fun loadOlder(chatId: ChatId): Outcome<Boolean> {
        loadOlderCalls++
        lastChatId = chatId
        return loadOlderResult
    }

    override suspend fun markRead(chatId: ChatId, messageIds: List<MessageId>): Outcome<Unit> {
        markReadCalls++
        lastChatId = chatId
        markedIds = messageIds
        return Outcome.Success(Unit)
    }

    override suspend fun search(chatId: ChatId, query: String, mediaOnly: Boolean): Outcome<List<MessageSummary>> {
        searchCalls++
        lastChatId = chatId
        lastSearchQuery = query
        lastMediaOnly = mediaOnly
        return searchResult
    }
}
