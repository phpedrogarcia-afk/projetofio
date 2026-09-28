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
}
