package io.github.telegravity.core.data.account

import io.github.telegravity.core.data.chat.ChatStore
import io.github.telegravity.core.data.chat.MessageStore
import io.github.telegravity.core.data.settings.AccountRepositoryImpl
import io.github.telegravity.core.domain.Outcome
import io.github.telegravity.core.model.AccountId
import io.github.telegravity.core.model.AccountInfo
import io.github.telegravity.core.model.AppError
import io.github.telegravity.core.model.ChatFilter
import io.github.telegravity.core.model.ChatId
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Account isolation at the repository boundary. Every case proves that a switch, an add or a
 * removal cannot leave the previous account's chats, history or local rows visible.
 */
class AccountSwitchingTest {

    private val session = FakeTelegramSession()
    private val slots = FakeAccountSlotStore(listOf(FIRST, SECOND), FIRST)
    private val localData = RecordingLocalAccountData()
    private val secretStore = RecordingSecretStore()
    private val paths = RecordingPathsProvider()
    private val chats = ChatStore(session)
    private val messages = MessageStore(session)
    private val repository = AccountRepositoryImpl(
        session = session,
        slotStore = slots,
        localData = localData,
        secretStore = secretStore,
        paths = paths,
        chats = chats,
        messages = messages
    )

    @Test
    fun switchingClearsThePreviousAccountsChatsAndHistory() = runBlocking {
        seedCaches(FIRST)
        assertTrue("precondition: chats are cached", chats.observe(ChatFilter.ALL).first().isNotEmpty())

        val switched = repository.switchTo(SECOND)

        assertEquals(Outcome.Success(Unit), switched)
        assertTrue("chats must not survive a switch", chats.observe(ChatFilter.ALL).first().isEmpty())
        assertTrue(
            "history must not survive a switch",
            messages.observe(ChatId(CHAT_ID)).first().isEmpty()
        )
    }

    @Test
    fun switchingClosesTheClientBeforeStartingTheNextSlot() = runBlocking {
        seedCaches(FIRST)

        repository.switchTo(SECOND)

        assertEquals(1, session.closeCount)
        assertEquals(listOf(FIRST, SECOND), session.startedSlots)
        assertEquals(SECOND, slots.currentActive)
    }

    @Test
    fun aFailedStartLeavesTheStoredActiveSlotAlone() = runBlocking {
        seedCaches(FIRST)
        session.startFailure = AppError.NativeUnavailable("native library is missing")

        val switched = repository.switchTo(SECOND)

        assertTrue(switched is Outcome.Failure)
        assertEquals("the previous slot must stay active", FIRST, slots.currentActive)
    }

    @Test
    fun addingASlotPicksTheLowestFreeIdAndActivatesIt() = runBlocking {
        slots.setAccountSlots(listOf(FIRST, "account-3"))
        slots.setActiveSlot(FIRST)

        val added = repository.addSlot()

        assertEquals(Outcome.Success<String>("account-2"), added)
        assertEquals(listOf(FIRST, "account-3", "account-2"), slots.currentSlots)
        assertEquals("account-2", slots.currentActive)
        assertEquals("account-2", session.startedSlot)
    }

    @Test
    fun removingTheActiveSlotDeletesItsStorageAndStartsAnother() = runBlocking {
        session.setAccount(AccountInfo(id = AccountId(7L), displayName = "Ann"))
        seedCaches(FIRST)

        val removed = repository.removeSlot(FIRST)

        assertEquals(Outcome.Success(Unit), removed)
        assertEquals(listOf(FIRST), paths.deleted)
        assertEquals(listOf(FIRST), secretStore.deletedKeys)
        assertEquals(listOf(AccountId(7L)), localData.cleared)
        assertEquals(listOf(SECOND), slots.currentSlots)
        assertEquals(SECOND, slots.currentActive)
        assertEquals(SECOND, session.startedSlot)
        assertTrue("the removed account's chats must be gone", chats.observe(ChatFilter.ALL).first().isEmpty())
    }

    @Test
    fun removingAnInactiveSlotNeverTouchesTheRunningClient() = runBlocking {
        val removed = repository.removeSlot(SECOND)

        assertEquals(Outcome.Success(Unit), removed)
        assertEquals(0, session.closeCount)
        assertEquals(listOf(FIRST), slots.currentSlots)
        assertEquals(FIRST, slots.currentActive)
        assertEquals(listOf(SECOND), paths.deleted)
        assertTrue("no rows exist to clear for an inactive slot", localData.cleared.isEmpty())
    }

    @Test
    fun theLastSlotCannotBeRemoved() = runBlocking {
        slots.setAccountSlots(listOf(FIRST))
        slots.setActiveSlot(FIRST)

        val removed = repository.removeSlot(FIRST)

        assertTrue(removed is Outcome.Failure)
        assertEquals(listOf(FIRST), slots.currentSlots)
        assertTrue(paths.deleted.isEmpty())
    }

    @Test
    fun signingOutClearsTheActiveSlotButKeepsItListed() = runBlocking {
        session.setAccount(AccountInfo(id = AccountId(9L), displayName = "Bob"))

        val cleared = repository.removeLocalData()

        assertEquals(Outcome.Success(Unit), cleared)
        assertEquals(listOf(FIRST), paths.deleted)
        assertEquals(listOf(FIRST), secretStore.deletedKeys)
        assertEquals(listOf(AccountId(9L)), localData.cleared)
        assertEquals("the slot stays so sign-in can reuse it", listOf(FIRST, SECOND), slots.currentSlots)
    }

    /** Fills both stores the way a signed-in client would, through the session seam. */
    private suspend fun seedCaches(slot: String) {
        session.start(slot)
        chats.refresh()
        messages.refresh(ChatId(CHAT_ID))
    }

    private companion object {
        const val FIRST = "account-1"
        const val SECOND = "account-2"
        const val CHAT_ID = 42L
    }
}
