package com.projetofio.app.persistence

import android.database.sqlite.SQLiteConstraintException
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File

/**
 * Hardening contract tests for Room Database Schema Version 5, sequential migration
 * chain (1 -> 2 -> 3 -> 4 -> 5), SQLite Foreign Key cascade deletion integrity,
 * ON DELETE SET NULL on import batch items, orphan insert rejection, and soft-delete immunity.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class FioDatabaseMigrationV5CascadingIntegrityContractTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val context = RuntimeEnvironment.getApplication()
    private lateinit var inMemoryDb: FioDatabase

    @Before
    fun setUp() {
        inMemoryDb = Room.inMemoryDatabaseBuilder(context, FioDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        // Ensure SQLite foreign keys enforcement is active
        inMemoryDb.openHelper.writableDatabase.execSQL("PRAGMA foreign_keys = ON")
    }

    @After
    fun tearDown() {
        inMemoryDb.close()
    }

    @Test
    fun sequentialMigrationChainFromV1ToV5StructuralIntegrityContract() {
        val dbFile = folder.newFile("fio-v1-to-v5-chain.db")
        seedSchema1Database(dbFile)

        // Upgrade database using the complete sequential chain
        val upgradedDb = Room.databaseBuilder(context, FioDatabase::class.java, dbFile.absolutePath)
            .fallbackToDestructiveMigration(false)
            .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
            .allowMainThreadQueries()
            .build()

        try {
            val dbVersion = upgradedDb.openHelper.readableDatabase.version
            assertEquals("Database version must reach 5 after sequential migrations", 5, dbVersion)

            // Verify all 7 tables exist
            val tables = getTableNames(upgradedDb.openHelper.readableDatabase)
            val expectedTables = setOf(
                "entries",
                "drafts",
                "app_settings",
                "returns",
                "import_batches",
                "import_batch_items",
                "entry_observations",
            )
            for (table in expectedTables) {
                assertTrue("Upgraded DB must contain table $table", tables.contains(table))
            }

            // Verify data preservation
            assertEquals(5, countRows(upgradedDb.openHelper.readableDatabase, "entries"))
            assertEquals(1, countRows(upgradedDb.openHelper.readableDatabase, "drafts"))
            assertEquals(1, countRows(upgradedDb.openHelper.readableDatabase, "app_settings"))

            // Verify new V5 columns in entries table
            val entriesColumns = getColumnNames(upgradedDb.openHelper.readableDatabase, "entries")
            assertTrue("entries must contain is_favorite", entriesColumns.contains("is_favorite"))
            assertTrue("entries must contain is_pinned", entriesColumns.contains("is_pinned"))
            assertTrue("entries must contain locked_until", entriesColumns.contains("locked_until"))
            assertTrue("entries must contain expires_at", entriesColumns.contains("expires_at"))

            // Verify entry_observations columns
            val obsColumns = getColumnNames(upgradedDb.openHelper.readableDatabase, "entry_observations")
            assertEquals(setOf("id", "entry_id", "created_at", "content_envelope", "schema_version"), obsColumns)
        } finally {
            upgradedDb.close()
        }
    }

    @Test
    fun entryPurgeCascadesReturnsAndObservationsContract() {
        val db = inMemoryDb.openHelper.writableDatabase

        // 1. Insert two parent entries
        db.execSQL(
            """
            INSERT INTO entries (id, created_at, original_created_at, original_time_zone, updated_at, source,
              content_envelope, content_format, return_mode, schema_version)
            VALUES ('entry-1', 1000, 1000, 'UTC', 1000, 'NATIVE', X'0102', 'PLAIN_TEXT', 'ELIGIBLE', 5),
                   ('entry-2', 2000, 2000, 'UTC', 2000, 'NATIVE', X'0304', 'PLAIN_TEXT', 'ELIGIBLE', 5)
            """.trimIndent(),
        )

        // 2. Insert observations for entry-1 (2 items) and entry-2 (1 item)
        db.execSQL(
            """
            INSERT INTO entry_observations (id, entry_id, created_at, content_envelope, schema_version)
            VALUES ('obs-1a', 'entry-1', 1100, X'11', 5),
                   ('obs-1b', 'entry-1', 1200, X'12', 5),
                   ('obs-2', 'entry-2', 2100, X'21', 5)
            """.trimIndent(),
        )

        // 3. Insert returns for entry-1 (2 items) and entry-2 (1 item)
        db.execSQL(
            """
            INSERT INTO returns (id, entry_id, algorithm, algorithm_version, state, created_at, window_start,
              window_end, age_bucket, schema_version)
            VALUES ('ret-1a', 'entry-1', 'TIME', '1.0', 'SCHEDULED', 1100, 1100, 2000, 'DAYS_30_89', 5),
                   ('ret-1b', 'entry-1', 'TIME', '1.0', 'OPENED', 1200, 1200, 2100, 'DAYS_30_89', 5),
                   ('ret-2', 'entry-2', 'TIME', '1.0', 'SCHEDULED', 2100, 2100, 3000, 'DAYS_30_89', 5)
            """.trimIndent(),
        )

        assertEquals(2, countRows(db, "entries"))
        assertEquals(3, countRows(db, "entry_observations"))
        assertEquals(3, countRows(db, "returns"))

        // 4. Hard delete entry-1
        db.execSQL("DELETE FROM entries WHERE id = 'entry-1'")

        // 5. Foreign Key CASCADE verification: entry-1 child rows are automatically deleted
        assertEquals(1, countRows(db, "entries"))
        assertEquals(1, countRows(db, "entries", "id = 'entry-2'"))

        // Observations of entry-1 were cascaded, entry-2 remains
        assertEquals(1, countRows(db, "entry_observations"))
        assertEquals(1, countRows(db, "entry_observations", "entry_id = 'entry-2'"))
        assertEquals(0, countRows(db, "entry_observations", "entry_id = 'entry-1'"))

        // Returns of entry-1 were cascaded, entry-2 remains
        assertEquals(1, countRows(db, "returns"))
        assertEquals(1, countRows(db, "returns", "entry_id = 'entry-2'"))
        assertEquals(0, countRows(db, "returns", "entry_id = 'entry-1'"))
    }

    @Test
    fun entryPurgeSetsNullOnImportBatchItemsContract() {
        val db = inMemoryDb.openHelper.writableDatabase

        // 1. Insert parent entry and import batch
        db.execSQL(
            """
            INSERT INTO entries (id, created_at, original_created_at, original_time_zone, updated_at, source,
              content_envelope, content_format, return_mode, schema_version)
            VALUES ('entry-import', 1000, 1000, 'UTC', 1000, 'IMPORT_MARKDOWN', X'0102', 'PLAIN_TEXT', 'ELIGIBLE', 5)
            """.trimIndent(),
        )
        db.execSQL(
            """
            INSERT INTO import_batches (id, source, started_at, committed_at, status, parsed_count,
              imported_count, duplicate_count, failed_count, parser_version, schema_version)
            VALUES ('batch-1', 'MARKDOWN', 900, 1000, 'COMMITTED', 1, 1, 0, 0, '1.0', 5)
            """.trimIndent(),
        )

        // 2. Insert batch item referencing entry-import
        db.execSQL(
            """
            INSERT INTO import_batch_items (id, batch_id, source_index, entry_id, status, imported_updated_at, schema_version)
            VALUES ('item-1', 'batch-1', 0, 'entry-import', 'IMPORTED', 1000, 5)
            """.trimIndent(),
        )

        assertEquals(1, countRows(db, "import_batch_items", "entry_id = 'entry-import'"))

        // 3. Hard delete entry-import
        db.execSQL("DELETE FROM entries WHERE id = 'entry-import'")

        // 4. Verification: batch item row is PRESERVED, but entry_id is set to NULL (ON DELETE SET NULL)
        assertEquals(1, countRows(db, "import_batch_items"))
        assertEquals(0, countRows(db, "import_batch_items", "entry_id = 'entry-import'"))

        db.query("SELECT entry_id FROM import_batch_items WHERE id = 'item-1'").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertNull("entry_id must be NULL after parent entry deletion", cursor.getString(0))
        }
    }

    @Test
    fun importBatchRollbackCascadesBatchItemsContract() {
        val db = inMemoryDb.openHelper.writableDatabase

        // 1. Insert two batches
        db.execSQL(
            """
            INSERT INTO import_batches (id, source, started_at, committed_at, status, parsed_count,
              imported_count, duplicate_count, failed_count, parser_version, schema_version)
            VALUES ('batch-target', 'TEXT', 1000, 1100, 'COMMITTED', 3, 3, 0, 0, '1.0', 5),
                   ('batch-other', 'TEXT', 1200, 1300, 'COMMITTED', 1, 1, 0, 0, '1.0', 5)
            """.trimIndent(),
        )

        // 2. Insert items for batch-target (3 items) and batch-other (1 item)
        db.execSQL(
            """
            INSERT INTO import_batch_items (id, batch_id, source_index, entry_id, status, imported_updated_at, schema_version)
            VALUES ('item-a', 'batch-target', 0, NULL, 'IMPORTED', 1100, 5),
                   ('item-b', 'batch-target', 1, NULL, 'IMPORTED', 1100, 5),
                   ('item-c', 'batch-target', 2, NULL, 'IMPORTED', 1100, 5),
                   ('item-x', 'batch-other', 0, NULL, 'IMPORTED', 1300, 5)
            """.trimIndent(),
        )

        assertEquals(2, countRows(db, "import_batches"))
        assertEquals(4, countRows(db, "import_batch_items"))

        // 3. Rollback batch-target
        db.execSQL("DELETE FROM import_batches WHERE id = 'batch-target'")

        // 4. Verification: all 3 items of batch-target are cascade deleted (ON DELETE CASCADE)
        assertEquals(1, countRows(db, "import_batches"))
        assertEquals(1, countRows(db, "import_batches", "id = 'batch-other'"))

        assertEquals(1, countRows(db, "import_batch_items"))
        assertEquals(1, countRows(db, "import_batch_items", "batch_id = 'batch-other'"))
        assertEquals(0, countRows(db, "import_batch_items", "batch_id = 'batch-target'"))
    }

    @Test
    fun orphanInsertRejectionAndSoftDeleteImmunityContract() {
        val db = inMemoryDb.openHelper.writableDatabase

        // 1. Orphan observation insert must fail closed with SQLiteConstraintException
        try {
            db.execSQL(
                """
                INSERT INTO entry_observations (id, entry_id, created_at, content_envelope, schema_version)
                VALUES ('obs-orphan', 'non-existent-entry', 1000, X'FF', 5)
                """.trimIndent(),
            )
            fail("Orphan observation insertion must be rejected by foreign key constraint")
        } catch (e: SQLiteConstraintException) {
            assertTrue(e.message?.contains("FOREIGN KEY") == true || e.message?.contains("constraint failed") == true)
        }

        // 2. Orphan return insert must fail closed with SQLiteConstraintException
        try {
            db.execSQL(
                """
                INSERT INTO returns (id, entry_id, algorithm, algorithm_version, state, created_at, window_start,
                  window_end, age_bucket, schema_version)
                VALUES ('ret-orphan', 'non-existent-entry', 'TIME', '1.0', 'SCHEDULED', 1000, 1000, 2000, 'DAYS_30_89', 5)
                """.trimIndent(),
            )
            fail("Orphan return insertion must be rejected by foreign key constraint")
        } catch (e: SQLiteConstraintException) {
            assertTrue(e.message?.contains("FOREIGN KEY") == true || e.message?.contains("constraint failed") == true)
        }

        // 3. Soft-delete immunity: updating deleted_at does NOT trigger foreign key cascades
        db.execSQL(
            """
            INSERT INTO entries (id, created_at, original_created_at, original_time_zone, updated_at, source,
              content_envelope, content_format, return_mode, schema_version)
            VALUES ('entry-soft-delete', 1000, 1000, 'UTC', 1000, 'NATIVE', X'01', 'PLAIN_TEXT', 'ELIGIBLE', 5)
            """.trimIndent(),
        )
        db.execSQL(
            """
            INSERT INTO entry_observations (id, entry_id, created_at, content_envelope, schema_version)
            VALUES ('obs-soft', 'entry-soft-delete', 1100, X'02', 5)
            """.trimIndent(),
        )
        db.execSQL(
            """
            INSERT INTO returns (id, entry_id, algorithm, algorithm_version, state, created_at, window_start,
              window_end, age_bucket, schema_version)
            VALUES ('ret-soft', 'entry-soft-delete', 'TIME', '1.0', 'SCHEDULED', 1100, 1100, 2000, 'DAYS_30_89', 5)
            """.trimIndent(),
        )

        // Perform soft delete (30-day retention)
        val now = 2000L
        val purgeAfter = now + (30L * 86400000L)
        db.execSQL(
            "UPDATE entries SET deleted_at = ?, purge_after = ? WHERE id = 'entry-soft-delete'",
            arrayOf(now, purgeAfter),
        )

        // All child rows remain 100% intact
        assertEquals(1, countRows(db, "entry_observations", "entry_id = 'entry-soft-delete'"))
        assertEquals(1, countRows(db, "returns", "entry_id = 'entry-soft-delete'"))
        assertEquals(1, countRows(db, "entries", "deleted_at IS NOT NULL"))
    }

    private fun seedSchema1Database(file: File) {
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            androidx.sqlite.db.SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(file.absolutePath)
                .callback(object : androidx.sqlite.db.SupportSQLiteOpenHelper.Callback(1) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL(
                            """
                            CREATE TABLE IF NOT EXISTS `entries` (
                                `id` TEXT NOT NULL,
                                `created_at` INTEGER NOT NULL,
                                `original_created_at` INTEGER NOT NULL,
                                `original_time_zone` TEXT,
                                `updated_at` INTEGER NOT NULL,
                                `source` TEXT NOT NULL,
                                `content_envelope` BLOB NOT NULL,
                                `content_format` TEXT NOT NULL,
                                `return_mode` TEXT NOT NULL,
                                `deleted_at` INTEGER,
                                `purge_after` INTEGER,
                                `schema_version` INTEGER NOT NULL,
                                PRIMARY KEY(`id`)
                            )
                            """.trimIndent(),
                        )
                        db.execSQL(
                            """
                            CREATE TABLE IF NOT EXISTS `drafts` (
                                `id` TEXT NOT NULL,
                                `singleton_slot` INTEGER NOT NULL,
                                `updated_at` INTEGER NOT NULL,
                                `content_envelope` BLOB NOT NULL,
                                `content_format` TEXT NOT NULL,
                                `schema_version` INTEGER NOT NULL,
                                PRIMARY KEY(`singleton_slot`)
                            )
                            """.trimIndent(),
                        )
                        db.execSQL(
                            """
                            CREATE TABLE IF NOT EXISTS `app_settings` (
                                `id` INTEGER NOT NULL,
                                `return_consent_state` TEXT NOT NULL,
                                `returns_paused_at` INTEGER,
                                `app_lock_mode` TEXT NOT NULL,
                                `privacy_cover_enabled` INTEGER NOT NULL,
                                `analytics_enabled` INTEGER NOT NULL,
                                `schema_version` INTEGER NOT NULL,
                                PRIMARY KEY(`id`)
                            )
                            """.trimIndent(),
                        )
                        for (i in 1..5) {
                            db.execSQL(
                                """
                                INSERT INTO entries VALUES ('entry-$i', 1000, 1000, 'UTC', 1000,
                                  'NATIVE', X'0102', 'PLAIN_TEXT', 'ELIGIBLE', NULL, NULL, 1)
                                """.trimIndent(),
                            )
                        }
                        db.execSQL("INSERT INTO drafts VALUES ('draft-1', 1, 1000, X'AA', 'PLAIN_TEXT', 1)")
                        db.execSQL("INSERT INTO app_settings VALUES (1, 'ENABLED', NULL, 'OPTIONAL', 1, 0, 1)")
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build(),
        )
        helper.writableDatabase.close()
    }

    private fun getTableNames(db: SupportSQLiteDatabase): Set<String> =
        db.query("SELECT name FROM sqlite_master WHERE type='table'").use { cursor ->
            buildSet {
                while (cursor.moveToNext()) {
                    add(cursor.getString(0))
                }
            }
        }

    private fun getColumnNames(db: SupportSQLiteDatabase, table: String): Set<String> =
        db.query("PRAGMA table_info($table)").use { cursor ->
            buildSet {
                while (cursor.moveToNext()) {
                    add(cursor.getString(1))
                }
            }
        }

    private fun countRows(db: SupportSQLiteDatabase, table: String, where: String? = null): Int =
        db.query("SELECT COUNT(*) FROM $table${if (where != null) " WHERE $where" else ""}").use { cursor ->
            cursor.moveToFirst()
            cursor.getInt(0)
        }
}
