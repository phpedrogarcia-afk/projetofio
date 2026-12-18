package com.projetofio.app.application

import com.projetofio.app.domain.ContentFormat
import com.projetofio.app.domain.Entry
import com.projetofio.app.domain.EntrySource
import com.projetofio.app.domain.ReturnAttempt
import com.projetofio.app.domain.ReturnMode
import com.projetofio.app.domain.SearchExecutionSettings
import com.projetofio.app.domain.SearchQuery
import com.projetofio.app.domain.SearchRepository
import com.projetofio.app.domain.SealedSearchBehavior
import com.projetofio.app.domain.SharedTextIngress
import com.projetofio.app.search.LocalSearchService
import com.projetofio.app.ui.ArchiveFilter
import com.projetofio.app.ui.filterAndSortArchiveEntries
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Regression tests for real defects fixed in FIO-ASCENSION:
 * 1. Privacy-safe ACTION_SEND text ingress (non-destructive merge, NUL sanitization, cap).
 * 2. LocalSearchService full-corpus totalMatched and sealedCount accuracy past maxResults.
 * 3. LocalSearchService deterministic clock injection for lock/expiry boundaries.
 * 4. ArchiveFilter + active search composition (category filters respected during search).
 */
class SharedTextIngressAndSearchAccuracyTest {

    private val fixedNow = Instant.parse("2026-10-18T12:00:00Z")
    private val fixedClock = Clock.fixed(fixedNow, ZoneOffset.UTC)

    private fun entry(
        id: String,
        content: String,
        daysAgo: Long = 1,
        isPinned: Boolean = false,
        isFavorite: Boolean = false,
        returnCount: Int = 0,
        lockedUntil: Instant? = null,
        expiresAt: Instant? = null,
    ): Entry {
        val instant = fixedNow.minusSeconds(daysAgo * 86_400L)
        return Entry(
            id = id,
            createdAt = instant,
            originalCreatedAt = instant,
            originalTimeZone = "UTC",
            updatedAt = instant,
            source = EntrySource.NATIVE,
            content = content,
            contentFormat = ContentFormat.PLAIN_TEXT,
            returnMode = ReturnMode.ELIGIBLE,
            isPinned = isPinned,
            isFavorite = isFavorite,
            returnCount = returnCount,
            lockedUntil = lockedUntil,
            expiresAt = expiresAt,
        )
    }

    @Test
    fun sharedTextIngressPreservesWordsStripsNulCapsLengthAndAvoidsSubjectDuplication() {
        assertNull(SharedTextIngress.mergeSharedTextIntoDraft("", "   \n\t  "))
        assertNull(SharedTextIngress.mergeSharedTextIntoDraft("existing", null, null))

        // Preserves words verbatim, strips NUL defensively
        assertEquals(
            "Frase exata com acentuação: coração.",
            SharedTextIngress.mergeSharedTextIntoDraft("", "Frase exata\u0000 com acentuação: coração."),
        )

        // Subject included once unless text already starts with subject
        assertEquals(
            "Carta\nCorpo da carta",
            SharedTextIngress.mergeSharedTextIntoDraft("", "Corpo da carta", "Carta"),
        )
        assertEquals(
            "Carta de outono\nCorpo",
            SharedTextIngress.mergeSharedTextIntoDraft("", "Carta de outono\nCorpo", "Carta de outono"),
        )

        // Non-destructive append when user already has an unsaved draft
        assertEquals(
            "Meu pensamento atual\n\nTrecho externo",
            SharedTextIngress.mergeSharedTextIntoDraft("Meu pensamento atual   ", "Trecho externo"),
        )

        // Bounded max length protects against OOM payloads
        val huge = "a".repeat(300)
        assertEquals(100, SharedTextIngress.mergeSharedTextIntoDraft("", huge, maxChars = 100)?.length)
    }

