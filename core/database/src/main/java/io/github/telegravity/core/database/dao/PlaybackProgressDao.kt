package io.github.telegravity.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import io.github.telegravity.core.database.entity.PlaybackProgressEntity
import io.github.telegravity.core.model.PlaybackProgressRules
import kotlinx.coroutines.flow.Flow

@Dao
interface PlaybackProgressDao {
    @Query(
        "SELECT * FROM playback_progress " +
            "WHERE account_id = :accountId AND chat_id = :chatId AND message_id = :messageId"
    )
    suspend fun find(accountId: Long, chatId: Long, messageId: Long): PlaybackProgressEntity?

    @Query(
        "SELECT * FROM playback_progress " +
            "WHERE account_id = :accountId AND chat_id = :chatId AND message_id = :messageId"
    )
    fun observe(accountId: Long, chatId: Long, messageId: Long): Flow<PlaybackProgressEntity?>

    @Query(
        "SELECT * FROM playback_progress WHERE account_id = :accountId " +
            "ORDER BY updated_at DESC LIMIT :limit"
    )
    fun observeRecent(accountId: Long, limit: Int): Flow<List<PlaybackProgressEntity>>

    @Query(
        "SELECT * FROM playback_progress WHERE account_id = :accountId AND chat_id = :chatId ORDER BY message_id"
    )
    fun observeForChat(accountId: Long, chatId: Long): Flow<List<PlaybackProgressEntity>>

    @Query(
        "SELECT * FROM playback_progress WHERE account_id = :accountId AND chat_id IN (:chatIds) " +
            "AND completed = 0 AND position_ms > 0 " +
            "AND (duration_ms <= 0 OR CAST(position_ms AS REAL) / duration_ms < :completion) " +
            "ORDER BY updated_at DESC LIMIT :limit"
    )
    fun observeResumable(
        accountId: Long,
        chatIds: List<Long>,
        completion: Double,
        limit: Int
    ): Flow<List<PlaybackProgressEntity>>

    @Upsert
    suspend fun upsert(entity: PlaybackProgressEntity)

    @Transaction
    suspend fun saveProgress(entity: PlaybackProgressEntity) {
        val previous = find(entity.accountId, entity.chatId, entity.messageId)
        if (previous != null && PlaybackProgressRules.isCompleted(previous.toModel())) return
        val completed = PlaybackProgressRules.isCompleted(entity.toModel())
        if (!completed && previous != null && previous.updatedAtEpochMs > entity.updatedAtEpochMs) return
        upsert(entity.copy(completed = completed))
    }

    @Query("DELETE FROM playback_progress WHERE account_id = :accountId")
    suspend fun clearAccount(accountId: Long)
}
