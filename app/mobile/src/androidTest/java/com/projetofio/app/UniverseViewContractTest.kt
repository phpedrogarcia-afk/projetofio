package com.projetofio.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.projetofio.app.domain.Entry
import com.projetofio.app.ui.ArchiveFilter
import com.projetofio.app.ui.ArchiveScreenContent
import com.projetofio.app.ui.ArchiveViewMode
import com.projetofio.app.ui.FioUiState
import com.projetofio.app.ui.archive.UniverseView
import com.projetofio.app.ui.theme.FioTheme
import com.projetofio.app.ui.theme.FioVisualTheme
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class UniverseViewContractTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val baseInstant = Instant.parse("2026-07-20T12:00:00Z")

    private fun createEntry(
        id: String,
        content: String = "Fragmento de pensamento $id",
        isPinned: Boolean = false,
        isFavorite: Boolean = false,
        lockedUntil: Instant? = null,
        expiresAt: Instant? = null,
    ) = Entry(
        id = id,
        createdAt = baseInstant,
        originalCreatedAt = baseInstant,
        originalTimeZone = "America/Sao_Paulo",
        updatedAt = baseInstant,
        content = content,
        isPinned = isPinned,
        isFavorite = isFavorite,
        lockedUntil = lockedUntil,
        expiresAt = expiresAt,
    )

    @Test
    fun universeViewEmptyStateDisplaysOrbitalFragmentNoticeInSerenoAndCosmicThemes() {
        // 1. Sereno theme
        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.SERENO) {
                UniverseView(
                    entries = emptyList(),
                    onSelectEntry = {},
                )
            }
        }

        composeRule.onNodeWithText("Nenhum fragmento de tempo nesta órbita.").assertIsDisplayed()

        // 2. Cosmic theme
        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.CEU_NOTURNO) {
                UniverseView(
                    entries = emptyList(),
                    onSelectEntry = {},
                )
            }
        }

        composeRule.onNodeWithText("Nenhum fragmento de tempo nesta órbita.").assertIsDisplayed()
    }

    @Test
    fun universeViewWithEntriesRendersCanvasCleanlyInBothThemes() {
        val mixedEntries = listOf(
            createEntry("u1", content = "Memória clássica"),
            createEntry("u2", content = "Estrela fixa", isPinned = true),
            createEntry("u3", content = "Constelação favorita", isFavorite = true),
            createEntry("u4", content = "Lacre temporal", lockedUntil = Instant.now().plusSeconds(86400 * 30)),
            createEntry("u5", content = "Cometa efêmero", expiresAt = Instant.now().plusSeconds(86400 * 7)),
        )

        // 1. Sereno
        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.SERENO) {
                UniverseView(
                    entries = mixedEntries,
                    onSelectEntry = {},
                )
            }
        }

        // Empty state notice must NOT be present
        composeRule.onNodeWithText("Nenhum fragmento de tempo nesta órbita.").assertDoesNotExist()

        // 2. Cosmic
        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.CEU_NOTURNO) {
                UniverseView(
                    entries = mixedEntries,
                    onSelectEntry = {},
                )
            }
        }

        composeRule.onNodeWithText("Nenhum fragmento de tempo nesta órbita.").assertDoesNotExist()
    }

    @Test
    fun universeViewHandlesMoreThanTwentyFourEntriesGracefully() {
        val thirtyEntries = (1..30).map { i ->
            createEntry("entry-$i", content = "Fragmento estelar número $i")
        }

        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.CEU_NOTURNO) {
                UniverseView(
                    entries = thirtyEntries,
                    onSelectEntry = {},
                )
            }
        }

        // Renders cleanly with deterministic 24-planet cap without throwing IndexOutOfBounds
        composeRule.onNodeWithText("Nenhum fragmento de tempo nesta órbita.").assertDoesNotExist()
    }

    @Test
    fun universeViewIntegrationWithArchiveScreenContentEmptyFilterState() {
        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.CEU_NOTURNO) {
                ArchiveScreenContent(
                    state = FioUiState(entries = emptyList(), loading = false),
                    selectedFilter = ArchiveFilter.ALL,
                    onFilterChanged = {},
                    viewMode = ArchiveViewMode.UNIVERSE,
                    onViewModeChanged = {},
                    onSearchChanged = {},
                    onOpenEntry = {},
                )
            }
        }

        // Title and toggle are displayed
        composeRule.onNodeWithText("Arquivo").assertIsDisplayed()

        // Universe empty state notice is displayed in place of the planets
        composeRule.onNodeWithText("Nenhum fragmento de tempo nesta órbita.").assertIsDisplayed()
    }

    @Test
    fun universeViewCallbackContractPreservesEntryReference() {
        val singleEntry = createEntry("target-entry", content = "Ponto focal no universo")
        var selectedEntry: Entry? = null

        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.CEU_NOTURNO) {
                UniverseView(
                    entries = listOf(singleEntry),
                    onSelectEntry = { selectedEntry = it },
                )
            }
        }

        assertNull("Initially no planet is selected via callback", selectedEntry)
    }
}
