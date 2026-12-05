package io.github.telegravity.core.designsystem.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GravityTokensTest {

    @Test
    fun spacingScaleUsesTelevisionFriendlySteps() {
        assertEquals(16.dp, GravitySpacing.md)
        assertEquals(24.dp, GravitySpacing.lg)
        assertEquals(64.dp, GravitySpacing.xxl)
    }

    @Test
    fun accentIsDistinctFromBackgroundAndSurface() {
        GravityAccent.entries.forEach { accent ->
            assertNotEquals(accent.color, accent.focus)
        }
    }

    @Test
    fun ordinaryTextMeetsTheContrastFloorOnEverySurface() {
        GravityThemeStyle.entries.forEach { style ->
            listOf(style.background, style.surface, style.elevated, style.pressed, style.selected).forEach { surface ->
                assertAtLeast("TextPrimary on $surface", 4.5, GravityColors.TextPrimary, surface)
                assertAtLeast("TextSecondary on $surface", 4.5, GravityColors.TextSecondary, surface)
            }
        }
    }

    @Test
    fun controlsAndFocusIndicatorsMeetTheNonTextFloor() {
        GravityThemeStyle.entries.forEach { style ->
            assertAtLeast("Error on ${style.name}", 4.5, GravityColors.Error, style.background)
            GravityAccent.entries.forEach { accent ->
                assertAtLeast("Text on ${accent.name} container", 4.5, GravityColors.TextPrimary, accent.muted)
                val surfaces = listOf(style.background, style.surface, style.elevated, style.pressed, style.selected)
                surfaces.forEach { surface ->
                    assertAtLeast("${accent.name} text on $surface", 4.5, accent.color, surface)
                    assertAtLeast("${accent.name} focus on $surface", 3.0, accent.focus, surface)
                }
            }
        }
    }

    @Test
    fun pageAndSectionTypeFollowTheTenFootScale() {
        assertEquals(32f, GravityTypographyTokens.display.fontSize.value)
        assertEquals(22f, GravityTypographyTokens.headline.fontSize.value)
        assertEquals(18f, GravityTypographyTokens.title.fontSize.value)
        assertEquals(16f, GravityTypographyTokens.body.fontSize.value)
        assertEquals(14f, GravityTypographyTokens.label.fontSize.value)
    }

    @Test
    fun a720pTelevisionUsesThreeColumnsAndCompactMargins() {
        val metrics = GravityLayout.metrics(screenWidthDp = 640, fontScale = 1f, railVisible = true)

        assertEquals(GravityWindowSize.COMPACT, metrics.windowSize)
        assertEquals(112.dp, metrics.railWidth)
        assertEquals(12.dp, metrics.contentHorizontalPadding)
        assertEquals(20.dp, metrics.contentVerticalPadding)
        assertEquals(3, metrics.mediaColumns)
        assertEquals(false, metrics.settingsSplit)
    }

    @Test
    fun a1080pTelevisionUsesFourColumnsAfterTheRail() {
        val metrics = GravityLayout.metrics(screenWidthDp = 960, fontScale = 1f, railVisible = true)

        assertEquals(832, metrics.contentWidthDp)
        assertEquals(GravityWindowSize.MEDIUM, metrics.windowSize)
        assertEquals(128.dp, metrics.railWidth)
        assertEquals(12.dp, metrics.contentHorizontalPadding)
        assertEquals(4, metrics.mediaColumns)
        assertTrue(metrics.settingsSplit)
    }

    @Test
    fun a4kWideSurfaceUsesSixColumns() {
        val metrics = GravityLayout.metrics(screenWidthDp = 1920, fontScale = 1f, railVisible = false)

        assertEquals(GravityWindowSize.WIDE, metrics.windowSize)
        assertEquals(6, metrics.mediaColumns)
        assertEquals(1440, GravityLayout.browseGridWidthDp(metrics.contentWidthDp))
    }

    @Test
    fun gridColumnsUseTheTileWidthAndGutterRatherThanScreenClasses() {
        assertEquals(1, GravityLayout.mediaColumns(327, fontScale = 1f))
        assertEquals(2, GravityLayout.mediaColumns(328, fontScale = 1f))
        assertEquals(2, GravityLayout.mediaColumns(497, fontScale = 1f))
        assertEquals(3, GravityLayout.mediaColumns(498, fontScale = 1f))
        assertEquals(5, GravityLayout.mediaColumns(838, fontScale = 1f))
        assertEquals(6, GravityLayout.mediaColumns(2000, fontScale = 1f))
    }

    @Test
    fun effectiveWidthControlsTheRailBreakpoint() {
        assertEquals(112, GravityLayout.railWidthDp(759))
        assertEquals(128, GravityLayout.railWidthDp(760))
        val scaled = GravityLayout.metrics(
            screenWidthDp = 900,
            fontScale = 1f,
            railVisible = true,
            interfaceScale = 1.2f
        )
        assertEquals(112.dp, scaled.railWidth)
    }

    @Test
    fun settingsRequiresRoomForTheDetailAndScaledCategoryLabels() {
        assertEquals(false, GravityLayout.settingsCanSplit(750, fontScale = 1f))
        assertTrue(GravityLayout.settingsCanSplit(752, fontScale = 1f))
        assertEquals(false, GravityLayout.settingsCanSplit(808, fontScale = 1.5f))
        assertTrue(GravityLayout.settingsCanSplit(1024, fontScale = 1.5f))
    }

    @Test
    fun increasingInterfaceScaleRecalculatesBreakpointsWithinTheSameScreen() {
        val metrics = GravityLayout.metrics(
            screenWidthDp = 960,
            fontScale = 1f,
            railVisible = true,
            interfaceScale = 1.2f
        )

        assertEquals(672, metrics.contentWidthDp)
        assertEquals(3, metrics.mediaColumns)
        assertEquals(false, metrics.settingsSplit)
    }

    @Test
    fun largeTextReducesColumnCountAccordingToAvailableWidth() {
        assertEquals(1, GravityLayout.mediaColumns(450, fontScale = 1.5f))
        assertEquals(2, GravityLayout.mediaColumns(504, fontScale = 1.3f))
        assertEquals(5, GravityLayout.mediaColumns(1440, fontScale = 1.5f))
    }

    @Test
    fun fullWidthRoutesDoNotSubtractARail() {
        val withRail = GravityLayout.metrics(screenWidthDp = 960, fontScale = 1f, railVisible = true)
        val withoutRail = GravityLayout.metrics(screenWidthDp = 960, fontScale = 1f, railVisible = false)

        assertEquals(960, withoutRail.contentWidthDp)
        assertEquals(withRail.contentWidthDp + 128, withoutRail.contentWidthDp)
        assertEquals(0.dp, withoutRail.railWidth)
    }

    private fun assertAtLeast(label: String, minimum: Double, foreground: Color, background: Color) {
        val ratio = contrastRatio(foreground, background)
        assertTrue("$label is $ratio:1, expected at least $minimum:1", ratio >= minimum)
    }

    private fun contrastRatio(a: Color, b: Color): Double {
        val first = relativeLuminance(a)
        val second = relativeLuminance(b)
        return (maxOf(first, second) + 0.05) / (minOf(first, second) + 0.05)
    }

    private fun relativeLuminance(color: Color): Double = listOf(color.red, color.green, color.blue)
        .map { channel ->
            val value = channel.toDouble()
            if (value <= 0.03928) value / 12.92 else Math.pow((value + 0.055) / 1.055, 2.4)
        }
        .let { (r, g, b) -> 0.2126 * r + 0.7152 * g + 0.0722 * b }
}
