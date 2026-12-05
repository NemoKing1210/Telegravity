package io.github.telegravity.feature.player

import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.telegravity.core.designsystem.R as DsR
import io.github.telegravity.core.designsystem.component.GravityCard
import io.github.telegravity.core.designsystem.theme.GravityColors
import io.github.telegravity.core.designsystem.theme.GravityDimens
import io.github.telegravity.core.designsystem.theme.GravityLayout
import io.github.telegravity.core.designsystem.theme.GravityShapes
import io.github.telegravity.core.designsystem.theme.GravitySpacing
import io.github.telegravity.core.model.MediaKind

@Composable
internal fun PlayerOverlay(
    state: PlayerUiState,
    onAction: (PlayerAction) -> Unit,
    primaryFocus: FocusRequester,
    seekTargetMs: Long?,
    onSeekTargetChange: (Long?) -> Unit,
    onTimelineFocusChanged: (Boolean) -> Unit,
    onOptionsOpenChanged: (Boolean) -> Unit
) {
    val backFocus = remember { FocusRequester() }
    val timelineFocus = remember { FocusRequester() }
    val playable = state.media?.kind?.isPlayable() == true
    val hasDock = playable || state.media?.canBeSaved == true || state.hasTracks || state.tracksVisible
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val titleClearance = GravityDimens.minFocusableTarget + GravitySpacing.md
        PlayerTitleBar(
            state = state,
            backModifier = Modifier.focusRequester(backFocus).then(
                if (state.error == null && !playable) Modifier.focusRequester(primaryFocus) else Modifier
            ),
            modifier = Modifier.align(Alignment.TopCenter)
        )
        if (state.error == null && hasDock) {
            PlayerDock(
                state = state,
                playable = playable,
                onAction = onAction,
                primaryFocus = primaryFocus,
                upFocus = if (state.isSeekable) timelineFocus else backFocus,
                onOptionsOpenChanged = onOptionsOpenChanged,
                modifier = Modifier.align(Alignment.BottomCenter)
                    .heightIn(max = (maxHeight - titleClearance).coerceAtLeast(0.dp)),
                timeline = {
                    SeekTimeline(
                        state,
                        seekTargetMs,
                        onSeekTargetChange,
                        onTimelineFocusChanged,
                        onAction,
                        trackModifier = Modifier.focusRequester(timelineFocus).focusProperties {
                            up = backFocus
                            down = primaryFocus
                        }
                    )
                }
            )
        }
    }
}

