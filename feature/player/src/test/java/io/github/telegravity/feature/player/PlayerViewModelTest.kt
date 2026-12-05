package io.github.telegravity.feature.player

import androidx.lifecycle.SavedStateHandle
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
import io.github.telegravity.core.model.AccountId
import io.github.telegravity.core.model.AccountInfo
import io.github.telegravity.core.model.AppError
import io.github.telegravity.core.model.AppLanguage
import io.github.telegravity.core.model.AppSettings
import io.github.telegravity.core.model.AppearanceChange
import io.github.telegravity.core.model.ChatId
import io.github.telegravity.core.model.DownloadState
import io.github.telegravity.core.model.FileDownload
import io.github.telegravity.core.model.MediaItem
import io.github.telegravity.core.model.MediaKey
import io.github.telegravity.core.model.MediaKind
import io.github.telegravity.core.model.MessageId
import io.github.telegravity.core.model.MessageSummary
import io.github.telegravity.core.model.PlaybackProgress
import io.github.telegravity.core.navigation.PlayerRoute
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestWatcher
import org.junit.runner.Description

@OptIn(ExperimentalCoroutinesApi::class)
class PlayerViewModelTest {

    @get:Rule
    val dispatcherRule = MainDispatcherRule()

    private val mediaRepository = FakeMediaRepository()
    private val progressRepository = FakeProgressRepository()
    private val accounts = FakeAccountRepository()
    private val settings = FakeSettingsRepository()
    private val favorites = FakeFavoritesRepository()
    private val engines = FakeEngineFactory()
    private val messages = GalleryMessages()

    @Test
    fun missingRouteFailsWithoutCreatingAnEngine() = runTest {
        val viewModel = PlayerViewModel(
            SavedStateHandle(),
            mediaRepository,
            progressRepository,
            accounts,
            settings,
            favorites,
            engines,
            messages
        )

        val state = viewModel.state.value
        assertFalse(state.loading)
        assertTrue(state.error is AppError.InvalidInput)
        assertEquals(0, engines.created)
    }

    @Test
    fun missingAccountReportsConfigurationError() = runTest {
        accounts.accountFlow.value = null
        playerViewModel().also { runCurrent() }

        assertTrue(state().error is AppError.Configuration)
        assertEquals(0, engines.created)
    }

    @Test
    fun resolveFailureIsReportedAndNoEngineIsCreated() = runTest {
        mediaRepository.resolveFailure = Outcome.Failure(AppError.NotFound("gone"))
        playerViewModel().also { runCurrent() }

        assertTrue(state().error is AppError.NotFound)
        assertEquals(0, engines.created)
    }

    @Test
    fun unsupportedMediaIsRejectedBeforePlayback() = runTest {
        mediaRepository.item = media(kind = MediaKind.UNKNOWN)
        playerViewModel().also { runCurrent() }

        assertTrue(state().error is AppError.Unsupported)
        assertEquals(0, engines.created)
    }

    @Test
    fun preparesTdlibUriAndResumesSavedPosition() = runTest {
        progressRepository.stored = progress(positionMs = 42_000, durationMs = 100_000)
        playerViewModel().also { runCurrent() }

        val engine = engines.last
        assertEquals(77, engine.preparedFileId)
        assertEquals(42_000L, engine.preparedResumeMs)
        assertEquals(42_000L, state().positionMs)
        assertEquals(MediaKind.VIDEO, state().media?.kind)
        releasePlayback()
    }

    @Test
    fun leavingDuringTheFirstPlaybackIntervalPersistsTheLatestPosition() = runTest {
        playerViewModel().also { runCurrent() }
        engines.last.position = 2_500

        releasePlayback()

        assertEquals(2_500L, progressRepository.stored?.positionMs)
    }

    @Test
    fun endingBeforeTheFirstProgressTickRecordsCompletionWhenDurationIsUnknown() = runTest {
        mediaRepository.item = media(kind = MediaKind.VIDEO).copy(durationMs = null)
        playerViewModel().also { runCurrent() }
        engines.last.duration = 0L
        engines.last.finished = true

        advanceTimeBy(500)
        runCurrent()

        assertTrue(state().watched)
        assertEquals(true, progressRepository.stored?.completed)
        assertEquals(0L, progressRepository.stored?.durationMs)
        releasePlayback()
    }

