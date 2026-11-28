package io.github.telegravity.feature.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.telegravity.core.designsystem.component.GravityCard
import io.github.telegravity.core.designsystem.theme.GravityColors
import io.github.telegravity.core.designsystem.theme.GravitySpacing

/**
 * Switching to a slot without a session makes the welcome screen the only UI, so the other
 * accounts on this device stay one press away instead of forcing a new sign-in.
 */
@Composable
internal fun OtherAccounts(state: OnboardingUiState, onAction: (OnboardingAction) -> Unit) {
    if (state.otherAccounts.isEmpty()) {
        return
    }
    Spacer(Modifier.height(GravitySpacing.sm))
    Text(
        text = stringResource(R.string.onboarding_accounts_title),
        style = MaterialTheme.typography.titleMedium,
        color = GravityColors.TextSecondary
    )
    Text(
        text = stringResource(R.string.onboarding_accounts_hint),
        style = MaterialTheme.typography.bodyMedium,
        color = GravityColors.TextSecondary
    )
    Row(horizontalArrangement = Arrangement.spacedBy(GravitySpacing.md)) {
        state.otherAccounts.forEach { slot ->
            GravityCard(
                onClick = { if (!state.busy) onAction(OnboardingAction.SwitchAccount(slot)) },
                modifier = Modifier.testTag("onboarding_account_${slotNumber(slot)}")
            ) {
                Text(
                    text = stringResource(R.string.onboarding_accounts_slot, slotNumber(slot)),
                    style = MaterialTheme.typography.titleMedium,
                    color = if (state.busy) GravityColors.TextSecondary else GravityColors.TextPrimary
                )
            }
        }
    }
}

/** Slots are persisted as `account-N`, so the trailing number is the label users see. */
private fun slotNumber(slotId: String): String = slotId.substringAfterLast('-')
