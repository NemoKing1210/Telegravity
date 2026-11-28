package io.github.telegravity.core.telegram.session

import io.github.telegravity.core.domain.Outcome
import io.github.telegravity.core.model.AccountInfo
import io.github.telegravity.core.model.AppError
import io.github.telegravity.core.model.AuthState
import io.github.telegravity.core.model.ConnectionState
import io.github.telegravity.core.model.ProxyConfig
import io.github.telegravity.core.security.SecretStore
import io.github.telegravity.core.telegram.TelegramAppInfo
import io.github.telegravity.core.telegram.TelegramCredentials
import io.github.telegravity.core.telegram.file.TdFileState
import io.github.telegravity.core.telegram.gateway.TdLibGateway
import io.github.telegravity.core.telegram.transport.TdJsonTransport
import javax.inject.Inject
import javax.inject.Provider
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.JsonObject

/**
 * Owns the TDLib client of the active account slot and gives the data layer a stable seam over
 * it. A switch closes the current client (a [TdLibGateway] can never be restarted), builds a
 * fresh transport, gateway and [TdLibSession] for the target slot, and mirrors the new
 * client's flows into the flows this object exposes. Collectors therefore keep working across
 * a switch; the cached TDLib objects in the chat stores do not, which is why the account
 * repository resets them at the same moment.
 */
@Singleton
@Suppress("TooManyFunctions")
class SessionRuntime @Inject constructor(
    private val transport: Provider<TdJsonTransport>,
    private val credentials: TelegramCredentials,
    private val paths: TdLibPathsProvider,
    private val appInfo: TelegramAppInfo,
    private val secretStore: SecretStore
) : TelegramSession {

    private val mutex = Mutex()

    private var client: TdLibSession? = null
    private var gateway: TdLibGateway? = null
    private var clientScope: CoroutineScope? = null
    private var activeSlotId: String? = null

    private val _updates = MutableSharedFlow<JsonObject>(
        extraBufferCapacity = UPDATE_BUFFER,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    override val updates: SharedFlow<JsonObject> = _updates.asSharedFlow()

    private val _authState = MutableStateFlow<AuthState>(AuthState.Initializing)
    override val authState: StateFlow<AuthState> = _authState.asStateFlow()

    private val _connectionState = MutableStateFlow(ConnectionState(ConnectionState.State.UNKNOWN))
    override val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

    private val _account = MutableStateFlow<AccountInfo?>(null)
    override val account: StateFlow<AccountInfo?> = _account.asStateFlow()

    private val _fileStates = MutableStateFlow<Map<Int, TdFileState>>(emptyMap())
    override val fileStates: StateFlow<Map<Int, TdFileState>> = _fileStates.asStateFlow()

    /** The slot whose client is currently running, or null when nothing is running. */
    val activeSlot: String?
        get() = activeSlotId

    override val isStarted: Boolean
        get() = client?.isStarted == true

    override suspend fun start(slotId: String): Outcome<Unit> = mutex.withLock {
        if (isStarted && activeSlotId == slotId) {
            return@withLock Outcome.Success(Unit)
        }
        stopLocked()
        val slotPaths = try {
            paths.pathsFor(slotId)
        } catch (error: IllegalArgumentException) {
            val failure = AppError.InvalidInput(error.message ?: "Invalid account slot")
            _authState.value = AuthState.Failed(failure)
            return@withLock Outcome.Failure(failure)
        }
        val newGateway = TdLibGateway(transport.get())
        val session = TdLibSession(newGateway, credentials, slotPaths, appInfo, secretStore, slotId)
        val sessionScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        client = session
        gateway = newGateway
        clientScope = sessionScope
        activeSlotId = slotId
        sessionScope.launch { newGateway.updates.collect { _updates.emit(it) } }
        sessionScope.launch { session.authState.collect { _authState.value = it } }
        sessionScope.launch { session.connectionState.collect { _connectionState.value = it } }
        sessionScope.launch { session.account.collect { _account.value = it } }
        sessionScope.launch { session.fileStates.collect { _fileStates.value = it } }

        val started = session.start()
        if (started is Outcome.Failure) {
            stopLocked()
            _authState.value = AuthState.Failed(started.error)
        }
        started
    }

    override suspend fun close() = mutex.withLock { stopLocked() }

    private suspend fun stopLocked() {
        clientScope?.cancel()
        clientScope = null
        client?.close()
        client = null
        gateway = null
        activeSlotId = null
        _authState.value = AuthState.Closed
        _connectionState.value = ConnectionState(ConnectionState.State.UNKNOWN)
        _account.value = null
        _fileStates.value = emptyMap()
    }

    override suspend fun request(request: JsonObject, timeoutMs: Long): Outcome<JsonObject> =
        gateway?.request(request, timeoutMs) ?: notStarted()

    override suspend fun requestQrCode(): Outcome<Unit> = client?.requestQrCode() ?: notStarted()

    override suspend fun submitPhoneNumber(phoneNumber: String): Outcome<Unit> =
        client?.submitPhoneNumber(phoneNumber) ?: notStarted()

    override suspend fun submitCode(code: String): Outcome<Unit> = client?.submitCode(code) ?: notStarted()

    override suspend fun submitPassword(password: String): Outcome<Unit> =
        client?.submitPassword(password) ?: notStarted()

    override suspend fun register(firstName: String, lastName: String): Outcome<Unit> =
        client?.register(firstName, lastName) ?: notStarted()

    override suspend fun logout(): Outcome<Unit> = client?.logout() ?: notStarted()

    override suspend fun applyProxy(config: ProxyConfig): Outcome<Unit> = client?.applyProxy(config) ?: notStarted()

    override suspend fun pingProxy(config: ProxyConfig): Outcome<Long> = client?.pingProxy(config) ?: notStarted()

    override suspend fun getFile(fileId: Int): Outcome<TdFileState> = client?.getFile(fileId) ?: notStarted()

    override suspend fun downloadFile(fileId: Int): Outcome<Unit> = client?.downloadFile(fileId) ?: notStarted()

    override suspend fun cancelDownload(fileId: Int): Outcome<Unit> = client?.cancelDownload(fileId) ?: notStarted()

    override suspend fun optimizeStorage(sizeBytes: Long): Outcome<Unit> =
        client?.optimizeStorage(sizeBytes) ?: notStarted()

    override suspend fun refreshAccount(): Outcome<Unit> = client?.refreshAccount() ?: notStarted()

    private fun notStarted(): Outcome.Failure =
        Outcome.Failure(AppError.NativeUnavailable("The Telegram session is not running"))

    private companion object {
        const val UPDATE_BUFFER = 1024
    }
}
