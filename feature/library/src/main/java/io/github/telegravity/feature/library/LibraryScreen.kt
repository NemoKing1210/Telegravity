package io.github.telegravity.feature.library

import android.text.format.DateUtils
import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.telegravity.core.designsystem.R as DsR
import io.github.telegravity.core.designsystem.component.GravityChip
import io.github.telegravity.core.designsystem.component.GravityMediaTile
import io.github.telegravity.core.designsystem.component.GravityStatePane
import io.github.telegravity.core.designsystem.component.GravityStatusTone
import io.github.telegravity.core.designsystem.component.rememberGravityFocusMemory
import io.github.telegravity.core.designsystem.theme.GravityColors
import io.github.telegravity.core.designsystem.theme.GravityDimens
import io.github.telegravity.core.designsystem.theme.GravitySpacing
import io.github.telegravity.core.designsystem.theme.currentGravityMetrics
import io.github.telegravity.core.model.MediaKind

@Composable
fun LibraryScreen(
    onOpenMedia: (chatId: Long, messageId: Long) -> Unit = { _, _ -> },
    onBrowseChats: () -> Unit = {},
    onOpenHome: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: LibraryViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LibraryContent(
        state = state,
        onAction = viewModel::onAction,
        onOpenMedia = onOpenMedia,
        onBrowseChats = onBrowseChats,
        onOpenHome = onOpenHome,
        modifier = modifier
    )
}

@Composable
fun LibraryContent(
    state: LibraryUiState,
    onAction: (LibraryAction) -> Unit,
    onOpenMedia: (chatId: Long, messageId: Long) -> Unit,
    onBrowseChats: () -> Unit = {},
    onOpenHome: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val metrics = currentGravityMetrics(railVisible = true)
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(
                horizontal = metrics.contentHorizontalPadding,
                vertical = metrics.contentVerticalPadding
            )
    ) {
        Text(
            text = stringResource(R.string.library_title),
            modifier = Modifier.testTag("library_title"),
            style = MaterialTheme.typography.displayLarge,
            color = GravityColors.TextPrimary
        )
        Spacer(Modifier.height(GravitySpacing.lg))
        LibraryTabs(tab = state.tab, onAction = onAction)
        Spacer(Modifier.height(GravitySpacing.md))
        LibraryBody(
            state = state,
            onAction = onAction,
            onOpenMedia = onOpenMedia,
            onBrowseChats = onBrowseChats,
            onOpenHome = onOpenHome
        )
    }
}

/** Loading, blocking failure, or the selected tab with its own empty state. */
@Composable
private fun LibraryBody(
    state: LibraryUiState,
    onAction: (LibraryAction) -> Unit,
    onOpenMedia: (chatId: Long, messageId: Long) -> Unit,
    onBrowseChats: () -> Unit,
    onOpenHome: () -> Unit
) {
    when {
        state.loading && !state.hasContent -> GravityStatePane(
            title = stringResource(R.string.library_loading),
            modifier = Modifier.testTag("library_loading")
        )
        state.blockingError != null -> GravityStatePane(
            title = stringResource(R.string.library_error),
            modifier = Modifier.testTag("library_error"),
            tone = GravityStatusTone.ERROR,
            actionLabel = stringResource(R.string.library_retry),
            onAction = { onAction(LibraryAction.Refresh) },
            actionModifier = Modifier.testTag("library_retry")
        )
        else -> {
            if (state.error != null) {
                Text(
                    text = stringResource(R.string.library_cached_error),
                    modifier = Modifier.testTag("library_inline_error"),
                    style = MaterialTheme.typography.labelMedium,
                    color = GravityColors.Warning
                )
                Spacer(Modifier.height(GravitySpacing.sm))
            }
            when (state.tab) {
                LibraryTab.FAVORITES -> if (state.favorites.isEmpty()) {
                    EmptyTab(
                        title = stringResource(R.string.library_empty_favorites_title),
                        body = stringResource(R.string.library_empty_favorites_body),
                        actionLabel = stringResource(R.string.library_browse_chats),
                        actionTag = "library_browse_chats",
                        paneTag = "library_empty_favorites",
                        onAction = onBrowseChats
                    )
                } else {
                    EntryGrid(
                        tab = LibraryTab.FAVORITES,
                        entries = state.favorites,
                        onOpenMedia = onOpenMedia
                    )
                }
                LibraryTab.HISTORY -> if (state.history.isEmpty()) {
                    EmptyTab(
                        title = stringResource(R.string.library_empty_history_title),
                        body = stringResource(R.string.library_empty_history_body),
                        actionLabel = stringResource(R.string.library_open_home),
                        actionTag = "library_open_home",
                        paneTag = "library_empty_history",
                        onAction = onOpenHome
                    )
                } else {
                    EntryGrid(
                        tab = LibraryTab.HISTORY,
                        entries = state.history,
                        onOpenMedia = onOpenMedia
                    )
                }
            }
        }
    }
}

