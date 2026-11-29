package io.github.telegravity.app.demo

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.telegravity.app.BuildConfig
import io.github.telegravity.core.telegram.session.TelegramSession
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Supplies the demo session when this debug build has demo mode enabled. Release builds never
 * see this binding: the implementation lives in the debug source set and the interface is an
 * optional binding.
 */
@Singleton
class DemoSessionProviderImpl @Inject constructor(
    @ApplicationContext context: Context
) : DemoSessionProvider {

    override val isEnabled: Boolean
        get() = BuildConfig.DEMO_MODE

    private val session: TelegramSession by lazy {
        DemoTelegramSession(
            content = DemoContent(DemoStringsFactory.from(context)),
            media = DemoMediaFiles(context)
        )
    }

    override fun provide(): TelegramSession = session
}
