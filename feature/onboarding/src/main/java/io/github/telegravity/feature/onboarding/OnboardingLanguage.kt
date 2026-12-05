package io.github.telegravity.feature.onboarding

import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.telegravity.core.designsystem.component.GravitySelect
import io.github.telegravity.core.designsystem.component.GravitySelectOption
import io.github.telegravity.core.model.AppLanguage

@Composable
internal fun OnboardingLanguageRow(language: AppLanguage, onAction: (OnboardingAction) -> Unit) {
    GravitySelect(
        label = stringResource(R.string.onboarding_language_title),
        selectedValue = language,
        options = listOf(
            GravitySelectOption(
                AppLanguage.SYSTEM,
                stringResource(R.string.onboarding_language_system),
                "onboarding_language_system"
            ),
            GravitySelectOption(
                AppLanguage.ENGLISH,
                stringResource(R.string.onboarding_language_english),
                "onboarding_language_english"
            ),
            GravitySelectOption(
                AppLanguage.RUSSIAN,
                stringResource(R.string.onboarding_language_russian),
                "onboarding_language_russian"
            )
        ),
        onSelect = { onAction(OnboardingAction.SetLanguage(it)) },
        modifier = Modifier.widthIn(max = 380.dp).testTag("onboarding_language_select")
    )
}
