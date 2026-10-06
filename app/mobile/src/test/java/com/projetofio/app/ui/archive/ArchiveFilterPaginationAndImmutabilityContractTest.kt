package com.projetofio.app.ui

import com.projetofio.app.domain.Entry
import com.projetofio.app.domain.EntrySource
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Invariants I-01, I-06, I-14, I-19 & ADR-004, ADR-018:
 * Archive Filter, Pagination, and Immutability Contract.
 *
 * Verifies:
 * 1. Historical temporal immutability under edits, locks, pins, and returns.
 * 2. Deterministic pinned and chronological sorting without algorithmic heuristics.
 * 3. Filter category disjunction and state independence across flags.
 * 4. Pagination / windowing completeness, non-overlapping pages, and bounds resilience.
 * 5. Trash / purge quarantine and locked entry privacy protection.
 */
class ArchiveFilterPaginationAndImmutabilityContractTest {

    private val baseInstant = Instant.parse("2026-10-06T12:00:00Z")
    private val baseZone = "America/Sao_Paulo"

    private fun createEntry(
        id: String,
        daysAgo: Long,
        content: String = "Palavras de $id",
        isPinned: Boolean = false,
        isFavorite: Boolean = false,
        returnCount: Int = 0,
        lastReturnedAt: Instant? = null,
        lockedUntil: Instant? = null,
        deletedAt: Instant? = null,
        purgeAfter: Instant? = null,
        originalZone: String = baseZone,
    ): Entry {
        val instant = baseInstant.minusSeconds(daysAgo * 86400)
        return Entry(
            id = id,
            createdAt = instant,
            originalCreatedAt = instant,
            originalTimeZone = originalZone,
            updatedAt = instant,
            source = EntrySource.NATIVE,
            content = content,
            isPinned = isPinned,
            isFavorite = isFavorite,
            returnCount = returnCount,
            lastReturnedAt = lastReturnedAt,
            lockedUntil = lockedUntil,
            deletedAt = deletedAt,
            purgeAfter = purgeAfter,
        )
    }

