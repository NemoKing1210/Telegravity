package io.github.telegravity.feature.conversation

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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.telegravity.core.designsystem.component.GravityCard
import io.github.telegravity.core.designsystem.theme.GravityColors
import io.github.telegravity.core.designsystem.theme.GravityDimens
import io.github.telegravity.core.designsystem.theme.GravitySpacing
import io.github.telegravity.core.model.MediaItem
import io.github.telegravity.core.model.MediaKey
import io.github.telegravity.core.model.MediaKind
import io.github.telegravity.core.model.MessageSummary

@Composable
fun ConversationScreen(
    onBack: () -> Unit,
    onOpenMedia: (MediaKey) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ConversationViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ConversationContent(
        state = state,
        onAction = viewModel::onAction,
        onBack = onBack,
        onOpenMedia = onOpenMedia,
        modifier = modifier
    )
}

@Composable
fun ConversationContent(
    state: ConversationUiState,
    onAction: (ConversationAction) -> Unit,
    onBack: () -> Unit,
    onOpenMedia: (MediaKey) -> Unit,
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
        Header(state = state, onAction = onAction, onBack = onBack)
        Spacer(Modifier.height(GravitySpacing.lg))
        val selected = state.selectedMessage
        when {
            selected != null -> MessageDetails(
                message = selected,
                onClose = { onAction(ConversationAction.CloseDetails) },
                onOpenMedia = onOpenMedia
            )
            state.searchActive -> SearchPanel(state, onAction)
            state.loading -> StatusText(
                text = stringResource(R.string.conversation_loading),
                tag = "conversation_loading"
            )
            state.error != null -> ErrorPane(onRetry = { onAction(ConversationAction.Refresh) })
            else -> {
                TabRow(selected = state.tab, onAction = onAction)
                Spacer(Modifier.height(GravitySpacing.md))
                when (state.tab) {
                    ConversationTab.MESSAGES -> MessageTimeline(state, onAction, onOpenMedia)
                    ConversationTab.MEDIA -> MediaGrid(state, onOpenMedia)
                }
            }
        }
    }
}

@Composable
private fun Header(state: ConversationUiState, onAction: (ConversationAction) -> Unit, onBack: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        GravityCard(onClick = onBack, modifier = Modifier.testTag("conversation_back")) {
            Text(
                text = stringResource(R.string.conversation_back),
                style = MaterialTheme.typography.labelLarge,
                color = GravityColors.TextPrimary
            )
        }
        Spacer(Modifier.width(GravitySpacing.md))
        Text(
            text = state.title ?: stringResource(R.string.conversation_fallback_title),
            modifier = Modifier
                .weight(1f)
                .testTag("conversation_title"),
            style = MaterialTheme.typography.headlineLarge,
            color = GravityColors.TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        GravityCard(
            onClick = {
                onAction(
                    if (state.searchActive) ConversationAction.CloseSearch else ConversationAction.OpenSearch
                )
            },
            modifier = Modifier.testTag("conversation_search_toggle")
        ) {
            Text(
                text = stringResource(
                    if (state.searchActive) R.string.conversation_search_close else R.string.conversation_search
                ),
                style = MaterialTheme.typography.labelLarge,
                color = if (state.searchActive) GravityColors.Accent else GravityColors.TextPrimary
            )
        }
        Spacer(Modifier.width(GravitySpacing.sm))
        GravityCard(
            onClick = { onAction(ConversationAction.Refresh) },
            modifier = Modifier.testTag("conversation_refresh")
        ) {
            Text(
                text = stringResource(R.string.conversation_refresh),
                style = MaterialTheme.typography.labelLarge,
                color = GravityColors.TextPrimary
            )
        }
    }
}

@Composable
private fun TabRow(selected: ConversationTab, onAction: (ConversationAction) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(GravitySpacing.sm)) {
        Tab(
            label = stringResource(R.string.conversation_tab_messages),
            active = selected == ConversationTab.MESSAGES,
            tag = "conversation_tab_messages",
            onClick = { onAction(ConversationAction.SelectTab(ConversationTab.MESSAGES)) }
        )
        Tab(
            label = stringResource(R.string.conversation_tab_media),
            active = selected == ConversationTab.MEDIA,
            tag = "conversation_tab_media",
            onClick = { onAction(ConversationAction.SelectTab(ConversationTab.MEDIA)) }
        )
    }
}

