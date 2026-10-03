package com.projetofio.app.ui

import com.projetofio.app.domain.Entry
import com.projetofio.app.domain.EntrySource
import java.time.Instant
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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

    @Test
    fun groupKeyCapitalizationTimezonesAndCorruptedZoneFallback() {
        // September 2026 UTC
        val e1 = createEntry("e1", daysAgo = 0) // 2026-09-28T12:00:00Z UTC
        assertEquals("Setembro de 2026", groupKey(e1))

        // Leap year February 2024
        val leapDate = Instant.parse("2024-02-29T15:00:00Z")
        val eLeap = e1.copy(originalCreatedAt = leapDate, originalTimeZone = "UTC")
        assertEquals("Fevereiro de 2024", groupKey(eLeap))

        // Future milestone January 2030
        val futureDate = Instant.parse("2030-01-01T00:00:00Z")
        val eFuture = e1.copy(originalCreatedAt = futureDate, originalTimeZone = "UTC")
        assertEquals("Janeiro de 2030", groupKey(eFuture))

        // Cross-midnight timezone shifting:
        // 2026-09-30T23:30:00Z -> 20:30 on Sept 30 in America/Sao_Paulo (UTC-3), but 08:30 on Oct 1 in Asia/Tokyo (UTC+9)
        val edgeInstant = Instant.parse("2026-09-30T23:30:00Z")
        val eSaoPaulo = e1.copy(originalCreatedAt = edgeInstant, originalTimeZone = "America/Sao_Paulo")
        assertEquals("Setembro de 2026", groupKey(eSaoPaulo))

        val eTokyo = e1.copy(originalCreatedAt = edgeInstant, originalTimeZone = "Asia/Tokyo")
        assertEquals("Outubro de 2026", groupKey(eTokyo))

        // Corrupted or whitespace timezone falls back safely to UTC
        val eCorrupt = e1.copy(originalCreatedAt = edgeInstant, originalTimeZone = "Invalid/Malformed_Zone")
        assertEquals("Setembro de 2026", groupKey(eCorrupt))

        val eBlankZone = e1.copy(originalCreatedAt = edgeInstant, originalTimeZone = "   ")
        assertEquals("Setembro de 2026", groupKey(eBlankZone))

        val eNullZone = e1.copy(originalCreatedAt = edgeInstant, originalTimeZone = null)
        assertEquals("Setembro de 2026", groupKey(eNullZone))
    }

    @Test
    fun temporalDistanceExactBoundariesFromTodayToMultiYearDecades() {
        val refDate = LocalDate.of(2026, 10, 15)
        fun entryAt(instantStr: String, tz: String = "UTC"): Entry =
            createEntry("test", daysAgo = 0).copy(
                originalCreatedAt = Instant.parse(instantStr),
                originalTimeZone = tz,
            )

        // Today (same day)
        assertEquals("Hoje", temporalDistance(entryAt("2026-10-15T10:00:00Z"), refDate))
        // Future clock drift (days <= 0)
        assertEquals("Hoje", temporalDistance(entryAt("2026-10-16T10:00:00Z"), refDate))

        // Yesterday (days == 1)
        assertEquals("Ontem", temporalDistance(entryAt("2026-10-14T10:00:00Z"), refDate))

        // Days 2 to 29
        assertEquals("há 2 dias", temporalDistance(entryAt("2026-10-13T10:00:00Z"), refDate))
        assertEquals("há 29 dias", temporalDistance(entryAt("2026-09-16T10:00:00Z"), refDate))

        // Months boundary: 30 days -> singular "mês"
        assertEquals("há 1 mês", temporalDistance(entryAt("2026-09-15T10:00:00Z"), refDate))
        assertEquals("há 1 mês", temporalDistance(entryAt("2026-08-17T10:00:00Z"), refDate)) // 59 days

        // 60 days -> plural "meses"
        assertEquals("há 2 meses", temporalDistance(entryAt("2026-08-16T10:00:00Z"), refDate))

        // 364 days -> 12 meses
        assertEquals("há 12 meses", temporalDistance(entryAt("2025-10-16T10:00:00Z"), refDate))

        // Years boundary: 365 days -> singular "ano"
        assertEquals("há 1 ano", temporalDistance(entryAt("2025-10-15T10:00:00Z"), refDate))
        assertEquals("há 1 ano", temporalDistance(entryAt("2024-10-16T10:00:00Z"), refDate)) // 729 days

        // 730 days -> 2 anos
        assertEquals("há 2 anos", temporalDistance(entryAt("2024-10-15T10:00:00Z"), refDate))

        // Extreme longevity: 10 and 20 years (3650 and 7300 days)
        val tenYearsEntry = entryAt("${refDate.minusDays(3650)}T10:00:00Z")
        assertEquals("há 10 anos", temporalDistance(tenYearsEntry, refDate))
        val twentyYearsEntry = entryAt("${refDate.minusDays(7300)}T10:00:00Z")
        assertEquals("há 20 anos", temporalDistance(twentyYearsEntry, refDate))

        // Corrupted timezone safely evaluated via UTC fallback
        val corruptTz = entryAt("2026-10-14T10:00:00Z", tz = "Invalid/Nonexistent")
        assertEquals("Ontem", temporalDistance(corruptTz, refDate))
    }

    @Test
    fun archiveFilterLabelsAndExhaustiveEnumContract() {
        assertEquals("Todas", ArchiveFilter.ALL.label)
        assertEquals("📌 Fixadas", ArchiveFilter.PINNED.label)
        assertEquals("★ Favoritas", ArchiveFilter.FAVORITES.label)
        assertEquals("Retornadas", ArchiveFilter.RETURNED.label)

        assertEquals(4, ArchiveFilter.values().size)
        assertEquals(ArchiveFilter.ALL, ArchiveFilter.valueOf("ALL"))
        assertEquals(ArchiveFilter.PINNED, ArchiveFilter.valueOf("PINNED"))
        assertEquals(ArchiveFilter.FAVORITES, ArchiveFilter.valueOf("FAVORITES"))
        assertEquals(ArchiveFilter.RETURNED, ArchiveFilter.valueOf("RETURNED"))

        val viewModes = ArchiveViewMode.values().map { it.name }
        assertEquals(listOf("LIST", "UNIVERSE"), viewModes)
    }

    @Test
    fun filterAndSortArchiveEntriesSearchFiltersOutNonExistentMatchingIdsAndPreservesPinnedPriority() {
        val e1 = createEntry("e1", daysAgo = 10, isPinned = true)
        val e2 = createEntry("e2", daysAgo = 1, isPinned = false)
        val e3 = createEntry("e3", daysAgo = 2, isPinned = true)
        val e4 = createEntry("e4", daysAgo = 5, isPinned = false)

        // Matching IDs includes existing IDs plus phantom/deleted IDs
        val matchingIdsWithPhantoms = setOf("e1", "e2", "e3", "e4", "deleted_ghost_99", "unrelated_id_100")

        val result = filterAndSortArchiveEntries(
            entries = listOf(e1, e2, e3, e4),
            filter = ArchiveFilter.ALL,
            searchTerms = "termo_pesquisado",
            matchingIds = matchingIdsWithPhantoms,
        )

        // Pinned: e3 (2 days ago), e1 (10 days ago)
        // Unpinned: e2 (1 day ago), e4 (5 days ago)
        // Phantom IDs discarded
        assertEquals(listOf("e3", "e1", "e2", "e4"), result.map { it.id })
    }

    @Test
    fun archiveEntryCardDescriptionMultilingualMultilineSpecialCharsAndLockInvariance() {
        val multilineSnippet = """
            Pensamento da manhã:
            "O silêncio é uma resposta."
            ✦ Mais observações & notas com acentuação: café, maçã, coração.
        """.trimIndent()

        val regularDesc = archiveEntryCardDescription(
            title = "12 de mai.",
            snippet = multilineSnippet,
            isLocked = false,
            isPinned = true,
            isFavorite = true,
            returnedCount = 2,
        )

        assertTrue(regularDesc.startsWith("Abrir lembrança de 12 de mai. para ler ou editar. "))
        assertTrue(regularDesc.contains("Fixada no topo. "))
        assertTrue(regularDesc.contains("Marcada como favorita. "))
        assertTrue(regularDesc.contains("\"O silêncio é uma resposta.\""))
        assertTrue(regularDesc.contains("café, maçã, coração"))
        assertTrue(regularDesc.endsWith(". Já voltou 2 vez(es)"))

        // Absolute fail-closed invariant: locked entry must NEVER leak multiline snippet or flags
        val lockedDesc = archiveEntryCardDescription(
            title = "12 de mai.",
            snippet = multilineSnippet,
            isLocked = true,
            isPinned = true,
            isFavorite = true,
            returnedCount = 100,
        )

        assertEquals("Lembrança lacrada de 12 de mai.", lockedDesc)
        assertFalse(lockedDesc.contains("silêncio"))
        assertFalse(lockedDesc.contains("Fixada"))
        assertFalse(lockedDesc.contains("favorita"))
        assertFalse(lockedDesc.contains("voltou"))
        assertFalse(lockedDesc.contains("café"))
    }

    @Test
    fun formatArchiveShortDateHandlesTimezonesLeapYearsAndNulls() {
        // Null instant safe check
        assertEquals("", formatArchiveShortDate(null, "UTC"))

        // Standard instant
        val standard = Instant.parse("2026-09-28T12:00:00Z")
        assertEquals("28 de set.", formatArchiveShortDate(standard, "UTC"))

        // Leap year: Feb 29
        val leapDate = Instant.parse("2024-02-29T12:00:00Z")
        assertEquals("29 de fev.", formatArchiveShortDate(leapDate, "UTC"))

        // Cross-midnight timezone shift: 2026-09-30T23:30:00Z
        val edgeDate = Instant.parse("2026-09-30T23:30:00Z")
        assertEquals("30 de set.", formatArchiveShortDate(edgeDate, "America/Sao_Paulo")) // UTC-3 -> 20:30 on 30th
        assertEquals("1 de out.", formatArchiveShortDate(edgeDate, "Asia/Tokyo")) // UTC+9 -> 08:30 on 1st

        // Corrupted / blank timezone fallback
        assertEquals("30 de set.", formatArchiveShortDate(edgeDate, "Corrupted/Zone"))
        assertEquals("30 de set.", formatArchiveShortDate(edgeDate, "   "))
        assertEquals("30 de set.", formatArchiveShortDate(edgeDate, null))
    }

    @Test
    fun archiveLockedSnippetSerenoAndCosmicPreserveFormatAndFailClosed() {
        val lockInstant = Instant.parse("2026-10-15T12:00:00Z")

        val serenoSnippet = archiveLockedSnippetSereno(lockInstant, "UTC")
        assertEquals("Lembrança lacrada · Abre em 15 de out.", serenoSnippet)

        val cosmicSnippet = archiveLockedSnippetCosmic(lockInstant, "UTC")
        assertEquals("🔒 Lembrança lacrada · Abre em 15 de out.", cosmicSnippet)

        // Null lock instant produces clean fallback without crashing
        val serenoNull = archiveLockedSnippetSereno(null, "UTC")
        assertEquals("Lembrança lacrada · Abre em ", serenoNull)

        val cosmicNull = archiveLockedSnippetCosmic(null, "UTC")
        assertEquals("🔒 Lembrança lacrada · Abre em ", cosmicNull)

        // Strict invariant check: never contains interpretive text
        assertFalse(serenoSnippet.contains("conteúdo"))
        assertFalse(cosmicSnippet.contains("conteúdo"))
    }

    @Test
    fun archiveSerenoDateSubtitleFormatsSingleAndMultipleReturnsFactual() {
        // Zero returns (default state)
        assertEquals("há 3 dias", archiveSerenoDateSubtitle("há 3 dias", 0))

        // Single return
        assertEquals("Ontem · Já voltou 1x", archiveSerenoDateSubtitle("Ontem", 1))

        // Multiple returns
        assertEquals("há 2 meses · Já voltou 5x", archiveSerenoDateSubtitle("há 2 meses", 5))

        // Large number of returns
        assertEquals("há 1 ano · Já voltou 42x", archiveSerenoDateSubtitle("há 1 ano", 42))

        // Defensive negative count
        assertEquals("Hoje", archiveSerenoDateSubtitle("Hoje", -1))
    }

    @Test
    fun filterAndSortArchiveEntriesCompositeFiltersWithMultiplePinnedAndFavorites() {
        // e1: Pinned and Favorite, 10 days ago
        val e1 = createEntry("e1", daysAgo = 10, isPinned = true, isFavorite = true)
        // e2: Pinned only, 5 days ago
        val e2 = createEntry("e2", daysAgo = 5, isPinned = true, isFavorite = false)
        // e3: Favorite only, 2 days ago
        val e3 = createEntry("e3", daysAgo = 2, isPinned = false, isFavorite = true)
        // e4: Regular, 1 day ago
        val e4 = createEntry("e4", daysAgo = 1, isPinned = false, isFavorite = false)
        // e5: Favorite only, 8 days ago
        val e5 = createEntry("e5", daysAgo = 8, isPinned = false, isFavorite = true)

        val allEntries = listOf(e1, e2, e3, e4, e5)

        // ALL filter: Pinned first (e2 [5d], then e1 [10d]), then unpinned (e4 [1d], e3 [2d], e5 [8d])
        val resultAll = filterAndSortArchiveEntries(allEntries, ArchiveFilter.ALL, "", null)
        assertEquals(listOf("e2", "e1", "e4", "e3", "e5"), resultAll.map { it.id })

        // PINNED filter: Only e2 and e1
        val resultPinned = filterAndSortArchiveEntries(allEntries, ArchiveFilter.PINNED, "", null)
        assertEquals(listOf("e2", "e1"), resultPinned.map { it.id })

        // FAVORITES filter: e1 (pinned favorite) first, then e3 (2d) and e5 (8d)
        val resultFavorites = filterAndSortArchiveEntries(allEntries, ArchiveFilter.FAVORITES, "", null)
        assertEquals(listOf("e1", "e3", "e5"), resultFavorites.map { it.id })
    }

    @Test
    fun temporalDistanceLeapYearBoundaryTransitions() {
        fun entryAt(instantStr: String): Entry =
            createEntry("test", daysAgo = 0).copy(
                originalCreatedAt = Instant.parse(instantStr),
                originalTimeZone = "UTC",
            )

        // Leap year 2024: Feb 29 to March 1 is 1 day (Ontem)
        val leapRefMarch1 = LocalDate.of(2024, 3, 1)
        val feb29Entry = entryAt("2024-02-29T12:00:00Z")
        assertEquals("Ontem", temporalDistance(feb29Entry, leapRefMarch1))

        // Leap year 2024: Feb 29 to March 2 is 2 days
        val leapRefMarch2 = LocalDate.of(2024, 3, 2)
        assertEquals("há 2 dias", temporalDistance(feb29Entry, leapRefMarch2))

        // Non-leap year 2025: Feb 28 to March 1 is 1 day (Ontem)
        val nonLeapRefMarch1 = LocalDate.of(2025, 3, 1)
        val feb28Entry = entryAt("2025-02-28T12:00:00Z")
        assertEquals("Ontem", temporalDistance(feb28Entry, nonLeapRefMarch1))

        // Non-leap year 2025: Feb 28 to March 2 is 2 days
        val nonLeapRefMarch2 = LocalDate.of(2025, 3, 2)
        assertEquals("há 2 dias", temporalDistance(feb28Entry, nonLeapRefMarch2))
    }

    @Test
    fun archiveToggleModeSemanticsAndActionLabelsContract() {
        assertEquals("Lista", archiveToggleModeLabel(ArchiveViewMode.LIST))
        assertEquals("Universo", archiveToggleModeLabel(ArchiveViewMode.UNIVERSE))

        // Selected state labels
        assertEquals("Modo Lista selecionado", archiveToggleModeActionLabel(ArchiveViewMode.LIST, isSelected = true))
        assertEquals("Modo Universo selecionado", archiveToggleModeActionLabel(ArchiveViewMode.UNIVERSE, isSelected = true))

        // Unselected / switch action labels
        assertEquals("Alternar para modo Lista", archiveToggleModeActionLabel(ArchiveViewMode.LIST, isSelected = false))
        assertEquals("Alternar para modo Universo", archiveToggleModeActionLabel(ArchiveViewMode.UNIVERSE, isSelected = false))
    }

    @Test
    fun archiveEmptyStateMessageContract() {
        // Blank search terms fall back to default section message
        assertEquals("Nenhuma lembrança nesta seção.", archiveEmptyStateMessage(""))
        assertEquals("Nenhuma lembrança nesta seção.", archiveEmptyStateMessage("   "))
        assertEquals("Nenhuma lembrança nesta seção.", archiveEmptyStateMessage("\t\n"))

        // Non-blank search terms indicate search result empty message
        assertEquals("Nenhuma lembrança encontrada para esta busca.", archiveEmptyStateMessage("palavra"))
        assertEquals("Nenhuma lembrança encontrada para esta busca.", archiveEmptyStateMessage("  fio  "))
    }

    @Test
    fun archiveUniverseBannerAndCountCopyContract() {
        assertEquals("Seu universo", archiveUniverseBannerTitle())
        assertEquals("0 fios guardados", archiveUniverseFiosCount(0))
        assertEquals("1 fios guardados", archiveUniverseFiosCount(1))
        assertEquals("2 fios guardados", archiveUniverseFiosCount(2))
        assertEquals("42 fios guardados", archiveUniverseFiosCount(42))
        assertEquals("1000 fios guardados", archiveUniverseFiosCount(1000))
    }

    @Test
    fun archiveStaticCopyAndAccessibilitySemanticsContract() {
        assertEquals("Arquivo", archiveScreenTitle())
        assertEquals("Tela Arquivo", archiveScreenDescription())
        assertEquals("Buscar nas suas palavras...", archiveSearchPlaceholder())
        assertEquals("Limpar busca", archiveSearchClearDescription())
        assertEquals("O Arquivo não pôde ser aberto com segurança. Nada foi apagado.", archiveErrorExplanation())
        assertEquals("Abrir lembrança", archiveRowOpenLabel())
    }

    @Test
    fun filterAndSortArchiveEntriesReturnedFilterZeroVsNullInteraction() {
        // e1: returnCount = 0, lastReturnedAt = null -> excluded
        val e1 = createEntry("e1", daysAgo = 1, returnCount = 0, lastReturnedAt = null)
        // e2: returnCount = 0, lastReturnedAt = null, isPinned = true -> excluded even though pinned
        val e2 = createEntry("e2", daysAgo = 2, returnCount = 0, lastReturnedAt = null, isPinned = true)
        // e3: returnCount = 0, but lastReturnedAt != null -> included (returned)
        val e3 = createEntry("e3", daysAgo = 8, returnCount = 0, lastReturnedAt = baseInstant.minusSeconds(86400 * 2))
        // e4: returnCount = 1, lastReturnedAt = null -> included (returned)
        val e4 = createEntry("e4", daysAgo = 4, returnCount = 1, lastReturnedAt = null)
        // e5: returnCount = 5, lastReturnedAt != null, isPinned = true -> included and pinned to top
        val e5 = createEntry("e5", daysAgo = 10, returnCount = 5, lastReturnedAt = baseInstant, isPinned = true)

        val result = filterAndSortArchiveEntries(
            entries = listOf(e1, e2, e3, e4, e5),
            filter = ArchiveFilter.RETURNED,
            searchTerms = "",
            matchingIds = null,
        )

        // e5 (pinned) first; then e4 (4 days ago) before e3 (8 days ago); e1 and e2 excluded
        assertEquals(listOf("e5", "e4", "e3"), result.map { it.id })
    }

    @Test
    fun archiveScreenTestTagsContract() {
        assertEquals("fio-archive-delete-dialog", archiveDeleteDialogTestTag())
        assertEquals("fio-archive-delete-confirm", archiveDeleteConfirmTestTag())
        assertEquals("fio-archive-delete-dismiss", archiveDeleteDismissTestTag())
        assertEquals("fio-archive-toggle-list", archiveToggleListTestTag())
        assertEquals("fio-archive-toggle-universe", archiveToggleUniverseTestTag())
        assertEquals("fio-archive-filter-all", archiveFilterChipTestTag(ArchiveFilter.ALL))
        assertEquals("fio-archive-filter-pinned", archiveFilterChipTestTag(ArchiveFilter.PINNED))
        assertEquals("fio-archive-filter-favorites", archiveFilterChipTestTag(ArchiveFilter.FAVORITES))
        assertEquals("fio-archive-filter-returned", archiveFilterChipTestTag(ArchiveFilter.RETURNED))
        assertEquals("fio-archive-filter-custom", archiveFilterChipTestTag("CUSTOM"))
        assertEquals("fio-archive-search-field", archiveSearchFieldTestTag())
        assertEquals("fio-archive-search-clear", archiveSearchClearTestTag())
        assertEquals("fio-archive-entry-abc-123", archiveEntryRowTestTag("abc-123"))
    }

    @Test
    fun archiveToggleModeActionLabelsContract() {
        assertEquals("Lista", archiveToggleModeLabel(ArchiveViewMode.LIST))
        assertEquals("Universo", archiveToggleModeLabel(ArchiveViewMode.UNIVERSE))

        assertEquals("Modo Lista selecionado", archiveToggleModeActionLabel(ArchiveViewMode.LIST, isSelected = true))
        assertEquals("Alternar para modo Lista", archiveToggleModeActionLabel(ArchiveViewMode.LIST, isSelected = false))

        assertEquals("Modo Universo selecionado", archiveToggleModeActionLabel(ArchiveViewMode.UNIVERSE, isSelected = true))
        assertEquals("Alternar para modo Universo", archiveToggleModeActionLabel(ArchiveViewMode.UNIVERSE, isSelected = false))
    }

    @Test
    fun archiveFilterEnumLabelsAndValuesContract() {
        assertEquals("Todas", ArchiveFilter.ALL.label)
        assertEquals("📌 Fixadas", ArchiveFilter.PINNED.label)
        assertEquals("★ Favoritas", ArchiveFilter.FAVORITES.label)
        assertEquals("Retornadas", ArchiveFilter.RETURNED.label)
        assertEquals(4, ArchiveFilter.values().size)
    }

    @Test
    fun archiveEntryCardDescriptionTalkBackContract() {
        val lockedDesc = archiveEntryCardDescription(
            title = "28 de setembro",
            snippet = "Texto escondido",
            isLocked = true,
            isPinned = false,
            isFavorite = false,
            returnedCount = 0,
        )
        assertEquals("Lembrança lacrada de 28 de setembro", lockedDesc)

        val fullDesc = archiveEntryCardDescription(
            title = "28 de setembro",
            snippet = "Manhã de chuva na janela.",
            isLocked = false,
            isPinned = true,
            isFavorite = true,
            returnedCount = 3,
        )
        assertTrue(fullDesc.contains("Abrir lembrança de 28 de setembro para ler ou editar."))
        assertTrue(fullDesc.contains("Fixada no topo."))
        assertTrue(fullDesc.contains("Marcada como favorita."))
        assertTrue(fullDesc.contains("Manhã de chuva na janela."))
        assertTrue(fullDesc.contains(". Já voltou 3 vez(es)"))
    }

    @Test
    fun temporalDistanceFormattingBoundariesContract() {
        val refDate = LocalDate.of(2026, 9, 28)

        // Today (0 days)
        val eToday = createEntry("today", daysAgo = 0)
        assertEquals("Hoje", temporalDistance(eToday, refDate))

        // Yesterday (1 day)
        val eYesterday = createEntry("yesterday", daysAgo = 1)
        assertEquals("Ontem", temporalDistance(eYesterday, refDate))

        // Days range (2 to 29 days)
        val e2Days = createEntry("2days", daysAgo = 2)
        assertEquals("há 2 dias", temporalDistance(e2Days, refDate))

        val e15Days = createEntry("15days", daysAgo = 15)
        assertEquals("há 15 dias", temporalDistance(e15Days, refDate))

        val e29Days = createEntry("29days", daysAgo = 29)
        assertEquals("há 29 dias", temporalDistance(e29Days, refDate))

        // Months range (30 to 364 days)
        val e30Days = createEntry("30days", daysAgo = 30)
        assertEquals("há 1 mês", temporalDistance(e30Days, refDate))

        val e59Days = createEntry("59days", daysAgo = 59)
        assertEquals("há 1 mês", temporalDistance(e59Days, refDate))

        val e60Days = createEntry("60days", daysAgo = 60)
        assertEquals("há 2 meses", temporalDistance(e60Days, refDate))

        // Years range (365+ days)
        val e365Days = createEntry("365days", daysAgo = 365)
        assertEquals("há 1 ano", temporalDistance(e365Days, refDate))

        val e730Days = createEntry("730days", daysAgo = 730)
        assertEquals("há 2 anos", temporalDistance(e730Days, refDate))
    }
}

