package io.github.telegravity.feature.library

import io.github.telegravity.core.domain.AccountRepository
import io.github.telegravity.core.domain.ChatRepository
import io.github.telegravity.core.domain.FavoritesRepository
import io.github.telegravity.core.domain.MediaRepository
import io.github.telegravity.core.domain.Outcome
import io.github.telegravity.core.domain.PlaybackProgressRepository
import io.github.telegravity.core.model.AccountId
import io.github.telegravity.core.model.AccountInfo
import io.github.telegravity.core.model.AppError
import io.github.telegravity.core.model.ChatFilter
import io.github.telegravity.core.model.ChatId
import io.github.telegravity.core.model.ChatKind
import io.github.telegravity.core.model.ChatSummary
import io.github.telegravity.core.model.DownloadState
import io.github.telegravity.core.model.FileDownload
import io.github.telegravity.core.model.MediaItem
import io.github.telegravity.core.model.MediaKey
import io.github.telegravity.core.model.MediaKind
import io.github.telegravity.core.model.MessageId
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestWatcher
import org.junit.runner.Description

@OptIn(ExperimentalCoroutinesApi::class)
class LibraryViewModelTest {

    @get:Rule
    val dispatcherRule = MainDispatcherRule()

    private val chats = FakeChatRepository()
    private val progress = FakeProgressRepository()
    private val favorites = FakeFavoritesRepository()
    private val media = FakeMediaRepository()
    private val accounts = FakeAccountRepository()

    @Test
    fun mapsHistoryWithChatTitleAndPercent() = runTest {
        chats.chats.value = listOf(chat(5, "Documentaries"))
        progress.recent = listOf(playback(chatId = 5, messageId = 9, position = 50_000))
        val viewModel = viewModel()
        collect(viewModel)
        advanceUntilIdle()

        val state = viewModel.state.value
        assertEquals(1, state.history.size)
        assertEquals("Documentaries", state.history.first().title)
        assertEquals(50, state.history.first().progressPercent)
        assertFalse(state.loading)
    }

    @Test
    fun historyOrderingKeepsTiesRecentAndUnknownTimeAfterKnownTime() = runTest {
        chats.chats.value = listOf(chat(5, "Documentaries"))
        progress.recent = listOf(
            playback(5, 1, 100_000),
            playback(5, 2, 20_000),
            playback(5, 3, 5_000).copy(durationMs = 0),
            playback(5, 4, 90_000),
            playback(5, 5, 90_000)
        )
        val viewModel = viewModel()
        collect(viewModel)
        viewModel.onAction(LibraryAction.SelectTab(LibraryTab.HISTORY))
        advanceUntilIdle()

        assertEquals(listOf(1L, 2L, 3L, 4L, 5L), viewModel.state.value.visibleEntries.map { it.messageId })
        viewModel.onAction(LibraryAction.SelectHistoryOrder(HistoryOrder.IN_PROGRESS_FIRST))
        advanceUntilIdle()
        assertEquals(listOf(2L, 3L, 4L, 5L, 1L), viewModel.state.value.visibleEntries.map { it.messageId })

        viewModel.onAction(LibraryAction.SelectHistoryOrder(HistoryOrder.LEAST_TIME_LEFT))
        viewModel.onAction(LibraryAction.SelectTab(LibraryTab.FAVORITES))
        viewModel.onAction(LibraryAction.SelectTab(LibraryTab.HISTORY))
        advanceUntilIdle()

        val entries = viewModel.state.value.visibleEntries
        assertEquals(listOf(4L, 5L, 2L, 3L, 1L), entries.map { it.messageId })
        assertEquals(10_000L, entries.first().remainingMs)
        val unknown = entries.first { it.messageId == 3L }
        assertNull(unknown.progressPercent)
        assertEquals(5_000L, unknown.resumePositionMs)
    }

    @Test
    fun historyUsesTheResumeCompletionRuleAndKeepsItsOwnFilter() = runTest {
        chats.chats.value = listOf(chat(5, "Documentaries"))
        progress.recent = listOf(
            playback(chatId = 5, messageId = 9, position = 94_999),
            playback(chatId = 5, messageId = 10, position = 95_000)
        )
        val viewModel = viewModel()
        collect(viewModel)

        viewModel.onAction(LibraryAction.SelectFilter(LibraryFilter.PHOTO))
        viewModel.onAction(LibraryAction.SelectTab(LibraryTab.HISTORY))
        viewModel.onAction(LibraryAction.SelectFilter(LibraryFilter.COMPLETED))
        advanceUntilIdle()

        assertEquals(listOf(10L), viewModel.state.value.visibleEntries.map { it.messageId })
        viewModel.onAction(LibraryAction.SelectTab(LibraryTab.FAVORITES))
        advanceUntilIdle()
        assertEquals(LibraryFilter.PHOTO, viewModel.state.value.filter)
    }

