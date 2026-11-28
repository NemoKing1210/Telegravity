package io.github.telegravity.feature.chats

import android.text.format.DateUtils
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.telegravity.core.designsystem.component.GravityCard
import io.github.telegravity.core.designsystem.theme.GravityColors
import io.github.telegravity.core.designsystem.theme.GravityDimens
import io.github.telegravity.core.designsystem.theme.GravitySpacing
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
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(
                horizontal = GravityDimens.contentHorizontalPadding,
                vertical = GravitySpacing.xl
            )
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.chats_title),
                modifier = Modifier.testTag("chats_title"),
                style = MaterialTheme.typography.displayLarge,
                color = GravityColors.TextPrimary
            )
            Spacer(Modifier.weight(1f))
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
        FilterRow(selected = state.filter, onSelect = { onAction(ChatsAction.SelectFilter(it)) })
        Spacer(Modifier.height(GravitySpacing.lg))
        when {
            state.loading -> Message(
                title = stringResource(R.string.chats_loading),
                body = null,
                tag = "chats_loading"
            )
            state.error != null -> ErrorPane(
                message = errorText(state.error),
                onRetry = { onAction(ChatsAction.Refresh) }
            )
            state.chats.isEmpty() -> Message(
                title = stringResource(R.string.chats_empty_title),
                body = stringResource(R.string.chats_empty_body),
                tag = "chats_empty"
            )
            else -> ChatList(state, onOpenChat, onAction)
        }
    }
}

@Composable
private fun FilterRow(selected: ChatFilter, onSelect: (ChatFilter) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(GravitySpacing.sm)) {
        ChatFilter.entries.forEach { filter ->
            GravityCard(
                onClick = { onSelect(filter) },
                modifier = Modifier.testTag("chats_filter_${filter.name.lowercase()}")
            ) {
                Text(
                    text = stringResource(filter.labelRes()),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (filter == selected) GravityColors.Accent else GravityColors.TextSecondary
                )
            }
        }
    }
}

@Composable
private fun ChatList(state: ChatsUiState, onOpenChat: (ChatId) -> Unit, onAction: (ChatsAction) -> Unit) {
    LazyColumn(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("chats_list"),
        verticalArrangement = Arrangement.spacedBy(GravitySpacing.sm)
    ) {
        items(items = state.chats, key = { it.id.value }) { chat ->
            ChatRow(chat = chat, onClick = { onOpenChat(chat.id) })
        }
        if (!state.endReached) {
            item(key = "load_more") {
                Spacer(Modifier.height(GravitySpacing.sm))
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
        }
    }
}

@Composable
private fun ChatRow(chat: ChatSummary, onClick: () -> Unit) {
    GravityCard(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("chat_${chat.id.value}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = chat.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = GravityColors.TextPrimary
                )
                Spacer(Modifier.height(GravitySpacing.xs))
                Text(
                    text = stringResource(chat.kind.labelRes()),
                    style = MaterialTheme.typography.labelMedium,
                    color = GravityColors.TextSecondary
                )
            }
            chat.lastMessageAtEpochMs?.let { timestamp ->
                Text(
                    text = DateUtils.getRelativeTimeSpanString(
                        timestamp,
                        System.currentTimeMillis(),
                        DateUtils.MINUTE_IN_MILLIS
                    ).toString(),
                    style = MaterialTheme.typography.labelMedium,
                    color = GravityColors.TextSecondary
                )
            }
            if (chat.unreadCount > 0) {
                Spacer(Modifier.width(GravitySpacing.sm))
                Text(
                    text = pluralStringResource(R.plurals.chats_unread, chat.unreadCount, chat.unreadCount),
                    style = MaterialTheme.typography.labelLarge,
                    color = GravityColors.Accent
                )
            }
        }
    }
}

@Composable
private fun ErrorPane(message: String, onRetry: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(GravitySpacing.sm)) {
        Text(
            text = message,
            modifier = Modifier.testTag("chats_error"),
            style = MaterialTheme.typography.titleLarge,
            color = GravityColors.Error
        )
        GravityCard(onClick = onRetry, modifier = Modifier.testTag("chats_retry")) {
            Text(
                text = stringResource(R.string.chats_retry),
                style = MaterialTheme.typography.labelLarge,
                color = GravityColors.TextPrimary
            )
        }
    }
}

@Composable
private fun Message(title: String, body: String?, tag: String) {
    Column(modifier = Modifier.testTag(tag)) {
        Text(text = title, style = MaterialTheme.typography.titleLarge, color = GravityColors.TextPrimary)
        if (body != null) {
            Spacer(Modifier.height(GravitySpacing.xs))
            Text(text = body, style = MaterialTheme.typography.bodyLarge, color = GravityColors.TextSecondary)
        }
    }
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
