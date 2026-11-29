package io.github.telegravity.app.shell

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.telegravity.app.R
import io.github.telegravity.app.navigation.TelegravityDestination
import io.github.telegravity.core.designsystem.component.GravityFocusSurface
import io.github.telegravity.core.designsystem.theme.GravityColors
import io.github.telegravity.core.designsystem.theme.GravityDimens
import io.github.telegravity.core.designsystem.theme.GravitySpacing
import io.github.telegravity.core.designsystem.theme.currentGravityMetrics

/**
 * Persistent labeled rail. Moving through it only moves focus; OK opens the destination, so a
 * remote can explore the rail without navigating. The selected destination keeps an accent
 * marker while focus is elsewhere, and a conspicuous ring marks focus on both selected and
 * unselected items. Labels sit at the leading edge and are exposed to TalkBack as text.
 */
@Composable
fun NavigationRail(
    currentDestination: TelegravityDestination,
    onDestinationSelected: (TelegravityDestination) -> Unit,
    modifier: Modifier = Modifier,
    demoMode: Boolean = false,
    selectedFocus: FocusRequester,
    contentFocus: FocusRequester
) {
    val railLabel = stringResource(R.string.navigation_rail)
    val metrics = currentGravityMetrics(railVisible = true)

    Column(
        modifier = modifier
            .width(metrics.railWidth)
            .fillMaxHeight()
            .background(GravityColors.Surface)
            .verticalScroll(rememberScrollState())
            .padding(vertical = GravitySpacing.md, horizontal = GravitySpacing.sm)
            .semantics { paneTitle = railLabel }
    ) {
        TelegravityDestination.railDestinations.forEach { destination ->
            RailItem(
                destination = destination,
                selected = destination == currentDestination,
                onClick = { onDestinationSelected(destination) },
                modifier = Modifier
                    .then(if (destination == currentDestination) Modifier.focusRequester(selectedFocus) else Modifier)
                    .focusProperties { end = contentFocus }
            )
            Spacer(Modifier.height(2.dp))
        }
        if (demoMode) {
            Spacer(Modifier.height(GravitySpacing.md))
            Text(
                text = stringResource(R.string.demo_mode_badge),
                style = MaterialTheme.typography.labelMedium,
                color = GravityColors.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("demo_badge")
            )
        }
    }
}

@Composable
private fun RailItem(
    destination: TelegravityDestination,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var focused by remember { mutableStateOf(false) }
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val tint = when {
        selected || focused -> GravityColors.TextPrimary
        else -> GravityColors.TextSecondary
    }
    GravityFocusSurface(
        focused = focused,
        pressed = pressed,
        selected = selected,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .onFocusChanged { focused = it.isFocused }
            // The rail only moves focus in this handler; clicking is what navigates.
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            )
            .semantics {
                this.selected = selected
                role = Role.Tab
            }
            .testTag("rail_${destination.route}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = GravityDimens.minFocusableTarget)
                .padding(end = GravitySpacing.sm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(24.dp)
                    .background(
                        if (selected) GravityColors.Accent else Color.Transparent,
                        RoundedCornerShape(2.dp)
                    )
            )
            Spacer(Modifier.width(GravitySpacing.sm))
            Icon(
                painter = painterResource(destination.iconRes),
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(GravityDimens.iconSize)
            )
            Spacer(Modifier.width(GravityDimens.iconLabelSpacing))
            Text(
                text = stringResource(destination.labelRes),
                style = MaterialTheme.typography.labelLarge,
                color = tint,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
