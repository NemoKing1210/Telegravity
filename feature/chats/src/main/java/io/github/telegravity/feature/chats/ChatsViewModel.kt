package io.github.telegravity.feature.chats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.telegravity.core.domain.ChatRepository
import io.github.telegravity.core.domain.Outcome
import io.github.telegravity.core.model.AppError
import io.github.telegravity.core.model.ChatFilter
import io.github.telegravity.core.model.ChatSummary
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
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
    val error: AppError? = null
)

sealed interface ChatsAction {
    data object Refresh : ChatsAction
    data object LoadMore : ChatsAction
    data object DismissError : ChatsAction
    data class SelectFilter(val filter: ChatFilter) : ChatsAction
}

@HiltViewModel
class ChatsViewModel @Inject constructor(
    private val repository: ChatRepository
) : ViewModel() {

    private val filter = MutableStateFlow(ChatFilter.ALL)
    private val local = MutableStateFlow(LocalState())

    @OptIn(ExperimentalCoroutinesApi::class)
    private val chats = filter.flatMapLatest { selected -> repository.observeChats(selected) }

    val state: StateFlow<ChatsUiState> = combine(chats, filter, local) { list, selected, localState ->
        ChatsUiState(
            filter = selected,
            chats = list,
            loading = localState.loading,
            busy = localState.busy,
            loadingMore = localState.loadingMore,
            endReached = localState.endReached,
            error = localState.error
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = ChatsUiState()
    )

    init {
        reload(initial = true)
    }

    fun onAction(action: ChatsAction) {
        when (action) {
            ChatsAction.Refresh -> reload()
            ChatsAction.LoadMore -> loadMore()
            ChatsAction.DismissError -> local.update { it.copy(error = null) }
            is ChatsAction.SelectFilter -> selectFilter(action.filter)
        }
    }

    private fun reload(initial: Boolean = false) {
        if (local.value.busy) {
            return
        }
        local.update { it.copy(busy = true, loading = initial || !it.chatsLoaded, error = null) }
        viewModelScope.launch {
            val result = repository.refresh(filter.value)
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
        local.update { it.copy(busy = true, loadingMore = true, error = null) }
        viewModelScope.launch {
            when (val result = repository.loadMore(filter.value)) {
                is Outcome.Success -> local.update {
                    it.copy(busy = false, loadingMore = false, endReached = !result.value)
                }
                is Outcome.Failure -> local.update {
                    it.copy(busy = false, loadingMore = false, error = result.error)
                }
            }
        }
    }

    private fun selectFilter(selected: ChatFilter) {
        if (selected == filter.value) {
            return
        }
        filter.value = selected
        local.update { it.copy(loading = true, endReached = false, error = null) }
        reload(initial = true)
    }

    private data class LocalState(
        val chatsLoaded: Boolean = false,
        val busy: Boolean = false,
        val loading: Boolean = true,
        val loadingMore: Boolean = false,
        val endReached: Boolean = false,
        val error: AppError? = null
    )

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
