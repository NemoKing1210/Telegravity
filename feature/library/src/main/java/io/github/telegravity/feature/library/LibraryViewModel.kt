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
import javax.inject.Inject
import kotlin.math.roundToInt
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class LibraryTab { FAVORITES, HISTORY }

data class LibraryEntry(
    val chatId: Long,
    val messageId: Long,
    val title: String,
    val progressPercent: Int? = null,
    val kind: MediaKind? = null,
    val durationMs: Long? = null
)

data class LibraryUiState(
    val loading: Boolean = true,
    val tab: LibraryTab = LibraryTab.FAVORITES,
    val history: List<LibraryEntry> = emptyList(),
    val favorites: List<LibraryEntry> = emptyList(),
    val error: AppError? = null
) {
    val hasContent: Boolean
        get() = favorites.isNotEmpty() || history.isNotEmpty()

    /** A failure only takes over the screen when there is nothing cached to use instead. */
    val blockingError: AppError?
        get() = error?.takeUnless { hasContent }

    val visibleEntries: List<LibraryEntry>
        get() = when (tab) {
            LibraryTab.FAVORITES -> favorites
            LibraryTab.HISTORY -> history
        }
}

sealed interface LibraryAction {
    data object Refresh : LibraryAction
    data object DismissError : LibraryAction
    data class SelectTab(val tab: LibraryTab) : LibraryAction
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
        chats.observeChats()
    ) { recent, chatList ->
        val titles = chatList.associate { it.id.value to it.title }
        recent.mapNotNull { item ->
            val title = titles[item.chatId.value] ?: return@mapNotNull null
            LibraryEntry(
                chatId = item.chatId.value,
                messageId = item.messageId.value,
                title = title,
                progressPercent = (item.fraction * 100).roundToInt(),
                durationMs = item.durationMs.takeIf { it > 0 }
            )
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val favoriteEntries: Flow<List<LibraryEntry>> = accounts.account
        .flatMapLatest { info ->
            if (info == null) flowOf(emptySet<MediaKey>()) else favorites.observe(info.id)
        }
        .combine(chats.observeChats()) { keys, chatList -> keys to chatList }
        .map { (keys, chatList) ->
            val titles = chatList.associate { it.id.value to it.title }
            keys.take(FAVORITE_LIMIT).mapNotNull { key ->
                entryFor(key, titles, media)
            }
        }

    val state: StateFlow<LibraryUiState> = combine(history, favoriteEntries, local) { recent, favs, localState ->
        LibraryUiState(
            loading = localState.loading,
            tab = localState.tab,
            history = recent,
            favorites = favs,
            error = localState.error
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
            is LibraryAction.SelectTab -> local.update { it.copy(tab = action.tab) }
        }
    }

    private suspend fun entryFor(key: MediaKey, titles: Map<Long, String>, media: MediaRepository): LibraryEntry? {
        val item = when (val result = media.resolve(key)) {
            is Outcome.Success -> result.value
            is Outcome.Failure -> return null
        }
        return LibraryEntry(
            chatId = key.chatId.value,
            messageId = key.messageId.value,
            title = titles[key.chatId.value] ?: item.caption ?: item.fileName,
            kind = item.kind,
            durationMs = item.durationMs?.takeIf { it > 0 }
        )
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
        val tab: LibraryTab = LibraryTab.FAVORITES,
        val error: AppError? = null
    )

    private companion object {
        const val RECENT_LIMIT = 50
        const val FAVORITE_LIMIT = 20
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
