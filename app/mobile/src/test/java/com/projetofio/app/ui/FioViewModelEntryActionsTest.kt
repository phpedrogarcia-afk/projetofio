package com.projetofio.app.ui

import com.projetofio.app.application.FioService
import com.projetofio.app.application.ImportService
import com.projetofio.app.application.ReturnNotificationGateway
import com.projetofio.app.application.ReturnOpportunityScheduler
import com.projetofio.app.application.TimeReturnsService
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
import com.projetofio.app.domain.ReturnPolicy
import com.projetofio.app.domain.ReturnRandom
import com.projetofio.app.domain.ReturnRepository
import com.projetofio.app.domain.TimeReturnEngine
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
    ) = Entry(
        id = id,
        createdAt = clock.instant().minusSeconds(86400),
        originalCreatedAt = clock.instant().minusSeconds(86400),
        originalTimeZone = "America/Sao_Paulo",
        updatedAt = clock.instant().minusSeconds(86400),
        source = EntrySource.NATIVE,
        content = content,
        isFavorite = isFavorite,
        isPinned = isPinned,
        lockedUntil = lockedUntil,
        deletedAt = deletedAt,
        purgeAfter = purgeAfter,
        expiresAt = expiresAt,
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
        override suspend fun insertEntryAndClearDraft(entry: Entry) {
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

        private var currentSettings = AppSettings()

        override suspend fun loadSettings(): AppSettings = currentSettings
        override suspend fun saveSettings(settings: AppSettings) {
            this.currentSettings = settings
        }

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
            return emptyList()
        }

        override suspend fun findReturn(id: String): ReturnAttempt? = null
        override suspend fun loadReturnsForEntry(entryId: String): List<ReturnAttempt> = emptyList()
        override suspend fun insertReturnIfNoPending(attempt: ReturnAttempt): Boolean = true
        override suspend fun updateReturn(attempt: ReturnAttempt) = Unit
        override suspend fun cancelPendingReturnsForEntry(id: String, atMillis: Long, reason: ReturnCancelReason): Int = 0
        override suspend fun cancelAllPendingReturns(atMillis: Long, reason: ReturnCancelReason): Int = 0
    }
}
