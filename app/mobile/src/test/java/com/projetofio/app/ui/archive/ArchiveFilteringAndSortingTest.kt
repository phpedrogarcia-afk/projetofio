package com.projetofio.app.ui

import com.projetofio.app.domain.Entry
import com.projetofio.app.domain.EntrySource
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ArchiveFilteringAndSortingTest {
    private val baseInstant = Instant.parse("2026-09-28T12:00:00Z")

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

    @Test
    fun filterAndSortArchiveEntriesAllSortsPinnedToTopThenByDate() {
        val e1 = createEntry("e1", daysAgo = 1, isPinned = false)
        val e2 = createEntry("e2", daysAgo = 10, isPinned = true)
        val e3 = createEntry("e3", daysAgo = 5, isPinned = false)
        val e4 = createEntry("e4", daysAgo = 2, isPinned = true)

        val result = filterAndSortArchiveEntries(
            entries = listOf(e1, e2, e3, e4),
            filter = ArchiveFilter.ALL,
            searchTerms = "",
            matchingIds = null,
        )

        // e4 (pinned, 2 days ago), e2 (pinned, 10 days ago), e1 (unpinned, 1 day ago), e3 (unpinned, 5 days ago)
        assertEquals(listOf("e4", "e2", "e1", "e3"), result.map { it.id })
    }

    @Test
    fun filterAndSortArchiveEntriesPinnedFilterReturnsOnlyPinnedEntries() {
        val e1 = createEntry("e1", daysAgo = 1, isPinned = false)
        val e2 = createEntry("e2", daysAgo = 10, isPinned = true)
        val e3 = createEntry("e3", daysAgo = 2, isPinned = true)

        val result = filterAndSortArchiveEntries(
            entries = listOf(e1, e2, e3),
            filter = ArchiveFilter.PINNED,
            searchTerms = "",
            matchingIds = null,
        )

        assertEquals(listOf("e3", "e2"), result.map { it.id })
    }

    @Test
    fun filterAndSortArchiveEntriesFavoritesFilterPrioritizesPinnedFavorites() {
        val e1 = createEntry("e1", daysAgo = 1, isFavorite = true, isPinned = false)
        val e2 = createEntry("e2", daysAgo = 20, isFavorite = false, isPinned = true) // Pinned but not favorite
        val e3 = createEntry("e3", daysAgo = 10, isFavorite = true, isPinned = true) // Pinned and favorite
        val e4 = createEntry("e4", daysAgo = 5, isFavorite = true, isPinned = false)

        val result = filterAndSortArchiveEntries(
            entries = listOf(e1, e2, e3, e4),
            filter = ArchiveFilter.FAVORITES,
            searchTerms = "",
            matchingIds = null,
        )

        assertEquals(listOf("e3", "e1", "e4"), result.map { it.id })
    }

    @Test
    fun filterAndSortArchiveEntriesReturnedFilterMatchesReturnCountOrTimestamp() {
        val e1 = createEntry("e1", daysAgo = 1, returnCount = 1)
        val e2 = createEntry("e2", daysAgo = 2, returnCount = 0, lastReturnedAt = baseInstant)
        val e3 = createEntry("e3", daysAgo = 3, returnCount = 0, lastReturnedAt = null)

        val result = filterAndSortArchiveEntries(
            entries = listOf(e1, e2, e3),
            filter = ArchiveFilter.RETURNED,
            searchTerms = "",
            matchingIds = null,
        )

        assertEquals(listOf("e1", "e2"), result.map { it.id })
    }

    @Test
    fun filterAndSortArchiveEntriesSearchFiltersMatchingIdsWithPinnedOnTop() {
        val e1 = createEntry("e1", daysAgo = 1, isPinned = false)
        val e2 = createEntry("e2", daysAgo = 10, isPinned = true)
        val e3 = createEntry("e3", daysAgo = 5, isPinned = false)

        val result = filterAndSortArchiveEntries(
            entries = listOf(e1, e2, e3),
            filter = ArchiveFilter.ALL,
            searchTerms = "termo",
            matchingIds = setOf("e1", "e2"),
        )

        assertEquals(listOf("e2", "e1"), result.map { it.id })
    }

    @Test
    fun archiveEntryCardDescriptionFormattingCoversAllVariations() {
        val lockedDesc = archiveEntryCardDescription(
            title = "28 de set.",
            snippet = "Texto secreto",
            isLocked = true,
            isPinned = true,
            isFavorite = true,
        )
        assertEquals("Lembrança lacrada de 28 de set.", lockedDesc)

        val regularDesc = archiveEntryCardDescription(
            title = "28 de set.",
            snippet = "Um dia sereno...",
            isLocked = false,
            isPinned = false,
            isFavorite = false,
        )
        assertEquals("Abrir lembrança de 28 de set. para ler ou editar. Um dia sereno...", regularDesc)

        val pinnedFavoriteReturnedDesc = archiveEntryCardDescription(
            title = "28 de set.",
            snippet = "Um dia sereno...",
            isLocked = false,
            isPinned = true,
            isFavorite = true,
            returnedCount = 3,
        )
        assertTrue(pinnedFavoriteReturnedDesc.contains("Fixada no topo. "))
        assertTrue(pinnedFavoriteReturnedDesc.contains("Marcada como favorita. "))
        assertTrue(pinnedFavoriteReturnedDesc.contains(". Já voltou 3 vez(es)"))
    }

    @Test
    fun filterAndSortArchiveEntriesSearchWithEmptyMatchingIdsReturnsEmptyList() {
        val e1 = createEntry("e1", daysAgo = 1)
        val e2 = createEntry("e2", daysAgo = 2)

        val result = filterAndSortArchiveEntries(
            entries = listOf(e1, e2),
            filter = ArchiveFilter.ALL,
            searchTerms = "termo_inexistente",
            matchingIds = emptySet(),
        )

        assertTrue(result.isEmpty())
    }

    @Test
    fun filterAndSortArchiveEntriesIgnoresMatchingIdsWhenSearchTermsIsBlank() {
        val e1 = createEntry("e1", daysAgo = 1)
        val e2 = createEntry("e2", daysAgo = 2)

        val result = filterAndSortArchiveEntries(
            entries = listOf(e1, e2),
            filter = ArchiveFilter.ALL,
            searchTerms = "   ",
            matchingIds = setOf("e1"),
        )

        // Blank search terms must fall back to filter (ALL -> both e1 and e2)
        assertEquals(listOf("e1", "e2"), result.map { it.id })
    }

    @Test
    fun archiveEntryCardDescriptionNeverLeaksSnippetOrMetadataWhenLocked() {
        val lockedDescription = archiveEntryCardDescription(
            title = "15 de ago.",
            snippet = "Segredo confidencial que jamais deve vazar",
            isLocked = true,
            isPinned = true,
            isFavorite = true,
            returnedCount = 5,
        )

        // Strict invariant check: zero metadata or snippet leak for locked entries
        assertEquals("Lembrança lacrada de 15 de ago.", lockedDescription)
        org.junit.Assert.assertFalse(lockedDescription.contains("Segredo"))
        org.junit.Assert.assertFalse(lockedDescription.contains("favorita"))
        org.junit.Assert.assertFalse(lockedDescription.contains("Fixada"))
        org.junit.Assert.assertFalse(lockedDescription.contains("voltou"))
    }

    @Test
    fun archiveEntryCardDescriptionFormatsFavoriteOnlyAndSingleReturn() {
        val favoriteDesc = archiveEntryCardDescription(
            title = "01 de out.",
            snippet = "Dia sereno e produtivo",
            isLocked = false,
            isPinned = false,
            isFavorite = true,
            returnedCount = 1,
        )

        assertTrue(favoriteDesc.contains("Marcada como favorita. "))
        org.junit.Assert.assertFalse(favoriteDesc.contains("Fixada no topo. "))
        assertTrue(favoriteDesc.contains(". Já voltou 1 vez(es)"))
    }

    @Test
    fun filterAndSortArchiveEntriesStableSortPreservesOrderForIdenticalTimestamps() {
        // e1 and e2 have identical timestamp and both are pinned
        val e1 = createEntry("e1", daysAgo = 5, isPinned = true)
        val e2 = createEntry("e2", daysAgo = 5, isPinned = true)

        val result1 = filterAndSortArchiveEntries(listOf(e1, e2), ArchiveFilter.ALL, "", null)
        assertEquals(listOf("e1", "e2"), result1.map { it.id })

        val result2 = filterAndSortArchiveEntries(listOf(e2, e1), ArchiveFilter.ALL, "", null)
        assertEquals(listOf("e2", "e1"), result2.map { it.id })
    }

    @Test
    fun filterAndSortArchiveEntriesReturnedFilterPrioritizesPinnedReturnedEntries() {
        val e1 = createEntry("e1", daysAgo = 2, returnCount = 2, isPinned = false)
        val e2 = createEntry("e2", daysAgo = 10, returnCount = 1, isPinned = true) // Pinned returned
        val e3 = createEntry("e3", daysAgo = 1, returnCount = 0, lastReturnedAt = null) // Not returned

        val result = filterAndSortArchiveEntries(
            entries = listOf(e1, e2, e3),
            filter = ArchiveFilter.RETURNED,
            searchTerms = "",
            matchingIds = null,
        )

        // e2 (pinned returned), then e1 (unpinned returned); e3 excluded
        assertEquals(listOf("e2", "e1"), result.map { it.id })
    }

    @Test
    fun filterAndSortArchiveEntriesBypassesSearchWhenMatchingIdsIsNull() {
        val e1 = createEntry("e1", daysAgo = 1)
        val e2 = createEntry("e2", daysAgo = 2)

        // searchTerms is non-blank, but matchingIds is null (FTS query still in flight)
        val result = filterAndSortArchiveEntries(
            entries = listOf(e1, e2),
            filter = ArchiveFilter.ALL,
            searchTerms = "termo_em_busca",
            matchingIds = null,
        )

        // Must safely fall back to the selected filter rather than failing or returning empty
        assertEquals(listOf("e1", "e2"), result.map { it.id })
    }

    @Test
    fun archiveEntryCardDescriptionHandlesNegativeReturnCountDefensively() {
        val desc = archiveEntryCardDescription(
            title = "10 de out.",
            snippet = "Nota com contador anômalo",
            isLocked = false,
            isPinned = true,
            isFavorite = false,
            returnedCount = -1,
        )

        assertTrue(desc.contains("Fixada no topo. "))
        org.junit.Assert.assertFalse(desc.contains("Já voltou"))
    }

    @Test
    fun filterAndSortArchiveEntriesHandlesEmptyEntriesExhaustivelyAcrossAllFilters() {
        for (filter in ArchiveFilter.values()) {
            val emptyFiltered = filterAndSortArchiveEntries(emptyList(), filter, "", null)
            assertTrue("Filter $filter on empty entries must return empty list", emptyFiltered.isEmpty())

            val emptySearch = filterAndSortArchiveEntries(emptyList(), filter, "busca", setOf("id1"))
            assertTrue("Search on empty entries must return empty list", emptySearch.isEmpty())
        }
    }
}

