package io.github.telegravity.feature.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.telegravity.core.domain.AccountRepository
import io.github.telegravity.core.domain.ChatRepository
import io.github.telegravity.core.domain.FavoritesRepository
import io.github.telegravity.core.domain.MediaRepository
import io.github.telegravity.core.domain.Outcome
import io.github.telegravity.core.domain.PlaybackProgressRepository
import io.github.telegravity.core.model.AppError
import io.github.telegravity.core.model.MediaKey
import io.github.telegravity.core.model.MediaKind
import io.github.telegravity.core.model.PlaybackProgressRules
import javax.inject.Inject
import kotlin.math.roundToInt
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class LibraryTab { FAVORITES, HISTORY }

enum class HistoryOrder { RECENT, IN_PROGRESS_FIRST, LEAST_TIME_LEFT }

data class LibraryEntry(
    val chatId: Long,
    val messageId: Long,
    val title: String,
    val progressPercent: Int? = null,
    val kind: MediaKind? = null,
    val durationMs: Long? = null,
    val sourceTitle: String? = null,
    val completed: Boolean = false,
    val remainingMs: Long? = null,
    val resumePositionMs: Long? = null
)

data class LibraryUiState(
    val loading: Boolean = true,
    val tab: LibraryTab = LibraryTab.FAVORITES,
    val history: List<LibraryEntry> = emptyList(),
    val favorites: List<LibraryEntry> = emptyList(),
    val error: AppError? = null,
    val filter: LibraryFilter = LibraryFilter.ALL,
    val favoriteTotal: Int = 0,
    val favoriteScanned: Int = 0,
    val loadingFavorites: Boolean = false,
    val historyOrder: HistoryOrder = HistoryOrder.RECENT
) {
    val hasContent: Boolean
        get() = favorites.isNotEmpty() || history.isNotEmpty()

    /** A failure only takes over the screen when there is nothing cached to use instead. */
    val blockingError: AppError?
        get() = error?.takeUnless { hasContent }

    val tabEntries: List<LibraryEntry>
        get() = when (tab) {
            LibraryTab.FAVORITES -> favorites
            LibraryTab.HISTORY -> history
        }

    val visibleEntries: List<LibraryEntry>
        get() {
            val entries = if (filter == LibraryFilter.ALL) tabEntries else tabEntries.filter(filter::matches)
            if (tab != LibraryTab.HISTORY) return entries
            return when (historyOrder) {
                HistoryOrder.RECENT -> entries
                HistoryOrder.IN_PROGRESS_FIRST -> entries.sortedBy(LibraryEntry::completed)
                HistoryOrder.LEAST_TIME_LEFT -> entries.sortedWith(
                    compareBy<LibraryEntry> { it.completed }.thenBy { it.remainingMs ?: Long.MAX_VALUE }
                )
            }
        }

    val hasMoreFavorites: Boolean
        get() = favoriteScanned < favoriteTotal
}

sealed interface LibraryAction {
    data object Refresh : LibraryAction
    data object DismissError : LibraryAction
    data object LoadMoreFavorites : LibraryAction
    data class SelectFilter(val filter: LibraryFilter) : LibraryAction
    data class SelectTab(val tab: LibraryTab) : LibraryAction
    data class SelectHistoryOrder(val order: HistoryOrder) : LibraryAction
}

