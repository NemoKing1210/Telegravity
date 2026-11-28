package io.github.telegravity.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Spacing scale shared by every Telegravity surface. Values are Dp so they compose cleanly
 * with layout modifiers and stay consistent across 720p, 1080p and 4K displays.
 */
@Immutable
object GravitySpacing {
    val xs: Dp = 4.dp
    val sm: Dp = 8.dp
    val md: Dp = 16.dp
    val lg: Dp = 24.dp
    val xl: Dp = 40.dp
    val xxl: Dp = 64.dp
}

val LocalGravitySpacing = staticCompositionLocalOf { GravitySpacing }

/** Fixed dimensions of the ten-foot layout. */
object GravityDimens {
    val railWidth: Dp = 128.dp
    val focusBorder: Dp = 2.dp
    val cardCorner: Dp = 12.dp
    val contentMaxWidth: Dp = 1600.dp
    val contentHorizontalPadding: Dp = 48.dp
}
