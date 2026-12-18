package com.projetofio.app.ui

import com.projetofio.app.application.FioService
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
import com.projetofio.app.domain.ReturnMode
import com.projetofio.app.domain.ReturnPolicy
import com.projetofio.app.domain.ReturnRandom
import com.projetofio.app.domain.ReturnRepository
import com.projetofio.app.domain.TimeReturnEngine
import java.io.IOException
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import java.util.concurrent.TimeUnit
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
class FioViewModelDraftTest {
    private val clock = Clock.fixed(Instant.parse("2026-09-28T12:00:00Z"), ZoneOffset.UTC)

    @Test
    fun initializationLoadsExistingDraftFromRepository() {
        val repo = FakeDraftRepository()
        repo.seedDraft("Pensamento já guardado anteriormente no rascunho")
        val vm = createViewModel(repo)
        ShadowLooper.idleMainLooper()

        assertEquals("Pensamento já guardado anteriormente no rascunho", vm.state.value.draftText)
        assertFalse(vm.state.value.loading)
        assertFalse(vm.state.value.saving)
        assertNull(vm.state.value.recoverableError)
    }

    @Test
    fun initializationWithEmptyRepositorySetsEmptyDraftText() {
        val repo = FakeDraftRepository()
        val vm = createViewModel(repo)
        ShadowLooper.idleMainLooper()

        assertEquals("", vm.state.value.draftText)
        assertFalse(vm.state.value.loading)
    }

    @Test
    fun onDraftChangedImmediatelyUpdatesUiStateWithoutDebounceDelay() {
        val repo = FakeDraftRepository()
        val vm = createViewModel(repo)
        ShadowLooper.idleMainLooper()

        vm.onDraftChanged("Escrevendo as primeiras palavras…")

        assertEquals("Escrevendo as primeiras palavras…", vm.state.value.draftText)
        assertFalse(vm.state.value.savedNotice)
        assertNull(vm.state.value.recoverableError)
        // Repository should not yet be updated before debounce completes
        assertNull(repo.draftContent)
    }

    @Test
    fun debouncedAutosavePersistsDraftAfter700ms() {
        val repo = FakeDraftRepository()
        val vm = createViewModel(repo)
        ShadowLooper.idleMainLooper()

        vm.onDraftChanged("Meu diário protegido")
        // Before 700ms debounce
        ShadowLooper.idleMainLooper(300, TimeUnit.MILLISECONDS)
        assertNull(repo.draftContent)

        // After 700ms debounce expires
        ShadowLooper.idleMainLooper(500, TimeUnit.MILLISECONDS)
        assertEquals("Meu diário protegido", repo.draftContent)
    }

    @Test
    fun rapidTypingDebouncesAndSavesOnlyFinalContent() {
        val repo = FakeDraftRepository()
        val vm = createViewModel(repo)
        ShadowLooper.idleMainLooper()

        vm.onDraftChanged("P")
        ShadowLooper.idleMainLooper(100, TimeUnit.MILLISECONDS)
        vm.onDraftChanged("Pe")
        ShadowLooper.idleMainLooper(100, TimeUnit.MILLISECONDS)
        vm.onDraftChanged("Pen")
        ShadowLooper.idleMainLooper(100, TimeUnit.MILLISECONDS)
        vm.onDraftChanged("Pensamento completo finalizado")

        // Wait for debounce to finish
        ShadowLooper.idleMainLooper(800, TimeUnit.MILLISECONDS)
        assertEquals("Pensamento completo finalizado", repo.draftContent)
    }

    @Test
    fun clearingDraftToBlankClearsDraftInRepository() {
        val repo = FakeDraftRepository()
        repo.seedDraft("Texto inicial")
        val vm = createViewModel(repo)
        ShadowLooper.idleMainLooper()

        vm.onDraftChanged("")
        ShadowLooper.idleMainLooper(800, TimeUnit.MILLISECONDS)

        assertNull("Draft must be cleared from disk when user empties editor", repo.draftContent)
    }

    @Test
    fun whitespaceOnlyDraftClearsDraftInRepository() {
        val repo = FakeDraftRepository()
        repo.seedDraft("Texto inicial")
        val vm = createViewModel(repo)
        ShadowLooper.idleMainLooper()

        vm.onDraftChanged("   \n\t   ")
        ShadowLooper.idleMainLooper(800, TimeUnit.MILLISECONDS)

        assertNull("Blank draft must never persist", repo.draftContent)
    }

