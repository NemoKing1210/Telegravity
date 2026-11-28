package io.github.telegravity.core.domain

import io.github.telegravity.core.model.ChatFilter
import io.github.telegravity.core.model.ChatId
import io.github.telegravity.core.model.ChatSummary
import io.github.telegravity.core.model.MediaItem
import io.github.telegravity.core.model.MessageId
import io.github.telegravity.core.model.MessageSummary
import kotlinx.coroutines.flow.Flow

interface ChatRepository {
    fun observeChats(filter: ChatFilter = ChatFilter.ALL): Flow<List<ChatSummary>>
    fun observeChat(id: ChatId): Flow<ChatSummary?>

    suspend fun refresh(filter: ChatFilter = ChatFilter.ALL): Outcome<Unit>
    suspend fun loadMore(filter: ChatFilter = ChatFilter.ALL): Outcome<Boolean>
}

interface MessageRepository {
    fun observeMessages(chatId: ChatId): Flow<List<MessageSummary>>
    fun observeMedia(chatId: ChatId): Flow<List<MediaItem>>

    suspend fun refresh(chatId: ChatId): Outcome<Unit>
    suspend fun loadOlder(chatId: ChatId): Outcome<Boolean>

    /**
     * Marks messages the timeline has shown as read. Only opening a conversation calls this;
     * browsing media, search results or a message detail never does, so reading never happens
     * behind the user's back.
     */
    suspend fun markRead(chatId: ChatId, messageIds: List<MessageId>): Outcome<Unit>

    /**
     * Full-text search across the chat history: it is not limited to the loaded page.
     * [mediaOnly] restricts the result to photo and video messages.
     */
    suspend fun search(chatId: ChatId, query: String, mediaOnly: Boolean): Outcome<List<MessageSummary>>
}
