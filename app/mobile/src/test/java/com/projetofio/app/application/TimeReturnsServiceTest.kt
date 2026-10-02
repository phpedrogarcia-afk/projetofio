package com.projetofio.app.application

import com.projetofio.app.domain.AppSettings
import com.projetofio.app.domain.Draft
import com.projetofio.app.domain.Entry
import com.projetofio.app.domain.FioRepository
import com.projetofio.app.domain.IdGenerator
import com.projetofio.app.domain.NotificationPermissionObserved
import com.projetofio.app.domain.ReturnAttempt
import com.projetofio.app.domain.ReturnCancelReason
import com.projetofio.app.domain.ReturnConsentState
import com.projetofio.app.domain.ReturnMode
import com.projetofio.app.domain.ReturnRandom
import com.projetofio.app.domain.ReturnRepository
import com.projetofio.app.domain.ReturnState
import com.projetofio.app.domain.TimeReturnEngine
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TimeReturnsServiceTest {
    private val now = Instant.parse("2026-08-13T15:00:00Z")
    private val zone = ZoneId.of("America/Sao_Paulo")

    @Test
    fun disabledBuildCannotActivateAndCancelsWork() = runBlocking {
        val fixture = fixture(enabled = false)
        assertTrue(runCatching { fixture.service.enableReturns() }.isFailure)
        fixture.service.reconcile()
        assertEquals(1, fixture.scheduler.cancelCalls)
        assertTrue(fixture.repository.history.isEmpty())
    }

    @Test
    fun explicitConsentCreatesOneIdempotentPendingReturn() = runBlocking {
        val fixture = fixture()
        fixture.repository.active.value = listOf(oldEntry())

        fixture.service.enableReturns()
        fixture.service.reconcile()
        fixture.service.reconcile()

        assertEquals(ReturnConsentState.ENABLED, fixture.repository.settings.returnConsentState)
        assertEquals(1, fixture.repository.history.size)
        assertEquals(ReturnState.NOTIFIED, fixture.repository.history.single().state)
        assertEquals(listOf(fixture.repository.history.single().id), fixture.notifications.posted)
        assertNotNull(fixture.service.pendingReturnId())
    }

    @Test
    fun deniedNotificationKeepsOneQuietLocalPendingReturn() = runBlocking {
        val fixture = fixture(canNotify = false)
        fixture.repository.active.value = listOf(oldEntry())

        fixture.service.enableReturns()
        fixture.service.reconcile()

        assertEquals(ReturnState.SCHEDULED, fixture.repository.history.single().state)
        assertTrue(fixture.notifications.posted.isEmpty())
        assertNotNull(fixture.service.pendingReturnId())
    }

    @Test
    fun openedReturnCanBecomeNeverAndCannotBeSelectedAgain() = runBlocking {
        val fixture = fixture()
        fixture.repository.active.value = listOf(oldEntry())
        fixture.service.enableReturns()
        fixture.service.reconcile()
        val id = checkNotNull(fixture.service.pendingReturnId())

        val opened = fixture.service.openReturn(id)
        assertNotNull(opened)
        fixture.service.neverReturn(id)

        assertEquals(ReturnMode.NEVER, fixture.repository.active.value.single().returnMode)
        assertEquals(1, fixture.repository.active.value.single().returnCount)
        assertEquals(ReturnState.DISMISSED, fixture.repository.history.single().state)
        assertNull(fixture.service.pendingReturnId())
        assertTrue(id in fixture.notifications.cancelled)
    }

    @Test
    fun pauseCancelsPendingAndCoreEntriesRemainAvailable() = runBlocking {
        val fixture = fixture(canNotify = false)
        fixture.repository.active.value = listOf(oldEntry())
        fixture.service.enableReturns()
        fixture.service.pauseReturns()

        assertEquals(ReturnConsentState.PAUSED, fixture.repository.settings.returnConsentState)
        assertEquals(ReturnState.CANCELLED, fixture.repository.history.single().state)
        assertEquals("texto sintético antigo", fixture.repository.active.value.single().content)
        assertTrue(fixture.repository.history.single().id in fixture.notifications.cancelled)
        assertNull(fixture.service.pendingReturnId())
    }

    @Test
    fun quietHourChangeSupersedesPendingAndCancelsItsNotification() = runBlocking {
        val fixture = fixture(canNotify = false)
        fixture.repository.active.value = listOf(oldEntry())
        fixture.service.enableReturns()
        val oldId = checkNotNull(fixture.service.pendingReturnId())

        fixture.service.setQuietHours(startMinute = 22 * 60, endMinute = 9 * 60)

        val superseded = fixture.repository.history.first { it.id == oldId }
        assertEquals(ReturnState.CANCELLED, superseded.state)
        assertEquals(ReturnCancelReason.SUPERSEDED, superseded.cancelReason)
        assertTrue(oldId in fixture.notifications.cancelled)
    }

    @Test
    fun pendingReturnCancelledIfEntryLockedBeforeDelivery() = runBlocking {
        val fixture = fixture(canNotify = true)
        val entry = oldEntry()
        fixture.repository.active.value = listOf(entry)
        fixture.service.enableReturns()
        fixture.service.reconcile()
        val pendingId = checkNotNull(fixture.service.pendingReturnId())

        // Entry is locked after being scheduled
        fixture.repository.active.value = listOf(entry.copy(lockedUntil = now.plusSeconds(86_400)))
        fixture.service.reconcile()

        val attempt = fixture.repository.history.first { it.id == pendingId }
        assertEquals(ReturnState.CANCELLED, attempt.state)
        assertEquals(ReturnCancelReason.INELIGIBLE, attempt.cancelReason)
        assertTrue(pendingId in fixture.notifications.cancelled)
        assertNull(fixture.service.pendingReturnId())
    }

    @Test
    fun pendingReturnCancelledIfEntryExpiredBeforeDelivery() = runBlocking {
        val fixture = fixture(canNotify = true)
        val entry = oldEntry()
        fixture.repository.active.value = listOf(entry)
        fixture.service.enableReturns()
        fixture.service.reconcile()
        val pendingId = checkNotNull(fixture.service.pendingReturnId())

        // Entry expires after being scheduled
        fixture.repository.active.value = listOf(entry.copy(expiresAt = now.minusSeconds(3600)))
        fixture.service.reconcile()

        val attempt = fixture.repository.history.first { it.id == pendingId }
        assertEquals(ReturnState.CANCELLED, attempt.state)
        assertEquals(ReturnCancelReason.INELIGIBLE, attempt.cancelReason)
        assertTrue(pendingId in fixture.notifications.cancelled)
        assertNull(fixture.service.pendingReturnId())
    }

    @Test
    fun openReturnFailsClosedAndCancelsIfEntryLockedOrExpired() = runBlocking {
        val fixture = fixture(canNotify = false)
        val entry = oldEntry()
        fixture.repository.active.value = listOf(entry)
        fixture.service.enableReturns()
        fixture.service.reconcile()
        val pendingId = checkNotNull(fixture.service.pendingReturnId())

        // Entry is locked
        fixture.repository.active.value = listOf(entry.copy(lockedUntil = now.plusSeconds(86_400)))
        val opened = fixture.service.openReturn(pendingId)
        assertNull(opened)

        val attempt = fixture.repository.history.first { it.id == pendingId }
        assertEquals(ReturnState.CANCELLED, attempt.state)
        assertEquals(ReturnCancelReason.INELIGIBLE, attempt.cancelReason)
    }

    @Test
    fun reconcileAfterRebootExpiresAttemptIfWindowPassed() = runBlocking {
        val fixture = fixture(canNotify = true)
        val entry = oldEntry()
        fixture.repository.active.value = listOf(entry)
        fixture.service.enableReturns()
        fixture.service.reconcile()
        val pendingId = checkNotNull(fixture.service.pendingReturnId())

        // Simulate time passing (e.g. device rebooted after delivery window expired)
        val attempt = fixture.repository.history.first { it.id == pendingId }
        val expiredAttempt = attempt.copy(
            windowStart = now.minusSeconds(120),
            windowEnd = now.minusSeconds(60),
            scheduledAt = now.minusSeconds(120),
        )
        fixture.repository.updateReturn(expiredAttempt)

        fixture.service.reconcile()

        val updated = fixture.repository.history.first { it.id == pendingId }
        assertEquals(ReturnState.EXPIRED, updated.state)
        assertTrue(pendingId in fixture.notifications.cancelled)
        assertTrue(fixture.scheduler.cancelCalls > 0)
    }

    @Test
    fun reconcileCancelsPendingReturnIfEntrySoftDeleted() = runBlocking {
        val fixture = fixture(canNotify = true)
        val entry = oldEntry()
        fixture.repository.active.value = listOf(entry)
        fixture.service.enableReturns()
        fixture.service.reconcile()
        val pendingId = checkNotNull(fixture.service.pendingReturnId())

        // Entry is soft-deleted while return was scheduled (Invariant I-12: deletedAt <=> purgeAfter)
        fixture.repository.active.value = listOf(
            entry.copy(
                deletedAt = now.minusSeconds(30),
                purgeAfter = now.plusSeconds(30L * 86_400),
            ),
        )
        fixture.service.reconcile()

        val updated = fixture.repository.history.first { it.id == pendingId }
        assertEquals(ReturnState.CANCELLED, updated.state)
        assertEquals(ReturnCancelReason.INELIGIBLE, updated.cancelReason)
        assertTrue(pendingId in fixture.notifications.cancelled)
        assertNull(fixture.service.pendingReturnId())
    }

    @Test
    fun reconcileCancelsPendingReturnIfEntryReturnModeBecomesNever() = runBlocking {
        val fixture = fixture(canNotify = true)
        val entry = oldEntry()
        fixture.repository.active.value = listOf(entry)
        fixture.service.enableReturns()
        fixture.service.reconcile()
        val pendingId = checkNotNull(fixture.service.pendingReturnId())

        // Entry return mode is changed to NEVER externally
        fixture.repository.active.value = listOf(entry.copy(returnMode = ReturnMode.NEVER))
        fixture.service.reconcile()

        val updated = fixture.repository.history.first { it.id == pendingId }
        assertEquals(ReturnState.CANCELLED, updated.state)
        assertEquals(ReturnCancelReason.INELIGIBLE, updated.cancelReason)
        assertTrue(pendingId in fixture.notifications.cancelled)
        assertNull(fixture.service.pendingReturnId())
    }

    @Test
    fun resumeReturnsRestoresEnabledStateAndSchedulesPendingReturn() = runBlocking {
        val fixture = fixture(canNotify = true)
        val entry1 = oldEntry()
        val entry2 = Entry(
            id = "synthetic-old-entry-2",
            createdAt = now.minusSeconds(45L * 86_400),
            originalCreatedAt = now.minusSeconds(45L * 86_400),
            originalTimeZone = zone.id,
            updatedAt = now.minusSeconds(45L * 86_400),
            content = "segunda memória antiga elegível",
        )
        fixture.repository.active.value = listOf(entry1, entry2)
        fixture.service.enableReturns()
        fixture.service.reconcile()
        assertNotNull(fixture.service.pendingReturnId())

        // Pause returns
        fixture.service.pauseReturns()
        assertEquals(ReturnConsentState.PAUSED, fixture.repository.settings.returnConsentState)
        assertNotNull(fixture.repository.settings.returnsPausedAt)
        assertNull(fixture.service.pendingReturnId())

        // Resume returns
        fixture.service.resumeReturns()
        assertEquals(ReturnConsentState.ENABLED, fixture.repository.settings.returnConsentState)
        assertNull(fixture.repository.settings.returnsPausedAt)
        val resumedPendingId = fixture.service.pendingReturnId()
        assertNotNull(resumedPendingId)
    }

    @Test
    fun dismissReturnTransitionsOpenedReturnToDismissedWithTimestamp() = runBlocking {
        val fixture = fixture(canNotify = false)
        fixture.repository.active.value = listOf(oldEntry())
        fixture.service.enableReturns()
        fixture.service.reconcile()
        val pendingId = checkNotNull(fixture.service.pendingReturnId())

        val opened = fixture.service.openReturn(pendingId)
        assertNotNull(opened)
        val openedAttempt = fixture.repository.history.first { it.id == pendingId }
        assertEquals(ReturnState.OPENED, openedAttempt.state)
        assertEquals(now, openedAttempt.openedAt)

        fixture.service.dismissReturn(pendingId)
        val dismissedAttempt = fixture.repository.history.first { it.id == pendingId }
        assertEquals(ReturnState.DISMISSED, dismissedAttempt.state)
        assertEquals(now, dismissedAttempt.dismissedAt)
    }

    @Test
    fun observeNotificationPermissionUpdatesSettingsPersistently() = runBlocking {
        val fixture = fixture(canNotify = false)
        assertEquals(NotificationPermissionObserved.UNKNOWN, fixture.repository.settings.notificationPermissionObserved)

        fixture.service.observeNotificationPermission(NotificationPermissionObserved.GRANTED)
        assertEquals(NotificationPermissionObserved.GRANTED, fixture.repository.settings.notificationPermissionObserved)

        fixture.service.observeNotificationPermission(NotificationPermissionObserved.DENIED)
        assertEquals(NotificationPermissionObserved.DENIED, fixture.repository.settings.notificationPermissionObserved)
    }

    @Test
    fun cancelExternalReferencesCancelsNotificationsAndSchedulerCleanly() = runBlocking {
        val fixture = fixture(canNotify = true)
        fixture.service.cancelExternalReferences(listOf("ext-ret-1", "ext-ret-2"))

        assertTrue("ext-ret-1" in fixture.notifications.cancelled)
        assertTrue("ext-ret-2" in fixture.notifications.cancelled)
        assertTrue(fixture.scheduler.cancelCalls > 0)
    }

    @Test
    fun setQuietHoursValidatesBoundaryRangesAndSkipsRedundantChanges() = runBlocking {
        val fixture = fixture(canNotify = false)
        fixture.repository.active.value = listOf(oldEntry())
        fixture.service.enableReturns()
        val originalPendingId = checkNotNull(fixture.service.pendingReturnId())

        // Boundary checks: must be in 0 until 1440
        assertTrue(runCatching { fixture.service.setQuietHours(-1, 600) }.isFailure)
        assertTrue(runCatching { fixture.service.setQuietHours(600, 1440) }.isFailure)
        assertTrue(runCatching { fixture.service.setQuietHours(1440, 300) }.isFailure)

        // Calling with current quiet hours is a no-op: does not supersede pending return
        val currentStart = fixture.repository.settings.quietHoursStartMinute
        val currentEnd = fixture.repository.settings.quietHoursEndMinute
        fixture.service.setQuietHours(currentStart, currentEnd)
        assertEquals(originalPendingId, fixture.service.pendingReturnId())

        // Updating quiet hours to new values updates settings and supersedes previous pending return
        fixture.service.setQuietHours(23 * 60, 6 * 60)
        assertEquals(23 * 60, fixture.repository.settings.quietHoursStartMinute)
        assertEquals(6 * 60, fixture.repository.settings.quietHoursEndMinute)

        val supersededAttempt = fixture.repository.history.first { it.id == originalPendingId }
        assertEquals(ReturnState.CANCELLED, supersededAttempt.state)
        assertEquals(ReturnCancelReason.SUPERSEDED, supersededAttempt.cancelReason)
        assertTrue(originalPendingId in fixture.notifications.cancelled)

        // Calling again with identical values is a no-op
        fixture.service.setQuietHours(23 * 60, 6 * 60)
        assertEquals(23 * 60, fixture.repository.settings.quietHoursStartMinute)
    }

    @Test
    fun openReturnFailsClosedIfConsentStateNotEnabled() = runBlocking {
        val fixture = fixture(canNotify = false)
        fixture.repository.active.value = listOf(oldEntry())
        fixture.service.enableReturns()
        fixture.service.reconcile()
        val pendingId = checkNotNull(fixture.service.pendingReturnId())

        // Simulate consent state changed to NOT_CONFIGURED
        fixture.repository.settings = fixture.repository.settings.copy(
            returnConsentState = ReturnConsentState.NOT_CONFIGURED,
        )

        val opened = fixture.service.openReturn(pendingId)
        assertNull(opened)

        val attempt = fixture.repository.history.first { it.id == pendingId }
        assertEquals(ReturnState.CANCELLED, attempt.state)
        assertEquals(ReturnCancelReason.INELIGIBLE, attempt.cancelReason)
        assertTrue(pendingId in fixture.notifications.cancelled)
    }

    @Test
    fun openReturnIncrementsReturnCountAndUpdatesLastReturnedAt() = runBlocking {
        val fixture = fixture(canNotify = false)
        val initialEntry = oldEntry().copy(returnCount = 2, lastReturnedAt = now.minusSeconds(86_400 * 30))
        fixture.repository.active.value = listOf(initialEntry)
        fixture.service.enableReturns()
        fixture.service.reconcile()
        val pendingId = checkNotNull(fixture.service.pendingReturnId())

        val opened = fixture.service.openReturn(pendingId)
        assertNotNull(opened)
        assertEquals(initialEntry.id, opened!!.entry.id)

        val updatedEntry = fixture.repository.findEntry(initialEntry.id)
        assertNotNull(updatedEntry)
        assertEquals(3, updatedEntry!!.returnCount)
        assertEquals(now, updatedEntry.lastReturnedAt)
        assertEquals(now, updatedEntry.updatedAt)

        val attempt = fixture.repository.history.first { it.id == pendingId }
        assertEquals(ReturnState.OPENED, attempt.state)
        assertEquals(now, attempt.openedAt)
    }

    @Test
    fun neverReturnOnPendingAttemptSetsModeNeverAndCancelsWithEntryNeverReason() = runBlocking {
        val fixture = fixture(canNotify = true)
        val entry = oldEntry()
        fixture.repository.active.value = listOf(entry)
        fixture.service.enableReturns()
        fixture.service.reconcile()
        val pendingId = checkNotNull(fixture.service.pendingReturnId())

        // Call neverReturn directly on pending return
        fixture.service.neverReturn(pendingId)

        val updatedEntry = fixture.repository.findEntry(entry.id)
        assertNotNull(updatedEntry)
        assertEquals(ReturnMode.NEVER, updatedEntry!!.returnMode)
        assertEquals(now, updatedEntry.updatedAt)

        val attempt = fixture.repository.history.first { it.id == pendingId }
        assertEquals(ReturnState.CANCELLED, attempt.state)
        assertEquals(ReturnCancelReason.ENTRY_NEVER, attempt.cancelReason)
        assertTrue(pendingId in fixture.notifications.cancelled)
        assertNull(fixture.service.pendingReturnId())
    }

    @Test
    fun reconcilePendingTransitionsScheduledToNotifiedWhenDue() = runBlocking {
        val fixture = fixture(canNotify = true)
        val entry = oldEntry()
        fixture.repository.active.value = listOf(entry)
        val scheduledAttempt = ReturnAttempt(
            id = "pending-scheduled-1",
            entryId = entry.id,
            state = ReturnState.SCHEDULED,
            createdAt = now.minusSeconds(3600),
            windowStart = now.minusSeconds(60),
            windowEnd = now.plusSeconds(86_400),
            scheduledAt = now.minusSeconds(60),
            ageBucket = com.projetofio.app.domain.AgeBucket.DAYS_30_89,
        )
        fixture.repository.insertReturnIfNoPending(scheduledAttempt)
        fixture.service.enableReturns()

        fixture.service.reconcile()

        val attempt = fixture.repository.history.first { it.id == "pending-scheduled-1" }
        assertEquals(ReturnState.NOTIFIED, attempt.state)
        assertEquals(now, attempt.notifiedAt)
        assertTrue("pending-scheduled-1" in fixture.notifications.posted)
    }

    private fun fixture(enabled: Boolean = true, canNotify: Boolean = true): Fixture {
        val repository = MemoryRepositories()
        val scheduler = RecordingScheduler()
        val notifications = RecordingNotifications(canNotify)
        var nextId = 0
        val service = TimeReturnsService(
            entries = repository,
            returns = repository,
            engine = TimeReturnEngine(ReturnRandom { 0 }),
            scheduler = scheduler,
            notifications = notifications,
            clock = Clock.fixed(now, zone),
            ids = IdGenerator { "synthetic-return-${++nextId}" },
            engineeringEnabled = enabled,
        )
        return Fixture(service, repository, scheduler, notifications)
    }

    private fun oldEntry() = Entry(
        id = "synthetic-old-entry",
        createdAt = now.minusSeconds(40L * 86_400),
        originalCreatedAt = now.minusSeconds(40L * 86_400),
        originalTimeZone = zone.id,
        updatedAt = now.minusSeconds(40L * 86_400),
        content = "texto sintético antigo",
    )

    private data class Fixture(
        val service: TimeReturnsService,
        val repository: MemoryRepositories,
        val scheduler: RecordingScheduler,
        val notifications: RecordingNotifications,
    )

    private class RecordingScheduler : ReturnOpportunityScheduler {
        val scheduled = mutableListOf<Instant>()
        var cancelCalls = 0
        override suspend fun schedule(at: Instant) { scheduled += at }
        override suspend fun cancel() { cancelCalls++ }
    }

    private class RecordingNotifications(private val allowed: Boolean) : ReturnNotificationGateway {
        val posted = mutableListOf<String>()
        val cancelled = mutableListOf<String>()
        override fun canPostNotifications() = allowed
        override fun createChannel() = Unit
        override fun post(returnId: String) { posted += returnId }
        override fun cancel(returnId: String) { cancelled += returnId }
    }

    private class MemoryRepositories : FioRepository, ReturnRepository {
        val active = MutableStateFlow<List<Entry>>(emptyList())
        private val deleted = MutableStateFlow<List<Entry>>(emptyList())
        val history = mutableListOf<ReturnAttempt>()
        var settings = AppSettings()

        override fun observeActiveEntries(): Flow<List<Entry>> = active
        override fun observeDeletedEntries(): Flow<List<Entry>> = deleted
        override suspend fun findEntry(id: String) = (active.value + deleted.value).find { it.id == id }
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
        override suspend fun purgeExpired(nowMillis: Long) = 0
        override suspend fun loadSettings() = settings
        override suspend fun saveSettings(settings: AppSettings) { this.settings = settings }
        override suspend fun setFavorite(id: String, isFavorite: Boolean) = Unit
        override suspend fun setPinned(id: String, isPinned: Boolean) = Unit
        override suspend fun lockEntry(id: String, lockedUntilMillis: Long) = Unit
        override suspend fun addObservation(observation: com.projetofio.app.domain.EntryObservation) = Unit
        override suspend fun loadObservations(entryId: String): List<com.projetofio.app.domain.EntryObservation> = emptyList()
        override fun observeObservations(entryId: String): Flow<List<com.projetofio.app.domain.EntryObservation>> = MutableStateFlow(emptyList())
        override suspend fun processExpiredEphemeralEntries(nowMillis: Long): Int = 0
        override suspend fun loadReturnHistory() = history.toList()

        override suspend fun loadReturnsForEntry(entryId: String) = history.filter { it.entryId == entryId }
        override suspend fun findReturn(id: String) = history.find { it.id == id }
        override suspend fun insertReturnIfNoPending(attempt: ReturnAttempt): Boolean {
            if (history.any { it.state in setOf(ReturnState.SELECTED, ReturnState.SCHEDULED, ReturnState.NOTIFIED) }) return false
            history += attempt
            return true
        }
        override suspend fun updateReturn(attempt: ReturnAttempt) {
            val index = history.indexOfFirst { it.id == attempt.id }
            check(index >= 0)
            history[index] = attempt
        }
        override suspend fun cancelPendingReturnsForEntry(id: String, atMillis: Long, reason: ReturnCancelReason): Int =
            cancelMatching(atMillis, reason) { it.entryId == id }
        override suspend fun cancelAllPendingReturns(atMillis: Long, reason: ReturnCancelReason): Int =
            cancelMatching(atMillis, reason) { true }

        private fun cancelMatching(atMillis: Long, reason: ReturnCancelReason, matches: (ReturnAttempt) -> Boolean): Int {
            var count = 0
            history.indices.forEach { index ->
                val item = history[index]
                if (matches(item) && item.state in setOf(ReturnState.SELECTED, ReturnState.SCHEDULED, ReturnState.NOTIFIED)) {
                    history[index] = item.copy(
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
