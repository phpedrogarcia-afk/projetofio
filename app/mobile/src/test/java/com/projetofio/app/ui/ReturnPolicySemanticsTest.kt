package com.projetofio.app.ui

import com.projetofio.app.domain.ReturnPolicy
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Validates TalkBack semantics, labels, and delivery-window phrasing for Return Policies
 * (Capsule / TimeSheet) in compliance with Invariants I-24, I-27, and I-28.
 */
class ReturnPolicySemanticsTest {

    @Test
    fun returnPolicyLabelFormatsPresetsAndArbitraryDays() {
        assertEquals("A partir de 1 semana", returnPolicyLabel(7))
        assertEquals("A partir de 1 mês", returnPolicyLabel(30))
        assertEquals("A partir de 3 meses", returnPolicyLabel(90))
        assertEquals("A partir de 1 ano", returnPolicyLabel(365))
        assertEquals("A partir de 14 dias", returnPolicyLabel(14))
        assertEquals("A partir de 60 dias", returnPolicyLabel(60))
    }

    @Test
    fun formatReturnPolicyLabelHandlesAllVariants() {
        assertEquals("Algum dia", formatReturnPolicyLabel(ReturnPolicy.Someday))
        assertEquals("A partir de 1 semana", formatReturnPolicyLabel(ReturnPolicy.InPeriod(7)))
        assertEquals("A partir de 1 mês", formatReturnPolicyLabel(ReturnPolicy.InPeriod(30)))
        assertEquals("A partir de 3 meses", formatReturnPolicyLabel(ReturnPolicy.InPeriod(90)))
        assertEquals("A partir de 1 ano", formatReturnPolicyLabel(ReturnPolicy.InPeriod(365)))
        assertEquals("Nunca", formatReturnPolicyLabel(ReturnPolicy.Never))

        val testDate = LocalDate.of(2026, 12, 25)
        val formattedDate = formatReturnPolicyLabel(ReturnPolicy.OnDate(testDate))
        assertTrue(formattedDate.contains("25"))
        assertTrue(formattedDate.contains("2026"))
    }

    @Test
    fun timeOptionDescriptionWithoutSublabel() {
        val unselected = timeOptionDescription("Algum dia", sublabel = null, selected = false)
        val selected = timeOptionDescription("Algum dia", sublabel = null, selected = true)

        assertEquals("Definir retorno: Algum dia", unselected)
        assertEquals("Definir retorno: Algum dia. Selecionado", selected)
    }

    @Test
    fun timeOptionDescriptionWithSublabel() {
        val label = "A partir de 1 semana"
        val sublabel = "Durante os 7 dias seguintes, esta nota pode voltar."

        val unselected = timeOptionDescription(label, sublabel, selected = false)
        val selected = timeOptionDescription(label, sublabel, selected = true)

        assertEquals("Definir retorno: A partir de 1 semana. Durante os 7 dias seguintes, esta nota pode voltar.", unselected)
        assertEquals("Definir retorno: A partir de 1 semana. Durante os 7 dias seguintes, esta nota pode voltar.. Selecionado", selected)
    }

    @Test
    fun neverPolicyExplicitlyPreservesExclusionInvariant() {
        // Invariant I-24 / I-28: Never policy is an unyielding user exclusion
        val label = formatReturnPolicyLabel(ReturnPolicy.Never)
        assertEquals("Nunca", label)

        val description = timeOptionDescription("Nunca", sublabel = null, selected = true)
        assertEquals("Definir retorno: Nunca. Selecionado", description)
    }

    @Test
    fun returnPolicyLabelsUseWindowDeliverySemantics() {
        // ADR-043 / FIO-P19: Opportunity delivery window, not exact second timer
        listOf(7, 30, 90, 365).forEach { days ->
            val label = returnPolicyLabel(days)
            assertTrue("Expected label for $days days to start with 'A partir de '", label.startsWith("A partir de "))
        }
    }

