package io.github.telegravity.core.database

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.github.telegravity.core.database.dao.FavoriteDao
import io.github.telegravity.core.database.dao.PlaybackProgressDao
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): TelegravityDatabase =
        Room.databaseBuilder(context, TelegravityDatabase::class.java, TelegravityDatabase.NAME)
            .addMigrations(TelegravityDatabase.MIGRATION_1_2, TelegravityDatabase.MIGRATION_2_3)
            .build()

    @Provides
    fun providePlaybackProgressDao(database: TelegravityDatabase): PlaybackProgressDao = database.playbackProgressDao()

    @Provides
    fun provideFavoriteDao(database: TelegravityDatabase): FavoriteDao = database.favoriteDao()
}
