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
}
