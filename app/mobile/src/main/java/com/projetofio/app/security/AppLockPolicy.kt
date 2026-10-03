package com.projetofio.app.security

import com.projetofio.app.domain.AppLockMode

class AppLockPolicy {
    fun shouldLock(
        mode: AppLockMode,
        backgroundStartedAtMillis: Long?,
        nowMillis: Long,
    ): Boolean {
        if (mode == AppLockMode.OFF) return false
        val startedAt = backgroundStartedAtMillis ?: return true
        if (nowMillis < startedAt) return true
        val elapsed = nowMillis - startedAt
        return when (mode) {
            AppLockMode.OFF -> false
            AppLockMode.IMMEDIATE -> true
            AppLockMode.ONE_MINUTE -> elapsed >= ONE_MINUTE_MILLIS
            AppLockMode.FIVE_MINUTES -> elapsed >= FIVE_MINUTES_MILLIS
        }
    }

    fun remainingGracePeriodMillis(
        mode: AppLockMode,
        backgroundStartedAtMillis: Long?,
        nowMillis: Long,
    ): Long {
        if (mode == AppLockMode.OFF) return Long.MAX_VALUE
        val startedAt = backgroundStartedAtMillis ?: return 0L
        if (nowMillis < startedAt) return 0L
        val elapsed = nowMillis - startedAt
        return when (mode) {
            AppLockMode.OFF -> Long.MAX_VALUE
            AppLockMode.IMMEDIATE -> 0L
            AppLockMode.ONE_MINUTE -> (ONE_MINUTE_MILLIS - elapsed).coerceAtLeast(0L)
            AppLockMode.FIVE_MINUTES -> (FIVE_MINUTES_MILLIS - elapsed).coerceAtLeast(0L)
        }
    }

    private companion object {
        const val ONE_MINUTE_MILLIS = 60_000L
        const val FIVE_MINUTES_MILLIS = 300_000L
    }
}
