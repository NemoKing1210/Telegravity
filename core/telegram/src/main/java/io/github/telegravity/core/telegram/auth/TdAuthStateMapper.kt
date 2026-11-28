package io.github.telegravity.core.telegram.auth

import io.github.telegravity.core.model.AppError
import io.github.telegravity.core.model.AuthState
import io.github.telegravity.core.telegram.json.TdJson.boolean
import io.github.telegravity.core.telegram.json.TdJson.int
import io.github.telegravity.core.telegram.json.TdJson.obj
import io.github.telegravity.core.telegram.json.TdJson.string
import io.github.telegravity.core.telegram.json.TdJson.type
import kotlinx.serialization.json.JsonObject

/** Maps TDLib authorization states to the application model. Unknown states fail safely. */
object TdAuthStateMapper {

    fun map(state: JsonObject): AuthState = when (state.type()) {
        "authorizationStateWaitTdlibParameters" -> AuthState.Initializing
        "authorizationStateWaitPhoneNumber" -> AuthState.WaitPhoneNumber
        "authorizationStateWaitCode" -> mapCode(state)
        "authorizationStateWaitPassword" -> AuthState.WaitPassword(
            hint = state.string("password_hint"),
            hasRecoveryEmail = state.boolean("has_recovery_email_address") ?: false
        )
        "authorizationStateWaitOtherDeviceConfirmation",
        "authorizationStateWaitQrCodeConfirmation"
        -> AuthState.WaitQrConfirmation(link = state.string("link").orEmpty())
        "authorizationStateWaitRegistration" -> AuthState.WaitRegistration
        "authorizationStateReady" -> AuthState.Ready
        "authorizationStateLoggingOut", "authorizationStateClosing" -> AuthState.LoggingOut
        "authorizationStateClosed" -> AuthState.Closed
        "authorizationStateWaitEmailAddress",
        "authorizationStateWaitEmailCode",
        "authorizationStateWaitPremiumPurchase"
        -> AuthState.Failed(
            AppError.Unsupported(
                "This account requires an authentication method that Telegravity does not support yet"
            )
        )
        else -> AuthState.Failed(
            AppError.Unknown(
                message = "Unsupported authorization state: ${state.type() ?: "unknown"}"
            )
        )
    }

    private fun mapCode(state: JsonObject): AuthState.WaitCode {
        val info = state.obj("code_info")
        val type = info?.obj("type")
        return AuthState.WaitCode(
            codeLength = type?.int("length"),
            isTelegramCode = type?.type() == "authenticationCodeTypeTelegramMessage",
            timeoutSeconds = info?.int("timeout")
        )
    }
}
