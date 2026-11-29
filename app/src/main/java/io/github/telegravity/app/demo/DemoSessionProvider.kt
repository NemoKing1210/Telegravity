package io.github.telegravity.app.demo

import io.github.telegravity.core.telegram.session.TelegramSession

/** Composition-root seam that lets a debug build replace the TDLib session. */
interface DemoSessionProvider {
    /** Whether this build and configuration should use the demo session. */
    val isEnabled: Boolean

    /** The single demo session; only called when [isEnabled] is true. */
    fun provide(): TelegramSession
}
