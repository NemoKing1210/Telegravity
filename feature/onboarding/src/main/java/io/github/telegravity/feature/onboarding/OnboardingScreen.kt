package io.github.telegravity.feature.onboarding

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.telegravity.core.designsystem.component.GravityCard
import io.github.telegravity.core.designsystem.component.GravityFocusSurface
import io.github.telegravity.core.designsystem.component.GravityTextField
import io.github.telegravity.core.designsystem.theme.GravityColors
import io.github.telegravity.core.designsystem.theme.GravityDimens
import io.github.telegravity.core.designsystem.theme.GravitySpacing
import io.github.telegravity.core.model.ProxyMode

@Composable
fun OnboardingScreen(
    onAuthenticated: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: OnboardingViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.authState) {
        if (state.authState is io.github.telegravity.core.model.AuthState.Ready) {
            onAuthenticated()
        }
    }
    OnboardingContent(state = state, onAction = viewModel::onAction, modifier = modifier)
}

@Composable
fun OnboardingContent(state: OnboardingUiState, onAction: (OnboardingAction) -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = GravityDimens.contentHorizontalPadding, vertical = GravitySpacing.xl),
        verticalArrangement = Arrangement.spacedBy(GravitySpacing.md)
    ) {
        when (val auth = state.authState) {
            is io.github.telegravity.core.model.AuthState.WaitCode -> CodePane(state, onAction)
            is io.github.telegravity.core.model.AuthState.WaitPassword -> PasswordPane(state, onAction)
            is io.github.telegravity.core.model.AuthState.WaitRegistration -> RegisterPane(state, onAction)
            is io.github.telegravity.core.model.AuthState.WaitQrConfirmation -> QrPane(link = auth.link)
            else -> when (state.pane) {
                OnboardingPane.WELCOME -> WelcomePane(state, onAction)
                OnboardingPane.PHONE -> PhonePane(state, onAction)
                OnboardingPane.QR -> QrPane(link = null)
                OnboardingPane.PROXY -> ProxyPane(state, onAction)
            }
        }
        if (state.busy) {
            Text(
                text = stringResource(R.string.onboarding_loading),
                style = MaterialTheme.typography.bodyMedium,
                color = GravityColors.TextSecondary
            )
        }
        state.error?.let { error ->
            ErrorBanner(
                message = errorText(error),
                onDismiss = { onAction(OnboardingAction.DismissError) }
            )
        }
    }
}

@Composable
private fun WelcomePane(state: OnboardingUiState, onAction: (OnboardingAction) -> Unit) {
    Text(
        text = stringResource(R.string.onboarding_title),
        style = MaterialTheme.typography.displayLarge,
        color = GravityColors.TextPrimary
    )
    Text(
        text = stringResource(R.string.onboarding_privacy_title),
        style = MaterialTheme.typography.titleLarge,
        color = GravityColors.TextPrimary
    )
    Text(
        text = stringResource(R.string.onboarding_privacy_body),
        style = MaterialTheme.typography.bodyLarge,
        color = GravityColors.TextSecondary
    )
    Spacer(Modifier.height(GravitySpacing.sm))
    Text(
        text = stringResource(R.string.onboarding_sign_in_body),
        style = MaterialTheme.typography.bodyLarge,
        color = GravityColors.TextSecondary
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(GravitySpacing.md)
    ) {
        OnboardingButton(
            text = stringResource(R.string.onboarding_sign_in_qr),
            onClick = { onAction(OnboardingAction.OpenQr) },
            enabled = !state.busy
        )
        OnboardingButton(
            text = stringResource(R.string.onboarding_sign_in_phone),
            onClick = { onAction(OnboardingAction.OpenPhone) },
            enabled = !state.busy
        )
        OnboardingButton(
            text = stringResource(R.string.onboarding_proxy),
            onClick = { onAction(OnboardingAction.OpenProxy) },
            enabled = !state.busy
        )
    }
    Spacer(Modifier.height(GravitySpacing.sm))
    OnboardingLanguageRow(language = state.language, onAction = onAction)
    OtherAccounts(state, onAction)
}

@Composable
private fun PhonePane(state: OnboardingUiState, onAction: (OnboardingAction) -> Unit) {
    PaneHeader(
        title = stringResource(R.string.onboarding_phone_title),
        onBack = { onAction(OnboardingAction.Back) }
    )
    GravityTextField(
        label = stringResource(R.string.onboarding_phone_label),
        value = state.phone,
        hint = stringResource(R.string.onboarding_phone_hint),
        keyboardType = KeyboardType.Phone,
        onValueChange = { onAction(OnboardingAction.PhoneChanged(it)) }
    )
    OnboardingButton(
        text = stringResource(R.string.onboarding_submit),
        onClick = { onAction(OnboardingAction.SubmitPhone) },
        enabled = !state.busy
    )
}

