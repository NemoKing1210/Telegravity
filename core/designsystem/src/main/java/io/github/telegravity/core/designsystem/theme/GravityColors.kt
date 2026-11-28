package io.github.telegravity.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * Colour tokens for the dark, cinematic Telegravity interface. The accent is a restrained
 * gravitational blue; focus is always a brighter, distinct ring rather than a fill change.
 */
@Immutable
object GravityColors {
    val Background = Color(0xFF08090C)
    val Surface = Color(0xFF12141A)
    val SurfaceElevated = Color(0xFF1A1D26)
    val Accent = Color(0xFF7C9CFF)
    val AccentMuted = Color(0xFF3E4C7A)
    val TextPrimary = Color(0xFFF2F4FA)
    val TextSecondary = Color(0xFFA6ACBF)
    val FocusRing = Color(0xFFBFD0FF)
    val Scrim = Color(0xCC08090C)
    val Error = Color(0xFFFF8A80)
}
