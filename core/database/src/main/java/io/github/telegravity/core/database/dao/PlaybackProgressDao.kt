package io.github.telegravity.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import io.github.telegravity.core.database.entity.PlaybackProgressEntity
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

    @Upsert
    suspend fun upsert(entity: PlaybackProgressEntity)

    @Query("DELETE FROM playback_progress WHERE account_id = :accountId")
    suspend fun clearAccount(accountId: Long)
}