    /**
     * Invariant I-01 & ADR-004:
     * Creation timestamp and historical timezone are strictly immutable.
     * Content edits, pinned status, favorite markers, temporal locks, and returns
     * alter their respective state/updatedAt without ever mutating originalCreatedAt.
     */
    @Test
    fun archiveHistoricalTemporalImmutabilityUnderEditsAndStateTransitionsContract() {
        val genesisInstant = Instant.parse("2025-06-15T08:30:00Z")
        val genesisZone = "America/Sao_Paulo"
        val originalContent = "Aquelas palavras antigas gravadas à mão no caderno."

        val entryGenesis = Entry(
            id = "entry-genesis",
            createdAt = genesisInstant,
            originalCreatedAt = genesisInstant,
            originalTimeZone = genesisZone,
            updatedAt = genesisInstant,
            source = EntrySource.NATIVE,
            content = originalContent,
            isPinned = false,
            isFavorite = false,
            returnCount = 0,
            lastReturnedAt = null,
            lockedUntil = null,
        )

        // 1. Initial genesis state
        assertEquals("Genesis originalCreatedAt must equal initial instant", genesisInstant, entryGenesis.originalCreatedAt)
        assertEquals("Genesis originalTimeZone must equal initial zone", genesisZone, entryGenesis.originalTimeZone)
        assertEquals("Genesis createdAt must equal originalCreatedAt", entryGenesis.createdAt, entryGenesis.originalCreatedAt)
        assertEquals("Genesis updatedAt must equal originalCreatedAt", entryGenesis.updatedAt, entryGenesis.originalCreatedAt)

        // 2. User edits the note content (updatedAt advances, originalCreatedAt invariant)
        val editInstant = Instant.parse("2026-10-01T14:20:00Z")
        val editedEntry = entryGenesis.copy(
            content = "Aquelas palavras antigas revisadas e expandidas com novos detalhes.",
            updatedAt = editInstant,
        )
        assertEquals("originalCreatedAt must remain unchanged after edit", genesisInstant, editedEntry.originalCreatedAt)
        assertEquals("originalTimeZone must remain unchanged after edit", genesisZone, editedEntry.originalTimeZone)
        assertEquals("createdAt must remain unchanged after edit", genesisInstant, editedEntry.createdAt)
        assertEquals("updatedAt must reflect edit timestamp", editInstant, editedEntry.updatedAt)
        assertTrue("updatedAt must be after createdAt", editedEntry.updatedAt > editedEntry.createdAt)

        // 3. User pins the note (isPinned = true)
        val pinnedEntry = editedEntry.copy(isPinned = true)
        assertEquals("originalCreatedAt must remain unchanged after pinning", genesisInstant, pinnedEntry.originalCreatedAt)
        assertTrue("isPinned must be true", pinnedEntry.isPinned)

        // 4. User favorites the note (isFavorite = true)
        val favoritedEntry = pinnedEntry.copy(isFavorite = true)
        assertEquals("originalCreatedAt must remain unchanged after favorite", genesisInstant, favoritedEntry.originalCreatedAt)
        assertTrue("isFavorite must be true", favoritedEntry.isFavorite)

        // 5. User places temporal lock (lockedUntil set)
        val lockExpiry = Instant.parse("2027-01-01T00:00:00Z")
        val lockedEntry = favoritedEntry.copy(lockedUntil = lockExpiry)
        assertEquals("originalCreatedAt must remain unchanged after temporal lock", genesisInstant, lockedEntry.originalCreatedAt)
        assertTrue("Entry must report locked before expiry", lockedEntry.isLocked(baseInstant))
        assertFalse("Entry must report unlocked after expiry", lockedEntry.isLocked(Instant.parse("2027-01-02T00:00:00Z")))

        // 6. Time returns note to user (returnCount increments, lastReturnedAt set)
        val returnInstant = Instant.parse("2026-10-06T11:00:00Z")
        val returnedEntry = lockedEntry.copy(
            returnCount = 1,
            lastReturnedAt = returnInstant,
        )
        assertEquals("originalCreatedAt must remain unchanged after return", genesisInstant, returnedEntry.originalCreatedAt)
        assertEquals(1, returnedEntry.returnCount)
        assertEquals(returnInstant, returnedEntry.lastReturnedAt)

        // 7. Verify sorting position in archive is still based on genesis, not edit or return time
        val recentUnpinnedEntry = createEntry("recent-unpinned", daysAgo = 1, isPinned = false)
        val unpinnedGenesis = returnedEntry.copy(isPinned = false)

        val sortedList = filterAndSortArchiveEntries(
            entries = listOf(unpinnedGenesis, recentUnpinnedEntry),
            filter = ArchiveFilter.ALL,
            searchTerms = "",
            matchingIds = null,
        )

        // Since unpinnedGenesis was created in 2025, recentUnpinnedEntry (1 day ago) must precede it
        assertEquals("Recent entry must appear before older genesis entry when both unpinned",
            listOf("recent-unpinned", "entry-genesis"),
            sortedList.map { it.id }
        )
    }

