package com.projetofio.app.application

import com.projetofio.app.domain.AppSettings
import com.projetofio.app.domain.ContentFormat
import com.projetofio.app.domain.Draft
import com.projetofio.app.domain.Entry
import com.projetofio.app.domain.EntryObservation
import com.projetofio.app.domain.EntrySource
import com.projetofio.app.domain.FioRepository
import com.projetofio.app.domain.IdGenerator
import com.projetofio.app.domain.RECENTLY_DELETED_RETENTION_DAYS
import com.projetofio.app.domain.ReturnMode
import com.projetofio.app.ui.archiveDeleteDialogExplanation
import com.projetofio.app.ui.archiveDeleteDialogTitle
import com.projetofio.app.ui.deletedRowDescription
import com.projetofio.app.ui.deletedRowPurgeButtonDescription
import com.projetofio.app.ui.deletedRowPurgeButtonText
import com.projetofio.app.ui.deletedRowRecoverButtonDescription
import com.projetofio.app.ui.deletedRowRecoverButtonText
import com.projetofio.app.ui.deletedSettingsPageEmptyText
import com.projetofio.app.ui.deletedSettingsPageSubtitle
import com.projetofio.app.ui.deletedSettingsPageTitle
import com.projetofio.app.ui.formatPurgeCountdown
import com.projetofio.app.ui.permanentDeleteConfirmDescription
import com.projetofio.app.ui.permanentDeleteDialogExplanation
import com.projetofio.app.ui.permanentDeleteDialogTitle
import com.projetofio.app.ui.permanentDeleteDismissDescription
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/**
 * Hardening contract test for Recently Deleted (Trash) lifecycle,
 * 30-day retention countdown calculations, permanent purge (hard delete),
 * and safe recovery without cyclic re-expiration under Invariant I-06 and ADR-018.
 */
class RecentlyDeletedCountdownAndHardDeleteContractTest {

    private val baseInstant = Instant.parse("2026-06-15T12:00:00Z")
    private val baseZone = ZoneId.of("America/Sao_Paulo")
    private val clock = Clock.fixed(baseInstant, baseZone)
    private var idCounter = 0
    private val idGen = IdGenerator { "gen-entry-${++idCounter}" }

    @Test
    fun formatPurgeCountdownCanonicalBoundariesAndEphemeralPrefixContract() {
        val entry = createEntry("e-countdown")

        // 1. Without purgeAfter -> empty string
        assertEquals("", formatPurgeCountdown(entry.copy(purgeAfter = null, deletedAt = null), baseInstant))

        // 2. Exact days boundaries
        val purge30d = baseInstant.plus(30, ChronoUnit.DAYS)
        assertEquals("Exclusão definitiva em 30 dias", formatPurgeCountdown(entry.copy(deletedAt = baseInstant, purgeAfter = purge30d), baseInstant))

        val purge29d = baseInstant.plus(29, ChronoUnit.DAYS).plusSeconds(3600)
        assertEquals("Exclusão definitiva em 29 dias", formatPurgeCountdown(entry.copy(deletedAt = baseInstant, purgeAfter = purge29d), baseInstant))

        val purge2d = baseInstant.plus(2, ChronoUnit.DAYS)
        assertEquals("Exclusão definitiva em 2 dias", formatPurgeCountdown(entry.copy(deletedAt = baseInstant, purgeAfter = purge2d), baseInstant))

        val purge1d = baseInstant.plus(1, ChronoUnit.DAYS).plusSeconds(1800)
        assertEquals("Exclusão definitiva em 1 dia", formatPurgeCountdown(entry.copy(deletedAt = baseInstant, purgeAfter = purge1d), baseInstant))

        // 3. Less than 24 hours, zero, or negative -> "Exclusão definitiva hoje"
        val purgeToday = baseInstant.plusSeconds(3600)
        assertEquals("Exclusão definitiva hoje", formatPurgeCountdown(entry.copy(deletedAt = baseInstant, purgeAfter = purgeToday), baseInstant))

        val purgeExactNow = baseInstant
        assertEquals("Exclusão definitiva hoje", formatPurgeCountdown(entry.copy(deletedAt = baseInstant, purgeAfter = purgeExactNow), baseInstant))

        val purgePast = baseInstant.minusSeconds(7200)
        assertEquals("Exclusão definitiva hoje", formatPurgeCountdown(entry.copy(deletedAt = baseInstant.minus(30, ChronoUnit.DAYS), purgeAfter = purgePast), baseInstant))

        // 4. Ephemeral notes: expired vs active
        val expiredEphem = entry.copy(
            expiresAt = baseInstant.minus(1, ChronoUnit.HOURS),
            deletedAt = baseInstant,
            purgeAfter = purge29d,
        )
        assertEquals(
            "Nota efêmera expirada · Exclusão definitiva em 29 dias",
            formatPurgeCountdown(expiredEphem, baseInstant),
        )

        val activeEphem = entry.copy(
            expiresAt = baseInstant.plus(5, ChronoUnit.DAYS),
            deletedAt = baseInstant,
            purgeAfter = purge29d,
        )
        // Active ephemeral deleted manually does not have expired prefix
        assertEquals(
            "Exclusão definitiva em 29 dias",
            formatPurgeCountdown(activeEphem, baseInstant),
        )
    }

