package io.github.telegravity.app.shell

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.telegravity.app.R
import io.github.telegravity.app.navigation.TelegravityDestination
import io.github.telegravity.core.designsystem.theme.GravityColors
import io.github.telegravity.core.designsystem.theme.GravityDimens
import io.github.telegravity.core.designsystem.theme.GravitySpacing

/**
 * Persistent left rail. Every item is focusable with the D-pad, shows a visible focus ring
 * distinct from the selected state, and exposes its label as text for TalkBack.
 */
@Composable
fun NavigationRail(
    currentDestination: TelegravityDestination,
    onDestinationSelected: (TelegravityDestination) -> Unit,
    modifier: Modifier = Modifier,
    demoMode: Boolean = false
) {
    val railLabel = stringResource(R.string.navigation_rail)
    val firstItemFocusRequester = remember { FocusRequester() }

    Column(
        modifier = modifier
            .width(GravityDimens.railWidth)
            .fillMaxHeight()
            .background(GravityColors.Surface)
            .verticalScroll(rememberScrollState())
            .padding(vertical = GravitySpacing.md, horizontal = GravitySpacing.sm)
            .semantics { paneTitle = railLabel },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        TelegravityDestination.railDestinations.forEachIndexed { index, destination ->
            RailItem(
                destination = destination,
                selected = destination == currentDestination,
                onClick = { onDestinationSelected(destination) },
                focusRequester = if (index == 0) firstItemFocusRequester else null
            )
        }
        if (demoMode) {
            Spacer(Modifier.height(GravitySpacing.md))
            Text(
                text = stringResource(R.string.demo_mode_badge),
                style = MaterialTheme.typography.labelMedium,
                color = GravityColors.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("demo_badge")
            )
        }
    }

    LaunchedEffect(Unit) {
        firstItemFocusRequester.requestFocus()
    }
}

@Composable
private fun RailItem(
    destination: TelegravityDestination,
    selected: Boolean,
    onClick: () -> Unit,
    focusRequester: FocusRequester?
) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(12.dp)
    val background = when {
        focused -> GravityColors.SurfaceElevated
        selected -> GravityColors.AccentMuted.copy(alpha = 0.35f)
        else -> Color.Transparent
    }
    val tint = if (selected || focused) GravityColors.TextPrimary else GravityColors.TextSecondary

    val focusModifier = if (focusRequester != null) {
        Modifier.focusRequester(focusRequester)
    } else {
        Modifier
    }

    Column(
        modifier = Modifier
            .then(focusModifier)
            .fillMaxWidth()
            .padding(vertical = 2.dp)
            .clip(shape)
            .background(background)
            .border(
                width = if (focused) GravityDimens.focusBorder else 0.dp,
                color = if (focused) GravityColors.FocusRing else Color.Transparent,
                shape = shape
            )
            .onFocusChanged { focused = it.isFocused }
            .clickable(onClick = onClick)
            .testTag("rail_${destination.route}")
            .padding(vertical = GravitySpacing.xs, horizontal = GravitySpacing.xs),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            painter = painterResource(destination.iconRes),
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(26.dp)
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = stringResource(destination.labelRes),
            style = MaterialTheme.typography.labelMedium,
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}
