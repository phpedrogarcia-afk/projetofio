package com.projetofio.app.ui

/**
 * Pure functions defining accessible copy, TalkBack descriptions, and search summaries
 * for the Encontrar (Search) screen.
 *
 * Guarantees compliance with Invariants:
 * - I-17: Soft-deleted and expired ephemeral entries invisible
 * - I-18: Vector branch inherits all lexical filters
 * - I-19: "Já voltou" is factual (OPENED count), never interpretive
 * - I-20: Search never selects entries for return; Returns never reads queries
 * - I-27: Retriever-not-interpreter (no emotional interpretations)
 */

fun searchScreenTitleDescription(): String = "Encontrar"

fun searchSettingsButtonDescription(): String = "Abrir Ajustes"

fun searchSettingsButtonText(): String = "Ajustes"

fun searchFieldClearButtonDescription(): String = "Limpar busca"

fun searchFieldClearButtonSymbol(): String = "✕"

fun searchHitsCountSummary(hitCount: Int): String = when (hitCount) {
    0 -> "Nenhum resultado"
    1 -> "1 resultado"
    else -> "$hitCount resultados"
}

fun searchResultSummaryDescription(hitCount: Int, sealedCount: Int): String = buildString {
    append(searchHitsCountSummary(hitCount))
    if (sealedCount > 0) {
        append(". ")
        append(searchSealedCountSummary(sealedCount))
    }
}

fun searchSealedCountSummary(sealedCount: Int): String = when (sealedCount) {
    1 -> "1 nota selada permaneceu oculta."
    else -> "$sealedCount notas seladas permaneceram ocultas."
}

fun searchEmptyStateText(): String = "Nada no Arquivo contém essas palavras."

fun searchHitRowDescription(day: String, snippet: String, returnedCount: Int): String = buildString {
    append(day)
    append(". ")
    append(snippet)
    if (returnedCount > 0) {
        append(". Já voltou ")
        if (returnedCount == 1) {
            append("1 vez")
        } else {
            append("$returnedCount vezes")
        }
    }
}

fun searchReturnedCountLabel(returnedCount: Int): String = when (returnedCount) {
    1 -> "Já voltou 1 vez"
    else -> "Já voltou $returnedCount vezes"
}

fun searchSuggestionClickLabel(tag: String): String = "Buscar por $tag"

fun searchHitRowClickLabel(): String = "Abrir lembrança"

fun searchSubtitleText(): String = "Procure uma palavra ou frase que você escreveu."

fun searchSuggestionsHeader(): String = "Sugestões de busca"

fun searchPhilosophicalFooter(): String =
    "O Fio encontra suas palavras como foram guardadas.\nEle não responde por você nem interpreta o que viveu."

fun searchFieldPlaceholder(): String = "Buscar nos seus pensamentos…"

fun searchErrorMessage(): String = "A busca não pôde ser concluída com segurança. Nada foi apagado."

fun searchScreenTitleText(): String = "Encontrar"

fun searchDefaultSuggestedTags(): List<String> = listOf("sonhos", "gratidão", "planos", "medos", "memórias", "ideias")

fun searchCosmicHitGlyph(): String = "✦"

fun searchLoadingDescription(): String = "Buscando nos seus pensamentos…"

fun searchFieldTestTag(): String = "fio-search-field"

fun searchClearButtonTestTag(): String = "fio-search-clear-button"

fun searchScreenTestTag(): String = "fio-search-screen"

fun searchTitleTestTag(): String = "fio-search-title"

fun searchLoadingTestTag(): String = "fio-search-loading"

fun searchErrorTestTag(): String = "fio-search-error"

fun searchResultsCountTestTag(): String = "fio-search-results-count"

fun searchSealedNoticeTestTag(): String = "fio-search-sealed-notice"

fun searchEmptyNoticeTestTag(): String = "fio-search-empty-notice"

fun searchSuggestionTestTag(tag: String): String = "fio-search-suggestion-$tag"

fun searchHitRowTestTag(entryId: String): String = "fio-search-hit-row-$entryId"

fun searchSettingsButtonTestTag(): String = "fio-search-settings-button"

fun searchDeleteDialogTestTag(): String = "fio-search-delete-dialog"

fun searchDeleteConfirmTestTag(): String = "fio-search-delete-confirm"

fun searchDeleteDismissTestTag(): String = "fio-search-delete-dismiss"