    @Test
    fun moveToRecentlyDeletedAppliesThirtyDaysPurgeWindowContract() = runBlocking {
        val repo = InMemoryTrashRepository()
        val service = FioService(repo, clock, idGen)

        val entry = service.saveEntry("Memória candidata à lixeira")
        assertEquals(1, repo.observeActiveEntries().first().size)
        assertEquals(0, repo.observeDeletedEntries().first().size)

        // Move to recently deleted
        service.moveToRecentlyDeleted(entry.id)

        // Entry moves from active to deleted
        assertTrue(repo.observeActiveEntries().first().isEmpty())
        val deletedList = repo.observeDeletedEntries().first()
        assertEquals(1, deletedList.size)

        val trashed = deletedList.first()
        assertEquals(entry.id, trashed.id)
        assertEquals(baseInstant, trashed.deletedAt)

        // 30 days retention window (2,592,000,000 ms)
        val expectedPurgeAfter = baseInstant.plus(RECENTLY_DELETED_RETENTION_DAYS, ChronoUnit.DAYS)
        assertEquals(expectedPurgeAfter, trashed.purgeAfter)
        assertEquals(30L, RECENTLY_DELETED_RETENTION_DAYS)

        // Dialog copy verification
        assertEquals("Mover para Excluídos recentemente?", archiveDeleteDialogTitle())
        assertEquals("Você poderá recuperar esta entrada por 30 dias.", archiveDeleteDialogExplanation())
        assertEquals(
            "Notas excluídas podem ser recuperadas por 30 dias. Depois desse prazo, são removidas automaticamente.",
            deletedSettingsPageSubtitle(),
        )
    }

    @Test
    fun recoverEntryClearsPurgeAndExpiresAtContract() = runBlocking {
        val repo = InMemoryTrashRepository()
        val service = FioService(repo, clock, idGen)

        val pastExpire = baseInstant.minus(2, ChronoUnit.HOURS)
        val expiredEntry = service.saveEntry("Nota efêmera vencida", expiresAt = pastExpire)
        service.moveToRecentlyDeleted(expiredEntry.id)

        assertEquals(1, repo.observeDeletedEntries().first().size)
        assertTrue(repo.observeActiveEntries().first().isEmpty())

        // User recovers entry
        service.recoverEntry(expiredEntry.id)

        // Entry restored to active
        val activeEntries = repo.observeActiveEntries().first()
        assertEquals(1, activeEntries.size)
        assertTrue(repo.observeDeletedEntries().first().isEmpty())

        val restored = activeEntries.first()
        assertEquals(expiredEntry.id, restored.id)
        assertNull("deletedAt must be cleared upon recovery", restored.deletedAt)
        assertNull("purgeAfter must be cleared upon recovery", restored.purgeAfter)
        assertNull("expiresAt must be cleared upon recovery (becomes permanent)", restored.expiresAt)

        // Button copy verification
        assertEquals("Recuperar", deletedRowRecoverButtonText())
        assertEquals("Recuperar esta nota para o Arquivo", deletedRowRecoverButtonDescription())
    }

