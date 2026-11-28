package io.github.telegravity.core.media

import android.content.Context
import androidx.media3.common.Player
import androidx.media3.session.MediaSession
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Creates the platform [MediaSession] for the running player so hardware media buttons and
 * system media controls reach playback. MVP has no background playback, so the session lives
 * exactly as long as the player screen and is never hosted by a service.
 */
@Singleton
class GravityMediaSessionFactory @Inject constructor(
    @ApplicationContext private val context: Context
) {
    fun create(player: Player): MediaSession = MediaSession.Builder(context, player).build()
}
