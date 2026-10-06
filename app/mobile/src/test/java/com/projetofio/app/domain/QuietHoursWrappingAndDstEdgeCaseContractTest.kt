package com.projetofio.app.domain

import com.projetofio.app.application.ReturnNotificationGateway
import com.projetofio.app.application.ReturnOpportunityScheduler
import com.projetofio.app.application.TimeReturnsService
import com.projetofio.app.ui.formatQuietHoursSentence
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit
import java.util.Random

/**
 * Hardening contract test for Quiet Hours wrapping, non-wrapping windows,
 * Daylight Saving Time (DST) gaps/overlaps, leap year traversal, and
 * quiet hours modification superseding under ADR-017, ADR-039, and Invariant I-01.
 */
class QuietHoursWrappingAndDstEdgeCaseContractTest {

    private val baseZone = ZoneId.of("America/Sao_Paulo")
    private val baseInstant = Instant.parse("2026-06-15T12:00:00Z")

    @Test
    fun wrappingQuietHoursCrossMidnightExclusionContract() {
        // Quiet hours: 22:00 (1320 min) to 08:00 (480 min). Allowed: [08:00, 22:00).
        val settings = AppSettings(
            returnConsentState = ReturnConsentState.ENABLED,
            quietHoursStartMinute = 22 * 60,
            quietHoursEndMinute = 8 * 60,
        )
        val entries = (1..6).map { idx ->
            createEntry("e-$idx", baseInstant.minus(idx.toLong() * 25, ChronoUnit.DAYS))
        }

        // 1. Evaluated during the day (14:30)
        val dayNow = ZonedDateTime.of(2026, 6, 15, 14, 30, 0, 0, baseZone).toInstant()
        val dayRng = Random(42)
        val dayEngine = TimeReturnEngine { dayRng.nextInt(it) }
        val dayDecision = dayEngine.evaluate(dayNow, baseZone, settings, entries, emptyList())
        assertTrue(dayDecision is TimeReturnDecision.Selected)
        val daySelected = dayDecision as TimeReturnDecision.Selected
        val dayLocal = daySelected.deliveryAt.atZone(baseZone)
        assertEquals(LocalDate.of(2026, 6, 15), dayLocal.toLocalDate())
        assertTrue("Day delivery hour must be >= 14 and < 22, was ${dayLocal.hour}", dayLocal.hour in 14..21)

        // 2. Evaluated late at night before midnight (23:45)
        val nightNow = ZonedDateTime.of(2026, 6, 15, 23, 45, 0, 0, baseZone).toInstant()
        val nightRng = Random(42)
        val nightEngine = TimeReturnEngine { nightRng.nextInt(it) }
        val nightDecision = nightEngine.evaluate(nightNow, baseZone, settings, entries, emptyList())
        assertTrue(nightDecision is TimeReturnDecision.Selected)
        val nightSelected = nightDecision as TimeReturnDecision.Selected
        val nightLocal = nightSelected.deliveryAt.atZone(baseZone)
        assertEquals(LocalDate.of(2026, 6, 16), nightLocal.toLocalDate())
        assertTrue("Night delivery must be deferred to next day daytime [08:00, 22:00)", nightLocal.hour in 8..21)

        // 3. Evaluated at dawn after midnight (04:15)
        val dawnNow = ZonedDateTime.of(2026, 6, 16, 4, 15, 0, 0, baseZone).toInstant()
        val dawnRng = Random(42)
        val dawnEngine = TimeReturnEngine { dawnRng.nextInt(it) }
        val dawnDecision = dawnEngine.evaluate(dawnNow, baseZone, settings, entries, emptyList())
        assertTrue(dawnDecision is TimeReturnDecision.Selected)
        val dawnSelected = dawnDecision as TimeReturnDecision.Selected
        val dawnLocal = dawnSelected.deliveryAt.atZone(baseZone)
        assertEquals(LocalDate.of(2026, 6, 16), dawnLocal.toLocalDate())
        assertTrue("Dawn delivery must be deferred to today daytime [08:00, 22:00)", dawnLocal.hour in 8..21)

        // 4. Sweep across 50 random seeds: 0 violations of [22:00, 08:00)
        val quietStart = LocalTime.of(22, 0)
        val quietEnd = LocalTime.of(8, 0)
        for (seed in 1L..50L) {
            val sweepRng = Random(seed)
            val engine = TimeReturnEngine { sweepRng.nextInt(it) }
            val decision = engine.evaluate(dayNow, baseZone, settings, entries, emptyList())
            val delivery = (decision as TimeReturnDecision.Selected).deliveryAt.atZone(baseZone).toLocalTime()
            val insideQuiet = delivery >= quietStart || delivery < quietEnd
            assertFalse("Seed $seed produced delivery inside quiet hours: $delivery", insideQuiet)
        }
    }

