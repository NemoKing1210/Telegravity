package io.github.telegravity.feature.onboarding

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.telegravity.core.designsystem.R as DsR
import io.github.telegravity.core.designsystem.component.GravityCard
import io.github.telegravity.core.designsystem.theme.GravityColors
import io.github.telegravity.core.designsystem.theme.GravityDimens
import io.github.telegravity.core.designsystem.theme.GravityShapes
import io.github.telegravity.core.designsystem.theme.GravitySpacing
import io.github.telegravity.core.designsystem.theme.currentGravityMetrics
import io.github.telegravity.core.model.AppError
import io.github.telegravity.core.model.AuthState

@Composable
fun OnboardingScreen(
    onAuthenticated: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: OnboardingViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.authState) {
        if (state.authState is AuthState.Ready) {
            onAuthenticated()
        }
    }
    OnboardingContent(state = state, onAction = viewModel::onAction, modifier = modifier)
}

@Composable
fun OnboardingContent(state: OnboardingUiState, onAction: (OnboardingAction) -> Unit, modifier: Modifier = Modifier) {
    val metrics = currentGravityMetrics(railVisible = false)
    val surface = onboardingSurface(state.authState, state.pane)
    val scroll = key(surface) { rememberScrollState() }
    val canReturnToWelcome =
        surface == OnboardingSurface.PHONE || surface == OnboardingSurface.PROXY || surface == OnboardingSurface.QR
    BackHandler(enabled = canReturnToWelcome) {
        onAction(OnboardingAction.Back)
    }
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(GravityColors.Background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .verticalScroll(scroll)
            .padding(
                horizontal = metrics.contentHorizontalPadding,
                vertical = metrics.contentVerticalPadding
            ),
        verticalArrangement = Arrangement.spacedBy(GravitySpacing.md)
    ) {
        when (surface) {
            OnboardingSurface.CODE -> CodePane(state, onAction)
            OnboardingSurface.PASSWORD -> PasswordPane(state, onAction)
            OnboardingSurface.REGISTRATION -> RegisterPane(state, onAction)
            OnboardingSurface.PHONE -> PhonePane(state, onAction)
            OnboardingSurface.PROXY -> ProxyPane(state, onAction)
            OnboardingSurface.QR -> QrPane(
                qr = state.authState as? AuthState.WaitQrConfirmation,
                requestInProgress = state.busy,
                language = state.language,
                onAction = onAction,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
            OnboardingSurface.WELCOME -> WelcomePane(state, onAction, Modifier.align(Alignment.CenterHorizontally))
        }
        if (state.busy && surface != OnboardingSurface.QR) {
            Text(
                text = stringResource(R.string.onboarding_loading),
                style = MaterialTheme.typography.bodyLarge,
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

/**
 * Welcome keeps the remote actions in one column and places the privacy summary beside them
 * when there is enough room to read both.
 */
@Composable
private fun WelcomePane(state: OnboardingUiState, onAction: (OnboardingAction) -> Unit, modifier: Modifier) {
    BoxWithConstraints(modifier.widthIn(max = 880.dp).fillMaxWidth()) {
        if (maxWidth < 560.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(GravitySpacing.sm)) {
                WelcomeLeading(state, onAction)
                WelcomePrivacy()
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(GravitySpacing.lg)) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(GravitySpacing.sm)
                ) {
                    WelcomeLeading(state, onAction)
                }
                WelcomePrivacy(Modifier.width(220.dp))
            }
        }
    }
}

@Composable
private fun WelcomePrivacy(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth().testTag("onboarding_privacy_panel")
            .onboardingPanel().padding(GravitySpacing.md),
        verticalArrangement = Arrangement.spacedBy(GravitySpacing.sm)
    ) {
        Icon(
            painter = painterResource(DsR.drawable.gravity_ic_privacy),
            contentDescription = null,
            tint = GravityColors.Accent,
            modifier = Modifier.size(28.dp)
        )
        Text(
            text = stringResource(R.string.onboarding_privacy_title),
            modifier = Modifier.semantics { heading() },
            style = MaterialTheme.typography.titleLarge,
            color = GravityColors.TextPrimary
        )
        Text(
            text = stringResource(R.string.onboarding_privacy_body),
            style = MaterialTheme.typography.bodyLarge,
            color = GravityColors.TextSecondary
        )
    }
}

@Composable
private fun WelcomeLeading(state: OnboardingUiState, onAction: (OnboardingAction) -> Unit) {
    val qrFocus = rememberInitialFocus()
    Text(
        text = stringResource(R.string.onboarding_title),
        modifier = Modifier.testTag("onboarding_title").semantics { heading() },
        style = MaterialTheme.typography.displayMedium,
        color = GravityColors.TextPrimary
    )
    Text(
        text = stringResource(R.string.onboarding_sign_in_body),
        style = MaterialTheme.typography.bodyLarge,
        color = GravityColors.TextSecondary
    )
    Spacer(Modifier.height(GravitySpacing.xs))
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(GravitySpacing.sm)
    ) {
        ActionCard(
            iconRes = DsR.drawable.gravity_ic_qr,
            label = stringResource(R.string.onboarding_sign_in_qr),
            onClick = { onAction(OnboardingAction.OpenQr) },
            enabled = !state.busy,
            primary = true,
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(qrFocus)
                .testTag("onboarding_sign_in_qr")
        )
        ActionCard(
            iconRes = DsR.drawable.gravity_ic_phone,
            label = stringResource(R.string.onboarding_sign_in_phone),
            onClick = { onAction(OnboardingAction.OpenPhone) },
            enabled = !state.busy && state.authState !is AuthState.WaitQrConfirmation,
            modifier = Modifier.fillMaxWidth().testTag("onboarding_sign_in_phone")
        )
        if (state.authState is AuthState.WaitQrConfirmation) {
            Text(
                text = stringResource(R.string.onboarding_qr_phone_pending),
                style = MaterialTheme.typography.bodyMedium,
                color = GravityColors.TextSecondary
            )
        }
        ActionCard(
            iconRes = DsR.drawable.gravity_ic_network,
            label = stringResource(R.string.onboarding_proxy),
            onClick = { onAction(OnboardingAction.OpenProxy) },
            enabled = !state.busy,
            modifier = Modifier.fillMaxWidth().testTag("onboarding_open_proxy")
        )
    }
    OnboardingLanguageRow(language = state.language, onAction = onAction)
    OtherAccounts(state, onAction)
}

