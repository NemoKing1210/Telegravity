package io.github.telegravity.feature.conversation

import android.text.format.DateUtils
import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.telegravity.core.designsystem.R as DsR
import io.github.telegravity.core.designsystem.component.GravityCard
import io.github.telegravity.core.designsystem.component.GravityChip
import io.github.telegravity.core.designsystem.component.GravityFocusMemory
import io.github.telegravity.core.designsystem.component.GravityMediaTile
import io.github.telegravity.core.designsystem.component.GravityStatePane
import io.github.telegravity.core.designsystem.component.GravityStatusTone
import io.github.telegravity.core.designsystem.component.rememberGravityFocusMemory
import io.github.telegravity.core.designsystem.theme.GravityColors
import io.github.telegravity.core.designsystem.theme.GravityDimens
import io.github.telegravity.core.designsystem.theme.GravitySpacing
import io.github.telegravity.core.designsystem.theme.currentGravityMetrics
import io.github.telegravity.core.model.ChatKind
import io.github.telegravity.core.model.MediaItem
import io.github.telegravity.core.model.MediaKey
import io.github.telegravity.core.model.MediaKind
import io.github.telegravity.core.model.MessageSummary
import kotlinx.coroutines.launch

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
    val metrics = currentGravityMetrics(railVisible = false)
    val searchLauncher = remember { FocusRequester() }
    val searchMemory = rememberGravityFocusMemory()
    var returningFromSearch by remember { mutableStateOf(false) }
    val closeSearch = {
        searchMemory.clear()
        returningFromSearch = true
        onAction(ConversationAction.CloseSearch)
    }
    LaunchedEffect(state.searchActive) {
        if (!state.searchActive && returningFromSearch) {
            searchLauncher.requestFocus()
            returningFromSearch = false
        }
    }
    val goBack = {
        when {
            state.selectedMessageId != null -> onAction(ConversationAction.CloseDetails)
            state.searchActive -> closeSearch()
            else -> onBack()
        }
    }
    BackHandler(onBack = goBack)
    // Hoisted above the tab content so closing details can restore the row the user left; the
    // timeline and the media grid are disposed while details are open.
    val messagesMemory = rememberGravityFocusMemory()
    val mediaMemory = rememberGravityFocusMemory()
    val tabMemory = if (state.tab == ConversationTab.MESSAGES) messagesMemory else mediaMemory
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(
                horizontal = metrics.contentHorizontalPadding,
                vertical = metrics.contentVerticalPadding
            )
    ) {
        Header(
            state = state,
            searchLauncher = searchLauncher,
            onBack = goBack,
            onOpenSearch = { onAction(ConversationAction.OpenSearch) },
            onCloseSearch = closeSearch
        )
        Spacer(Modifier.height(GravitySpacing.lg))
        val selected = state.selectedMessage
        when {
            selected != null -> MessageDetails(
                message = selected,
                onClose = { onAction(ConversationAction.CloseDetails) },
                onOpenMedia = onOpenMedia
            )
            state.searchActive -> SearchPanel(state, onAction, searchMemory)
            state.loading && state.messages.isEmpty() -> GravityStatePane(
                title = stringResource(R.string.conversation_loading),
                modifier = Modifier.testTag("conversation_loading")
            )
            state.error != null && state.messages.isEmpty() -> GravityStatePane(
                title = stringResource(R.string.conversation_error),
                modifier = Modifier.testTag("conversation_error"),
                tone = GravityStatusTone.ERROR,
                actionLabel = stringResource(R.string.conversation_retry),
                onAction = { onAction(ConversationAction.Refresh) },
                actionModifier = Modifier.testTag("conversation_retry")
            )
            else -> {
                TabRow(
                    selected = state.tab,
                    onAction = onAction,
                    requestFocus = tabMemory.key == null && !returningFromSearch
                )
                Spacer(Modifier.height(GravitySpacing.md))
                when (state.tab) {
                    ConversationTab.MESSAGES -> MessageTimeline(state, onAction, messagesMemory, !returningFromSearch)
                    ConversationTab.MEDIA -> MediaGrid(state, onOpenMedia, mediaMemory, !returningFromSearch)
                }
            }
        }
    }
}

