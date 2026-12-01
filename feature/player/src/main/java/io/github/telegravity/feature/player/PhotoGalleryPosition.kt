package io.github.telegravity.feature.player

import io.github.telegravity.core.model.AccountId
import io.github.telegravity.core.model.MediaItem
import io.github.telegravity.core.model.MediaKind

data class PhotoGalleryPosition(
    val messageId: Long,
    val number: Int,
    val count: Int,
    val previous: Long?,
    val next: Long?
)

internal fun PhotoGalleryPosition?.neighborOf(selected: Long?, forward: Boolean): Long? =
    this?.takeIf { it.messageId == selected }?.let { if (forward) it.next else it.previous }

internal fun photoGalleryPosition(
    media: List<MediaItem>,
    accountId: AccountId,
    messageId: Long
): PhotoGalleryPosition? {
    val photos = media.asSequence()
        .filter { it.kind == MediaKind.PHOTO && it.key.accountId == accountId }
        .map { it.key.messageId.value }
        .distinct()
        .toList()
    val index = photos.indexOf(messageId)
    if (index < 0) return null
    return PhotoGalleryPosition(
        messageId = messageId,
        number = index + 1,
        count = photos.size,
        previous = photos.getOrNull(index - 1),
        next = photos.getOrNull(index + 1)
    )
}
