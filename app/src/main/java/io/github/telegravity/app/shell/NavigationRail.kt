package io.github.telegravity.app.shell

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.telegravity.app.R
import io.github.telegravity.app.navigation.TelegravityDestination
import io.github.telegravity.core.designsystem.component.GravityFocusSurface
import io.github.telegravity.core.designsystem.theme.GravityColors
import io.github.telegravity.core.designsystem.theme.GravityDimens
import io.github.telegravity.core.designsystem.theme.GravityShapes
import io.github.telegravity.core.designsystem.theme.GravitySpacing

/**
 * Persistent labeled rail. Moving through it only moves focus; OK opens the destination, so a
 * remote can explore the rail without navigating. A tonal container marks the current
 * destination and the focus ring follows the remote. Labels remain visible in both states.
 */
@Composable
fun NavigationRail(
    currentDestination: TelegravityDestination,
    width: Dp,
    onDestinationSelected: (TelegravityDestination) -> Unit,
    modifier: Modifier = Modifier,
    demoMode: Boolean = false,
    selectedFocus: FocusRequester,
    contentFocus: FocusRequester,
    visible: Boolean
) {
    val railLabel = stringResource(R.string.navigation_rail)
    val compact = width == GravityDimens.railWidthCompact
    val surface = GravityColors.Surface
    val shade = Brush.verticalGradient(
        0f to lerp(GravityColors.SurfaceElevated, GravityColors.Accent, 0.05f),
        0.42f to surface,
        1f to lerp(surface, GravityColors.Background, 0.32f)
    )
    val seam = lerp(GravityColors.Divider, GravityColors.Accent, 0.16f)

    BoxWithConstraints(
        modifier = modifier
            .width(width)
            .fillMaxHeight()
            .background(shade)
            .drawWithCache {
                val stroke = 1.dp.toPx()
                val edge = if (layoutDirection == LayoutDirection.Ltr) size.width - stroke / 2 else stroke / 2
                val divider = Brush.verticalGradient(listOf(seam, seam.copy(alpha = 0.32f)))
                onDrawBehind {
                    drawLine(divider, start = Offset(edge, 0f), end = Offset(edge, size.height), strokeWidth = stroke)
                }
            }
            .then(
                if (visible) {
                    Modifier.semantics { paneTitle = railLabel }.testTag("navigation_rail")
                } else {
                    Modifier.clearAndSetSemantics {}
                }
            )
    ) {
        val viewportHeight = maxHeight
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState(), enabled = visible)
                .heightIn(min = viewportHeight)
                .padding(
                    horizontal = if (compact) GravitySpacing.xs else GravitySpacing.sm,
                    vertical = GravitySpacing.sm
                ),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            RailBrand(demoMode)
            TelegravityDestination.railDestinations.forEach { destination ->
                if (destination == TelegravityDestination.Settings) {
                    Spacer(Modifier.weight(1f))
                    Box(
                        modifier = Modifier.fillMaxWidth()
                            .padding(horizontal = GravitySpacing.md, vertical = GravitySpacing.xs)
                            .height(1.dp)
                            .background(GravityColors.Divider)
                    )
                }
                val selected = destination == currentDestination
                RailItem(
                    destination = destination,
                    selected = selected,
                    compact = compact,
                    enabled = visible,
                    onClick = { onDestinationSelected(destination) },
                    modifier = Modifier
                        .then(if (selected) Modifier.focusRequester(selectedFocus) else Modifier)
                        .focusProperties {
                            canFocus = visible
                            end = contentFocus
                        }
                )
                if (destination != TelegravityDestination.Settings) Spacer(Modifier.height(GravitySpacing.xs))
            }
        }
    }
}

@Composable
private fun RailBrand(demoMode: Boolean) {
    val accent = GravityColors.Accent
    Box(
        modifier = Modifier.size(36.dp)
            .background(
                Brush.verticalGradient(
                    listOf(lerp(GravityColors.SurfaceElevated, accent, 0.14f), GravityColors.Surface)
                ),
                GravityShapes.compact
            )
            .border(1.dp, lerp(GravityColors.Divider, accent, 0.25f), GravityShapes.compact),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_launcher_foreground),
            contentDescription = null,
            tint = Color.Unspecified,
            modifier = Modifier.size(28.dp)
        )
    }
    Spacer(Modifier.height(GravitySpacing.xs))
    if (demoMode) {
        Text(
            text = stringResource(R.string.demo_mode_badge),
            style = MaterialTheme.typography.labelMedium,
            color = GravityColors.TextSecondary,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("demo_badge")
        )
        Spacer(Modifier.height(GravitySpacing.xs))
    }
}

@Composable
private fun RailItem(
    destination: TelegravityDestination,
    selected: Boolean,
    compact: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var focused by remember { mutableStateOf(false) }
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val tint = when {
        focused -> GravityColors.TextPrimary
        selected -> GravityColors.Accent
        else -> GravityColors.TextSecondary
    }
    GravityFocusSurface(
        focused = focused,
        pressed = pressed,
        selected = selected,
        shape = GravityShapes.card,
        background = Color.Transparent,
        modifier = modifier
            .fillMaxWidth()
            .onFocusChanged { focused = it.isFocused }
            // The rail only moves focus in this handler; clicking is what navigates.
            .clickable(
                enabled = enabled,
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
        if (selected) {
            Box(
                modifier = Modifier.align(Alignment.CenterStart).padding(start = 1.dp)
                    .width(2.dp).height(19.dp)
                    .background(GravityColors.Accent, GravityShapes.pill)
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = GravityDimens.minFocusableTarget)
                .padding(start = if (compact) GravitySpacing.xs else GravitySpacing.sm, end = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(if (compact) GravitySpacing.xs else 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painter = painterResource(destination.iconRes),
                contentDescription = null,
                tint = if (selected) GravityColors.Accent else tint,
                modifier = Modifier.size(if (compact) 16.dp else 18.dp)
            )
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