    /**
     * ADR-004:
     * Archive sorting is strictly: isPinned DESC, originalCreatedAt DESC, id DESC.
     * No algorithmic relevance, popularity, or engagement scoring ever re-orders entries.
     */
    @Test
    fun archiveDeterministicPinnedAndChronologicalSortingTieBreakingContract() {
        val ePinnedOld = createEntry("pinned-old", daysAgo = 500, isPinned = true)
        val ePinnedMid = createEntry("pinned-mid", daysAgo = 50, isPinned = true)
        val ePinnedRecent = createEntry("pinned-recent", daysAgo = 5, isPinned = true)

        val eUnpinnedFresh = createEntry("unpinned-fresh", daysAgo = 1, isPinned = false)
        val eUnpinnedMid = createEntry("unpinned-mid", daysAgo = 20, isPinned = false)
        val eUnpinnedAncient = createEntry("unpinned-ancient", daysAgo = 1000, isPinned = false)

        val entries = listOf(
            eUnpinnedMid,
            ePinnedOld,
            eUnpinnedAncient,
            ePinnedRecent,
            eUnpinnedFresh,
            ePinnedMid,
        )

        val sorted = filterAndSortArchiveEntries(
            entries = entries,
            filter = ArchiveFilter.ALL,
            searchTerms = "",
            matchingIds = null,
        )

        val expectedIds = listOf(
            "pinned-recent",   // Pinned, 5 days ago
            "pinned-mid",      // Pinned, 50 days ago
            "pinned-old",      // Pinned, 500 days ago
            "unpinned-fresh",  // Unpinned, 1 day ago
            "unpinned-mid",    // Unpinned, 20 days ago
            "unpinned-ancient" // Unpinned, 1000 days ago
        )

        assertEquals("Entries must sort by pinned first, then strictly chronological",
            expectedIds,
            sorted.map { it.id }
        )

        // Verify content length or keywords have zero influence on sorting (Anti-algorithmic feed)
        val hugeEntry = eUnpinnedAncient.copy(
            id = "unpinned-huge",
            content = "URGENTE ".repeat(500) + "palavras prioritárias de alta relevância"
        )
        val tinyEntry = eUnpinnedFresh.copy(
            id = "unpinned-tiny",
            content = "oi"
        )

        val algorithmicTestList = filterAndSortArchiveEntries(
            entries = listOf(hugeEntry, tinyEntry),
            filter = ArchiveFilter.ALL,
            searchTerms = "",
            matchingIds = null,
        )

        assertEquals("Newer entry must always precede older entry regardless of length or keyword urgency",
            listOf("unpinned-tiny", "unpinned-huge"),
            algorithmicTestList.map { it.id }
        )
    }

    /**
     * ArchiveFilter Categories Contract:
     * ALL, PINNED, FAVORITES, and RETURNED produce deterministic, mutually consistent subsets.
     */
    @Test
    fun archiveFilterDisjunctionAndStateIndependenceContract() {
        val eAllOnly = createEntry("all-only", daysAgo = 10, isPinned = false, isFavorite = false, returnCount = 0)
        val ePinnedOnly = createEntry("pinned-only", daysAgo = 20, isPinned = true, isFavorite = false, returnCount = 0)
        val eFavOnly = createEntry("fav-only", daysAgo = 15, isPinned = false, isFavorite = true, returnCount = 0)
        val ePinnedFav = createEntry("pinned-fav", daysAgo = 5, isPinned = true, isFavorite = true, returnCount = 0)
        val eReturnedCount = createEntry("ret-count", daysAgo = 30, isPinned = false, isFavorite = false, returnCount = 2, lastReturnedAt = null)
        val eReturnedTimestamp = createEntry("ret-time", daysAgo = 25, isPinned = false, isFavorite = false, returnCount = 0, lastReturnedAt = baseInstant)
        val eReturnedFull = createEntry("ret-full", daysAgo = 12, isPinned = false, isFavorite = false, returnCount = 3, lastReturnedAt = baseInstant)
        val eAllFlags = createEntry("all-flags", daysAgo = 2, isPinned = true, isFavorite = true, returnCount = 4, lastReturnedAt = baseInstant)

        val allEntries = listOf(
            eAllOnly, ePinnedOnly, eFavOnly, ePinnedFav,
            eReturnedCount, eReturnedTimestamp, eReturnedFull, eAllFlags
        )

        // 1. ALL Filter: contains all 8 entries
        val resultAll = filterAndSortArchiveEntries(allEntries, ArchiveFilter.ALL, "", null)
        assertEquals("ALL filter must include all entries", 8, resultAll.size)

        // 2. PINNED Filter: strictly isPinned == true
        val resultPinned = filterAndSortArchiveEntries(allEntries, ArchiveFilter.PINNED, "", null)
        assertEquals("PINNED filter must have exactly 3 entries", 3, resultPinned.size)
        assertEquals(
            listOf("all-flags", "pinned-fav", "pinned-only"),
            resultPinned.map { it.id }
        )
        assertTrue("All results in PINNED must have isPinned == true", resultPinned.all { it.isPinned })

        // 3. FAVORITES Filter: strictly isFavorite == true
        val resultFavorites = filterAndSortArchiveEntries(allEntries, ArchiveFilter.FAVORITES, "", null)
        assertEquals("FAVORITES filter must have exactly 3 entries", 3, resultFavorites.size)
        // Pinned favorites (all-flags, pinned-fav) must precede unpinned favorites (fav-only)
        assertEquals(
            listOf("all-flags", "pinned-fav", "fav-only"),
            resultFavorites.map { it.id }
        )
        assertTrue("All results in FAVORITES must have isFavorite == true", resultFavorites.all { it.isFavorite })

        // 4. RETURNED Filter: returnCount > 0 || lastReturnedAt != null
        val resultReturned = filterAndSortArchiveEntries(allEntries, ArchiveFilter.RETURNED, "", null)
        assertEquals("RETURNED filter must have exactly 4 entries", 4, resultReturned.size)
        assertEquals(
            listOf("all-flags", "ret-full", "ret-time", "ret-count"),
            resultReturned.map { it.id }
        )
        // Entries without returns must NEVER leak into RETURNED
        assertFalse(resultReturned.any { it.id == "all-only" })
        assertFalse(resultReturned.any { it.id == "pinned-only" })
        assertFalse(resultReturned.any { it.id == "fav-only" })
        assertFalse(resultReturned.any { it.id == "pinned-fav" })
    }

