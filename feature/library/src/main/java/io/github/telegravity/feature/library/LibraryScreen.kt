package io.github.telegravity.feature.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.telegravity.core.designsystem.component.GravityCard
import io.github.telegravity.core.designsystem.theme.GravityColors
import io.github.telegravity.core.designsystem.theme.GravityDimens
import io.github.telegravity.core.designsystem.theme.GravitySpacing

@Composable
fun LibraryScreen(
    onOpenMedia: (chatId: Long, messageId: Long) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier,
    viewModel: LibraryViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LibraryContent(
        state = state,
        onAction = viewModel::onAction,
        onOpenMedia = onOpenMedia,
        modifier = modifier
    )
}

@Composable
fun LibraryContent(
    state: LibraryUiState,
    onAction: (LibraryAction) -> Unit,
    onOpenMedia: (chatId: Long, messageId: Long) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(
                horizontal = GravityDimens.contentHorizontalPadding,
                vertical = GravitySpacing.xl
            )
    ) {
        Text(
            text = stringResource(R.string.library_title),
            modifier = Modifier.testTag("library_title"),
            style = MaterialTheme.typography.displayLarge,
            color = GravityColors.TextPrimary
        )
        Spacer(Modifier.height(GravitySpacing.lg))
        when {
            state.loading -> Text(
                text = stringResource(R.string.library_loading),
                modifier = Modifier.testTag("library_loading"),
                style = MaterialTheme.typography.titleLarge,
                color = GravityColors.TextPrimary
            )
            state.error != null -> ErrorPane(onRetry = { onAction(LibraryAction.Refresh) })
            state.history.isEmpty() && state.favorites.isEmpty() -> EmptyPane()
            else -> Sections(state, onOpenMedia)
        }
    }
}

@Composable
private fun Sections(state: LibraryUiState, onOpenMedia: (Long, Long) -> Unit) {
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(GravitySpacing.lg)) {
        if (state.history.isNotEmpty()) {
            Section(
                title = stringResource(R.string.library_history_title),
                tag = "library_history",
                entries = state.history,
                onOpenMedia = onOpenMedia
            )
        }
        if (state.favorites.isNotEmpty()) {
            Section(
                title = stringResource(R.string.library_favorites_title),
                tag = "library_favorites",
                entries = state.favorites,
                onOpenMedia = onOpenMedia
            )
        }
    }
}

@Composable
private fun Section(title: String, tag: String, entries: List<LibraryEntry>, onOpenMedia: (Long, Long) -> Unit) {
    Column(modifier = Modifier.testTag(tag)) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineLarge,
            color = GravityColors.TextPrimary
        )
        Spacer(Modifier.height(GravitySpacing.sm))
        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(GravitySpacing.sm)
        ) {
            items(items = entries, key = { it.messageId }) { entry ->
                EntryRow(entry, onClick = { onOpenMedia(entry.chatId, entry.messageId) })
            }
        }
    }
}

@Composable
private fun EntryRow(entry: LibraryEntry, onClick: () -> Unit) {
    GravityCard(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("library_item_${entry.messageId}")
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = GravityColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                entry.progressPercent?.let { percent ->
                    Spacer(Modifier.height(GravitySpacing.xs))
                    Text(
                        text = stringResource(R.string.library_progress, percent),
                        style = MaterialTheme.typography.labelMedium,
                        color = GravityColors.TextSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyPane() {
    Column(modifier = Modifier.testTag("library_empty")) {
        Text(
            text = stringResource(R.string.library_empty_title),
            style = MaterialTheme.typography.titleLarge,
            color = GravityColors.TextPrimary
        )
        Spacer(Modifier.height(GravitySpacing.xs))
        Text(
            text = stringResource(R.string.library_empty_body),
            style = MaterialTheme.typography.bodyLarge,
            color = GravityColors.TextSecondary
        )
    }
}

@Composable
private fun ErrorPane(onRetry: () -> Unit) {
    Column(
        modifier = Modifier.testTag("library_error"),
        verticalArrangement = Arrangement.spacedBy(GravitySpacing.sm)
    ) {
        Text(
            text = stringResource(R.string.library_error),
            style = MaterialTheme.typography.titleLarge,
            color = GravityColors.Error
        )
        GravityCard(onClick = onRetry, modifier = Modifier.testTag("library_retry")) {
            Text(
                text = stringResource(R.string.library_retry),
                style = MaterialTheme.typography.labelLarge,
                color = GravityColors.TextPrimary
            )
        }
    }
}
