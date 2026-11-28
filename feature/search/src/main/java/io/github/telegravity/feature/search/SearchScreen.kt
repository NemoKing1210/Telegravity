package io.github.telegravity.feature.search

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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.telegravity.core.designsystem.component.GravityCard
import io.github.telegravity.core.designsystem.component.GravityFocusSurface
import io.github.telegravity.core.designsystem.theme.GravityColors
import io.github.telegravity.core.designsystem.theme.GravityDimens
import io.github.telegravity.core.designsystem.theme.GravitySpacing
import io.github.telegravity.core.model.ChatId
import io.github.telegravity.core.model.ChatKind
import io.github.telegravity.core.model.ChatSummary

@Composable
fun SearchScreen(
    onOpenChat: (ChatId) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SearchViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    SearchContent(
        state = state,
        onAction = viewModel::onAction,
        onOpenChat = onOpenChat,
        modifier = modifier
    )
}

@Composable
fun SearchContent(
    state: SearchUiState,
    onAction: (SearchAction) -> Unit,
    onOpenChat: (ChatId) -> Unit,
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
            text = stringResource(R.string.search_title),
            modifier = Modifier.testTag("search_title"),
            style = MaterialTheme.typography.displayLarge,
            color = GravityColors.TextPrimary
        )
        Spacer(Modifier.height(GravitySpacing.lg))
        SearchField(
            value = state.query,
            onValueChange = { onAction(SearchAction.QueryChanged(it)) }
        )
        Spacer(Modifier.height(GravitySpacing.lg))
        when {
            state.query.trim().length < MIN_QUERY_LENGTH -> Hint(stringResource(R.string.search_hint))
            state.searching -> Hint(stringResource(R.string.search_searching))
            state.results.isEmpty() -> Hint(stringResource(R.string.search_no_results))
            else -> Results(state, onOpenChat)
        }
    }
}

@Composable
private fun Results(state: SearchUiState, onOpenChat: (ChatId) -> Unit) {
    Column {
        Text(
            text = pluralStringResource(R.plurals.search_results, state.results.size, state.results.size),
            modifier = Modifier.testTag("search_results_count"),
            style = MaterialTheme.typography.labelLarge,
            color = GravityColors.TextSecondary
        )
        Spacer(Modifier.height(GravitySpacing.sm))
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("search_results"),
            verticalArrangement = Arrangement.spacedBy(GravitySpacing.sm)
        ) {
            items(items = state.results, key = { it.id.value }) { chat ->
                ResultRow(chat = chat, onClick = { onOpenChat(chat.id) })
            }
        }
    }
}

@Composable
private fun ResultRow(chat: ChatSummary, onClick: () -> Unit) {
    GravityCard(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("search_result_${chat.id.value}")
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = chat.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = GravityColors.TextPrimary
                )
                Text(
                    text = stringResource(chat.kind.labelRes()),
                    style = MaterialTheme.typography.labelMedium,
                    color = GravityColors.TextSecondary
                )
            }
        }
    }
}

@Composable
private fun SearchField(value: String, onValueChange: (String) -> Unit) {
    var focused by remember { mutableStateOf(false) }
    GravityFocusSurface(
        focused = focused,
        background = GravityColors.SurfaceElevated,
        modifier = Modifier.fillMaxWidth()
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = GravityColors.TextPrimary),
            cursorBrush = SolidColor(GravityColors.Accent),
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { focused = it.isFocused }
                .padding(GravitySpacing.md)
                .testTag("search_field")
        )
    }
}

@Composable
private fun Hint(text: String) {
    Text(
        text = text,
        modifier = Modifier.testTag("search_hint"),
        style = MaterialTheme.typography.titleLarge,
        color = GravityColors.TextSecondary
    )
}

private fun ChatKind.labelRes(): Int = when (this) {
    ChatKind.CHANNEL -> R.string.search_kind_channel
    ChatKind.GROUP -> R.string.search_kind_group
    ChatKind.PRIVATE -> R.string.search_kind_private
    ChatKind.SAVED_MESSAGES -> R.string.search_kind_saved
    ChatKind.UNKNOWN -> R.string.search_kind_unknown
}

private const val MIN_QUERY_LENGTH = 2
