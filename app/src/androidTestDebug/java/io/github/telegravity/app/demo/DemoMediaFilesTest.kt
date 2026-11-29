package io.github.telegravity.app.demo

import android.content.Context
import android.graphics.BitmapFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.telegravity.core.telegram.file.TdFileState
import java.io.File
import java.io.FileInputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DemoMediaFilesTest {
    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
    private val files = DemoMediaFiles(context)

    @Test
    fun photoIsADecodablePng() {
        val state = requireNotNull(files.fileFor(DemoMediaKind.PHOTO, 501))
        assertTrue(state.isDownloadingCompleted)
        assertNotNull(BitmapFactory.decodeFile(requireNotNull(state.localPath)))
    }

    @Test
    fun videoIsARealMp4() {
        val header = header(files.fileFor(DemoMediaKind.VIDEO, 601))
        assertTrue(String(header, Charsets.US_ASCII).contains("ftyp"))
    }

    @Test
    fun audioIsARiffWave() {
        val header = header(files.fileFor(DemoMediaKind.AUDIO, 701))
        assertEquals("RIFF", String(header, 0, 4, Charsets.US_ASCII))
        assertEquals("WAVE", String(header, 8, 4, Charsets.US_ASCII))
    }

    @Test
    fun documentExistsAndLivesUnderTdlibFiles() {
        val state = requireNotNull(files.fileFor(DemoMediaKind.DOCUMENT, 801))
        val path = requireNotNull(state.localPath)
        val root = File(context.filesDir, "tdlib/files").absolutePath
        assertTrue(path, File(path).isFile)
        assertTrue(path, path.startsWith(root))
    }

    @Test
    fun unknownFileIdReturnsNull() {
        assertNull(files.fileFor(DemoMediaKind.PHOTO, 999))
    }

    private fun header(state: TdFileState?): ByteArray {
        val path = requireNotNull(state?.localPath)
        return FileInputStream(path).use { input ->
            ByteArray(HEADER_BYTES).also { input.read(it) }
        }
    }

    private companion object {
        const val HEADER_BYTES = 12
    }
}
