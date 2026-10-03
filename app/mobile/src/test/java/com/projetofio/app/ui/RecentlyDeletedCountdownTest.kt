package com.projetofio.app.ui

import com.projetofio.app.domain.Entry
import java.time.Instant
import java.time.temporal.ChronoUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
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

    @Test
    fun formatPurgeCountdownAt23Hours59MinutesReturnsToday() {
        val entry = Entry(
            id = "e11",
            content = "Nota com menos de 24 horas restantes",
            createdAt = now.minusSeconds(86400 * 29),
            updatedAt = now.minusSeconds(86400 * 29),
            originalCreatedAt = now.minusSeconds(86400 * 29),
            originalTimeZone = "UTC",
            deletedAt = now.minusSeconds(86400 * 29),
            purgeAfter = now.plusSeconds(86399), // 23 hours, 59 minutes, 59 seconds
        )
        assertEquals("Exclusão definitiva hoje", formatPurgeCountdown(entry, now))
    }

    @Test
    fun formatPurgeCountdownAtExactly24And48HoursBoundaries() {
        val entry24h = Entry(
            id = "e12_24h",
            content = "Exatamente 24 horas",
            createdAt = now.minusSeconds(86400 * 29),
            updatedAt = now.minusSeconds(86400 * 29),
            originalCreatedAt = now.minusSeconds(86400 * 29),
            originalTimeZone = "UTC",
            deletedAt = now.minusSeconds(86400 * 29),
            purgeAfter = now.plusSeconds(86400),
        )
        assertEquals("Exclusão definitiva em 1 dia", formatPurgeCountdown(entry24h, now))

        val entry48h = Entry(
            id = "e12_48h",
            content = "Exatamente 48 horas",
            createdAt = now.minusSeconds(86400 * 28),
            updatedAt = now.minusSeconds(86400 * 28),
            originalCreatedAt = now.minusSeconds(86400 * 28),
            originalTimeZone = "UTC",
            deletedAt = now.minusSeconds(86400 * 28),
            purgeAfter = now.plusSeconds(86400 * 2),
        )
        assertEquals("Exclusão definitiva em 2 dias", formatPurgeCountdown(entry48h, now))
    }

    @Test
    fun formatPurgeCountdownEphemeralExactExpirationMillisecondBoundary() {
        // Exactly at now: now.isAfter(expiresAt) is false -> not yet expired
        val entryExactNow = Entry(
            id = "e13_exact",
            content = "Expiração exatamente no instante now",
            createdAt = now.minusSeconds(3600),
            updatedAt = now.minusSeconds(3600),
            originalCreatedAt = now.minusSeconds(3600),
            originalTimeZone = "UTC",
            expiresAt = now,
            deletedAt = now.minusSeconds(60),
            purgeAfter = now.plus(15, ChronoUnit.DAYS),
        )
        assertEquals("Exclusão definitiva em 15 dias", formatPurgeCountdown(entryExactNow, now))

        // 1 millisecond before now: now.isAfter(expiresAt) is true -> expired
        val entry1MilliPast = Entry(
            id = "e13_1milli",
            content = "Expirou há 1 milissegundo",
            createdAt = now.minusSeconds(3600),
            updatedAt = now.minusSeconds(3600),
            originalCreatedAt = now.minusSeconds(3600),
            originalTimeZone = "UTC",
            expiresAt = now.minusMillis(1),
            deletedAt = now.minusSeconds(60),
            purgeAfter = now.plus(15, ChronoUnit.DAYS),
        )
        assertEquals("Nota efêmera expirada · Exclusão definitiva em 15 dias", formatPurgeCountdown(entry1MilliPast, now))
    }

    @Test
    fun formatPurgeCountdownLargeRetentionPeriodDays() {
        val entry100Days = Entry(
            id = "e14_100",
            content = "100 dias restantes",
            createdAt = now.minusSeconds(3600),
            updatedAt = now.minusSeconds(3600),
            originalCreatedAt = now.minusSeconds(3600),
            originalTimeZone = "UTC",
            deletedAt = now.minusSeconds(3600),
            purgeAfter = now.plus(100, ChronoUnit.DAYS),
        )
        assertEquals("Exclusão definitiva em 100 dias", formatPurgeCountdown(entry100Days, now))

        val entry365Days = Entry(
            id = "e14_365",
            content = "365 dias restantes",
            createdAt = now.minusSeconds(3600),
            updatedAt = now.minusSeconds(3600),
            originalCreatedAt = now.minusSeconds(3600),
            originalTimeZone = "UTC",
            deletedAt = now.minusSeconds(3600),
            purgeAfter = now.plus(365, ChronoUnit.DAYS),
        )
        assertEquals("Exclusão definitiva em 365 dias", formatPurgeCountdown(entry365Days, now))
    }

    @Test
    fun formatPurgeCountdownExpiredEphemeralExpiringTodayCombinesBothStatuses() {
        val entry = Entry(
            id = "e15_today_expired",
            content = "Efêmera expirada e com expurgo final hoje",
            createdAt = now.minusSeconds(86400 * 30),
            updatedAt = now.minusSeconds(86400 * 30),
            originalCreatedAt = now.minusSeconds(86400 * 30),
            originalTimeZone = "UTC",
            expiresAt = now.minusSeconds(86400 * 2), // expired 2 days ago
            deletedAt = now.minusSeconds(86400 * 30),
            purgeAfter = now.plusSeconds(1800), // purge in 30 minutes (today)
        )
        assertEquals("Nota efêmera expirada · Exclusão definitiva hoje", formatPurgeCountdown(entry, now))
    }

    @Test
    fun deletedRowDescriptionWithBlankCountdownAndShortSnippet() {
        val descEmpty = deletedRowDescription("28 de setembro", "", "Texto simples da nota")
        assertEquals("Nota excluída de 28 de setembro. Conteúdo: Texto simples da nota", descEmpty)

        val descBlank = deletedRowDescription("28 de setembro", "   ", "Texto simples da nota")
        assertEquals("Nota excluída de 28 de setembro. Conteúdo: Texto simples da nota", descBlank)
    }

    @Test
    fun deletedRowDescriptionWithActiveCountdownAndTruncationAtEightyChars() {
        val longSnippet = "Esta é uma memória muito longa que ultrapassa oitenta caracteres e precisa ser truncada com segurança absoluta no leitor."
        val desc = deletedRowDescription("15 de agosto", "Exclusão definitiva em 10 dias", longSnippet)

        val expectedPrefix = "Nota excluída de 15 de agosto. Exclusão definitiva em 10 dias. Conteúdo: "
        assertEquals(expectedPrefix + longSnippet.take(80), desc)
        assertEquals(80, desc.substringAfter("Conteúdo: ").length)
    }

    @Test
    fun deletedRowDescriptionPreservesEmojisQuotesAndNewlines() {
        val richSnippet = "Nota:\n\"Entre aspas\": reflexão.\n🕊️ ✦ café, emoção."
        val desc = deletedRowDescription("1 de outubro", "Exclusão definitiva hoje", richSnippet)

        assertTrue(desc.startsWith("Nota excluída de 1 de outubro. Exclusão definitiva hoje. Conteúdo: "))
        assertTrue(desc.contains("\"Entre aspas\""))
        assertTrue(desc.contains("café, emoção"))
        assertTrue(desc.contains("🕊️"))
        assertTrue(desc.contains("✦"))
    }

    @Test
    fun deletedRowActionAccessibilityButtonDescriptions() {
        assertEquals("Recuperar esta nota para o Arquivo", deletedRowRecoverButtonDescription())
        assertEquals("Excluir esta nota para sempre agora", deletedRowPurgeButtonDescription())
    }

    @Test
    fun formatPurgeCountdownLeapYearAndMillenniumRetentionDates() {
        // Leap year boundary: 2028-02-28 to 2028-03-01 is 2 days (leap day 29 included)
        val leapNow = Instant.parse("2028-02-28T12:00:00Z")
        val leapEntry = Entry(
            id = "e_leap",
            content = "Nota no ano bissexto",
            createdAt = leapNow.minusSeconds(3600),
            updatedAt = leapNow.minusSeconds(3600),
            originalCreatedAt = leapNow.minusSeconds(3600),
            originalTimeZone = "UTC",
            deletedAt = leapNow.minusSeconds(3600),
            purgeAfter = Instant.parse("2028-03-01T12:00:00Z"),
        )
        assertEquals("Exclusão definitiva em 2 dias", formatPurgeCountdown(leapEntry, leapNow))

        // Non-leap year boundary: 2027-02-28 to 2027-03-01 is 1 day
        val nonLeapNow = Instant.parse("2027-02-28T12:00:00Z")
        val nonLeapEntry = leapEntry.copy(
            createdAt = nonLeapNow.minusSeconds(3600),
            updatedAt = nonLeapNow.minusSeconds(3600),
            originalCreatedAt = nonLeapNow.minusSeconds(3600),
            deletedAt = nonLeapNow.minusSeconds(3600),
            purgeAfter = Instant.parse("2027-03-01T12:00:00Z"),
        )
        assertEquals("Exclusão definitiva em 1 dia", formatPurgeCountdown(nonLeapEntry, nonLeapNow))

        // Millennium boundary
        val millenniumEntry = leapEntry.copy(
            purgeAfter = Instant.parse("3000-01-01T12:00:00Z"),
        )
        val daysTo3000 = ChronoUnit.DAYS.between(leapNow, Instant.parse("3000-01-01T12:00:00Z"))
        assertEquals("Exclusão definitiva em $daysTo3000 dias", formatPurgeCountdown(millenniumEntry, leapNow))
    }
}