@Composable
private fun CodePane(state: OnboardingUiState, onAction: (OnboardingAction) -> Unit) {
    val auth = state.authState as io.github.telegravity.core.model.AuthState.WaitCode
    Text(
        text = stringResource(R.string.onboarding_code_title),
        style = MaterialTheme.typography.displayMedium,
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
        onValueChange = { onAction(OnboardingAction.CodeChanged(it)) }
    )
    OnboardingButton(
        text = stringResource(R.string.onboarding_submit),
        onClick = { onAction(OnboardingAction.SubmitCode) },
        enabled = !state.busy
    )
}

@Composable
private fun PasswordPane(state: OnboardingUiState, onAction: (OnboardingAction) -> Unit) {
    val auth = state.authState as io.github.telegravity.core.model.AuthState.WaitPassword
    Text(
        text = stringResource(R.string.onboarding_password_title),
        style = MaterialTheme.typography.displayMedium,
        color = GravityColors.TextPrimary
    )
    Text(
        text = stringResource(R.string.onboarding_password_body),
        style = MaterialTheme.typography.bodyLarge,
        color = GravityColors.TextSecondary
    )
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
        onValueChange = { onAction(OnboardingAction.PasswordChanged(it)) }
    )
    OnboardingButton(
        text = stringResource(R.string.onboarding_submit),
        onClick = { onAction(OnboardingAction.SubmitPassword) },
        enabled = !state.busy
    )
}

@Composable
private fun RegisterPane(state: OnboardingUiState, onAction: (OnboardingAction) -> Unit) {
    Text(
        text = stringResource(R.string.onboarding_register_title),
        style = MaterialTheme.typography.displayMedium,
        color = GravityColors.TextPrimary
    )
    GravityTextField(
        label = stringResource(R.string.onboarding_first_name),
        value = state.firstName,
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

@Composable
private fun QrPane(link: String?) {
    Text(
        text = stringResource(R.string.onboarding_qr_title),
        style = MaterialTheme.typography.displayMedium,
        color = GravityColors.TextPrimary
    )
    Text(
        text = stringResource(R.string.onboarding_qr_body),
        style = MaterialTheme.typography.bodyLarge,
        color = GravityColors.TextSecondary
    )
    if (link == null) {
        Text(
            text = stringResource(R.string.onboarding_loading),
            style = MaterialTheme.typography.bodyLarge,
            color = GravityColors.TextSecondary
        )
    } else {
        QrCodeImage(link = link, modifier = Modifier.size(320.dp))
        Text(
            text = stringResource(R.string.onboarding_qr_waiting),
            style = MaterialTheme.typography.bodyMedium,
            color = GravityColors.TextSecondary
        )
    }
}

@Composable
private fun ProxyPane(state: OnboardingUiState, onAction: (OnboardingAction) -> Unit) {
    PaneHeader(
        title = stringResource(R.string.onboarding_proxy_title),
        onBack = { onAction(OnboardingAction.Back) }
    )
    Row(horizontalArrangement = Arrangement.spacedBy(GravitySpacing.md)) {
        ProxyMode.entries.forEach { mode ->
            ProxyModeCard(
                mode = mode,
                selected = state.proxy.mode == mode,
                onClick = {
                    onAction(OnboardingAction.EditProxy(state.proxy.copy(mode = mode)))
                }
            )
        }
    }
    ProxyFields(state, onAction)
    Row(horizontalArrangement = Arrangement.spacedBy(GravitySpacing.md)) {
        OnboardingButton(
            text = stringResource(R.string.onboarding_proxy_save),
            onClick = { onAction(OnboardingAction.SaveProxy) },
            enabled = !state.busy
        )
        OnboardingButton(
            text = stringResource(R.string.onboarding_proxy_test),
            onClick = { onAction(OnboardingAction.TestProxy) },
            enabled = !state.busy && state.proxy.mode != ProxyMode.DIRECT
        )
    }
    ProxyStatus(state)
}

@Composable
private fun ProxyFields(state: OnboardingUiState, onAction: (OnboardingAction) -> Unit) {
    if (state.proxy.mode == ProxyMode.DIRECT) {
        return
    }
    GravityTextField(
        label = stringResource(R.string.onboarding_proxy_host),
        value = state.proxy.host,
        onValueChange = { onAction(OnboardingAction.EditProxy(state.proxy.copy(host = it))) }
    )
    GravityTextField(
        label = stringResource(R.string.onboarding_proxy_port),
        value = state.proxy.port,
        keyboardType = KeyboardType.Number,
        onValueChange = { onAction(OnboardingAction.EditProxy(state.proxy.copy(port = it))) }
    )
    if (state.proxy.mode == ProxyMode.SOCKS5) {
        GravityTextField(
            label = stringResource(R.string.onboarding_proxy_username),
            value = state.proxy.username,
            onValueChange = { onAction(OnboardingAction.EditProxy(state.proxy.copy(username = it))) }
        )
        GravityTextField(
            label = stringResource(R.string.onboarding_proxy_password),
            value = state.proxy.password,
            password = true,
            onValueChange = { onAction(OnboardingAction.EditProxy(state.proxy.copy(password = it))) }
        )
    } else {
        GravityTextField(
            label = stringResource(R.string.onboarding_proxy_secret),
            value = state.proxy.secret,
            password = true,
            onValueChange = { onAction(OnboardingAction.EditProxy(state.proxy.copy(secret = it))) }
        )
    }
}

@Composable
private fun ProxyStatus(state: OnboardingUiState) {
    state.proxyIssue?.let { issue ->
        Text(
            text = proxyIssueText(issue),
            style = MaterialTheme.typography.bodyMedium,
            color = GravityColors.Error
        )
    }
    if (state.proxySaved) {
        Text(
            text = stringResource(R.string.onboarding_proxy_saved),
            style = MaterialTheme.typography.bodyMedium,
            color = GravityColors.Accent
        )
    }
    state.proxyLatencyMs?.let { latency ->
        Text(
            text = stringResource(R.string.onboarding_proxy_latency, latency),
            style = MaterialTheme.typography.bodyMedium,
            color = GravityColors.Accent
        )
    }
}

@Composable
private fun PaneHeader(title: String, onBack: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(GravitySpacing.md),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OnboardingButton(text = stringResource(R.string.onboarding_back), onClick = onBack)
        Text(
            text = title,
            style = MaterialTheme.typography.displayMedium,
            color = GravityColors.TextPrimary
        )
    }
}

@Composable
private fun ProxyModeCard(mode: ProxyMode, selected: Boolean, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    GravityFocusSurface(
        focused = focused,
        background = if (selected) GravityColors.AccentMuted else GravityColors.Surface,
        modifier = Modifier
            .onFocusChanged { focused = it.isFocused }
            .clickable(onClick = onClick)
    ) {
        Text(
            text = stringResource(
                when (mode) {
                    ProxyMode.DIRECT -> R.string.onboarding_proxy_direct
                    ProxyMode.SOCKS5 -> R.string.onboarding_proxy_socks5
                    ProxyMode.MTPROTO -> R.string.onboarding_proxy_mtproto
                }
            ),
            style = MaterialTheme.typography.titleMedium,
            color = GravityColors.TextPrimary,
            modifier = Modifier.padding(GravitySpacing.md)
        )
    }
}

@Composable
private fun OnboardingButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    GravityCard(
        onClick = { if (enabled) onClick() },
        modifier = modifier
    ) {
        Box(modifier = Modifier.padding(vertical = GravitySpacing.sm, horizontal = GravitySpacing.xs)) {
            Text(
                text = text,
                style = MaterialTheme.typography.titleMedium,
                color = if (enabled) GravityColors.TextPrimary else GravityColors.TextSecondary
            )
        }
    }
}

