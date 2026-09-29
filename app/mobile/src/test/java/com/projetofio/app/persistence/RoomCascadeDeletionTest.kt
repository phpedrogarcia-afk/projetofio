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

    @Test
    fun processExpiredEphemeralEntriesMovesExpiredEntriesToTrashWithThirtyDaysRetention() = runBlocking {
        val expiredEntry = Entry(
            id = "ephemeral-past",
            createdAt = now.minusSeconds(7200),
            originalCreatedAt = now.minusSeconds(7200),
            originalTimeZone = "UTC",
            updatedAt = now.minusSeconds(7200),
            content = "Nota efêmera com validade esgotada",
            expiresAt = now.minusSeconds(3600),
        )
        val activeEntry = Entry(
            id = "ephemeral-future",
            createdAt = now,
            originalCreatedAt = now,
            originalTimeZone = "UTC",
            updatedAt = now,
            content = "Nota efêmera ainda ativa",
            expiresAt = now.plusSeconds(86400 * 7),
        )
        repository.insertEntryAndClearDraft(expiredEntry)
        repository.insertEntryAndClearDraft(activeEntry)

        assertEquals(2, repository.observeActiveEntries().first().size)
        assertEquals(0, repository.observeDeletedEntries().first().size)

        // Process expired entries at now
        val trashedCount = repository.processExpiredEphemeralEntries(now.toEpochMilli())
        assertEquals(1, trashedCount)

        // Active list now contains only the non-expired entry
        val activeList = repository.observeActiveEntries().first()
        assertEquals(1, activeList.size)
        assertEquals("ephemeral-future", activeList[0].id)

        // Deleted list now contains the expired entry with 30-day retention
        val deletedList = repository.observeDeletedEntries().first()
        assertEquals(1, deletedList.size)
        assertEquals("ephemeral-past", deletedList[0].id)
        assertEquals(now, deletedList[0].deletedAt)
        assertEquals(now.plusSeconds(30L * 86400), deletedList[0].purgeAfter)
    }

    @Test
    fun lockEntrySetsLockedUntilAndPreservesEncryptedContent() = runBlocking {
        val entry = Entry(
            id = "entry-to-lock",
            createdAt = now,
            originalCreatedAt = now,
            originalTimeZone = "UTC",
            updatedAt = now,
            content = "Segredo antes do lacre temporal",
        )
        repository.insertEntryAndClearDraft(entry)

        val lockUntil = now.plusSeconds(86400 * 30)
        repository.lockEntry(entry.id, lockUntil.toEpochMilli())

        val found = repository.findEntry(entry.id)
        assertEquals(lockUntil, found?.lockedUntil)
        assertEquals("Segredo antes do lacre temporal", found?.content)
        assertEquals(1, database.fioDao().encryptedRecordCount())
    }

    @Test
    fun setFavoriteAndSetPinnedUpdateFlagsWithoutCorruptingEncryptedContent() = runBlocking {
        val entry = Entry(
            id = "entry-flags",
            createdAt = now,
            originalCreatedAt = now,
            originalTimeZone = "UTC",
            updatedAt = now,
            content = "Palavras exatas preservadas com flags",
            isFavorite = false,
            isPinned = false,
        )
        repository.insertEntryAndClearDraft(entry)

        repository.setFavorite(entry.id, true)
        repository.setPinned(entry.id, true)

        val updated = repository.findEntry(entry.id)
        assertEquals(true, updated?.isFavorite)
        assertEquals(true, updated?.isPinned)
        assertEquals("Palavras exatas preservadas com flags", updated?.content)
    }

    @Test
    fun updateEntryUpdatesContentAndPreservesMetadata() = runBlocking {
        val original = Entry(
            id = "entry-edit",
            createdAt = now.minusSeconds(100),
            originalCreatedAt = now.minusSeconds(100),
            originalTimeZone = "America/Sao_Paulo",
            updatedAt = now.minusSeconds(100),
            content = "Texto antes da edição",
            isFavorite = true,
            isPinned = true,
        )
        repository.insertEntryAndClearDraft(original)

        val edited = original.copy(
            content = "Texto após edição cuidadosa",
            updatedAt = now,
        )
        repository.updateEntry(edited)

        val retrieved = repository.findEntry(original.id)
        assertEquals("Texto após edição cuidadosa", retrieved?.content)
        assertEquals(original.createdAt, retrieved?.createdAt)
        assertEquals(original.originalCreatedAt, retrieved?.originalCreatedAt)
        assertEquals("America/Sao_Paulo", retrieved?.originalTimeZone)
        assertEquals(true, retrieved?.isFavorite)
        assertEquals(true, retrieved?.isPinned)
        assertEquals(now, retrieved?.updatedAt)
    }


    private class FixedProvider(private val key: SecretKey) : ContentKeyProvider {
        override fun keyForEncryption(): SecretKey = key
        override fun keyForDecryption(): SecretKey = key
    }
}
