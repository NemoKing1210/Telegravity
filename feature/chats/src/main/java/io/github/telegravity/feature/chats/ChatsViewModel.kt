package io.github.telegravity.feature.chats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.telegravity.core.domain.ChatRepository
import io.github.telegravity.core.domain.Outcome
import io.github.telegravity.core.model.AppError
import io.github.telegravity.core.model.ChatFilter
import io.github.telegravity.core.model.ChatFolders
import io.github.telegravity.core.model.ChatSummary
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ChatsUiState(
    val filter: ChatFilter = ChatFilter.ALL,
    val chats: List<ChatSummary> = emptyList(),
    val loading: Boolean = true,
    val busy: Boolean = false,
    val loadingMore: Boolean = false,
    val endReached: Boolean = false,
    val error: AppError? = null,
    /**
     * A failed page request. It never replaces the rows that are already on screen; the retry
     * lives at the list edge instead.
     */
    val pageError: AppError? = null,
    val folders: ChatFolders = ChatFolders(),
    val folderId: Long? = null,
    val query: String = "",
    val unreadOnly: Boolean = false
) {
    val hasChats: Boolean
        get() = chats.isNotEmpty()

    val hasRefinements: Boolean
        get() = query.isNotBlank() || unreadOnly || filter != ChatFilter.ALL && filter != ChatFilter.ARCHIVED

    /** Only an empty list makes a load failure blocking; cached rows stay usable. */
    val blockingError: AppError?
        get() = error.takeUnless { hasChats }

    val showLoadMore: Boolean
        get() = !loading && !endReached
}

sealed interface ChatsAction {
    data object Refresh : ChatsAction
    data object LoadMore : ChatsAction
    data object DismissError : ChatsAction
    data class SelectFilter(val filter: ChatFilter) : ChatsAction
    data class SelectFolder(val id: Long?) : ChatsAction
    data object SelectArchive : ChatsAction
    data class QueryChanged(val query: String) : ChatsAction
    data object ToggleUnread : ChatsAction
    data object ResetFilters : ChatsAction
}

