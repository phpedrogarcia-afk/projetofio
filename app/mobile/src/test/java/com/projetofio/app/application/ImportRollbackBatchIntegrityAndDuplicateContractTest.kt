package com.projetofio.app.application

import com.projetofio.app.domain.AppSettings
import com.projetofio.app.domain.Draft
import com.projetofio.app.domain.Entry
import com.projetofio.app.domain.EntryObservation
import com.projetofio.app.domain.EntrySource
import com.projetofio.app.domain.FioRepository
import com.projetofio.app.domain.IdGenerator
import com.projetofio.app.domain.ImportBatch
import com.projetofio.app.domain.ImportBatchStatus
import com.projetofio.app.domain.ImportCommit
import com.projetofio.app.domain.ImportFingerprint
import com.projetofio.app.domain.ImportRepository
import com.projetofio.app.domain.ImportRollbackResult
import com.projetofio.app.domain.ImportSource
import com.projetofio.app.domain.LocalImportParser
import com.projetofio.app.domain.RECENTLY_DELETED_RETENTION_DAYS
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit

/**
 * Hardening contract tests for Import Batch Lifecycle, SHA-256 Fingerprint Deduplication,
 * Batch Rollback with 30-day Retention, Safeguarding of User-Edited Entries (EDITED_EXCLUDED),
 * and Return Coordination under Invariants I-01, I-06, and ADR-018.
 */
class ImportRollbackBatchIntegrityAndDuplicateContractTest {

    private val baseInstant = Instant.parse("2026-09-01T10:00:00Z")
    private val clock = Clock.fixed(baseInstant, ZoneOffset.UTC)

    @Test
    fun importFingerprintCollisionResistanceDeterminismAndDiacriticsContract() {
        val content = "Minha memória em São Paulo com café e pão na chapa 🌿"
        val instant = Instant.parse("2026-01-15T08:30:00Z")
        val zone = "America/Sao_Paulo"

        // 1. Determinism: identical parameters generate exact same 64-char hex fingerprint
        val fp1 = ImportFingerprint.compute(content, instant, zone)
        val fp2 = ImportFingerprint.compute(content, instant, zone)
        assertEquals(64, fp1.length)
        assertEquals(fp1, fp2)

        // 2. Sensitivity to single character difference
        val fpDifferentChar = ImportFingerprint.compute(content.replace("pão", "pao"), instant, zone)
        assertNotEquals(fp1, fpDifferentChar)

        // 3. Sensitivity to single whitespace difference
        val fpWhitespace = ImportFingerprint.compute("$content ", instant, zone)
        assertNotEquals(fp1, fpWhitespace)

        // 4. Sensitivity to timestamp difference (1 second)
        val fpTimestamp = ImportFingerprint.compute(content, instant.plusSeconds(1), zone)
        assertNotEquals(fp1, fpTimestamp)

        // 5. Sensitivity to timezone difference
        val fpZone = ImportFingerprint.compute(content, instant, "UTC")
        assertNotEquals(fp1, fpZone)
    }

    @Test
    fun previewDeduplicationAgainstActiveTrashAndIntraBatchCandidatesContract() = runBlocking {
        val repo = InMemoryContractImportRepository()

        // 1. Pre-existing active entry
        val activeEntry = createEntry(
            id = "entry-active",
            content = "Memória já existente no Fio",
            date = "2026-02-01T12:00:00Z",
        )
        // 2. Pre-existing soft-deleted entry in trash
        val trashedEntry = createEntry(
            id = "entry-trash",
            content = "Memória descartada na lixeira",
            date = "2026-02-02T14:00:00Z",
            deletedAt = baseInstant.minus(5, ChronoUnit.DAYS),
            purgeAfter = baseInstant.plus(25, ChronoUnit.DAYS),
        )

        repo.active.value = listOf(activeEntry)
        repo.deleted.value = listOf(trashedEntry)

        val fixture = createFixture(repo)

        // Document containing:
        // - activeEntry duplicate
        // - trashedEntry duplicate
        // - newEntryA unique
        // - newEntryA duplicated within same batch (intra-batch duplicate)
        // - newEntryB unique
        val doc = generateImportDocument(
            "Memória já existente no Fio" to "2026-02-01T12:00:00Z",
            "Memória descartada na lixeira" to "2026-02-02T14:00:00Z",
            "Nova memória única A" to "2026-02-03T16:00:00Z",
            "Nova memória única A" to "2026-02-03T16:00:00Z",
            "Nova memória única B" to "2026-02-04T18:00:00Z",
        )

        val preview = fixture.service.preview(doc, ImportSource.TEXT, "historico.txt")

        assertEquals(5, preview.items.size)
        // 2 unique new entries (A and B)
        assertEquals(2, preview.importableCount)
        // 3 duplicates: 1 active, 1 trash, 1 intra-batch second occurrence
        assertEquals(3, preview.duplicateCount)

        assertTrue("Item 0 (active) must be flagged duplicate", preview.items[0].duplicate)
        assertTrue("Item 1 (trash) must be flagged duplicate", preview.items[1].duplicate)
        assertFalse("Item 2 (new A first occurrence) must NOT be duplicate", preview.items[2].duplicate)
        assertTrue("Item 3 (new A second occurrence) must be flagged duplicate", preview.items[3].duplicate)
        assertFalse("Item 4 (new B) must NOT be duplicate", preview.items[4].duplicate)

        assertTrue("Preview with importable items can be committed", preview.canCommit)
    }

