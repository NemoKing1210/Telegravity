package io.github.telegravity.core.model

/** Telegram transport configuration. Passwords and MTProto secrets are never logged. */
sealed interface ProxyConfig {
    data object Direct : ProxyConfig

    data class Socks5(
        val host: String,
        val port: Int,
        val username: String? = null,
        val password: String? = null
    ) : ProxyConfig

    data class MtProto(
        val host: String,
        val port: Int,
        val secret: String
    ) : ProxyConfig
}

sealed interface ProxyValidation {
    data object Valid : ProxyValidation

    data class Invalid(
        val reason: Reason
    ) : ProxyValidation {
        enum class Reason {
            EMPTY_HOST,
            INVALID_HOST,
            INVALID_PORT,
            EMPTY_SECRET,
            INVALID_SECRET,
            INCOMPLETE_CREDENTIALS
        }
    }
}

object ProxyValidator {
    private val hostPattern = Regex("^[A-Za-z0-9.-]+$")
    private val secretPattern = Regex("^[0-9a-fA-F]{32,}$")

    fun validate(config: ProxyConfig): ProxyValidation = when (config) {
        ProxyConfig.Direct -> ProxyValidation.Valid
        is ProxyConfig.Socks5 -> validateSocks5(config)
        is ProxyConfig.MtProto -> validateMtProto(config)
    }

    private fun validateSocks5(config: ProxyConfig.Socks5): ProxyValidation {
        if (config.host.isBlank()) return invalid(ProxyValidation.Invalid.Reason.EMPTY_HOST)
        if (!hostPattern.matches(config.host)) return invalid(ProxyValidation.Invalid.Reason.INVALID_HOST)
        if (config.port !in 1..65535) return invalid(ProxyValidation.Invalid.Reason.INVALID_PORT)
        if (config.username.isNullOrEmpty() != config.password.isNullOrEmpty()) {
            return invalid(ProxyValidation.Invalid.Reason.INCOMPLETE_CREDENTIALS)
        }
        return ProxyValidation.Valid
    }

    private fun validateMtProto(config: ProxyConfig.MtProto): ProxyValidation {
        val reason = when {
            config.host.isBlank() -> ProxyValidation.Invalid.Reason.EMPTY_HOST
            !hostPattern.matches(config.host) -> ProxyValidation.Invalid.Reason.INVALID_HOST
            config.port !in 1..65535 -> ProxyValidation.Invalid.Reason.INVALID_PORT
            config.secret.isBlank() -> ProxyValidation.Invalid.Reason.EMPTY_SECRET
            !secretPattern.matches(config.secret) -> ProxyValidation.Invalid.Reason.INVALID_SECRET
            else -> null
        }
        return reason?.let(::invalid) ?: ProxyValidation.Valid
    }

    private fun invalid(reason: ProxyValidation.Invalid.Reason) = ProxyValidation.Invalid(reason)
}
