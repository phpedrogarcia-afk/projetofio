package com.projetofio.app.ui

import com.projetofio.app.domain.Entry
import com.projetofio.app.domain.EntrySource
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Validates motion reduction, TalkBack suppression, and deterministic botanical patina calculations.
 *
 * Adheres to:
 * - ADR-045: Decorative motif suppression under Reduced Motion or active TalkBack.
 * - Invariant I-08: No streaks, badges, or gamification; age is purely calculated from the first entry's life.
 * - Invariant I-01 / I-04: Robust timezone formatting with fail-safe fallback to UTC.
 */
class MotionReducedTest {

    private val baseInstant = Instant.parse("2026-09-28T12:00:00Z")

    @Test
    fun isMotionOrTalkBackSuppressedReturnsTrueWhenDurationScaleIsZeroOrNegative() {
        assertTrue(isMotionOrTalkBackSuppressed(animatorDurationScale = 0f, isTalkBackActive = false))
        assertTrue(isMotionOrTalkBackSuppressed(animatorDurationScale = -1f, isTalkBackActive = false))
    }

    @Test
    fun isMotionOrTalkBackSuppressedReturnsTrueWhenTalkBackIsActiveRegardlessOfScale() {
        assertTrue(isMotionOrTalkBackSuppressed(animatorDurationScale = 1f, isTalkBackActive = true))
        assertTrue(isMotionOrTalkBackSuppressed(animatorDurationScale = 0.5f, isTalkBackActive = true))
    }

    @Test
    fun isMotionOrTalkBackSuppressedReturnsFalseOnlyWhenMotionEnabledAndTalkBackInactive() {
        assertFalse(isMotionOrTalkBackSuppressed(animatorDurationScale = 1f, isTalkBackActive = false))
        assertFalse(isMotionOrTalkBackSuppressed(animatorDurationScale = 0.5f, isTalkBackActive = false))
    }

    @Test
    fun calculatePatinaAgeDaysHandlesNullAndFutureDatesSafely() {
        assertEquals(0, calculatePatinaAgeDays(firstEntryAt = null, now = baseInstant))

        val futureInstant = baseInstant.plusSeconds(86400 * 2)
        assertEquals(0, calculatePatinaAgeDays(firstEntryAt = futureInstant, now = baseInstant))
    }

    @Test
    fun calculatePatinaAgeDaysComputesExactElapsedDaysDeterministically() {
        val now = baseInstant
        val day1 = now.minusSeconds(86400 * 1)
        val day7 = now.minusSeconds(86400 * 7)
        val day30 = now.minusSeconds(86400 * 30)
        val day180 = now.minusSeconds(86400 * 180)

        assertEquals(1, calculatePatinaAgeDays(firstEntryAt = day1, now = now))
        assertEquals(7, calculatePatinaAgeDays(firstEntryAt = day7, now = now))
        assertEquals(30, calculatePatinaAgeDays(firstEntryAt = day30, now = now))
        assertEquals(180, calculatePatinaAgeDays(firstEntryAt = day180, now = now))
    }

    @Test
    fun shouldShowPatinaLeafEnforcesThresholdBoundaries() {
        // Base leaf (index 0) always shown if motif draws
        assertTrue(shouldShowPatinaLeaf(0, 0))
        assertTrue(shouldShowPatinaLeaf(0, 5))
        assertTrue(shouldShowPatinaLeaf(0, 100))

        // Leaf 1: threshold 7 days
        assertFalse(shouldShowPatinaLeaf(1, 0))
        assertFalse(shouldShowPatinaLeaf(1, 6))
        assertTrue(shouldShowPatinaLeaf(1, 7))
        assertTrue(shouldShowPatinaLeaf(1, 29))

        // Leaf 2: threshold 30 days
        assertFalse(shouldShowPatinaLeaf(2, 29))
        assertTrue(shouldShowPatinaLeaf(2, 30))
        assertTrue(shouldShowPatinaLeaf(2, 179))

        // Leaf 3: threshold 180 days
        assertFalse(shouldShowPatinaLeaf(3, 179))
        assertTrue(shouldShowPatinaLeaf(3, 180))
        assertTrue(shouldShowPatinaLeaf(3, 365))

        // Invalid leaf indices
        assertFalse(shouldShowPatinaLeaf(-1, 200))
        assertFalse(shouldShowPatinaLeaf(4, 200))
    }

    @Test
    fun displayDateFormatsLocalizedBrazilianDateTimeAndFallsBackGracefully() {
        val entryUtc = Entry(
            id = "e1",
            createdAt = baseInstant,
            originalCreatedAt = baseInstant,
            originalTimeZone = "UTC",
            updatedAt = baseInstant,
            source = EntrySource.NATIVE,
            content = "Nota de teste",
        )
        val formattedUtc = displayDate(entryUtc)
        assertTrue(formattedUtc.contains("2026"))

        val entrySp = entryUtc.copy(originalTimeZone = "America/Sao_Paulo")
        val formattedSp = displayDate(entrySp)
        assertTrue(formattedSp.contains("2026"))

        val entryNullZone = entryUtc.copy(originalTimeZone = null)
        val formattedNull = displayDate(entryNullZone)
        assertTrue(formattedNull.contains("2026"))

        val entryCorruptZone = entryUtc.copy(originalTimeZone = "Invalid/NonExistentZone123")
        val formattedCorrupt = displayDate(entryCorruptZone)
        assertTrue(formattedCorrupt.contains("2026"))
    }

