package io.github.telegravity.feature.player

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.telegravity.core.domain.AccountRepository
import io.github.telegravity.core.domain.FavoritesRepository
import io.github.telegravity.core.domain.MediaRepository
import io.github.telegravity.core.domain.MessageRepository
import io.github.telegravity.core.domain.Outcome
import io.github.telegravity.core.domain.PlaybackProgressRepository
import io.github.telegravity.core.domain.SettingsRepository
import io.github.telegravity.core.media.PlaybackEngine
import io.github.telegravity.core.media.PlaybackEngineFactory
import io.github.telegravity.core.media.PlaybackTrack
import io.github.telegravity.core.media.PlaybackTrackKind
import io.github.telegravity.core.model.AppError
import io.github.telegravity.core.model.ChatId
import io.github.telegravity.core.model.DownloadState
import io.github.telegravity.core.model.MediaItem
import io.github.telegravity.core.model.MediaKey
import io.github.telegravity.core.model.MediaKind
import io.github.telegravity.core.model.MessageId
import io.github.telegravity.core.model.PlaybackProgress
import io.github.telegravity.core.model.PlaybackProgressRules
import io.github.telegravity.core.navigation.PlayerRoute
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/** How the video fills the screen; mirrors the Media3 resize modes without exposing them. */
enum class PlayerScale { FIT, FILL, ZOOM }

/**
 * Saved position offered before playback starts. The user chooses explicitly instead of the
 * app guessing, which is what the player experience requires.
 */
data class ResumePrompt(val positionMs: Long)

data class PlayerUiState(
    val media: MediaItem? = null,
    val loading: Boolean = true,
    val error: AppError? = null,
    val positionMs: Long = 0,
    val durationMs: Long = 0,
    val isPlaying: Boolean = false,
    val buffering: Boolean = false,
    val isFavorite: Boolean = false,
    val fallbackAvailable: Boolean = false,
    val photoPath: String? = null,
    val documentPath: String? = null,
    val audioTracks: List<PlaybackTrack> = emptyList(),
    val textTracks: List<PlaybackTrack> = emptyList(),
    val tracksVisible: Boolean = false,
    val speed: Float = 1f,
    val scale: PlayerScale = PlayerScale.FIT,
    val speedOptions: List<Float> = PLAYER_SPEED_STEPS,
    val resumePrompt: ResumePrompt? = null,
    val canSeek: Boolean = false
) {
    val hasTracks: Boolean
        get() = audioTracks.size > 1 || textTracks.isNotEmpty()

    val isActivelyPlaying: Boolean
        get() = isPlaying && !buffering && !loading && error == null

    /** Without a known duration there is no honest timeline target or absolute seek. */
    val isSeekable: Boolean
        get() = canSeek && durationMs > 0L && error == null && !loading
}

sealed interface PlayerAction {
    data class BrowsePhoto(val forward: Boolean) : PlayerAction
    data object TogglePlay : PlayerAction
    data class SeekBy(val deltaMs: Long) : PlayerAction

    /** Commits the timeline's absolute target; the presentation layer owns the pending value. */
    data class SeekTo(val positionMs: Long) : PlayerAction
    data object Retry : PlayerAction
    data object SaveProgress : PlayerAction
    data object ToggleFavorite : PlayerAction
    data object DownloadAndPlay : PlayerAction
    data object ToggleTracks : PlayerAction
    data class SelectAudioTrack(val id: String) : PlayerAction
    data class SelectTextTrack(val id: String?) : PlayerAction

    /** Steps to the next playback speed; the list wraps so a remote can cycle it. */
    data object CycleSpeed : PlayerAction
    data object CycleScale : PlayerAction

    /** Direct choices used by the speed and aspect panels. */
    data class SelectSpeed(val speed: Float) : PlayerAction
    data class SelectScale(val scale: PlayerScale) : PlayerAction

    /** Accepts the saved position shown in [ResumePrompt]. */
    data object ResumeSaved : PlayerAction

    /** Ignores the saved position and restarts from the beginning. */
    data object StartOver : PlayerAction
}

