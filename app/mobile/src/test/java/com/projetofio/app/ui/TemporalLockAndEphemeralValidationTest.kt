package com.projetofio.app.ui

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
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

    @Test
    fun calculateLockInstantCorrectlyAnchorsToStartOfDayAcrossTimeZones() {
        val date = LocalDate.of(2027, 4, 15)
        val utcZone = ZoneOffset.UTC
        val spZone = java.time.ZoneId.of("America/Sao_Paulo")
        val tokyoZone = java.time.ZoneId.of("Asia/Tokyo")

        val utcInstant = calculateLockInstant(date, utcZone)
        val spInstant = calculateLockInstant(date, spZone)
        val tokyoInstant = calculateLockInstant(date, tokyoZone)

        assertEquals(date.atStartOfDay(utcZone).toInstant(), utcInstant)
        assertEquals(date.atStartOfDay(spZone).toInstant(), spInstant)
        assertEquals(date.atStartOfDay(tokyoZone).toInstant(), tokyoInstant)
    }

    @Test
    fun formatLockDateProducesReadablePortugueseDateFormat() {
        val christmas = LocalDate.of(2026, 12, 25)
        val newYear = LocalDate.of(2027, 1, 1)

        assertEquals("25 de dezembro de 2026", formatLockDate(christmas))
        assertEquals("1 de janeiro de 2027", formatLockDate(newYear))
    }

    @Test
    fun isLockDateValidRejectsTodayAndPastDates() {
        val today = LocalDate.of(2026, 9, 28)
        val yesterday = today.minusDays(1)
        val tomorrow = today.plusDays(1)
        val zone = ZoneOffset.UTC

        assertFalse(isLockDateValid(today, today, expiresAt = null, zoneId = zone))
        assertFalse(isLockDateValid(yesterday, today, expiresAt = null, zoneId = zone))
        assertTrue(isLockDateValid(tomorrow, today, expiresAt = null, zoneId = zone))
    }

    @Test
    fun isLockDateValidEnforcesEphemeralExpirationBound() {
        val today = LocalDate.of(2026, 9, 28)
        val zone = ZoneOffset.UTC
        val expiresAt = today.plusDays(10).atStartOfDay(zone).toInstant()

        // 5 days ahead (strictly before expiration) is valid
        val validDate = today.plusDays(5)
        assertTrue(isLockDateValid(validDate, today, expiresAt, zone))

        // 10 days ahead (equal to expiration) is invalid
        val equalDate = today.plusDays(10)
        assertFalse(isLockDateValid(equalDate, today, expiresAt, zone))

        // 15 days ahead (after expiration) is invalid
        val afterDate = today.plusDays(15)
        assertFalse(isLockDateValid(afterDate, today, expiresAt, zone))
    }

    @Test
    fun calculatePresetLockDateAddsExactDaysRespectingLeapYears() {
        val baseDate = LocalDate.of(2026, 9, 28)
        assertEquals(LocalDate.of(2026, 10, 5), calculatePresetLockDate(baseDate, 7))
        assertEquals(LocalDate.of(2026, 10, 28), calculatePresetLockDate(baseDate, 30))
        assertEquals(LocalDate.of(2026, 12, 27), calculatePresetLockDate(baseDate, 90))
        assertEquals(LocalDate.of(2027, 9, 28), calculatePresetLockDate(baseDate, 365))

        // Leap year: 2028 is a leap year
        val leapBase = LocalDate.of(2028, 2, 1)
        assertEquals(LocalDate.of(2028, 2, 29), calculatePresetLockDate(leapBase, 28))
    }

    @Test
    fun validateTemporalLockAgainstExpirationRejectsExactSameMillisecond() {
        val lockInstant = baseInstant.plusSeconds(3600)
        val expiresAtSame = Instant.ofEpochMilli(lockInstant.toEpochMilli())

        // Same millisecond must fail closed
        assertFalse(validateTemporalLockAgainstExpiration(lockInstant, expiresAtSame))
    }

    @Test
    fun isLockDateValidAcceptsAndRejectsLeapYearBoundaries() {
        val today = LocalDate.of(2028, 2, 28)
        val leapDay = LocalDate.of(2028, 2, 29)
        val zone = ZoneOffset.UTC

        // Leap day is tomorrow -> valid
        assertTrue(isLockDateValid(leapDay, today, expiresAt = null, zoneId = zone))

        // When today is leap day, leap day itself is not in the future -> invalid
        assertFalse(isLockDateValid(leapDay, leapDay, expiresAt = null, zoneId = zone))
    }

    @Test
    fun calculateEphemeralExpirationInstantCalculatesStartOfDayAcrossTimeZones() {
        val today = LocalDate.of(2026, 9, 28)
        val utcZone = ZoneOffset.UTC
        val spZone = java.time.ZoneId.of("America/Sao_Paulo")
        val tokyoZone = java.time.ZoneId.of("Asia/Tokyo")

        val utcInstant = calculateEphemeralExpirationInstant(today, daysAhead = 7, zoneId = utcZone)
        val spInstant = calculateEphemeralExpirationInstant(today, daysAhead = 7, zoneId = spZone)
        val tokyoInstant = calculateEphemeralExpirationInstant(today, daysAhead = 7, zoneId = tokyoZone)

        assertEquals(today.plusDays(7).atStartOfDay(utcZone).toInstant(), utcInstant)
        assertEquals(today.plusDays(7).atStartOfDay(spZone).toInstant(), spInstant)
        assertEquals(today.plusDays(7).atStartOfDay(tokyoZone).toInstant(), tokyoInstant)
    }

    @Test
    fun calculateEphemeralExpirationInstantPresetsMatchExactDays() {
        val today = LocalDate.of(2026, 9, 28)
        val zone = ZoneOffset.UTC

        val twoDaysInstant = calculateEphemeralExpirationInstant(today, daysAhead = 2, zoneId = zone)
        val oneWeekInstant = calculateEphemeralExpirationInstant(today, daysAhead = 7, zoneId = zone)
        val oneMonthInstant = calculateEphemeralExpirationInstant(today, daysAhead = 30, zoneId = zone)

        assertEquals(LocalDate.of(2026, 9, 30).atStartOfDay(zone).toInstant(), twoDaysInstant)
        assertEquals(LocalDate.of(2026, 10, 5).atStartOfDay(zone).toInstant(), oneWeekInstant)
        assertEquals(LocalDate.of(2026, 10, 28).atStartOfDay(zone).toInstant(), oneMonthInstant)
    }

    @Test
    fun validateEphemeralAgainstTemporalLockRejectsExactSameMillisecond() {
        val lockInstant = baseInstant.plusSeconds(3600)
        val expirationSame = Instant.ofEpochMilli(lockInstant.toEpochMilli())

        // Same millisecond must fail closed
        assertFalse(validateEphemeralAgainstTemporalLock(expirationSame, lockedUntil = lockInstant))
    }
}

