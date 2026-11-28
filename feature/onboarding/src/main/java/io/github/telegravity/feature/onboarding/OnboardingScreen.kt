package io.github.telegravity.feature.onboarding

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.telegravity.core.designsystem.theme.GravityColors
import io.github.telegravity.core.designsystem.theme.GravityDimens
import io.github.telegravity.core.designsystem.theme.GravitySpacing

/**
 * Phase 0 onboarding shell: privacy summary, language and the sign-in entry point. The
 * interactive authentication flow is implemented in Phase 1.
 */
@Composable
fun OnboardingScreen(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(
                horizontal = GravityDimens.contentHorizontalPadding,
                vertical = GravitySpacing.xl
            )
    ) {
        Text(
            text = stringResource(R.string.onboarding_title),
            style = MaterialTheme.typography.displayLarge,
            color = GravityColors.TextPrimary
        )
        Spacer(Modifier.height(GravitySpacing.lg))
        Text(
            text = stringResource(R.string.onboarding_privacy_title),
            style = MaterialTheme.typography.titleLarge,
            color = GravityColors.TextPrimary
        )
        Spacer(Modifier.height(GravitySpacing.xs))
        Text(
            text = stringResource(R.string.onboarding_privacy_body),
            style = MaterialTheme.typography.bodyLarge,
            color = GravityColors.TextSecondary
        )
        Spacer(Modifier.height(GravitySpacing.md))
        Text(
            text = stringResource(R.string.onboarding_sign_in_body),
            style = MaterialTheme.typography.bodyLarge,
            color = GravityColors.TextSecondary
        )
    }
}
