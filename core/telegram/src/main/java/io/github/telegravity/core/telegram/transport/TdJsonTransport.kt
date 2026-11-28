package io.github.telegravity.core.telegram.transport

/** Minimal injectable surface over the official `JsonClient` native binding. */
interface TdJsonTransport {
    fun createClient(): Int
    fun send(clientId: Int, request: String)
    fun receive(timeoutSeconds: Double): String?
    fun execute(request: String): String?
}
