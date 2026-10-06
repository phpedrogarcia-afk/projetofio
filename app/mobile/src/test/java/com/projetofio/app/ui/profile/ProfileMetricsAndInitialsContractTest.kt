package com.projetofio.app.ui.profile

import com.projetofio.app.domain.ContentFormat
import com.projetofio.app.domain.Entry
import com.projetofio.app.domain.EntrySource
import com.projetofio.app.domain.ReturnMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.temporal.ChronoUnit

/**
 * Hardening contract test for Profile metrics calculations, UserProfile initials extraction,
 * unicode diacritic handling, and TalkBack accessibility semantics under
 * Invariant I-01, Invariant I-08 (No gamification/streaks), and Invariant I-19 (Local-only).
 */
class ProfileMetricsAndInitialsContractTest {

    private val baseInstant = Instant.parse("2026-06-15T12:00:00Z")

    @Test
    fun userProfileInitialsExtractionAndUnicodeContract() {
        // 1. Standard full names
        assertEquals("PG", UserProfile("Pedro", "Garcia", "").initials)
        assertEquals("ML", UserProfile("Maria", "Lima", "").initials)

        // 2. Lowercase inputs normalized to uppercase
        assertEquals("AC", UserProfile("ana", "clara", "").initials)
        assertEquals("jo", UserProfile("joão", "oliveira", "").initials.lowercase())
        assertEquals("JO", UserProfile("joão", "oliveira", "").initials)

        // 3. Leading and trailing whitespace trimming
        assertEquals("LS", UserProfile("   Lucas   ", "   Silva   ", "").initials)
        assertEquals("BR", UserProfile("  Beatriz ", " Rocha ", "").initials)

        // 4. Single names (first only or last only)
        assertEquals("M", UserProfile("Mariana", "", "").initials)
        assertEquals("M", UserProfile("Mariana", "   ", "").initials)
        assertEquals("G", UserProfile("", "Guimarães", "").initials)
        assertEquals("G", UserProfile("   ", "Guimarães", "").initials)

        // 5. Accented letters and Portuguese diacritics
        assertEquals("ÉÁ", UserProfile("Érica", "Álvares", "").initials)
        assertEquals("ÂÓ", UserProfile("Ângela", "Óbidos", "").initials)
        assertEquals("ÍÚ", UserProfile("Ícaro", "Úrsula", "").initials)
        assertEquals("ÇÑ", UserProfile("çalo", "ñunes", "").initials)
        assertEquals("ÊÃ", UserProfile("Ênio", "Ãlvares", "").initials)

        // 6. Blank / empty fallback to "F" (Fio)
        assertEquals("F", UserProfile("", "", "").initials)
        assertEquals("F", UserProfile("   ", "   ", "").initials)

        // 7. Single letters and alphanumeric aliases
        assertEquals("AB", UserProfile("A", "B", "").initials)
        assertEquals("Z", UserProfile("Z", "", "").initials)
        assertEquals("92", UserProfile("9", "2", "").initials)
    }

    @Test
    fun userProfileFullNameCompositionAndImmutabilityContract() {
        // 1. Full name formatting
        assertEquals("Clarice Lispector", UserProfile("Clarice", "Lispector", "").fullName)
        assertEquals("Machado de Assis", UserProfile("Machado de Assis", "", "").fullName)
        assertEquals("Guimarães Rosa", UserProfile("Guimarães", "Rosa", "").fullName)
        assertEquals("Fernando", UserProfile("Fernando", "   ", "").fullName)
        assertEquals("", UserProfile("", "", "").fullName)

        // 2. Immutability, value equality, and copy
        val profile1 = UserProfile("Mia", "Couto", "mia@fio.app", baseInstant)
        val profile2 = profile1.copy()

        assertEquals(profile1, profile2)
        assertEquals(profile1.hashCode(), profile2.hashCode())
        assertEquals("Mia Couto", profile1.fullName)
        assertEquals("MC", profile1.initials)
        assertEquals(baseInstant, profile1.createdAt)

        val profileModified = profile1.copy(email = "novo@fio.app")
        assertNotEquals(profile1, profileModified)
        assertEquals("novo@fio.app", profileModified.email)
        assertEquals(profile1.firstName, profileModified.firstName)
    }

    @Test
    fun profileMetricsEmptyAndMultiEntryCalculationContract() {
        // 1. Empty entries list produces zeroed factual metrics without gamification
        val emptyMetrics = calculateProfileMetrics(emptyList(), baseInstant)
        assertEquals(0, emptyMetrics.totalEntries)
        assertEquals(0, emptyMetrics.pinnedCount)
        assertEquals(0, emptyMetrics.favoriteCount)
        assertEquals(0, emptyMetrics.lockedCount)
        assertEquals(0, emptyMetrics.ephemeralCount)

        // 2. Mix of entries
        val e1 = createTestEntry("e1")
        val e2 = createTestEntry("e2").copy(isPinned = true)
        val e3 = createTestEntry("e3").copy(isFavorite = true)
        val e4 = createTestEntry("e4").copy(isPinned = true, isFavorite = true)
        val e5 = createTestEntry("e5")

        val metrics = calculateProfileMetrics(listOf(e1, e2, e3, e4, e5), baseInstant)
        assertEquals(5, metrics.totalEntries)
        assertEquals(2, metrics.pinnedCount)
        assertEquals(2, metrics.favoriteCount)
        assertEquals(0, metrics.lockedCount)
        assertEquals(0, metrics.ephemeralCount)

        // 3. Contract: Metrics are strictly factual counters (Invariant I-08)
        // Ensure data class equality works predictably
        val duplicateMetrics = ProfileMetrics(
            totalEntries = 5,
            pinnedCount = 2,
            favoriteCount = 2,
            lockedCount = 0,
            ephemeralCount = 0,
        )
        assertEquals(metrics, duplicateMetrics)
    }

