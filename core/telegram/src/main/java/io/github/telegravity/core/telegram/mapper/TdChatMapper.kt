package io.github.telegravity.core.telegram.mapper

import io.github.telegravity.core.model.ChatId
import io.github.telegravity.core.model.ChatKind
import io.github.telegravity.core.model.ChatSummary
import io.github.telegravity.core.telegram.json.TdJson.boolean
import io.github.telegravity.core.telegram.json.TdJson.int
import io.github.telegravity.core.telegram.json.TdJson.long
import io.github.telegravity.core.telegram.json.TdJson.obj
import io.github.telegravity.core.telegram.json.TdJson.objects
import io.github.telegravity.core.telegram.json.TdJson.string
import io.github.telegravity.core.telegram.json.TdJson.type
import kotlinx.serialization.json.JsonObject

object TdChatMapper {
    fun map(chat: JsonObject): ChatSummary? {
        val id = chat.long("id") ?: return null
        val type = chat.obj("type")
        val kind = when (type?.type()) {
            "chatTypePrivate" -> ChatKind.PRIVATE
            "chatTypeBasicGroup" -> ChatKind.GROUP
            "chatTypeSecret" -> ChatKind.PRIVATE
            "chatTypeSupergroup" -> if (type.boolean("is_channel") == true) ChatKind.CHANNEL else ChatKind.GROUP
            else -> ChatKind.UNKNOWN
        }
        val lastMessage = chat.obj("last_message")
        val archived = chat.objects("chat_lists").any { it.type() == "chatListArchive" }
        return ChatSummary(
            id = ChatId(id),
            title = chat.string("title") ?: "Untitled chat",
            kind = kind,
            unreadCount = chat.int("unread_count") ?: 0,
            lastMessageAtEpochMs = lastMessage?.long("date")?.times(1000L),
            photoFileId = chat.obj("photo")?.obj("small")?.int("id"),
            isArchived = archived,
            isMarkedUnread = chat.boolean("is_marked_as_unread") == true
        )
    }
}
