package com.projetofio.app.search

import com.projetofio.app.domain.ContentFormat
import com.projetofio.app.domain.Entry
import com.projetofio.app.domain.EntrySource
import com.projetofio.app.domain.ReturnAttempt
import com.projetofio.app.domain.ReturnMode
import com.projetofio.app.domain.SearchExecutionSettings
import com.projetofio.app.domain.SearchQuery
import com.projetofio.app.domain.SearchRepository
import com.projetofio.app.domain.SearchResult
import com.projetofio.app.domain.SearchService
import com.projetofio.app.domain.SealedSearchBehavior
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.temporal.ChronoUnit

/**
 * Hardening contract tests for PT-BR Lexical and Full-Text Search (FTS) matching,
 * verbatim snippet preservation under Invariant I-01, multi-token conjunctive ordering,
 * diacritic and punctuation folding, active/deleted/expired/locked lifecycle boundaries,
 * and query zero-persistence isolation under Invariants I-14, I-15, I-17, and I-18.
 */
class FioDatabaseFtsAndExactSearchMatchingContractTest {

    private val baseInstant = Instant.parse("2026-07-01T12:00:00Z")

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
        createdAt: Instant = baseInstant,
        deletedAt: Instant? = null,
        purgeAfter: Instant? = null,
        lockedUntil: Instant? = null,
        expiresAt: Instant? = null,
    ): Entry = Entry(
        id = id,
        createdAt = createdAt,
        originalCreatedAt = createdAt,
        originalTimeZone = "America/Sao_Paulo",
        updatedAt = createdAt,
        source = EntrySource.NATIVE,
        content = content,
        contentFormat = ContentFormat.PLAIN_TEXT,
        returnMode = ReturnMode.ELIGIBLE,
        deletedAt = deletedAt,
        purgeAfter = purgeAfter,
        lockedUntil = lockedUntil,
        expiresAt = expiresAt,
    )

    @Test
    fun ptBrDiacriticAndCaseFoldingExactSnippetVerbatimPreservationContract() = runBlocking {
        val repo = ContractSearchRepository()
        val service: SearchService = LocalSearchService(repo) { it in repo.sealedIds }

        // Text with accented vowels, cedilha, varied casing and punctuation
        val originalText = "Ouvir a voz do Coração, com Ação e Café expresso pela manhã!"
        val entry = createEntry("e-ptbr", originalText)
        repo.entries = mutableListOf(entry)

        // 1. Query without diacritics and lowercase matches accented words
        val queryUnaccented = SearchQuery(terms = "coracao acao cafe")
        val result1 = service.search(queryUnaccented)
        assertEquals(1, result1.hits.size)
        assertEquals("e-ptbr", result1.hits[0].entry.id)

        // Verbatim snippet must preserve original casing and accents ("Coração", "Ação", "Café")
        val snippet1 = result1.hits[0].matchedSnippet
        assertTrue("Snippet must preserve exact original 'Coração': $snippet1", snippet1.contains("Coração"))
        assertTrue("Snippet must preserve exact original 'Ação': $snippet1", snippet1.contains("Ação"))
        assertTrue("Snippet must preserve exact original 'Café': $snippet1", snippet1.contains("Café"))
        assertFalse("Snippet must not contain artificial normalized lowercase 'coracao'", snippet1.contains("coracao"))

        // 2. Query in UPPERCASE with accents matches
        val queryUpper = SearchQuery(terms = "CORAÇÃO MANHÃ")
        val result2 = service.search(queryUpper)
        assertEquals(1, result2.hits.size)
        assertTrue(result2.hits[0].matchedSnippet.contains("Coração"))
        assertTrue(result2.hits[0].matchedSnippet.contains("manhã"))

        // 3. Decomposed NFD character offset alignment (no drift on multi-accent strings)
        val multiAccentDoc = "À época da avó e do bisavô, bênçãos não faltavam na reunião."
        val multiEntry = createEntry("e-accents", multiAccentDoc)
        repo.entries = mutableListOf(multiEntry)

        val queryMulti = SearchQuery(terms = "epoca avo bisavo bencaos")
        val result3 = service.search(queryMulti)
        assertEquals(1, result3.hits.size)
        val snippet3 = result3.hits[0].matchedSnippet
        assertTrue(snippet3.contains("época"))
        assertTrue(snippet3.contains("avó"))
        assertTrue(snippet3.contains("bisavô"))
        assertTrue(snippet3.contains("bênçãos"))
    }

    @Test
    fun multiTokenStrictRelativeOrderAndMidTypingPrefixContract() = runBlocking {
        val repo = ContractSearchRepository()
        val service: SearchService = LocalSearchService(repo) { it in repo.sealedIds }

        val doc = "O sol nasceu no horizonte distante e iluminou o vale sereno."
        repo.entries = mutableListOf(createEntry("e-order", doc))

        // 1. Natural forward order matches
        val forwardResult = service.search(SearchQuery(terms = "sol nasceu horizonte"))
        assertEquals(1, forwardResult.hits.size)

        // 2. Mid-typing prefix match on LAST token succeeds
        val midTypingResult = service.search(SearchQuery(terms = "sol nasceu horiz"))
        assertEquals(1, midTypingResult.hits.size)

        val midTypingEnd = service.search(SearchQuery(terms = "iluminou val"))
        assertEquals(1, midTypingEnd.hits.size)

        // 3. Mid-typing prefix match on NON-LAST token FAILS (only the last token may be partial)
        val partialFirstResult = service.search(SearchQuery(terms = "nasceu horiz"))
        assertEquals(1, partialFirstResult.hits.size)
        val invalidPartialFirst = service.search(SearchQuery(terms = "nasc horizonte"))
        assertEquals(0, invalidPartialFirst.hits.size)

        // 4. Inverted document order FAILS (strict relative order requirement)
        val invertedResult = service.search(SearchQuery(terms = "horizonte nasceu"))
        assertEquals(0, invertedResult.hits.size)

        val invertedFull = service.search(SearchQuery(terms = "sereno vale sol"))
        assertEquals(0, invertedFull.hits.size)

        // 5. Single character mid-typing prefix works for last token
        val singleCharLast = service.search(SearchQuery(terms = "sol n"))
        assertEquals(1, singleCharLast.hits.size)
    }

    @Test
    fun punctuationStrippingAndAlphanumericTokenIntegrityContract() = runBlocking {
        val repo = ContractSearchRepository()
        val service: SearchService = LocalSearchService(repo) { it in repo.sealedIds }

        val complexText = "Registro Fio 2026: modelo v1, lote-42b às 14h30 com 100km rodados; tudo 100% ok!"
        repo.entries = mutableListOf(createEntry("e-punct", complexText))

        // 1. Alphanumerics with embedded numbers are preserved
        assertTrue(service.search(SearchQuery(terms = "2026")).hits.isNotEmpty())
        assertTrue(service.search(SearchQuery(terms = "v1")).hits.isNotEmpty())
        assertTrue(service.search(SearchQuery(terms = "42b")).hits.isNotEmpty())
        assertTrue(service.search(SearchQuery(terms = "14h30")).hits.isNotEmpty())
        assertTrue(service.search(SearchQuery(terms = "100km")).hits.isNotEmpty())
        assertTrue(service.search(SearchQuery(terms = "100")).hits.isNotEmpty())

        // 2. Heavy punctuation in query strips cleanly without syntax error
        val heavyPunctQuery = SearchQuery(terms = "\"fio\", «2026» / [modelo]: v1?!")
        val punctResult = service.search(heavyPunctQuery)
        assertEquals(1, punctResult.hits.size)
        assertEquals("e-punct", punctResult.hits[0].entry.id)

        // 3. Punctuation-only queries normalize to empty and return fallback safely
        val emptyPunctResult = service.search(SearchQuery(terms = "— … , ; : ! ?"))
        assertEquals(1, emptyPunctResult.hits.size)
        // Fallback returns snippet containing original text
        assertTrue(emptyPunctResult.hits[0].matchedSnippet.contains("Registro Fio 2026"))

        // 4. Tabs, line breaks, carriage returns collapse as whitespace token boundaries
        val multilineText = "Primeira linha\n\tSegunda linha\r\nTerceira linha"
        repo.entries = mutableListOf(createEntry("e-lines", multilineText))
        val multilineResult = service.search(SearchQuery(terms = "primeira segunda terceira"))
        assertEquals(1, multilineResult.hits.size)
    }

    @Test
    fun activeVsSoftDeletedVsExpiredVsLockedBoundaryIsolationContract() = runBlocking {
        val repo = ContractSearchRepository()
        val service: SearchService = LocalSearchService(repo) { it in repo.sealedIds }

        val now = Instant.now()
        val activeEntry = createEntry("e-active", "Café matinal na sacada do apartamento")
        val softDeleted = createEntry(
            "e-deleted",
            "Café esquecido na lixeira",
            deletedAt = now.minus(2, ChronoUnit.DAYS),
            purgeAfter = now.plus(28, ChronoUnit.DAYS),
        )
        val expiredEphem = createEntry(
            "e-expired",
            "Café rápido nota efêmera vencida",
            expiresAt = now.minus(1, ChronoUnit.HOURS),
        )
        val activeEphem = createEntry(
            "e-ephem-live",
            "Café rápido nota efêmera válida",
            expiresAt = now.plus(2, ChronoUnit.DAYS),
        )
        val lockedMatching = createEntry(
            "e-locked-match",
            "Café lacrado no tempo até o próximo ano",
            lockedUntil = now.plus(365, ChronoUnit.DAYS),
        )
        val lockedNonMatching = createEntry(
            "e-locked-other",
            "Segredo astronômico sobre as estrelas",
            lockedUntil = now.plus(365, ChronoUnit.DAYS),
        )

        repo.entries = mutableListOf(
            activeEntry,
            softDeleted,
            expiredEphem,
            activeEphem,
            lockedMatching,
            lockedNonMatching,
        )

        // 1. Search with default COUNT_ONLY behavior
        val resultCountOnly = service.search(
            SearchQuery(terms = "cafe"),
            SearchExecutionSettings(sealedBehavior = SealedSearchBehavior.COUNT_ONLY),
        )

        // Hits must contain active permanent and active ephemeral ONLY
        val hitIds = resultCountOnly.hits.map { it.entry.id }.toSet()
        assertEquals(setOf("e-active", "e-ephem-live"), hitIds)

        // Soft-deleted entry is completely invisible (0 hits, 0 sealed)
        assertFalse(hitIds.contains("e-deleted"))

        // Expired ephemeral entry is completely excluded from search (privacy/threat model)
        assertFalse(hitIds.contains("e-expired"))

        // Locked entry matching query is counted in sealedCount
        // lockedNonMatching does NOT match query "cafe", so it must NOT increment sealedCount
        assertEquals(1, resultCountOnly.sealedCount)

        // 2. Search with HIDDEN behavior: sealedCount is suppressed to 0
        val resultHidden = service.search(
            SearchQuery(terms = "cafe"),
            SearchExecutionSettings(sealedBehavior = SealedSearchBehavior.HIDDEN),
        )
        assertEquals(2, resultHidden.hits.size)
        assertEquals(0, resultHidden.sealedCount)

        // 3. Once lockedUntil passes (unlock event), entry surfaces in search hits normally
        val unlockedEntry = lockedMatching.copy(lockedUntil = now.minusSeconds(1))
        repo.entries = mutableListOf(unlockedEntry)
        val resultUnlocked = service.search(SearchQuery(terms = "cafe"))
        assertEquals(1, resultUnlocked.hits.size)
        assertEquals("e-locked-match", resultUnlocked.hits[0].entry.id)
        assertEquals(0, resultUnlocked.sealedCount)
    }

    @Test
    fun searchQueryIsolationAndZeroPersistenceContract() = runBlocking {
        val repo = ContractSearchRepository()
        val service: SearchService = LocalSearchService(repo) { it in repo.sealedIds }

        val entry1 = createEntry("e1", "Pensamento reservado número um")
        val entry2 = createEntry("e2", "Pensamento confidencial número dois")
        repo.entries = mutableListOf(entry1, entry2)

        val query = SearchQuery(terms = "pensamento confidencial", maxResults = 5)

        // 1. Execute multiple searches
        val resultFirst = service.search(query)
        val resultSecond = service.search(query)

        // 2. Deterministic idempotency: identical hits, counts, zero mutation
        assertEquals(1, resultFirst.hits.size)
        assertEquals(1, resultSecond.hits.size)
        assertEquals("e2", resultFirst.hits[0].entry.id)
        assertEquals("e2", resultSecond.hits[0].entry.id)

        // 3. Search query object is unmodified and retains original terms
        assertEquals("pensamento confidencial", query.terms)
        assertEquals(5, query.maxResults)

        // 4. Repository remains clean and unmutated: no side-effects, no logs, no drafts inserted
        assertEquals(2, repo.entries.size)
        assertTrue(repo.history.isEmpty())

        // 5. Elapsed time is captured and non-negative
        assertTrue(resultFirst.elapsedMillis >= 0)
        assertNotNull(resultFirst.query)
    }
}
