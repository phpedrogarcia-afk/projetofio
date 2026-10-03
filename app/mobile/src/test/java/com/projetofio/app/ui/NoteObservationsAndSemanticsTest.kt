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

    @Test
    fun entryObservationContractEnforcesNonBlankFieldsAndDefaultSchema() {
        val now = Instant.parse("2026-10-02T12:00:00Z")
        val validObs = EntryObservation(
            id = "obs-valid",
            entryId = "entry-1",
            createdAt = now,
            content = "Observação legítima e factual.",
        )
        assertEquals("obs-valid", validObs.id)
        assertEquals(5, validObs.schemaVersion)

        // Blank id is rejected
        org.junit.Assert.assertThrows(IllegalArgumentException::class.java) {
            validObs.copy(id = "   ")
        }

        // Blank entryId is rejected
        org.junit.Assert.assertThrows(IllegalArgumentException::class.java) {
            validObs.copy(entryId = "")
        }

        // Blank content is rejected
        org.junit.Assert.assertThrows(IllegalArgumentException::class.java) {
            validObs.copy(content = "\t \n")
        }
    }

    @Test
    fun noteFavoriteAndPinnedButtonDescriptionsReflectToggledState() {
        // Favorite toggle descriptions
        assertEquals("Desfavoritar", noteFavoriteButtonDescription(isFavorite = true))
        assertEquals("Favoritar", noteFavoriteButtonDescription(isFavorite = false))

        // Pinned toggle descriptions
        assertEquals("Desafixar", notePinnedButtonDescription(isPinned = true))
        assertEquals("Fixar no topo", notePinnedButtonDescription(isPinned = false))
    }

    @Test
    fun calculateRelativeDateHandlesSingularMonthAndYearBoundaries() {
        val now = Instant.parse("2026-08-20T12:00:00Z")

        // Exactly 30 days ago (1 month singular)
        val thirtyDaysAgo = now.minusSeconds(30L * 86400)
        assertEquals("há 1 mês", calculateRelativeDate(thirtyDaysAgo, "UTC", now))

        // 59 days ago (still 1 month)
        val fiftyNineDaysAgo = now.minusSeconds(59L * 86400)
        assertEquals("há 1 mês", calculateRelativeDate(fiftyNineDaysAgo, "UTC", now))

        // 60 days ago (2 months plural)
        val sixtyDaysAgo = now.minusSeconds(60L * 86400)
        assertEquals("há 2 meses", calculateRelativeDate(sixtyDaysAgo, "UTC", now))

        // Exactly 365 days ago (1 year singular)
        val oneYearAgo = now.minusSeconds(365L * 86400)
        assertEquals("há 1 ano", calculateRelativeDate(oneYearAgo, "UTC", now))

        // 729 days ago (still 1 year)
        val almostTwoYearsAgo = now.minusSeconds(729L * 86400)
        assertEquals("há 1 ano", calculateRelativeDate(almostTwoYearsAgo, "UTC", now))

        // 730 days ago (2 years plural)
        val twoYearsAgo = now.minusSeconds(730L * 86400)
        assertEquals("há 2 anos", calculateRelativeDate(twoYearsAgo, "UTC", now))
    }

    @Test
    fun formatNoteDateFallsBackSafelyOnInvalidOrNullTimeZone() {
        val instant = Instant.parse("2026-10-02T12:00:00Z")

        // Null timezone falls back to UTC safely
        val formattedNull = formatNoteDate(instant, null)
        assertTrue(formattedNull.contains("2 de outubro de 2026"))

        // Invalid timezone falls back to UTC safely without crashing
        val formattedInvalid = formatNoteDate(instant, "Corrupt/Invalid_Zone")
        assertTrue(formattedInvalid.contains("2 de outubro de 2026"))

        // Valid timezone formats correctly
        val formattedSaoPaulo = formatNoteDate(instant, "America/Sao_Paulo")
        assertTrue(formattedSaoPaulo.contains("2 de outubro de 2026"))
    }

    @Test
    fun entryObservationConstructorRejectsWhitespaceOnlyStringsWithVariousControlChars() {
        val now = Instant.parse("2026-10-02T12:00:00Z")
        val base = EntryObservation("id-1", "entry-1", now, "Conteúdo legítimo")

        // Carriage return + line feed
        org.junit.Assert.assertThrows(IllegalArgumentException::class.java) {
            base.copy(content = "\r\n")
        }

        // Tabs and mixed whitespace
        org.junit.Assert.assertThrows(IllegalArgumentException::class.java) {
            base.copy(id = " \t \r \n ")
        }

        // Form feed and vertical tabs
        org.junit.Assert.assertThrows(IllegalArgumentException::class.java) {
            base.copy(entryId = "\u000C\t")
        }
    }

    @Test
    fun sortObservationsChronologicallyMultipleTiedTimestampsPreservesStableOrder() {
        val obsA = sampleObservation("obs-a", 0, "Observação A")
        val obsB = sampleObservation("obs-b", 0, "Observação B")
        val obsC = sampleObservation("obs-c", 0, "Observação C")

        val list1 = listOf(obsA, obsB, obsC)
        val sorted1 = sortObservationsChronologically(list1)
        assertEquals(listOf("obs-a", "obs-b", "obs-c"), sorted1.map { it.id })

        val list2 = listOf(obsC, obsA, obsB)
        val sorted2 = sortObservationsChronologically(list2)
        assertEquals(listOf("obs-c", "obs-a", "obs-b"), sorted2.map { it.id })
    }

    @Test
    fun calculateRelativeDateWithLeapDayAndYearEndBoundaries() {
        // Leap year: Feb 29 to March 1 is 1 day (ontem)
        val leapDay = Instant.parse("2028-02-29T12:00:00Z")
        val marchFirst = Instant.parse("2028-03-01T12:00:00Z")
        assertEquals("ontem", calculateRelativeDate(leapDay, "UTC", marchFirst))

        // Feb 28 to March 1 in leap year is 2 days (há 2 dias)
        val feb28 = Instant.parse("2028-02-28T12:00:00Z")
        assertEquals("há 2 dias", calculateRelativeDate(feb28, "UTC", marchFirst))
    }

    @Test
    fun observationTimelineItemDescriptionHandlesEmptyAndSingleWordContent() {
        val singleWordDesc = observationTimelineItemDescription("Hoje, 10:00", "Silêncio")
        assertEquals("Observação registrada em Hoje, 10:00: Silêncio", singleWordDesc)

        val emptyDateDesc = observationTimelineItemDescription("", "Apenas uma observação")
        assertEquals("Observação registrada em : Apenas uma observação", emptyDateDesc)
    }

    @Test
    fun formatNoteDateDifferentLocalesAndCenturyBoundaries() {
        val centuryEnd = Instant.parse("2099-12-31T23:59:59Z")
        val formattedCentury = formatNoteDate(centuryEnd, "UTC")
        assertTrue(formattedCentury.contains("31 de dezembro de 2099"))

        val millenniumStart = Instant.parse("2000-01-01T00:00:00Z")
        val formattedMillennium = formatNoteDate(millenniumStart, "UTC")
        assertTrue(formattedMillennium.contains("1 de janeiro de 2000"))
    }

    @Test
    fun formatInstantNullHandlingTimezonesAndCrossMidnightShift() {
        // Null instant returns empty string safely
        assertEquals("", formatInstant(null, "UTC"))
        assertEquals("", formatInstant(null, null))

        // Cross-midnight timestamp: 2026-09-30T23:30:00Z
        val crossMidnight = Instant.parse("2026-09-30T23:30:00Z")

        // In America/Sao_Paulo (UTC-3), it is 20:30 on Sept 30
        val formattedSp = formatInstant(crossMidnight, "America/Sao_Paulo")
        assertTrue(formattedSp.contains("30 de setembro de 2026"))

        // In Asia/Tokyo (UTC+9), it is 08:30 on Oct 1
        val formattedTokyo = formatInstant(crossMidnight, "Asia/Tokyo")
        assertTrue(formattedTokyo.contains("1 de outubro de 2026"))

        // Corrupted or null timezone falls back safely to UTC without throwing
        val formattedInvalid = formatInstant(crossMidnight, "Corrupt/Invalid_Zone")
        assertTrue(formattedInvalid.contains("30 de setembro de 2026"))

        val formattedNullZone = formatInstant(crossMidnight, null)
        assertTrue(formattedNullZone.contains("30 de setembro de 2026"))
    }

    @Test
    fun calculateRelativeDateExtremeLongevityDecadesAndFutureDrift() {
        val now = Instant.parse("2026-10-02T12:00:00Z")

        // Future clock drift (days <= 0) must return "hoje" and never a negative interval
        val futureDate = now.plusSeconds(86400 * 5)
        assertEquals("hoje", calculateRelativeDate(futureDate, "UTC", now))

        // Extreme longevity: 10, 20 and 50 years ago
        val tenYearsAgo = now.minusSeconds(3650L * 86400)
        assertEquals("há 10 anos", calculateRelativeDate(tenYearsAgo, "UTC", now))

        val twentyYearsAgo = now.minusSeconds(7300L * 86400)
        assertEquals("há 20 anos", calculateRelativeDate(twentyYearsAgo, "UTC", now))

        val fiftyYearsAgo = now.minusSeconds(18250L * 86400)
        assertEquals("há 50 anos", calculateRelativeDate(fiftyYearsAgo, "UTC", now))
    }

    @Test
    fun calculateRelativeDateTimezoneLocalizationShiftsDayBoundary() {
        val createdAt = Instant.parse("2026-08-20T01:00:00Z")
        val now = Instant.parse("2026-08-20T23:00:00Z")

        // In UTC: both timestamps fall on 2026-08-20 -> "hoje"
        assertEquals("hoje", calculateRelativeDate(createdAt, "UTC", now))

        // In America/Sao_Paulo (UTC-3):
        // createdAt local date is 2026-08-19 (22:00)
        // now local date is 2026-08-20 (20:00)
        // Days between is 1 -> "ontem"
        assertEquals("ontem", calculateRelativeDate(createdAt, "America/Sao_Paulo", now))
    }

    @Test
    fun observationTimelineItemDescriptionMultilineQuotesAndPunctuation() {
        val multilineContent = "Linha 1: Recordação inicial.\n\"Entre aspas\": reflexão.\n✦ Símbolo e acentos: café, emoção."
        val result = observationTimelineItemDescription("15 de agosto de 2026 às 14:00", multilineContent)

        assertEquals("Observação registrada em 15 de agosto de 2026 às 14:00: $multilineContent", result)
        assertTrue(result.contains("\"Entre aspas\""))
        assertTrue(result.contains("café, emoção"))
        assertTrue(result.contains("✦"))
    }

    @Test
    fun entryObservationContractDefaultValuesAndImmutability() {
        val now = Instant.parse("2026-10-02T12:00:00Z")
        val obs = EntryObservation("id-123", "entry-456", now, "Observação de teste")

        assertEquals(5, obs.schemaVersion)
        assertEquals("id-123", obs.id)
        assertEquals("entry-456", obs.entryId)
        assertEquals(now, obs.createdAt)
        assertEquals("Observação de teste", obs.content)

        val modified = obs.copy(content = "Observação atualizada")
        assertEquals("Observação atualizada", modified.content)
        assertEquals(obs.id, modified.id)
        assertEquals(obs.entryId, modified.entryId)
        assertEquals(obs.createdAt, modified.createdAt)
        assertEquals(obs.schemaVersion, modified.schemaVersion)

        org.junit.Assert.assertThrows(IllegalArgumentException::class.java) {
            obs.copy(content = "   ")
        }
    }

    @Test
    fun noteScreenAndDialogTestTagsContract() {
        assertEquals("fio-note-screen", noteScreenTestTag())
        assertEquals("fio-note-back-button", noteBackButtonTestTag())
        assertEquals("fio-note-favorite-button", noteFavoriteButtonTestTag())
        assertEquals("fio-note-pin-button", notePinButtonTestTag())
        assertEquals("fio-note-copy-button", noteCopyButtonTestTag())
        assertEquals("fio-note-edit-button", noteEditButtonTestTag())
        assertEquals("fio-note-lock-card", noteLockCardTestTag())
        assertEquals("fio-note-date", noteDateTestTag())
        assertEquals("fio-note-relative-date", noteRelativeDateTestTag())
        assertEquals("fio-note-content", noteContentTestTag())
        assertEquals("fio-note-observations-title", noteObservationsTitleTestTag())
        assertEquals("fio-note-observation-field", noteObservationFieldTestTag())
        assertEquals("fio-note-observation-save-button", noteObservationSaveButtonTestTag())
        assertEquals("fio-note-lock-button", noteLockButtonTestTag())
        assertEquals("fio-note-delete-button", noteDeleteButtonTestTag())
        assertEquals("fio-edit-entry-dialog", editEntryDialogTestTag())
        assertEquals("fio-edit-entry-field", editEntryFieldTestTag())
        assertEquals("fio-edit-entry-save", editEntrySaveTestTag())
        assertEquals("fio-edit-entry-cancel", editEntryCancelTestTag())
    }

    @Test
    fun calculateRelativeDateFineGrainedBoundariesContract() {
        val now = Instant.parse("2026-10-02T12:00:00Z")

        // Exact day boundary (0 days -> hoje)
        assertEquals("hoje", calculateRelativeDate(now, "UTC", now))

        // Future drift (negative days -> hoje)
        assertEquals("hoje", calculateRelativeDate(now.plusSeconds(86400 * 3), "UTC", now))

        // Yesterday (1 day)
        assertEquals("ontem", calculateRelativeDate(now.minusSeconds(86400), "UTC", now))

        // Days range (2 to 29 days)
        assertEquals("há 2 dias", calculateRelativeDate(now.minusSeconds(2 * 86400), "UTC", now))
        assertEquals("há 15 dias", calculateRelativeDate(now.minusSeconds(15 * 86400), "UTC", now))
        assertEquals("há 29 dias", calculateRelativeDate(now.minusSeconds(29 * 86400), "UTC", now))

        // Months range (30 to 364 days)
        assertEquals("há 1 mês", calculateRelativeDate(now.minusSeconds(30 * 86400), "UTC", now))
        assertEquals("há 1 mês", calculateRelativeDate(now.minusSeconds(59 * 86400), "UTC", now))
        assertEquals("há 2 meses", calculateRelativeDate(now.minusSeconds(60 * 86400), "UTC", now))
        assertEquals("há 2 meses", calculateRelativeDate(now.minusSeconds(89 * 86400), "UTC", now))
        assertEquals("há 3 meses", calculateRelativeDate(now.minusSeconds(90 * 86400), "UTC", now))
        assertEquals("há 11 meses", calculateRelativeDate(now.minusSeconds(330 * 86400), "UTC", now))
        assertEquals("há 12 meses", calculateRelativeDate(now.minusSeconds(360 * 86400), "UTC", now))
        assertEquals("há 12 meses", calculateRelativeDate(now.minusSeconds(364 * 86400), "UTC", now))

        // Years range (365+ days)
        assertEquals("há 1 ano", calculateRelativeDate(now.minusSeconds(365 * 86400), "UTC", now))
        assertEquals("há 1 ano", calculateRelativeDate(now.minusSeconds(729 * 86400), "UTC", now))
        assertEquals("há 2 anos", calculateRelativeDate(now.minusSeconds(730 * 86400), "UTC", now))
        assertEquals("há 3 anos", calculateRelativeDate(now.minusSeconds(1095 * 86400), "UTC", now))
    }

    @Test
    fun noteLockedCardCopyAndExplanationContract() {
        assertEquals("Lembrança lacrada", noteLockedCardTitle())
        assertEquals("Abre em 15 de outubro de 2026", noteLockedCardOpensAtLabel("15 de outubro de 2026"))
        assertEquals(
            "Esta nota foi lacrada voluntariamente no tempo. O conteúdo permanece totalmente protegido e inacessível até a data de desbloqueio.",
            noteLockedCardExplanation(),
        )
        assertEquals("🔒 Lacrar esta lembrança no tempo...", noteLockTriggerButtonText())
    }

    @Test
    fun observationsHeaderAndDateLabelContract() {
        assertEquals("Observações posteriores", observationsHeaderTitle())
        assertEquals(
            "Pensamentos adicionados depois, sem reescrever o texto original.",
            observationsHeaderSubtitle(),
        )
        assertEquals("Nenhuma observação ainda.", observationsEmptyStateText())
        assertEquals("Observado em 15 de agosto de 2026", observationDateLabel("15 de agosto de 2026"))
        assertEquals("Adicionar uma nova observação...", observationFieldPlaceholder())
        assertEquals("Guardar observação", noteObservationSaveButtonText())
    }

    @Test
    fun noteScreenStaticCopyAndButtonTextContract() {
        assertEquals("Voltar", noteBackButtonDescription())
        assertEquals("Texto copiado", noteCopiedSnackbarMessage())
        assertEquals("Copiar", noteCopyButtonText())
        assertEquals("Editar", noteEditButtonText())
        assertEquals("Excluir", noteDeleteButtonText())
        assertEquals("Editar entrada", editEntryDialogTitle())
        assertEquals("Guardar alterações", editEntrySaveButtonText())
        assertEquals("Cancelar", editEntryCancelButtonText())
    }
}
