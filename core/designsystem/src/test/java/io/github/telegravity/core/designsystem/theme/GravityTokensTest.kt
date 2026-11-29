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
        assertNotEquals(GravityColors.Accent, GravityColors.Background)
        assertNotEquals(GravityColors.Accent, GravityColors.Surface)
        assertNotEquals(GravityColors.FocusRing, GravityColors.Accent)
    }

    @Test
    fun ordinaryTextMeetsTheContrastFloorOnEverySurface() {
        listOf(GravityColors.Background, GravityColors.Surface, GravityColors.SurfaceElevated).forEach { surface ->
            assertAtLeast("TextPrimary on $surface", 4.5, GravityColors.TextPrimary, surface)
            assertAtLeast("TextSecondary on $surface", 4.5, GravityColors.TextSecondary, surface)
        }
    }

    @Test
    fun controlsAndFocusIndicatorsMeetTheNonTextFloor() {
        assertAtLeast("Accent on background", 3.0, GravityColors.Accent, GravityColors.Background)
        assertAtLeast("Accent on surface", 3.0, GravityColors.Accent, GravityColors.Surface)
        assertAtLeast("Error on background", 4.5, GravityColors.Error, GravityColors.Background)
        listOf(GravityColors.Surface, GravityColors.SurfaceElevated, GravityColors.SelectedSurface).forEach {
            assertAtLeast("FocusRing on $it", 3.0, GravityColors.FocusRing, it)
        }
    }

    @Test
    fun pageAndSectionTypeFollowTheTenFootScale() {
        assertEquals(36f, GravityTypographyTokens.display.fontSize.value)
        assertEquals(24f, GravityTypographyTokens.headline.fontSize.value)
        assertEquals(20f, GravityTypographyTokens.title.fontSize.value)
        assertEquals(18f, GravityTypographyTokens.body.fontSize.value)
        assertEquals(16f, GravityTypographyTokens.label.fontSize.value)
    }

    @Test
    fun compactContentKeepsTwoColumnsAndCompactMargins() {
        val metrics = GravityLayout.metrics(screenWidthDp = 640, fontScale = 1f, railVisible = true)

        assertEquals(GravityWindowSize.COMPACT, metrics.windowSize)
        assertEquals(152.dp, metrics.railWidth)
        assertEquals(32.dp, metrics.contentHorizontalPadding)
        assertEquals(24.dp, metrics.contentVerticalPadding)
        assertEquals(2, metrics.mediaColumns)
        assertEquals(false, metrics.settingsSplit)
    }

    @Test
    fun a1080pTelevisionUsesThreeColumnsAfterTheRail() {
        val metrics = GravityLayout.metrics(screenWidthDp = 960, fontScale = 1f, railVisible = true)

        assertEquals(784, metrics.contentWidthDp)
        assertEquals(GravityWindowSize.MEDIUM, metrics.windowSize)
        assertEquals(176.dp, metrics.railWidth)
        assertEquals(48.dp, metrics.contentHorizontalPadding)
        assertEquals(3, metrics.mediaColumns)
        assertTrue(metrics.settingsSplit)
    }

    @Test
    fun a4kWideSurfaceUsesFourColumns() {
        val metrics = GravityLayout.metrics(screenWidthDp = 1920, fontScale = 1f, railVisible = false)

        assertEquals(GravityWindowSize.WIDE, metrics.windowSize)
        assertEquals(4, metrics.mediaColumns)
    }

    @Test
    fun largeTextDropsToOneColumnSoTitlesStayReadable() {
        val metrics = GravityLayout.metrics(screenWidthDp = 1920, fontScale = 1.5f, railVisible = false)

        assertEquals(1, metrics.mediaColumns)
    }

    @Test
    fun fullWidthRoutesDoNotSubtractARail() {
        val withRail = GravityLayout.metrics(screenWidthDp = 960, fontScale = 1f, railVisible = true)
        val withoutRail = GravityLayout.metrics(screenWidthDp = 960, fontScale = 1f, railVisible = false)

        assertEquals(960, withoutRail.contentWidthDp)
        assertEquals(withRail.contentWidthDp + 176, withoutRail.contentWidthDp)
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
