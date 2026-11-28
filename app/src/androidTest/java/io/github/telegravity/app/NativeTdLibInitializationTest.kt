package io.github.telegravity.app

import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.telegravity.nativetdlib.NativeTdLib
import org.drinkless.tdlib.JsonClient
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Proves that the packaged `libtdjsonjava.so` is loadable and that the official JNI binding
 * can both execute a request and run a client create/close cycle. Skipped, not failed, when
 * the APK was built without native artifacts, so contributors without a native build can
 * still run instrumentation tests.
 */
@RunWith(AndroidJUnit4::class)
class NativeTdLibInitializationTest {

    @Test
    fun executeReturnsTdLibVersion() {
        assumeNativeLibrary()
        val response = requireNotNull(
            JsonClient.execute("""{"@type":"getOption","name":"version"}""")
        ) { "TDLib returned no response" }
        assertTrue(
            "unexpected response: $response",
            response.contains("\"@type\":\"optionValueString\"")
        )
        assertTrue("unexpected TDLib version: $response", response.contains("1.8.71"))
    }

    @Test
    fun clientCanBeCreatedAndClosed() {
        assumeNativeLibrary()
        val clientId = JsonClient.createClientId()
        assertTrue("client id must be positive, was $clientId", clientId > 0)

        JsonClient.send(clientId, """{"@type":"close","@extra":"close-probe"}""")
        val deadline = System.currentTimeMillis() + CLOSE_TIMEOUT_MS
        var closed = false
        while (!closed && System.currentTimeMillis() < deadline) {
            val update = JsonClient.receive(RECEIVE_TIMEOUT_SECONDS) ?: continue
            closed = update.contains("\"@extra\":\"close-probe\"")
        }
        assertTrue("TDLib did not acknowledge close", closed)
    }

    private fun assumeNativeLibrary() {
        assumeTrue(
            "libtdjsonjava.so is not packaged in this APK: ${NativeTdLib.unavailableReason}",
            NativeTdLib.isAvailable
        )
    }

    private companion object {
        const val CLOSE_TIMEOUT_MS = 15_000L
        const val RECEIVE_TIMEOUT_SECONDS = 1.0
    }
}