@HiltViewModel
class LibraryViewModel @Inject constructor(
    private val chats: ChatRepository,
    progress: PlaybackProgressRepository,
    favorites: FavoritesRepository,
    media: MediaRepository,
    accounts: AccountRepository
) : ViewModel() {

    private val local = MutableStateFlow(LocalState())

    private val history: Flow<List<LibraryEntry>> = combine(
        progress.observeRecent(RECENT_LIMIT),
        chats.observeChats(),
        accounts.account
    ) { recent, chatList, account ->
        val titles = chatList.associate { it.id.value to it.title }
        recent.filter { it.accountId == account?.id }.mapNotNull { item ->
            val title = titles[item.chatId.value] ?: return@mapNotNull null
            val duration = item.durationMs.takeIf { it > 0 }
            val completed = PlaybackProgressRules.isCompleted(item)
            val position = PlaybackProgressRules.resumePositionMs(item).takeIf { it > 0 }
            LibraryEntry(
                chatId = item.chatId.value,
                messageId = item.messageId.value,
                title = title,
                progressPercent = (item.fraction * 100).roundToInt().takeIf { duration != null || completed },
                durationMs = duration,
                completed = completed,
                remainingMs = position?.let { duration?.minus(it) }?.takeIf { it > 0 },
                resumePositionMs = position
            )
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val favoritePages: Flow<FavoritePage> = accounts.account
        .map { it?.id }
        .distinctUntilChanged()
        .flatMapLatest { accountId ->
            if (accountId == null) {
                flowOf(FavoritePage())
            } else {
                var resolved = emptyMap<MediaKey, LibraryEntry?>()
                var lastRefresh: Int? = null
                combine(
                    favorites.observe(accountId),
                    chats.observeChats(),
                    local.map { it.favoriteWindow }.distinctUntilChanged()
                ) { keys, chatList, window ->
                    val eligible = keys.filter { it.accountId == accountId }
                    FavoriteQuery(eligible, chatList.associate { it.id.value to it.title }, window)
                }.mapLatest { query ->
                    val page = query.keys.take(query.window.limit)
                    val known = resolved.takeIf { lastRefresh == query.window.refresh }.orEmpty()
                    val next = page.associateWith { key ->
                        if (key in known) known[key] else entryFor(key, media)
                    }
                    resolved = next
                    lastRefresh = query.window.refresh
                    FavoritePage(
                        entries = next.mapNotNull { (key, entry) ->
                            entry?.let { key to it.copy(sourceTitle = query.titles[key.chatId.value]) }
                        }.toMap(),
                        total = query.keys.size,
                        scanned = page.size
                    )
                }.flatMapLatest { page ->
                    media.observeSavableFavorites(page.entries.keys).map { savable ->
                        page.copy(entries = page.entries.filterKeys { it in savable })
                    }
                }.onStart { emit(FavoritePage(initialLoading = true)) }
            }
        }

    val state: StateFlow<LibraryUiState> = combine(history, favoritePages, local) { recent, page, localState ->
        LibraryUiState(
            loading = localState.loading,
            tab = localState.tab,
            history = recent,
            favorites = page.entries.values.toList(),
            error = localState.error,
            filter = localState.filters[localState.tab] ?: LibraryFilter.ALL,
            favoriteTotal = page.total,
            favoriteScanned = page.scanned,
            loadingFavorites = page.initialLoading || page.scanned < minOf(page.total, localState.favoriteWindow.limit),
            historyOrder = localState.historyOrder
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = LibraryUiState()
    )

    init {
        reload()
    }

    fun onAction(action: LibraryAction) {
        when (action) {
            LibraryAction.Refresh -> reload()
            LibraryAction.DismissError -> local.update { it.copy(error = null) }
            LibraryAction.LoadMoreFavorites -> loadMoreFavorites()
            is LibraryAction.SelectTab -> local.update { it.copy(tab = action.tab) }
            is LibraryAction.SelectHistoryOrder -> local.update { it.copy(historyOrder = action.order) }
            is LibraryAction.SelectFilter -> local.update {
                if (action.filter in LibraryFilter.forTab(it.tab)) {
                    it.copy(filters = it.filters + (it.tab to action.filter))
                } else {
                    it
                }
            }
        }
    }

    private suspend fun entryFor(key: MediaKey, media: MediaRepository): LibraryEntry? {
        val item = when (val result = media.resolve(key)) {
            is Outcome.Success -> result.value.takeIf { it.canBeSaved && it.key == key } ?: return null
            is Outcome.Failure -> return null
        }
        return LibraryEntry(
            chatId = key.chatId.value,
            messageId = key.messageId.value,
            title = item.caption?.takeIf { it.isNotBlank() } ?: item.fileName,
            kind = item.kind,
            durationMs = item.durationMs?.takeIf { it > 0 }
        )
    }

    private fun loadMoreFavorites() {
        val snapshot = state.value
        if (snapshot.tab != LibraryTab.FAVORITES || !snapshot.hasMoreFavorites || snapshot.loadingFavorites) return
        local.update { current ->
            val window = current.favoriteWindow
            if (window.limit > snapshot.favoriteScanned) {
                current
            } else {
                current.copy(
                    favoriteWindow = window.copy(
                        limit = window.limit + minOf(FAVORITE_PAGE_SIZE, snapshot.favoriteTotal - window.limit)
                    )
                )
            }
        }
    }

    private fun reload() {
        if (local.value.busy) {
            return
        }
        local.update { it.copy(busy = true, loading = true, error = null) }
        viewModelScope.launch {
            val result = chats.refresh()
            local.update {
                it.copy(
                    busy = false,
                    loading = false,
                    error = (result as? Outcome.Failure)?.error,
                    favoriteWindow = it.favoriteWindow.copy(refresh = it.favoriteWindow.refresh + 1)
                )
            }
        }
    }

    private data class LocalState(
        val busy: Boolean = false,
        val loading: Boolean = true,
        val tab: LibraryTab = LibraryTab.FAVORITES,
        val error: AppError? = null,
        val filters: Map<LibraryTab, LibraryFilter> = emptyMap(),
        val favoriteWindow: FavoriteWindow = FavoriteWindow(),
        val historyOrder: HistoryOrder = HistoryOrder.RECENT
    )

    private data class FavoriteWindow(val limit: Int = FAVORITE_PAGE_SIZE, val refresh: Int = 0)

    private data class FavoriteQuery(
        val keys: List<MediaKey>,
        val titles: Map<Long, String>,
        val window: FavoriteWindow
    )

    private data class FavoritePage(
        val entries: Map<MediaKey, LibraryEntry> = emptyMap(),
        val total: Int = 0,
        val scanned: Int = 0,
        val initialLoading: Boolean = false
    )

    private companion object {
        const val RECENT_LIMIT = 50
        const val FAVORITE_PAGE_SIZE = 20
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
