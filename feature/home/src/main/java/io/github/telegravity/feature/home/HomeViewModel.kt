package io.github.telegravity.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.telegravity.core.domain.ChatRepository
import io.github.telegravity.core.domain.MessageRepository
import io.github.telegravity.core.domain.Outcome
import io.github.telegravity.core.domain.PlaybackProgressRepository
import io.github.telegravity.core.model.AppError
import io.github.telegravity.core.model.ChatKind
import io.github.telegravity.core.model.ChatSummary
import io.github.telegravity.core.model.MediaItem
import io.github.telegravity.core.model.PlaybackProgress
import io.github.telegravity.core.model.PlaybackProgressRules
import javax.inject.Inject
import kotlin.math.roundToInt
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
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
    val error: AppError? = null,
    val recentMedia: List<RecentHomeMedia> = emptyList(),
    val channels: List<ChatSummary> = emptyList()
) {
    val hasContent: Boolean
        get() = continueWatching.isNotEmpty() || recentMedia.isNotEmpty() || channels.isNotEmpty()

    /**
     * A failure only takes over the screen when there is nothing usable to show. With cached
     * progress the shelf stays on screen and the failure is reported beside it.
     */
    val blockingError: AppError?
        get() = error.takeUnless { hasContent }
}

data class RecentHomeMedia(val item: MediaItem, val chatTitle: String)

sealed interface HomeAction {
    data object Refresh : HomeAction
    data object DismissError : HomeAction
}

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val chats: ChatRepository,
    progress: PlaybackProgressRepository,
    messages: MessageRepository
) : ViewModel() {

    private val local = MutableStateFlow(LocalState())
    private val mainChats = chats.observeChats().map { list -> list.filterNot { it.isArchived } }
    private val mainChatIds = mainChats.map { list -> list.map { it.id }.toSet() }.distinctUntilChanged()

    @OptIn(ExperimentalCoroutinesApi::class)
    private val cachedMedia = mainChatIds.flatMapLatest {
        messages.observeRecentCachedMedia(it, MEDIA_LIMIT + RESUME_LIMIT)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val resumable = mainChatIds.flatMapLatest { progress.observeResumable(it, RESUME_LIMIT) }

    val state: StateFlow<HomeUiState> = combine(
        resumable,
        mainChats,
        cachedMedia,
        local
    ) { progressItems, chatList, media, localState ->
        val titles = chatList.associate { it.id to it.title }
        val resume = progressItems.mapNotNull { item ->
            val title = titles[item.chatId] ?: return@mapNotNull null
            if (PlaybackProgressRules.resumePositionMs(item) > 0) {
                ContinueWatchingItem(item.chatId.value, item.messageId.value, title, item)
            } else {
                null
            }
        }
        val resumeIds = resume.map { it.chatId to it.messageId }.toSet()
        HomeUiState(
            loading = localState.loading,
            continueWatching = resume,
            error = localState.error,
            recentMedia = media.asSequence()
                .distinctBy { it.key.chatId to it.key.messageId }
                .mapNotNull { item ->
                    val title = titles[item.key.chatId] ?: return@mapNotNull null
                    val id = item.key.chatId.value to item.key.messageId.value
                    RecentHomeMedia(item, title).takeIf { item.canBeSaved && id !in resumeIds }
                }.take(MEDIA_LIMIT).toList(),
            channels = chatList.filter { it.kind == ChatKind.CHANNEL }.take(CHANNEL_LIMIT)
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
        const val RESUME_LIMIT = 20
        const val MEDIA_LIMIT = 12
        const val CHANNEL_LIMIT = 6
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
