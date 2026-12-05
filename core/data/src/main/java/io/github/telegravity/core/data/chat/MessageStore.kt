package io.github.telegravity.core.data.chat

import io.github.telegravity.core.domain.Outcome
import io.github.telegravity.core.model.AccountId
import io.github.telegravity.core.model.ChatId
import io.github.telegravity.core.model.MediaItem
import io.github.telegravity.core.model.MediaKey
import io.github.telegravity.core.model.MessageId
import io.github.telegravity.core.telegram.json.TdJson
import io.github.telegravity.core.telegram.json.TdJson.array
import io.github.telegravity.core.telegram.json.TdJson.boolean
import io.github.telegravity.core.telegram.json.TdJson.long
import io.github.telegravity.core.telegram.json.TdJson.obj
import io.github.telegravity.core.telegram.json.TdJson.objects
import io.github.telegravity.core.telegram.json.TdJson.type
import io.github.telegravity.core.telegram.mapper.TdMessageMapper
import io.github.telegravity.core.telegram.session.TelegramSession
import java.util.PriorityQueue
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put

/**
 * Raw history cache for chats that have been opened. Messages stay as TDLib JSON objects so
 * edits and deletions can be applied without inventing model updates.
 */
@Singleton
class MessageStore @Inject constructor(
    private val session: TelegramSession
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val raw = MutableStateFlow(CachedHistory())
    private val activeHistory = combine(raw, session.account) { history, account ->
        history.forAccount(account?.id)
    }
    private val protectedChats = MutableStateFlow<Set<ChatId>>(emptySet())

    init {
        scope.launch { session.updates.collect(::handleUpdate) }
    }

    /** Drops every cached page; the ids belong to the account that is being stopped. */
    fun reset() {
        raw.value = CachedHistory()
        protectedChats.value = emptySet()
    }

    fun observe(chatId: ChatId): Flow<List<JsonObject>> = activeHistory.map { chats ->
        chats[chatId].orEmpty().values.sortedByDescending { it.long("id") ?: 0L }
    }

    fun observeMessage(chatId: ChatId, messageId: MessageId): Flow<JsonObject?> =
        activeHistory.map { it[chatId]?.get(messageId.value) }.distinctUntilChanged()

    fun observePreviewAllowed(chatId: ChatId): Flow<Boolean> =
        protectedChats.map { chatId !in it }.distinctUntilChanged()

    fun observeRecentCachedMedia(chatIds: Set<ChatId>, account: AccountId, limit: Int): Flow<List<MediaItem>> =
        combine(raw, protectedChats) { history, protected ->
            history.forAccount(account).filterKeys { it in chatIds && it !in protected }
        }.distinctUntilChanged().map { chats ->
            val candidates = chats.values.asSequence().flatMap { it.values.asSequence() }.filter(::isBrowsableMedia)
            selectRecentMessages(candidates, limit).flatMap { TdMessageMapper.map(it, account)?.media.orEmpty() }
        }.flowOn(Dispatchers.Default).distinctUntilChanged()

    fun observeSavableFavorites(keys: Set<MediaKey>): Flow<Set<MediaKey>> =
        combine(activeHistory, protectedChats) { chats, protected ->
            keys.filterTo(mutableSetOf()) { key ->
                val message = chats[key.chatId]?.get(key.messageId.value)
                key.chatId !in protected && message != null && message.boolean("can_be_saved") != false
            }
        }.distinctUntilChanged()

    suspend fun refresh(chatId: ChatId): Outcome<Unit> = fetch(chatId, fromMessageId = 0L)

    suspend fun loadOlder(chatId: ChatId): Outcome<Boolean> {
        val account = session.account.value?.id
        val current = raw.value.forAccount(account)[chatId].orEmpty()
        if (current.isEmpty()) {
            val initial = refresh(chatId)
            return if (initial is Outcome.Failure) initial else Outcome.Success(false)
        }
        val before = current.size
        val result = fetch(chatId, fromMessageId = current.keys.min())
        if (result is Outcome.Failure) {
            return result
        }
        return Outcome.Success(raw.value.forAccount(account)[chatId].orEmpty().size > before)
    }

    /**
     * Full-text search through TDLib. Results are not merged into [observe]: the timeline only
     * shows the contiguous cached page, while search can reach the whole history.
     */
    suspend fun search(chatId: ChatId, query: String, mediaOnly: Boolean): Outcome<List<JsonObject>> {
        val filter = if (mediaOnly) {
            buildJsonObject { put("@type", "searchMessagesFilterPhotoAndVideo") }
        } else {
            JsonNull
        }
        val result = session.request(
            TdJson.request("searchChatMessages") {
                put("chat_id", chatId.value)
                put("topic_id", JsonNull)
                put("query", query)
                put("sender_id", JsonNull)
                put("from_message_id", 0L)
                put("offset", 0)
                put("limit", SEARCH_LIMIT)
                put("filter", filter)
            }
        )
        return when (result) {
            is Outcome.Failure -> result
            is Outcome.Success -> Outcome.Success(result.value.objects("messages"))
        }
    }

    /** Returns the cached message or asks TDLib for it, for media that is outside the page. */
    suspend fun findMessage(chatId: ChatId, messageId: MessageId, cacheResult: Boolean = true): JsonObject? {
        val account = session.account.value?.id
        raw.value.forAccount(account)[chatId]?.get(messageId.value)?.let { return it }
        val message = when (
            val result = session.request(
                TdJson.request("getMessage") {
                    put("chat_id", chatId.value)
                    put("message_id", messageId.value)
                }
            )
        ) {
            is Outcome.Failure -> return null
            is Outcome.Success -> result.value
        }
        if (session.account.value?.id != account) return null
        if (cacheResult) store(chatId, listOf(message), account)
        return message
    }

    /**
     * Marks the shown messages as read through `viewMessages` (verified against the pinned
     * `td_api.tl`). `force_read = false` lets TDLib apply its open-chat rules, and the history
     * source keeps read receipts attributed to the timeline.
     */
    suspend fun markRead(chatId: ChatId, messageIds: List<MessageId>): Outcome<Unit> {
        if (messageIds.isEmpty()) {
            return Outcome.Success(Unit)
        }
        val result = session.request(
            TdJson.request("viewMessages") {
                put("chat_id", chatId.value)
                put(
                    "message_ids",
                    buildJsonArray { messageIds.forEach { id -> add(JsonPrimitive(id.value)) } }
                )
                put("source", buildJsonObject { put("@type", "messageSourceChatHistory") })
                put("force_read", false)
            }
        )
        return when (result) {
            is Outcome.Failure -> result
            is Outcome.Success -> Outcome.Success(Unit)
        }
    }

    private suspend fun fetch(chatId: ChatId, fromMessageId: Long): Outcome<Unit> {
        val account = session.account.value?.id
        val page = when (
            val result = session.request(
                TdJson.request("getChatHistory") {
                    put("chat_id", chatId.value)
                    put("from_message_id", fromMessageId)
                    put("offset", 0)
                    put("limit", PAGE_SIZE)
                    put("only_local", false)
                }
            )
        ) {
            is Outcome.Failure -> return result
            is Outcome.Success -> result.value
        }
        store(chatId, page.objects("messages"), account)
        return Outcome.Success(Unit)
    }

    private fun store(chatId: ChatId, messages: List<JsonObject>, account: AccountId?) {
        val mapped = messages.mapNotNull { message -> message.long("id")?.let { it to message } }.toMap()
        if (mapped.isEmpty()) {
            return
        }
        raw.update { history ->
            if (session.account.value?.id != account) return@update history
            val chats = history.forAccount(account)
            val existing = chats[chatId].orEmpty()
            CachedHistory(account, chats + (chatId to (existing + mapped)))
        }
    }

    private fun handleUpdate(update: JsonObject) {
        when (update.type()) {
            "updateNewMessage" -> append(update.obj("message"))
            "updateNewChat" -> update.obj("chat")?.let { updateProtection(it.long("id"), it) }
            "updateMessageContent" -> updateContent(update)
            "updateDeleteMessages" -> deleteMessages(update)
            "updateChatHasProtectedContent" -> updateProtection(update.long("chat_id"), update)
        }
    }

    private fun updateProtection(id: Long?, source: JsonObject) {
        val chatId = ChatId(id ?: return)
        val protected = source.boolean("has_protected_content") ?: return
        protectedChats.update { if (protected) it + chatId else it - chatId }
    }

    private fun append(message: JsonObject?) {
        val chatId = message?.long("chat_id") ?: return
        val id = message.long("id") ?: return
        val key = ChatId(chatId)
        raw.update { history ->
            val chat = history.forAccount(session.account.value?.id)[key] ?: return@update history
            history.copy(chats = history.chats + (key to (chat + (id to message))))
        }
    }

    private fun updateContent(update: JsonObject) {
        val chatId = update.long("chat_id") ?: return
        val messageId = update.long("message_id") ?: return
        val content = update.obj("new_content") ?: return
        raw.update { history ->
            val chat = history.forAccount(session.account.value?.id)[ChatId(chatId)] ?: return@update history
            val message = chat[messageId] ?: return@update history
            val updated = JsonObject(message + ("content" to content))
            history.copy(chats = history.chats + (ChatId(chatId) to (chat + (messageId to updated))))
        }
    }

    private fun deleteMessages(update: JsonObject) {
        val chatId = update.long("chat_id") ?: return
        val ids = update.array("message_ids").orEmpty()
            .mapNotNull { runCatching { it.jsonPrimitive.longOrNull }.getOrNull() }
            .toSet()
        if (ids.isEmpty()) {
            return
        }
        raw.update { history ->
            val chat = history.forAccount(session.account.value?.id)[ChatId(chatId)] ?: return@update history
            history.copy(chats = history.chats + (ChatId(chatId) to (chat - ids)))
        }
    }

    private companion object {
        const val PAGE_SIZE = 50
        const val SEARCH_LIMIT = 50
    }
}

