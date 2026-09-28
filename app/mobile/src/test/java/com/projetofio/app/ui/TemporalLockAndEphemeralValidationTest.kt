package com.projetofio.app.ui

import java.time.Instant
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TemporalLockAndEphemeralValidationTest {
    private val baseInstant = Instant.parse("2026-09-28T12:00:00Z")

    @Test
    fun validateTemporalLockAgainstExpirationAllowsNullExpiration() {
        val lockInstant = baseInstant.plusSeconds(86400 * 30)
        assertTrue(validateTemporalLockAgainstExpiration(lockInstant, expiresAt = null))
    }

    @Test
    fun validateTemporalLockAgainstExpirationAllowsLockBeforeExpiration() {
        val lockInstant = baseInstant.plusSeconds(86400 * 7) // 7 days
        val expiresAt = baseInstant.plusSeconds(86400 * 30) // 30 days
        assertTrue(validateTemporalLockAgainstExpiration(lockInstant, expiresAt))
    }

    @Test
    fun validateTemporalLockAgainstExpirationRejectsLockEqualOrAfterExpiration() {
        val lockInstant = baseInstant.plusSeconds(86400 * 30) // 30 days
        val expiresAtEqual = baseInstant.plusSeconds(86400 * 30) // 30 days
        val expiresAtBefore = baseInstant.plusSeconds(86400 * 7) // 7 days

        assertFalse(validateTemporalLockAgainstExpiration(lockInstant, expiresAtEqual))
        assertFalse(validateTemporalLockAgainstExpiration(lockInstant, expiresAtBefore))
    }

    @Test
    fun validateEphemeralAgainstTemporalLockAllowsNullLock() {
        val expirationInstant = baseInstant.plusSeconds(86400 * 7)
        assertTrue(validateEphemeralAgainstTemporalLock(expirationInstant, lockedUntil = null))
    }

    @Test
    fun validateEphemeralAgainstTemporalLockAllowsExpirationAfterLock() {
        val lockedUntil = baseInstant.plusSeconds(86400 * 7)
        val expirationInstant = baseInstant.plusSeconds(86400 * 30)
        assertTrue(validateEphemeralAgainstTemporalLock(expirationInstant, lockedUntil))
    }

    @Test
    fun validateEphemeralAgainstTemporalLockRejectsExpirationEqualOrBeforeLock() {
        val lockedUntil = baseInstant.plusSeconds(86400 * 30)
        val expirationEqual = baseInstant.plusSeconds(86400 * 30)
        val expirationBefore = baseInstant.plusSeconds(86400 * 7)

        assertFalse(validateEphemeralAgainstTemporalLock(expirationEqual, lockedUntil))
        assertFalse(validateEphemeralAgainstTemporalLock(expirationBefore, lockedUntil))
    }

    @Test
    fun datePickerMillisAndDatePickerDateRoundTripCleanly() {
        val originalDate = LocalDate.of(2026, 12, 25)
        val millis = datePickerMillis(originalDate)
        val parsedDate = datePickerDate(millis)

        assertEquals(originalDate, parsedDate)
    }
}
