package io.github.telegravity.core.data.chat

import io.github.telegravity.core.model.ChatFilter
import io.github.telegravity.core.model.ChatFolder
import io.github.telegravity.core.model.ChatFolders
import io.github.telegravity.core.model.ChatSummary
import io.github.telegravity.core.telegram.json.TdJson.boolean
import io.github.telegravity.core.telegram.json.TdJson.int
import io.github.telegravity.core.telegram.json.TdJson.long
import io.github.telegravity.core.telegram.json.TdJson.obj
import io.github.telegravity.core.telegram.json.TdJson.objects
import io.github.telegravity.core.telegram.json.TdJson.string
import io.github.telegravity.core.telegram.json.TdJson.type
import io.github.telegravity.core.telegram.mapper.TdChatMapper
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

internal sealed interface TdChatList {
    data object Main : TdChatList
    data object Archive : TdChatList
    data class Folder(val id: Long) : TdChatList

    fun toJson(): JsonObject = buildJsonObject {
        when (val list = this@TdChatList) {
            Main -> put("@type", "chatListMain")
            Archive -> put("@type", "chatListArchive")
            is Folder -> {
                put("@type", "chatListFolder")
                put("chat_folder_id", list.id)
            }
        }
    }
}

internal fun ChatFilter.chatList(): TdChatList =
    if (this == ChatFilter.ARCHIVED) TdChatList.Archive else TdChatList.Main

internal fun JsonObject.folderCatalog(): ChatFolders {
    val folders = objects("chat_folders").mapNotNull { folder ->
        val id = folder.int("id")?.toLong() ?: return@mapNotNull null
        val title = folder.obj("name")?.obj("text")?.string("text") ?: return@mapNotNull null
        ChatFolder(id, title)
    }.distinctBy { it.id }
    return ChatFolders(folders, (int("main_chat_list_position") ?: 0).coerceIn(0, folders.size))
}

internal data class ListedChat(
    val summary: ChatSummary,
    val orders: Map<TdChatList, Long>
) {
    fun update(update: JsonObject): ListedChat = when (update.type()) {
        "updateChatTitle" -> copy(summary = summary.copy(title = update.string("title") ?: summary.title))
        "updateChatReadInbox" -> copy(
            summary = summary.copy(unreadCount = update.int("unread_count") ?: summary.unreadCount)
        )
        "updateChatIsMarkedAsUnread" -> copy(
            summary = summary.copy(isMarkedUnread = update.boolean("is_marked_as_unread") == true)
        )
        "updateChatLastMessage", "updateChatDraftMessage" -> updatePositions(update)
        "updateChatPosition" -> updatePosition(update)
        "updateChatAddedToList", "updateChatRemovedFromList" -> updateMembership(update)
        else -> this
    }

    private fun updatePosition(update: JsonObject): ListedChat {
        val (list, order) = update.obj("position")?.position() ?: return this
        return withOrders(if (order == 0L) orders - list else orders + (list to order))
    }

    private fun updateMembership(update: JsonObject): ListedChat {
        val list = update.obj("chat_list")?.chatList() ?: return this
        if (update.type() == "updateChatRemovedFromList") return withOrders(orders - list)
        return if (list in orders) this else withOrders(orders + (list to UNORDERED))
    }

    private fun updatePositions(update: JsonObject): ListedChat {
        val position = if ("positions" in update) withOrders(update.positions()) else this
        if (update.type() != "updateChatLastMessage") return position
        val date = update.obj("last_message")?.long("date")?.times(1000L)
        return position.copy(summary = position.summary.copy(lastMessageAtEpochMs = date))
    }

    fun withOrders(next: Map<TdChatList, Long>): ListedChat =
        copy(summary = summary.copy(isArchived = TdChatList.Archive in next), orders = next)

    companion object {
        private const val UNORDERED = 0L

        fun fromJson(chat: JsonObject): ListedChat? {
            val summary = TdChatMapper.map(chat) ?: return null
            val knownLists = chat.objects("chat_lists").mapNotNull { it.chatList() }.associateWith { UNORDERED }
            return ListedChat(summary, knownLists + chat.positions())
        }
    }
}

private fun JsonObject.chatList(): TdChatList? = when (type()) {
    "chatListMain" -> TdChatList.Main
    "chatListArchive" -> TdChatList.Archive
    "chatListFolder" -> int("chat_folder_id")?.let { TdChatList.Folder(it.toLong()) }
    else -> null
}

private fun JsonObject.position(): Pair<TdChatList, Long>? {
    val list = obj("list")?.chatList() ?: return null
    val order = long("order") ?: return null
    return list to order
}

private fun JsonObject.positions(): Map<TdChatList, Long> =
    objects("positions").mapNotNull { it.position() }.filter { it.second != 0L }.toMap()
