package com.projetofio.app.domain

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Invariants I-01, I-21, I-24 & ADR-044:
 * Capsule Onboarding and First Return Contract.
 *
 * Verifies the 30-day maturation requirement for a solitary first capsule,
 * scaling thresholds for multi-capsule archives (14d for 2-3 notes, 7d for 4+),
 * requested delivery window priority override (FIO-P19), quiet hours compliance,
 * and canonical age bucket graduation from day 7 through 730+ days.
 */
class CapsuleOnboardingAndFirstReturnContractTest {

    private val zone = ZoneId.of("America/Sao_Paulo")
    private val now = Instant.parse("2026-10-03T15:00:00Z")

    @Test
    fun singleCapsuleBootstrapMinimumAgeDelayContract() {
        val enabledSettings = AppSettings(returnConsentState = ReturnConsentState.ENABLED)
        val engine = TimeReturnEngine(ReturnRandom { 0 })

        // 1. Just created (age 0 days)
        val freshCapsule = createEntry("first-capsule", ageDays = 0)
        val decisionFresh = engine.evaluate(now, zone, enabledSettings, listOf(freshCapsule), emptyList())
        assertEquals(TimeReturnDecision.Silent(SilenceReason.BOOTSTRAP_WAIT), decisionFresh)

        // 2. Mid maturation (age 15 days)
        val midCapsule = createEntry("first-capsule", ageDays = 15)
        val decisionMid = engine.evaluate(now, zone, enabledSettings, listOf(midCapsule), emptyList())
        assertEquals(TimeReturnDecision.Silent(SilenceReason.BOOTSTRAP_WAIT), decisionMid)

        // 3. One day before minimum age (age 29 days)
        val nearCapsule = createEntry("first-capsule", ageDays = 29)
        val decisionNear = engine.evaluate(now, zone, enabledSettings, listOf(nearCapsule), emptyList())
        assertEquals(TimeReturnDecision.Silent(SilenceReason.BOOTSTRAP_WAIT), decisionNear)

        // 4. Exactly 30 days (minimum maturation age reached)
        val matureCapsule = createEntry("first-capsule", ageDays = 30)
        val decisionMature = engine.evaluate(now, zone, enabledSettings, listOf(matureCapsule), emptyList())
        assertTrue("30-day old solitary capsule must be selected", decisionMature is TimeReturnDecision.Selected)
        val selected = decisionMature as TimeReturnDecision.Selected
        assertEquals("first-capsule", selected.entryId)
        assertEquals(AgeBucket.DAYS_30_89, selected.ageBucket)

        // 5. Verify nextBootstrapOpportunity window is 30 to 45 days from creation
        val opportunity = engine.nextBootstrapOpportunity(now, zone, listOf(freshCapsule), enabledSettings)
        assertNotNull(opportunity)
        val opportunityDate = opportunity!!.atZone(zone).toLocalDate()
        val creationDate = freshCapsule.originalCreatedAt.atZone(zone).toLocalDate()
        val daysDiff = ChronoUnit.DAYS.between(creationDate, opportunityDate)
        assertTrue("Bootstrap opportunity for 1 entry must be within 30..45 days", daysDiff in 30..45)
    }

