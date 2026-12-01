package io.github.telegravity.feature.player

import io.github.telegravity.core.model.AccountId
import io.github.telegravity.core.model.ChatId
import io.github.telegravity.core.model.MediaItem
import io.github.telegravity.core.model.MediaKey
import io.github.telegravity.core.model.MediaKind
import io.github.telegravity.core.model.MessageId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PhotoGalleryPositionTest {
    @Test
    fun keepsGalleryOrderAndSkipsOtherMediaAndAccounts() {
        val media = listOf(photo(8), photo(7).copy(kind = MediaKind.VIDEO), photo(5), photo(3, account = 2))
        val first = photoGalleryPosition(media, AccountId(1), 8)
        val last = photoGalleryPosition(media, AccountId(1), 5)

        assertEquals(PhotoGalleryPosition(8, 1, 2, null, 5), first)
        assertEquals(PhotoGalleryPosition(5, 2, 2, 8, null), last)
        assertNull(photoGalleryPosition(media, AccountId(1), 7))
    }

    @Test
    fun previousProtectedFrameIsHiddenUntilTheSelectedPhotoIsReady() {
        val media = photo(8).copy(canBeSaved = false)
        val frame = PlayerUiState(media = media, loading = false, photoPath = "old.jpg")
        val next = PhotoGalleryPosition(5, 2, 2, 8, null)

        assertNull(frame.forGallery(next).photoPath)
        assertNull(frame.forGallery(null).photoPath)
        assertEquals("old.jpg", frame.forGallery(PhotoGalleryPosition(8, 1, 2, null, 5)).photoPath)
    }

    private fun photo(id: Long, account: Long = 1) = MediaItem(
        key = MediaKey(AccountId(account), ChatId(42), MessageId(id)),
        kind = MediaKind.PHOTO,
        fileName = "photo.jpg"
    )
}
