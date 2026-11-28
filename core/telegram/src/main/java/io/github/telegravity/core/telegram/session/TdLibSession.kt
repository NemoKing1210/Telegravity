package io.github.telegravity.core.telegram.session

import io.github.telegravity.core.domain.Outcome
import io.github.telegravity.core.model.AccountId
import io.github.telegravity.core.model.AccountInfo
import io.github.telegravity.core.model.AppError
import io.github.telegravity.core.model.AuthState
import io.github.telegravity.core.model.ConnectionState
import io.github.telegravity.core.model.ProxyConfig
import io.github.telegravity.core.security.SecretStore
import io.github.telegravity.core.telegram.TdLibPaths
import io.github.telegravity.core.telegram.TelegramAppInfo
import io.github.telegravity.core.telegram.TelegramCredentials
import io.github.telegravity.core.telegram.auth.TdAuthStateMapper
import io.github.telegravity.core.telegram.file.TdFileState
import io.github.telegravity.core.telegram.gateway.TdLibGateway
import io.github.telegravity.core.telegram.json.TdJson
import io.github.telegravity.core.telegram.json.TdJson.array
import io.github.telegravity.core.telegram.json.TdJson.double
import io.github.telegravity.core.telegram.json.TdJson.int
import io.github.telegravity.core.telegram.json.TdJson.long
import io.github.telegravity.core.telegram.json.TdJson.obj
import io.github.telegravity.core.telegram.json.TdJson.objects
import io.github.telegravity.core.telegram.json.TdJson.string
import io.github.telegravity.core.telegram.json.TdJson.type
import io.github.telegravity.nativetdlib.NativeTdLib
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

/**
 * Owns one TDLib client for one account slot: its gateway, its directories and its database
 * key. Authentication state, connection state, file state and the account profile are exposed
 * as immutable flows. All TDLib calls are serialized through [TdLibGateway] and never run on
 * the main thread.
 */
