package io.github.telegravity.core.media

import androidx.media3.datasource.DataSource
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import io.github.telegravity.core.telegram.file.TdFileAvailabilityProvider
import io.github.telegravity.core.telegram.file.TdLibFileGateway
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class MediaModule {
    @Binds
    @Singleton
    abstract fun bindDataSourceFactory(factory: TdLibDataSource.Factory): DataSource.Factory

    @Binds
    @Singleton
    abstract fun bindFileAvailabilityProvider(gateway: TdLibFileGateway): TdFileAvailabilityProvider

    @Binds
    @Singleton
    abstract fun bindPlaybackEngineFactory(factory: ExoPlaybackEngineFactory): PlaybackEngineFactory
}
