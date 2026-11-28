package io.github.telegravity.core.telegram.transport

import io.github.telegravity.nativetdlib.NativeTdLib
import org.drinkless.tdlib.JsonClient

/**
 * Delegates to the official binding. Only created when [NativeTdLib] reports the library as
 * available; a missing library must be handled before this class is used.
 */
class NativeTdJsonTransport : TdJsonTransport {
    override fun createClient(): Int = JsonClient.createClientId()

    override fun send(clientId: Int, request: String) {
        JsonClient.send(clientId, request)
    }

    override fun receive(timeoutSeconds: Double): String? = JsonClient.receive(timeoutSeconds)

    override fun execute(request: String): String? = JsonClient.execute(request)
}
