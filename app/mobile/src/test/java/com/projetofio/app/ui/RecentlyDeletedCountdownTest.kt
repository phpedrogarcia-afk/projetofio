package com.projetofio.app.ui

import com.projetofio.app.domain.Entry
import java.time.Instant
import java.time.temporal.ChronoUnit
import org.junit.Assert.assertEquals
import org.junit.Test

class RecentlyDeletedCountdownTest {
    private val now = Instant.parse("2026-09-28T12:00:00Z")

    @Test
    fun formatPurgeCountdownReturnsEmptyForEntryWithoutPurgeAfter() {
        val entry = Entry(
            id = "e1",
            content = "Nota sem lixeira",
            createdAt = now.minusSeconds(3600),
            updatedAt = now.minusSeconds(3600),
            originalCreatedAt = now.minusSeconds(3600),
            originalTimeZone = "UTC",
            purgeAfter = null,
        )
        assertEquals("", formatPurgeCountdown(entry, now))
    }

    @Test
    fun formatPurgeCountdownReturnsDaysRemaining() {
        val entry = Entry(
            id = "e2",
            content = "Nota excluída há pouco",
            createdAt = now.minusSeconds(3600),
            updatedAt = now.minusSeconds(3600),
            originalCreatedAt = now.minusSeconds(3600),
            originalTimeZone = "UTC",
            deletedAt = now.minusSeconds(3600),
            purgeAfter = now.plus(29, ChronoUnit.DAYS).plusSeconds(3600),
        )
        assertEquals("Exclusão definitiva em 29 dias", formatPurgeCountdown(entry, now))
    }

    @Test
    fun formatPurgeCountdownReturnsOneDayRemaining() {
        val entry = Entry(
            id = "e3",
            content = "Nota quase no fim do prazo",
            createdAt = now.minusSeconds(86400 * 29),
            updatedAt = now.minusSeconds(86400 * 29),
            originalCreatedAt = now.minusSeconds(86400 * 29),
            originalTimeZone = "UTC",
            deletedAt = now.minusSeconds(86400 * 29),
            purgeAfter = now.plus(1, ChronoUnit.DAYS).plusSeconds(1800),
        )
        assertEquals("Exclusão definitiva em 1 dia", formatPurgeCountdown(entry, now))
    }

    @Test
    fun formatPurgeCountdownReturnsTodayWhenZeroOrPast() {
        val entry = Entry(
            id = "e4",
            content = "Nota expirando hoje",
            createdAt = now.minusSeconds(86400 * 30),
            updatedAt = now.minusSeconds(86400 * 30),
            originalCreatedAt = now.minusSeconds(86400 * 30),
            originalTimeZone = "UTC",
            deletedAt = now.minusSeconds(86400 * 30),
            purgeAfter = now.plusSeconds(3600), // less than 24 hours
        )
        assertEquals("Exclusão definitiva hoje", formatPurgeCountdown(entry, now))
    }

    @Test
    fun formatPurgeCountdownPrefixedWithEphemeralWhenExpired() {
        val entry = Entry(
            id = "e5",
            content = "Nota efêmera cujo tempo expirou",
            createdAt = now.minusSeconds(86400 * 2),
            updatedAt = now.minusSeconds(86400 * 2),
            originalCreatedAt = now.minusSeconds(86400 * 2),
            originalTimeZone = "UTC",
            expiresAt = now.minusSeconds(3600), // expired 1 hour ago
            deletedAt = now.minusSeconds(3600),
            purgeAfter = now.plus(29, ChronoUnit.DAYS),
        )
        assertEquals("Nota efêmera expirada · Exclusão definitiva em 29 dias", formatPurgeCountdown(entry, now))
    }

    @Test
    fun formatPurgeCountdownNotPrefixedWithEphemeralWhenNotExpired() {
        val entry = Entry(
            id = "e6",
            content = "Nota com expiração futura que foi deletada manualmente",
            createdAt = now.minusSeconds(3600),
            updatedAt = now.minusSeconds(3600),
            originalCreatedAt = now.minusSeconds(3600),
            originalTimeZone = "UTC",
            expiresAt = now.plus(10, ChronoUnit.DAYS),
            deletedAt = now.minusSeconds(3600),
            purgeAfter = now.plus(30, ChronoUnit.DAYS),
        )
        assertEquals("Exclusão definitiva em 30 dias", formatPurgeCountdown(entry, now))
    }

    @Test
    fun formatPurgeCountdownReturnsTodayWhenPurgeAfterIsExactlyNow() {
        // purgeAfter == now → days.between = 0 → coerceAtLeast(0) = 0 → "hoje"
        val entry = Entry(
            id = "e7",
            content = "Nota expirando agora mesmo",
            createdAt = now.minusSeconds(86400 * 30),
            updatedAt = now.minusSeconds(86400 * 30),
            originalCreatedAt = now.minusSeconds(86400 * 30),
            originalTimeZone = "UTC",
            deletedAt = now.minusSeconds(86400 * 30),
            purgeAfter = now,
        )
        assertEquals("Exclusão definitiva hoje", formatPurgeCountdown(entry, now))
    }

    @Test
    fun formatPurgeCountdownReturnsTodayWhenPurgeAfterIsInThePast() {
        // purgeAfter < now → days.between is negative → coerceAtLeast(0) → "hoje"
        val entry = Entry(
            id = "e8",
            content = "Nota já deveria ter sido purgada",
            createdAt = now.minusSeconds(86400 * 31),
            updatedAt = now.minusSeconds(86400 * 31),
            originalCreatedAt = now.minusSeconds(86400 * 31),
            originalTimeZone = "UTC",
            deletedAt = now.minusSeconds(86400 * 31),
            purgeAfter = now.minusSeconds(3600),
        )
        assertEquals("Exclusão definitiva hoje", formatPurgeCountdown(entry, now))
    }

    @Test
    fun formatPurgeCountdownShowsExactTwoDaysRemaining() {
        // Ensure "2 dias" (plural) is returned correctly at exactly 2-day boundary
        val entry = Entry(
            id = "e9",
            content = "Dois dias restantes",
            createdAt = now.minusSeconds(86400 * 28),
            updatedAt = now.minusSeconds(86400 * 28),
            originalCreatedAt = now.minusSeconds(86400 * 28),
            originalTimeZone = "UTC",
            deletedAt = now.minusSeconds(86400 * 28),
            purgeAfter = now.plus(2, ChronoUnit.DAYS).plusSeconds(1),
        )
        assertEquals("Exclusão definitiva em 2 dias", formatPurgeCountdown(entry, now))
    }

    @Test
    fun formatPurgeCountdownEphemeralNotYetExpiredSkipsEphemeralPrefix() {
        // expiresAt in future and deleted manually — should NOT prepend ephemeral prefix
        val entry = Entry(
            id = "e10",
            content = "Nota efêmera deletada antes de expirar",
            createdAt = now.minusSeconds(3600),
            updatedAt = now.minusSeconds(3600),
            originalCreatedAt = now.minusSeconds(3600),
            originalTimeZone = "UTC",
            expiresAt = now.plusSeconds(86400), // expires tomorrow — not yet expired
            deletedAt = now.minusSeconds(1800),
            purgeAfter = now.plus(30, ChronoUnit.DAYS),
        )
        assertEquals("Exclusão definitiva em 30 dias", formatPurgeCountdown(entry, now))
    }
}
