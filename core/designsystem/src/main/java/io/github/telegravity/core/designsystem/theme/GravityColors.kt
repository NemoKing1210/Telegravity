package io.github.telegravity.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * Colour tokens for the dark, cinematic Telegravity interface. Surfaces are neutral so media
 * stays the brightest thing on screen; the accent is a restrained gravitational blue and focus
 * is always a brighter ring rather than a fill change, so selection and focus stay distinct.
 *
 * Contrast contract (measured in `GravityTokensTest`): [TextPrimary] and [TextSecondary] reach
 * 4.5:1 on [Background] and [Surface]; [Accent], [FocusRing] and [Error] reach 3:1 for icons,
 * controls and focus indicators.
 */
@Immutable
object GravityColors {
    val Background = Color(0xFF08090C)
    val Surface = Color(0xFF12141A)
    val SurfaceElevated = Color(0xFF1A1D26)
    val SurfacePressed = Color(0xFF232838)
    val SelectedSurface = Color(0xFF1C2438)
    val Divider = Color(0xFF2B3040)
    val Accent = Color(0xFF7C9CFF)
    val AccentMuted = Color(0xFF3E4C7A)
    val TextPrimary = Color(0xFFF2F4FA)
    val TextSecondary = Color(0xFFA6ACBF)
    val TextDisabled = Color(0xFF6B7183)
    val FocusRing = Color(0xFFBFD0FF)
    val Scrim = Color(0xCC08090C)
    val Error = Color(0xFFFF8A80)
    val Warning = Color(0xFFFFC46B)
}
