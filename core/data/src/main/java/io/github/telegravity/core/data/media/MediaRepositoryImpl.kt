package io.github.telegravity.core.data.media

import io.github.telegravity.core.data.chat.MessageStore
import io.github.telegravity.core.domain.MediaRepository
import io.github.telegravity.core.domain.Outcome
import io.github.telegravity.core.model.AccountId
import io.github.telegravity.core.model.AppError
import io.github.telegravity.core.model.DownloadState
import io.github.telegravity.core.model.FileDownload
import io.github.telegravity.core.model.MediaItem
import io.github.telegravity.core.model.MediaKey
import io.github.telegravity.core.telegram.file.TdFileState
import io.github.telegravity.core.telegram.file.TdLibFileGateway
import io.github.telegravity.core.telegram.json.TdJson.long
import io.github.telegravity.core.telegram.mapper.TdMessageMapper
import io.github.telegravity.core.telegram.session.TelegramSession
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

@Singleton
class MediaRepositoryImpl @Inject constructor(
    private val session: TelegramSession,
    private val messages: MessageStore,
    private val files: TdLibFileGateway
) : MediaRepository {

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeDownload(key: MediaKey): Flow<FileDownload> = mediaFlow(key).flatMapLatest { media ->
        val fileId = media?.fileId
        if (fileId == null) {
            flowOf(
                FileDownload(
                    key = key,
                    state = DownloadState.NOT_DOWNLOADED,
                    downloadedBytes = 0,
                    totalBytes = media?.sizeBytes,
                    localPath = null
                )
            )
        } else {
            files.observe(fileId).map { state -> toDownload(key, media, state) }
        }
    }

    override suspend fun resolve(key: MediaKey): Outcome<MediaItem> {
        val media = resolveMedia(key)
        return if (media == null) {
            Outcome.Failure(AppError.NotFound("Message has no downloadable media"))
        } else {
            Outcome.Success(media)
        }
    }

    override suspend fun startDownload(key: MediaKey): Outcome<Unit> {
        val media = resolveMedia(key)
            ?: return Outcome.Failure(AppError.NotFound("Message has no downloadable media"))
        val fileId = media.fileId
            ?: return Outcome.Failure(AppError.Unsupported("Media has no file yet"))
        return files.ensureDownloading(fileId)
    }

    override suspend fun cancelDownload(key: MediaKey): Outcome<Unit> {
        val media = resolveMedia(key)
            ?: return Outcome.Failure(AppError.NotFound("Message has no downloadable media"))
        val fileId = media.fileId
            ?: return Outcome.Failure(AppError.Unsupported("Media has no file yet"))
        return session.cancelDownload(fileId)
    }

    override suspend fun localPath(key: MediaKey): String? {
        val media = resolveMedia(key) ?: return null
        val fileId = media.fileId ?: return null
        return files.refresh(fileId)?.localPath
    }

    private fun mediaFlow(key: MediaKey): Flow<MediaItem?> =
        combine(messages.observe(key.chatId), session.account) { rawMessages, account ->
            rawMessages.firstOrNull { it.long("id") == key.messageId.value }
                ?.let { TdMessageMapper.map(it, account?.id ?: AccountId.Unknown) }
                ?.media
                ?.firstOrNull()
        }

    private suspend fun resolveMedia(key: MediaKey): MediaItem? {
        val raw = messages.findMessage(key.chatId, key.messageId) ?: return null
        val account = session.account.value?.id ?: AccountId.Unknown
        return TdMessageMapper.map(raw, account)?.media?.firstOrNull()
    }

    private fun toDownload(key: MediaKey, media: MediaItem, state: TdFileState?): FileDownload {
        val downloaded = state?.downloadedSize ?: 0
        val total = state?.expectedSize?.takeIf { it > 0 } ?: media.sizeBytes
        val downloadState = when {
            state == null -> media.downloadState
            state.isDownloadingCompleted -> DownloadState.DOWNLOADED
            state.isDownloadingActive -> DownloadState.DOWNLOADING
            downloaded > 0 -> DownloadState.DOWNLOADING
            else -> DownloadState.NOT_DOWNLOADED
        }
        return FileDownload(
            key = key,
            state = downloadState,
            downloadedBytes = downloaded,
            totalBytes = total,
            localPath = state?.localPath
        )
    }
}
