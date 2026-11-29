package io.github.telegravity.app.demo

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/** TDLib-shaped JSON builders used by [DemoContent]. Kept separate to keep that class small. */
internal fun textContent(text: String): JsonObject = buildJsonObject {
    put("@type", "messageText")
    put("text", formattedText(text))
}

internal fun photoContent(caption: String, fileId: Int, size: Long): JsonObject = buildJsonObject {
    put("@type", "messagePhoto")
    put("caption", formattedText(caption))
    put(
        "photo",
        buildJsonObject {
            put("@type", "photo")
            put(
                "sizes",
                buildJsonArray {
                    add(
                        buildJsonObject {
                            put("@type", "photoSize")
                            put("width", 1280)
                            put("height", 720)
                            put("photo", fileObject(fileId, size))
                        }
                    )
                }
            )
        }
    )
}

internal fun videoContent(caption: String, fileId: Int, size: Long): JsonObject = buildJsonObject {
    put("@type", "messageVideo")
    put("caption", formattedText(caption))
    put(
        "video",
        buildJsonObject {
            put("@type", "video")
            put("duration", 4)
            put("width", 320)
            put("height", 180)
            put("file_name", "sample.mp4")
            put("mime_type", "video/mp4")
            put("video", fileObject(fileId, size))
        }
    )
}

internal fun audioContent(caption: String, fileId: Int, size: Long): JsonObject = buildJsonObject {
    put("@type", "messageAudio")
    put("caption", formattedText(caption))
    put(
        "audio",
        buildJsonObject {
            put("@type", "audio")
            put("duration", 15)
            put("file_name", "demo.wav")
            put("mime_type", "audio/wav")
            put("audio", fileObject(fileId, size))
        }
    )
}

internal fun documentContent(caption: String, fileId: Int, size: Long): JsonObject = buildJsonObject {
    put("@type", "messageDocument")
    put("caption", formattedText(caption))
    put(
        "document",
        buildJsonObject {
            put("@type", "document")
            put("file_name", "demo.txt")
            put("mime_type", "text/plain")
            put("document", fileObject(fileId, size))
        }
    )
}

internal fun supergroup(isChannel: Boolean): JsonObject = buildJsonObject {
    put("@type", "chatTypeSupergroup")
    put("is_channel", isChannel)
    put("supergroup_id", 1)
}

private fun formattedText(text: String): JsonObject = buildJsonObject {
    put("@type", "formattedText")
    put("text", text)
}

private fun fileObject(id: Int, size: Long): JsonObject = buildJsonObject {
    put("@type", "file")
    put("id", id)
    put("size", size)
}
