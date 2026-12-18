package com.projetofio.app.search

import com.projetofio.app.domain.ReturnAttempt
import com.projetofio.app.domain.ReturnState
import com.projetofio.app.domain.ReturnedFilter
import com.projetofio.app.domain.SearchExecutionSettings
import com.projetofio.app.domain.SearchHit
import com.projetofio.app.domain.SearchQuery
import com.projetofio.app.domain.SearchRepository
import com.projetofio.app.domain.SearchResult
import com.projetofio.app.domain.SearchScope
import com.projetofio.app.domain.SearchService
import com.projetofio.app.domain.SealedSearchBehavior
import java.time.Clock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Lexical baseline: decrypt-and-scan on demand (Option A).
 *
 * Privacy contracts (SEARCH-PRIVACY-ARCHITECTURE.md):
 * - Decrypted content lives only in memory for the duration of this call.
 * - Nothing (queries, tokens, scores, snippets) is persisted or logged.
 * - Sealed entries never contribute content to results.
 *
 * Failure contract: if anything throws, the caller gets no partial data —
 * the repository layer stays the single source of truth, so search can
 * never silently show stale content.
 */
class LocalSearchService(
    private val repository: SearchRepository,
    private val clock: Clock = Clock.systemUTC(),
    /**
     * Pluggable sealed detection. Production defaults to "no sealed entries"
     * (M1 has no entry-level sealed flag); a future sealed marker/query or
     * an authorization boundary overrides this single point without touching
     * search internals (threat model contract).
     */
    internal val isSealed: (id: String) -> Boolean = { false },
) : SearchService {

    constructor(
        repository: SearchRepository,
        isSealed: (id: String) -> Boolean,
    ) : this(repository, Clock.systemUTC(), isSealed)

    override suspend fun search(
        query: SearchQuery,
        settings: SearchExecutionSettings,
    ): SearchResult = withContext(Dispatchers.IO) {
        val start = System.currentTimeMillis()
        val now = clock.instant()
        val quotedPhrases = LexicalTokenizer.extractQuotedPhrases(query.terms)
        val queryTokens = LexicalTokenizer.normalize(query.terms)
            .split(' ')
            .filter { it.isNotEmpty() }

        val entries = repository.loadSearchableEntries()
        val observationsByEntry = repository.loadSearchableObservations()
        val history = repository.loadReturnHistory()

        // "Já voltou" evidence: opened returns per entry.
        val returnsByEntry = history.groupBy { it.entryId }

        val hits = mutableListOf<SearchHit>()
        var sealedSkipped = 0
        val canFallbackToFuzzy = quotedPhrases.isEmpty() &&
            queryTokens.any { it.length >= LexicalTokenizer.FUZZY_MIN_TOKEN_LENGTH }
        val fuzzyCandidates = if (canFallbackToFuzzy) mutableListOf<FuzzyCandidate>() else null

        for (entry in entries) {
            // Expired entries are outside search scope (threat model / privacy).
            if (entry.isExpired(now)) continue

            val entryObservations = observationsByEntry[entry.id].orEmpty()

            // Sealed/Locked entries (and their observations) are outside this search scope.
            if (isSealed(entry.id) || entry.isLocked(now)) {
                if (
                    settings.sealedBehavior == SealedSearchBehavior.COUNT_ONLY &&
                    matchesEntryOrObservationsExact(entry, entryObservations, queryTokens, quotedPhrases)
                ) {
                    sealedSkipped++
                }
                continue
            }

            if (!matchesFilters(entry, query, returnsByEntry[entry.id])) continue
            val normalizedEntry = LexicalTokenizer.normalize(entry.content)
            val matchedSource = when {
                LexicalTokenizer.matchesExact(normalizedEntry, queryTokens, quotedPhrases) ->
                    MatchedSource(entry.content, normalizedEntry)
                else -> findMatchingObservationExact(entryObservations, queryTokens, quotedPhrases)
            }

            if (matchedSource != null) {
                fuzzyCandidates?.clear()
                val entryReturns = returnsByEntry[entry.id].orEmpty()
                hits += SearchHit(
                    entry = entry,
                    matchedSnippet = LexicalTokenizer.snippetAround(
                        matchedSource.originalText,
                        matchedSource.normalizedText,
                        queryTokens,
                    ),
                    matchedAtOriginalDate = entry.originalCreatedAt,
                    returnedCount = entryReturns.count { it.state == ReturnState.OPENED },
                    lastReturnedAt = entryReturns.mapNotNull { it.openedAt }.maxOrNull(),
                )
                if (hits.size >= query.maxResults) break
            } else if (hits.isEmpty() && fuzzyCandidates != null) {
                val normalizedObs = if (entryObservations.isEmpty()) {
                    emptyList()
                } else {
                    entryObservations.map { obs -> obs.content to LexicalTokenizer.normalize(obs.content) }
                }
                fuzzyCandidates += FuzzyCandidate(entry, normalizedEntry, normalizedObs)
            }
        }

        // Deterministic 1-typo fallback ONLY when exact search found 0 hits and query has no quotes.
        if (hits.isEmpty() && fuzzyCandidates != null && fuzzyCandidates.isNotEmpty()) {
            val fuzzyDeadline = start + FUZZY_BUDGET_MILLIS
            for (candidate in fuzzyCandidates) {
                if (System.currentTimeMillis() > fuzzyDeadline) break
                val matchedSource = when {
                    LexicalTokenizer.containsQueryTokensFuzzy(candidate.normalizedEntry, queryTokens) ->
                        MatchedSource(candidate.entry.content, candidate.normalizedEntry)
                    else -> candidate.normalizedObservations
                        .firstOrNull { (_, normObs) -> LexicalTokenizer.containsQueryTokensFuzzy(normObs, queryTokens) }
                        ?.let { (origObs, normObs) -> MatchedSource(origObs, normObs) }
                }
                if (matchedSource != null) {
                    val entryReturns = returnsByEntry[candidate.entry.id].orEmpty()
                    hits += SearchHit(
                        entry = candidate.entry,
                        matchedSnippet = LexicalTokenizer.snippetAround(
                            matchedSource.originalText,
                            matchedSource.normalizedText,
                            queryTokens,
                        ),
                        matchedAtOriginalDate = candidate.entry.originalCreatedAt,
                        returnedCount = entryReturns.count { it.state == ReturnState.OPENED },
                        lastReturnedAt = entryReturns.mapNotNull { it.openedAt }.maxOrNull(),
                    )
                    if (hits.size >= query.maxResults) break
                }
            }
        }

        SearchResult(
            query = query,
            hits = hits,
            totalMatched = hits.size,
            sealedCount = sealedSkipped,
            elapsedMillis = System.currentTimeMillis() - start,
        )
    }

    private fun matchesEntryOrObservationsExact(
        entry: com.projetofio.app.domain.Entry,
        observations: List<com.projetofio.app.domain.EntryObservation>,
        queryTokens: List<String>,
        quotedPhrases: List<List<String>>,
    ): Boolean {
        if (LexicalTokenizer.matchesExact(LexicalTokenizer.normalize(entry.content), queryTokens, quotedPhrases)) {
            return true
        }
        return observations.any { obs ->
            LexicalTokenizer.matchesExact(LexicalTokenizer.normalize(obs.content), queryTokens, quotedPhrases)
        }
    }

    private fun findMatchingObservationExact(
        observations: List<com.projetofio.app.domain.EntryObservation>,
        queryTokens: List<String>,
        quotedPhrases: List<List<String>>,
    ): MatchedSource? {
        for (obs in observations) {
            val normalizedObs = LexicalTokenizer.normalize(obs.content)
            if (LexicalTokenizer.matchesExact(normalizedObs, queryTokens, quotedPhrases)) {
                return MatchedSource(obs.content, normalizedObs)
            }
        }
        return null
    }

    private data class MatchedSource(
        val originalText: String,
        val normalizedText: String,
    )

    private data class FuzzyCandidate(
        val entry: com.projetofio.app.domain.Entry,
        val normalizedEntry: String,
        val normalizedObservations: List<Pair<String, String>>,
    )

    private companion object {
        private const val FUZZY_BUDGET_MILLIS = 350L
    }

    internal fun matchesQuery(entry: com.projetofio.app.domain.Entry, queryTokens: List<String>): Boolean =
        LexicalTokenizer.containsQueryTokens(LexicalTokenizer.normalize(entry.content), queryTokens)

    internal fun matchesFilters(
        entry: com.projetofio.app.domain.Entry,
        query: SearchQuery,
        entryReturns: List<ReturnAttempt>?,
    ): Boolean {
        val opened = entryReturns.orEmpty().filter { it.state == ReturnState.OPENED }
        if (query.returned == ReturnedFilter.EVER_RETURNED && opened.isEmpty()) return false
        if (query.returned == ReturnedFilter.NEVER_RETURNED && opened.isNotEmpty()) return false

        val when_ = entry.originalCreatedAt
        val after = query.time.after
        val before = query.time.before
        if (after != null && when_ < after) return false
        if (before != null && when_ > before) return false

        return true
    }
}

