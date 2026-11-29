package io.github.telegravity.core.telegram

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import io.github.telegravity.core.telegram.transport.NativeTdJsonTransport
import io.github.telegravity.core.telegram.transport.TdJsonTransport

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
