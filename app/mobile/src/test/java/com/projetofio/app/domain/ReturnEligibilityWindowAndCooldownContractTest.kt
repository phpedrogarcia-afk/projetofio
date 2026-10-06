package com.projetofio.app.domain

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Invariants I-01, I-05, I-14, I-17 & ADR-041:
 * Return Eligibility Window, Cooldown, and Bootstrap Aging Contract.
 *
 * Verifies:
 * 1. 7-day frequency cap / cooldown enforcement and immunity for cancelled attempts.
 * 2. Bootstrap aging thresholds sensitivity based on corpus size (7d / 14d / 30d tiers).
 * 3. Entry-level eligibility exclusion gates (age < 7d, locked, expired, never, deduplication).
 * 4. Explicit requested delivery window priority (FIO-P19 A1) and oldest-request tie-breaking.
 * 5. Quiet hours delivery calculation and age-bucket taxonomy mapping.
 */
class ReturnEligibilityWindowAndCooldownContractTest {

    private val now = Instant.parse("2026-10-06T14:30:00Z")
    private val zone = ZoneId.of("America/Sao_Paulo")
    private val deterministicRandom = ReturnRandom { _ -> 0 }
    private val engine = TimeReturnEngine(deterministicRandom)

    private val enabledSettings = AppSettings(
        returnConsentState = ReturnConsentState.ENABLED,
        quietHoursStartMinute = 22 * 60, // 22:00
        quietHoursEndMinute = 7 * 60,   // 07:00
    )

    private fun createEntry(
        id: String,
        daysAgo: Long,
        content: String = "Palavras guardadas para o futuro.",
        returnMode: ReturnMode = ReturnMode.ELIGIBLE,
        lockedUntil: Instant? = null,
        expiresAt: Instant? = null,
        deletedAt: Instant? = null,
        purgeAfter: Instant? = null,
        requestedWindowStart: Instant? = null,
        requestedWindowEnd: Instant? = null,
    ): Entry {
        val instant = now.minus(daysAgo * 86400, ChronoUnit.SECONDS)
        return Entry(
            id = id,
            createdAt = instant,
            originalCreatedAt = instant,
            originalTimeZone = zone.id,
            updatedAt = instant,
            source = EntrySource.NATIVE,
            content = content,
            returnMode = returnMode,
            lockedUntil = lockedUntil,
            expiresAt = expiresAt,
            deletedAt = deletedAt,
            purgeAfter = purgeAfter,
            requestedWindowStart = requestedWindowStart,
            requestedWindowEnd = requestedWindowEnd,
        )
    }

    private fun createAttempt(
        id: String,
        entryId: String,
        state: ReturnState,
        createdAt: Instant,
        cancelledAt: Instant? = null,
        cancelReason: ReturnCancelReason? = null,
    ): ReturnAttempt {
        val windowEnd = createdAt.plus(24, ChronoUnit.HOURS)
        return ReturnAttempt(
            id = id,
            entryId = entryId,
            state = state,
            createdAt = createdAt,
            windowStart = createdAt,
            windowEnd = windowEnd,
            scheduledAt = createdAt,
            cancelledAt = cancelledAt,
            cancelReason = cancelReason,
            ageBucket = AgeBucket.DAYS_30_89,
        )
    }

