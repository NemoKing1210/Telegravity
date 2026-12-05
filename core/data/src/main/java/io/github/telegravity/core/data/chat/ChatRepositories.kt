package io.github.telegravity.core.data.chat

import io.github.telegravity.core.domain.ChatRepository
import io.github.telegravity.core.domain.MessageRepository
import io.github.telegravity.core.domain.Outcome
import io.github.telegravity.core.model.AccountId
import io.github.telegravity.core.model.ChatFilter
import io.github.telegravity.core.model.ChatFolders
import io.github.telegravity.core.model.ChatId
import io.github.telegravity.core.model.ChatSummary
import io.github.telegravity.core.model.MediaItem
import io.github.telegravity.core.model.MessageId
import io.github.telegravity.core.model.MessageSummary
import io.github.telegravity.core.telegram.mapper.TdMessageMapper
import io.github.telegravity.core.telegram.session.TelegramSession
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

@Singleton
class ChatRepositoryImpl @Inject constructor(
    private val store: ChatStore
) : ChatRepository {
    override fun observeChats(filter: ChatFilter): Flow<List<ChatSummary>> = store.observe(filter)

    override fun observeChat(id: ChatId): Flow<ChatSummary?> = store.observeChat(id)

    override suspend fun refresh(filter: ChatFilter): Outcome<Unit> = store.refresh(filter)

    override suspend fun loadMore(filter: ChatFilter): Outcome<Boolean> = store.loadMore(filter)

    override fun observeFolders(): Flow<ChatFolders> = store.observeFolders()

    override fun observeFolder(id: Long): Flow<List<ChatSummary>> = store.observeFolder(id)

    override suspend fun refreshFolder(id: Long): Outcome<Unit> = store.refreshFolder(id)

    override suspend fun loadMoreInFolder(id: Long): Outcome<Boolean> = store.loadMoreInFolder(id)
}

@Singleton
class MessageRepositoryImpl @Inject constructor(
    private val store: MessageStore,
    private val session: TelegramSession
) : MessageRepository {
    private val accountId = session.account.map { it?.id ?: AccountId.Unknown }

    override fun observeMessages(chatId: ChatId): Flow<List<MessageSummary>> =
        combine(store.observe(chatId), accountId) { messages, account ->
            messages.mapNotNull { TdMessageMapper.map(it, account) }
        }

    override fun observeMedia(chatId: ChatId): Flow<List<MediaItem>> =
        observeMessages(chatId).map { messages -> messages.flatMap { it.media } }

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeRecentCachedMedia(chatIds: Set<ChatId>, limit: Int): Flow<List<MediaItem>> =
        accountId.distinctUntilChanged().flatMapLatest { account ->
            if (account == AccountId.Unknown || chatIds.isEmpty()) {
                flowOf(emptyList())
            } else {
                store.observeRecentCachedMedia(chatIds, account, limit)
            }
        }

    override suspend fun refresh(chatId: ChatId): Outcome<Unit> = store.refresh(chatId)

    override suspend fun loadOlder(chatId: ChatId): Outcome<Boolean> = store.loadOlder(chatId)

    override suspend fun markRead(chatId: ChatId, messageIds: List<MessageId>): Outcome<Unit> =
        store.markRead(chatId, messageIds)

    override suspend fun search(chatId: ChatId, query: String, mediaOnly: Boolean): Outcome<List<MessageSummary>> {
        val account = session.account.value?.id ?: AccountId.Unknown
        return when (val result = store.search(chatId, query, mediaOnly)) {
            is Outcome.Failure -> result
            is Outcome.Success -> Outcome.Success(result.value.mapNotNull { TdMessageMapper.map(it, account) })
        }
    }
}
