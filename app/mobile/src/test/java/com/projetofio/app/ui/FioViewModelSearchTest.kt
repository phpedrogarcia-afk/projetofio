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
import com.projetofio.app.domain.ReturnRandom
import com.projetofio.app.domain.ReturnRepository
import com.projetofio.app.domain.SearchExecutionSettings
import com.projetofio.app.domain.SearchHit
import com.projetofio.app.domain.SearchQuery
import com.projetofio.app.domain.SearchResult
import com.projetofio.app.domain.SearchService
import com.projetofio.app.domain.TimeReturnEngine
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
class FioViewModelSearchTest {
    private val clock = Clock.fixed(Instant.parse("2026-08-15T12:00:00Z"), ZoneOffset.UTC)

    @Test
    fun onSearchChangedImmediatelyUpdatesSearchTermsAndResetsPreviousResults() {
        val searchService = FakeSearchService()
        val repo = FakeRepository()
        val vm = createViewModel(repo, searchService)
        ShadowLooper.idleMainLooper()

        vm.onSearchChanged("estrelas")

        val state = vm.state.value
        assertEquals("estrelas", state.searchTerms)
        assertTrue("searchLoading should be true immediately for non-blank terms", state.searchLoading)
        assertNull("searchResult should be null before debounce completes", state.searchResult)
        assertNull(state.searchError)
    }

    @Test
    fun onSearchChangedDebouncedDispatchesSearchAndUpdatesResults() {
        val entry = Entry(
            id = "entry-1",
            content = "Olhando para as estrelas no céu noturno",
            createdAt = clock.instant(),
            updatedAt = clock.instant(),
            originalCreatedAt = clock.instant(),
            originalTimeZone = "UTC",
        )
        val hit = SearchHit(
            entry = entry,
            matchedSnippet = "as estrelas no céu",
            matchedAtOriginalDate = clock.instant(),
            returnedCount = 0,
            lastReturnedAt = null,
        )
        val searchService = FakeSearchService(
            resultProvider = { query ->
                SearchResult(
                    query = query,
                    hits = listOf(hit),
                    totalMatched = 1,
                    sealedCount = 0,
                    elapsedMillis = 12L,
                )
            },
        )
        val repo = FakeRepository()
        val vm = createViewModel(repo, searchService)
        ShadowLooper.idleMainLooper()

        vm.onSearchChanged("estrelas")
        ShadowLooper.idleMainLooper(400, TimeUnit.MILLISECONDS)

        val state = vm.state.value
        assertEquals("estrelas", state.searchTerms)
        assertFalse(state.searchLoading)
        assertNull(state.searchError)
        assertNotNull(state.searchResult)
        assertEquals(1, state.searchResult?.totalMatched)
        assertEquals("entry-1", state.searchResult?.hits?.first()?.entry?.id)
        assertEquals("estrelas", searchService.lastQuery?.terms)
    }

    @Test
    fun clearSearchResetsSearchTermsAndResultsImmediately() {
        val searchService = FakeSearchService()
        val repo = FakeRepository()
        val vm = createViewModel(repo, searchService)
        ShadowLooper.idleMainLooper()

        vm.onSearchChanged("constelação")
        ShadowLooper.idleMainLooper(400, TimeUnit.MILLISECONDS)

        // Clear search
        vm.clearSearch()

        val state = vm.state.value
        assertEquals("", state.searchTerms)
        assertFalse(state.searchLoading)
        assertNull(state.searchResult)
        assertNull(state.searchError)
    }

    @Test
    fun blankOrWhitespaceQueryDoesNotExecuteSearchAndResetsResults() {
        val searchService = FakeSearchService()
        val repo = FakeRepository()
        val vm = createViewModel(repo, searchService)
        ShadowLooper.idleMainLooper()

        vm.onSearchChanged("   ")
        ShadowLooper.idleMainLooper(400, TimeUnit.MILLISECONDS)

        val state = vm.state.value
        assertEquals("   ", state.searchTerms)
        assertFalse(state.searchLoading)
        assertNull(state.searchResult)
        assertNull("Search service must never be invoked for blank queries", searchService.lastQuery)
    }

    @Test
    fun searchFailureUpdatesUiStateWithGracefulMessageWithoutThrowing() {
        val searchService = FakeSearchService(failSearch = true)
        val repo = FakeRepository()
        val vm = createViewModel(repo, searchService)
        ShadowLooper.idleMainLooper()

        vm.onSearchChanged("falha")
        ShadowLooper.idleMainLooper(400, TimeUnit.MILLISECONDS)

        val state = vm.state.value
        assertEquals("falha", state.searchTerms)
        assertFalse(state.searchLoading)
        assertNull(state.searchResult)
        assertEquals(
            "A busca não pôde ser concluída com segurança. Nada foi apagado.",
            state.searchError,
        )
    }

    @Test
    fun searchWithoutSearchServiceUpdatesTermsGracefully() {
        val repo = FakeRepository()
        val vm = createViewModel(repo, searchService = null)
        ShadowLooper.idleMainLooper()

        vm.onSearchChanged("sem serviço")
        ShadowLooper.idleMainLooper(400, TimeUnit.MILLISECONDS)

        val state = vm.state.value
        assertEquals("sem serviço", state.searchTerms)
        assertFalse(state.searchLoading)
        assertNull(state.searchResult)
        assertNull(state.searchError)
    }

    private fun createViewModel(repo: FakeRepository, searchService: SearchService?): FioViewModel {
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
            engineeringEnabled = false,
        )
        return FioViewModel(
            service = fioService,
            timeReturns = timeReturnsService,
            localImport = importService,
            m2EngineeringEnabled = false,
            m3EngineeringEnabled = false,
            search = searchService,
        )
    }

    private class FakeSearchService(
        private val failSearch: Boolean = false,
        private val resultProvider: ((SearchQuery) -> SearchResult)? = null,
    ) : SearchService {
        var lastQuery: SearchQuery? = null

        override suspend fun search(query: SearchQuery, settings: SearchExecutionSettings): SearchResult {
            if (failSearch) error("Simulated search failure")
            lastQuery = query
            return resultProvider?.invoke(query) ?: SearchResult(
                query = query,
                hits = emptyList(),
                totalMatched = 0,
                sealedCount = 0,
                elapsedMillis = 5L,
            )
        }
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

    private class FakeRepository :
        FioRepository, ImportRepository, ReturnRepository {
        val activeFlow = MutableStateFlow<List<Entry>>(emptyList())
        val deletedFlow = MutableStateFlow<List<Entry>>(emptyList())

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
        override suspend fun rollbackImport(batchId: String, atMillis: Long, purgeAfterMillis: Long): ImportRollbackResult =
            ImportRollbackResult(emptyList(), emptyList(), 0)

        override suspend fun loadReturnHistory(): List<ReturnAttempt> = emptyList()
        override suspend fun findReturn(id: String): ReturnAttempt? = null
        override suspend fun loadReturnsForEntry(entryId: String): List<ReturnAttempt> = emptyList()
        override suspend fun insertReturnIfNoPending(attempt: ReturnAttempt): Boolean = true
        override suspend fun updateReturn(attempt: ReturnAttempt) = Unit
        override suspend fun cancelPendingReturnsForEntry(id: String, atMillis: Long, reason: ReturnCancelReason) = 0
        override suspend fun cancelAllPendingReturns(atMillis: Long, reason: ReturnCancelReason) = 0
    }
}
