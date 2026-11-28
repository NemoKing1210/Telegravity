package io.github.telegravity.core.designsystem.theme

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Typography

/**
 * Ten-foot typography: large enough to read from a couch, but not so large that metadata
 * rows lose density. Sizes follow Material TV guidance and scale with system font settings.
 */
object GravityTypographyTokens {
    val display = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 48.sp,
        lineHeight = 56.sp,
        letterSpacing = (-0.5).sp
    )
    val headline = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 32.sp,
        lineHeight = 40.sp
    )
    val title = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 24.sp,
        lineHeight = 32.sp
    )
    val body = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 18.sp,
        lineHeight = 26.sp
    )
    val label = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 22.sp
    )
}

val GravityTypography = Typography(
    displayLarge = GravityTypographyTokens.display,
    headlineLarge = GravityTypographyTokens.headline,
    titleLarge = GravityTypographyTokens.title,
    bodyLarge = GravityTypographyTokens.body,
    labelLarge = GravityTypographyTokens.label,
    bodyMedium = GravityTypographyTokens.body,
    labelMedium = GravityTypographyTokens.label
)
