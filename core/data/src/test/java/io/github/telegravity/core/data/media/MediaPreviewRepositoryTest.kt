package io.github.telegravity.core.data.media

import app.cash.turbine.test
import io.github.telegravity.core.data.account.FakeTelegramSession
import io.github.telegravity.core.data.chat.MessageStore
import io.github.telegravity.core.model.AccountId
import io.github.telegravity.core.model.AccountInfo
import io.github.telegravity.core.model.ChatId
import io.github.telegravity.core.model.MediaKey
import io.github.telegravity.core.model.MessageId
import io.github.telegravity.core.telegram.file.TdFileState
import io.github.telegravity.core.telegram.file.TdLibFileGateway
import io.github.telegravity.core.telegram.json.TdJson
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.put
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MediaPreviewRepositoryTest {
    @Test
    fun activePreviewAppearsWhenDownloadCompletesAndDisappearsWhenChatBecomesProtected() = runBlocking {
        val session = FakeTelegramSession()
        val accountId = AccountId(17)
        val chatId = ChatId(42)
        val messageId = MessageId(8)
        val messages = MessageStore(session)
        withTimeout(5_000) { session.awaitUpdateCollector() }
        session.setAccount(AccountInfo(accountId, "Test"))
        session.history = requireNotNull(TdJson.parseObject(HISTORY))
        messages.refresh(chatId)
        val preview = TdFileState(21, 1000, 1000, null, true, true, false, 0, 0)
        session.setFile(preview)

        val repository = MediaRepositoryImpl(session, messages, TdLibFileGateway(session))
        val key = MediaKey(accountId, chatId, messageId)
        assertEquals(setOf(key), repository.observeSavableFavorites(setOf(key)).first())

        repository.observePreviewPath(key)
            .test {
                assertNull(awaitItem())
                withTimeout(5_000) { session.awaitFileRequest(preview.id) }
                session.setFile(
                    preview.copy(
                        path = "preview.jpg",
                        isDownloadingActive = false,
                        isDownloadingCompleted = true
                    )
                )
                assertEquals("preview.jpg", awaitItem())
                session.emit(
                    TdJson.request("updateChatHasProtectedContent") {
                        put("chat_id", chatId.value)
                        put("has_protected_content", true)
                    }
                )
                assertNull(awaitItem())
                assertEquals(emptySet<MediaKey>(), repository.observeSavableFavorites(setOf(key)).first())
                expectNoEvents()
            }
    }

    private companion object {
        val HISTORY = """
            {"messages":[{"id":8,"chat_id":42,"content":{"@type":"messageVideo",
             "video":{"video":{"id":10},"thumbnail":{"format":{"@type":"thumbnailFormatJpeg"},
             "width":320,"height":180,"file":{"id":21}}}}}]}
        """.trimIndent()
    }
}