    @Test
    fun timeOptionDescriptionWithEmptyOrBlankSublabelFallsBackToBaseLabel() {
        val emptySublabel = timeOptionDescription("Algum dia", sublabel = "", selected = false)
        val whitespaceSublabel = timeOptionDescription("Algum dia", sublabel = "   \t\n  ", selected = true)

        assertEquals("Definir retorno: Algum dia", emptySublabel)
        assertEquals("Definir retorno: Algum dia. Selecionado", whitespaceSublabel)
    }

    @Test
    fun formatReturnPolicyLabelSupportsCustomDateFormatter() {
        val testDate = LocalDate.of(2026, 12, 25)
        val isoFormatted = formatReturnPolicyLabel(
            ReturnPolicy.OnDate(testDate),
            java.time.format.DateTimeFormatter.ISO_LOCAL_DATE,
        )
        assertEquals("2026-12-25", isoFormatted)
    }

    @Test
    fun formatReturnPolicyLabelFormatsArbitraryInPeriodDays() {
        assertEquals("A partir de 1 dias", formatReturnPolicyLabel(ReturnPolicy.InPeriod(1)))
        assertEquals("A partir de 14 dias", formatReturnPolicyLabel(ReturnPolicy.InPeriod(14)))
        assertEquals("A partir de 180 dias", formatReturnPolicyLabel(ReturnPolicy.InPeriod(180)))
    }

    @Test
    fun datePickerUtcCalendarConversionPreservesExactLocalDateAcrossLeapAndYearBoundaries() {
        val leapDate = LocalDate.of(2028, 2, 29)
        val yearEndDate = LocalDate.of(2029, 12, 31)

        val leapMillis = datePickerMillis(leapDate)
        val yearEndMillis = datePickerMillis(yearEndDate)

        assertEquals(leapDate, datePickerDate(leapMillis))
        assertEquals(yearEndDate, datePickerDate(yearEndMillis))
    }

    @Test
    fun validateEphemeralAgainstTemporalLockUpholdsUnlockBeforeExpiryInvariant() {
        val now = Instant.parse("2026-10-02T12:00:00Z")
        val lockInstant = now.plusSeconds(86400) // locked for 1 day
        val expiryAfterLock = lockInstant.plusSeconds(3600) // expires 1 hour after unlock
        val expiryBeforeLock = lockInstant.minusSeconds(3600) // expires 1 hour before unlock

        // When lockedUntil is null, any expiration is valid
        assertTrue(validateEphemeralAgainstTemporalLock(expiryAfterLock, lockedUntil = null))
        assertTrue(validateEphemeralAgainstTemporalLock(expiryBeforeLock, lockedUntil = null))

        // Expiration strictly after lockedUntil is valid
        assertTrue(validateEphemeralAgainstTemporalLock(expiryAfterLock, lockedUntil = lockInstant))

        // Expiration equal to or before lockedUntil is invalid (paradoxical note)
        assertFalse(validateEphemeralAgainstTemporalLock(lockInstant, lockedUntil = lockInstant))
        assertFalse(validateEphemeralAgainstTemporalLock(expiryBeforeLock, lockedUntil = lockInstant))
    }

    @Test
    fun calculateEphemeralExpirationInstantAnchorsToStartOfDayAcrossZones() {
        val today = LocalDate.of(2026, 10, 2)
        val daysAhead = 7L

        // In UTC
        val utcInstant = calculateEphemeralExpirationInstant(today, daysAhead, ZoneOffset.UTC)
        assertEquals(Instant.parse("2026-10-09T00:00:00Z"), utcInstant)

        // In America/Sao_Paulo (UTC-3: 00:00 local is 03:00 UTC)
        val spZone = ZoneId.of("America/Sao_Paulo")
        val spInstant = calculateEphemeralExpirationInstant(today, daysAhead, spZone)
        assertEquals(LocalDate.of(2026, 10, 9), spInstant.atZone(spZone).toLocalDate())
        assertEquals(0, spInstant.atZone(spZone).hour)

        // In Asia/Tokyo (UTC+9: 00:00 local is 15:00 previous day UTC)
        val tokyoZone = ZoneId.of("Asia/Tokyo")
        val tokyoInstant = calculateEphemeralExpirationInstant(today, daysAhead, tokyoZone)
        assertEquals(LocalDate.of(2026, 10, 9), tokyoInstant.atZone(tokyoZone).toLocalDate())
        assertEquals(0, tokyoInstant.atZone(tokyoZone).hour)
    }

