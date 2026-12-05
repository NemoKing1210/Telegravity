package io.github.telegravity.core.model

enum class MediaKind {
    VIDEO,
    PHOTO,
    AUDIO,
    DOCUMENT,
    UNKNOWN
}

enum class DownloadState {
    NOT_DOWNLOADED,
    DOWNLOADING,
    DOWNLOADED,
    FAILED
}

data class MediaItem(
    val key: MediaKey,
    val kind: MediaKind,
    val fileName: String,
    val fileId: Int? = null,
    val mimeType: String? = null,
    val sizeBytes: Long? = null,
    val durationMs: Long? = null,
    val width: Int? = null,
    val height: Int? = null,
    val caption: String? = null,
    val downloadState: DownloadState = DownloadState.NOT_DOWNLOADED,
    val downloadedBytes: Long = 0,
    val localPath: String? = null,
    /**
     * False for protected content (`message.can_be_saved`): the player must not hand the file
     * to another app, and the screen must stay out of captures where the platform allows it.
     */
    val canBeSaved: Boolean = true,
    val previewFileId: Int? = null
)

data class FileDownload(
    val key: MediaKey,
    val state: DownloadState,
    val downloadedBytes: Long,
    val totalBytes: Long?,
    val localPath: String?
) {
    val fraction: Float?
        get() = totalBytes?.takeIf { it > 0 }?.let { (downloadedBytes.toFloat() / it).coerceIn(0f, 1f) }
}

data class MessageSummary(
    val id: MessageId,
    val chatId: ChatId,
    val dateEpochMs: Long,
    val senderName: String? = null,
    val text: String? = null,
    val media: List<MediaItem> = emptyList(),
    val isEdited: Boolean = false,
    val isDeleted: Boolean = false
)

data class PlaybackProgress(
    val accountId: AccountId,
    val chatId: ChatId,
    val messageId: MessageId,
    val positionMs: Long,
    val durationMs: Long,
    val updatedAtEpochMs: Long,
    val completed: Boolean = false
) {
    val fraction: Float
        get() = when {
            PlaybackProgressRules.isCompleted(this) -> 1f
            durationMs <= 0 -> 0f
            else -> (positionMs.toFloat() / durationMs).coerceIn(0f, 1f)
        }
}

data class FavoriteKey(
    val accountId: AccountId,
    val chatId: ChatId,
    val messageId: MessageId
)
