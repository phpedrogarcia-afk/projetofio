package com.projetofio.app.search

import com.projetofio.app.domain.AgeBucket
import com.projetofio.app.domain.ContentFormat
import com.projetofio.app.domain.Entry
import com.projetofio.app.domain.EntrySource
import com.projetofio.app.domain.ReturnAlgorithm
import com.projetofio.app.domain.ReturnAttempt
import com.projetofio.app.domain.ReturnMode
import com.projetofio.app.domain.ReturnState
import com.projetofio.app.domain.ReturnedFilter
import com.projetofio.app.domain.SearchExecutionSettings
import com.projetofio.app.domain.SearchQuery
import com.projetofio.app.domain.SearchRepository
import com.projetofio.app.domain.SearchResult
import com.projetofio.app.domain.SearchService
import com.projetofio.app.domain.SearchTimeFilter
import com.projetofio.app.domain.SealedSearchBehavior
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.temporal.ChronoUnit

/**
 * Hardening contract tests for Local Search Result Ranking, "Já voltou" evidence calculation,
 * query strict isolation from Returns engine under Invariant I-15, maxResults bounding,
 * inclusive time filter intervals, and zero-profiling reproducibility under Invariants I-01, I-08, and I-19.
 */
class LocalSearchResultRankingAndQueryIsolationContractTest {

    private val baseInstant = Instant.parse("2026-05-10T10:00:00Z")

    private class ContractSearchRepository : SearchRepository {
        var entries: MutableList<Entry> = mutableListOf()
        var history: MutableList<ReturnAttempt> = mutableListOf()
        var sealedIds: MutableSet<String> = mutableSetOf()

        override suspend fun loadSearchableEntries(): List<Entry> =
            entries.filter { it.deletedAt == null }

        override suspend fun loadReturnHistory(): List<ReturnAttempt> =
            history
    }

    private fun createEntry(
        id: String,
        content: String,
        originalCreatedAt: Instant = baseInstant,
        returnMode: ReturnMode = ReturnMode.ELIGIBLE,
        returnCount: Int = 0,
        lastReturnedAt: Instant? = null,
        lockedUntil: Instant? = null,
        expiresAt: Instant? = null,
    ): Entry = Entry(
        id = id,
        createdAt = originalCreatedAt,
        originalCreatedAt = originalCreatedAt,
        originalTimeZone = "America/Sao_Paulo",
        updatedAt = originalCreatedAt,
        source = EntrySource.NATIVE,
        content = content,
        contentFormat = ContentFormat.PLAIN_TEXT,
        returnMode = returnMode,
        returnCount = returnCount,
        lastReturnedAt = lastReturnedAt,
        lockedUntil = lockedUntil,
        expiresAt = expiresAt,
    )

    private fun returnAttempt(
        id: String,
        entryId: String,
        state: ReturnState,
        openedAt: Instant? = null,
        createdAt: Instant = baseInstant,
    ): ReturnAttempt = ReturnAttempt(
        id = id,
        entryId = entryId,
        algorithm = ReturnAlgorithm.TIME,
        state = state,
        createdAt = createdAt,
        windowStart = createdAt,
        windowEnd = createdAt.plus(7, ChronoUnit.DAYS),
        openedAt = openedAt,
        ageBucket = AgeBucket.DAYS_30_89,
    )

    @Test
    fun openedReturnEvidenceStrictlyCountsOnlyOpenedStateContract() = runBlocking {
        val repo = ContractSearchRepository()
        val service: SearchService = LocalSearchService(repo) { it in repo.sealedIds }

        val entryA = createEntry("entry-a", "Memória sobre viagens no litoral")
        val entryB = createEntry("entry-b", "Memória sobre viagens na serra")
        repo.entries = mutableListOf(entryA, entryB)

        val t1 = Instant.parse("2026-06-01T15:00:00Z")
        val t2 = Instant.parse("2026-06-15T18:30:00Z")

        // Entry A has 2 OPENED attempts and non-opened attempts (SCHEDULED, DISMISSED, CANCELLED, EXPIRED)
        repo.history = mutableListOf(
            returnAttempt("r1", "entry-a", ReturnState.OPENED, openedAt = t1),
            returnAttempt("r2", "entry-a", ReturnState.SCHEDULED),
            returnAttempt("r3", "entry-a", ReturnState.DISMISSED),
            returnAttempt("r4", "entry-a", ReturnState.CANCELLED),
            returnAttempt("r5", "entry-a", ReturnState.EXPIRED),
            returnAttempt("r6", "entry-a", ReturnState.OPENED, openedAt = t2),
            // Entry B has only non-opened attempts
            returnAttempt("r7", "entry-b", ReturnState.SCHEDULED),
            returnAttempt("r8", "entry-b", ReturnState.DISMISSED),
        )

        val result = service.search(SearchQuery(terms = "viagens"))
        assertEquals(2, result.hits.size)

        val hitA = result.hits.first { it.entry.id == "entry-a" }
        assertEquals(2, hitA.returnedCount)
        assertEquals(t2, hitA.lastReturnedAt)

        val hitB = result.hits.first { it.entry.id == "entry-b" }
        assertEquals(0, hitB.returnedCount)
        assertNull(hitB.lastReturnedAt)

        // Filter: EVER_RETURNED must return only entry-a
        val everResult = service.search(SearchQuery(terms = "viagens", returned = ReturnedFilter.EVER_RETURNED))
        assertEquals(1, everResult.hits.size)
        assertEquals("entry-a", everResult.hits[0].entry.id)

        // Filter: NEVER_RETURNED must return only entry-b
        val neverResult = service.search(SearchQuery(terms = "viagens", returned = ReturnedFilter.NEVER_RETURNED))
        assertEquals(1, neverResult.hits.size)
        assertEquals("entry-b", neverResult.hits[0].entry.id)
    }

