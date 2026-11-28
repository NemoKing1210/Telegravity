package io.github.telegravity.feature.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.telegravity.core.designsystem.component.GravityCard
import io.github.telegravity.core.designsystem.theme.GravityColors
import io.github.telegravity.core.designsystem.theme.GravitySpacing
import io.github.telegravity.core.model.AppLanguage

/**
 * Language choice offered before sign-in so the privacy summary reads in the user's own
 * language. Language names stay in their own language and are never translated.
 */
@Composable
internal fun OnboardingLanguageRow(language: AppLanguage, onAction: (OnboardingAction) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(GravitySpacing.sm)) {
        LanguageChoice(
            label = stringResource(R.string.onboarding_language_system),
            selected = language == AppLanguage.SYSTEM,
            tag = "onboarding_language_system",
            onClick = { onAction(OnboardingAction.SetLanguage(AppLanguage.SYSTEM)) }
        )
        LanguageChoice(
            label = stringResource(R.string.onboarding_language_english),
            selected = language == AppLanguage.ENGLISH,
            tag = "onboarding_language_english",
            onClick = { onAction(OnboardingAction.SetLanguage(AppLanguage.ENGLISH)) }
        )
        LanguageChoice(
            label = stringResource(R.string.onboarding_language_russian),
            selected = language == AppLanguage.RUSSIAN,
            tag = "onboarding_language_russian",
            onClick = { onAction(OnboardingAction.SetLanguage(AppLanguage.RUSSIAN)) }
        )
    }
}

@Composable
private fun LanguageChoice(label: String, selected: Boolean, tag: String, onClick: () -> Unit) {
    GravityCard(
        onClick = onClick,
        // Colour alone must not carry the selection for TalkBack, so publish it as state.
        modifier = Modifier.testTag(tag).semantics { this.selected = selected }
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) GravityColors.Accent else GravityColors.TextSecondary
        )
    }
}