    @Test
    fun returnPolicyDataClassContractAndEquality() {
        val someday1 = ReturnPolicy.Someday
        val someday2 = ReturnPolicy.Someday
        val never1 = ReturnPolicy.Never
        val inPeriod30a = ReturnPolicy.InPeriod(30)
        val inPeriod30b = ReturnPolicy.InPeriod(30)
        val inPeriod7 = ReturnPolicy.InPeriod(7)
        val date1 = ReturnPolicy.OnDate(LocalDate.of(2026, 12, 25))
        val date2 = ReturnPolicy.OnDate(LocalDate.of(2026, 12, 25))
        val date3 = ReturnPolicy.OnDate(LocalDate.of(2027, 1, 1))

        assertEquals(someday1, someday2)
        assertEquals(inPeriod30a, inPeriod30b)
        assertEquals(inPeriod30a.hashCode(), inPeriod30b.hashCode())
        assertNotEquals(inPeriod30a, inPeriod7)
        assertEquals(date1, date2)
        assertNotEquals(date1, date3)
        assertNotEquals(never1, someday1)
        assertNotEquals(inPeriod30a, date1)
    }

    @Test
    fun timeOptionDescriptionFormattingMaintainsExactPunctuation() {
        val label = "A partir de 1 mês"
        val sublabel = "Pode voltar durante os próximos 30 dias."

        val formattedSelected = timeOptionDescription(label, sublabel, selected = true)
        assertEquals("Definir retorno: A partir de 1 mês. Pode voltar durante os próximos 30 dias.. Selecionado", formattedSelected)

        val formattedUnselected = timeOptionDescription(label, sublabel, selected = false)
        assertEquals("Definir retorno: A partir de 1 mês. Pode voltar durante os próximos 30 dias.", formattedUnselected)

        val noSublabel = timeOptionDescription(label, sublabel = null, selected = false)
        assertEquals("Definir retorno: A partir de 1 mês", noSublabel)
    }

    @Test
    fun datePickerRoundTripConsistencyAcrossEpochAndYearExtremes() {
        val epoch = LocalDate.of(1970, 1, 1)
        val leap2000 = LocalDate.of(2000, 2, 29)
        val centuryEnd = LocalDate.of(2099, 12, 31)

        assertEquals(0L, datePickerMillis(epoch))
        assertEquals(epoch, datePickerDate(datePickerMillis(epoch)))
        assertEquals(leap2000, datePickerDate(datePickerMillis(leap2000)))
        assertEquals(centuryEnd, datePickerDate(datePickerMillis(centuryEnd)))
    }

    @Test
    fun returnPolicyLabelBoundaryAndExtremeValues() {
        assertEquals("A partir de 0 dias", returnPolicyLabel(0))
        assertEquals("A partir de -1 dias", returnPolicyLabel(-1))
        assertEquals("A partir de 1 dias", returnPolicyLabel(1))
        assertEquals("A partir de 1000 dias", returnPolicyLabel(1000))
    }

    @Test
    fun validateEphemeralAgainstTemporalLockMillisecondPrecision() {
        val unlock = Instant.parse("2026-10-02T12:00:00.500Z")
        val expiryExact = unlock
        val expiry1MilliAfter = unlock.plusMillis(1)
        val expiry1MilliBefore = unlock.minusMillis(1)

        // Strict inequality: must unlock BEFORE it expires
        assertFalse(validateEphemeralAgainstTemporalLock(expiryExact, lockedUntil = unlock))
        assertFalse(validateEphemeralAgainstTemporalLock(expiry1MilliBefore, lockedUntil = unlock))
        assertTrue(validateEphemeralAgainstTemporalLock(expiry1MilliAfter, lockedUntil = unlock))

        // Null lockedUntil is universally valid
        assertTrue(validateEphemeralAgainstTemporalLock(expiry1MilliBefore, lockedUntil = null))
    }

