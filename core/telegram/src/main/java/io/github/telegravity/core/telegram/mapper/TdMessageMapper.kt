package io.github.telegravity.core.telegram.mapper

import io.github.telegravity.core.model.AccountId
import io.github.telegravity.core.model.ChatId
import io.github.telegravity.core.model.MediaItem
import io.github.telegravity.core.model.MediaKey
import io.github.telegravity.core.model.MediaKind
import io.github.telegravity.core.model.MessageId
import io.github.telegravity.core.model.MessageSummary
import io.github.telegravity.core.telegram.json.TdJson.boolean
import io.github.telegravity.core.telegram.json.TdJson.int
import io.github.telegravity.core.telegram.json.TdJson.long
import io.github.telegravity.core.telegram.json.TdJson.obj
import io.github.telegravity.core.telegram.json.TdJson.objects
import io.github.telegravity.core.telegram.json.TdJson.string
import io.github.telegravity.core.telegram.json.TdJson.type
import kotlinx.serialization.json.JsonObject

object TdMessageMapper {
    fun map(message: JsonObject, accountId: AccountId): MessageSummary? {
        val id = message.long("id") ?: return null
        val chatId = message.long("chat_id") ?: return null
        val key = MediaKey(accountId, ChatId(chatId), MessageId(id))
        val content = message.obj("content")
        val caption = content?.obj("caption")?.string("text")?.takeIf { it.isNotBlank() }
        // Protected content reports `can_be_saved = false`; anything else is treated as savable.
        val canBeSaved = message.boolean("can_be_saved") != false
        return MessageSummary(
            id = MessageId(id),
            chatId = ChatId(chatId),
            dateEpochMs = (message.long("date") ?: 0) * 1000L,
            senderName = message.string("author_signature")?.takeIf { it.isNotBlank() },
            text = textOf(content),
            media = content?.let {
                val items = mediaOf(it, key, caption, canBeSaved)
                if (hidePreview(it, canBeSaved)) items.map { item -> item.copy(previewFileId = null) } else items
            }.orEmpty(),
            isEdited = (message.long("edit_date") ?: 0) > 0
        )
    }

    private fun textOf(content: JsonObject?): String? = when (content?.type()) {
        "messageText" -> content.obj("text")?.string("text")?.takeIf { it.isNotBlank() }
        else -> null
    }

    private fun mediaOf(content: JsonObject, key: MediaKey, caption: String?, canBeSaved: Boolean): List<MediaItem> {
        return when (content.type()) {
            "messagePhoto" -> listOfNotNull(photo(content.obj("photo"), key, caption, canBeSaved))
            "messageVideo" -> listOfNotNull(
                video(
                    content.obj("video"),
                    key,
                    caption,
                    MediaKind.VIDEO,
                    "video_${key.messageId.value}.mp4",
                    canBeSaved
                )
            )
            "messageAnimation" -> listOfNotNull(
                video(
                    content.obj("animation"),
                    key,
                    caption,
                    MediaKind.VIDEO,
                    "animation_${key.messageId.value}.mp4",
                    canBeSaved
                )
            )
            "messageAudio" -> listOfNotNull(audio(content.obj("audio"), key, caption, canBeSaved))
            "messageDocument" -> listOfNotNull(document(content.obj("document"), key, caption, canBeSaved))
            else -> emptyList()
        }
    }

    private fun photo(photo: JsonObject?, key: MediaKey, caption: String?, canBeSaved: Boolean): MediaItem? {
        val sizes = photo?.objects("sizes").orEmpty()
        val largest = sizes.maxByOrNull { it.area() } ?: return null
        val file = largest.obj("photo") ?: return null
        val fileId = file.int("id") ?: return null
        return MediaItem(
            key = key,
            kind = MediaKind.PHOTO,
            fileName = "photo_${key.messageId.value}.jpg",
            fileId = fileId,
            mimeType = "image/jpeg",
            sizeBytes = file.long("size")?.takeIf { it > 0 },
            width = largest.int("width"),
            height = largest.int("height"),
            caption = caption,
            canBeSaved = canBeSaved,
            previewFileId = sizes.filter { it.validPreviewDimensions() }
                .maxByOrNull { it.area() }
                ?.obj("photo")
                ?.int("id")
        )
    }