@Composable
private fun Header(
    state: ConversationUiState,
    searchLauncher: FocusRequester,
    onBack: () -> Unit,
    onOpenSearch: () -> Unit,
    onCloseSearch: () -> Unit
) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        GravityCard(
            onClick = onBack,
            modifier = Modifier.testTag("conversation_back")
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    painter = painterResource(DsR.drawable.gravity_ic_back),
                    contentDescription = null,
                    tint = GravityColors.TextPrimary,
                    modifier = Modifier.width(GravityDimens.iconSize)
                )
                Spacer(Modifier.width(GravitySpacing.sm))
                Text(
                    text = stringResource(R.string.conversation_back),
                    style = MaterialTheme.typography.labelLarge,
                    color = GravityColors.TextPrimary
                )
            }
        }
        Spacer(Modifier.width(GravitySpacing.md))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = state.title ?: stringResource(R.string.conversation_fallback_title),
                modifier = Modifier.testTag("conversation_title"),
                style = MaterialTheme.typography.headlineLarge,
                color = GravityColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            state.chat?.let { chat ->
                Text(
                    text = stringResource(chat.kind.labelRes()),
                    modifier = Modifier.testTag("conversation_type"),
                    style = MaterialTheme.typography.labelMedium,
                    color = GravityColors.TextSecondary
                )
            }
        }
        GravityCard(
            onClick = if (state.searchActive) onCloseSearch else onOpenSearch,
            modifier = Modifier.focusRequester(searchLauncher).testTag("conversation_search_toggle")
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    painter = painterResource(DsR.drawable.gravity_ic_search),
                    contentDescription = null,
                    tint = if (state.searchActive) GravityColors.Accent else GravityColors.TextPrimary,
                    modifier = Modifier.width(GravityDimens.iconSize)
                )
                Spacer(Modifier.width(GravitySpacing.sm))
                Text(
                    text = stringResource(
                        if (state.searchActive) {
                            R.string.conversation_search_close
                        } else {
                            R.string.conversation_search
                        }
                    ),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (state.searchActive) GravityColors.Accent else GravityColors.TextPrimary
                )
            }
        }
    }
}