    @Test
    fun nonWrappingQuietHoursAllowedWindowCrossMidnightContract() {
        // Quiet hours: 13:00 (780 min) to 15:00 (900 min). Allowed window crosses midnight: [15:00, 13:00 next day).
        val settings = AppSettings(
            returnConsentState = ReturnConsentState.ENABLED,
            quietHoursStartMinute = 13 * 60,
            quietHoursEndMinute = 15 * 60,
        )
        val entries = (1..6).map { idx ->
            createEntry("e-nw-$idx", baseInstant.minus(idx.toLong() * 25, ChronoUnit.DAYS))
        }

        val quietStart = LocalTime.of(13, 0)
        val quietEnd = LocalTime.of(15, 0)

        // 1. Evaluated at 14:00 (inside quiet hours)
        val insideNow = ZonedDateTime.of(2026, 6, 15, 14, 0, 0, 0, baseZone).toInstant()
        val rng1 = Random(100)
        val decisionInside = TimeReturnEngine { rng1.nextInt(it) }.evaluate(insideNow, baseZone, settings, entries, emptyList())
        assertTrue(decisionInside is TimeReturnDecision.Selected)
        val localInside = (decisionInside as TimeReturnDecision.Selected).deliveryAt.atZone(baseZone).toLocalTime()
        assertFalse("Delivery must not fall inside 13:00-15:00", localInside >= quietStart && localInside < quietEnd)

        // 2. Evaluated at 23:30 (late evening allowed window)
        val eveningNow = ZonedDateTime.of(2026, 6, 15, 23, 30, 0, 0, baseZone).toInstant()
        val rng2 = Random(100)
        val decisionEvening = TimeReturnEngine { rng2.nextInt(it) }.evaluate(eveningNow, baseZone, settings, entries, emptyList())
        assertTrue(decisionEvening is TimeReturnDecision.Selected)
        val localEvening = (decisionEvening as TimeReturnDecision.Selected).deliveryAt.atZone(baseZone).toLocalTime()
        assertFalse("Delivery must not fall inside 13:00-15:00", localEvening >= quietStart && localEvening < quietEnd)

        // 3. Evaluated at 03:00 (dawn allowed window)
        val dawnNow = ZonedDateTime.of(2026, 6, 16, 3, 0, 0, 0, baseZone).toInstant()
        val rng3 = Random(100)
        val decisionDawn = TimeReturnEngine { rng3.nextInt(it) }.evaluate(dawnNow, baseZone, settings, entries, emptyList())
        assertTrue(decisionDawn is TimeReturnDecision.Selected)
        val localDawn = (decisionDawn as TimeReturnDecision.Selected).deliveryAt.atZone(baseZone).toLocalTime()
        assertFalse("Delivery must not fall inside 13:00-15:00", localDawn >= quietStart && localDawn < quietEnd)

        // 4. Sweep across 50 seeds
        for (seed in 1L..50L) {
            val sweepRng = Random(seed)
            val decision = TimeReturnEngine { sweepRng.nextInt(it) }.evaluate(insideNow, baseZone, settings, entries, emptyList())
            val delivery = (decision as TimeReturnDecision.Selected).deliveryAt.atZone(baseZone).toLocalTime()
            val inside = delivery >= quietStart && delivery < quietEnd
            assertFalse("Seed $seed produced delivery inside quiet hours: $delivery", inside)
        }
    }

