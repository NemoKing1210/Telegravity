package io.github.telegravity.feature.chats

import android.icu.text.RelativeDateTimeFormatter
import android.icu.text.RelativeDateTimeFormatter.AbsoluteUnit
import android.icu.text.RelativeDateTimeFormatter.Direction
import android.icu.text.RelativeDateTimeFormatter.RelativeUnit
import android.text.format.DateUtils
import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.telegravity.core.designsystem.R as DsR
import io.github.telegravity.core.designsystem.component.GravityFocusMemory
import io.github.telegravity.core.designsystem.component.GravityHeaderAction
import io.github.telegravity.core.designsystem.component.GravityListRow
import io.github.telegravity.core.designsystem.component.GravityListRowStyle
import io.github.telegravity.core.designsystem.component.GravityPageBody
import io.github.telegravity.core.designsystem.component.GravityPageHeader
import io.github.telegravity.core.designsystem.component.GravityPaginationAction
import io.github.telegravity.core.designsystem.component.GravityStatePane
import io.github.telegravity.core.designsystem.component.GravityStatusTone
import io.github.telegravity.core.designsystem.component.chatInitials
import io.github.telegravity.core.designsystem.component.gravityItemMotion
import io.github.telegravity.core.designsystem.component.rememberGravityFocusMemory
import io.github.telegravity.core.designsystem.theme.GravityColors
import io.github.telegravity.core.designsystem.theme.GravityShapes
import io.github.telegravity.core.designsystem.theme.GravitySpacing
import io.github.telegravity.core.designsystem.theme.currentGravityMetrics
import io.github.telegravity.core.designsystem.theme.isGravityMotionEnabled
import io.github.telegravity.core.model.AppError
import io.github.telegravity.core.model.ChatFilter
import io.github.telegravity.core.model.ChatId
import io.github.telegravity.core.model.ChatKind
import io.github.telegravity.core.model.ChatSummary
import java.text.DateFormat
import java.util.Date
import kotlin.math.abs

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
    val metrics = currentGravityMetrics(railVisible = true)
    val selectedFocus = remember { FocusRequester() }
    val searchLaunch = remember { FocusRequester() }
    val searchInput = remember { FocusRequester() }
    val focusMemory = rememberGravityFocusMemory()
    val folderFocusMemory = rememberGravityFocusMemory()
    var entryHandled by remember { mutableStateOf(false) }
    var searchOpen by rememberSaveable { mutableStateOf(false) }
    var searchFocusPending by remember { mutableStateOf(false) }
    var resetFocusPending by remember { mutableStateOf(false) }
    val hasFolders = state.folders.folders.isNotEmpty()
    LaunchedEffect(hasFolders, resetFocusPending, state.hasRefinements) {
        val folderFocusLost = !hasFolders && folderFocusMemory.lostFocusedItem(emptyList())
        if (folderFocusLost) folderFocusMemory.clear()
        if (folderFocusLost || resetFocusPending && !state.hasRefinements) {
            withFrameNanos { }
            if (!runCatching { selectedFocus.requestFocus() }.getOrDefault(false)) searchLaunch.requestFocus()
            resetFocusPending = false
        }
    }
    val closeSearch = {
        searchOpen = false
        searchFocusPending = false
        onAction(ChatsAction.QueryChanged(""))
        searchLaunch.requestFocus()
        Unit
    }
    BackHandler(enabled = searchOpen, onBack = closeSearch)
    LaunchedEffect(searchOpen, searchFocusPending) {
        if (searchOpen && searchFocusPending) {
            withFrameNanos { }
            searchInput.requestFocus()
            searchFocusPending = false
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        ChatsHeader(searchLaunch, onRefresh = { onAction(ChatsAction.Refresh) }) {
            searchOpen = true
            searchFocusPending = true
        }
        GravityPageBody(metrics) {
            Spacer(Modifier.height(GravitySpacing.md))
            if (hasFolders) {
                FolderStrip(state, onAction, selectedFocus, folderFocusMemory)
                Spacer(Modifier.height(GravitySpacing.xs))
            }
            ChatFilters(state, onAction, selectedFocus.takeUnless { hasFolders })
            if (searchOpen) {
                Spacer(Modifier.height(GravitySpacing.sm))
                ChatsSearchField(state.query, { onAction(ChatsAction.QueryChanged(it)) }, searchInput, closeSearch)
            }
            Spacer(Modifier.height(GravitySpacing.md))
            key(state.folderId, state.filter) {
                ChatList(
                    state = state,
                    selectedFocus = selectedFocus,
                    focusMemory = focusMemory,
                    entryHandled = entryHandled,
                    onEntryHandled = { entryHandled = true },
                    onAction = onAction,
                    onResetFilters = {
                        focusMemory.clear()
                        resetFocusPending = true
                        searchOpen = false
                        searchFocusPending = false
                        onAction(ChatsAction.ResetFilters)
                    },
                    onOpenChat = onOpenChat
                )
            }
        }
    }
}

