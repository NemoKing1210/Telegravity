package io.github.telegravity.feature.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.telegravity.core.designsystem.R as DsR
import io.github.telegravity.core.designsystem.theme.GravityColors
import io.github.telegravity.core.designsystem.theme.GravityDimens
import io.github.telegravity.core.designsystem.theme.GravityMetrics
import io.github.telegravity.core.designsystem.theme.GravitySpacing
import io.github.telegravity.core.designsystem.theme.GravityWindowSize

/**
 * Passive instructions on the welcome screen. The sign-in actions are in the leading pane.
 */
@Composable
internal fun QrInstructions() {
    Column(
        modifier = Modifier.fillMaxWidth()
            .background(GravityColors.Surface, RoundedCornerShape(GravityDimens.cardCorner))
            .padding(GravitySpacing.md),
        verticalArrangement = Arrangement.spacedBy(GravitySpacing.sm)
    ) {
        Text(
            text = stringResource(R.string.onboarding_qr_title),
            style = MaterialTheme.typography.headlineLarge,
            color = GravityColors.TextPrimary
        )
        Text(
            text = stringResource(R.string.onboarding_qr_body),
            style = MaterialTheme.typography.bodyLarge,
            color = GravityColors.TextSecondary
        )
    }
}

@Composable
internal fun QrPane(
    link: String?,
    requestInProgress: Boolean,
    onAction: (OnboardingAction) -> Unit,
    metrics: GravityMetrics
) {
    val canSwitchToPhone = link == null && !requestInProgress
    if (metrics.windowSize == GravityWindowSize.COMPACT) {
        Column(verticalArrangement = Arrangement.spacedBy(GravitySpacing.md)) {
            QrLeading(canSwitchToPhone, onAction)
            QrTrailing(link = link)
        }
        return
    }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(GravitySpacing.xl)) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(GravitySpacing.md)
        ) {
            QrLeading(canSwitchToPhone, onAction)
        }
        Column(
            modifier = Modifier.width(onboardingPaneWidth),
            verticalArrangement = Arrangement.spacedBy(GravitySpacing.md)
        ) {
            QrTrailing(link = link)
        }
    }
}

@Composable
private fun QrLeading(canSwitchToPhone: Boolean, onAction: (OnboardingAction) -> Unit) {
    val firstFocus = rememberInitialFocus()
    Text(
        text = stringResource(R.string.onboarding_qr_title),
        modifier = Modifier.testTag("onboarding_qr_title"),
        style = MaterialTheme.typography.displayMedium,
        color = GravityColors.TextPrimary
    )
    Text(
        text = stringResource(R.string.onboarding_qr_body),
        style = MaterialTheme.typography.bodyLarge,
        color = GravityColors.TextSecondary
    )
    ActionCard(
        iconRes = DsR.drawable.gravity_ic_back,
        label = stringResource(R.string.onboarding_back),
        onClick = { onAction(OnboardingAction.Back) },
        modifier = Modifier.focusRequester(firstFocus).testTag("onboarding_back")
    )
    Spacer(Modifier.height(GravitySpacing.sm))
    if (canSwitchToPhone) {
        Text(
            text = stringResource(R.string.onboarding_qr_alternative),
            style = MaterialTheme.typography.bodyMedium,
            color = GravityColors.TextSecondary
        )
        ActionCard(
            iconRes = DsR.drawable.gravity_ic_phone,
            label = stringResource(R.string.onboarding_sign_in_phone),
            onClick = { onAction(OnboardingAction.OpenPhone) },
            modifier = Modifier.testTag("onboarding_qr_phone")
        )
    }
    ActionCard(
        iconRes = DsR.drawable.gravity_ic_network,
        label = stringResource(R.string.onboarding_proxy),
        onClick = { onAction(OnboardingAction.OpenProxy) },
        modifier = Modifier.testTag("onboarding_qr_proxy")
    )
}

@Composable
private fun QrTrailing(link: String?) {
    if (link == null) {
        Text(
            text = stringResource(R.string.onboarding_loading),
            modifier = Modifier.testTag("onboarding_qr_loading"),
            style = MaterialTheme.typography.bodyLarge,
            color = GravityColors.TextSecondary
        )
        Text(
            text = stringResource(R.string.onboarding_qr_placeholder),
            style = MaterialTheme.typography.bodyMedium,
            color = GravityColors.TextSecondary
        )
        return
    }
    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        QrCodeImage(link = link, modifier = Modifier.size(onboardingQrSize))
    }
    Text(
        text = stringResource(R.string.onboarding_qr_waiting),
        modifier = Modifier.testTag("onboarding_qr_waiting"),
        style = MaterialTheme.typography.bodyLarge,
        color = GravityColors.TextSecondary
    )
}

internal val onboardingPaneWidth = 420.dp
internal val onboardingQrSize = 320.dp
