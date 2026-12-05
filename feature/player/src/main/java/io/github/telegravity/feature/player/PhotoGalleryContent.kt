package io.github.telegravity.feature.player

import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.media3.common.util.UnstableApi
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.telegravity.core.designsystem.R as DsR
import io.github.telegravity.core.designsystem.theme.GravityColors
import io.github.telegravity.core.designsystem.theme.GravityDimens
import io.github.telegravity.core.designsystem.theme.GravitySpacing
import io.github.telegravity.core.designsystem.theme.currentGravityMetrics
import io.github.telegravity.core.designsystem.theme.isGravityMotionEnabled
import io.github.telegravity.core.model.AppError

@OptIn(UnstableApi::class)
@Composable
internal fun PhotoGalleryContent(
    position: PhotoGalleryPosition?,
    state: PlayerUiState,
    onAction: (PlayerAction) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    gallery: Boolean = true
) {
    val viewport = remember { FocusRequester() }
    val back = remember { FocusRequester() }
    val retry = remember { FocusRequester() }
    var viewportFocused by remember { mutableStateOf(false) }
    var controlsVisible by rememberSaveable { mutableStateOf(true) }
    var focusToolbar by remember { mutableStateOf(false) }
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val media = if (gallery) state.forGallery(position) else state
    val hasError = media.error != null
    val positionLabel = position?.let { stringResource(R.string.player_gallery_position, it.number, it.count) }
    val showControls = controlsVisible || !gallery || hasError
    val toggleControls = { controlsVisible = !controlsVisible }
    val motion = isGravityMotionEnabled()
    val browseOnArrow: (KeyEvent) -> Boolean = { event -> gallery && browsePhoto(event, rtl, onAction) }
    BackHandler(onBack = onBack)
    val entry = when {
        hasError -> retry
        gallery -> viewport
        else -> back
    }
    LaunchedEffect(position?.messageId, entry) { entry.requestFocus() }
    LaunchedEffect(focusToolbar) {
        if (focusToolbar) {
            withFrameNanos { }
            back.requestFocus()
            focusToolbar = false
        }
    }
    Box(modifier.fillMaxSize().background(GravityColors.Background)) {
        PlayerMediaArea(
            state = media,
            platformPlayer = null,
            onAction = onAction,
            retryFocus = retry,
            modifier = Modifier.fillMaxSize().focusProperties { down = back }.onPreviewKeyEvent(browseOnArrow)
        )
        if (gallery) {
            GalleryViewport(
                positionLabel = positionLabel,
                controlsVisible = showControls,
                canToggleControls = !hasError,
                viewport = viewport,
                back = back,
                onFocusChanged = { viewportFocused = it },
                onToggleControls = toggleControls,
                onRevealToolbar = {
                    controlsVisible = true
                    focusToolbar = true
                },
                browseOnArrow = browseOnArrow
            )
        }
        AnimatedVisibility(
            visible = showControls,
            enter = if (motion) fadeIn(tween(GravityDimens.motionFastMs)) else EnterTransition.None,
            exit = if (motion) fadeOut(tween(GravityDimens.motionFastMs)) else ExitTransition.None
        ) {
            GalleryChrome(
                position = position,
                positionLabel = positionLabel,
                showShortcut = viewportFocused && !hasError,
                state = media,
                onAction = onAction,
                onBack = onBack,
                back = back,
                viewport = if (gallery) viewport else FocusRequester.Default
            )
        }
    }
}

private fun browsePhoto(event: KeyEvent, rtl: Boolean, onAction: (PlayerAction) -> Unit): Boolean {
    val right = event.key == Key.DirectionRight
    if (event.type != KeyEventType.KeyDown || (!right && event.key != Key.DirectionLeft)) return false
    onAction(PlayerAction.BrowsePhoto(forward = right != rtl))
    return true
}

