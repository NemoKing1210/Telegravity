package io.github.telegravity.feature.search

import android.text.format.DateUtils
import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.telegravity.core.designsystem.R as DsR
import io.github.telegravity.core.designsystem.component.GravityCard
import io.github.telegravity.core.designsystem.component.GravityFocusMemory
import io.github.telegravity.core.designsystem.component.GravityFocusSurface
import io.github.telegravity.core.designsystem.component.GravityListRow
import io.github.telegravity.core.designsystem.component.GravityQueryInput
import io.github.telegravity.core.designsystem.component.chatInitials
import io.github.telegravity.core.designsystem.component.rememberGravityFocusMemory
import io.github.telegravity.core.designsystem.theme.GravityColors
import io.github.telegravity.core.designsystem.theme.GravityDimens
import io.github.telegravity.core.designsystem.theme.GravitySpacing
import io.github.telegravity.core.designsystem.theme.currentGravityMetrics
import io.github.telegravity.core.model.ChatId
import io.github.telegravity.core.model.ChatKind
import io.github.telegravity.core.model.ChatSummary

@Composable
fun SearchScreen(
    onOpenChat: (ChatId) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SearchViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    SearchContent(
        state = state,
        onAction = viewModel::onAction,
        onOpenChat = onOpenChat,
        modifier = modifier
    )
}

@Composable
fun SearchContent(
    state: SearchUiState,
    onAction: (SearchAction) -> Unit,
    onOpenChat: (ChatId) -> Unit,
    modifier: Modifier = Modifier
) {
    val metrics = currentGravityMetrics(railVisible = true)
    val fieldFocus = remember { FocusRequester() }
    // Kept above the results so returning from a chat can put focus back on the result row.
    val focusMemory = rememberGravityFocusMemory()
    // Entry focus sits in the field so the remote can type immediately, unless the user is
    // coming back to results they had already focused.
    LaunchedEffect(Unit) {
        if (focusMemory.key !in state.results.map { it.id.value.toString() }) {
            runCatching { fieldFocus.requestFocus() }
        }
    }
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(
                horizontal = metrics.contentHorizontalPadding,
                vertical = metrics.contentVerticalPadding
            )
    ) {
        Text(
            text = stringResource(R.string.search_title),
            modifier = Modifier.testTag("search_title"),
            style = MaterialTheme.typography.displayLarge,
            color = GravityColors.TextPrimary
        )
        Spacer(Modifier.height(GravitySpacing.lg))
        Text(
            text = stringResource(R.string.search_field_label),
            style = MaterialTheme.typography.labelLarge,
            color = GravityColors.TextSecondary
        )
        Spacer(Modifier.height(GravitySpacing.sm))
        SearchField(
            state = state,
            focusRequester = fieldFocus,
            onValueChange = {
                focusMemory.clear()
                onAction(SearchAction.QueryChanged(it))
            },
            onClear = {
                focusMemory.clear()
                onAction(SearchAction.Clear)
                runCatching { fieldFocus.requestFocus() }
            }
        )
        Spacer(Modifier.height(GravitySpacing.lg))
        when {
            state.showHint -> Hint(stringResource(R.string.search_hint), "search_hint")
            state.showShortHint -> Hint(stringResource(R.string.search_short), "search_short")
            state.searching -> Hint(stringResource(R.string.search_searching), "search_hint")
            state.results.isEmpty() -> Hint(stringResource(R.string.search_no_results), "search_hint")
            else -> Results(state, onOpenChat, focusMemory)
        }
    }
}

@Composable
private fun SearchField(
    state: SearchUiState,
    focusRequester: FocusRequester,
    onValueChange: (String) -> Unit,
    onClear: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val label = stringResource(R.string.search_field_label)
    GravityFocusSurface(
        focused = focused,
        background = GravityColors.SurfaceElevated,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Icon(
                painter = painterResource(DsR.drawable.gravity_ic_search),
                contentDescription = null,
                tint = GravityColors.TextSecondary,
                modifier = Modifier
                    .padding(start = GravitySpacing.md)
                    .width(GravityDimens.iconSize)
            )
            GravityQueryInput(
                query = state.query,
                label = label,
                onQueryChange = onValueChange,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = GravitySpacing.md, vertical = GravitySpacing.sm)
                    .focusRequester(focusRequester)
                    .onFocusChanged { focused = it.isFocused }
                    .testTag("search_field")
            )
            if (state.hasQuery) {
                GravityCard(
                    onClick = onClear,
                    modifier = Modifier
                        .padding(end = GravitySpacing.sm)
                        .testTag("search_clear")
                ) {
                    Text(
                        text = stringResource(R.string.search_clear),
                        style = MaterialTheme.typography.labelLarge,
                        color = GravityColors.TextPrimary
                    )
                }
            }
        }
    }
}