    @Test
    fun permanentlyDeletePurgesEntryCompletelyContract() = runBlocking {
        val repo = InMemoryTrashRepository()
        val service = FioService(repo, clock, idGen)

        val entry = service.saveEntry("Nota para destruição definitiva")
        service.moveToRecentlyDeleted(entry.id)
        assertEquals(1, repo.observeDeletedEntries().first().size)

        // Hard delete
        service.permanentlyDelete(entry.id)

        // Entry is gone completely from both active and deleted
        assertNull(repo.findEntry(entry.id))
        assertTrue(repo.observeActiveEntries().first().isEmpty())
        assertTrue(repo.observeDeletedEntries().first().isEmpty())

        // Idempotency: repeating permanentlyDelete on non-existent id succeeds quietly
        service.permanentlyDelete(entry.id)

        // Dialog copy verification
        assertEquals("Excluir para sempre", deletedRowPurgeButtonText())
        assertEquals("Excluir esta nota para sempre agora", deletedRowPurgeButtonDescription())
        assertEquals("Excluir permanentemente?", permanentDeleteDialogTitle())
        assertTrue(permanentDeleteDialogExplanation().contains("Esta ação não pode ser desfeita"))
        assertTrue(permanentDeleteDialogExplanation().contains("A nota deixará de aparecer no Fio"))
        assertEquals("Confirmar exclusão permanente da nota", permanentDeleteConfirmDescription())
        assertEquals("Cancelar exclusão permanente", permanentDeleteDismissDescription())
    }

    @Test
    fun purgeExpiredBatchRetentionIntegrityContract() = runBlocking {
        val repo = InMemoryTrashRepository()
        val service = FioService(repo, clock, idGen)

        // Create 4 deleted entries with varying purgeAfter dates
        val entry1 = createEntry("e-purge-1").copy(
            deletedAt = baseInstant.minus(35, ChronoUnit.DAYS),
            purgeAfter = baseInstant.minus(5, ChronoUnit.DAYS),
        )
        val entry2 = createEntry("e-purge-2").copy(
            deletedAt = baseInstant.minus(31, ChronoUnit.DAYS),
            purgeAfter = baseInstant.minus(1, ChronoUnit.DAYS),
        )
        val entry3 = createEntry("e-active-retention-3").copy(
            deletedAt = baseInstant.minus(15, ChronoUnit.DAYS),
            purgeAfter = baseInstant.plus(15, ChronoUnit.DAYS),
        )
        val entry4 = createEntry("e-active-retention-4").copy(
            deletedAt = baseInstant.minus(1, ChronoUnit.DAYS),
            purgeAfter = baseInstant.plus(29, ChronoUnit.DAYS),
        )

        repo.deleted.value = listOf(entry1, entry2, entry3, entry4)

        // First pass: purges entry1 and entry2 whose purgeAfter <= baseInstant
        val purgedCount = service.purgeExpired()
        assertEquals(2, purgedCount)

        val remainingDeleted = repo.observeDeletedEntries().first()
        assertEquals(2, remainingDeleted.size)
        assertTrue(remainingDeleted.any { it.id == entry3.id })
        assertTrue(remainingDeleted.any { it.id == entry4.id })
        assertFalse(remainingDeleted.any { it.id == entry1.id })
        assertFalse(remainingDeleted.any { it.id == entry2.id })

        // Second pass: idempotent, purges 0
        val secondPassCount = service.purgeExpired()
        assertEquals(0, secondPassCount)
        assertEquals(2, repo.observeDeletedEntries().first().size)

        // Semantics verification
        assertEquals("Excluídos recentemente", deletedSettingsPageTitle())
        assertEquals("Nenhuma nota excluída.", deletedSettingsPageEmptyText())
        val description = deletedRowDescription("15 de junho de 2026", "Exclusão definitiva em 15 dias", "Conteúdo pessoal")
        assertTrue(description.contains("Nota excluída de 15 de junho de 2026"))
        assertTrue(description.contains("Exclusão definitiva em 15 dias"))
        assertTrue(description.contains("Conteúdo pessoal"))
    }

