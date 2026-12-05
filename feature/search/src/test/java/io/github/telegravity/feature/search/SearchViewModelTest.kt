package io.github.telegravity.feature.search

import io.github.telegravity.core.domain.ChatRepository
import io.github.telegravity.core.domain.Outcome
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
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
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
class SearchViewModelTest {

    @get:Rule
    val dispatcherRule = MainDispatcherRule()

    private val chats = FakeChatRepository()

    @Test
    fun blankQueryReturnsNoResults() = runTest {
        chats.chats.value = listOf(chat(1, "Documentaries"))
        val viewModel = viewModel()
        collect(viewModel)
        advanceUntilIdle()

        assertTrue(viewModel.state.value.results.isEmpty())
    }

    @Test
    fun singleCharacterQueryDoesNotSearch() = runTest {
        chats.chats.value = listOf(chat(1, "Documentaries"))
        val viewModel = viewModel()
        collect(viewModel)
        viewModel.onAction(SearchAction.QueryChanged("d"))
        advanceUntilIdle()

        assertTrue(viewModel.state.value.results.isEmpty())
    }

    @Test
    fun findsChatsByTitleIgnoringCase() = runTest {
        chats.chats.value = listOf(chat(1, "Documentaries"), chat(2, "News"), chat(3, "DOCUMENTARY Club"))
        val viewModel = viewModel()
        collect(viewModel)
        viewModel.onAction(SearchAction.QueryChanged("docu"))
        advanceUntilIdle()

        val results = viewModel.state.value.results
        assertEquals(listOf("Documentaries", "DOCUMENTARY Club"), results.map { it.title })
        assertFalse(viewModel.state.value.searching)
    }

    @Test
    fun ranksExactAndPrefixMatchesBeforeTitleSubstrings() = runTest {
        chats.chats.value = listOf(
            chat(1, "A News Channel"),
            chat(2, "Newsletter"),
            chat(3, "News")
        )
        val viewModel = viewModel()
        collect(viewModel)

        viewModel.onAction(SearchAction.QueryChanged("  NEWS "))
        advanceUntilIdle()

        assertEquals(listOf(ChatId(3), ChatId(2), ChatId(1)), viewModel.state.value.results.map { it.id })
    }

    @Test
    fun findsAllQueryWordsAcrossANameWithSpacingAndInEitherOrder() = runTest {
        chats.chats.value = listOf(
            chat(1, "Кино и музыка"),
            chat(2, "Музыка"),
            chat(3, "Музыка и кино")
        )
        val viewModel = viewModel()
        collect(viewModel)

        viewModel.onAction(SearchAction.QueryChanged("МУЗ   КИНО"))
        advanceUntilIdle()

        assertEquals(listOf(ChatId(1), ChatId(3)), viewModel.state.value.results.map { it.id })
    }

    @Test
    fun preservesCaseInsensitiveMatchingForDottedI() = runTest {
        chats.chats.value = listOf(chat(1, "İstanbul"))
        val viewModel = viewModel()
        collect(viewModel)

        viewModel.onAction(SearchAction.QueryChanged("istanbul"))
        advanceUntilIdle()

        assertEquals(listOf(ChatId(1)), viewModel.state.value.results.map { it.id })
    }

    @Test
    fun searchingFlagIsSetWhileTheQueryIsDebounced() = runTest {
        chats.chats.value = listOf(chat(1, "Documentaries"))
        val viewModel = viewModel()
        collect(viewModel)

        viewModel.onAction(SearchAction.QueryChanged("doc"))
        runCurrent()

        assertTrue(viewModel.state.value.searching)

        advanceTimeBy(300)
        runCurrent()
        assertFalse(viewModel.state.value.searching)
        assertEquals(1, viewModel.state.value.results.size)
    }

    @Test
    fun clearResetsQueryAndResults() = runTest {
        chats.chats.value = listOf(chat(1, "Documentaries"))
        val viewModel = viewModel()
        collect(viewModel)
        viewModel.onAction(SearchAction.QueryChanged("doc"))
        advanceUntilIdle()
        assertEquals(1, viewModel.state.value.results.size)

        viewModel.onAction(SearchAction.Clear)
        runCurrent()

        assertEquals("", viewModel.state.value.query)
        assertTrue(viewModel.state.value.results.isEmpty())
    }

    @Test
    fun aPendingQueryHidesThePreviousResults() = runTest {
        chats.chats.value = listOf(chat(1, "Documentaries"))
        val viewModel = viewModel()
        collect(viewModel)
        viewModel.onAction(SearchAction.QueryChanged("doc"))
        advanceUntilIdle()
        assertEquals(1, viewModel.state.value.results.size)

        viewModel.onAction(SearchAction.QueryChanged("docu"))
        runCurrent()

        val state = viewModel.state.value
        assertTrue(state.searching)
        // The rows for "doc" must not stay selectable while "docu" is pending.
        assertTrue(state.results.isEmpty())
    }

    @Test
    fun aSingleCharacterQueryIsFlaggedAsTooShort() = runTest {
        chats.chats.value = listOf(chat(1, "Documentaries"))
        val viewModel = viewModel()
        collect(viewModel)
        viewModel.onAction(SearchAction.QueryChanged("d"))
        advanceUntilIdle()

        val state = viewModel.state.value
        assertTrue(state.showShortHint)
        assertFalse(state.showHint)
        assertFalse(state.searching)
    }

    @Test
    fun anEmptyQueryShowsTheInitialHintAndNoClearAction() = runTest {
        val viewModel = viewModel()
        collect(viewModel)
        advanceUntilIdle()

        val state = viewModel.state.value
        assertTrue(state.showHint)
        assertFalse(state.hasQuery)
    }

    private fun viewModel() = SearchViewModel(chats)

    private fun TestScope.collect(viewModel: SearchViewModel) {
        backgroundScope.launch { viewModel.state.collect {} }
    }

    private fun chat(id: Long, title: String) = ChatSummary(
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

    override fun observeChats(filter: ChatFilter): Flow<List<ChatSummary>> = chats
    override fun observeChat(id: ChatId): Flow<ChatSummary?> = chats.map { list ->
        list.firstOrNull { it.id == id }
    }

    override suspend fun refresh(filter: ChatFilter): Outcome<Unit> = Outcome.Success(Unit)
    override suspend fun loadMore(filter: ChatFilter): Outcome<Boolean> = Outcome.Success(false)
}
