package io.github.telegravity.core.telegram.file

/**
 * Supplies local availability of a TDLib file to playback consumers. Implementations block
 * until the requested range is covered or the timeout expires; they never report the sparse
 * file length as downloaded data.
 */
fun interface TdFileAvailabilityProvider {
    suspend fun awaitAvailable(fileId: Int, position: Long, requestedLength: Long, timeoutMs: Long): TdFileAvailability

    companion object {
        const val DEFAULT_TIMEOUT_MS = 60_000L
    }
}
