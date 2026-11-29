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
        query.debounce(DEBOUNCE_MS).map { it.trim() }.onStart { emit("") },
        chats.observeChats(),
        query
    ) { debounced, allChats, raw ->
        val trimmed = raw.trim()
        val pending = trimmed.length >= MIN_QUERY_LENGTH && trimmed != debounced
        SearchUiState(
            query = raw,
            // A pending query never keeps the previous query's rows selectable.
            results = if (trimmed == debounced) resultsFor(debounced, allChats) else emptyList(),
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
        return allChats
            .filter { it.title.contains(debounced, ignoreCase = true) }
            .sortedBy { it.title.lowercase() }
            .take(RESULT_LIMIT)
    }

    private companion object {
        const val DEBOUNCE_MS = 300L
        const val RESULT_LIMIT = 50
        const val STOP_TIMEOUT_MS = 5_000L
    }
}

internal const val MIN_QUERY_LENGTH = 2
