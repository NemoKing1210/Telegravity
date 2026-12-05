package io.github.telegravity.core.media

import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSpec
import androidx.media3.exoplayer.upstream.DefaultBandwidthMeter
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.telegravity.core.telegram.file.TdFileAvailability
import io.github.telegravity.core.telegram.file.TdFileAvailabilityProvider
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Device tests for the Media3 source: range reads, EOF, sparse-prefix protection, download
 * progress and cancellation. Runs against the real Media3 classes on an emulator or TV.
 */
@RunWith(AndroidJUnit4::class)
@androidx.annotation.OptIn(UnstableApi::class)
class TdLibDataSourceTest {

    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun completeFileStreamsEveryByteAndReportsEof() {
        val bytes = ByteArray(1024) { it.toByte() }
        val path = writeFile(bytes)
        val source = TdLibDataSource(FakeProvider(TdFileAvailability.Complete(path)))
        try {
            val opened = source.open(dataSpec(FILE_ID, position = 0, length = C.LENGTH_UNSET.toLong()))
            assertEquals(C.LENGTH_UNSET.toLong(), opened)
            assertArrayEquals(bytes, readAll(source))
        } finally {
            source.close()
        }
    }

    @Test
    fun rangeReadStartsAtRequestedPositionAndStopsAtLength() {
        val bytes = ByteArray(16) { (it + 1).toByte() }
        val path = writeFile(bytes)
        val source = TdLibDataSource(FakeProvider(TdFileAvailability.Complete(path)))
        try {
            source.open(dataSpec(FILE_ID, position = 4, length = 3))
            assertArrayEquals(bytes.copyOfRange(4, 7), readAll(source))
        } finally {
            source.close()
        }
    }

    @Test
    fun openWaitsUntilPrefixCoversTheRequest() {
        val bytes = ByteArray(8) { (it + 1).toByte() }
        val path = writeFile(bytes)
        val provider = FakeProvider { _, position, _ ->
            // Simulates a download that advances from 0 to 4 to the full file.
            TdFileAvailability.Prefix(path, if (position < 4) 4 else bytes.size.toLong())
        }
        val source = TdLibDataSource(provider)
        try {
            source.open(dataSpec(FILE_ID, position = 0, length = 8))
            val read = ByteArray(8)
            var offset = 0
            while (offset < read.size) {
                val count = source.read(read, offset, read.size - offset)
                if (count == C.RESULT_END_OF_INPUT) {
                    break
                }
                offset += count
            }
            assertArrayEquals(bytes, read)
        } finally {
            source.close()
        }
    }

    @Test
    fun sparseFileIsNeverReadPastTheVerifiedPrefix() {
        val bytes = ByteArray(8) { (it + 9).toByte() }
        val path = writeFile(bytes)
        val source = TdLibDataSource(FakeProvider(TdFileAvailability.Prefix(path, 4)))
        try {
            source.open(dataSpec(FILE_ID, position = 0, length = 8))
            val first = ByteArray(8)
            assertEquals(4, source.read(first, 0, first.size))
            assertArrayEquals(bytes.copyOfRange(0, 4), first.copyOfRange(0, 4))
            try {
                source.read(first, 0, first.size)
                fail("Expected IOException instead of reading undownloaded bytes")
            } catch (expected: IOException) {
                assertTrue(expected.message.orEmpty().contains("not downloaded"))
            }
        } finally {
            source.close()
        }
    }

    @Test
    fun closeInterruptsAReadThatIsWaitingForTheDownload() {
        val path = writeFile(ByteArray(8) { it.toByte() })
        val entered = CountDownLatch(1)
        val gate = CompletableDeferred<TdFileAvailability>()
        var calls = 0
        val provider = FakeProvider { _, _, _ ->
            calls++
            if (calls == 1) {
                TdFileAvailability.Prefix(path, 4)
            } else {
                entered.countDown()
                gate.await()
            }
        }
        val source = TdLibDataSource(provider)
        val executor = Executors.newSingleThreadExecutor()
        try {
            source.open(dataSpec(FILE_ID, position = 0, length = 8))
            val reading = executor.submit<IOException?> {
                try {
                    source.read(ByteArray(8), 0, 8)
                    null
                } catch (expected: IOException) {
                    expected
                }
            }
            assertTrue("read never reached the download wait", entered.await(5, TimeUnit.SECONDS))
            source.close()
            val error = reading.get(5, TimeUnit.SECONDS)
            assertNotNull("close() did not interrupt the blocked read", error)
            assertTrue(error!!.message.orEmpty().contains("cancelled"))
        } finally {
            source.close()
            executor.shutdownNow()
        }
    }

