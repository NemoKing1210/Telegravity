package io.github.telegravity.core.data.chat

import io.github.telegravity.core.data.account.FakeTelegramSession
import io.github.telegravity.core.domain.Outcome
import io.github.telegravity.core.model.ChatFilter
import io.github.telegravity.core.model.ChatId
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * TDLib keeps archived chats in a second list and returns chat ids rather than chat objects.
 * Both behaviours must be honoured, or archived chats disappear and full pages are dropped.
 */
class ChatStoreArchiveTest {

    private val session = FakeTelegramSession()
    private val store = ChatStore(session)

    @Test
    fun theArchiveIsLoadedAndKeptOutOfTheMainFilters() = runBlocking {
        session.mainChatIds = listOf(42L)
        session.archiveChatIds = listOf(7L)

        assertEquals(Outcome.Success(Unit), store.refresh())
        assertEquals(Outcome.Success(Unit), store.refresh(ChatFilter.ARCHIVED))

        assertEquals(setOf(ChatId(42L)), store.observe(ChatFilter.ALL).first().map { it.id }.toSet())
        assertEquals(setOf(ChatId(7L)), store.observe(ChatFilter.ARCHIVED).first().map { it.id }.toSet())
        assertTrue(
            "a private filter must not leak the archived chat",
            store.observe(ChatFilter.PRIVATE).first().none { it.id == ChatId(7L) }
        )
    }

    @Test
    fun everyIdInAPageIsFetchedEvenWithoutAnUpdate() = runBlocking {
        session.mainChatIds = listOf(11L, 12L)

        store.refresh()

        assertEquals(setOf(ChatId(11L), ChatId(12L)), store.observe(ChatFilter.ALL).first().map { it.id }.toSet())
    }
}
