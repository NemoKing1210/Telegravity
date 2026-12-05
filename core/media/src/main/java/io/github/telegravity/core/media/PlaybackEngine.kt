package io.github.telegravity.core.media

/**
 * Playback boundary used by presentation code. The engine owns the platform player and is
 * created and released with the player screen; exposing it behind an interface keeps the
 * ViewModel testable and keeps Media3 out of unrelated features.
 */
/** Audio or subtitle rendition exposed to presentation code without Media3 types. */
enum class PlaybackTrackKind { AUDIO, TEXT }

data class PlaybackTrack(
    val id: String,
    val kind: PlaybackTrackKind,
    val label: String? = null,
    val language: String? = null,
    val mimeType: String? = null,
    val selected: Boolean = false
)

interface PlaybackEngine {
    /** Platform player for view binding. Null in tests and when the engine is not attached. */
    val platformPlayer: Any?

    val isPlaying: Boolean
    val ended: Boolean
    val positionMs: Long
    val durationMs: Long
    val isSeekable: Boolean
    val buffering: Boolean
    val playbackError: String?
    val audioTracks: List<PlaybackTrack>
    val textTracks: List<PlaybackTrack>

    fun prepare(fileId: Int, resumePositionMs: Long)
    fun play()
    fun pause()
    fun seekTo(positionMs: Long)
    fun selectAudioTrack(id: String)

    /** Applies a playback speed; 1.0 is normal. Values outside 0.25–4.0 are clamped. */
    fun setSpeed(speed: Float)

    /** Pass null to disable subtitles. */
    fun selectTextTrack(id: String?)
    fun release()
}

fun interface PlaybackEngineFactory {
    fun create(): PlaybackEngine
}
