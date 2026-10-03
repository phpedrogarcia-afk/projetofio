package com.projetofio.app.domain

import com.projetofio.app.application.FioService
import com.projetofio.app.ui.noteObservationFieldDescription
import com.projetofio.app.ui.noteObservationSaveDescription
import com.projetofio.app.ui.observationDateLabel
import com.projetofio.app.ui.observationFieldPlaceholder
import com.projetofio.app.ui.observationTimelineItemDescription
import com.projetofio.app.ui.observationsEmptyStateText
import com.projetofio.app.ui.observationsHeaderSubtitle
import com.projetofio.app.ui.observationsHeaderTitle
import com.projetofio.app.ui.sortObservationsChronologically
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/**
 * Invariants I-01, I-14 & ADR-041:
 * Entry Observation Timeline Ordering and Non-Mutilation Contract.
 *
 * Verifies that observation layers maintain strict ascending chronological order,
 * fail closed upon blank content, provide clear TalkBack announcements,
 * and explicitly protect the autobiographical original text from being rewritten or mutated.
 */
class EntryObservationTimelineOrderingContractTest {

    private val baseInstant = Instant.parse("2026-10-03T12:00:00Z")
    private val clock = Clock.fixed(baseInstant, ZoneOffset.UTC)
    private val idGen = IdGenerator { "obs-gen-123" }

    @Test
    fun entryObservationModelInvariantsAndBlankValidationContract() {
        // Valid observation instantiates cleanly
        val validObs = EntryObservation(
            id = "obs-1",
            entryId = "entry-1",
            createdAt = baseInstant,
            content = "Reflexão posterior legítima",
        )
        assertEquals("obs-1", validObs.id)
        assertEquals("entry-1", validObs.entryId)
        assertEquals("Reflexão posterior legítima", validObs.content)
        assertEquals(baseInstant, validObs.createdAt)
        assertEquals(CURRENT_RECORD_SCHEMA_VERSION, validObs.schemaVersion)

        // Blank id must fail closed
        try {
            EntryObservation(id = "   ", entryId = "entry-1", createdAt = baseInstant, content = "Conteúdo")
            fail("Expected IllegalArgumentException for blank id")
        } catch (e: IllegalArgumentException) {
            // expected
        }

        // Blank entryId must fail closed
        try {
            EntryObservation(id = "obs-1", entryId = "", createdAt = baseInstant, content = "Conteúdo")
            fail("Expected IllegalArgumentException for blank entryId")
        } catch (e: IllegalArgumentException) {
            // expected
        }

        // Blank content must fail closed
        try {
            EntryObservation(id = "obs-1", entryId = "entry-1", createdAt = baseInstant, content = "   \n\t  ")
            fail("Expected IllegalArgumentException for blank content")
        } catch (e: IllegalArgumentException) {
            // expected
        }
    }

    @Test
    fun observationTimelineStrictAscendingChronologicalOrderingContract() {
        val o1 = EntryObservation("o1", "e1", baseInstant.plusSeconds(10), "Primeira")
        val o2 = EntryObservation("o2", "e1", baseInstant.plusSeconds(3600), "Segunda (1 hora depois)")
        val o3 = EntryObservation("o3", "e1", baseInstant.plusSeconds(86400), "Terceira (1 dia depois)")
        val o4 = EntryObservation("o4", "e1", baseInstant.plusSeconds(86400 * 7), "Quarta (1 semana depois)")
        val o5 = EntryObservation("o5", "e1", baseInstant.plusSeconds(86400 * 30), "Quinta (1 mês depois)")

        // Disordered input
        val unordered = listOf(o4, o2, o5, o1, o3)
        val sorted = sortObservationsChronologically(unordered)

        assertEquals("Sorted list must match exact chronological sequence", listOf("o1", "o2", "o3", "o4", "o5"), sorted.map { it.id })

        // Check sequential ordering property
        for (i in 0 until sorted.size - 1) {
            assertTrue(
                "Chronological inversion between $i and ${i + 1}",
                !sorted[i].createdAt.isAfter(sorted[i + 1].createdAt),
            )
        }

        // Empty list sorts cleanly
        assertTrue(sortObservationsChronologically(emptyList()).isEmpty())

        // Singleton list sorts cleanly
        assertEquals(listOf(o1), sortObservationsChronologically(listOf(o1)))
    }

