package io.github.telegravity.app.di

import dagger.BindsOptionalOf
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import io.github.telegravity.app.demo.DemoSessionProvider
import io.github.telegravity.core.telegram.session.SessionRuntime
import io.github.telegravity.core.telegram.session.TelegramSession
import java.util.Optional
import javax.inject.Singleton

/**
 * Declares that a demo session provider may be absent, so release graphs and debug builds
 * with demo mode disabled resolve the real TDLib runtime instead.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class DemoSessionOptionalModule {
    @BindsOptionalOf
    abstract fun demoSessionProvider(): DemoSessionProvider
}

@Module
@InstallIn(SingletonComponent::class)
object SessionModule {
    @Provides
    @Singleton
    fun provideTelegramSession(
        runtime: SessionRuntime,
        demo: Optional<DemoSessionProvider>
    ): TelegramSession = selectedSession(runtime, demo.orElse(null))
}

/** Disabled or absent demo always falls back to the real TDLib runtime. */
internal fun selectedSession(runtime: TelegramSession, demo: DemoSessionProvider?): TelegramSession =
    if (demo?.isEnabled == true) demo.provide() else runtime
