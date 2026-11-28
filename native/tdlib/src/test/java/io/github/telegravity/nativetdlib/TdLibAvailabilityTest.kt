package io.github.telegravity.nativetdlib

import kotlin.coroutines.cancellation.CancellationException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class TdLibAvailabilityTest {

    @Test
    fun missingLibraryBecomesTypedUnavailableStatus() {
        val status = TdLibAvailability.probe {
            throw UnsatisfiedLinkError("no tdjsonjava in java.library.path")
        }

        assertTrue(status is NativeStatus.Unavailable)
        assertEquals(
            "UnsatisfiedLinkError: no tdjsonjava in java.library.path",
            (status as NativeStatus.Unavailable).reason
        )
    }

    @Test
    fun securityFailureIsAlsoReportedWithoutEscaping() {
        val status = TdLibAvailability.probe { throw SecurityException("blocked by policy") }

        assertTrue(status is NativeStatus.Unavailable)
        assertEquals("SecurityException: blocked by policy", (status as NativeStatus.Unavailable).reason)
    }

    @Test
    fun successfulLoadReportsAvailable() {
        assertEquals(NativeStatus.Available, TdLibAvailability.probe { })
    }

    @Test
    fun cancellationIsNeverSwallowed() {
        assertThrows(CancellationException::class.java) {
            TdLibAvailability.probe { throw CancellationException("cancelled") }
        }
    }
}
