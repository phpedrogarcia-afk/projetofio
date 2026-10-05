package com.projetofio.app.domain

import com.projetofio.app.application.FioService
import com.projetofio.app.ui.calculateEphemeralExpirationInstant
import com.projetofio.app.ui.calculateLockInstant
import com.projetofio.app.ui.calculatePresetLockDate
import com.projetofio.app.ui.ephemeralDialogTitle
import com.projetofio.app.ui.ephemeralLockConflictErrorMessage
import com.projetofio.app.ui.ephemeralRemoveButtonText
import com.projetofio.app.ui.isLockDateValid
import com.projetofio.app.ui.temporalLockDialogTitle
import com.projetofio.app.ui.temporalLockExpirationConflictErrorMessage
import com.projetofio.app.ui.temporalLockFutureDateErrorMessage
import com.projetofio.app.ui.temporalLockPresetSectionLabel
import com.projetofio.app.ui.validateEphemeralAgainstTemporalLock
import com.projetofio.app.ui.validateTemporalLockAgainstExpiration
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/**
 * Hardening contract test for Temporal Lock, Ephemeral Note lifecycle,
 * cross-constraint paradox prevention, and fail-closed security barriers
 * under Invariant I-14, Invariant I-17, ADR-018, and ADR-040.
 */
class TemporalLockAndEphemeralNoteContractTest {

    private val baseInstant = Instant.parse("2026-06-15T12:00:00Z")
    private val baseZone = ZoneId.of("America/Sao_Paulo")
    private val clock = Clock.fixed(baseInstant, baseZone)
    private var idCounter = 0
    private val idGen = IdGenerator { "gen-id-${++idCounter}" }

    @Test
    fun temporalLockPresetCalculationsAndFutureValidationContract() {
        val today = LocalDate.of(2026, 6, 15)
        val zoneUtc = ZoneId.of("UTC")

        // 1. Preset calculations (7d, 30d, 90d, 365d)
        assertEquals(LocalDate.of(2026, 6, 22), calculatePresetLockDate(today, 7L))
        assertEquals(LocalDate.of(2026, 7, 15), calculatePresetLockDate(today, 30L))
        assertEquals(LocalDate.of(2026, 9, 13), calculatePresetLockDate(today, 90L))
        assertEquals(LocalDate.of(2027, 6, 15), calculatePresetLockDate(today, 365L))

        // 2. Lock instant calculation at start of day
        val lockDate = LocalDate.of(2026, 7, 1)
        val instantUtc = calculateLockInstant(lockDate, zoneUtc)
        assertEquals(Instant.parse("2026-07-01T00:00:00Z"), instantUtc)

        // 3. Lock date future validation
        // Future date is valid
        assertTrue(isLockDateValid(today.plusDays(1), today, null, zoneUtc))
        assertTrue(isLockDateValid(today.plusDays(30), today, null, zoneUtc))

        // Same day or past date is invalid (fail-closed against retrospective locks)
        assertFalse(isLockDateValid(today, today, null, zoneUtc))
        assertFalse(isLockDateValid(today.minusDays(1), today, null, zoneUtc))

        // Expiration boundary check
        val expiryDate = today.plusDays(10)
        val expiryInstant = calculateLockInstant(expiryDate, zoneUtc)

        // Lock before expiration is valid
        assertTrue(isLockDateValid(today.plusDays(5), today, expiryInstant, zoneUtc))
        // Lock at or after expiration is invalid
        assertFalse(isLockDateValid(expiryDate, today, expiryInstant, zoneUtc))
        assertFalse(isLockDateValid(today.plusDays(15), today, expiryInstant, zoneUtc))

        // 4. Semantics & User Copy
        assertEquals("O lacre exige uma data futura.", temporalLockFutureDateErrorMessage())
        assertEquals("Lacrar no tempo", temporalLockDialogTitle())
        assertEquals("Duração do lacre:", temporalLockPresetSectionLabel())
    }

