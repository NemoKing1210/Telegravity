package io.github.telegravity.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.res.painterResource
import androidx.tv.material3.Icon
import io.github.telegravity.core.designsystem.R
import io.github.telegravity.core.designsystem.theme.GravityColors
import io.github.telegravity.core.designsystem.theme.GravityDimens
import io.github.telegravity.core.designsystem.theme.GravitySpacing

/** Search field with an independent trailing remote action. */
@Composable
fun GravitySearchBar(
    query: String,
    label: String,
    onQueryChange: (String) -> Unit,
    inputModifier: Modifier = Modifier,
    trailingAction: @Composable () -> Unit = {}
) {
    var focused by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(GravitySpacing.sm)
    ) {
        GravityFocusSurface(
            focused = focused,
            background = GravityColors.SurfaceElevated,
            outline = GravityColors.Divider,
            modifier = Modifier.weight(1f)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = GravityDimens.minFocusableTarget),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    painter = painterResource(R.drawable.gravity_ic_search),
                    contentDescription = null,
                    tint = GravityColors.Accent,
                    modifier = Modifier.padding(start = GravitySpacing.md).size(GravityDimens.iconSize)
                )
                GravityQueryInput(
                    query = query,
                    label = label,
                    placeholder = label,
                    onQueryChange = onQueryChange,
                    modifier = Modifier.weight(1f)
                        .padding(horizontal = GravitySpacing.md, vertical = GravitySpacing.sm)
                        .then(inputModifier)
                        .onFocusChanged { focused = it.isFocused }
                )
            }
        }
        trailingAction()
    }
}