    @Test
    fun calculateEphemeralExpirationInstantHandlesLeapYearAndTransitionBoundaries() {
        val leapEve = LocalDate.of(2028, 2, 28)
        val leapDay = LocalDate.of(2028, 2, 29)

        val leapDayInstant = calculateEphemeralExpirationInstant(leapEve, 1L, ZoneOffset.UTC)
        assertEquals(Instant.parse("2028-02-29T00:00:00Z"), leapDayInstant)

        val marchFirstInstant = calculateEphemeralExpirationInstant(leapDay, 1L, ZoneOffset.UTC)
        assertEquals(Instant.parse("2028-03-01T00:00:00Z"), marchFirstInstant)

        val zeroDaysAheadInstant = calculateEphemeralExpirationInstant(leapDay, 0L, ZoneOffset.UTC)
        assertEquals(Instant.parse("2028-02-29T00:00:00Z"), zeroDaysAheadInstant)
    }

    @Test
    fun formatReturnPolicyLabelOnDateHandlesCustomPatternsAndBoundaryYears() {
        val leapDate = LocalDate.of(2028, 2, 29)
        val customFormatter = java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy")
        val formattedLeap = formatReturnPolicyLabel(ReturnPolicy.OnDate(leapDate), customFormatter)
        assertEquals("29/02/2028", formattedLeap)

        val newYear = LocalDate.of(2030, 1, 1)
        val formattedNewYear = formatReturnPolicyLabel(ReturnPolicy.OnDate(newYear), customFormatter)
        assertEquals("01/01/2030", formattedNewYear)
    }

    @Test
    fun timeOptionDescriptionPreservesQuotesSymbolsAndWhitespaceInSublabel() {
        val label = "Personalizado"
        val quotedSublabel = "\"Data escolhida no calendário\""
        val formattedUnselected = timeOptionDescription(label, quotedSublabel, selected = false)
        assertEquals("Definir retorno: Personalizado. \"Data escolhida no calendário\"", formattedUnselected)

        val parenthesizedSublabel = "(conforme selecionado)"
        val formattedSelected = timeOptionDescription(label, parenthesizedSublabel, selected = true)
        assertEquals("Definir retorno: Personalizado. (conforme selecionado). Selecionado", formattedSelected)
    }

    @Test
    fun calculateEphemeralExpirationInstantWithFractionalHourAndExtremeZones() {
        val today = LocalDate.of(2026, 10, 2)
        val daysAhead = 10L

        // Asia/Kolkata is UTC+5:30
        val kolkata = ZoneId.of("Asia/Kolkata")
        val kolkataInstant = calculateEphemeralExpirationInstant(today, daysAhead, kolkata)
        assertEquals(LocalDate.of(2026, 10, 12), kolkataInstant.atZone(kolkata).toLocalDate())
        assertEquals(0, kolkataInstant.atZone(kolkata).hour)
        assertEquals(0, kolkataInstant.atZone(kolkata).minute)

        // Pacific/Chatham is UTC+12:45 / +13:45
        val chatham = ZoneId.of("Pacific/Chatham")
        val chathamInstant = calculateEphemeralExpirationInstant(today, daysAhead, chatham)
        assertEquals(LocalDate.of(2026, 10, 12), chathamInstant.atZone(chatham).toLocalDate())
        assertEquals(0, chathamInstant.atZone(chatham).hour)

        // Pacific/Honolulu is UTC-10
        val honolulu = ZoneId.of("Pacific/Honolulu")
        val honoluluInstant = calculateEphemeralExpirationInstant(today, daysAhead, honolulu)
        assertEquals(LocalDate.of(2026, 10, 12), honoluluInstant.atZone(honolulu).toLocalDate())
        assertEquals(0, honoluluInstant.atZone(honolulu).hour)
    }

