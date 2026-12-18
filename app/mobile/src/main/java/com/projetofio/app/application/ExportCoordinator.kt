package com.projetofio.app.application

import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.CancellationException

enum class ExportOutcome { SUCCESS, CANCELLED, FAILED }

class ExportCoordinator {
    private val inFlight = AtomicBoolean(false)

    val isExporting: Boolean
        get() = inFlight.get()

    suspend fun <Destination> export(
        destination: Destination?,
        format: ExportFormat,
        buildDocument: suspend (ExportFormat) -> String,
        writeDocument: suspend (Destination, String) -> Unit,
    ): ExportOutcome {
        if (destination == null) return ExportOutcome.CANCELLED
        if (!inFlight.compareAndSet(false, true)) return ExportOutcome.CANCELLED
        return try {
            val document = buildDocument(format)
            writeDocument(destination, document)
            ExportOutcome.SUCCESS
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            ExportOutcome.FAILED
        } finally {
            inFlight.set(false)
        }
    }
}
