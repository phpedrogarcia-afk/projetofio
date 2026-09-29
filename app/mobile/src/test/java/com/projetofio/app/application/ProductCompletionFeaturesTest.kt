package com.projetofio.app.application

import com.projetofio.app.domain.AppSettings
import com.projetofio.app.domain.Draft
import com.projetofio.app.domain.Entry
import com.projetofio.app.domain.EntryObservation
import com.projetofio.app.domain.FioRepository
import com.projetofio.app.domain.IdGenerator
import com.projetofio.app.domain.ReturnPolicy
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProductCompletionFeaturesTest {
    private val clock = Clock.fixed(Instant.parse("2026-08-22T03:00:00Z"), ZoneId.of("America/Sao_Paulo"))
    private val ids = object : IdGenerator {
        private var count = 0
        override fun newId(): String = "id-${++count}"
    }

    @Test
    fun `saveEntry with lock and ephemeral options persists attributes`() = runBlocking {
        val repo = MemoryFioRepository()
        val service = FioService(repo, clock, ids)

        val lockUntil = clock.instant().plus(7, ChronoUnit.DAYS)
        val expireAt = clock.instant().plus(30, ChronoUnit.DAYS)

        val entry = service.saveEntry(
            content = "Nota com lacre e efêmera",
            policy = ReturnPolicy.Someday,
            lockedUntil = lockUntil,
            expiresAt = expireAt,
        )

        assertEquals("Nota com lacre e efêmera", entry.content)
        assertEquals(lockUntil, entry.lockedUntil)
        assertEquals(expireAt, entry.expiresAt)
        assertTrue(entry.isLocked(clock.instant()))
        assertFalse(entry.isLocked(clock.instant().plus(8, ChronoUnit.DAYS)))
        assertTrue(entry.isExpired(clock.instant().plus(31, ChronoUnit.DAYS)))
    }

    @Test
    fun `saveEntry rejects paradoxical expiration before or at temporal unlock`() = runBlocking {
        val repo = MemoryFioRepository()
        val service = FioService(repo, clock, ids)

        val lockUntil = clock.instant().plus(30, ChronoUnit.DAYS)
        val expireAt = clock.instant().plus(7, ChronoUnit.DAYS)

        val failure = runCatching {
            service.saveEntry(
                content = "Nota com paradoxo temporal",
                lockedUntil = lockUntil,
                expiresAt = expireAt,
            )
        }
        assertTrue(failure.isFailure)
        assertTrue(failure.exceptionOrNull() is IllegalArgumentException)
    }

    @Test
    fun `saveEntry with specific custom lock date locks entry until exact date`() = runBlocking {
        val repo = MemoryFioRepository()
        val service = FioService(repo, clock, ids)

        val targetDate = java.time.LocalDate.of(2026, 12, 31)
        val lockInstant = targetDate.atStartOfDay(ZoneId.of("America/Sao_Paulo")).toInstant()

        val entry = service.saveEntry(
            content = "Lembrança de fim de ano",
            lockedUntil = lockInstant,
        )

        assertEquals(lockInstant, entry.lockedUntil)
        assertTrue(entry.isLocked(clock.instant()))
        assertTrue(entry.isLocked(Instant.parse("2026-12-30T23:59:59Z")))
        assertFalse(entry.isLocked(Instant.parse("2027-01-01T03:00:00Z")))
    }

    @Test
    fun `locking existing entry with custom date updates lockedUntil`() = runBlocking {
        val repo = MemoryFioRepository()
        val service = FioService(repo, clock, ids)

        val entry = service.saveEntry("Nota inicial aberta")
        assertFalse(entry.isLocked(clock.instant()))

        val customFutureDate = java.time.LocalDate.of(2027, 6, 15)
        val lockInstant = customFutureDate.atStartOfDay(ZoneId.of("America/Sao_Paulo")).toInstant()

        service.lockEntry(entry.id, lockInstant)

        val updated = repo.findEntry(entry.id)
        assertNotNull(updated)
        assertEquals(lockInstant, updated!!.lockedUntil)
        assertTrue(updated.isLocked(clock.instant()))
    }


    @Test
    fun `toggle favorite and pinned updates repository state`() = runBlocking {
        val repo = MemoryFioRepository()
        val service = FioService(repo, clock, ids)

        val entry = service.saveEntry("Pensamento importante")
        assertFalse(entry.isFavorite)
        assertFalse(entry.isPinned)

        service.setFavorite(entry.id, true)
        val fav = repo.findEntry(entry.id)
        assertNotNull(fav)
        assertTrue(fav!!.isFavorite)

        service.setPinned(entry.id, true)
        val pinned = repo.findEntry(entry.id)
        assertNotNull(pinned)
        assertTrue(pinned!!.isPinned)
    }

    @Test
    fun `observations are added as separate layer without mutating original content`() = runBlocking {
        val repo = MemoryFioRepository()
        val service = FioService(repo, clock, ids)

        val entry = service.saveEntry("Texto original autobiográfico inalterado")
        
        val obs1 = service.addObservation(entry.id, "Primeira reflexão após 2 meses")
        val obs2 = service.addObservation(entry.id, "Segunda reflexão complementar")

        val observations = service.loadObservations(entry.id)
        assertEquals(2, observations.size)
        assertEquals("Primeira reflexão após 2 meses", observations[0].content)
        assertEquals("Segunda reflexão complementar", observations[1].content)

        // Original entry content remains 100% untouched
        val retrieved = repo.findEntry(entry.id)
        assertNotNull(retrieved)
        assertEquals("Texto original autobiográfico inalterado", retrieved!!.content)
    }

    @Test
    fun `expired ephemeral entries are processed and moved to deleted list`() = runBlocking {
        val repo = MemoryFioRepository()
        val service = FioService(repo, clock, ids)

        val pastExpire = clock.instant().minus(1, ChronoUnit.HOURS)
        val futureExpire = clock.instant().plus(2, ChronoUnit.DAYS)

        val expiredEntry = service.saveEntry("Nota rápida que expirou", expiresAt = pastExpire)
        val activeEntry = service.saveEntry("Nota rápida que ainda não expirou", expiresAt = futureExpire)

        val processedCount = service.processExpiredEphemeralEntries()
        assertEquals(1, processedCount)

        val activeList = repo.observeActiveEntries().first()
        assertTrue(activeList.any { it.id == activeEntry.id })
        assertFalse(activeList.any { it.id == expiredEntry.id })
    }

    @Test
    fun `recovering expired ephemeral entry clears expiresAt and prevents cyclic re-expiration`() = runBlocking {
        val repo = MemoryFioRepository()
        val service = FioService(repo, clock, ids)

        val pastExpire = clock.instant().minus(1, ChronoUnit.HOURS)
        val expiredEntry = service.saveEntry("Nota efêmera com pensamento passageiro", expiresAt = pastExpire)

        // 1. Process expiration -> entry moves to deleted
        val processedCount = service.processExpiredEphemeralEntries()
        assertEquals(1, processedCount)
        assertTrue(repo.observeActiveEntries().first().isEmpty())
        assertEquals(1, repo.observeDeletedEntries().first().size)

        // 2. User consciously recovers entry from Recently Deleted
        service.recoverEntry(expiredEntry.id)

        // 3. Confirm entry is restored to active and becomes permanent (expiresAt == null)
        val recovered = repo.findEntry(expiredEntry.id)
        assertNotNull(recovered)
        org.junit.Assert.assertNull(recovered!!.deletedAt)
        org.junit.Assert.assertNull(recovered.purgeAfter)
        org.junit.Assert.assertNull(recovered.expiresAt)

        // 4. Running processExpiredEphemeralEntries() again must NOT re-expire the recovered entry
        val secondPassCount = service.processExpiredEphemeralEntries()
        assertEquals(0, secondPassCount)
        val activeEntries = repo.observeActiveEntries().first()
        assertEquals(1, activeEntries.size)
        assertEquals(expiredEntry.id, activeEntries[0].id)
        assertTrue(repo.observeDeletedEntries().first().isEmpty())
    }

    @Test
    fun `editEntry replaces content and preserves original metadata`() = runBlocking {
        val repo = MemoryFioRepository()
        val service = FioService(repo, clock, ids)

        val entry = service.saveEntry("Texto original intocável")
        service.editEntry(entry.id, "Texto revisado")

        val updated = repo.findEntry(entry.id)
        assertNotNull(updated)
        assertEquals("Texto revisado", updated!!.content)
        // createdAt and originalCreatedAt must remain unchanged
        assertEquals(entry.createdAt, updated.createdAt)
        assertEquals(entry.originalCreatedAt, updated.originalCreatedAt)
        assertEquals(entry.originalTimeZone, updated.originalTimeZone)
    }

    @Test
    fun `editEntry rejects edit on a locked entry`() = runBlocking {
        val repo = MemoryFioRepository()
        val service = FioService(repo, clock, ids)

        val lockUntil = clock.instant().plus(7, ChronoUnit.DAYS)
        val entry = service.saveEntry("Nota selada temporariamente", lockedUntil = lockUntil)

        val result = runCatching { service.editEntry(entry.id, "Tentativa de editar selado") }
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is IllegalStateException)

        // Content must be unchanged
        val inRepo = repo.findEntry(entry.id)
        assertEquals("Nota selada temporariamente", inRepo!!.content)
    }

    @Test
    fun `moveToRecentlyDeleted sets 30-day purge window`() = runBlocking {
        val repo = MemoryFioRepository()
        val service = FioService(repo, clock, ids)

        val entry = service.saveEntry("Entrada que será deletada")
        service.moveToRecentlyDeleted(entry.id)

        val active = repo.observeActiveEntries().first()
        assertFalse(active.any { it.id == entry.id })

        val deleted = repo.observeDeletedEntries().first()
        val deletedEntry = deleted.find { it.id == entry.id }
        assertNotNull(deletedEntry)
        assertNotNull(deletedEntry!!.deletedAt)
        assertNotNull(deletedEntry.purgeAfter)

        // purgeAfter must be exactly 30 days after deletedAt
        val expectedPurge = deletedEntry.deletedAt!!.plus(30, ChronoUnit.DAYS)
        assertEquals(expectedPurge, deletedEntry.purgeAfter)
    }

    @Test
    fun `addObservation rejects locked entry and preserves zero observations`() = runBlocking {
        val repo = MemoryFioRepository()
        val service = FioService(repo, clock, ids)

        val lockUntil = clock.instant().plus(14, ChronoUnit.DAYS)
        val entry = service.saveEntry("Nota lacrada sem observações", lockedUntil = lockUntil)

        val result = runCatching {
            service.addObservation(entry.id, "Tentativa de observar entrada lacrada")
        }
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is IllegalStateException)
        assertEquals(0, service.loadObservations(entry.id).size)
    }

    private class MemoryFioRepository : FioRepository {
        val entries = MutableStateFlow<List<Entry>>(emptyList())
        val deleted = MutableStateFlow<List<Entry>>(emptyList())
        val observations = mutableListOf<EntryObservation>()
        var draft: Draft? = null
        var settings = AppSettings()

        override fun observeActiveEntries(): Flow<List<Entry>> = entries
        override fun observeDeletedEntries(): Flow<List<Entry>> = deleted
        override suspend fun findEntry(id: String): Entry? = (entries.value + deleted.value).find { it.id == id }
        override suspend fun loadDraft(): Draft? = draft
        override suspend fun saveDraft(draft: Draft) { this.draft = draft }
        override suspend fun clearDraft() { this.draft = null }
        override suspend fun insertEntryAndClearDraft(entry: Entry) {
            entries.value = entries.value + entry
            draft = null
        }
        override suspend fun updateEntry(entry: Entry) {
            entries.value = entries.value.map { if (it.id == entry.id) entry else it }
        }
        override suspend fun deleteEntry(id: String, deletedAtMillis: Long, purgeAfterMillis: Long) {
            val entry = entries.value.find { it.id == id } ?: return
            entries.value = entries.value - entry
            deleted.value = deleted.value + entry.copy(
                deletedAt = Instant.ofEpochMilli(deletedAtMillis),
                purgeAfter = Instant.ofEpochMilli(purgeAfterMillis),
            )
        }
        override suspend fun recoverEntry(id: String) {
            val entry = deleted.value.find { it.id == id } ?: return
            deleted.value = deleted.value - entry
            entries.value = entries.value + entry.copy(deletedAt = null, purgeAfter = null, expiresAt = null)
        }

        override suspend fun purgeEntry(id: String) {
            deleted.value = deleted.value.filterNot { it.id == id }
        }
        override suspend fun purgeExpired(nowMillis: Long): Int = 0
        override suspend fun loadSettings(): AppSettings = settings
        override suspend fun saveSettings(settings: AppSettings) { this.settings = settings }
        override suspend fun setFavorite(id: String, isFavorite: Boolean) {
            entries.value = entries.value.map { if (it.id == id) it.copy(isFavorite = isFavorite) else it }
        }
        override suspend fun setPinned(id: String, isPinned: Boolean) {
            entries.value = entries.value.map { if (it.id == id) it.copy(isPinned = isPinned) else it }
        }
        override suspend fun lockEntry(id: String, lockedUntilMillis: Long) {
            entries.value = entries.value.map { if (it.id == id) it.copy(lockedUntil = Instant.ofEpochMilli(lockedUntilMillis)) else it }
        }
        override suspend fun addObservation(observation: EntryObservation) {
            observations += observation
        }
        override suspend fun loadObservations(entryId: String): List<EntryObservation> =
            observations.filter { it.entryId == entryId }
        override fun observeObservations(entryId: String): Flow<List<EntryObservation>> =
            MutableStateFlow(observations.filter { it.entryId == entryId })
        override suspend fun processExpiredEphemeralEntries(nowMillis: Long): Int {
            val now = Instant.ofEpochMilli(nowMillis)
            val expired = entries.value.filter { it.expiresAt != null && it.expiresAt <= now }
            expired.forEach { entry ->
                deleteEntry(entry.id, nowMillis, nowMillis + 30L * 86400000L)
            }
            return expired.size
        }
    }
}