    @Test
    fun localSearchRespectsEarlyExitCapWhileCountingSealedEntriesEncountered() = runBlocking {
        val entries = listOf(
            entry("e1-locked", "Café guardado no cofre futuro", daysAgo = 1, lockedUntil = fixedNow.plusSeconds(3600)),
            entry("e2", "Café da manhã na serra", daysAgo = 2),
            entry("e3-sealed", "Café selado por flag", daysAgo = 3),
            entry("e4", "Café expresso na tarde", daysAgo = 4),
            entry("e5", "Outro café de domingo", daysAgo = 5),
        )
        val repo = object : SearchRepository {
            override suspend fun loadSearchableEntries(): List<Entry> = entries
            override suspend fun loadReturnHistory(): List<ReturnAttempt> = emptyList()
        }
        val service = LocalSearchService(
            repository = repo,
            isSealed = { it == "e3-sealed" },
            clock = fixedClock,
        )

        // maxResults = 2 exits early at 2 hits while preserving sealed entries encountered before the cap
        val result = service.search(
            query = SearchQuery(terms = "cafe", maxResults = 2),
            settings = SearchExecutionSettings(sealedBehavior = SealedSearchBehavior.COUNT_ONLY),
        )

        assertEquals(listOf("e2", "e4"), result.hits.map { it.entry.id })
        assertEquals(2, result.totalMatched)
        assertEquals(2, result.sealedCount)
    }

    @Test
    fun localSearchUsesInjectedClockForLockAndExpiryBoundaries() = runBlocking {
        val unlockAt = Instant.parse("2026-10-18T12:00:00Z")
        val expireAt = Instant.parse("2026-10-18T12:00:00Z")
        val entries = listOf(
            entry("locked-edge", "Semente do tempo", lockedUntil = unlockAt),
            entry("expired-edge", "Semente efêmera", expiresAt = expireAt),
        )
        val repo = object : SearchRepository {
            override suspend fun loadSearchableEntries(): List<Entry> = entries
            override suspend fun loadReturnHistory(): List<ReturnAttempt> = emptyList()
        }

        // 1 second BEFORE unlockAt/expireAt: locked-edge is locked (sealedCount=1), expired-edge is still active (hit=1)
        val beforeService = LocalSearchService(repo, clock = Clock.fixed(unlockAt.minusSeconds(1), ZoneOffset.UTC))
        val beforeResult = beforeService.search(SearchQuery(terms = "semente"))
        assertEquals(listOf("expired-edge"), beforeResult.hits.map { it.entry.id })
        assertEquals(1, beforeResult.sealedCount)

        // 1 second AFTER unlockAt/expireAt: locked-edge is unlocked (hit=1), expired-edge is expired (excluded, sealedCount=0)
        val afterService = LocalSearchService(repo, clock = Clock.fixed(unlockAt.plusSeconds(1), ZoneOffset.UTC))
        val afterResult = afterService.search(SearchQuery(terms = "semente"))
        assertEquals(listOf("locked-edge"), afterResult.hits.map { it.entry.id })
        assertEquals(0, afterResult.sealedCount)
    }

    @Test
    fun archiveFilterAndSearchComposeSimultaneouslyWithoutDroppingCategoryFilter() {
        val favMatch = entry("fav-match", "Café", daysAgo = 2, isFavorite = true)
        val plainMatch = entry("plain-match", "Café", daysAgo = 1, isFavorite = false)
        val favNonMatch = entry("fav-nonmatch", "Chá", daysAgo = 3, isFavorite = true)
        val pinnedMatch = entry("pinned-match", "Café", daysAgo = 4, isPinned = true, returnCount = 1)

        val all = listOf(favMatch, plainMatch, favNonMatch, pinnedMatch)
        val matchingIds = setOf("fav-match", "plain-match", "pinned-match")

        assertEquals(
            listOf("pinned-match", "plain-match", "fav-match"),
            filterAndSortArchiveEntries(all, ArchiveFilter.ALL, "cafe", matchingIds).map { it.id },
        )
        assertEquals(
            listOf("fav-match"),
            filterAndSortArchiveEntries(all, ArchiveFilter.FAVORITES, "cafe", matchingIds).map { it.id },
        )
        assertEquals(
            listOf("pinned-match"),
            filterAndSortArchiveEntries(all, ArchiveFilter.PINNED, "cafe", matchingIds).map { it.id },
        )
        assertEquals(
            listOf("pinned-match"),
            filterAndSortArchiveEntries(all, ArchiveFilter.RETURNED, "cafe", matchingIds).map { it.id },
        )
    }
}
