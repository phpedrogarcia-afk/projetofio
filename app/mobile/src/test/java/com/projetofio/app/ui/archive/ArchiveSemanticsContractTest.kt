package com.projetofio.app.ui

import com.projetofio.app.domain.Entry
import com.projetofio.app.domain.EntrySource
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Invariants I-01, I-14, I-17, I-18, I-21 & WCAG 2.1 AA:
 * Archive Screen Semantics and Filter Contract.
 *
 * Verifies filter chips test tags, accessible labels, interactive element test tags,
 * view mode toggles, empty state feedback, locked/returned card metadata descriptions,
 * and composite sorting precedence.
 */
class ArchiveSemanticsContractTest {

    private val baseInstant = Instant.parse("2026-10-03T12:00:00Z")

    @Test
    fun archiveFilterChipsCanonicalLabelsAndTestTagsContract() {
        val filters = ArchiveFilter.values()
        assertEquals("ArchiveFilter must have exactly 4 categories", 4, filters.size)

        assertEquals("Todas", ArchiveFilter.ALL.label)
        assertEquals("📌 Fixadas", ArchiveFilter.PINNED.label)
        assertEquals("★ Favoritas", ArchiveFilter.FAVORITES.label)
        assertEquals("Retornadas", ArchiveFilter.RETURNED.label)

        assertEquals("fio-archive-filter-all", archiveFilterChipTestTag(ArchiveFilter.ALL))
        assertEquals("fio-archive-filter-pinned", archiveFilterChipTestTag(ArchiveFilter.PINNED))
        assertEquals("fio-archive-filter-favorites", archiveFilterChipTestTag(ArchiveFilter.FAVORITES))
        assertEquals("fio-archive-filter-returned", archiveFilterChipTestTag(ArchiveFilter.RETURNED))

        // String overload test tag
        assertEquals("fio-archive-filter-all", archiveFilterChipTestTag("ALL"))
        assertEquals("fio-archive-filter-pinned", archiveFilterChipTestTag("PINNED"))
        assertEquals("fio-archive-filter-custom", archiveFilterChipTestTag("Custom"))

        // Accessibility descriptions from DialogSemantics
        assertEquals("Filtro Todas. Selecionado.", archiveFilterChipDescription("Todas", isSelected = true))
        assertEquals("Filtro Todas. Não selecionado.", archiveFilterChipDescription("Todas", isSelected = false))
        assertEquals("Filtro 📌 Fixadas. Selecionado.", archiveFilterChipDescription("📌 Fixadas", isSelected = true))
        assertEquals("Filtro ★ Favoritas. Não selecionado.", archiveFilterChipDescription("★ Favoritas", isSelected = false))
    }

    @Test
    fun archiveInteractiveElementsTestTagsAndAccessibilityContract() {
        // Delete dialog test tags & copy
        assertEquals("fio-archive-delete-dialog", archiveDeleteDialogTestTag())
        assertEquals("fio-archive-delete-confirm", archiveDeleteConfirmTestTag())
        assertEquals("fio-archive-delete-dismiss", archiveDeleteDismissTestTag())
        assertEquals("Mover para Excluídos recentemente?", archiveDeleteDialogTitle())
        assertEquals("Você poderá recuperar esta entrada por 30 dias.", archiveDeleteDialogExplanation())

        // View mode toggle test tags, labels and accessibility action descriptions
        assertEquals("fio-archive-toggle-list", archiveToggleListTestTag())
        assertEquals("fio-archive-toggle-universe", archiveToggleUniverseTestTag())

        assertEquals("Lista", archiveToggleModeLabel(ArchiveViewMode.LIST))
        assertEquals("Universo", archiveToggleModeLabel(ArchiveViewMode.UNIVERSE))

        assertEquals("Modo Lista selecionado", archiveToggleModeActionLabel(ArchiveViewMode.LIST, isSelected = true))
        assertEquals("Alternar para modo Lista", archiveToggleModeActionLabel(ArchiveViewMode.LIST, isSelected = false))
        assertEquals("Modo Universo selecionado", archiveToggleModeActionLabel(ArchiveViewMode.UNIVERSE, isSelected = true))
        assertEquals("Alternar para modo Universo", archiveToggleModeActionLabel(ArchiveViewMode.UNIVERSE, isSelected = false))

        // Search field test tags and placeholder descriptions
        assertEquals("fio-archive-search-field", archiveSearchFieldTestTag())
        assertEquals("fio-archive-search-clear", archiveSearchClearTestTag())
        assertEquals("Buscar nas suas palavras...", archiveSearchPlaceholder())
        assertEquals("Limpar busca", archiveSearchClearDescription())

        // Entry row test tag
        assertEquals("fio-archive-entry-abc-123", archiveEntryRowTestTag("abc-123"))
        assertEquals("fio-archive-entry-42", archiveEntryRowTestTag("42"))
    }

