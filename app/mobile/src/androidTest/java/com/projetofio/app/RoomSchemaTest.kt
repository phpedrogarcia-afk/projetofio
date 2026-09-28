package com.projetofio.app

import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.projetofio.app.persistence.FioDatabase
import com.projetofio.app.persistence.MIGRATION_1_2
import com.projetofio.app.persistence.MIGRATION_2_3
import com.projetofio.app.persistence.MIGRATION_3_4
import com.projetofio.app.persistence.MIGRATION_4_5
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RoomSchemaTest {
    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        FioDatabase::class.java,
        emptyList(),
        FrameworkSQLiteOpenHelperFactory(),
    )

    @Test
    fun versionOneMigratesThroughFiveWithoutConsentReturnOrImport() {
        helper.createDatabase(TEST_DATABASE, 1).apply {
            execSQL(
                "INSERT INTO entries (id, created_at, original_created_at, original_time_zone, updated_at, source, content_envelope, content_format, return_mode, deleted_at, purge_after, schema_version) " +
                    "VALUES ('synthetic-entry', 1000, 1000, 'UTC', 1000, 'NATIVE', X'0102', 'PLAIN_TEXT', 'ELIGIBLE', NULL, NULL, 1)",
            )
            execSQL(
                "INSERT INTO drafts (id, singleton_slot, updated_at, content_envelope, content_format, schema_version) " +
                    "VALUES ('synthetic-draft', 1, 1000, X'0304', 'PLAIN_TEXT', 1)",
            )
            execSQL(
                "INSERT INTO app_settings (id, return_consent_state, returns_paused_at, app_lock_mode, privacy_cover_enabled, analytics_enabled, schema_version) " +
                    "VALUES (1, 'NOT_CONFIGURED', NULL, 'OFF', 1, 0, 1)",
            )
            close()
        }

        val migrated = helper.runMigrationsAndValidate(TEST_DATABASE, 5, true, MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
        migrated.query("SELECT COUNT(*), last_returned_at, return_count, import_batch_id, import_fingerprint_envelope, requested_window_start, requested_window_end, is_favorite, is_pinned, locked_until, expires_at FROM entries").use {
            assertEquals(true, it.moveToFirst())
            assertEquals(1, it.getInt(0))
            assertEquals(true, it.isNull(1))
            assertEquals(0, it.getInt(2))
            assertEquals(true, it.isNull(3))
            assertEquals(true, it.isNull(4))
            assertEquals(true, it.isNull(5))
            assertEquals(true, it.isNull(6))
            assertEquals(0, it.getInt(7))
            assertEquals(0, it.getInt(8))
            assertEquals(true, it.isNull(9))
            assertEquals(true, it.isNull(10))
        }
        migrated.query("SELECT return_consent_state, quiet_hours_start_minute, quiet_hours_end_minute, notification_permission_observed FROM app_settings").use {
            assertEquals(true, it.moveToFirst())
            assertEquals("NOT_CONFIGURED", it.getString(0))
            assertEquals(1260, it.getInt(1))
            assertEquals(480, it.getInt(2))
            assertEquals("UNKNOWN", it.getString(3))
        }
        migrated.query("SELECT COUNT(*) FROM returns").use {
            assertEquals(true, it.moveToFirst())
            assertEquals(0, it.getInt(0))
        }
        migrated.query("SELECT COUNT(*) FROM drafts").use {
            assertEquals(true, it.moveToFirst())
            assertEquals(1, it.getInt(0))
        }
        migrated.query("SELECT COUNT(*) FROM import_batches").use {
            assertEquals(true, it.moveToFirst())
            assertEquals(0, it.getInt(0))
        }
        migrated.query("SELECT COUNT(*) FROM import_batch_items").use {
            assertEquals(true, it.moveToFirst())
            assertEquals(0, it.getInt(0))
        }
        migrated.query("SELECT COUNT(*) FROM entry_observations").use {
            assertEquals(true, it.moveToFirst())
            assertEquals(0, it.getInt(0))
        }
        migrated.close()
    }

    @Test
    fun versionTwoMigratesToFiveWithoutChangingM2Rows() {
        helper.createDatabase(SECOND_DATABASE, 2).apply {
            execSQL(
                "INSERT INTO entries (id, created_at, original_created_at, original_time_zone, updated_at, source, content_envelope, content_format, return_mode, last_returned_at, return_count, deleted_at, purge_after, schema_version) " +
                    "VALUES ('m2-entry', 1000, 900, 'UTC', 1100, 'NATIVE', X'010203', 'PLAIN_TEXT', 'ELIGIBLE', 1050, 2, NULL, NULL, 2)",
            )
            execSQL(
                "INSERT INTO app_settings (id, return_consent_state, returns_paused_at, app_lock_mode, privacy_cover_enabled, analytics_enabled, quiet_hours_start_minute, quiet_hours_end_minute, notification_permission_observed, schema_version) " +
                    "VALUES (1, 'ENABLED', NULL, 'OFF', 1, 0, 1320, 540, 'DENIED', 2)",
            )
            close()
        }
        val migrated = helper.runMigrationsAndValidate(SECOND_DATABASE, 5, true, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
        migrated.query("SELECT original_created_at, updated_at, last_returned_at, return_count, hex(content_envelope), import_batch_id, requested_window_start, requested_window_end, is_favorite, is_pinned, locked_until, expires_at FROM entries WHERE id = 'm2-entry'").use {
            assertEquals(true, it.moveToFirst())
            assertEquals(900L, it.getLong(0))
            assertEquals(1100L, it.getLong(1))
            assertEquals(1050L, it.getLong(2))
            assertEquals(2, it.getInt(3))
            assertEquals("010203", it.getString(4))
            assertEquals(true, it.isNull(5))
            assertEquals(true, it.isNull(6))
            assertEquals(true, it.isNull(7))
            assertEquals(0, it.getInt(8))
            assertEquals(0, it.getInt(9))
            assertEquals(true, it.isNull(10))
            assertEquals(true, it.isNull(11))
        }
        migrated.query("SELECT return_consent_state, quiet_hours_start_minute, quiet_hours_end_minute, notification_permission_observed FROM app_settings").use {
            assertEquals(true, it.moveToFirst())
            assertEquals("ENABLED", it.getString(0))
            assertEquals(1320, it.getInt(1))
            assertEquals(540, it.getInt(2))
            assertEquals("DENIED", it.getString(3))
        }
        migrated.close()
    }

    @Test
    fun versionThreeMigratesToFiveAdditively() {
        helper.createDatabase(THIRD_DATABASE, 3).apply {
            execSQL(
                "INSERT INTO entries (id, created_at, original_created_at, original_time_zone, updated_at, source, content_envelope, content_format, return_mode, last_returned_at, return_count, import_batch_id, import_fingerprint_envelope, deleted_at, purge_after, schema_version) " +
                    "VALUES ('v3-entry', 1000, 900, 'UTC', 1100, 'NATIVE', X'01020304', 'PLAIN_TEXT', 'ELIGIBLE', NULL, 0, NULL, NULL, NULL, NULL, 3)",
            )
            execSQL(
                "INSERT INTO app_settings (id, return_consent_state, returns_paused_at, app_lock_mode, privacy_cover_enabled, analytics_enabled, quiet_hours_start_minute, quiet_hours_end_minute, notification_permission_observed, schema_version) " +
                    "VALUES (1, 'ENABLED', NULL, 'OFF', 1, 0, 1320, 540, 'GRANTED', 3)",
            )
            close()
        }
        val migrated = helper.runMigrationsAndValidate(THIRD_DATABASE, 5, true, MIGRATION_3_4, MIGRATION_4_5)
        migrated.query("SELECT original_created_at, updated_at, hex(content_envelope), requested_window_start, requested_window_end, is_favorite, is_pinned, locked_until, expires_at FROM entries WHERE id = 'v3-entry'").use {
            assertEquals(true, it.moveToFirst())
            assertEquals(900L, it.getLong(0))
            assertEquals(1100L, it.getLong(1))
            assertEquals("01020304", it.getString(2))
            assertEquals(true, it.isNull(3))
            assertEquals(true, it.isNull(4))
            assertEquals(0, it.getInt(5))
            assertEquals(0, it.getInt(6))
            assertEquals(true, it.isNull(7))
            assertEquals(true, it.isNull(8))
        }
        migrated.query("SELECT COUNT(*) FROM entry_observations").use {
            assertEquals(true, it.moveToFirst())
            assertEquals(0, it.getInt(0))
        }
        migrated.close()
    }

    @Test
    fun versionFourMigratesToFiveCreatingObservationsTable() {
        helper.createDatabase(FOURTH_DATABASE, 4).apply {
            execSQL(
                "INSERT INTO entries (id, created_at, original_created_at, original_time_zone, updated_at, source, content_envelope, content_format, return_mode, last_returned_at, return_count, import_batch_id, import_fingerprint_envelope, deleted_at, purge_after, requested_window_start, requested_window_end, schema_version) " +
                    "VALUES ('v4-entry', 2000, 1900, 'UTC', 2100, 'NATIVE', X'A1B2C3', 'PLAIN_TEXT', 'ELIGIBLE', NULL, 0, NULL, NULL, NULL, NULL, 2500, 3000, 4)",
            )
            close()
        }
        val migrated = helper.runMigrationsAndValidate(FOURTH_DATABASE, 5, true, MIGRATION_4_5)
        migrated.query("SELECT requested_window_start, requested_window_end, is_favorite, is_pinned, locked_until, expires_at FROM entries WHERE id = 'v4-entry'").use {
            assertEquals(true, it.moveToFirst())
            assertEquals(2500L, it.getLong(0))
            assertEquals(3000L, it.getLong(1))
            assertEquals(0, it.getInt(2))
            assertEquals(0, it.getInt(3))
            assertEquals(true, it.isNull(4))
            assertEquals(true, it.isNull(5))
        }
        migrated.query("SELECT COUNT(*) FROM entry_observations").use {
            assertEquals(true, it.moveToFirst())
            assertEquals(0, it.getInt(0))
        }
        migrated.close()
    }

    @Test
    fun singleStepMigrationOneToTwoAddsReturnsTableAndQuietHours() {
        val dbName = "fio-migration-1-2-test"
        helper.createDatabase(dbName, 1).apply {
            execSQL(
                "INSERT INTO entries (id, created_at, original_created_at, original_time_zone, updated_at, source, content_envelope, content_format, return_mode, deleted_at, purge_after, schema_version) " +
                    "VALUES ('v1-isolated-entry', 1000, 1000, 'UTC', 1000, 'NATIVE', X'0102', 'PLAIN_TEXT', 'ELIGIBLE', NULL, NULL, 1)",
            )
            execSQL(
                "INSERT INTO app_settings (id, return_consent_state, returns_paused_at, app_lock_mode, privacy_cover_enabled, analytics_enabled, schema_version) " +
                    "VALUES (1, 'NOT_CONFIGURED', NULL, 'OFF', 1, 0, 1)",
            )
            close()
        }

        val migrated = helper.runMigrationsAndValidate(dbName, 2, true, MIGRATION_1_2)
        migrated.query("SELECT last_returned_at, return_count FROM entries WHERE id = 'v1-isolated-entry'").use {
            assertEquals(true, it.moveToFirst())
            assertEquals(true, it.isNull(0))
            assertEquals(0, it.getInt(1))
        }
        migrated.query("SELECT quiet_hours_start_minute, quiet_hours_end_minute, notification_permission_observed FROM app_settings WHERE id = 1").use {
            assertEquals(true, it.moveToFirst())
            assertEquals(1260, it.getInt(0))
            assertEquals(480, it.getInt(1))
            assertEquals("UNKNOWN", it.getString(2))
        }
        migrated.query("SELECT COUNT(*) FROM returns").use {
            assertEquals(true, it.moveToFirst())
            assertEquals(0, it.getInt(0))
        }
        migrated.close()
    }

    @Test
    fun singleStepMigrationTwoToThreeAddsImportTablesAndIndexes() {
        val dbName = "fio-migration-2-3-test"
        helper.createDatabase(dbName, 2).apply {
            execSQL(
                "INSERT INTO entries (id, created_at, original_created_at, original_time_zone, updated_at, source, content_envelope, content_format, return_mode, last_returned_at, return_count, deleted_at, purge_after, schema_version) " +
                    "VALUES ('v2-isolated-entry', 1000, 900, 'UTC', 1100, 'NATIVE', X'AABB', 'PLAIN_TEXT', 'ELIGIBLE', NULL, 0, NULL, NULL, 2)",
            )
            close()
        }

        val migrated = helper.runMigrationsAndValidate(dbName, 3, true, MIGRATION_2_3)
        migrated.query("SELECT import_batch_id, import_fingerprint_envelope FROM entries WHERE id = 'v2-isolated-entry'").use {
            assertEquals(true, it.moveToFirst())
            assertEquals(true, it.isNull(0))
            assertEquals(true, it.isNull(1))
        }
        migrated.query("SELECT COUNT(*) FROM import_batches").use {
            assertEquals(true, it.moveToFirst())
            assertEquals(0, it.getInt(0))
        }
        migrated.query("SELECT COUNT(*) FROM import_batch_items").use {
            assertEquals(true, it.moveToFirst())
            assertEquals(0, it.getInt(0))
        }
        migrated.close()
    }

    @Test
    fun singleStepMigrationThreeToFourAddsDeliveryWindows() {
        val dbName = "fio-migration-3-4-test"
        helper.createDatabase(dbName, 3).apply {
            execSQL(
                "INSERT INTO entries (id, created_at, original_created_at, original_time_zone, updated_at, source, content_envelope, content_format, return_mode, last_returned_at, return_count, import_batch_id, import_fingerprint_envelope, deleted_at, purge_after, schema_version) " +
                    "VALUES ('v3-isolated-entry', 1000, 900, 'UTC', 1100, 'NATIVE', X'CCDD', 'PLAIN_TEXT', 'ELIGIBLE', NULL, 0, NULL, NULL, NULL, NULL, 3)",
            )
            close()
        }

        val migrated = helper.runMigrationsAndValidate(dbName, 4, true, MIGRATION_3_4)
        migrated.query("SELECT requested_window_start, requested_window_end FROM entries WHERE id = 'v3-isolated-entry'").use {
            assertEquals(true, it.moveToFirst())
            assertEquals(true, it.isNull(0))
            assertEquals(true, it.isNull(1))
        }
        migrated.close()
    }

    @Test
    fun singleStepMigrationFourToFiveAddsFavoritePinnedLockAndObservations() {
        val dbName = "fio-migration-4-5-test"
        helper.createDatabase(dbName, 4).apply {
            execSQL(
                "INSERT INTO entries (id, created_at, original_created_at, original_time_zone, updated_at, source, content_envelope, content_format, return_mode, last_returned_at, return_count, import_batch_id, import_fingerprint_envelope, deleted_at, purge_after, requested_window_start, requested_window_end, schema_version) " +
                    "VALUES ('v4-isolated-entry', 2000, 1900, 'UTC', 2100, 'NATIVE', X'EEFF', 'PLAIN_TEXT', 'ELIGIBLE', NULL, 0, NULL, NULL, NULL, NULL, NULL, NULL, 4)",
            )
            close()
        }

        val migrated = helper.runMigrationsAndValidate(dbName, 5, true, MIGRATION_4_5)
        migrated.query("SELECT is_favorite, is_pinned, locked_until, expires_at FROM entries WHERE id = 'v4-isolated-entry'").use {
            assertEquals(true, it.moveToFirst())
            assertEquals(0, it.getInt(0))
            assertEquals(0, it.getInt(1))
            assertEquals(true, it.isNull(2))
            assertEquals(true, it.isNull(3))
        }
        migrated.query("SELECT COUNT(*) FROM entry_observations").use {
            assertEquals(true, it.moveToFirst())
            assertEquals(0, it.getInt(0))
        }
        migrated.close()
    }

    @Test
    fun foreignKeyCascadeDeletesAssociatedObservationsWhenEntryPurged() {
        val dbName = "fio-fk-cascade-test"
        val db = helper.createDatabase(dbName, 5).apply {
            execSQL("PRAGMA foreign_keys = ON")
            execSQL(
                "INSERT INTO entries (id, created_at, original_created_at, original_time_zone, updated_at, source, content_envelope, content_format, return_mode, last_returned_at, return_count, import_batch_id, import_fingerprint_envelope, deleted_at, purge_after, requested_window_start, requested_window_end, is_favorite, is_pinned, locked_until, expires_at, schema_version) " +
                    "VALUES ('parent-entry', 1000, 1000, 'UTC', 1000, 'NATIVE', X'0102', 'PLAIN_TEXT', 'ELIGIBLE', NULL, 0, NULL, NULL, NULL, NULL, NULL, NULL, 0, 0, NULL, NULL, 5)",
            )
            execSQL(
                "INSERT INTO entry_observations (id, entry_id, created_at, content_envelope, schema_version) " +
                    "VALUES ('obs-1', 'parent-entry', 1500, X'0304', 5)",
            )
            execSQL(
                "INSERT INTO returns (id, entry_id, algorithm, algorithm_version, state, created_at, window_start, window_end, scheduled_at, notified_at, opened_at, dismissed_at, expired_at, cancelled_at, cancel_reason, age_bucket, schema_version) " +
                    "VALUES ('ret-1', 'parent-entry', 'EXPONENTIAL', '1.0', 'SCHEDULED', 1000, 2000, 3000, 2500, NULL, NULL, NULL, NULL, NULL, NULL, 'SEVEN_DAYS', 5)",
            )
        }

        // Verify initial linked child rows exist
        db.query("SELECT COUNT(*) FROM entry_observations WHERE entry_id = 'parent-entry'").use {
            assertEquals(true, it.moveToFirst())
            assertEquals(1, it.getInt(0))
        }
        db.query("SELECT COUNT(*) FROM returns WHERE entry_id = 'parent-entry'").use {
            assertEquals(true, it.moveToFirst())
            assertEquals(1, it.getInt(0))
        }

        // Delete parent entry under foreign_keys = ON
        db.execSQL("DELETE FROM entries WHERE id = 'parent-entry'")

        // Observations and Returns must be cleanly cascaded to 0 rows (Invariant I-06)
        db.query("SELECT COUNT(*) FROM entry_observations WHERE entry_id = 'parent-entry'").use {
            assertEquals(true, it.moveToFirst())
            assertEquals(0, it.getInt(0))
        }
        db.query("SELECT COUNT(*) FROM returns WHERE entry_id = 'parent-entry'").use {
            assertEquals(true, it.moveToFirst())
            assertEquals(0, it.getInt(0))
        }
        db.close()
    }

    private companion object {
        const val TEST_DATABASE = "fio-synthetic-migration-test"
        const val SECOND_DATABASE = "fio-synthetic-migration-two-test"
        const val THIRD_DATABASE = "fio-synthetic-migration-three-test"
        const val FOURTH_DATABASE = "fio-synthetic-migration-four-test"
    }
}
