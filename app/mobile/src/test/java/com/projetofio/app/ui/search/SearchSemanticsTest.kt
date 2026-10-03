package com.projetofio.app.ui.search

import com.projetofio.app.domain.Entry
import com.projetofio.app.domain.SearchHit
import com.projetofio.app.domain.SearchQuery
import com.projetofio.app.domain.SearchResult
import com.projetofio.app.domain.SearchTimeFilter
import com.projetofio.app.search.LexicalTokenizer
import com.projetofio.app.ui.searchClearButtonTestTag
import com.projetofio.app.ui.searchCosmicHitGlyph
import com.projetofio.app.ui.searchDefaultSuggestedTags
import com.projetofio.app.ui.searchEmptyNoticeTestTag
import com.projetofio.app.ui.searchEmptyStateText
import com.projetofio.app.ui.searchErrorMessage
import com.projetofio.app.ui.searchErrorTestTag
import com.projetofio.app.ui.searchFieldClearButtonDescription
import com.projetofio.app.ui.searchFieldClearButtonSymbol
import com.projetofio.app.ui.searchFieldPlaceholder
import com.projetofio.app.ui.searchFieldTestTag
import com.projetofio.app.ui.searchHitRowClickLabel
import com.projetofio.app.ui.searchHitRowDescription
import com.projetofio.app.ui.searchHitRowTestTag
import com.projetofio.app.ui.searchHitsCountSummary
import com.projetofio.app.ui.searchLoadingDescription
import com.projetofio.app.ui.searchLoadingTestTag
import com.projetofio.app.ui.searchPhilosophicalFooter
import com.projetofio.app.ui.searchResultSummaryDescription
import com.projetofio.app.ui.searchResultsCountTestTag
import com.projetofio.app.ui.searchReturnedCountLabel
import com.projetofio.app.ui.searchScreenTestTag
import com.projetofio.app.ui.searchScreenTitleDescription
import com.projetofio.app.ui.searchScreenTitleText
import com.projetofio.app.ui.searchSealedCountSummary
import com.projetofio.app.ui.searchSealedNoticeTestTag
import com.projetofio.app.domain.ReturnedFilter
import com.projetofio.app.domain.SearchExecutionSettings
import com.projetofio.app.domain.SearchScope
import com.projetofio.app.domain.SealedSearchBehavior
import com.projetofio.app.ui.searchDeleteConfirmTestTag
import com.projetofio.app.ui.searchDeleteDialogTestTag
import com.projetofio.app.ui.searchDeleteDismissTestTag
import com.projetofio.app.ui.searchSettingsButtonDescription
import com.projetofio.app.ui.searchSettingsButtonTestTag
import com.projetofio.app.ui.searchSettingsButtonText
import com.projetofio.app.ui.searchSubtitleText
import com.projetofio.app.ui.searchSuggestionClickLabel
import com.projetofio.app.ui.searchSuggestionTestTag
import com.projetofio.app.ui.searchSuggestionsHeader
import com.projetofio.app.ui.searchTitleTestTag
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchSemanticsTest {

    @Test
    fun searchScreenTitleAndSettingsDescriptionsAreClear() {
        assertEquals("Encontrar", searchScreenTitleDescription())
        assertEquals("Abrir Ajustes", searchSettingsButtonDescription())
        assertEquals("Limpar busca", searchFieldClearButtonDescription())
    }

    @Test
    fun searchHitsCountSummaryFormatsPluralizationCorrectly() {
        assertEquals("Nenhum resultado", searchHitsCountSummary(0))
        assertEquals("1 resultado", searchHitsCountSummary(1))
        assertEquals("2 resultados", searchHitsCountSummary(2))
        assertEquals("42 resultados", searchHitsCountSummary(42))
    }

    @Test
    fun searchSealedCountSummaryFormatsSingularAndPlural() {
        // Invariant I-18: Vector and lexical branches respect sealed entries
        assertEquals("1 nota selada permaneceu oculta.", searchSealedCountSummary(1))
        assertEquals("3 notas seladas permaneceram ocultas.", searchSealedCountSummary(3))
    }

    @Test
    fun searchEmptyStateTextMatchesInvariants() {
        // Invariant I-27: Retriever-not-interpreter
        assertEquals("Nada no Arquivo contém essas palavras.", searchEmptyStateText())
    }

    @Test
    fun searchReturnedCountLabelFormatsPluralizationCorrectly() {
        // Invariant I-19: "Já voltou" is factual (OPENED count), never interpretive
        assertEquals("Já voltou 1 vez", searchReturnedCountLabel(1))
        assertEquals("Já voltou 2 vezes", searchReturnedCountLabel(2))
        assertEquals("Já voltou 5 vezes", searchReturnedCountLabel(5))
    }

    @Test
    fun searchHitRowDescriptionCombinesDaySnippetAndReturnedCount() {
        val descriptionWithoutReturn = searchHitRowDescription(
            day = "28 de set. de 2026",
            snippet = "palavras guardadas em silêncio",
            returnedCount = 0,
        )
        assertEquals("28 de set. de 2026. palavras guardadas em silêncio", descriptionWithoutReturn)

        val descriptionWithSingleReturn = searchHitRowDescription(
            day = "15 de ago. de 2026",
            snippet = "olhando as estrelas",
            returnedCount = 1,
        )
        assertEquals("15 de ago. de 2026. olhando as estrelas. Já voltou 1 vez", descriptionWithSingleReturn)

        val descriptionWithMultipleReturns = searchHitRowDescription(
            day = "01 de jan. de 2026",
            snippet = "começo de ano",
            returnedCount = 3,
        )
        assertEquals("01 de jan. de 2026. começo de ano. Já voltou 3 vezes", descriptionWithMultipleReturns)
    }

    @Test
    fun searchSuggestionClickLabelFormatsProperly() {
        assertEquals("Buscar por sonhos", searchSuggestionClickLabel("sonhos"))
        assertEquals("Buscar por memórias", searchSuggestionClickLabel("memórias"))
    }

    @Test
    fun searchSealedCountSummaryHandlesZeroAndLargeCounts() {
        assertEquals("0 notas seladas permaneceram ocultas.", searchSealedCountSummary(0))
        assertEquals("100 notas seladas permaneceram ocultas.", searchSealedCountSummary(100))
    }

    @Test
    fun searchReturnedCountLabelHandlesZeroAndLargeCounts() {
        assertEquals("Já voltou 0 vezes", searchReturnedCountLabel(0))
        assertEquals("Já voltou 10 vezes", searchReturnedCountLabel(10))
    }

    @Test
    fun searchHitRowDescriptionPreservesExactPunctuationAndLineBreaks() {
        val description = searchHitRowDescription(
            day = "Ontem, 23:59",
            snippet = "pensamento com\nquebra de linha e vírgula, ponto.",
            returnedCount = 0,
        )
        assertEquals("Ontem, 23:59. pensamento com\nquebra de linha e vírgula, ponto.", description)
    }

    @Test
    fun searchSuggestionClickLabelPreservesAccentedWordsAndSymbols() {
        assertEquals("Buscar por gratidão", searchSuggestionClickLabel("gratidão"))
        assertEquals("Buscar por ideias & reflexões", searchSuggestionClickLabel("ideias & reflexões"))
    }
    @Test
    fun searchHitsCountSummaryHandlesNegativeCountsDefensively() {
        assertEquals("-1 resultados", searchHitsCountSummary(-1))
        assertEquals("-10 resultados", searchHitsCountSummary(-10))
    }

    @Test
    fun searchHitRowDescriptionHandlesZeroAndSingleWordSnippets() {
        val singleWord = searchHitRowDescription(
            day = "Hoje",
            snippet = "Silêncio",
            returnedCount = 0,
        )
        assertEquals("Hoje. Silêncio", singleWord)

        val emptySnippet = searchHitRowDescription(
            day = "Hoje",
            snippet = "",
            returnedCount = 0,
        )
        assertEquals("Hoje. ", emptySnippet)
    }

    @Test
    fun searchHitRowDescriptionOmitsReturnedNoticeForZeroOrNegativeCount() {
        val zeroCount = searchHitRowDescription("Ontem", "nota", 0)
        assertEquals("Ontem. nota", zeroCount)

        val negativeCount = searchHitRowDescription("Ontem", "nota", -1)
        assertEquals("Ontem. nota", negativeCount)
    }

    @Test
    fun searchSuggestionClickLabelPreservesLeadingTrailingWhitespaceAndSymbols() {
        assertEquals("Buscar por #noite", searchSuggestionClickLabel("#noite"))
        assertEquals("Buscar por \"tempo\"", searchSuggestionClickLabel("\"tempo\""))
        assertEquals("Buscar por 2026", searchSuggestionClickLabel("2026"))
    }

    @Test
    fun searchSealedCountSummaryPluralEdgeCases() {
        assertEquals("2 notas seladas permaneceram ocultas.", searchSealedCountSummary(2))
        assertEquals("21 notas seladas permaneceram ocultas.", searchSealedCountSummary(21))
        assertEquals("1000 notas seladas permaneceram ocultas.", searchSealedCountSummary(1000))
    }

    @Test
    fun searchHitRowDescriptionWithQuotesEmojisAndLargeReturnCounts() {
        val withQuotes = searchHitRowDescription(
            day = "Ontem",
            snippet = "\"O tempo passa depressa\"",
            returnedCount = 0,
        )
        assertEquals("Ontem. \"O tempo passa depressa\"", withQuotes)

        val withEmojiAndReturn = searchHitRowDescription(
            day = "20 de out.",
            snippet = "Estrelas no céu 🌌",
            returnedCount = 1000,
        )
        assertEquals("20 de out.. Estrelas no céu 🌌. Já voltou 1000 vezes", withEmojiAndReturn)

        val emptyDayWithSingleReturn = searchHitRowDescription(
            day = "",
            snippet = "Memória sem data",
            returnedCount = 1,
        )
        assertEquals(". Memória sem data. Já voltou 1 vez", emptyDayWithSingleReturn)
    }

    @Test
    fun searchHitsCountSummaryExactBoundariesAtZeroOneTwoAndLarge() {
        assertEquals("Nenhum resultado", searchHitsCountSummary(0))
        assertEquals("1 resultado", searchHitsCountSummary(1))
        assertEquals("2 resultados", searchHitsCountSummary(2))
        assertEquals("3 resultados", searchHitsCountSummary(3))
        assertEquals("10000 resultados", searchHitsCountSummary(10_000))
    }

    @Test
    fun searchReturnedCountLabelSingularPluralAndDefensiveNegative() {
        assertEquals("Já voltou 0 vezes", searchReturnedCountLabel(0))
        assertEquals("Já voltou 1 vez", searchReturnedCountLabel(1))
        assertEquals("Já voltou 2 vezes", searchReturnedCountLabel(2))
        assertEquals("Já voltou 500 vezes", searchReturnedCountLabel(500))
        assertEquals("Já voltou -1 vezes", searchReturnedCountLabel(-1))
    }

    @Test
    fun searchSuggestionClickLabelWithComplexPhrasesAndDiacritics() {
        assertEquals("Buscar por lembranças da infância", searchSuggestionClickLabel("lembranças da infância"))
        assertEquals("Buscar por onde estive?", searchSuggestionClickLabel("onde estive?"))
        assertEquals("Buscar por outubro de 2026", searchSuggestionClickLabel("outubro de 2026"))
        assertEquals("Buscar por a", searchSuggestionClickLabel("a"))
    }

    @Test
    fun searchQueryDomainContractEnforcesNonBlankTermsAndCappedResults() {
        // Valid query creation
        val validQuery = com.projetofio.app.domain.SearchQuery(terms = "esperança", maxResults = 50)
        assertEquals("esperança", validQuery.terms)
        assertEquals(50, validQuery.maxResults)

        val maxAllowedQuery = com.projetofio.app.domain.SearchQuery(terms = "esperança", maxResults = 200)
        assertEquals(200, maxAllowedQuery.maxResults)

        // Blank terms rejected
        org.junit.Assert.assertThrows(IllegalArgumentException::class.java) {
            com.projetofio.app.domain.SearchQuery(terms = "")
        }
        org.junit.Assert.assertThrows(IllegalArgumentException::class.java) {
            com.projetofio.app.domain.SearchQuery(terms = "   \t\n  ")
        }

        // maxResults out of bounds rejected (below 1 or above 200)
        org.junit.Assert.assertThrows(IllegalArgumentException::class.java) {
            com.projetofio.app.domain.SearchQuery(terms = "teste", maxResults = 0)
        }
        org.junit.Assert.assertThrows(IllegalArgumentException::class.java) {
            com.projetofio.app.domain.SearchQuery(terms = "teste", maxResults = 201)
        }

        // Invalid time filter range (before < after) rejected
        val t1 = java.time.Instant.parse("2026-01-01T00:00:00Z")
        val t2 = java.time.Instant.parse("2026-06-01T00:00:00Z")
        org.junit.Assert.assertThrows(IllegalArgumentException::class.java) {
            com.projetofio.app.domain.SearchTimeFilter(after = t2, before = t1)
        }
    }

    @Test
    fun searchPhilosophicalAndGuidanceCopyAdheresToRetrieverInvariants() {
        // Invariant I-27: Retriever, never interpreter
        assertEquals("Procure uma palavra ou frase que você escreveu.", searchSubtitleText())
        assertEquals("Buscar nos seus pensamentos…", searchFieldPlaceholder())
        assertEquals("Sugestões de busca", searchSuggestionsHeader())
        val footer = searchPhilosophicalFooter()
        assertEquals(
            "O Fio encontra suas palavras como foram guardadas.\nEle não responde por você nem interpreta o que viveu.",
            footer,
        )
        assertTrue(footer.contains("como foram guardadas"))
        assertTrue(footer.contains("não responde por você"))
        assertTrue(footer.contains("nem interpreta"))
    }

    @Test
    fun searchHitRowAccessibilityClickLabelAndCompositeSemantics() {
        assertEquals("Abrir lembrança", searchHitRowClickLabel())

        // Composite description with empty day and multiple returns
        val descEmptyDay = searchHitRowDescription(
            day = "",
            snippet = "ideia súbita",
            returnedCount = 5,
        )
        assertEquals(". ideia súbita. Já voltou 5 vezes", descEmptyDay)

        // Single character snippet with diacritics and composite Unicode
        val descSingleChar = searchHitRowDescription(
            day = "Hoje",
            snippet = "é",
            returnedCount = 1,
        )
        assertEquals("Hoje. é. Já voltou 1 vez", descSingleChar)

        // Snippet with combining accent Unicode and punctuation
        val combiningSnippet = "caf\u0301e\u0301 sob as estrelas; reflex\u00e3o..."
        val descUnicode = searchHitRowDescription(
            day = "03 de out. de 2026",
            snippet = combiningSnippet,
            returnedCount = 0,
        )
        assertEquals("03 de out. de 2026. $combiningSnippet", descUnicode)
    }

    @Test
    fun searchHitsAndSealedCountsExtremeScaleAndBoundaryInvariants() {
        // Large-scale search hits pluralization
        assertEquals("100000 resultados", searchHitsCountSummary(100_000))
        assertEquals("${Int.MAX_VALUE} resultados", searchHitsCountSummary(Int.MAX_VALUE))

        // Negative sealed counts defense
        assertEquals("-1 notas seladas permaneceram ocultas.", searchSealedCountSummary(-1))
        assertEquals("-5 notas seladas permaneceram ocultas.", searchSealedCountSummary(-5))

        // Large sealed count (Invariant I-18: vector and lexical sealed count report)
        assertEquals("50000 notas seladas permaneceram ocultas.", searchSealedCountSummary(50_000))
        assertEquals("${Int.MAX_VALUE} notas seladas permaneceram ocultas.", searchSealedCountSummary(Int.MAX_VALUE))
    }

    @Test
    fun searchSuggestionClickLabelContractExhaustiveFormatting() {
        // Test all standard suggested tags from SearchScreen
        val defaultTags = listOf("sonhos", "gratidão", "planos", "medos", "memórias", "ideias")
        val expectedLabels = listOf(
            "Buscar por sonhos",
            "Buscar por gratidão",
            "Buscar por planos",
            "Buscar por medos",
            "Buscar por memórias",
            "Buscar por ideias",
        )
        defaultTags.forEachIndexed { index, tag ->
            assertEquals(expectedLabels[index], searchSuggestionClickLabel(tag))
        }

        // Empty tag
        assertEquals("Buscar por ", searchSuggestionClickLabel(""))

        // Multiline tag defensive behavior
        assertEquals("Buscar por linha1\nlinha2", searchSuggestionClickLabel("linha1\nlinha2"))
    }

    @Test
    fun searchResultDomainContractAndImmutableHitOrdering() {
        val now = Instant.parse("2026-10-03T10:00:00Z")
        val entry1 = Entry(
            id = "e1",
            content = "Primeira memória de teste",
            createdAt = now.minusSeconds(7200),
            updatedAt = now.minusSeconds(7200),
            originalCreatedAt = now.minusSeconds(7200),
            originalTimeZone = "America/Sao_Paulo",
        )
        val entry2 = Entry(
            id = "e2",
            content = "Segunda memória mais recente",
            createdAt = now.minusSeconds(3600),
            updatedAt = now.minusSeconds(3600),
            originalCreatedAt = now.minusSeconds(3600),
            originalTimeZone = "America/Sao_Paulo",
        )

        val hit1 = SearchHit(
            entry = entry1,
            matchedSnippet = "Primeira memória",
            matchedAtOriginalDate = entry1.originalCreatedAt,
            returnedCount = 0,
            lastReturnedAt = null,
        )
        val hit2 = SearchHit(
            entry = entry2,
            matchedSnippet = "Segunda memória",
            matchedAtOriginalDate = entry2.originalCreatedAt,
            returnedCount = 2,
            lastReturnedAt = now.minusSeconds(600),
        )

        val query = SearchQuery(terms = "memória", maxResults = 20)
        val result = SearchResult(
            query = query,
            hits = listOf(hit1, hit2),
            totalMatched = 2,
            sealedCount = 1,
            elapsedMillis = 42L,
        )

        // Strict ordering preservation
        assertEquals(2, result.hits.size)
        assertEquals("e1", result.hits[0].entry.id)
        assertEquals("e2", result.hits[1].entry.id)
        assertEquals(1, result.sealedCount)
        assertEquals(42L, result.elapsedMillis)
        assertEquals("memória", result.query.terms)

        // Hit copy immutability
        val updatedHit2 = hit2.copy(returnedCount = 3)
        assertEquals(3, updatedHit2.returnedCount)
        assertEquals(2, hit2.returnedCount)
    }

    @Test
    fun searchResultSummaryDescriptionCombinesHitsAndSealedNotesForTalkBack() {
        // No sealed notes: only hits count
        assertEquals("Nenhum resultado", searchResultSummaryDescription(hitCount = 0, sealedCount = 0))
        assertEquals("1 resultado", searchResultSummaryDescription(hitCount = 1, sealedCount = 0))
        assertEquals("3 resultados", searchResultSummaryDescription(hitCount = 3, sealedCount = 0))

        // Sealed notes present: combined TalkBack accessibility summary (Invariant I-18)
        assertEquals(
            "Nenhum resultado. 1 nota selada permaneceu oculta.",
            searchResultSummaryDescription(hitCount = 0, sealedCount = 1),
        )
        assertEquals(
            "1 resultado. 1 nota selada permaneceu oculta.",
            searchResultSummaryDescription(hitCount = 1, sealedCount = 1),
        )
        assertEquals(
            "2 resultados. 3 notas seladas permaneceram ocultas.",
            searchResultSummaryDescription(hitCount = 2, sealedCount = 3),
        )
        assertEquals(
            "50 resultados. 12 notas seladas permaneceram ocultas.",
            searchResultSummaryDescription(hitCount = 50, sealedCount = 12),
        )
    }

    @Test
    fun searchErrorMessagePreservesUserCalmAndDataSafetyContract() {
        val errorMsg = searchErrorMessage()
        assertEquals("A busca não pôde ser concluída com segurança. Nada foi apagado.", errorMsg)
        assertTrue("Error message must confirm no data was lost", errorMsg.contains("Nada foi apagado"))
        assertTrue("Error message must remain gentle and calm", errorMsg.contains("não pôde ser concluída"))
    }

    @Test
    fun searchSettingsAndClearButtonSemantics() {
        assertEquals("Ajustes", searchSettingsButtonText())
        assertEquals("Abrir Ajustes", searchSettingsButtonDescription())
        assertEquals("✕", searchFieldClearButtonSymbol())
        assertEquals("Limpar busca", searchFieldClearButtonDescription())
    }

    @Test
    fun searchSealedCountInvariantsUnderTemporalLockAndExtremeFilters() {
        // Invariant I-18: Sealed entries remain strictly excluded and counted
        val singularSealed = searchSealedCountSummary(1)
        assertEquals("1 nota selada permaneceu oculta.", singularSealed)
        assertTrue(singularSealed.contains("nota selada"))

        val pluralSealed = searchSealedCountSummary(7)
        assertEquals("7 notas seladas permaneceram ocultas.", pluralSealed)
        assertTrue(pluralSealed.contains("notas seladas"))

        // Large scale sealed count under temporal lock
        assertEquals("10000 notas seladas permaneceram ocultas.", searchSealedCountSummary(10_000))
        assertEquals(
            "10000 resultados. 10000 notas seladas permaneceram ocultas.",
            searchResultSummaryDescription(hitCount = 10_000, sealedCount = 10_000),
        )
    }

    @Test
    fun searchTimeFilterContractPreservesTemporalBoundariesAndInstantPrecision() {
        val t1 = Instant.parse("2026-03-01T00:00:00.000000001Z")
        val t2 = Instant.parse("2026-03-01T00:00:00.000000002Z")

        // Nanosecond precision boundary: t2 > t1
        val filterPrecision = SearchTimeFilter(after = t1, before = t2)
        assertEquals(t1, filterPrecision.after)
        assertEquals(t2, filterPrecision.before)

        // Same boundary instant is allowed (exact moment filter)
        val filterExactInstant = SearchTimeFilter(after = t1, before = t1)
        assertEquals(t1, filterExactInstant.after)
        assertEquals(t1, filterExactInstant.before)

        // Open intervals
        val openAfter = SearchTimeFilter(after = t1, before = null)
        assertEquals(t1, openAfter.after)
        org.junit.Assert.assertNull(openAfter.before)

        val openBefore = SearchTimeFilter(after = null, before = t2)
        org.junit.Assert.assertNull(openBefore.after)
        assertEquals(t2, openBefore.before)

        // Inverted interval must throw
        assertThrows(IllegalArgumentException::class.java) {
            SearchTimeFilter(after = t2, before = t1)
        }
    }

    @Test
    fun searchScreenTitleAndDefaultTagsContract() {
        // Invariant I-27: Exact title and canonical suggested tags
        assertEquals("Encontrar", searchScreenTitleText())
        assertEquals(searchScreenTitleDescription(), searchScreenTitleText())

        val defaultTags = searchDefaultSuggestedTags()
        assertEquals(6, defaultTags.size)
        assertEquals(listOf("sonhos", "gratidão", "planos", "medos", "memórias", "ideias"), defaultTags)

        defaultTags.forEach { tag ->
            assertTrue(tag.isNotBlank())
            val clickLabel = searchSuggestionClickLabel(tag)
            assertEquals("Buscar por $tag", clickLabel)
        }
    }

    @Test
    fun searchCosmicGlyphAndLoadingSemanticsContract() {
        // Sereno/Cosmic visual glyph and accessibility
        assertEquals("✦", searchCosmicHitGlyph())

        val loadingDesc = searchLoadingDescription()
        assertEquals("Buscando nos seus pensamentos…", loadingDesc)
        assertTrue(loadingDesc.contains("Buscando"))
        assertTrue(loadingDesc.contains("pensamentos"))
    }

    @Test
    fun searchTestTagsContract() {
        assertEquals("fio-search-screen", searchScreenTestTag())
        assertEquals("fio-search-title", searchTitleTestTag())
        assertEquals("fio-search-field", searchFieldTestTag())
        assertEquals("fio-search-clear-button", searchClearButtonTestTag())
        assertEquals("fio-search-loading", searchLoadingTestTag())
        assertEquals("fio-search-error", searchErrorTestTag())
        assertEquals("fio-search-results-count", searchResultsCountTestTag())
        assertEquals("fio-search-sealed-notice", searchSealedNoticeTestTag())
        assertEquals("fio-search-empty-notice", searchEmptyNoticeTestTag())
        assertEquals("fio-search-suggestion-gratidão", searchSuggestionTestTag("gratidão"))
        assertEquals("fio-search-hit-row-xyz-987", searchHitRowTestTag("xyz-987"))
    }

    @Test
    fun lexicalTokenizerSearchIsolationAndPrefixMatchingContract() {
        // Invariant I-03: Search matching is strictly lexical, whole-word except mid-typing last token
        val doc = "Uma reflexão tranquila sob as estrelas da noite"
        val normDoc = LexicalTokenizer.normalize(doc)

        // Matching full words in order
        assertTrue(LexicalTokenizer.containsQueryTokens(normDoc, listOf("reflexao", "tranquila")))
        // Mid-typing prefix match on last token only
        assertTrue(LexicalTokenizer.containsQueryTokens(normDoc, listOf("reflexao", "tranq")))
        assertTrue(LexicalTokenizer.containsQueryTokens(normDoc, listOf("sob", "as", "est")))

        // Prefix match on non-last token must fail (whole-word required for non-final tokens)
        org.junit.Assert.assertFalse(LexicalTokenizer.containsQueryTokens(normDoc, listOf("reflex", "tranquila")))

        // Out-of-order tokens must fail
        org.junit.Assert.assertFalse(LexicalTokenizer.containsQueryTokens(normDoc, listOf("estrelas", "reflexao")))

        // Snippet verbatim extraction preserves exact user punctuation and casing
        val snippet = LexicalTokenizer.snippetAround(doc, normDoc, listOf("estrelas"))
        assertTrue("Snippet must extract original casing and accents", snippet.contains("estrelas da noite"))
    }

    @Test
    fun searchHitOrderingAndSealedIsolationContract() {
        // Invariant I-17, I-18 & I-20: Sealed notes never leak content into hits or snippets
        val now = Instant.parse("2026-10-03T11:00:00Z")
        val entry = Entry(
            id = "test-sealed-1",
            content = "Palavras confidenciais seladas no tempo",
            createdAt = now,
            updatedAt = now,
            originalCreatedAt = now,
            originalTimeZone = "America/Sao_Paulo",
        )
        val hit = SearchHit(
            entry = entry,
            matchedSnippet = "Palavras confidenciais",
            matchedAtOriginalDate = entry.originalCreatedAt,
            returnedCount = 0,
            lastReturnedAt = null,
        )

        // Result with 1 hit and 2 sealed notes
        val result = SearchResult(
            query = SearchQuery(terms = "Palavras"),
            hits = listOf(hit),
            totalMatched = 1,
            sealedCount = 2,
            elapsedMillis = 15L,
        )

        assertEquals(1, result.hits.size)
        assertEquals(2, result.sealedCount)
        assertEquals(1, result.totalMatched)

        // Summary for TalkBack combines both without leaking sealed note text
        val summary = searchResultSummaryDescription(result.hits.size, result.sealedCount)
        assertEquals("1 resultado. 2 notas seladas permaneceram ocultas.", summary)
        org.junit.Assert.assertFalse(summary.contains("confidenciais"))
    }

    @Test
    fun searchSettingsAndDialogTestTagsContract() {
        assertEquals("fio-search-settings-button", searchSettingsButtonTestTag())
        assertEquals("fio-search-delete-dialog", searchDeleteDialogTestTag())
        assertEquals("fio-search-delete-confirm", searchDeleteConfirmTestTag())
        assertEquals("fio-search-delete-dismiss", searchDeleteDismissTestTag())
    }

    @Test
    fun searchFieldAndTrailingClearButtonContract() {
        assertEquals("fio-search-field", searchFieldTestTag())
        assertEquals("fio-search-clear-button", searchClearButtonTestTag())
        assertEquals("Buscar nos seus pensamentos…", searchFieldPlaceholder())
        assertEquals("✕", searchFieldClearButtonSymbol())
        assertEquals("Limpar busca", searchFieldClearButtonDescription())
        assertEquals("Ajustes", searchSettingsButtonText())
        assertEquals("Abrir Ajustes", searchSettingsButtonDescription())
    }

    @Test
    fun searchResultHitRowAccessibleMergingAndRoleContract() {
        assertEquals("Abrir lembrança", searchHitRowClickLabel())
        assertEquals("Buscar por devaneios", searchSuggestionClickLabel("devaneios"))

        val hitRowNoReturn = searchHitRowDescription("03 de out. de 2026", "Anotação rápida", 0)
        assertEquals("03 de out. de 2026. Anotação rápida", hitRowNoReturn)

        val hitRowSingleReturn = searchHitRowDescription("03 de out. de 2026", "Anotação rápida", 1)
        assertEquals("03 de out. de 2026. Anotação rápida. Já voltou 1 vez", hitRowSingleReturn)

        val hitRowMultipleReturns = searchHitRowDescription("03 de out. de 2026", "Anotação rápida", 4)
        assertEquals("03 de out. de 2026. Anotação rápida. Já voltou 4 vezes", hitRowMultipleReturns)
    }

    @Test
    fun searchExecutionSettingsAndSealedBehaviorContract() {
        val defaultSettings = SearchExecutionSettings()
        assertEquals(SealedSearchBehavior.COUNT_ONLY, defaultSettings.sealedBehavior)

        val sealedBehaviors = SealedSearchBehavior.values().toList()
        assertEquals(listOf(SealedSearchBehavior.HIDDEN, SealedSearchBehavior.COUNT_ONLY), sealedBehaviors)

        val scopes = SearchScope.values().toList()
        assertEquals(listOf(SearchScope.ALL, SearchScope.EXCLUDE_SEALED, SearchScope.SEALED_ONLY), scopes)

        val returnedFilters = ReturnedFilter.values().toList()
        assertEquals(listOf(ReturnedFilter.ANY, ReturnedFilter.EVER_RETURNED, ReturnedFilter.NEVER_RETURNED), returnedFilters)
    }

    @Test
    fun searchHitCompositeDateAndSnippetExtractionContract() {
        val instant = Instant.parse("2026-10-03T14:30:00Z")
        val entry = Entry(
            id = "hit-e1",
            content = "Lembrança de uma tarde calma de primavera",
            createdAt = instant,
            updatedAt = instant,
            originalCreatedAt = instant,
            originalTimeZone = "America/Sao_Paulo",
        )
        val hit = SearchHit(
            entry = entry,
            matchedSnippet = "tarde calma",
            matchedAtOriginalDate = entry.originalCreatedAt,
            returnedCount = 2,
            lastReturnedAt = instant.plusSeconds(3600),
        )

        assertEquals("hit-e1", hit.entry.id)
        assertEquals("tarde calma", hit.matchedSnippet)
        assertEquals(instant, hit.matchedAtOriginalDate)
        assertEquals(2, hit.returnedCount)
        assertEquals(instant.plusSeconds(3600), hit.lastReturnedAt)

        // Exact content preservation without summary or emotional interpretation (Invariant I-01 / I-27)
        assertTrue(entry.content.contains(hit.matchedSnippet))
        assertEquals(entry.originalCreatedAt, hit.matchedAtOriginalDate)
    }
}


