package com.projetofio.app.domain

import java.time.Duration
import java.time.Instant
import java.time.temporal.ChronoUnit

/**
 * The production-capable baseline for Returns. It knows only operational
 * metadata; the returned Entry is opened later by the trusted local process.
 */
class TimeReturnsEngine(
    private val random: RandomSource,
) {
    fun evaluate(
        now: Instant,
        entries: List<Entry>,
        settings: AppSettings,
        returns: List<FioReturn>,
    ): ReturnDecision {
        if (settings.returnConsentState != ReturnConsentState.ENABLED) return ReturnDecision.Silent
        if (returns.any(FioReturn::isPending)) return ReturnDecision.Silent

        val attemptedEntryIds = returns.mapTo(mutableSetOf(), FioReturn::entryId)
        val eligible = entries.filter { entry ->
            entry.deletedAt == null &&
                entry.returnMode == ReturnMode.ELIGIBLE &&
                entry.originalCreatedAt.isBefore(now) &&
                entry.id !in attemptedEntryIds &&
                ageBucket(now, entry) != null
        }
        if (eligible.isEmpty()) return ReturnDecision.Silent

        val window = opportunityWindow(now, eligible, returns)
        if (now.isBefore(window.start) || !now.isBefore(window.end)) return ReturnDecision.Silent

        val buckets = eligible
            .mapNotNull { entry -> ageBucket(now, entry)?.let { it to entry } }
            .groupBy({ it.first }, { it.second })
        val bucket = buckets.keys.minByOrNull(ReturnAgeBucket::ordinal) ?: return ReturnDecision.Silent
        val bucketEntries = buckets.getValue(bucket)
        val selectedEntry = bucketEntries[random.nextInt(bucketEntries.size)]
        val scheduledAt = chooseInstant(now, window.end)

        return ReturnDecision.Selected(
            FioReturn(
                id = "return-${selectedEntry.id}-${now.toEpochMilli()}",
                entryId = selectedEntry.id,
                algorithm = ReturnAlgorithm.TIME,
                algorithmVersion = TIME_RETURN_ALGORITHM_VERSION,
                state = ReturnState.SELECTED,
                createdAt = now,
                windowStart = window.start,
                windowEnd = window.end,
                scheduledAt = scheduledAt,
                ageBucket = bucket,
            ),
        )
    }

    private fun opportunityWindow(
        now: Instant,
        eligible: List<Entry>,
        returns: List<FioReturn>,
    ): Window {
        val lastAttempt = returns.maxByOrNull(FioReturn::createdAt)
        if (lastAttempt != null && now.isBefore(lastAttempt.createdAt.plus(7, ChronoUnit.DAYS))) {
            return Window(now, now)
        }

        if (returns.isNotEmpty()) {
            return Window(now, now.plus(1, ChronoUnit.DAYS))
        }

        val oldest = eligible.minOf(Entry::originalCreatedAt)
        val range = when {
            eligible.size >= 4 -> 7L to 14L
            eligible.size in 2..3 -> 14L to 21L
            eligible.size == 1 -> 30L to 45L
            else -> return Window(now, now)
        }
        val rawStart = oldest.plus(range.first, ChronoUnit.DAYS)
        val rawEnd = oldest.plus(range.second, ChronoUnit.DAYS)
        // If the app was not opened during the original window, move the next
        // opportunity forward instead of emitting a catch-up burst.
        return if (!now.isBefore(rawEnd)) {
            Window(now, now.plus(1, ChronoUnit.DAYS))
        } else {
            Window(if (now.isAfter(rawStart)) now else rawStart, rawEnd)
        }
    }

    private fun ageBucket(now: Instant, entry: Entry): ReturnAgeBucket? {
        val ageDays = Duration.between(entry.originalCreatedAt, now).toDays()
        return when {
            ageDays < 7 -> null
            ageDays < 30 -> ReturnAgeBucket.DAYS_7_TO_29
            ageDays < 90 -> ReturnAgeBucket.DAYS_30_TO_89
            ageDays < 180 -> ReturnAgeBucket.DAYS_90_TO_179
            ageDays < 365 -> ReturnAgeBucket.DAYS_180_TO_364
            ageDays < 730 -> ReturnAgeBucket.DAYS_365_TO_729
            else -> ReturnAgeBucket.DAYS_730_PLUS
        }
    }

    private fun chooseInstant(now: Instant, end: Instant): Instant {
        val seconds = Duration.between(now, end).seconds
        if (seconds <= 0) return now
        val bounded = seconds.coerceAtMost(Int.MAX_VALUE.toLong()).toInt().coerceAtLeast(1)
        return now.plusSeconds(random.nextInt(bounded).toLong())
    }

    private data class Window(val start: Instant, val end: Instant)
}
