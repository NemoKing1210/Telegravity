package io.github.telegravity.core.designsystem.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.tv.material3.MaterialTheme as TvMaterialTheme
import androidx.tv.material3.darkColorScheme

private val GravityColorScheme = darkColorScheme(
    primary = GravityColors.Accent,
    onPrimary = GravityColors.Background,
    primaryContainer = GravityColors.AccentMuted,
    onPrimaryContainer = GravityColors.TextPrimary,
    secondary = GravityColors.Accent,
    onSecondary = GravityColors.Background,
    background = GravityColors.Background,
    onBackground = GravityColors.TextPrimary,
    surface = GravityColors.Surface,
    onSurface = GravityColors.TextPrimary,
    surfaceVariant = GravityColors.SurfaceElevated,
    onSurfaceVariant = GravityColors.TextSecondary,
    error = GravityColors.Error,
    onError = GravityColors.Background,
    scrim = GravityColors.Scrim
)

/**
 * Root theme for every Telegravity screen. Only a dark scheme is provided: the product is a
 * cinematic ten-foot interface and does not offer a light appearance.
 */
@Composable
fun GravityTheme(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalGravitySpacing provides GravitySpacing) {
        TvMaterialTheme(
            colorScheme = GravityColorScheme,
            typography = GravityTypography,
            content = content
        )
    }
}
