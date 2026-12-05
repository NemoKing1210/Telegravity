package io.github.telegravity.core.designsystem.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.telegravity.core.designsystem.theme.GravityColors
import io.github.telegravity.core.designsystem.theme.GravityDimens
import io.github.telegravity.core.designsystem.theme.GravityShapes
import io.github.telegravity.core.designsystem.theme.GravitySpacing

/** Contains a set of peer destinations in one tonal surface. */
@Composable
fun GravityTabStrip(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    FlowRow(
        modifier = modifier.gravityTabStripSurface().padding(GravitySpacing.xs),
        horizontalArrangement = Arrangement.spacedBy(GravitySpacing.xs),
        verticalArrangement = Arrangement.spacedBy(GravitySpacing.xs)
    ) {
        content()
    }
}

/** Applies the same backing to wrapping and horizontally scrolling tab groups. */
@Composable
fun Modifier.gravityTabStripSurface(): Modifier = this
    .background(
        Brush.verticalGradient(
            listOf(GravityColors.Surface, lerp(GravityColors.Surface, GravityColors.Background, 0.4f))
        ),
        GravityShapes.navigation
    )
    .border(1.dp, GravityColors.Divider, GravityShapes.navigation)
    .selectableGroup()

@Composable
fun GravityTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes iconRes: Int? = null
) {
    val accent = GravityColors.Accent
    GravityCard(
        onClick = onClick,
        modifier = modifier.semantics { role = Role.Tab },
        selected = selected,
        shape = GravityShapes.card,
        background = Color.Transparent,
        contentPadding = PaddingValues(0.dp)
    ) {
        Box(
            modifier = Modifier.heightIn(min = GravityDimens.minFocusableTarget),
            contentAlignment = Alignment.Center
        ) {
            GravityControlLabel(
                label,
                iconRes,
                if (selected) accent else GravityColors.TextSecondary,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = GravitySpacing.sm)
            )
            if (selected) {
                Box(
                    Modifier.align(Alignment.BottomCenter).padding(bottom = 5.dp)
                        .size(width = 20.dp, height = 2.dp)
                        .background(accent, GravityShapes.pill)
                )
            }
        }
    }
}
