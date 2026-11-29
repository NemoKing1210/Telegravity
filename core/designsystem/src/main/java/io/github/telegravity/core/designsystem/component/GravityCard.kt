package io.github.telegravity.core.designsystem.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import io.github.telegravity.core.designsystem.theme.GravitySpacing

/**
 * D-pad-first clickable card. `Modifier.clickable` supplies focus and centre-key activation;
 * the focus surface supplies the ring, the lift and a brief pressed fill. Selection is exposed
 * as semantics as well as colour so TalkBack can announce it.
 */
@Composable
fun GravityCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    enabled: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(GravitySpacing.md),
    content: @Composable ColumnScope.() -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    GravityFocusSurface(
        focused = focused && enabled,
        pressed = pressed && enabled,
        selected = selected,
        modifier = modifier
            .onFocusChanged { focused = it.isFocused }
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                onClick = onClick
            )
            .semantics {
                this.selected = selected
                if (!enabled) disabled()
            }
    ) {
        Column(modifier = Modifier.padding(contentPadding), content = content)
    }
}
