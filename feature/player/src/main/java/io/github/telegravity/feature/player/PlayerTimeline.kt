package io.github.telegravity.feature.player

import android.text.format.DateUtils
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.telegravity.core.designsystem.theme.GravityColors
import io.github.telegravity.core.designsystem.theme.GravityDimens
import io.github.telegravity.core.designsystem.theme.GravitySpacing
import kotlin.math.roundToLong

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
    onSeekTo: (PlayerAction) -> Unit,
    trackModifier: Modifier = Modifier
) {
    val duration = state.durationMs
    val shown = targetMs ?: state.positionMs
    val elapsed = DateUtils.formatElapsedTime(shown.coerceAtLeast(0L) / 1000L)
    val remaining = DateUtils.formatElapsedTime((duration - shown).coerceAtLeast(0L) / 1000L)
    Column(modifier = Modifier.fillMaxWidth()) {
        if (duration > 0) {
            TimelineTrack(
                state = state,
                targetMs = targetMs,
                onTargetChange = onTargetChange,
                onFocusChanged = onFocusChanged,
                onSeekTo = onSeekTo,
                valueLabel = stringResource(R.string.player_time_accessibility, elapsed, remaining),
                modifier = trackModifier
            )
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                text = if (duration > 0) stringResource(R.string.player_time, elapsed, remaining) else elapsed,
                modifier = Modifier.testTag("player_time"),
                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                color = if (targetMs != null) GravityColors.Accent else GravityColors.TextSecondary
            )
            if (state.buffering) {
                Text(
                    text = stringResource(R.string.player_buffering),
                    modifier = Modifier.testTag("player_buffering"),
                    style = MaterialTheme.typography.labelMedium,
                    color = GravityColors.TextSecondary
                )
            }
        }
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
    onSeekTo: (PlayerAction) -> Unit,
    valueLabel: String,
    modifier: Modifier
) {
    val duration = state.durationMs
    val shown = targetMs ?: state.positionMs
    var focused by remember { mutableStateOf(false) }
    val seekLabel = stringResource(R.string.player_seek_timeline)
    val fraction = (shown.toFloat() / duration.coerceAtLeast(1L)).coerceIn(0f, 1f)
    val borderColor = if (focused) GravityColors.FocusRing else Color.Transparent
    val commitSeek = { position: Long ->
        onSeekTo(PlayerAction.SeekTo(position))
        onTargetChange(null)
    }
    Box(
        modifier = modifier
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
                                    targetMs?.let(commitSeek)
                                    true
                                }
                                else -> false
                            }
                        }
                        .focusable()
                        .seekSemantics(seekLabel, valueLabel, fraction, duration, commitSeek)
                        .testTag("player_timeline")
                } else {
                    Modifier.testTag("player_timeline_unavailable")
                }
            )
            .border(GravityDimens.focusBorder, borderColor, RoundedCornerShape(GravitySpacing.sm))
            .padding(horizontal = GravitySpacing.sm),
        contentAlignment = Alignment.CenterStart
    ) {
        TimelineLine(fraction, focused)
    }
}

@Composable
private fun TimelineLine(fraction: Float, focused: Boolean) {
    val track = GravityColors.TextSecondary.copy(alpha = 0.60f)
    val played = GravityColors.Accent
    val thumb = if (focused) GravityColors.TextPrimary else played
    Canvas(Modifier.fillMaxWidth().height(16.dp)) {
        val radius = 5.dp.toPx().coerceAtMost(size.width / 2)
        val start = Offset(radius, center.y)
        val end = Offset(size.width - radius, center.y)
        val position = Offset(start.x + (end.x - start.x) * fraction, center.y)
        val thickness = GravitySpacing.xs.toPx()
        drawLine(track, start, end, thickness, StrokeCap.Round)
        drawLine(played, start, position, thickness, StrokeCap.Round)
        drawCircle(thumb, radius, position)
    }
}

private fun Modifier.seekSemantics(
    label: String,
    valueLabel: String,
    fraction: Float,
    durationMs: Long,
    commit: (Long) -> Unit
): Modifier = semantics {
    contentDescription = label
    stateDescription = valueLabel
    progressBarRangeInfo = ProgressBarRangeInfo(fraction, 0f..1f)
    setProgress { value ->
        if (!value.isFinite()) return@setProgress false
        commit((value.coerceIn(0f, 1f).toDouble() * durationMs).roundToLong())
        true
    }
}
