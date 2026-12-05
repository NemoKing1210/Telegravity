package io.github.telegravity.core.data.library

import io.github.telegravity.core.database.dao.FavoriteDao
import io.github.telegravity.core.database.dao.PlaybackProgressDao
import io.github.telegravity.core.database.entity.FavoriteEntity
import io.github.telegravity.core.database.entity.PlaybackProgressEntity
import io.github.telegravity.core.domain.FavoritesRepository
import io.github.telegravity.core.domain.PlaybackProgressRepository
import io.github.telegravity.core.model.AccountId
import io.github.telegravity.core.model.ChatId
import io.github.telegravity.core.model.FavoriteKey
import io.github.telegravity.core.model.MediaKey
import io.github.telegravity.core.model.PlaybackProgress
import io.github.telegravity.core.model.PlaybackProgressRules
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
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

@Singleton
class PlaybackProgressRepositoryImpl @Inject constructor(
    private val dao: PlaybackProgressDao,
    private val session: TelegramSession
) : PlaybackProgressRepository {
    private val account = session.account.map { it?.id ?: AccountId.Unknown }
    private val mutations = Mutex()

    override fun observe(key: MediaKey): Flow<PlaybackProgress?> = dao.observe(
        accountId = key.accountId.value,
        chatId = key.chatId.value,
        messageId = key.messageId.value
    ).map { it?.toModel() }

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeForChat(chatId: ChatId): Flow<List<PlaybackProgress>> =
        account.distinctUntilChanged().flatMapLatest { id ->
            if (id == AccountId.Unknown) flowOf(emptyList()) else dao.observeForChat(id.value, chatId.value)
        }.distinctUntilChanged().map { entries -> entries.map(PlaybackProgressEntity::toModel) }

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeRecent(limit: Int): Flow<List<PlaybackProgress>> =
        account.flatMapLatest { id -> dao.observeRecent(id.value, limit) }
            .map { entities -> entities.map(PlaybackProgressEntity::toModel) }

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeResumable(chatIds: Set<ChatId>, limit: Int): Flow<List<PlaybackProgress>> {
        if (chatIds.isEmpty() || limit <= 0) return flowOf(emptyList())
        val batches = chatIds.map { it.value }.chunked(RESUME_CHAT_BATCH_SIZE)
        return account.flatMapLatest { id ->
            val completion = PlaybackProgressRules.COMPLETED_FRACTION.toDouble()
            combine(batches.map { dao.observeResumable(id.value, it, completion, limit) }) { pages ->
                pages.asSequence().flatMap { it.asSequence() }
                    .sortedByDescending { it.updatedAtEpochMs }
                    .take(limit)
                    .map(PlaybackProgressEntity::toModel)
                    .toList()
            }
        }
    }

    override suspend fun save(progress: PlaybackProgress) = mutations.withLock {
        if (session.account.value?.id == progress.accountId) {
            dao.saveProgress(PlaybackProgressEntity.fromModel(progress))
        }
    }

    override suspend fun clear(accountId: AccountId) = mutations.withLock {
        dao.clearAccount(accountId.value)
    }

    private companion object {
        const val RESUME_CHAT_BATCH_SIZE = 500
    }
}

@Singleton
class FavoritesRepositoryImpl @Inject constructor(
    private val dao: FavoriteDao
) : FavoritesRepository {
    override fun observe(accountId: AccountId): Flow<Set<MediaKey>> =
        dao.observeAccount(accountId.value).map { entities ->
            entities.map { entity ->
                val key = entity.toKey()
                MediaKey(key.accountId, key.chatId, key.messageId)
            }.toSet()
        }

    override fun isFavorite(key: MediaKey): Flow<Boolean> {
        val favorite = FavoriteKey(key.accountId, key.chatId, key.messageId)
        return dao.observeIsFavorite(favorite.accountId.value, favorite.chatId.value, favorite.messageId.value)
    }

    override suspend fun setFavorite(key: MediaKey, favorite: Boolean) {
        val entity = FavoriteEntity.from(
            FavoriteKey(key.accountId, key.chatId, key.messageId),
            System.currentTimeMillis()
        )
        if (favorite) {
            dao.upsert(entity)
        } else {
            dao.delete(entity.accountId, entity.chatId, entity.messageId)
        }
    }

    override suspend fun clear(accountId: AccountId) {
        dao.clearAccount(accountId.value)
    }
}
