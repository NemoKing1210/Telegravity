package io.github.telegravity.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import io.github.telegravity.core.model.AccountId
import io.github.telegravity.core.model.ChatId
import io.github.telegravity.core.model.MessageId
import io.github.telegravity.core.model.PlaybackProgress

@Entity(
    tableName = "playback_progress",
    primaryKeys = ["account_id", "chat_id", "message_id"],
    indices = [Index(value = ["account_id", "updated_at"])]
)
data class PlaybackProgressEntity(
    @ColumnInfo(name = "account_id") val accountId: Long,
    @ColumnInfo(name = "chat_id") val chatId: Long,
    @ColumnInfo(name = "message_id") val messageId: Long,
    @ColumnInfo(name = "position_ms") val positionMs: Long,
    @ColumnInfo(name = "duration_ms") val durationMs: Long,
    @ColumnInfo(name = "updated_at") val updatedAtEpochMs: Long,
    @ColumnInfo(defaultValue = "0") val completed: Boolean = false
) {
    fun toModel(): PlaybackProgress = PlaybackProgress(
        accountId = AccountId(accountId),
        chatId = ChatId(chatId),
        messageId = MessageId(messageId),
        positionMs = positionMs,
        durationMs = durationMs,
        updatedAtEpochMs = updatedAtEpochMs,
        completed = completed
    )

    companion object {
        fun fromModel(progress: PlaybackProgress): PlaybackProgressEntity = PlaybackProgressEntity(
            accountId = progress.accountId.value,
            chatId = progress.chatId.value,
            messageId = progress.messageId.value,
            positionMs = progress.positionMs,
            durationMs = progress.durationMs,
            updatedAtEpochMs = progress.updatedAtEpochMs,
            completed = progress.completed
        )
    }
}
