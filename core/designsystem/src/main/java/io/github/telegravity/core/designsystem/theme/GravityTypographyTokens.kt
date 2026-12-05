package io.github.telegravity.core.designsystem.theme

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Typography

/**
 * Ten-foot typography uses a 32 sp page title, 22 sp section title, 18 sp item title,
 * 16 sp body and 14 sp labels. Every role has an explicit line height so essential copy can wrap and
 * grow vertically without colliding with the next control. Sizes scale with the system font
 * setting because they are declared in sp.
 */
object GravityTypographyTokens {
    val display = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 32.sp,
        lineHeight = 40.sp,
        letterSpacing = (-0.4).sp
    )
    val displayMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 28.sp,
        lineHeight = 36.sp
    )
    val headline = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp
    )
    val title = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 18.sp,
        lineHeight = 24.sp
    )
    val body = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 22.sp
    )
    val label = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 18.sp
    )
    val caption = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp
    )
}

val GravityTypography = Typography(
    displayLarge = GravityTypographyTokens.display,
    displayMedium = GravityTypographyTokens.displayMedium,
    displaySmall = GravityTypographyTokens.displayMedium,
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