    @Test
    fun displayDayFormatsPortuguesePatternAndFallsBackGracefully() {
        val entry = Entry(
            id = "e2",
            createdAt = baseInstant,
            originalCreatedAt = baseInstant,
            originalTimeZone = "America/Sao_Paulo",
            updatedAt = baseInstant,
            source = EntrySource.NATIVE,
            content = "Nota de teste para dia",
        )
        val daySp = displayDay(entry)
        assertTrue(daySp.contains("2026"))
        assertTrue(daySp.contains("setembro") || daySp.contains("28"))

        val dayCorrupt = displayDay(entry.copy(originalTimeZone = "CorruptZone456"))
        assertTrue(dayCorrupt.contains("2026"))
        assertTrue(dayCorrupt.contains("28"))
    }

    @Test
    fun calculatePatinaAgeDaysRequiresFullTwentyFourHoursToIncrement() {
        val now = baseInstant
        val twentyThreeHoursAgo = now.minusSeconds(3600 * 23)
        val exactTwentyFourHoursAgo = now.minusSeconds(3600 * 24)
        val twentyFiveHoursAgo = now.minusSeconds(3600 * 25)

        // Sub-day intervals yield 0 elapsed days
        assertEquals(0, calculatePatinaAgeDays(firstEntryAt = twentyThreeHoursAgo, now = now))
        // Exactly 24 hours yields 1 day
        assertEquals(1, calculatePatinaAgeDays(firstEntryAt = exactTwentyFourHoursAgo, now = now))
        // 25 hours yields 1 day
        assertEquals(1, calculatePatinaAgeDays(firstEntryAt = twentyFiveHoursAgo, now = now))
    }

    @Test
    fun isMotionOrTalkBackSuppressedExhaustiveTruthTable() {
        // (scale, talkback) -> expected suppressed
        val truthTable = listOf(
            Triple(0f, false, true),
            Triple(0f, true, true),
            Triple(-0.5f, false, true),
            Triple(-1f, true, true),
            Triple(1.0f, false, false),
            Triple(0.5f, false, false),
            Triple(1.5f, false, false),
            Triple(1.0f, true, true),
            Triple(2.0f, true, true),
        )

        for ((scale, talkBack, expected) in truthTable) {
            val result = isMotionOrTalkBackSuppressed(scale, talkBack)
            assertEquals("Scale=$scale TalkBack=$talkBack must yield $expected", expected, result)
        }
    }

    @Test
    fun shouldShowPatinaLeafTransitionsAtExactThresholdBoundaries() {
        // 6 vs 7 days for Leaf 1
        assertFalse("Leaf 1 must be hidden on day 6", shouldShowPatinaLeaf(1, 6))
        assertTrue("Leaf 1 must be visible on day 7", shouldShowPatinaLeaf(1, 7))

        // 29 vs 30 days for Leaf 2
        assertFalse("Leaf 2 must be hidden on day 29", shouldShowPatinaLeaf(2, 29))
        assertTrue("Leaf 2 must be visible on day 30", shouldShowPatinaLeaf(2, 30))

        // 179 vs 180 days for Leaf 3
        assertFalse("Leaf 3 must be hidden on day 179", shouldShowPatinaLeaf(3, 179))
        assertTrue("Leaf 3 must be visible on day 180", shouldShowPatinaLeaf(3, 180))

        // Out-of-bounds leaf indices are always false regardless of longevity
        for (invalidIndex in listOf(-1, -10, 4, 5, 100)) {
            assertFalse("Invalid leaf $invalidIndex must never show", shouldShowPatinaLeaf(invalidIndex, ageDays = 1000))
        }
    }

    @Test
    fun displayDayFormatsPortugueseDatePatternConsistentlyAcrossMonths() {
        // Leap day
        val leapInstant = Instant.parse("2028-02-29T12:00:00Z")
        val leapEntry = Entry(
            id = "leap",
            createdAt = leapInstant,
            originalCreatedAt = leapInstant,
            originalTimeZone = "UTC",
            updatedAt = leapInstant,
            source = EntrySource.NATIVE,
            content = "Nota de ano bissexto",
        )
        assertEquals("29 de fevereiro de 2028", displayDay(leapEntry))

        // First day of month (no leading zero)
        val firstDayInstant = Instant.parse("2027-01-01T12:00:00Z")
        val firstDayEntry = leapEntry.copy(originalCreatedAt = firstDayInstant)
        assertEquals("1 de janeiro de 2027", displayDay(firstDayEntry))

        // End of year
        val yearEndInstant = Instant.parse("2026-12-31T23:00:00Z")
        val yearEndEntry = leapEntry.copy(originalCreatedAt = yearEndInstant)
        assertEquals("31 de dezembro de 2026", displayDay(yearEndEntry))
    }

