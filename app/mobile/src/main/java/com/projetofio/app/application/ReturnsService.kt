package com.projetofio.app.application

import com.projetofio.app.domain.AppSettings
import com.projetofio.app.domain.FioRepository
import com.projetofio.app.domain.FioReturn
import com.projetofio.app.domain.PendingReturn
import com.projetofio.app.domain.ReturnCancelReason
import com.projetofio.app.domain.ReturnConsentState
import com.projetofio.app.domain.ReturnDecision
import com.projetofio.app.domain.ReturnMode
import com.projetofio.app.domain.ReturnRepository
import com.projetofio.app.domain.ReturnState
import com.projetofio.app.domain.TimeReturnsEngine
import java.time.Clock
import java.time.Instant

interface ReturnScheduler {
    suspend fun schedule(returnRecord: FioReturn): Boolean
    suspend fun cancel(returnId: String)
}

class ReturnsService(
    private val repository: FioRepository,
    private val returnRepository: ReturnRepository,
    private val clock: Clock,
    private val engine: TimeReturnsEngine,
    private val scheduler: ReturnScheduler,
) {
    suspend fun enableReturns(): Boolean {
        val current = repository.loadSettings()
        if (current.returnConsentState == ReturnConsentState.ENABLED) return evaluateOpportunity()
        repository.saveSettings(
            current.copy(
                returnConsentState = ReturnConsentState.ENABLED,
                returnsPausedAt = null,
            ),
        )
        return evaluateOpportunity()
    }

    suspend fun pauseReturns() {
        val current = repository.loadSettings()
        if (current.returnConsentState != ReturnConsentState.ENABLED) return
        cancelPending(ReturnCancelReason.PAUSED)
        repository.saveSettings(
            current.copy(
                returnConsentState = ReturnConsentState.PAUSED,
                returnsPausedAt = clock.instant(),
            ),
        )
    }

    suspend fun resumeReturns(): Boolean {
        val current = repository.loadSettings()
        if (current.returnConsentState != ReturnConsentState.PAUSED) return false
        repository.saveSettings(current.copy(returnConsentState = ReturnConsentState.ENABLED, returnsPausedAt = null))
        return evaluateOpportunity()
    }

    suspend fun evaluateOpportunity(): Boolean {
        val decision = engine.evaluate(
            now = clock.instant(),
            entries = repository.loadActiveEntriesSnapshot(),
            settings = repository.loadSettings(),
            returns = returnRepository.loadReturns(),
        )
        if (decision !is ReturnDecision.Selected) return false
        if (!returnRepository.insertReturnIfAbsent(decision.returnRecord)) return false

        val scheduled = scheduler.schedule(decision.returnRecord)
        if (scheduled) {
            returnRepository.updateReturn(decision.returnRecord.copy(state = ReturnState.SCHEDULED))
        }
        return true
    }

    suspend fun loadPendingReturn(): PendingReturn? {
        val pending = returnRepository.loadPendingReturns().firstOrNull() ?: return null
        val now = clock.instant()
        if (!now.isBefore(pending.windowEnd)) {
            expire(pending)
            return null
        }
        val settings = repository.loadSettings()
        val entry = repository.findEntry(pending.entryId)
        if (settings.returnConsentState != ReturnConsentState.ENABLED || entry == null ||
            entry.deletedAt != null || entry.returnMode != ReturnMode.ELIGIBLE
        ) {
            cancelPendingRecord(pending, ReturnCancelReason.INVALIDATED)
            return null
        }
        return PendingReturn(pending, entry)
    }

    suspend fun openReturn(id: String? = null): PendingReturn? {
        val pending = if (id == null) {
            loadPendingReturn()
        } else {
            val record = returnRepository.findReturn(id) ?: return null
            if (!record.isPending()) return null
            val entry = repository.findEntry(record.entryId)
            val settings = repository.loadSettings()
            if (entry == null || entry.deletedAt != null || entry.returnMode != ReturnMode.ELIGIBLE ||
                settings.returnConsentState != ReturnConsentState.ENABLED ||
                !clock.instant().isBefore(record.windowEnd)
            ) {
                cancelPendingRecord(record, ReturnCancelReason.INVALIDATED)
                return null
            }
            PendingReturn(record, entry)
        } ?: return null

        val opened = pending.returnRecord.copy(
            state = ReturnState.OPENED,
            openedAt = clock.instant(),
        )
        returnRepository.updateReturn(opened)
        return pending.copy(returnRecord = opened)
    }

    suspend fun dismissReturn(id: String) {
        val record = returnRepository.findReturn(id) ?: return
        if (record.state != ReturnState.OPENED) return
        returnRepository.updateReturn(record.copy(state = ReturnState.DISMISSED, dismissedAt = clock.instant()))
    }

    suspend fun neverReturn(entryId: String) {
        val pendingForEntry = returnRepository.loadPendingReturns().filter { it.entryId == entryId }
        val entry = repository.findEntry(entryId) ?: return
        repository.updateEntry(entry.copy(returnMode = ReturnMode.NEVER, updatedAt = clock.instant()))
        pendingForEntry.forEach { scheduler.cancel(it.id) }
        returnRepository.cancelPendingReturnsForEntry(entryId, clock.instant(), ReturnCancelReason.ENTRY_NEVER)
    }

    suspend fun onNotificationTriggered(id: String): Boolean {
        val record = returnRepository.findReturn(id) ?: return false
        if (!record.isPending() || !clock.instant().isBefore(record.windowEnd)) {
            if (record.isPending()) expire(record)
            return false
        }
        if (record.state != ReturnState.NOTIFIED) {
            returnRepository.updateReturn(record.copy(state = ReturnState.NOTIFIED, notifiedAt = clock.instant()))
        }
        return loadPendingReturn()?.returnRecord?.id == id
    }

    private suspend fun cancelPending(reason: ReturnCancelReason) {
        val pending = returnRepository.loadPendingReturns()
        pending.forEach { scheduler.cancel(it.id) }
        returnRepository.cancelPendingReturns(clock.instant(), reason)
    }

    private suspend fun cancelPendingRecord(record: FioReturn, reason: ReturnCancelReason) {
        scheduler.cancel(record.id)
        returnRepository.cancelPendingReturnsForEntry(record.entryId, clock.instant(), reason)
    }

    private suspend fun expire(record: FioReturn) {
        scheduler.cancel(record.id)
        returnRepository.updateReturn(
            record.copy(
                state = ReturnState.EXPIRED,
                expiredAt = clock.instant(),
            ),
        )
    }
}
