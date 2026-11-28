package io.github.telegravity.core.security

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AndroidKeystoreSecretStoreTest {

    private lateinit var store: AndroidKeystoreSecretStore

    @Before
    fun setUp() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        store = AndroidKeystoreSecretStore(context)
        store.deleteDatabaseKey(FIRST)
        store.deleteDatabaseKey(SECOND)
    }

    @After
    fun tearDown() {
        store.deleteDatabaseKey(FIRST)
        store.deleteDatabaseKey(SECOND)
    }

    @Test
    fun returnsAStableKeyPerSlotUntilDeleted() {
        val first = store.getOrCreateDatabaseKey(FIRST)
        val second = store.getOrCreateDatabaseKey(FIRST)

        assertEquals(first, second)
        assertTrue("key must be base64 text", first.isNotBlank())
    }

    @Test
    fun deletingAKeyCreatesANewOne() {
        val first = store.getOrCreateDatabaseKey(FIRST)
        store.deleteDatabaseKey(FIRST)
        val second = store.getOrCreateDatabaseKey(FIRST)

        assertNotEquals(first, second)
    }

    @Test
    fun slotsNeverShareAKey() {
        val first = store.getOrCreateDatabaseKey(FIRST)
        val second = store.getOrCreateDatabaseKey(SECOND)

        assertNotEquals(first, second)
    }

    @Test
    fun deletingOneSlotLeavesTheOtherReadable() {
        val first = store.getOrCreateDatabaseKey(FIRST)
        val second = store.getOrCreateDatabaseKey(SECOND)

        store.deleteDatabaseKey(SECOND)

        assertEquals(first, store.getOrCreateDatabaseKey(FIRST))
        assertNotEquals(second, store.getOrCreateDatabaseKey(SECOND))
    }

    @Test
    fun proxySecretRoundTripsAndClears() {
        store.putProxySecret("socks5-password")
        assertEquals("socks5-password", store.getProxySecret())

        store.clearProxySecret()
        assertNull(store.getProxySecret())
    }

    private companion object {
        const val FIRST = "account-1"
        const val SECOND = "account-2"
    }
}