    /**
     * ADR-041 & Invariant I-05:
     * 7-day minimum frequency cap prevents badgering the user.
     * Cancelled returns do NOT penalize the user and are immune from triggering the cap.
     */
    @Test
    fun sevenDayFrequencyCapAndCancelledImmunityContract() {
        val matureEntries = listOf(
            createEntry("e1", daysAgo = 60),
            createEntry("e2", daysAgo = 50),
            createEntry("e3", daysAgo = 40),
            createEntry("e4", daysAgo = 30),
        )

        // Scenario 1a: Pending attempt (state = NOTIFIED) -> PENDING_RETURN
        val pendingAttempt = createAttempt(
            id = "att-pending",
            entryId = "e1",
            state = ReturnState.NOTIFIED,
            createdAt = now.minus(2, ChronoUnit.DAYS),
        )
        val decisionPending = engine.evaluate(now, zone, enabledSettings, matureEntries, listOf(pendingAttempt))
        assertTrue("Pending attempt must trigger PENDING_RETURN", decisionPending is TimeReturnDecision.Silent)
        assertEquals(SilenceReason.PENDING_RETURN, (decisionPending as TimeReturnDecision.Silent).reason)

        // Scenario 1b: Completed terminal attempt within 7 days (state = DISMISSED from 6 days, 23 hours ago) -> FREQUENCY_CAP
        val recentDismissedAttempt = createAttempt(
            id = "att-recent-dismissed",
            entryId = "e1",
            state = ReturnState.DISMISSED,
            createdAt = now.minus(6, ChronoUnit.DAYS).minus(23, ChronoUnit.HOURS),
        )
        val decisionRecent = engine.evaluate(now, zone, enabledSettings, matureEntries, listOf(recentDismissedAttempt))
        assertTrue("Recent completed attempt must trigger FREQUENCY_CAP", decisionRecent is TimeReturnDecision.Silent)
        assertEquals(SilenceReason.FREQUENCY_CAP, (decisionRecent as TimeReturnDecision.Silent).reason)

        // Scenario 2: Completed attempt from 7 days + 1 hour ago -> PASSES frequency cap
        val pastAttempt = createAttempt(
            id = "att-past",
            entryId = "e1",
            state = ReturnState.OPENED,
            createdAt = now.minus(7, ChronoUnit.DAYS).minus(1, ChronoUnit.HOURS),
        )
        val decisionPast = engine.evaluate(now, zone, enabledSettings, matureEntries, listOf(pastAttempt))
        assertTrue("Attempt older than 7 days must pass frequency cap", decisionPast is TimeReturnDecision.Selected)

        // Scenario 3: Cancelled attempt from 2 days ago -> IMMUNE to frequency cap (Invariant I-05)
        val cancelledAttempt = createAttempt(
            id = "att-cancelled",
            entryId = "e1",
            state = ReturnState.CANCELLED,
            createdAt = now.minus(2, ChronoUnit.DAYS),
            cancelledAt = now.minus(2, ChronoUnit.DAYS),
            cancelReason = ReturnCancelReason.PAUSED,
        )
        val decisionCancelled = engine.evaluate(now, zone, enabledSettings, matureEntries, listOf(cancelledAttempt))
        assertTrue("Cancelled attempt must not trigger frequency cap", decisionCancelled is TimeReturnDecision.Selected)

        // Scenario 4: Other terminal non-cancelled states within 7 days (EXPIRED) trigger cap
        val expiredAttempt = createAttempt(
            id = "att-expired",
            entryId = "e1",
            state = ReturnState.EXPIRED,
            createdAt = now.minus(3, ChronoUnit.DAYS),
        )
        val decisionExpired = engine.evaluate(now, zone, enabledSettings, matureEntries, listOf(expiredAttempt))
        assertEquals(SilenceReason.FREQUENCY_CAP, (decisionExpired as TimeReturnDecision.Silent).reason)
    }

    /**
     * ADR-041 Bootstrap Rules:
     * Minimum age required of the oldest active entry scales inversely with corpus size:
     * >= 4 entries: 7 days
     * 2..3 entries: 14 days
     * 1 entry: 30 days
     * 0 entries: infinite wait
     */
    @Test
    fun bootstrapAgingTiersCorpusSizeSensitivityContract() {
        // Tier 1: 4+ entries requires oldest entry >= 7 days
        val corpus4Young = listOf(
            createEntry("e1", daysAgo = 6),
            createEntry("e2", daysAgo = 5),
            createEntry("e3", daysAgo = 4),
            createEntry("e4", daysAgo = 3),
        )
        val dec4Young = engine.evaluate(now, zone, enabledSettings, corpus4Young, emptyList())
        assertEquals("Oldest is 6 days (< 7d required for 4+ entries) -> BOOTSTRAP_WAIT",
            SilenceReason.BOOTSTRAP_WAIT, (dec4Young as TimeReturnDecision.Silent).reason
        )

        val corpus4Ready = listOf(
            createEntry("e1", daysAgo = 7),
            createEntry("e2", daysAgo = 5),
            createEntry("e3", daysAgo = 4),
            createEntry("e4", daysAgo = 3),
        )
        val dec4Ready = engine.evaluate(now, zone, enabledSettings, corpus4Ready, emptyList())
        assertTrue("Oldest is 7 days (>= 7d required for 4+ entries) -> Selected", dec4Ready is TimeReturnDecision.Selected)

        // Tier 2: 2..3 entries requires oldest entry >= 14 days
        val corpus2Young = listOf(
            createEntry("e1", daysAgo = 13),
            createEntry("e2", daysAgo = 10),
        )
        val dec2Young = engine.evaluate(now, zone, enabledSettings, corpus2Young, emptyList())
        assertEquals("Oldest is 13 days (< 14d required for 2 entries) -> BOOTSTRAP_WAIT",
            SilenceReason.BOOTSTRAP_WAIT, (dec2Young as TimeReturnDecision.Silent).reason
        )

        val corpus2Ready = listOf(
            createEntry("e1", daysAgo = 14),
            createEntry("e2", daysAgo = 10),
        )
        val dec2Ready = engine.evaluate(now, zone, enabledSettings, corpus2Ready, emptyList())
        assertTrue("Oldest is 14 days (>= 14d required for 2 entries) -> Selected", dec2Ready is TimeReturnDecision.Selected)

        // Tier 3: 1 entry requires entry >= 30 days
        val corpus1Young = listOf(createEntry("e1", daysAgo = 29))
        val dec1Young = engine.evaluate(now, zone, enabledSettings, corpus1Young, emptyList())
        assertEquals("Oldest is 29 days (< 30d required for 1 entry) -> BOOTSTRAP_WAIT",
            SilenceReason.BOOTSTRAP_WAIT, (dec1Young as TimeReturnDecision.Silent).reason
        )

        val corpus1Ready = listOf(createEntry("e1", daysAgo = 30))
        val dec1Ready = engine.evaluate(now, zone, enabledSettings, corpus1Ready, emptyList())
        assertTrue("Oldest is 30 days (>= 30d required for 1 entry) -> Selected", dec1Ready is TimeReturnDecision.Selected)

        // Tier 4: 0 active entries
        val dec0 = engine.evaluate(now, zone, enabledSettings, emptyList(), emptyList())
        assertEquals("0 entries -> BOOTSTRAP_WAIT", SilenceReason.BOOTSTRAP_WAIT, (dec0 as TimeReturnDecision.Silent).reason)

        // Next bootstrap opportunity calculation
        val opp1 = engine.nextBootstrapOpportunity(now, zone, corpus1Young, enabledSettings)
        assertNotNull(opp1)
        assertTrue("Bootstrap opportunity must be in future or now", opp1!! >= now)
    }

