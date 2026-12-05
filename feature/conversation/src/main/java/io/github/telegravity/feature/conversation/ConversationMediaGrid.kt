package io.github.telegravity.feature.conversation

import android.text.format.DateUtils
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import io.github.telegravity.core.designsystem.component.GravityBrowseGrid
import io.github.telegravity.core.designsystem.component.GravityFocusMemory
import io.github.telegravity.core.designsystem.component.GravityMediaTile
import io.github.telegravity.core.designsystem.component.GravityPaginationAction
import io.github.telegravity.core.designsystem.component.GravityStatePane
import io.github.telegravity.core.designsystem.component.gravityItemMotion
import io.github.telegravity.core.designsystem.theme.GravityDimens
import io.github.telegravity.core.designsystem.theme.GravityLayout
import io.github.telegravity.core.designsystem.theme.GravitySpacing
import io.github.telegravity.core.designsystem.theme.isGravityMotionEnabled
import io.github.telegravity.core.model.MediaItem
import io.github.telegravity.core.model.MediaKey
import io.github.telegravity.core.model.MediaKind
import io.github.telegravity.core.model.PlaybackProgress
import io.github.telegravity.core.model.PlaybackProgressRules

@Composable
internal fun MediaGrid(
    state: ConversationUiState,
    onOpenMedia: (MediaKey) -> Unit,
    focusMemory: GravityFocusMemory,
    fallbackFocus: FocusRequester,
    restoreFocus: Boolean,
    onAction: (ConversationAction) -> Unit,
    artwork: @Composable (Long, Long) -> Unit
) {
    val photosOnly = state.tab == ConversationTab.PHOTOS
    val filter = state.mediaFilter
    val compactRows = !photosOnly && filter.compactRows
    val media = remember(state.messages, state.tab, filter) { state.visibleMedia }
    val motion = isGravityMotionEnabled()
    val gridState = rememberLazyGridState()
    val keys = remember(media) { media.map(::mediaGridKey) }
    var pendingPagination by remember { mutableStateOf<Boolean?>(null) }
    val loadOlder = {
        pendingPagination = media.isEmpty()
        onAction(ConversationAction.LoadOlder)
    }
    LaunchedEffect(state.loadingOlder, state.endReached, keys) {
        val startedEmpty = pendingPagination ?: return@LaunchedEffect
        if (!state.loadingOlder) {
            pendingPagination = null
            restoreAfterPagination(startedEmpty, state.endReached, keys, fallbackFocus, focusMemory, gridState)
        }
    }
    RestoreMediaFocus(keys, focusMemory, gridState, fallbackFocus, restoreFocus)
    if (media.isEmpty()) {
        EmptyMediaPane(photosOnly, state, loadOlder)
        return
    }
    GravityBrowseGrid(
        maxColumns = when {
            compactRows -> 1
            photosOnly -> 3
            else -> GravityLayout.MAX_GRID_COLUMNS
        },
        fullWidthRows = compactRows,
        state = gridState,
        modifier = Modifier
            .fillMaxSize()
            .testTag(if (photosOnly) "conversation_photo_grid" else "conversation_media_grid"),
        verticalArrangement = Arrangement.spacedBy(if (compactRows) GravitySpacing.sm else GravityDimens.cardGutter),
        contentPadding = PaddingValues(bottom = GravitySpacing.md)
    ) { columns ->
        itemsIndexed(items = media, key = { _, item -> mediaGridKey(item) }) { index, item ->
            val modifier = gravityItemMotion(motion)
                .then(focusMemory.focused(mediaGridKey(item), index))
                .onFocusChanged { if (it.isFocused) pendingPagination = null }
                .returnToMediaFilter(photosOnly, index < columns, fallbackFocus)
                .testTag("media_grid_${item.key.messageId.value}_$index")
            if (compactRows) {
                CompactMediaRow(item, { onOpenMedia(item.key) }, modifier)
            } else {
                ConversationMediaTile(
                    item = item,
                    photosOnly = photosOnly,
                    onClick = { onOpenMedia(item.key) },
                    modifier = modifier,
                    progress = state.videoProgress[item.key].takeIf { item.kind == MediaKind.VIDEO },
                    artwork = artwork
                )
            }
        }
        if (!state.endReached) {
            item(key = "load_older_media", span = { GridItemSpan(maxLineSpan) }) {
                MediaPaginationAction(state, loadOlder, modifier = gravityItemMotion(motion))
            }
        }
    }
}