    @Test
    fun saveEntryPersistsEntryAndClearsDraftAndSetsSavedNotice() {
        val repo = FakeDraftRepository()
        val vm = createViewModel(repo)
        ShadowLooper.idleMainLooper()

        vm.onDraftChanged("Palavras para o futuro guardar.")
        vm.saveEntry(policy = ReturnPolicy.Someday)
        ShadowLooper.idleMainLooper()

        assertEquals("", vm.state.value.draftText)
        assertTrue(vm.state.value.savedNotice)
        assertFalse(vm.state.value.saving)
        assertNull(vm.state.value.recoverableError)

        // Entry persisted in repo
        assertEquals(1, repo.activeEntries.size)
        assertEquals("Palavras para o futuro guardar.", repo.activeEntries.first().content)
        // Draft cleared from repository
        assertNull(repo.draftContent)
    }

    @Test
    fun acknowledgeSavedDismissesSavedNotice() {
        val repo = FakeDraftRepository()
        val vm = createViewModel(repo)
        ShadowLooper.idleMainLooper()

        vm.onDraftChanged("Nota de teste")
        vm.saveEntry()
        ShadowLooper.idleMainLooper()

        assertTrue(vm.state.value.savedNotice)

        vm.acknowledgeSaved()
        assertFalse(vm.state.value.savedNotice)
    }

    @Test
    fun failedSavePreservesDraftTextInUiStateAndSetsRecoverableError() {
        val repo = FakeDraftRepository()
        repo.failInsert = true
        val vm = createViewModel(repo)
        ShadowLooper.idleMainLooper()

        val preciousText = "Texto autobiográfico precioso que não pode sumir"
        vm.onDraftChanged(preciousText)
        vm.saveEntry()
        ShadowLooper.idleMainLooper()

        // Draft text survives in editor
        assertEquals(preciousText, vm.state.value.draftText)
        assertFalse(vm.state.value.saving)
        assertFalse(vm.state.value.savedNotice)
        assertNotNull(vm.state.value.recoverableError)
        assertTrue(vm.state.value.recoverableError!!.contains("Não foi possível guardar agora"))

        // Encrypted draft on disk survived (Invariant I-09 & I-10)
        assertEquals(preciousText, repo.draftContent)
        // No entry persisted
        assertTrue(repo.activeEntries.isEmpty())
    }

    @Test
    fun saveEntryIgnoresBlankDraftText() {
        val repo = FakeDraftRepository()
        val vm = createViewModel(repo)
        ShadowLooper.idleMainLooper()

        vm.onDraftChanged("   ")
        vm.saveEntry()
        ShadowLooper.idleMainLooper()

        assertFalse(vm.state.value.saving)
        assertFalse(vm.state.value.savedNotice)
        assertTrue(repo.activeEntries.isEmpty())
    }

    @Test
    fun coldRestartAfterAutosaveRecoversDraftContent() {
        val repo = FakeDraftRepository()
        val vm1 = createViewModel(repo)
        ShadowLooper.idleMainLooper()

        vm1.onDraftChanged("Palavras guardadas antes do app ser fechado")
        ShadowLooper.idleMainLooper(800, TimeUnit.MILLISECONDS)
        assertEquals("Palavras guardadas antes do app ser fechado", repo.draftContent)

        // Cold restart simulation: create fresh ViewModel against same repository
        val vm2 = createViewModel(repo)
        ShadowLooper.idleMainLooper()

        assertEquals("Palavras guardadas antes do app ser fechado", vm2.state.value.draftText)
    }

