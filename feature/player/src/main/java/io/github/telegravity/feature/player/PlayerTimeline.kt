package io.github.telegravity.feature.player

import android.text.format.DateUtils
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.telegravity.core.designsystem.theme.GravityColors
import io.github.telegravity.core.designsystem.theme.GravityDimens
import io.github.telegravity.core.designsystem.theme.GravitySpacing

/**
 * The timeline keeps an uncommitted target in the presentation layer: Left/Right adjust it, OK
 * commits it through [PlayerAction.SeekTo], and Back (handled by the caller) cancels it. Without
 * a known duration it degrades to honest progress with no focus target.
 */
@Composable
internal fun SeekTimeline(
    state: PlayerUiState,
    targetMs: Long?,
    onTargetChange: (Long?) -> Unit,
    onFocusChanged: (Boolean) -> Unit,
    onSeekTo: (PlayerAction) -> Unit
) {
    val duration = state.durationMs
    val shown = targetMs ?: state.positionMs
    Column(modifier = Modifier.fillMaxWidth()) {
        TimelineTrack(
            state = state,
            targetMs = targetMs,
            onTargetChange = onTargetChange,
            onFocusChanged = onFocusChanged,
            onSeekTo = onSeekTo
        )
        Text(
            text = stringResource(
                R.string.player_time,
                DateUtils.formatElapsedTime(shown / 1000L),
                DateUtils.formatElapsedTime(duration / 1000L)
            ),
            modifier = Modifier.testTag("player_time"),
            style = MaterialTheme.typography.labelMedium,
            color = if (targetMs != null) GravityColors.Accent else GravityColors.TextSecondary
        )
        if (targetMs != null) {
            Text(
                text = stringResource(R.string.player_seek_hint),
                modifier = Modifier.testTag("player_seek_hint"),
                style = MaterialTheme.typography.labelMedium,
                color = GravityColors.TextSecondary
            )
        }
    }
}

/** The focusable bar: a remote adjusts the uncommitted target and OK commits it. */
@Composable
private fun TimelineTrack(
    state: PlayerUiState,
    targetMs: Long?,
    onTargetChange: (Long?) -> Unit,
    onFocusChanged: (Boolean) -> Unit,
    onSeekTo: (PlayerAction) -> Unit
) {
    val duration = state.durationMs
    val shown = targetMs ?: state.positionMs
    var focused by remember { mutableStateOf(false) }
    val seekLabel = stringResource(R.string.player_seek_timeline)
    val fraction = (shown.toFloat() / duration.coerceAtLeast(1L)).coerceIn(0f, 1f)
    val borderColor = if (focused) GravityColors.FocusRing else Color.Transparent
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(GravityDimens.minFocusableTarget)
            .then(
                if (state.isSeekable) {
                    Modifier
                        .onFocusChanged {
                            focused = it.isFocused
                            onFocusChanged(it.isFocused)
                            if (!it.isFocused) {
                                onTargetChange(null)
                            }
                        }
                        .onKeyEvent { event ->
                            if (event.type != KeyEventType.KeyDown) {
                                return@onKeyEvent false
                            }
                            val base = targetMs ?: state.positionMs
                            when (event.key) {
                                Key.DirectionLeft -> {
                                    onTargetChange((base - SEEK_STEP_MS).coerceIn(0L, duration))
                                    true
                                }
                                Key.DirectionRight -> {
                                    onTargetChange((base + SEEK_STEP_MS).coerceIn(0L, duration))
                                    true
                                }
                                Key.DirectionCenter, Key.Enter -> {
                                    targetMs?.let { target ->
                                        onSeekTo(PlayerAction.SeekTo(target))
                                        onTargetChange(null)
                                    }
                                    true
                                }
                                else -> false
                            }
                        }
                        .focusable()
                        .semantics { contentDescription = seekLabel }
                        .testTag("player_timeline")
                } else {
                    Modifier.testTag("player_timeline_unavailable")
                }
            )
            .border(GravityDimens.focusBorder, borderColor, RoundedCornerShape(GravitySpacing.sm))
            .padding(horizontal = GravitySpacing.sm),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(GravitySpacing.xs)
                .background(GravityColors.SurfaceElevated),
            contentAlignment = AbsoluteAlignment.CenterLeft
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .fillMaxHeight()
                    .background(GravityColors.Accent)
            )
        }
    }
}
