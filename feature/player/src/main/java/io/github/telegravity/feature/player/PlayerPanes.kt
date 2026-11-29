package io.github.telegravity.feature.player

import android.text.format.DateUtils
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.telegravity.core.designsystem.component.GravityCard
import io.github.telegravity.core.designsystem.component.GravityChip
import io.github.telegravity.core.designsystem.theme.GravityColors
import io.github.telegravity.core.designsystem.theme.GravitySpacing
import io.github.telegravity.core.designsystem.theme.currentGravityMetrics
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SpeedPanel(state: PlayerUiState, selectedFocus: FocusRequester, onSelect: (Float) -> Unit) {
    LaunchedEffect(Unit) { runCatching { selectedFocus.requestFocus() } }
    Column(verticalArrangement = Arrangement.spacedBy(GravitySpacing.xs)) {
        Text(
            text = stringResource(R.string.player_speed_title),
            modifier = Modifier.testTag("player_speed_title"),
            style = MaterialTheme.typography.labelLarge,
            color = GravityColors.TextSecondary
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(GravitySpacing.sm),
            verticalArrangement = Arrangement.spacedBy(GravitySpacing.sm)
        ) {
            state.speedOptions.forEach { speed ->
                GravityChip(
                    label = stringResource(R.string.player_speed_value, speedLabel(speed)),
                    selected = speed == state.speed,
                    onClick = { onSelect(speed) },
                    modifier = Modifier
                        .then(if (speed == state.speed) Modifier.focusRequester(selectedFocus) else Modifier)
                        .testTag("player_speed_option_$speed")
                )
            }
        }
    }
}

@Composable
internal fun ScalePanel(state: PlayerUiState, selectedFocus: FocusRequester, onSelect: (PlayerScale) -> Unit) {
    LaunchedEffect(Unit) { runCatching { selectedFocus.requestFocus() } }
    Column(verticalArrangement = Arrangement.spacedBy(GravitySpacing.xs)) {
        Text(
            text = stringResource(R.string.player_aspect_title),
            modifier = Modifier.testTag("player_scale_title"),
            style = MaterialTheme.typography.labelLarge,
            color = GravityColors.TextSecondary
        )
        Row(horizontalArrangement = Arrangement.spacedBy(GravitySpacing.sm)) {
            PlayerScale.entries.forEach { scale ->
                GravityChip(
                    label = scale.label(),
                    selected = scale == state.scale,
                    onClick = { onSelect(scale) },
                    modifier = Modifier
                        .then(if (scale == state.scale) Modifier.focusRequester(selectedFocus) else Modifier)
                        .testTag("player_scale_option_${scale.name.lowercase()}")
                )
            }
        }
    }
}

/** Asks how to continue instead of guessing; either answer starts playback. */
@Composable
internal fun ResumePromptPane(prompt: ResumePrompt, onAction: (PlayerAction) -> Unit, focusRequester: FocusRequester) {
    val metrics = currentGravityMetrics(railVisible = false)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(GravityColors.Scrim)
            .padding(horizontal = metrics.contentHorizontalPadding),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = stringResource(R.string.player_resume_title),
                modifier = Modifier.testTag("player_resume_prompt"),
                style = MaterialTheme.typography.headlineLarge,
                color = GravityColors.TextPrimary
            )
            Spacer(Modifier.height(GravitySpacing.lg))
            Row(horizontalArrangement = Arrangement.spacedBy(GravitySpacing.md)) {
                GravityCard(
                    onClick = { onAction(PlayerAction.ResumeSaved) },
                    modifier = Modifier
                        .testTag("player_resume")
                        .focusRequester(focusRequester)
                ) {
                    Text(
                        text = stringResource(
                            R.string.player_resume_action,
                            DateUtils.formatElapsedTime(prompt.positionMs / 1000L)
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        color = GravityColors.TextPrimary
                    )
                }
                GravityCard(
                    onClick = { onAction(PlayerAction.StartOver) },
                    modifier = Modifier.testTag("player_start_over")
                ) {
                    Text(
                        text = stringResource(R.string.player_start_over),
                        style = MaterialTheme.typography.labelLarge,
                        color = GravityColors.TextPrimary
                    )
                }
            }
        }
    }
}

/** Trims trailing zeros so the label reads 1× rather than 1,00× in the current locale. */
internal fun speedLabel(speed: Float): String =
    String.format(Locale.getDefault(), "%.2f", speed).trimEnd('0').trimEnd('.', ',')

@Composable
internal fun PlayerScale.label(): String = stringResource(
    when (this) {
        PlayerScale.FIT -> R.string.player_scale_fit
        PlayerScale.FILL -> R.string.player_scale_fill
        PlayerScale.ZOOM -> R.string.player_scale_zoom
    }
)