    @Test
    fun dismissRecoverableErrorClearsErrorMessageWhilePreservingDraft() {
        val repo = FakeDraftRepository()
        repo.failInsert = true
        val vm = createViewModel(repo)
        ShadowLooper.idleMainLooper()

        val text = "Rascunho que sobrevive ao erro de gravação"
        vm.onDraftChanged(text)
        vm.saveEntry()
        ShadowLooper.idleMainLooper()

        assertNotNull(vm.state.value.recoverableError)
        assertEquals(text, vm.state.value.draftText)

        // Dismiss error explicitly
        vm.dismissRecoverableError()
        assertNull(vm.state.value.recoverableError)
        assertEquals(text, vm.state.value.draftText)

        // Typing a character also automatically clears any active recoverable error
        vm.saveEntry()
        ShadowLooper.idleMainLooper()
        assertNotNull(vm.state.value.recoverableError)

        vm.onDraftChanged("$text com adição")
        assertNull(vm.state.value.recoverableError)
        assertEquals("$text com adição", vm.state.value.draftText)
    }

    @Test
    fun distinctUntilChangedAvoidsRedundantAutosaveWhenContentIsRestored() {
        val repo = FakeDraftRepository()
        val vm = createViewModel(repo)
        ShadowLooper.idleMainLooper()

        vm.onDraftChanged("Texto estável")
        ShadowLooper.idleMainLooper(800, TimeUnit.MILLISECONDS)
        assertEquals(1, repo.saveDraftCount)
        assertEquals("Texto estável", repo.draftContent)

        // User edits, but reverts back to same content before debounce finishes
        vm.onDraftChanged("Texto estável!")
        ShadowLooper.idleMainLooper(200, TimeUnit.MILLISECONDS)
        vm.onDraftChanged("Texto estável")
        ShadowLooper.idleMainLooper(800, TimeUnit.MILLISECONDS)

        // distinctUntilChanged() ensures no redundant disk write occurred
        assertEquals(1, repo.saveDraftCount)
    }

    @Test
    fun multiByteUnicodeAndMultilineFormattingPreservedAcrossAutosaveAndColdRestart() {
        val repo = FakeDraftRepository()
        val vm1 = createViewModel(repo)
        ShadowLooper.idleMainLooper()

        val complexText = """
            ✦ Linha 1: Diário de 2026 com emojis compostos: 🕊️ 📜 ☕
            ✦ Linha 2: "Aspas duplas", 'aspas simples' e travessões — silêncio sereno.
            ✦ Linha 3: Família 👨‍👩‍👧‍👦, caracteres acentuados: cão, óbvio, maçã, coração.
        """.trimIndent()

        vm1.onDraftChanged(complexText)
        ShadowLooper.idleMainLooper(800, TimeUnit.MILLISECONDS)

        assertEquals(complexText, repo.draftContent)

        // Cold restart simulation
        val vm2 = createViewModel(repo)
        ShadowLooper.idleMainLooper()

        assertEquals(complexText, vm2.state.value.draftText)
    }

    @Test
    fun concurrentSaveInvocationsPreventDuplicateEntryInsertions() {
        val repo = FakeDraftRepository()
        val vm = createViewModel(repo)
        ShadowLooper.idleMainLooper()

        vm.onDraftChanged("Pensamento registrado uma única vez")
        // Rapid double invocation (e.g. user double-taps the Save button)
        vm.saveEntry(policy = ReturnPolicy.Someday)
        vm.saveEntry(policy = ReturnPolicy.Someday)
        ShadowLooper.idleMainLooper()

        // AtomicBoolean guard (saveInProgress) prevents duplicate entry insertion
        assertEquals(1, repo.activeEntries.size)
        assertEquals("Pensamento registrado uma única vez", repo.activeEntries.first().content)
        assertEquals("", vm.state.value.draftText)
        assertTrue(vm.state.value.savedNotice)
        assertFalse(vm.state.value.saving)
    }

    @Test
    fun onDraftChangedImmediatelyResetsSavedNoticeForNextEntry() {
        val repo = FakeDraftRepository()
        val vm = createViewModel(repo)
        ShadowLooper.idleMainLooper()

        vm.onDraftChanged("Primeira nota guardada")
        vm.saveEntry()
        ShadowLooper.idleMainLooper()

        assertTrue("Save confirmation must be active", vm.state.value.savedNotice)
        assertEquals("", vm.state.value.draftText)

        // Starting to write a new entry immediately clears savedNotice
        vm.onDraftChanged("Começando a segunda nota...")
        assertFalse("Saved notice must be cleared as soon as user writes", vm.state.value.savedNotice)
        assertEquals("Começando a segunda nota...", vm.state.value.draftText)
    }