class TdLibSession(
    private val gateway: TdLibGateway,
    private val credentials: TelegramCredentials,
    private val paths: TdLibPaths,
    private val appInfo: TelegramAppInfo,
    private val secretStore: SecretStore,
    private val slotId: String
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mutex = Mutex()

    private val _authState = MutableStateFlow<AuthState>(AuthState.Initializing)
    val authState: StateFlow<AuthState> = _authState.asStateFlow()

    private val _connectionState = MutableStateFlow(ConnectionState(ConnectionState.State.UNKNOWN))
    val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

    private val _account = MutableStateFlow<AccountInfo?>(null)
    val account: StateFlow<AccountInfo?> = _account.asStateFlow()

    private val _fileStates = MutableStateFlow<Map<Int, TdFileState>>(emptyMap())
    val fileStates: StateFlow<Map<Int, TdFileState>> = _fileStates.asStateFlow()

    private var started = false
    private var updateJob: Job? = null
    private var receiveJob: Job? = null

    val isStarted: Boolean
        get() = started

    suspend fun start(): Outcome<Unit> = mutex.withLock {
        if (started) {
            return Outcome.Success(Unit)
        }
        if (!NativeTdLib.isAvailable) {
            val error = AppError.NativeUnavailable(NativeTdLib.unavailableReason)
            _authState.value = AuthState.Failed(error)
            return Outcome.Failure(error)
        }
        if (!credentials.isConfigured) {
            val error = AppError.Configuration(
                "Telegram API credentials are not configured. Add telegram.apiId and " +
                    "telegram.apiHash to local.properties."
            )
            _authState.value = AuthState.Failed(error)
            return Outcome.Failure(error)
        }
        when (val startedClient = gateway.start()) {
            is Outcome.Failure -> {
                _authState.value = AuthState.Failed(startedClient.error)
                return Outcome.Failure(startedClient.error)
            }
            is Outcome.Success -> Unit
        }
        updateJob = scope.launch { gateway.updates.collect(::handleUpdate) }
        receiveJob = scope.launch { gateway.receiveLoop() }
        started = true
        Outcome.Success(Unit)
    }

    suspend fun requestQrCode(): Outcome<Unit> = command(
        TdJson.request("requestQrCodeAuthentication") {
            put("other_user_ids", buildJsonArray {})
        }
    )

    suspend fun submitPhoneNumber(phoneNumber: String): Outcome<Unit> = command(
        TdJson.request("setAuthenticationPhoneNumber") {
            put("phone_number", phoneNumber)
            put("settings", JsonNull)
        }
    )

    suspend fun submitCode(code: String): Outcome<Unit> = command(
        TdJson.request("checkAuthenticationCode") { put("code", code) }
    )

    suspend fun submitPassword(password: String): Outcome<Unit> = command(
        TdJson.request("checkAuthenticationPassword") { put("password", password) }
    )

    suspend fun register(firstName: String, lastName: String): Outcome<Unit> = command(
        TdJson.request("registerUser") {
            put("first_name", firstName)
            put("last_name", lastName)
            put("disable_notification", false)
        }
    )

    suspend fun logout(): Outcome<Unit> = command(TdJson.request("logOut"))

    suspend fun applyProxy(config: ProxyConfig): Outcome<Unit> {
        val proxies = when (val listed = gateway.request(TdJson.request("getProxies"))) {
            is Outcome.Failure -> return listed
            is Outcome.Success -> listed.value.objects("proxies")
        }
        for (proxy in proxies) {
            val id = proxy.int("id") ?: continue
            gateway.request(TdJson.request("removeProxy") { put("proxy_id", id) })
        }
        if (config == ProxyConfig.Direct) {
            return Outcome.Success(Unit)
        }
        return command(
            TdJson.request("addProxy") {
                put("proxy", proxyJson(config))
                put("enable", true)
                put("comment", "Telegravity")
            }
        )
    }

    suspend fun pingProxy(config: ProxyConfig): Outcome<Long> {
        if (config == ProxyConfig.Direct) {
            return Outcome.Success(0L)
        }
        return when (
            val result = gateway.request(
                TdJson.request("pingProxy") { put("proxy", proxyJson(config)) },
                timeoutMs = PING_TIMEOUT_MS
            )
        ) {
            is Outcome.Failure -> result
            is Outcome.Success -> {
                val seconds = result.value.obj("seconds")?.double("seconds") ?: 0.0
                Outcome.Success((seconds * 1000).toLong())
            }
        }
    }

    suspend fun getFile(fileId: Int): Outcome<TdFileState> = when (
        val result = gateway.request(TdJson.request("getFile") { put("file_id", fileId) })
    ) {
        is Outcome.Failure -> result
        is Outcome.Success -> {
            val state = TdFileState.from(result.value)
            if (state == null) {
                Outcome.Failure(AppError.Unknown(message = "TDLib returned a malformed file"))
            } else {
                _fileStates.update { it + (state.id to state) }
                Outcome.Success(state)
            }
        }
    }

    suspend fun downloadFile(fileId: Int): Outcome<Unit> = command(
        TdJson.request("downloadFile") {
            put("file_id", fileId)
            put("priority", DOWNLOAD_PRIORITY)
            put("offset", 0)
            put("limit", 0)
            put("synchronous", false)
        }
    )

    suspend fun cancelDownload(fileId: Int): Outcome<Unit> = command(
        TdJson.request("cancelDownloadFile") {
            put("file_id", fileId)
            put("only_if_pending", false)
        }
    )

    /**
     * Deletes eligible TDLib cache files. `size = 0` removes everything TDLib allows:
     * thumbnails, profile photos, stickers and wallpapers stay protected. Verified against
     * the pinned td_api.tl (`optimizeStorage` with these exact fields).
     */
    suspend fun optimizeStorage(sizeBytes: Long): Outcome<Unit> = command(
        TdJson.request("optimizeStorage") {
            put("size", sizeBytes)
            put("ttl", -1)
            put("count", -1)
            put("immunity_delay", -1)
            put("file_types", buildJsonArray {})
            put("chat_ids", buildJsonArray {})
            put("exclude_chat_ids", buildJsonArray {})
            put("return_deleted_file_statistics", false)
            put("chat_limit", 0)
        }
    )

    suspend fun close() {
        mutex.withLock {
            if (!started) return
            gateway.close()
            updateJob?.cancel()
            receiveJob?.cancel()
            scope.cancel()
            _authState.value = AuthState.Closed
            started = false
        }
    }

    private suspend fun handleUpdate(update: JsonObject) {
        when (update.type()) {
            "updateAuthorizationState" -> update.obj("authorization_state")?.let { handleAuthorizationState(it) }
            "updateConnectionState" -> update.obj("state")?.let { _connectionState.value = mapConnection(it) }
            "updateFile" -> update.obj("file")?.let { file ->
                TdFileState.from(file)?.let { state -> _fileStates.update { it + (state.id to state) } }
            }
        }
    }

    private suspend fun handleAuthorizationState(state: JsonObject) {
        when (state.type()) {
            "authorizationStateWaitTdlibParameters" -> {
                _authState.value = AuthState.Initializing
                sendTdlibParameters()
            }
            "authorizationStateClosed" -> {
                _authState.value = AuthState.Closed
            }
            else -> _authState.value = TdAuthStateMapper.map(state)
        }
        if (state.type() == "authorizationStateReady") {
            refreshAccount()
        }
    }

    @Suppress("TooGenericExceptionCaught")
    private suspend fun sendTdlibParameters() {
        val databaseKey = try {
            secretStore.getOrCreateDatabaseKey(slotId)
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (error: Throwable) {
            _authState.value = AuthState.Failed(
                AppError.Security(error.message ?: "Secure storage is unavailable")
            )
            return
        }
        val request = TdJson.request("setTdlibParameters") {
            put("use_test_dc", false)
            put("database_directory", paths.databaseDirectory)
            put("files_directory", paths.filesDirectory)
            put("database_encryption_key", databaseKey)
            put("use_file_database", true)
            put("use_chat_info_database", true)
            put("use_message_database", true)
            put("use_secret_chats", false)
            put("api_id", credentials.apiId)
            put("api_hash", credentials.apiHash)
            put("system_language_code", appInfo.systemLanguage)
            put("device_model", appInfo.deviceModel)
            put("system_version", appInfo.systemVersion)
            put("application_version", appInfo.versionName)
        }
        when (val result = gateway.request(request)) {
            is Outcome.Failure -> _authState.value = AuthState.Failed(result.error)
            is Outcome.Success -> Unit
        }
    }

    suspend fun refreshAccount(): Outcome<Unit> {
        val user = when (val result = gateway.request(TdJson.request("getMe"))) {
            is Outcome.Failure -> return result
            is Outcome.Success -> result.value
        }
        val firstName = user.string("first_name").orEmpty()
        val lastName = user.string("last_name").orEmpty()
        val username = user.obj("usernames")
            ?.array("active_usernames")
            ?.firstNotNullOfOrNull { it.jsonPrimitive.contentOrNull }
        _account.value = AccountInfo(
            id = AccountId(user.long("id") ?: 0),
            displayName = listOf(firstName, lastName)
                .filter { it.isNotBlank() }
                .joinToString(" ")
                .ifBlank { "Telegram" },
            username = username,
            photoFileId = user.obj("profile_photo")?.obj("small")?.int("id")
        )
        return Outcome.Success(Unit)
    }

    private suspend fun command(request: JsonObject): Outcome<Unit> = when (val result = gateway.request(request)) {
        is Outcome.Failure -> result
        is Outcome.Success -> Outcome.Success(Unit)
    }

    private companion object {
        const val DOWNLOAD_PRIORITY = 16
        const val PING_TIMEOUT_MS = 20_000L
    }
}

private fun proxyJson(config: ProxyConfig): JsonObject = buildJsonObject {
    when (config) {
        ProxyConfig.Direct -> Unit
        is ProxyConfig.Socks5 -> {
            put("server", config.host)
            put("port", config.port)
            put(
                "type",
                buildJsonObject {
                    put("@type", "proxyTypeSocks5")
                    put("username", config.username.orEmpty())
                    put("password", config.password.orEmpty())
                }
            )
        }
        is ProxyConfig.MtProto -> {
            put("server", config.host)
            put("port", config.port)
            put(
                "type",
                buildJsonObject {
                    put("@type", "proxyTypeMtproto")
                    put("secret", config.secret)
                }
            )
        }
    }
}

private fun mapConnection(state: JsonObject): ConnectionState = when (state.type()) {
    "connectionStateWaitingForNetwork" -> ConnectionState(ConnectionState.State.WAITING_FOR_NETWORK)
    "connectionStateConnectingToProxy",
    "connectionStateConnecting"
    -> ConnectionState(ConnectionState.State.CONNECTING)
    "connectionStateUpdating" -> ConnectionState(ConnectionState.State.UPDATING)
    "connectionStateReady" -> ConnectionState(ConnectionState.State.READY)
    else -> ConnectionState(ConnectionState.State.UNKNOWN)
}