    /**
     * Entry-Level Eligibility Exclusion Gates:
     * Even if corpus meets bootstrap threshold, individual entries must satisfy:
     * - age >= 7 days
     * - returnMode == ELIGIBLE (NEVER is permanently excluded)
     * - not locked (!isLocked(now))
     * - not expired (!isExpired(now))
     * - not trashed (deletedAt == null)
     * - not previously selected in history (deduplication)
     */
    @Test
    fun entryEligibilityExclusionGatesAndHistoryDeduplicationContract() {
        val futureLock = now.plus(30, ChronoUnit.DAYS)
        val pastExpiry = now.minus(1, ChronoUnit.DAYS)

        val entryYoung = createEntry("e-young", daysAgo = 5) // age < 7d
        val entryNever = createEntry("e-never", daysAgo = 40, returnMode = ReturnMode.NEVER)
        val entryLocked = createEntry("e-locked", daysAgo = 50, lockedUntil = futureLock)
        val entryExpired = createEntry("e-expired", daysAgo = 60, expiresAt = pastExpiry)
        val entryTrashed = createEntry("e-trashed", daysAgo = 70, deletedAt = now, purgeAfter = now.plus(30, ChronoUnit.DAYS))
        val entryPreviouslyReturned = createEntry("e-returned", daysAgo = 80)
        val entryValid = createEntry("e-valid", daysAgo = 45) // only valid candidate

        // History contains previous attempt for e-returned
        val history = listOf(
            createAttempt("att-old", entryId = "e-returned", state = ReturnState.OPENED, createdAt = now.minus(20, ChronoUnit.DAYS))
        )

        val allEntries = listOf(
            entryYoung, entryNever, entryLocked, entryExpired,
            entryTrashed, entryPreviouslyReturned, entryValid
        )

        val decision = engine.evaluate(now, zone, enabledSettings, allEntries, history)
        assertTrue("Valid candidate must be selected despite other excluded entries", decision is TimeReturnDecision.Selected)
        val selected = decision as TimeReturnDecision.Selected
        assertEquals("e-valid", selected.entryId)

        // When entryValid is also added to history, NO candidates remain
        val updatedHistory = history + createAttempt("att-valid", entryId = "e-valid", state = ReturnState.DISMISSED, createdAt = now.minus(15, ChronoUnit.DAYS))
        val decisionNoEligible = engine.evaluate(now, zone, enabledSettings, allEntries, updatedHistory)
        assertTrue(decisionNoEligible is TimeReturnDecision.Silent)
        assertEquals(SilenceReason.NO_ELIGIBLE_ENTRY, (decisionNoEligible as TimeReturnDecision.Silent).reason)
    }