    @Test
    fun daylightSavingTimeTransitionsAndAmbiguityContract() {
        val nyZone = ZoneId.of("America/New_York")
        val settings = AppSettings(
            returnConsentState = ReturnConsentState.ENABLED,
            quietHoursStartMinute = 21 * 60,
            quietHoursEndMinute = 8 * 60,
        )
        val pool = (1..5).map { idx ->
            createEntry("ny-$idx", Instant.parse("2026-01-01T00:00:00Z"))
        }

        // 1. Spring Forward (March 8, 2026 in New York): 02:00 -> 03:00 gap
        val springNow = ZonedDateTime.of(2026, 3, 8, 1, 30, 0, 0, nyZone).toInstant()
        val springRng = Random(7)
        val springDecision = TimeReturnEngine { springRng.nextInt(it) }.evaluate(springNow, nyZone, settings, pool, emptyList())
        assertTrue(springDecision is TimeReturnDecision.Selected)
        val springLocal = (springDecision as TimeReturnDecision.Selected).deliveryAt.atZone(nyZone)
        val quietStart = LocalTime.of(21, 0)
        val quietEnd = LocalTime.of(8, 0)
        val inQuietSpring = springLocal.toLocalTime() >= quietStart || springLocal.toLocalTime() < quietEnd
        assertFalse("Spring forward delivery must not be in quiet hours: $springLocal", inQuietSpring)

        // 2. Fall Back (November 1, 2026 in New York): 02:00 -> 01:00 overlap (25-hour day)
        val fallNow = ZonedDateTime.of(2026, 11, 1, 0, 30, 0, 0, nyZone).toInstant()
        val fallRng = Random(7)
        val fallDecision = TimeReturnEngine { fallRng.nextInt(it) }.evaluate(fallNow, nyZone, settings, pool, emptyList())
        assertTrue(fallDecision is TimeReturnDecision.Selected)
        val fallLocal = (fallDecision as TimeReturnDecision.Selected).deliveryAt.atZone(nyZone)
        val inQuietFall = fallLocal.toLocalTime() >= quietStart || fallLocal.toLocalTime() < quietEnd
        assertFalse("Fall back delivery must not be in quiet hours: $fallLocal", inQuietFall)

        // 3. Extreme fractional timezones (half-hour and 45-minute offsets)
        val fractionalZones = listOf(
            "Asia/Kathmandu",      // UTC+5:45
            "Pacific/Chatham",     // UTC+12:45 / +13:45
            "Australia/Adelaide",  // UTC+9:30 / +10:30
            "America/St_Johns",    // UTC-3:30 / -2:30
        )
        val testNow = Instant.parse("2026-07-20T12:00:00Z")
        for (zName in fractionalZones) {
            val z = ZoneId.of(zName)
            val fracRng = Random(42)
            val decision = TimeReturnEngine { fracRng.nextInt(it) }.evaluate(testNow, z, settings, pool, emptyList())
            assertTrue("Expected selected decision in zone $zName", decision is TimeReturnDecision.Selected)
            val localTime = (decision as TimeReturnDecision.Selected).deliveryAt.atZone(z).toLocalTime()
            val inside = localTime >= quietStart || localTime < quietEnd
            assertFalse("Fractional zone $zName delivery violated quiet hours: $localTime", inside)
        }
    }

    @Test
    fun leapYearAndCalendarBoundaryTransitionContract() {
        val utcZone = ZoneId.of("UTC")
        val settings = AppSettings(
            returnConsentState = ReturnConsentState.ENABLED,
            quietHoursStartMinute = 22 * 60,
            quietHoursEndMinute = 8 * 60,
        )

        // 1. Leap year 2024: traversal across February 29th
        val leapEntry = createEntry("leap-1", Instant.parse("2024-02-15T12:00:00Z"))
        val leapPool = listOf(
            leapEntry,
            createEntry("leap-2", Instant.parse("2024-02-10T12:00:00Z")),
            createEntry("leap-3", Instant.parse("2024-02-05T12:00:00Z")),
            createEntry("leap-4", Instant.parse("2024-02-01T12:00:00Z")),
        )
        val evalLeap = Instant.parse("2024-02-29T10:00:00Z")
        val leapCandidate = TimeReturnEngine { 0 }.nextBootstrapOpportunity(evalLeap, utcZone, leapPool, settings)
        assertNotNull("Candidate instant in leap year must not be null", leapCandidate)
        val leapCandidateDate = leapCandidate!!.atZone(utcZone).toLocalDate()
        // Oldest entry is Feb 1st + 7 days offset = Feb 8th. Since atAllowedStart < evalLeap, returns evalLeap (Feb 29).
        assertEquals(LocalDate.of(2024, 2, 29), leapCandidateDate)

        // 2. Year end boundary (2026-12-31 at 23:55 -> 2027-01-01)
        val yearEndNow = Instant.parse("2026-12-31T23:55:00Z")
        val yearEndEntries = (1..5).map { idx ->
            createEntry("ye-$idx", yearEndNow.minus(idx.toLong() * 30, ChronoUnit.DAYS))
        }
        val yearEndDecision = TimeReturnEngine { 0 }.evaluate(yearEndNow, utcZone, settings, yearEndEntries, emptyList())
        assertTrue(yearEndDecision is TimeReturnDecision.Selected)
        val yearEndDelivery = (yearEndDecision as TimeReturnDecision.Selected).deliveryAt.atZone(utcZone)
        assertEquals("Delivery must be scheduled on the new year 2027", 2027, yearEndDelivery.year)
        assertEquals("Delivery must be on January 1st", LocalDate.of(2027, 1, 1), yearEndDelivery.toLocalDate())
        assertEquals("Delivery must be at start of allowed window (08:00)", 8, yearEndDelivery.hour)
        assertEquals(0, yearEndDelivery.minute)
    }

