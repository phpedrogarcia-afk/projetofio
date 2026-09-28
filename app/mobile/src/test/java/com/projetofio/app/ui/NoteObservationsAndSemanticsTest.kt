package com.projetofio.app.ui

import com.projetofio.app.domain.EntryObservation
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NoteObservationsAndSemanticsTest {

    private val baseInstant = Instant.parse("2026-08-15T10:00:00Z")

    private fun sampleObservation(id: String, secondsOffset: Long, content: String) = EntryObservation(
        id = id,
        entryId = "entry-1",
        createdAt = baseInstant.plusSeconds(secondsOffset),
        content = content,
    )

    @Test
    fun sortObservationsChronologicallyMaintainsStrictAscendingOrder() {
        val obs1 = sampleObservation("obs-1", 100, "Primeira observação")
        val obs2 = sampleObservation("obs-2", 300, "Segunda observação")
        val obs3 = sampleObservation("obs-3", 600, "Terceira observação")

        val unordered = listOf(obs3, obs1, obs2)
        val sorted = sortObservationsChronologically(unordered)

        assertEquals(listOf(obs1, obs2, obs3), sorted)
        assertEquals("obs-1", sorted[0].id)
        assertEquals("obs-2", sorted[1].id)
        assertEquals("obs-3", sorted[2].id)
    }

    @Test
    fun sortObservationsChronologicallyHandlesEmptyAndSingletonLists() {
        assertTrue(sortObservationsChronologically(emptyList()).isEmpty())

        val single = listOf(sampleObservation("obs-solo", 0, "Única observação"))
        assertEquals(single, sortObservationsChronologically(single))
    }

    @Test
    fun observationTimelineItemDescriptionFormatsClearlyForTalkBack() {
        val desc = observationTimelineItemDescription(
            dateStr = "15 de agosto de 2026 às 10:05",
            content = "Lembrança sentida após o café da manhã.",
        )
        assertEquals(
            "Observação registrada em 15 de agosto de 2026 às 10:05: Lembrança sentida após o café da manhã.",
            desc,
        )
    }

    @Test
    fun noteActionAndObservationDescriptionsAreAccurateAndAccessible() {
        assertEquals("Campo para adicionar uma nova observação à memória", noteObservationFieldDescription())
        assertEquals("Guardar observação adicionada", noteObservationSaveDescription())
        assertEquals("Copiar texto da entrada", noteCopyButtonDescription())
        assertEquals("Editar esta entrada", noteEditButtonDescription())
        assertEquals("Lacrar esta lembrança no tempo", noteLockTriggerButtonDescription())
        assertEquals("Excluir esta entrada", noteDeleteButtonDescription())
    }

    @Test
    fun calculateRelativeDateComputesHumanReadableIntervals() {
        val now = Instant.parse("2026-08-20T12:00:00Z")

        // Same day
        val sameDay = Instant.parse("2026-08-20T08:00:00Z")
        assertEquals("hoje", calculateRelativeDate(sameDay, "UTC", now))

        // Yesterday
        val yesterday = Instant.parse("2026-08-19T14:00:00Z")
        assertEquals("ontem", calculateRelativeDate(yesterday, "UTC", now))

        // Days ago
        val fiveDaysAgo = Instant.parse("2026-08-15T10:00:00Z")
        assertEquals("há 5 dias", calculateRelativeDate(fiveDaysAgo, "UTC", now))

        // Months ago
        val twoMonthsAgo = Instant.parse("2026-06-15T10:00:00Z")
        assertEquals("há 2 meses", calculateRelativeDate(twoMonthsAgo, "UTC", now))

        // Years ago
        val twoYearsAgo = Instant.parse("2024-08-15T10:00:00Z")
        assertEquals("há 2 anos", calculateRelativeDate(twoYearsAgo, "UTC", now))
    }

    @Test
    fun formatNoteDateOutputsLocalizedDateInBrazilianPortuguese() {
        val instant = Instant.parse("2026-09-28T12:00:00Z")
        val formatted = formatNoteDate(instant, "UTC")
        assertTrue(formatted.contains("28 de setembro de 2026"))
    }
}
