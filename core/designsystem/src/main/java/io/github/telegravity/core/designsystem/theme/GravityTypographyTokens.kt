package io.github.telegravity.core.designsystem.theme

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Typography

/**
 * Ten-foot typography: a 36 sp page title, 24 sp section title, 20 sp item title, 18 sp body
 * and 16 sp metadata. Every role has an explicit line height so essential copy can wrap and
 * grow vertically without colliding with the next control. Sizes scale with the system font
 * setting because they are declared in sp.
 */
object GravityTypographyTokens {
    val display = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 36.sp,
        lineHeight = 44.sp,
        letterSpacing = (-0.4).sp
    )
    val displayMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 32.sp,
        lineHeight = 40.sp
    )
    val headline = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 32.sp
    )
    val title = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 20.sp,
        lineHeight = 28.sp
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
    val caption = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    )
}

val GravityTypography = Typography(
    displayLarge = GravityTypographyTokens.display,
    displayMedium = GravityTypographyTokens.displayMedium,
    displaySmall = GravityTypographyTokens.display,
    headlineLarge = GravityTypographyTokens.headline,
    headlineMedium = GravityTypographyTokens.headline,
    headlineSmall = GravityTypographyTokens.title,
    titleLarge = GravityTypographyTokens.title,
    titleMedium = GravityTypographyTokens.body,
    titleSmall = GravityTypographyTokens.label,
    bodyLarge = GravityTypographyTokens.body,
    bodyMedium = GravityTypographyTokens.body,
    bodySmall = GravityTypographyTokens.caption,
    labelLarge = GravityTypographyTokens.label,
    labelMedium = GravityTypographyTokens.label,
    labelSmall = GravityTypographyTokens.caption
)
