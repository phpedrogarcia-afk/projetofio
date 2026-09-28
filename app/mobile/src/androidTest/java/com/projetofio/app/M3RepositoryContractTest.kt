package com.projetofio.app

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.projetofio.app.crypto.AesGcmContentCipher
import com.projetofio.app.crypto.ContentKeyProvider
import com.projetofio.app.domain.AgeBucket
import com.projetofio.app.domain.Entry
import com.projetofio.app.domain.EntrySource
import com.projetofio.app.domain.AppSettings
import com.projetofio.app.domain.Draft
import com.projetofio.app.domain.EntryObservation
import com.projetofio.app.domain.ImportBatch
import com.projetofio.app.domain.ImportBatchStatus
import com.projetofio.app.domain.ImportCommit
import com.projetofio.app.domain.ImportSource
import com.projetofio.app.domain.ReturnAttempt
import com.projetofio.app.domain.ReturnState
import com.projetofio.app.persistence.FioDatabase
import com.projetofio.app.persistence.RoomFioRepository
import java.time.Clock
import java.time.Instant
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class M3RepositoryContractTest {
    private lateinit var database: FioDatabase
    private lateinit var repository: RoomFioRepository
    private val committedAt = Instant.parse("2026-08-13T15:00:00Z")

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, FioDatabase::class.java).allowMainThreadQueries().build()
        val key = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()
        repository = RoomFioRepository(database.fioDao(), AesGcmContentCipher(FixedProvider(key)), Clock.systemUTC())
    }

    @After
    fun close() = database.close()

    @Test
    fun atomicCommitEncryptsProvenanceAndRollbackPreservesEditedEntry() = runBlocking {
        val batch = ImportBatch(
            id = "synthetic-batch",
            source = ImportSource.TEXT,
            startedAt = committedAt.minusSeconds(1),
            committedAt = committedAt,
            status = ImportBatchStatus.COMMITTED,
            sourceFileName = "private-synthetic-name.txt",
            parsedCount = 2,
            importedCount = 2,
            duplicateCount = 0,
            failedCount = 0,
            parserVersion = "local-import-v1",
        )
        val first = imported("first", "primeiro texto", "fingerprint-one")
        val second = imported("second", "segundo texto", "fingerprint-two")
        repository.commitImport(ImportCommit(batch, listOf(first, second)))
        repository.insertReturnIfNoPending(
            ReturnAttempt(
                id = "opaque-return",
                entryId = first.id,
                state = ReturnState.SCHEDULED,
                createdAt = committedAt,
                windowStart = committedAt,
                windowEnd = committedAt.plusSeconds(3600),
                ageBucket = AgeBucket.DAYS_30_89,
            ),
        )
        repository.updateEntry(second.copy(content = "edição posterior", updatedAt = committedAt.plusSeconds(10)))

        val result = repository.rollbackImport(
            batch.id,
            committedAt.plusSeconds(20).toEpochMilli(),
            committedAt.plusSeconds(20 + 30L * 86_400).toEpochMilli(),
        )

        assertEquals(listOf(first.id), result.rolledBackEntryIds)
        assertEquals(listOf("opaque-return"), result.cancelledReturnIds)
        assertEquals(1, result.editedExcludedCount)
        assertEquals("edição posterior", repository.observeActiveEntries().first().single().content)
        assertEquals(first.id, repository.observeDeletedEntries().first().single().id)

        val sql = database.openHelper.readableDatabase
        sql.query("SELECT hex(source_file_name_envelope) FROM import_batches WHERE id = ?", arrayOf(batch.id)).use {
            it.moveToFirst()
            assertFalse(it.getString(0).contains("private-synthetic-name"))
        }
        sql.query("SELECT hex(import_fingerprint_envelope) FROM entries WHERE id = ?", arrayOf(first.id)).use {
            it.moveToFirst()
            assertFalse(it.getString(0).contains("fingerprint-one"))
        }
    }

    @Test
    fun recoveringExpiredEphemeralEntryClearsExpiresAtInRealRoomDatabase() = runBlocking {
        val now = committedAt.toEpochMilli()
        val expiredAt = committedAt.minusSeconds(3600)
        val entry = Entry(
            id = "ephemeral-1",
            createdAt = committedAt,
            originalCreatedAt = committedAt,
            originalTimeZone = "Z",
            updatedAt = committedAt,
            content = "conteúdo efêmero",
            expiresAt = expiredAt,
        )
        repository.insertEntryAndClearDraft(entry)

        // 1. Process expiration in real Room
        val count = repository.processExpiredEphemeralEntries(now)
        assertEquals(1, count)
        assertEquals(0, repository.observeActiveEntries().first().size)
        assertEquals(1, repository.observeDeletedEntries().first().size)

        // 2. Recover entry from trash
        repository.recoverEntry(entry.id)

        // 3. Confirm entry is active and expiresAt is cleared to null
        val active = repository.observeActiveEntries().first()
        assertEquals(1, active.size)
        assertEquals(null, active[0].expiresAt)
        assertEquals(null, active[0].deletedAt)

        // 4. Second expiration run must not re-trash the entry
        val secondCount = repository.processExpiredEphemeralEntries(now + 1000)
        assertEquals(0, secondCount)
        assertEquals(1, repository.observeActiveEntries().first().size)
    }

    @Test
    fun permanentPurgeCascadesObservationsAndReturnsAndDecrementsEncryptedRecordCount() = runBlocking {
        // Initial state: empty database has 0 encrypted records
        assertEquals(0, database.fioDao().encryptedRecordCount())

        val entry = Entry(
            id = "cascade-entry-1",
            createdAt = committedAt,
            originalCreatedAt = committedAt,
            originalTimeZone = "Z",
            updatedAt = committedAt,
            content = "Entry destined for cascade purge test",
        )
        repository.insertEntryAndClearDraft(entry)
        assertEquals(1, database.fioDao().encryptedRecordCount())

        val obs = EntryObservation(
            id = "cascade-obs-1",
            entryId = entry.id,
            createdAt = committedAt.plusSeconds(60),
            content = "Nota de retorno vinculada",
        )
        repository.addObservation(obs)
        assertEquals(2, database.fioDao().encryptedRecordCount())
        assertEquals(1, repository.loadObservations(entry.id).size)

        repository.insertReturnIfNoPending(
            ReturnAttempt(
                id = "cascade-return-1",
                entryId = entry.id,
                state = ReturnState.SCHEDULED,
                createdAt = committedAt,
                windowStart = committedAt,
                windowEnd = committedAt.plusSeconds(3600),
                ageBucket = AgeBucket.DAYS_30_89,
            ),
        )
        assertEquals(1, database.fioDao().loadReturnsForEntry(entry.id).size)

        // Cannot purge active entry directly (fail-closed)
        try {
            repository.purgeEntry(entry.id)
            fail("Expected IllegalStateException when purging active entry")
        } catch (e: IllegalStateException) {
            assertTrue(e.message?.contains("Only a deleted entry can be permanently purged") == true)
        }

        // Soft delete first
        val now = committedAt.toEpochMilli()
        val purgeAfter = committedAt.plusSeconds(30L * 86400).toEpochMilli()
        repository.deleteEntry(entry.id, now, purgeAfter)

        // Still encrypted records exist while in trash
        assertEquals(2, database.fioDao().encryptedRecordCount())

        // Permanently purge
        repository.purgeEntry(entry.id)

        // Confirm entry, observations, and returns are permanently gone via CASCADE
        assertEquals(0, repository.loadObservations(entry.id).size)
        assertEquals(0, database.fioDao().loadReturnsForEntry(entry.id).size)
        assertEquals(0, database.fioDao().encryptedRecordCount())
    }

    @Test
    fun favoriteAndPinnedTogglesPersistAndReflectInFlow() = runBlocking {
        val entry = Entry(
            id = "toggle-fav-pin-entry",
            createdAt = committedAt,
            originalCreatedAt = committedAt,
            originalTimeZone = "Z",
            updatedAt = committedAt,
            content = "Nota para teste de favorito e pin",
            isFavorite = false,
            isPinned = false,
        )
        repository.insertEntryAndClearDraft(entry)

        // Verify initial state
        var active = repository.observeActiveEntries().first().single()
        assertFalse(active.isFavorite)
        assertFalse(active.isPinned)

        // Toggle favorite
        repository.setFavorite(entry.id, true)
        active = repository.observeActiveEntries().first().single()
        assertTrue(active.isFavorite)
        assertFalse(active.isPinned)

        // Toggle pinned
        repository.setPinned(entry.id, true)
        active = repository.observeActiveEntries().first().single()
        assertTrue(active.isFavorite)
        assertTrue(active.isPinned)

        // Content ciphertext integrity preserved
        assertEquals("Nota para teste de favorito e pin", active.content)
    }

    @Test
    fun temporalLacreLockEntryStoresLockedUntilTimestamp() = runBlocking {
        val entry = Entry(
            id = "locked-entry-1",
            createdAt = committedAt,
            originalCreatedAt = committedAt,
            originalTimeZone = "Z",
            updatedAt = committedAt,
            content = "Palavras guardadas sob lacre temporal",
        )
        repository.insertEntryAndClearDraft(entry)

        val lockUntil = committedAt.plusSeconds(7 * 86400)
        repository.lockEntry(entry.id, lockUntil.toEpochMilli())

        val retrieved = repository.findEntry(entry.id)
        checkNotNull(retrieved)
        assertEquals(lockUntil, retrieved.lockedUntil)
        assertEquals("Palavras guardadas sob lacre temporal", retrieved.content)
    }

    @Test
    fun observeObservationsFlowEmitsUpdatedObservationList() = runBlocking {
        val entry = Entry(
            id = "obs-flow-entry",
            createdAt = committedAt,
            originalCreatedAt = committedAt,
            originalTimeZone = "Z",
            updatedAt = committedAt,
            content = "Entrada com observações observadas em flow",
        )
        repository.insertEntryAndClearDraft(entry)

        val obs1 = EntryObservation(
            id = "obs-flow-1",
            entryId = entry.id,
            createdAt = committedAt.plusSeconds(30),
            content = "Primeira anotação de reencontro",
        )
        val obs2 = EntryObservation(
            id = "obs-flow-2",
            entryId = entry.id,
            createdAt = committedAt.plusSeconds(60),
            content = "Segunda anotação de reflexão",
        )

        repository.addObservation(obs1)
        var observations = repository.observeObservations(entry.id).first()
        assertEquals(1, observations.size)
        assertEquals("Primeira anotação de reencontro", observations[0].content)

        repository.addObservation(obs2)
        observations = repository.observeObservations(entry.id).first()
        assertEquals(2, observations.size)
        assertEquals(listOf("obs-flow-1", "obs-flow-2"), observations.map { it.id })
    }

    @Test
    fun appSettingsDomainAndDatabaseEnforceAnalyticsFalseInvariant() = runBlocking {
        // 1. Domain invariant: AppSettings constructor rejects analyticsEnabled = true
        try {
            AppSettings(analyticsEnabled = true)
            fail("Expected IllegalArgumentException when constructing AppSettings with analyticsEnabled = true")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message?.contains("analytics") == true)
        }

        // 2. Default settings loaded into database has analytics_enabled = 0
        val loaded = repository.loadSettings()
        assertFalse(loaded.analyticsEnabled)

        // 3. Raw SQLite verification
        val sql = database.openHelper.readableDatabase
        sql.query("SELECT analytics_enabled FROM app_settings WHERE id = 1").use {
            it.moveToFirst()
            assertEquals(0, it.getInt(0))
        }
    }

    private fun imported(id: String, content: String, fingerprint: String) = Entry(
        id = id,
        createdAt = committedAt,
        originalCreatedAt = Instant.parse("2020-01-01T10:00:00Z"),
        originalTimeZone = "Z",
        updatedAt = committedAt,
        source = EntrySource.IMPORT_TEXT,
        content = content,
        importBatchId = "synthetic-batch",
        importFingerprint = fingerprint,
    )

    private class FixedProvider(private val key: SecretKey) : ContentKeyProvider {
        override fun keyForEncryption(): SecretKey = key
        override fun keyForDecryption(): SecretKey = key
    }
}
