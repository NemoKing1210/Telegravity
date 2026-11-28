package io.github.telegravity.core.data.chat

import io.github.telegravity.core.data.account.FakeTelegramSession
import io.github.telegravity.core.domain.Outcome
import io.github.telegravity.core.model.ChatId
import io.github.telegravity.core.model.MessageId
import io.github.telegravity.core.telegram.json.TdJson.array
import io.github.telegravity.core.telegram.json.TdJson.boolean
import io.github.telegravity.core.telegram.json.TdJson.long
import io.github.telegravity.core.telegram.json.TdJson.obj
import io.github.telegravity.core.telegram.json.TdJson.string
import io.github.telegravity.core.telegram.json.TdJson.type
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.longOrNull
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Opening a conversation is the only place that marks messages read, via `viewMessages`. */
class MessageStoreReadTest {

    private val session = FakeTelegramSession()
    private val store = MessageStore(session)

    @Test
    fun markingReadUsesTheChatHistorySourceWithoutForcing() = runBlocking {
        store.markRead(ChatId(42), listOf(MessageId(5), MessageId(6)))

        val sent = session.requests.single { it.type() == "viewMessages" }
        assertEquals(42L, sent.long("chat_id"))
        assertEquals(false, sent.boolean("force_read"))
        assertEquals("messageSourceChatHistory", sent.obj("source")?.string("@type"))
        val ids = sent.array("message_ids").orEmpty()
            .mapNotNull { (it as? JsonPrimitive)?.longOrNull }
        assertEquals(listOf(5L, 6L), ids)
    }

    @Test
    fun anEmptyPageSendsNoRequest() = runBlocking {
        assertEquals(Outcome.Success(Unit), store.markRead(ChatId(42), emptyList()))
        assertTrue(session.requests.none { it.type() == "viewMessages" })
    }
}
