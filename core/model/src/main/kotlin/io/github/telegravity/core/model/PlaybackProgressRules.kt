package io.github.telegravity.core.model

/**
 * Resume and completion rules for playback progress. A title watched past [COMPLETED_FRACTION]
 * is treated as finished, so reopening it starts from the beginning instead of the credits.
 */
object PlaybackProgressRules {
    const val COMPLETED_FRACTION = 0.95f

    fun isCompleted(progress: PlaybackProgress): Boolean =
        progress.completed || isCompleted(progress.positionMs, progress.durationMs)

    fun isCompleted(positionMs: Long, durationMs: Long): Boolean {
        if (durationMs <= 0L) {
            return false
        }
        return positionMs.toFloat() / durationMs.toFloat() >= COMPLETED_FRACTION
    }

    fun resumePositionMs(progress: PlaybackProgress?): Long {
        if (progress == null || progress.positionMs <= 0L) {
            return 0L
        }
        return if (isCompleted(progress)) 0L else progress.positionMs
    }
}
