package io.github.telegravity.core.designsystem.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import io.github.telegravity.core.designsystem.theme.GravityColors
import io.github.telegravity.core.designsystem.theme.GravityShapes
import io.github.telegravity.core.designsystem.theme.GravityThemeStyle

/** A decorative thumbnail of the TV shell using the actual theme colors. */
@Composable
fun GravityThemePreview(style: GravityThemeStyle, modifier: Modifier = Modifier) {
    val accent = GravityColors.Accent
    val shape = GravityShapes.compact
    Canvas(
        modifier
            .aspectRatio(16f / 9f)
            .clip(shape)
            .background(style.background)
            .border(1.dp, style.divider, shape)
    ) {
        val width = size.width
        val height = size.height
        val rail = width * 0.23f
        val corner = CornerRadius(2.dp.toPx())
        drawRect(style.surface, size = Size(rail, height))
        drawRect(style.surface, Offset(rail, 0f), Size(width - rail, height * 0.23f))
        drawRoundRect(
            style.selected,
            Offset(width * 0.04f, height * 0.30f),
            Size(width * 0.15f, height * 0.18f),
            corner
        )
        drawLine(accent, Offset(width * 0.06f, height * 0.39f), Offset(width * 0.15f, height * 0.39f), 1.dp.toPx())

        val firstTile = Offset(width * 0.30f, height * 0.34f)
        val secondTile = Offset(width * 0.65f, firstTile.y)
        val tileSize = Size(width * 0.27f, height * 0.34f)
        drawRoundRect(style.elevated, firstTile, tileSize, corner)
        drawRoundRect(style.elevated, secondTile, tileSize, corner)
        drawRoundRect(accent, firstTile, tileSize, corner, style = Stroke(1.dp.toPx()))
        drawLine(style.divider, firstTile.copy(y = height * 0.77f), Offset(width * 0.48f, height * 0.77f), 2.dp.toPx())
        drawLine(style.divider, secondTile.copy(y = height * 0.77f), Offset(width * 0.74f, height * 0.77f), 2.dp.toPx())
    }
}