    @Test
    fun importCommitCreatesBatchAndEntriesWithImmutableFingerprintMetadataContract() = runBlocking {
        val repo = InMemoryContractImportRepository()
        val fixture = createFixture(repo)

        val doc = generateImportDocument(
            "Entrada A para importação" to "2026-03-01T10:00:00Z",
            "Entrada B para importação" to "2026-03-02T11:00:00Z",
        )

        val preview = fixture.service.preview(doc, ImportSource.TEXT, "diario.txt")
        assertEquals(2, preview.importableCount)

        // Commit import
        val batch = fixture.service.commit(preview.id)

        assertEquals(ImportBatchStatus.COMMITTED, batch.id.let { repo.loadImportBatches().first().status })
        assertEquals(2, batch.importedCount)
        assertEquals(0, batch.duplicateCount)
        assertEquals("diario.txt", batch.sourceFileName)

        val committedEntries = repo.commits.single().entries
        assertEquals(2, committedEntries.size)

        for (entry in committedEntries) {
            assertEquals(batch.id, entry.importBatchId)
            assertEquals(EntrySource.IMPORT_TEXT, entry.source)
            assertNotNull(entry.importFingerprint)
            assertEquals(baseInstant, entry.createdAt)
            assertEquals(baseInstant, entry.updatedAt)
        }

        // Return engine reconciliation must be triggered
        assertEquals(1, fixture.returns.reconcileCount)

        // Staged preview was removed: repeating commit throws IllegalArgumentException
        try {
            fixture.service.commit(preview.id)
            fail("Repeating commit on consumed preview must fail closed")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message?.contains("preview is no longer available") == true)
        }
    }

    @Test
    fun rollbackSafeguardsUserEditedEntriesWithEditedExcludedStatusContract() = runBlocking {
        val repo = InMemoryContractImportRepository()
        val fixture = createFixture(repo)

        // Commit a batch with 2 entries
        val doc = generateImportDocument(
            "Entrada intacta" to "2026-04-01T10:00:00Z",
            "Entrada que o usuário editará manualmente" to "2026-04-02T11:00:00Z",
        )
        val preview = fixture.service.preview(doc, ImportSource.TEXT, "backup.txt")
        val batch = fixture.service.commit(preview.id)

        val importedEntries = repo.commits.single().entries
        val untouchedEntry = importedEntries[0]
        val editedEntry = importedEntries[1]

        // User edits editedEntry (updatedAt changes!)
        val userModifiedTime = baseInstant.plusSeconds(3600)
        val modifiedEntry = editedEntry.copy(
            content = "Entrada que o usuário editou com suas palavras pessoais",
            updatedAt = userModifiedTime,
        )
        repo.active.value = listOf(untouchedEntry, modifiedEntry)

        // Execute rollback
        val rollbackResult = fixture.service.rollback(batch.id)

        // Invariant I-01: Untouched entry was rolled back to trash, but editedEntry was PROTECTED!
        assertEquals(listOf(untouchedEntry.id), rollbackResult.rolledBackEntryIds)
        assertEquals(1, rollbackResult.editedExcludedCount)

        // Untouched entry moved to trash with 30-day retention
        val trashed = repo.deleted.value.single()
        assertEquals(untouchedEntry.id, trashed.id)
        assertEquals(baseInstant, trashed.deletedAt)
        assertEquals(baseInstant.plus(RECENTLY_DELETED_RETENTION_DAYS, ChronoUnit.DAYS), trashed.purgeAfter)

        // Edited entry MUST remain active and untouched
        val remainingActive = repo.active.value.single()
        assertEquals(modifiedEntry.id, remainingActive.id)
        assertEquals("Entrada que o usuário editou com suas palavras pessoais", remainingActive.content)
        assertNull(remainingActive.deletedAt)

        // Return coordinator was notified and reconciled
        assertEquals(2, fixture.returns.reconcileCount) // 1 from commit, 1 from rollback
    }

    @Test
    fun rollbackIdempotencyStatusGuardAndReturnCancellationContract() = runBlocking {
        val repo = InMemoryContractImportRepository()
        val fixture = createFixture(repo)

        // 1. Rollback on non-existent batch throws fail-closed
        try {
            fixture.service.rollback("non-existent-batch")
            fail("Rollback of non-existent batch must throw IllegalArgumentException")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message?.contains("Import batch not found") == true)
        }

        // 2. Commit a valid batch
        val doc = generateImportDocument("Entrada para rollback duplo" to "2026-05-01T10:00:00Z")
        val preview = fixture.service.preview(doc, ImportSource.TEXT, "single.txt")
        val batch = fixture.service.commit(preview.id)

        // Associate a pending return with the imported entry
        val importedId = repo.commits.single().entries.single().id
        repo.pendingReturnIdsByEntry[importedId] = listOf("return-pending-123")

        // First rollback succeeds and cancels pending returns
        val result1 = fixture.service.rollback(batch.id)
        assertEquals(listOf("return-pending-123"), result1.cancelledReturnIds)
        assertEquals(listOf("return-pending-123"), fixture.returns.cancelledExternalIds)

        // Batch status is now ROLLED_BACK
        assertEquals(ImportBatchStatus.ROLLED_BACK, repo.loadImportBatches().first().status)

        // Second rollback attempt throws fail-closed (cannot rollback already rolled back batch)
        try {
            fixture.service.rollback(batch.id)
            fail("Rollback of already rolled back batch must throw IllegalArgumentException")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message?.contains("Only a committed batch can be rolled back") == true)
        }
    }

    private fun createEntry(
        id: String,
        content: String,
        date: String,
        zone: String = "Z",
        deletedAt: Instant? = null,
        purgeAfter: Instant? = null,
    ): Entry {
        val instant = Instant.parse(date)
        return Entry(
            id = id,
            createdAt = instant,
            originalCreatedAt = instant,
            originalTimeZone = zone,
            updatedAt = instant,
            source = EntrySource.NATIVE,
            content = content,
            deletedAt = deletedAt,
            purgeAfter = purgeAfter,
            importFingerprint = null,
        )
    }

    private fun generateImportDocument(vararg items: Pair<String, String>): ByteArray = buildString {
        items.forEach { (content, date) ->
            appendLine("--- FIO ENTRY ---")
            appendLine("Date: $date")
            appendLine("Bytes: ${content.toByteArray().size}")
            appendLine()
            append(content)
            if (!content.endsWith('\n')) appendLine()
            appendLine("--- FIO END ---")
        }
    }.toByteArray()

    private fun createFixture(repo: InMemoryContractImportRepository): TestFixture {
        var idCounter = 0
        val returns = TestReturnCoordinator()
        val service = ImportService(
            entries = repo,
            imports = repo,
            timeReturns = returns,
            parser = LocalImportParser(),
            clock = clock,
            ids = IdGenerator { "gen-id-${++idCounter}" },
            engineeringEnabled = true,
        )
        return TestFixture(service, returns)
    }

    private data class TestFixture(
        val service: ImportService,
        val returns: TestReturnCoordinator,
    )

    private class TestReturnCoordinator : ImportReturnCoordinator {
        var reconcileCount = 0
        var cancelledExternalIds = emptyList<String>()
        override suspend fun reconcile() { reconcileCount++ }
        override suspend fun cancelExternalReferences(returnIds: List<String>) { cancelledExternalIds = returnIds }
    }

    private class InMemoryContractImportRepository : FioRepository, ImportRepository {
        val active = MutableStateFlow<List<Entry>>(emptyList())
        val deleted = MutableStateFlow<List<Entry>>(emptyList())
        val commits = mutableListOf<ImportCommit>()
        val batches = mutableListOf<ImportBatch>()
        val pendingReturnIdsByEntry = mutableMapOf<String, List<String>>()

        override fun observeActiveEntries(): Flow<List<Entry>> = active
        override fun observeDeletedEntries(): Flow<List<Entry>> = deleted
        override suspend fun findEntry(id: String): Entry? = (active.value + deleted.value).find { it.id == id }
        override suspend fun loadDraft(): Draft? = null
        override suspend fun saveDraft(draft: Draft) = Unit
        override suspend fun clearDraft() = Unit
        override suspend fun insertEntryAndClearDraft(entry: Entry) { active.value = active.value + entry }
        override suspend fun updateEntry(entry: Entry) {
            active.value = active.value.map { if (it.id == entry.id) entry else it }
        }
        override suspend fun deleteEntry(id: String, deletedAtMillis: Long, purgeAfterMillis: Long) {
            val entry = active.value.find { it.id == id } ?: return
            active.value = active.value - entry
            deleted.value = deleted.value + entry.copy(
                deletedAt = Instant.ofEpochMilli(deletedAtMillis),
                purgeAfter = Instant.ofEpochMilli(purgeAfterMillis),
            )
        }
        override suspend fun recoverEntry(id: String) = Unit
        override suspend fun purgeEntry(id: String) = Unit
        override suspend fun purgeExpired(nowMillis: Long) = 0
        override suspend fun loadSettings() = AppSettings()
        override suspend fun saveSettings(settings: AppSettings) = Unit
        override suspend fun setFavorite(id: String, isFavorite: Boolean) = Unit
        override suspend fun setPinned(id: String, isPinned: Boolean) = Unit
        override suspend fun lockEntry(id: String, lockedUntilMillis: Long) = Unit
        override suspend fun addObservation(observation: EntryObservation) = Unit
        override suspend fun loadObservations(entryId: String): List<EntryObservation> = emptyList()
        override fun observeObservations(entryId: String): Flow<List<EntryObservation>> = MutableStateFlow(emptyList())
        override suspend fun processExpiredEphemeralEntries(nowMillis: Long): Int = 0

        override suspend fun commitImport(commit: ImportCommit) {
            commits += commit
            batches += commit.batch
            active.value = active.value + commit.entries
        }

        override suspend fun loadImportBatches(): List<ImportBatch> = batches

        override suspend fun rollbackImport(batchId: String, atMillis: Long, purgeAfterMillis: Long): ImportRollbackResult {
            val batch = batches.find { it.id == batchId }
                ?: throw IllegalArgumentException("Import batch not found")
            require(batch.status == ImportBatchStatus.COMMITTED) { "Only a committed batch can be rolled back" }

            val commit = commits.find { it.batch.id == batchId }
                ?: throw IllegalArgumentException("Import commit not found")

            val rolledBack = mutableListOf<String>()
            val cancelledReturns = mutableListOf<String>()
            var editedCount = 0

            for (importedEntry in commit.entries) {
                val current = active.value.find { it.id == importedEntry.id }
                if (current != null && current.updatedAt == importedEntry.updatedAt) {
                    // Untouched: rollback to trash
                    active.value = active.value - current
                    deleted.value = deleted.value + current.copy(
                        deletedAt = Instant.ofEpochMilli(atMillis),
                        purgeAfter = Instant.ofEpochMilli(purgeAfterMillis),
                    )
                    rolledBack += current.id
                    cancelledReturns += pendingReturnIdsByEntry[current.id].orEmpty()
                } else {
                    // User edited or already deleted: protect entry!
                    editedCount++
                }
            }

            // Update batch status
            val batchIndex = batches.indexOfFirst { it.id == batchId }
            batches[batchIndex] = batch.copy(status = ImportBatchStatus.ROLLED_BACK)

            return ImportRollbackResult(rolledBack, cancelledReturns.distinct(), editedCount)
        }
    }
}