private fun Modifier.returnToMediaFilter(
    photosOnly: Boolean,
    firstRow: Boolean,
    filterFocus: FocusRequester
): Modifier = if (!photosOnly && firstRow) focusProperties { up = filterFocus } else this

private fun ConversationUiState.loadMediaLabel(): Int = when {
    loadingOlder -> R.string.conversation_loading_older
    error != null -> R.string.conversation_media_retry_older
    else -> R.string.conversation_load_older
}

@Composable
private fun RestoreMediaFocus(
    keys: List<String>,
    focusMemory: GravityFocusMemory,
    gridState: LazyGridState,
    fallbackFocus: FocusRequester,
    restoreFocus: Boolean
) {
    var restored by remember { mutableStateOf(false) }
    LaunchedEffect(keys) {
        val lostFocus = focusMemory.lostFocusedItem(keys)
        when {
            lostFocus && keys.isEmpty() -> {
                focusMemory.clear()
                fallbackFocus.requestFocus()
            }
            keys.isNotEmpty() && (lostFocus || !restored) -> {
                restored = true
                if ((lostFocus || restoreFocus) && focusMemory.key != null) focusMemory.restore(gridState, keys)
            }
        }
    }
}

private suspend fun restoreAfterPagination(
    startedEmpty: Boolean,
    endReached: Boolean,
    keys: List<String>,
    fallbackFocus: FocusRequester,
    focusMemory: GravityFocusMemory,
    gridState: LazyGridState
) {
    when {
        endReached && keys.isEmpty() -> fallbackFocus.requestFocus()
        endReached || (startedEmpty && keys.isNotEmpty()) -> focusMemory.restore(gridState, keys)
    }
}

@Composable
private fun EmptyMediaPane(photosOnly: Boolean, state: ConversationUiState, loadOlder: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(GravitySpacing.sm)) {
        GravityStatePane(
            title = stringResource(
                when {
                    photosOnly -> R.string.conversation_photos_empty
                    state.mediaFilter != ConversationMediaFilter.ALL -> R.string.conversation_media_filter_empty
                    else -> R.string.conversation_media_empty
                }
            ),
            modifier = Modifier.testTag(if (photosOnly) "conversation_photos_empty" else "conversation_media_empty")
        )
        if (!state.endReached) MediaPaginationAction(state, loadOlder)
    }
}

@Composable
private fun MediaPaginationAction(state: ConversationUiState, loadOlder: () -> Unit, modifier: Modifier = Modifier) {
    GravityPaginationAction(
        label = stringResource(state.loadMediaLabel()),
        onClick = loadOlder,
        modifier = modifier.fillMaxWidth().testTag("conversation_media_load_older"),
        loading = state.loadingOlder,
        retry = state.error != null
    )
}

@Composable
private fun ConversationMediaTile(
    item: MediaItem,
    photosOnly: Boolean,
    onClick: () -> Unit,
    modifier: Modifier,
    progress: PlaybackProgress?,
    artwork: @Composable (Long, Long) -> Unit
) {
    val watched = progress?.let(PlaybackProgressRules::isCompleted) == true
    val partial = progress?.takeIf { !watched && it.positionMs > 0 }
    GravityMediaTile(
        title = item.caption ?: if (photosOnly) mediaKindLabel(item.kind) else item.fileName,
        onClick = onClick,
        modifier = modifier,
        supportingText = if (photosOnly) null else mediaKindLabel(item.kind),
        badge = if (watched) {
            stringResource(R.string.conversation_video_watched)
        } else {
            item.durationMs?.takeIf { it > 0 }?.let { DateUtils.formatElapsedTime(it / 1000L) }
        },
        progress = partial?.takeIf { it.durationMs > 0 }?.fraction,
        progressLabel = partial?.let {
            if (it.durationMs > 0) {
                stringResource(R.string.conversation_video_progress, (it.fraction * 100).toInt())
            } else {
                stringResource(R.string.conversation_video_position, DateUtils.formatElapsedTime(it.positionMs / 1000))
            }
        },
        iconRes = item.kind.iconRes(),
        aspectRatio = if (photosOnly) 4f / 3f else 16f / 9f,
        artwork = {
            key(item.previewFileId) {
                if (item.previewFileId != null) artwork(item.key.chatId.value, item.key.messageId.value)
            }
        }
    )
}

private fun mediaGridKey(item: MediaItem): String = "${item.key.messageId.value}/${item.fileId}"
