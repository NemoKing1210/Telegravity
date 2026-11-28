package io.github.telegravity.core.telegram.file

sealed interface TdFileAvailability {
    data class Complete(val path: String) : TdFileAvailability

    /** The first [availableBytes] bytes are present in the local file. */
    data class Prefix(val path: String, val availableBytes: Long) : TdFileAvailability

    data object Unavailable : TdFileAvailability
}