    @Test
    fun displayDateLocalizedHourAndMinuteFormatting() {
        // Morning in SP (UTC 11:05 -> SP 08:05)
        val morningInstant = Instant.parse("2026-09-28T11:05:00Z")
        val morningEntry = Entry(
            id = "morning",
            createdAt = morningInstant,
            originalCreatedAt = morningInstant,
            originalTimeZone = "America/Sao_Paulo",
            updatedAt = morningInstant,
            source = EntrySource.NATIVE,
            content = "Manhã fresca",
        )
        val morningFormatted = displayDate(morningEntry)
        assertTrue(morningFormatted.contains("08:05") || morningFormatted.contains("8:05"))
        assertTrue(morningFormatted.contains("28"))

        // Midnight in SP (UTC 03:00 -> SP 00:00)
        val midnightInstant = Instant.parse("2026-09-29T03:00:00Z")
        val midnightEntry = morningEntry.copy(originalCreatedAt = midnightInstant)
        val midnightFormatted = displayDate(midnightEntry)
        assertTrue(midnightFormatted.contains("00:00") || midnightFormatted.contains("0:00"))
    }

    @Test
    fun calculatePatinaAgeDaysWithExtremeLongevityAndLeapYears() {
        val now = baseInstant
        val fiveYearsAgo = now.minusSeconds(86400L * 1825)
        val twentyYearsAgo = now.minusSeconds(86400L * 7300)

        assertEquals(1825, calculatePatinaAgeDays(firstEntryAt = fiveYearsAgo, now = now))
        assertEquals(7300, calculatePatinaAgeDays(firstEntryAt = twentyYearsAgo, now = now))
    }

    @Test
    fun shouldShowPatinaLeafCompleteFullBloomAtAndAbove180Days() {
        for (age in listOf(180, 365, 1000)) {
            assertTrue("Base leaf must show at age $age", shouldShowPatinaLeaf(0, age))
            assertTrue("Leaf 1 must show at age $age", shouldShowPatinaLeaf(1, age))
            assertTrue("Leaf 2 must show at age $age", shouldShowPatinaLeaf(2, age))
            assertTrue("Leaf 3 must show at age $age", shouldShowPatinaLeaf(3, age))

            assertFalse("Leaf 4 must never show at age $age", shouldShowPatinaLeaf(4, age))
            assertFalse("Leaf -1 must never show at age $age", shouldShowPatinaLeaf(-1, age))
        }
    }

    @Test
    fun isMotionOrTalkBackSuppressedFloatingPointBoundaries() {
        // Exact float zero and negative zero
        assertTrue(isMotionOrTalkBackSuppressed(0.0f, isTalkBackActive = false))
        assertTrue(isMotionOrTalkBackSuppressed(-0.0f, isTalkBackActive = false))

        // Infinitesimal positive scale does NOT suppress motion when TalkBack is off
        assertFalse(isMotionOrTalkBackSuppressed(Float.MIN_VALUE, isTalkBackActive = false))
        assertFalse(isMotionOrTalkBackSuppressed(0.0001f, isTalkBackActive = false))

        // TalkBack active always suppresses regardless of scale
        assertTrue(isMotionOrTalkBackSuppressed(Float.MIN_VALUE, isTalkBackActive = true))
        assertTrue(isMotionOrTalkBackSuppressed(0.0001f, isTalkBackActive = true))
    }

    @Test
    fun displayDateFallbackWhenTimeZoneIsWhitespaceOrCorrupt() {
        val entryWhitespace = Entry(
            id = "e_ws",
            createdAt = baseInstant,
            originalCreatedAt = baseInstant,
            originalTimeZone = "   ",
            updatedAt = baseInstant,
            source = EntrySource.NATIVE,
            content = "Nota com fuso em branco",
        )
        val formattedWs = displayDate(entryWhitespace)
        assertTrue(formattedWs.contains("2026"))
        assertTrue(formattedWs.contains("28"))

        val entryCorrupt = entryWhitespace.copy(originalTimeZone = "Null/Island_Nowhere")
        val formattedCorrupt = displayDate(entryCorrupt)
        assertTrue(formattedCorrupt.contains("2026"))
        assertTrue(formattedCorrupt.contains("28"))
    }

    @Test
    fun displayDaySingleDigitDayFormattingAndPortugueseMonthCasing() {
        val mayFifthInstant = Instant.parse("2026-05-05T10:00:00Z")
        val mayEntry = Entry(
            id = "may5",
            createdAt = mayFifthInstant,
            originalCreatedAt = mayFifthInstant,
            originalTimeZone = "UTC",
            updatedAt = mayFifthInstant,
            source = EntrySource.NATIVE,
            content = "Quinto dia de maio",
        )
        val formatted = displayDay(mayEntry)
        assertEquals("5 de maio de 2026", formatted)
        assertTrue("Day must be '5', not '05'", formatted.startsWith("5 de"))
        assertTrue("Month must be lowercase 'maio'", formatted.contains("maio"))
    }
}