    @Test
    fun crossConstraintParadoxPreventionContract() {
        val lockInstant = Instant.parse("2026-07-01T00:00:00Z")

        // 1. validateTemporalLockAgainstExpiration (Lock must unlock BEFORE expiration)
        // Null expiresAt allows any temporal lock
        assertTrue(validateTemporalLockAgainstExpiration(lockInstant, null))

        // Lock strictly before expiration is valid
        val laterExpiry = Instant.parse("2026-07-02T00:00:00Z")
        assertTrue(validateTemporalLockAgainstExpiration(lockInstant, laterExpiry))

        // Lock at exact expiration instant is invalid (paradoxical: unlocks as note is destroyed)
        assertFalse(validateTemporalLockAgainstExpiration(lockInstant, lockInstant))

        // Lock after expiration is invalid (paradoxical: memory sealed forever before destruction)
        val earlierExpiry = Instant.parse("2026-06-30T00:00:00Z")
        assertFalse(validateTemporalLockAgainstExpiration(lockInstant, earlierExpiry))

        // 2. validateEphemeralAgainstTemporalLock (Expiration must occur AFTER temporal lock)
        val expiryInstant = Instant.parse("2026-08-01T00:00:00Z")

        // Null lockedUntil allows any ephemeral expiration
        assertTrue(validateEphemeralAgainstTemporalLock(expiryInstant, null))

        // Expiration strictly after unlock is valid
        val earlierLock = Instant.parse("2026-07-15T00:00:00Z")
        assertTrue(validateEphemeralAgainstTemporalLock(expiryInstant, earlierLock))

        // Expiration at exact unlock instant is invalid
        assertFalse(validateEphemeralAgainstTemporalLock(expiryInstant, expiryInstant))

        // Expiration before unlock is invalid
        val laterLock = Instant.parse("2026-08-15T00:00:00Z")
        assertFalse(validateEphemeralAgainstTemporalLock(expiryInstant, laterLock))

        // 3. User Copy verification
        assertEquals(
            "O lacre deve terminar antes da expiração da nota efêmera.",
            temporalLockExpirationConflictErrorMessage(),
        )
        assertEquals(
            "A validade da nota deve ser posterior ao término do lacre temporal.",
            ephemeralLockConflictErrorMessage(),
        )
    }

    @Test
    fun ephemeralExpirationInstantCalculationAndBoundaryContract() {
        val today = LocalDate.of(2026, 5, 10)
        val zoneUtc = ZoneId.of("UTC")

        // 1. Presets (2d, 7d, 30d)
        val twoDays = calculateEphemeralExpirationInstant(today, 2L, zoneUtc)
        val sevenDays = calculateEphemeralExpirationInstant(today, 7L, zoneUtc)
        val thirtyDays = calculateEphemeralExpirationInstant(today, 30L, zoneUtc)

        assertEquals(Instant.parse("2026-05-12T00:00:00Z"), twoDays)
        assertEquals(Instant.parse("2026-05-17T00:00:00Z"), sevenDays)
        assertEquals(Instant.parse("2026-06-09T00:00:00Z"), thirtyDays)

        // 2. Entry.isExpired boundary contract
        val expiresAt = Instant.parse("2026-06-01T12:00:00Z")
        val ephemeralEntry = Entry(
            id = "test-ephemeral",
            createdAt = baseInstant,
            originalCreatedAt = baseInstant,
            originalTimeZone = "UTC",
            updatedAt = baseInstant,
            source = EntrySource.NATIVE,
            content = "Nota efêmera sob teste de fronteira",
            contentFormat = ContentFormat.PLAIN_TEXT,
            returnMode = ReturnMode.ELIGIBLE,
            expiresAt = expiresAt,
        )

        // Before expiration -> not expired
        assertFalse(ephemeralEntry.isExpired(expiresAt.minusMillis(1)))
        assertFalse(ephemeralEntry.isExpired(expiresAt.minus(1, ChronoUnit.HOURS)))

        // Exactly at expiration instant -> not expired (now.isAfter(expiresAt) is false)
        assertFalse(ephemeralEntry.isExpired(expiresAt))

        // 1 ms after expiration -> expired
        assertTrue(ephemeralEntry.isExpired(expiresAt.plusMillis(1)))
        assertTrue(ephemeralEntry.isExpired(expiresAt.plus(1, ChronoUnit.HOURS)))

        // Permanent entry (expiresAt == null) is never expired
        val permanentEntry = ephemeralEntry.copy(id = "test-perm", expiresAt = null)
        assertFalse(permanentEntry.isExpired(expiresAt.plus(1000, ChronoUnit.DAYS)))

        // 3. Semantics and Copy
        assertEquals("Nota efêmera", ephemeralDialogTitle())
        assertEquals("Tornar permanente", ephemeralRemoveButtonText())
    }