    private fun video(
        video: JsonObject?,
        key: MediaKey,
        caption: String?,
        kind: MediaKind,
        fallbackName: String,
        canBeSaved: Boolean
    ): MediaItem? {
        val media = video ?: return null
        val file = media.obj(if (media.type() == "animation") "animation" else "video") ?: return null
        val fileId = file.int("id") ?: return null
        return MediaItem(
            key = key,
            kind = kind,
            fileName = media.string("file_name")?.takeIf { it.isNotBlank() } ?: fallbackName,
            fileId = fileId,
            mimeType = media.string("mime_type")?.takeIf { it.isNotBlank() } ?: "video/mp4",
            sizeBytes = file.long("size")?.takeIf { it > 0 },
            durationMs = media.int("duration")?.times(1000L),
            width = media.int("width"),
            height = media.int("height"),
            caption = caption,
            canBeSaved = canBeSaved,
            previewFileId = media.previewFileId()
        )
    }

    private fun audio(audio: JsonObject?, key: MediaKey, caption: String?, canBeSaved: Boolean): MediaItem? {
        val file = audio?.obj("audio") ?: return null
        val fileId = file.int("id") ?: return null
        return MediaItem(
            key = key,
            kind = MediaKind.AUDIO,
            fileName = audio.string("file_name")?.takeIf { it.isNotBlank() }
                ?: "audio_${key.messageId.value}.mp3",
            fileId = fileId,
            mimeType = audio.string("mime_type")?.takeIf { it.isNotBlank() } ?: "audio/mpeg",
            sizeBytes = file.long("size")?.takeIf { it > 0 },
            durationMs = audio.int("duration")?.times(1000L),
            caption = caption,
            canBeSaved = canBeSaved,
            previewFileId = audio.previewFileId()
        )
    }

    private fun document(document: JsonObject?, key: MediaKey, caption: String?, canBeSaved: Boolean): MediaItem? {
        val file = document?.obj("document") ?: return null
        val fileId = file.int("id") ?: return null
        val mime = document.string("mime_type")
        val kind = when {
            mime?.startsWith("video/") == true -> MediaKind.VIDEO
            mime?.startsWith("audio/") == true -> MediaKind.AUDIO
            mime?.startsWith("image/") == true -> MediaKind.PHOTO
            else -> MediaKind.DOCUMENT
        }
        return MediaItem(
            key = key,
            kind = kind,
            fileName = document.string("file_name")?.takeIf { it.isNotBlank() }
                ?: "document_${key.messageId.value}",
            fileId = fileId,
            mimeType = mime,
            sizeBytes = file.long("size")?.takeIf { it > 0 },
            caption = caption,
            canBeSaved = canBeSaved,
            previewFileId = document.previewFileId()
        )
    }

    private fun hidePreview(content: JsonObject, canBeSaved: Boolean): Boolean =
        !canBeSaved || content.boolean("has_spoiler") == true || content.boolean("is_secret") == true

    private fun JsonObject.previewFileId(): Int? {
        val thumbnail = obj("thumbnail") ?: return null
        val format = thumbnail.obj("format")?.type()
        return thumbnail.obj("file")?.int("id")
            ?.takeIf { format in STILL_THUMBNAIL_FORMATS && thumbnail.validPreviewDimensions() }
    }

    private fun JsonObject.validPreviewDimensions(): Boolean =
        (int("width") ?: 0) in 1..PREVIEW_MAX_EDGE && (int("height") ?: 0) in 1..PREVIEW_MAX_EDGE

    private fun JsonObject.area(): Long = (int("width") ?: 0).toLong() * (int("height") ?: 0)

    private const val PREVIEW_MAX_EDGE = 640
    private val STILL_THUMBNAIL_FORMATS = setOf("thumbnailFormatJpeg", "thumbnailFormatPng", "thumbnailFormatWebp")
}
