package io.github.telegravity.app

import org.junit.Assert.assertEquals
import org.junit.Test

class BuildSmokeTest {

    @Test
    fun applicationIdMatchesDocumentedValue() {
        assertEquals("io.github.telegravity.app", BuildConfig.APPLICATION_ID)
    }

    @Test
    fun versionNameMatchesCatalog() {
        assertEquals("0.1.0", AppVersion.VERSION_NAME)
        assertEquals(1, AppVersion.VERSION_CODE)
    }
}
