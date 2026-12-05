package io.github.telegravity.feature.player

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.telegravity.core.designsystem.theme.GravityColors

private val viewerShape = RoundedCornerShape(16.dp)

/** Keeps controls legible over light media while letting the edges of the frame show through. */
@Composable
internal fun Modifier.viewerSurface(): Modifier = this
    .background(GravityColors.Background.copy(alpha = 0.94f), viewerShape)
    .border(1.dp, GravityColors.TextPrimary.copy(alpha = 0.20f), viewerShape)