@Composable
private fun ChatsHeader(searchFocus: FocusRequester, onRefresh: () -> Unit, onSearch: () -> Unit) {
    GravityPageHeader(
        title = stringResource(R.string.chats_title),
        iconRes = DsR.drawable.gravity_ic_chats,
        titleModifier = Modifier.testTag("chats_title")
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(GravitySpacing.sm)) {
            GravityHeaderAction(
                label = stringResource(R.string.chats_search),
                iconRes = DsR.drawable.gravity_ic_search,
                onClick = onSearch,
                modifier = Modifier.focusRequester(searchFocus).testTag("chats_search_toggle")
            )
            GravityHeaderAction(
                label = stringResource(R.string.chats_refresh),
                iconRes = DsR.drawable.gravity_ic_retry,
                onClick = onRefresh,
                modifier = Modifier.testTag("chats_refresh")
            )
        }
    }
}

/**
 * Cards keep the same geometry as global Search. The whole card opens the chat, so there is one
 * focusable target per chat and the unread count never traps focus on its own.
 */
@Composable
private fun ChatList(
    state: ChatsUiState,
    selectedFocus: FocusRequester,
    focusMemory: GravityFocusMemory,
    entryHandled: Boolean,
    onEntryHandled: () -> Unit,
    onAction: (ChatsAction) -> Unit,
    onResetFilters: () -> Unit,
    onOpenChat: (ChatId) -> Unit
) {
    val motion = isGravityMotionEnabled()
    val listState = rememberLazyListState()
    val ids = remember(state.chats) { state.chats.map { it.id.value.toString() } }
    LaunchedEffect(ids, state.loading) {
        val lostFocus = focusMemory.lostFocusedItem(ids)
        if (lostFocus || (!entryHandled && !state.loading)) {
            if (focusMemory.key != null && ids.isNotEmpty()) {
                focusMemory.restore(listState, ids)
            } else {
                if (lostFocus) focusMemory.clear()
                withFrameNanos { }
                selectedFocus.requestFocus()
            }
            onEntryHandled()
        }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .testTag("chats_list"),
        verticalArrangement = Arrangement.spacedBy(GravitySpacing.xs),
        contentPadding = PaddingValues(bottom = GravitySpacing.lg)
    ) {
        if (!state.hasChats) {
            item(key = "empty") { ChatListStatus(state, onAction, onResetFilters) }
        }
        itemsIndexed(items = state.chats, key = { _, chat -> chat.id.value.toString() }) { index, chat ->
            ChatRow(
                chat = chat,
                onClick = { onOpenChat(chat.id) },
                modifier = gravityItemMotion(motion)
                    .then(focusMemory.focused(chat.id.value.toString(), index))
                    .testTag("chat_${chat.id.value}")
            )
        }
        if (state.showLoadMore && state.blockingError == null) {
            item(key = "load_more") {
                LoadMoreRow(state = state, onAction = onAction, modifier = gravityItemMotion(motion))
            }
        }
    }
}

@Composable
private fun ChatRow(chat: ChatSummary, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val initials = chatInitials(chat.title)
    GravityListRow(
        title = chat.title,
        onClick = onClick,
        modifier = modifier,
        supportingText = metaText(chat),
        trailingText = when {
            chat.unreadCount > 0 -> pluralStringResource(R.plurals.chats_unread, chat.unreadCount, chat.unreadCount)
            chat.isMarkedUnread -> stringResource(R.string.chats_marked_unread)
            else -> null
        },
        leadingIconRes = if (initials.isEmpty()) chat.kind.iconRes() else null,
        leadingLabel = initials.takeIf { it.isNotEmpty() },
        style = GravityListRowStyle.CHAT_CARD
    )
}

@Composable
private fun metaText(chat: ChatSummary): String {
    val kind = stringResource(chat.kind.labelRes())
    val timestamp = chat.lastMessageAtEpochMs ?: return kind
    return stringResource(R.string.chats_row_meta, kind, chatActivityTime(timestamp))
}