/**
 * Results use the same row geometry as Chats, so a title, its type and the trailing unread count
 * read the same way in both places. Stale rows never render while a query is pending.
 */
@Composable
private fun Results(state: SearchUiState, onOpenChat: (ChatId) -> Unit, focusMemory: GravityFocusMemory) {
    val listState = rememberLazyListState()
    val keys = state.results.map { it.id.value.toString() }
    var restored by remember { mutableStateOf(false) }
    LaunchedEffect(keys) {
        if (!restored && keys.isNotEmpty()) {
            restored = true
            if (focusMemory.key in keys) {
                focusMemory.restore(listState, keys)
            }
        }
    }
    Column {
        Text(
            text = pluralStringResource(R.plurals.search_results, state.results.size, state.results.size),
            modifier = Modifier.testTag("search_results_count"),
            style = MaterialTheme.typography.labelLarge,
            color = GravityColors.TextSecondary
        )
        Spacer(Modifier.height(GravitySpacing.sm))
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("search_results"),
            verticalArrangement = Arrangement.spacedBy(GravitySpacing.sm),
            contentPadding = PaddingValues(bottom = GravitySpacing.lg)
        ) {
            itemsIndexed(items = state.results, key = { _, chat -> chat.id.value.toString() }) { index, chat ->
                ResultRow(
                    chat = chat,
                    onClick = { onOpenChat(chat.id) },
                    modifier = Modifier
                        .then(focusMemory.focused(chat.id.value.toString(), index))
                        .testTag("search_result_${chat.id.value}")
                )
            }
        }
    }
}

@Composable
private fun ResultRow(chat: ChatSummary, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val initials = chatInitials(chat.title)
    GravityListRow(
        title = chat.title,
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        supportingText = metaText(chat),
        trailingText = if (chat.unreadCount > 0) {
            pluralStringResource(R.plurals.search_unread, chat.unreadCount, chat.unreadCount)
        } else {
            null
        },
        leadingIconRes = if (initials.isEmpty()) chat.kind.iconRes() else null,
        leadingLabel = initials.takeIf { it.isNotEmpty() }
    )
}

@Composable
private fun metaText(chat: ChatSummary): String {
    val kind = stringResource(chat.kind.labelRes())
    val time = chat.lastMessageAtEpochMs?.let {
        DateUtils.getRelativeTimeSpanString(
            it,
            System.currentTimeMillis(),
            DateUtils.MINUTE_IN_MILLIS
        ).toString()
    }
    return if (time == null) kind else stringResource(R.string.search_row_meta, kind, time)
}

@Composable
private fun Hint(text: String, tag: String) {
    Text(
        text = text,
        modifier = Modifier.testTag(tag),
        style = MaterialTheme.typography.titleLarge,
        color = GravityColors.TextSecondary
    )
}

private fun ChatKind.labelRes(): Int = when (this) {
    ChatKind.CHANNEL -> R.string.search_kind_channel
    ChatKind.GROUP -> R.string.search_kind_group
    ChatKind.PRIVATE -> R.string.search_kind_private
    ChatKind.SAVED_MESSAGES -> R.string.search_kind_saved
    ChatKind.UNKNOWN -> R.string.search_kind_unknown
}

@DrawableRes
private fun ChatKind.iconRes(): Int = when (this) {
    ChatKind.CHANNEL -> DsR.drawable.gravity_ic_channel
    ChatKind.GROUP -> DsR.drawable.gravity_ic_group
    ChatKind.PRIVATE -> DsR.drawable.gravity_ic_private
    ChatKind.SAVED_MESSAGES -> DsR.drawable.gravity_ic_saved
    ChatKind.UNKNOWN -> DsR.drawable.gravity_ic_private
}
