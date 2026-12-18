package com.projetofio.app.domain

import java.time.Instant

const val CURRENT_RECORD_SCHEMA_VERSION = 1
const val RECENTLY_DELETED_RETENTION_DAYS = 30L
const val TIME_RETURN_ALGORITHM_VERSION = "time-v1"

enum class ContentFormat { PLAIN_TEXT }

enum class EntrySource { NATIVE }

enum class ReturnMode { ELIGIBLE, NEVER }

enum class ReturnConsentState { NOT_CONFIGURED, ENABLED, PAUSED }

enum class AppLockMode { OFF, IMMEDIATE, ONE_MINUTE, FIVE_MINUTES }

enum class ReturnAlgorithm { TIME }

enum class ReturnState { SELECTED, SCHEDULED, NOTIFIED, OPENED, DISMISSED, EXPIRED, CANCELLED }

enum class ReturnAgeBucket {
    DAYS_7_TO_29,
    DAYS_30_TO_89,
    DAYS_90_TO_179,
    DAYS_180_TO_364,
    DAYS_365_TO_729,
    DAYS_730_PLUS,
}

enum class ReturnCancelReason { PAUSED, ENTRY_DELETED, ENTRY_NEVER, EXPIRED, INVALIDATED }

data class Entry(
    val id: String,
    val createdAt: Instant,
    val originalCreatedAt: Instant,
    val originalTimeZone: String?,
    val updatedAt: Instant,
    val source: EntrySource = EntrySource.NATIVE,
    val content: String,
    val contentFormat: ContentFormat = ContentFormat.PLAIN_TEXT,
    val returnMode: ReturnMode = ReturnMode.ELIGIBLE,
    val deletedAt: Instant? = null,
    val purgeAfter: Instant? = null,
    val schemaVersion: Int = CURRENT_RECORD_SCHEMA_VERSION,
) {
    init {
        require(id.isNotBlank())
        require(content.isNotBlank())
        require((deletedAt == null) == (purgeAfter == null))
    }
}

data class Draft(
    val id: String,
    val updatedAt: Instant,
    val content: String,
    val contentFormat: ContentFormat = ContentFormat.PLAIN_TEXT,
    val schemaVersion: Int = CURRENT_RECORD_SCHEMA_VERSION,
) {
    init {
        require(id.isNotBlank())
        require(content.isNotBlank())
    }
}

data class AppSettings(
    val returnConsentState: ReturnConsentState = ReturnConsentState.NOT_CONFIGURED,
    val returnsPausedAt: Instant? = null,
    val appLockMode: AppLockMode = AppLockMode.OFF,
    val privacyCoverEnabled: Boolean = true,
    val analyticsEnabled: Boolean = false,
    val schemaVersion: Int = CURRENT_RECORD_SCHEMA_VERSION,
) {
    init {
        require(!analyticsEnabled) { "M1 does not enable analytics" }
        require(returnConsentState != ReturnConsentState.PAUSED || returnsPausedAt != null)
    }
}

data class FioReturn(
    val id: String,
    val entryId: String,
    val algorithm: ReturnAlgorithm,
    val algorithmVersion: String,
    val state: ReturnState,
    val createdAt: Instant,
    val windowStart: Instant,
    val windowEnd: Instant,
    val scheduledAt: Instant?,
    val notifiedAt: Instant? = null,
    val openedAt: Instant? = null,
    val dismissedAt: Instant? = null,
    val expiredAt: Instant? = null,
    val cancelledAt: Instant? = null,
    val cancelReason: ReturnCancelReason? = null,
    val ageBucket: ReturnAgeBucket,
    val schemaVersion: Int = CURRENT_RECORD_SCHEMA_VERSION,
) {
    init {
        require(id.isNotBlank())
        require(entryId.isNotBlank())
        require(windowStart < windowEnd)
        require(state != ReturnState.CANCELLED || cancelledAt != null)
    }

    fun isPending(): Boolean = state in setOf(
        ReturnState.SELECTED,
        ReturnState.SCHEDULED,
        ReturnState.NOTIFIED,
    )
}

data class PendingReturn(
    val returnRecord: FioReturn,
    val entry: Entry,
)

sealed interface ReturnDecision {
    data object Silent : ReturnDecision
    data class Selected(val returnRecord: FioReturn) : ReturnDecision
}

fun interface RandomSource {
    fun nextInt(bound: Int): Int
}

interface ReturnRepository {
    suspend fun loadReturns(): List<FioReturn>
    suspend fun loadPendingReturns(): List<FioReturn>
    suspend fun findReturn(id: String): FioReturn?
    suspend fun insertReturnIfAbsent(returnRecord: FioReturn): Boolean
    suspend fun updateReturn(returnRecord: FioReturn)
    suspend fun cancelPendingReturns(now: Instant, reason: ReturnCancelReason)
    suspend fun cancelPendingReturnsForEntry(entryId: String, now: Instant, reason: ReturnCancelReason)
    suspend fun purgeReturnsForEntry(entryId: String)
}