@Composable
internal fun Modifier.onboardingPanel(): Modifier = this
    .background(GravityColors.Surface, GravityShapes.navigation)
    .border(1.dp, GravityColors.Divider, GravityShapes.navigation)

/** A labeled welcome action: an icon that stays decorative beside text the remote can read. */
@Composable
internal fun ActionCard(
    @DrawableRes iconRes: Int,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    primary: Boolean = false
) {
    val emphasized = primary && enabled
    GravityCard(
        onClick = { if (enabled) onClick() },
        modifier = modifier,
        enabled = enabled,
        background = if (emphasized) GravityColors.SelectedSurface else GravityColors.Surface,
        outline = if (emphasized) GravityColors.Accent else GravityColors.Divider
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(GravitySpacing.sm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.size(32.dp), contentAlignment = Alignment.Center) {
                if (emphasized) {
                    Box(Modifier.size(32.dp).background(GravityColors.Accent, GravityShapes.filter))
                }
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    tint = when {
                        emphasized -> GravityColors.Background
                        enabled -> GravityColors.Accent
                        else -> GravityColors.TextDisabled
                    },
                    modifier = Modifier.size(GravityDimens.iconSize)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                color = if (enabled) GravityColors.TextPrimary else GravityColors.TextDisabled
            )
        }
    }
}

@Composable
internal fun OnboardingButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    GravityCard(
        onClick = { if (enabled) onClick() },
        modifier = modifier,
        enabled = enabled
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
    GravityCard(onClick = onDismiss, modifier = Modifier.testTag("onboarding_error")) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            color = GravityColors.Error
        )
    }
}

@Composable
private fun errorText(error: AppError): String = when (error) {
    is AppError.NativeUnavailable -> stringResource(R.string.onboarding_error_native)
    is AppError.Configuration -> stringResource(R.string.onboarding_error_configuration)
    is AppError.Authentication -> stringResource(R.string.onboarding_error_auth)
    is AppError.Network -> stringResource(R.string.onboarding_error_network)
    is AppError.RateLimit -> stringResource(R.string.onboarding_error_rate_limit, error.retryAfterSeconds)
    is AppError.InvalidInput -> stringResource(R.string.onboarding_error_invalid)
    is AppError.Unsupported -> stringResource(R.string.onboarding_error_unsupported)
    is AppError.NotFound -> stringResource(R.string.onboarding_error_not_found)
    is AppError.Security -> stringResource(R.string.onboarding_error_security)
    is AppError.Unknown -> stringResource(R.string.onboarding_error_unknown)
}

/** A focus target asked for once on entry, so a remote lands on the pane's first control. */
@Composable
internal fun rememberInitialFocus(): FocusRequester {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    return focus
}

/** The pane a given auth state and local pane resolve to. */
internal enum class OnboardingSurface { CODE, PASSWORD, REGISTRATION, PHONE, PROXY, QR, WELCOME }

/**
 * TDLib owns code, password and registration. During QR confirmation, connection settings
 * remain reachable and the session rejects phone number submission.
 */
internal fun onboardingSurface(authState: AuthState, pane: OnboardingPane): OnboardingSurface = when {
    authState is AuthState.WaitCode -> OnboardingSurface.CODE
    authState is AuthState.WaitPassword -> OnboardingSurface.PASSWORD
    authState is AuthState.WaitRegistration -> OnboardingSurface.REGISTRATION
    authState is AuthState.WaitQrConfirmation && pane == OnboardingPane.PHONE -> OnboardingSurface.QR
    pane == OnboardingPane.PHONE -> OnboardingSurface.PHONE
    pane == OnboardingPane.PROXY -> OnboardingSurface.PROXY
    pane == OnboardingPane.QR -> OnboardingSurface.QR
    else -> OnboardingSurface.WELCOME
}
