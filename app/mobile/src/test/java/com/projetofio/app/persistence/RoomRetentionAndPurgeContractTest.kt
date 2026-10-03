package com.projetofio.app.persistence

import androidx.room.Database
import androidx.room.Room
import androidx.room.migration.Migration
import com.projetofio.app.crypto.AesGcmContentCipher
import com.projetofio.app.crypto.ContentKeyProvider
import com.projetofio.app.domain.AgeBucket
import com.projetofio.app.domain.Draft
import com.projetofio.app.domain.Entry
import com.projetofio.app.domain.EntryObservation
import com.projetofio.app.domain.RECENTLY_DELETED_RETENTION_DAYS
import com.projetofio.app.domain.ReturnAttempt
import com.projetofio.app.domain.ReturnState
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Invariant I-06 & Room Schema Contract:
 * Verifies Room schema version 5, sequential migration chains, 30-day retention
 * window calculation, ephemeral expiration grace period, and SQLite cascade deletion
 * safety under concurrent retention states.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class RoomRetentionAndPurgeContractTest {

    private lateinit var database: FioDatabase
    private lateinit var repository: RoomFioRepository
    private val clock = Clock.fixed(Instant.parse("2026-10-03T12:00:00Z"), ZoneOffset.UTC)
    private val now = clock.instant()
    private val nowMillis = now.toEpochMilli()

    @Before
    fun setUp() {
        val context = RuntimeEnvironment.getApplication()
        database = Room.inMemoryDatabaseBuilder(context, FioDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val key = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()
        val cipher = AesGcmContentCipher(FixedProvider(key))
        repository = RoomFioRepository(database.fioDao(), cipher, clock)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun roomMigrationsSequenceAndVersionsContract() {
        val migrations: List<Migration> = listOf(
            MIGRATION_1_2,
            MIGRATION_2_3,
            MIGRATION_3_4,
            MIGRATION_4_5,
        )

        assertEquals("MIGRATION_1_2 startVersion must be 1", 1, MIGRATION_1_2.startVersion)
        assertEquals("MIGRATION_1_2 endVersion must be 2", 2, MIGRATION_1_2.endVersion)

        assertEquals("MIGRATION_2_3 startVersion must be 2", 2, MIGRATION_2_3.startVersion)
        assertEquals("MIGRATION_2_3 endVersion must be 3", 3, MIGRATION_2_3.endVersion)

        assertEquals("MIGRATION_3_4 startVersion must be 3", 3, MIGRATION_3_4.startVersion)
        assertEquals("MIGRATION_3_4 endVersion must be 4", 4, MIGRATION_3_4.endVersion)

        assertEquals("MIGRATION_4_5 startVersion must be 4", 4, MIGRATION_4_5.startVersion)
        assertEquals("MIGRATION_4_5 endVersion must be 5", 5, MIGRATION_4_5.endVersion)

        // Verify strictly sequential contiguous migration chain from 1 to 5
        for (i in 0 until migrations.size - 1) {
            assertEquals(
                "Migration chain gap between index $i and ${i + 1}",
                migrations[i].endVersion,
                migrations[i + 1].startVersion,
            )
        }
        assertEquals("Chain must start at version 1", 1, migrations.first().startVersion)
        assertEquals("Chain must end at database version 5", 5, migrations.last().endVersion)
    }

    @Test
    fun databaseVersionAndEntityClassSetContract() {
        val dbVersion = database.openHelper.readableDatabase.version
        assertEquals("Database version must be 5", 5, dbVersion)

        val cursor = database.openHelper.readableDatabase.query("SELECT name FROM sqlite_master WHERE type='table'")
        val tables = mutableSetOf<String>()
        while (cursor.moveToNext()) {
            tables.add(cursor.getString(0))
        }
        cursor.close()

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
            assertTrue("Database must contain table $table", tables.contains(table))
        }

        assertNotNull("Database must provide FioDao instance", database.fioDao())
    }

    @Test
    fun purgeRetentionThresholdCalculationContract() = runBlocking {
        assertEquals("Invariant I-06 retention days must be 30", 30L, RECENTLY_DELETED_RETENTION_DAYS)
        val expectedRetentionMillis = 30L * 86_400_000L
        assertEquals(2_592_000_000L, expectedRetentionMillis)

        val entryFuturePurge = Entry(
            id = "entry-future-purge",
            createdAt = now,
            originalCreatedAt = now,
            originalTimeZone = "UTC",
            updatedAt = now,
            content = "Nota com retenção ativa de 30 dias",
        )
        val entryPastPurge = Entry(
            id = "entry-past-purge",
            createdAt = now.minusSeconds(86400 * 40),
            originalCreatedAt = now.minusSeconds(86400 * 40),
            originalTimeZone = "UTC",
            updatedAt = now.minusSeconds(86400 * 35),
            content = "Nota com período de retenção vencido",
        )

        repository.insertEntryAndClearDraft(entryFuturePurge)
        repository.insertEntryAndClearDraft(entryPastPurge)

        // Soft delete both
        val purgeAfterFuture = nowMillis + expectedRetentionMillis
        val purgeAfterPast = nowMillis - 1000L

        repository.deleteEntry(entryFuturePurge.id, nowMillis, purgeAfterFuture)
        repository.deleteEntry(entryPastPurge.id, nowMillis - (35L * 86_400_000L), purgeAfterPast)

        val deletedEntries = repository.observeDeletedEntries().first()
        assertEquals(2, deletedEntries.size)

        val retrievedFuture = deletedEntries.first { it.id == entryFuturePurge.id }
        assertEquals(nowMillis, retrievedFuture.deletedAt?.toEpochMilli())
        assertEquals(purgeAfterFuture, retrievedFuture.purgeAfter?.toEpochMilli())

        // Purge expired entries at nowMillis: only the expired one must be removed
        val purged = repository.purgeExpired(nowMillis)
        assertEquals(1, purged)

        val remainingDeleted = repository.observeDeletedEntries().first()
        assertEquals(1, remainingDeleted.size)
        assertEquals(entryFuturePurge.id, remainingDeleted[0].id)
    }

    @Test
    fun ephemeralExpirationThresholdAndPurgeDelayContract() = runBlocking {
        // 1. Regular active entry (no expiration)
        val nonEphemeral = Entry(
            id = "entry-non-ephemeral",
            createdAt = now,
            originalCreatedAt = now,
            originalTimeZone = "UTC",
            updatedAt = now,
            content = "Nota permanente viva",
            expiresAt = null,
        )
        // 2. Ephemeral entry with future expiration
        val validEphemeral = Entry(
            id = "entry-ephemeral-valid",
            createdAt = now,
            originalCreatedAt = now,
            originalTimeZone = "UTC",
            updatedAt = now,
            content = "Nota efêmera válida",
            expiresAt = now.plusSeconds(3600),
        )
        // 3. Ephemeral entry whose expiration passed 1 second ago
        val expiredEphemeral = Entry(
            id = "entry-ephemeral-expired",
            createdAt = now.minusSeconds(7200),
            originalCreatedAt = now.minusSeconds(7200),
            originalTimeZone = "UTC",
            updatedAt = now.minusSeconds(7200),
            content = "Nota efêmera expirada",
            expiresAt = now.minusSeconds(1),
        )

        repository.insertEntryAndClearDraft(nonEphemeral)
        repository.insertEntryAndClearDraft(validEphemeral)
        repository.insertEntryAndClearDraft(expiredEphemeral)

        assertEquals(3, repository.observeActiveEntries().first().size)
        assertEquals(0, repository.observeDeletedEntries().first().size)

        // Process expired ephemeral entries at nowMillis
        val trashedCount = repository.processExpiredEphemeralEntries(nowMillis)
        assertEquals(1, trashedCount)

        // Active list must preserve non-ephemeral and valid ephemeral
        val activeEntries = repository.observeActiveEntries().first()
        assertEquals(2, activeEntries.size)
        assertTrue(activeEntries.any { it.id == nonEphemeral.id })
        assertTrue(activeEntries.any { it.id == validEphemeral.id })

        // Deleted list must contain the expired entry with exactly 30 days retention
        val deletedEntries = repository.observeDeletedEntries().first()
        assertEquals(1, deletedEntries.size)
        val trashed = deletedEntries[0]
        assertEquals(expiredEphemeral.id, trashed.id)
        assertEquals(nowMillis, trashed.deletedAt?.toEpochMilli())
        val expectedPurgeAfter = nowMillis + (RECENTLY_DELETED_RETENTION_DAYS * 86_400_000L)
        assertEquals(expectedPurgeAfter, trashed.purgeAfter?.toEpochMilli())
    }

    @Test
    fun cascadeDeletionSafetyContractUnderConcurrentRetention() = runBlocking {
        // Entry A: active entry with 2 observations and 1 return
        val entryA = Entry(
            id = "entry-A-active",
            createdAt = now,
            originalCreatedAt = now,
            originalTimeZone = "UTC",
            updatedAt = now,
            content = "Nota ativa A",
        )
        // Entry B: expired deleted entry with 1 observation and 1 return
        val entryB = Entry(
            id = "entry-B-expired-deleted",
            createdAt = now.minusSeconds(86400 * 40),
            originalCreatedAt = now.minusSeconds(86400 * 40),
            originalTimeZone = "UTC",
            updatedAt = now.minusSeconds(86400 * 40),
            content = "Nota expirada B",
            deletedAt = now.minusSeconds(86400 * 35),
            purgeAfter = now.minusSeconds(86400 * 5),
        )
        // Entry C: unexpired deleted entry with 1 observation and 1 return
        val entryC = Entry(
            id = "entry-C-unexpired-deleted",
            createdAt = now.minusSeconds(86400 * 5),
            originalCreatedAt = now.minusSeconds(86400 * 5),
            originalTimeZone = "UTC",
            updatedAt = now.minusSeconds(86400 * 5),
            content = "Nota lixeira recente C",
            deletedAt = now.minusSeconds(86400 * 2),
            purgeAfter = now.plusSeconds(86400 * 28),
        )

        repository.insertEntryAndClearDraft(entryA)
        repository.insertEntryAndClearDraft(entryB)
        repository.insertEntryAndClearDraft(entryC)

        // Add observations
        val obsA1 = EntryObservation("obs-A1", entryA.id, now, "Obs A1")
        val obsA2 = EntryObservation("obs-A2", entryA.id, now.plusSeconds(1), "Obs A2")
        val obsB = EntryObservation("obs-B", entryB.id, now, "Obs B")
        val obsC = EntryObservation("obs-C", entryC.id, now, "Obs C")
        repository.addObservation(obsA1)
        repository.addObservation(obsA2)
        repository.addObservation(obsB)
        repository.addObservation(obsC)

        // Add returns
        // Add returns: Entry B had a dismissed return, Entry C had an opened return,
        // and Entry A has a scheduled pending return (respecting the single pending return invariant)
        assertTrue(
            repository.insertReturnIfNoPending(
                ReturnAttempt(
                    id = "ret-B",
                    entryId = entryB.id,
                    state = ReturnState.DISMISSED,
                    createdAt = now.minusSeconds(86400 * 36),
                    windowStart = now.minusSeconds(86400 * 36),
                    windowEnd = now.minusSeconds(86400 * 35),
                    dismissedAt = now.minusSeconds(86400 * 35),
                    ageBucket = AgeBucket.DAYS_30_89,
                ),
            ),
        )
        assertTrue(
            repository.insertReturnIfNoPending(
                ReturnAttempt(
                    id = "ret-C",
                    entryId = entryC.id,
                    state = ReturnState.OPENED,
                    createdAt = now.minusSeconds(86400 * 3),
                    windowStart = now.minusSeconds(86400 * 3),
                    windowEnd = now.minusSeconds(86400 * 2),
                    openedAt = now.minusSeconds(86400 * 2),
                    ageBucket = AgeBucket.DAYS_30_89,
                ),
            ),
        )
        assertTrue(
            repository.insertReturnIfNoPending(
                ReturnAttempt(
                    id = "ret-A",
                    entryId = entryA.id,
                    state = ReturnState.SCHEDULED,
                    createdAt = now,
                    windowStart = now,
                    windowEnd = now.plusSeconds(3600),
                    scheduledAt = now,
                    ageBucket = AgeBucket.DAYS_30_89,
                ),
            ),
        )

        // 3 entries + 4 observations = 7 encrypted records
        assertEquals(7, database.fioDao().encryptedRecordCount())

        // 1. Purge expired: only entry B should be removed
        val purgedCount = repository.purgeExpired(nowMillis)
        assertEquals(1, purgedCount)

        // Entry B's observation and return cascaded
        assertEquals(0, repository.loadObservations(entryB.id).size)
        assertEquals(0, database.fioDao().loadReturnsForEntry(entryB.id).size)

        // Entry A and C must be intact
        assertEquals(2, repository.loadObservations(entryA.id).size)
        assertEquals(1, database.fioDao().loadReturnsForEntry(entryA.id).size)
        assertEquals(1, repository.loadObservations(entryC.id).size)
        assertEquals(1, database.fioDao().loadReturnsForEntry(entryC.id).size)

        // Encrypted count: Entry A, Entry C, obsA1, obsA2, obsC = 5
        assertEquals(5, database.fioDao().encryptedRecordCount())

        // 2. Recover Entry C
        repository.recoverEntry(entryC.id)
        val recovered = repository.findEntry(entryC.id)
        assertNotNull(recovered)
        assertNull(recovered?.deletedAt)
        assertNull(recovered?.purgeAfter)
        assertEquals(2, repository.observeActiveEntries().first().size)
        assertEquals(0, repository.observeDeletedEntries().first().size)

        // Entry C observations and returns still intact
        assertEquals(1, repository.loadObservations(entryC.id).size)
        assertEquals(1, database.fioDao().loadReturnsForEntry(entryC.id).size)

        // 3. Purging active entry A directly fails closed
        try {
            repository.purgeEntry(entryA.id)
            fail("Expected IllegalStateException when purging active entry")
        } catch (e: IllegalStateException) {
            assertTrue(e.message?.contains("Only a deleted entry can be permanently purged") == true)
        }

        // 4. Soft-delete entry A and permanently purge
        repository.deleteEntry(entryA.id, nowMillis, nowMillis + 86400000L)
        repository.purgeEntry(entryA.id)

        // Entry A and its observations/returns cascaded away
        assertEquals(0, repository.loadObservations(entryA.id).size)
        assertEquals(0, database.fioDao().loadReturnsForEntry(entryA.id).size)

        // Only Entry C and obsC remain -> count 2
        assertEquals(2, database.fioDao().encryptedRecordCount())
        assertEquals(1, repository.observeActiveEntries().first().size)
        assertEquals(entryC.id, repository.observeActiveEntries().first()[0].id)
    }

    private class FixedProvider(private val key: SecretKey) : ContentKeyProvider {
        override fun keyForEncryption(): SecretKey = key
        override fun keyForDecryption(): SecretKey = key
    }
}
