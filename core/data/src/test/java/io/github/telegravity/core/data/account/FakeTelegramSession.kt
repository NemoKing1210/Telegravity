package io.github.telegravity.core.data.account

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
import io.github.telegravity.core.telegram.json.TdJson.type
import io.github.telegravity.core.telegram.session.TelegramSession
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

/**
 * Test double for the session seam. It records which slot was started, lets a test fail the
 * next start, and can push TDLib updates into the stores under test.
 */
class FakeTelegramSession : TelegramSession {

    private val _updates = MutableSharedFlow<JsonObject>(
        extraBufferCapacity = 64,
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
    private val fileRequests = MutableStateFlow<Set<Int>>(emptySet())

    /** Slot of the last successful start, or null after [close]. */
    var startedSlot: String? = null
        private set

    /** When set, the next [start] fails with this error. */
    var startFailure: AppError? = null

    var closeCount: Int = 0
        private set

    val startedSlots = mutableListOf<String>()

    /** Chat ids returned for the main and archive lists. */
    var mainChatIds: List<Long> = listOf(42L)
    var archiveChatIds: List<Long> = emptyList()
    val folderChatIds = mutableMapOf<Int, List<Long>>()
    val pendingFolderChats = mutableMapOf<Int, List<Long>>()
    var folderState: JsonObject = buildJsonObject {}
    var history: JsonObject = HISTORY

    /** Every request the stores sent, in order, for shape assertions. */
    val requests = mutableListOf<JsonObject>()

    override val isStarted: Boolean
        get() = startedSlot != null

    override suspend fun start(slotId: String): Outcome<Unit> {
        startFailure?.let { error ->
            _authState.value = AuthState.Failed(error)
            return Outcome.Failure(error)
        }
        startedSlot = slotId
        startedSlots += slotId
        _authState.value = AuthState.Initializing
        return Outcome.Success(Unit)
    }

    override suspend fun close() {
        closeCount++
        startedSlot = null
        _account.value = null
        _authState.value = AuthState.Closed
    }

    /** Publishes a TDLib update to whoever collects [updates]. */
    suspend fun emit(update: JsonObject) {
        _updates.emit(update)
    }

    suspend fun awaitUpdateCollector() {
        _updates.subscriptionCount.first { it > 0 }
    }

    fun setAccount(account: AccountInfo?) {
        _account.value = account
    }

    fun setFile(file: TdFileState) {
        _fileStates.value = _fileStates.value + (file.id to file)
    }

    suspend fun awaitFileRequest(fileId: Int) {
        fileRequests.first { fileId in it }
    }

    /**
     * Serves the list requests the chat stores make, in the same shape TDLib uses: `getChats`
     * returns ids and each chat is fetched with `getChat`. [archiveChatIds] models the
     * archive list. Anything else fails, because no case here needs a live client.
     */
    override suspend fun request(request: JsonObject, timeoutMs: Long): Outcome<JsonObject> {
        requests += request
        return when (request.type()) {
            "getChats" -> Outcome.Success(chatsPage(request))
            "getCurrentState" -> Outcome.Success(folderState)
            "loadChats" -> loadChats(request)
            "getChat" -> request.long("chat_id")?.let { id -> Outcome.Success(chat(id)) }
                ?: Outcome.Failure(AppError.InvalidInput("getChat without chat_id"))
            "getChatHistory" -> Outcome.Success(history)
            "viewMessages" -> Outcome.Success(buildJsonObject {})
            else -> Outcome.Failure(AppError.Unknown(message = "Fake session cannot send $request"))
        }
    }

    private suspend fun loadChats(request: JsonObject): Outcome<JsonObject> {
        val list = request.obj("chat_list")
        if (list?.type() != "chatListFolder") return Outcome.Success(buildJsonObject {})
        val folder = requireNotNull(list.int("chat_folder_id"))
        val next = pendingFolderChats.remove(folder) ?: return Outcome.Failure(AppError.NotFound("End of list"))
        folderChatIds[folder] = folderChatIds[folder].orEmpty() + next
        next.forEach { id ->
            emit(
                buildJsonObject {
                    put("@type", "updateNewChat")
                    put("chat", chat(id))
                }
            )
        }
        return Outcome.Success(buildJsonObject {})
    }

    private fun chatsPage(request: JsonObject): JsonObject {
        val list = request["chat_list"]?.jsonObject?.get("@type")?.jsonPrimitive?.content
        val ids = when (list) {
            "chatListArchive" -> archiveChatIds
            "chatListFolder" -> folderChatIds[request.obj("chat_list")?.int("chat_folder_id")].orEmpty()
            else -> mainChatIds
        }
        val limit = request.int("limit") ?: ids.size
        return Json.parseToJsonElement(
            """{"@type":"chats","chat_ids":[${ids.take(limit).joinToString(",")}]}"""
        ).jsonObject
    }

    private fun chat(id: Long): JsonObject {
        val archived = id in archiveChatIds
        val list = if (archived) "chatListArchive" else "chatListMain"
        val mainOrArchive = buildJsonObject { put("@type", list) }
        return buildJsonObject {
            put("@type", "chat")
            put("id", id)
            put("title", "Chat $id")
            put("type", buildJsonObject { put("@type", "chatTypePrivate") })
            put("chat_lists", buildJsonArray { if (id in mainChatIds || archived) add(mainOrArchive) })
            put(
                "positions",
                buildJsonArray {
                    if (id in mainChatIds || archived) add(position(mainOrArchive, id))
                    folderChatIds.forEach { (folder, ids) ->
                        val index = ids.indexOf(id)
                        if (index >= 0) {
                            val chatList = buildJsonObject {
                                put("@type", "chatListFolder")
                                put("chat_folder_id", folder)
                            }
                            add(position(chatList, Long.MAX_VALUE - index))
                        }
                    }
                }
            )
        }
    }

    private fun position(list: JsonObject, order: Long): JsonObject = buildJsonObject {
        put("@type", "chatPosition")
        put("list", list)
        put("order", order.toString())
    }

    override suspend fun requestQrCode(): Outcome<Unit> = Outcome.Success(Unit)
    override suspend fun submitPhoneNumber(phoneNumber: String): Outcome<Unit> = Outcome.Success(Unit)
    override suspend fun submitCode(code: String): Outcome<Unit> = Outcome.Success(Unit)
    override suspend fun submitPassword(password: String): Outcome<Unit> = Outcome.Success(Unit)
    override suspend fun register(firstName: String, lastName: String): Outcome<Unit> = Outcome.Success(Unit)
    override suspend fun logout(): Outcome<Unit> = Outcome.Success(Unit)
    override suspend fun applyProxy(config: ProxyConfig): Outcome<Unit> = Outcome.Success(Unit)
    override suspend fun pingProxy(config: ProxyConfig): Outcome<Long> = Outcome.Success(0L)
    override suspend fun getFile(fileId: Int): Outcome<TdFileState> {
        val file = fileStates.value[fileId]
        fileRequests.update { it + fileId }
        return file?.let { Outcome.Success(it) }
            ?: Outcome.Failure(AppError.Unknown(message = "Fake session has no file"))
    }

    override suspend fun downloadFile(fileId: Int): Outcome<Unit> = Outcome.Success(Unit)
    override suspend fun cancelDownload(fileId: Int): Outcome<Unit> = Outcome.Success(Unit)
    override suspend fun optimizeStorage(sizeBytes: Long): Outcome<Unit> = Outcome.Success(Unit)
    override suspend fun refreshAccount(): Outcome<Unit> = Outcome.Success(Unit)

    private companion object {
        val HISTORY: JsonObject = Json.parseToJsonElement(
            """{"messages":[{"id":1001,"chat_id":42,"date":0,"is_outgoing":false,""" +
                """"content":{"@type":"messageText",""" +
                """"text":{"@type":"formattedText","text":"hello"}}}]}"""
        ).jsonObject
    }
}
