package io.github.telegravity.core.designsystem.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

/** Shape roles for TV surfaces, filters, and actions. */
object GravityShapes {
    val card = RoundedCornerShape(GravityDimens.cardCorner)
    val navigation = RoundedCornerShape(16.dp)
    val filter = RoundedCornerShape(6.dp)
    val pill = CircleShape
}
