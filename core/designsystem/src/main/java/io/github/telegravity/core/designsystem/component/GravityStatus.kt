package io.github.telegravity.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.telegravity.core.designsystem.theme.GravityColors
import io.github.telegravity.core.designsystem.theme.GravitySpacing

/** Thin, cheap progress indicator used on media tiles and inside the player overlay. */
@Composable
fun GravityProgressBar(
    fraction: Float,
    modifier: Modifier = Modifier,
    height: Dp = GravitySpacing.xs,
    color: Color = GravityColors.Accent,
    track: Color = GravityColors.SurfaceElevated,
    contentDescription: String? = null
) {
    val value = fraction.coerceIn(0f, 1f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .background(track)
            .semantics {
                progressBarRangeInfo = ProgressBarRangeInfo(value, 0f..1f)
                if (contentDescription != null) {
                    this.contentDescription = contentDescription
                }
            }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(value)
                .height(height)
                .background(color)
        )
    }
}

/** How a status pane reads: ordinary information, a recoverable failure, or a warning. */
enum class GravityStatusTone { NEUTRAL, ERROR, WARNING }

/**
 * Shared loading, empty, offline and error presentation. The optional action is the single
 * relevant next step (for example Retry); the caller gives it the requester when the pane owns
 * initial focus so a blocking failure never leaves the remote with nowhere to go.
 */
@Composable
fun GravityStatePane(
    title: String,
    modifier: Modifier = Modifier,
    body: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    tone: GravityStatusTone = GravityStatusTone.NEUTRAL,
    actionModifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(GravitySpacing.sm)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = when (tone) {
                GravityStatusTone.ERROR -> GravityColors.Error
                GravityStatusTone.WARNING -> GravityColors.Warning
                GravityStatusTone.NEUTRAL -> GravityColors.TextPrimary
            }
        )
        if (body != null) {
            Text(
                text = body,
                style = MaterialTheme.typography.bodyLarge,
                color = GravityColors.TextSecondary
            )
        }
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(GravitySpacing.xs))
            GravityCard(onClick = onAction, modifier = actionModifier) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = GravityColors.TextPrimary
                )
            }
        }
    }
}
