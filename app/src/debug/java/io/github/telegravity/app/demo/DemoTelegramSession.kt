package io.github.telegravity.app.demo

import io.github.telegravity.core.domain.Outcome
import io.github.telegravity.core.model.AccountInfo
import io.github.telegravity.core.model.AppError
import io.github.telegravity.core.model.AuthState
import io.github.telegravity.core.model.ConnectionState
import io.github.telegravity.core.model.ProxyConfig
import io.github.telegravity.core.telegram.file.TdFileState
import io.github.telegravity.core.telegram.json.TdJson.int
import io.github.telegravity.core.telegram.json.TdJson.long
import io.github.telegravity.core.telegram.json.TdJson.obj
import io.github.telegravity.core.telegram.json.TdJson.string
import io.github.telegravity.core.telegram.json.TdJson.type
import io.github.telegravity.core.telegram.session.TelegramSession
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject

/**
 * Debug-only [TelegramSession] backed by scripted content and locally generated media. The
 * data layer above it is the real one: it sends the same requests, maps the same JSON and
 * drives the same screens as a live TDLib session.
 */
internal class DemoTelegramSession(
    private val content: DemoContent,
    private val media: DemoMediaSource,
    private val clock: () -> Long = { System.currentTimeMillis() },
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
) : TelegramSession {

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

    private val authorisedSlots = mutableSetOf<String>()
    private var activeSlot: String? = null
    private var started = false
    private var firstStart = true

    override val isStarted: Boolean
        get() = started

    override suspend fun start(slotId: String): Outcome<Unit> {
        if (started && activeSlot == slotId) {
            return Outcome.Success(Unit)
        }
        activeSlot = slotId
        started = true
        delay(START_DELAY_MS)
        val shouldAuthorise = firstStart || slotId in authorisedSlots
        firstStart = false
        if (shouldAuthorise) {
            authorise(slotId)
        } else {
            _authState.value = AuthState.WaitPhoneNumber
            _account.value = null
        }
        return Outcome.Success(Unit)
    }

    override suspend fun close() {
        started = false
        activeSlot = null
        _authState.value = AuthState.Closed
        _connectionState.value = ConnectionState(ConnectionState.State.UNKNOWN)
        _account.value = null
        _fileStates.value = emptyMap()
    }

    override suspend fun request(request: JsonObject, timeoutMs: Long): Outcome<JsonObject> {
        if (request.type() == "loadChats") return Outcome.Failure(AppError.NotFound("End of demo list"))
        val response = handle(request)
            ?: return Outcome.Failure(AppError.Unknown(message = "Demo session cannot send ${request.type()}"))
        return Outcome.Success(response)
    }

    override suspend fun requestQrCode(): Outcome<Unit> {
        _authState.value = AuthState.WaitQrConfirmation(
            link = QR_LINK,
            expiresAtEpochMs = clock() + QR_TTL_MS
        )
        scope.launch {
            delay(QR_CONFIRM_DELAY_MS)
            if (_authState.value is AuthState.WaitQrConfirmation) {
                activeSlot?.let(::authorise)
            }
        }
        return Outcome.Success(Unit)
    }

    override suspend fun submitPhoneNumber(phoneNumber: String): Outcome<Unit> {
        _authState.value = AuthState.WaitCode(codeLength = CODE_LENGTH)
        return Outcome.Success(Unit)
    }

    override suspend fun submitCode(code: String): Outcome<Unit> = confirmSignIn()

    override suspend fun submitPassword(password: String): Outcome<Unit> = confirmSignIn()

    override suspend fun register(firstName: String, lastName: String): Outcome<Unit> = confirmSignIn()

    override suspend fun logout(): Outcome<Unit> {
        activeSlot?.let { authorisedSlots -= it }
        _account.value = null
        _connectionState.value = ConnectionState(ConnectionState.State.UNKNOWN)
        _authState.value = AuthState.WaitPhoneNumber
        return Outcome.Success(Unit)
    }

    override suspend fun applyProxy(config: ProxyConfig): Outcome<Unit> = Outcome.Success(Unit)

    override suspend fun pingProxy(config: ProxyConfig): Outcome<Long> = Outcome.Success(DEMO_LATENCY_MS)

    override suspend fun getFile(fileId: Int): Outcome<TdFileState> {
        val kind = content.mediaKind(fileId)
            ?: return Outcome.Failure(AppError.NotFound("Demo has no file $fileId"))
        val state = withContext(Dispatchers.IO) { media.fileFor(kind, fileId) }
            ?: return Outcome.Failure(AppError.NotFound("Demo has no file $fileId"))
        _fileStates.update { it + (fileId to state) }
        return Outcome.Success(state)
    }

    override suspend fun downloadFile(fileId: Int): Outcome<Unit> = when (val state = getFile(fileId)) {
        is Outcome.Success -> Outcome.Success(Unit)
        is Outcome.Failure -> state
    }

    override suspend fun cancelDownload(fileId: Int): Outcome<Unit> = Outcome.Success(Unit)

    override suspend fun optimizeStorage(sizeBytes: Long): Outcome<Unit> = Outcome.Success(Unit)

    override suspend fun refreshAccount(): Outcome<Unit> {
        if (_authState.value == AuthState.Ready) {
            activeSlot?.let { _account.value = content.account(it) }
        }
        return Outcome.Success(Unit)
    }

    private fun handle(request: JsonObject): JsonObject? = when (request.type()) {
        "getChats" -> content.chatsPage(listTypeOf(request), request.obj("chat_list")?.int("chat_folder_id"))
        "getCurrentState" -> content.stateSnapshot()
        "getChat" -> request.long("chat_id")?.let(content::chat)
        "getChatHistory" -> request.long("chat_id")?.let { chatId ->
            content.history(
                chatId = chatId,
                fromMessageId = request.long("from_message_id") ?: 0L,
                limit = request.int("limit") ?: DEFAULT_PAGE_SIZE
            )
        }
        "searchChatMessages" -> request.long("chat_id")?.let { chatId ->
            content.search(
                chatId = chatId,
                query = request.string("query").orEmpty(),
                mediaOnly = isMediaFilter(request),
                limit = request.int("limit") ?: DEFAULT_PAGE_SIZE
            )
        }
        "getMessage" -> request.long("chat_id")?.let { chatId ->
            request.long("message_id")?.let { content.message(chatId, it) }
        }
        "viewMessages" -> buildJsonObject {}
        else -> null
    }

    private fun confirmSignIn(): Outcome<Unit> {
        activeSlot?.let(::authorise)
        return Outcome.Success(Unit)
    }

    private fun authorise(slotId: String) {
        authorisedSlots += slotId
        _authState.value = AuthState.Ready
        _connectionState.value = ConnectionState(ConnectionState.State.READY)
        _account.value = content.account(slotId)
    }

    private companion object {
        const val UPDATE_BUFFER = 16
        const val START_DELAY_MS = 50L
        const val QR_CONFIRM_DELAY_MS = 2_500L
        const val QR_TTL_MS = 30_000L
        const val QR_LINK = "tg://login?token=demo"
        const val CODE_LENGTH = 5
        const val DEFAULT_PAGE_SIZE = 50
        const val DEMO_LATENCY_MS = 12L
    }
}

private const val MAIN_CHAT_LIST = "chatListMain"
private const val MEDIA_FILTER = "searchMessagesFilterPhotoAndVideo"

private fun listTypeOf(request: JsonObject): String = request.obj("chat_list")?.type() ?: MAIN_CHAT_LIST

private fun isMediaFilter(request: JsonObject): Boolean = request.obj("filter")?.type() == MEDIA_FILTER