    @Test
    fun archiveEmptyStateAndUniverseBannerSemanticsContract() {
        assertEquals("Arquivo", archiveScreenTitle())
        assertEquals("Tela Arquivo", archiveScreenDescription())
        assertEquals("Seu universo", archiveUniverseBannerTitle())

        assertEquals("0 fios guardados", archiveUniverseFiosCount(0))
        assertEquals("1 fios guardados", archiveUniverseFiosCount(1))
        assertEquals("150 fios guardados", archiveUniverseFiosCount(150))

        assertEquals("Nenhuma lembrança nesta seção.", archiveEmptyStateMessage(""))
        assertEquals("Nenhuma lembrança nesta seção.", archiveEmptyStateMessage("   "))
        assertEquals("Nenhuma lembrança encontrada para esta busca.", archiveEmptyStateMessage("termo de busca"))

        assertEquals("O Arquivo não pôde ser aberto com segurança. Nada foi apagado.", archiveErrorExplanation())
        assertEquals("Abrir lembrança", archiveRowOpenLabel())
    }

    @Test
    fun archiveLockedAndReturnedSubtitleSemanticsContract() {
        val lockInstant = Instant.parse("2026-12-31T12:00:00Z")
        val serenoSnippet = archiveLockedSnippetSereno(lockInstant, "UTC")
        val cosmicSnippet = archiveLockedSnippetCosmic(lockInstant, "UTC")

        assertTrue("Sereno snippet must indicate locked memory", serenoSnippet.startsWith("Lembrança lacrada · Abre em "))
        assertTrue("Cosmic snippet must include lock icon prefix", cosmicSnippet.startsWith("🔒 Lembrança lacrada · Abre em "))

        // Returned count subtitle variations
        assertEquals("há 3 dias", archiveSerenoDateSubtitle("há 3 dias", 0))
        assertEquals("há 3 dias", archiveSerenoDateSubtitle("há 3 dias", -1))
        assertEquals("há 3 dias · Já voltou 1x", archiveSerenoDateSubtitle("há 3 dias", 1))
        assertEquals("Ontem · Já voltou 4x", archiveSerenoDateSubtitle("Ontem", 4))
        assertEquals("Hoje · Já voltou 12x", archiveSerenoDateSubtitle("Hoje", 12))
    }

    @Test
    fun archiveFilterAndSortCompositePrecedenceContract() {
        val eNewUnpinned = createEntry("e-new-unpinned", daysAgo = 1, isPinned = false, isFavorite = true)
        val eOldPinned = createEntry("e-old-pinned", daysAgo = 20, isPinned = true, isFavorite = false)
        val eNewPinned = createEntry("e-new-pinned", daysAgo = 5, isPinned = true, isFavorite = true)
        val eReturned = createEntry("e-returned", daysAgo = 10, isPinned = false, returnCount = 3)
        val eTimestampReturned = createEntry("e-ts-returned", daysAgo = 15, isPinned = false, lastReturnedAt = baseInstant)

        val allEntries = listOf(eNewUnpinned, eOldPinned, eNewPinned, eReturned, eTimestampReturned)

        // 1. ALL filter: Pinned entries float to top ordered by date, then unpinned ordered by date
        val allResult = filterAndSortArchiveEntries(allEntries, ArchiveFilter.ALL, "", null)
        assertEquals(listOf("e-new-pinned", "e-old-pinned", "e-new-unpinned", "e-returned", "e-ts-returned"), allResult.map { it.id })

        // 2. PINNED filter: Only pinned entries
        val pinnedResult = filterAndSortArchiveEntries(allEntries, ArchiveFilter.PINNED, "", null)
        assertEquals(listOf("e-new-pinned", "e-old-pinned"), pinnedResult.map { it.id })

        // 3. FAVORITES filter: Only favorites, with pinned favorite first
        val favResult = filterAndSortArchiveEntries(allEntries, ArchiveFilter.FAVORITES, "", null)
        assertEquals(listOf("e-new-pinned", "e-new-unpinned"), favResult.map { it.id })

        // 4. RETURNED filter: Matches returnCount > 0 or lastReturnedAt != null
        val returnedResult = filterAndSortArchiveEntries(allEntries, ArchiveFilter.RETURNED, "", null)
        assertEquals(listOf("e-returned", "e-ts-returned"), returnedResult.map { it.id })

        // 5. SEARCH query takes precedence and preserves pinned sorting among matches
        val searchResult = filterAndSortArchiveEntries(
            entries = allEntries,
            filter = ArchiveFilter.ALL,
            searchTerms = "busca",
            matchingIds = setOf("e-old-pinned", "e-new-unpinned"),
        )
        assertEquals(listOf("e-old-pinned", "e-new-unpinned"), searchResult.map { it.id })

        // Empty matches returns empty list cleanly
        val emptySearch = filterAndSortArchiveEntries(allEntries, ArchiveFilter.ALL, "inexistente", emptySet())
        assertTrue(emptySearch.isEmpty())
    }

    private fun createEntry(
        id: String,
        daysAgo: Long,
        isPinned: Boolean = false,
        isFavorite: Boolean = false,
        returnCount: Int = 0,
        lastReturnedAt: Instant? = null,
        lockedUntil: Instant? = null,
    ): Entry {
        val instant = baseInstant.minusSeconds(daysAgo * 86400)
        return Entry(
            id = id,
            createdAt = instant,
            originalCreatedAt = instant,
            originalTimeZone = "UTC",
            updatedAt = instant,
            source = EntrySource.NATIVE,
            content = "Conteúdo $id",
            isPinned = isPinned,
            isFavorite = isFavorite,
            returnCount = returnCount,
            lastReturnedAt = lastReturnedAt,
            lockedUntil = lockedUntil,
        )
    }
}