    @Test
    fun markingWatchedWorksBeforePlaybackAndReopeningStartsFromTheBeginning() = runTest {
        playerViewModel().also { runCurrent() }
        viewModelOnAction(PlayerAction.MarkWatched)

        assertEquals(true, progressRepository.stored?.completed)
        assertTrue(state().watched)
        releasePlayback()
        playerViewModel().also { runCurrent() }
        assertNull(state().resumePrompt)
        assertEquals(0L, engines.last.preparedResumeMs)
        assertTrue(state().watched)
        releasePlayback()
    }

    @Test
    fun resumeDisabledStartsFromTheBeginning() = runTest {
        settings.settingsFlow.value = AppSettings(resumePlayback = false)
        progressRepository.stored = progress(positionMs = 42_000, durationMs = 100_000)
        playerViewModel().also { runCurrent() }

        assertEquals(0L, engines.last.preparedResumeMs)
        assertNull(state().resumePrompt)
        assertFalse(engines.last.paused)
        releasePlayback()
    }

    @Test
    fun aSavedPositionOffersTheResumePromptAndWaits() = runTest {
        progressRepository.stored = progress(positionMs = 42_000, durationMs = 100_000)
        playerViewModel().also { runCurrent() }

        assertEquals(ResumePrompt(42_000), state().resumePrompt)
        assertEquals(42_000L, engines.last.preparedResumeMs)
        assertTrue(engines.last.paused)
        releasePlayback()
    }

    @Test
    fun resumeSavedDismissesThePromptAndPlaysTheSavedPosition() = runTest {
        progressRepository.stored = progress(positionMs = 42_000, durationMs = 100_000)
        playerViewModel().also { runCurrent() }
        val engine = engines.last

        viewModelOnAction(PlayerAction.ResumeSaved)

        assertNull(state().resumePrompt)
        assertFalse(engine.paused)
        assertEquals(42_000L, engine.position)
        releasePlayback()
    }

    @Test
    fun startOverDismissesThePromptAndRewindsToTheBeginning() = runTest {
        progressRepository.stored = progress(positionMs = 42_000, durationMs = 100_000)
        playerViewModel().also { runCurrent() }
        val engine = engines.last

        viewModelOnAction(PlayerAction.StartOver)

        assertNull(state().resumePrompt)
        assertFalse(engine.paused)
        assertEquals(0L, engine.position)
        assertEquals(0L, state().positionMs)
        releasePlayback()
    }

    @Test
    fun aRetryAfterAFailureDoesNotAskAgain() = runTest {
        progressRepository.stored = progress(positionMs = 42_000, durationMs = 100_000)
        mediaRepository.resolveFailure = Outcome.Failure(AppError.Network("offline"))
        val viewModel = playerViewModel()
        runCurrent()

        mediaRepository.resolveFailure = null
        viewModel.onAction(PlayerAction.Retry)
        runCurrent()

        assertNull(state().resumePrompt)
        assertFalse(engines.last.paused)
        releasePlayback()
    }

    @Test
    fun pausingSavesCurrentProgressImmediately() = runTest {
        playerViewModel().also { runCurrent() }
        val engine = engines.last
        engine.position = 50_000
        engine.duration = 100_000

        viewModelOnAction(PlayerAction.TogglePlay)
        runCurrent()

        assertTrue(engine.paused)
        assertEquals(50_000L, progressRepository.stored?.positionMs)
        assertEquals(100_000L, progressRepository.stored?.durationMs)
        releasePlayback()
    }

    @Test
    fun seekingClampsWithinTheDuration() = runTest {
        playerViewModel().also { runCurrent() }
        val engine = engines.last
        engine.position = 95_000
        engine.duration = 100_000

        viewModelOnAction(PlayerAction.SeekBy(10_000))
        assertEquals(100_000L, engine.position)

        viewModelOnAction(PlayerAction.SeekBy(-5_000_000))
        assertEquals(0L, engine.position)
        releasePlayback()
    }

    @Test
    fun favoriteToggleIsPersisted() = runTest {
        playerViewModel().also { runCurrent() }

        viewModelOnAction(PlayerAction.ToggleFavorite)
        runCurrent()

        assertEquals(true, favorites.lastFavorite)
        assertTrue(state().isFavorite)
        releasePlayback()
    }

