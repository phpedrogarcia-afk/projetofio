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

    @Test
    fun searchQueryTermsAreTrimmedBeforeDispatchWhileUiPreservesRawInput() {
        val searchService = FakeSearchService()
        val repo = FakeRepository()
        val vm = createViewModel(repo, searchService)
        ShadowLooper.idleMainLooper()

        val rawInput = "   noite estrelada   "
        vm.onSearchChanged(rawInput)
        ShadowLooper.idleMainLooper(400, TimeUnit.MILLISECONDS)

        assertEquals("UI state must preserve exact raw user input with spaces", rawInput, vm.state.value.searchTerms)
        assertEquals("Dispatched domain query must trim leading and trailing spaces", "noite estrelada", searchService.lastQuery?.terms)
    }

    @Test
    fun rapidDebouncingSuppressesIntermediateQueries() {
        val searchService = FakeSearchService()
        val repo = FakeRepository()
        val vm = createViewModel(repo, searchService)
        ShadowLooper.idleMainLooper()

        // Simulate typing within debounce window (< 300ms)
        vm.onSearchChanged("c")
        ShadowLooper.idleMainLooper(100, TimeUnit.MILLISECONDS)
        vm.onSearchChanged("ce")
        ShadowLooper.idleMainLooper(100, TimeUnit.MILLISECONDS)
        vm.onSearchChanged("ceu")
        ShadowLooper.idleMainLooper(400, TimeUnit.MILLISECONDS)

        assertEquals(1, searchService.searchCallCount)
        assertEquals("ceu", searchService.lastQuery?.terms)
    }

    @Test
    fun distinctUntilChangedPreventsDuplicateDispatches() {
        val searchService = FakeSearchService()
        val repo = FakeRepository()
        val vm = createViewModel(repo, searchService)
        ShadowLooper.idleMainLooper()

        vm.onSearchChanged("infinito")
        ShadowLooper.idleMainLooper(400, TimeUnit.MILLISECONDS)
        assertEquals(1, searchService.searchCallCount)

        // Resend identical query
        vm.onSearchChanged("infinito")
        ShadowLooper.idleMainLooper(400, TimeUnit.MILLISECONDS)
        assertEquals("Subsequent identical search term must not trigger duplicate search query", 1, searchService.searchCallCount)
    }

    @Test
    fun clearSearchClearsExistingSearchErrorImmediately() {
        val searchService = FakeSearchService(failSearch = true)
        val repo = FakeRepository()
        val vm = createViewModel(repo, searchService)
        ShadowLooper.idleMainLooper()

        vm.onSearchChanged("defeito")
        ShadowLooper.idleMainLooper(400, TimeUnit.MILLISECONDS)
        assertNotNull(vm.state.value.searchError)

        vm.clearSearch()
        ShadowLooper.idleMainLooper()

        val state = vm.state.value
        assertEquals("", state.searchTerms)
        assertNull(state.searchError)
        assertNull(state.searchResult)
        assertFalse(state.searchLoading)
    }

    @Test
    fun searchQueryIsStrictlyIsolatedFromDraftAndEntries() {
        val searchService = FakeSearchService()
        val repo = FakeRepository()
        val sample = Entry(
            id = "entry-secret",
            content = "Palavras guardadas no arquivo",
            createdAt = clock.instant(),
            updatedAt = clock.instant(),
            originalCreatedAt = clock.instant(),
            originalTimeZone = "UTC",
        )
        repo.activeFlow.value = listOf(sample)
        val vm = createViewModel(repo, searchService)
        ShadowLooper.idleMainLooper()

        vm.onDraftChanged("Texto em edição")
        ShadowLooper.idleMainLooper()

        vm.onSearchChanged("termo confidencial")
        ShadowLooper.idleMainLooper(400, TimeUnit.MILLISECONDS)

        val state = vm.state.value
        assertEquals("Texto em edição", state.draftText)
        assertEquals(1, state.entries.size)
        assertEquals("Palavras guardadas no arquivo", state.entries.first().content)
        assertEquals("termo confidencial", searchService.lastQuery?.terms)
    }

    @Test
    fun searchErrorRecoveryOnNextQueryTransition() {
        val searchService = FakeSearchService(failSearch = true)
        val repo = FakeRepository()
        val vm = createViewModel(repo, searchService)
        ShadowLooper.idleMainLooper()

        vm.onSearchChanged("erro")
        ShadowLooper.idleMainLooper(400, TimeUnit.MILLISECONDS)

        assertEquals("A busca não pôde ser concluída com segurança. Nada foi apagado.", vm.state.value.searchError)
        assertFalse(vm.state.value.searchLoading)

        // User changes query and service recovers
        searchService.failSearch = false
        vm.onSearchChanged("recuperado")

        // Immediately on typing: error cleared, loading true
        assertNull(vm.state.value.searchError)
        assertTrue(vm.state.value.searchLoading)

        ShadowLooper.idleMainLooper(400, TimeUnit.MILLISECONDS)

        // After debounce: search completed without error
        assertNull(vm.state.value.searchError)
        assertFalse(vm.state.value.searchLoading)
        assertNotNull(vm.state.value.searchResult)
        assertEquals("recuperado", searchService.lastQuery?.terms)
    }

    @Test
    fun sequentialSearchesTransitionGracefullyThroughEmptyAndSealedResults() {
        val entry1 = Entry(
            id = "e1",
            content = "Primeira nota",
            createdAt = clock.instant(),
            updatedAt = clock.instant(),
            originalCreatedAt = clock.instant(),
            originalTimeZone = "UTC",
        )
        val entry2 = Entry(
            id = "e2",
            content = "Segunda nota",
            createdAt = clock.instant(),
            updatedAt = clock.instant(),
            originalCreatedAt = clock.instant(),
            originalTimeZone = "UTC",
        )
        val hit1 = SearchHit(entry1, "Primeira", clock.instant(), 0, null)
        val hit2 = SearchHit(entry2, "Segunda", clock.instant(), 1, clock.instant())

        val searchService = FakeSearchService(
            resultProvider = { query ->
                when (query.terms) {
                    "duplo" -> SearchResult(query, listOf(hit1, hit2), 2, 0, 10L)
                    "vazio" -> SearchResult(query, emptyList(), 0, 4, 8L)
                    "único" -> SearchResult(query, listOf(hit1), 1, 0, 6L)
                    else -> SearchResult(query, emptyList(), 0, 0, 5L)
                }
            }
        )
        val repo = FakeRepository()
        val vm = createViewModel(repo, searchService)
        ShadowLooper.idleMainLooper()

        // 1. First query: 2 hits
        vm.onSearchChanged("duplo")
        ShadowLooper.idleMainLooper(400, TimeUnit.MILLISECONDS)
        val res1 = vm.state.value.searchResult
        assertNotNull(res1)
        assertEquals(2, res1?.hits?.size)
        assertEquals(0, res1?.sealedCount)

        // 2. Second query: 0 hits, 4 sealed
        vm.onSearchChanged("vazio")
        ShadowLooper.idleMainLooper(400, TimeUnit.MILLISECONDS)
        val res2 = vm.state.value.searchResult
        assertNotNull(res2)
        assertEquals(0, res2?.hits?.size)
        assertEquals(4, res2?.sealedCount)

        // 3. Third query: 1 hit, 0 sealed
        vm.onSearchChanged("único")
        ShadowLooper.idleMainLooper(400, TimeUnit.MILLISECONDS)
        val res3 = vm.state.value.searchResult
        assertNotNull(res3)
        assertEquals(1, res3?.hits?.size)
        assertEquals(0, res3?.sealedCount)
    }

    @Test
    fun searchQueryHandlesCompositeUnicodeEmojisAndWhitespaceTrimming() {
        val searchService = FakeSearchService()
        val repo = FakeRepository()
        val vm = createViewModel(repo, searchService)
        ShadowLooper.idleMainLooper()

        val rawInput = "  \n  🕊️ ✦ esperança & reflexão  \t  "
        vm.onSearchChanged(rawInput)
        ShadowLooper.idleMainLooper(400, TimeUnit.MILLISECONDS)

        assertEquals(rawInput, vm.state.value.searchTerms)
        assertEquals("🕊️ ✦ esperança & reflexão", searchService.lastQuery?.terms)
        assertFalse(vm.state.value.searchLoading)
        assertNull(vm.state.value.searchError)
    }

    @Test
    fun distinctionBetweenNoResultsFoundAndBlankQueryState() {
        val searchService = FakeSearchService(
            resultProvider = { query ->
                SearchResult(query, emptyList(), totalMatched = 0, sealedCount = 0, elapsedMillis = 4L)
            }
        )
        val repo = FakeRepository()
        val vm = createViewModel(repo, searchService)
        ShadowLooper.idleMainLooper()

        // Non-blank query that yields 0 hits
        vm.onSearchChanged("inexistente")
        ShadowLooper.idleMainLooper(400, TimeUnit.MILLISECONDS)

        val nonBlankState = vm.state.value
        assertEquals("inexistente", nonBlankState.searchTerms)
        assertNotNull(nonBlankState.searchResult)
        assertTrue(nonBlankState.searchResult!!.hits.isEmpty())
        assertFalse(nonBlankState.searchLoading)

        // Clear query -> searchResult becomes null (distinguishing empty search from no results)
        vm.clearSearch()
        ShadowLooper.idleMainLooper()

        val clearedState = vm.state.value
        assertEquals("", clearedState.searchTerms)
        assertNull(clearedState.searchResult)
        assertFalse(clearedState.searchLoading)
    }

    @Test
    fun clearingSearchBeforeDebounceCancelsPendingExecution() {
        val searchService = FakeSearchService()
        val repo = FakeRepository()
        val vm = createViewModel(repo, searchService)
        ShadowLooper.idleMainLooper()

        vm.onSearchChanged("palavra")
        // Advance only 150ms (less than 300ms debounce)
        ShadowLooper.idleMainLooper(150, TimeUnit.MILLISECONDS)

        // User clears search before debounce completes
        vm.clearSearch()
        ShadowLooper.idleMainLooper(400, TimeUnit.MILLISECONDS)

        assertEquals("", vm.state.value.searchTerms)
        assertNull(vm.state.value.searchResult)
        assertFalse(vm.state.value.searchLoading)
        assertEquals("Pending search must not execute after clearing", 0, searchService.searchCallCount)
        assertNull(searchService.lastQuery)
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
        var failSearch: Boolean = false,
        var resultProvider: ((SearchQuery) -> SearchResult)? = null,
    ) : SearchService {
        var searchCallCount = 0
        var lastQuery: SearchQuery? = null

        override suspend fun search(query: SearchQuery, settings: SearchExecutionSettings): SearchResult {
            searchCallCount++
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
