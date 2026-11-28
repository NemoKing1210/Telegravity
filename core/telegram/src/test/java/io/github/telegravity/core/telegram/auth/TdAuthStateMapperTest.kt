package io.github.telegravity.core.telegram.auth

import io.github.telegravity.core.model.AppError
import io.github.telegravity.core.model.AuthState
import io.github.telegravity.core.telegram.json.TdJson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TdAuthStateMapperTest {

    @Test
    fun mapsPhoneNumberState() {
        val state = TdJson.parseObject("""{"@type":"authorizationStateWaitPhoneNumber"}""")!!
        assertEquals(AuthState.WaitPhoneNumber, TdAuthStateMapper.map(state))
    }

    @Test
    fun mapsCodeStateWithLengthAndTimeout() {
        val state = TdJson.parseObject(
            """
            {"@type":"authorizationStateWaitCode","code_info":{
              "@type":"authenticationCodeInfo",
              "timeout":120,
              "type":{"@type":"authenticationCodeTypeTelegramMessage","length":5}
            }}
            """.trimIndent()
        )!!
        assertEquals(
            AuthState.WaitCode(codeLength = 5, isTelegramCode = true, timeoutSeconds = 120),
            TdAuthStateMapper.map(state)
        )
    }

    @Test
    fun mapsPasswordStateWithHint() {
        val state = TdJson.parseObject(
            """{"@type":"authorizationStateWaitPassword","password_hint":"pet","has_recovery_email_address":true}"""
        )!!
        assertEquals(
            AuthState.WaitPassword(hint = "pet", hasRecoveryEmail = true),
            TdAuthStateMapper.map(state)
        )
    }

    @Test
    fun mapsQrConfirmationLink() {
        val state = TdJson.parseObject(
            """{"@type":"authorizationStateWaitOtherDeviceConfirmation","link":"tg://login?token=abc"}"""
        )!!
        assertEquals(
            AuthState.WaitQrConfirmation(link = "tg://login?token=abc"),
            TdAuthStateMapper.map(state)
        )
    }

    @Test
    fun mapsReadyAndClosed() {
        val ready = TdJson.parseObject("""{"@type":"authorizationStateReady"}""")!!
        val closed = TdJson.parseObject("""{"@type":"authorizationStateClosed"}""")!!
        assertEquals(AuthState.Ready, TdAuthStateMapper.map(ready))
        assertEquals(AuthState.Closed, TdAuthStateMapper.map(closed))
    }

    @Test
    fun unsupportedEmailFlowFailsSafely() {
        val state = TdJson.parseObject("""{"@type":"authorizationStateWaitEmailAddress"}""")!!
        val mapped = TdAuthStateMapper.map(state)
        assertTrue(mapped is AuthState.Failed)
        assertTrue((mapped as AuthState.Failed).error is AppError.Unsupported)
    }

    @Test
    fun unknownStateFailsSafely() {
        val state = TdJson.parseObject("""{"@type":"authorizationStateSomethingNew"}""")!!
        val mapped = TdAuthStateMapper.map(state)
        assertTrue(mapped is AuthState.Failed)
        assertTrue((mapped as AuthState.Failed).error is AppError.Unknown)
    }
}