@Composable
private fun chatActivityTime(timestamp: Long): String {
    val locale = LocalConfiguration.current.locales[0]
    val delta = System.currentTimeMillis() - timestamp
    val elapsed = abs(delta)
    if (elapsed >= DateUtils.WEEK_IN_MILLIS) {
        return remember(locale, timestamp) {
            DateFormat.getDateInstance(DateFormat.MEDIUM, locale).format(Date(timestamp))
        }
    }
    val formatter = remember(locale) { RelativeDateTimeFormatter.getInstance(locale) }
    val direction = if (delta >= 0L) Direction.LAST else Direction.NEXT
    return when {
        elapsed < DateUtils.MINUTE_IN_MILLIS -> formatter.format(Direction.PLAIN, AbsoluteUnit.NOW)
        elapsed < DateUtils.HOUR_IN_MILLIS ->
            formatter.format((elapsed / DateUtils.MINUTE_IN_MILLIS).toDouble(), direction, RelativeUnit.MINUTES)
        elapsed < DateUtils.DAY_IN_MILLIS ->
            formatter.format((elapsed / DateUtils.HOUR_IN_MILLIS).toDouble(), direction, RelativeUnit.HOURS)
        else -> formatter.format((elapsed / DateUtils.DAY_IN_MILLIS).toDouble(), direction, RelativeUnit.DAYS)
    }.orEmpty()
}

@Composable
private fun LoadMoreRow(state: ChatsUiState, onAction: (ChatsAction) -> Unit, modifier: Modifier) {
    val retry = state.pageError != null && !state.loadingMore
    GravityPaginationAction(
        label = stringResource(
            when {
                state.loadingMore -> R.string.chats_loading_more
                retry -> R.string.chats_retry_load_more
                else -> R.string.chats_load_more
            }
        ),
        onClick = { onAction(ChatsAction.LoadMore) },
        modifier = modifier.fillMaxWidth().testTag(if (retry) "chats_retry_load_more" else "chats_load_more"),
        loading = state.loadingMore,
        retry = retry,
        supportingText = if (retry) stringResource(R.string.chats_page_error) else null
    )
}

@Composable
private fun ChatListStatus(state: ChatsUiState, onAction: (ChatsAction) -> Unit, onResetFilters: () -> Unit) {
    when {
        state.loading -> GravityStatePane(
            title = stringResource(R.string.chats_loading),
            modifier = Modifier.testTag("chats_loading")
        )
        state.blockingError != null -> GravityStatePane(
            title = errorText(state.blockingError),
            modifier = Modifier.testTag("chats_error"),
            tone = GravityStatusTone.ERROR,
            actionLabel = stringResource(R.string.chats_retry),
            onAction = { onAction(ChatsAction.Refresh) },
            actionModifier = Modifier.testTag("chats_retry")
        )
        else -> EmptyChats(state, onResetFilters)
    }
}

@Composable
private fun EmptyChats(state: ChatsUiState, onResetFilters: () -> Unit) {
    val title = when {
        state.hasRefinements -> R.string.chats_no_matches
        state.folderId != null -> R.string.chats_empty_folder
        state.filter == ChatFilter.ARCHIVED -> R.string.chats_empty_archive
        else -> R.string.chats_empty_title
    }
    Column(
        modifier = Modifier.fillMaxWidth()
            .background(GravityColors.Surface, GravityShapes.card)
            .padding(GravitySpacing.md)
            .testTag("chats_empty"),
        verticalArrangement = Arrangement.spacedBy(GravitySpacing.sm)
    ) {
        GravityStatePane(
            title = stringResource(title),
            body = if (title == R.string.chats_empty_title) stringResource(R.string.chats_empty_body) else null
        )
        if (state.hasRefinements) {
            GravityHeaderAction(
                label = stringResource(R.string.chats_reset_filters),
                iconRes = DsR.drawable.gravity_ic_clear,
                onClick = onResetFilters,
                modifier = Modifier.fillMaxWidth().testTag("chats_reset_filters")
            )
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

private fun ChatKind.labelRes(): Int = when (this) {
    ChatKind.CHANNEL -> R.string.chats_kind_channel
    ChatKind.GROUP -> R.string.chats_kind_group
    ChatKind.PRIVATE -> R.string.chats_kind_private
    ChatKind.SAVED_MESSAGES -> R.string.chats_kind_saved
    ChatKind.UNKNOWN -> R.string.chats_kind_unknown
}

@DrawableRes
private fun ChatKind.iconRes(): Int = when (this) {
    ChatKind.CHANNEL -> DsR.drawable.gravity_ic_channel
    ChatKind.GROUP -> DsR.drawable.gravity_ic_group
    ChatKind.PRIVATE -> DsR.drawable.gravity_ic_private
    ChatKind.SAVED_MESSAGES -> DsR.drawable.gravity_ic_saved
    ChatKind.UNKNOWN -> DsR.drawable.gravity_ic_private
}
