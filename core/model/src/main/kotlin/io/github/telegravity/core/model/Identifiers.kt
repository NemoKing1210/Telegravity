package io.github.telegravity.core.model

/** Local identifier of a Telegram account. Zero until the authenticated user is known. */
@JvmInline
value class AccountId(val value: Long) {
    companion object {
        val Unknown = AccountId(0)
    }
}

@JvmInline
value class ChatId(val value: Long)

@JvmInline
value class MessageId(val value: Long)

/** Account-scoped identity of a downloadable Telegram file. */
data class MediaKey(
    val accountId: AccountId,
    val chatId: ChatId,
    val messageId: MessageId
)
