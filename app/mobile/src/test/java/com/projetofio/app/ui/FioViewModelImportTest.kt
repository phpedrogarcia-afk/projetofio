package com.projetofio.app.ui

import com.projetofio.app.application.FioService
import com.projetofio.app.application.ImportReturnCoordinator
import com.projetofio.app.application.ImportService
import com.projetofio.app.application.ReturnNotificationGateway
import com.projetofio.app.application.ReturnOpportunityScheduler
import com.projetofio.app.application.TimeReturnsService
import com.projetofio.app.domain.AppSettings
import com.projetofio.app.domain.Draft
import com.projetofio.app.domain.Entry
import com.projetofio.app.domain.EntryObservation
import com.projetofio.app.domain.FioRepository
import com.projetofio.app.domain.IdGenerator
import com.projetofio.app.domain.ImportBatch
import com.projetofio.app.domain.ImportCommit
import com.projetofio.app.domain.ImportRepository
import com.projetofio.app.domain.ImportRollbackResult
import com.projetofio.app.domain.LocalImportParser
import com.projetofio.app.domain.ReturnAttempt
import com.projetofio.app.domain.ReturnCancelReason
import com.projetofio.app.domain.ReturnRandom
import com.projetofio.app.domain.ReturnRepository
import com.projetofio.app.domain.ReturnState
import com.projetofio.app.domain.TimeReturnEngine
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class FioViewModelImportTest {
    private val clock = Clock.fixed(Instant.parse("2026-08-15T12:00:00Z"), ZoneOffset.UTC)

    @Test
    fun rollbackImportSuccessUpdatesUiStateWithMessageAndRefreshesBatches() {
        val repo = FakeRepository()
        repo.rollbackResult = ImportRollbackResult(
            rolledBackEntryIds = listOf("e1", "e2", "e3"),
            cancelledReturnIds = listOf("r1"),
            editedExcludedCount = 2,
        )
        val vm = createViewModel(repo)
        ShadowLooper.idleMainLooper()

        vm.rollbackImport("batch-42")
        ShadowLooper.idleMainLooper()

        val state = vm.state.value
        assertFalse(state.importing)
        assertEquals(
            "3 entradas movidas para Excluídos recentemente; 2 editadas foram preservadas.",
            state.importMessage,
        )
    }

    @Test
    fun rollbackImportFailureSetsSafeFailureMessageWithoutCrashing() {
        val repo = FakeRepository(failRollback = true)
        val vm = createViewModel(repo)
        ShadowLooper.idleMainLooper()

        vm.rollbackImport("batch-error")
        ShadowLooper.idleMainLooper()

        val state = vm.state.value
        assertFalse(state.importing)
        assertEquals("Não foi possível desfazer esse lote. Nada foi apagado.", state.importMessage)
    }

    private fun createViewModel(repo: FakeRepository): FioViewModel {
        val fioService = FioService(repo, clock, IdGenerator { "fio-id" })
        val timeReturnsService = TimeReturnsService(
            entries = repo,
            returns = repo,
            engine = TimeReturnEngine(ReturnRandom { 0 }),
            scheduler = NoOpScheduler,
            notifications = NoOpNotifications,
            clock = clock,
            ids = IdGenerator { "return-id" },
            engineeringEnabled = false,
        )
        val importService = ImportService(
            entries = repo,
            imports = repo,
            timeReturns = timeReturnsService,
            parser = LocalImportParser(),
            clock = clock,
            ids = IdGenerator { "import-id" },
            engineeringEnabled = true,
        )
        return FioViewModel(
            service = fioService,
            timeReturns = timeReturnsService,
            localImport = importService,
            m2EngineeringEnabled = false,
            m3EngineeringEnabled = true,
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

    private class FakeRepository(private val failRollback: Boolean = false) :
        FioRepository, ImportRepository, ReturnRepository {
        val activeFlow = MutableStateFlow<List<Entry>>(emptyList())
        val deletedFlow = MutableStateFlow<List<Entry>>(emptyList())
        var rollbackResult = ImportRollbackResult(emptyList(), emptyList(), 0)

        override fun observeActiveEntries(): Flow<List<Entry>> = activeFlow
        override fun observeDeletedEntries(): Flow<List<Entry>> = deletedFlow
        override suspend fun findEntry(id: String) = (activeFlow.value + deletedFlow.value).find { it.id == id }
        override suspend fun loadDraft(): Draft? = null
        override suspend fun saveDraft(draft: Draft) = Unit
        override suspend fun clearDraft() = Unit
        override suspend fun insertEntryAndClearDraft(entry: Entry) = Unit
        override suspend fun updateEntry(entry: Entry) = Unit
        override suspend fun deleteEntry(id: String, deletedAtMillis: Long, purgeAfterMillis: Long) = Unit
        override suspend fun recoverEntry(id: String) = Unit
        override suspend fun purgeEntry(id: String) = Unit
        override suspend fun purgeExpired(nowMillis: Long) = 0
        override suspend fun processExpiredEphemeralEntries(nowMillis: Long) = 0
        override suspend fun loadSettings() = AppSettings()
        override suspend fun saveSettings(settings: AppSettings) = Unit
        override suspend fun setFavorite(id: String, isFavorite: Boolean) = Unit
        override suspend fun setPinned(id: String, isPinned: Boolean) = Unit
        override suspend fun lockEntry(id: String, lockedUntilMillis: Long) = Unit
        override suspend fun addObservation(observation: EntryObservation) = Unit
        override suspend fun loadObservations(entryId: String): List<EntryObservation> = emptyList()
        override fun observeObservations(entryId: String): Flow<List<EntryObservation>> = MutableStateFlow(emptyList())

        override suspend fun commitImport(commit: ImportCommit) = Unit
        override suspend fun loadImportBatches(): List<ImportBatch> = emptyList()
        override suspend fun rollbackImport(batchId: String, atMillis: Long, purgeAfterMillis: Long): ImportRollbackResult {
            if (failRollback) error("Simulated rollback failure")
            return rollbackResult
        }

        override suspend fun loadReturnHistory(): List<ReturnAttempt> = emptyList()
        override suspend fun findReturn(id: String): ReturnAttempt? = null
        override suspend fun loadReturnsForEntry(entryId: String): List<ReturnAttempt> = emptyList()
        override suspend fun insertReturnIfNoPending(attempt: ReturnAttempt): Boolean = true
        override suspend fun updateReturn(attempt: ReturnAttempt) = Unit
        override suspend fun cancelPendingReturnsForEntry(id: String, atMillis: Long, reason: ReturnCancelReason) = 0
        override suspend fun cancelAllPendingReturns(atMillis: Long, reason: ReturnCancelReason) = 0
    }
}