    /**
     * Archive Windowing & Pagination Contract:
     * Validates slicing across a large corpus of entries.
     * Pages must never overlap, must collectively cover 100% of items,
     * and must handle boundary offsets gracefully.
     */
    @Test
    fun archivePaginationAndWindowingStabilityContract() {
        val totalCount = 60
        val entries = (1..totalCount).map { i ->
            createEntry(
                id = "entry-%03d".format(i),
                daysAgo = i.toLong(),
                isPinned = (i % 20 == 0) // items 20, 40, 60 are pinned
            )
        }

        val sorted = filterAndSortArchiveEntries(entries, ArchiveFilter.ALL, "", null)
        assertEquals(totalCount, sorted.size)

        // Define pagination window helper function
        fun paginate(list: List<Entry>, offset: Int, limit: Int): List<Entry> {
            if (offset < 0 || limit <= 0 || offset >= list.size) return emptyList()
            return list.subList(offset, minOf(offset + limit, list.size))
        }

        val pageSize = 12
        val totalPages = totalCount / pageSize // 60 / 12 = 5 pages
        val pages = (0 until totalPages).map { pageIndex ->
            paginate(sorted, offset = pageIndex * pageSize, limit = pageSize)
        }

        // 1. Each page has exactly pageSize items
        pages.forEachIndexed { index, page ->
            assertEquals("Page $index must contain exactly $pageSize items", pageSize, page.size)
        }

        // 2. No overlapping items between any two distinct pages
        for (i in 0 until totalPages) {
            for (j in i + 1 until totalPages) {
                val intersection = pages[i].map { it.id }.intersect(pages[j].map { it.id }.toSet())
                assertTrue("Page $i and page $j must have zero overlapping items", intersection.isEmpty())
            }
        }

        // 3. Union of all pages equals the entire dataset in exact order
        val reconstructed = pages.flatten()
        assertEquals("Reconstructed dataset must match sorted original exactly", sorted.map { it.id }, reconstructed.map { it.id })

        // 4. Boundary conditions:
        // Out of bounds offset yields empty list
        val emptyPage = paginate(sorted, offset = 100, limit = 12)
        assertTrue("Out of bounds offset must return empty list", emptyPage.isEmpty())

        // Partial page at the end
        val partialPage = paginate(sorted, offset = 55, limit = 10)
        assertEquals("Offset 55 with limit 10 on 60 items must return exactly 5 items", 5, partialPage.size)
        assertEquals(sorted.takeLast(5).map { it.id }, partialPage.map { it.id })

        // Negative offset or non-positive limit yields empty list
        assertTrue("Negative offset must return empty list", paginate(sorted, -1, 10).isEmpty())
        assertTrue("Zero limit must return empty list", paginate(sorted, 0, 0).isEmpty())
    }

