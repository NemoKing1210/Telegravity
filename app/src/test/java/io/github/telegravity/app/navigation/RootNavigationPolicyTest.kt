package io.github.telegravity.app.navigation

import io.github.telegravity.core.model.AppError
import io.github.telegravity.core.model.AuthState
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The policy protects two account-switch behaviours that cannot be observed on the emulator:
 * switching to an authorized slot must not bounce through the welcome screen, while switching
 * to an empty slot must land on sign-in.
 */
class RootNavigationPolicyTest {

    @Test
    fun anAuthorizedSessionStaysInTheShell() {
        assertFalse(AuthState.Ready.requiresSignIn())
    }

    @Test
    fun transientStatesDoNotMoveTheUser() {
        assertFalse(AuthState.Initializing.requiresSignIn())
        assertFalse(AuthState.LoggingOut.requiresSignIn())
        // A switch closes the old client just before starting the new one.
        assertFalse(AuthState.Closed.requiresSignIn())
    }

    @Test
    fun everySignInPaneRequiresSignIn() {
        assertTrue(AuthState.WaitPhoneNumber.requiresSignIn())
        assertTrue(AuthState.WaitCode().requiresSignIn())
        assertTrue(AuthState.WaitPassword().requiresSignIn())
        assertTrue(AuthState.WaitQrConfirmation(link = "tg://login?token=example").requiresSignIn())
        assertTrue(AuthState.WaitRegistration.requiresSignIn())
    }

    @Test
    fun aFailedSessionRequiresSignIn() {
        assertTrue(AuthState.Failed(AppError.Network("offline")).requiresSignIn())
    }
}