    @Test
    fun datePickerMillisAndDateExactTwentyFourHourSpacingAcrossLeapDays() {
        val leapEve = LocalDate.of(2028, 2, 28)
        val leapDay = LocalDate.of(2028, 2, 29)
        val marchFirst = LocalDate.of(2028, 3, 1)

        val eveMillis = datePickerMillis(leapEve)
        val leapMillis = datePickerMillis(leapDay)
        val marchMillis = datePickerMillis(marchFirst)

        assertEquals(86_400_000L, leapMillis - eveMillis)
        assertEquals(86_400_000L, marchMillis - leapMillis)

        // Millennial leap year
        val year2400Leap = LocalDate.of(2400, 2, 29)
        assertEquals(year2400Leap, datePickerDate(datePickerMillis(year2400Leap)))

        // Non-leap century year
        val year2100NonLeap = LocalDate.of(2100, 2, 28)
        assertEquals(year2100NonLeap, datePickerDate(datePickerMillis(year2100NonLeap)))
    }

    @Test
    fun validateEphemeralAgainstTemporalLockWithPastLocksAndFutureExpirations() {
        val now = Instant.parse("2026-10-02T12:00:00Z")
        val pastLock = now.minusSeconds(86400) // locked yesterday
        val futureExpiry = now.plusSeconds(86400) // expires tomorrow
        val olderPastExpiry = now.minusSeconds(86400 * 2) // expired 2 days ago

        assertTrue(validateEphemeralAgainstTemporalLock(futureExpiry, lockedUntil = pastLock))
        assertFalse(validateEphemeralAgainstTemporalLock(olderPastExpiry, lockedUntil = pastLock))

        // Decades-apart multi-year interval
        val lock20Years = now.plusSeconds(86400L * 365 * 20)
        val expiry25Years = now.plusSeconds(86400L * 365 * 25)
        assertTrue(validateEphemeralAgainstTemporalLock(expiry25Years, lockedUntil = lock20Years))
        assertFalse(validateEphemeralAgainstTemporalLock(lock20Years, lockedUntil = expiry25Years))
    }

    @Test
    fun formatReturnPolicyLabelWithExtremePeriodDurations() {
        assertEquals("A partir de 0 dias", formatReturnPolicyLabel(ReturnPolicy.InPeriod(0)))
        assertEquals("A partir de 730 dias", formatReturnPolicyLabel(ReturnPolicy.InPeriod(730)))
        assertEquals("A partir de 3650 dias", formatReturnPolicyLabel(ReturnPolicy.InPeriod(3650)))
        assertEquals("A partir de 36500 dias", formatReturnPolicyLabel(ReturnPolicy.InPeriod(36500)))
    }

    @Test
    fun timeOptionDescriptionWithMultipleSentencesAndTrailingSpaces() {
        val multiSentenceSublabel = "Primeira sentença. Segunda sentença."
        val selected = timeOptionDescription("Em 3 meses", multiSentenceSublabel, selected = true)
        assertEquals("Definir retorno: Em 3 meses. Primeira sentença. Segunda sentença.. Selecionado", selected)

        val unselected = timeOptionDescription("Em 3 meses", multiSentenceSublabel, selected = false)
        assertEquals("Definir retorno: Em 3 meses. Primeira sentença. Segunda sentença.", unselected)

        // Trailing spaces inside sublabel are preserved
        val trailingSpaces = "Texto com espaço no fim   "
        val formattedWithTrailing = timeOptionDescription("Lembrança", trailingSpaces, selected = false)
        assertEquals("Definir retorno: Lembrança. Texto com espaço no fim   ", formattedWithTrailing)
    }

