package io.github.telegravity.feature.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.telegravity.core.designsystem.R as DsR
import io.github.telegravity.core.designsystem.theme.GravityColors
import io.github.telegravity.core.designsystem.theme.GravitySpacing
import io.github.telegravity.core.model.AppLanguage
import io.github.telegravity.core.model.AuthState
import kotlinx.coroutines.delay

@Composable
internal fun QrPane(
    qr: AuthState.WaitQrConfirmation?,
    requestInProgress: Boolean,
    language: AppLanguage,
    onAction: (OnboardingAction) -> Unit,
    modifier: Modifier = Modifier
) {
    val expiry = qr?.expiresAtEpochMs
    var expired by remember(expiry) { mutableStateOf(expiry != null && expiry <= System.currentTimeMillis()) }
    LaunchedEffect(expiry) {
        if (expiry != null) {
            delay((expiry - System.currentTimeMillis()).coerceAtLeast(0L))
            expired = true
        }
    }
    val link = qr?.link.takeUnless { expired }
    val canSwitchToPhone = qr == null && !requestInProgress
    val panelWidth = onboardingQrSize + GravitySpacing.md
    BoxWithConstraints(modifier.widthIn(max = 880.dp).fillMaxWidth()) {
        if (maxWidth < 560.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(GravitySpacing.sm)) {
                QrHeader(onAction)
                QrTrailing(link, expired, Modifier.align(Alignment.CenterHorizontally).width(panelWidth))
                QrOptions(canSwitchToPhone, language, onAction)
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(GravitySpacing.lg)) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(GravitySpacing.sm)
                ) {
                    QrHeader(onAction)
                    QrOptions(canSwitchToPhone, language, onAction)
                }
                QrTrailing(link, expired, Modifier.width(panelWidth))
            }
        }
    }
}

@Composable
private fun QrHeader(onAction: (OnboardingAction) -> Unit) {
    val firstFocus = rememberInitialFocus()
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(GravitySpacing.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ActionCard(
            iconRes = DsR.drawable.gravity_ic_back,
            label = stringResource(R.string.onboarding_back),
            onClick = { onAction(OnboardingAction.Back) },
            modifier = Modifier.focusRequester(firstFocus).testTag("onboarding_back")
        )
        Text(
            text = stringResource(R.string.onboarding_qr_title),
            modifier = Modifier.weight(1f).testTag("onboarding_qr_title").semantics { heading() },
            style = MaterialTheme.typography.headlineLarge,
            color = GravityColors.TextPrimary
        )
    }
}

@Composable
private fun QrOptions(canSwitchToPhone: Boolean, language: AppLanguage, onAction: (OnboardingAction) -> Unit) {
    Text(
        text = stringResource(R.string.onboarding_qr_body),
        style = MaterialTheme.typography.bodyLarge,
        color = GravityColors.TextSecondary
    )
    Spacer(Modifier.height(GravitySpacing.sm))
    Text(
        text = stringResource(
            if (canSwitchToPhone) R.string.onboarding_qr_alternative else R.string.onboarding_qr_phone_pending
        ),
        style = MaterialTheme.typography.bodyMedium,
        color = GravityColors.TextSecondary
    )
    ActionCard(
        iconRes = DsR.drawable.gravity_ic_phone,
        label = stringResource(R.string.onboarding_sign_in_phone),
        onClick = { onAction(OnboardingAction.OpenPhone) },
        modifier = Modifier.testTag("onboarding_qr_phone"),
        enabled = canSwitchToPhone
    )
    ActionCard(
        iconRes = DsR.drawable.gravity_ic_network,
        label = stringResource(R.string.onboarding_proxy),
        onClick = { onAction(OnboardingAction.OpenProxy) },
        modifier = Modifier.testTag("onboarding_qr_proxy")
    )
    OnboardingLanguageRow(language = language, onAction = onAction)
}

@Composable
private fun QrTrailing(link: String?, expired: Boolean, modifier: Modifier) {
    val (status, tag) = when {
        expired -> R.string.onboarding_qr_expired to "onboarding_qr_expired"
        link == null -> R.string.onboarding_qr_placeholder to "onboarding_qr_loading"
        else -> R.string.onboarding_qr_waiting to "onboarding_qr_waiting"
    }
    Column(
        modifier = modifier.fillMaxWidth().onboardingPanel().padding(GravitySpacing.sm),
        verticalArrangement = Arrangement.spacedBy(GravitySpacing.sm),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.size(onboardingQrSize).testTag("onboarding_qr_frame"),
            contentAlignment = Alignment.Center
        ) {
            if (link != null) {
                QrCodeImage(link = link, modifier = Modifier.size(onboardingQrSize))
            } else {
                Icon(
                    painter = painterResource(DsR.drawable.gravity_ic_qr),
                    contentDescription = null,
                    tint = if (expired) GravityColors.Warning else GravityColors.TextSecondary,
                    modifier = Modifier.size(48.dp)
                )
            }
        }
        Text(
            text = stringResource(status),
            modifier = Modifier.testTag(tag).semantics { liveRegion = LiveRegionMode.Polite },
            style = MaterialTheme.typography.bodyLarge,
            color = if (expired) GravityColors.Warning else GravityColors.TextSecondary,
            textAlign = TextAlign.Center
        )
    }
}

internal val onboardingPaneWidth = 420.dp
internal val onboardingQrSize = 224.dp
