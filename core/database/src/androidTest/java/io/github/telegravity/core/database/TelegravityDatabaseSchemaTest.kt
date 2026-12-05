package io.github.telegravity.core.database

import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.telegravity.core.database.entity.PlaybackProgressEntity
import io.github.telegravity.core.model.PlaybackProgressRules
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Guards the exported Room schema. Every future schema change must add a migration here and
 * raise the version in [TelegravityDatabase].
 */
@RunWith(AndroidJUnit4::class)
class TelegravityDatabaseSchemaTest {

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        TelegravityDatabase::class.java
    )

    @Test
    fun schemaV1CreatesBothProgressAndFavoritesTables() {
        helper.createDatabase(TEST_DATABASE, 1).use { database ->
            database.query("SELECT name FROM sqlite_master WHERE type = 'table'").use { cursor ->
                val tables = buildSet {
                    while (cursor.moveToNext()) {
                        add(cursor.getString(0))
                    }
                }
                assertTrue("Missing playback_progress: $tables", tables.contains("playback_progress"))
                assertTrue("Missing favorites: $tables", tables.contains("favorites"))
            }
        }
    }

    @Test
    fun schemaV1MatchesTheExportedSchema() {
        helper.createDatabase(TEST_DATABASE, 1).close()
        helper.runMigrationsAndValidate(TEST_DATABASE, 1, true).close()
    }

    @Test
    fun migrationFromV1ToV2KeepsRowsAndAddsTheRecentIndex() {
        helper.createDatabase(TEST_DATABASE, 1).use { database ->
            database.execSQL(
                "INSERT INTO playback_progress " +
                    "(account_id, chat_id, message_id, position_ms, duration_ms, updated_at) " +
                    "VALUES (7, 42, 5, 1500, 90000, 1700000000000)"
            )
        }

        helper.runMigrationsAndValidate(
            TEST_DATABASE,
            2,
            true,
            TelegravityDatabase.MIGRATION_1_2
        ).use { database ->
            database.query(
                "SELECT position_ms FROM playback_progress " +
                    "WHERE account_id = 7 AND chat_id = 42 AND message_id = 5"
            ).use { cursor ->
                assertTrue("The migrated row is missing", cursor.moveToFirst())
                assertEquals(1500L, cursor.getLong(0))
            }
            database.query(
                "SELECT name FROM sqlite_master WHERE type = 'index' " +
                    "AND name = 'index_playback_progress_account_id_updated_at'"
            ).use { cursor ->
                assertTrue("The continue-watching index was not created", cursor.moveToFirst())
            }
        }
    }

    @Test
    fun migrationFromV2KeepsPositionsAndRecognizesFinishedVideos() {
        helper.createDatabase(TEST_DATABASE, 2).use { database ->
            database.execSQL(
                "INSERT INTO playback_progress " +
                    "(account_id, chat_id, message_id, position_ms, duration_ms, updated_at) " +
                    "VALUES (7, 42, 1, 2000, 100000, 1), (7, 42, 2, 96000, 100000, 2)"
            )
        }

        helper.runMigrationsAndValidate(TEST_DATABASE, 3, true, TelegravityDatabase.MIGRATION_2_3).use { database ->
            database.query("SELECT position_ms, completed FROM playback_progress ORDER BY message_id").use { cursor ->
                assertTrue(cursor.moveToNext())
                assertEquals(2_000L, cursor.getLong(0))
                assertEquals(0, cursor.getInt(1))
                assertTrue(cursor.moveToNext())
                assertEquals(96_000L, cursor.getLong(0))
                assertEquals(1, cursor.getInt(1))
            }
        }
    }

    @Test
    fun laterPlaybackCannotOverwriteManualCompletion() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val database = Room.inMemoryDatabaseBuilder(context, TelegravityDatabase::class.java).build()
        try {
            val dao = database.playbackProgressDao()
            val watched = PlaybackProgressEntity(7, 42, 1, 0, 0, 2, completed = true)
            dao.saveProgress(watched)
            val replay = watched.copy(positionMs = 1000, durationMs = 10_000, updatedAtEpochMs = 3, completed = false)
            dao.saveProgress(replay)
            dao.saveProgress(replay.copy(accountId = 8))

            assertEquals(watched, dao.find(7, 42, 1))
            assertEquals(1000L, dao.find(8, 42, 1)?.positionMs)
        } finally {
            database.close()
        }
    }

    @Test
    fun chatProgressExcludesTheSameMessageInOtherAccountsAndChats() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val database = Room.inMemoryDatabaseBuilder(context, TelegravityDatabase::class.java).build()
        try {
            val dao = database.playbackProgressDao()
            val watched = PlaybackProgressEntity(7, 42, 1, 0, 0, 2, completed = true)
            dao.upsert(watched)
            dao.upsert(watched.copy(accountId = 8))
            dao.upsert(watched.copy(chatId = 43))

            assertEquals(listOf(watched), dao.observeForChat(7, 42).first())
        } finally {
            database.close()
        }
    }

    @Test
    fun filtersCompletedAndForeignProgressBeforeTheResumeLimit() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val database = Room.inMemoryDatabaseBuilder(context, TelegravityDatabase::class.java).build()
        try {
            val dao = database.playbackProgressDao()
            val resumable = PlaybackProgressEntity(7, 42, 1, 25_000, 100_000, 1)
            dao.upsert(resumable)
            dao.upsert(resumable.copy(messageId = 2, positionMs = 95_000, updatedAtEpochMs = 5))
            dao.upsert(resumable.copy(messageId = 3, accountId = 8, updatedAtEpochMs = 4))
            dao.upsert(resumable.copy(messageId = 4, chatId = 43, updatedAtEpochMs = 3))
            dao.upsert(resumable.copy(messageId = 5, positionMs = 0, updatedAtEpochMs = 2))
            dao.upsert(resumable.copy(messageId = 6, completed = true, updatedAtEpochMs = 6))
            val completion = PlaybackProgressRules.COMPLETED_FRACTION.toDouble()

            assertEquals(listOf(resumable), dao.observeResumable(7, listOf(42L), completion, limit = 1).first())
        } finally {
            database.close()
        }
    }

    private companion object {
        const val TEST_DATABASE = "schema-test.db"
    }
}
