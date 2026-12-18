package com.projetofio.app.search

import com.projetofio.app.domain.ContentFormat
import com.projetofio.app.domain.Entry
import com.projetofio.app.domain.EntryObservation
import com.projetofio.app.domain.EntrySource
import com.projetofio.app.domain.ReturnAttempt
import com.projetofio.app.domain.ReturnMode
import com.projetofio.app.domain.SearchExecutionSettings
import com.projetofio.app.domain.SearchQuery
import com.projetofio.app.domain.SearchRepository
import com.projetofio.app.domain.SealedSearchBehavior
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * L4 — Search over posterior observations, exact quoted phrases,
 * and deterministic 1-typo fallback (preserving I-01 verbatim words and I-20 isolation).
 */
class ObservationPhraseAndTypoSearchTest {

    private val now = Instant.parse("2026-12-18T12:00:00Z")
    private val clock = Clock.fixed(now, ZoneOffset.UTC)

    private class FakeSearchRepo(
        private val entries: List<Entry>,
        private val observations: Map<String, List<EntryObservation>> = emptyMap(),
    ) : SearchRepository {
        override suspend fun loadSearchableEntries(): List<Entry> = entries
        override suspend fun loadReturnHistory(): List<ReturnAttempt> = emptyList()
        override suspend fun loadSearchableObservations(): Map<String, List<EntryObservation>> = observations
    }

    private fun entry(
        id: String,
        content: String,
        lockedUntil: Instant? = null,
        expiresAt: Instant? = null,
    ) = Entry(
        id = id,
        createdAt = now.minus(10, ChronoUnit.DAYS),
        originalCreatedAt = now.minus(10, ChronoUnit.DAYS),
        originalTimeZone = "America/Sao_Paulo",
        updatedAt = now.minus(10, ChronoUnit.DAYS),
        source = EntrySource.NATIVE,
        content = content,
        contentFormat = ContentFormat.PLAIN_TEXT,
        returnMode = ReturnMode.ELIGIBLE,
        lockedUntil = lockedUntil,
        expiresAt = expiresAt,
    )

    @Test
    fun quotedExactPhraseRequiresContiguousTokensAndPreservesVerbatimSnippet() = runBlocking {
        val exact = entry("e-exact", "Tomei café da manhã olhando a serra silenciosa.")
        val scattered = entry("e-scattered", "Tomei café forte na casa da tia pela manhã.")
        val service = LocalSearchService(FakeSearchRepo(listOf(exact, scattered)), clock)

        val quotedResult = service.search(SearchQuery(terms = "\"café da manhã\""))
        assertEquals(1, quotedResult.hits.size)
        assertEquals("e-exact", quotedResult.hits[0].entry.id)
        assertTrue(quotedResult.hits[0].matchedSnippet.contains("café da manhã"))

        // Without quotes, both match because tokens appear in relative order
        val unquotedResult = service.search(SearchQuery(terms = "cafe da manha"))
        assertEquals(2, unquotedResult.hits.size)
    }

    @Test
    fun searchFindsPosteriorObservationVerbatimWithoutDuplicatingParentAndRespectsLock() = runBlocking {
        val active = entry("e-active", "Nota breve sobre uma caminhada.")
        val locked = entry(
            id = "e-locked",
            content = "Memória lacrada.",
            lockedUntil = now.plus(30, ChronoUnit.DAYS),
        )
        val observations = mapOf(
            "e-active" to listOf(
                EntryObservation(
                    id = "obs-1",
                    entryId = "e-active",
                    createdAt = now.minus(2, ChronoUnit.DAYS),
                    content = "Relendo anos depois: o farol de Itapuã estava aceso!",
                ),
            ),
            "e-locked" to listOf(
                EntryObservation(
                    id = "obs-locked",
                    entryId = "e-locked",
                    createdAt = now.minus(1, ChronoUnit.DAYS),
                    content = "Observação lacrada sobre o farol de Itapuã.",
                ),
            ),
        )

        val service = LocalSearchService(FakeSearchRepo(listOf(active, locked), observations), clock)
        val result = service.search(
            SearchQuery(terms = "farol itapua"),
            SearchExecutionSettings(sealedBehavior = SealedSearchBehavior.COUNT_ONLY),
        )

        assertEquals(1, result.hits.size)
        assertEquals("e-active", result.hits[0].entry.id)
        assertTrue(
            "Snippet must come verbatim from the matching observation: ${result.hits[0].matchedSnippet}",
            result.hits[0].matchedSnippet.contains("farol de Itapuã"),
        )
        // Locked entry matched via its observation is counted factually without leaking plaintext
        assertEquals(1, result.sealedCount)
        assertFalse(result.hits.any { it.entry.id == "e-locked" })
    }

    @Test
    fun controlledOneTypoFallbackRecoversVerbatimEntryOnlyWhenExactHitsAreEmpty() = runBlocking {
        val e1 = entry("e1", "Caminhada longa olhando o horizonte tranquilo.")
        val e2 = entry("e2", "Registro sobre uma horzionte fictícia escrita literalmente.")

        val serviceOnlyReal = LocalSearchService(FakeSearchRepo(listOf(e1)), clock)

        // Transposition ("horzionte" -> "horizonte")
        val transposed = serviceOnlyReal.search(SearchQuery(terms = "horzionte"))
        assertEquals(1, transposed.hits.size)
        assertEquals("e1", transposed.hits[0].entry.id)
        assertTrue(transposed.hits[0].matchedSnippet.contains("horizonte"))

        // Substitution ("caminhoda" -> "caminhada"), deletion ("caminhda"), insertion ("caminhaada")
        assertEquals(1, serviceOnlyReal.search(SearchQuery(terms = "caminhoda")).hits.size)
        assertEquals(1, serviceOnlyReal.search(SearchQuery(terms = "caminhda")).hits.size)
        assertEquals(1, serviceOnlyReal.search(SearchQuery(terms = "caminhaada")).hits.size)

        // Quoted exact phrase disables typo fallback (user explicitly asked for literal match)
        assertEquals(0, serviceOnlyReal.search(SearchQuery(terms = "\"horzionte\"")).hits.size)

        // Distance >= 2 does NOT match
        assertEquals(0, serviceOnlyReal.search(SearchQuery(terms = "hroznite")).hits.size)

        // When an exact hit exists, fuzzy fallback does NOT dilute exact results
        val serviceWithBoth = LocalSearchService(FakeSearchRepo(listOf(e1, e2)), clock)
        val exactWins = serviceWithBoth.search(SearchQuery(terms = "horzionte"))
        assertEquals(1, exactWins.hits.size)
        assertEquals("e2", exactWins.hits[0].entry.id)
    }

    @Test
    fun typoFallbackStillEnforcesStrictRelativeOrderAndShortTokenExactness() = runBlocking {
        val e1 = entry("e1", "O sol nasceu no horizonte distante.")
        val service = LocalSearchService(FakeSearchRepo(listOf(e1)), clock)

        // Inverted order must still fail even with fuzzy fallback
        assertEquals(0, service.search(SearchQuery(terms = "horzionte nasceu")).hits.size)

        // Short token (< 5 chars) must remain exact ("sol" vs "sal")
        assertEquals(0, service.search(SearchQuery(terms = "sal horzionte")).hits.size)
    }
}
