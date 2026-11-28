package io.github.telegravity.core.telegram.mapper

import io.github.telegravity.core.model.AccountId
import io.github.telegravity.core.model.MediaKind
import io.github.telegravity.core.telegram.json.TdJson
import org.junit.Assert.assertEquals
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
               "video":{"@type":"file","id":10,"size":5000}}}}
            """.trimIndent()
        )!!

        val media = TdMessageMapper.map(message, account)!!.media.single()

        assertEquals(MediaKind.VIDEO, media.kind)
        assertEquals(95_000L, media.durationMs)
        assertEquals(1920, media.width)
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
}
