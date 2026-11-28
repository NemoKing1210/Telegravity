package io.github.telegravity.core.designsystem.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import io.github.telegravity.core.designsystem.theme.GravityColors
import io.github.telegravity.core.designsystem.theme.GravitySpacing

/**
 * D-pad-first clickable card. `Modifier.clickable` gives proper focus semantics and centre
 * key activation, while the focus surface supplies the ring.
 */
@Composable
fun GravityCard(onClick: () -> Unit, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    var focused by remember { mutableStateOf(false) }
    GravityFocusSurface(
        focused = focused,
        background = if (focused) GravityColors.SurfaceElevated else GravityColors.Surface,
        modifier = modifier
            .onFocusChanged { focused = it.isFocused }
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(GravitySpacing.md)) {
            content()
        }
    }
}