    @Test
    fun aFavoriteFilterFindsMatchingItemsInTheNextPage() = runTest {
        chats.chats.value = listOf(chat(5, "Documentaries"))
        favorites.keys.value = (1L..21L).map { MediaKey(AccountId(1), ChatId(5), MessageId(it)) }.toSet()
        media.photoId = MessageId(21)
        val viewModel = viewModel()
        collect(viewModel)
        viewModel.onAction(LibraryAction.SelectFilter(LibraryFilter.PHOTO))
        advanceUntilIdle()

        assertTrue(viewModel.state.value.visibleEntries.isEmpty())
        assertTrue(viewModel.state.value.hasMoreFavorites)
        media.resolvedKeys.clear()
        viewModel.onAction(LibraryAction.LoadMoreFavorites)
        advanceUntilIdle()

        assertEquals(listOf(21L), viewModel.state.value.visibleEntries.map { it.messageId })
        assertEquals(listOf(MessageId(21)), media.resolvedKeys.map { it.messageId })
        assertFalse(viewModel.state.value.hasMoreFavorites)
    }

    @Test
    fun resolvesFavoriteMediaToATitle() = runTest {
        chats.chats.value = listOf(chat(5, "Documentaries"))
        favorites.keys.value = setOf(MediaKey(AccountId(1), ChatId(5), MessageId(11)))
        val viewModel = viewModel()
        collect(viewModel)
        advanceUntilIdle()

        val state = viewModel.state.value
        assertEquals(1, state.favorites.size)
        assertEquals("Saved clip", state.favorites.first().title)
        assertEquals("Documentaries", state.favorites.first().sourceTitle)
        assertEquals(11L, state.favorites.first().messageId)
    }

    @Test
    fun unresolvableFavoriteIsHidden() = runTest {
        chats.chats.value = listOf(chat(5, "Documentaries"))
        favorites.keys.value = setOf(MediaKey(AccountId(1), ChatId(5), MessageId(11)))
        media.failure = AppError.NotFound("gone")
        val viewModel = viewModel()
        collect(viewModel)
        advanceUntilIdle()

        assertTrue(viewModel.state.value.favorites.isEmpty())
    }

    @Test
    fun protectedFavoritesAndForeignAccountKeysDoNotAppear() = runTest {
        val own = MediaKey(AccountId(1), ChatId(5), MessageId(8))
        val protected = own.copy(messageId = MessageId(9))
        val foreign = own.copy(accountId = AccountId(2))
        favorites.keys.value = linkedSetOf(own, protected, foreign)
        media.protectedId = protected.messageId
        val viewModel = viewModel()
        collect(viewModel)
        advanceUntilIdle()

        assertEquals(listOf(8L), viewModel.state.value.visibleEntries.map { it.messageId })
        assertFalse(foreign in media.resolvedKeys)
        media.savable.value = emptySet()
        advanceUntilIdle()
        assertTrue(viewModel.state.value.visibleEntries.isEmpty())
    }

    @Test
    fun refreshFailureIsReported() = runTest {
        chats.refreshResult = Outcome.Failure(AppError.Network("offline"))
        val viewModel = viewModel()
        collect(viewModel)
        advanceUntilIdle()

        assertTrue(viewModel.state.value.error is AppError.Network)
        assertFalse(viewModel.state.value.loading)
    }

    @Test
    fun dismissClearsError() = runTest {
        chats.refreshResult = Outcome.Failure(AppError.Network("offline"))
        val viewModel = viewModel()
        collect(viewModel)
        advanceUntilIdle()

        viewModel.onAction(LibraryAction.DismissError)
        advanceUntilIdle()

        assertNull(viewModel.state.value.error)
    }

    @Test
    fun startsOnTheFavoritesTab() = runTest {
        val viewModel = viewModel()
        collect(viewModel)
        advanceUntilIdle()

        assertEquals(LibraryTab.FAVORITES, viewModel.state.value.tab)
    }

    @Test
    fun selectingHistoryKeepsBothCollectionsIntact() = runTest {
        chats.chats.value = listOf(chat(5, "Documentaries"))
        progress.recent = listOf(playback(chatId = 5, messageId = 9, position = 50_000))
        favorites.keys.value = setOf(MediaKey(AccountId(1), ChatId(5), MessageId(11)))
        val viewModel = viewModel()
        collect(viewModel)
        advanceUntilIdle()

        viewModel.onAction(LibraryAction.SelectTab(LibraryTab.HISTORY))
        advanceUntilIdle()

        val state = viewModel.state.value
        assertEquals(LibraryTab.HISTORY, state.tab)
        assertEquals(1, state.favorites.size)
        assertEquals(1, state.history.size)
    }

    @Test
    fun favoriteEntryCarriesMediaTypeAndDuration() = runTest {
        chats.chats.value = listOf(chat(5, "Documentaries"))
        favorites.keys.value = setOf(MediaKey(AccountId(1), ChatId(5), MessageId(11)))
        val viewModel = viewModel()
        collect(viewModel)
        advanceUntilIdle()

        val entry = viewModel.state.value.favorites.single()
        assertEquals(MediaKind.VIDEO, entry.kind)
        assertEquals(90_000L, entry.durationMs)
    }

