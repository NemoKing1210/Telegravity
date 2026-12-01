package io.github.telegravity.feature.home

import android.text.format.DateUtils
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.telegravity.core.designsystem.R as DsR
import io.github.telegravity.core.designsystem.component.GravityCard
import io.github.telegravity.core.designsystem.component.GravityMediaTile
import io.github.telegravity.core.designsystem.component.GravityStatePane
import io.github.telegravity.core.designsystem.component.GravityStatusTone
import io.github.telegravity.core.designsystem.component.rememberGravityFocusMemory
import io.github.telegravity.core.designsystem.theme.GravityColors
import io.github.telegravity.core.designsystem.theme.GravityDimens
import io.github.telegravity.core.designsystem.theme.GravitySpacing
import io.github.telegravity.core.designsystem.theme.currentGravityMetrics

@Composable
fun HomeScreen(
    onOpenMedia: (chatId: Long, messageId: Long) -> Unit,
    onBrowseChats: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = hiltViewModel(),
    artwork: @Composable (Long, Long) -> Unit = { _, _ -> }
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    HomeContent(
        state = state,
        onAction = viewModel::onAction,
        onOpenMedia = onOpenMedia,
        onBrowseChats = onBrowseChats,
        modifier = modifier,
        artwork = artwork
    )
}

@Composable
fun HomeContent(
    state: HomeUiState,
    onAction: (HomeAction) -> Unit,
    onOpenMedia: (chatId: Long, messageId: Long) -> Unit,
    onBrowseChats: () -> Unit,
    modifier: Modifier = Modifier,
    artwork: @Composable (Long, Long) -> Unit = { _, _ -> }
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
            text = stringResource(R.string.home_title),
            modifier = Modifier.testTag("home_title"),
            style = MaterialTheme.typography.displayLarge,
            color = GravityColors.TextPrimary
        )
        Spacer(Modifier.height(GravitySpacing.lg))
        when {
            state.loading && !state.hasContent -> GravityStatePane(
                title = stringResource(R.string.home_loading),
                modifier = Modifier.testTag("home_loading")
            )
            state.blockingError != null -> HomeError(
                onRetry = { onAction(HomeAction.Refresh) },
                onBrowseChats = onBrowseChats
            )
            !state.hasContent -> HomeEmpty(onBrowseChats = onBrowseChats)
            else -> {
                ContinueWatchingShelf(
                    state = state,
                    onOpenMedia = onOpenMedia,
                    columns = metrics.mediaColumns,
                    artwork = artwork
                )
                Spacer(Modifier.height(GravitySpacing.md))
                BrowseChatsEntry(
                    onBrowseChats = onBrowseChats,
                    requestFocus = state.continueWatching.isEmpty()
                )
            }
        }
    }
}

/**
 * The shelf keeps real titles, a progress bar and position/duration text. Initial focus lands on
 * the first saved item so a resume is one OK away; returning from the player restores the card
 * that was open.
 */
