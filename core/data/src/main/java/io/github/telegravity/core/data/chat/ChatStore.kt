package io.github.telegravity.core.data.chat

import io.github.telegravity.core.domain.Outcome
import io.github.telegravity.core.model.ChatFilter
import io.github.telegravity.core.model.ChatId
import io.github.telegravity.core.model.ChatKind
import io.github.telegravity.core.model.ChatSummary
import io.github.telegravity.core.telegram.json.TdJson
import io.github.telegravity.core.telegram.json.TdJson.array
import io.github.telegravity.core.telegram.json.TdJson.boolean
import io.github.telegravity.core.telegram.json.TdJson.int
import io.github.telegravity.core.telegram.json.TdJson.long
import io.github.telegravity.core.telegram.json.TdJson.obj
import io.github.telegravity.core.telegram.json.TdJson.objects
import io.github.telegravity.core.telegram.json.TdJson.string
import io.github.telegravity.core.telegram.json.TdJson.type
import io.github.telegravity.core.telegram.mapper.TdChatMapper
import io.github.telegravity.core.telegram.session.TelegramSession
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put

/**
 * In-memory projection of the main chat list, kept current by TDLib updates. TDLib remains
 * the only source of truth; nothing here is persisted.
 */
@Singleton
class ChatStore @Inject constructor(
    private val session: TelegramSession
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val _chats = MutableStateFlow<Map<ChatId, ChatSummary>>(emptyMap())
    val chats: StateFlow<Map<ChatId, ChatSummary>> = _chats.asStateFlow()

    private var loadedOnce = false

    init {
        scope.launch { session.updates.collect(::handleUpdate) }
    }

    /**
     * Drops every projection. Called when the active account changes, because the cached chat
     * ids belong to the account that is being stopped.
     */
    fun reset() {
        _chats.value = emptyMap()
        loadedOnce = false
    }

    fun observe(filter: ChatFilter): Flow<List<ChatSummary>> = _chats.map { chats ->
        chats.values
            .filter { matchesFilter(it, filter) }
            .sortedWith(compareByDescending<ChatSummary> { it.lastMessageAtEpochMs ?: 0L }.thenBy { it.id.value })
    }

    suspend fun refresh(): Outcome<Unit> {
        for (list in chatLists()) {
            val page = when (val result = requestChats(list)) {
                is Outcome.Failure -> return result
                is Outcome.Success -> result.value
            }
            mergePage(page)
        }
        loadedOnce = true
        return Outcome.Success(Unit)
    }

    suspend fun loadMore(): Outcome<Boolean> {
        if (!loadedOnce) {
            val initial = refresh()
            if (initial is Outcome.Failure) {
                return initial
            }
        }
        val before = _chats.value.size
        for (list in chatLists()) {
            val loaded = session.request(
                TdJson.request("loadChats") {
                    put("chat_list", list)
                    put("limit", PAGE_SIZE)
                }
            )
            if (loaded is Outcome.Failure) {
                return loaded
            }
            val page = when (val result = requestChats(list)) {
                is Outcome.Failure -> return result
                is Outcome.Success -> result.value
            }
            mergePage(page)
        }
        return Outcome.Success(_chats.value.size > before)
    }

    private suspend fun requestChats(list: JsonObject): Outcome<JsonObject> = session.request(
        TdJson.request("getChats") {
            put("chat_list", list)
            put("limit", PAGE_SIZE)
        }
    )

    /**
     * `getChats` returns a page of chat ids; TDLib also announces each chat through
     * `updateNewChat`. Any id the store has not seen yet is fetched directly so a page is
     * never silently dropped.
     */
    private suspend fun mergePage(page: JsonObject) {
        merge(page.objects("chats").mapNotNull(TdChatMapper::map))
        val ids = page.array("chat_ids").orEmpty().mapNotNull { it as? JsonPrimitive }
            .mapNotNull { it.longOrNull }
        for (id in ids) {
            if (_chats.value.containsKey(ChatId(id))) {
                continue
            }
            val chat = session.request(TdJson.request("getChat") { put("chat_id", id) })
            if (chat is Outcome.Success) {
                TdChatMapper.map(chat.value)?.let { merge(listOf(it)) }
            }
        }
    }

    private fun merge(mapped: List<ChatSummary>) {
        _chats.update { current -> current + mapped.associateBy { it.id } }
    }

    private suspend fun handleUpdate(update: JsonObject) {
        when (update.type()) {
            "updateNewChat" -> update.obj("chat")?.let { chat ->
                TdChatMapper.map(chat)?.let { summary -> _chats.update { it + (summary.id to summary) } }
            }
            "updateChatTitle" -> updateChat(update) { it.copy(title = update.string("title") ?: it.title) }
            "updateChatReadInbox" -> updateChat(update) {
                it.copy(unreadCount = update.int("unread_count") ?: it.unreadCount)
            }
            "updateChatLastMessage" -> updateChat(update) {
                it.copy(lastMessageAtEpochMs = update.obj("last_message")?.long("date")?.times(1000L))
            }
            "updateChatIsMarkedAsUnread" -> updateChat(update) {
                val marked = update.boolean("is_marked_as_unread") == true
                it.copy(unreadCount = if (marked) maxOf(1, it.unreadCount) else it.unreadCount)
            }
        }
    }

    private fun updateChat(update: JsonObject, transform: (ChatSummary) -> ChatSummary) {
        val id = update.long("chat_id") ?: return
        _chats.update { chats ->
            val chat = chats[ChatId(id)] ?: return@update chats
            chats + (chat.id to transform(chat))
        }
    }

    private fun matchesFilter(chat: ChatSummary, filter: ChatFilter): Boolean = when (filter) {
        ChatFilter.ALL -> !chat.isArchived
        ChatFilter.ARCHIVED -> chat.isArchived
        ChatFilter.CHANNELS -> !chat.isArchived && chat.kind == ChatKind.CHANNEL
        ChatFilter.GROUPS -> !chat.isArchived && chat.kind == ChatKind.GROUP
        ChatFilter.PRIVATE ->
            !chat.isArchived && (chat.kind == ChatKind.PRIVATE || chat.kind == ChatKind.SAVED_MESSAGES)
    }

    /** TDLib keeps the main and archived chats in two separate lists. */
    private fun chatLists(): List<JsonObject> = listOf(
        buildJsonObject { put("@type", "chatListMain") },
        buildJsonObject { put("@type", "chatListArchive") }
    )

    private companion object {
        const val PAGE_SIZE = 100
    }
}
