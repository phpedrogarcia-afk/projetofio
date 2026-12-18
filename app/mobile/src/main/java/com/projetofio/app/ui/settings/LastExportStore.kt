package com.projetofio.app.ui.settings

import android.content.Context
import com.projetofio.app.ui.Formatter
import java.time.Instant
import java.time.ZoneId

/**
 * Stores only the epoch-millis timestamp of the most recent successful local
 * export from this installation (K-01 / D-5 calm habit mitigation).
 *
 * Privacy contract: never stores filenames, URIs, counts, or journal text.
 * Lives outside Room so recording an export never touches autobiographical data.
 */
internal class LastExportStore(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences(
        PREFERENCES_NAME,
        Context.MODE_PRIVATE,
    )

    fun loadLastExportedAtMillis(): Long? =
        decodeLastExportedAtMillis(preferences.getLong(LAST_EXPORTED_AT_MILLIS_KEY, NO_EXPORT_RECORDED))

    fun recordExportedAt(epochMillis: Long) {
        if (epochMillis <= 0L) return
        preferences.edit().putLong(LAST_EXPORTED_AT_MILLIS_KEY, epochMillis).commit()
    }

    internal companion object {
        const val PREFERENCES_NAME = "fio_export_status"
        const val LAST_EXPORTED_AT_MILLIS_KEY = "last_exported_at_millis"
        const val NO_EXPORT_RECORDED = -1L

        fun decodeLastExportedAtMillis(storedValue: Long): Long? =
            storedValue.takeIf { it > 0L }
    }
}

internal fun exportLastCopyStatusTestTag(): String = "fio-export-last-copy-status"

internal fun exportLastCopyStatusText(
    lastExportedAtMillis: Long?,
    zoneId: ZoneId = ZoneId.systemDefault(),
): String {
    val validMillis = lastExportedAtMillis?.takeIf { it > 0L }
        ?: return "Nenhuma cópia salva fora deste aparelho ainda."
    val date = Instant.ofEpochMilli(validMillis).atZone(zoneId).toLocalDate()
    return "Última cópia salva em ${date.format(Formatter.ptDate)}."
}