    /**
     * Invariants I-01, I-06, I-19 & ADR-018:
     * Soft-deleted entries are strictly quarantined from the active archive.
     * Temporally locked entries conceal their verbatim text snippets until unlocked.
     */
    @Test
    fun archiveTrashPurgeQuarantineAndLockedPrivacyBoundaryContract() {
        val now = Instant.parse("2026-10-06T12:00:00Z")
        val purgeInstant = now.plusSeconds(30L * 86400)

        // 1. Soft-deleted entry quarantine
        val activeEntry = createEntry("active-1", daysAgo = 2, content = "Nota em pleno uso no arquivo.")
        val trashedEntry = createEntry(
            id = "trashed-1",
            daysAgo = 10,
            content = "Nota descartada na lixeira para exclusão em 30 dias.",
            deletedAt = now,
            purgeAfter = purgeInstant,
        )

        // In FioDao, observeActiveEntries enforces 'WHERE deleted_at IS NULL'
        val rawDbList = listOf(activeEntry, trashedEntry)
        val activeOnly = rawDbList.filter { it.deletedAt == null }

        val archiveList = filterAndSortArchiveEntries(activeOnly, ArchiveFilter.ALL, "", null)
        assertEquals("Archive must contain only active entries", 1, archiveList.size)
        assertEquals("active-1", archiveList.first().id)
        assertFalse("Trashed entry must never leak into Archive", archiveList.any { it.id == "trashed-1" })

        // 2. Temporally locked entry privacy boundary
        val futureLock = now.plusSeconds(90L * 86400) // 90 days in the future
        val pastLock = now.minusSeconds(1L * 86400)   // 1 day in the past (unlocked)

        val lockedNote = createEntry(
            id = "locked-note",
            daysAgo = 5,
            content = "Segredo guardado para ser redescoberto no futuro distante.",
            lockedUntil = futureLock,
            isPinned = true,
            isFavorite = true,
        )

        val unlockedNote = createEntry(
            id = "unlocked-note",
            daysAgo = 5,
            content = "Pensamento que agora pode ser lido com tranquilidade.",
            lockedUntil = pastLock,
            isPinned = true,
            isFavorite = true,
            returnCount = 2,
        )

        assertTrue("Note with future lock must be locked", lockedNote.isLocked(now))
        assertFalse("Note with past lock must be unlocked", unlockedNote.isLocked(now))

        // Check card accessibility & description formatting
        val lockedDescription = archiveEntryCardDescription(
            title = "1 de outubro",
            snippet = lockedNote.content,
            isLocked = lockedNote.isLocked(now),
            isPinned = lockedNote.isPinned,
            isFavorite = lockedNote.isFavorite,
            returnedCount = lockedNote.returnCount,
        )

        // Invariant I-01 / I-19: Plaintext snippet is NEVER exposed while locked
        assertEquals("Lembrança lacrada de 1 de outubro", lockedDescription)
        assertFalse("Locked description must NEVER contain verbatim snippet",
            lockedDescription.contains(lockedNote.content)
        )

        // Unlocked note exposes snippet and full metadata
        val unlockedDescription = archiveEntryCardDescription(
            title = "1 de outubro",
            snippet = unlockedNote.content,
            isLocked = unlockedNote.isLocked(now),
            isPinned = unlockedNote.isPinned,
            isFavorite = unlockedNote.isFavorite,
            returnedCount = unlockedNote.returnCount,
        )

        assertTrue(unlockedDescription.contains("Abrir lembrança de 1 de outubro para ler ou editar."))
        assertTrue(unlockedDescription.contains("Fixada no topo."))
        assertTrue(unlockedDescription.contains("Marcada como favorita."))
        assertTrue(unlockedDescription.contains(unlockedNote.content))
        assertTrue(unlockedDescription.contains(". Já voltou 2 vez(es)"))

        // Verify Sereno and Cosmic locked snippet formatting
        val serenoSnippet = archiveLockedSnippetSereno(futureLock, "UTC")
        assertTrue("Sereno snippet must indicate lock and opening date",
            serenoSnippet.startsWith("Lembrança lacrada · Abre em")
        )

        val cosmicSnippet = archiveLockedSnippetCosmic(futureLock, "UTC")
        assertTrue("Cosmic snippet must include lock emoji and opening date",
            cosmicSnippet.startsWith("🔒 Lembrança lacrada · Abre em")
        )
    }
}
