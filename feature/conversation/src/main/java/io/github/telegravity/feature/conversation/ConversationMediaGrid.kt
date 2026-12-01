package io.github.telegravity.feature.conversation

import android.text.format.DateUtils
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import io.github.telegravity.core.designsystem.component.GravityChip
import io.github.telegravity.core.designsystem.component.GravityFocusMemory
import io.github.telegravity.core.designsystem.component.GravityMediaTile
import io.github.telegravity.core.designsystem.component.GravityStatePane
import io.github.telegravity.core.designsystem.theme.GravityDimens
import io.github.telegravity.core.designsystem.theme.currentGravityMetrics
import io.github.telegravity.core.model.MediaItem
import io.github.telegravity.core.model.MediaKey
import io.github.telegravity.core.model.MediaKind

@Composable
internal fun MediaGrid(
    state: ConversationUiState,
    onOpenMedia: (MediaKey) -> Unit,
    focusMemory: GravityFocusMemory,
    tabFocus: FocusRequester,
    restoreFocus: Boolean,
    onAction: (ConversationAction) -> Unit,
    artwork: @Composable (Long, Long) -> Unit
) {
    val metrics = currentGravityMetrics(railVisible = false)
    val photosOnly = state.tab == ConversationTab.PHOTOS
    val media = remember(state.messages, photosOnly) {
        state.mediaMessages.flatMap { it.media }.filter { !photosOnly || it.kind == MediaKind.PHOTO }
    }
    val loadLabel = stringResource(
        if (state.loadingOlder) R.string.conversation_loading_older else R.string.conversation_load_older
    )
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
            restoreAfterPagination(startedEmpty, state.endReached, keys, tabFocus, focusMemory, gridState)
        }
    }
    if (media.isEmpty()) {
        EmptyMediaPane(photosOnly, state.endReached, loadLabel, loadOlder)
        return
    }
    var restored by remember { mutableStateOf(false) }
    LaunchedEffect(keys) {
        if (!restored && keys.isNotEmpty()) {
            restored = true
            if (restoreFocus && focusMemory.key != null) focusMemory.restore(gridState, keys)
        }
    }
    LazyVerticalGrid(
        columns = GridCells.Fixed(if (photosOnly && metrics.mediaColumns > 2) 3 else metrics.mediaColumns),
        state = gridState,
        modifier = Modifier
            .fillMaxSize()
            .testTag(if (photosOnly) "conversation_photo_grid" else "conversation_media_grid"),
        verticalArrangement = Arrangement.spacedBy(GravityDimens.cardGutter),
        horizontalArrangement = Arrangement.spacedBy(GravityDimens.cardGutter)
    ) {
        itemsIndexed(items = media, key = { _, item -> mediaGridKey(item) }) { index, item ->
            ConversationMediaTile(
                item = item,
                photosOnly = photosOnly,
                onClick = { onOpenMedia(item.key) },
                modifier = focusMemory.focused(mediaGridKey(item), index)
                    .onFocusChanged { if (it.isFocused) pendingPagination = null }
                    .testTag("media_grid_${item.key.messageId.value}_$index"),
                artwork = artwork
            )
        }
        if (!state.endReached) {
            item(key = "load_older_media", span = { GridItemSpan(maxLineSpan) }) {
                GravityChip(
                    label = loadLabel,
                    selected = false,
                    onClick = loadOlder,
                    modifier = Modifier.testTag("conversation_media_load_older")
                )
            }
        }
    }
}

private suspend fun restoreAfterPagination(
    startedEmpty: Boolean,
    endReached: Boolean,
    keys: List<String>,
    tabFocus: FocusRequester,
    focusMemory: GravityFocusMemory,
    gridState: LazyGridState
) {
    when {
        endReached && keys.isEmpty() -> tabFocus.requestFocus()
        endReached || (startedEmpty && keys.isNotEmpty()) -> focusMemory.restore(gridState, keys)
    }
}

@Composable
private fun EmptyMediaPane(photosOnly: Boolean, endReached: Boolean, loadLabel: String, loadOlder: () -> Unit) {
    GravityStatePane(
        title = stringResource(
            if (photosOnly) R.string.conversation_photos_empty else R.string.conversation_media_empty
        ),
        modifier = Modifier.testTag(if (photosOnly) "conversation_photos_empty" else "conversation_media_empty"),
        actionLabel = loadLabel.takeUnless { endReached },
        onAction = loadOlder.takeUnless { endReached },
        actionModifier = Modifier.testTag("conversation_media_load_older")
    )
}

@Composable
private fun ConversationMediaTile(
    item: MediaItem,
    photosOnly: Boolean,
    onClick: () -> Unit,
    modifier: Modifier,
    artwork: @Composable (Long, Long) -> Unit
) {
    GravityMediaTile(
        title = item.caption ?: if (photosOnly) mediaKindLabel(item.kind) else item.fileName,
        onClick = onClick,
        modifier = modifier,
        supportingText = if (photosOnly) null else mediaKindLabel(item.kind),
        badge = item.durationMs?.takeIf { it > 0 }?.let { DateUtils.formatElapsedTime(it / 1000L) },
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
