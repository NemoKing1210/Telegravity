package io.github.telegravity.feature.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.telegravity.core.designsystem.component.GravityTextField
import io.github.telegravity.core.designsystem.theme.GravityColors
import io.github.telegravity.core.designsystem.theme.GravitySpacing
import io.github.telegravity.core.model.AuthState

/**
 * Phone, code, password and registration share one form shell: a header, the fields in reading
 * order, and a single primary action. The first field takes focus without opening the TV IME;
 * OK opens it, so typing never starts on its own.
 */
@Composable
internal fun PhonePane(state: OnboardingUiState, onAction: (OnboardingAction) -> Unit) {
    val fieldFocus = rememberInitialFocus()
    PaneHeader(
        title = stringResource(R.string.onboarding_phone_title),
        onBack = { onAction(OnboardingAction.Back) }
    )
    GravityTextField(
        label = stringResource(R.string.onboarding_phone_label),
        value = state.phone,
        hint = stringResource(R.string.onboarding_phone_hint),
        keyboardType = KeyboardType.Phone,
        focusRequester = fieldFocus,
        onValueChange = { onAction(OnboardingAction.PhoneChanged(it)) }
    )
    OnboardingButton(
        text = stringResource(R.string.onboarding_submit),
        onClick = { onAction(OnboardingAction.SubmitPhone) },
        enabled = !state.busy
    )
}

@Composable
internal fun CodePane(state: OnboardingUiState, onAction: (OnboardingAction) -> Unit) {
    val auth = state.authState as AuthState.WaitCode
    val fieldFocus = rememberInitialFocus()
    Text(
        text = stringResource(R.string.onboarding_code_title),
        modifier = Modifier.semantics { heading() },
        style = MaterialTheme.typography.headlineLarge,
        color = GravityColors.TextPrimary
    )
    Text(
        text = stringResource(R.string.onboarding_code_body, auth.codeLength ?: DEFAULT_CODE_LENGTH),
        style = MaterialTheme.typography.bodyLarge,
        color = GravityColors.TextSecondary
    )
    GravityTextField(
        label = stringResource(R.string.onboarding_code_label),
        value = state.code,
        keyboardType = KeyboardType.Number,
        focusRequester = fieldFocus,
        onValueChange = { onAction(OnboardingAction.CodeChanged(it)) }
    )
    OnboardingButton(
        text = stringResource(R.string.onboarding_submit),
        onClick = { onAction(OnboardingAction.SubmitCode) },
        enabled = !state.busy
    )
}

@Composable
internal fun PasswordPane(state: OnboardingUiState, onAction: (OnboardingAction) -> Unit) {
    val auth = state.authState as AuthState.WaitPassword
    val fieldFocus = rememberInitialFocus()
    Text(
        text = stringResource(R.string.onboarding_password_title),
        modifier = Modifier.semantics { heading() },
        style = MaterialTheme.typography.headlineLarge,
        color = GravityColors.TextPrimary
    )
    Text(
        text = stringResource(R.string.onboarding_password_body),
        style = MaterialTheme.typography.bodyLarge,
        color = GravityColors.TextSecondary
    )
    // The hint is whatever Telegram supplied; never invent one or read it back into the field.
    auth.hint?.takeIf { it.isNotBlank() }?.let { hint ->
        Text(
            text = stringResource(R.string.onboarding_password_hint, hint),
            style = MaterialTheme.typography.bodyMedium,
            color = GravityColors.TextSecondary
        )
    }
    GravityTextField(
        label = stringResource(R.string.onboarding_password_label),
        value = state.password,
        password = true,
        focusRequester = fieldFocus,
        onValueChange = { onAction(OnboardingAction.PasswordChanged(it)) }
    )
    OnboardingButton(
        text = stringResource(R.string.onboarding_submit),
        onClick = { onAction(OnboardingAction.SubmitPassword) },
        enabled = !state.busy
    )
}

@Composable
internal fun RegisterPane(state: OnboardingUiState, onAction: (OnboardingAction) -> Unit) {
    val fieldFocus = rememberInitialFocus()
    Text(
        text = stringResource(R.string.onboarding_register_title),
        modifier = Modifier.semantics { heading() },
        style = MaterialTheme.typography.headlineLarge,
        color = GravityColors.TextPrimary
    )
    GravityTextField(
        label = stringResource(R.string.onboarding_first_name),
        value = state.firstName,
        focusRequester = fieldFocus,
        onValueChange = { onAction(OnboardingAction.FirstNameChanged(it)) }
    )
    GravityTextField(
        label = stringResource(R.string.onboarding_last_name),
        value = state.lastName,
        onValueChange = { onAction(OnboardingAction.LastNameChanged(it)) }
    )
    OnboardingButton(
        text = stringResource(R.string.onboarding_register),
        onClick = { onAction(OnboardingAction.SubmitRegistration) },
        enabled = !state.busy
    )
}

/** Header for the local panes: one Back control that returns to its launcher. */
@Composable
internal fun PaneHeader(title: String, onBack: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(GravitySpacing.md),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OnboardingButton(
            text = stringResource(R.string.onboarding_back),
            onClick = onBack,
            modifier = Modifier.testTag("onboarding_back")
        )
        Text(
            text = title,
            modifier = Modifier.semantics { heading() },
            style = MaterialTheme.typography.headlineLarge,
            color = GravityColors.TextPrimary
        )
    }
}

private const val DEFAULT_CODE_LENGTH = 5