    /**
     * FIO-P19 A1:
     * Explicit requested delivery window takes absolute candidate priority.
     * When multiple requested candidates are active, oldest requestedWindowStart wins ties.
     */
    @Test
    fun explicitRequestedWindowPriorityAndTieBreakingContract() {
        val windowActiveEarly = now.minus(3, ChronoUnit.HOURS)
        val windowActiveLate = now.minus(1, ChronoUnit.HOURS)
        val windowEnd = now.plus(5, ChronoUnit.HOURS)

        val standardElderEntry = createEntry("e-standard-elder", daysAgo = 200) // very old, bucket DAYS_180_364
        val requestedEntry1 = createEntry(
            id = "e-requested-early",
            daysAgo = 20,
            requestedWindowStart = windowActiveEarly,
            requestedWindowEnd = windowEnd,
        )
        val requestedEntry2 = createEntry(
            id = "e-requested-late",
            daysAgo = 20,
            requestedWindowStart = windowActiveLate,
            requestedWindowEnd = windowEnd,
        )

        val entries = listOf(
            createEntry("e-fill-1", daysAgo = 30),
            createEntry("e-fill-2", daysAgo = 25),
            standardElderEntry,
            requestedEntry1,
            requestedEntry2,
        )

        // Scenario A: Both requested entries active -> e-requested-early wins (oldest start)
        val decRequested = engine.evaluate(now, zone, enabledSettings, entries, emptyList())
        assertTrue(decRequested is TimeReturnDecision.Selected)
        assertEquals("e-requested-early", (decRequested as TimeReturnDecision.Selected).entryId)

        // Scenario B: If requested window has passed (now >= requestedWindowEnd), entry falls back to standard pool
        val pastWindowEntries = listOf(
            createEntry("e-fill-1", daysAgo = 30),
            createEntry("e-fill-2", daysAgo = 25),
            standardElderEntry,
            createEntry(
                id = "e-requested-expired",
                daysAgo = 20,
                requestedWindowStart = now.minus(10, ChronoUnit.HOURS),
                requestedWindowEnd = now.minus(2, ChronoUnit.HOURS), // expired window
            ),
        )
        val decFallback = engine.evaluate(now, zone, enabledSettings, pastWindowEntries, emptyList())
        assertTrue("Expired requested window falls back to standard selection", decFallback is TimeReturnDecision.Selected)
    }

    /**
     * Delivery Window Calculation & Age Bucket Taxonomy Contract:
     * - Notification delivery time strictly stays outside quiet hours.
     * - windowEnd is strictly deliveryAt + 24h.
     * - Age buckets strictly partition the temporal lifecycle without gaps.
     */
    @Test
    fun quietHoursDeliveryWindowBoundaryAndAgeBucketMappingContract() {
        val entries = listOf(
            createEntry("e1", daysAgo = 10),
            createEntry("e2", daysAgo = 45),
            createEntry("e3", daysAgo = 120),
            createEntry("e4", daysAgo = 300),
            createEntry("e5", daysAgo = 500),
            createEntry("e6", daysAgo = 800),
        )

        // Case 1: Evaluate during daytime (14:30) with quiet hours 22:00 -> 07:00
        val decDaytime = engine.evaluate(now, zone, enabledSettings, entries, emptyList())
        assertTrue(decDaytime is TimeReturnDecision.Selected)
        val selectedDay = decDaytime as TimeReturnDecision.Selected
        assertEquals(24, ChronoUnit.HOURS.between(selectedDay.deliveryAt, selectedDay.windowEnd))

        val localDelivery = selectedDay.deliveryAt.atZone(zone).toLocalTime()
        val quietStart = LocalTime.of(22, 0)
        val quietEnd = LocalTime.of(7, 0)
        // Delivery must NOT be within [22:00, 24:00) or [00:00, 07:00)
        assertFalse("Delivery must not fall during night quiet hours",
            localDelivery >= quietStart || localDelivery < quietEnd
        )

        // Case 2: Evaluate during quiet hours (e.g. 23:45)
        val nighttime = Instant.parse("2026-10-06T23:45:00-03:00")
        val decNight = engine.evaluate(nighttime, zone, enabledSettings, entries, emptyList())
        assertTrue(decNight is TimeReturnDecision.Selected)
        val selectedNight = decNight as TimeReturnDecision.Selected
        val localNightDelivery = selectedNight.deliveryAt.atZone(zone).toLocalTime()
        assertFalse("Night evaluation must schedule delivery after morning quiet hours end",
            localNightDelivery >= quietStart || localNightDelivery < quietEnd
        )
        assertTrue("Scheduled delivery must be strictly >= evaluation time", selectedNight.deliveryAt >= nighttime)

        // Validate AgeBucket taxonomy values
        val buckets = AgeBucket.values()
        assertEquals(6, buckets.size)
        assertEquals(AgeBucket.DAYS_7_29, buckets[0])
        assertEquals(AgeBucket.DAYS_30_89, buckets[1])
        assertEquals(AgeBucket.DAYS_90_179, buckets[2])
        assertEquals(AgeBucket.DAYS_180_364, buckets[3])
        assertEquals(AgeBucket.DAYS_365_729, buckets[4])
        assertEquals(AgeBucket.DAYS_730_PLUS, buckets[5])
    }
}
