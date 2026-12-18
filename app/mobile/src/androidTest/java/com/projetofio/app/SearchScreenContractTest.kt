package com.projetofio.app

import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.projetofio.app.domain.Entry
import com.projetofio.app.domain.SearchHit
import com.projetofio.app.domain.SearchQuery
import com.projetofio.app.domain.SearchResult
import com.projetofio.app.ui.ArchiveSearchField
import com.projetofio.app.ui.ArchiveSearchHitRow
import com.projetofio.app.ui.FioUiState
import com.projetofio.app.ui.SearchScreenContent
import com.projetofio.app.ui.SuggestionChip
import com.projetofio.app.ui.displayDay
import com.projetofio.app.ui.searchEmptyStateText
import com.projetofio.app.ui.searchFieldClearButtonDescription
import com.projetofio.app.ui.searchHitRowDescription
import com.projetofio.app.ui.searchHitsCountSummary
import com.projetofio.app.ui.searchResultSummaryDescription
import com.projetofio.app.ui.searchReturnedCountLabel
import com.projetofio.app.ui.searchScreenTitleDescription
import com.projetofio.app.ui.searchSealedCountSummary
import com.projetofio.app.ui.searchSettingsButtonDescription
import com.projetofio.app.ui.searchSuggestionClickLabel
import com.projetofio.app.ui.theme.FioTheme
import com.projetofio.app.ui.theme.FioVisualTheme
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SearchScreenContractTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun archiveSearchFieldTypingAndClearButtonContract() {
        var currentTerms = "pensamento"
        composeRule.setContent {
            FioTheme {
                ArchiveSearchField(
                    terms = currentTerms,
                    onChanged = { currentTerms = it },
                )
            }
        }

        // Search field is displayed with minimum height 48dp
        composeRule.onNodeWithTag("fio-search-field")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)

        // Clear button is displayed with >= 48dp touch target
        composeRule.onNodeWithTag("fio-search-clear-button")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .assertWidthIsAtLeast(48.dp)
            .assertIsEnabled()
            .performClick()

        assertEquals("", currentTerms)
    }

    @Test
    fun archiveSearchHitRowPreservesExactWordsAndRespectsTouchTarget() {
        val entry = Entry(
            id = "hit-entry-1",
            createdAt = Instant.parse("2026-06-10T10:00:00Z"),
            originalCreatedAt = Instant.parse("2026-06-10T10:00:00Z"),
            originalTimeZone = "UTC",
            updatedAt = Instant.parse("2026-06-10T10:00:00Z"),
            content = "Palavras exatas nunca reescritas nem interpretadas.",
        )
        val hit = SearchHit(
            entry = entry,
            matchedSnippet = "Palavras exatas nunca reescritas nem interpretadas.",
            matchedAtOriginalDate = entry.createdAt,
            returnedCount = 2,
            lastReturnedAt = Instant.parse("2026-08-01T12:00:00Z"),
        )
        var opened = false

        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.SERENO) {
                ArchiveSearchHitRow(
                    hit = hit,
                    onOpen = { opened = true },
                )
            }
        }

        composeRule.onNodeWithTag("fio-search-hit-row-hit-entry-1")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        assertTrue("Opening hit row must invoke onOpen callback", opened)
        composeRule.onNodeWithText("Palavras exatas nunca reescritas nem interpretadas.").assertIsDisplayed()
        composeRule.onNodeWithText("Já voltou 2 vezes").assertIsDisplayed()
    }

    @Test
    fun archiveSearchHitRowCosmicThemeRendersOrnamentAndSnippet() {
        val entry = Entry(
            id = "hit-cosmic-1",
            createdAt = Instant.parse("2026-07-20T18:00:00Z"),
            originalCreatedAt = Instant.parse("2026-07-20T18:00:00Z"),
            originalTimeZone = "UTC",
            updatedAt = Instant.parse("2026-07-20T18:00:00Z"),
            content = "Lembrança sob o céu noturno.",
        )
        val hit = SearchHit(
            entry = entry,
            matchedSnippet = "Lembrança sob o céu noturno.",
            matchedAtOriginalDate = entry.createdAt,
            returnedCount = 0,
            lastReturnedAt = null,
        )

        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.CEU_NOTURNO) {
                ArchiveSearchHitRow(
                    hit = hit,
                    onOpen = {},
                )
            }
        }

        composeRule.onNodeWithTag("fio-search-hit-row-hit-cosmic-1")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithText("Lembrança sob o céu noturno.").assertIsDisplayed()
        composeRule.onNodeWithText("✦").assertIsDisplayed()
    }

    @Test
    fun suggestionChipRespectsContractInCosmicTheme() {
        var clickedTag = ""

        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.CEU_NOTURNO) {
                SuggestionChip(
                    tag = "gratidão",
                    onClick = { clickedTag = "gratidão" },
                )
            }
        }

        composeRule.onNodeWithTag("fio-search-suggestion-gratidão")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .assertIsEnabled()
            .performClick()

        assertEquals("gratidão", clickedTag)
    }

    @Test
    fun searchScreenContentLoadingStateRespectsContract() {
        val state = FioUiState(
            searchTerms = "buscando algo",
            searchLoading = true,
        )

        composeRule.setContent {
            FioTheme {
                SearchScreenContent(
                    state = state,
                    onSearchChanged = {},
                    onOpenSettings = {},
                    onOpenHit = {},
                )
            }
        }

        composeRule.onNodeWithTag("fio-search-screen").assertIsDisplayed()
        composeRule.onNodeWithTag("fio-search-loading").assertIsDisplayed()
        composeRule.onNodeWithTag("fio-search-error").assertDoesNotExist()
    }

    @Test
    fun searchScreenContentErrorStateRespectsContract() {
        val errorMessage = "A busca não pôde ser concluída com segurança. Nada foi apagado."
        val state = FioUiState(
            searchTerms = "falha",
            searchLoading = false,
            searchError = errorMessage,
        )

        composeRule.setContent {
            FioTheme {
                SearchScreenContent(
                    state = state,
                    onSearchChanged = {},
                    onOpenSettings = {},
                    onOpenHit = {},
                )
            }
        }

        composeRule.onNodeWithTag("fio-search-error")
            .assertIsDisplayed()
        composeRule.onNodeWithText(errorMessage).assertIsDisplayed()
    }

    @Test
    fun searchScreenContentEmptyAndSealedResultsRespectsContract() {
        val query = SearchQuery(terms = "inexistente")
        val result = SearchResult(
            query = query,
            hits = emptyList(),
            totalMatched = 0,
            sealedCount = 2,
            elapsedMillis = 4,
        )
        val state = FioUiState(
            searchTerms = "inexistente",
            searchLoading = false,
            searchResult = result,
        )

        composeRule.setContent {
            FioTheme {
                SearchScreenContent(
                    state = state,
                    onSearchChanged = {},
                    onOpenSettings = {},
                    onOpenHit = {},
                )
            }
        }

        composeRule.onNodeWithTag("fio-search-results-count")
            .assertIsDisplayed()
        composeRule.onNodeWithText("Nenhum resultado").assertIsDisplayed()

        composeRule.onNodeWithTag("fio-search-sealed-notice")
            .assertIsDisplayed()
        composeRule.onNodeWithText("2 notas seladas permaneceram ocultas.").assertIsDisplayed()

        composeRule.onNodeWithTag("fio-search-empty-notice")
            .assertIsDisplayed()
        composeRule.onNodeWithText("Nada no Arquivo contém essas palavras.").assertIsDisplayed()
    }

    @Test
    fun searchScreenContentHitsListRespectsContract() {
        val entry1 = Entry(
            id = "hit-1",
            createdAt = Instant.parse("2026-05-01T10:00:00Z"),
            originalCreatedAt = Instant.parse("2026-05-01T10:00:00Z"),
            originalTimeZone = "UTC",
            updatedAt = Instant.parse("2026-05-01T10:00:00Z"),
            content = "Primeira frase sobre a manhã.",
        )
        val entry2 = Entry(
            id = "hit-2",
            createdAt = Instant.parse("2026-05-02T11:00:00Z"),
            originalCreatedAt = Instant.parse("2026-05-02T11:00:00Z"),
            originalTimeZone = "UTC",
            updatedAt = Instant.parse("2026-05-02T11:00:00Z"),
            content = "Segunda frase sobre a noite.",
        )
        val query = SearchQuery(terms = "frase")
        val result = SearchResult(
            query = query,
            hits = listOf(
                SearchHit(
                    entry = entry1,
                    matchedSnippet = "Primeira frase sobre a manhã.",
                    matchedAtOriginalDate = entry1.createdAt,
                    returnedCount = 0,
                    lastReturnedAt = null,
                ),
                SearchHit(
                    entry = entry2,
                    matchedSnippet = "Segunda frase sobre a noite.",
                    matchedAtOriginalDate = entry2.createdAt,
                    returnedCount = 1,
                    lastReturnedAt = Instant.parse("2026-06-01T10:00:00Z"),
                ),
            ),
            totalMatched = 2,
            sealedCount = 0,
            elapsedMillis = 6,
        )
        val state = FioUiState(
            searchTerms = "frase",
            searchLoading = false,
            searchResult = result,
        )

        var openedEntryId = ""
        var settingsOpened = false

        composeRule.setContent {
            FioTheme {
                SearchScreenContent(
                    state = state,
                    onSearchChanged = {},
                    onOpenSettings = { settingsOpened = true },
                    onOpenHit = { openedEntryId = it.id },
                )
            }
        }

        composeRule.onNodeWithTag("fio-search-title").assertIsDisplayed()
        composeRule.onNodeWithTag("fio-search-settings-button")
            .assertHeightIsAtLeast(48.dp)
            .assertWidthIsAtLeast(48.dp)
            .performClick()
        assertTrue("Settings button must call onOpenSettings", settingsOpened)

        composeRule.onNodeWithTag("fio-search-results-count")
            .assertIsDisplayed()
        composeRule.onNodeWithText("2 resultados").assertIsDisplayed()

        composeRule.onNodeWithTag("fio-search-hit-row-hit-1")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithText("Primeira frase sobre a manhã.").assertIsDisplayed()

        composeRule.onNodeWithTag("fio-search-hit-row-hit-2")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        assertEquals("hit-2", openedEntryId)
    }

    @Test
    fun searchScreenContentBlankTermsCosmicThemeShowsSuggestionsAndSelectsChip() {
        var searchedTerm = ""
        val state = FioUiState(
            searchTerms = "",
            searchLoading = false,
        )

        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.CEU_NOTURNO) {
                SearchScreenContent(
                    state = state,
                    onSearchChanged = { searchedTerm = it },
                    onOpenSettings = {},
                    onOpenHit = {},
                )
            }
        }

        composeRule.onNodeWithText("Sugestões de busca").assertIsDisplayed()
        composeRule.onNodeWithTag("fio-search-suggestion-sonhos")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        assertEquals("sonhos", searchedTerm)
    }

    @Test
    fun searchScreenContentBlankTermsSerenoThemeRendersPrinciplesNotice() {
        val state = FioUiState(
            searchTerms = "",
            searchLoading = false,
        )

        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.SERENO) {
                SearchScreenContent(
                    state = state,
                    onSearchChanged = {},
                    onOpenSettings = {},
                    onOpenHit = {},
                )
            }
        }

        composeRule.onNodeWithText("Encontrar").assertIsDisplayed()
        composeRule.onNodeWithText("Procure uma palavra ou frase que você escreveu.").assertIsDisplayed()
        composeRule.onNodeWithText("O Fio encontra suas palavras como foram guardadas.\nEle não responde por você nem interpreta o que viveu.").assertIsDisplayed()
        composeRule.onNodeWithText("Sugestões de busca").assertDoesNotExist()
    }

    @Test
    fun searchScreenContentCosmicThemeSettingsAndHitRowTalkBackSemantics() {
        val entry = Entry(
            id = "cosmic-hit-1",
            createdAt = Instant.parse("2026-05-15T10:00:00Z"),
            originalCreatedAt = Instant.parse("2026-05-15T10:00:00Z"),
            originalTimeZone = "UTC",
            updatedAt = Instant.parse("2026-05-15T10:00:00Z"),
            content = "Memória encontrada sob o céu noturno.",
        )
        val hit = SearchHit(
            entry = entry,
            matchedSnippet = "Memória encontrada sob o céu noturno.",
            matchedAtOriginalDate = entry.createdAt,
            returnedCount = 1,
            lastReturnedAt = Instant.parse("2026-07-01T10:00:00Z"),
        )
        val query = SearchQuery(terms = "céu")
        val result = SearchResult(
            query = query,
            hits = listOf(hit),
            totalMatched = 1,
            sealedCount = 0,
            elapsedMillis = 5,
        )
        val state = FioUiState(
            searchTerms = "céu",
            searchLoading = false,
            searchResult = result,
        )

        var settingsClicked = false
        var openedHitId = ""

        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.CEU_NOTURNO) {
                SearchScreenContent(
                    state = state,
                    onSearchChanged = {},
                    onOpenSettings = { settingsClicked = true },
                    onOpenHit = { openedHitId = it.id },
                )
            }
        }

        // Settings button has TalkBack description and >= 48dp touch target
        composeRule.onNodeWithContentDescription(searchSettingsButtonDescription())
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .assertWidthIsAtLeast(48.dp)
            .performClick()
        assertTrue(settingsClicked)

        // Results count summary
        composeRule.onNodeWithContentDescription(searchHitsCountSummary(1))
            .assertIsDisplayed()

        // Hit row has TalkBack description including formatted day, snippet and returned count
        val day = displayDay(entry)
        val expectedHitDescription = searchHitRowDescription(day, hit.matchedSnippet, hit.returnedCount)
        composeRule.onNodeWithContentDescription(expectedHitDescription)
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        assertEquals("cosmic-hit-1", openedHitId)
    }

    @Test
    fun searchScreenContentSealedAndEmptyNoticesUnderCosmicTheme() {
        val query = SearchQuery(terms = "inexistente")
        val result = SearchResult(
            query = query,
            hits = emptyList(),
            totalMatched = 0,
            sealedCount = 3,
            elapsedMillis = 4,
        )
        val state = FioUiState(
            searchTerms = "inexistente",
            searchLoading = false,
            searchResult = result,
        )

        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.CEU_NOTURNO) {
                SearchScreenContent(
                    state = state,
                    onSearchChanged = {},
                    onOpenSettings = {},
                    onOpenHit = {},
                )
            }
        }

        // Results count summary (TalkBack merges hit count + sealed count per SearchScreen.kt)
        composeRule.onNodeWithContentDescription(searchResultSummaryDescription(0, 3))
            .assertIsDisplayed()

        // Sealed notice text
        composeRule.onNodeWithText(searchSealedCountSummary(3))
            .assertIsDisplayed()

        // Empty state text
        composeRule.onNodeWithText(searchEmptyStateText())
            .assertIsDisplayed()
    }

    @Test
    fun searchScreenContentMultipleHitsSerenoThemeTalkBackAndSelection() {
        val entry1 = Entry(
            id = "sereno-hit-1",
            createdAt = Instant.parse("2026-04-10T08:00:00Z"),
            originalCreatedAt = Instant.parse("2026-04-10T08:00:00Z"),
            originalTimeZone = "UTC",
            updatedAt = Instant.parse("2026-04-10T08:00:00Z"),
            content = "Lembrança calma da primavera sem retornos.",
        )
        val hit1 = SearchHit(
            entry = entry1,
            matchedSnippet = "Lembrança calma da primavera sem retornos.",
            matchedAtOriginalDate = entry1.createdAt,
            returnedCount = 0,
            lastReturnedAt = null,
        )

        val entry2 = Entry(
            id = "sereno-hit-2",
            createdAt = Instant.parse("2026-05-12T14:30:00Z"),
            originalCreatedAt = Instant.parse("2026-05-12T14:30:00Z"),
            originalTimeZone = "UTC",
            updatedAt = Instant.parse("2026-05-12T14:30:00Z"),
            content = "Lembrança devolvida uma única vez pelo tempo.",
        )
        val hit2 = SearchHit(
            entry = entry2,
            matchedSnippet = "Lembrança devolvida uma única vez pelo tempo.",
            matchedAtOriginalDate = entry2.createdAt,
            returnedCount = 1,
            lastReturnedAt = Instant.parse("2026-07-01T10:00:00Z"),
        )

        val entry3 = Entry(
            id = "sereno-hit-3",
            createdAt = Instant.parse("2026-06-20T18:00:00Z"),
            originalCreatedAt = Instant.parse("2026-06-20T18:00:00Z"),
            originalTimeZone = "UTC",
            updatedAt = Instant.parse("2026-06-20T18:00:00Z"),
            content = "Lembrança devolvida múltiplas vezes com calma.",
        )
        val hit3 = SearchHit(
            entry = entry3,
            matchedSnippet = "Lembrança devolvida múltiplas vezes com calma.",
            matchedAtOriginalDate = entry3.createdAt,
            returnedCount = 3,
            lastReturnedAt = Instant.parse("2026-08-15T10:00:00Z"),
        )

        val query = SearchQuery(terms = "lembrança")
        val result = SearchResult(
            query = query,
            hits = listOf(hit1, hit2, hit3),
            totalMatched = 3,
            sealedCount = 0,
            elapsedMillis = 6,
        )
        val state = FioUiState(
            searchTerms = "lembrança",
            searchLoading = false,
            searchResult = result,
        )

        var openedEntryId = ""

        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.SERENO) {
                SearchScreenContent(
                    state = state,
                    onSearchChanged = {},
                    onOpenSettings = {},
                    onOpenHit = { openedEntryId = it.id },
                )
            }
        }

        // Results count summary
        composeRule.onNodeWithContentDescription(searchHitsCountSummary(3))
            .assertIsDisplayed()

        // Hit 1: 0 returns
        val desc1 = searchHitRowDescription(displayDay(entry1), hit1.matchedSnippet, 0)
        composeRule.onNodeWithContentDescription(desc1)
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)

        // Hit 2: 1 return
        val desc2 = searchHitRowDescription(displayDay(entry2), hit2.matchedSnippet, 1)
        composeRule.onNodeWithContentDescription(desc2)
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithText(searchReturnedCountLabel(1)).assertIsDisplayed()

        // Hit 3: 3 returns
        val desc3 = searchHitRowDescription(displayDay(entry3), hit3.matchedSnippet, 3)
        composeRule.onNodeWithContentDescription(desc3)
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        composeRule.onNodeWithText(searchReturnedCountLabel(3)).assertIsDisplayed()

        assertEquals("sereno-hit-3", openedEntryId)
    }

    @Test
    fun searchScreenContentClearButtonTalkBackAndActionUnderSerenoTheme() {
        var searchedTerms = "amanhecer"
        val state = FioUiState(
            searchTerms = "amanhecer",
            searchLoading = false,
        )

        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.SERENO) {
                SearchScreenContent(
                    state = state,
                    onSearchChanged = { searchedTerms = it },
                    onOpenSettings = {},
                    onOpenHit = {},
                )
            }
        }

        // Search field is displayed
        composeRule.onNodeWithTag("fio-search-field")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)

        // Clear button has >= 48dp touch target and TalkBack description
        composeRule.onNodeWithContentDescription(searchFieldClearButtonDescription())
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .assertWidthIsAtLeast(48.dp)
            .performClick()

        assertEquals("", searchedTerms)
    }

    @Test
    fun searchScreenContentAllSuggestionChipsUnderCosmicTheme() {
        val expectedSuggestions = listOf("sonhos", "gratidão", "planos", "medos", "memórias", "ideias")
        var selectedTag = ""
        val state = FioUiState(
            searchTerms = "",
            searchLoading = false,
        )

        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.CEU_NOTURNO) {
                SearchScreenContent(
                    state = state,
                    onSearchChanged = { selectedTag = it },
                    onOpenSettings = {},
                    onOpenHit = {},
                )
            }
        }

        // All 6 chips are displayed with >= 48dp touch target
        for (tag in expectedSuggestions) {
            composeRule.onNodeWithTag("fio-search-suggestion-$tag")
                .assertIsDisplayed()
                .assertHeightIsAtLeast(48.dp)
        }

        // Clicking a chip invokes onSearchChanged with the tag
        composeRule.onNodeWithTag("fio-search-suggestion-gratidão")
            .performClick()

        assertEquals("gratidão", selectedTag)
    }

    @Test
    fun searchScreenContentSingleSealedNoteDisplaysSingularNotice() {
        val query = SearchQuery(terms = "confidencial")
        val result = SearchResult(
            query = query,
            hits = emptyList(),
            totalMatched = 0,
            sealedCount = 1,
            elapsedMillis = 3,
        )
        val state = FioUiState(
            searchTerms = "confidencial",
            searchLoading = false,
            searchResult = result,
        )

        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.SERENO) {
                SearchScreenContent(
                    state = state,
                    onSearchChanged = {},
                    onOpenSettings = {},
                    onOpenHit = {},
                )
            }
        }

        // Must display singular notice "1 nota selada permaneceu oculta." (Invariant I-18)
        composeRule.onNodeWithTag("fio-search-sealed-notice").assertIsDisplayed()
        composeRule.onNodeWithText("1 nota selada permaneceu oculta.").assertIsDisplayed()
    }

    @Test
    fun searchScreenContentSingleHitDisplaysSingularCountSummary() {
        val entry = Entry(
            id = "single-hit-1",
            createdAt = Instant.parse("2026-05-10T10:00:00Z"),
            originalCreatedAt = Instant.parse("2026-05-10T10:00:00Z"),
            originalTimeZone = "UTC",
            updatedAt = Instant.parse("2026-05-10T10:00:00Z"),
            content = "Única memória encontrada.",
        )
        val query = SearchQuery(terms = "única")
        val result = SearchResult(
            query = query,
            hits = listOf(
                SearchHit(
                    entry = entry,
                    matchedSnippet = "Única memória encontrada.",
                    matchedAtOriginalDate = entry.createdAt,
                    returnedCount = 0,
                    lastReturnedAt = null,
                ),
            ),
            totalMatched = 1,
            sealedCount = 0,
            elapsedMillis = 4,
        )
        val state = FioUiState(
            searchTerms = "única",
            searchLoading = false,
            searchResult = result,
        )

        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.SERENO) {
                SearchScreenContent(
                    state = state,
                    onSearchChanged = {},
                    onOpenSettings = {},
                    onOpenHit = {},
                )
            }
        }

        // Must display singular count summary "1 resultado"
        composeRule.onNodeWithTag("fio-search-results-count").assertIsDisplayed()
        composeRule.onNodeWithText("1 resultado").assertIsDisplayed()
    }

    @Test
    fun searchScreenContentTypingInSearchFieldInvokesOnSearchChanged() {
        var currentTerms = ""

        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.SERENO) {
                SearchScreenContent(
                    state = FioUiState(searchTerms = currentTerms),
                    onSearchChanged = { currentTerms = it },
                    onOpenSettings = {},
                    onOpenHit = {},
                )
            }
        }

        composeRule.onNodeWithTag("fio-search-field")
            .assertIsDisplayed()
            .performTextInput("nostalgia")

        assertEquals("nostalgia", currentTerms)
    }

    @Test
    fun searchScreenTitleDisplaysHeadingAndTalkBackSemantics() {
        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.SERENO) {
                SearchScreenContent(
                    state = FioUiState(),
                    onSearchChanged = {},
                    onOpenSettings = {},
                    onOpenHit = {},
                )
            }
        }

        // Title has heading and semantic description "Encontrar"
        composeRule.onNodeWithTag("fio-search-title").assertIsDisplayed()
        composeRule.onNodeWithContentDescription(searchScreenTitleDescription()).assertIsDisplayed()
    }

    @Test
    fun suggestionChipExposesA11yClickLabelInCosmicTheme() {
        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.CEU_NOTURNO) {
                SuggestionChip(
                    tag = "sonhos",
                    onClick = {},
                )
            }
        }

        val expectedDescription = searchSuggestionClickLabel("sonhos")
        composeRule.onNode(
            androidx.compose.ui.test.SemanticsMatcher("onClick label == $expectedDescription") { node ->
                node.config.contains(androidx.compose.ui.semantics.SemanticsActions.OnClick) &&
                    node.config[androidx.compose.ui.semantics.SemanticsActions.OnClick].label == expectedDescription
            },
        )
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .assertIsEnabled()
    }
}

