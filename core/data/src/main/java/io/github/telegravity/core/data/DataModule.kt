package io.github.telegravity.core.data

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import io.github.telegravity.core.data.account.LocalAccountData
import io.github.telegravity.core.data.account.RoomLocalAccountData
import io.github.telegravity.core.data.auth.AuthRepositoryImpl
import io.github.telegravity.core.data.chat.ChatRepositoryImpl
import io.github.telegravity.core.data.chat.MessageRepositoryImpl
import io.github.telegravity.core.data.library.FavoritesRepositoryImpl
import io.github.telegravity.core.data.library.PlaybackProgressRepositoryImpl
import io.github.telegravity.core.data.media.MediaRepositoryImpl
import io.github.telegravity.core.data.settings.AccountRepositoryImpl
import io.github.telegravity.core.data.settings.CacheRepositoryImpl
import io.github.telegravity.core.data.settings.ProxyRepositoryImpl
import io.github.telegravity.core.data.settings.SettingsRepositoryImpl
import io.github.telegravity.core.domain.AccountRepository
import io.github.telegravity.core.domain.AuthRepository
import io.github.telegravity.core.domain.CacheRepository
import io.github.telegravity.core.domain.ChatRepository
import io.github.telegravity.core.domain.FavoritesRepository
import io.github.telegravity.core.domain.MediaRepository
import io.github.telegravity.core.domain.MessageRepository
import io.github.telegravity.core.domain.PlaybackProgressRepository
import io.github.telegravity.core.domain.ProxyRepository
import io.github.telegravity.core.domain.SettingsRepository
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class DataModule {
    @Binds
    @Singleton
    abstract fun bindAuthRepository(impl: AuthRepositoryImpl): AuthRepository

    @Binds
    @Singleton
    abstract fun bindChatRepository(impl: ChatRepositoryImpl): ChatRepository

    @Binds
    @Singleton
    abstract fun bindMessageRepository(impl: MessageRepositoryImpl): MessageRepository

    @Binds
    @Singleton
    abstract fun bindMediaRepository(impl: MediaRepositoryImpl): MediaRepository

    @Binds
    @Singleton
    abstract fun bindPlaybackProgressRepository(impl: PlaybackProgressRepositoryImpl): PlaybackProgressRepository

    @Binds
    @Singleton
    abstract fun bindFavoritesRepository(impl: FavoritesRepositoryImpl): FavoritesRepository

    @Binds
    @Singleton
    abstract fun bindSettingsRepository(impl: SettingsRepositoryImpl): SettingsRepository

    @Binds
    @Singleton
    abstract fun bindProxyRepository(impl: ProxyRepositoryImpl): ProxyRepository

    @Binds
    @Singleton
    abstract fun bindAccountRepository(impl: AccountRepositoryImpl): AccountRepository

    @Binds
    @Singleton
    abstract fun bindCacheRepository(impl: CacheRepositoryImpl): CacheRepository

    @Binds
    @Singleton
    abstract fun bindLocalAccountData(impl: RoomLocalAccountData): LocalAccountData
}
