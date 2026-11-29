package io.github.telegravity.feature.onboarding

import io.github.telegravity.core.model.AppError
import io.github.telegravity.core.model.AuthState
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The auth state owns the screen whenever TDLib is waiting for the user; local panes only pick
 * the surface below it. A QR wait in particular must never hide the phone and proxy escape
 * routes behind an action that submits nothing.
 */
class OnboardingSurfaceTest {

    @Test
    fun aTdlibStepWinsOverAnyLocalPane() {
        assertEquals(OnboardingSurface.CODE, onboardingSurface(AuthState.WaitCode(), OnboardingPane.QR))
        assertEquals(OnboardingSurface.PASSWORD, onboardingSurface(AuthState.WaitPassword(), OnboardingPane.PHONE))
        assertEquals(
            OnboardingSurface.REGISTRATION,
            onboardingSurface(AuthState.WaitRegistration, OnboardingPane.PROXY)
        )
    }

    @Test
    fun aQrWaitDoesNotTrapTheUserInTheQrPane() {
        val waiting = AuthState.WaitQrConfirmation(link = "tg://login?token=redacted")

        assertEquals(OnboardingSurface.QR, onboardingSurface(waiting, OnboardingPane.QR))
        assertEquals(OnboardingSurface.PHONE, onboardingSurface(waiting, OnboardingPane.PHONE))
        assertEquals(OnboardingSurface.PROXY, onboardingSurface(waiting, OnboardingPane.PROXY))
    }

    @Test
    fun theWelcomePaneIsTheFallbackWhenNothingElseClaimsTheScreen() {
        assertEquals(OnboardingSurface.WELCOME, onboardingSurface(AuthState.WaitPhoneNumber, OnboardingPane.WELCOME))
        assertEquals(OnboardingSurface.WELCOME, onboardingSurface(AuthState.Initializing, OnboardingPane.WELCOME))
        assertEquals(
            OnboardingSurface.WELCOME,
            onboardingSurface(AuthState.Failed(error = AppError.Unknown(message = "test")), OnboardingPane.WELCOME)
        )
    }

    @Test
    fun localPanelsAreReachableBeforeAnyCodeIsRequested() {
        assertEquals(
            OnboardingSurface.PROXY,
            onboardingSurface(AuthState.WaitPhoneNumber, OnboardingPane.PROXY)
        )
    }
}
