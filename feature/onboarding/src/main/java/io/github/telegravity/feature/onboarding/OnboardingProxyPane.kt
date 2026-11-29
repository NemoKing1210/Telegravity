package io.github.telegravity.feature.onboarding

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.telegravity.core.designsystem.component.GravityFocusSurface
import io.github.telegravity.core.designsystem.component.GravityTextField
import io.github.telegravity.core.designsystem.theme.GravityColors
import io.github.telegravity.core.designsystem.theme.GravitySpacing
import io.github.telegravity.core.model.ProxyMode
import io.github.telegravity.core.model.ProxyValidation

/** Pre-login proxy setup: the same control layout and copy as the authenticated Proxy page. */
@Composable
internal fun ProxyPane(state: OnboardingUiState, onAction: (OnboardingAction) -> Unit) {
    PaneHeader(
        title = stringResource(R.string.onboarding_proxy_title),
        onBack = { onAction(OnboardingAction.Back) }
    )
    Row(horizontalArrangement = Arrangement.spacedBy(GravitySpacing.md)) {
        ProxyMode.entries.forEach { mode ->
            ProxyModeCard(
                mode = mode,
                selected = state.proxy.mode == mode,
                onClick = { onAction(OnboardingAction.EditProxy(state.proxy.copy(mode = mode))) }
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
private fun proxyIssueText(issue: ProxyValidation.Invalid.Reason): String = when (issue) {
    ProxyValidation.Invalid.Reason.EMPTY_HOST,
    ProxyValidation.Invalid.Reason.INVALID_HOST
    -> stringResource(R.string.onboarding_proxy_invalid_host)
    ProxyValidation.Invalid.Reason.INVALID_PORT ->
        stringResource(R.string.onboarding_proxy_invalid_port)
    ProxyValidation.Invalid.Reason.EMPTY_SECRET ->
        stringResource(R.string.onboarding_proxy_empty_secret)
    ProxyValidation.Invalid.Reason.INVALID_SECRET ->
        stringResource(R.string.onboarding_proxy_invalid_secret)
    ProxyValidation.Invalid.Reason.INCOMPLETE_CREDENTIALS ->
        stringResource(R.string.onboarding_proxy_incomplete_credentials)
}
