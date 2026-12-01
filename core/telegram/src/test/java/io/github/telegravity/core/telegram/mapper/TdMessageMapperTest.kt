package io.github.telegravity.core.telegram.mapper

import io.github.telegravity.core.model.AccountId
import io.github.telegravity.core.model.MediaKind
import io.github.telegravity.core.telegram.json.TdJson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Protected content reports `can_be_saved = false` and must reach the player as such. */
class TdMessageMapperTest {

    private val account = AccountId(1)

    @Test
    fun aProtectedDocumentIsMarkedAsNotSavable() {
        val message = TdJson.parseObject(
            """
            {"@type":"message","id":7,"chat_id":42,"date":1700000000,"can_be_saved":false,
             "content":{"@type":"messageDocument","document":{
               "@type":"document","file_name":"report.pdf","mime_type":"application/pdf",
               "document":{"@type":"file","id":9,"size":1000}}}}
            """.trimIndent()
        )!!

        val media = TdMessageMapper.map(message, account)!!.media.single()

        assertEquals(MediaKind.DOCUMENT, media.kind)
        assertEquals(false, media.canBeSaved)
    }

    @Test
    fun aPlainVideoKeepsItsMediaPropertiesAndIsSavable() {
        val message = TdJson.parseObject(
            """
            {"@type":"message","id":8,"chat_id":42,"date":1700000000,"can_be_saved":true,
             "content":{"@type":"messageVideo","video":{
               "@type":"video","file_name":"clip.mp4","mime_type":"video/mp4","duration":95,
               "width":1920,"height":1080,
               "thumbnail":{"format":{"@type":"thumbnailFormatJpeg"},"width":320,"height":180,"file":{"id":21}},
               "video":{"@type":"file","id":10,"size":5000}}}}
            """.trimIndent()
        )!!

        val media = TdMessageMapper.map(message, account)!!.media.single()

        assertEquals(MediaKind.VIDEO, media.kind)
        assertEquals(95_000L, media.durationMs)
        assertEquals(1920, media.width)
        assertEquals(21, media.previewFileId)
        assertTrue(media.canBeSaved)
    }

    @Test
    fun aMessageWithoutTheSaveFlagRemainsSavable() {
        val message = TdJson.parseObject(
            """
            {"@type":"message","id":9,"chat_id":42,"date":1700000000,
             "content":{"@type":"messagePhoto","photo":{"@type":"photo","sizes":[
               {"@type":"photoSize","width":1280,"height":720,
                "photo":{"@type":"file","id":11,"size":2000}}]}}}
            """.trimIndent()
        )!!

        assertTrue(TdMessageMapper.map(message, account)!!.media.single().canBeSaved)
    }

    @Test
    fun photoUsesABoundedPreviewWithoutChangingItsFullSizeFile() {
        val media = photoWithPreview("").single()

        assertEquals(11, media.fileId)
        assertEquals(13, media.previewFileId)
    }

    @Test
    fun protectedAndSpoilerPhotosHaveNoPreview() {
        assertNull(photoWithPreview("", canBeSaved = false).single().previewFileId)
        assertNull(photoWithPreview(",\"has_spoiler\":true").single().previewFileId)
        assertNull(photoWithPreview(",\"is_secret\":true").single().previewFileId)
    }

    private fun photoWithPreview(flags: String, canBeSaved: Boolean = true) = TdMessageMapper.map(
        TdJson.parseObject(
            """
            {"id":9,"chat_id":42,"can_be_saved":$canBeSaved,
             "content":{"@type":"messagePhoto","photo":{"sizes":[
               {"width":1280,"height":720,"photo":{"id":11}},
               {"width":160,"height":90,"photo":{"id":12}},
               {"width":480,"height":270,"photo":{"id":13}}]}$flags}}
            """.trimIndent()
        )!!,
        account
    )!!.media
}
