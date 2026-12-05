package io.github.telegravity.feature.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.telegravity.core.domain.ChatRepository
import io.github.telegravity.core.model.ChatSummary
import javax.inject.Inject
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn

data class SearchUiState(
    val query: String = "",
    val results: List<ChatSummary> = emptyList(),
    val searching: Boolean = false
) {
    private val trimmed: String
        get() = query.trim()

    val hasQuery: Boolean
        get() = query.isNotEmpty()

    val showHint: Boolean
        get() = trimmed.isEmpty()

    val showShortHint: Boolean
        get() = trimmed.length in 1 until MIN_QUERY_LENGTH
}

sealed interface SearchAction {
    data class QueryChanged(val value: String) : SearchAction
    data object Clear : SearchAction
}

@HiltViewModel
class SearchViewModel @Inject constructor(
    chats: ChatRepository
) : ViewModel() {

    private val query = MutableStateFlow("")

    @OptIn(FlowPreview::class)
    val state: StateFlow<SearchUiState> = combine(
        query.map(::normalizeTitle)
            .distinctUntilChanged { previous, next -> previous.equals(next, ignoreCase = true) }
            .debounce(DEBOUNCE_MS)
            .onStart { emit("") },
        chats.observeChats(),
        query
    ) { debounced, allChats, raw ->
        val normalized = normalizeTitle(raw)
        val sameQuery = normalized.equals(debounced, ignoreCase = true)
        val pending = normalized.length >= MIN_QUERY_LENGTH && !sameQuery
        SearchUiState(
            query = raw,
            // A pending query never keeps the previous query's rows selectable.
            results = if (sameQuery) resultsFor(debounced, allChats) else emptyList(),
            searching = pending
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = SearchUiState()
    )

    fun onAction(action: SearchAction) {
        when (action) {
            is SearchAction.QueryChanged -> query.value = action.value
            SearchAction.Clear -> query.value = ""
        }
    }

    private fun resultsFor(debounced: String, allChats: List<ChatSummary>): List<ChatSummary> {
        if (debounced.length < MIN_QUERY_LENGTH) {
            return emptyList()
        }
        val words = debounced.split(' ')
        return allChats.asSequence()
            .mapNotNull { chat ->
                val title = normalizeTitle(chat.title)
                val rank = when {
                    title.equals(debounced, ignoreCase = true) -> MatchRank.EXACT
                    title.startsWith(debounced, ignoreCase = true) -> MatchRank.PREFIX
                    title.contains(debounced, ignoreCase = true) -> MatchRank.PHRASE
                    words.all { title.contains(it, ignoreCase = true) } -> MatchRank.WORDS
                    else -> return@mapNotNull null
                }
                TitleMatch(chat, title.lowercase(), rank)
            }
            .sortedWith(compareBy<TitleMatch> { it.rank }.thenBy { it.title }.thenBy { it.chat.id.value })
            .take(RESULT_LIMIT)
            .map(TitleMatch::chat)
            .toList()
    }

    private enum class MatchRank { EXACT, PREFIX, PHRASE, WORDS }

    private data class TitleMatch(val chat: ChatSummary, val title: String, val rank: MatchRank)

    private companion object {
        const val DEBOUNCE_MS = 300L
        const val RESULT_LIMIT = 50
        const val STOP_TIMEOUT_MS = 5_000L
    }
}

internal const val MIN_QUERY_LENGTH = 2

private val titleSpacing = Regex("[\\p{Z}\\s]+")

private fun normalizeTitle(title: String): String = title.replace(titleSpacing, " ").trim()
