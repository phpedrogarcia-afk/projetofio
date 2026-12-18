package com.projetofio.app.search

/**
 * PT-BR lexical normalization and tokenization for the Encontrar baseline.
 *
 * Principles (SEARCH-PRIVACY-ARCHITECTURE.md):
 * - Normalization is lossy by design on the *matching* side only: the
 *   returned snippet always comes from the original text, never from a
 *   normalized version. Search shows the user's exact original words.
 * - Case folding, diacritic folding (PT-BR: ã, á, ç, é, í, ó, ú, etc.),
 *   punctuation stripping, and ligature handling.
 * - Tokenization is Unicode-word-boundary based; no stemming in V1 —
 *   stemming discards original word forms (the product keeps the person's
 *   exact words). Prefix-based substring matching inside words is NOT
 *   performed: queries match whole normalized tokens, with the exception
 *   of a leading-truncated last token to support mid-typing queries.
 * - Sealed entries never pass through here; exclusion happens upstream.
 */
object LexicalTokenizer {

    /** Unicode normalization form used for diacritic folding (NFD decomposes accents). */
    private val NFD_FORM = java.text.Normalizer.Form.NFD

    /**
     * Category Mn (Mark, Nonspacing) — covers ALL combining marks after NFD,
     * including cedilla U+0327 which lives outside the 0300–036F block used
     * by \p{InCombiningDiacriticalMarks}.
     */
    private val DIACRITICS_REGEX = Regex("\\p{Mn}")

    /**
     * Fold a piece of text for matching: lowercase, strip diacritics,
     * replace common PT-BR digraph quirks, drop non-alphanumerics.
     */
    fun normalize(text: String): String {
        val decomposed = java.text.Normalizer.normalize(text, NFD_FORM)
        val folded = DIACRITICS_REGEX.replace(decomposed, "")
        val lowered = folded.lowercase()
        return NON_ALNUM_REGEX.replace(lowered, " ").trim()
    }

    /** Tokens of a normalized text, preserving original token positions. */
    fun tokenize(text: String): List<NormalizedToken> {
        val normalized = normalize(text)
        if (normalized.isEmpty()) return emptyList()
        val tokens = mutableListOf<NormalizedToken>()
        var start = 0
        var inToken = false
        for (i in normalized.indices) {
            val ch = normalized[i]
            if (ch != ' ') {
                if (!inToken) { start = i; inToken = true }
            } else if (inToken) {
                tokens += NormalizedToken(normalized.substring(start, i), start)
                inToken = false
            }
        }
        if (inToken) tokens += NormalizedToken(normalized.substring(start), start)
        return tokens
    }

    /**
     * Extract double-quoted exact phrases from a raw user query, normalized
     * into contiguous token sequences. Unclosed quotes are ignored safely.
     */
    fun extractQuotedPhrases(rawQuery: String): List<List<String>> {
        if (!rawQuery.contains('"')) return emptyList()
        return QUOTED_PHRASE_REGEX.findAll(rawQuery)
            .map { match ->
                normalize(match.groupValues[1])
                    .split(' ')
                    .filter { it.isNotEmpty() }
            }
            .filter { it.isNotEmpty() }
            .toList()
    }

    /**
     * Whether [document] (already normalized) satisfies all [queryTokens] in
     * relative order AND contains every quoted phrase as a contiguous slice
     * of whole normalized tokens.
     */
    fun matchesExact(
        document: String,
        queryTokens: List<String>,
        quotedPhrases: List<List<String>>,
    ): Boolean {
        if (quotedPhrases.isEmpty()) return containsQueryTokens(document, queryTokens)
        val docTokens = tokenize(document)
        for (phrase in quotedPhrases) {
            if (!containsExactPhrase(docTokens, phrase)) return false
        }
        return containsQueryTokens(docTokens, queryTokens)
    }

