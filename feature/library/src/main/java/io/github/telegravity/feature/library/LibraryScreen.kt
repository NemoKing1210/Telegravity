package io.github.telegravity.feature.library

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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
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
    viewModel: LibraryViewModel = hiltViewModel(),
    artwork: @Composable (Long, Long) -> Unit = { _, _ -> }
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LibraryContent(
        state = state,
        onAction = viewModel::onAction,
        onOpenMedia = onOpenMedia,
        onBrowseChats = onBrowseChats,
        onOpenHome = onOpenHome,
        modifier = modifier,
        artwork = artwork
    )
}

@Composable
fun LibraryContent(
    state: LibraryUiState,
    onAction: (LibraryAction) -> Unit,
    onOpenMedia: (chatId: Long, messageId: Long) -> Unit,
    onBrowseChats: () -> Unit = {},
    onOpenHome: () -> Unit = {},
    modifier: Modifier = Modifier,
    artwork: @Composable (Long, Long) -> Unit = { _, _ -> }
) {
    val metrics = currentGravityMetrics(railVisible = true)
    val entries = state.visibleEntries
    val tabState = rememberSaveableStateHolder()
    var restoreOnEntry by remember { mutableStateOf(true) }
    val dispatch: (LibraryAction) -> Unit = { action ->
        if (action is LibraryAction.SelectTab || action is LibraryAction.SelectFilter) restoreOnEntry = false
        onAction(action)
    }
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(
                horizontal = metrics.contentHorizontalPadding,
                vertical = metrics.contentVerticalPadding
            )
    ) {
        LibraryHeading(entries.size)
        Spacer(Modifier.height(GravitySpacing.md))
        LibraryTabs(tab = state.tab, onAction = dispatch)
        if (state.tabEntries.isNotEmpty() || (state.tab == LibraryTab.FAVORITES && state.favoriteTotal > 0)) {
            Spacer(Modifier.height(GravitySpacing.sm))
            LibraryFilterBar(state, dispatch)
        }
        Spacer(Modifier.height(GravitySpacing.md))
        if (state.error != null && state.hasContent) {
            Text(
                text = stringResource(R.string.library_cached_error),
                modifier = Modifier.testTag("library_inline_error"),
                style = MaterialTheme.typography.labelMedium,
                color = GravityColors.Warning
            )
            Spacer(Modifier.height(GravitySpacing.sm))
        }
        if (entries.isNotEmpty()) {
            tabState.SaveableStateProvider("${state.tab.name}_${state.filter.name}") {
                EntryGrid(state.tab, entries, onOpenMedia, artwork, restoreOnEntry)
            }
        } else {
            LibraryEmptyContent(state, dispatch, onBrowseChats, onOpenHome)
        }
    }
}

@Composable
private fun LibraryHeading(count: Int) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = stringResource(R.string.library_title),
            modifier = Modifier.weight(1f).testTag("library_title"),
            style = MaterialTheme.typography.displayLarge,
            color = GravityColors.TextPrimary
        )
        if (count > 0) {
            Text(
                text = pluralStringResource(R.plurals.library_item_count, count, count),
                style = MaterialTheme.typography.labelLarge,
                color = GravityColors.TextSecondary
            )
        }
    }
}

@Composable
private fun LibraryEmptyContent(
    state: LibraryUiState,
    onAction: (LibraryAction) -> Unit,
    onBrowseChats: () -> Unit,
    onOpenHome: () -> Unit
) {
    val favorites = state.tab == LibraryTab.FAVORITES
    val loading = state.loading && !state.hasContent ||
        favorites && state.loadingFavorites && state.favoriteScanned == 0
    when {
        loading -> GravityStatePane(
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
        state.tabEntries.isNotEmpty() || favorites && state.hasMoreFavorites -> GravityStatePane(
            title = stringResource(R.string.library_filtered_empty),
            body = if (favorites && state.hasMoreFavorites) stringResource(R.string.library_filtered_more) else null,
            modifier = Modifier.testTag("library_filtered_empty")
        )
        favorites && state.favoriteTotal > 0 -> EmptyTab(
            title = stringResource(R.string.library_favorites_unavailable),
            body = null,
            actionLabel = stringResource(R.string.library_retry),
            actionTag = "library_retry",
            paneTag = "library_favorites_unavailable",
            onAction = { onAction(LibraryAction.Refresh) }
        )
        favorites -> EmptyTab(
            title = stringResource(R.string.library_empty_favorites_title),
            body = stringResource(R.string.library_empty_favorites_body),
            actionLabel = stringResource(R.string.library_browse_chats),
            actionTag = "library_browse_chats",
            paneTag = "library_empty_favorites",
            onAction = onBrowseChats
        )
        else -> EmptyTab(
            title = stringResource(R.string.library_empty_history_title),
            body = stringResource(R.string.library_empty_history_body),
            actionLabel = stringResource(R.string.library_open_home),
            actionTag = "library_open_home",
            paneTag = "library_empty_history",
            onAction = onOpenHome
        )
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
private fun EntryGrid(
    tab: LibraryTab,
    entries: List<LibraryEntry>,
    onOpenMedia: (Long, Long) -> Unit,
    artwork: @Composable (Long, Long) -> Unit,
    restoreOnEntry: Boolean
) {
    val metrics = currentGravityMetrics(railVisible = true)
    val gridState = rememberLazyGridState()
    val focusMemory = rememberGravityFocusMemory()
    val keys = entries.map { it.focusKey() }
    var focusRequested by remember(tab) { mutableStateOf(false) }

    LaunchedEffect(tab, keys) {
        if (!focusRequested) {
            focusRequested = true
            // Entry focus belongs to the tab row; the grid only takes it back for a tile the user
            // had already focused, such as after returning from the viewer.
            if (restoreOnEntry && focusMemory.key != null) {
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
        itemsIndexed(items = entries, key = { _, entry -> entry.focusKey() }) { index, entry ->
            GravityMediaTile(
                artwork = { artwork(entry.chatId, entry.messageId) },
                title = entry.title,
                onClick = { onOpenMedia(entry.chatId, entry.messageId) },
                modifier = Modifier
                    .then(focusMemory.focused(entry.focusKey(), index))
                    .testTag("library_item_${entry.messageId}"),
                supportingText = entry.sourceTitle ?: entry.kind?.let { mediaKindLabel(it) },
                badge = entry.durationMs?.let { DateUtils.formatElapsedTime(it / 1000L) },
                iconRes = entry.kind?.iconRes() ?: DsR.drawable.gravity_ic_clock,
                progress = if (tab == LibraryTab.HISTORY) {
                    entry.progressPercent?.let { it / 100f }
                } else {
                    null
                },
                progressLabel = when {
                    tab != LibraryTab.HISTORY -> null
                    entry.completed -> stringResource(R.string.library_completed)
                    else -> entry.progressPercent?.let { stringResource(R.string.library_progress, it) }
                }
            )
        }
    }
}

private fun LibraryEntry.focusKey(): String = "$chatId/$messageId"

@Composable
private fun EmptyTab(
    title: String,
    body: String?,
    actionLabel: String,
    actionTag: String,
    paneTag: String,
    onAction: () -> Unit
) {
    GravityStatePane(
        title = title,
        body = body,
        modifier = Modifier.testTag(paneTag),
        actionLabel = actionLabel,
        onAction = onAction,
        actionModifier = Modifier.testTag(actionTag)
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