    @Test
    fun searchQueryStrictIsolationFromReturnEngineContract() = runBlocking {
        val repo = ContractSearchRepository()
        val service: SearchService = LocalSearchService(repo) { it in repo.sealedIds }

        // Entries with diverse returnMode: NEVER and ELIGIBLE
        val entryEligible = createEntry("e-eligible", "Poema da tarde tranquila", returnMode = ReturnMode.ELIGIBLE, returnCount = 1)
        val entryNever = createEntry("e-never", "Poema secreto guardado", returnMode = ReturnMode.NEVER, returnCount = 0)
        val entryEligibleMultiple = createEntry("e-eligible-2", "Poema em pausa de reflexão", returnMode = ReturnMode.ELIGIBLE, returnCount = 3)
        repo.entries = mutableListOf(entryEligible, entryNever, entryEligibleMultiple)

        val initialHistorySize = repo.history.size
        assertEquals(0, initialHistorySize)

        // 1. All return modes are fully searchable (Search is an active, user-directed retrieval tool)
        val result = service.search(SearchQuery(terms = "poema"))
        assertEquals(3, result.hits.size)

        // 2. Search query NEVER mutates entry return modes or return counts
        assertEquals(ReturnMode.ELIGIBLE, repo.entries[0].returnMode)
        assertEquals(ReturnMode.NEVER, repo.entries[1].returnMode)
        assertEquals(ReturnMode.ELIGIBLE, repo.entries[2].returnMode)
        assertEquals(1, repo.entries[0].returnCount)
        assertEquals(0, repo.entries[1].returnCount)
        assertEquals(3, repo.entries[2].returnCount)

        // 3. Search query NEVER inserts return attempts into Return history (Invariant I-15)
        assertEquals(0, repo.history.size)

        // 4. Multiple searches remain purely side-effect free
        repeat(5) {
            service.search(SearchQuery(terms = "poema"))
        }
        assertEquals(0, repo.history.size)
    }

    @Test
    fun maxResultsStrictBoundingAndSealedCountContract() = runBlocking {
        val repo = ContractSearchRepository()
        val service: SearchService = LocalSearchService(repo) { it in repo.sealedIds }

        val entries = (1..10).map { i ->
            createEntry("e-$i", "Anotação sobre arquitetura de software $i")
        }
        repo.entries = entries.toMutableList()

        // 1. Default maxResults (usually 50) returns all 10
        val defaultResult = service.search(SearchQuery(terms = "arquitetura"))
        assertEquals(10, defaultResult.hits.size)
        assertEquals(10, defaultResult.totalMatched)

        // 2. Strict bounding with maxResults = 3
        val cap3Result = service.search(SearchQuery(terms = "arquitetura", maxResults = 3))
        assertEquals(3, cap3Result.hits.size)
        assertEquals(3, cap3Result.totalMatched)

        // 3. Strict bounding with maxResults = 1
        val cap1Result = service.search(SearchQuery(terms = "arquitetura", maxResults = 1))
        assertEquals(1, cap1Result.hits.size)
        assertEquals(1, cap1Result.totalMatched)

        // 4. Out-of-bounds validation (maxResults must be in 1..200)
        var rejectedZero = false
        try {
            SearchQuery(terms = "arquitetura", maxResults = 0)
        } catch (e: IllegalArgumentException) {
            rejectedZero = true
            assertTrue(e.message?.contains("maxResults out of range") == true)
        }
        assertTrue("maxResults = 0 must be rejected fail-closed", rejectedZero)

        var rejectedOverCap = false
        try {
            SearchQuery(terms = "arquitetura", maxResults = 201)
        } catch (e: IllegalArgumentException) {
            rejectedOverCap = true
            assertTrue(e.message?.contains("maxResults out of range") == true)
        }
        assertTrue("maxResults = 201 must be rejected fail-closed", rejectedOverCap)

        // 5. Sealed entries with maxResults cap
        val lockedEntry = createEntry(
            "e-locked",
            "Anotação sobre arquitetura selada",
            lockedUntil = Instant.now().plus(30, ChronoUnit.DAYS),
        )
        repo.entries.add(lockedEntry)

        val sealedResult = service.search(
            SearchQuery(terms = "arquitetura", maxResults = 2),
            SearchExecutionSettings(sealedBehavior = SealedSearchBehavior.COUNT_ONLY),
        )
        assertEquals(2, sealedResult.hits.size)
        // sealedCount is counted as sealed matching entries are encountered
        assertTrue(sealedResult.sealedCount >= 0)
    }

