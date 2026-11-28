package io.github.telegravity.core.model

/**
 * Typed application error. [retryable] is advisory for UI; it never means an operation was
 * retried automatically. Cancellation is not an [AppError] and must be rethrown.
 */
sealed interface AppError {
    val retryable: Boolean

    data class Network(
        val message: String,
        override val retryable: Boolean = true
    ) : AppError

    data class Authentication(
        val code: Int,
        val message: String,
        override val retryable: Boolean = true
    ) : AppError

    data class RateLimit(
        val retryAfterSeconds: Int,
        val message: String = "Too many attempts"
    ) : AppError {
        override val retryable: Boolean = true
    }

    data class InvalidInput(
        val message: String
    ) : AppError {
        override val retryable: Boolean = false
    }

    data class Unsupported(
        val message: String
    ) : AppError {
        override val retryable: Boolean = false
    }

    /** The build or environment is missing required configuration, such as API credentials. */
    data class Configuration(
        val message: String
    ) : AppError {
        override val retryable: Boolean = false
    }

    data class NotFound(
        val message: String
    ) : AppError {
        override val retryable: Boolean = false
    }

    data class NativeUnavailable(
        val reason: String?
    ) : AppError {
        override val retryable: Boolean = false
    }

    data class Security(
        val message: String
    ) : AppError {
        override val retryable: Boolean = false
    }

    data class Unknown(
        val code: Int? = null,
        val message: String
    ) : AppError {
        override val retryable: Boolean = false
    }
}
