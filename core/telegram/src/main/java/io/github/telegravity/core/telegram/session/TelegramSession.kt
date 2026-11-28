package io.github.telegravity.core.telegram.session

import io.github.telegravity.core.domain.Outcome
import io.github.telegravity.core.model.AccountInfo
import io.github.telegravity.core.model.AuthState
import io.github.telegravity.core.model.ConnectionState
import io.github.telegravity.core.model.ProxyConfig
import io.github.telegravity.core.telegram.file.TdFileState
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.json.JsonObject

/**
 * The seam between the data layer and the TDLib client of the active account. Everything
 * except [updates] and [request] is typed; those two carry TDLib JSON because the chat stores
 * apply updates to raw TDLib objects by design.
 *
 * The flows are stable for the lifetime of the implementation: switching accounts replaces
 * the underlying client, not the flows, so collectors never need to re-subscribe.
 */
interface TelegramSession {
    val isStarted: Boolean

    /** Raw TDLib updates of the active client. Emits nothing while no client is running. */
    val updates: SharedFlow<JsonObject>

    val authState: StateFlow<AuthState>
    val connectionState: StateFlow<ConnectionState>
    val account: StateFlow<AccountInfo?>
    val fileStates: StateFlow<Map<Int, TdFileState>>

    /** Starts (or restarts) the client for [slotId], which owns its own directories and key. */
    suspend fun start(slotId: String): Outcome<Unit>
    suspend fun close()

    suspend fun request(request: JsonObject, timeoutMs: Long = DEFAULT_TIMEOUT_MS): Outcome<JsonObject>

    suspend fun requestQrCode(): Outcome<Unit>
    suspend fun submitPhoneNumber(phoneNumber: String): Outcome<Unit>
    suspend fun submitCode(code: String): Outcome<Unit>
    suspend fun submitPassword(password: String): Outcome<Unit>
    suspend fun register(firstName: String, lastName: String): Outcome<Unit>
    suspend fun logout(): Outcome<Unit>

    suspend fun applyProxy(config: ProxyConfig): Outcome<Unit>
    suspend fun pingProxy(config: ProxyConfig): Outcome<Long>

    suspend fun getFile(fileId: Int): Outcome<TdFileState>
    suspend fun downloadFile(fileId: Int): Outcome<Unit>
    suspend fun cancelDownload(fileId: Int): Outcome<Unit>
    suspend fun optimizeStorage(sizeBytes: Long): Outcome<Unit>

    suspend fun refreshAccount(): Outcome<Unit>

    companion object {
        const val DEFAULT_TIMEOUT_MS = 30_000L
    }
}
