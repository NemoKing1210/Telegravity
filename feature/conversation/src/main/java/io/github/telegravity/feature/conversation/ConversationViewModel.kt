package io.github.telegravity.feature.conversation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.telegravity.core.domain.ChatRepository
import io.github.telegravity.core.domain.MessageRepository
import io.github.telegravity.core.domain.Outcome
import io.github.telegravity.core.domain.PlaybackProgressRepository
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
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class ConversationTab { MESSAGES, MEDIA, PHOTOS }

enum class ConversationMediaFilter(val kind: MediaKind?, val compactRows: Boolean = false) {
    ALL(null),
    VIDEO(MediaKind.VIDEO),
    AUDIO(MediaKind.AUDIO, compactRows = true),
    FILES(MediaKind.DOCUMENT, compactRows = true)
}

data class ConversationUiState(
    val chatId: ChatId,
    val chat: ChatSummary? = null,
    val messages: List<MessageSummary> = emptyList(),
    val tab: ConversationTab = ConversationTab.MESSAGES,
    val selectedMessageId: MessageId? = null,
    val searchActive: Boolean = false,
    val searchQuery: String = "",
    val searchResults: List<MessageSummary> = emptyList(),
    val searching: Boolean = false,
    val searchMediaOnly: Boolean = false,
    val searchError: AppError? = null,
    val loading: Boolean = true,
    val loadingOlder: Boolean = false,
    val endReached: Boolean = false,
    val error: AppError? = null,
    val mediaFilter: ConversationMediaFilter = ConversationMediaFilter.ALL,
    val videoProgress: Map<MediaKey, PlaybackProgress> = emptyMap()
) {
    val title: String?
        get() = chat?.title

    val visibleMedia: List<MediaItem>
        get() {
            val kind = if (tab == ConversationTab.PHOTOS) MediaKind.PHOTO else mediaFilter.kind
            return messages.asSequence().flatMap { it.media }.filter { kind == null || it.kind == kind }.toList()
        }

    val selectedMessage: MessageSummary?
        get() = selectedMessageId?.let { id ->
            messages.firstOrNull { it.id == id } ?: searchResults.firstOrNull { it.id == id }
        }

    val searchTooShort: Boolean
        get() = searchQuery.trim().length in 1 until MIN_SEARCH_LENGTH
}

sealed interface ConversationAction {
    data object Refresh : ConversationAction
    data object LoadOlder : ConversationAction
    data object DismissError : ConversationAction
    data class SelectTab(val tab: ConversationTab) : ConversationAction
    data class SelectMediaFilter(val filter: ConversationMediaFilter) : ConversationAction
    data class SelectMessage(val messageId: MessageId) : ConversationAction
    data object CloseDetails : ConversationAction
    data object OpenSearch : ConversationAction
    data object CloseSearch : ConversationAction
    data class SearchQueryChanged(val query: String) : ConversationAction
    data object ToggleSearchMediaOnly : ConversationAction
}

