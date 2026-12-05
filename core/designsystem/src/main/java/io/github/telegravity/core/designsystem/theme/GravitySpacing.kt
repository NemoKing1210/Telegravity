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
    val railWidthCompact: Dp = 112.dp
    val railWidthWide: Dp = 128.dp

    /** Wide enough to read on a TV at three metres and still fit inside a 48 dp target. */
    val focusBorder: Dp = 3.dp
    val cardCorner: Dp = 10.dp
    val cardGutter: Dp = 12.dp
    val minFocusableTarget: Dp = 48.dp
    val rowHeight: Dp = 56.dp
    val rowWithSupportingLineHeight: Dp = 60.dp
    val iconSize: Dp = 22.dp
    val iconLabelSpacing: Dp = 8.dp
    val contentMaxWidth: Dp = 1600.dp
    val cardScale: Float = 1.015f
    val motionFastMs: Int = 120
    val motionStandardMs: Int = 150
}

/** Width classes for the pane beside the navigation rail. */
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
 * Pure layout policy. Grid columns are based on the usable width inside the pane
 * after removing both the rail and the content margins.
 */
object GravityLayout {
    const val COMPACT_MIN_DP = 760
    const val WIDE_MIN_DP = 1080

    /** Text scale at which headers reflow and media captions gain a second line. */
    const val LARGE_TEXT_SCALE = 1.3f
    const val MAX_GRID_WIDTH_DP = 1440
    const val MAX_GRID_COLUMNS = 6
    private const val MIN_TILE_WIDTH_DP = 158

    fun windowSize(contentWidthDp: Int): GravityWindowSize = when {
        contentWidthDp < COMPACT_MIN_DP -> GravityWindowSize.COMPACT
        contentWidthDp < WIDE_MIN_DP -> GravityWindowSize.MEDIUM
        else -> GravityWindowSize.WIDE
    }

    fun railWidthDp(screenWidthDp: Int): Int = if (screenWidthDp < COMPACT_MIN_DP) {
        GravityDimens.railWidthCompact.value.toInt()
    } else {
        GravityDimens.railWidthWide.value.toInt()
    }

    fun browseGridWidthDp(usableWidthDp: Int): Int = usableWidthDp.coerceIn(0, MAX_GRID_WIDTH_DP)

    fun mediaColumns(contentWidthDp: Int, fontScale: Float): Int {
        val width = browseGridWidthDp(contentWidthDp)
        val gutter = GravityDimens.cardGutter.value.toInt()
        val tileWidth = (MIN_TILE_WIDTH_DP * fontScale.coerceAtLeast(1f)).roundToInt()
        return ((width + gutter) / (tileWidth + gutter)).coerceIn(1, MAX_GRID_COLUMNS)
    }

    fun settingsCanSplit(bodyWidthDp: Int, fontScale: Float): Boolean {
        val paneWidth = bodyWidthDp - GravitySpacing.lg.value
        return paneWidth * 0.66f >= 480f && paneWidth * 0.34f >= 216f * fontScale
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
        val horizontalPadding = 12
        return GravityMetrics(
            windowSize = size,
            contentWidthDp = contentWidth,
            railWidth = railDp.dp,
            contentHorizontalPadding = horizontalPadding.dp,
            contentVerticalPadding = if (wide) 24.dp else 20.dp,
            mediaColumns = mediaColumns(contentWidth - horizontalPadding * 2, fontScale),
            settingsSplit = settingsCanSplit(contentWidth - horizontalPadding * 2, fontScale),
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
