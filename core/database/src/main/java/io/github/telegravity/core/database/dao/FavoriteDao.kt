package io.github.telegravity.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import io.github.telegravity.core.database.entity.FavoriteEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface FavoriteDao {
    @Query(
        "SELECT EXISTS(SELECT 1 FROM favorites " +
            "WHERE account_id = :accountId AND chat_id = :chatId AND message_id = :messageId)"
    )
    suspend fun isFavorite(accountId: Long, chatId: Long, messageId: Long): Boolean

    @Query(
        "SELECT EXISTS(SELECT 1 FROM favorites " +
            "WHERE account_id = :accountId AND chat_id = :chatId AND message_id = :messageId)"
    )
    fun observeIsFavorite(accountId: Long, chatId: Long, messageId: Long): Flow<Boolean>

    @Query("SELECT * FROM favorites WHERE account_id = :accountId ORDER BY added_at DESC")
    fun observeAccount(accountId: Long): Flow<List<FavoriteEntity>>

    @Upsert
    suspend fun upsert(entity: FavoriteEntity)

    @Query(
        "DELETE FROM favorites " +
            "WHERE account_id = :accountId AND chat_id = :chatId AND message_id = :messageId"
    )
    suspend fun delete(accountId: Long, chatId: Long, messageId: Long)

    @Query("DELETE FROM favorites WHERE account_id = :accountId")
    suspend fun clearAccount(accountId: Long)
}
