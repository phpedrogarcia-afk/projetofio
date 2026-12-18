package com.projetofio.app.domain

import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TimeReturnsEngineTest {
    private val now = Instant.parse("2026-12-18T12:00:00Z")
    private val engine = TimeReturnsEngine(RandomSource { bound -> if (bound > 1) 1 else 0 })

    @Test
    fun consentIsRequiredBeforeAnyReturnCanBeSelected() {
        val entries = entries(count = 4, oldestDaysAgo = 20)

        val decision = engine.evaluate(now, entries, AppSettings(), emptyList())

        assertEquals(ReturnDecision.Silent, decision)
    }

    @Test
    fun fourEntriesOpenTheSevenToFourteenDayBootstrapWindow() {
        val entries = entries(count = 4, oldestDaysAgo = 7)
        val settings = AppSettings(returnConsentState = ReturnConsentState.ENABLED)

        val decision = engine.evaluate(now, entries, settings, emptyList())

        assertTrue(decision is ReturnDecision.Selected)
        val selected = (decision as ReturnDecision.Selected).returnRecord
        assertEquals(ReturnAgeBucket.DAYS_7_TO_29, selected.ageBucket)
        assertEquals(TIME_RETURN_ALGORITHM_VERSION, selected.algorithmVersion)
        assertEquals(now, selected.windowStart)
        assertTrue(selected.scheduledAt!!.isBefore(selected.windowEnd))
    }

    @Test
    fun oneEntryWaitsUntilTheThirtyDayBoundary() {
        val settings = AppSettings(returnConsentState = ReturnConsentState.ENABLED)
        val tooYoung = entries(count = 1, oldestDaysAgo = 29)
        val ready = entries(count = 1, oldestDaysAgo = 30)

        assertEquals(ReturnDecision.Silent, engine.evaluate(now, tooYoung, settings, emptyList()))
        assertTrue(engine.evaluate(now, ready, settings, emptyList()) is ReturnDecision.Selected)
    }

    @Test
    fun pendingAndRecentlyAttemptedReturnsKeepTheEngineSilent() {
        val settings = AppSettings(returnConsentState = ReturnConsentState.ENABLED)
        val entries = entries(count = 4, oldestDaysAgo = 20)
        val previous = returnRecord(
            entryId = entries.first().id,
            createdAt = now.minusSeconds(6 * 24 * 60 * 60L),
            state = ReturnState.DISMISSED,
        )
        val pending = previous.copy(
            id = "pending",
            entryId = entries[1].id,
            state = ReturnState.SCHEDULED,
            createdAt = now.minusSeconds(8 * 60 * 60L),
            scheduledAt = now,
        )

        assertEquals(ReturnDecision.Silent, engine.evaluate(now, entries, settings, listOf(pending)))
        assertEquals(ReturnDecision.Silent, engine.evaluate(now, entries, settings, listOf(previous)))
        assertTrue(engine.evaluate(now.plusSeconds(7 * 24 * 60 * 60L), entries, settings, listOf(previous)) is ReturnDecision.Selected)
    }

    @Test
    fun neverReturnEntriesAreExcludedAndInjectedRandomnessChoosesReproducibly() {
        val settings = AppSettings(returnConsentState = ReturnConsentState.ENABLED)
        val entries = entries(count = 4, oldestDaysAgo = 20).mapIndexed { index, entry ->
            if (index == 1) entry.copy(returnMode = ReturnMode.NEVER) else entry
        }

        val decision = engine.evaluate(now, entries, settings, emptyList()) as ReturnDecision.Selected

        assertEquals(entries[2].id, decision.returnRecord.entryId)
    }

    private fun entries(count: Int, oldestDaysAgo: Long): List<Entry> = (0 until count).map { index ->
        val created = now.minusSeconds((oldestDaysAgo - index).coerceAtLeast(7) * 24 * 60 * 60L)
        Entry(
            id = "entry-$index",
            createdAt = created,
            originalCreatedAt = created,
            originalTimeZone = "UTC",
            updatedAt = created,
            content = "conteúdo sintético $index",
        )
    }

    private fun returnRecord(entryId: String, createdAt: Instant, state: ReturnState): FioReturn = FioReturn(
        id = "return-$entryId",
        entryId = entryId,
        algorithm = ReturnAlgorithm.TIME,
        algorithmVersion = TIME_RETURN_ALGORITHM_VERSION,
        state = state,
        createdAt = createdAt,
        windowStart = createdAt,
        windowEnd = createdAt.plusSeconds(24 * 60 * 60L),
        scheduledAt = createdAt,
        ageBucket = ReturnAgeBucket.DAYS_7_TO_29,
        cancelledAt = if (state == ReturnState.CANCELLED) createdAt else null,
    )
}
