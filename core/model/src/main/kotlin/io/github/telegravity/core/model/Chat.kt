package io.github.telegravity.core.model

enum class ChatKind {
    PRIVATE,
    GROUP,
    CHANNEL,
    SAVED_MESSAGES,
    UNKNOWN
}

data class ChatSummary(
    val id: ChatId,
    val title: String,
    val kind: ChatKind,
    val unreadCount: Int = 0,
    val lastMessageAtEpochMs: Long? = null,
    val photoFileId: Int? = null,
    val isArchived: Boolean = false,
    val isMarkedUnread: Boolean = false
)

data class ChatFolder(val id: Long, val title: String)

data class ChatFolders(val folders: List<ChatFolder> = emptyList(), val mainPosition: Int = 0)

enum class ChatFilter {
    ALL,
    CHANNELS,
    GROUPS,
    PRIVATE,

    /** Archived chats; every other filter shows the main list only. */
    ARCHIVED;

    fun matchesKind(kind: ChatKind): Boolean = when (this) {
        ALL, ARCHIVED -> true
        CHANNELS -> kind == ChatKind.CHANNEL
        GROUPS -> kind == ChatKind.GROUP
        PRIVATE -> kind == ChatKind.PRIVATE || kind == ChatKind.SAVED_MESSAGES
    }
}

data class ConnectionState(
    val state: State,
    val retryAfterSeconds: Int? = null
) {
    enum class State {
        WAITING_FOR_NETWORK,
        CONNECTING,
        UPDATING,
        READY,
        UNKNOWN
    }
}

data class AccountInfo(
    val id: AccountId,
    val displayName: String,
    val username: String? = null,
    val photoFileId: Int? = null
)
