package io.github.telegravity.core.designsystem.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.telegravity.core.designsystem.theme.GravityColors
import io.github.telegravity.core.designsystem.theme.GravitySpacing

/**
 * Browse tile with a stable preview frame, a type fallback and the title below the image.
 */
@Composable
fun GravityMediaTile(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    supportingText: String? = null,
    @DrawableRes iconRes: Int? = null,
    badge: String? = null,
    progress: Float? = null,
    progressLabel: String? = null,
    selected: Boolean = false,
    enabled: Boolean = true,
    aspectRatio: Float = MEDIA_ASPECT_RATIO,
    artwork: @Composable () -> Unit = {}
) {
    GravityCard(
        onClick = onClick,
        modifier = modifier,
        selected = selected,
        enabled = enabled,
        contentPadding = PaddingValues(0.dp)
    ) {
        MediaPreview(iconRes, badge, progress, aspectRatio, artwork)
        MediaCaption(
            title = title,
            supportingText = supportingText,
            progressLabel = progressLabel,
            enabled = enabled
        )
    }
}

@Composable
private fun MediaPreview(
    @DrawableRes iconRes: Int?,
    badge: String?,
    progress: Float?,
    aspectRatio: Float,
    artwork: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(aspectRatio)
            .background(GravityColors.SurfaceElevated)
    ) {
        if (iconRes != null) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = GravityColors.TextSecondary,
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(40.dp)
            )
        }
        artwork()
        if (badge != null) {
            Text(
                text = badge,
                style = MaterialTheme.typography.labelMedium,
                color = GravityColors.TextPrimary,
                maxLines = 1,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(GravitySpacing.sm)
                    .background(GravityColors.Scrim, RoundedCornerShape(GravitySpacing.xs))
                    .padding(horizontal = GravitySpacing.xs, vertical = 2.dp)
            )
        }
        if (progress != null) {
            GravityProgressBar(
                fraction = progress,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .height(4.dp)
            )
        }
    }
}

/** Title plus the supporting line, with the progress label taking priority over the type. */
@Composable
private fun MediaCaption(title: String, supportingText: String?, progressLabel: String?, enabled: Boolean) {
    Column(modifier = Modifier.padding(GravitySpacing.sm)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = if (enabled) GravityColors.TextPrimary else GravityColors.TextDisabled,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        if (supportingText != null || progressLabel != null) {
            Spacer(Modifier.height(2.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(GravitySpacing.sm)
            ) {
                Text(
                    text = progressLabel ?: supportingText.orEmpty(),
                    style = MaterialTheme.typography.labelMedium,
                    color = GravityColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (progressLabel != null && supportingText != null) {
                    Spacer(Modifier.width(GravitySpacing.xs))
                    Text(
                        text = supportingText,
                        style = MaterialTheme.typography.labelMedium,
                        color = GravityColors.TextSecondary,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

private const val MEDIA_ASPECT_RATIO = 16f / 9f
