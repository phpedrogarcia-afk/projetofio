package com.projetofio.app.application

import com.projetofio.app.domain.AppLockMode
import com.projetofio.app.domain.AppSettings
import com.projetofio.app.domain.Draft
import com.projetofio.app.domain.Entry
import com.projetofio.app.domain.FioRepository
import com.projetofio.app.domain.IdGenerator
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FioServiceTest {
    private val now = Instant.parse("2026-08-10T12:30:00Z")
    private val repository = MemoryRepository()
    private var nextId = 0
    private val service = FioService(
        repository,
        Clock.fixed(now, ZoneId.of("America/Sao_Paulo")),
        IdGenerator { "synthetic-${++nextId}" },
    )

    @Test
    fun blankDraftIsNeverPersisted() = runBlocking {
        service.autosaveDraft("texto de teste")
        assertNotNull(repository.draft)
        service.autosaveDraft(" \n ")
        assertNull(repository.draft)
    }

    @Test
    fun savingEntryAndRemovingDraftUsesOneRepositoryBoundary() = runBlocking {
        service.autosaveDraft("conteúdo sintético")
        val entry = service.saveEntry("conteúdo sintético")
        assertEquals("conteúdo sintético", entry.content)
        assertNull(repository.draft)
        assertEquals(1, repository.active.value.size)
        assertEquals(1, repository.transactionCalls)
    }

    @Test
    fun failedEntryTransactionKeepsRecoverableDraft() = runBlocking {
        service.autosaveDraft("conteúdo sintético")
        repository.failTransaction = true
        runCatching { service.saveEntry("conteúdo sintético") }
        assertNotNull(repository.draft)
        assertTrue(repository.active.value.isEmpty())
    }

    @Test
    fun saveBeforeDebounceProtectsExactEditorStateBeforeTransaction() = runBlocking {
        repository.failTransaction = true
        val latest = "texto mais recente — çã\n  espaços finais  "

        runCatching { service.saveEntry(latest) }

        assertEquals(latest, repository.draft?.content)
        assertTrue(repository.active.value.isEmpty())
        assertEquals(1, repository.transactionCalls)
    }

    @Test
    fun recentlyDeletedBoundaryIsThirtyDays() = runBlocking {
        val entry = service.saveEntry("conteúdo sintético")
        service.moveToRecentlyDeleted(entry.id)
        val deleted = repository.deleted.value.single()
        assertEquals(now, deleted.deletedAt)
        assertEquals(now.plusSeconds(30L * 24L * 60L * 60L), deleted.purgeAfter)
    }

    @Test
    fun returnPolicySomedayMapsToEligibleWithoutWindow() = runBlocking {
        val entry = service.saveEntry("someday entry", com.projetofio.app.domain.ReturnPolicy.Someday)
        assertEquals(com.projetofio.app.domain.ReturnMode.ELIGIBLE, entry.returnMode)
        assertNull(entry.requestedWindowStart)
        assertNull(entry.requestedWindowEnd)
    }

    @Test
    fun returnPolicyNeverMapsToNeverWithoutWindow() = runBlocking {
        val entry = service.saveEntry("never entry", com.projetofio.app.domain.ReturnPolicy.Never)
        assertEquals(com.projetofio.app.domain.ReturnMode.NEVER, entry.returnMode)
        assertNull(entry.requestedWindowStart)
        assertNull(entry.requestedWindowEnd)
    }

    @Test
    fun returnPolicyInPeriodMapsToSevenDayWindowFromTargetOffset() = runBlocking {
        val entry = service.saveEntry("in 30 days entry", com.projetofio.app.domain.ReturnPolicy.InPeriod(30))
        assertEquals(com.projetofio.app.domain.ReturnMode.ELIGIBLE, entry.returnMode)
        val expectedStart = now.plus(30, java.time.temporal.ChronoUnit.DAYS)
        val expectedEnd = expectedStart.plus(7, java.time.temporal.ChronoUnit.DAYS)
        assertEquals(expectedStart, entry.requestedWindowStart)
        assertEquals(expectedEnd, entry.requestedWindowEnd)
    }

    @Test
    fun returnPolicyOnDateMapsToSevenDayWindowFromLocalDateStartOfDay() = runBlocking {
        val targetDate = java.time.LocalDate.of(2026, 9, 1)
        val entry = service.saveEntry("on date entry", com.projetofio.app.domain.ReturnPolicy.OnDate(targetDate))
        assertEquals(com.projetofio.app.domain.ReturnMode.ELIGIBLE, entry.returnMode)
        val expectedStart = targetDate.atStartOfDay(ZoneId.of("America/Sao_Paulo")).toInstant()
        val expectedEnd = expectedStart.plus(7, java.time.temporal.ChronoUnit.DAYS)
        assertEquals(expectedStart, entry.requestedWindowStart)
        assertEquals(expectedEnd, entry.requestedWindowEnd)
    }

    @Test
    fun editEntryUpdatesContentAndUpdatedAtPreservingCreatedAtAndMetadata() = runBlocking {
        val entry = service.saveEntry("Texto original autobiográfico")
        val originalCreated = entry.createdAt
        val originalUpdated = entry.updatedAt

        // Advance service clock or test with new text
        val editedText = "Texto autobiográfico refinado com novas lembranças"
        service.editEntry(entry.id, editedText)

        val updated = repository.findEntry(entry.id)
        assertNotNull(updated)
        assertEquals(editedText, updated!!.content)
        assertEquals(originalCreated, updated.createdAt)
        assertEquals(originalCreated, updated.originalCreatedAt)
        assertEquals(now, updated.updatedAt)
    }

    @Test
    fun editEntryRejectsBlankContent() = runBlocking {
        val entry = service.saveEntry("Texto inicial válido")
        val failure = runCatching { service.editEntry(entry.id, "   \n  ") }
        assertTrue(failure.isFailure)
        assertTrue(failure.exceptionOrNull() is IllegalArgumentException)
    }

    @Test
    fun editEntryFailsClosedIfEntryLocked() = runBlocking {
        val entry = service.saveEntry("Nota com lacre temporal", lockedUntil = now.plusSeconds(86_400))
        val failure = runCatching { service.editEntry(entry.id, "Tentativa de alteração com lacre ativo") }
        assertTrue(failure.isFailure)
        assertTrue(failure.exceptionOrNull() is IllegalStateException)
    }

    @Test
    fun editEntryFailsClosedIfEntryDeletedOrExpired() = runBlocking {
        val entry = service.saveEntry("Nota a ser excluída")
        service.moveToRecentlyDeleted(entry.id)
        val failureDeleted = runCatching { service.editEntry(entry.id, "Tentativa de alteração em lixeira") }
        assertTrue(failureDeleted.isFailure)
        assertTrue(failureDeleted.exceptionOrNull() is IllegalStateException)

        val expiredEntry = service.saveEntry("Nota efêmera expirada", expiresAt = now.minusSeconds(3600))
        val failureExpired = runCatching { service.editEntry(expiredEntry.id, "Tentativa de alteração em expirada") }
        assertTrue(failureExpired.isFailure)
        assertTrue(failureExpired.exceptionOrNull() is IllegalStateException)
    }

    @Test
    fun addObservationPersistsValidContentAndReturnsEntity() = runBlocking {
        val entry = service.saveEntry("Entrada para receber observação")
        val obs = service.addObservation(entry.id, "Reflexão posterior sobre as palavras")
        assertEquals(entry.id, obs.entryId)
        assertEquals("Reflexão posterior sobre as palavras", obs.content)
        assertEquals(now, obs.createdAt)
        assertEquals(listOf(obs), service.loadObservations(entry.id))
    }

    @Test
    fun addObservationRejectsBlankContent() = runBlocking {
        val entry = service.saveEntry("Entrada base")
        val failure = runCatching { service.addObservation(entry.id, "   \n\t  ") }
        assertTrue(failure.isFailure)
        assertTrue(failure.exceptionOrNull() is IllegalArgumentException)
    }

    @Test
    fun addObservationFailsClosedIfEntryLocked() = runBlocking {
        val entry = service.saveEntry("Entrada selada", lockedUntil = now.plusSeconds(86_400))
        val failure = runCatching { service.addObservation(entry.id, "Tentativa de observação em nota lacrada") }
        assertTrue(failure.isFailure)
        assertTrue(failure.exceptionOrNull() is IllegalStateException)
    }

    @Test
    fun addObservationFailsClosedIfEntryDeletedOrExpired() = runBlocking {
        val entry = service.saveEntry("Entrada a ser excluída")
        service.moveToRecentlyDeleted(entry.id)
        val failureDeleted = runCatching { service.addObservation(entry.id, "Tentativa em nota excluída") }
        assertTrue(failureDeleted.isFailure)
        assertTrue(failureDeleted.exceptionOrNull() is IllegalStateException)

        val expiredEntry = service.saveEntry("Entrada efêmera expirada", expiresAt = now.minusSeconds(3600))
        val failureExpired = runCatching { service.addObservation(expiredEntry.id, "Tentativa em nota expirada") }
        assertTrue(failureExpired.isFailure)
        assertTrue(failureExpired.exceptionOrNull() is IllegalStateException)
    }

    @Test
    fun saveEntryRejectsExpiresAtBeforeOrEqualToLockedUntil() = runBlocking {
        val lockDate = now.plusSeconds(86_400 * 30) // 30 days
        val expireBeforeLock = now.plusSeconds(86_400 * 7) // 7 days

        val failureBefore = runCatching {
            service.saveEntry("Nota com conflito temporal", lockedUntil = lockDate, expiresAt = expireBeforeLock)
        }
        assertTrue(failureBefore.isFailure)
        assertTrue(failureBefore.exceptionOrNull() is IllegalArgumentException)

        val failureEqual = runCatching {
            service.saveEntry("Nota com expiração no destrancamento", lockedUntil = lockDate, expiresAt = lockDate)
        }
        assertTrue(failureEqual.isFailure)
        assertTrue(failureEqual.exceptionOrNull() is IllegalArgumentException)
    }

    @Test
    fun saveEntryAllowsExpiresAtAfterLockedUntil() = runBlocking {
        val lockDate = now.plusSeconds(86_400 * 7) // 7 days
        val expireAfterLock = now.plusSeconds(86_400 * 30) // 30 days

        val entry = service.saveEntry("Nota efêmera com lacre inicial", lockedUntil = lockDate, expiresAt = expireAfterLock)
        assertEquals(lockDate, entry.lockedUntil)
        assertEquals(expireAfterLock, entry.expiresAt)
        assertTrue(entry.isLocked(now))
        assertFalse(entry.isExpired(now))
    }

    @Test
    fun lockEntryRejectsLockEqualOrAfterEphemeralExpiration() = runBlocking {
        val expireDate = now.plusSeconds(86_400 * 7) // 7 days
        val entry = service.saveEntry("Nota efêmera de 7 dias", expiresAt = expireDate)

        val failureEqual = runCatching { service.lockEntry(entry.id, expireDate) }
        assertTrue(failureEqual.isFailure)
        assertTrue(failureEqual.exceptionOrNull() is IllegalArgumentException)

        val failureAfter = runCatching { service.lockEntry(entry.id, expireDate.plusSeconds(86_400)) }
        assertTrue(failureAfter.isFailure)
        assertTrue(failureAfter.exceptionOrNull() is IllegalArgumentException)

        // Lock strictly before expiration succeeds
        val validLock = expireDate.minusSeconds(86_400 * 3)
        service.lockEntry(entry.id, validLock)
        val updated = repository.active.value.find { it.id == entry.id }
        assertNotNull(updated)
        assertEquals(validLock, updated!!.lockedUntil)
    }

    @Test
    fun lockEntryFailsClosedOnDeletedEntry() = runBlocking {
        val entry = service.saveEntry("Nota para excluir e tentar lacrar")
        service.moveToRecentlyDeleted(entry.id)

        val failure = runCatching { service.lockEntry(entry.id, now.plusSeconds(86_400)) }
        assertTrue(failure.isFailure)
        assertTrue(failure.exceptionOrNull() is IllegalStateException)
    }

    @Test
    fun setFavoriteAndSetPinnedUpdateEntryFlagsViaService() = runBlocking {
        val entry = service.saveEntry("Nota com marcações de destaque")
        assertFalse(entry.isFavorite)
        assertFalse(entry.isPinned)

        service.setFavorite(entry.id, true)
        service.setPinned(entry.id, true)

        val updated = repository.findEntry(entry.id)
        assertNotNull(updated)
        assertTrue(updated!!.isFavorite)
        assertTrue(updated.isPinned)

        service.setFavorite(entry.id, false)
        service.setPinned(entry.id, false)
        val reset = repository.findEntry(entry.id)
        assertFalse(reset!!.isFavorite)
        assertFalse(reset.isPinned)
    }

    @Test
    fun recoverEntryRestoresSoftDeletedEntryToActiveStore() = runBlocking {
        val entry = service.saveEntry("Nota para testar recuperação")
        service.moveToRecentlyDeleted(entry.id)
        assertEquals(0, repository.active.value.size)
        assertEquals(1, repository.deleted.value.size)

        service.recoverEntry(entry.id)
        assertEquals(1, repository.active.value.size)
        assertEquals(0, repository.deleted.value.size)

        val recovered = repository.findEntry(entry.id)
        assertNotNull(recovered)
        assertNull(recovered!!.deletedAt)
        assertNull(recovered.purgeAfter)
        assertEquals("Nota para testar recuperação", recovered.content)
    }

    @Test
    fun permanentlyDeleteRemovesEntryFromDeletedStoreCompletely() = runBlocking {
        val entry = service.saveEntry("Nota para exclusão irreversível")
        service.moveToRecentlyDeleted(entry.id)
        assertEquals(1, repository.deleted.value.size)

        service.permanentlyDelete(entry.id)
        assertEquals(0, repository.deleted.value.size)
        assertNull(repository.findEntry(entry.id))
    }

    @Test
    fun setAppLockModeUpdatesPersistentSettings() = runBlocking {
        assertEquals(AppLockMode.OFF, service.loadSettings().appLockMode)

        service.setAppLockMode(AppLockMode.IMMEDIATE)
        assertEquals(AppLockMode.IMMEDIATE, service.loadSettings().appLockMode)

        service.setAppLockMode(AppLockMode.ONE_MINUTE)
        assertEquals(AppLockMode.ONE_MINUTE, service.loadSettings().appLockMode)

        service.setAppLockMode(AppLockMode.OFF)
        assertEquals(AppLockMode.OFF, service.loadSettings().appLockMode)
    }

    @Test
    fun clearDraftRemovesAnyExistingDraftFromStorage() = runBlocking {
        service.autosaveDraft("rascunho ativo")
        assertNotNull(service.loadDraft())

        service.clearDraft()
        assertNull(service.loadDraft())
    }

    private class MemoryRepository : FioRepository {
        val active = MutableStateFlow<List<Entry>>(emptyList())
        val deleted = MutableStateFlow<List<Entry>>(emptyList())
        var draft: Draft? = null
        var settings = AppSettings()
        var failTransaction = false
        var transactionCalls = 0

        override fun observeActiveEntries(): Flow<List<Entry>> = active
        override fun observeDeletedEntries(): Flow<List<Entry>> = deleted
        override suspend fun findEntry(id: String) = (active.value + deleted.value).find { it.id == id }
        override suspend fun loadDraft() = draft
        override suspend fun saveDraft(draft: Draft) { this.draft = draft }
        override suspend fun clearDraft() { draft = null }
        override suspend fun insertEntryAndClearDraft(entry: Entry) {
            transactionCalls++
            if (failTransaction) error("synthetic failure")
            active.value = active.value + entry
            draft = null
        }
        override suspend fun updateEntry(entry: Entry) {
            active.value = active.value.map { if (it.id == entry.id) entry else it }
        }
        override suspend fun deleteEntry(id: String, deletedAtMillis: Long, purgeAfterMillis: Long) {
            val entry = active.value.single { it.id == id }.copy(
                deletedAt = Instant.ofEpochMilli(deletedAtMillis),
                purgeAfter = Instant.ofEpochMilli(purgeAfterMillis),
            )
            active.value = active.value.filterNot { it.id == id }
            deleted.value = deleted.value + entry
        }
        override suspend fun recoverEntry(id: String) {
            val entry = deleted.value.single { it.id == id }.copy(deletedAt = null, purgeAfter = null)
            deleted.value = deleted.value.filterNot { it.id == id }
            active.value = active.value + entry
        }
        override suspend fun purgeEntry(id: String) { deleted.value = deleted.value.filterNot { it.id == id } }
        override suspend fun purgeExpired(nowMillis: Long): Int = 0
        override suspend fun loadSettings() = settings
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
        val observations = mutableListOf<com.projetofio.app.domain.EntryObservation>()
        override suspend fun addObservation(observation: com.projetofio.app.domain.EntryObservation) { observations += observation }
        override suspend fun loadObservations(entryId: String): List<com.projetofio.app.domain.EntryObservation> = observations.filter { it.entryId == entryId }
        override fun observeObservations(entryId: String): Flow<List<com.projetofio.app.domain.EntryObservation>> = MutableStateFlow(observations.filter { it.entryId == entryId })
        override suspend fun processExpiredEphemeralEntries(nowMillis: Long): Int = 0
    }
}