    /**
     * Whether [document] (already normalized) contains all query tokens in
     * the same relative order. The last query token may match only a prefix
     * to keep mid-typing responsive; all earlier tokens must match whole.
     * Returns true when there are no query tokens (empty normalized query).
     */
    fun containsQueryTokens(document: String, queryTokens: List<String>): Boolean {
        if (queryTokens.isEmpty()) return true
        return containsQueryTokens(tokenize(document), queryTokens)
    }

    private fun containsQueryTokens(docTokens: List<NormalizedToken>, queryTokens: List<String>): Boolean {
        if (queryTokens.isEmpty()) return true
        var q = 0
        var lastMatch = -1
        for ((index, token) in docTokens.withIndex()) {
            if (q >= queryTokens.size) break
            val wanted = queryTokens[q]
            val last = q == queryTokens.size - 1
            val matches = if (last) token.text.startsWith(wanted) else token.text == wanted
            if (matches && index > lastMatch) {
                lastMatch = index
                q++
            }
        }
        return q == queryTokens.size
    }

    private fun containsExactPhrase(docTokens: List<NormalizedToken>, phraseTokens: List<String>): Boolean {
        if (phraseTokens.isEmpty()) return true
        if (phraseTokens.size > docTokens.size) return false
        val limit = docTokens.size - phraseTokens.size
        for (start in 0..limit) {
            var allEqual = true
            for (j in phraseTokens.indices) {
                if (docTokens[start + j].text != phraseTokens[j]) {
                    allEqual = false
                    break
                }
            }
            if (allEqual) return true
        }
        return false
    }

    /**
     * Deterministic 1-typo fallback matching (Damerau-Levenshtein distance <= 1).
     * Applied only when exact matching returns 0 hits and query has no quoted phrases.
     * Preserves strict relative token order; tokens shorter than [FUZZY_MIN_TOKEN_LENGTH]
     * still require exact match to prevent false positives.
     */
    fun containsQueryTokensFuzzy(document: String, queryTokens: List<String>): Boolean {
        if (queryTokens.isEmpty()) return false
        if (queryTokens.none { it.length >= FUZZY_MIN_TOKEN_LENGTH }) return false
        // Fast reject on any short token missing from the normalized text.
        for (i in queryTokens.indices) {
            val token = queryTokens[i]
            if (token.length < FUZZY_MIN_TOKEN_LENGTH && !document.contains(token)) return false
        }
        val docTokens = tokenize(document)
        var q = 0
        var lastMatch = -1
        for ((index, token) in docTokens.withIndex()) {
            if (q >= queryTokens.size) break
            val wanted = queryTokens[q]
            val last = q == queryTokens.size - 1
            val matches = matchesTokenFuzzy(token.text, wanted, isLast = last)
            if (matches && index > lastMatch) {
                lastMatch = index
                q++
            }
        }
        return q == queryTokens.size
    }

    private fun matchesTokenFuzzy(docToken: String, queryToken: String, isLast: Boolean): Boolean {
        if (if (isLast) docToken.startsWith(queryToken) else docToken == queryToken) return true
        if (queryToken.length < FUZZY_MIN_TOKEN_LENGTH) return false
        return damerauLevenshteinAtMostOne(docToken, queryToken)
    }

    /**
     * Zero-allocation O(L) check whether optimal string alignment (Damerau-Levenshtein)
     * distance between [a] and [b] is <= 1 (exact, 1 substitution, 1 adjacent transposition,
     * 1 insertion, or 1 deletion).
     */
    internal fun damerauLevenshteinAtMostOne(a: String, b: String): Boolean {
        if (a == b) return true
        val diff = a.length - b.length
        if (diff > 1 || diff < -1) return false
        return when (diff) {
            0 -> {
                var i = 0
                while (i < a.length && a[i] == b[i]) i++
                if (i == a.length) return true
                // Single substitution
                if (a.regionMatches(i + 1, b, i + 1, a.length - i - 1)) return true
                // Single adjacent transposition
                i + 1 < a.length &&
                    a[i] == b[i + 1] &&
                    a[i + 1] == b[i] &&
                    a.regionMatches(i + 2, b, i + 2, a.length - i - 2)
            }
            1 -> isSingleDeletion(longer = a, shorter = b)
            else -> isSingleDeletion(longer = b, shorter = a)
        }
    }

