package io.github.telegravity.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import io.github.telegravity.core.database.dao.FavoriteDao
import io.github.telegravity.core.database.dao.PlaybackProgressDao
import io.github.telegravity.core.database.entity.FavoriteEntity
import io.github.telegravity.core.database.entity.PlaybackProgressEntity

@Database(
    entities = [PlaybackProgressEntity::class, FavoriteEntity::class],
    version = 2,
    exportSchema = true
)
abstract class TelegravityDatabase : RoomDatabase() {
    abstract fun playbackProgressDao(): PlaybackProgressDao
    abstract fun favoriteDao(): FavoriteDao

    companion object {
        const val NAME = "telegravity.db"

        /**
         * Adds the `(account_id, updated_at)` index behind `observeRecent`, which orders the
         * continue-watching shelf. Plain SQL keeps the index definition explicit next to the
         * schema it belongs to.
         */
        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "CREATE INDEX IF NOT EXISTS " +
                        "index_playback_progress_account_id_updated_at " +
                        "ON playback_progress (account_id, updated_at)"
                )
            }
        }
    }
}
