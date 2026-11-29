package io.github.telegravity.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.telegravity.core.domain.ChatRepository
import io.github.telegravity.core.domain.Outcome
import io.github.telegravity.core.domain.PlaybackProgressRepository
import io.github.telegravity.core.model.AppError
import io.github.telegravity.core.model.PlaybackProgress
import javax.inject.Inject
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ContinueWatchingItem(
    val chatId: Long,
    val messageId: Long,
    val title: String,
    val progress: PlaybackProgress
) {
    val positionMs: Long
        get() = progress.positionMs

    val durationMs: Long
        get() = progress.durationMs

    val percentWatched: Int
        get() = (progress.fraction * 100).roundToInt()
}

data class HomeUiState(
    val loading: Boolean = true,
    val continueWatching: List<ContinueWatchingItem> = emptyList(),
    val error: AppError? = null
) {
    val hasContent: Boolean
        get() = continueWatching.isNotEmpty()

    /**
     * A failure only takes over the screen when there is nothing usable to show. With cached
     * progress the shelf stays on screen and the failure is reported beside it.
     */
    val blockingError: AppError?
        get() = error.takeUnless { hasContent }
}

sealed interface HomeAction {
    data object Refresh : HomeAction
    data object DismissError : HomeAction
}

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val chats: ChatRepository,
    progress: PlaybackProgressRepository
) : ViewModel() {

    private val local = MutableStateFlow(LocalState())

    private val continueWatching = combine(
        progress.observeRecent(RECENT_LIMIT),
        chats.observeChats()
    ) { recent, chatList ->
        val titles = chatList.associate { it.id.value to it.title }
        recent.mapNotNull { item ->
            val title = titles[item.chatId.value] ?: return@mapNotNull null
            ContinueWatchingItem(
                chatId = item.chatId.value,
                messageId = item.messageId.value,
                title = title,
                progress = item
            )
        }
    }

    val state: StateFlow<HomeUiState> = combine(continueWatching, local) { items, localState ->
        HomeUiState(
            loading = localState.loading,
            continueWatching = items,
            error = localState.error
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = HomeUiState()
    )

    init {
        reload()
    }

    fun onAction(action: HomeAction) {
        when (action) {
            HomeAction.Refresh -> reload()
            HomeAction.DismissError -> local.update { it.copy(error = null) }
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
                    error = (result as? Outcome.Failure)?.error
                )
            }
        }
    }

    private data class LocalState(
        val busy: Boolean = false,
        val loading: Boolean = true,
        val error: AppError? = null
    )

    private companion object {
        const val RECENT_LIMIT = 20
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