    private fun createEntry(id: String): Entry = Entry(
        id = id,
        createdAt = baseInstant,
        originalCreatedAt = baseInstant,
        originalTimeZone = baseZone.id,
        updatedAt = baseInstant,
        source = EntrySource.NATIVE,
        content = "Memória de teste para lixeira: $id",
        contentFormat = ContentFormat.PLAIN_TEXT,
        returnMode = ReturnMode.ELIGIBLE,
    )

    private class InMemoryTrashRepository : FioRepository {
        val active = MutableStateFlow<List<Entry>>(emptyList())
        val deleted = MutableStateFlow<List<Entry>>(emptyList())
        var draft: Draft? = null
        var settings = AppSettings()
        val observations = mutableListOf<EntryObservation>()

        override fun observeActiveEntries(): Flow<List<Entry>> = active
        override fun observeDeletedEntries(): Flow<List<Entry>> = deleted
        override suspend fun findEntry(id: String): Entry? = (active.value + deleted.value).find { it.id == id }
        override suspend fun loadDraft(): Draft? = draft
        override suspend fun saveDraft(draft: Draft) { this.draft = draft }
        override suspend fun clearDraft() { this.draft = null }
        override suspend fun insertEntryAndClearDraft(entry: Entry) {
            active.value = active.value + entry
            draft = null
        }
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
        override suspend fun recoverEntry(id: String) {
            val entry = deleted.value.find { it.id == id } ?: return
            deleted.value = deleted.value - entry
            active.value = active.value + entry.copy(
                deletedAt = null,
                purgeAfter = null,
                expiresAt = null,
            )
        }
        override suspend fun purgeEntry(id: String) {
            deleted.value = deleted.value.filterNot { it.id == id }
            active.value = active.value.filterNot { it.id == id }
            observations.removeAll { it.entryId == id }
        }
        override suspend fun purgeExpired(nowMillis: Long): Int {
            val now = Instant.ofEpochMilli(nowMillis)
            val expired = deleted.value.filter { it.purgeAfter != null && it.purgeAfter <= now }
            deleted.value = deleted.value - expired
            return expired.size
        }
        override suspend fun loadSettings(): AppSettings = settings
        override suspend fun saveSettings(settings: AppSettings) { this.settings = settings }
        override suspend fun setFavorite(id: String, isFavorite: Boolean) {
            active.value = active.value.map { if (it.id == id) it.copy(isFavorite = isFavorite) else it }
        }
        override suspend fun setPinned(id: String, isPinned: Boolean) {
            active.value = active.value.map { if (it.id == id) it.copy(isPinned = isPinned) else it }
        }
        override suspend fun lockEntry(id: String, lockedUntilMillis: Long) {
            active.value = active.value.map { if (it.id == id) it.copy(lockedUntil = Instant.ofEpochMilli(lockedUntilMillis)) else it }
        }
        override suspend fun addObservation(observation: EntryObservation) {
            observations += observation
        }
        override suspend fun loadObservations(entryId: String): List<EntryObservation> =
            observations.filter { it.entryId == entryId }
        override fun observeObservations(entryId: String): Flow<List<EntryObservation>> =
            MutableStateFlow(observations.filter { it.entryId == entryId })
        override suspend fun processExpiredEphemeralEntries(nowMillis: Long): Int = 0
    }
}
