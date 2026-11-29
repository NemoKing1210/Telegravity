package io.github.telegravity.feature.chats

import io.github.telegravity.core.domain.ChatRepository
import io.github.telegravity.core.domain.Outcome
import io.github.telegravity.core.model.AppError
import io.github.telegravity.core.model.ChatFilter
import io.github.telegravity.core.model.ChatId
import io.github.telegravity.core.model.ChatKind
import io.github.telegravity.core.model.ChatSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestWatcher
import org.junit.runner.Description

@OptIn(ExperimentalCoroutinesApi::class)
class ChatsViewModelTest {

    @get:Rule
    val dispatcherRule = MainDispatcherRule()

    @Test
    fun loadsChatsOnStart() = runTest {
        val repository = FakeChatRepository()
        repository.chats.value = listOf(chat(1, "News"), chat(2, "Friends"))
        val viewModel = ChatsViewModel(repository)
        collect(viewModel)
        advanceUntilIdle()

        val state = viewModel.state.value
        assertEquals(2, state.chats.size)
        assertFalse(state.loading)
        assertEquals(1, repository.refreshCalls)
        assertEquals(ChatFilter.ALL, repository.lastFilter)
    }

    @Test
    fun refreshFailureShowsTypedErrorAndStopsLoading() = runTest {
        val repository = FakeChatRepository()
        repository.refreshResult = Outcome.Failure(AppError.Network("offline"))
        val viewModel = ChatsViewModel(repository)
        collect(viewModel)
        advanceUntilIdle()

        val state = viewModel.state.value
        assertFalse(state.loading)
        assertTrue(state.error is AppError.Network)
    }

    @Test
    fun selectingFilterReloadsThatFilter() = runTest {
        val repository = FakeChatRepository()
        val viewModel = ChatsViewModel(repository)
        collect(viewModel)
        advanceUntilIdle()

        viewModel.onAction(ChatsAction.SelectFilter(ChatFilter.CHANNELS))
        advanceUntilIdle()

        assertEquals(ChatFilter.CHANNELS, viewModel.state.value.filter)
        assertEquals(ChatFilter.CHANNELS, repository.lastFilter)
        assertEquals(listOf(ChatFilter.ALL, ChatFilter.CHANNELS), repository.observedFilters)
        assertEquals(2, repository.refreshCalls)
    }

    @Test
    fun loadMoreMarksEndWhenTelegramReturnsNoMoreChats() = runTest {
        val repository = FakeChatRepository()
        repository.loadMoreResult = Outcome.Success(false)
        val viewModel = ChatsViewModel(repository)
        collect(viewModel)
        advanceUntilIdle()

        viewModel.onAction(ChatsAction.LoadMore)
        advanceUntilIdle()

        val state = viewModel.state.value
        assertTrue(state.endReached)
        assertFalse(state.loadingMore)
        assertEquals(1, repository.loadMoreCalls)
    }

    @Test
    fun loadMoreFailureKeepsExistingChatsAndReportsItAtTheListEdge() = runTest {
        val repository = FakeChatRepository()
        repository.chats.value = listOf(chat(1, "News"))
        repository.loadMoreResult = Outcome.Failure(AppError.RateLimit(30))
        val viewModel = ChatsViewModel(repository)
        collect(viewModel)
        advanceUntilIdle()

        viewModel.onAction(ChatsAction.LoadMore)
        advanceUntilIdle()

        val state = viewModel.state.value
        assertEquals(1, state.chats.size)
        assertFalse(state.endReached)
        assertTrue(state.pageError is AppError.RateLimit)
        // A page failure is not a blocking failure: the rows stay usable.
        assertEquals(null, state.blockingError)
    }

    @Test
    fun aBlockingRefreshFailureWithNoCachedRowsExposesTheRetryState() = runTest {
        val repository = FakeChatRepository()
        repository.refreshResult = Outcome.Failure(AppError.Network("offline"))
        val viewModel = ChatsViewModel(repository)
        collect(viewModel)
        advanceUntilIdle()

        val state = viewModel.state.value
        assertFalse(state.hasChats)
        assertTrue(state.blockingError is AppError.Network)
    }

    @Test
    fun refreshWhileBusyIsIgnored() = runTest {
        val repository = FakeChatRepository()
        val viewModel = ChatsViewModel(repository)
        viewModel.onAction(ChatsAction.Refresh)
        viewModel.onAction(ChatsAction.Refresh)
        advanceUntilIdle()

        assertEquals(1, repository.refreshCalls)
    }

    @Test
    fun dismissErrorClearsTransientError() = runTest {
        val repository = FakeChatRepository()
        repository.refreshResult = Outcome.Failure(AppError.Unknown(message = "boom"))
        val viewModel = ChatsViewModel(repository)
        collect(viewModel)
        advanceUntilIdle()

        viewModel.onAction(ChatsAction.DismissError)
        advanceUntilIdle()

        assertNull(viewModel.state.value.error)
    }

    private fun kotlinx.coroutines.test.TestScope.collect(viewModel: ChatsViewModel) {
        backgroundScope.launch { viewModel.state.collect {} }
    }

    private fun chat(id: Long, title: String): ChatSummary = ChatSummary(
        id = ChatId(id),
        title = title,
        kind = ChatKind.CHANNEL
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
    var loadMoreResult: Outcome<Boolean> = Outcome.Success(true)
    var refreshCalls = 0
    var loadMoreCalls = 0
    var lastFilter: ChatFilter? = null
    val observedFilters = mutableListOf<ChatFilter>()

    override fun observeChats(filter: ChatFilter): Flow<List<ChatSummary>> = chats.onStart {
        observedFilters += filter
    }

    override fun observeChat(id: ChatId): Flow<ChatSummary?> = chats.map { list ->
        list.firstOrNull { it.id == id }
    }

    override suspend fun refresh(filter: ChatFilter): Outcome<Unit> {
        refreshCalls++
        lastFilter = filter
        return refreshResult
    }

    override suspend fun loadMore(filter: ChatFilter): Outcome<Boolean> {
        loadMoreCalls++
        lastFilter = filter
        return loadMoreResult
    }
}
