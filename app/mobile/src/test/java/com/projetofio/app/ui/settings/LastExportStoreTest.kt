package com.projetofio.app.ui.settings

import java.time.Instant
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * L5 — Calm, factual local last-export indicator (K-01 / D-5 mitigation).
 */
class LastExportStoreTest {

    @Test
    fun decodeLastExportedAtMillisIgnoresUnsetAndNonPositiveValues() {
        assertNull(LastExportStore.decodeLastExportedAtMillis(LastExportStore.NO_EXPORT_RECORDED))
        assertNull(LastExportStore.decodeLastExportedAtMillis(0L))
        assertNull(LastExportStore.decodeLastExportedAtMillis(-42L))
        assertEquals(1_766_060_400_000L, LastExportStore.decodeLastExportedAtMillis(1_766_060_400_000L))
    }

    @Test
    fun exportLastCopyStatusTextIsCalmAndFactualWhenNeverExported() {
        assertEquals(
            "Nenhuma cópia salva fora deste aparelho ainda.",
            exportLastCopyStatusText(null, ZoneId.of("America/Sao_Paulo")),
        )
        assertEquals(
            "Nenhuma cópia salva fora deste aparelho ainda.",
            exportLastCopyStatusText(0L, ZoneId.of("America/Sao_Paulo")),
        )
    }

    @Test
    fun exportLastCopyStatusTextFormatsDateInPortugueseWithoutNagging() {
        val instant = Instant.parse("2026-12-18T15:00:00Z")
        val text = exportLastCopyStatusText(
            lastExportedAtMillis = instant.toEpochMilli(),
            zoneId = ZoneId.of("America/Sao_Paulo"),
        )
        assertEquals("Última cópia salva em 18 de dezembro de 2026.", text)
    }
}
