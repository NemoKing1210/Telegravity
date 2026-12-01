package io.github.telegravity.app.demo

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.media.MediaMetadataRetriever
import io.github.telegravity.app.R
import io.github.telegravity.core.telegram.file.TdFileState
import java.io.BufferedOutputStream
import java.io.DataOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlin.math.sin

/**
 * Generates the demo media files on first use. Everything lives under
 * `filesDir/tdlib/files/demo`, which the player's FileProvider already exposes, so a demo
 * document can be shared without touching the player manifest.
 */
internal class DemoMediaFiles(private val context: Context) : DemoMediaSource {

    private val root: File = File(context.filesDir, "tdlib/files/demo")

    @Synchronized
    override fun fileFor(kind: DemoMediaKind, fileId: Int): TdFileState? {
        if (!matchesKind(kind, fileId)) {
            return null
        }
        val file = File(root, fileName(kind, fileId))
        ensure(file) { write(kind, file, fileId) }
        return stateOf(fileId, file)
    }

    private fun matchesKind(kind: DemoMediaKind, fileId: Int): Boolean = when (kind) {
        DemoMediaKind.PHOTO -> fileId == DemoContent.PHOTO_FILE_ID || fileId == DemoContent.PHOTO_ALT_FILE_ID
        DemoMediaKind.PHOTO_PREVIEW ->
            fileId == DemoContent.PHOTO_PREVIEW_FILE_ID || fileId == DemoContent.PHOTO_ALT_PREVIEW_FILE_ID
        DemoMediaKind.VIDEO -> fileId == DemoContent.VIDEO_FILE_ID
        DemoMediaKind.VIDEO_PREVIEW -> fileId == DemoContent.VIDEO_PREVIEW_FILE_ID
        DemoMediaKind.AUDIO -> fileId == DemoContent.AUDIO_FILE_ID
        DemoMediaKind.DOCUMENT -> fileId == DemoContent.DOCUMENT_FILE_ID
    }

    private fun fileName(kind: DemoMediaKind, fileId: Int): String = when (kind) {
        DemoMediaKind.PHOTO -> "photo_$fileId.png"
        DemoMediaKind.PHOTO_PREVIEW -> "photo_preview_$fileId.png"
        DemoMediaKind.VIDEO -> "video_$fileId.mp4"
        DemoMediaKind.VIDEO_PREVIEW -> "video_preview_$fileId.jpg"
        DemoMediaKind.AUDIO -> "audio_$fileId.wav"
        DemoMediaKind.DOCUMENT -> "document_$fileId.txt"
    }

    private fun write(kind: DemoMediaKind, file: File, fileId: Int) {
        val alternate = fileId == DemoContent.PHOTO_ALT_FILE_ID || fileId == DemoContent.PHOTO_ALT_PREVIEW_FILE_ID
        when (kind) {
            DemoMediaKind.PHOTO -> writePhoto(file, PHOTO_WIDTH, PHOTO_HEIGHT, alternate)
            DemoMediaKind.PHOTO_PREVIEW -> writePhoto(file, 480, 270, alternate)
            DemoMediaKind.VIDEO -> copyVideo(file)
            DemoMediaKind.VIDEO_PREVIEW -> writeVideoPreview(file)
            DemoMediaKind.AUDIO -> writeAudio(file)
            DemoMediaKind.DOCUMENT -> writeDocument(file)
        }
    }

    private fun ensure(file: File, writer: () -> Unit) {
        if (file.isFile && file.length() > 0L) {
            return
        }
        file.parentFile?.mkdirs()
        writer()
    }

