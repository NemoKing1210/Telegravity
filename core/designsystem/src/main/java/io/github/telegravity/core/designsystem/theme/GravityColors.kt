package io.github.telegravity.core.designsystem.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

enum class GravityThemeStyle(
    internal val background: Color,
    internal val surface: Color,
    internal val elevated: Color,
    internal val pressed: Color,
    internal val selected: Color,
    internal val divider: Color
) {
    CINEMA(
        Color(0xFF141B24),
        Color(0xFF1A2530),
        Color(0xFF22313E),
        Color(0xFF293C4B),
        Color(0xFF234052),
        Color(0xFF30404E)
    ),
    BLACK(
        Color.Black,
        Color(0xFF101010),
        Color(0xFF1B1B1E),
        Color(0xFF27272A),
        Color(0xFF222228),
        Color(0xFF34343A)
    ),
    SLATE(
        Color(0xFF0D1521),
        Color(0xFF172335),
        Color(0xFF223149),
        Color(0xFF29364D),
        Color(0xFF263752),
        Color(0xFF384A66)
    )
}

enum class GravityAccent(val color: Color, internal val muted: Color, internal val focus: Color) {
    BLUE(Color(0xFF85CBF0), Color(0xFF315066), Color(0xFFDAF1FF)),
    VIOLET(Color(0xFFC5A8FF), Color(0xFF59467B), Color(0xFFE7D8FF)),
    MINT(Color(0xFF76DDB5), Color(0xFF305B4B), Color(0xFFB2F5D9)),
    AMBER(Color(0xFFFFC46B), Color(0xFF694D29), Color(0xFFFFE2AE)),
    ROSE(Color(0xFFFFA3BD), Color(0xFF704254), Color(0xFFFFD3E0))
}

internal val LocalGravityThemeStyle = staticCompositionLocalOf { GravityThemeStyle.CINEMA }
internal val LocalGravityAccent = staticCompositionLocalOf { GravityAccent.BLUE }

/** Colour tokens shared by all Telegravity screens. */
object GravityColors {
    val Background: Color
        @Composable @ReadOnlyComposable
        get() = LocalGravityThemeStyle.current.background

    val Surface: Color
        @Composable @ReadOnlyComposable
        get() = LocalGravityThemeStyle.current.surface

    val SurfaceElevated: Color
        @Composable @ReadOnlyComposable
        get() = LocalGravityThemeStyle.current.elevated

    val HeaderSurface: Color
        @Composable @ReadOnlyComposable
        get() = lerp(Surface, Accent, 0.045f)

    val SurfacePressed: Color
        @Composable @ReadOnlyComposable
        get() = LocalGravityThemeStyle.current.pressed

    val SelectedSurface: Color
        @Composable @ReadOnlyComposable
        get() = LocalGravityThemeStyle.current.selected

    val Divider: Color
        @Composable @ReadOnlyComposable
        get() = LocalGravityThemeStyle.current.divider

    val Accent: Color
        @Composable @ReadOnlyComposable
        get() = LocalGravityAccent.current.color

    val AccentMuted: Color
        @Composable @ReadOnlyComposable
        get() = LocalGravityAccent.current.muted

    val FocusRing: Color
        @Composable @ReadOnlyComposable
        get() = LocalGravityAccent.current.focus

    val TextPrimary = Color(0xFFF2F4FA)
    val TextSecondary = Color(0xFFA6ACBF)
    val TextDisabled = Color(0xFF6B7183)
    val Scrim = Color(0xCC08090C)
    val Error = Color(0xFFFF8A80)
    val Warning = Color(0xFFFFC46B)
}
