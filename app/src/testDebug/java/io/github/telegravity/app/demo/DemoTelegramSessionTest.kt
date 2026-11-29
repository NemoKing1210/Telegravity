package io.github.telegravity.app.demo

import io.github.telegravity.core.domain.Outcome
import io.github.telegravity.core.model.AccountId
import io.github.telegravity.core.model.AuthState
import io.github.telegravity.core.telegram.file.TdFileState
import io.github.telegravity.core.telegram.json.TdJson
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DemoTelegramSessionTest {

    @Test
    fun startAuthorisesTheFirstSlot() = runTest {
        val session = newSession(backgroundScope)

        val result = session.start("account-1")

        assertTrue(result is Outcome.Success)
        assertEquals(AuthState.Ready, session.authState.value)
        assertEquals(AccountId(9_000_000_000_001L), session.account.value?.id)
        assertTrue(session.isStarted)
    }

    @Test
    fun secondStartOnTheRunningSlotIsANoOp() = runTest {
        val session = newSession(backgroundScope)
        session.start("account-1")
        session.logout()

        session.start("account-1")

        assertTrue(session.authState.value is AuthState.WaitPhoneNumber)
    }

    @Test
    fun newlyAddedSlotRequiresSignIn() = runTest {
        val session = newSession(backgroundScope)
        session.start("account-1")
        session.close()

        session.start("account-2")

        assertTrue(session.authState.value is AuthState.WaitPhoneNumber)
        assertNull(session.account.value)
    }

    @Test
    fun demoLoginReachesReady() = runTest {
        val session = newSession(backgroundScope)
        session.start("account-1")
        session.logout()

        session.submitPhoneNumber("+10000000000")
        assertTrue(session.authState.value is AuthState.WaitCode)
        session.submitCode("12345")

        assertEquals(AuthState.Ready, session.authState.value)
        assertEquals(AccountId(9_000_000_000_001L), session.account.value?.id)
    }

    @Test
    fun qrCodeAutoConfirms() = runTest {
        val session = newSession(backgroundScope)
        session.start("account-1")
        session.logout()

        session.requestQrCode()
        assertTrue(session.authState.value is AuthState.WaitQrConfirmation)

        advanceTimeBy(3_000)
        runCurrent()

        assertEquals(AuthState.Ready, session.authState.value)
    }

    @Test
    fun filesBecomeCompletedAndArePublished() = runTest {
        val session = newSession(backgroundScope)
        session.start("account-1")

        val file = session.getFile(601)
        assertTrue(file is Outcome.Success)
        assertTrue(session.fileStates.value[601]?.isDownloadingCompleted == true)
        assertTrue(session.downloadFile(701) is Outcome.Success)
    }

    @Test
    fun unknownFileIdFailsWithoutCrashing() = runTest {
        val session = newSession(backgroundScope)
        session.start("account-1")

        assertTrue(session.getFile(999) is Outcome.Failure)
    }

    @Test
    fun requestsAnswerChatJson() = runTest {
        val session = newSession(backgroundScope)
        session.start("account-1")

        val chats = session.request(
            TdJson.request("getChats") {
                put("chat_list", buildJsonObject { put("@type", "chatListMain") })
            }
        ) as Outcome.Success
        assertTrue(chats.value["chat_ids"] != null)

        val chat = session.request(TdJson.request("getChat") { put("chat_id", 1001L) }) as Outcome.Success
        assertEquals("Demo Channel", chat.value["title"]?.toString()?.trim('"'))

        assertTrue(session.request(TdJson.request("viewMessages")) is Outcome.Success)
    }

    private fun newSession(scope: CoroutineScope): DemoTelegramSession = DemoTelegramSession(
        content = DemoContent(demoStrings(), clock = { NOW_SECONDS }),
        media = FakeMedia(),
        clock = { NOW_SECONDS * 1_000L },
        scope = scope
    )

    private class FakeMedia : DemoMediaSource {
        override fun fileFor(kind: DemoMediaKind, fileId: Int): TdFileState? {
            if (fileId !in setOf(501, 601, 701, 801)) {
                return null
            }
            return TdFileState(
                id = fileId,
                size = 1L,
                expectedSize = 1L,
                path = "/tmp/demo/$fileId",
                canBeDownloaded = true,
                isDownloadingActive = false,
                isDownloadingCompleted = true,
                downloadedPrefixSize = 1L,
                downloadedSize = 1L
            )
        }
    }

    private companion object {
        const val NOW_SECONDS = 1_700_000_000L
    }
}
