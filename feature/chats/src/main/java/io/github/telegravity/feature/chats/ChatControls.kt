package io.github.telegravity.feature.chats

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import io.github.telegravity.core.designsystem.R as DsR
import io.github.telegravity.core.designsystem.component.GravityChip
import io.github.telegravity.core.designsystem.component.GravityFocusMemory
import io.github.telegravity.core.designsystem.component.GravityHeaderAction
import io.github.telegravity.core.designsystem.component.GravitySearchBar
import io.github.telegravity.core.designsystem.component.GravitySwitch
import io.github.telegravity.core.designsystem.component.GravityTab
import io.github.telegravity.core.designsystem.component.gravityTabStripSurface
import io.github.telegravity.core.designsystem.theme.GravitySpacing
import io.github.telegravity.core.model.ChatFilter

@Composable
internal fun FolderStrip(
    state: ChatsUiState,
    onAction: (ChatsAction) -> Unit,
    selectedFocus: FocusRequester,
    focusMemory: GravityFocusMemory
) {
    val tabs = remember(state.folders) {
        state.folders.folders.map { FolderTab(id = it.id, title = it.title) }.toMutableList().apply {
            add(state.folders.mainPosition.coerceIn(0, size), FolderTab())
            add(FolderTab(archive = true))
        }
    }
    val selectedIndex = tabs.indexOfFirst { it.isSelected(state) }.coerceAtLeast(0)
    val stripState = rememberLazyListState(initialFirstVisibleItemIndex = (selectedIndex - 2).coerceAtLeast(0))
    LaunchedEffect(tabs, selectedIndex) {
        val keys = tabs.map { it.key }
        if (focusMemory.lostFocusedItem(keys)) {
            focusMemory.restore(stripState, keys)
        } else if (stripState.layoutInfo.visibleItemsInfo.none { it.index == selectedIndex }) {
            stripState.scrollToItem(selectedIndex)
        }
    }
    LazyRow(
        state = stripState,
        modifier = Modifier.fillMaxWidth()
            .gravityTabStripSurface()
            .testTag("chats_folders"),
        horizontalArrangement = Arrangement.spacedBy(GravitySpacing.xs),
        contentPadding = PaddingValues(horizontal = GravitySpacing.xs, vertical = GravitySpacing.xs)
    ) {
        itemsIndexed(tabs, key = { _, tab -> tab.key }) { index, tab ->
            val selected = tab.isSelected(state)
            GravityTab(
                label = tab.title ?: stringResource(
                    if (tab.archive) R.string.chats_filter_archived else R.string.chats_all_chats
                ),
                iconRes = when {
                    tab.archive -> DsR.drawable.gravity_ic_archive
                    tab.id == null -> DsR.drawable.gravity_ic_chats
                    else -> DsR.drawable.gravity_ic_folder
                },
                selected = selected,
                onClick = {
                    if (tab.archive) onAction(ChatsAction.SelectArchive) else onAction(ChatsAction.SelectFolder(tab.id))
                },
                modifier = Modifier
                    .then(if (selected) Modifier.focusRequester(selectedFocus) else Modifier)
                    .then(focusMemory.focused(tab.key, index))
                    .testTag("chats_folder_${tab.key}")
            )
        }
    }
}

@Composable
internal fun ChatFilters(state: ChatsUiState, onAction: (ChatsAction) -> Unit, selectedFocus: FocusRequester?) {
    val hasFolders = state.folders.folders.isNotEmpty()
    val filters = when {
        hasFolders && state.filter == ChatFilter.ARCHIVED -> emptyList()
        hasFolders -> ChatFilter.entries.filterNot { it == ChatFilter.ARCHIVED }
        else -> ChatFilter.entries
    }
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(GravitySpacing.sm),
        contentPadding = PaddingValues(horizontal = GravitySpacing.xs, vertical = GravitySpacing.xs)
    ) {
        items(filters, key = { it.name }) { filter ->
            GravityChip(
                label = stringResource(filter.labelRes()),
                iconRes = filter.iconRes(),
                selected = filter == state.filter,
                onClick = { onAction(ChatsAction.SelectFilter(filter)) },
                modifier = Modifier
                    .then(
                        if (selectedFocus != null && filter == state.filter) {
                            Modifier.focusRequester(selectedFocus)
                        } else {
                            Modifier
                        }
                    )
                    .testTag("chats_filter_${filter.name.lowercase()}")
            )
        }
        item(key = "unread") {
            GravitySwitch(
                label = stringResource(R.string.chats_unread_only),
                checked = state.unreadOnly,
                onCheckedChange = { onAction(ChatsAction.ToggleUnread) },
                modifier = Modifier.testTag("chats_unread_only")
            )
        }
    }
}

@Composable
internal fun ChatsSearchField(query: String, onChange: (String) -> Unit, focus: FocusRequester, onClose: () -> Unit) {
    GravitySearchBar(
        query = query,
        label = stringResource(R.string.chats_search_hint),
        onQueryChange = onChange,
        inputModifier = Modifier.focusRequester(focus).testTag("chats_search_input")
    ) {
        GravityHeaderAction(
            label = stringResource(R.string.chats_search_close),
            iconRes = DsR.drawable.gravity_ic_clear,
            onClick = onClose,
            modifier = Modifier.testTag("chats_search_close")
        )
    }
}

private data class FolderTab(val id: Long? = null, val title: String? = null, val archive: Boolean = false) {
    val key: String
        get() = id?.toString() ?: if (archive) "archive" else "main"

    fun isSelected(state: ChatsUiState): Boolean = if (archive) {
        state.filter == ChatFilter.ARCHIVED
    } else {
        state.folderId == id && state.filter != ChatFilter.ARCHIVED
    }
}

private fun ChatFilter.labelRes(): Int = when (this) {
    ChatFilter.ALL -> R.string.chats_filter_all
    ChatFilter.CHANNELS -> R.string.chats_filter_channels
    ChatFilter.GROUPS -> R.string.chats_filter_groups
    ChatFilter.PRIVATE -> R.string.chats_filter_private
    ChatFilter.ARCHIVED -> R.string.chats_filter_archived
}

private fun ChatFilter.iconRes(): Int = when (this) {
    ChatFilter.ALL -> DsR.drawable.gravity_ic_chats
    ChatFilter.CHANNELS -> DsR.drawable.gravity_ic_channel
    ChatFilter.GROUPS -> DsR.drawable.gravity_ic_group
    ChatFilter.PRIVATE -> DsR.drawable.gravity_ic_private
    ChatFilter.ARCHIVED -> DsR.drawable.gravity_ic_archive
}
