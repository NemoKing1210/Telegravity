package io.github.telegravity.core.model

sealed interface AuthState {
    data object Initializing : AuthState
    data object WaitPhoneNumber : AuthState

    data class WaitCode(
        val codeLength: Int? = null,
        val isTelegramCode: Boolean = false,
        val timeoutSeconds: Int? = null
    ) : AuthState

    data class WaitPassword(
        val hint: String? = null,
        val hasRecoveryEmail: Boolean = false
    ) : AuthState

    data class WaitQrConfirmation(
        val link: String,
        val expiresAtEpochMs: Long? = null
    ) : AuthState

    data object WaitRegistration : AuthState
    data object Ready : AuthState
    data object LoggingOut : AuthState
    data object Closed : AuthState

    data class Failed(
        val error: AppError
    ) : AuthState
}
