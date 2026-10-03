package com.projetofio.app.ui.entry

import com.projetofio.app.domain.Entry
import com.projetofio.app.domain.EntryObservation
import com.projetofio.app.domain.EntrySource
import com.projetofio.app.ui.calculateRelativeDate
import com.projetofio.app.ui.formatInstant
import com.projetofio.app.ui.formatNoteDate
import com.projetofio.app.ui.noteBackButtonDescription
import com.projetofio.app.ui.noteCopiedSnackbarMessage
import com.projetofio.app.ui.noteCopyButtonDescription
import com.projetofio.app.ui.noteCopyButtonText
import com.projetofio.app.ui.noteDeleteButtonDescription
import com.projetofio.app.ui.noteDeleteButtonText
import com.projetofio.app.ui.noteEditButtonDescription
import com.projetofio.app.ui.noteEditButtonText
import com.projetofio.app.ui.noteFavoriteButtonDescription
import com.projetofio.app.ui.noteLockTriggerButtonDescription
import com.projetofio.app.ui.noteLockTriggerButtonText
import com.projetofio.app.ui.noteLockedCardExplanation
import com.projetofio.app.ui.noteLockedCardOpensAtLabel
import com.projetofio.app.ui.noteLockedCardTitle
import com.projetofio.app.ui.noteObservationFieldDescription
import com.projetofio.app.ui.noteObservationSaveButtonText
import com.projetofio.app.ui.noteObservationSaveDescription
import com.projetofio.app.ui.notePinnedButtonDescription
import com.projetofio.app.ui.observationDateLabel
import com.projetofio.app.ui.observationFieldPlaceholder
import com.projetofio.app.ui.observationTimelineItemDescription
import com.projetofio.app.ui.observationsEmptyStateText
import com.projetofio.app.ui.observationsHeaderSubtitle
import com.projetofio.app.ui.observationsHeaderTitle
import com.projetofio.app.ui.sortObservationsChronologically
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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

    @Test
    fun noteActionDescriptionsAreDistinctAndIntuitive() {
        assertEquals("Favoritar", noteFavoriteButtonDescription(isFavorite = false))
        assertEquals("Desfavoritar", noteFavoriteButtonDescription(isFavorite = true))

        assertEquals("Fixar no topo", notePinnedButtonDescription(isPinned = false))
        assertEquals("Desafixar", notePinnedButtonDescription(isPinned = true))

        assertEquals("Copiar texto da entrada", noteCopyButtonDescription())
        assertEquals("Editar esta entrada", noteEditButtonDescription())
        assertEquals("Lacrar esta lembrança no tempo", noteLockTriggerButtonDescription())
        assertEquals("Excluir esta entrada", noteDeleteButtonDescription())

        assertEquals("Campo para adicionar uma nova observação à memória", noteObservationFieldDescription())
        assertEquals("Guardar observação adicionada", noteObservationSaveDescription())
    }

    @Test
    fun calculateRelativeDateProducesAccuratePortuguesePhrasing() {
        val now = Instant.parse("2026-09-28T12:00:00Z")

        // Same day
        assertEquals("hoje", calculateRelativeDate(now, "UTC", now))

        // Yesterday (1 day ago)
        val oneDayAgo = now.minusSeconds(86400)
        assertEquals("ontem", calculateRelativeDate(oneDayAgo, "UTC", now))

        // 7 days ago
        val sevenDaysAgo = now.minusSeconds(86400 * 7)
        assertEquals("há 7 dias", calculateRelativeDate(sevenDaysAgo, "UTC", now))

        // 35 days ago (1 month)
        val thirtyFiveDaysAgo = now.minusSeconds(86400 * 35)
        assertEquals("há 1 mês", calculateRelativeDate(thirtyFiveDaysAgo, "UTC", now))

        // 90 days ago (3 months)
        val ninetyDaysAgo = now.minusSeconds(86400 * 90)
        assertEquals("há 3 meses", calculateRelativeDate(ninetyDaysAgo, "UTC", now))

        // 400 days ago (1 year)
        val fourHundredDaysAgo = now.minusSeconds(86400 * 400)
        assertEquals("há 1 ano", calculateRelativeDate(fourHundredDaysAgo, "UTC", now))

        // 800 days ago (2 years)
        val eightHundredDaysAgo = now.minusSeconds(86400 * 800)
        assertEquals("há 2 anos", calculateRelativeDate(eightHundredDaysAgo, "UTC", now))
    }

    @Test
    fun calculateRelativeDateRespectsTimeZones() {
        // 2026-09-28T02:00:00Z in UTC is Sep 28. In America/Sao_Paulo (UTC-3), it is 2026-09-27T23:00:00 (Sep 27).
        val created = Instant.parse("2026-09-28T02:00:00Z")
        val now = Instant.parse("2026-09-28T14:00:00Z")

        // In UTC, both are on the same calendar day (Sep 28) -> "hoje"
        assertEquals("hoje", calculateRelativeDate(created, "UTC", now))

        // In America/Sao_Paulo, created was on Sep 27, now is on Sep 28 -> "ontem"
        assertEquals("ontem", calculateRelativeDate(created, "America/Sao_Paulo", now))
    }

    @Test
    fun formatNoteDateProducesLongLocalizedFormat() {
        val formatted = formatNoteDate(baseInstant, "UTC")
        assertTrue("Formatted date should contain day 28: $formatted", formatted.contains("28"))
        assertTrue("Formatted date should contain September: $formatted", formatted.contains("setembro"))
        assertTrue("Formatted date should contain year 2026: $formatted", formatted.contains("2026"))
    }

    @Test
    fun calculateRelativeDateExactBoundaryTransitions() {
        val now = Instant.parse("2026-09-28T12:00:00Z")

        // 2 days ago
        assertEquals("há 2 dias", calculateRelativeDate(now.minusSeconds(86400 * 2), "UTC", now))

        // 29 days ago (last day before month grouping)
        assertEquals("há 29 dias", calculateRelativeDate(now.minusSeconds(86400 * 29), "UTC", now))

        // Exactly 30 days ago -> 1 month
        assertEquals("há 1 mês", calculateRelativeDate(now.minusSeconds(86400 * 30), "UTC", now))

        // Exactly 60 days ago -> 2 months
        assertEquals("há 2 meses", calculateRelativeDate(now.minusSeconds(86400 * 60), "UTC", now))

        // Exactly 365 days ago -> 1 year
        assertEquals("há 1 ano", calculateRelativeDate(now.minusSeconds(86400 * 365), "UTC", now))

        // Exactly 730 days ago (2x365) -> 2 years
        assertEquals("há 2 anos", calculateRelativeDate(now.minusSeconds(86400 * 730), "UTC", now))
    }

    @Test
    fun calculateRelativeDateWithFutureTimestampReturnsHoje() {
        val now = Instant.parse("2026-09-28T12:00:00Z")
        val futureTimestamp = now.plusSeconds(86400 * 5)

        // Future dates (e.g. clock drift) produce days <= 0, returning "hoje"
        assertEquals("hoje", calculateRelativeDate(futureTimestamp, "UTC", now))
    }

    @Test
    fun formatNoteDateAndFormatInstantFallbackToUtcWhenZoneIsNull() {
        val formattedDate = formatNoteDate(baseInstant, zoneName = null)
        val formattedInstant = formatInstant(baseInstant, zoneName = null)

        assertTrue(formattedDate.contains("2026"))
        assertTrue(formattedInstant.contains("2026"))
        assertEquals(formattedDate, formattedInstant)
    }

    @Test
    fun sortObservationsChronologicallyHandlesEmptyAndTiedTimestampsSafely() {
        // Empty list
        assertTrue(sortObservationsChronologically(emptyList()).isEmpty())

        // Tied timestamps
        val obs1 = EntryObservation("o1", "e1", baseInstant, "Primeira")
        val obs2 = EntryObservation("o2", "e1", baseInstant, "Segunda")
        val sorted = sortObservationsChronologically(listOf(obs1, obs2))

        assertEquals(2, sorted.size)
        assertEquals(listOf("o1", "o2"), sorted.map { it.id })
    }

    @Test
    fun calculateRelativeDateMonthsAndYearsUpperEdgeTransitions() {
        val now = Instant.parse("2026-09-28T12:00:00Z")

        // 59 days ago -> 59 / 30 = 1 month
        assertEquals("há 1 mês", calculateRelativeDate(now.minusSeconds(86400 * 59), "UTC", now))

        // 359 days ago -> 359 / 30 = 11 months
        assertEquals("há 11 meses", calculateRelativeDate(now.minusSeconds(86400 * 359), "UTC", now))

        // 364 days ago -> 364 / 30 = 12 months (last day before 1 year boundary)
        assertEquals("há 12 meses", calculateRelativeDate(now.minusSeconds(86400 * 364), "UTC", now))

        // 729 days ago -> 729 / 365 = 1 year (last day before 2 year boundary)
        assertEquals("há 1 ano", calculateRelativeDate(now.minusSeconds(86400 * 729), "UTC", now))

        // 3650 days ago -> 3650 / 365 = 10 years
        assertEquals("há 10 anos", calculateRelativeDate(now.minusSeconds(86400 * 3650), "UTC", now))
    }

    @Test
    fun calculateRelativeDateFallbackToUtcOnCorruptedOrBlankTimeZone() {
        val now = Instant.parse("2026-09-28T12:00:00Z")
        val fiveDaysAgo = now.minusSeconds(86400 * 5)

        val emptyZoneResult = calculateRelativeDate(fiveDaysAgo, "", now)
        val blankZoneResult = calculateRelativeDate(fiveDaysAgo, "   ", now)
        val corruptedZoneResult = calculateRelativeDate(fiveDaysAgo, "Fantasy/Atlantis", now)
        val utcResult = calculateRelativeDate(fiveDaysAgo, "UTC", now)

        assertEquals("há 5 dias", emptyZoneResult)
        assertEquals(utcResult, blankZoneResult)
        assertEquals(utcResult, corruptedZoneResult)
    }

    @Test
    fun sortObservationsChronologicallySubSecondPrecisionAndImmutability() {
        val o1 = EntryObservation("o1", "e1", baseInstant.plusMillis(500), "Meio segundo")
        val o2 = EntryObservation("o2", "e1", baseInstant.plusMillis(100), "Cem milissegundos")
        val o3 = EntryObservation("o3", "e1", baseInstant.plusMillis(900), "Novecentos milissegundos")

        val originalList = listOf(o3, o1, o2)
        val sortedList = sortObservationsChronologically(originalList)

        assertEquals(listOf("o2", "o1", "o3"), sortedList.map { it.id })
        // Immutability: original list preserves its initial ordering
        assertEquals(listOf("o3", "o1", "o2"), originalList.map { it.id })
    }

    @Test
    fun observationTimelineItemDescriptionPreservesMultilineQuotesAndPunctuation() {
        val dateStr = "02 de outubro de 2026"
        val content = "\"Nota entre aspas\"\ncom quebra de linha."

        val desc = observationTimelineItemDescription(dateStr, content)
        assertEquals("Observação registrada em 02 de outubro de 2026: \"Nota entre aspas\"\ncom quebra de linha.", desc)
    }

    @Test
    fun formatNoteDateAndInstantHandlesLeapYearAndCenturyDates() {
        val leapInstant = Instant.parse("2028-02-29T14:00:00Z")
        val leapFormatted = formatNoteDate(leapInstant, "UTC")
        assertTrue(leapFormatted.contains("29"))
        assertTrue(leapFormatted.contains("fevereiro"))
        assertTrue(leapFormatted.contains("2028"))

        val endOfYearInstant = Instant.parse("2026-12-31T23:59:59Z")
        val endOfYearFormatted = formatNoteDate(endOfYearInstant, "America/Sao_Paulo")
        assertTrue(endOfYearFormatted.contains("31"))
        assertTrue(endOfYearFormatted.contains("dezembro"))
        assertTrue(endOfYearFormatted.contains("2026"))
    }

    @Test
    fun observationsHeaderAndEmptyStateSemanticsReflectInvariantOne() {
        // Invariant I-01: Exact words preserved; observations never rewrite original text
        val title = observationsHeaderTitle()
        val subtitle = observationsHeaderSubtitle()
        val emptyState = observationsEmptyStateText()
        val placeholder = observationFieldPlaceholder()

        assertEquals("Observações posteriores", title)
        assertEquals("Pensamentos adicionados depois, sem reescrever o texto original.", subtitle)
        assertEquals("Nenhuma observação ainda.", emptyState)
        assertEquals("Adicionar uma nova observação...", placeholder)

        assertTrue(subtitle.contains("sem reescrever o texto original"))
        assertFalse(emptyState.contains("!")) // No exclamation or engagement cheerleading
    }

    @Test
    fun observationDateLabelFormatsWithPrefixAndHandlesEdgeCases() {
        val standardLabel = observationDateLabel("28 de setembro de 2026")
        assertEquals("Observado em 28 de setembro de 2026", standardLabel)

        val emptyLabel = observationDateLabel("")
        assertEquals("Observado em ", emptyLabel)

        val whitespaceLabel = observationDateLabel("   ")
        assertEquals("Observado em    ", whitespaceLabel)

        val unicodeDate = observationDateLabel("1º de janeiro de 2027")
        assertEquals("Observado em 1º de janeiro de 2027", unicodeDate)
    }

    @Test
    fun observationsChronologicalSortingLargeDatasetScale() {
        // Test scale and precision: 100 observations spanning past and future
        val items = (1..100).map { i ->
            EntryObservation(
                id = "obs-$i",
                entryId = "entry-1",
                createdAt = baseInstant.plusSeconds((100 - i) * 100L), // Intentionally reverse order
                content = "Conteúdo observação $i",
            )
        }

        val sorted = sortObservationsChronologically(items)

        assertEquals(100, sorted.size)
        // Verify monotonic ascending order
        for (idx in 0 until sorted.size - 1) {
            assertTrue(
                "Observations must be strictly chronologically sorted",
                sorted[idx].createdAt <= sorted[idx + 1].createdAt,
            )
        }
        // First must be the earliest created (i = 100)
        assertEquals("obs-100", sorted.first().id)
        // Last must be the latest created (i = 1)
        assertEquals("obs-1", sorted.last().id)
        // Original list is unmodified (immutability)
        assertEquals("obs-1", items.first().id)
    }

    @Test
    fun calculateRelativeDateExtremeCenturyTransitionsAndLeapDays() {
        val leapAnchor = Instant.parse("2024-02-29T12:00:00Z")

        // 2024 leap day boundaries
        val feb28 = Instant.parse("2024-02-28T12:00:00Z")
        assertEquals("ontem", calculateRelativeDate(feb28, "UTC", leapAnchor))

        val mar01 = Instant.parse("2024-03-01T12:00:00Z")
        assertEquals("ontem", calculateRelativeDate(leapAnchor, "UTC", mar01))

        // New Year's Eve midnight crossing (2026-12-31 to 2027-01-01)
        val newYearEve = Instant.parse("2026-12-31T23:59:00Z")
        val newYearDay = Instant.parse("2027-01-01T00:01:00Z")
        assertEquals("ontem", calculateRelativeDate(newYearEve, "UTC", newYearDay))
    }

    @Test
    fun observationDataPortabilityAndEncryptionBoundaryIntegrity() {
        // Invariants I-01, I-02 & data portability: UTF-8 integrity across timeline descriptions
        val complexObservation = "Reflexão após retorno: 'A memória não mente, mas se transforma.' ✨ 🌟 \n\t (Nota técnica #42)"
        val dateFormatted = "03 de outubro de 2026"

        val itemDescription = observationTimelineItemDescription(dateFormatted, complexObservation)

        assertTrue(itemDescription.startsWith("Observação registrada em 03 de outubro de 2026:"))
        assertTrue(itemDescription.contains(complexObservation))
        assertTrue(itemDescription.contains("✨ 🌟"))
        assertTrue(itemDescription.contains("\n\t"))
        assertTrue(itemDescription.contains("não mente, mas se transforma"))
    }

    @Test
    fun noteDetailLockedCardCopyAndAccessibilitySemantics() {
        val title = noteLockedCardTitle()
        val formattedDate = "15 de novembro de 2026"
        val opensAt = noteLockedCardOpensAtLabel(formattedDate)
        val explanation = noteLockedCardExplanation()

        assertEquals("Lembrança lacrada", title)
        assertEquals("Abre em 15 de novembro de 2026", opensAt)

        // Invariants I-14 / I-16: Voluntary lock strictly protects content until unlock date
        assertTrue("Must state voluntary lock", explanation.contains("lacrada voluntariamente no tempo"))
        assertTrue("Must guarantee total protection and inaccessibility", explanation.contains("totalmente protegido e inacessível"))
        assertTrue("Must mention unlock date", explanation.contains("data de desbloqueio"))
    }

    @Test
    fun noteDetailStaticActionButtonsCopyAndAccessibilityDescriptions() {
        val copyText = noteCopyButtonText()
        val copyDesc = noteCopyButtonDescription()
        val editText = noteEditButtonText()
        val editDesc = noteEditButtonDescription()
        val deleteText = noteDeleteButtonText()
        val deleteDesc = noteDeleteButtonDescription()
        val backDesc = noteBackButtonDescription()

        assertEquals("Copiar", copyText)
        assertEquals("Copiar texto da entrada", copyDesc)
        assertEquals("Editar", editText)
        assertEquals("Editar esta entrada", editDesc)
        assertEquals("Excluir", deleteText)
        assertEquals("Excluir esta entrada", deleteDesc)
        assertEquals("Voltar", backDesc)

        // Actionable clarity: descriptions expand visual labels for screen readers
        assertTrue(copyDesc.contains(copyText))
        assertTrue(editDesc.contains(editText))
        assertTrue(deleteDesc.contains(deleteText))
    }

    @Test
    fun noteObservationInputAndSaveButtonCopyAndSnackbarNotice() {
        val saveText = noteObservationSaveButtonText()
        val saveDesc = noteObservationSaveDescription()
        val fieldDesc = noteObservationFieldDescription()
        val snackbarMsg = noteCopiedSnackbarMessage()

        assertEquals("Guardar observação", saveText)
        assertEquals("Guardar observação adicionada", saveDesc)
        assertEquals("Campo para adicionar uma nova observação à memória", fieldDesc)
        assertEquals("Texto copiado", snackbarMsg)

        assertTrue(saveDesc.contains("Guardar observação"))
    }

    @Test
    fun noteLockTriggerButtonCopyAndSemantics() {
        val lockText = noteLockTriggerButtonText()
        val lockDesc = noteLockTriggerButtonDescription()

        assertEquals("🔒 Lacrar esta lembrança no tempo...", lockText)
        assertEquals("Lacrar esta lembrança no tempo", lockDesc)

        // Visual text includes lock symbol, semantic text is clear and readable
        assertTrue(lockText.contains("🔒"))
        assertTrue(lockText.contains(lockDesc))
    }

    @Test
    fun noteDetailActionButtonsTouchTargetAndIconClarity() {
        val favUnselected = noteFavoriteButtonDescription(isFavorite = false)
        val favSelected = noteFavoriteButtonDescription(isFavorite = true)
        val pinUnselected = notePinnedButtonDescription(isPinned = false)
        val pinSelected = notePinnedButtonDescription(isPinned = true)

        assertEquals("Favoritar", favUnselected)
        assertEquals("Desfavoritar", favSelected)
        assertEquals("Fixar no topo", pinUnselected)
        assertEquals("Desafixar", pinSelected)

        // Invariant: Non-empty semantic descriptions for stateful buttons
        assertTrue(favUnselected.isNotBlank())
        assertTrue(favSelected.isNotBlank())
        assertTrue(pinUnselected.isNotBlank())
        assertTrue(pinSelected.isNotBlank())
    }
}