@Composable
private fun ColumnScope.ContinueWatchingShelf(
    state: HomeUiState,
    onOpenMedia: (chatId: Long, messageId: Long) -> Unit,
    columns: Int,
    artwork: @Composable (Long, Long) -> Unit
) {
    val focusMemory = rememberGravityFocusMemory()
    val gridState = rememberLazyGridState()
    var focusRequested by remember { mutableStateOf(false) }

    val keys = state.continueWatching.map { it.focusKey() }
    LaunchedEffect(keys) {
        if (!focusRequested && state.continueWatching.isNotEmpty()) {
            focusRequested = true
            focusMemory.restore(gridState, keys)
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(R.string.home_continue_title),
            modifier = Modifier
                .weight(1f)
                .testTag("home_continue_title"),
            style = MaterialTheme.typography.headlineLarge,
            color = GravityColors.TextPrimary
        )
        if (state.error != null) {
            Icon(
                painter = painterResource(DsR.drawable.gravity_ic_warning),
                contentDescription = null,
                tint = GravityColors.Warning,
                modifier = Modifier.width(GravityDimens.iconSize)
            )
            Spacer(Modifier.width(GravitySpacing.sm))
            Text(
                text = stringResource(R.string.home_error_cached),
                modifier = Modifier.testTag("home_inline_error"),
                style = MaterialTheme.typography.labelMedium,
                color = GravityColors.Warning,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        } else if (state.loading) {
            Text(
                text = stringResource(R.string.home_refreshing),
                modifier = Modifier.testTag("home_refreshing"),
                style = MaterialTheme.typography.labelMedium,
                color = GravityColors.TextSecondary
            )
        }
    }
    Spacer(Modifier.height(GravitySpacing.sm))
    LazyVerticalGrid(
        columns = GridCells.Fixed(columns),
        state = gridState,
        modifier = Modifier
            .weight(1f)
            .fillMaxWidth()
            .testTag("home_continue_list"),
        horizontalArrangement = Arrangement.spacedBy(GravityDimens.cardGutter),
        verticalArrangement = Arrangement.spacedBy(GravityDimens.cardGutter)
    ) {
        itemsIndexed(items = state.continueWatching, key = { _, item -> item.focusKey() }) { index, item ->
            GravityMediaTile(
                title = item.title,
                onClick = { onOpenMedia(item.chatId, item.messageId) },
                modifier = Modifier
                    .then(focusMemory.focused(item.focusKey(), index))
                    .testTag("home_item_${item.messageId}"),
                supportingText = stringResource(R.string.home_progress, item.percentWatched),
                progressLabel = positionLabel(item),
                progress = item.progress.fraction,
                iconRes = DsR.drawable.gravity_ic_video,
                artwork = { artwork(item.chatId, item.messageId) }
            )
        }
    }
}

private fun ContinueWatchingItem.focusKey(): String = "$chatId/$messageId"

@Composable
private fun positionLabel(item: ContinueWatchingItem): String? {
    if (item.durationMs <= 0L) {
        return null
    }
    return stringResource(
        R.string.home_position_time,
        DateUtils.formatElapsedTime(item.positionMs / 1000L),
        DateUtils.formatElapsedTime(item.durationMs / 1000L)
    )
}

@Composable
private fun HomeEmpty(onBrowseChats: () -> Unit) {
    val actionFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { actionFocus.requestFocus() } }
    GravityStatePane(
        title = stringResource(R.string.home_empty_title),
        body = stringResource(R.string.home_empty_body),
        modifier = Modifier.testTag("home_empty"),
        actionLabel = stringResource(R.string.home_browse_chats),
        onAction = onBrowseChats,
        actionModifier = Modifier
            .focusRequester(actionFocus)
            .testTag("home_browse_chats_primary")
    )
}

@Composable
private fun HomeError(onRetry: () -> Unit, onBrowseChats: () -> Unit) {
    val retryFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { retryFocus.requestFocus() } }
    GravityStatePane(
        title = stringResource(R.string.home_error),
        modifier = Modifier.testTag("home_error"),
        tone = GravityStatusTone.ERROR,
        actionLabel = stringResource(R.string.home_retry),
        onAction = onRetry,
        actionModifier = Modifier
            .focusRequester(retryFocus)
            .testTag("home_retry")
    )
    Spacer(Modifier.height(GravitySpacing.md))
    BrowseChatsEntry(onBrowseChats = onBrowseChats)
}

/** The Browse chats entry; it also carries the initial focus when the shelf has nothing. */
@Composable
private fun BrowseChatsEntry(onBrowseChats: () -> Unit, requestFocus: Boolean = false) {
    val entryFocus = remember { FocusRequester() }
    if (requestFocus) {
        LaunchedEffect(Unit) { runCatching { entryFocus.requestFocus() } }
    }
    GravityCard(
        onClick = onBrowseChats,
        modifier = Modifier
            .then(if (requestFocus) Modifier.focusRequester(entryFocus) else Modifier)
            .testTag("home_browse_chats")
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                painter = painterResource(DsR.drawable.gravity_ic_group),
                contentDescription = null,
                tint = GravityColors.TextSecondary,
                modifier = Modifier.width(GravityDimens.iconSize)
            )
            Spacer(Modifier.width(GravityDimens.iconLabelSpacing))
            Column {
                Text(
                    text = stringResource(R.string.home_browse_chats),
                    style = MaterialTheme.typography.titleLarge,
                    color = GravityColors.TextPrimary
                )
                Text(
                    text = stringResource(R.string.home_browse_chats_hint),
                    style = MaterialTheme.typography.labelMedium,
                    color = GravityColors.TextSecondary
                )
            }
        }
    }
}