private data class CachedHistory(
    val account: AccountId? = null,
    val chats: Map<ChatId, Map<Long, JsonObject>> = emptyMap()
) {
    fun forAccount(active: AccountId?): Map<ChatId, Map<Long, JsonObject>> =
        if (account == active) chats else emptyMap()
}

private fun isBrowsableMedia(message: JsonObject): Boolean {
    val content = message.obj("content") ?: return false
    return content.type() in browsableMediaTypes && message.boolean("can_be_saved") != false &&
        content.boolean("is_secret") != true && content.boolean("has_spoiler") != true
}

private val recentMediaOrder = compareByDescending<JsonObject> { it.long("date") ?: 0L }
    .thenByDescending { it.long("id") }

private fun selectRecentMessages(candidates: Sequence<JsonObject>, limit: Int): List<JsonObject> {
    if (limit <= 0) return emptyList()
    val newest = PriorityQueue<JsonObject>(recentMediaOrder.reversed())
    candidates.forEach { message ->
        if (newest.size < limit) {
            newest.add(message)
        } else if (recentMediaOrder.compare(message, newest.peek()) < 0) {
            newest.poll()
            newest.add(message)
        }
    }
    return newest.sortedWith(recentMediaOrder)
}

private val browsableMediaTypes = setOf(
    "messagePhoto",
    "messageVideo",
    "messageAnimation",
    "messageAudio",
    "messageDocument"
)