    @Test
    fun profileMetricsTemporalLockAndEphemeralBoundaryContract() {
        val now = baseInstant

        // Temporal lock entries
        val lockedFuture = createTestEntry("lock-future").copy(
            lockedUntil = now.plus(7, ChronoUnit.DAYS),
        )
        val lockedPast = createTestEntry("lock-past").copy(
            lockedUntil = now.minus(1, ChronoUnit.HOURS),
        )
        val lockedExact = createTestEntry("lock-exact").copy(
            lockedUntil = now,
        )

        // Ephemeral entries
        val ephemFuture = createTestEntry("ephem-future").copy(
            expiresAt = now.plus(3, ChronoUnit.DAYS),
        )
        val ephemPast = createTestEntry("ephem-past").copy(
            expiresAt = now.minus(2, ChronoUnit.HOURS),
        )
        val ephemExact = createTestEntry("ephem-exact").copy(
            expiresAt = now,
        )
        val permanent = createTestEntry("permanent").copy(
            expiresAt = null,
        )

        val entries = listOf(
            lockedFuture,
            lockedPast,
            lockedExact,
            ephemFuture,
            ephemPast,
            ephemExact,
            permanent,
        )

        // Evaluate at 'now'
        val metricsNow = calculateProfileMetrics(entries, now)
        assertEquals(7, metricsNow.totalEntries)
        // Only lockedFuture is strictly before lockedUntil
        assertEquals(1, metricsNow.lockedCount)
        // ephemFuture (expires in future) and ephemExact (now.isAfter(expiresAt) is false at exact match) are active
        assertEquals(2, metricsNow.ephemeralCount)

        // Advance time by 4 days: ephemFuture expires, lockedFuture is still locked (7d lock)
        val nowPlus4d = now.plus(4, ChronoUnit.DAYS)
        val metricsPlus4d = calculateProfileMetrics(entries, nowPlus4d)
        assertEquals(7, metricsPlus4d.totalEntries)
        assertEquals(1, metricsPlus4d.lockedCount)
        assertEquals(0, metricsPlus4d.ephemeralCount)

        // Advance time by 8 days: lockedFuture has now unlocked
        val nowPlus8d = now.plus(8, ChronoUnit.DAYS)
        val metricsPlus8d = calculateProfileMetrics(entries, nowPlus8d)
        assertEquals(7, metricsPlus8d.totalEntries)
        assertEquals(0, metricsPlus8d.lockedCount)
        assertEquals(0, metricsPlus8d.ephemeralCount)
    }

    @Test
    fun profileTalkBackAccessibilityDescriptionsContract() {
        // 1. Avatar description
        assertEquals(
            "Selo pessoal de Cecília Meireles",
            profileAvatarDescription(isConfigured = true, fullName = "Cecília Meireles"),
        )
        assertEquals(
            "Selo pessoal de Você",
            profileAvatarDescription(isConfigured = true, fullName = ""),
        )
        assertEquals(
            "Selo pessoal de Você",
            profileAvatarDescription(isConfigured = true, fullName = null),
        )
        assertEquals(
            "Selo pessoal de Você",
            profileAvatarDescription(isConfigured = false, fullName = null),
        )

        // 2. Edit button description
        assertEquals(
            "Editar perfil do usuário",
            profileEditButtonDescription(isConfigured = true),
        )
        assertEquals(
            "Completar perfil do usuário",
            profileEditButtonDescription(isConfigured = false),
        )

        // 3. Factual metric item descriptions
        assertEquals("Total de fios guardados: 12", profileTotalEntriesDescription(12))
        assertEquals("Memórias fixadas no topo: 3", profilePinnedEntriesDescription(3))
        assertEquals("Memórias favoritas: 5", profileFavoriteEntriesDescription(5))
        assertEquals("Memórias lacradas no tempo: 2", profileLockedEntriesDescription(2))
        assertEquals("Notas efêmeras ativas: 4", profileEphemeralEntriesDescription(4))

        // 4. Journey start description
        assertEquals(
            "Início da jornada: 15 de junho de 2026",
            profileJourneyStartDescription("15 de junho de 2026"),
        )
    }

    private fun createTestEntry(id: String): Entry = Entry(
        id = id,
        createdAt = baseInstant,
        originalCreatedAt = baseInstant,
        originalTimeZone = "America/Sao_Paulo",
        updatedAt = baseInstant,
        source = EntrySource.NATIVE,
        content = "Memória de teste para perfil: $id",
        contentFormat = ContentFormat.PLAIN_TEXT,
        returnMode = ReturnMode.ELIGIBLE,
    )
}
