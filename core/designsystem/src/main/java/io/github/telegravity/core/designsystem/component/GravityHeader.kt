package io.github.telegravity.core.designsystem.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.telegravity.core.designsystem.theme.GravityColors
import io.github.telegravity.core.designsystem.theme.GravityLayout
import io.github.telegravity.core.designsystem.theme.GravityMetrics
import io.github.telegravity.core.designsystem.theme.GravityShapes
import io.github.telegravity.core.designsystem.theme.GravitySpacing

@Composable
fun GravityHeaderSurface(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val base = GravityColors.HeaderSurface
    val lift = lerp(base, GravityColors.SurfaceElevated, 0.6f)
    val accent = GravityColors.Accent
    val divider = GravityColors.Divider
    Column(
        modifier = modifier.fillMaxWidth().drawWithCache {
            val ltr = layoutDirection == LayoutDirection.Ltr
            val lead = if (ltr) 0f else size.width
            val shineX = if (ltr) 48.dp.toPx() else size.width - 48.dp.toPx()
            val shade = Brush.verticalGradient(listOf(lift, base))
            val glow = Brush.radialGradient(
                colors = listOf(accent.copy(alpha = 0.22f), accent.copy(alpha = 0f)),
                center = Offset(shineX, 0f),
                radius = 240.dp.toPx()
            )
            val separator = Brush.horizontalGradient(
                0f to lerp(divider, accent, 0.44f),
                0.56f to divider,
                1f to divider,
                startX = lead,
                endX = size.width - lead
            )
            val thickness = 1.dp.toPx()
            val bottom = Offset(0f, size.height - thickness)
            val ruleSize = Size(size.width, thickness)
            onDrawBehind {
                drawRect(shade)
                drawRect(glow)
                drawRect(separator, topLeft = bottom, size = ruleSize)
            }
        }
    ) {
        Box(
            modifier = Modifier.fillMaxWidth().heightIn(min = 55.dp)
                .padding(horizontal = GravitySpacing.md, vertical = GravitySpacing.xs),
            contentAlignment = Alignment.CenterStart
        ) {
            content()
        }
        Spacer(Modifier.height(1.dp))
    }
}

/** Insets for focus rings and content below a full-width header. */
@Composable
fun GravityPageBody(metrics: GravityMetrics, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(
            start = metrics.contentHorizontalPadding,
            end = metrics.contentHorizontalPadding,
            bottom = metrics.contentVerticalPadding
        ),
        content = content
    )
}

@Composable
fun GravityPageHeader(
    title: String,
    @DrawableRes iconRes: Int,
    titleModifier: Modifier = Modifier,
    modifier: Modifier = Modifier,
    actions: (@Composable () -> Unit)? = null
) {
    GravityHeaderSurface(modifier) {
        if (actions == null) {
            PageTitle(title, iconRes, titleModifier, Modifier.fillMaxWidth())
        } else {
            val fontScale = LocalDensity.current.fontScale
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                if (maxWidth < 360.dp || fontScale >= GravityLayout.LARGE_TEXT_SCALE) {
                    Column(verticalArrangement = Arrangement.spacedBy(GravitySpacing.sm)) {
                        PageTitle(title, iconRes, titleModifier)
                        actions()
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(GravitySpacing.sm),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PageTitle(title, iconRes, titleModifier, Modifier.weight(1f))
                        actions()
                    }
                }
            }
        }
    }
}

@Composable
private fun PageTitle(
    title: String,
    @DrawableRes iconRes: Int,
    titleModifier: Modifier,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(40.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            lerp(GravityColors.SelectedSurface, GravityColors.Accent, 0.18f),
                            GravityColors.SelectedSurface
                        )
                    ),
                    GravityShapes.card
                )
                .border(1.dp, lerp(GravityColors.Divider, GravityColors.Accent, 0.3f), GravityShapes.card),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = GravityColors.Accent,
                modifier = Modifier.size(22.dp)
            )
        }
        Text(
            text = title,
            modifier = titleModifier.semantics { heading() },
            style = MaterialTheme.typography.headlineMedium,
            color = GravityColors.TextPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun GravitySectionHeading(title: String, @DrawableRes iconRes: Int, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = GravityColors.Accent,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = title,
            modifier = Modifier.semantics { heading() },
            style = MaterialTheme.typography.headlineSmall,
            color = GravityColors.TextPrimary
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(GravityColors.Divider)
        )
    }
}

@Composable
fun GravityHeaderAction(
    label: String,
    @DrawableRes iconRes: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false
) {
    GravityCard(
        onClick = onClick,
        modifier = modifier,
        selected = selected,
        shape = GravityShapes.navigation,
        background = lerp(GravityColors.Surface, GravityColors.SurfaceElevated, 0.5f),
        outline = lerp(GravityColors.Divider, GravityColors.Accent, 0.15f),
        contentPadding = PaddingValues(horizontal = GravitySpacing.md)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(GravitySpacing.sm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = GravityColors.Accent,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = GravityColors.TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