    @Test
    fun observationAccessibilityAndDateLabelContract() {
        val dateFormatted = "3 de outubro de 2026"
        val content = "Percebi que aquela tarde mudou minha perspectiva."

        val itemDescription = observationTimelineItemDescription(dateFormatted, content)
        assertEquals("Observação registrada em 3 de outubro de 2026: Percebi que aquela tarde mudou minha perspectiva.", itemDescription)
        assertTrue(itemDescription.startsWith("Observação registrada em "))
        assertTrue(itemDescription.contains(content))

        val dateLabel = observationDateLabel(dateFormatted)
        assertEquals("Observado em 3 de outubro de 2026", dateLabel)
        assertTrue(dateLabel.startsWith("Observado em "))

        assertEquals("Campo para adicionar uma nova observação à memória", noteObservationFieldDescription())
        assertEquals("Guardar observação adicionada", noteObservationSaveDescription())
    }

    @Test
    fun observationHeaderGuaranteeOfAutobiographicalNonMutilationContract() {
        // Invariant I-01 & ADR-041: Non-mutilation guarantee
        val title = observationsHeaderTitle()
        val subtitle = observationsHeaderSubtitle()
        val emptyState = observationsEmptyStateText()
        val placeholder = observationFieldPlaceholder()

        assertEquals("Observações posteriores", title)
        assertEquals("Pensamentos adicionados depois, sem reescrever o texto original.", subtitle)

        // Must explicitly reassure the user that the original text is preserved
        assertTrue(subtitle.contains("sem reescrever o texto original"))
        assertTrue(subtitle.contains("Pensamentos adicionados depois"))

        assertEquals("Nenhuma observação ainda.", emptyState)
        assertEquals("Adicionar uma nova observação...", placeholder)
    }

    @Test
    fun fioServiceAddObservationVerbatimPreservationAndBlankRejectionContract() = runBlocking {
        val storedObservations = mutableListOf<EntryObservation>()
        val fakeRepo = object : FakeObservationRepository() {
            override suspend fun addObservation(observation: EntryObservation) {
                storedObservations.add(observation)
            }
        }
        val service = FioService(fakeRepo, clock, idGen)

        // 1. Add valid observation with whitespace padding (verbatim exact words preservation)
        val added = service.addObservation("entry-xyz", "   Texto com espaços nas pontas   ")
        assertEquals("obs-gen-123", added.id)
        assertEquals("entry-xyz", added.entryId)
        assertEquals("   Texto com espaços nas pontas   ", added.content)
        assertEquals(baseInstant, added.createdAt)

        // Must have been persisted to repository
        assertEquals(1, storedObservations.size)
        assertEquals(added, storedObservations[0])

        // 2. Adding blank observation must fail closed without persisting
        try {
            service.addObservation("entry-xyz", "   \n\t   ")
            fail("Expected IllegalArgumentException for blank observation content")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message?.contains("Blank observations are not persisted") == true)
        }

        // Repository still has only 1 observation
        assertEquals(1, storedObservations.size)
    }

    private open class FakeObservationRepository : FioRepository {
        override fun observeActiveEntries(): Flow<List<Entry>> = MutableStateFlow(emptyList())
        override fun observeDeletedEntries(): Flow<List<Entry>> = MutableStateFlow(emptyList())
        override suspend fun findEntry(id: String): Entry? = null
        override suspend fun loadDraft(): Draft? = null
        override suspend fun saveDraft(draft: Draft) = Unit
        override suspend fun clearDraft() = Unit
        override suspend fun insertEntryAndClearDraft(entry: Entry) = Unit
        override suspend fun updateEntry(entry: Entry) = Unit
        override suspend fun deleteEntry(id: String, deletedAtMillis: Long, purgeAfterMillis: Long) = Unit
        override suspend fun recoverEntry(id: String) = Unit
        override suspend fun purgeEntry(id: String) = Unit
        override suspend fun purgeExpired(nowMillis: Long): Int = 0
        override suspend fun loadSettings(): AppSettings = AppSettings()
        override suspend fun saveSettings(settings: AppSettings) = Unit
        override suspend fun setFavorite(id: String, isFavorite: Boolean) = Unit
        override suspend fun setPinned(id: String, isPinned: Boolean) = Unit
        override suspend fun lockEntry(id: String, lockedUntilMillis: Long) = Unit
        override suspend fun addObservation(observation: EntryObservation) = Unit
        override suspend fun loadObservations(entryId: String): List<EntryObservation> = emptyList()
        override fun observeObservations(entryId: String): Flow<List<EntryObservation>> = MutableStateFlow(emptyList())
        override suspend fun processExpiredEphemeralEntries(nowMillis: Long): Int = 0
    }
}