@Composable
private fun TabRow(selected: ConversationTab, onAction: (ConversationAction) -> Unit, requestFocus: Boolean) {
    val messagesFocus = remember { FocusRequester() }
    val mediaFocus = remember { FocusRequester() }
    LaunchedEffect(selected) {
        if (requestFocus) {
            if (selected == ConversationTab.MESSAGES) {
                messagesFocus.requestFocus()
            } else {
                mediaFocus.requestFocus()
            }
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(GravitySpacing.sm)) {
        GravityChip(
            label = stringResource(R.string.conversation_tab_messages),
            selected = selected == ConversationTab.MESSAGES,
            onClick = { onAction(ConversationAction.SelectTab(ConversationTab.MESSAGES)) },
            modifier = Modifier
                .focusRequester(messagesFocus)
                .testTag("conversation_tab_messages")
        )
        GravityChip(
            label = stringResource(R.string.conversation_tab_media),
            selected = selected == ConversationTab.MEDIA,
            onClick = { onAction(ConversationAction.SelectTab(ConversationTab.MEDIA)) },
            modifier = Modifier
                .focusRequester(mediaFocus)
                .testTag("conversation_tab_media")
        )
    }
}

/**
 * Timeline rows carry the sender/date, a short excerpt and a media indicator. A row has one
 * focusable action that opens the details view, where media actions are labeled explicitly.
 */
@Composable
private fun MessageTimeline(
    state: ConversationUiState,
    onAction: (ConversationAction) -> Unit,
    focusMemory: GravityFocusMemory,
    restoreFocus: Boolean
) {
    if (state.messages.isEmpty()) {
        GravityStatePane(
            title = stringResource(R.string.conversation_empty),
            modifier = Modifier.testTag("conversation_empty")
        )
        return
    }
    val listState = rememberLazyListState()
    val ids = state.messages.map { it.id.value.toString() }
    var restored by remember { mutableStateOf(false) }
    // Entry focus belongs to the tab row; the timeline only takes it back when the user returns
    // to a row they had already focused, for example after closing the details view.
    LaunchedEffect(ids) {
        if (!restored && ids.isNotEmpty()) {
            restored = true
            if (restoreFocus && focusMemory.key != null) {
                focusMemory.restore(listState, ids)
            }
        }
    }
    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .testTag("conversation_timeline"),
        reverseLayout = true,
        verticalArrangement = Arrangement.spacedBy(GravitySpacing.md)
    ) {
        itemsIndexed(items = state.messages, key = { _, message -> message.id.value.toString() }) { index, message ->
            MessageRow(
                message = message,
                onSelect = { onAction(ConversationAction.SelectMessage(message.id)) },
                modifier = Modifier
                    .then(focusMemory.focused(message.id.value.toString(), index))
                    .testTag("message_details_${message.id.value}")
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
private fun MessageRow(message: MessageSummary, onSelect: () -> Unit, modifier: Modifier = Modifier) {
    GravityCard(
        onClick = onSelect,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.testTag("message_${message.id.value}")) {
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
                if (message.media.isNotEmpty()) {
                    Spacer(Modifier.width(GravitySpacing.sm))
                    Icon(
                        painter = painterResource(message.media.first().kind.iconRes()),
                        contentDescription = null,
                        tint = GravityColors.TextSecondary,
                        modifier = Modifier.width(GravitySpacing.md)
                    )
                }
            }
            Spacer(Modifier.height(GravitySpacing.xs))
            Text(
                text = message.text ?: message.media.firstOrNull()?.let { mediaKindLabel(it.kind) }
                    ?: stringResource(R.string.conversation_message_fallback),
                style = MaterialTheme.typography.bodyLarge,
                color = GravityColors.TextPrimary,
                maxLines = MAX_PREVIEW_LINES,
                overflow = TextOverflow.Ellipsis
            )
            if (message.isEdited) {
                Text(
                    text = stringResource(R.string.conversation_message_edited),
                    style = MaterialTheme.typography.labelSmall,
                    color = GravityColors.TextSecondary
                )
            }
        }
    }
}

@Composable
private fun MediaGrid(
    state: ConversationUiState,
    onOpenMedia: (MediaKey) -> Unit,
    focusMemory: GravityFocusMemory,
    restoreFocus: Boolean
) {
    val metrics = currentGravityMetrics(railVisible = false)
    val media = state.mediaMessages.flatMap { it.media }
    if (media.isEmpty()) {
        GravityStatePane(
            title = stringResource(R.string.conversation_media_empty),
            modifier = Modifier.testTag("conversation_media_empty")
        )
        return
    }
    val gridState = rememberLazyGridState()
    val keys = media.map(::mediaGridKey)
    var restored by remember { mutableStateOf(false) }
    // Same rule as the timeline: the tab owns entry focus, the grid only restores a known tile.
    LaunchedEffect(keys) {
        if (!restored && keys.isNotEmpty()) {
            restored = true
            if (restoreFocus && focusMemory.key != null) {
                focusMemory.restore(gridState, keys)
            }
        }
    }
    LazyVerticalGrid(
        columns = GridCells.Fixed(metrics.mediaColumns),
        state = gridState,
        modifier = Modifier
            .fillMaxSize()
            .testTag("conversation_media_grid"),
        verticalArrangement = Arrangement.spacedBy(GravityDimens.cardGutter),
        horizontalArrangement = Arrangement.spacedBy(GravityDimens.cardGutter)
    ) {
        itemsIndexed(items = media, key = { _, item -> mediaGridKey(item) }) { index, item ->
            GravityMediaTile(
                title = item.caption ?: item.fileName,
                onClick = { onOpenMedia(item.key) },
                modifier = Modifier
                    .then(focusMemory.focused(mediaGridKey(item), index))
                    .testTag("media_grid_${item.key.messageId.value}_$index"),
                supportingText = mediaKindLabel(item.kind),
                badge = item.durationMs?.takeIf { it > 0 }?.let { DateUtils.formatElapsedTime(it / 1000L) },
                iconRes = item.kind.iconRes()
            )
        }
    }
}

private fun mediaGridKey(item: MediaItem): String = "${item.key.messageId.value}/${item.fileId}"

/**
 * Details keep the sender/time, a remote-reachable scroll area for long text, and one clearly
 * labeled action per media item. Protected or unavailable items simply offer no action.
 */
@Composable
private fun MessageDetails(message: MessageSummary, onClose: () -> Unit, onOpenMedia: (MediaKey) -> Unit) {
    val listState = rememberLazyListState()
    val headerFocus = remember { FocusRequester() }
    // Details replace the timeline, so they take the focus the timeline just gave up.
    LaunchedEffect(message.id) {
        withFrameNanos { }
        runCatching { headerFocus.requestFocus() }
    }
    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .testTag("conversation_details"),
        verticalArrangement = Arrangement.spacedBy(GravitySpacing.md)
    ) {
        item(key = "header") {
            DetailsHeader(onClose = onClose, focusRequester = headerFocus)
        }
        message.senderName?.let { sender ->
            item(key = "sender") {
                DetailLine(
                    text = stringResource(R.string.conversation_details_sender, sender),
                    tag = "conversation_details_sender"
                )
            }
        }
        item(key = "date") {
            DetailLine(
                text = stringResource(
                    R.string.conversation_details_date,
                    absoluteTime(message.dateEpochMs)
                ),
                tag = "conversation_details_date"
            )
        }
        message.text?.let { text ->
            item(key = "text") {
                ScrollableText(text = text, tag = "conversation_details_text")
            }
        }
        message.media.forEachIndexed { index, media ->
            item(key = "media_$index") {
                MediaAction(
                    media = media,
                    onClick = { onOpenMedia(media.key) },
                    modifier = Modifier.testTag("conversation_details_media_$index")
                )
            }
        }
        if (message.isEdited) {
            item(key = "edited") {
                DetailLine(
                    text = stringResource(R.string.conversation_message_edited),
                    tag = "conversation_details_edited"
                )
            }
        }
        if (message.isDeleted) {
            item(key = "deleted") {
                DetailLine(
                    text = stringResource(R.string.conversation_message_deleted),
                    tag = "conversation_details_deleted"
                )
            }
        }
    }
}

@Composable
private fun DetailsHeader(onClose: () -> Unit, focusRequester: FocusRequester) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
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
            modifier = Modifier
                .focusRequester(focusRequester)
                .testTag("conversation_details_close")
        ) {
            Text(
                text = stringResource(R.string.conversation_details_close),
                style = MaterialTheme.typography.labelLarge,
                color = GravityColors.TextPrimary
            )
        }
    }
}