    @Test
    fun historyEntryCarriesDurationFromProgress() = runTest {
        chats.chats.value = listOf(chat(5, "Documentaries"))
        progress.recent = listOf(playback(chatId = 5, messageId = 9, position = 50_000))
        val viewModel = viewModel()
        collect(viewModel)
        advanceUntilIdle()

        assertEquals(100_000L, viewModel.state.value.history.single().durationMs)
    }

    @Test
    fun aBlockingRefreshFailureWithNoCachedEntriesExposesTheRetryState() = runTest {
        chats.refreshResult = Outcome.Failure(AppError.Network("offline"))
        val viewModel = viewModel()
        collect(viewModel)
        advanceUntilIdle()

        val state = viewModel.state.value
        assertFalse(state.hasContent)
        assertTrue(state.blockingError is AppError.Network)
    }

    @Test
    fun aRefreshFailureWithCachedFavoritesDoesNotBlockTheTab() = runTest {
        chats.chats.value = listOf(chat(5, "Documentaries"))
        favorites.keys.value = setOf(MediaKey(AccountId(1), ChatId(5), MessageId(11)))
        chats.refreshResult = Outcome.Failure(AppError.Network("offline"))
        val viewModel = viewModel()
        collect(viewModel)
        advanceUntilIdle()

        val state = viewModel.state.value
        assertTrue(state.hasContent)
        assertNull(state.blockingError)
    }

    private fun viewModel() = LibraryViewModel(chats, progress, favorites, media, accounts)

    private fun TestScope.collect(viewModel: LibraryViewModel) {
        backgroundScope.launch { viewModel.state.collect {} }
    }

    private fun chat(id: Long, title: String) = ChatSummary(
        id = ChatId(id),
        title = title,
        kind = ChatKind.CHANNEL
    )

    private fun playback(chatId: Long, messageId: Long, position: Long) = PlaybackProgress(
        accountId = AccountId(1),
        chatId = ChatId(chatId),
        messageId = MessageId(messageId),
        positionMs = position,
        durationMs = 100_000,
        updatedAtEpochMs = 0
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

    override fun observeChats(filter: ChatFilter): Flow<List<ChatSummary>> = chats
    override fun observeChat(id: ChatId): Flow<ChatSummary?> = chats.map { list -> list.firstOrNull { it.id == id } }

    override suspend fun refresh(filter: ChatFilter): Outcome<Unit> = refreshResult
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

private class FakeFavoritesRepository : FavoritesRepository {
    val keys = MutableStateFlow<Set<MediaKey>>(emptySet())

    override fun observe(accountId: AccountId): Flow<Set<MediaKey>> = keys
    override fun isFavorite(key: MediaKey): Flow<Boolean> = flowOf(false)
    override suspend fun setFavorite(key: MediaKey, favorite: Boolean) = Unit
    override suspend fun clear(accountId: AccountId) = Unit
}

private class FakeMediaRepository : MediaRepository {
    var failure: AppError? = null
    var photoId: MessageId? = null
    var protectedId: MessageId? = null
    val resolvedKeys = mutableListOf<MediaKey>()
    val savable = MutableStateFlow<Set<MediaKey>?>(null)

    override fun observeSavableFavorites(keys: Set<MediaKey>): Flow<Set<MediaKey>> =
        savable.map { allowed -> if (allowed == null) keys else keys.intersect(allowed) }

    override fun observeDownload(key: MediaKey): Flow<FileDownload> = flowOf(
        FileDownload(key, DownloadState.NOT_DOWNLOADED, 0, null, null)
    )

    override suspend fun resolve(key: MediaKey): Outcome<MediaItem> {
        resolvedKeys += key
        failure?.let { return Outcome.Failure(it) }
        return Outcome.Success(
            MediaItem(
                key = key,
                kind = if (key.messageId == photoId) MediaKind.PHOTO else MediaKind.VIDEO,
                fileName = "clip.mp4",
                fileId = 1,
                durationMs = 90_000,
                caption = "Saved clip",
                canBeSaved = key.messageId != protectedId
            )
        )
    }

    override suspend fun startDownload(key: MediaKey): Outcome<Unit> = Outcome.Success(Unit)
    override suspend fun cancelDownload(key: MediaKey): Outcome<Unit> = Outcome.Success(Unit)
    override suspend fun localPath(key: MediaKey): String? = null
}

private class FakeAccountRepository : AccountRepository {
    override val account: Flow<AccountInfo?> = MutableStateFlow(
        AccountInfo(id = AccountId(1), displayName = "Tester")
    )

    override suspend fun refresh(): Outcome<Unit> = Outcome.Success(Unit)
    override suspend fun removeLocalData(): Outcome<Unit> = Outcome.Success(Unit)

    override val slots: Flow<List<String>> = MutableStateFlow(listOf("account-1"))
    override val activeSlot: Flow<String> = MutableStateFlow("account-1")

    override suspend fun addSlot(): Outcome<String> = Outcome.Success("account-1")
    override suspend fun switchTo(slotId: String): Outcome<Unit> = Outcome.Success(Unit)
    override suspend fun removeSlot(slotId: String): Outcome<Unit> = Outcome.Success(Unit)
}
