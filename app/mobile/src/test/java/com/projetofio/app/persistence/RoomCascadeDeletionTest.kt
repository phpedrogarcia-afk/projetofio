package com.projetofio.app.persistence

import android.content.Context
import androidx.room.Room
import com.projetofio.app.crypto.AesGcmContentCipher
import com.projetofio.app.crypto.ContentKeyProvider
import com.projetofio.app.domain.AgeBucket
import com.projetofio.app.domain.Draft
import com.projetofio.app.domain.Entry
import com.projetofio.app.domain.EntryObservation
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
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Invariant I-06 & Room Contract:
 * Asserts SQLite cascade deletion across entries, observations, and returns,
 * as well as accurate encryptedRecordCount tracking across the entire lifecycle.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class RoomCascadeDeletionTest {
    private lateinit var database: FioDatabase
    private lateinit var repository: RoomFioRepository
    private val clock = Clock.fixed(Instant.parse("2026-08-15T12:00:00Z"), ZoneOffset.UTC)
    private val now = clock.instant()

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
    fun permanentPurgeCascadesObservationsAndReturnsAndDecrementsEncryptedRecordCount() = runBlocking {
        // Initial state: empty database has 0 encrypted records
        assertEquals(0, database.fioDao().encryptedRecordCount())

        // 1. Insert entry -> count becomes 1
        val entry = Entry(
            id = "entry-cascade-1",
            createdAt = now,
            originalCreatedAt = now,
            originalTimeZone = "UTC",
            updatedAt = now,
            content = "Nota para teste de deleção permanente e cascata",
        )
        repository.insertEntryAndClearDraft(entry)
        assertEquals(1, database.fioDao().encryptedRecordCount())

        // 2. Add observations -> count increments with each observation
        val obs1 = EntryObservation(
            id = "obs-1",
            entryId = entry.id,
            createdAt = now.plusSeconds(10),
            content = "Primeira observação de retorno",
        )
        val obs2 = EntryObservation(
            id = "obs-2",
            entryId = entry.id,
            createdAt = now.plusSeconds(20),
            content = "Segunda observação de retorno",
        )
        repository.addObservation(obs1)
        repository.addObservation(obs2)
        assertEquals(3, database.fioDao().encryptedRecordCount())
        assertEquals(2, repository.loadObservations(entry.id).size)

        // 3. Add a return attempt
        repository.insertReturnIfNoPending(
            ReturnAttempt(
                id = "return-1",
                entryId = entry.id,
                state = ReturnState.SCHEDULED,
                createdAt = now,
                windowStart = now,
                windowEnd = now.plusSeconds(3600),
                ageBucket = AgeBucket.DAYS_30_89,
            ),
        )
        assertEquals(1, database.fioDao().loadReturnsForEntry(entry.id).size)

        // 4. Save a draft -> encryptedRecordCount becomes 4
        repository.saveDraft(Draft("draft-1", now, "Rascunho independente"))
        assertEquals(4, database.fioDao().encryptedRecordCount())

        // 5. Attempting to permanently purge an active entry MUST fail closed (IllegalStateException)
        try {
            repository.purgeEntry(entry.id)
            fail("Expected IllegalStateException when purging active entry")
        } catch (e: IllegalStateException) {
            assertTrue(e.message?.contains("Only a deleted entry can be permanently purged") == true)
        }

        // 6. Soft delete entry to trash
        val deletedAt = now.toEpochMilli()
        val purgeAfter = now.plusSeconds(30L * 86400).toEpochMilli()
        repository.deleteEntry(entry.id, deletedAt, purgeAfter)

        // Encrypted record count remains 4 while in trash
        assertEquals(4, database.fioDao().encryptedRecordCount())

        // 7. Permanently purge the entry
        repository.purgeEntry(entry.id)

        // Observations and Returns must be completely cascaded and deleted by SQLite
        assertEquals(0, repository.loadObservations(entry.id).size)
        assertEquals(0, database.fioDao().loadReturnsForEntry(entry.id).size)

        // Only the draft remains encrypted -> count must be exactly 1
        assertEquals(1, database.fioDao().encryptedRecordCount())

        // 8. Clear draft -> count returns to 0
        repository.clearDraft()
        assertEquals(0, database.fioDao().encryptedRecordCount())
    }

    @Test
    fun purgeExpiredCascadesChildObservationsOfExpiredDeletedEntries() = runBlocking {
        // Entry 1: expired soft-delete (purgeAfter in the past)
        val expiredEntry = Entry(
            id = "expired-entry",
            createdAt = now.minusSeconds(100000),
            originalCreatedAt = now.minusSeconds(100000),
            originalTimeZone = "UTC",
            updatedAt = now.minusSeconds(50000),
            content = "Nota expirada da lixeira",
            deletedAt = now.minusSeconds(50000),
            purgeAfter = now.minusSeconds(1000),
        )
        // Entry 2: recent soft-delete (purgeAfter in future)
        val recentEntry = Entry(
            id = "recent-entry",
            createdAt = now.minusSeconds(10000),
            originalCreatedAt = now.minusSeconds(10000),
            originalTimeZone = "UTC",
            updatedAt = now.minusSeconds(5000),
            content = "Nota recente na lixeira",
            deletedAt = now.minusSeconds(5000),
            purgeAfter = now.plusSeconds(100000),
        )

        repository.insertEntryAndClearDraft(expiredEntry)
        repository.insertEntryAndClearDraft(recentEntry)

        val obsExpired = EntryObservation("obs-exp", expiredEntry.id, now, "Obs expirada")
        val obsRecent = EntryObservation("obs-rec", recentEntry.id, now, "Obs recente")
        repository.addObservation(obsExpired)
        repository.addObservation(obsRecent)

        assertEquals(4, database.fioDao().encryptedRecordCount())

        // Purge expired entries at current time
        val purgedCount = repository.purgeExpired(now.toEpochMilli())
        assertEquals(1, purgedCount)

        // Expired entry and its observation cascaded away
        assertEquals(0, repository.loadObservations(expiredEntry.id).size)

        // Recent entry and its observation remain
        assertEquals(1, repository.loadObservations(recentEntry.id).size)
        assertEquals(2, database.fioDao().encryptedRecordCount()) // recentEntry + obsRecent
    }

    @Test
    fun recoveringSoftDeletedEntryPreservesObservationsIntact() = runBlocking {
        val entry = Entry(
            id = "recoverable-entry",
            createdAt = now,
            originalCreatedAt = now,
            originalTimeZone = "UTC",
            updatedAt = now,
            content = "Nota com observações a recuperar",
        )
        repository.insertEntryAndClearDraft(entry)
        val obs = EntryObservation("obs-rec-1", entry.id, now.plusSeconds(1), "Nota de devolução intacta")
        repository.addObservation(obs)

        assertEquals(2, database.fioDao().encryptedRecordCount())

        // Soft delete
        repository.deleteEntry(entry.id, now.toEpochMilli(), now.plusSeconds(86400).toEpochMilli())
        assertEquals(0, repository.observeActiveEntries().first().size)
        assertEquals(1, repository.observeDeletedEntries().first().size)

        // Recover
        repository.recoverEntry(entry.id)
        assertEquals(1, repository.observeActiveEntries().first().size)
        assertEquals(0, repository.observeDeletedEntries().first().size)

        // Observations remain fully intact and readable
        val loaded = repository.loadObservations(entry.id)
        assertEquals(1, loaded.size)
        assertEquals("Nota de devolução intacta", loaded[0].content)
        assertEquals(2, database.fioDao().encryptedRecordCount())
    }

    private class FixedProvider(private val key: SecretKey) : ContentKeyProvider {
        override fun keyForEncryption(): SecretKey = key
        override fun keyForDecryption(): SecretKey = key
    }
}