@Composable
private fun Tab(label: String, active: Boolean, tag: String, onClick: () -> Unit) {
    GravityCard(onClick = onClick, modifier = Modifier.testTag(tag)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (active) GravityColors.Accent else GravityColors.TextSecondary
        )
    }
}

@Composable
private fun MessageTimeline(
    state: ConversationUiState,
    onAction: (ConversationAction) -> Unit,
    onOpenMedia: (MediaKey) -> Unit
) {
    if (state.messages.isEmpty()) {
        StatusText(text = stringResource(R.string.conversation_empty), tag = "conversation_empty")
        return
    }
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("conversation_timeline"),
        reverseLayout = true,
        verticalArrangement = Arrangement.spacedBy(GravitySpacing.md)
    ) {
        items(items = state.messages, key = { it.id.value }) { message ->
            MessageRow(
                message = message,
                onSelect = { onAction(ConversationAction.SelectMessage(message.id)) },
                onOpenMedia = onOpenMedia
            )
        }
        if (!state.endReached) {
            item(key = "older") {
                GravityCard(
                    onClick = { onAction(ConversationAction.LoadOlder) },
                    modifier = Modifier.testTag("conversation_load_older")
                ) {
                    Text(
                        text = stringResource(
                            if (state.loadingOlder) {
                                R.string.conversation_loading_older
                            } else {
                                R.string.conversation_load_older
                            }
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
private fun MessageRow(message: MessageSummary, onSelect: () -> Unit, onOpenMedia: (MediaKey) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("message_${message.id.value}"),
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
                text = relativeTime(message.dateEpochMs),
                style = MaterialTheme.typography.labelMedium,
                color = GravityColors.TextSecondary
            )
        }
        GravityCard(onClick = onSelect, modifier = Modifier.testTag("message_details_${message.id.value}")) {
            Text(
                text = message.text ?: stringResource(R.string.conversation_message_details),
                style = MaterialTheme.typography.bodyLarge,
                color = GravityColors.TextPrimary,
                maxLines = MAX_PREVIEW_LINES,
                overflow = TextOverflow.Ellipsis
            )
        }
        message.media.forEach { media ->
            MediaCard(media = media, onClick = { onOpenMedia(media.key) })
        }
    }
}

@Composable
private fun MediaGrid(state: ConversationUiState, onOpenMedia: (MediaKey) -> Unit) {
    val media = state.mediaMessages.flatMap { it.media }
    if (media.isEmpty()) {
        StatusText(text = stringResource(R.string.conversation_media_empty), tag = "conversation_media_empty")
        return
    }
    LazyVerticalGrid(
        columns = GridCells.Fixed(MEDIA_GRID_COLUMNS),
        modifier = Modifier
            .fillMaxSize()
            .testTag("conversation_media_grid"),
        verticalArrangement = Arrangement.spacedBy(GravitySpacing.md),
        horizontalArrangement = Arrangement.spacedBy(GravitySpacing.md)
    ) {
        itemsIndexed(items = media, key = { index, item -> "${item.key.messageId.value}_$index" }) { index, item ->
            GravityCard(
                onClick = { onOpenMedia(item.key) },
                modifier = Modifier.testTag("media_grid_${item.key.messageId.value}_$index")
            ) {
                Text(
                    text = item.caption ?: item.fileName,
                    style = MaterialTheme.typography.titleLarge,
                    color = GravityColors.TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(GravitySpacing.xs))
                Text(
                    text = mediaDescription(item),
                    style = MaterialTheme.typography.labelMedium,
                    color = GravityColors.TextSecondary
                )
            }
        }
    }
}

@Composable
private fun MessageDetails(message: MessageSummary, onClose: () -> Unit, onOpenMedia: (MediaKey) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("conversation_details")
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(GravitySpacing.md)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.conversation_details_title),
                modifier = Modifier
                    .weight(1f)
                    .testTag("conversation_details_title"),
                style = MaterialTheme.typography.headlineLarge,
                color = GravityColors.TextPrimary
            )
            GravityCard(
                onClick = onClose,
                modifier = Modifier.testTag("conversation_details_close")
            ) {
                Text(
                    text = stringResource(R.string.conversation_details_close),
                    style = MaterialTheme.typography.labelLarge,
                    color = GravityColors.TextPrimary
                )
            }
        }
        message.senderName?.let { sender ->
            DetailLine(stringResource(R.string.conversation_details_sender, sender), "conversation_details_sender")
        }
        DetailLine(
            text = stringResource(R.string.conversation_details_date, absoluteTime(message.dateEpochMs)),
            tag = "conversation_details_date"
        )
        message.text?.let { text ->
            Text(
                text = text,
                modifier = Modifier.testTag("conversation_details_text"),
                style = MaterialTheme.typography.bodyLarge,
                color = GravityColors.TextPrimary
            )
        }
        message.media.forEach { media ->
            MediaCard(media = media, onClick = { onOpenMedia(media.key) })
        }
    }
}

