package io.github.telegravity.core.designsystem.component

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.telegravity.core.designsystem.theme.GravityColors
import io.github.telegravity.core.designsystem.theme.GravityDimens
import io.github.telegravity.core.designsystem.theme.GravityShapes
import io.github.telegravity.core.designsystem.theme.GravitySpacing
import io.github.telegravity.core.designsystem.theme.isGravityMotionEnabled

/** One D-pad target for the label and thumb, with the current value exposed as switch state. */
@Composable
fun GravitySwitch(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    var focused by remember { mutableStateOf(false) }
    GravityFocusSurface(
        focused = focused,
        pressed = pressed,
        shape = GravityShapes.compact,
        background = if (checked) GravityColors.SelectedSurface else GravityColors.Surface,
        outline = lerp(GravityColors.Divider, GravityColors.Accent, 0.12f),
        modifier = modifier
            .onFocusChanged { focused = it.isFocused }
            .toggleable(
                value = checked,
                interactionSource = interaction,
                indication = null,
                role = Role.Switch,
                onValueChange = onCheckedChange
            )
    ) {
        Row(
            modifier = Modifier.sizeIn(
                minWidth = GravityDimens.minFocusableTarget,
                minHeight = GravityDimens.minFocusableTarget,
                maxWidth = 320.dp
            ).padding(horizontal = 10.dp, vertical = GravitySpacing.xs),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = GravityColors.TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            SwitchTrack(checked)
        }
    }
}

@Composable
private fun SwitchTrack(checked: Boolean) {
    val accent = GravityColors.Accent
    val targetOffset = if (checked) 18.dp else 0.dp
    val thumbOffset = if (isGravityMotionEnabled()) {
        val offset by animateDpAsState(targetOffset, tween(GravityDimens.motionFastMs), label = "gravity-switch-thumb")
        offset
    } else {
        targetOffset
    }
    Box(
        modifier = Modifier.size(width = 40.dp, height = 22.dp)
            .background(if (checked) accent else GravityColors.Background, GravityShapes.pill)
            .border(1.dp, if (checked) accent else GravityColors.TextSecondary, GravityShapes.pill)
    ) {
        Box(
            Modifier.align(Alignment.CenterStart).padding(start = 4.dp).offset(x = thumbOffset).size(14.dp)
                .background(if (checked) GravityColors.Background else GravityColors.TextSecondary, GravityShapes.pill)
        )
    }
}
