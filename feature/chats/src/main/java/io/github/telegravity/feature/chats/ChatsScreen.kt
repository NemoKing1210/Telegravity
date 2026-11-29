package io.github.telegravity.feature.chats

import android.text.format.DateUtils
import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.telegravity.core.designsystem.R as DsR
import io.github.telegravity.core.designsystem.component.GravityCard
import io.github.telegravity.core.designsystem.component.GravityChip
import io.github.telegravity.core.designsystem.component.GravityListRow
import io.github.telegravity.core.designsystem.component.GravityStatePane
import io.github.telegravity.core.designsystem.component.GravityStatusTone
import io.github.telegravity.core.designsystem.component.chatInitials
import io.github.telegravity.core.designsystem.component.rememberGravityFocusMemory
import io.github.telegravity.core.designsystem.theme.GravityColors
import io.github.telegravity.core.designsystem.theme.GravitySpacing
import io.github.telegravity.core.designsystem.theme.currentGravityMetrics
import io.github.telegravity.core.model.AppError
import io.github.telegravity.core.model.ChatFilter
import io.github.telegravity.core.model.ChatId
import io.github.telegravity.core.model.ChatKind
import io.github.telegravity.core.model.ChatSummary

@Composable
fun ChatsScreen(
    onOpenChat: (ChatId) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ChatsViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ChatsContent(
        state = state,
        onAction = viewModel::onAction,
        onOpenChat = onOpenChat,
        modifier = modifier
    )
}