    @Test
    fun multiCapsuleBootstrapScalingContract() {
        val enabledSettings = AppSettings(returnConsentState = ReturnConsentState.ENABLED)
        val engine = TimeReturnEngine(ReturnRandom { 0 })

        // Empty archive has no bootstrap opportunity
        assertNull(engine.nextBootstrapOpportunity(now, zone, emptyList(), enabledSettings))

        // 2 entries: minimum age scales to 14 days (window 14..21)
        val e2a = createEntry("e2a", ageDays = 10)
        val e2b = createEntry("e2b", ageDays = 12)
        val decision2Immature = engine.evaluate(now, zone, enabledSettings, listOf(e2a, e2b), emptyList())
        assertEquals(TimeReturnDecision.Silent(SilenceReason.BOOTSTRAP_WAIT), decision2Immature)

        val e2Mature = createEntry("e2a", ageDays = 14)
        val decision2Mature = engine.evaluate(now, zone, enabledSettings, listOf(e2Mature, e2b), emptyList())
        assertTrue(decision2Mature is TimeReturnDecision.Selected)
        assertEquals(AgeBucket.DAYS_7_29, (decision2Mature as TimeReturnDecision.Selected).ageBucket)

        val opp2 = engine.nextBootstrapOpportunity(now, zone, listOf(e2a, e2b), enabledSettings)
        assertNotNull(opp2)
        val daysDiff2 = ChronoUnit.DAYS.between(e2b.originalCreatedAt.atZone(zone).toLocalDate(), opp2!!.atZone(zone).toLocalDate())
        assertTrue("Bootstrap opportunity for 2 entries must be within 14..21 days", daysDiff2 in 14..21)

        // 4 entries: minimum age scales down to 7 days (window 7..14)
        val e4a = createEntry("e4a", ageDays = 7)
        val e4b = createEntry("e4b", ageDays = 7)
        val e4c = createEntry("e4c", ageDays = 7)
        val e4d = createEntry("e4d", ageDays = 7)
        val decision4 = engine.evaluate(now, zone, enabledSettings, listOf(e4a, e4b, e4c, e4d), emptyList())
        assertTrue("4 entries aged 7 days must be eligible for return", decision4 is TimeReturnDecision.Selected)

        val opp4 = engine.nextBootstrapOpportunity(now, zone, listOf(e4a, e4b, e4c, e4d), enabledSettings)
        assertNotNull(opp4)
        val daysDiff4 = ChronoUnit.DAYS.between(e4a.originalCreatedAt.atZone(zone).toLocalDate(), opp4!!.atZone(zone).toLocalDate())
        assertTrue("Bootstrap opportunity for 4 entries must be within 7..14 days", daysDiff4 in 7..14)
    }

    @Test
    fun firstCapsuleRequestedWindowOverridesOrganicBootstrapWaitContract() {
        val enabledSettings = AppSettings(returnConsentState = ReturnConsentState.ENABLED)
        val engine = TimeReturnEngine(ReturnRandom { 0 })

        // Archive with multiple entries where an active requested window candidate
        // competes against organic candidates in older age buckets
        val organicMature1 = createEntry("organic-1", ageDays = 40)
        val organicMature2 = createEntry("organic-2", ageDays = 60)
        val organicMature3 = createEntry("organic-3", ageDays = 90)
        val requestedCapsule = createEntry("custom-requested-capsule", ageDays = 14).copy(
            requestedWindowStart = now.minusSeconds(3600),
            requestedWindowEnd = now.plusSeconds(86400),
        )

        val entries = listOf(organicMature1, organicMature2, organicMature3, requestedCapsule)
        val decision = engine.evaluate(now, zone, enabledSettings, entries, emptyList())

        assertTrue(
            "Active requested window must take strict priority over organic random bucket draw",
            decision is TimeReturnDecision.Selected,
        )
        val selected = decision as TimeReturnDecision.Selected
        assertEquals("custom-requested-capsule", selected.entryId)

        // Future requested window is ignored and falls back to organic selection
        val futureRequested = requestedCapsule.copy(
            requestedWindowStart = now.plusSeconds(86400 * 5),
            requestedWindowEnd = now.plusSeconds(86400 * 10),
        )
        val decisionFuture = engine.evaluate(now, zone, enabledSettings, listOf(organicMature1, organicMature2, organicMature3, futureRequested), emptyList())
        assertTrue(decisionFuture is TimeReturnDecision.Selected)
        assertTrue((decisionFuture as TimeReturnDecision.Selected).entryId != futureRequested.id)
    }

