package io.github.telegravity.feature.home

import android.text.format.DateUtils
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import io.github.telegravity.core.designsystem.R as DsR
import io.github.telegravity.core.designsystem.component.GravityBrowseGrid
import io.github.telegravity.core.designsystem.component.GravityListRow
import io.github.telegravity.core.designsystem.component.GravityListRowStyle
import io.github.telegravity.core.designsystem.component.GravityMediaTile
import io.github.telegravity.core.designsystem.component.GravitySectionHeading
import io.github.telegravity.core.designsystem.component.gravityItemMotion
import io.github.telegravity.core.designsystem.component.rememberGravityFocusMemory
import io.github.telegravity.core.designsystem.theme.GravitySpacing
import io.github.telegravity.core.designsystem.theme.isGravityMotionEnabled
import io.github.telegravity.core.model.ChatId
import io.github.telegravity.core.model.ChatSummary
import io.github.telegravity.core.model.MediaKind

@Composable
internal fun HomeFeed(
    state: HomeUiState,
    onOpenMedia: (Long, Long) -> Unit,
    onOpenChannel: (ChatId) -> Unit,
    artwork: @Composable (Long, Long) -> Unit
) {
    val slots = remember(state.continueWatching, state.recentMedia, state.channels) { state.feedSlots() }
    val keys = remember(slots) { slots.map { it.key } }
    val motion = isGravityMotionEnabled()
    val grid = rememberLazyGridState()
    val memory = rememberGravityFocusMemory()
    val removedIndex = remember(keys) { memory.removedItemIndex(keys) }
    val entry = remember { FocusRequester() }
    val firstTile = slots.indexOfFirst { it !is HomeSlot.Heading }
    var initialized by remember { mutableStateOf(false) }
    LaunchedEffect(keys) {
        if ((!initialized || removedIndex != null) && firstTile >= 0) {
            if (memory.key != null) {
                val focusable = slots.filterNot { it is HomeSlot.Heading }.mapTo(mutableSetOf()) { it.key }
                memory.restore(grid, keys, removedIndex, focusable::contains)
            } else {
                grid.scrollToItem(0)
                withFrameNanos { }
                entry.requestFocus()
            }
        }
    }

    GravityBrowseGrid(
        state = grid,
        modifier = Modifier.fillMaxSize().testTag("home_feed"),
        verticalArrangement = Arrangement.spacedBy(GravitySpacing.sm),
        contentPadding = PaddingValues(bottom = GravitySpacing.md)
    ) { columns ->
        itemsIndexed(
            items = slots,
            key = { _, slot -> slot.key },
            span = { index, slot ->
                GridItemSpan(
                    when (slot) {
                        is HomeSlot.Heading -> maxLineSpan
                        is HomeSlot.Channel -> if (columns <= 3) maxLineSpan else 2
                        is HomeSlot.Media -> if (columns > 1 && index == firstTile) maxLineSpan else 1
                    }
                )
            }
        ) { index, slot ->
            val focus = if (slot is HomeSlot.Heading) {
                Modifier
            } else {
                val initialFocus = if (index == firstTile) Modifier.focusRequester(entry) else Modifier
                initialFocus.then(memory.focused(slot.key, index)).onFocusChanged {
                    if (it.isFocused) initialized = true
                }
            }
            HomeTile(
                slot,
                gravityItemMotion(motion).then(focus),
                onOpenMedia,
                onOpenChannel,
                artwork,
                featured = columns > 1 && index == firstTile
            )
        }
    }
}

@Composable
private fun HomeTile(
    slot: HomeSlot,
    modifier: Modifier,
    onOpenMedia: (Long, Long) -> Unit,
    onOpenChannel: (ChatId) -> Unit,
    artwork: @Composable (Long, Long) -> Unit,
    featured: Boolean
) {
    when (slot) {
        is HomeSlot.Heading -> GravitySectionHeading(
            title = stringResource(slot.title),
            iconRes = slot.iconRes,
            modifier = modifier.padding(top = GravitySpacing.md).testTag(slot.key)
        )
        is HomeSlot.Media -> HomeMediaCard(slot, modifier, onOpenMedia, artwork, featured)
        is HomeSlot.Channel -> ChannelCard(slot.chat, modifier, onOpenChannel)
    }
}

