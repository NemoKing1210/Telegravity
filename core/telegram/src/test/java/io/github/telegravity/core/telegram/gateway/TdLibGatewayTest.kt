package io.github.telegravity.core.telegram.gateway

import io.github.telegravity.core.domain.Outcome
import io.github.telegravity.core.model.AppError
import io.github.telegravity.core.telegram.json.TdJson
import io.github.telegravity.core.telegram.json.TdJson.type
import io.github.telegravity.core.telegram.transport.TdJsonTransport
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TdLibGatewayTest {

    private val transport = FakeTransport()
    private val gateway = TdLibGateway(transport)

    @Test
    fun requestIsCorrelatedThroughExtra() = runTest {
        assertTrue(gateway.start() is Outcome.Success)
        val pending = async { gateway.request(TdJson.request("getMe")) }
        val request = transport.sent.receive()
        val extra = extraOf(request)
        gateway.handleIncoming("""{"@type":"ok","@extra":"$extra"}""")
        assertTrue(pending.await() is Outcome.Success)
    }

    @Test
    fun errorResponseIsMappedToRateLimit() = runTest {
        assertTrue(gateway.start() is Outcome.Success)
        val pending = async { gateway.request(TdJson.request("getChats")) }
        val extra = extraOf(transport.sent.receive())
        gateway.handleIncoming(
            """{"@type":"error","code":420,"message":"Too many requests: retry after 7","@extra":"$extra"}"""
        )
        val result = pending.await()
        assertTrue(result is Outcome.Failure)
        val error = (result as Outcome.Failure).error
        assertTrue(error is AppError.RateLimit)
        assertEquals(7, (error as AppError.RateLimit).retryAfterSeconds)
    }

    @Test
    fun requestWithoutClientFailsFast() = runTest {
        val result = gateway.request(TdJson.request("getMe"))
        assertTrue(result is Outcome.Failure)
        assertTrue((result as Outcome.Failure).error is AppError.NativeUnavailable)
    }

    @Test
    fun requestTimesOut() = runTest {
        assertTrue(gateway.start() is Outcome.Success)
        val result = gateway.request(TdJson.request("getMe"), timeoutMs = 5)
        assertTrue(result is Outcome.Failure)
        assertTrue((result as Outcome.Failure).error is AppError.Network)
    }

    @Test
    fun updatesAreEmittedWithoutExtra() = runTest {
        assertTrue(gateway.start() is Outcome.Success)
        val updates = async(start = CoroutineStart.UNDISPATCHED) { gateway.updates.first() }
        gateway.handleIncoming("""{"@type":"updateConnectionState"}""")
        assertEquals("updateConnectionState", updates.await().type())
    }

    private fun extraOf(request: String): String {
        val json = TdJson.parseObject(request) ?: error("Malformed request: $request")
        return json["@extra"]?.jsonPrimitive?.content ?: error("Request has no @extra")
    }

    private class FakeTransport : TdJsonTransport {
        val sent = Channel<String>(Channel.UNLIMITED)

        override fun createClient(): Int = 42

        override fun send(clientId: Int, request: String) {
            sent.trySend(request)
        }

        override fun receive(timeoutSeconds: Double): String? = null

        override fun execute(request: String): String? = null
    }
}