@Composable
private fun PlayerTitleBar(state: PlayerUiState, backModifier: Modifier, modifier: Modifier) {
    val backDispatcher = checkNotNull(LocalOnBackPressedDispatcherOwner.current).onBackPressedDispatcher
    Row(
        modifier = modifier
            .fillMaxWidth()
            .testTag("player_title_band")
            .background(
                Brush.verticalGradient(
                    0f to Color.Black.copy(alpha = 0.86f),
                    0.65f to Color.Black.copy(alpha = 0.73f),
                    1f to Color.Transparent
                )
            )
            .padding(start = GravitySpacing.md, end = GravitySpacing.md, bottom = GravitySpacing.md),
        horizontalArrangement = Arrangement.spacedBy(GravitySpacing.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        PlayerTool(
            label = stringResource(R.string.player_back),
            iconRes = DsR.drawable.gravity_ic_back,
            onClick = { backDispatcher.onBackPressed() },
            modifier = backModifier.testTag("player_back")
        )
        Text(
            text = state.media?.caption ?: state.media?.fileName ?: stringResource(R.string.player_fallback_title),
            modifier = Modifier.weight(1f).testTag("player_title"),
            style = MaterialTheme.typography.titleLarge,
            color = GravityColors.TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (state.media?.kind == MediaKind.VIDEO) {
            WatchStatus(state)
        }
    }
}

@Composable
private fun WatchStatus(state: PlayerUiState) {
    if (!state.watched && !state.watchStatusSaveFailed) return
    val tint = if (state.watched) GravityColors.Accent else GravityColors.Warning
    Row(
        modifier = Modifier.testTag("player_watch_status")
            .semantics { liveRegion = LiveRegionMode.Polite }
            .background(GravityColors.Surface, GravityShapes.pill)
            .padding(horizontal = GravitySpacing.sm, vertical = GravitySpacing.xs),
        horizontalArrangement = Arrangement.spacedBy(GravitySpacing.xs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (state.watched) {
            Icon(
                painter = painterResource(DsR.drawable.gravity_ic_check),
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(16.dp)
            )
        }
        Text(
            text = stringResource(if (state.watched) R.string.player_watched else R.string.player_watched_save_failed),
            style = MaterialTheme.typography.labelMedium,
            color = tint,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.widthIn(max = 180.dp)
        )
    }
}

@Composable
private fun PlayerDock(
    state: PlayerUiState,
    playable: Boolean,
    onAction: (PlayerAction) -> Unit,
    primaryFocus: FocusRequester,
    upFocus: FocusRequester,
    onOptionsOpenChanged: (Boolean) -> Unit,
    modifier: Modifier,
    timeline: @Composable () -> Unit
) {
    BoxWithConstraints(
        modifier = modifier.fillMaxWidth().testTag("player_dock")
            .padding(start = GravitySpacing.md, end = GravitySpacing.md, bottom = GravitySpacing.xs)
    ) {
        val controlsWidth = maxWidth - GravitySpacing.sm * 2
        val overflow = shouldUseOverflow(controlsWidth, LocalDensity.current.fontScale, state, playable)
        DockContent(state, playable, overflow, onAction, primaryFocus, upFocus, onOptionsOpenChanged, timeline)
    }
}

private fun shouldUseOverflow(width: Dp, fontScale: Float, state: PlayerUiState, playable: Boolean): Boolean {
    val optionCount = (if (playable) 2 else 0) +
        (if (state.media?.canBeSaved == true) 1 else 0) + (if (state.hasTracks) 1 else 0) +
        (if (state.media?.kind == MediaKind.VIDEO) 1 else 0)
    val transportCount = if (state.isSeekable) 3 else if (playable) 1 else 0
    val controlCount = optionCount + transportCount
    val needed = (GravityDimens.minFocusableTarget + GravitySpacing.xs) * controlCount
    return optionCount > 1 && (width < needed || fontScale >= GravityLayout.LARGE_TEXT_SCALE)
}

private class DockFocus {
    val more = FocusRequester()
    val menu = FocusRequester()
    val tracks = FocusRequester()
    val speed = FocusRequester()
    val scale = FocusRequester()
    val speedOption = FocusRequester()
    val scaleOption = FocusRequester()

    fun launcher(panel: PlayerPanel?): FocusRequester = when (panel) {
        PlayerPanel.SPEED -> speed
        PlayerPanel.SCALE -> scale
        null -> tracks
    }
}

@Composable
private fun DockContent(
    state: PlayerUiState,
    playable: Boolean,
    overflow: Boolean,
    onAction: (PlayerAction) -> Unit,
    primaryFocus: FocusRequester,
    upFocus: FocusRequester,
    onOptionsOpenChanged: (Boolean) -> Unit,
    timeline: @Composable () -> Unit
) {
    var panel by remember { mutableStateOf<PlayerPanel?>(null) }
    var menuOpen by remember { mutableStateOf(false) }
    val focus = remember { DockFocus() }
    val choiceOpen = panel != null || state.tracksVisible
    val menuVisible = overflow && menuOpen && !choiceOpen
    val close = {
        val launcher = if (overflow) focus.more else focus.launcher(panel)
        panel = null
        menuOpen = false
        runCatching { launcher.requestFocus() }
        Unit
    }
    LaunchedEffect(state.tracksVisible, state.hasTracks) {
        if (state.tracksVisible && !state.hasTracks) {
            menuOpen = false
            onAction(PlayerAction.ToggleTracks)
            runCatching { primaryFocus.requestFocus() }
        }
    }
    LaunchedEffect(choiceOpen, menuVisible) { onOptionsOpenChanged(choiceOpen || menuVisible) }
    LaunchedEffect(menuVisible) { if (menuVisible) runCatching { focus.menu.requestFocus() } }
    BackHandler(enabled = choiceOpen || menuVisible) {
        if (state.tracksVisible) onAction(PlayerAction.ToggleTracks)
        close()
    }
    val optionActions: @Composable () -> Unit = {
        OptionLaunchers(
            state = state,
            playable = playable,
            panel = panel,
            focus = focus,
            onTogglePanel = { target ->
                if (state.tracksVisible) onAction(PlayerAction.ToggleTracks)
                if (panel == target) close() else panel = target
            },
            onToggleTracks = {
                panel = null
                onAction(PlayerAction.ToggleTracks)
                if (state.tracksVisible) close()
            },
            onAction = onAction
        )
    }

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(GravitySpacing.xs)) {
        PlayerChoicePanel(
            state,
            panel,
            focus,
            onAction,
            Modifier.align(Alignment.End).weight(1f, fill = false),
            close
        )
        if (menuVisible) {
            Row(
                modifier = Modifier.align(Alignment.End)
                    .viewerSurface()
                    .padding(GravitySpacing.xs).focusRequester(focus.menu).focusGroup(),
                horizontalArrangement = Arrangement.spacedBy(GravitySpacing.xs)
            ) {
                optionActions()
            }
        }
        DockControls(
            state = state,
            playable = playable,
            overflow = overflow,
            menuVisible = menuVisible,
            moreFocus = focus.more,
            onMore = { if (menuOpen) close() else menuOpen = true },
            onAction = onAction,
            primaryFocus = primaryFocus,
            upFocus = upFocus,
            timeline = timeline,
            optionActions = optionActions
        )
    }
}

@Composable
private fun DockControls(
    state: PlayerUiState,
    playable: Boolean,
    overflow: Boolean,
    menuVisible: Boolean,
    moreFocus: FocusRequester,
    onMore: () -> Unit,
    onAction: (PlayerAction) -> Unit,
    primaryFocus: FocusRequester,
    upFocus: FocusRequester,
    timeline: @Composable () -> Unit,
    optionActions: @Composable () -> Unit
) {
    Column(Modifier.fillMaxWidth().viewerSurface().padding(horizontal = GravitySpacing.sm, vertical = 1.dp)) {
        if (playable) timeline()
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(GravitySpacing.xs),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (playable) TransportRow(state, onAction, primaryFocus, upFocus)
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(GravitySpacing.xs, Alignment.End)
            ) {
                if (overflow) {
                    PlayerTool(
                        label = stringResource(R.string.player_more_options),
                        iconRes = DsR.drawable.gravity_ic_more,
                        onClick = onMore,
                        modifier = Modifier.focusRequester(moreFocus).testTag("player_more"),
                        selected = menuVisible
                    )
                } else {
                    optionActions()
                }
            }
        }
    }
}

