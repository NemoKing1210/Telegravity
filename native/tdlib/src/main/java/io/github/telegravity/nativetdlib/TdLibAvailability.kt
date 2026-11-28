package io.github.telegravity.nativetdlib

import kotlin.coroutines.cancellation.CancellationException

/** Result of trying to load the TDLib JNI library in this process. */
sealed interface NativeStatus {
    data object Available : NativeStatus

    data class Unavailable(val reason: String) : NativeStatus
}

/**
 * Loads the native library through an injectable loader so the failure path is testable on a
 * JVM without TDLib. Linkage and security failures are converted into a typed result; a
 * genuine cancellation is always propagated.
 */
object TdLibAvailability {

    // Native loading can fail with LinkageError subtypes, SecurityException or JNI-time
    // ExceptionInInitializerError. Any of them must degrade to a typed state rather than
    // crash the process, so catching Throwable is deliberate here.
    @Suppress("TooGenericExceptionCaught")
    fun probe(loader: () -> Unit): NativeStatus = try {
        loader()
        NativeStatus.Available
    } catch (cancellation: CancellationException) {
        throw cancellation
    } catch (error: Throwable) {
        NativeStatus.Unavailable(reason = error.describe())
    }

    private fun Throwable.describe(): String {
        val type = this::class.simpleName ?: "Throwable"
        val detail = message ?: "no message"
        return "$type: $detail"
    }
}
