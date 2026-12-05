package io.github.telegravity.feature.home

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.telegravity.core.designsystem.R as DsR
import io.github.telegravity.core.designsystem.component.GravityHeaderAction
import io.github.telegravity.core.designsystem.component.GravityPageBody
import io.github.telegravity.core.designsystem.component.GravityPageHeader
import io.github.telegravity.core.designsystem.component.GravityStatePane
import io.github.telegravity.core.designsystem.component.GravityStatusTone
import io.github.telegravity.core.designsystem.theme.GravityColors
import io.github.telegravity.core.designsystem.theme.GravitySpacing
import io.github.telegravity.core.designsystem.theme.currentGravityMetrics
import io.github.telegravity.core.model.ChatId

@Composable
fun HomeScreen(
    onOpenMedia: (chatId: Long, messageId: Long) -> Unit,
    onBrowseChats: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = hiltViewModel(),
    artwork: @Composable (Long, Long) -> Unit = { _, _ -> },
    onOpenChannel: (ChatId) -> Unit = {}
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    HomeContent(
        state = state,
        onAction = viewModel::onAction,
        onOpenMedia = onOpenMedia,
        onBrowseChats = onBrowseChats,
        modifier = modifier,
        artwork = artwork,
        onOpenChannel = onOpenChannel
    )
}

@Composable
fun HomeContent(
    state: HomeUiState,
    onAction: (HomeAction) -> Unit,
    onOpenMedia: (chatId: Long, messageId: Long) -> Unit,
    onBrowseChats: () -> Unit,
    modifier: Modifier = Modifier,
    artwork: @Composable (Long, Long) -> Unit = { _, _ -> },
    onOpenChannel: (ChatId) -> Unit = {}
) {
    val metrics = currentGravityMetrics(railVisible = true)
    Column(modifier = modifier.fillMaxSize()) {
        GravityPageHeader(
            title = stringResource(R.string.home_title),
            iconRes = DsR.drawable.gravity_ic_home,
            titleModifier = Modifier.testTag("home_title"),
            modifier = Modifier.testTag("home_header"),
            actions = if (state.hasContent) ({ BrowseChatsEntry(onBrowseChats) }) else null
        )
        GravityPageBody(metrics) {
            Spacer(Modifier.height(GravitySpacing.md))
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
                    if (state.error != null || state.loading) {
                        HomeStatus(hasError = state.error != null)
                        Spacer(Modifier.height(GravitySpacing.sm))
                    }
                    HomeFeed(state, onOpenMedia, onOpenChannel, artwork)
                }
            }
        }
    }
}

@Composable
private fun HomeStatus(hasError: Boolean) {
    val message = if (hasError) R.string.home_error_cached else R.string.home_refreshing
    val tag = if (hasError) "home_inline_error" else "home_refreshing"
    Text(
        text = stringResource(message),
        modifier = Modifier.testTag(tag),
        style = MaterialTheme.typography.labelMedium,
        color = if (hasError) GravityColors.Warning else GravityColors.TextSecondary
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

@Composable
private fun BrowseChatsEntry(onBrowseChats: () -> Unit) {
    GravityHeaderAction(
        label = stringResource(R.string.home_browse_chats),
        iconRes = DsR.drawable.gravity_ic_chats,
        onClick = onBrowseChats,
        modifier = Modifier.widthIn(max = 200.dp).testTag("home_browse_chats")
    )
}