    @Test
    fun fioServiceFailClosedProtectionForLockedAndExpiredEntriesContract() = runBlocking {
        val repo = InMemoryTestRepository()
        val service = FioService(repo, clock, idGen)

        val lockFuture = baseInstant.plus(7, ChronoUnit.DAYS)
        val expirePast = baseInstant.minus(1, ChronoUnit.HOURS)

        val lockedEntry = service.saveEntry("Nota com lacre temporal")
        service.lockEntry(lockedEntry.id, lockFuture)

        val expiredEntry = service.saveEntry("Nota com validade expirada", expiresAt = expirePast)
        val openEntry = service.saveEntry("Nota livre para edição e observações")

        // 1. Locked entry fails closed
        try {
            service.editEntry(lockedEntry.id, "Tentativa de adulteração")
            fail("Expected IllegalStateException on editing locked entry")
        } catch (e: IllegalStateException) {
            assertTrue(e.message?.contains("Locked entries cannot be edited until the lock expires") == true)
        }

        try {
            service.addObservation(lockedEntry.id, "Tentativa de observação em nota lacrada")
            fail("Expected IllegalStateException on observing locked entry")
        } catch (e: IllegalStateException) {
            assertTrue(e.message?.contains("Locked entry cannot receive observations until lock expires") == true)
        }

        // 2. Expired entry fails closed
        try {
            service.editEntry(expiredEntry.id, "Tentativa de editar nota expirada")
            fail("Expected IllegalStateException on editing expired entry")
        } catch (e: IllegalStateException) {
            assertTrue(e.message?.contains("Expired entries cannot be edited") == true)
        }

        try {
            service.addObservation(expiredEntry.id, "Tentativa de observar nota expirada")
            fail("Expected IllegalStateException on observing expired entry")
        } catch (e: IllegalStateException) {
            assertTrue(e.message?.contains("Expired entry cannot receive observations") == true)
        }

        // 3. Open entry succeeds for both actions
        service.editEntry(openEntry.id, "Texto atualizado com sucesso")
        val updated = repo.findEntry(openEntry.id)
        assertNotNull(updated)
        assertEquals("Texto atualizado com sucesso", updated!!.content)

        val observation = service.addObservation(openEntry.id, "Observação livre e válida")
        assertEquals("Observação livre e válida", observation.content)
        assertEquals(openEntry.id, observation.entryId)
    }

    @Test
    fun ephemeralAutoPurgeGracePeriodAndActivePreservationContract() = runBlocking {
        val repo = InMemoryTestRepository()
        val service = FioService(repo, clock, idGen)

        val pastExpire = baseInstant.minus(2, ChronoUnit.HOURS)
        val futureExpire = baseInstant.plus(5, ChronoUnit.DAYS)

        val expiredEntry = service.saveEntry("Nota efêmera que expirou", expiresAt = pastExpire)
        val activeEphemeral = service.saveEntry("Nota efêmera ainda ativa", expiresAt = futureExpire)
        val permanentEntry = service.saveEntry("Nota permanente intocável")

        // Initial state: 3 active entries, 0 deleted
        assertEquals(3, repo.observeActiveEntries().first().size)
        assertEquals(0, repo.observeDeletedEntries().first().size)

        // Process expiration
        val processedCount = service.processExpiredEphemeralEntries()
        assertEquals(1, processedCount)

        // Active list now contains only non-expired entries
        val activeEntries = repo.observeActiveEntries().first()
        assertEquals(2, activeEntries.size)
        assertTrue(activeEntries.any { it.id == activeEphemeral.id })
        assertTrue(activeEntries.any { it.id == permanentEntry.id })
        assertFalse(activeEntries.any { it.id == expiredEntry.id })

        // Deleted list contains the expired entry with 30-day retention grace period
        val deletedEntries = repo.observeDeletedEntries().first()
        assertEquals(1, deletedEntries.size)
        val trashed = deletedEntries[0]
        assertEquals(expiredEntry.id, trashed.id)
        assertEquals(baseInstant, trashed.deletedAt)

        val expectedPurgeAfter = baseInstant.plus(RECENTLY_DELETED_RETENTION_DAYS, ChronoUnit.DAYS)
        assertEquals(expectedPurgeAfter, trashed.purgeAfter)

        // Second pass is idempotent and processes 0 entries
        val secondPassCount = service.processExpiredEphemeralEntries()
        assertEquals(0, secondPassCount)

        // Recovering the expired entry from trash clears its expiration date (becomes permanent)
        service.recoverEntry(expiredEntry.id)
        val restored = repo.findEntry(expiredEntry.id)
        assertNotNull(restored)
        assertNull(restored!!.deletedAt)
        assertNull(restored.purgeAfter)
        assertNull(restored.expiresAt)

        // Third pass after recovery does not re-expire it
        val thirdPassCount = service.processExpiredEphemeralEntries()
        assertEquals(0, thirdPassCount)
        assertEquals(3, repo.observeActiveEntries().first().size)
    }

    private class InMemoryTestRepository : FioRepository {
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
                deleteEntry(entry.id, nowMillis, nowMillis + RECENTLY_DELETED_RETENTION_DAYS * 86_400_000L)
            }
            return expired.size
        }
    }
}
