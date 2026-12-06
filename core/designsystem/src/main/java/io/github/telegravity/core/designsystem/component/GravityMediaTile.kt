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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.telegravity.core.designsystem.theme.GravityColors
import io.github.telegravity.core.designsystem.theme.GravityLayout
import io.github.telegravity.core.designsystem.theme.GravityShapes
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
    titleMaxLines: Int = if (LocalDensity.current.fontScale >= GravityLayout.LARGE_TEXT_SCALE) 2 else 1,
    featuredAction: String? = null,
    artwork: @Composable () -> Unit = {}
) {
    // A one-column grid supplies a fixed slot width. Let the card measure within that slot.
    Box {
        GravityCard(
            onClick = onClick,
            modifier = if (featuredAction != null) modifier.fillMaxWidth() else modifier.widthIn(max = 420.dp),
            selected = selected,
            enabled = enabled,
            contentPadding = PaddingValues(if (featuredAction != null) GravitySpacing.md else GravitySpacing.xs),
            background = if (featuredAction != null) GravityColors.HeaderSurface else GravityColors.Background,
            outline = if (featuredAction != null) GravityColors.Divider else Color.Transparent
        ) {
            if (featuredAction != null) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(GravitySpacing.md),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FeaturedMediaCaption(
                        title = title,
                        supportingText = supportingText,
                        action = featuredAction,
                        progress = progress,
                        progressLabel = progressLabel,
                        enabled = enabled,
                        modifier = Modifier.weight(2f)
                    )
                    MediaPreview(iconRes, badge, aspectRatio, artwork, Modifier.weight(1f))
                }
                return@GravityCard
            }
            MediaPreview(iconRes, badge, aspectRatio, artwork)
            Spacer(Modifier.size(GravitySpacing.xs))
            if (progress != null) {
                GravityProgressBar(
                    fraction = progress,
                    modifier = Modifier.clip(GravityShapes.pill),
                    track = GravityColors.Divider
                )
            } else {
                Spacer(Modifier.size(GravitySpacing.xs))
            }
            MediaCaption(
                title = title,
                supportingText = supportingText,
                progressLabel = progressLabel,
                titleMaxLines = titleMaxLines,
                enabled = enabled
            )
        }
    }
}

@Composable
private fun FeaturedMediaCaption(
    title: String,
    supportingText: String?,
    action: String,
    progress: Float?,
    progressLabel: String?,
    enabled: Boolean,
    modifier: Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(GravitySpacing.xs)) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            color = if (enabled) GravityColors.TextPrimary else GravityColors.TextDisabled,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        (progressLabel ?: supportingText)?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.labelMedium,
                color = if (progressLabel != null) GravityColors.Accent else GravityColors.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (progress != null) {
            GravityProgressBar(
                fraction = progress,
                modifier = Modifier.widthIn(max = 240.dp).clip(GravityShapes.pill),
                track = GravityColors.Divider
            )
        }
        Text(
            text = action,
            style = MaterialTheme.typography.labelMedium,
            color = if (enabled) GravityColors.Accent else GravityColors.TextDisabled,
            modifier = Modifier
                .padding(top = GravitySpacing.xs)
                .background(GravityColors.SelectedSurface, GravityShapes.pill)
                .padding(horizontal = GravitySpacing.md, vertical = GravitySpacing.xs)
        )
    }
}

@Composable
private fun MediaPreview(
    @DrawableRes iconRes: Int?,
    badge: String?,
    aspectRatio: Float,
    artwork: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(aspectRatio)
            .clip(GravityShapes.compact)
            .background(GravityColors.SurfaceElevated)
    ) {
        if (iconRes != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(44.dp)
                    .background(GravityColors.SelectedSurface, GravityShapes.pill),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    tint = GravityColors.Accent,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
        artwork()
        if (badge != null) {
            Text(
                text = badge,
                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                color = GravityColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(GravitySpacing.xs)
                    .background(GravityColors.Scrim, GravityShapes.compact)
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            )
        }
    }
}

/** Title plus the supporting line, with the progress label taking priority over the type. */
@Composable
private fun MediaCaption(
    title: String,
    supportingText: String?,
    progressLabel: String?,
    titleMaxLines: Int,
    enabled: Boolean
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = GravitySpacing.xs, vertical = GravitySpacing.xs)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
            color = if (enabled) GravityColors.TextPrimary else GravityColors.TextDisabled,
            minLines = titleMaxLines,
            maxLines = titleMaxLines,
            overflow = TextOverflow.Ellipsis
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(GravitySpacing.xs)
        ) {
            Text(
                text = progressLabel ?: supportingText.orEmpty(),
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                color = if (progressLabel != null) GravityColors.Accent else GravityColors.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (progressLabel != null && supportingText != null) {
                Text(
                    text = supportingText,
                    style = MaterialTheme.typography.labelSmall,
                    color = GravityColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

private const val MEDIA_ASPECT_RATIO = 16f / 9f
