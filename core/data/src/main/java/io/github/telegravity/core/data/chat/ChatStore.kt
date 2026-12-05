package io.github.telegravity.core.data.chat

import io.github.telegravity.core.domain.Outcome
import io.github.telegravity.core.model.AccountId
import io.github.telegravity.core.model.AppError
import io.github.telegravity.core.model.ChatFilter
import io.github.telegravity.core.model.ChatFolders
import io.github.telegravity.core.model.ChatId
import io.github.telegravity.core.model.ChatSummary
import io.github.telegravity.core.telegram.json.TdJson
import io.github.telegravity.core.telegram.json.TdJson.array
import io.github.telegravity.core.telegram.json.TdJson.long
import io.github.telegravity.core.telegram.json.TdJson.obj
import io.github.telegravity.core.telegram.json.TdJson.objects
import io.github.telegravity.core.telegram.json.TdJson.type
import io.github.telegravity.core.telegram.session.TelegramSession
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put

/** In-memory projection of TDLib lists and live positions for the active account. */
@Singleton
@Suppress("TooManyFunctions")
class ChatStore @Inject constructor(
    private val session: TelegramSession
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val cache = MutableStateFlow(ChatDirectory())
    private val requests = Mutex()
    private val activeDirectory = combine(cache, session.account) { directory, account ->
        directory.takeIf { it.account == account?.id }
    }

    init {
        scope.launch { session.updates.collect(::handleUpdate) }
        scope.launch { session.account.collect { activeKey() } }
    }

    fun reset() {
        cache.value = ChatDirectory(account = session.account.value?.id)
    }

    fun observe(filter: ChatFilter): Flow<List<ChatSummary>> = activeDirectory
        .map { it?.listed(filter.chatList()).orEmpty().filter { chat -> filter.matchesKind(chat.kind) } }
        .distinctUntilChanged()

    fun observeChat(id: ChatId): Flow<ChatSummary?> = activeDirectory
        .map { it?.chats?.get(id)?.summary }
        .distinctUntilChanged()

    fun observeFolders(): Flow<ChatFolders> = activeDirectory
        .map { it?.folders ?: ChatFolders() }
        .distinctUntilChanged()

    fun observeFolder(id: Long): Flow<List<ChatSummary>> = activeDirectory
        .map { it?.listed(TdChatList.Folder(id)).orEmpty() }
        .distinctUntilChanged()

    suspend fun refresh(filter: ChatFilter = ChatFilter.ALL): Outcome<Unit> = refreshList(filter.chatList())

    suspend fun refreshFolder(id: Long): Outcome<Unit> = refreshList(TdChatList.Folder(id))

    suspend fun loadMore(filter: ChatFilter): Outcome<Boolean> = loadList(filter.chatList())

    suspend fun loadMoreInFolder(id: Long): Outcome<Boolean> = loadList(TdChatList.Folder(id))

    private suspend fun refreshList(list: TdChatList): Outcome<Unit> {
        val key = activeKey()
        return requests.withLock {
            if (!isCurrent(key)) return@withLock Outcome.Success(Unit)
            restoreFolderCatalog(key)
            when (val page = readPage(list, key)) {
                is Outcome.Failure -> page
                is Outcome.Success -> {
                    if (page.value || !isCurrent(key)) return@withLock Outcome.Success(Unit)
                    when (val loaded = requestMore(list, key)) {
                        is Outcome.Failure -> loaded
                        is Outcome.Success -> Outcome.Success(Unit)
                    }
                }
            }
        }
    }

    private suspend fun loadList(list: TdChatList): Outcome<Boolean> {
        val key = activeKey()
        return requests.withLock { requestMore(list, key) }
    }

    private suspend fun requestMore(list: TdChatList, key: SessionKey): Outcome<Boolean> {
        if (!isCurrent(key)) return Outcome.Success(false)
        val result = session.request(listRequest("loadChats", list))
        return when {
            result is Outcome.Success -> when (val page = readPage(list, key)) {
                is Outcome.Failure -> page
                is Outcome.Success -> Outcome.Success(true)
            }
            result is Outcome.Failure && result.error !is AppError.NotFound -> result
            else -> Outcome.Success(false)
        }
    }

    private suspend fun readPage(list: TdChatList, key: SessionKey): Outcome<Boolean> {
        if (!isCurrent(key)) return Outcome.Success(false)
        return when (val page = session.request(listRequest("getChats", list))) {
            is Outcome.Failure -> page
            is Outcome.Success -> {
                val ids = page.value.array("chat_ids").orEmpty().mapNotNull { (it as? JsonPrimitive)?.longOrNull }
                ids.forEach { id -> cacheChat(ChatId(id), key) }
                Outcome.Success(ids.isNotEmpty())
            }
        }
    }

    private suspend fun cacheChat(id: ChatId, key: SessionKey) {
        if (!isCurrent(key) || id in cache.value.chats) return
        val chat = fetchChat(id) ?: return
        change(key) { directory ->
            if (id in directory.chats) directory else directory.copy(chats = directory.chats + (id to chat))
        }
    }

    private suspend fun fetchChat(id: ChatId): ListedChat? {
        val response = session.request(TdJson.request("getChat") { put("chat_id", id.value) })
        return (response as? Outcome.Success)?.value?.let(ListedChat::fromJson)
    }

    private suspend fun restoreFolderCatalog(key: SessionKey) {
        if (cache.value.folders != null || !isCurrent(key)) return
        // The singleton may subscribe after TDLib has sent its first folder update.
        val result = session.request(TdJson.request("getCurrentState"))
        val updates = (result as? Outcome.Success)?.value ?: return
        val snapshot = updates.objects("updates").lastOrNull { it.type() == "updateChatFolders" }
        val catalog = snapshot?.folderCatalog() ?: ChatFolders()
        change(key) { directory ->
            if (directory.folders != null) directory else directory.copy(folders = catalog)
        }
    }

    private fun handleUpdate(update: JsonObject) {
        val key = activeKey()
        change(key) { directory ->
            when (update.type()) {
                "updateChatFolders" -> directory.withFolders(update.folderCatalog())
                "updateNewChat" -> {
                    val chat = update.obj("chat")?.let(ListedChat::fromJson) ?: return@change directory
                    directory.copy(chats = directory.chats + (chat.summary.id to chat))
                }
                else -> directory.updateChat(update)
            }
        }
    }

    private fun activeKey(): SessionKey = cache.updateAndGet { it.forAccount(session.account.value?.id) }.key

    private fun isCurrent(key: SessionKey): Boolean = activeKey() === key

    private fun change(key: SessionKey, transform: (ChatDirectory) -> ChatDirectory) {
        cache.update { current ->
            val directory = current.forAccount(session.account.value?.id)
            if (directory.key === key) transform(directory) else directory
        }
    }

    private fun listRequest(name: String, list: TdChatList): JsonObject = TdJson.request(name) {
        put("chat_list", list.toJson())
        put("limit", PAGE_SIZE)
    }

    private class SessionKey

    private data class ChatDirectory(
        val key: SessionKey = SessionKey(),
        val account: AccountId? = null,
        val chats: Map<ChatId, ListedChat> = emptyMap(),
        val folders: ChatFolders? = null
    ) {
        // Authorization Ready can precede getMe for a new client. Keep work from that client
        // when its id first arrives. Closing or switching a known client drops the generation.
        fun forAccount(active: AccountId?): ChatDirectory = when {
            account == active -> this
            account == null -> copy(account = active)
            else -> ChatDirectory(account = active)
        }

        fun listed(list: TdChatList): List<ChatSummary> {
            if (list is TdChatList.Folder && folders?.folders.orEmpty().none { it.id == list.id }) return emptyList()
            return chats.values.filter { list in it.orders }
                .sortedWith(
                    compareByDescending<ListedChat> { it.orders[list] }
                        .thenByDescending { it.summary.id.value }
                )
                .map { it.summary }
        }

        fun updateChat(update: JsonObject): ChatDirectory {
            val id = update.long("chat_id")?.let(::ChatId) ?: return this
            val chat = chats[id] ?: return this
            val next = chat.update(update)
            return if (next == chat) this else copy(chats = chats + (id to next))
        }

        fun withFolders(next: ChatFolders): ChatDirectory {
            val nextIds = next.folders.map { it.id }.toSet()
            val removed = folders?.folders.orEmpty().filter { it.id !in nextIds }
                .map { TdChatList.Folder(it.id) }.toSet()
            val remaining = if (removed.isEmpty()) {
                chats
            } else {
                chats.mapValues { (_, chat) ->
                    chat.withOrders(chat.orders - removed)
                }
            }
            return copy(folders = next, chats = remaining)
        }
    }

    private companion object {
        const val PAGE_SIZE = 100
    }
}
