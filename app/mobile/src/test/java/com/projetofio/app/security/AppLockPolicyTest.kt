package com.projetofio.app.security

import com.projetofio.app.domain.AppLockMode
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppLockPolicyTest {
    private val policy = AppLockPolicy()

    @Test
    fun offNeverLocksAndImmediateAlwaysLocksAfterBackground() {
        assertFalse(policy.shouldLock(AppLockMode.OFF, null, 10_000L))
        assertTrue(policy.shouldLock(AppLockMode.IMMEDIATE, 9_999L, 10_000L))
    }

    @Test
    fun graceBoundariesAreExact() {
        assertFalse(policy.shouldLock(AppLockMode.ONE_MINUTE, 1_000L, 60_999L))
        assertTrue(policy.shouldLock(AppLockMode.ONE_MINUTE, 1_000L, 61_000L))
        assertFalse(policy.shouldLock(AppLockMode.FIVE_MINUTES, 1_000L, 300_999L))
        assertTrue(policy.shouldLock(AppLockMode.FIVE_MINUTES, 1_000L, 301_000L))
    }

    @Test
    fun immediateWithNullBackgroundStartStillLocks() {
        // Any mode (except OFF) with no recorded background start must lock (fail closed)
        assertTrue(policy.shouldLock(AppLockMode.IMMEDIATE, null, 10_000L))
        assertTrue(policy.shouldLock(AppLockMode.ONE_MINUTE, null, 10_000L))
        assertTrue(policy.shouldLock(AppLockMode.FIVE_MINUTES, null, 10_000L))
        // Clock going backward (nowMillis < startedAtMillis) must also fail closed
        assertTrue(policy.shouldLock(AppLockMode.ONE_MINUTE, 20_000L, 10_000L))
        assertTrue(policy.shouldLock(AppLockMode.FIVE_MINUTES, 20_000L, 10_000L))
    }

    @Test
    fun offWithNullBackgroundStartNeverLocks() {
        // OFF must never lock, even when backgroundStartedAtMillis is null
        assertFalse(policy.shouldLock(AppLockMode.OFF, null, 10_000L))
    }

    @Test
    fun zeroElapsedDoesNotLockTimedModes() {
        // elapsed == 0 is below all grace thresholds; must not lock ONE_MINUTE or FIVE_MINUTES
        val now = 50_000L
        assertFalse(policy.shouldLock(AppLockMode.ONE_MINUTE, now, now))
        assertFalse(policy.shouldLock(AppLockMode.FIVE_MINUTES, now, now))
        // IMMEDIATE always locks regardless of elapsed
        assertTrue(policy.shouldLock(AppLockMode.IMMEDIATE, now, now))
    }

    @Test
    fun exactGraceThresholdIsInclusiveLock() {
        // elapsed == exactly ONE_MINUTE_MILLIS should lock (>=)
        assertFalse(policy.shouldLock(AppLockMode.ONE_MINUTE, 0L, 59_999L))
        assertTrue(policy.shouldLock(AppLockMode.ONE_MINUTE, 0L, 60_000L))
        // elapsed == exactly FIVE_MINUTES_MILLIS should lock (>=)
        assertFalse(policy.shouldLock(AppLockMode.FIVE_MINUTES, 0L, 299_999L))
        assertTrue(policy.shouldLock(AppLockMode.FIVE_MINUTES, 0L, 300_000L))
    }
}
