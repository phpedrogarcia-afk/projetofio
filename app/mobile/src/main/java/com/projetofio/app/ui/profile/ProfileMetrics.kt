package com.projetofio.app.ui.profile

import com.projetofio.app.domain.Entry
import java.time.Instant

/**
 * Pure models and functions for profile statistics and accessibility semantics.
 *
 * Adheres strictly to:
 * - Invariant I-08: Factual diary statistics only; no gamification, streaks or scores.
 * - Invariant I-19: 100% local calculation; no telemetry or remote analytics.
 */
data class ProfileMetrics(
    val totalEntries: Int,
    val pinnedCount: Int,
    val favoriteCount: Int,
    val lockedCount: Int,
    val ephemeralCount: Int,
)

fun calculateProfileMetrics(entries: List<Entry>, now: Instant = Instant.now()): ProfileMetrics =
    ProfileMetrics(
        totalEntries = entries.size,
        pinnedCount = entries.count { it.isPinned },
        favoriteCount = entries.count { it.isFavorite },
        lockedCount = entries.count { it.isLocked(now) },
        ephemeralCount = entries.count { it.expiresAt != null && !it.isExpired(now) },
    )

fun profileAvatarDescription(isConfigured: Boolean, fullName: String?): String =
    "Selo pessoal de ${if (isConfigured && !fullName.isNullOrBlank()) fullName else "Você"}"

fun profileEditButtonDescription(isConfigured: Boolean): String =
    if (isConfigured) "Editar perfil do usuário" else "Completar perfil do usuário"

fun profileTotalEntriesDescription(count: Int): String = "Total de fios guardados: $count"

fun profilePinnedEntriesDescription(count: Int): String = "Memórias fixadas no topo: $count"

fun profileFavoriteEntriesDescription(count: Int): String = "Memórias favoritas: $count"

fun profileLockedEntriesDescription(count: Int): String = "Memórias lacradas no tempo: $count"

fun profileEphemeralEntriesDescription(count: Int): String = "Notas efêmeras ativas: $count"

fun profileJourneyStartDescription(formattedDate: String): String = "Início da jornada: $formattedDate"