    @Test
    fun downloadFallbackPreparesAgainAfterPlaybackError() = runTest {
        playerViewModel().also { runCurrent() }
        engines.last.playbackErrorValue = "ERROR_CODE_IO_NETWORK_CONNECTION_FAILED"

        advanceTimeBy(500)
        runCurrent()
        assertTrue(state().fallbackAvailable)
        assertTrue(state().error is AppError.Network)

        viewModelOnAction(PlayerAction.DownloadAndPlay)
        runCurrent()

        assertEquals(2, engines.created)
        assertEquals(77, engines.last.preparedFileId)
        releasePlayback()
    }

    @Test
    fun tracksAppearFromTheEngineAndSelectionIsForwarded() = runTest {
        playerViewModel().also { runCurrent() }
        val engine = engines.last
        engine.audioTrackList = listOf(
            track(id = "0:0", kind = PlaybackTrackKind.AUDIO, language = "en", selected = true),
            track(id = "0:1", kind = PlaybackTrackKind.AUDIO, language = "ru")
        )
        engine.textTrackList = listOf(
            track(id = "1:0", kind = PlaybackTrackKind.TEXT, language = "en")
        )

        advanceTimeBy(500)
        runCurrent()
        assertTrue(state().hasTracks)
        assertEquals(2, state().audioTracks.size)

        viewModelOnAction(PlayerAction.SelectAudioTrack("0:1"))
        assertEquals("0:1", engine.selectedAudioTrackId)
        assertFalse(state().tracksVisible)

        viewModelOnAction(PlayerAction.SelectTextTrack(null))
        assertNull(engine.selectedTextTrackId)
        releasePlayback()
    }

    @Test
    fun speedCyclesThroughTheStepsAndReachesTheEngine() = runTest {
        playerViewModel().also { runCurrent() }
        val engine = engines.last
        assertEquals(1f, state().speed)
        assertEquals(1f, engine.speedValue)

        viewModelOnAction(PlayerAction.CycleSpeed)
        assertEquals(1.25f, state().speed)
        assertEquals(1.25f, engine.speedValue)

        repeat(4) { viewModelOnAction(PlayerAction.CycleSpeed) }
        assertEquals(0.75f, state().speed)
        assertEquals(0.75f, engine.speedValue)
        releasePlayback()
    }

    @Test
    fun scaleCyclesThroughTheModesAndWraps() = runTest {
        playerViewModel().also { runCurrent() }
        assertEquals(PlayerScale.FIT, state().scale)

        viewModelOnAction(PlayerAction.CycleScale)
        assertEquals(PlayerScale.FILL, state().scale)

        viewModelOnAction(PlayerAction.CycleScale)
        assertEquals(PlayerScale.ZOOM, state().scale)

        viewModelOnAction(PlayerAction.CycleScale)
        assertEquals(PlayerScale.FIT, state().scale)
        releasePlayback()
    }

    @Test
    fun seekToCommitsAnAbsolutePositionClampedToTheDuration() = runTest {
        playerViewModel().also { runCurrent() }
        val engine = engines.last

        viewModelOnAction(PlayerAction.SeekTo(35_000))
        assertEquals(35_000L, engine.position)
        assertEquals(35_000L, state().positionMs)

        // The timeline can only ask for something inside the media.
        viewModelOnAction(PlayerAction.SeekTo(999_000))
        assertEquals(100_000L, engine.position)
        assertEquals(100_000L, state().positionMs)
        releasePlayback()
    }

    @Test
    fun aKnownDurationDoesNotPermitSeekingWhenTheEngineCannotSeek() = runTest {
        playerViewModel().also { runCurrent() }
        engines.last.canSeek = false

        viewModelOnAction(PlayerAction.SeekTo(35_000))
        viewModelOnAction(PlayerAction.SeekBy(10_000))

        assertEquals(0L, engines.last.position)
        assertEquals(0L, state().positionMs)
        releasePlayback()
    }

    @Test
    fun selectingASpeedAppliesItDirectlyAndIgnoresUnsupportedValues() = runTest {
        playerViewModel().also { runCurrent() }
        val engine = engines.last

        viewModelOnAction(PlayerAction.SelectSpeed(0.75f))
        assertEquals(0.75f, state().speed)
        assertEquals(0.75f, engine.speedValue)

        viewModelOnAction(PlayerAction.SelectSpeed(3f))
        assertEquals(0.75f, state().speed)
        assertEquals(0.75f, engine.speedValue)
        releasePlayback()
    }