@Composable
private fun PlayerChoicePanel(
    state: PlayerUiState,
    panel: PlayerPanel?,
    focus: DockFocus,
    onAction: (PlayerAction) -> Unit,
    modifier: Modifier,
    onChoice: () -> Unit
) {
    if (panel == null && !(state.tracksVisible && state.hasTracks)) return
    Box(
        modifier = modifier.widthIn(max = 440.dp)
            .viewerSurface()
            .padding(GravitySpacing.md)
    ) {
        when {
            state.tracksVisible -> TracksPanel(state) { action ->
                onAction(action)
                onChoice()
            }
            panel == PlayerPanel.SPEED -> SpeedPanel(state, focus.speedOption) { speed ->
                onAction(PlayerAction.SelectSpeed(speed))
                onChoice()
            }
            panel == PlayerPanel.SCALE -> ScalePanel(state, focus.scaleOption) { scale ->
                onAction(PlayerAction.SelectScale(scale))
                onChoice()
            }
        }
    }
}

@Composable
private fun TransportRow(
    state: PlayerUiState,
    onAction: (PlayerAction) -> Unit,
    primaryFocus: FocusRequester,
    upFocus: FocusRequester
) {
    val direction = Modifier.focusProperties { up = upFocus }
    Row(
        horizontalArrangement = Arrangement.spacedBy(GravitySpacing.xs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (state.isSeekable) {
            PlayerTool(
                label = stringResource(R.string.player_rewind),
                iconRes = DsR.drawable.gravity_ic_rewind,
                onClick = { onAction(PlayerAction.SeekBy(-SEEK_STEP_MS)) },
                modifier = direction.testTag("player_rewind")
            )
        }
        PlayerTool(
            label = stringResource(if (state.isPlaying) R.string.player_pause else R.string.player_play),
            iconRes = if (state.isPlaying) DsR.drawable.gravity_ic_pause else DsR.drawable.gravity_ic_play,
            onClick = { onAction(PlayerAction.TogglePlay) },
            modifier = direction.testTag("player_toggle").focusRequester(primaryFocus),
            primary = true
        )
        if (state.isSeekable) {
            PlayerTool(
                label = stringResource(R.string.player_forward),
                iconRes = DsR.drawable.gravity_ic_forward,
                onClick = { onAction(PlayerAction.SeekBy(SEEK_STEP_MS)) },
                modifier = direction.testTag("player_forward")
            )
        }
    }
}

@Composable
private fun OptionLaunchers(
    state: PlayerUiState,
    playable: Boolean,
    panel: PlayerPanel?,
    focus: DockFocus,
    onTogglePanel: (PlayerPanel) -> Unit,
    onToggleTracks: () -> Unit,
    onAction: (PlayerAction) -> Unit
) {
    if (state.media?.kind == MediaKind.VIDEO) {
        PlayerTool(
            label = stringResource(if (state.watched) R.string.player_watched else R.string.player_mark_watched),
            iconRes = DsR.drawable.gravity_ic_check,
            onClick = { if (!state.watched) onAction(PlayerAction.MarkWatched) },
            modifier = Modifier.testTag("player_mark_watched"),
            selected = state.watched
        )
    }
    if (state.media?.canBeSaved == true) {
        PlayerTool(
            label = stringResource(if (state.isFavorite) R.string.player_unfavorite else R.string.player_favorite),
            iconRes = DsR.drawable.gravity_ic_favorite,
            onClick = { onAction(PlayerAction.ToggleFavorite) },
            modifier = Modifier.testTag("player_favorite"),
            selected = state.isFavorite
        )
    }
    if (state.hasTracks) {
        PlayerTool(
            label = stringResource(if (state.tracksVisible) R.string.player_tracks_hide else R.string.player_tracks),
            iconRes = DsR.drawable.gravity_ic_subtitles,
            onClick = onToggleTracks,
            modifier = Modifier.testTag("player_tracks_toggle").focusRequester(focus.tracks),
            selected = state.tracksVisible
        )
    }
    if (playable) {
        PlayerTool(
            label = stringResource(R.string.player_speed, speedLabel(state.speed)),
            value = stringResource(R.string.player_speed_value, speedLabel(state.speed)),
            onClick = { onTogglePanel(PlayerPanel.SPEED) },
            modifier = Modifier.testTag("player_speed").focusRequester(focus.speed),
            selected = panel == PlayerPanel.SPEED
        )
        PlayerTool(
            label = stringResource(R.string.player_aspect, state.scale.label()),
            iconRes = DsR.drawable.gravity_ic_aspect,
            onClick = { onTogglePanel(PlayerPanel.SCALE) },
            modifier = Modifier.testTag("player_scale").focusRequester(focus.scale),
            selected = panel == PlayerPanel.SCALE
        )
    }
}

@Composable
internal fun PlayerTool(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes iconRes: Int? = null,
    value: String? = null,
    primary: Boolean = false,
    selected: Boolean = false,
    enabled: Boolean = true,
    mirrored: Boolean = false
) {
    GravityCard(
        onClick = onClick,
        modifier = modifier.semantics {
            contentDescription = label
            role = Role.Button
        },
        selected = selected,
        enabled = enabled,
        shape = GravityShapes.pill,
        background = Color.Transparent,
        contentPadding = PaddingValues(0.dp)
    ) {
        Box(modifier = Modifier.size(GravityDimens.minFocusableTarget), contentAlignment = Alignment.Center) {
            val tint = when {
                !enabled -> GravityColors.TextDisabled
                primary -> GravityColors.Background
                selected -> GravityColors.Accent
                else -> GravityColors.TextPrimary
            }
            if (primary && enabled) {
                Box(Modifier.size(36.dp).background(GravityColors.Accent, GravityShapes.pill))
            }
            if (iconRes != null) {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(GravityDimens.iconSize).graphicsLayer {
                        if (mirrored) scaleX = -1f
                    }
                )
            } else if (value != null) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.labelMedium,
                    color = tint,
                    maxLines = 1
                )
            }
        }
    }
}
