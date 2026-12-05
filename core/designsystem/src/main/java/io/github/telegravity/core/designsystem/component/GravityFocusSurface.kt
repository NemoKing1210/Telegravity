package io.github.telegravity.core.designsystem.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import io.github.telegravity.core.designsystem.theme.GravityColors
import io.github.telegravity.core.designsystem.theme.GravityDimens
import io.github.telegravity.core.designsystem.theme.GravityShapes
import io.github.telegravity.core.designsystem.theme.isGravityMotionEnabled

/**
 * Shared focus treatment: a conspicuous 3 dp ring and a small lift that leaves the layout
 * unchanged. This avoids blur or shadow effects and
 * respects both the system animator scale and the in-app focus animation preference.
 */
@Composable
fun GravityFocusSurface(
    focused: Boolean,
    modifier: Modifier = Modifier,
    shape: Shape = GravityShapes.card,
    background: Color = GravityColors.Surface,
    pressed: Boolean = false,
    selected: Boolean = false,
    outline: Color = Color.Transparent,
    content: @Composable BoxScope.() -> Unit
) {
    val motion = isGravityMotionEnabled()
    val targetScale = when {
        pressed -> 0.99f
        focused -> GravityDimens.cardScale
        else -> 1f
    }
    val scale = if (motion) {
        val animatedScale by animateFloatAsState(
            targetValue = targetScale,
            animationSpec = tween(durationMillis = GravityDimens.motionFastMs),
            label = "gravity-focus-scale"
        )
        animatedScale
    } else {
        1f
    }
    val fill = when {
        pressed -> GravityColors.SurfacePressed
        focused -> GravityColors.SurfaceElevated
        selected -> GravityColors.SelectedSurface
        else -> background
    }
    val surface = if (motion) {
        val animatedSurface by animateColorAsState(
            targetValue = fill,
            animationSpec = tween(GravityDimens.motionFastMs),
            label = "gravity-surface-tone"
        )
        animatedSurface
    } else {
        fill
    }
    val borderWidth = if (focused) GravityDimens.focusBorder else 1.dp
    val borderColor = when {
        focused -> GravityColors.FocusRing
        selected -> GravityColors.Accent
        else -> outline
    }
    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(surface)
            .border(width = borderWidth, color = borderColor, shape = shape),
        content = content
    )
}
