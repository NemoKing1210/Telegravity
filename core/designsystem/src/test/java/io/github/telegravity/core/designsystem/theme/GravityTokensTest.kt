package io.github.telegravity.core.designsystem.theme

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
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
}
