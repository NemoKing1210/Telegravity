package io.github.telegravity.app.demo

import io.github.telegravity.core.model.AccountId
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DemoContentTest {
    private val content = DemoContent(strings = demoStrings(), clock = { NOW_SECONDS })

    @Test
    fun mainListHasFourChatsAndArchiveHasOne() {
        assertEquals(listOf(1001L, 1002L, 1003L, 1004L), content.mainChatIds())
        assertEquals(listOf(1005L), content.archiveChatIds())
    }

    @Test
    fun chatKindsDriveTheFilters() {
        val channel = content.chat(1001)!!["type"]!!.jsonObject
        assertEquals("chatTypeSupergroup", channel.type())
        assertEquals(true, channel["is_channel"]!!.jsonPrimitive.boolean)

        val group = content.chat(1002)!!["type"]!!.jsonObject
        assertEquals("chatTypeSupergroup", group.type())
        assertEquals(false, group["is_channel"]!!.jsonPrimitive.boolean)

        assertEquals("chatTypePrivate", content.chat(1003)!!["type"]!!.jsonObject.type())
    }

    @Test
    fun historyIsNewestFirstAndRespectsPaging() {
        val firstPage = content.history(1004, fromMessageId = 0L, limit = 2).messages()
        assertEquals(2, firstPage.size)
        val ids = firstPage.map { it.id() }
        assertEquals(ids.sortedDescending(), ids)

        val older = content.history(1004, fromMessageId = ids.last(), limit = 50).messages()
        assertTrue(older.isNotEmpty())
        assertTrue(older.all { it.id() < ids.last() })
    }

    @Test
    fun textSearchFindsMessagesAndMediaFilterNarrowsResults() {
        val found = content.search(1001, query = "welcome", mediaOnly = false, limit = 50).messages()
        assertEquals(1, found.size)

        val media = content.search(1004, query = "", mediaOnly = true, limit = 50).messages()
        assertEquals(5, media.size)
        assertTrue(media.none { it.content().type() == "messageText" })
    }

    @Test
    fun messageByIdReturnsTheVideoContent() {
        val video = content.history(1004, fromMessageId = 0L, limit = 50).messages()
            .first { it.content().type() == "messageVideo" }
        val nested = video.content()["video"]!!.jsonObject["video"]!!.jsonObject

        assertEquals(601L, nested["id"]!!.jsonPrimitive.long)
        assertEquals(video, content.message(1004, video.id()))
    }

    @Test
    fun mediaKindsMapFileIds() {
        assertEquals(DemoMediaKind.PHOTO, content.mediaKind(501))
        assertEquals(DemoMediaKind.VIDEO, content.mediaKind(601))
        assertEquals(DemoMediaKind.AUDIO, content.mediaKind(701))
        assertEquals(DemoMediaKind.DOCUMENT, content.mediaKind(801))
        assertNull(content.mediaKind(999))
    }

    @Test
    fun accountIdentityIsStableAndOutsideRealIdRange() {
        val first = content.account("account-1")
        assertEquals(AccountId(9_000_000_000_001L), first.id)
        assertEquals("Demo account 1", first.displayName)
        assertEquals(first, content.account("account-1"))
        assertNotEquals(first.id, content.account("account-2").id)
    }

    private fun JsonObject.messages(): List<JsonObject> = this["messages"]!!.jsonArray.map { it.jsonObject }

    private fun JsonObject.id(): Long = this["id"]!!.jsonPrimitive.long

    private fun JsonObject.content(): JsonObject = this["content"]!!.jsonObject

    private fun JsonObject.type(): String = this["@type"]!!.jsonPrimitive.content

    private companion object {
        const val NOW_SECONDS = 1_700_000_000L
    }
}

internal fun demoStrings(): DemoStrings = DemoStrings(
    channelTitle = "Demo Channel",
    groupTitle = "Demo Group",
    privateTitle = "Demo Private",
    mediaTitle = "Demo Media",
    archiveTitle = "Demo Archive",
    watchFolder = "Watch",
    socialFolder = "Social",
    channelMessages = listOf("Demo channel welcome", "Second channel message", "Third channel message"),
    groupMessages = listOf("Group says hello", "Group second message"),
    privateMessages = listOf("Private hello", "Private second message"),
    archiveMessages = listOf("Archived message"),
    mediaText = "Media chat overview",
    videoCaption = "Demo video caption",
    photoCaption = "Demo photo caption",
    audioCaption = "Demo audio caption",
    documentCaption = "Demo document caption",
    accountNameFormat = "Demo account %1\$d"
)
