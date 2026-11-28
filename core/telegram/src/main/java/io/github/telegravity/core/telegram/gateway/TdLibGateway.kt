package io.github.telegravity.core.telegram.gateway

import io.github.telegravity.core.domain.Outcome
import io.github.telegravity.core.model.AppError
import io.github.telegravity.core.telegram.json.TdJson
import io.github.telegravity.core.telegram.json.TdJson.extra
import io.github.telegravity.core.telegram.json.TdJson.toAppErrorOrNull
import io.github.telegravity.core.telegram.transport.TdJsonTransport
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * Correlates TDLib requests and responses through the `@extra` field and turns the receive
 * stream into updates. Only one thread may call [receiveLoop]; requests may come from any
 * coroutine. Cancellation is always rethrown and never converted into an error value.
 */
@Suppress("TooGenericExceptionCaught")
class TdLibGateway(
    private val transport: TdJsonTransport,
    private val receiveTimeoutSeconds: Double = RECEIVE_TIMEOUT_SECONDS
) {
    private val pending = ConcurrentHashMap<String, CompletableDeferred<JsonObject>>()
    private val sequence = AtomicLong()
    private val updateBuffer = MutableSharedFlow<JsonObject>(
        extraBufferCapacity = UPDATE_BUFFER,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )

    val updates: SharedFlow<JsonObject> = updateBuffer.asSharedFlow()

    @Volatile
    private var clientId: Int? = null

    @Volatile
    private var closed = false

    fun start(): Outcome<Int> {
        if (closed) {
            return Outcome.Failure(AppError.NativeUnavailable("TDLib client is closed"))
        }
        clientId?.let { return Outcome.Success(it) }
        return try {
            val id = transport.createClient()
            if (id <= 0) {
                Outcome.Failure(AppError.NativeUnavailable("TDLib returned client id $id"))
            } else {
                clientId = id
                Outcome.Success(id)
            }
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (error: Throwable) {
            Outcome.Failure(error.toAppError())
        }
    }

    /** Drains TDLib updates until the calling coroutine is cancelled or [close] is called. */
    suspend fun receiveLoop() {
        while (!closed) {
            val raw = try {
                transport.receive(receiveTimeoutSeconds)
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: Throwable) {
                if (closed) return
                updateBuffer.tryEmit(TdJson.errorObject(TRANSPORT_ERROR_CODE, error.toAppError().toString()))
                return
            }
            if (raw != null) {
                handleIncoming(raw)
            }
        }
    }

    suspend fun request(request: JsonObject, timeoutMs: Long = DEFAULT_TIMEOUT_MS): Outcome<JsonObject> {
        val id = clientId ?: return Outcome.Failure(AppError.NativeUnavailable("TDLib client is not started"))
        val extra = "tg-${sequence.incrementAndGet()}"
        val payload = JsonObject(request + (EXTRA_FIELD to JsonPrimitive(extra)))
        val deferred = CompletableDeferred<JsonObject>()
        pending[extra] = deferred
        return try {
            transport.send(id, payload.toString())
            val response = withTimeoutOrNull(timeoutMs) { deferred.await() }
                ?: return Outcome.Failure(AppError.Network("TDLib request timed out"))
            response.toAppErrorOrNull()?.let { Outcome.Failure(it) } ?: Outcome.Success(response)
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (error: Throwable) {
            Outcome.Failure(error.toAppError())
        } finally {
            pending.remove(extra)
        }
    }

    fun execute(request: JsonObject): Outcome<JsonObject> = try {
        val raw = transport.execute(request.toString())
        val parsed = raw?.let(TdJson::parseObject)
        when {
            parsed == null -> Outcome.Failure(AppError.Unknown(message = "TDLib returned no response"))
            else -> parsed.toAppErrorOrNull()?.let { Outcome.Failure(it) } ?: Outcome.Success(parsed)
        }
    } catch (cancellation: CancellationException) {
        throw cancellation
    } catch (error: Throwable) {
        Outcome.Failure(error.toAppError())
    }

    fun close() {
        closed = true
        val id = clientId
        if (id != null) {
            runCatching { transport.send(id, """{"@type":"close"}""") }
        }
        clientId = null
        val error = TdJson.errorObject(CLIENT_CLOSED_CODE, "TDLib client closed")
        pending.values.forEach { it.complete(error) }
        pending.clear()
    }

    internal fun handleIncoming(raw: String) {
        val message = TdJson.parseObject(raw) ?: return
        val extra = message.extra()
        if (extra != null) {
            pending.remove(extra)?.complete(message)
        } else {
            updateBuffer.tryEmit(message)
        }
    }

    @Suppress("TooGenericExceptionCaught")
    private fun Throwable.toAppError(): AppError = when (this) {
        is UnsatisfiedLinkError -> AppError.NativeUnavailable(message)
        is SecurityException -> AppError.Security(message ?: "Native transport security error")
        else -> AppError.Unknown(message = message ?: this::class.simpleName ?: "TDLib transport error")
    }

    private companion object {
        const val EXTRA_FIELD = "@extra"
        const val RECEIVE_TIMEOUT_SECONDS = 1.0
        const val DEFAULT_TIMEOUT_MS = 30_000L
        const val UPDATE_BUFFER = 1024
        const val TRANSPORT_ERROR_CODE = 500
        const val CLIENT_CLOSED_CODE = 500
    }
}
