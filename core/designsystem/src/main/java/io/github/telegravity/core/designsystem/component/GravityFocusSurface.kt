package io.github.telegravity.core.designsystem.component

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import io.github.telegravity.core.designsystem.theme.GravityColors
import io.github.telegravity.core.designsystem.theme.GravityDimens
import io.github.telegravity.core.designsystem.theme.LocalGravityFocusAnimation

/**
 * Shared focus treatment: a conspicuous 3 dp ring plus a restrained lift that stays inside
 * the card's own box, so neighbours never shift. Both are cheap to draw and avoid blur or
 * shadow effects that cost frames on low-end TV sticks. Reduced animation is honoured through
 * the system animator scale, which [tween] respects.
 */
@Composable
fun GravityFocusSurface(
    focused: Boolean,
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(GravityDimens.cardCorner),
    background: Color = GravityColors.Surface,
    pressed: Boolean = false,
    selected: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val scale = if (LocalGravityFocusAnimation.current) {
        val animatedScale by animateFloatAsState(
            targetValue = if (focused) GravityDimens.cardScale else 1f,
            animationSpec = tween(durationMillis = GravityDimens.motionStandardMs),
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
    val borderWidth = when {
        focused -> GravityDimens.focusBorder
        selected -> 1.dp
        else -> 1.dp
    }
    val borderColor = when {
        focused -> GravityColors.FocusRing
        selected -> GravityColors.AccentMuted
        else -> Color.Transparent
    }
    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(fill)
            .border(width = borderWidth, color = borderColor, shape = shape),
        content = content
    )
}