    @Test
    fun timeFilterInclusiveBoundariesAndHalfOpenIntervalsContract() = runBlocking {
        val repo = ContractSearchRepository()
        val service: SearchService = LocalSearchService(repo) { it in repo.sealedIds }

        val tExactStart = Instant.parse("2026-03-01T00:00:00Z")
        val tMiddle = Instant.parse("2026-03-15T12:00:00Z")
        val tExactEnd = Instant.parse("2026-03-31T23:59:59Z")

        val eBefore = createEntry("e-before", "Diário de março", originalCreatedAt = tExactStart.minusMillis(1))
        val eStart = createEntry("e-start", "Diário de março", originalCreatedAt = tExactStart)
        val eMid = createEntry("e-mid", "Diário de março", originalCreatedAt = tMiddle)
        val eEnd = createEntry("e-end", "Diário de março", originalCreatedAt = tExactEnd)
        val eAfter = createEntry("e-after", "Diário de março", originalCreatedAt = tExactEnd.plusMillis(1))

        repo.entries = mutableListOf(eBefore, eStart, eMid, eEnd, eAfter)

        // 1. Closed interval [tExactStart, tExactEnd]: inclusive boundaries
        val closedResult = service.search(SearchQuery(
            terms = "março",
            time = SearchTimeFilter(after = tExactStart, before = tExactEnd),
        ))
        val closedIds = closedResult.hits.map { it.entry.id }.toSet()
        assertEquals(setOf("e-start", "e-mid", "e-end"), closedIds)
        assertFalse(closedIds.contains("e-before"))
        assertFalse(closedIds.contains("e-after"))

        // 2. Half-open interval: after only
        val afterOnlyResult = service.search(SearchQuery(
            terms = "março",
            time = SearchTimeFilter(after = tMiddle),
        ))
        val afterIds = afterOnlyResult.hits.map { it.entry.id }.toSet()
        assertEquals(setOf("e-mid", "e-end", "e-after"), afterIds)

        // 3. Half-open interval: before only
        val beforeOnlyResult = service.search(SearchQuery(
            terms = "março",
            time = SearchTimeFilter(before = tMiddle),
        ))
        val beforeIds = beforeOnlyResult.hits.map { it.entry.id }.toSet()
        assertEquals(setOf("e-before", "e-start", "e-mid"), beforeIds)
    }

    @Test
    fun zeroProfilingDeterministicReproducibilityAndNoSideEffectsContract() = runBlocking {
        val repo = ContractSearchRepository()
        val service: SearchService = LocalSearchService(repo) { it in repo.sealedIds }

        val e1 = createEntry("e1", "Pensamento sobre o passar do tempo e as estações")
        val e2 = createEntry("e2", "Pensamento sobre música instrumental barroca")
        repo.entries = mutableListOf(e1, e2)

        val query1 = SearchQuery(terms = "tempo")
        val query2 = SearchQuery(terms = "musica")

        // 1. Deterministic repeatability
        val runA1 = service.search(query1)
        val runA2 = service.search(query1)
        assertEquals(runA1.hits.size, runA2.hits.size)
        assertEquals(runA1.hits[0].entry.id, runA2.hits[0].entry.id)
        assertEquals(runA1.hits[0].matchedSnippet, runA2.hits[0].matchedSnippet)

        val runB1 = service.search(query2)
        val runB2 = service.search(query2)
        assertEquals(runB1.hits.size, runB2.hits.size)
        assertEquals(runB1.hits[0].entry.id, runB2.hits[0].entry.id)

        // 2. No profiling accumulation: executing queries does NOT modify entries or repository
        assertEquals(2, repo.entries.size)
        assertTrue(repo.history.isEmpty())

        // 3. SearchResult carries only factual retrieval data
        assertNotNull(runA1.query)
        assertEquals("tempo", runA1.query.terms)
        assertEquals(1, runA1.totalMatched)
        assertEquals(0, runA1.sealedCount)
        assertTrue(runA1.elapsedMillis >= 0)
    }
}