    @Test
    fun selectingAScaleAppliesItDirectly() = runTest {
        playerViewModel().also { runCurrent() }

        viewModelOnAction(PlayerAction.SelectScale(PlayerScale.ZOOM))
        assertEquals(PlayerScale.ZOOM, state().scale)

        viewModelOnAction(PlayerAction.SelectScale(PlayerScale.FIT))
        assertEquals(PlayerScale.FIT, state().scale)
        releasePlayback()
    }

    @Test
    fun theSpeedChoicesAreTheExistingSupportedSteps() = runTest {
        playerViewModel().also { runCurrent() }

        assertEquals(listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f), state().speedOptions)
        releasePlayback()
    }

    @Test
    fun photoWithoutAFileIsRejected() = runTest {
        mediaRepository.item = media(kind = MediaKind.PHOTO).copy(fileId = null)
        playerViewModel().also { runCurrent() }

        assertTrue(state().error is AppError.Unsupported)
        assertFalse(mediaRepository.downloadStarted)
        assertEquals(0, engines.created)
    }

    @Test
    fun photoDownloadsAndIsShownWithoutCreatingAPlaybackEngine() = runTest {
        mediaRepository.item = mediaRepository.item.copy(
            kind = MediaKind.PHOTO,
            fileName = "photo.jpg",
            mimeType = "image/jpeg",
            fileId = 88,
            durationMs = null
        )
        mediaRepository.downloadPath = "/data/user/0/photos/photo.jpg"

        playerViewModel().also { runCurrent() }

        assertTrue(mediaRepository.downloadStarted)
        assertEquals(0, engines.created)
        assertFalse(state().loading)
        assertEquals("/data/user/0/photos/photo.jpg", state().photoPath)
        releasePlayback()
    }

    @Test
    fun documentDownloadsAndIsShownWithoutCreatingAPlaybackEngine() = runTest {
        mediaRepository.item = mediaRepository.item.copy(
            kind = MediaKind.DOCUMENT,
            fileName = "report.pdf",
            mimeType = "application/pdf",
            fileId = 77,
            durationMs = null
        )
        mediaRepository.downloadPath = "/data/user/0/tdlib/files/report.pdf"

        playerViewModel().also { runCurrent() }

        assertTrue(mediaRepository.downloadStarted)
        assertEquals(0, engines.created)
        assertFalse(state().loading)
        assertEquals("/data/user/0/tdlib/files/report.pdf", state().documentPath)
        assertEquals(null, state().photoPath)
        releasePlayback()
    }

    @Test
    fun retryResolvesAgainAfterFailure() = runTest {
        mediaRepository.resolveFailure = Outcome.Failure(AppError.Network("offline"))
        val viewModel = playerViewModel()
        runCurrent()
        assertTrue(state().error is AppError.Network)

        mediaRepository.resolveFailure = null
        viewModel.onAction(PlayerAction.Retry)
        runCurrent()

        assertNull(state().error)
        assertEquals(1, engines.created)
        releasePlayback()
    }

    @Test
    fun galleryCanLeaveAnIncompleteDownloadForAnEarlierPhoto() = runTest {
        val first = media(MediaKind.PHOTO)
        val second = first.copy(key = first.key.copy(messageId = MessageId(21)))
        messages.media.value = listOf(first, second)
        mediaRepository.item = first
        mediaRepository.downloadPath = "first.jpg"
        val gallery = playerViewModel(gallery = true)
        runCurrent()
        assertEquals(1, gallery.photoPosition.value?.number)
        assertEquals("first.jpg", gallery.state.value.photoPath)

        mediaRepository.downloadState.value = DownloadState.DOWNLOADING
        gallery.onAction(PlayerAction.BrowsePhoto(forward = true))
        runCurrent()
        assertEquals(2, gallery.photoPosition.value?.number)
        assertTrue(gallery.state.value.loading)
        assertNull(gallery.state.value.photoPath)

        mediaRepository.downloadState.value = DownloadState.DOWNLOADED
        gallery.onAction(PlayerAction.BrowsePhoto(forward = false))
        runCurrent()
        assertEquals(1, gallery.photoPosition.value?.number)
        assertEquals("first.jpg", gallery.state.value.photoPath)
        assertEquals(0, engines.created)
    }

    private fun playerViewModel(gallery: Boolean = false): PlayerViewModel = PlayerViewModel(
        SavedStateHandle(
            mapOf(
                PlayerRoute.CHAT_ID_ARG to 10L,
                PlayerRoute.MESSAGE_ID_ARG to 20L,
                PlayerRoute.GALLERY_ARG to gallery
            )
        ),
        mediaRepository,
        progressRepository,
        accounts,
        settings,
        favorites,
        engines,
        messages
    ).also { viewModel = it }

    private var viewModel: PlayerViewModel? = null

    private fun state(): PlayerUiState = viewModel!!.state.value

    private fun viewModelOnAction(action: PlayerAction) {
        viewModel!!.onAction(action)
    }

    private fun kotlinx.coroutines.test.TestScope.releasePlayback() {
        viewModel!!.releasePlayback()
        runCurrent()
    }

    private fun media(kind: MediaKind = MediaKind.VIDEO): MediaItem = MediaItem(
        key = MediaKey(AccountId(1), ChatId(10), MessageId(20)),
        kind = kind,
        fileName = "clip.mp4",
        fileId = 77,
        mimeType = "video/mp4",
        sizeBytes = 1_000,
        durationMs = 100_000
    )

    private fun progress(positionMs: Long, durationMs: Long) = PlaybackProgress(
        accountId = AccountId(1),
        chatId = ChatId(10),
        messageId = MessageId(20),
        positionMs = positionMs,
        durationMs = durationMs,
        updatedAtEpochMs = 0
    )
}

