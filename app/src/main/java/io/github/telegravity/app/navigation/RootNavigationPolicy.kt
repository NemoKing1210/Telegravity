package io.github.telegravity.app.navigation

import io.github.telegravity.core.model.AuthState

/**
 * Whether the root must leave the shell because only the sign-in flow can move on.
 *
 * `Initializing` and `LoggingOut` are transient, so a switch to an already authorized slot
 * does not flash the welcome screen, and `Closed` is excluded on purpose: a switch closes the
 * old client just before starting the new one, and logout reaches onboarding through the
 * explicit signed-out callback instead.
 */
internal fun AuthState.requiresSignIn(): Boolean = when (this) {
    is AuthState.WaitPhoneNumber,
    is AuthState.WaitCode,
    is AuthState.WaitPassword,
    is AuthState.WaitQrConfirmation,
    is AuthState.WaitRegistration,
    is AuthState.Failed
    -> true
    is AuthState.Initializing,
    is AuthState.Ready,
    is AuthState.LoggingOut,
    is AuthState.Closed
    -> false
}