    @Test
    fun initializationFailureFailsClosedWithLocalDataFailureErrorAndPreservesSafety() {
        val repo = FakeDraftRepository()
        repo.failLoadDraft = true
        val vm = createViewModel(repo)
        ShadowLooper.idleMainLooper()

        assertFalse("Loading must complete", vm.state.value.loading)
        assertEquals("", vm.state.value.draftText)
        assertEquals(localDataFailureErrorMessage(), vm.state.value.recoverableError)
    }

    @Test
    fun autosaveStorageFailureCatchesErrorSetsRecoverableErrorAndPreservesDraftInMemory() {
        val repo = FakeDraftRepository()
        val vm = createViewModel(repo)
        ShadowLooper.idleMainLooper()

        repo.failSaveDraft = true
        val draftText = "Pensamento que falha na persistência automática"
        vm.onDraftChanged(draftText)

        // Advance looper past debounce (700ms)
        ShadowLooper.idleMainLooper(800, TimeUnit.MILLISECONDS)

        assertEquals(draftText, vm.state.value.draftText)
        assertEquals(localDataFailureErrorMessage(), vm.state.value.recoverableError)
        assertNull(repo.draftContent)
    }

    @Test
    fun saveEntryWithExplicitPoliciesNeverAndInPeriodPreservesDeliveryIntent() {
        val repo = FakeDraftRepository()
        val vm = createViewModel(repo)
        ShadowLooper.idleMainLooper()

        // 1. ReturnPolicy.Never: Entry must have returnMode = NEVER and null windows
        vm.onDraftChanged("Nota confidencial que nunca deve voltar")
        vm.saveEntry(policy = ReturnPolicy.Never)
        ShadowLooper.idleMainLooper()

        assertEquals(1, repo.activeEntries.size)
        val neverEntry = repo.activeEntries[0]
        assertEquals("Nota confidencial que nunca deve voltar", neverEntry.content)
        assertEquals(ReturnMode.NEVER, neverEntry.returnMode)
        assertNull(neverEntry.requestedWindowStart)
        assertNull(neverEntry.requestedWindowEnd)

        // 2. ReturnPolicy.InPeriod(days = 30): Entry must have returnMode = ELIGIBLE and non-null requested delivery windows
        vm.onDraftChanged("Nota com janela de 30 dias")
        vm.saveEntry(policy = ReturnPolicy.InPeriod(days = 30))
        ShadowLooper.idleMainLooper()

        assertEquals(2, repo.activeEntries.size)
        val periodEntry = repo.activeEntries[1]
        assertEquals("Nota com janela de 30 dias", periodEntry.content)
        assertEquals(ReturnMode.ELIGIBLE, periodEntry.returnMode)
        assertNotNull(periodEntry.requestedWindowStart)
        assertNotNull(periodEntry.requestedWindowEnd)
        assertTrue(periodEntry.requestedWindowStart!! < periodEntry.requestedWindowEnd!!)
    }

    @Test
    fun saveEntryWithValidTemporalLockAndEphemeralExpirationPreservesLifecycleConstraints() {
        val repo = FakeDraftRepository()
        val vm = createViewModel(repo)
        ShadowLooper.idleMainLooper()

        val lockUntil = Instant.parse("2026-10-15T12:00:00Z")
        val expiresAt = Instant.parse("2026-10-30T12:00:00Z")

        vm.onDraftChanged("Nota selada temporariamente e com validade efêmera")
        vm.saveEntry(
            policy = ReturnPolicy.Someday,
            lockedUntil = lockUntil,
            expiresAt = expiresAt,
        )
        ShadowLooper.idleMainLooper()

        assertEquals(1, repo.activeEntries.size)
        val entry = repo.activeEntries.first()
        assertEquals(lockUntil, entry.lockedUntil)
        assertEquals(expiresAt, entry.expiresAt)
        assertEquals(ReturnMode.ELIGIBLE, entry.returnMode)
        assertEquals("", vm.state.value.draftText)
        assertTrue(vm.state.value.savedNotice)
    }

