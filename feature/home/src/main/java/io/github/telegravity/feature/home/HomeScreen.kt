package io.github.telegravity.feature.home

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
import kotlin.math.roundToInt

@Composable
fun HomeScreen(
    onOpenMedia: (chatId: Long, messageId: Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    HomeContent(
        state = state,
        onAction = viewModel::onAction,
        onOpenMedia = onOpenMedia,
        modifier = modifier
    )
}

@Composable
fun HomeContent(
    state: HomeUiState,
    onAction: (HomeAction) -> Unit,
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
            text = stringResource(R.string.home_title),
            modifier = Modifier.testTag("home_title"),
            style = MaterialTheme.typography.displayLarge,
            color = GravityColors.TextPrimary
        )
        Spacer(Modifier.height(GravitySpacing.lg))
        when {
            state.loading -> Text(
                text = stringResource(R.string.home_loading),
                modifier = Modifier.testTag("home_loading"),
                style = MaterialTheme.typography.titleLarge,
                color = GravityColors.TextPrimary
            )
            state.error != null -> ErrorPane(onRetry = { onAction(HomeAction.Refresh) })
            state.continueWatching.isEmpty() -> EmptyPane()
            else -> ContinueWatching(
                items = state.continueWatching,
                onOpenMedia = onOpenMedia
            )
        }
    }
}

@Composable
private fun ContinueWatching(items: List<ContinueWatchingItem>, onOpenMedia: (Long, Long) -> Unit) {
    Column {
        Text(
            text = stringResource(R.string.home_continue_title),
            modifier = Modifier.testTag("home_continue_title"),
            style = MaterialTheme.typography.headlineLarge,
            color = GravityColors.TextPrimary
        )
        Spacer(Modifier.height(GravitySpacing.md))
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("home_continue_list"),
            verticalArrangement = Arrangement.spacedBy(GravitySpacing.sm)
        ) {
            items(items = items, key = { it.messageId }) { item ->
                GravityCard(
                    onClick = { onOpenMedia(item.chatId, item.messageId) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_item_${item.messageId}")
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleLarge,
                                color = GravityColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(GravitySpacing.xs))
                            Text(
                                text = stringResource(
                                    R.string.home_progress,
                                    (item.progress.fraction * 100).roundToInt()
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = GravityColors.TextSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyPane() {
    Column(modifier = Modifier.testTag("home_empty")) {
        Text(
            text = stringResource(R.string.home_empty_title),
            style = MaterialTheme.typography.titleLarge,
            color = GravityColors.TextPrimary
        )
        Spacer(Modifier.height(GravitySpacing.xs))
        Text(
            text = stringResource(R.string.home_empty_body),
            style = MaterialTheme.typography.bodyLarge,
            color = GravityColors.TextSecondary
        )
    }
}

@Composable
private fun ErrorPane(onRetry: () -> Unit) {
    Column(
        modifier = Modifier.testTag("home_error"),
        verticalArrangement = Arrangement.spacedBy(GravitySpacing.sm)
    ) {
        Text(
            text = stringResource(R.string.home_error),
            style = MaterialTheme.typography.titleLarge,
            color = GravityColors.Error
        )
        GravityCard(onClick = onRetry, modifier = Modifier.testTag("home_retry")) {
            Text(
                text = stringResource(R.string.home_retry),
                style = MaterialTheme.typography.labelLarge,
                color = GravityColors.TextPrimary
            )
        }
    }
}
