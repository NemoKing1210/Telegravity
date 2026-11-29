package io.github.telegravity.app.di

import io.github.telegravity.app.demo.DemoSessionProvider
import io.github.telegravity.core.telegram.session.TelegramSession
import org.junit.Assert.assertSame
import org.junit.Test

class SessionSelectionTest {
    private val runtime = StubTelegramSession()
    private val demo = StubTelegramSession()

    @Test
    fun absentProviderUsesTheRealRuntime() {
        assertSame(runtime, selectedSession(runtime, null))
    }

    @Test
    fun disabledProviderUsesTheRealRuntime() {
        val provider = object : DemoSessionProvider {
            override val isEnabled = false
            override fun provide(): TelegramSession = demo
        }
        assertSame(runtime, selectedSession(runtime, provider))
    }

    @Test
    fun enabledProviderSuppliesTheDemoSession() {
        val provider = object : DemoSessionProvider {
            override val isEnabled = true
            override fun provide(): TelegramSession = demo
        }
        assertSame(demo, selectedSession(runtime, provider))
    }
}
