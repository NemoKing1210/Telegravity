package io.github.telegravity.app.demo

import io.github.telegravity.core.model.AccountId
import io.github.telegravity.core.model.AccountInfo
import java.util.Locale
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/** Demo fixture text, supplied by debug string resources so nothing is hardcoded in the UI. */
internal data class DemoStrings(
    val channelTitle: String,
    val groupTitle: String,
    val privateTitle: String,
    val mediaTitle: String,
    val archiveTitle: String,
    val watchFolder: String,
    val socialFolder: String,
    val channelMessages: List<String>,
    val groupMessages: List<String>,
    val privateMessages: List<String>,
    val archiveMessages: List<String>,
    val mediaText: String,
    val videoCaption: String,
    val photoCaption: String,
    val audioCaption: String,
    val documentCaption: String,
    val accountNameFormat: String
)

/** The kinds of media a demo file id can describe. */
internal enum class DemoMediaKind {
    PHOTO,
    PHOTO_PREVIEW,
    VIDEO,
    VIDEO_PREVIEW,
    AUDIO,
    DOCUMENT
}

/**
 * Scripted TDLib-shaped content for the debug demo session. Pure Kotlin: no Android types, so
 * it is unit-testable on the JVM. Dates are relative to [clock] at response time.
 */
internal class DemoContent(
    private val strings: DemoStrings,
    private val clock: () -> Long = { System.currentTimeMillis() / 1000L }
) {
    private val chats: Map<Long, DemoChat> = buildChats()
    private val folders = listOf(
        DemoFolder(WATCH_FOLDER_ID, strings.watchFolder, listOf(MEDIA_ID, CHANNEL_ID)),
        DemoFolder(SOCIAL_FOLDER_ID, strings.socialFolder, listOf(GROUP_ID, PRIVATE_ID, ARCHIVE_ID))
    )

    fun mainChatIds(): List<Long> = chats.values.filter { MAIN_LIST in it.listTypes }.map { it.id }

    fun archiveChatIds(): List<Long> = chats.values.filter { ARCHIVE_LIST in it.listTypes }.map { it.id }

    fun chatsPage(listType: String, folderId: Int?): JsonObject {
        val ids = when (listType) {
            ARCHIVE_LIST -> archiveChatIds()
            FOLDER_LIST -> folders.firstOrNull { it.id == folderId }?.ids.orEmpty()
            else -> mainChatIds()
        }
        return buildJsonObject {
            put("@type", "chats")
            put("chat_ids", buildJsonArray { ids.forEach { add(JsonPrimitive(it)) } })
        }
    }

    fun stateSnapshot(): JsonObject = buildJsonObject {
        put("@type", "updates")
        put(
            "updates",
            buildJsonArray {
                add(
                    buildJsonObject {
                        put("@type", "updateChatFolders")
                        put("main_chat_list_position", 0)
                        put("chat_folders", buildJsonArray { folders.forEach { add(it.toJson()) } })
                    }
                )
            }
        )
    }

    private fun DemoFolder.toJson(): JsonObject = buildJsonObject {
        put("@type", "chatFolderInfo")
        put("id", id)
        put("name", buildJsonObject { put("text", formattedText(title)) })
    }

    fun chat(chatId: Long): JsonObject? = chats[chatId]?.let(::chatJson)

    fun history(chatId: Long, fromMessageId: Long, limit: Int): JsonObject {
        val messages = chats[chatId]?.messages.orEmpty()
            .filter { fromMessageId <= 0L || it.id < fromMessageId }
            .sortedByDescending { it.id }
            .take(limit.coerceAtLeast(0))
        return messagesPage(messages)
    }

    fun search(chatId: Long, query: String, mediaOnly: Boolean, limit: Int): JsonObject {
        val trimmed = query.trim()
        val messages = chats[chatId]?.messages.orEmpty()
            .filter { !mediaOnly || it.media != null }
            .filter { trimmed.isEmpty() || it.searchText.contains(trimmed, ignoreCase = true) }
            .sortedByDescending { it.id }
            .take(limit.coerceAtLeast(0))
        return messagesPage(messages)
    }

    fun message(chatId: Long, messageId: Long): JsonObject? =
        chats[chatId]?.messages?.firstOrNull { it.id == messageId }?.let(::messageJson)

    fun mediaKind(fileId: Int): DemoMediaKind? = MEDIA_FILES[fileId]

    fun account(slotId: String): AccountInfo {
        val index = slotId.substringAfterLast('-').toIntOrNull()?.takeIf { it > 0 } ?: 1
        return AccountInfo(
            id = AccountId(ACCOUNT_ID_BASE + index),
            displayName = String.format(Locale.ROOT, strings.accountNameFormat, index),
            username = "demo"
        )
    }

    private fun messagesPage(messages: List<DemoMessage>): JsonObject = buildJsonObject {
        put("@type", "messages")
        put("messages", buildJsonArray { messages.forEach { add(messageJson(it)) } })
    }

    private fun chatJson(chat: DemoChat): JsonObject = buildJsonObject {
        put("@type", "chat")
        put("id", chat.id)
        put("title", chat.title)
        put("unread_count", chat.unreadCount)
        put("type", chat.type)
        val orders = chatOrders(chat)
        put("chat_lists", buildJsonArray { orders.keys.forEach { add(it) } })
        put(
            "positions",
            buildJsonArray {
                orders.forEach { (list, order) ->
                    add(
                        buildJsonObject {
                            put("@type", "chatPosition")
                            put("list", list)
                            put("order", order.toString())
                        }
                    )
                }
            }
        )
        put("last_message", messageJson(chat.messages.last()))
    }

    private fun chatOrders(chat: DemoChat): Map<JsonObject, Long> = buildMap {
        chat.listTypes.forEach { list ->
            put(buildJsonObject { put("@type", list) }, clock() - chat.messages.last().offsetSeconds)
        }
        folders.forEach { folder ->
            val index = folder.ids.indexOf(chat.id)
            if (index >= 0) {
                val list = buildJsonObject {
                    put("@type", FOLDER_LIST)
                    put("chat_folder_id", folder.id)
                }
                put(list, (folder.ids.size - index).toLong())
            }
        }
    }

    private fun messageJson(message: DemoMessage): JsonObject = buildJsonObject {
        put("@type", "message")
        put("id", message.id)
        put("chat_id", message.chatId)
        put("date", clock() - message.offsetSeconds)
        put("can_be_saved", true)
        put("content", message.content)
    }

    private fun buildChats(): Map<Long, DemoChat> = linkedMapOf(
        CHANNEL_ID to DemoChat(
            id = CHANNEL_ID,
            title = strings.channelTitle,
            unreadCount = 2,
            type = supergroup(isChannel = true),
            listTypes = listOf(MAIN_LIST),
            messages = textMessages(CHANNEL_ID, strings.channelMessages)
        ),
        GROUP_ID to DemoChat(
            id = GROUP_ID,
            title = strings.groupTitle,
            type = supergroup(isChannel = false),
            listTypes = listOf(MAIN_LIST),
            messages = textMessages(GROUP_ID, strings.groupMessages) +
                demoMessage(
                    GROUP_ID,
                    3,
                    0,
                    photoContent(strings.photoCaption, PHOTO_FILE_ID, PHOTO_BYTES),
                    DemoMediaKind.PHOTO,
                    strings.photoCaption
                )
        ),
        PRIVATE_ID to DemoChat(
            id = PRIVATE_ID,
            title = strings.privateTitle,
            unreadCount = 1,
            type = buildJsonObject { put("@type", "chatTypePrivate") },
            listTypes = listOf(MAIN_LIST),
            messages = textMessages(PRIVATE_ID, strings.privateMessages)
        ),
        MEDIA_ID to DemoChat(
            id = MEDIA_ID,
            title = strings.mediaTitle,
            type = supergroup(isChannel = true),
            listTypes = listOf(MAIN_LIST),
            messages = mediaMessages()
        ),
        ARCHIVE_ID to DemoChat(
            id = ARCHIVE_ID,
            title = strings.archiveTitle,
            type = buildJsonObject { put("@type", "chatTypePrivate") },
            listTypes = listOf(ARCHIVE_LIST),
            messages = textMessages(ARCHIVE_ID, strings.archiveMessages)
        )
    )

    private fun mediaMessages(): List<DemoMessage> = listOf(
        demoMessage(MEDIA_ID, 1, 6, textContent(strings.mediaText), null, strings.mediaText),
        demoMessage(
            MEDIA_ID,
            2,
            5,
            photoContent(strings.photoCaption, PHOTO_FILE_ID, PHOTO_BYTES),
            DemoMediaKind.PHOTO,
            strings.photoCaption
        ),
        demoMessage(
            MEDIA_ID,
            3,
            4,
            videoContent(strings.videoCaption, VIDEO_FILE_ID, VIDEO_BYTES),
            DemoMediaKind.VIDEO,
            strings.videoCaption
        ),
        demoMessage(
            MEDIA_ID,
            4,
            3,
            audioContent(strings.audioCaption, AUDIO_FILE_ID, AUDIO_BYTES),
            DemoMediaKind.AUDIO,
            strings.audioCaption
        ),
        demoMessage(
            MEDIA_ID,
            5,
            2,
            documentContent(strings.documentCaption, DOCUMENT_FILE_ID, DOCUMENT_BYTES),
            DemoMediaKind.DOCUMENT,
            strings.documentCaption
        ),
        demoMessage(MEDIA_ID, 6, 1, textContent(strings.mediaText), null, strings.mediaText),
        demoMessage(
            MEDIA_ID,
            7,
            0,
            photoContent(strings.photoCaption, PHOTO_ALT_FILE_ID, PHOTO_BYTES),
            DemoMediaKind.PHOTO,
            strings.photoCaption
        )
    )

    private fun textMessages(chatId: Long, texts: List<String>): List<DemoMessage> {
        val count = texts.size
        return texts.mapIndexed { index, text ->
            demoMessage(chatId, index + 1, count - index, textContent(text), null, text)
        }
    }

    private fun demoMessage(
        chatId: Long,
        index: Int,
        offsetSeconds: Int,
        content: JsonObject,
        media: DemoMediaKind? = null,
        searchText: String = ""
    ): DemoMessage = DemoMessage(
        id = chatId * MESSAGE_ID_FACTOR + index,
        chatId = chatId,
        offsetSeconds = offsetSeconds,
        content = content,
        media = media,
        searchText = searchText
    )

    private data class DemoChat(
        val id: Long,
        val title: String,
        val unreadCount: Int = 0,
        val type: JsonObject,
        val listTypes: List<String>,
        val messages: List<DemoMessage>
    )

    private data class DemoFolder(val id: Int, val title: String, val ids: List<Long>)

    private data class DemoMessage(
        val id: Long,
        val chatId: Long,
        val offsetSeconds: Int,
        val content: JsonObject,
        val media: DemoMediaKind?,
        val searchText: String
    )

    companion object {
        const val CHANNEL_ID = 1001L
        const val GROUP_ID = 1002L
        const val PRIVATE_ID = 1003L
        const val MEDIA_ID = 1004L
        const val ARCHIVE_ID = 1005L

        const val PHOTO_FILE_ID = 501
        const val PHOTO_PREVIEW_FILE_ID = 502
        const val PHOTO_ALT_FILE_ID = 503
        const val PHOTO_ALT_PREVIEW_FILE_ID = 504
        const val VIDEO_FILE_ID = 601
        const val VIDEO_PREVIEW_FILE_ID = 602
        const val AUDIO_FILE_ID = 701
        const val DOCUMENT_FILE_ID = 801

        private const val MESSAGE_ID_FACTOR = 100L
        private const val ACCOUNT_ID_BASE = 9_000_000_000_000L
        private const val MAIN_LIST = "chatListMain"
        private const val ARCHIVE_LIST = "chatListArchive"
        private const val FOLDER_LIST = "chatListFolder"
        private const val WATCH_FOLDER_ID = 1
        private const val SOCIAL_FOLDER_ID = 2

        private const val PHOTO_BYTES = 64_000L
        private const val VIDEO_BYTES = 120_000L
        private const val AUDIO_BYTES = 1_300_000L
        private const val DOCUMENT_BYTES = 2_048L

        private val MEDIA_FILES: Map<Int, DemoMediaKind> = mapOf(
            PHOTO_FILE_ID to DemoMediaKind.PHOTO,
            PHOTO_PREVIEW_FILE_ID to DemoMediaKind.PHOTO_PREVIEW,
            PHOTO_ALT_FILE_ID to DemoMediaKind.PHOTO,
            PHOTO_ALT_PREVIEW_FILE_ID to DemoMediaKind.PHOTO_PREVIEW,
            VIDEO_FILE_ID to DemoMediaKind.VIDEO,
            VIDEO_PREVIEW_FILE_ID to DemoMediaKind.VIDEO_PREVIEW,
            AUDIO_FILE_ID to DemoMediaKind.AUDIO,
            DOCUMENT_FILE_ID to DemoMediaKind.DOCUMENT
        )
    }
}