@Composable
private fun HomeMediaCard(
    slot: HomeSlot.Media,
    modifier: Modifier,
    onOpenMedia: (Long, Long) -> Unit,
    artwork: @Composable (Long, Long) -> Unit,
    featured: Boolean
) {
    val resume = (slot as? HomeSlot.Resume)?.item
    val recent = (slot as? HomeSlot.Recent)?.item
    val tagPrefix = if (resume != null) "home_item" else "home_recent"
    val badge = recent?.item?.durationMs?.takeIf { it > 0 }?.let { DateUtils.formatElapsedTime(it / 1000L) }
    GravityMediaTile(
        title = slot.title,
        onClick = { onOpenMedia(slot.chatId, slot.messageId) },
        modifier = modifier.testTag("${tagPrefix}_${slot.messageId}"),
        supportingText = recent?.chatTitle,
        badge = badge,
        progressLabel = resume?.let { ResumePositionLabel(it) },
        progress = resume?.progress?.fraction,
        iconRes = recent?.item?.kind?.iconRes() ?: DsR.drawable.gravity_ic_playback,
        featuredAction = if (featured) {
            stringResource(if (resume != null) R.string.home_resume_media else R.string.home_open_media)
        } else {
            null
        },
        artwork = { artwork(slot.chatId, slot.messageId) }
    )
}

@Composable
private fun ResumePositionLabel(item: ContinueWatchingItem): String =
    item.durationMs.takeIf { it > 0L }?.let { duration ->
        stringResource(
            R.string.home_position_time,
            DateUtils.formatElapsedTime(item.positionMs / 1000L),
            DateUtils.formatElapsedTime(duration / 1000L)
        )
    } ?: stringResource(R.string.home_progress, item.percentWatched)

private fun MediaKind.iconRes(): Int = when (this) {
    MediaKind.VIDEO -> DsR.drawable.gravity_ic_video
    MediaKind.PHOTO -> DsR.drawable.gravity_ic_photo
    MediaKind.AUDIO -> DsR.drawable.gravity_ic_audio
    MediaKind.DOCUMENT, MediaKind.UNKNOWN -> DsR.drawable.gravity_ic_document
}

@Composable
private fun ChannelCard(chat: ChatSummary, modifier: Modifier, onOpenChannel: (ChatId) -> Unit) {
    GravityListRow(
        title = chat.title,
        trailingText = if (chat.unreadCount > 0) {
            pluralStringResource(R.plurals.home_unread, chat.unreadCount, chat.unreadCount)
        } else {
            null
        },
        leadingIconRes = DsR.drawable.gravity_ic_channel,
        onClick = { onOpenChannel(chat.id) },
        modifier = modifier.testTag("home_channel_${chat.id.value}"),
        style = GravityListRowStyle.CHAT_CARD
    )
}

private sealed interface HomeSlot {
    val key: String

    data class Heading(override val key: String, val title: Int, val iconRes: Int) : HomeSlot
    sealed interface Media : HomeSlot {
        val chatId: Long
        val messageId: Long
        val title: String

        override val key: String
            get() = "media/$chatId/$messageId"
    }

    data class Resume(val item: ContinueWatchingItem) : Media {
        override val chatId get() = item.chatId
        override val messageId get() = item.messageId
        override val title get() = item.title
    }

    data class Recent(val item: RecentHomeMedia) : Media {
        override val chatId get() = item.item.key.chatId.value
        override val messageId get() = item.item.key.messageId.value
        override val title get() = item.item.caption ?: item.item.fileName
    }

    data class Channel(val chat: ChatSummary) : HomeSlot {
        override val key = "channel/${chat.id.value}"
    }
}

private fun HomeUiState.feedSlots(): List<HomeSlot> = buildList {
    if (continueWatching.isNotEmpty()) {
        add(HomeSlot.Heading("home_continue_title", R.string.home_continue_title, DsR.drawable.gravity_ic_playback))
        continueWatching.forEach { add(HomeSlot.Resume(it)) }
    }
    if (recentMedia.isNotEmpty()) {
        add(HomeSlot.Heading("home_recent_title", R.string.home_recent_title, DsR.drawable.gravity_ic_clock))
        recentMedia.forEach { add(HomeSlot.Recent(it)) }
    }
    if (channels.isNotEmpty()) {
        add(HomeSlot.Heading("home_channels_title", R.string.home_channels_title, DsR.drawable.gravity_ic_channel))
        channels.forEach { add(HomeSlot.Channel(it)) }
    }
}