    @Test
    fun slowNetworkAdvancesInStepsWithoutBusyPolling() {
        val bytes = ByteArray(64) { it.toByte() }
        val path = writeFile(bytes)
        var calls = 0
        val provider = FakeProvider { _, _, _ ->
            calls++
            delay(10)
            TdFileAvailability.Prefix(path, minOf(calls * 16L, bytes.size.toLong()))
        }
        val source = TdLibDataSource(provider)
        try {
            source.open(dataSpec(FILE_ID, position = 0, length = bytes.size.toLong()))
            val output = ByteArrayOutputStream()
            val buffer = ByteArray(16)
            while (output.size() < bytes.size) {
                val count = source.read(buffer, 0, buffer.size)
                if (count == C.RESULT_END_OF_INPUT) {
                    break
                }
                output.write(buffer, 0, count)
            }
            assertArrayEquals(bytes, output.toByteArray())
            assertEquals("one wait per stalled read", 4, calls)
        } finally {
            source.close()
        }
    }

    @Test
    fun unavailableFileFailsOpenWithIoException() {
        val source = TdLibDataSource(FakeProvider(TdFileAvailability.Unavailable))
        source.addTransferListener(DefaultBandwidthMeter.Builder(context).build())
        try {
            source.open(dataSpec(FILE_ID, position = 0, length = C.LENGTH_UNSET.toLong()))
            fail("Expected IOException for an unavailable TDLib file")
        } catch (expected: IOException) {
            assertTrue(expected.message.orEmpty().contains("not available"))
        } finally {
            source.close()
        }
    }

    @Test
    fun closeReleasesTheStreamAndReportsEndOfInput() {
        val path = writeFile(ByteArray(32) { it.toByte() })
        val source = TdLibDataSource(FakeProvider(TdFileAvailability.Complete(path)))
        source.open(dataSpec(FILE_ID, position = 0, length = C.LENGTH_UNSET.toLong()))
        source.close()
        assertEquals(C.RESULT_END_OF_INPUT, source.read(ByteArray(8), 0, 8))
    }

    @Test
    fun theSameSourceCanReopenAtAnotherOffsetAfterClose() {
        val bytes = ByteArray(16) { it.toByte() }
        val path = writeFile(bytes)
        val source = TdLibDataSource(FakeProvider(TdFileAvailability.Complete(path)))
        source.addTransferListener(DefaultBandwidthMeter.Builder(context).build())
        try {
            source.open(dataSpec(FILE_ID, position = 0, length = 4))
            assertArrayEquals(bytes.copyOfRange(0, 4), readAll(source))
            source.close()

            source.open(dataSpec(FILE_ID, position = 8, length = 3))
            assertArrayEquals(bytes.copyOfRange(8, 11), readAll(source))
        } finally {
            source.close()
            source.close()
        }
    }

    private fun dataSpec(fileId: Int, position: Long, length: Long): DataSpec {
        return DataSpec.Builder()
            .setUri(TdLibDataSource.uri(fileId))
            .setPosition(position)
            .setLength(length)
            .build()
    }

    private fun readAll(source: TdLibDataSource): ByteArray {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(256)
        while (true) {
            val count = source.read(buffer, 0, buffer.size)
            if (count == C.RESULT_END_OF_INPUT) {
                break
            }
            output.write(buffer, 0, count)
        }
        return output.toByteArray()
    }

    private fun writeFile(bytes: ByteArray): String {
        val file = File.createTempFile("tdlib-media", ".bin", context.cacheDir)
        file.deleteOnExit()
        file.writeBytes(bytes)
        return file.absolutePath
    }

    private class FakeProvider(
        private val onAwait: suspend (Int, Long, Long) -> TdFileAvailability
    ) : TdFileAvailabilityProvider {
        constructor(constant: TdFileAvailability) : this({ _, _, _ -> constant })

        override suspend fun awaitAvailable(
            fileId: Int,
            position: Long,
            requestedLength: Long,
            timeoutMs: Long
        ): TdFileAvailability = onAwait(fileId, position, requestedLength)
    }

    private companion object {
        const val FILE_ID = 42
    }
}