private class GalleryMessages : MessageRepository {
    val media = MutableStateFlow<List<MediaItem>>(emptyList())

    override fun observeMessages(chatId: ChatId): Flow<List<MessageSummary>> = flowOf(emptyList())
    override fun observeMedia(chatId: ChatId): Flow<List<MediaItem>> = media
    override suspend fun refresh(chatId: ChatId): Outcome<Unit> = error("Unused")
    override suspend fun loadOlder(chatId: ChatId): Outcome<Boolean> = error("Unused")
    override suspend fun markRead(chatId: ChatId, messageIds: List<MessageId>): Outcome<Unit> = error("Unused")
    override suspend fun search(chatId: ChatId, query: String, mediaOnly: Boolean): Outcome<List<MessageSummary>> =
        error("Unused")
}

@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherRule(
    private val dispatcher: TestDispatcher = StandardTestDispatcher()
) : TestWatcher() {
    override fun starting(description: Description) {
        Dispatchers.setMain(dispatcher)
    }

    override fun finished(description: Description) {
        Dispatchers.resetMain()
    }
}

private class FakeMediaRepository : MediaRepository {
    var item: MediaItem = MediaItem(
        key = MediaKey(AccountId(1), ChatId(10), MessageId(20)),
        kind = MediaKind.VIDEO,
        fileName = "clip.mp4",
        fileId = 77,
        mimeType = "video/mp4",
        durationMs = 100_000
    )
    var resolveFailure: Outcome.Failure? = null

    val downloadState = MutableStateFlow(DownloadState.DOWNLOADED)
    var downloadPath: String? = null
    var downloadStarted = false

    override fun observeDownload(key: MediaKey): Flow<FileDownload> = downloadState.map {
        FileDownload(key, it, 0, null, downloadPath)
    }

    override suspend fun resolve(key: MediaKey): Outcome<MediaItem> =
        resolveFailure ?: Outcome.Success(item.copy(key = key))
    override suspend fun startDownload(key: MediaKey): Outcome<Unit> {
        downloadStarted = true
        return Outcome.Success(Unit)
    }
    override suspend fun cancelDownload(key: MediaKey): Outcome<Unit> = Outcome.Success(Unit)
    override suspend fun localPath(key: MediaKey): String? = null
}

private class FakeProgressRepository : PlaybackProgressRepository {
    var stored: PlaybackProgress? = null

    override fun observe(key: MediaKey): Flow<PlaybackProgress?> = flowOf(stored)
    override fun observeForChat(chatId: ChatId): Flow<List<PlaybackProgress>> =
        flowOf(listOfNotNull(stored?.takeIf { it.chatId == chatId }))
    override fun observeRecent(limit: Int): Flow<List<PlaybackProgress>> = flowOf(emptyList())
    override suspend fun save(progress: PlaybackProgress) {
        stored = progress
    }

    override suspend fun clear(accountId: AccountId) {
        stored = null
    }
}