@Composable
private fun GalleryViewport(
    positionLabel: String?,
    controlsVisible: Boolean,
    canToggleControls: Boolean,
    viewport: FocusRequester,
    back: FocusRequester,
    onFocusChanged: (Boolean) -> Unit,
    onToggleControls: () -> Unit,
    onRevealToolbar: () -> Unit,
    browseOnArrow: (KeyEvent) -> Boolean
) {
    val toggleLabel = stringResource(
        if (controlsVisible) R.string.player_gallery_hide_controls else R.string.player_gallery_show_controls
    )
    Box(
        Modifier.fillMaxSize()
            .focusRequester(viewport)
            .focusProperties { down = if (controlsVisible) back else FocusRequester.Cancel }
            .onFocusChanged { onFocusChanged(it.isFocused) }
            .onPreviewKeyEvent { event ->
                when (event.key) {
                    Key.DirectionCenter, Key.Enter -> {
                        if (canToggleControls && event.type == KeyEventType.KeyUp) onToggleControls()
                        canToggleControls
                    }
                    Key.DirectionDown -> {
                        if (!controlsVisible && event.type == KeyEventType.KeyDown) onRevealToolbar()
                        !controlsVisible
                    }
                    else -> browseOnArrow(event)
                }
            }
            .testTag("photo_gallery_viewport")
            .semantics {
                if (positionLabel != null) contentDescription = positionLabel
                if (canToggleControls) {
                    onClick(label = toggleLabel) {
                        onToggleControls()
                        true
                    }
                }
            }
            .focusable()
    )
}

@Composable
private fun GalleryChrome(
    position: PhotoGalleryPosition?,
    positionLabel: String?,
    showShortcut: Boolean,
    state: PlayerUiState,
    onAction: (PlayerAction) -> Unit,
    onBack: () -> Unit,
    back: FocusRequester,
    viewport: FocusRequester
) {
    val metrics = currentGravityMetrics()
    Box(Modifier.fillMaxSize()) {
        if (positionLabel != null) {
            GalleryIndicator(
                positionLabel,
                showShortcut,
                Modifier.align(Alignment.TopEnd)
                    .padding(metrics.contentHorizontalPadding, metrics.contentVerticalPadding)
            )
        }
        GalleryFooter(
            position = position,
            state = state,
            onAction = onAction,
            onBack = onBack,
            back = back,
            viewport = viewport,
            modifier = Modifier.align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = metrics.contentHorizontalPadding, vertical = GravitySpacing.sm)
                .viewerSurface()
                .padding(horizontal = GravitySpacing.sm, vertical = GravitySpacing.xs)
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
private fun GalleryIndicator(label: String, showShortcut: Boolean, modifier: Modifier) {
    val shape = RoundedCornerShape(GravitySpacing.sm)
    Row(
        modifier = modifier
            .testTag("photo_gallery_position")
            .background(GravityColors.Scrim, shape)
            .border(1.dp, GravityColors.Divider, shape)
            .padding(horizontal = GravitySpacing.md, vertical = GravitySpacing.sm),
        horizontalArrangement = Arrangement.spacedBy(GravitySpacing.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = GravityColors.TextPrimary)
        if (showShortcut) {
            Text(
                text = stringResource(R.string.player_gallery_controls_hint),
                style = MaterialTheme.typography.labelMedium,
                color = GravityColors.TextSecondary
            )
        }
    }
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
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(GravitySpacing.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        PlayerTool(
            label = stringResource(R.string.player_back),
            iconRes = DsR.drawable.gravity_ic_back,
            onClick = onBack,
            modifier = Modifier.focusRequester(back).focusProperties { up = viewport }.testTag("player_back")
        )
        Text(
            text = state.media?.caption ?: stringResource(R.string.player_photo_description),
            modifier = Modifier.weight(1f).testTag("player_title"),
            style = MaterialTheme.typography.titleLarge,
            color = GravityColors.TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (position != null) {
            GalleryArrow(forward = false, enabled = position.previous != null, viewport, onAction)
            GalleryArrow(forward = true, enabled = position.next != null, viewport, onAction)
        }
        if (state.media?.canBeSaved == true) {
            PlayerTool(
                label = stringResource(if (state.isFavorite) R.string.player_unfavorite else R.string.player_favorite),
                iconRes = DsR.drawable.gravity_ic_favorite,
                onClick = { onAction(PlayerAction.ToggleFavorite) },
                modifier = Modifier.focusProperties { up = viewport }.testTag("player_favorite"),
                selected = state.isFavorite
            )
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
    PlayerTool(
        label = stringResource(if (forward) R.string.player_gallery_next else R.string.player_gallery_previous),
        iconRes = DsR.drawable.gravity_ic_back,
        onClick = { onAction(PlayerAction.BrowsePhoto(forward)) },
        modifier = Modifier.focusProperties { up = viewport }
            .testTag(if (forward) "photo_gallery_next" else "photo_gallery_previous"),
        enabled = enabled,
        mirrored = forward
    )
}
