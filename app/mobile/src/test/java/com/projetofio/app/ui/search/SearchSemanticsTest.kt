package com.projetofio.app.ui.search

import com.projetofio.app.ui.searchEmptyStateText
import com.projetofio.app.ui.searchFieldClearButtonDescription
import com.projetofio.app.ui.searchHitRowDescription
import com.projetofio.app.ui.searchHitsCountSummary
import com.projetofio.app.ui.searchReturnedCountLabel
import com.projetofio.app.ui.searchScreenTitleDescription
import com.projetofio.app.ui.searchSealedCountSummary
import com.projetofio.app.ui.searchSettingsButtonDescription
import com.projetofio.app.ui.searchSuggestionClickLabel
import org.junit.Assert.assertEquals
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
}