private class FakeAccountRepository : AccountRepository {
    val accountFlow = MutableStateFlow<AccountInfo?>(
        AccountInfo(id = AccountId(1), displayName = "Tester")
    )

    override val account: Flow<AccountInfo?> = accountFlow
    override suspend fun refresh(): Outcome<Unit> = Outcome.Success(Unit)
    override suspend fun removeLocalData(): Outcome<Unit> = Outcome.Success(Unit)

    override val slots: Flow<List<String>> = MutableStateFlow(listOf("account-1"))
    override val activeSlot: Flow<String> = MutableStateFlow("account-1")

    override suspend fun addSlot(): Outcome<String> = Outcome.Success("account-1")
    override suspend fun switchTo(slotId: String): Outcome<Unit> = Outcome.Success(Unit)
    override suspend fun removeSlot(slotId: String): Outcome<Unit> = Outcome.Success(Unit)
}

private class FakeSettingsRepository : SettingsRepository {
    val settingsFlow = MutableStateFlow(AppSettings())

    override val settings: Flow<AppSettings> = settingsFlow
    override suspend fun setLanguage(language: AppLanguage) = Unit
    override suspend fun updateAppearance(change: AppearanceChange): Outcome<Unit> = Outcome.Success(Unit)
    override suspend fun setCacheLimitMiB(limitMiB: Int) = Unit
    override suspend fun setSelectedAccount(id: AccountId?) = Unit
    override suspend fun setResumePlayback(enabled: Boolean) = Unit
}

private class FakeFavoritesRepository : FavoritesRepository {
    val favoriteFlow = MutableStateFlow(false)
    var lastFavorite: Boolean? = null

    override fun observe(accountId: AccountId): Flow<Set<MediaKey>> = flowOf(emptySet())
    override fun isFavorite(key: MediaKey): Flow<Boolean> = favoriteFlow
    override suspend fun setFavorite(key: MediaKey, favorite: Boolean) {
        lastFavorite = favorite
        favoriteFlow.value = favorite
    }

    override suspend fun clear(accountId: AccountId) = Unit
}

private class FakeEngineFactory : PlaybackEngineFactory {
    var created = 0
    var last = FakeEngine()

    override fun create(): PlaybackEngine {
        created++
        last = FakeEngine()
        return last
    }
}

private fun track(id: String, kind: PlaybackTrackKind, language: String, selected: Boolean = false) =
    PlaybackTrack(id = id, kind = kind, language = language, selected = selected)

private class FakeEngine : PlaybackEngine {
    var preparedFileId: Int? = null
    var preparedResumeMs: Long = 0
    var paused = false
    var finished = false
    var position: Long = 0
    var duration: Long = 0
    var canSeek = true
    var playbackErrorValue: String? = null
    var audioTrackList: List<PlaybackTrack> = emptyList()
    var textTrackList: List<PlaybackTrack> = emptyList()
    var selectedAudioTrackId: String? = null
    var selectedTextTrackId: String? = null
    var speedValue: Float = 1f

    override val platformPlayer: Any? = null
    override val isPlaying: Boolean get() = !finished
    override val ended: Boolean get() = finished
    override val positionMs: Long get() = position
    override val durationMs: Long get() = duration
    override val isSeekable: Boolean get() = canSeek
    override val buffering: Boolean = false
    override val playbackError: String? get() = playbackErrorValue
    override val audioTracks: List<PlaybackTrack> get() = audioTrackList
    override val textTracks: List<PlaybackTrack> get() = textTrackList

    override fun prepare(fileId: Int, resumePositionMs: Long) {
        preparedFileId = fileId
        preparedResumeMs = resumePositionMs
        position = resumePositionMs
        duration = 100_000
    }

    override fun play() {
        paused = false
    }

    override fun pause() {
        paused = true
    }

    override fun seekTo(positionMs: Long) {
        position = positionMs
    }

    override fun selectAudioTrack(id: String) {
        selectedAudioTrackId = id
        audioTrackList = audioTrackList.map { it.copy(selected = it.id == id) }
    }

    override fun selectTextTrack(id: String?) {
        selectedTextTrackId = id
        textTrackList = textTrackList.map { it.copy(selected = it.id == id) }
    }

    override fun setSpeed(speed: Float) {
        speedValue = speed
    }

    override fun release() = Unit
}