    private fun isSingleDeletion(longer: String, shorter: String): Boolean {
        var i = 0
        while (i < shorter.length && longer[i] == shorter[i]) i++
        return longer.regionMatches(i + 1, shorter, i, shorter.length - i)
    }

    /**
     * Build a factual snippet around the first matched token span of
     * [normalizedDoc] in the [originalText]. The snippet is always a slice
     * of the original text — never generated, never normalized output.
     */
    fun snippetAround(originalText: String, normalizedDoc: String, queryTokens: List<String>): String {
        if (queryTokens.isEmpty()) return truncated(originalText)
        val docTokens = tokenize(normalizedDoc)
        val firstToken = queryTokens.first()
        val first = docTokens.indexOfFirst { token -> token.text.startsWith(firstToken) }
            .takeIf { it >= 0 }
            ?: if (firstToken.length >= FUZZY_MIN_TOKEN_LENGTH) {
                docTokens.indexOfFirst { token -> damerauLevenshteinAtMostOne(token.text, firstToken) }
            } else {
                -1
            }
        if (first < 0) return truncated(originalText)
        // Map the normalized token index back to an original-character offset:
        // both share the same whitespace layout after normalization.
        val targetStart = normalizedCharOffsetToOriginal(normalizedDoc, originalText, docTokens[first].offset)
        val windowStart = maxOf(0, targetStart - SNIPPET_CONTEXT_HALF)
        val windowEnd = minOf(originalText.length, targetStart + queryTokens.sumOf { it.length } + SNIPPET_CONTEXT_HALF)
        val raw = originalText.substring(windowStart, windowEnd)
        val needsLeftEllipsis = windowStart > 0
        val needsRightEllipsis = windowEnd < originalText.length
        return buildString {
            if (needsLeftEllipsis) append("… ")
            append(raw.trim())
            if (needsRightEllipsis) append(" …")
        }
    }

    private fun truncated(text: String): String =
        if (text.length > SNIPPET_MAX_LENGTH) text.take(SNIPPET_MAX_LENGTH).trimEnd() + "…" else text

    /**
     * Approximate the original-text character offset for a normalized offset.
     * Normalization can shrink (multi-byte decomposed glyphs collapse to one
     * code point), so we advance both cursors in lockstep.
     */
    private fun normalizedCharOffsetToOriginal(normalized: String, original: String, target: Int): Int {
        var normIdx = 0
        var origIdx = 0
        while (normIdx < target && origIdx < original.length) {
            val normCh = normalized[normIdx]
            val origChar = original[origIdx]
            val origFolded = normalize(origChar.toString())
            // Skip original code points that folded into nothing or were consumed.
            origIdx++
            if (origFolded.isNotEmpty()) {
                // Advance the normalized cursor for each code point the
                // original character contributed after folding.
                var consumed = 0
                while (consumed < origFolded.length && normIdx < normalized.length) {
                    if (normalized[normIdx] == origFolded[consumed]) consumed++
                    normIdx++
                }
            }
        }
        return minOf(origIdx, original.length)
    }

    private val NON_ALNUM_REGEX = Regex("[^\\p{L}\\p{N}]+")
    private val QUOTED_PHRASE_REGEX = Regex("\"([\\p{L}\\p{N}\\s-]+)\"")

    internal const val FUZZY_MIN_TOKEN_LENGTH = 5
    private const val SNIPPET_CONTEXT_HALF = 60
    private const val SNIPPET_MAX_LENGTH = 160

    /** A normalized token together with its char offset in the normalized text. */
    data class NormalizedToken(val text: String, val offset: Int)
}
