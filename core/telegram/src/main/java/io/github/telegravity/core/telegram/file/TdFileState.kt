package io.github.telegravity.core.telegram.file

import io.github.telegravity.core.telegram.json.TdJson.boolean
import io.github.telegravity.core.telegram.json.TdJson.int
import io.github.telegravity.core.telegram.json.TdJson.long
import io.github.telegravity.core.telegram.json.TdJson.obj
import io.github.telegravity.core.telegram.json.TdJson.string
import kotlinx.serialization.json.JsonObject

/** Latest known state of a TDLib file, derived from `file` and `updateFile`. */
data class TdFileState(
    val id: Int,
    val size: Long,
    val expectedSize: Long,
    val path: String?,
    val canBeDownloaded: Boolean,
    val isDownloadingActive: Boolean,
    val isDownloadingCompleted: Boolean,
    val downloadedPrefixSize: Long,
    val downloadedSize: Long
) {
    val localPath: String?
        get() = path?.takeIf { isDownloadingCompleted && it.isNotBlank() }

    companion object {
        fun from(file: JsonObject): TdFileState? {
            val id = file.int("id") ?: return null
            val local = file.obj("local")
            return TdFileState(
                id = id,
                size = file.long("size") ?: 0,
                expectedSize = file.long("expected_size") ?: 0,
                path = local?.string("path"),
                canBeDownloaded = local?.boolean("can_be_downloaded") ?: false,
                isDownloadingActive = local?.boolean("is_downloading_active") ?: false,
                isDownloadingCompleted = local?.boolean("is_downloading_completed") ?: false,
                downloadedPrefixSize = local?.long("downloaded_prefix_size") ?: 0,
                downloadedSize = local?.long("downloaded_size") ?: 0
            )
        }
    }
}
