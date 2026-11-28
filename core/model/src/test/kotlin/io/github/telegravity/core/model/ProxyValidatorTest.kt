package io.github.telegravity.core.model

import org.junit.Assert.assertEquals
import org.junit.Test

class ProxyValidatorTest {

    @Test
    fun directIsAlwaysValid() {
        assertEquals(ProxyValidation.Valid, ProxyValidator.validate(ProxyConfig.Direct))
    }

    @Test
    fun socks5AcceptsCompleteConfiguration() {
        val config = ProxyConfig.Socks5(
            host = "proxy.example.org",
            port = 1080,
            username = "user",
            password = "secret"
        )
        assertEquals(ProxyValidation.Valid, ProxyValidator.validate(config))
    }

    @Test
    fun socks5AcceptsAnonymousConfiguration() {
        val config = ProxyConfig.Socks5(host = "10.0.0.5", port = 1080)
        assertEquals(ProxyValidation.Valid, ProxyValidator.validate(config))
    }

    @Test
    fun socks5RejectsUsernameWithoutPassword() {
        val config = ProxyConfig.Socks5(host = "proxy.example.org", port = 1080, username = "user")
        assertEquals(
            ProxyValidation.Invalid(ProxyValidation.Invalid.Reason.INCOMPLETE_CREDENTIALS),
            ProxyValidator.validate(config)
        )
    }

    @Test
    fun rejectsInvalidHost() {
        val config = ProxyConfig.Socks5(host = "bad host", port = 1080)
        assertEquals(
            ProxyValidation.Invalid(ProxyValidation.Invalid.Reason.INVALID_HOST),
            ProxyValidator.validate(config)
        )
    }

    @Test
    fun rejectsBlankHost() {
        val config = ProxyConfig.Socks5(host = "  ", port = 1080)
        assertEquals(
            ProxyValidation.Invalid(ProxyValidation.Invalid.Reason.EMPTY_HOST),
            ProxyValidator.validate(config)
        )
    }

    @Test
    fun rejectsPortOutOfRange() {
        assertEquals(
            ProxyValidation.Invalid(ProxyValidation.Invalid.Reason.INVALID_PORT),
            ProxyValidator.validate(ProxyConfig.Socks5(host = "proxy.example.org", port = 0))
        )
        assertEquals(
            ProxyValidation.Invalid(ProxyValidation.Invalid.Reason.INVALID_PORT),
            ProxyValidator.validate(ProxyConfig.Socks5(host = "proxy.example.org", port = 70_000))
        )
    }

    @Test
    fun mtProtoAcceptsHexadecimalSecret() {
        val config = ProxyConfig.MtProto(
            host = "mt.example.org",
            port = 443,
            secret = "dd0123456789abcdef0123456789abcdef"
        )
        assertEquals(ProxyValidation.Valid, ProxyValidator.validate(config))
    }

    @Test
    fun mtProtoRejectsShortSecret() {
        val config = ProxyConfig.MtProto(host = "mt.example.org", port = 443, secret = "abc")
        assertEquals(
            ProxyValidation.Invalid(ProxyValidation.Invalid.Reason.INVALID_SECRET),
            ProxyValidator.validate(config)
        )
    }

    @Test
    fun mtProtoRejectsEmptySecret() {
        val config = ProxyConfig.MtProto(host = "mt.example.org", port = 443, secret = "")
        assertEquals(
            ProxyValidation.Invalid(ProxyValidation.Invalid.Reason.EMPTY_SECRET),
            ProxyValidator.validate(config)
        )
    }
}