    @Test
    fun setQuietHoursReconciliationAndSupersedingContract() = runBlocking {
        val testClock = Clock.fixed(baseInstant, baseZone)
        val memoryRepo = MemoryTestRepository()
        val scheduler = RecordingTestScheduler()
        val notifications = RecordingTestNotifications(allowed = true)
        val engine = TimeReturnEngine { 0 }
        var idCounter = 0

        val service = TimeReturnsService(
            entries = memoryRepo,
            returns = memoryRepo,
            engine = engine,
            scheduler = scheduler,
            notifications = notifications,
            clock = testClock,
            ids = IdGenerator { "attempt-${++idCounter}" },
            engineeringEnabled = true,
        )

        // 1. Boundary checks: must be in 0 until 1440
        assertTrue(runCatching { service.setQuietHours(-1, 480) }.isFailure)
        assertTrue(runCatching { service.setQuietHours(480, 1440) }.isFailure)
        assertTrue(runCatching { service.setQuietHours(1440, 200) }.isFailure)
        assertTrue(runCatching { service.setQuietHours(2000, 300) }.isFailure)

        // 2. Populate entries, enable returns, and establish pending return
        memoryRepo.active.value = (1..4).map { idx ->
            createEntry("entry-$idx", baseInstant.minus(idx.toLong() * 30, ChronoUnit.DAYS))
        }
        service.enableReturns()
        service.reconcile()

        val originalPendingId = checkNotNull(service.pendingReturnId())

        // 3. Redundant setting with identical values is a no-op: does not cancel or supersede
        val currentStart = memoryRepo.settings.quietHoursStartMinute
        val currentEnd = memoryRepo.settings.quietHoursEndMinute
        service.setQuietHours(currentStart, currentEnd)
        assertEquals(originalPendingId, service.pendingReturnId())

        // 4. Modifying quiet hours updates settings and supersedes previous pending return
        service.setQuietHours(23 * 60, 6 * 60)
        assertEquals(23 * 60, memoryRepo.settings.quietHoursStartMinute)
        assertEquals(6 * 60, memoryRepo.settings.quietHoursEndMinute)

        val supersededAttempt = memoryRepo.history.first { it.id == originalPendingId }
        assertEquals(ReturnState.CANCELLED, supersededAttempt.state)
        assertEquals(ReturnCancelReason.SUPERSEDED, supersededAttempt.cancelReason)
        assertTrue(originalPendingId in notifications.cancelled)

        // 5. Sentence formatting copy verification
        assertEquals("sem avisos das 21h00 às 8h00", formatQuietHoursSentence(21 * 60, 8 * 60))
        assertEquals("sem avisos das 22h00 às 9h00", formatQuietHoursSentence(22 * 60, 9 * 60))
        assertEquals("sem avisos das 0h00 às 6h00", formatQuietHoursSentence(0, 6 * 60))
        assertEquals("sem avisos das 23h59 às 0h01", formatQuietHoursSentence(23 * 60 + 59, 1))
    }

    private fun createEntry(id: String, createdAt: Instant): Entry = Entry(
        id = id,
        createdAt = createdAt,
        originalCreatedAt = createdAt,
        originalTimeZone = baseZone.id,
        updatedAt = createdAt,
        content = "Memória sintética de teste: $id",
    )

    private class RecordingTestScheduler : ReturnOpportunityScheduler {
        val scheduled = mutableListOf<Instant>()
        var cancelCalls = 0
        override suspend fun schedule(at: Instant) { scheduled += at }
        override suspend fun cancel() { cancelCalls++ }
    }

