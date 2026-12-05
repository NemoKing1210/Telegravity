package io.github.telegravity.feature.conversation

import android.text.format.DateUtils
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.telegravity.core.designsystem.component.GravityCard
import io.github.telegravity.core.designsystem.component.GravityFocusMemory
import io.github.telegravity.core.designsystem.component.GravityFocusSurface
import io.github.telegravity.core.designsystem.component.GravityQueryInput
import io.github.telegravity.core.designsystem.component.GravitySwitch
import io.github.telegravity.core.designsystem.theme.GravityColors
import io.github.telegravity.core.designsystem.theme.GravitySpacing
import io.github.telegravity.core.model.MessageSummary

/** In-chat message search: the field, the query states and the result list. */
@Composable
internal fun SearchPanel(
    state: ConversationUiState,
    onAction: (ConversationAction) -> Unit,
    focusMemory: GravityFocusMemory
) {
    val fieldFocus = remember { FocusRequester() }
    val listState = rememberLazyListState()
    LaunchedEffect(Unit) {
        if (focusMemory.key != null && state.searchResults.isNotEmpty()) {
            focusMemory.restore(listState, state.searchResults.map { it.id.value.toString() })
        } else {
            fieldFocus.requestFocus()
        }
    }
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(GravitySpacing.md)) {
        Text(
            text = stringResource(R.string.conversation_search_title),
            modifier = Modifier.testTag("conversation_search_title"),
            style = MaterialTheme.typography.headlineLarge,
            color = GravityColors.TextPrimary
        )
        Text(
            text = stringResource(R.string.conversation_search_label),
            style = MaterialTheme.typography.labelLarge,
            color = GravityColors.TextSecondary
        )
        SearchField(
            query = state.searchQuery,
            focusRequester = fieldFocus,
            onQueryChange = {
                focusMemory.clear()
                onAction(ConversationAction.SearchQueryChanged(it))
            }
        )
        GravitySwitch(
            label = stringResource(R.string.conversation_search_media_only),
            checked = state.searchMediaOnly,
            onCheckedChange = {
                focusMemory.clear()
                onAction(ConversationAction.ToggleSearchMediaOnly)
            },
            modifier = Modifier.testTag("conversation_search_media_filter")
        )
        when {
            state.searchQuery.trim().length < MIN_SEARCH_LENGTH -> SearchStatus(
                text = stringResource(R.string.conversation_search_hint),
                tag = "conversation_search_hint"
            )
            state.searching -> SearchStatus(
                text = stringResource(R.string.conversation_searching),
                tag = "conversation_search_progress"
            )
            state.searchError != null -> SearchStatus(
                text = stringResource(R.string.conversation_search_error),
                tag = "conversation_search_error"
            )
            state.searchResults.isEmpty() -> SearchStatus(
                text = stringResource(R.string.conversation_search_empty),
                tag = "conversation_search_empty"
            )
            else -> LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("conversation_search_results"),
                verticalArrangement = Arrangement.spacedBy(GravitySpacing.md)
            ) {
                itemsIndexed(
                    items = state.searchResults,
                    key = { _, message -> message.id.value.toString() }
                ) { index, message ->
                    SearchResultRow(
                        message = message,
                        onSelect = { onAction(ConversationAction.SelectMessage(message.id)) },
                        modifier = focusMemory.focused(message.id.value.toString(), index)
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchField(query: String, focusRequester: FocusRequester, onQueryChange: (String) -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val label = stringResource(R.string.conversation_search_label)
    GravityFocusSurface(
        focused = focused,
        background = GravityColors.SurfaceElevated,
        modifier = Modifier
            .fillMaxWidth()
            .focusRequester(focusRequester)
    ) {
        GravityQueryInput(
            query = query,
            label = label,
            onQueryChange = onQueryChange,
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { focused = it.isFocused }
                .padding(horizontal = GravitySpacing.md, vertical = GravitySpacing.sm)
                .testTag(SEARCH_INPUT_TAG),
            placeholder = stringResource(R.string.conversation_search_placeholder)
        )
    }
}

@Composable
private fun SearchResultRow(message: MessageSummary, onSelect: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(GravitySpacing.xs)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            message.senderName?.let { sender ->
                Text(
                    text = sender,
                    style = MaterialTheme.typography.labelLarge,
                    color = GravityColors.Accent
                )
                Spacer(Modifier.width(GravitySpacing.sm))
            }
            Text(
                text = searchRelativeTime(message.dateEpochMs),
                style = MaterialTheme.typography.labelMedium,
                color = GravityColors.TextSecondary
            )
        }
        GravityCard(onClick = onSelect, modifier = modifier.testTag("search_result_${message.id.value}")) {
            Text(
                text = message.text ?: stringResource(R.string.conversation_search_media_match),
                style = MaterialTheme.typography.bodyLarge,
                color = GravityColors.TextPrimary,
                maxLines = SEARCH_PREVIEW_LINES,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SearchStatus(text: String, tag: String) {
    Text(
        text = text,
        modifier = Modifier.testTag(tag),
        style = MaterialTheme.typography.titleLarge,
        color = GravityColors.TextPrimary
    )
}

private fun searchRelativeTime(epochMs: Long): String = DateUtils.getRelativeTimeSpanString(
    epochMs,
    System.currentTimeMillis(),
    DateUtils.MINUTE_IN_MILLIS
).toString()

private const val MIN_SEARCH_LENGTH = 2
private const val SEARCH_PREVIEW_LINES = 3
internal const val SEARCH_INPUT_TAG = "conversation_search_input"
