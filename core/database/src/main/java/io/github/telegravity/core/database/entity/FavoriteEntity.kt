package io.github.telegravity.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import io.github.telegravity.core.model.AccountId
import io.github.telegravity.core.model.ChatId
import io.github.telegravity.core.model.FavoriteKey
import io.github.telegravity.core.model.MessageId

@Entity(
    tableName = "favorites",
    primaryKeys = ["account_id", "chat_id", "message_id"]
)
data class FavoriteEntity(
    @ColumnInfo(name = "account_id") val accountId: Long,
    @ColumnInfo(name = "chat_id") val chatId: Long,
    @ColumnInfo(name = "message_id") val messageId: Long,
    @ColumnInfo(name = "added_at") val addedAtEpochMs: Long
) {
    fun toKey(): FavoriteKey = FavoriteKey(
        accountId = AccountId(accountId),
        chatId = ChatId(chatId),
        messageId = MessageId(messageId)
    )

    companion object {
        fun from(key: FavoriteKey, addedAtEpochMs: Long): FavoriteEntity = FavoriteEntity(
            accountId = key.accountId.value,
            chatId = key.chatId.value,
            messageId = key.messageId.value,
            addedAtEpochMs = addedAtEpochMs
        )
    }
}
