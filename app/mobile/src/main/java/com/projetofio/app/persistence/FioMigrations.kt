package com.projetofio.app.persistence

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

object FioMigrations {
    val M1_TO_M2 = object : Migration(1, 2) {
        override fun migrate(database: SupportSQLiteDatabase) {
            database.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `returns` (
                    `id` TEXT NOT NULL,
                    `entry_id` TEXT NOT NULL,
                    `algorithm` TEXT NOT NULL,
                    `algorithm_version` TEXT NOT NULL,
                    `state` TEXT NOT NULL,
                    `created_at` INTEGER NOT NULL,
                    `window_start` INTEGER NOT NULL,
                    `window_end` INTEGER NOT NULL,
                    `scheduled_at` INTEGER,
                    `notified_at` INTEGER,
                    `opened_at` INTEGER,
                    `dismissed_at` INTEGER,
                    `expired_at` INTEGER,
                    `cancelled_at` INTEGER,
                    `cancel_reason` TEXT,
                    `age_bucket` TEXT NOT NULL,
                    `schema_version` INTEGER NOT NULL,
                    PRIMARY KEY(`id`)
                )
                """.trimIndent(),
            )
            database.execSQL("CREATE INDEX IF NOT EXISTS `index_returns_state` ON `returns` (`state`)")
            database.execSQL("CREATE INDEX IF NOT EXISTS `index_returns_entry_id_state` ON `returns` (`entry_id`, `state`)")
            database.execSQL("CREATE INDEX IF NOT EXISTS `index_returns_scheduled_at` ON `returns` (`scheduled_at`)")
        }
    }
}
