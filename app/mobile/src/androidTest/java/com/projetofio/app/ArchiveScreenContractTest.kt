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
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.projetofio.app.domain.Entry
import com.projetofio.app.domain.SearchHit
import com.projetofio.app.domain.SearchQuery
import com.projetofio.app.domain.SearchResult
import com.projetofio.app.ui.ArchiveFilter
import com.projetofio.app.ui.ArchiveRow
import com.projetofio.app.ui.ArchiveScreenContent
import com.projetofio.app.ui.ArchiveViewMode
import com.projetofio.app.ui.FioUiState
import com.projetofio.app.ui.archiveFilterChipDescription
import com.projetofio.app.ui.theme.FioTheme
import com.projetofio.app.ui.theme.FioVisualTheme
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ArchiveScreenContractTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val sampleEntry = Entry(
        id = "archive-entry-1",
        createdAt = Instant.parse("2026-05-15T10:00:00Z"),
        originalCreatedAt = Instant.parse("2026-05-15T10:00:00Z"),
        originalTimeZone = "UTC",
        updatedAt = Instant.parse("2026-05-15T10:00:00Z"),
        content = "Memória intocada do Arquivo sereno.",
    )

    @Test
    fun archiveScreenContentListModeHeaderAndToggleRespectsContract() {
        var requestedMode: ArchiveViewMode? = null

        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.SERENO) {
                ArchiveScreenContent(
                    state = FioUiState(entries = listOf(sampleEntry), loading = false),
                    selectedFilter = ArchiveFilter.ALL,
                    onFilterChanged = {},
                    viewMode = ArchiveViewMode.LIST,
                    onViewModeChanged = { requestedMode = it },
                    onSearchChanged = {},
                    onOpenEntry = {},
                )
            }
        }

        // Title and toggle are displayed
        composeRule.onNodeWithText("Arquivo").assertIsDisplayed()

        composeRule.onNodeWithTag("fio-archive-toggle-list")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)

        // Switching to UNIVERSE mode invokes callback
        composeRule.onNodeWithTag("fio-archive-toggle-universe")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        assertEquals(ArchiveViewMode.UNIVERSE, requestedMode)
    }

    @Test
    fun archiveScreenContentUniverseModeToggleBackToListContract() {
        var requestedMode: ArchiveViewMode? = null

        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.CEU_NOTURNO) {
                ArchiveScreenContent(
                    state = FioUiState(entries = listOf(sampleEntry), loading = false),
                    selectedFilter = ArchiveFilter.ALL,
                    onFilterChanged = {},
                    viewMode = ArchiveViewMode.UNIVERSE,
                    onViewModeChanged = { requestedMode = it },
                    onSearchChanged = {},
                    onOpenEntry = {},
                )
            }
        }

        composeRule.onNodeWithTag("fio-archive-toggle-universe")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)

        // Switching to LIST mode invokes callback
        composeRule.onNodeWithTag("fio-archive-toggle-list")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        assertEquals(ArchiveViewMode.LIST, requestedMode)
    }

    @Test
    fun archiveScreenContentFilterChipsRespectContract() {
        var chosenFilter: ArchiveFilter? = null

        composeRule.setContent {
            FioTheme {
                ArchiveScreenContent(
                    state = FioUiState(entries = listOf(sampleEntry), loading = false),
                    selectedFilter = ArchiveFilter.ALL,
                    onFilterChanged = { chosenFilter = it },
                    viewMode = ArchiveViewMode.LIST,
                    onViewModeChanged = {},
                    onSearchChanged = {},
                    onOpenEntry = {},
                )
            }
        }

        composeRule.onNodeWithTag("fio-archive-filter-all")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)

        composeRule.onNodeWithTag("fio-archive-filter-pinned")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)

        composeRule.onNodeWithTag("fio-archive-filter-favorites")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        assertEquals(ArchiveFilter.FAVORITES, chosenFilter)

        composeRule.onNodeWithTag("fio-archive-filter-returned")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun archiveScreenContentSearchFieldAndClearButtonContract() {
        var currentSearch = "lembrança"

        composeRule.setContent {
            FioTheme {
                ArchiveScreenContent(
                    state = FioUiState(
                        entries = listOf(sampleEntry),
                        searchTerms = currentSearch,
                        loading = false,
                    ),
                    selectedFilter = ArchiveFilter.ALL,
                    onFilterChanged = {},
                    viewMode = ArchiveViewMode.LIST,
                    onViewModeChanged = {},
                    onSearchChanged = { currentSearch = it },
                    onOpenEntry = {},
                )
            }
        }

        composeRule.onNodeWithTag("fio-archive-search-field")
            .assertIsDisplayed()

        // Clear button displayed with >= 48dp touch targets and functional callback
        composeRule.onNodeWithTag("fio-archive-search-clear")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .assertWidthIsAtLeast(48.dp)
            .performClick()

        assertEquals("", currentSearch)
    }

    @Test
    fun archiveScreenContentEmptyStateRespectsContract() {
        composeRule.setContent {
            FioTheme {
                ArchiveScreenContent(
                    state = FioUiState(entries = emptyList(), loading = false),
                    selectedFilter = ArchiveFilter.ALL,
                    onFilterChanged = {},
                    viewMode = ArchiveViewMode.LIST,
                    onViewModeChanged = {},
                    onSearchChanged = {},
                    onOpenEntry = {},
                )
            }
        }

        composeRule.onNodeWithText("Nenhuma lembrança nesta seção.").assertIsDisplayed()
    }

    @Test
    fun archiveRowSerenoThemeRespectsTouchTargetAndSnippet() {
        var opened = false

        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.SERENO) {
                ArchiveRow(
                    entry = sampleEntry,
                    onOpen = { opened = true },
                )
            }
        }

        composeRule.onNodeWithTag("fio-archive-entry-archive-entry-1")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        assertTrue("Opening entry must trigger callback", opened)
        composeRule.onNodeWithText("Memória intocada do Arquivo sereno.").assertIsDisplayed()
    }

    @Test
    fun archiveRowCosmicThemeRespectsTouchTargetAndDecorations() {
        val entry = sampleEntry.copy(
            id = "archive-entry-cosmic",
            isPinned = true,
            isFavorite = true,
        )
        val hit = SearchHit(
            entry = entry,
            matchedSnippet = "Memória cósmica sob as estrelas.",
            matchedAtOriginalDate = entry.createdAt,
            returnedCount = 3,
            lastReturnedAt = Instant.parse("2026-08-01T10:00:00Z"),
        )
        var opened = false

        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.CEU_NOTURNO) {
                ArchiveRow(
                    entry = entry,
                    searchHit = hit,
                    onOpen = { opened = true },
                )
            }
        }

        composeRule.onNodeWithTag("fio-archive-entry-archive-entry-cosmic")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        assertTrue(opened)
        composeRule.onNodeWithText("📌").assertIsDisplayed()
        composeRule.onNodeWithText("★").assertIsDisplayed()
        composeRule.onNodeWithText("✦").assertIsDisplayed()
        composeRule.onNodeWithText("Já voltou 3 vez(es)").assertIsDisplayed()
        composeRule.onNodeWithText("Memória cósmica sob as estrelas.").assertIsDisplayed()
    }

    @Test
    fun archiveRowLockedEntryRendersNoticeWithoutExposingContent() {
        val secretContent = "Segredo que não deve aparecer antes do tempo."
        val lockedEntry = sampleEntry.copy(
            id = "archive-entry-locked",
            content = secretContent,
            lockedUntil = Instant.now().plusSeconds(86400 * 30),
        )

        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.SERENO) {
                ArchiveRow(
                    entry = lockedEntry,
                    onOpen = {},
                )
            }
        }

        composeRule.onNodeWithTag("fio-archive-entry-archive-entry-locked")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)

        // Secret content MUST NOT be displayed
        composeRule.onNodeWithText(secretContent).assertDoesNotExist()
    }

    @Test
    fun archiveScreenContentSerenoThemeRendersBannerWithFioCount() {
        val entry2 = sampleEntry.copy(id = "archive-entry-2", content = "Outra lembrança guardada.")
        val state = FioUiState(
            entries = listOf(sampleEntry, entry2),
            loading = false,
        )

        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.SERENO) {
                ArchiveScreenContent(
                    state = state,
                    selectedFilter = ArchiveFilter.ALL,
                    onFilterChanged = {},
                    viewMode = ArchiveViewMode.LIST,
                    onViewModeChanged = {},
                    onSearchChanged = {},
                    onOpenEntry = {},
                )
            }
        }

        composeRule.onNodeWithText("Seu universo").assertIsDisplayed()
        composeRule.onNodeWithText("2 fios guardados").assertIsDisplayed()
    }

    @Test
    fun archiveScreenContentSearchNoMatchesShowsSearchEmptyCopy() {
        val state = FioUiState(
            entries = listOf(sampleEntry),
            searchTerms = "termoInexistente",
            searchResult = SearchResult(
                query = SearchQuery(terms = "termoInexistente"),
                hits = emptyList(),
                totalMatched = 0,
                sealedCount = 0,
                elapsedMillis = 1L,
            ),
            loading = false,
        )

        composeRule.setContent {
            FioTheme {
                ArchiveScreenContent(
                    state = state,
                    selectedFilter = ArchiveFilter.ALL,
                    onFilterChanged = {},
                    viewMode = ArchiveViewMode.LIST,
                    onViewModeChanged = {},
                    onSearchChanged = {},
                    onOpenEntry = {},
                )
            }
        }

        composeRule.onNodeWithText("Nenhuma lembrança encontrada para esta busca.").assertIsDisplayed()
    }

    @Test
    fun archiveScreenContentArchiveErrorFailsClosedSafely() {
        val state = FioUiState(
            entries = listOf(sampleEntry),
            archiveError = true,
            loading = false,
        )

        composeRule.setContent {
            FioTheme {
                ArchiveScreenContent(
                    state = state,
                    selectedFilter = ArchiveFilter.ALL,
                    onFilterChanged = {},
                    viewMode = ArchiveViewMode.LIST,
                    onViewModeChanged = {},
                    onSearchChanged = {},
                    onOpenEntry = {},
                )
            }
        }

        composeRule.onNodeWithText("O Arquivo não pôde ser aberto com segurança. Nada foi apagado.").assertIsDisplayed()
        composeRule.onNodeWithText("Memória intocada do Arquivo sereno.").assertDoesNotExist()
    }

    @Test
    fun archiveFilterChipsCosmicThemeTalkBackSemanticsAndSelection() {
        var chosenFilter: ArchiveFilter? = null

        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.CEU_NOTURNO) {
                ArchiveScreenContent(
                    state = FioUiState(entries = listOf(sampleEntry), loading = false),
                    selectedFilter = ArchiveFilter.ALL,
                    onFilterChanged = { chosenFilter = it },
                    viewMode = ArchiveViewMode.LIST,
                    onViewModeChanged = {},
                    onSearchChanged = {},
                    onOpenEntry = {},
                )
            }
        }

        // All 4 chips are displayed with TalkBack descriptions and touch target >= 48dp
        composeRule.onNodeWithContentDescription(archiveFilterChipDescription("Todas", isSelected = true))
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)

        composeRule.onNodeWithContentDescription(archiveFilterChipDescription("📌 Fixadas", isSelected = false))
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)

        composeRule.onNodeWithContentDescription(archiveFilterChipDescription("★ Favoritas", isSelected = false))
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        assertEquals(ArchiveFilter.FAVORITES, chosenFilter)

        composeRule.onNodeWithContentDescription(archiveFilterChipDescription("Retornadas", isSelected = false))
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun archiveScreenContentCosmicThemeIsolatesThemeAndOmitsSerenoBanner() {
        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.CEU_NOTURNO) {
                ArchiveScreenContent(
                    state = FioUiState(entries = listOf(sampleEntry), loading = false),
                    selectedFilter = ArchiveFilter.ALL,
                    onFilterChanged = {},
                    viewMode = ArchiveViewMode.LIST,
                    onViewModeChanged = {},
                    onSearchChanged = {},
                    onOpenEntry = {},
                )
            }
        }

        // Title is displayed
        composeRule.onNodeWithText("Arquivo").assertIsDisplayed()

        // Sereno banner MUST NOT exist in Cosmic theme
        composeRule.onNodeWithText("Seu universo").assertDoesNotExist()

        // Search field is displayed
        composeRule.onNodeWithTag("fio-archive-search-field").assertIsDisplayed()

        // Mode toggles respect minimum touch target >= 48dp
        composeRule.onNodeWithTag("fio-archive-toggle-list")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)

        composeRule.onNodeWithTag("fio-archive-toggle-universe")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun archiveScreenContentUniverseModeDisplaysCosmicFilterChipsWithTalkBackSemantics() {
        var chosenFilter: ArchiveFilter? = null

        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.CEU_NOTURNO) {
                ArchiveScreenContent(
                    state = FioUiState(entries = listOf(sampleEntry), loading = false),
                    selectedFilter = ArchiveFilter.PINNED,
                    onFilterChanged = { chosenFilter = it },
                    viewMode = ArchiveViewMode.UNIVERSE,
                    onViewModeChanged = {},
                    onSearchChanged = {},
                    onOpenEntry = {},
                )
            }
        }

        // Filter chips inside Universe view respect TalkBack semantics
        composeRule.onNodeWithContentDescription(archiveFilterChipDescription("📌 Fixadas", isSelected = true))
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)

        composeRule.onNodeWithContentDescription(archiveFilterChipDescription("Todas", isSelected = false))
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        assertEquals(ArchiveFilter.ALL, chosenFilter)
    }

    @Test
    fun archiveScreenContentFilterPinnedWithNoMatchesDisplaysEmptyNotice() {
        val unpinnedEntry = sampleEntry.copy(isPinned = false)

        composeRule.setContent {
            FioTheme {
                ArchiveScreenContent(
                    state = FioUiState(entries = listOf(unpinnedEntry), loading = false),
                    selectedFilter = ArchiveFilter.PINNED,
                    onFilterChanged = {},
                    viewMode = ArchiveViewMode.LIST,
                    onViewModeChanged = {},
                    onSearchChanged = {},
                    onOpenEntry = {},
                )
            }
        }

        composeRule.onNodeWithText("Nenhuma lembrança nesta seção.").assertIsDisplayed()
        composeRule.onNodeWithText(unpinnedEntry.content).assertDoesNotExist()
    }

    @Test
    fun archiveScreenContentFilterFavoritesWithNoMatchesDisplaysEmptyNotice() {
        val nonFavoriteEntry = sampleEntry.copy(isFavorite = false)

        composeRule.setContent {
            FioTheme {
                ArchiveScreenContent(
                    state = FioUiState(entries = listOf(nonFavoriteEntry), loading = false),
                    selectedFilter = ArchiveFilter.FAVORITES,
                    onFilterChanged = {},
                    viewMode = ArchiveViewMode.LIST,
                    onViewModeChanged = {},
                    onSearchChanged = {},
                    onOpenEntry = {},
                )
            }
        }

        composeRule.onNodeWithText("Nenhuma lembrança nesta seção.").assertIsDisplayed()
        composeRule.onNodeWithText(nonFavoriteEntry.content).assertDoesNotExist()
    }

    @Test
    fun archiveScreenContentFilterReturnedWithNoMatchesDisplaysEmptyNotice() {
        val nonReturnedEntry = sampleEntry.copy(returnCount = 0, lastReturnedAt = null)

        composeRule.setContent {
            FioTheme {
                ArchiveScreenContent(
                    state = FioUiState(entries = listOf(nonReturnedEntry), loading = false),
                    selectedFilter = ArchiveFilter.RETURNED,
                    onFilterChanged = {},
                    viewMode = ArchiveViewMode.LIST,
                    onViewModeChanged = {},
                    onSearchChanged = {},
                    onOpenEntry = {},
                )
            }
        }

        composeRule.onNodeWithText("Nenhuma lembrança nesta seção.").assertIsDisplayed()
        composeRule.onNodeWithText(nonReturnedEntry.content).assertDoesNotExist()
    }

    @Test
    fun archiveScreenContentSearchResultDisplaysMatchedSnippetAndReturnedCountInCosmicTheme() {
        val hit = SearchHit(
            entry = sampleEntry,
            matchedSnippet = "Trecho do fio retornado...",
            matchedAtOriginalDate = sampleEntry.createdAt,
            returnedCount = 2,
            lastReturnedAt = Instant.parse("2026-06-01T12:00:00Z"),
        )
        val state = FioUiState(
            entries = listOf(sampleEntry),
            searchTerms = "retornado",
            searchResult = SearchResult(
                query = SearchQuery(terms = "retornado"),
                hits = listOf(hit),
                totalMatched = 1,
                sealedCount = 0,
                elapsedMillis = 5L,
            ),
            loading = false,
        )

        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.CEU_NOTURNO) {
                ArchiveScreenContent(
                    state = state,
                    selectedFilter = ArchiveFilter.ALL,
                    onFilterChanged = {},
                    viewMode = ArchiveViewMode.LIST,
                    onViewModeChanged = {},
                    onSearchChanged = {},
                    onOpenEntry = {},
                )
            }
        }

        composeRule.onNodeWithText("Trecho do fio retornado...").assertIsDisplayed()
        composeRule.onNodeWithText("Já voltou 2 vez(es)").assertIsDisplayed()
    }

    @Test
    fun archiveScreenContentSearchResultDisplaysMatchedSnippetAndReturnedCountInSerenoTheme() {
        val hit = SearchHit(
            entry = sampleEntry,
            matchedSnippet = "Trecho do fio retornado no Sereno...",
            matchedAtOriginalDate = sampleEntry.createdAt,
            returnedCount = 2,
            lastReturnedAt = Instant.parse("2026-06-01T12:00:00Z"),
        )
        val state = FioUiState(
            entries = listOf(sampleEntry),
            searchTerms = "retornado",
            searchResult = SearchResult(
                query = SearchQuery(terms = "retornado"),
                hits = listOf(hit),
                totalMatched = 1,
                sealedCount = 0,
                elapsedMillis = 5L,
            ),
            loading = false,
        )

        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.SERENO) {
                ArchiveScreenContent(
                    state = state,
                    selectedFilter = ArchiveFilter.ALL,
                    onFilterChanged = {},
                    viewMode = ArchiveViewMode.LIST,
                    onViewModeChanged = {},
                    onSearchChanged = {},
                    onOpenEntry = {},
                )
            }
        }

        composeRule.onNodeWithText("Trecho do fio retornado no Sereno...").assertIsDisplayed()
        composeRule.onNodeWithText("Já voltou 2x", substring = true).assertIsDisplayed()
    }

    @Test
    fun archiveRowCosmicThemeLockedEntryHidesContentAndExposesTalkBackSemantics() {
        val secretContent = "Segredo cósmico estritamente confidencial."
        val lockedEntry = sampleEntry.copy(
            id = "archive-entry-locked-cosmic",
            content = secretContent,
            lockedUntil = Instant.parse("2099-06-15T10:00:00Z"),
        )

        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.CEU_NOTURNO) {
                ArchiveRow(
                    entry = lockedEntry,
                    onOpen = {},
                )
            }
        }

        // Secret content MUST NOT exist
        composeRule.onNodeWithText(secretContent).assertDoesNotExist()

        // Notice is displayed
        composeRule.onNodeWithText("🔒 Lembrança lacrada · Abre em 15 de jun.").assertIsDisplayed()

        // TalkBack description exposes sealed description without secret words
        composeRule.onNodeWithContentDescription("Lembrança lacrada de 15 de maio de 2026").assertIsDisplayed()
    }

    @Test
    fun archiveScreenContentSearchErrorDisplaysErrorMessage() {
        val state = FioUiState(
            entries = listOf(sampleEntry),
            searchError = "Erro ao indexar o Arquivo.",
            loading = false,
        )

        composeRule.setContent {
            FioTheme {
                ArchiveScreenContent(
                    state = state,
                    selectedFilter = ArchiveFilter.ALL,
                    onFilterChanged = {},
                    viewMode = ArchiveViewMode.LIST,
                    onViewModeChanged = {},
                    onSearchChanged = {},
                    onOpenEntry = {},
                )
            }
        }

        composeRule.onNodeWithText("Erro ao indexar o Arquivo.").assertIsDisplayed()
    }

    @Test
    fun archiveScreenContentDisplaysMonthGroupHeader() {
        composeRule.setContent {
            FioTheme {
                ArchiveScreenContent(
                    state = FioUiState(entries = listOf(sampleEntry), loading = false),
                    selectedFilter = ArchiveFilter.ALL,
                    onFilterChanged = {},
                    viewMode = ArchiveViewMode.LIST,
                    onViewModeChanged = {},
                    onSearchChanged = {},
                    onOpenEntry = {},
                )
            }
        }

        // May 2026 header is rendered
        composeRule.onNodeWithText("Maio de 2026").assertIsDisplayed()
    }
}