@Composable
private fun DetailLine(text: String, tag: String) {
    Text(
        text = text,
        modifier = Modifier.testTag(tag),
        style = MaterialTheme.typography.labelLarge,
        color = GravityColors.TextSecondary
    )
}

@Composable
private fun MediaCard(media: MediaItem, onClick: () -> Unit) {
    GravityCard(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("media_${media.key.messageId.value}")
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = media.caption ?: media.fileName,
                    style = MaterialTheme.typography.titleLarge,
                    color = GravityColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(GravitySpacing.xs))
                Text(
                    text = mediaDescription(media),
                    style = MaterialTheme.typography.labelMedium,
                    color = GravityColors.TextSecondary
                )
            }
        }
    }
}

@Composable
private fun StatusText(text: String, tag: String) {
    Text(
        text = text,
        modifier = Modifier.testTag(tag),
        style = MaterialTheme.typography.titleLarge,
        color = GravityColors.TextPrimary
    )
}

private fun relativeTime(epochMs: Long): String = DateUtils.getRelativeTimeSpanString(
    epochMs,
    System.currentTimeMillis(),
    DateUtils.MINUTE_IN_MILLIS
).toString()

@Composable
private fun absoluteTime(epochMs: Long): String = DateUtils.formatDateTime(
    LocalContext.current,
    epochMs,
    DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_TIME or DateUtils.FORMAT_ABBREV_ALL
)

@Composable
private fun mediaDescription(media: MediaItem): String {
    val kind = stringResource(media.kind.labelRes())
    val duration = media.durationMs?.takeIf { it > 0 }?.let {
        DateUtils.formatElapsedTime(it / 1000L)
    }
    return if (duration == null) kind else stringResource(R.string.conversation_media_meta, kind, duration)
}

@Composable
private fun ErrorPane(onRetry: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(GravitySpacing.sm)) {
        Text(
            text = stringResource(R.string.conversation_error),
            modifier = Modifier.testTag("conversation_error"),
            style = MaterialTheme.typography.titleLarge,
            color = GravityColors.Error
        )
        GravityCard(onClick = onRetry, modifier = Modifier.testTag("conversation_retry")) {
            Text(
                text = stringResource(R.string.conversation_retry),
                style = MaterialTheme.typography.labelLarge,
                color = GravityColors.TextPrimary
            )
        }
    }
}

private fun MediaKind.labelRes(): Int = when (this) {
    MediaKind.PHOTO -> R.string.conversation_media_photo
    MediaKind.VIDEO -> R.string.conversation_media_video
    MediaKind.AUDIO -> R.string.conversation_media_audio
    MediaKind.DOCUMENT -> R.string.conversation_media_document
    MediaKind.UNKNOWN -> R.string.conversation_media_document
}

private const val MAX_PREVIEW_LINES = 3
private const val MEDIA_GRID_COLUMNS = 4
