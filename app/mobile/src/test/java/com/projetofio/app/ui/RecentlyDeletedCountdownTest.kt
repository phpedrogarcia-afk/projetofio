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
}
