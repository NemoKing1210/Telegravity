package io.github.telegravity.core.designsystem.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/**
 * Spacing scale shared by every Telegravity surface. Values are Dp so they compose cleanly
 * with layout modifiers and stay consistent across 720p, 1080p and 4K displays.
 */
@Immutable
object GravitySpacing {
    val xs: Dp = 4.dp
    val sm: Dp = 8.dp
    val md: Dp = 16.dp
    val lg: Dp = 24.dp
    val xl: Dp = 40.dp
    val xxl: Dp = 64.dp
}

val LocalGravitySpacing = staticCompositionLocalOf { GravitySpacing }

/** Fixed dimensions of the ten-foot layout. */
// The motion and scale values stay `val` so the public token names keep their camelCase spelling.
@Suppress("MayBeConst")
object GravityDimens {
    val railWidthCompact: Dp = 152.dp
    val railWidthWide: Dp = 176.dp

    /** Wide enough to read on a TV at three metres and still fit inside a 48 dp target. */
    val focusBorder: Dp = 3.dp
    val cardCorner: Dp = 12.dp
    val cardGutter: Dp = 16.dp
    val minFocusableTarget: Dp = 48.dp
    val rowHeight: Dp = 56.dp
    val rowWithSupportingLineHeight: Dp = 72.dp
    val iconSize: Dp = 24.dp
    val iconLabelSpacing: Dp = 12.dp
    val contentMaxWidth: Dp = 1600.dp
    val cardScale: Float = 1.025f
    val motionFastMs: Int = 120
    val motionStandardMs: Int = 150
}

/** Content width classes after the navigation rail and margins are taken out. */
enum class GravityWindowSize { COMPACT, MEDIUM, WIDE }

/**
 * The resolved ten-foot metrics for one screen. Screens read this instead of hardcoding
 * margins so 720p, 1080p and 4K presentations use the same breakpoints.
 */
@Immutable
data class GravityMetrics(
    val windowSize: GravityWindowSize,
    val contentWidthDp: Int,
    val railWidth: Dp,
    val contentHorizontalPadding: Dp,
    val contentVerticalPadding: Dp,
    val mediaColumns: Int,
    val settingsSplit: Boolean,
    val railVisible: Boolean
)

/**
 * Pure layout policy. Breakpoints are measured on the content area, not the raw screen, so a
 * rail never silently squeezes a grid into fewer readable columns.
 */
object GravityLayout {
    const val COMPACT_MIN_DP = 760
    const val WIDE_MIN_DP = 1080

    /** Above this system font scale a second media column stops being readable. */
    const val LARGE_TEXT_SCALE = 1.3f

    fun windowSize(contentWidthDp: Int): GravityWindowSize = when {
        contentWidthDp < COMPACT_MIN_DP -> GravityWindowSize.COMPACT
        contentWidthDp < WIDE_MIN_DP -> GravityWindowSize.MEDIUM
        else -> GravityWindowSize.WIDE
    }

    fun railWidthDp(screenWidthDp: Int): Int = if (screenWidthDp < COMPACT_MIN_DP) 152 else 176

    fun mediaColumns(contentWidthDp: Int, fontScale: Float): Int = when {
        fontScale >= LARGE_TEXT_SCALE -> 1
        windowSize(contentWidthDp) == GravityWindowSize.COMPACT -> 2
        windowSize(contentWidthDp) == GravityWindowSize.MEDIUM -> 3
        else -> 4
    }

    fun metrics(
        screenWidthDp: Int,
        fontScale: Float,
        railVisible: Boolean,
        interfaceScale: Float = 1f
    ): GravityMetrics {
        val availableWidth = (screenWidthDp / interfaceScale).roundToInt()
        val railDp = if (railVisible) railWidthDp(availableWidth) else 0
        val contentWidth = (availableWidth - railDp).coerceAtLeast(0)
        val size = windowSize(contentWidth)
        val wide = size != GravityWindowSize.COMPACT
        return GravityMetrics(
            windowSize = size,
            contentWidthDp = contentWidth,
            railWidth = railDp.dp,
            contentHorizontalPadding = if (wide) 48.dp else 32.dp,
            contentVerticalPadding = if (wide) 32.dp else 24.dp,
            mediaColumns = mediaColumns(contentWidth, fontScale),
            settingsSplit = wide,
            railVisible = railVisible
        )
    }
}

/**
 * Resolves the metrics for the current device configuration. Full-width surfaces (onboarding,
 * conversation, player) pass `railVisible = false`.
 */
@Composable
@ReadOnlyComposable
fun currentGravityMetrics(railVisible: Boolean = false): GravityMetrics {
    val configuration = LocalConfiguration.current
    return GravityLayout.metrics(
        screenWidthDp = configuration.screenWidthDp,
        fontScale = configuration.fontScale,
        railVisible = railVisible,
        interfaceScale = LocalGravityInterfaceScale.current
    )
}
