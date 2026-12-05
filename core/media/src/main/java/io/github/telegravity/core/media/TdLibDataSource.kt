package io.github.telegravity.core.media

import android.net.Uri
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.BaseDataSource
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import io.github.telegravity.core.telegram.file.TdFileAvailability
import io.github.telegravity.core.telegram.file.TdFileAvailabilityProvider
import java.io.FileInputStream
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

/**
 * Media3 source that reads a TDLib file from disk and blocks until the downloaded prefix
 * covers the requested bytes. ExoPlayer calls [open] and [read] on its own loading thread, so
 * waiting here never blocks the UI thread. The local path is a sparse file: bytes past the
 * contiguous prefix are not downloaded yet even when the file length says otherwise.
 */
@androidx.annotation.OptIn(UnstableApi::class)
class TdLibDataSource @Inject constructor(
    private val files: TdFileAvailabilityProvider
) : BaseDataSource(true) {

    private val transferLock = Any()
    private var dataSpec: DataSpec? = null
    private var fileId: Int = 0
    private var position: Long = 0
    private var bytesRemaining: Long = 0
    private var stream: FileInputStream? = null
    private var availablePrefix: Long = 0
    private var downloadComplete: Boolean = false

    @Volatile
    private var waitJob: Job? = null

    @Volatile
    private var closed: Boolean = false

    override fun open(dataSpec: DataSpec): Long {
        synchronized(transferLock) {
            closed = false
            downloadComplete = false
            availablePrefix = 0
            transferInitializing(dataSpec)
        }
        fileId = fileIdOf(dataSpec.uri)
        position = dataSpec.position
        val requested = requestedBytes(dataSpec)
        val availability = await(position, requested)
        val path = when (availability) {
            is TdFileAvailability.Complete -> {
                downloadComplete = true
                availablePrefix = Long.MAX_VALUE
                availability.path
            }
            is TdFileAvailability.Prefix -> {
                availablePrefix = availability.availableBytes
                availability.path
            }
            TdFileAvailability.Unavailable -> throw IOException("TDLib file $fileId is not available")
        }
        return synchronized(transferLock) {
            if (closed) throw IOException("TDLib source for file $fileId was closed")
            val opened = FileInputStream(path)
            stream = opened
            opened.channel.position(position)
            bytesRemaining = dataSpec.length
            this.dataSpec = dataSpec
            transferStarted(dataSpec)
            bytesRemaining
        }
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        if (length == 0) {
            return 0
        }
        if (bytesRemaining == 0L) {
            return C.RESULT_END_OF_INPUT
        }
        val input = stream ?: return C.RESULT_END_OF_INPUT
        val wanted = if (bytesRemaining == C.LENGTH_UNSET.toLong()) {
            length.toLong()
        } else {
            minOf(length.toLong(), bytesRemaining)
        }.toInt()
        ensureAvailable(position, wanted.toLong())
        val allowed = allowedBytes(wanted)
        if (allowed == 0) {
            throw IOException("TDLib file $fileId bytes at $position are not downloaded")
        }
        val read = input.read(buffer, offset, allowed)
        if (read == -1) {
            return C.RESULT_END_OF_INPUT
        }
        position += read
        if (bytesRemaining != C.LENGTH_UNSET.toLong()) {
            bytesRemaining -= read
        }
        synchronized(transferLock) {
            if (stream === input) bytesTransferred(read)
        }
        return read
    }

    override fun getUri(): Uri? = dataSpec?.uri

    override fun close() {
        synchronized(transferLock) {
            closed = true
            // Cancel a waiting read without holding up the Media3 loading thread.
            waitJob?.cancel()
            val opened = dataSpec != null
            dataSpec = null
            val input = stream
            stream = null
            try {
                input?.close()
            } finally {
                if (opened) transferEnded()
            }
        }
    }

    private fun ensureAvailable(position: Long, length: Long) {
        if (downloadComplete) {
            return
        }
        if (length > 0 && position + length <= availablePrefix) {
            return
        }
        when (val availability = await(position, length)) {
            is TdFileAvailability.Complete -> {
                downloadComplete = true
                availablePrefix = Long.MAX_VALUE
            }
            is TdFileAvailability.Prefix -> availablePrefix = availability.availableBytes
            TdFileAvailability.Unavailable -> throw IOException("TDLib stopped serving file $fileId")
        }
    }

    private fun await(position: Long, length: Long): TdFileAvailability {
        if (closed) {
            throw IOException("TDLib source for file $fileId was closed")
        }
        var availability: TdFileAvailability? = null
        val requested = if (length > 0) length else PREFETCH_BYTES
        try {
            runBlocking {
                val job = launch {
                    availability = files.awaitAvailable(fileId, position, requested, READY_TIMEOUT_MS)
                }
                waitJob = job
                if (closed) {
                    job.cancel()
                }
                job.join()
            }
        } finally {
            waitJob = null
        }
        return availability ?: throw IOException("TDLib wait for file $fileId was cancelled")
    }

    private fun requestedBytes(dataSpec: DataSpec): Long = when {
        dataSpec.length == C.LENGTH_UNSET.toLong() -> PREFETCH_BYTES
        dataSpec.length < PREFETCH_BYTES -> dataSpec.length
        else -> PREFETCH_BYTES
    }

    /** Never reads past the verified downloaded prefix of the sparse local file. */
    private fun allowedBytes(wanted: Int): Int {
        if (downloadComplete) {
            return wanted
        }
        val remaining = (availablePrefix - position).coerceAtLeast(0L)
        return minOf(wanted.toLong(), remaining).toInt()
    }

    /** Streams are created lazily by ExoPlayer components, so a factory is the only entry. */
    @androidx.annotation.OptIn(UnstableApi::class)
    class Factory @Inject constructor(
        private val files: TdFileAvailabilityProvider
    ) : DataSource.Factory {
        override fun createDataSource(): DataSource = TdLibDataSource(files)
    }

    companion object {
        const val SCHEME = "tdlib"
        const val HOST = "file"
        private const val PREFETCH_BYTES = 512L * 1024L
        private const val READY_TIMEOUT_MS = 120_000L

        fun uri(fileId: Int): Uri = Uri.Builder()
            .scheme(SCHEME)
            .authority(HOST)
            .appendPath(fileId.toString())
            .build()

        fun fileIdOf(uri: Uri): Int {
            if (uri.scheme != SCHEME) {
                throw IOException("Unsupported scheme ${uri.scheme}")
            }
            return uri.lastPathSegment?.toIntOrNull()
                ?: throw IOException("Malformed TDLib file URI")
        }
    }
}