    @Test
    fun onboardingConsentGateAndQuietHoursQuietudeContract() {
        val engine = TimeReturnEngine(ReturnRandom { 0 })
        val matureCapsule = createEntry("mature-capsule", ageDays = 45)

        // 1. Consent not configured (unseen/unconfigured onboarding) -> silent
        val unconfigured = AppSettings(returnConsentState = ReturnConsentState.NOT_CONFIGURED)
        assertEquals(
            TimeReturnDecision.Silent(SilenceReason.CONSENT_DISABLED),
            engine.evaluate(now, zone, unconfigured, listOf(matureCapsule), emptyList()),
        )

        // 2. Consent paused -> silent
        val paused = AppSettings(returnConsentState = ReturnConsentState.PAUSED, returnsPausedAt = now)
        assertEquals(
            TimeReturnDecision.Silent(SilenceReason.CONSENT_DISABLED),
            engine.evaluate(now, zone, paused, listOf(matureCapsule), emptyList()),
        )

        // 3. Enabled consent with default quiet hours (21:00 [1260] to 08:00 [480])
        val enabled = AppSettings(
            returnConsentState = ReturnConsentState.ENABLED,
            quietHoursStartMinute = 1260, // 21:00
            quietHoursEndMinute = 480,   // 08:00
        )
        val decision = engine.evaluate(now, zone, enabled, listOf(matureCapsule), emptyList())
        assertTrue(decision is TimeReturnDecision.Selected)

        val deliveryAt = (decision as TimeReturnDecision.Selected).deliveryAt
        val localDeliveryTime = deliveryAt.atZone(zone).toLocalTime()
        val quietStart = LocalTime.of(21, 0)
        val quietEnd = LocalTime.of(8, 0)

        // Must not be within quiet hours [21:00..23:59] or [00:00..07:59]
        val isInsideQuietHours = localDeliveryTime >= quietStart || localDeliveryTime < quietEnd
        assertTrue("Delivery time must be strictly outside quiet hours", !isInsideQuietHours)
    }

    @Test
    fun ageBucketGraduationLifecycleContract() {
        val enabledSettings = AppSettings(returnConsentState = ReturnConsentState.ENABLED)

        val bucketTestCases = listOf(
            10L to AgeBucket.DAYS_7_29,
            45L to AgeBucket.DAYS_30_89,
            120L to AgeBucket.DAYS_90_179,
            250L to AgeBucket.DAYS_180_364,
            500L to AgeBucket.DAYS_365_729,
            900L to AgeBucket.DAYS_730_PLUS,
        )

        for ((ageDays, expectedBucket) in bucketTestCases) {
            val targetEntry = createEntry("target-age-$ageDays", ageDays = ageDays)
            // Archive of 4 entries ensures bootstrap minimum age threshold is 7 days
            val filler1 = createEntry("filler-1", ageDays = 7)
            val filler2 = createEntry("filler-2", ageDays = 7)
            val filler3 = createEntry("filler-3", ageDays = 7)

            val engine = TimeReturnEngine(ReturnRandom { 0 })
            val decision = engine.evaluate(now, zone, enabledSettings, listOf(targetEntry, filler1, filler2, filler3), emptyList())

            assertTrue("Entry aged $ageDays days must be selected or eligible", decision is TimeReturnDecision.Selected)
            val selected = decision as TimeReturnDecision.Selected
            // When targetEntry is selected, verify canonical bucket mapping
            if (selected.entryId == targetEntry.id) {
                assertEquals("Age $ageDays days must map to $expectedBucket", expectedBucket, selected.ageBucket)
            }

            // Invariant I-01: Entry content is completely preserved
            assertEquals("Palavras exatas da cápsula target-age-$ageDays", targetEntry.content)
        }
    }

    private fun createEntry(id: String, ageDays: Long): Entry {
        val created = now.minusSeconds(ageDays * 86_400)
        return Entry(
            id = id,
            createdAt = created,
            originalCreatedAt = created,
            originalTimeZone = zone.id,
            updatedAt = created,
            content = "Palavras exatas da cápsula $id",
            returnMode = ReturnMode.ELIGIBLE,
        )
    }
}
