package com.projetofio.app.ui

import com.projetofio.app.application.FioService
import com.projetofio.app.application.ImportService
import com.projetofio.app.application.ReturnNotificationGateway
import com.projetofio.app.application.ReturnOpportunityScheduler
import com.projetofio.app.application.TimeReturnsService
import com.projetofio.app.domain.AgeBucket
import com.projetofio.app.domain.AppLockMode
import com.projetofio.app.domain.AppSettings
import com.projetofio.app.domain.Draft
import com.projetofio.app.domain.Entry
import com.projetofio.app.domain.EntryObservation
import com.projetofio.app.domain.EntrySource
import com.projetofio.app.domain.FioRepository
import com.projetofio.app.domain.IdGenerator
import com.projetofio.app.domain.ImportBatch
import com.projetofio.app.domain.ImportCommit
import com.projetofio.app.domain.ImportRepository
import com.projetofio.app.domain.ImportRollbackResult
import com.projetofio.app.domain.LocalImportParser
import com.projetofio.app.domain.ReturnAttempt
import com.projetofio.app.domain.ReturnCancelReason
import com.projetofio.app.domain.ReturnConsentState
import com.projetofio.app.domain.ReturnMode
import com.projetofio.app.domain.ReturnPolicy
import com.projetofio.app.domain.ReturnRandom
import com.projetofio.app.domain.ReturnRepository
import com.projetofio.app.domain.ReturnState
import com.projetofio.app.domain.TimeReturnEngine
import java.io.IOException
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class FioViewModelEntryActionsTest {
    private val clock = Clock.fixed(Instant.parse("2026-09-28T12:00:00Z"), ZoneOffset.UTC)

    private fun sampleEntry(
        id: String = "entry-1",
        content: String = "Texto original intacto",
        isFavorite: Boolean = false,
        isPinned: Boolean = false,
        lockedUntil: Instant? = null,
        deletedAt: Instant? = null,
        purgeAfter: Instant? = null,
        expiresAt: Instant? = null,
        returnMode: ReturnMode = ReturnMode.ELIGIBLE,
        lastReturnedAt: Instant? = null,
        returnCount: Int = 0,
    ) = Entry(
        id = id,
        createdAt = clock.instant().minusSeconds(86400),
        originalCreatedAt = clock.instant().minusSeconds(86400),
        originalTimeZone = "America/Sao_Paulo",
        updatedAt = clock.instant().minusSeconds(86400),
        source = EntrySource.NATIVE,
        content = content,
        returnMode = returnMode,
        lastReturnedAt = lastReturnedAt,
        returnCount = returnCount,
        isFavorite = isFavorite,
        isPinned = isPinned,
        lockedUntil = lockedUntil,
        deletedAt = deletedAt,
        purgeAfter = purgeAfter,
        expiresAt = expiresAt,
    )

    private fun sampleReturnAttempt(
        id: String = "attempt-1",
        entryId: String = "entry-1",
        state: ReturnState = ReturnState.SCHEDULED,
        windowStart: Instant = clock.instant().minusSeconds(3600),
        windowEnd: Instant = clock.instant().plusSeconds(86400 * 7),
        scheduledAt: Instant? = clock.instant().minusSeconds(3600),
        ageBucket: AgeBucket = AgeBucket.DAYS_7_29,
    ) = ReturnAttempt(
        id = id,
        entryId = entryId,
        state = state,
        createdAt = clock.instant().minusSeconds(86400),
        scheduledAt = scheduledAt,
        windowStart = windowStart,
        windowEnd = windowEnd,
        ageBucket = ageBucket,
    )

    @Test
    fun editEntryUpdatesContentAndPreservesOriginalMetadata() {
        val repo = FakeEntryActionRepository()
        val entry = sampleEntry()
        repo.seed(listOf(entry))
        val vm = createViewModel(repo)
        ShadowLooper.idleMainLooper()

        assertEquals(1, vm.state.value.entries.size)
        assertEquals("Texto original intacto", vm.state.value.entries.first().content)

        vm.editEntry(entry.id, "Texto autobiográfico refinado")
        ShadowLooper.idleMainLooper()

        val updated = repo.findEntrySync(entry.id)
        assertNotNull(updated)
        assertEquals("Texto autobiográfico refinado", updated!!.content)
        assertEquals(entry.originalCreatedAt, updated.originalCreatedAt)
        assertEquals(entry.originalTimeZone, updated.originalTimeZone)
        assertEquals(entry.createdAt, updated.createdAt)
        assertEquals(clock.instant(), updated.updatedAt)
        assertNull(vm.state.value.recoverableError)
    }

    @Test
    fun editEntryRejectsBlankContentAndSetsRecoverableError() {
        val repo = FakeEntryActionRepository()
        val entry = sampleEntry()
        repo.seed(listOf(entry))
        val vm = createViewModel(repo)
        ShadowLooper.idleMainLooper()

        vm.editEntry(entry.id, "   \n\t  ")
        ShadowLooper.idleMainLooper()

        assertNotNull(vm.state.value.recoverableError)
        assertEquals("Texto original intacto", repo.findEntrySync(entry.id)?.content)
    }

    @Test
    fun editEntryFailsClosedOnLockedEntry() {
        val repo = FakeEntryActionRepository()
        val entry = sampleEntry(lockedUntil = clock.instant().plusSeconds(86400))
        repo.seed(listOf(entry))
        val vm = createViewModel(repo)
        ShadowLooper.idleMainLooper()

        vm.editEntry(entry.id, "Tentativa em nota trancada")
        ShadowLooper.idleMainLooper()

        assertNotNull(vm.state.value.recoverableError)
        assertEquals("Texto original intacto", repo.findEntrySync(entry.id)?.content)
    }

    @Test
    fun editEntryFailsClosedOnDeletedEntry() {
        val repo = FakeEntryActionRepository()
        val entry = sampleEntry()
        repo.seed(listOf(entry))
        val vm = createViewModel(repo)
        ShadowLooper.idleMainLooper()

        vm.deleteEntry(entry.id)
        ShadowLooper.idleMainLooper()

        vm.editEntry(entry.id, "Tentativa em nota excluída")
        ShadowLooper.idleMainLooper()

        assertNotNull(vm.state.value.recoverableError)
    }

    @Test
    fun deleteEntryMovesToRecentlyDeletedAndReconciles() {
        val repo = FakeEntryActionRepository()
        val entry = sampleEntry()
        repo.seed(listOf(entry))
        val vm = createViewModel(repo, m2EngineeringEnabled = true)
        ShadowLooper.idleMainLooper()

        vm.deleteEntry(entry.id)
        ShadowLooper.idleMainLooper()

        assertEquals(0, vm.state.value.entries.size)
        assertEquals(1, vm.state.value.deletedEntries.size)
        val deleted = vm.state.value.deletedEntries.first()
        assertEquals(clock.instant(), deleted.deletedAt)
        assertNotNull(deleted.purgeAfter)
        assertTrue(repo.reconcileCalled)
    }

    @Test
    fun recoverEntryRestoresToActiveEntriesAndReconciles() {
        val repo = FakeEntryActionRepository()
        val entry = sampleEntry(
            deletedAt = clock.instant().minusSeconds(3600),
            purgeAfter = clock.instant().plusSeconds(86400 * 30),
        )
        repo.seed(emptyList(), listOf(entry))
        val vm = createViewModel(repo, m2EngineeringEnabled = true)
        ShadowLooper.idleMainLooper()

        assertEquals(0, vm.state.value.entries.size)
        assertEquals(1, vm.state.value.deletedEntries.size)

        vm.recoverEntry(entry.id)
        ShadowLooper.idleMainLooper()

        assertEquals(1, vm.state.value.entries.size)
        assertEquals(0, vm.state.value.deletedEntries.size)
        val recovered = vm.state.value.entries.first()
        assertNull(recovered.deletedAt)
        assertNull(recovered.purgeAfter)
        assertTrue(repo.reconcileCalled)
    }

    @Test
    fun permanentlyDeletePurgesEntryAndReconciles() {
        val repo = FakeEntryActionRepository()
        val entry = sampleEntry(
            deletedAt = clock.instant().minusSeconds(3600),
            purgeAfter = clock.instant().plusSeconds(86400 * 30),
        )
        repo.seed(emptyList(), listOf(entry))
        val vm = createViewModel(repo, m2EngineeringEnabled = true)
        ShadowLooper.idleMainLooper()

        vm.permanentlyDelete(entry.id)
        ShadowLooper.idleMainLooper()

        assertEquals(0, vm.state.value.entries.size)
        assertEquals(0, vm.state.value.deletedEntries.size)
        assertNull(repo.findEntrySync(entry.id))
        assertTrue(repo.reconcileCalled)
    }

    @Test
    fun toggleFavoriteFlipsFavoriteState() {
        val repo = FakeEntryActionRepository()
        val entry = sampleEntry(isFavorite = false)
        repo.seed(listOf(entry))
        val vm = createViewModel(repo)
        ShadowLooper.idleMainLooper()

        vm.toggleFavorite(entry.id, current = false)
        ShadowLooper.idleMainLooper()
        assertTrue(repo.findEntrySync(entry.id)!!.isFavorite)

        vm.toggleFavorite(entry.id, current = true)
        ShadowLooper.idleMainLooper()
        assertFalse(repo.findEntrySync(entry.id)!!.isFavorite)
    }

    @Test
    fun togglePinnedFlipsPinnedState() {
        val repo = FakeEntryActionRepository()
        val entry = sampleEntry(isPinned = false)
        repo.seed(listOf(entry))
        val vm = createViewModel(repo)
        ShadowLooper.idleMainLooper()

        vm.togglePinned(entry.id, current = false)
        ShadowLooper.idleMainLooper()
        assertTrue(repo.findEntrySync(entry.id)!!.isPinned)

        vm.togglePinned(entry.id, current = true)
        ShadowLooper.idleMainLooper()
        assertFalse(repo.findEntrySync(entry.id)!!.isPinned)
    }

    @Test
    fun lockEntrySetsLockedUntilAndReconciles() {
        val repo = FakeEntryActionRepository()
        val entry = sampleEntry()
        repo.seed(listOf(entry))
        val vm = createViewModel(repo, m2EngineeringEnabled = true)
        ShadowLooper.idleMainLooper()

        val lockTarget = clock.instant().plusSeconds(86400 * 7)
        vm.lockEntry(entry.id, lockTarget)
        ShadowLooper.idleMainLooper()

        val locked = repo.findEntrySync(entry.id)
        assertNotNull(locked)
        assertEquals(lockTarget, locked!!.lockedUntil)
        assertTrue(locked.isLocked(clock.instant()))
        assertTrue(repo.reconcileCalled)
    }

    @Test
    fun addObservationAppendsObservationWithoutModifyingEntry() {
        val repo = FakeEntryActionRepository()
        val entry = sampleEntry()
        repo.seed(listOf(entry))
        val vm = createViewModel(repo)
        ShadowLooper.idleMainLooper()

        vm.addObservation(entry.id, "Observação de um dia depois")
        ShadowLooper.idleMainLooper()

        val obsList = repo.observations[entry.id]
        assertNotNull(obsList)
        assertEquals(1, obsList!!.size)
        assertEquals("Observação de um dia depois", obsList.first().content)
        assertEquals(entry.id, obsList.first().entryId)
        // Original autobiographical content is preserved untouched
        assertEquals("Texto original intacto", repo.findEntrySync(entry.id)?.content)
    }

    @Test
    fun addObservationRejectsBlankContent() {
        val repo = FakeEntryActionRepository()
        val entry = sampleEntry()
        repo.seed(listOf(entry))
        val vm = createViewModel(repo)
        ShadowLooper.idleMainLooper()

        vm.addObservation(entry.id, "   ")
        ShadowLooper.idleMainLooper()

        assertNotNull(vm.state.value.recoverableError)
        assertTrue(repo.observations[entry.id].isNullOrEmpty())
    }

    @Test
    fun dismissRecoverableErrorClearsState() {
        val repo = FakeEntryActionRepository()
        val entry = sampleEntry()
        repo.seed(listOf(entry))
        val vm = createViewModel(repo)
        ShadowLooper.idleMainLooper()

        // Trigger error with blank edit
        vm.editEntry(entry.id, "   ")
        ShadowLooper.idleMainLooper()
        assertNotNull(vm.state.value.recoverableError)

        vm.dismissRecoverableError()
        assertNull(vm.state.value.recoverableError)
    }

    @Test
    fun addObservationOnLockedEntryFailsClosed() {
        val repo = FakeEntryActionRepository()
        val entry = sampleEntry(lockedUntil = clock.instant().plusSeconds(86400))
        repo.seed(listOf(entry))
        val vm = createViewModel(repo)
        ShadowLooper.idleMainLooper()

        vm.addObservation(entry.id, "Tentativa de observação em nota trancada")
        ShadowLooper.idleMainLooper()

        assertNotNull(vm.state.value.recoverableError)
        assertTrue(repo.observations[entry.id].isNullOrEmpty())
    }

    @Test
    fun addObservationOnDeletedEntryFailsClosed() {
        val repo = FakeEntryActionRepository()
        val entry = sampleEntry()
        repo.seed(listOf(entry))
        val vm = createViewModel(repo)
        ShadowLooper.idleMainLooper()

        vm.deleteEntry(entry.id)
        ShadowLooper.idleMainLooper()

        vm.addObservation(entry.id, "Tentativa de observação em nota na lixeira")
        ShadowLooper.idleMainLooper()

        assertNotNull(vm.state.value.recoverableError)
        assertTrue(repo.observations[entry.id].isNullOrEmpty())
    }

    @Test
    fun permanentlyDeletePurgesAssociatedObservations() {
        val repo = FakeEntryActionRepository()
        val entry = sampleEntry()
        repo.seed(listOf(entry))
        val vm = createViewModel(repo, m2EngineeringEnabled = true)
        ShadowLooper.idleMainLooper()

        vm.addObservation(entry.id, "Observação preliminar")
        ShadowLooper.idleMainLooper()
        assertEquals(1, repo.observations[entry.id]?.size)

        vm.permanentlyDelete(entry.id)
        ShadowLooper.idleMainLooper()

        assertNull(repo.findEntrySync(entry.id))
        assertNull(repo.observations[entry.id])
        assertTrue(repo.reconcileCalled)
    }

    @Test
    fun toggleFavoritePreservesPinnedAndLockState() {
        val lockTarget = clock.instant().plusSeconds(3600)
        val repo = FakeEntryActionRepository()
        val entry = sampleEntry(isFavorite = false, isPinned = true, lockedUntil = lockTarget)
        repo.seed(listOf(entry))
        val vm = createViewModel(repo)
        ShadowLooper.idleMainLooper()

        vm.toggleFavorite(entry.id, current = false)
        ShadowLooper.idleMainLooper()

        val updated = repo.findEntrySync(entry.id)
        assertNotNull(updated)
        assertTrue(updated!!.isFavorite)
        assertTrue(updated.isPinned)
        assertEquals(lockTarget, updated.lockedUntil)
    }

    @Test
    fun togglePinnedPreservesFavoriteAndLockState() {
        val lockTarget = clock.instant().plusSeconds(3600)
        val repo = FakeEntryActionRepository()
        val entry = sampleEntry(isFavorite = true, isPinned = false, lockedUntil = lockTarget)
        repo.seed(listOf(entry))
        val vm = createViewModel(repo)
        ShadowLooper.idleMainLooper()

        vm.togglePinned(entry.id, current = false)
        ShadowLooper.idleMainLooper()

        val updated = repo.findEntrySync(entry.id)
        assertNotNull(updated)
        assertTrue(updated!!.isPinned)
        assertTrue(updated.isFavorite)
        assertEquals(lockTarget, updated.lockedUntil)
    }

    @Test
    fun editEntryFailsClosedOnExpiredEphemeralEntry() {
        val repo = FakeEntryActionRepository()
        val expiredEntry = sampleEntry(
            expiresAt = clock.instant().minusSeconds(60),
        )
        repo.seed(listOf(expiredEntry))
        val vm = createViewModel(repo)
        ShadowLooper.idleMainLooper()

        vm.editEntry(expiredEntry.id, "Tentativa de editar nota expirada")
        ShadowLooper.idleMainLooper()

        assertNotNull(vm.state.value.recoverableError)
        assertEquals("Texto original intacto", repo.findEntrySync(expiredEntry.id)?.content)
    }

    @Test
    fun addObservationOnExpiredEphemeralEntryFailsClosed() {
        val repo = FakeEntryActionRepository()
        val expiredEntry = sampleEntry(
            expiresAt = clock.instant().minusSeconds(10),
        )
        repo.seed(listOf(expiredEntry))
        val vm = createViewModel(repo)
        ShadowLooper.idleMainLooper()

        vm.addObservation(expiredEntry.id, "Observação tardia em nota expirada")
        ShadowLooper.idleMainLooper()

        assertNotNull(vm.state.value.recoverableError)
        assertTrue(repo.observations[expiredEntry.id].isNullOrEmpty())
    }

    @Test
    fun lockEntryFailsClosedOnDeletedEntryAndWhenExceedingEphemeralExpiration() {
        val repo = FakeEntryActionRepository()
        val entry = sampleEntry()
        repo.seed(listOf(entry))
        val vm = createViewModel(repo, m2EngineeringEnabled = true)
        ShadowLooper.idleMainLooper()

        // Soft-delete the entry first
        vm.deleteEntry(entry.id)
        ShadowLooper.idleMainLooper()

        // Attempting to lock a deleted entry must fail closed
        val lockTarget = clock.instant().plusSeconds(86400 * 7)
        vm.lockEntry(entry.id, lockTarget)
        ShadowLooper.idleMainLooper()
        assertNotNull(vm.state.value.recoverableError)
        vm.dismissRecoverableError()

        // Seed an ephemeral entry that expires in 3 days
        val ephemeralEntry = sampleEntry(
            id = "ephemeral-1",
            expiresAt = clock.instant().plusSeconds(86400 * 3),
        )
        repo.seed(listOf(ephemeralEntry))
        ShadowLooper.idleMainLooper()

        // Attempting to lock beyond its expiration (e.g. 5 days ahead) must fail closed
        val invalidLockTarget = clock.instant().plusSeconds(86400 * 5)
        vm.lockEntry(ephemeralEntry.id, invalidLockTarget)
        ShadowLooper.idleMainLooper()
        assertNotNull(vm.state.value.recoverableError)
        assertNull(repo.findEntrySync(ephemeralEntry.id)?.lockedUntil)
    }

    @Test
    fun saveEntryRejectsEphemeralExpirationBeforeOrEqualToLockTarget() {
        val repo = FakeEntryActionRepository()
        val vm = createViewModel(repo)
        ShadowLooper.idleMainLooper()

        val lockTarget = clock.instant().plusSeconds(86400 * 7)
        // expiresAt equals lockTarget (must strictly be after lockedUntil)
        vm.onDraftChanged("Texto com lacre e expiração conflitantes")
        vm.saveEntry(lockedUntil = lockTarget, expiresAt = lockTarget)
        ShadowLooper.idleMainLooper()

        assertNotNull(vm.state.value.recoverableError)
        assertEquals("Texto com lacre e expiração conflitantes", vm.state.value.draftText)
        assertFalse(vm.state.value.savedNotice)
        assertEquals(0, vm.state.value.entries.size)
    }

    @Test
    fun setAppLockModePersistsAndImmediatelyReflectsInUiState() {
        val repo = FakeEntryActionRepository()
        val vm = createViewModel(repo)
        ShadowLooper.idleMainLooper()

        assertEquals(AppLockMode.OFF, vm.state.value.settings.appLockMode)

        vm.setAppLockMode(AppLockMode.IMMEDIATE)
        ShadowLooper.idleMainLooper()
        assertEquals(AppLockMode.IMMEDIATE, vm.state.value.settings.appLockMode)

        vm.setAppLockMode(AppLockMode.ONE_MINUTE)
        ShadowLooper.idleMainLooper()
        assertEquals(AppLockMode.ONE_MINUTE, vm.state.value.settings.appLockMode)

        vm.setAppLockMode(AppLockMode.FIVE_MINUTES)
        ShadowLooper.idleMainLooper()
        assertEquals(AppLockMode.FIVE_MINUTES, vm.state.value.settings.appLockMode)

        vm.setAppLockMode(AppLockMode.OFF)
        ShadowLooper.idleMainLooper()
        assertEquals(AppLockMode.OFF, vm.state.value.settings.appLockMode)
    }

    @Test
    fun openReturnWithValidPendingAttemptLoadsOpenedReturnAndUpdatesEntryState() {
        val repo = FakeEntryActionRepository()
        repo.seedSettings(AppSettings(returnConsentState = ReturnConsentState.ENABLED))
        val entry = sampleEntry()
        val attempt = sampleReturnAttempt(entryId = entry.id)
        repo.seed(listOf(entry))
        repo.seedReturns(listOf(attempt))

        val vm = createViewModel(repo, m2EngineeringEnabled = true)
        ShadowLooper.idleMainLooper()

        assertEquals(attempt.id, vm.state.value.pendingReturnId)

        vm.openReturn(attempt.id)
        ShadowLooper.idleMainLooper()

        val opened = vm.state.value.openedReturn
        assertNotNull(opened)
        assertEquals(attempt.id, opened!!.attemptId)
        assertEquals(entry.id, opened.entry.id)
        assertNull(vm.state.value.returnError)

        val updatedEntry = repo.findEntrySync(entry.id)
        assertNotNull(updatedEntry)
        assertEquals(1, updatedEntry!!.returnCount)
        assertEquals(clock.instant(), updatedEntry.lastReturnedAt)
        assertEquals(ReturnState.OPENED, repo.findReturnSync(attempt.id)?.state)
    }

    @Test
    fun openReturnWithMissingOrExpiredAttemptSetsReturnErrorAndFailsClosed() {
        val repo = FakeEntryActionRepository()
        repo.seedSettings(AppSettings(returnConsentState = ReturnConsentState.ENABLED))
        val entry = sampleEntry()
        val expiredAttempt = sampleReturnAttempt(
            id = "expired-att",
            entryId = entry.id,
            windowStart = clock.instant().minusSeconds(86400 * 2),
            windowEnd = clock.instant().minusSeconds(60),
        )
        repo.seed(listOf(entry))
        repo.seedReturns(listOf(expiredAttempt))

        val vm = createViewModel(repo, m2EngineeringEnabled = true)
        ShadowLooper.idleMainLooper()

        // Attempting to open an unknown attempt id
        vm.openReturn("non-existent-attempt")
        ShadowLooper.idleMainLooper()

        assertNull(vm.state.value.openedReturn)
        assertEquals(returnUnavailableErrorMessage(), vm.state.value.returnError)

        // Attempting to open an expired attempt
        vm.openReturn(expiredAttempt.id)
        ShadowLooper.idleMainLooper()

        assertNull(vm.state.value.openedReturn)
        assertEquals(returnUnavailableErrorMessage(), vm.state.value.returnError)
    }

    @Test
    fun neverReturnOpenedPermanentlyMarksEntryNeverAndDismissesReturn() {
        val repo = FakeEntryActionRepository()
        repo.seedSettings(AppSettings(returnConsentState = ReturnConsentState.ENABLED))
        val entry = sampleEntry()
        val attempt = sampleReturnAttempt(entryId = entry.id)
        repo.seed(listOf(entry))
        repo.seedReturns(listOf(attempt))

        val vm = createViewModel(repo, m2EngineeringEnabled = true)
        ShadowLooper.idleMainLooper()

        vm.openReturn(attempt.id)
        ShadowLooper.idleMainLooper()
        assertNotNull(vm.state.value.openedReturn)

        // Invariant I-24 / ADR-043: user exclusion is permanent
        vm.neverReturnOpened()
        ShadowLooper.idleMainLooper()

        assertNull(vm.state.value.openedReturn)
        assertNull(vm.state.value.pendingReturnId)
        assertNull(vm.state.value.returnError)

        val updatedEntry = repo.findEntrySync(entry.id)
        assertNotNull(updatedEntry)
        assertEquals(ReturnMode.NEVER, updatedEntry!!.returnMode)
        assertEquals(ReturnState.DISMISSED, repo.findReturnSync(attempt.id)?.state)
    }

    @Test
    fun pauseAndResumeReturnsCyclesConsentStateAndRefreshesPendingReturns() {
        val repo = FakeEntryActionRepository()
        repo.seedSettings(AppSettings(returnConsentState = ReturnConsentState.ENABLED))
        val entry = sampleEntry()
        val attempt = sampleReturnAttempt(entryId = entry.id)
        repo.seed(listOf(entry))
        repo.seedReturns(listOf(attempt))

        val vm = createViewModel(repo, m2EngineeringEnabled = true)
        ShadowLooper.idleMainLooper()

        assertEquals(ReturnConsentState.ENABLED, vm.state.value.settings.returnConsentState)
        assertEquals(attempt.id, vm.state.value.pendingReturnId)

        // Invariant I-21: Pause returns immediately clears pending returns and updates settings
        vm.pauseReturns()
        ShadowLooper.idleMainLooper()

        assertEquals(ReturnConsentState.PAUSED, vm.state.value.settings.returnConsentState)
        assertEquals(clock.instant(), vm.state.value.settings.returnsPausedAt)
        assertNull(vm.state.value.pendingReturnId)

        // Resume returns transitions back to ENABLED and clears paused timestamp
        vm.resumeReturns()
        ShadowLooper.idleMainLooper()

        assertEquals(ReturnConsentState.ENABLED, vm.state.value.settings.returnConsentState)
        assertNull(vm.state.value.settings.returnsPausedAt)
    }

    @Test
    fun saveEntryFailureRetainsDraftContentAndSetsRecoverableError() {
        val repo = FakeEntryActionRepository()
        val vm = createViewModel(repo)
        ShadowLooper.idleMainLooper()

        // Simulate underlying storage failure (e.g. SQLite disk full / IO failure)
        repo.failOnInsert = true
        val valuableDraft = "Texto autobiográfico precioso que não pode sumir"
        vm.onDraftChanged(valuableDraft)

        vm.saveEntry()
        ShadowLooper.idleMainLooper()

        // Draft is safely preserved, save notice is false, error is presented
        assertFalse(vm.state.value.saving)
        assertFalse(vm.state.value.savedNotice)
        assertEquals(valuableDraft, vm.state.value.draftText)
        assertEquals(saveEntryErrorMessage(), vm.state.value.recoverableError)
        assertEquals(0, vm.state.value.entries.size)

        // Error can be dismissed by user
        vm.dismissRecoverableError()
        assertNull(vm.state.value.recoverableError)

        // Once underlying storage failure is resolved, retry succeeds without loss
        repo.failOnInsert = false
        vm.saveEntry()
        ShadowLooper.idleMainLooper()

        assertTrue(vm.state.value.savedNotice)
        assertEquals("", vm.state.value.draftText)
        assertNull(vm.state.value.recoverableError)
        assertEquals(1, vm.state.value.entries.size)
        assertEquals(valuableDraft, vm.state.value.entries.first().content)
    }

    private fun createViewModel(
        repo: FakeEntryActionRepository,
        m2EngineeringEnabled: Boolean = false,
    ): FioViewModel {
        val fioService = FioService(repo, clock, IdGenerator { "fio-id" })
        val timeReturnsService = TimeReturnsService(
            entries = repo,
            returns = repo,
            engine = TimeReturnEngine(ReturnRandom { 0 }),
            scheduler = NoOpScheduler,
            notifications = NoOpNotifications,
            clock = clock,
            ids = IdGenerator { "return-id" },
            engineeringEnabled = m2EngineeringEnabled,
        )
        val importService = ImportService(
            entries = repo,
            imports = repo,
            timeReturns = timeReturnsService,
            parser = LocalImportParser(),
            clock = clock,
            ids = IdGenerator { "import-id" },
            engineeringEnabled = false,
        )
        return FioViewModel(
            service = fioService,
            timeReturns = timeReturnsService,
            localImport = importService,
            m2EngineeringEnabled = m2EngineeringEnabled,
            m3EngineeringEnabled = false,
        )
    }

    private object NoOpScheduler : ReturnOpportunityScheduler {
        override suspend fun schedule(at: Instant) = Unit
        override suspend fun cancel() = Unit
    }

    private object NoOpNotifications : ReturnNotificationGateway {
        override fun canPostNotifications(): Boolean = true
        override fun createChannel() = Unit
        override fun post(returnId: String) = Unit
        override fun cancel(returnId: String) = Unit
    }

    private class FakeEntryActionRepository :
        FioRepository, ImportRepository, ReturnRepository {

        private val activeEntries = mutableMapOf<String, Entry>()
        private val deletedEntries = mutableMapOf<String, Entry>()
        val observations = mutableMapOf<String, MutableList<EntryObservation>>()

        val activeFlow = MutableStateFlow<List<Entry>>(emptyList())
        val deletedFlow = MutableStateFlow<List<Entry>>(emptyList())
        var reconcileCalled = false

        fun seed(active: List<Entry>, deleted: List<Entry> = emptyList()) {
            activeEntries.clear()
            active.forEach { activeEntries[it.id] = it }
            deletedEntries.clear()
            deleted.forEach { deletedEntries[it.id] = it }
            emitFlows()
        }

        fun findEntrySync(id: String): Entry? = activeEntries[id] ?: deletedEntries[id]

        private fun emitFlows() {
            activeFlow.value = activeEntries.values.toList()
            deletedFlow.value = deletedEntries.values.toList()
        }

        override fun observeActiveEntries(): Flow<List<Entry>> = activeFlow
        override fun observeDeletedEntries(): Flow<List<Entry>> = deletedFlow

        override suspend fun findEntry(id: String): Entry? = findEntrySync(id)

        override suspend fun loadDraft(): Draft? = null
        override suspend fun saveDraft(draft: Draft) = Unit
        override suspend fun clearDraft() = Unit
        private var currentSettings = AppSettings()
        private val returnHistory = mutableListOf<ReturnAttempt>()
        var failOnInsert = false

        fun seedSettings(settings: AppSettings) {
            this.currentSettings = settings
        }

        fun seedReturns(attempts: List<ReturnAttempt>) {
            returnHistory.clear()
            returnHistory.addAll(attempts)
        }

        override suspend fun loadSettings(): AppSettings = currentSettings
        override suspend fun saveSettings(settings: AppSettings) {
            this.currentSettings = settings
        }

        override suspend fun insertEntryAndClearDraft(entry: Entry) {
            if (failOnInsert) throw IOException("Simulated storage failure / disk full")
            activeEntries[entry.id] = entry
            emitFlows()
        }

        override suspend fun updateEntry(entry: Entry) {
            if (activeEntries.containsKey(entry.id)) {
                activeEntries[entry.id] = entry
            } else if (deletedEntries.containsKey(entry.id)) {
                deletedEntries[entry.id] = entry
            }
            emitFlows()
        }

        override suspend fun deleteEntry(id: String, deletedAtMillis: Long, purgeAfterMillis: Long) {
            val existing = activeEntries.remove(id) ?: return
            deletedEntries[id] = existing.copy(
                deletedAt = Instant.ofEpochMilli(deletedAtMillis),
                purgeAfter = Instant.ofEpochMilli(purgeAfterMillis),
            )
            emitFlows()
        }

        override suspend fun recoverEntry(id: String) {
            val existing = deletedEntries.remove(id) ?: return
            activeEntries[id] = existing.copy(deletedAt = null, purgeAfter = null)
            emitFlows()
        }

        override suspend fun purgeEntry(id: String) {
            activeEntries.remove(id)
            deletedEntries.remove(id)
            observations.remove(id)
            emitFlows()
        }

        override suspend fun purgeExpired(nowMillis: Long): Int = 0
        override suspend fun processExpiredEphemeralEntries(nowMillis: Long): Int = 0

        override suspend fun setFavorite(id: String, isFavorite: Boolean) {
            val entry = activeEntries[id] ?: return
            activeEntries[id] = entry.copy(isFavorite = isFavorite)
            emitFlows()
        }

        override suspend fun setPinned(id: String, isPinned: Boolean) {
            val entry = activeEntries[id] ?: return
            activeEntries[id] = entry.copy(isPinned = isPinned)
            emitFlows()
        }

        override suspend fun lockEntry(id: String, lockedUntilMillis: Long) {
            val entry = activeEntries[id] ?: return
            activeEntries[id] = entry.copy(lockedUntil = Instant.ofEpochMilli(lockedUntilMillis))
            emitFlows()
        }

        override suspend fun addObservation(observation: EntryObservation) {
            observations.getOrPut(observation.entryId) { mutableListOf() }.add(observation)
        }

        override suspend fun loadObservations(entryId: String): List<EntryObservation> =
            observations[entryId]?.toList() ?: emptyList()

        override fun observeObservations(entryId: String): Flow<List<EntryObservation>> =
            MutableStateFlow(observations[entryId]?.toList() ?: emptyList())

        override suspend fun commitImport(commit: ImportCommit) = Unit
        override suspend fun loadImportBatches(): List<ImportBatch> = emptyList()
        override suspend fun rollbackImport(batchId: String, atMillis: Long, purgeAfterMillis: Long): ImportRollbackResult =
            ImportRollbackResult(emptyList(), emptyList(), 0)

        override suspend fun loadReturnHistory(): List<ReturnAttempt> {
            reconcileCalled = true
            return returnHistory.toList()
        }

        fun findReturnSync(id: String): ReturnAttempt? = returnHistory.firstOrNull { it.id == id }
        override suspend fun findReturn(id: String): ReturnAttempt? = findReturnSync(id)
        override suspend fun loadReturnsForEntry(entryId: String): List<ReturnAttempt> =
            returnHistory.filter { it.entryId == entryId }
        override suspend fun insertReturnIfNoPending(attempt: ReturnAttempt): Boolean {
            returnHistory.add(attempt)
            return true
        }
        override suspend fun updateReturn(attempt: ReturnAttempt) {
            val idx = returnHistory.indexOfFirst { it.id == attempt.id }
            if (idx >= 0) {
                returnHistory[idx] = attempt
            } else {
                returnHistory.add(attempt)
            }
        }
        override suspend fun cancelPendingReturnsForEntry(id: String, atMillis: Long, reason: ReturnCancelReason): Int {
            var count = 0
            val updated = returnHistory.map { att ->
                if (att.entryId == id && att.state in listOf(ReturnState.SCHEDULED, ReturnState.NOTIFIED)) {
                    count++
                    att.copy(
                        state = ReturnState.CANCELLED,
                        cancelledAt = Instant.ofEpochMilli(atMillis),
                        cancelReason = reason,
                    )
                } else {
                    att
                }
            }
            returnHistory.clear()
            returnHistory.addAll(updated)
            return count
        }
        override suspend fun cancelAllPendingReturns(atMillis: Long, reason: ReturnCancelReason): Int {
            var count = 0
            val updated = returnHistory.map { att ->
                if (att.state in listOf(ReturnState.SCHEDULED, ReturnState.NOTIFIED)) {
                    count++
                    att.copy(
                        state = ReturnState.CANCELLED,
                        cancelledAt = Instant.ofEpochMilli(atMillis),
                        cancelReason = reason,
                    )
                } else {
                    att
                }
            }
            returnHistory.clear()
            returnHistory.addAll(updated)
            return count
        }
    }
}
