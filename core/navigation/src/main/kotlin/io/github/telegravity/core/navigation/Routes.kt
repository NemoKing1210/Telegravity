package io.github.telegravity.core.navigation

/**
 * Typed route contract for the conversation screen. Feature modules only produce and consume
 * these strings; the app module owns the actual `NavHost` registration.
 */
object ConversationRoute {
    const val CHAT_ID_ARG = "chatId"
    const val PATTERN = "conversation/{$CHAT_ID_ARG}"

    fun route(chatId: Long): String = "conversation/$chatId"
}

/** Typed route contract for the player. The account is resolved from the session at runtime. */
object PlayerRoute {
    const val CHAT_ID_ARG = "chatId"
    const val MESSAGE_ID_ARG = "messageId"
    const val GALLERY_ARG = "gallery"
    const val PATTERN = "player/{$CHAT_ID_ARG}/{$MESSAGE_ID_ARG}"
    const val GALLERY_PATTERN = "gallery/{$CHAT_ID_ARG}/{$MESSAGE_ID_ARG}"

    fun route(chatId: Long, messageId: Long): String = "player/$chatId/$messageId"

    fun gallery(chatId: Long, messageId: Long): String = "gallery/$chatId/$messageId"
}
