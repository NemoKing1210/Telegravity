package io.github.telegravity.core.media

import android.content.Context
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import javax.inject.Inject
import javax.inject.Singleton

/** Creates ExoPlayer instances that read Telegram media through [TdLibDataSource]. */
@Singleton
@androidx.annotation.OptIn(UnstableApi::class)
class GravityPlayerFactory @Inject constructor(
    private val dataSourceFactory: DataSource.Factory
) {
    fun create(context: Context): ExoPlayer = ExoPlayer.Builder(context)
        .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory))
        .build()
}
