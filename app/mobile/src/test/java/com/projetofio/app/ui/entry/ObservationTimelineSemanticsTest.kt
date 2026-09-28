package com.projetofio.app.ui.entry

import com.projetofio.app.domain.Entry
import com.projetofio.app.domain.EntryObservation
import com.projetofio.app.domain.EntrySource
import com.projetofio.app.ui.formatInstant
import com.projetofio.app.ui.observationTimelineItemDescription
import com.projetofio.app.ui.sortObservationsChronologically
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ObservationTimelineSemanticsTest {
    private val baseInstant = Instant.parse("2026-09-28T12:00:00Z")

    @Test
    fun sortObservationsChronologicallyOrdersAscending() {
        val o1 = EntryObservation("o1", "e1", baseInstant.plusSeconds(3600), "Segunda observação")
        val o2 = EntryObservation("o2", "e1", baseInstant, "Primeira observação")
        val o3 = EntryObservation("o3", "e1", baseInstant.plusSeconds(7200), "Terceira observação")

        val sorted = sortObservationsChronologically(listOf(o3, o1, o2))

        assertEquals(listOf("o2", "o1", "o3"), sorted.map { it.id })
    }

    @Test
    fun observationTimelineItemDescriptionFormatsTalkBackCorrectly() {
        val desc = observationTimelineItemDescription(
            dateStr = "28 de setembro de 2026",
            content = "Olhando para trás, vejo as coisas com mais clareza.",
        )

        assertEquals(
            "Observação registrada em 28 de setembro de 2026: Olhando para trás, vejo as coisas com mais clareza.",
            desc,
        )
    }

    @Test
    fun formatInstantHandlesValidAndFallbackTimeZones() {
        val formattedUtc = formatInstant(baseInstant, "UTC")
        val formattedSp = formatInstant(baseInstant, "America/Sao_Paulo")
        val formattedFallback = formatInstant(baseInstant, "Invalid/TimeZone_DoesNotExist")

        assertTrue(formattedUtc.contains("2026"))
        assertTrue(formattedSp.contains("2026"))
        assertTrue(formattedFallback.contains("2026"))
    }

    @Test
    fun formatInstantReturnsEmptyStringForNullInstant() {
        assertEquals("", formatInstant(null, "UTC"))
    }

    @Test
    fun observationsDoNotMutateOriginalEntryContent() {
        val originalText = "Meu texto original intacto."
        val entry = Entry(
            id = "e1",
            createdAt = baseInstant,
            originalCreatedAt = baseInstant,
            originalTimeZone = "UTC",
            updatedAt = baseInstant,
            source = EntrySource.NATIVE,
            content = originalText,
        )

        val observation = EntryObservation(
            id = "o1",
            entryId = entry.id,
            createdAt = baseInstant.plusSeconds(86400 * 30),
            content = "Uma observação um mês depois.",
        )

        assertEquals("Meu texto original intacto.", entry.content)
        assertTrue(observation.content.contains("Uma observação"))
    }
}
