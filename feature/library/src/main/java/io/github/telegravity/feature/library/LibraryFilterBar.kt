package io.github.telegravity.feature.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import io.github.telegravity.core.designsystem.R as DsR
import io.github.telegravity.core.designsystem.component.GravityChip
import io.github.telegravity.core.designsystem.component.GravityPaginationAction
import io.github.telegravity.core.designsystem.theme.GravitySpacing

@Composable
internal fun LibraryFilterBar(state: LibraryUiState, onAction: (LibraryAction) -> Unit) {
    val selectedFocus = remember { FocusRequester() }
    val hasMore = state.tab == LibraryTab.FAVORITES && state.hasMoreFavorites
    var pagingRequested by remember(state.tab) { mutableStateOf(false) }
    var loadMoreFocused by remember(state.tab) { mutableStateOf(false) }
    LaunchedEffect(state.favoriteScanned, hasMore, state.loadingFavorites) {
        if (pagingRequested && !state.loadingFavorites) {
            if (!hasMore && loadMoreFocused) {
                withFrameNanos { }
                if (loadMoreFocused) selectedFocus.requestFocus()
            }
            pagingRequested = false
        }
    }

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(GravitySpacing.sm),
        verticalArrangement = Arrangement.spacedBy(GravitySpacing.xs)
    ) {
        LibraryFilter.forTab(state.tab).forEach { filter ->
            GravityChip(
                label = stringResource(filter.labelRes()),
                iconRes = filter.iconRes(),
                selected = state.filter == filter,
                onClick = { onAction(LibraryAction.SelectFilter(filter)) },
                modifier = Modifier
                    .then(if (state.filter == filter) Modifier.focusRequester(selectedFocus) else Modifier)
                    .testTag("library_filter_${filter.name.lowercase()}")
            )
        }
        if (hasMore || pagingRequested) {
            GravityPaginationAction(
                label = stringResource(
                    if (state.loadingFavorites) R.string.library_loading_more else R.string.library_load_more
                ),
                loading = state.loadingFavorites,
                onClick = {
                    if (hasMore && !state.loadingFavorites) {
                        pagingRequested = true
                        onAction(LibraryAction.LoadMoreFavorites)
                    }
                },
                modifier = Modifier.onFocusChanged { loadMoreFocused = it.isFocused }.testTag("library_load_more")
            )
        }
    }
}

private fun LibraryFilter.labelRes(): Int = when (this) {
    LibraryFilter.ALL -> R.string.library_filter_all
    LibraryFilter.VIDEO -> R.string.library_media_video
    LibraryFilter.PHOTO -> R.string.library_media_photo
    LibraryFilter.AUDIO -> R.string.library_media_audio
    LibraryFilter.FILES -> R.string.library_filter_files
    LibraryFilter.IN_PROGRESS -> R.string.library_filter_in_progress
    LibraryFilter.COMPLETED -> R.string.library_filter_completed
}

private fun LibraryFilter.iconRes(): Int = when (this) {
    LibraryFilter.ALL -> DsR.drawable.gravity_ic_library
    LibraryFilter.VIDEO -> DsR.drawable.gravity_ic_video
    LibraryFilter.PHOTO -> DsR.drawable.gravity_ic_photo
    LibraryFilter.AUDIO -> DsR.drawable.gravity_ic_audio
    LibraryFilter.FILES -> DsR.drawable.gravity_ic_document
    LibraryFilter.IN_PROGRESS -> DsR.drawable.gravity_ic_play
    LibraryFilter.COMPLETED -> DsR.drawable.gravity_ic_check
}