    @Test
    fun immediateSaveBeforeAutosaveDebounceSafelyClearsDraftAndAvoidsPhantomDraftCreation() {
        val repo = FakeDraftRepository()
        val vm = createViewModel(repo)
        ShadowLooper.idleMainLooper()

        // User writes quickly and immediately saves before 700ms debounce fires
        vm.onDraftChanged("Pensamento escrito e salvo imediatamente")
        ShadowLooper.idleMainLooper(100, TimeUnit.MILLISECONDS)
        assertNull("Autosave must not have fired yet at 100ms", repo.draftContent)

        vm.saveEntry()
        ShadowLooper.idleMainLooper()

        assertEquals(1, repo.activeEntries.size)
        assertEquals("Pensamento escrito e salvo imediatamente", repo.activeEntries.first().content)
        assertNull("Draft must be cleared after save", repo.draftContent)
        assertEquals("", vm.state.value.draftText)

        // Now advance looper well past debounce threshold (1500ms)
        ShadowLooper.idleMainLooper(1500, TimeUnit.MILLISECONDS)

        // Draft must remain null, preventing phantom drafts
        assertNull("Debounce must not resurrect draft after successful save", repo.draftContent)
        assertEquals("", vm.state.value.draftText)
    }

    @Test
    fun flushDraftImmediatelyPersistsBeforeDebounceAndAvoidsDuplicateWrite() {
        val repo = FakeDraftRepository()
        val vm = createViewModel(repo)
        ShadowLooper.idleMainLooper()

        vm.onDraftChanged("Pensamento digitado logo antes de sair do app")
        ShadowLooper.idleMainLooper(100, TimeUnit.MILLISECONDS)
        assertNull("Before flush and before 700ms debounce, repo should still be empty", repo.draftContent)

        // Simulates MainActivity.onPause() flushing draft before 700ms expires
        vm.flushDraft()
        ShadowLooper.idleMainLooper()

        assertEquals("Pensamento digitado logo antes de sair do app", repo.draftContent)
        val writesAfterFlush = repo.saveDraftCount
        assertEquals(1, writesAfterFlush)

        // Debounce firing later must not redundantly re-persist identical draft
        ShadowLooper.idleMainLooper(1000, TimeUnit.MILLISECONDS)
        assertEquals(writesAfterFlush, repo.saveDraftCount)
    }

    @Test
    fun flushDraftAfterSaveEntryDoesNotResurrectClearedDraft() {
        val repo = FakeDraftRepository()
        val vm = createViewModel(repo)
        ShadowLooper.idleMainLooper()

        vm.onDraftChanged("Nota salva com sucesso")
        vm.saveEntry()
        ShadowLooper.idleMainLooper()

        vm.flushDraft()
        ShadowLooper.idleMainLooper()

        assertNull("flushDraft after saveEntry must keep draft cleared", repo.draftContent)
        assertEquals("", vm.state.value.draftText)
    }

    @Test
    fun receiveSharedTextNonDestructivelyMergesAndPersistsImmediately() {
        val repo = FakeDraftRepository()
        repo.seedDraft("Rascunho já em andamento")
        val vm = createViewModel(repo)
        ShadowLooper.idleMainLooper()

        val accepted = vm.receiveSharedText("Trecho compartilhado de outro app", "Título")
        ShadowLooper.idleMainLooper()

        assertTrue(accepted)
        val expected = "Rascunho já em andamento\n\nTítulo\nTrecho compartilhado de outro app"
        assertEquals(expected, vm.state.value.draftText)
        assertEquals(expected, repo.draftContent)
        assertEquals(1, vm.state.value.sharedDraftRevision)
        assertTrue("Shared text must never auto-save into Archive", repo.activeEntries.isEmpty())
    }

    @Test
    fun receiveSharedTextDuringColdStartLoadingMergesOntoLoadedDraftWithoutOverwriting() {
        val repo = FakeDraftRepository()
        repo.seedDraft("Rascunho existente no disco")
        val vm = createViewModel(repo)
        // Call receiveSharedText BEFORE ShadowLooper runs init coroutine (simulating cold-start ACTION_SEND)
        val accepted = vm.receiveSharedText("Citação recebida no arranque frio")
        assertTrue(accepted)

        ShadowLooper.idleMainLooper()

        val expected = "Rascunho existente no disco\n\nCitação recebida no arranque frio"
        assertEquals(expected, vm.state.value.draftText)
        assertEquals(expected, repo.draftContent)
        assertEquals(1, vm.state.value.sharedDraftRevision)
        assertFalse(vm.state.value.loading)
    }