@HiltViewModel
class ConversationViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    chats: ChatRepository,
    private val messages: MessageRepository,
    progress: PlaybackProgressRepository
) : ViewModel() {

    private val chatId = ChatId(savedStateHandle.get<Long>(ConversationRoute.CHAT_ID_ARG) ?: UNKNOWN_CHAT_ID)
    private val invalidRoute = chatId.value == UNKNOWN_CHAT_ID
    private val local = MutableStateFlow(LocalState(loading = !invalidRoute))
    private var searchJob: Job? = null
    private val playback = if (invalidRoute) {
        flowOf(emptyMap())
    } else {
        progress.observeForChat(chatId).map { entries ->
            entries.associateBy { MediaKey(it.accountId, it.chatId, it.messageId) }
        }
    }

    val state: StateFlow<ConversationUiState> = combine(
        chats.observeChat(chatId),
        messages.observeMessages(chatId),
        local,
        playback.onStart { emit(emptyMap()) }
    ) { chat, list, localState, savedProgress ->
        ConversationUiState(
            chatId = chatId,
            chat = chat,
            messages = list,
            tab = localState.tab,
            selectedMessageId = localState.selectedMessageId,
            searchActive = localState.searchActive,
            searchQuery = localState.searchQuery,
            searchResults = localState.searchResults,
            searching = localState.searching,
            searchMediaOnly = localState.searchMediaOnly,
            searchError = localState.searchError,
            loading = localState.loading,
            loadingOlder = localState.loadingOlder,
            endReached = localState.endReached,
            error = localState.error,
            mediaFilter = localState.mediaFilter,
            videoProgress = savedProgress
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = initial(invalidRoute)
    )

    init {
        if (invalidRoute) {
            local.update { it.copy(loading = false, error = AppError.InvalidInput("Missing chat identifier")) }
        } else {
            reload()
        }
    }

    fun onAction(action: ConversationAction) {
        when (action) {
            ConversationAction.Refresh -> reload()
            ConversationAction.LoadOlder -> loadOlder()
            ConversationAction.DismissError -> local.update { it.copy(error = null) }
            is ConversationAction.SelectTab -> local.update {
                it.copy(tab = action.tab, selectedMessageId = null)
            }
            is ConversationAction.SelectMediaFilter -> local.update { it.copy(mediaFilter = action.filter) }
            is ConversationAction.SelectMessage -> local.update { it.copy(selectedMessageId = action.messageId) }
            ConversationAction.CloseDetails -> local.update { it.copy(selectedMessageId = null) }
            ConversationAction.OpenSearch -> local.update {
                it.copy(searchActive = true, selectedMessageId = null, searchError = null)
            }
            ConversationAction.CloseSearch -> closeSearch()
            is ConversationAction.SearchQueryChanged -> search(action.query)
            ConversationAction.ToggleSearchMediaOnly -> {
                local.update { it.copy(searchMediaOnly = !it.searchMediaOnly) }
                search(local.value.searchQuery)
            }
        }
    }

    private fun reload() {
        if (invalidRoute || local.value.busy) {
            return
        }
        local.update { it.copy(busy = true, loading = !it.loaded, error = null, selectedMessageId = null) }
        viewModelScope.launch {
            val result = messages.refresh(chatId)
            if (result is Outcome.Success) {
                val shown = messages.observeMessages(chatId).first().map { it.id }
                if (shown.isNotEmpty()) {
                    messages.markRead(chatId, shown)
                }
            }
            local.update {
                it.copy(
                    busy = false,
                    loading = false,
                    loaded = true,
                    endReached = false,
                    error = (result as? Outcome.Failure)?.error
                )
            }
        }
    }

    private fun loadOlder() {
        val current = local.value
        if (invalidRoute || current.busy || current.endReached) {
            return
        }
        local.update { it.copy(busy = true, loadingOlder = true, error = null) }
        viewModelScope.launch {
            when (val result = messages.loadOlder(chatId)) {
                is Outcome.Success -> local.update {
                    it.copy(busy = false, loadingOlder = false, endReached = !result.value)
                }
                is Outcome.Failure -> local.update {
                    it.copy(busy = false, loadingOlder = false, error = result.error)
                }
            }
        }
    }

    private fun closeSearch() {
        searchJob?.cancel()
        searchJob = null
        local.update {
            it.copy(
                searchActive = false,
                searchQuery = "",
                searchResults = emptyList(),
                searching = false,
                searchError = null,
                selectedMessageId = null
            )
        }
    }

    private fun search(value: String) {
        searchJob?.cancel()
        val query = value.trim()
        local.update {
            it.copy(
                searchQuery = value,
                searchResults = emptyList(),
                searching = query.length >= MIN_SEARCH_LENGTH,
                searchError = null
            )
        }
        if (query.length < MIN_SEARCH_LENGTH) {
            searchJob = null
            return
        }
        searchJob = viewModelScope.launch {
            delay(SEARCH_DEBOUNCE_MS)
            when (val result = messages.search(chatId, query, local.value.searchMediaOnly)) {
                is Outcome.Success -> local.update { it.copy(searchResults = result.value, searching = false) }
                is Outcome.Failure -> local.update {
                    it.copy(searchResults = emptyList(), searching = false, searchError = result.error)
                }
            }
        }
    }

    private fun initial(invalid: Boolean): ConversationUiState = if (invalid) {
        ConversationUiState(
            chatId = chatId,
            loading = false,
            error = AppError.InvalidInput("Missing chat identifier")
        )
    } else {
        ConversationUiState(chatId = chatId)
    }

    private data class LocalState(
        val loaded: Boolean = false,
        val tab: ConversationTab = ConversationTab.MESSAGES,
        val selectedMessageId: MessageId? = null,
        val searchActive: Boolean = false,
        val searchQuery: String = "",
        val searchResults: List<MessageSummary> = emptyList(),
        val searching: Boolean = false,
        val searchMediaOnly: Boolean = false,
        val searchError: AppError? = null,
        val busy: Boolean = false,
        val loading: Boolean = true,
        val loadingOlder: Boolean = false,
        val endReached: Boolean = false,
        val error: AppError? = null,
        val mediaFilter: ConversationMediaFilter = ConversationMediaFilter.ALL
    )

    private companion object {
        const val UNKNOWN_CHAT_ID = -1L
        const val STOP_TIMEOUT_MS = 5_000L
        const val SEARCH_DEBOUNCE_MS = 300L
    }
}

private const val MIN_SEARCH_LENGTH = 2
