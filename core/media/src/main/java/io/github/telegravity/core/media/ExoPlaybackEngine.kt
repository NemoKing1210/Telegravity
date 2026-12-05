package io.github.telegravity.core.media

import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem as ExoMediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/** ExoPlayer implementation of [PlaybackEngine]. All calls stay on the caller's thread. */
@OptIn(UnstableApi::class)
class ExoPlaybackEngine(
    private val player: ExoPlayer,
    sessions: GravityMediaSessionFactory
) : PlaybackEngine {

    @Volatile
    private var error: String? = null

    /** ExoPlayer pauses and ducks on audio focus loss when it owns focus, which it does here. */
    private val session: MediaSession

    init {
        player.setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                .build(),
            true
        )
        session = sessions.create(player)
        player.addListener(object : Player.Listener {
            override fun onPlayerError(playerError: PlaybackException) {
                error = playerError.errorCodeName
            }
        })
    }

    override val platformPlayer: Any
        get() = player

    override val isPlaying: Boolean
        get() = player.isPlaying

    override val ended: Boolean
        get() = player.playbackState == Player.STATE_ENDED

    override val positionMs: Long
        get() = player.currentPosition.coerceAtLeast(0L)

    override val durationMs: Long
        get() = player.duration.takeIf { it > 0L } ?: 0L

    override val isSeekable: Boolean
        get() = player.isCommandAvailable(Player.COMMAND_GET_CURRENT_MEDIA_ITEM) &&
            player.isCommandAvailable(Player.COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM) &&
            player.isCurrentMediaItemSeekable

    override val buffering: Boolean
        get() = player.playbackState == Player.STATE_BUFFERING

    override val playbackError: String?
        get() = error

    override val audioTracks: List<PlaybackTrack>
        get() = tracksOf(PlaybackTrackKind.AUDIO)

    override val textTracks: List<PlaybackTrack>
        get() = tracksOf(PlaybackTrackKind.TEXT)

    override fun prepare(fileId: Int, resumePositionMs: Long) {
        error = null
        player.setMediaItem(ExoMediaItem.fromUri(TdLibDataSource.uri(fileId).toString()))
        if (resumePositionMs > 0L) {
            player.seekTo(resumePositionMs)
        }
        player.prepare()
        player.playWhenReady = true
    }

    override fun play() {
        player.play()
    }

    override fun pause() {
        player.pause()
    }

    override fun seekTo(positionMs: Long) {
        player.seekTo(positionMs.coerceAtLeast(0L))
    }

    override fun selectAudioTrack(id: String) {
        val override = overrideFor(PlaybackTrackKind.AUDIO, id) ?: return
        player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, false)
            .setOverrideForType(override)
            .build()
    }

    override fun setSpeed(speed: Float) {
        player.setPlaybackSpeed(speed.coerceIn(MIN_SPEED, MAX_SPEED))
    }

    override fun selectTextTrack(id: String?) {
        val builder = player.trackSelectionParameters.buildUpon()
            .clearOverridesOfType(C.TRACK_TYPE_TEXT)
        player.trackSelectionParameters = if (id == null) {
            builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true).build()
        } else {
            val override = overrideFor(PlaybackTrackKind.TEXT, id) ?: return
            builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                .setOverrideForType(override)
                .build()
        }
    }

    private fun tracksOf(kind: PlaybackTrackKind): List<PlaybackTrack> = buildList {
        val tracks = player.currentTracks
        for (groupIndex in 0 until tracks.groups.size) {
            val group = tracks.groups[groupIndex]
            if (group.type != kind.trackType()) {
                continue
            }
            for (trackIndex in 0 until group.length) {
                if (!group.isTrackSupported(trackIndex)) {
                    continue
                }
                val format = group.getTrackFormat(trackIndex)
                add(
                    PlaybackTrack(
                        id = trackId(groupIndex, trackIndex),
                        kind = kind,
                        label = format.label,
                        language = format.language,
                        mimeType = format.sampleMimeType,
                        selected = group.isTrackSelected(trackIndex)
                    )
                )
            }
        }
    }

    /** The id is positional, so it is only valid for the current track list. */
    private fun overrideFor(kind: PlaybackTrackKind, id: String): TrackSelectionOverride? {
        val parts = id.split(':')
        val groupIndex = parts.getOrNull(0)?.toIntOrNull() ?: return null
        val trackIndex = parts.getOrNull(1)?.toIntOrNull() ?: return null
        val group: Tracks.Group = player.currentTracks.groups.getOrNull(groupIndex) ?: return null
        if (group.type != kind.trackType() || trackIndex !in 0 until group.length) {
            return null
        }
        return TrackSelectionOverride(group.mediaTrackGroup, trackIndex)
    }

    private fun PlaybackTrackKind.trackType(): Int = when (this) {
        PlaybackTrackKind.AUDIO -> C.TRACK_TYPE_AUDIO
        PlaybackTrackKind.TEXT -> C.TRACK_TYPE_TEXT
    }

    private fun trackId(groupIndex: Int, trackIndex: Int): String = "$groupIndex:$trackIndex"

    override fun release() {
        session.release()
        player.release()
    }

    private companion object {
        const val MIN_SPEED = 0.25f
        const val MAX_SPEED = 4f
    }
}

@Singleton
class ExoPlaybackEngineFactory @Inject constructor(
    @ApplicationContext context: Context,
    private val players: GravityPlayerFactory,
    private val sessions: GravityMediaSessionFactory
) : PlaybackEngineFactory {
    private val appContext = context.applicationContext

    override fun create(): PlaybackEngine = ExoPlaybackEngine(players.create(appContext), sessions)
}
