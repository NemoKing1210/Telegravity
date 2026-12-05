package io.github.telegravity.core.designsystem.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.tv.material3.MaterialTheme as TvMaterialTheme
import androidx.tv.material3.Shapes
import androidx.tv.material3.darkColorScheme

private fun gravityColorScheme(style: GravityThemeStyle, accent: GravityAccent) = darkColorScheme(
    primary = accent.color,
    onPrimary = style.background,
    primaryContainer = accent.muted,
    onPrimaryContainer = GravityColors.TextPrimary,
    secondary = accent.color,
    onSecondary = style.background,
    secondaryContainer = style.selected,
    onSecondaryContainer = GravityColors.TextPrimary,
    background = style.background,
    onBackground = GravityColors.TextPrimary,
    surface = style.surface,
    onSurface = GravityColors.TextPrimary,
    surfaceVariant = style.elevated,
    onSurfaceVariant = GravityColors.TextSecondary,
    error = GravityColors.Error,
    onError = style.background,
    scrim = GravityColors.Scrim
)

private val gravityTvShapes = Shapes(
    small = GravityShapes.filter,
    medium = GravityShapes.card,
    large = GravityShapes.navigation
)

internal val LocalGravityInterfaceScale = staticCompositionLocalOf { 1f }
internal val LocalGravityFocusAnimation = staticCompositionLocalOf { true }

@Composable
@ReadOnlyComposable
fun isGravityMotionEnabled(): Boolean = LocalGravityFocusAnimation.current

/** Root theme for every Telegravity screen. */
@Composable
fun GravityTheme(
    style: GravityThemeStyle = GravityThemeStyle.CINEMA,
    accent: GravityAccent = GravityAccent.BLUE,
    interfaceScale: Float = 1f,
    focusAnimation: Boolean = true,
    content: @Composable () -> Unit
) {
    val density = LocalDensity.current
    val scaledDensity = remember(density, interfaceScale) {
        if (interfaceScale == 1f) density else Density(density.density * interfaceScale, density.fontScale)
    }
    val colorScheme = remember(style, accent) { gravityColorScheme(style, accent) }
    CompositionLocalProvider(
        LocalDensity provides scaledDensity,
        LocalGravitySpacing provides GravitySpacing,
        LocalGravityThemeStyle provides style,
        LocalGravityAccent provides accent,
        LocalGravityInterfaceScale provides interfaceScale,
        LocalGravityFocusAnimation provides focusAnimation
    ) {
        TvMaterialTheme(
            colorScheme = colorScheme,
            typography = GravityTypography,
            shapes = gravityTvShapes,
            content = content
        )
    }
}