@Composable
private fun ErrorBanner(message: String, onDismiss: () -> Unit) {
    GravityCard(onClick = onDismiss) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = GravityColors.Error
        )
    }
}

@Composable
private fun errorText(error: io.github.telegravity.core.model.AppError): String = when (error) {
    is io.github.telegravity.core.model.AppError.NativeUnavailable ->
        stringResource(R.string.onboarding_error_native)
    is io.github.telegravity.core.model.AppError.Configuration ->
        stringResource(R.string.onboarding_error_configuration)
    is io.github.telegravity.core.model.AppError.Authentication ->
        stringResource(R.string.onboarding_error_auth)
    is io.github.telegravity.core.model.AppError.Network ->
        stringResource(R.string.onboarding_error_network)
    is io.github.telegravity.core.model.AppError.RateLimit ->
        stringResource(R.string.onboarding_error_rate_limit, error.retryAfterSeconds)
    is io.github.telegravity.core.model.AppError.InvalidInput ->
        stringResource(R.string.onboarding_error_invalid)
    is io.github.telegravity.core.model.AppError.Unsupported ->
        stringResource(R.string.onboarding_error_unsupported)
    is io.github.telegravity.core.model.AppError.NotFound ->
        stringResource(R.string.onboarding_error_not_found)
    is io.github.telegravity.core.model.AppError.Security ->
        stringResource(R.string.onboarding_error_security)
    is io.github.telegravity.core.model.AppError.Unknown ->
        stringResource(R.string.onboarding_error_unknown)
}

@Composable
private fun proxyIssueText(issue: io.github.telegravity.core.model.ProxyValidation.Invalid.Reason): String =
    when (issue) {
        io.github.telegravity.core.model.ProxyValidation.Invalid.Reason.EMPTY_HOST,
        io.github.telegravity.core.model.ProxyValidation.Invalid.Reason.INVALID_HOST
        -> stringResource(R.string.onboarding_proxy_invalid_host)
        io.github.telegravity.core.model.ProxyValidation.Invalid.Reason.INVALID_PORT ->
            stringResource(R.string.onboarding_proxy_invalid_port)
        io.github.telegravity.core.model.ProxyValidation.Invalid.Reason.EMPTY_SECRET ->
            stringResource(R.string.onboarding_proxy_empty_secret)
        io.github.telegravity.core.model.ProxyValidation.Invalid.Reason.INVALID_SECRET ->
            stringResource(R.string.onboarding_proxy_invalid_secret)
        io.github.telegravity.core.model.ProxyValidation.Invalid.Reason.INCOMPLETE_CREDENTIALS ->
            stringResource(R.string.onboarding_proxy_incomplete_credentials)
    }

private const val DEFAULT_CODE_LENGTH = 5
