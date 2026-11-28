package io.github.telegravity.core.database

import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Guards the exported Room schema. Every future schema change must add a migration here and
 * raise [TelegravityDatabase] to version 2+, so this test starts as the migration harness.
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

    private companion object {
        const val TEST_DATABASE = "schema-test.db"
    }
}