@Composable
fun ChatsContent(
    state: ChatsUiState,
    onAction: (ChatsAction) -> Unit,
    onOpenChat: (ChatId) -> Unit,
    modifier: Modifier = Modifier
) {
    val metrics = currentGravityMetrics(railVisible = true)
    val selectedFilterFocus = remember { FocusRequester() }
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(
                horizontal = metrics.contentHorizontalPadding,
                vertical = metrics.contentVerticalPadding
            )
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.chats_title),
                modifier = Modifier
                    .weight(1f)
                    .testTag("chats_title"),
                style = MaterialTheme.typography.displayLarge,
                color = GravityColors.TextPrimary
            )
            GravityCard(
                onClick = { onAction(ChatsAction.Refresh) },
                modifier = Modifier.testTag("chats_refresh")
            ) {
                Text(
                    text = stringResource(R.string.chats_refresh),
                    style = MaterialTheme.typography.labelLarge,
                    color = GravityColors.TextPrimary
                )
            }
        }
        Spacer(Modifier.height(GravitySpacing.lg))
        FilterRow(
            selected = state.filter,
            selectedFocus = selectedFilterFocus,
            onSelect = { onAction(ChatsAction.SelectFilter(it)) }
        )
        Spacer(Modifier.height(GravitySpacing.md))
        when {
            state.loading && !state.hasChats -> GravityStatePane(
                title = stringResource(R.string.chats_loading),
                modifier = Modifier.testTag("chats_loading")
            )
            state.blockingError != null -> GravityStatePane(
                title = errorText(state.blockingError),
                modifier = Modifier.testTag("chats_error"),
                tone = GravityStatusTone.ERROR,
                actionLabel = stringResource(R.string.chats_retry),
                onAction = { onAction(ChatsAction.Refresh) },
                actionModifier = Modifier.testTag("chats_retry")
            )
            !state.hasChats -> EmptyChats(
                filter = state.filter,
                selectedFilterFocus = selectedFilterFocus,
                onShowAll = { onAction(ChatsAction.SelectFilter(ChatFilter.ALL)) }
            )
            else -> ChatList(
                state = state,
                selectedFilterFocus = selectedFilterFocus,
                onAction = onAction,
                onOpenChat = onOpenChat
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FilterRow(selected: ChatFilter, selectedFocus: FocusRequester, onSelect: (ChatFilter) -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(GravitySpacing.sm),
        verticalArrangement = Arrangement.spacedBy(GravitySpacing.sm)
    ) {
        ChatFilter.entries.forEach { filter ->
            GravityChip(
                label = stringResource(filter.labelRes()),
                selected = filter == selected,
                onClick = { onSelect(filter) },
                modifier = Modifier
                    .then(if (filter == selected) Modifier.focusRequester(selectedFocus) else Modifier)
                    .testTag("chats_filter_${filter.name.lowercase()}")
            )
        }
    }
}

/**
 * Rows keep the same geometry as global Search. The whole row opens the chat, so there is one
 * focusable target per chat and the unread count never traps focus on its own.
 */
@Composable
private fun ChatList(
    state: ChatsUiState,
    selectedFilterFocus: FocusRequester,
    onAction: (ChatsAction) -> Unit,
    onOpenChat: (ChatId) -> Unit
) {
    val listState = rememberLazyListState()
    val focusMemory = rememberGravityFocusMemory()
    var focusRequested by remember { mutableStateOf(false) }
    val ids = state.chats.map { it.id.value.toString() }

    LaunchedEffect(ids, state.filter) {
        if (!focusRequested) {
            focusRequested = true
            if (focusMemory.key != null) {
                focusMemory.restore(listState, ids)
            } else {
                // Default target: the active filter, so Up/Down has a documented origin.
                runCatching { selectedFilterFocus.requestFocus() }
            }
        }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .testTag("chats_list"),
        verticalArrangement = Arrangement.spacedBy(GravitySpacing.sm),
        contentPadding = PaddingValues(bottom = GravitySpacing.lg)
    ) {
        itemsIndexed(items = state.chats, key = { _, chat -> chat.id.value.toString() }) { index, chat ->
            ChatRow(
                chat = chat,
                onClick = { onOpenChat(chat.id) },
                modifier = Modifier
                    .then(focusMemory.focused(chat.id.value.toString(), index))
                    .testTag("chat_${chat.id.value}")
            )
        }
        item(key = "load_more") {
            LoadMoreRow(state = state, onAction = onAction)
        }
    }
}

@Composable
private fun ChatRow(chat: ChatSummary, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val initials = chatInitials(chat.title)
    GravityListRow(
        title = chat.title,
        onClick = onClick,
        modifier = modifier,
        supportingText = metaText(chat),
        trailingText = if (chat.unreadCount > 0) {
            pluralStringResource(R.plurals.chats_unread, chat.unreadCount, chat.unreadCount)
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
    return if (time == null) kind else stringResource(R.string.chats_row_meta, kind, time)
}

@Composable
private fun LoadMoreRow(state: ChatsUiState, onAction: (ChatsAction) -> Unit) {
    if (!state.showLoadMore) {
        return
    }
    if (state.pageError != null) {
        GravityCard(
            onClick = { onAction(ChatsAction.LoadMore) },
            modifier = Modifier.testTag("chats_retry_load_more")
        ) {
            Column {
                Text(
                    text = stringResource(R.string.chats_page_error),
                    style = MaterialTheme.typography.labelMedium,
                    color = GravityColors.Warning
                )
                Text(
                    text = stringResource(R.string.chats_retry_load_more),
                    style = MaterialTheme.typography.labelLarge,
                    color = GravityColors.TextPrimary
                )
            }
        }
        return
    }
    GravityCard(
        onClick = { onAction(ChatsAction.LoadMore) },
        modifier = Modifier.testTag("chats_load_more")
    ) {
        Text(
            text = stringResource(
                if (state.loadingMore) R.string.chats_loading_more else R.string.chats_load_more
            ),
            style = MaterialTheme.typography.labelLarge,
            color = GravityColors.TextPrimary
        )
    }
}

@Composable
private fun EmptyChats(filter: ChatFilter, selectedFilterFocus: FocusRequester, onShowAll: () -> Unit) {
    LaunchedEffect(filter) {
        selectedFilterFocus.requestFocus()
    }
    if (filter == ChatFilter.ALL) {
        GravityStatePane(
            title = stringResource(R.string.chats_empty_title),
            body = stringResource(R.string.chats_empty_body),
            modifier = Modifier.testTag("chats_empty")
        )
        return
    }
    GravityStatePane(
        title = stringResource(R.string.chats_empty_filter_title),
        body = stringResource(R.string.chats_empty_filter_body),
        modifier = Modifier.testTag("chats_empty"),
        actionLabel = stringResource(R.string.chats_show_all),
        onAction = onShowAll,
        actionModifier = Modifier.testTag("chats_show_all")
    )
}

@Composable
private fun errorText(error: AppError?): String = when (error) {
    is AppError.Network -> stringResource(R.string.chats_error_network)
    is AppError.RateLimit -> stringResource(
        R.string.chats_error_rate_limit,
        error.retryAfterSeconds
    )
    is AppError.Configuration -> stringResource(R.string.chats_error_configuration)
    else -> stringResource(R.string.chats_error_generic)
}

private fun ChatFilter.labelRes(): Int = when (this) {
    ChatFilter.ALL -> R.string.chats_filter_all
    ChatFilter.CHANNELS -> R.string.chats_filter_channels
    ChatFilter.GROUPS -> R.string.chats_filter_groups
    ChatFilter.PRIVATE -> R.string.chats_filter_private
    ChatFilter.ARCHIVED -> R.string.chats_filter_archived
}

private fun ChatKind.labelRes(): Int = when (this) {
    ChatKind.CHANNEL -> R.string.chats_kind_channel
    ChatKind.GROUP -> R.string.chats_kind_group
    ChatKind.PRIVATE -> R.string.chats_kind_private
    ChatKind.SAVED_MESSAGES -> R.string.chats_kind_saved
    ChatKind.UNKNOWN -> R.string.chats_kind_unknown
}

@DrawableRes
private fun ChatKind.iconRes(): Int = when (this) {
    ChatKind.CHANNEL -> DsR.drawable.gravity_ic_channel
    ChatKind.GROUP -> DsR.drawable.gravity_ic_group
    ChatKind.PRIVATE -> DsR.drawable.gravity_ic_private
    ChatKind.SAVED_MESSAGES -> DsR.drawable.gravity_ic_saved
    ChatKind.UNKNOWN -> DsR.drawable.gravity_ic_private
}
