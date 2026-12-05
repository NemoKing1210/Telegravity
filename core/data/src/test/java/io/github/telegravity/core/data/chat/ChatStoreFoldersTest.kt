package io.github.telegravity.core.data.chat

import io.github.telegravity.core.data.account.FakeTelegramSession
import io.github.telegravity.core.domain.Outcome
import io.github.telegravity.core.model.AccountId
import io.github.telegravity.core.model.AccountInfo
import io.github.telegravity.core.model.ChatFilter
import io.github.telegravity.core.model.ChatId
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatStoreFoldersTest {
    private val session = FakeTelegramSession()
    private val store = ChatStore(session)

    @Test
    fun snapshotRestoresFoldersAndTheirMembersInTelegramOrder() = runBlocking {
        session.setAccount(AccountInfo(AccountId(1), "First"))
        session.folderState = json(FOLDER_STATE)
        session.archiveChatIds = listOf(7L)
        session.folderChatIds[12] = listOf(7L, 42L)

        assertEquals(Outcome.Success(Unit), store.refresh())
        val catalog = store.observeFolders().first()
        assertEquals(listOf(12L, 4L), catalog.folders.map { it.id })
        assertEquals(listOf("Watch", "Other"), catalog.folders.map { it.title })
        assertEquals(1, catalog.mainPosition)

        assertEquals(Outcome.Success(Unit), store.refreshFolder(12))
        assertEquals(listOf(ChatId(7), ChatId(42)), store.observeFolder(12).first().map { it.id })
        assertEquals(listOf(ChatId(42)), store.observe(ChatFilter.ALL).first().map { it.id })
        assertEquals(Outcome.Success(false), store.loadMoreInFolder(12))
    }

    @Test
    fun positionRemovalAndAccountChangeHideOldFolderRows() = runBlocking {
        session.setAccount(AccountInfo(AccountId(1), "First"))
        session.folderState = json(FOLDER_STATE)
        session.folderChatIds[12] = listOf(42L)
        store.refresh()
        store.refreshFolder(12)
        session.awaitUpdateCollector()
        session.emit(
            json(
                """{"@type":"updateChatPosition","chat_id":42,"position":{"@type":"chatPosition",
                    "list":{"@type":"chatListFolder","chat_folder_id":12},"order":"0"}}"""
            )
        )
        withTimeout(5_000) { store.observeFolder(12).first { it.isEmpty() } }

        session.setAccount(AccountInfo(AccountId(2), "Second"))
        assertTrue(store.observeFolders().first().folders.isEmpty())
        assertTrue(store.observeFolder(12).first().isEmpty())
    }

    @Test
    fun paginationUsesUpdatesBeyondTheFirstPageAndStopsOn404() = runBlocking {
        session.setAccount(AccountInfo(AccountId(1), "First"))
        session.folderState = json(FOLDER_STATE)
        session.folderChatIds[12] = (1L..100L).toList()
        session.pendingFolderChats[12] = listOf(101L)
        session.awaitUpdateCollector()
        store.refreshFolder(12)

        assertEquals(Outcome.Success(true), store.loadMoreInFolder(12))
        val rows = withTimeout(5_000) { store.observeFolder(12).first { it.size == 101 } }
        assertEquals(ChatId(101), rows.last().id)
        assertEquals(Outcome.Success(false), store.loadMoreInFolder(12))
    }

    @Test
    fun resolvingTheAccountIdAfterAuthorizationKeepsTheInitialFolders() = runBlocking {
        session.folderState = json(FOLDER_STATE)
        store.refresh()

        session.setAccount(AccountInfo(AccountId(1), "First"))
        val folders = withTimeout(5_000) { store.observeFolders().first { it.folders.isNotEmpty() } }
        assertEquals(listOf(12L, 4L), folders.folders.map { it.id })
    }

    private fun json(raw: String) = Json.parseToJsonElement(raw).jsonObject

    private companion object {
        const val FOLDER_STATE = """{"@type":"updates","updates":[{
            "@type":"updateChatFolders","main_chat_list_position":1,"chat_folders":[
                {"id":12,"name":{"text":{"text":"Watch"}}},
                {"id":4,"name":{"text":{"text":"Other"}}}
            ]
        }]}"""
    }
}
