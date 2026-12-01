package io.github.telegravity.core.telegram.file

import io.github.telegravity.core.domain.Outcome
import io.github.telegravity.core.model.AccountId
import io.github.telegravity.core.telegram.json.TdJson
import io.github.telegravity.core.telegram.session.TelegramSession
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.put

/**
 * Waits for TDLib file downloads without polling. A waiter is woken by `updateFile` and
 * returns as soon as the contiguous downloaded prefix covers the requested range, or when
 * the whole file is complete. It never treats the sparse file length as available data.
 */
@Singleton
class TdLibFileGateway @Inject constructor(
    private val session: TelegramSession
) : TdFileAvailabilityProvider {
    fun observe(fileId: Int): Flow<TdFileState?> = session.fileStates.map { it[fileId] }

    suspend fun refresh(fileId: Int): TdFileState? = when (val result = session.getFile(fileId)) {
        is Outcome.Success -> result.value
        is Outcome.Failure -> null
    }

    suspend fun ensureDownloading(fileId: Int): Outcome<Unit> = session.downloadFile(fileId)

    suspend fun previewPath(fileId: Int, accountId: AccountId): String? {
        if (session.account.value?.id != accountId) return null
        val file = refresh(fileId) ?: return null
        if (!file.fitsPreviewBudget() || session.account.value?.id != accountId) return null
        return file.localPath ?: when {
            file.isDownloadingActive -> awaitPreview(fileId, accountId)
            file.canBeDownloaded -> downloadPreview(fileId, accountId)
            else -> null
        }
    }

    private suspend fun awaitPreview(fileId: Int, accountId: AccountId): String? {
        val file = withTimeoutOrNull(PREVIEW_TIMEOUT_MS) {
            observe(fileId).filterNotNull().first { !it.isDownloadingActive || it.isDownloadingCompleted }
        }
        return file?.takeIf { it.fitsPreviewBudget() && session.account.value?.id == accountId }?.localPath
    }

    private suspend fun downloadPreview(fileId: Int, accountId: AccountId): String? {
        val result = session.request(
            request = TdJson.request("downloadFile") {
                put("file_id", fileId)
                put("priority", 1)
                put("offset", 0)
                put("limit", PREVIEW_MAX_BYTES)
                put("synchronous", true)
            },
            timeoutMs = PREVIEW_TIMEOUT_MS
        )
        return (result as? Outcome.Success)?.value?.let(TdFileState::from)
            ?.takeIf { it.fitsPreviewBudget() && session.account.value?.id == accountId }
            ?.localPath
    }

    private fun TdFileState.fitsPreviewBudget(): Boolean =
        maxOf(size, expectedSize, downloadedSize) <= PREVIEW_MAX_BYTES

    override suspend fun awaitAvailable(
        fileId: Int,
        position: Long,
        requestedLength: Long,
        timeoutMs: Long
    ): TdFileAvailability {
        val initial = refresh(fileId)
        if (initial == null) {
            return TdFileAvailability.Unavailable
        }
        if (initial.isDownloadingCompleted) {
            return initial.localPath?.let(TdFileAvailability::Complete) ?: TdFileAvailability.Unavailable
        }
        ensureDownloading(fileId)
        val state = withTimeoutOrNull(timeoutMs) {
            session.fileStates
                .map { it[fileId] }
                .filterNotNull()
                .first { candidate -> isReady(candidate, position, requestedLength) }
        } ?: return TdFileAvailability.Unavailable
        return state.localPath?.let(TdFileAvailability::Complete)
            ?: state.path?.let { TdFileAvailability.Prefix(it, state.downloadedPrefixSize) }
            ?: TdFileAvailability.Unavailable
    }

    private fun isReady(state: TdFileState, position: Long, requestedLength: Long): Boolean {
        if (state.isDownloadingCompleted) {
            return true
        }
        if (requestedLength <= 0) {
            return false
        }
        return state.downloadedPrefixSize >= position + requestedLength
    }

    private companion object {
        const val PREVIEW_MAX_BYTES = 512 * 1024L
        const val PREVIEW_TIMEOUT_MS = 5_000L
    }
}
