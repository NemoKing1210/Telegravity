package io.github.telegravity.feature.player

import io.github.telegravity.core.domain.PlaybackProgressRepository
import io.github.telegravity.core.media.PlaybackEngine
import io.github.telegravity.core.model.MediaKey
import io.github.telegravity.core.model.MediaKind
import io.github.telegravity.core.model.PlaybackProgress
import io.github.telegravity.core.model.PlaybackProgressRules
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Captures the engine on its owner thread and persists samples in the current account. */
internal class PlayerProgressWriter(
    private val progressRepository: PlaybackProgressRepository,
    private val scope: CoroutineScope,
    private val state: MutableStateFlow<PlayerUiState>,
    private val currentKey: () -> MediaKey?
) {
    private var lastSavedAt = 0L

    suspend fun saveTick(current: PlaybackEngine, justPaused: Boolean) {
        val progress = snapshot(current, markWatched = false) ?: return
        val intervalElapsed = progress.updatedAtEpochMs - lastSavedAt >= SAVE_INTERVAL_MS
        if (justPaused || progress.completed || intervalElapsed) persistProgress(progress)
    }

    fun markWatched(current: PlaybackEngine?) {
        if (state.value.media?.kind == MediaKind.VIDEO) saveNow(current, markWatched = true)
    }

    fun saveNow(current: PlaybackEngine?, markWatched: Boolean = false) {
        if (current == null) return
        val progress = snapshot(current, markWatched) ?: return
        // Begin the write before the route can release its engine and cancel the view model.
        scope.launch(start = CoroutineStart.UNDISPATCHED) {
            withContext(NonCancellable) { persistProgress(progress, userInitiated = markWatched) }
        }
    }

    private fun snapshot(current: PlaybackEngine, markWatched: Boolean): PlaybackProgress? {
        val snapshot = state.value
        val mediaKey = currentKey() ?: return null
        if (snapshot.watched || (snapshot.resumePrompt != null && !markWatched)) return null
        val duration = current.durationMs.takeIf { it > 0L } ?: snapshot.media?.durationMs ?: 0L
        val position = current.positionMs.coerceAtLeast(0L)
        val completed = markWatched || current.ended || PlaybackProgressRules.isCompleted(position, duration)
        if (position == 0L && !completed) return null
        return PlaybackProgress(
            accountId = mediaKey.accountId,
            chatId = mediaKey.chatId,
            messageId = mediaKey.messageId,
            positionMs = if (completed && duration > 0L) duration else position,
            durationMs = duration,
            updatedAtEpochMs = System.currentTimeMillis(),
            completed = completed
        )
    }

    private suspend fun persistProgress(progress: PlaybackProgress, userInitiated: Boolean = false) {
        val mediaKey = MediaKey(progress.accountId, progress.chatId, progress.messageId)
        lastSavedAt = progress.updatedAtEpochMs
        try {
            progressRepository.save(progress)
            if (currentKey() == mediaKey && progress.completed) {
                state.update { it.copy(watched = true, watchStatusSaveFailed = false) }
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            if (currentKey() == mediaKey && userInitiated) state.update { it.copy(watchStatusSaveFailed = true) }
        }
    }

    private companion object {
        const val SAVE_INTERVAL_MS = 5_000L
    }
}
