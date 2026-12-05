package io.github.telegravity.feature.conversation

import android.text.format.DateUtils
import android.text.format.Formatter
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import io.github.telegravity.core.designsystem.R as DsR
import io.github.telegravity.core.designsystem.component.GravityChip
import io.github.telegravity.core.designsystem.component.GravityListRow
import io.github.telegravity.core.designsystem.theme.GravitySpacing
import io.github.telegravity.core.model.MediaItem
import io.github.telegravity.core.model.MediaKind

@Composable
internal fun MediaFilters(
    selected: ConversationMediaFilter,
    selectedFocus: FocusRequester,
    onSelect: (ConversationMediaFilter) -> Unit
) {
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(GravitySpacing.sm),
        contentPadding = PaddingValues(horizontal = GravitySpacing.xs, vertical = GravitySpacing.xs)
    ) {
        items(ConversationMediaFilter.entries, key = { it.name }) { filter ->
            val isSelected = filter == selected
            GravityChip(
                label = stringResource(filter.labelRes()),
                iconRes = filter.iconRes(),
                selected = isSelected,
                onClick = { onSelect(filter) },
                modifier = Modifier
                    .then(if (isSelected) Modifier.focusRequester(selectedFocus) else Modifier)
                    .testTag("conversation_media_filter_${filter.name.lowercase()}")
            )
        }
    }
}

@Composable
internal fun CompactMediaRow(item: MediaItem, onClick: () -> Unit, modifier: Modifier) {
    val context = LocalContext.current
    val caption = item.caption?.takeIf { it.isNotBlank() && it != item.fileName }
    val bestTitle = if (item.kind == MediaKind.AUDIO) caption ?: item.fileName else item.fileName
    val secondary = if (bestTitle == item.fileName) caption else item.fileName
    val duration = item.durationMs?.takeIf { it > 0 }?.let { DateUtils.formatElapsedTime(it / 1000L) }
    val size = item.sizeBytes?.takeIf { it > 0 }?.let { Formatter.formatShortFileSize(context, it) }
    GravityListRow(
        title = bestTitle,
        onClick = onClick,
        modifier = modifier,
        supportingText = secondary,
        trailingText = if (item.kind == MediaKind.AUDIO) duration ?: size else size,
        leadingIconRes = item.kind.iconRes()
    )
}

private fun ConversationMediaFilter.labelRes(): Int = when (this) {
    ConversationMediaFilter.ALL -> R.string.conversation_media_filter_all
    ConversationMediaFilter.VIDEO -> R.string.conversation_media_video
    ConversationMediaFilter.AUDIO -> R.string.conversation_media_audio
    ConversationMediaFilter.FILES -> R.string.conversation_media_filter_files
}

private fun ConversationMediaFilter.iconRes(): Int = when (this) {
    ConversationMediaFilter.ALL -> DsR.drawable.gravity_ic_library
    ConversationMediaFilter.VIDEO -> DsR.drawable.gravity_ic_video
    ConversationMediaFilter.AUDIO -> DsR.drawable.gravity_ic_audio
    ConversationMediaFilter.FILES -> DsR.drawable.gravity_ic_document
}
