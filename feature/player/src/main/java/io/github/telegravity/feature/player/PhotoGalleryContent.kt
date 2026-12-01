package io.github.telegravity.feature.player

import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.media3.common.util.UnstableApi
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.telegravity.core.designsystem.R as DsR
import io.github.telegravity.core.designsystem.component.GravityCard
import io.github.telegravity.core.designsystem.theme.GravityColors
import io.github.telegravity.core.designsystem.theme.GravitySpacing
import io.github.telegravity.core.designsystem.theme.currentGravityMetrics
import io.github.telegravity.core.model.AppError

@OptIn(UnstableApi::class)
@Composable
internal fun PhotoGalleryContent(
    position: PhotoGalleryPosition?,
    state: PlayerUiState,
    onAction: (PlayerAction) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val viewport = remember { FocusRequester() }
    val back = remember { FocusRequester() }
    val retry = remember { FocusRequester() }
    var viewportFocused by remember { mutableStateOf(false) }
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val media = state.forGallery(position)
    val hasError = media.error != null
    val positionLabel = position?.let { stringResource(R.string.player_gallery_position, it.number, it.count) }
    val metrics = currentGravityMetrics()
    val browseOnArrow: (KeyEvent) -> Boolean = { event ->
        val right = event.key == Key.DirectionRight
        if (event.type == KeyEventType.KeyDown && (right || event.key == Key.DirectionLeft)) {
            onAction(PlayerAction.BrowsePhoto(forward = right != rtl))
            true
        } else {
            false
        }
    }
    BackHandler(onBack = onBack)
    LaunchedEffect(position?.messageId, hasError) {
        (if (hasError) retry else viewport).requestFocus()
    }
    Box(modifier.fillMaxSize().background(GravityColors.Background)) {
        PlayerMediaArea(
            state = media,
            platformPlayer = null,
            onAction = onAction,
            retryFocus = retry,
            modifier = Modifier.fillMaxSize().focusProperties { down = back }.onPreviewKeyEvent(browseOnArrow)
        )
        Box(
            Modifier
                .fillMaxSize()
                .focusRequester(viewport)
                .focusProperties { down = back }
                .onFocusChanged { viewportFocused = it.isFocused }
                .onKeyEvent(browseOnArrow)
                .testTag("photo_gallery_viewport")
                .semantics { if (positionLabel != null) contentDescription = positionLabel }
                .focusable()
        )
        if (positionLabel != null) {
            GalleryIndicator(
                positionLabel,
                viewportFocused,
                Modifier.align(Alignment.TopEnd)
                    .padding(metrics.contentHorizontalPadding, metrics.contentVerticalPadding)
            )
        }
        GalleryFooter(
            position = position,
            state = media,
            onAction = onAction,
            onBack = onBack,
            back = back,
            viewport = viewport,
            modifier = Modifier.align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(GravityColors.Scrim)
                .padding(horizontal = metrics.contentHorizontalPadding, vertical = GravitySpacing.md)
        )
    }
}

internal fun PlayerUiState.forGallery(position: PhotoGalleryPosition?): PlayerUiState = when {
    position == null && photoPath != null ->
        copy(photoPath = null, media = null, error = AppError.NotFound("Photo no longer in gallery"))
    position != null && media?.key?.messageId?.value?.let { it != position.messageId } == true -> PlayerUiState()
    else -> this
}

@Composable
private fun GalleryIndicator(label: String, focused: Boolean, modifier: Modifier) {
    val shape = RoundedCornerShape(GravitySpacing.sm)
    Text(
        text = label,
        modifier = modifier
            .testTag("photo_gallery_position")
            .background(GravityColors.Scrim, shape)
            .border(2.dp, if (focused) GravityColors.FocusRing else Color.Transparent, shape)
            .padding(horizontal = GravitySpacing.md, vertical = GravitySpacing.sm),
        style = MaterialTheme.typography.labelLarge,
        color = GravityColors.TextPrimary
    )
}

@Composable
private fun GalleryFooter(
    position: PhotoGalleryPosition?,
    state: PlayerUiState,
    onAction: (PlayerAction) -> Unit,
    onBack: () -> Unit,
    back: FocusRequester,
    viewport: FocusRequester,
    modifier: Modifier
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(GravitySpacing.sm)) {
        Text(
            text = state.media?.caption ?: stringResource(R.string.player_photo_description),
            modifier = Modifier.testTag("player_title"),
            style = MaterialTheme.typography.titleLarge,
            color = GravityColors.TextPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Row(horizontalArrangement = Arrangement.spacedBy(GravitySpacing.sm)) {
            GravityCard(
                onClick = onBack,
                modifier = Modifier.focusRequester(back).focusProperties { up = viewport }.testTag("player_back")
            ) {
                Text(stringResource(R.string.player_back), color = GravityColors.TextPrimary)
            }
            GalleryArrow(forward = false, enabled = position?.previous != null, viewport, onAction)
            GalleryArrow(forward = true, enabled = position?.next != null, viewport, onAction)
            if (state.media?.canBeSaved == true) {
                GravityCard(
                    onClick = { onAction(PlayerAction.ToggleFavorite) },
                    modifier = Modifier.focusProperties { up = viewport }.testTag("player_favorite")
                ) {
                    Icon(
                        painter = painterResource(DsR.drawable.gravity_ic_favorite),
                        contentDescription = stringResource(
                            if (state.isFavorite) R.string.player_unfavorite else R.string.player_favorite
                        ),
                        tint = if (state.isFavorite) GravityColors.Accent else GravityColors.TextPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun GalleryArrow(
    forward: Boolean,
    enabled: Boolean,
    viewport: FocusRequester,
    onAction: (PlayerAction) -> Unit
) {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    GravityCard(
        onClick = { onAction(PlayerAction.BrowsePhoto(forward)) },
        enabled = enabled,
        modifier = Modifier.focusProperties { up = viewport }
            .testTag(if (forward) "photo_gallery_next" else "photo_gallery_previous")
    ) {
        Icon(
            painter = painterResource(DsR.drawable.gravity_ic_back),
            contentDescription = stringResource(
                if (forward) R.string.player_gallery_next else R.string.player_gallery_previous
            ),
            modifier = Modifier.graphicsLayer { scaleX = if (forward != rtl) -1f else 1f },
            tint = if (enabled) GravityColors.TextPrimary else GravityColors.TextDisabled
        )
    }
}
