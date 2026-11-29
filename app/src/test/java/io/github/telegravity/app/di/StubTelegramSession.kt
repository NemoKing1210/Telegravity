package io.github.telegravity.app.di

import io.github.telegravity.core.domain.Outcome
import io.github.telegravity.core.model.AccountInfo
import io.github.telegravity.core.model.AuthState
import io.github.telegravity.core.model.ConnectionState
import io.github.telegravity.core.model.ProxyConfig
import io.github.telegravity.core.telegram.file.TdFileState
import io.github.telegravity.core.telegram.session.TelegramSession
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.json.JsonObject

/** Unused-member double for app unit tests that only need the session seam. */
internal class StubTelegramSession : TelegramSession {
    override val isStarted = false
    override val updates: SharedFlow<JsonObject> = MutableSharedFlow()
    override val authState: StateFlow<AuthState> = MutableStateFlow(AuthState.Closed)
    override val connectionState: StateFlow<ConnectionState> =
        MutableStateFlow(ConnectionState(ConnectionState.State.UNKNOWN))
    override val account: StateFlow<AccountInfo?> = MutableStateFlow(null)
    override val fileStates: StateFlow<Map<Int, TdFileState>> = MutableStateFlow(emptyMap())

    override suspend fun start(slotId: String): Outcome<Unit> = error("unused")
    override suspend fun close() = error("unused")
    override suspend fun request(request: JsonObject, timeoutMs: Long): Outcome<JsonObject> = error("unused")
    override suspend fun requestQrCode(): Outcome<Unit> = error("unused")
    override suspend fun submitPhoneNumber(phoneNumber: String): Outcome<Unit> = error("unused")
    override suspend fun submitCode(code: String): Outcome<Unit> = error("unused")
    override suspend fun submitPassword(password: String): Outcome<Unit> = error("unused")
    override suspend fun register(firstName: String, lastName: String): Outcome<Unit> = error("unused")
    override suspend fun logout(): Outcome<Unit> = error("unused")
    override suspend fun applyProxy(config: ProxyConfig): Outcome<Unit> = error("unused")
    override suspend fun pingProxy(config: ProxyConfig): Outcome<Long> = error("unused")
    override suspend fun getFile(fileId: Int): Outcome<TdFileState> = error("unused")
    override suspend fun downloadFile(fileId: Int): Outcome<Unit> = error("unused")
    override suspend fun cancelDownload(fileId: Int): Outcome<Unit> = error("unused")
    override suspend fun optimizeStorage(sizeBytes: Long): Outcome<Unit> = error("unused")
    override suspend fun refreshAccount(): Outcome<Unit> = error("unused")
}
