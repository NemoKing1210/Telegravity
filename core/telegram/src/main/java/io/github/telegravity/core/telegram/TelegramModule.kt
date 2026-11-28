package io.github.telegravity.core.telegram

import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import io.github.telegravity.core.telegram.session.SessionRuntime
import io.github.telegravity.core.telegram.session.TelegramSession
import io.github.telegravity.core.telegram.transport.NativeTdJsonTransport
import io.github.telegravity.core.telegram.transport.TdJsonTransport
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object TelegramModule {
    /**
     * Not a singleton: the session runtime closes a client by discarding its whole transport
     * and gateway, because a [io.github.telegravity.core.telegram.gateway.TdLibGateway] can
     * never be restarted once closed.
     */
    @Provides
    fun provideTransport(): TdJsonTransport = NativeTdJsonTransport()
}

@Module
@InstallIn(SingletonComponent::class)
abstract class TelegramSessionModule {
    @Binds
    @Singleton
    abstract fun bindTelegramSession(runtime: SessionRuntime): TelegramSession
}