/**
 * Long text scrolls with the remote. Text that fits is decoration and stays out of the focus
 * order; at either end of the scroll range Up/Down fall through so focus can always leave.
 */
@Composable
private fun ScrollableText(text: String, tag: String) {
    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()
    var focused by remember { mutableStateOf(false) }
    val scrollable = scrollState.canScrollBackward || scrollState.canScrollForward
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = MAX_DETAILS_TEXT_HEIGHT)
            // Staying focusable while focused keeps the focus owner alive when the text reaches
            // its end inside the same gesture.
            .onFocusChanged { focused = it.isFocused }
            .focusable(scrollable || focused)
            .onKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) {
                    return@onKeyEvent false
                }
                val delta = when (event.key) {
                    Key.DirectionDown -> if (scrollState.canScrollForward) SCROLL_STEP_PX else null
                    Key.DirectionUp -> if (scrollState.canScrollBackward) -SCROLL_STEP_PX else null
                    else -> null
                }
                if (delta == null) {
                    return@onKeyEvent false
                }
                scope.launch { scrollState.scrollBy(delta) }
                true
            }
            .verticalScroll(scrollState)
            .testTag(tag)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge,
            color = GravityColors.TextPrimary
        )
    }
}

@Composable
private fun MediaAction(media: MediaItem, onClick: () -> Unit, modifier: Modifier = Modifier) {
    GravityCard(onClick = onClick, modifier = modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                painter = painterResource(media.kind.iconRes()),
                contentDescription = null,
                tint = GravityColors.Accent,
                modifier = Modifier.width(GravityDimens.iconSize)
            )
            Spacer(Modifier.width(GravityDimens.iconLabelSpacing))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = mediaActionLabel(media.kind),
                    style = MaterialTheme.typography.titleLarge,
                    color = GravityColors.TextPrimary
                )
                Text(
                    text = media.caption ?: media.fileName,
                    style = MaterialTheme.typography.labelMedium,
                    color = GravityColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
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
private fun mediaActionLabel(kind: MediaKind): String = stringResource(
    when (kind) {
        MediaKind.VIDEO -> R.string.conversation_media_play_video
        MediaKind.PHOTO -> R.string.conversation_media_view_photo
        MediaKind.AUDIO -> R.string.conversation_media_play_audio
        MediaKind.DOCUMENT, MediaKind.UNKNOWN -> R.string.conversation_media_view_document
    }
)

@Composable
private fun mediaKindLabel(kind: MediaKind): String = stringResource(
    when (kind) {
        MediaKind.PHOTO -> R.string.conversation_media_photo
        MediaKind.VIDEO -> R.string.conversation_media_video
        MediaKind.AUDIO -> R.string.conversation_media_audio
        MediaKind.DOCUMENT, MediaKind.UNKNOWN -> R.string.conversation_media_document
    }
)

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

@DrawableRes
private fun MediaKind.iconRes(): Int = when (this) {
    MediaKind.PHOTO -> DsR.drawable.gravity_ic_photo
    MediaKind.VIDEO -> DsR.drawable.gravity_ic_video
    MediaKind.AUDIO -> DsR.drawable.gravity_ic_audio
    MediaKind.DOCUMENT, MediaKind.UNKNOWN -> DsR.drawable.gravity_ic_document
}

private fun ChatKind.labelRes(): Int = when (this) {
    ChatKind.CHANNEL -> R.string.conversation_type_channel
    ChatKind.GROUP -> R.string.conversation_type_group
    ChatKind.PRIVATE -> R.string.conversation_type_private
    ChatKind.SAVED_MESSAGES -> R.string.conversation_type_saved
    ChatKind.UNKNOWN -> R.string.conversation_fallback_title
}

private const val MAX_PREVIEW_LINES = 3
private val MAX_DETAILS_TEXT_HEIGHT = 320.dp
private const val SCROLL_STEP_PX = 120f

/** One message can carry several media items, so the tile key needs room for its index. */