@HiltViewModel
class PlayerViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val mediaRepository: MediaRepository,
    private val progressRepository: PlaybackProgressRepository,
    private val accounts: AccountRepository,
    private val settings: SettingsRepository,
    private val favorites: FavoritesRepository,
    private val engines: PlaybackEngineFactory,
    messages: MessageRepository
) : ViewModel() {

    private val chatId = savedStateHandle.get<Long>(PlayerRoute.CHAT_ID_ARG)
    private val messageId = savedStateHandle.get<Long>(PlayerRoute.MESSAGE_ID_ARG)
    val isGallery = savedStateHandle.get<Boolean>(PlayerRoute.GALLERY_ARG) == true
    private val selection = savedStateHandle.getStateFlow(GALLERY_SELECTION, messageId)
    private val validRoute = chatId != null && messageId != null
    val photoPosition: StateFlow<PhotoGalleryPosition?> = if (isGallery && chatId != null) {
        combine(messages.observeMedia(ChatId(chatId)), accounts.account, selection) { items, account, selected ->
            if (account == null || selected == null) null else photoGalleryPosition(items, account.id, selected)
        }.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    } else {
        MutableStateFlow(null)
    }

    private val _state = MutableStateFlow(PlayerUiState(loading = validRoute))
    val state: StateFlow<PlayerUiState> = _state.asStateFlow()

    private var engine: PlaybackEngine? = null
    private var loadJob: Job? = null
    private var key: MediaKey? = null
    private var ticker: Job? = null
    private var favoriteWatcher: Job? = null
    private var lastSavedAt = 0L
    private var fallbackRunning = false

    /** The prompt is offered once per route; a retry after a failure resumes directly. */
    private var resumePromptHandled = false

    val platformPlayer: Any?
        get() = engine?.platformPlayer

    init {
        if (!validRoute) {
            _state.update {
                it.copy(loading = false, error = AppError.InvalidInput("Missing media route"))
            }
        } else {
            load()
        }
    }

    fun onAction(action: PlayerAction) {
        when (action) {
            is PlayerAction.BrowsePhoto -> load(photoPosition.value.neighborOf(selection.value, action.forward))
            PlayerAction.TogglePlay -> togglePlay()
            is PlayerAction.SeekBy -> seekBy(action.deltaMs)
            is PlayerAction.SeekTo -> seekTo(action.positionMs)
            PlayerAction.Retry -> {
                // A retry is not a fresh start, so it never asks about the saved position again.
                resumePromptHandled = true
                load()
            }
            PlayerAction.SaveProgress -> viewModelScope.launch { save(force = true) }
            PlayerAction.ToggleFavorite -> toggleFavorite()
            PlayerAction.DownloadAndPlay -> downloadAndPlay()
            PlayerAction.ToggleTracks -> _state.update { it.copy(tracksVisible = !it.tracksVisible) }
            is PlayerAction.SelectAudioTrack -> selectTrack(PlaybackTrackKind.AUDIO, action.id)
            is PlayerAction.SelectTextTrack -> selectTrack(PlaybackTrackKind.TEXT, action.id)
            PlayerAction.CycleSpeed, PlayerAction.CycleScale -> cycle(action)
            is PlayerAction.SelectSpeed -> selectSpeed(action.speed)
            is PlayerAction.SelectScale -> _state.update { it.copy(scale = action.scale) }
            PlayerAction.ResumeSaved -> resolveResume(resume = true)
            PlayerAction.StartOver -> resolveResume(resume = false)
        }
    }

    fun releasePlayback() {
        loadJob?.cancel()
        stop()
        _state.update { it.copy(isPlaying = false, buffering = false) }
    }

    override fun onCleared() {
        stop()
        super.onCleared()
    }

    private fun load(message: Long? = selection.value) {
        val chat = chatId ?: return
        if (message == null) return
        loadJob?.cancel()
        if (message != selection.value) {
            stop()
            key = null
            _state.value = PlayerUiState()
            savedStateHandle[GALLERY_SELECTION] = message
        }
        loadJob = viewModelScope.launch {
            stop()
            _state.update { it.copy(loading = true, error = null) }
            val account = accounts.account.first()?.id
            if (account == null) {
                fail(AppError.Configuration("No active Telegram account"))
                return@launch
            }
            val mediaKey = MediaKey(account, ChatId(chat), MessageId(message))
            key = mediaKey
            when (val result = mediaRepository.resolve(mediaKey)) {
                is Outcome.Failure -> fail(result.error)
                is Outcome.Success -> if (isGallery && result.value.kind != MediaKind.PHOTO) {
                    fail(AppError.Unsupported("Gallery item is no longer a photo"))
                } else {
                    start(result.value, mediaKey)
                }
            }
        }
    }

    private suspend fun start(item: MediaItem, mediaKey: MediaKey) {
        val fileId = item.fileId
        if (fileId == null) {
            fail(AppError.Unsupported("This media type cannot be played"))
            return
        }
        favoriteWatcher = viewModelScope.launch {
            favorites.isFavorite(mediaKey).collect { favorite ->
                _state.update { it.copy(isFavorite = favorite) }
            }
        }
        if (item.kind == MediaKind.PHOTO) {
            downloadFile(item, mediaKey, photo = true)
            return
        }
        if (item.kind == MediaKind.DOCUMENT) {
            downloadFile(item, mediaKey, photo = false)
            return
        }
        if (!item.kind.isPlayable()) {
            fail(AppError.Unsupported("This media type cannot be played"))
            return
        }
        val resume = if (settings.settings.first().resumePlayback) {
            PlaybackProgressRules.resumePositionMs(progressRepository.observe(mediaKey).first())
        } else {
            0L
        }
        val prompt = if (resume > 0L && !resumePromptHandled) ResumePrompt(resume) else null
        resumePromptHandled = true
        val created = engines.create()
        engine = created
        _state.update {
            it.copy(
                loading = false,
                media = item,
                positionMs = resume,
                durationMs = item.durationMs ?: 0L,
                fallbackAvailable = false,
                resumePrompt = prompt
            )
        }
        created.prepare(fileId, resume)
        created.setSpeed(_state.value.speed)
        if (prompt != null) {
            created.pause()
        }
        startTicker(item)
    }

    /** The prompt is a question, so playback waits for the answer instead of guessing. */
    private fun resolveResume(resume: Boolean) {
        _state.update { it.copy(resumePrompt = null) }
        val current = engine ?: return
        if (resume) {
            current.play()
        } else {
            current.seekTo(0L)
            _state.update { it.copy(positionMs = 0L) }
            current.play()
        }
    }

    /**
     * Photos and documents are rendered by the platform, so they only need a local file. A
     * playback engine is never created for them.
     */
    private suspend fun downloadFile(item: MediaItem, mediaKey: MediaKey, photo: Boolean) {
        _state.update {
            it.copy(loading = true, media = item, error = null, photoPath = null, documentPath = null)
        }
        mediaRepository.startDownload(mediaKey)
        val downloaded = withTimeoutOrNull(FILE_TIMEOUT_MS) {
            mediaRepository.observeDownload(mediaKey).first { it.state == DownloadState.DOWNLOADED }
        }
        val path = downloaded?.localPath
        if (path == null) {
            fail(AppError.Network("File download timed out", retryable = true))
            return
        }
        _state.update {
            it.copy(
                loading = false,
                photoPath = path.takeIf { photo },
                documentPath = path.takeUnless { photo },
                positionMs = 0,
                durationMs = 0,
                isPlaying = false,
                buffering = false
            )
        }
    }

    private fun startTicker(item: MediaItem) {
        ticker?.cancel()
        ticker = viewModelScope.launch {
            while (isActive) {
                val current = engine ?: break
                val duration = current.durationMs.takeIf { it > 0L } ?: item.durationMs ?: 0L
                _state.update { state ->
                    state.copy(
                        positionMs = current.positionMs,
                        durationMs = duration,
                        canSeek = current.isSeekable,
                        isPlaying = current.isPlaying,
                        buffering = current.buffering,
                        error = current.playbackError?.let {
                            AppError.Network(it, retryable = true)
                        } ?: state.error,
                        fallbackAvailable = current.playbackError != null || state.fallbackAvailable,
                        audioTracks = current.audioTracks,
                        textTracks = current.textTracks
                    )
                }
                if (current.isPlaying) {
                    save(force = false)
                }
                delay(TICK_MS)
            }
        }
    }

    private fun toggleFavorite() {
        val mediaKey = key ?: return
        if (_state.value.media?.canBeSaved != true) return
        val target = !_state.value.isFavorite
        viewModelScope.launch {
            favorites.setFavorite(mediaKey, target)
            if (key == mediaKey) _state.update { it.copy(isFavorite = target) }
        }
    }

    private fun downloadAndPlay() {
        if (fallbackRunning) {
            return
        }
        val mediaKey = key ?: return
        val item = _state.value.media ?: return
        fallbackRunning = true
        _state.update {
            it.copy(
                error = null,
                loading = true,
                buffering = true,
                fallbackAvailable = false
            )
        }
        viewModelScope.launch {
            mediaRepository.startDownload(mediaKey)
            val downloaded = withTimeoutOrNull(FALLBACK_TIMEOUT_MS) {
                mediaRepository.observeDownload(mediaKey).first { it.state == DownloadState.DOWNLOADED }
            }
            fallbackRunning = false
            if (downloaded == null) {
                fail(AppError.Network("Download timed out", retryable = true))
                return@launch
            }
            stop()
            start(item, mediaKey)
        }
    }

    /** Audio selection needs an id; text selection accepts null, which disables subtitles. */
    private fun selectTrack(kind: PlaybackTrackKind, id: String?) {
        val current = engine ?: return
        if (kind == PlaybackTrackKind.AUDIO) {
            id?.let(current::selectAudioTrack)
        } else {
            current.selectTextTrack(id)
        }
        _state.update {
            it.copy(
                audioTracks = current.audioTracks,
                textTracks = current.textTracks,
                tracksVisible = false
            )
        }
    }

    private fun cycle(action: PlayerAction) {
        when (action) {
            PlayerAction.CycleSpeed -> {
                val current = _state.value.speed
                val next = PLAYER_SPEED_STEPS[
                    (PLAYER_SPEED_STEPS.indexOf(current) + 1).mod(PLAYER_SPEED_STEPS.size)
                ]
                _state.update { it.copy(speed = next) }
                engine?.setSpeed(next)
            }
            PlayerAction.CycleScale -> _state.update {
                it.copy(scale = PlayerScale.entries[(it.scale.ordinal + 1) % PlayerScale.entries.size])
            }
            else -> Unit
        }
    }

    private fun togglePlay() {
        val current = engine ?: return
        if (current.isPlaying) {
            current.pause()
            viewModelScope.launch { save(force = true) }
        } else {
            current.play()
        }
    }

    private fun seekBy(deltaMs: Long) {
        val current = engine ?: return
        if (!current.isSeekable) return
        val duration = current.durationMs.takeIf { it > 0L } ?: _state.value.durationMs
        val upper = if (duration > 0L) duration else Long.MAX_VALUE
        val target = (current.positionMs + deltaMs).coerceIn(0L, upper)
        current.seekTo(target)
        _state.update { it.copy(positionMs = target) }
    }

    /** Commits the absolute position chosen on the timeline, clamped to the known duration. */
    private fun seekTo(positionMs: Long) {
        val current = engine ?: return
        if (!current.isSeekable) return
        val duration = current.durationMs.takeIf { it > 0L } ?: _state.value.durationMs
        val target = if (duration > 0L) {
            positionMs.coerceIn(0L, duration)
        } else {
            positionMs.coerceAtLeast(0L)
        }
        current.seekTo(target)
        _state.update { it.copy(positionMs = target) }
    }

    /** Direct speed selection; values outside the supported set are ignored. */
    private fun selectSpeed(speed: Float) {
        if (speed !in PLAYER_SPEED_STEPS) {
            return
        }
        _state.update { it.copy(speed = speed) }
        engine?.setSpeed(speed)
    }

    private suspend fun save(force: Boolean) {
        val current = engine ?: return
        val mediaKey = key ?: return
        val duration = current.durationMs.takeIf { it > 0L } ?: _state.value.media?.durationMs ?: 0L
        val position = current.positionMs
        if (position <= 0L || duration <= 0L) {
            return
        }
        val now = System.currentTimeMillis()
        if (!force && now - lastSavedAt < SAVE_INTERVAL_MS) {
            return
        }
        lastSavedAt = now
        val stored = if (PlaybackProgressRules.isCompleted(position, duration)) duration else position
        progressRepository.save(
            PlaybackProgress(
                accountId = mediaKey.accountId,
                chatId = mediaKey.chatId,
                messageId = mediaKey.messageId,
                positionMs = stored,
                durationMs = duration,
                updatedAtEpochMs = now
            )
        )
    }

    private fun fail(error: AppError) {
        stop()
        _state.update { it.copy(loading = false, error = error) }
    }

    private fun stop() {
        ticker?.cancel()
        ticker = null
        favoriteWatcher?.cancel()
        favoriteWatcher = null
        engine?.release()
        engine = null
    }

    private companion object {
        const val TICK_MS = 500L
        const val SAVE_INTERVAL_MS = 5_000L
        const val FALLBACK_TIMEOUT_MS = 10 * 60_000L
        const val FILE_TIMEOUT_MS = 2 * 60_000L
        const val GALLERY_SELECTION = "gallerySelection"
    }
}

/** Video and audio are playable; photos and documents are handed to the platform instead. */
internal fun MediaKind.isPlayable(): Boolean = this == MediaKind.VIDEO || this == MediaKind.AUDIO

/** The supported playback speeds, shared by cycling and the explicit speed panel. */
val PLAYER_SPEED_STEPS: List<Float> = listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f)