@Composable
private fun LibraryTabs(tab: LibraryTab, onAction: (LibraryAction) -> Unit) {
    val favoritesFocus = remember { FocusRequester() }
    val historyFocus = remember { FocusRequester() }
    // Initial focus sits on the selected tab, so Up/Down has a documented origin.
    LaunchedEffect(tab) {
        runCatching {
            if (tab == LibraryTab.FAVORITES) {
                favoritesFocus.requestFocus()
            } else {
                historyFocus.requestFocus()
            }
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(GravitySpacing.sm)) {
        GravityChip(
            label = stringResource(R.string.library_favorites_title),
            selected = tab == LibraryTab.FAVORITES,
            onClick = { onAction(LibraryAction.SelectTab(LibraryTab.FAVORITES)) },
            modifier = Modifier
                .focusRequester(favoritesFocus)
                .testTag("library_tab_favorites")
        )
        GravityChip(
            label = stringResource(R.string.library_tab_history),
            selected = tab == LibraryTab.HISTORY,
            onClick = { onAction(LibraryAction.SelectTab(LibraryTab.HISTORY)) },
            modifier = Modifier
                .focusRequester(historyFocus)
                .testTag("library_tab_history")
        )
    }
}

/**
 * Favorites and History use the same card hierarchy as Home. The grid remembers its scroll
 * position and the last focused tile per tab, so returning from the viewer lands on it again.
 */
@Composable
private fun EntryGrid(tab: LibraryTab, entries: List<LibraryEntry>, onOpenMedia: (Long, Long) -> Unit) {
    val metrics = currentGravityMetrics(railVisible = true)
    val gridState = rememberLazyGridState()
    val focusMemory = rememberGravityFocusMemory()
    val keys = entries.map { it.messageId }
    var focusRequested by remember(tab) { mutableStateOf(false) }

    LaunchedEffect(tab, keys) {
        if (!focusRequested) {
            focusRequested = true
            // Entry focus belongs to the tab row; the grid only takes it back for a tile the user
            // had already focused, such as after returning from the viewer.
            if (focusMemory.key in keys) {
                focusMemory.restore(gridState, keys)
            }
        }
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(metrics.mediaColumns),
        state = gridState,
        modifier = Modifier
            .fillMaxSize()
            .testTag("library_grid"),
        verticalArrangement = Arrangement.spacedBy(GravityDimens.cardGutter),
        horizontalArrangement = Arrangement.spacedBy(GravityDimens.cardGutter),
        contentPadding = PaddingValues(bottom = GravitySpacing.lg)
    ) {
        items(items = entries, key = { it.messageId }) { entry ->
            GravityMediaTile(
                title = entry.title,
                onClick = { onOpenMedia(entry.chatId, entry.messageId) },
                modifier = Modifier
                    .then(focusMemory.focused(entry.messageId))
                    .testTag("library_item_${entry.messageId}"),
                supportingText = entry.kind?.let { mediaKindLabel(it) },
                badge = entry.durationMs?.let { DateUtils.formatElapsedTime(it / 1000L) },
                iconRes = entry.kind?.iconRes(),
                progress = if (tab == LibraryTab.HISTORY) {
                    entry.progressPercent?.let { it / 100f }
                } else {
                    null
                },
                progressLabel = if (tab == LibraryTab.HISTORY) {
                    entry.progressPercent?.let { stringResource(R.string.library_progress, it) }
                } else {
                    null
                }
            )
        }
    }
}

@Composable
private fun EmptyTab(
    title: String,
    body: String,
    actionLabel: String,
    actionTag: String,
    paneTag: String,
    onAction: () -> Unit
) {
    val actionFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { actionFocus.requestFocus() } }
    GravityStatePane(
        title = title,
        body = body,
        modifier = Modifier.testTag(paneTag),
        actionLabel = actionLabel,
        onAction = onAction,
        actionModifier = Modifier
            .focusRequester(actionFocus)
            .testTag(actionTag)
    )
}

@Composable
private fun mediaKindLabel(kind: MediaKind): String = stringResource(
    when (kind) {
        MediaKind.PHOTO -> R.string.library_media_photo
        MediaKind.VIDEO -> R.string.library_media_video
        MediaKind.AUDIO -> R.string.library_media_audio
        MediaKind.DOCUMENT, MediaKind.UNKNOWN -> R.string.library_media_document
    }
)

@DrawableRes
private fun MediaKind.iconRes(): Int = when (this) {
    MediaKind.PHOTO -> DsR.drawable.gravity_ic_photo
    MediaKind.VIDEO -> DsR.drawable.gravity_ic_video
    MediaKind.AUDIO -> DsR.drawable.gravity_ic_audio
    MediaKind.DOCUMENT, MediaKind.UNKNOWN -> DsR.drawable.gravity_ic_document
}