    @Test
    fun timeOptionWindowExplanationAdheresToDeliveryOpportunityInvariant() {
        // ADR-043 / Invariant I-28: delivery window is a 7-day opportunity, not exact second timer
        assertEquals(
            "Durante os 7 dias seguintes, esta nota pode voltar.",
            timeOptionWindowExplanation(),
        )
        assertEquals(
            "Durante os 7 dias a partir da data, esta nota pode voltar.",
            timeOptionDateWindowExplanation(),
        )

        assertTrue(timeOptionWindowExplanation().contains("7 dias seguintes"))
        assertTrue(timeOptionWindowExplanation().contains("pode voltar"))
        assertTrue(timeOptionDateWindowExplanation().contains("a partir da data"))
    }

    @Test
    fun timeOptionClickLabelAndDatePickerActionDescriptions() {
        assertEquals("Definir retorno para Algum dia", timeOptionClickLabel("Algum dia"))
        assertEquals("Definir retorno para A partir de 1 semana", timeOptionClickLabel("A partir de 1 semana"))
        assertEquals("Definir retorno para Nunca", timeOptionClickLabel("Nunca"))
        assertEquals("Definir retorno para Escolher uma data", timeOptionClickLabel("Escolher uma data"))

        assertEquals("Confirmar data escolhida", timePickerConfirmButtonDescription())
        assertEquals("Cancelar escolha de data", timePickerCancelButtonDescription())
    }

    @Test
    fun returnPolicyNeverInvariantUpholdsZeroReturnOpportunities() {
        // Invariant I-24 / I-28: Never policy is an unyielding user exclusion
        assertEquals("Nunca", formatReturnPolicyLabel(ReturnPolicy.Never))

        val unselected = timeOptionDescription("Nunca", sublabel = null, selected = false)
        assertEquals("Definir retorno: Nunca", unselected)

        val selected = timeOptionDescription("Nunca", sublabel = null, selected = true)
        assertEquals("Definir retorno: Nunca. Selecionado", selected)

        assertEquals("Definir retorno para Nunca", timeOptionClickLabel("Nunca"))
    }

    @Test
    fun datePickerCalendarBoundaryLeapCenturyYearConversions() {
        // Millennial and century leap boundaries
        val leap2000 = LocalDate.of(2000, 2, 29)
        val nonLeap2100 = LocalDate.of(2100, 2, 28)
        val epoch = LocalDate.of(1970, 1, 1)

        assertEquals(leap2000, datePickerDate(datePickerMillis(leap2000)))
        assertEquals(nonLeap2100, datePickerDate(datePickerMillis(nonLeap2100)))
        assertEquals(epoch, datePickerDate(datePickerMillis(epoch)))

        // Verify exact UTC epoch-day multiplication (86,400,000 millis per civil day)
        val date2028 = LocalDate.of(2028, 2, 29)
        assertEquals(date2028.toEpochDay() * 86_400_000L, datePickerMillis(date2028))
    }

    @Test
    fun calculateEphemeralExpirationInstantPreservesLocalCalendarDayAcrossExtremeTimeZones() {
        // New Year eve crossing into 2027
        val newYearEve = LocalDate.of(2026, 12, 31)
        val daysAhead = 1L

        val zones = listOf(
            ZoneOffset.UTC,
            ZoneId.of("America/Sao_Paulo"),
            ZoneId.of("Asia/Tokyo"),
            ZoneId.of("Pacific/Kiritimati"), // Earliest civil timezone on earth: UTC+14
        )

        for (zone in zones) {
            val instant = calculateEphemeralExpirationInstant(newYearEve, daysAhead, zone)
            val zonedDateTime = instant.atZone(zone)
            assertEquals("Expected year 2027 in zone $zone", 2027, zonedDateTime.year)
            assertEquals("Expected month 1 in zone $zone", 1, zonedDateTime.monthValue)
            assertEquals("Expected day 1 in zone $zone", 1, zonedDateTime.dayOfMonth)
            assertEquals("Expected hour 0 (midnight) in zone $zone", 0, zonedDateTime.hour)
            assertEquals("Expected minute 0 in zone $zone", 0, zonedDateTime.minute)
            assertEquals("Expected second 0 in zone $zone", 0, zonedDateTime.second)
        }
    }
}