    private fun writePhoto(file: File, width: Int, height: Int, alternate: Boolean) {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        try {
            val paint = Paint().apply {
                shader = LinearGradient(
                    0f,
                    0f,
                    width.toFloat(),
                    height.toFloat(),
                    if (alternate) 0xFF173B39.toInt() else photoGradientStart,
                    if (alternate) 0xFF58A886.toInt() else photoGradientEnd,
                    Shader.TileMode.CLAMP
                )
            }
            Canvas(bitmap).drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
            FileOutputStream(file).use { output ->
                check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)) {
                    "Could not encode the demo photo"
                }
            }
        } finally {
            bitmap.recycle()
        }
    }

    private fun copyVideo(file: File) {
        context.assets.open(VIDEO_ASSET).use { input ->
            file.outputStream().use { output -> input.copyTo(output) }
        }
    }

    private fun writeVideoPreview(file: File) {
        val source = File(root, fileName(DemoMediaKind.VIDEO, DemoContent.VIDEO_FILE_ID))
        ensure(source) { copyVideo(source) }
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(source.path)
            val bitmap = retriever.getFrameAtTime(1_000_000L) ?: return
            try {
                file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 85, it) }
            } finally {
                bitmap.recycle()
            }
        } finally {
            retriever.release()
        }
    }

    private fun writeAudio(file: File) {
        val sampleCount = SAMPLE_RATE * SECONDS
        val dataSize = sampleCount * BYTES_PER_SAMPLE
        DataOutputStream(BufferedOutputStream(FileOutputStream(file))).use { output ->
            output.writeBytes("RIFF")
            output.writeIntLe(36 + dataSize)
            output.writeBytes("WAVE")
            output.writeBytes("fmt ")
            output.writeIntLe(16)
            output.writeShortLe(PCM_FORMAT)
            output.writeShortLe(CHANNELS)
            output.writeIntLe(SAMPLE_RATE)
            output.writeIntLe(SAMPLE_RATE * BYTES_PER_SAMPLE)
            output.writeShortLe(BYTES_PER_SAMPLE)
            output.writeShortLe(BITS_PER_SAMPLE)
            output.writeBytes("data")
            output.writeIntLe(dataSize)
            for (index in 0 until sampleCount) {
                val sample = sin(2.0 * Math.PI * FREQUENCY_HZ * index / SAMPLE_RATE) *
                    AMPLITUDE * fade(index, sampleCount) * Short.MAX_VALUE
                output.writeShortLe(sample.toInt())
            }
        }
    }

    private fun writeDocument(file: File) {
        file.writeText(context.getString(R.string.demo_document_text))
    }

    /** Fades the tone in and out so playback starts and ends without a click. */
    private fun fade(index: Int, total: Int): Double {
        val fadeSamples = SAMPLE_RATE / 20
        return when {
            index < fadeSamples -> index.toDouble() / fadeSamples
            index >= total - fadeSamples -> (total - index).toDouble() / fadeSamples
            else -> 1.0
        }
    }

    private fun stateOf(fileId: Int, file: File): TdFileState {
        val size = file.length()
        return TdFileState(
            id = fileId,
            size = size,
            expectedSize = size,
            path = file.absolutePath,
            canBeDownloaded = true,
            isDownloadingActive = false,
            isDownloadingCompleted = true,
            downloadedPrefixSize = size,
            downloadedSize = size
        )
    }

    private fun DataOutputStream.writeIntLe(value: Int) {
        write(value and BYTE_MASK)
        write(value ushr 8 and BYTE_MASK)
        write(value ushr 16 and BYTE_MASK)
        write(value ushr 24 and BYTE_MASK)
    }

    private fun DataOutputStream.writeShortLe(value: Int) {
        write(value and BYTE_MASK)
        write(value ushr 8 and BYTE_MASK)
    }

    private companion object {
        const val VIDEO_ASSET = "demo/sample.mp4"
        const val PHOTO_WIDTH = 1280
        const val PHOTO_HEIGHT = 720
        const val SAMPLE_RATE = 44_100
        const val SECONDS = 15
        const val CHANNELS = 1
        const val BITS_PER_SAMPLE = 16
        const val BYTES_PER_SAMPLE = BITS_PER_SAMPLE / 8
        const val PCM_FORMAT = 1
        const val FREQUENCY_HZ = 440.0
        const val AMPLITUDE = 0.3
        const val BYTE_MASK = 0xFF
        val photoGradientStart = 0xFF1B2A4A.toInt()
        val photoGradientEnd = 0xFF3D6FB4.toInt()
    }
}