    private class RecordingTestNotifications(private val allowed: Boolean) : ReturnNotificationGateway {
        val posted = mutableListOf<String>()
        val cancelled = mutableListOf<String>()
        override fun canPostNotifications(): Boolean = allowed
        override fun createChannel() = Unit
        override fun post(returnId: String) { posted += returnId }
        override fun cancel(returnId: String) { cancelled += returnId }
    }

    private class MemoryTestRepository : FioRepository, ReturnRepository {
        val active = MutableStateFlow<List<Entry>>(emptyList())
        val history = mutableListOf<ReturnAttempt>()
        var settings = AppSettings()

        override fun observeActiveEntries(): Flow<List<Entry>> = active
        override fun observeDeletedEntries(): Flow<List<Entry>> = MutableStateFlow(emptyList())
        override suspend fun findEntry(id: String): Entry? = active.value.find { it.id == id }
        override suspend fun loadDraft(): Draft? = null
        override suspend fun saveDraft(draft: Draft) = Unit
        override suspend fun clearDraft() = Unit
        override suspend fun insertEntryAndClearDraft(entry: Entry) { active.value += entry }
        override suspend fun updateEntry(entry: Entry) {
            active.value = active.value.map { if (it.id == entry.id) entry else it }
        }
        override suspend fun deleteEntry(id: String, deletedAtMillis: Long, purgeAfterMillis: Long) = Unit
        override suspend fun recoverEntry(id: String) = Unit
        override suspend fun purgeEntry(id: String) = Unit
        override suspend fun purgeExpired(nowMillis: Long): Int = 0
        override suspend fun loadSettings(): AppSettings = settings
        override suspend fun saveSettings(settings: AppSettings) { this.settings = settings }
        override suspend fun setFavorite(id: String, isFavorite: Boolean) = Unit
        override suspend fun setPinned(id: String, isPinned: Boolean) = Unit
        override suspend fun lockEntry(id: String, lockedUntilMillis: Long) = Unit
        override suspend fun addObservation(observation: EntryObservation) = Unit
        override suspend fun loadObservations(entryId: String): List<EntryObservation> = emptyList()
        override fun observeObservations(entryId: String): Flow<List<EntryObservation>> = MutableStateFlow(emptyList())
        override suspend fun processExpiredEphemeralEntries(nowMillis: Long): Int = 0

        override suspend fun loadReturnHistory(): List<ReturnAttempt> = history.toList()
        override suspend fun loadReturnsForEntry(entryId: String): List<ReturnAttempt> = history.filter { it.entryId == entryId }
        override suspend fun findReturn(id: String): ReturnAttempt? = history.find { it.id == id }
        override suspend fun insertReturnIfNoPending(attempt: ReturnAttempt): Boolean {
            val pendingStates = setOf(ReturnState.SELECTED, ReturnState.SCHEDULED, ReturnState.NOTIFIED)
            if (history.any { it.state in pendingStates }) return false
            history.add(attempt)
            return true
        }
        override suspend fun updateReturn(attempt: ReturnAttempt) {
            val index = history.indexOfFirst { it.id == attempt.id }
            if (index >= 0) history[index] = attempt
        }
        override suspend fun cancelPendingReturnsForEntry(id: String, atMillis: Long, reason: ReturnCancelReason): Int {
            var count = 0
            val pendingStates = setOf(ReturnState.SELECTED, ReturnState.SCHEDULED, ReturnState.NOTIFIED)
            history.indices.forEach { i ->
                if (history[i].entryId == id && history[i].state in pendingStates) {
                    history[i] = history[i].copy(
                        state = ReturnState.CANCELLED,
                        cancelledAt = Instant.ofEpochMilli(atMillis),
                        cancelReason = reason,
                    )
                    count++
                }
            }
            return count
        }
        override suspend fun cancelAllPendingReturns(atMillis: Long, reason: ReturnCancelReason): Int {
            var count = 0
            val pendingStates = setOf(ReturnState.SELECTED, ReturnState.SCHEDULED, ReturnState.NOTIFIED)
            history.indices.forEach { i ->
                if (history[i].state in pendingStates) {
                    history[i] = history[i].copy(
                        state = ReturnState.CANCELLED,
                        cancelledAt = Instant.ofEpochMilli(atMillis),
                        cancelReason = reason,
                    )
                    count++
                }
            }
            return count
        }
    }
}