@HiltViewModel
@OptIn(ExperimentalCoroutinesApi::class)
class ChatsViewModel @Inject constructor(
    private val repository: ChatRepository
) : ViewModel() {

    private val selection = MutableStateFlow(ChatSelection())
    private val refinements = MutableStateFlow(ChatRefinements())
    private val local = MutableStateFlow(LocalState())
    private var operation: Job? = null
    private val folders = repository.observeFolders().stateIn(viewModelScope, SharingStarted.Eagerly, ChatFolders())

    private val directory = selection.map { it.directorySelection }.distinctUntilChanged()
    private val chats = directory.flatMapLatest { selected ->
        val source = selected.folderId?.let(repository::observeFolder) ?: repository.observeChats(selected.filter)
        source.map { selected to it }
    }

    val state: StateFlow<ChatsUiState> = combine(chats, selection, local, folders, refinements) {
            (directory, list), selected, localState, catalog, filters ->
        val visible = if (directory == selected.directorySelection) filters.applyTo(list, selected) else emptyList()
        ChatsUiState(
            filter = selected.filter,
            chats = visible,
            loading = localState.loading,
            busy = localState.busy,
            loadingMore = localState.loadingMore,
            endReached = localState.endReached,
            error = localState.error,
            pageError = localState.pageError,
            folders = catalog,
            folderId = selected.folderId,
            query = filters.query,
            unreadOnly = filters.unreadOnly
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = ChatsUiState()
    )

    init {
        reload(initial = true)
        viewModelScope.launch {
            folders.collect { catalog ->
                val id = selection.value.folderId
                if (id != null && catalog.folders.none { it.id == id }) selectFolder(null)
            }
        }
        viewModelScope.launch {
            val search = refinements.map { it.query.trim() }.distinctUntilChanged()
            combine(directory, search) { selected, query -> selected to query }
                .collectLatest { (_, query) ->
                    if (query.length >= MIN_AUTO_QUERY_LENGTH) searchNextPages()
                }
        }
    }

    fun onAction(action: ChatsAction) {
        when (action) {
            ChatsAction.Refresh -> reload()
            ChatsAction.LoadMore -> loadMore()
            ChatsAction.DismissError -> local.update { it.copy(error = null) }
            is ChatsAction.SelectFilter -> selectFilter(action.filter)
            is ChatsAction.SelectFolder -> selectFolder(action.id)
            ChatsAction.SelectArchive -> select(ChatSelection(filter = ChatFilter.ARCHIVED))
            is ChatsAction.QueryChanged -> refinements.update { it.copy(query = action.query) }
            ChatsAction.ToggleUnread -> refinements.update { it.copy(unreadOnly = !it.unreadOnly) }
            ChatsAction.ResetFilters -> resetFilters()
        }
    }

    private fun reload(initial: Boolean = false) {
        if (local.value.busy) {
            return
        }
        local.update {
            it.copy(busy = true, loading = initial || !it.chatsLoaded, error = null, pageError = null)
        }
        val selected = selection.value
        operation = viewModelScope.launch {
            val result = selected.folderId?.let { repository.refreshFolder(it) } ?: repository.refresh(selected.filter)
            local.update {
                it.copy(
                    busy = false,
                    loading = false,
                    chatsLoaded = true,
                    endReached = false,
                    error = (result as? Outcome.Failure)?.error
                )
            }
        }
    }

    private fun loadMore() {
        val current = local.value
        if (current.busy || current.endReached) {
            return
        }
        local.update { it.copy(busy = true, loadingMore = true, pageError = null) }
        val selected = selection.value
        operation = viewModelScope.launch {
            val result = selected.folderId?.let { repository.loadMoreInFolder(it) }
                ?: repository.loadMore(selected.filter)
            when (result) {
                is Outcome.Success -> local.update {
                    it.copy(busy = false, loadingMore = false, endReached = !result.value)
                }
                // The rows already shown stay usable; the retry belongs at the list edge.
                is Outcome.Failure -> local.update {
                    it.copy(busy = false, loadingMore = false, pageError = result.error)
                }
            }
        }
    }

    private fun selectFilter(selected: ChatFilter) {
        val current = selection.value
        if (selected == current.filter || selected == ChatFilter.ARCHIVED && current.folderId != null) return
        select(current.copy(filter = selected))
    }

    private fun resetFilters() {
        refinements.value = ChatRefinements()
        val current = selection.value
        if (current.filter != ChatFilter.ARCHIVED) select(current.copy(filter = ChatFilter.ALL))
    }

    private fun selectFolder(id: Long?) {
        if (id != null && folders.value.folders.none { it.id == id }) return
        val filter = selection.value.filter.takeUnless { it == ChatFilter.ARCHIVED } ?: ChatFilter.ALL
        select(ChatSelection(folderId = id, filter = filter))
    }

    private fun select(next: ChatSelection) {
        val previous = selection.value
        if (next == previous) return
        selection.value = next
        if (next.directorySelection == previous.directorySelection) return
        operation?.cancel()
        local.value = LocalState()
        reload(initial = true)
    }

    private suspend fun searchNextPages() {
        delay(SEARCH_DELAY_MS)
        repeat(AUTO_SEARCH_PAGES) {
            val current = local.first { !it.busy }
            if (current.endReached || current.error != null || current.pageError != null) return
            loadMore()
            operation?.join()
        }
    }

    private data class LocalState(
        val chatsLoaded: Boolean = false,
        val busy: Boolean = false,
        val loading: Boolean = true,
        val loadingMore: Boolean = false,
        val endReached: Boolean = false,
        val error: AppError? = null,
        val pageError: AppError? = null
    )

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
        const val SEARCH_DELAY_MS = 300L
        const val AUTO_SEARCH_PAGES = 2
        const val MIN_AUTO_QUERY_LENGTH = 2
    }
}

private data class ChatSelection(val folderId: Long? = null, val filter: ChatFilter = ChatFilter.ALL) {
    val directorySelection: ChatSelection
        get() = if (folderId == null) this else copy(filter = ChatFilter.ALL)
}

private data class ChatRefinements(val query: String = "", val unreadOnly: Boolean = false) {
    fun applyTo(chats: List<ChatSummary>, selected: ChatSelection): List<ChatSummary> {
        val term = query.trim()
        return chats.filter { chat ->
            (!unreadOnly || chat.unreadCount > 0 || chat.isMarkedUnread) &&
                chat.title.contains(term, ignoreCase = true) &&
                (selected.folderId == null || selected.filter.matchesKind(chat.kind))
        }
    }
}