    private fun createViewModel(
        repo: FakeDraftRepository,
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

    private class FakeDraftRepository :
        FioRepository, ImportRepository, ReturnRepository {

        var draftId: String? = null
        var draftContent: String? = null
        var failInsert = false
        var failLoadDraft = false
        var failSaveDraft = false
        var saveDraftCount = 0
        val activeEntries = mutableListOf<Entry>()
        val activeFlow = MutableStateFlow<List<Entry>>(emptyList())
        val deletedFlow = MutableStateFlow<List<Entry>>(emptyList())

        fun seedDraft(content: String, id: String = "draft-seed") {
            draftId = id
            draftContent = content
        }

        override fun observeActiveEntries(): Flow<List<Entry>> = activeFlow
        override fun observeDeletedEntries(): Flow<List<Entry>> = deletedFlow

        override suspend fun findEntry(id: String): Entry? = activeEntries.find { it.id == id }

        override suspend fun loadDraft(): Draft? {
            if (failLoadDraft) throw IOException("Simulated database failure during loadDraft")
            return draftContent?.let {
                Draft(id = draftId ?: "draft-id", updatedAt = Instant.parse("2026-09-28T12:00:00Z"), content = it)
            }
        }

        override suspend fun saveDraft(draft: Draft) {
            if (failSaveDraft) throw IOException("Simulated database failure during saveDraft")
            draftId = draft.id
            draftContent = draft.content
            saveDraftCount++
        }

        override suspend fun clearDraft() {
            draftId = null
            draftContent = null
        }

        override suspend fun insertEntryAndClearDraft(entry: Entry) {
            if (failInsert) error("Simulated database failure during entry insert (D12)")
            activeEntries.add(entry)
            activeFlow.value = activeEntries.toList()
            clearDraft()
        }

        override suspend fun updateEntry(entry: Entry) {
            val idx = activeEntries.indexOfFirst { it.id == entry.id }
            if (idx >= 0) activeEntries[idx] = entry
            activeFlow.value = activeEntries.toList()
        }

        override suspend fun deleteEntry(id: String, deletedAtMillis: Long, purgeAfterMillis: Long) = Unit
        override suspend fun recoverEntry(id: String) = Unit
        override suspend fun purgeEntry(id: String) = Unit
        override suspend fun purgeExpired(nowMillis: Long): Int = 0
        override suspend fun processExpiredEphemeralEntries(nowMillis: Long): Int = 0

        override suspend fun loadSettings(): AppSettings = AppSettings()
        override suspend fun saveSettings(settings: AppSettings) = Unit

        override suspend fun setFavorite(id: String, isFavorite: Boolean) = Unit
        override suspend fun setPinned(id: String, isPinned: Boolean) = Unit
        override suspend fun lockEntry(id: String, lockedUntilMillis: Long) = Unit
        override suspend fun addObservation(observation: EntryObservation) = Unit
        override suspend fun loadObservations(entryId: String): List<EntryObservation> = emptyList()
        override fun observeObservations(entryId: String): Flow<List<EntryObservation>> =
            MutableStateFlow(emptyList())

        override suspend fun commitImport(commit: ImportCommit) = Unit
        override suspend fun loadImportBatches(): List<ImportBatch> = emptyList()
        override suspend fun rollbackImport(batchId: String, atMillis: Long, purgeAfterMillis: Long): ImportRollbackResult =
            ImportRollbackResult(emptyList(), emptyList(), 0)

        override suspend fun loadReturnHistory(): List<ReturnAttempt> = emptyList()
        override suspend fun findReturn(id: String): ReturnAttempt? = null
        override suspend fun loadReturnsForEntry(entryId: String): List<ReturnAttempt> = emptyList()
        override suspend fun insertReturnIfNoPending(attempt: ReturnAttempt): Boolean = true
        override suspend fun updateReturn(attempt: ReturnAttempt) = Unit
        override suspend fun cancelPendingReturnsForEntry(id: String, atMillis: Long, reason: ReturnCancelReason): Int = 0
        override suspend fun cancelAllPendingReturns(atMillis: Long, reason: ReturnCancelReason): Int = 0
    }
}
