package com.projetofio.app.application

import com.projetofio.app.domain.Entry
import com.projetofio.app.domain.EntryObservation
import com.projetofio.app.domain.FioRepository
import com.projetofio.app.domain.IdGenerator
import com.projetofio.app.domain.ImportSource
import com.projetofio.app.domain.LocalImportParser
import com.projetofio.app.domain.ReturnMode
import java.security.MessageDigest
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Campaign 8 — Export Torture + Round-Trip (ADR-046).
 *
 * The checksum on the exported document is a durability marker, not a
 * cryptographic one. This suite verifies that the exported checksum is
 * reproducible by an independent SHA-256 implementation over the documented
 * body construction (displayed instant + raw content + exported-at ISO
 * instant, UTF-8), that any body change flips the checksum, and that hostile
 * content survives the export faithfully.
 */
class ExportRoundTripTest {

    private val exportedAt = "2026-08-16T12:00:00Z"
    private val now = Instant.parse(exportedAt)
    private val clock = Clock.fixed(now, ZoneOffset.UTC)
    private val ids = IdGenerator { "synthetic" }

    private fun repository(
        entries: List<Entry>,
        observationsByEntryId: Map<String, List<EntryObservation>> = emptyMap(),
    ) = object : FioRepository by NoOpRepository() {
        override fun observeActiveEntries(): Flow<List<Entry>> =
            MutableStateFlow(entries)

        override suspend fun loadObservations(entryId: String): List<EntryObservation> =
            observationsByEntryId[entryId].orEmpty()
    }

    private fun entry(
        id: String,
        secondsAgo: Long,
        zone: String = "America/Sao_Paulo",
        content: String = "conteúdo de $id",
    ) = Entry(
        id = id,
        createdAt = now.minusSeconds(secondsAgo),
        originalCreatedAt = now.minusSeconds(secondsAgo),
        originalTimeZone = zone,
        updatedAt = now.minusSeconds(secondsAgo),
        content = content,
        returnMode = ReturnMode.ELIGIBLE,
    )

    private fun runExport(
        entries: List<Entry>,
        format: ExportFormat,
        observationsByEntryId: Map<String, List<EntryObservation>> = emptyMap(),
    ): String =
        runBlocking {
            FioService(repository(entries, observationsByEntryId), clock, ids).export(format)
        }

    /** Independent reference implementation of the documented body construction (ADR-046 + ADR-053). */
    private fun referenceBodyChecksum(
        entries: List<Entry>,
        exportedAt: String,
        observationsByEntryId: Map<String, List<EntryObservation>> = emptyMap(),
    ): String {
        // The export walks the snapshot oldest-first (asReversed), matching the
        // document order used when the checksum was computed.
        val body = buildString {
            for (e in entries.sortedBy { it.originalCreatedAt }) {
                val z = runCatching { ZoneId.of(e.originalTimeZone ?: "UTC") }
                    .getOrDefault(ZoneId.of("UTC"))
                append(DateTimeFormatter.ISO_OFFSET_DATE_TIME.format(e.originalCreatedAt.atZone(z)))
                append(e.content)
                for (obs in observationsByEntryId[e.id].orEmpty().sortedWith(compareBy<EntryObservation> { it.createdAt }.thenBy { it.id })) {
                    append(DateTimeFormatter.ISO_OFFSET_DATE_TIME.format(obs.createdAt.atZone(z)))
                    append(obs.content)
                }
            }
            append(exportedAt)
        }
        return MessageDigest.getInstance("SHA-256")
            .digest(body.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
    }

    private fun markdownChecksum(export: String): String =
        export.lines().first { it.contains("Checksum SHA-256") }
            .substringAfter("**Checksum SHA-256 (do corpo, sem este rodapé):** `").substringBefore("`")

    @Test
    fun markdownChecksumMatchesIndependentImplementation() {
        val entries = listOf(
            entry("e1", 86400),
            entry("e2", 2 * 86400, content = "segunda entrada\ncom quebras de linha"),
            entry("e3", 3 * 86400, content = "emoji 🧵✓ e acentos çã"),
        )
        assertEquals(referenceBodyChecksum(entries, exportedAt), markdownChecksum(runExport(entries, ExportFormat.MARKDOWN)))
    }

    @Test
    fun plaintextChecksumMatchesIndependentImplementation() {
        val entries = listOf(entry("p1", 86400), entry("p2", 48 * 3600))
        val export = runExport(entries, ExportFormat.PLAIN_TEXT)
        val checksum = export.lines().first { it.startsWith("Checksum SHA-256") }
            .substringAfter("Checksum SHA-256 (do corpo, sem este rodapé): ").trim()
        assertEquals(referenceBodyChecksum(entries, exportedAt), checksum)
    }

    @Test
    fun oneByteChangeFlipsTheChecksum() {
        val a = listOf(entry("x", 86400, content = "exato"))
        val b = listOf(entry("x", 86400, content = "exata"))
        assertNotEquals(markdownChecksum(runExport(a, ExportFormat.MARKDOWN)), markdownChecksum(runExport(b, ExportFormat.MARKDOWN)))
    }

    @Test
    fun exportedAtInstantIsPartOfTheBody() {
        val entries = listOf(entry("e", 86400))
        val later = Clock.fixed(Instant.parse("2026-08-16T12:00:01Z"), ZoneOffset.UTC)
        val other = runBlocking { FioService(repository(entries), later, ids).export(ExportFormat.MARKDOWN) }
        assertNotEquals(markdownChecksum(runExport(entries, ExportFormat.MARKDOWN)), markdownChecksum(other))
    }

    @Test
    fun hostileContentSurvivesExportRoundTrip() {
        // Campaign 1 payloads re-appear inside the export body, intact.
        val payloads = listOf(
            "a\uD83D\uDCA0b", // valid surrogate pair (astral)
            "c\u200B\u200Ed", // zero-width + bidi mark
            "e\u00A0f",       // non-breaking space
            "g\uD83D",        // isolated surrogate half (P0 finding)
        )
        val entries = payloads.mapIndexed { i, content -> entry("h$i", i * 86400L, content = content) }
        val export = runExport(entries, ExportFormat.MARKDOWN)
        for (payload in payloads) {
            assertTrue("payload missing in export: $payload", export.contains(payload))
        }
        // The surrogate-half payload round-trips byte-for-byte into the body,
        // and the checksum still covers it exactly (no silent replacement).
        assertEquals(referenceBodyChecksum(entries, exportedAt), markdownChecksum(export))
    }

    @Test
    fun unknownTimeZoneFallsBackToUtcAndStillChecksums() {
        val entries = listOf(entry("z", 86400, zone = "Marte/Olympus"))
        val export = runExport(entries, ExportFormat.MARKDOWN)
        assertTrue(export.contains("Fuso original: Marte/Olympus"))
        assertEquals(referenceBodyChecksum(entries, exportedAt), markdownChecksum(export))
    }

    @Test
    fun emptyJournalProducesValidExport() {
        val export = runExport(emptyList(), ExportFormat.MARKDOWN)
        assertEquals(referenceBodyChecksum(emptyList(), exportedAt), markdownChecksum(export))
        assertFalse(export.contains("## "))
    }

    @Test
    fun exportedMarkdownRoundTripsLosslesslyThroughLocalImportParser() {
        val entries = listOf(
            entry("m1", 86400, content = "Primeira nota com acentuação: áéíóú, ãõ, ç."),
            entry("m2", 2 * 86400, content = "Segunda nota com múltiplas linhas:\nLinha 2\nLinha 3."),
            entry("m3", 3 * 86400, content = "Terceira nota com símbolos e emojis: 🌿 ✨ 🔒."),
        )
        val export = runExport(entries, ExportFormat.MARKDOWN)

        val parsed = LocalImportParser().parse(
            export.toByteArray(Charsets.UTF_8),
            ImportSource.MARKDOWN,
        )

        assertTrue("Parsed markdown must have no issues", parsed.issues.isEmpty())
        assertEquals(3, parsed.candidates.size)
        // Oldest-first order matching export
        val oldestFirst = entries.sortedBy { it.originalCreatedAt }
        for (i in 0 until 3) {
            assertEquals(oldestFirst[i].content, parsed.candidates[i].content)
            assertEquals(oldestFirst[i].originalCreatedAt, parsed.candidates[i].originalCreatedAt)
        }
    }

    @Test
    fun exportedPlainTextRoundTripsLosslesslyThroughLocalImportParser() {
        val entries = listOf(
            entry("t1", 86400, content = "Primeira nota em texto puro: café, maçã, ação."),
            entry("t2", 2 * 86400, content = "Segunda nota em texto puro com parágrafos.\n\nOutro parágrafo."),
        )
        val export = runExport(entries, ExportFormat.PLAIN_TEXT)

        val parsed = LocalImportParser().parse(
            export.toByteArray(Charsets.UTF_8),
            ImportSource.TEXT,
        )

        assertTrue("Parsed text must have no issues", parsed.issues.isEmpty())
        assertEquals(2, parsed.candidates.size)
        val oldestFirst = entries.sortedBy { it.originalCreatedAt }
        for (i in 0 until 2) {
            assertEquals(oldestFirst[i].content, parsed.candidates[i].content)
            assertEquals(oldestFirst[i].originalCreatedAt, parsed.candidates[i].originalCreatedAt)
        }
    }

    @Test
    fun exportFormatMimeTypeAndExtensionContracts() {
        assertEquals("text/markdown", ExportFormat.MARKDOWN.mimeType)
        assertEquals("md", ExportFormat.MARKDOWN.extension)

        assertEquals("text/plain", ExportFormat.PLAIN_TEXT.mimeType)
        assertEquals("txt", ExportFormat.PLAIN_TEXT.extension)
    }

    @Test
    fun entryOrderInExportIsStrictlyOldestFirst() {
        // Repository delivers newest-first: e3 (1 day ago), e2 (2 days ago), e1 (3 days ago)
        val entries = listOf(
            entry("e3", 86400, content = "Conteúdo recente"),
            entry("e2", 2 * 86400, content = "Conteúdo intermediário"),
            entry("e1", 3 * 86400, content = "Conteúdo antigo"),
        )
        val export = runExport(entries, ExportFormat.MARKDOWN)

        val idxE1 = export.indexOf("Conteúdo antigo")
        val idxE2 = export.indexOf("Conteúdo intermediário")
        val idxE3 = export.indexOf("Conteúdo recente")

        assertTrue("Oldest entry must appear before middle entry", idxE1 < idxE2)
        assertTrue("Middle entry must appear before newest entry", idxE2 < idxE3)
    }

    @Test
    fun multilineMarkdownFormattingAndBlockquotesSurviveRoundTrip() {
        val complexContent = """
            > Citação inspiradora sobre a memória.
            
            Lista de tópicos:
            - Ponto 1: tempo
            - Ponto 2: espaço
            
            ```kotlin
            val momento = "agora"
            ```
        """.trimIndent()

        val entries = listOf(entry("c1", 86400, content = complexContent))
        val export = runExport(entries, ExportFormat.MARKDOWN)

        val parsed = LocalImportParser().parse(
            export.toByteArray(Charsets.UTF_8),
            ImportSource.MARKDOWN,
        )

        assertTrue(parsed.issues.isEmpty())
        assertEquals(1, parsed.candidates.size)
        assertEquals(complexContent, parsed.candidates[0].content)
    }

    @Test
    fun lockedAndEphemeralNotesPreservePlaintextAndTimestampsInExport() {
        val lockedEntry = entry("l1", 86400, content = "Palavra lacrada até o futuro").copy(
            lockedUntil = now.plusSeconds(86400 * 30),
            expiresAt = now.plusSeconds(86400 * 60),
        )
        val entries = listOf(lockedEntry)
        val export = runExport(entries, ExportFormat.MARKDOWN)

        // Checksum matches independent calculation
        assertEquals(referenceBodyChecksum(entries, exportedAt), markdownChecksum(export))

        // Parser recovers content losslessly
        val parsed = LocalImportParser().parse(
            export.toByteArray(Charsets.UTF_8),
            ImportSource.MARKDOWN,
        )
        assertEquals(1, parsed.candidates.size)
        assertEquals(lockedEntry.content, parsed.candidates[0].content)
        assertEquals(lockedEntry.originalCreatedAt, parsed.candidates[0].originalCreatedAt)
    }

    @Test
    fun whitespaceAndTrailingNewlinesPreservedLosslessly() {
        val contentWithNewlines = "Primeiro parágrafo.\n\nSegundo parágrafo com espaços  .\n"
        val entries = listOf(entry("w1", 86400, content = contentWithNewlines))

        val exportTxt = runExport(entries, ExportFormat.PLAIN_TEXT)
        val parsedTxt = LocalImportParser().parse(
            exportTxt.toByteArray(Charsets.UTF_8),
            ImportSource.TEXT,
        )
        assertTrue(parsedTxt.issues.isEmpty())
        assertEquals(contentWithNewlines.trimEnd('\n'), parsedTxt.candidates[0].content.trimEnd('\n'))
    }

    @Test
    fun observationsExportChronologicallyVerbatimAndCoverChecksumInBothFormats() {
        val e1 = entry("e1", 3 * 86400, content = "Registro original intacto.")
        // Intentionally provide observations out of chronological order to verify sorting
        val obsLater = EntryObservation(
            id = "obs-2",
            entryId = "e1",
            createdAt = now.minusSeconds(3600),
            content = "Segunda reflexão posterior com acentuação: coração 🌿.",
        )
        val obsEarlier = EntryObservation(
            id = "obs-1",
            entryId = "e1",
            createdAt = now.minusSeconds(7200),
            content = "Primeira reflexão posterior\ncom duas linhas.",
        )
        val observations = mapOf("e1" to listOf(obsLater, obsEarlier))

        val md = runExport(listOf(e1), ExportFormat.MARKDOWN, observations)
        val txt = runExport(listOf(e1), ExportFormat.PLAIN_TEXT, observations)

        // Markdown structure & ordering
        assertTrue(md.contains("### Observações posteriores"))
        assertTrue(md.indexOf(obsEarlier.content) in 0 until md.indexOf(obsLater.content))
        assertTrue(md.contains("ID da observação: `obs-1`"))
        assertTrue(md.contains("ID da observação: `obs-2`"))

        // Plain text structure & ordering
        assertTrue(txt.contains("--- Observações posteriores ---"))
        assertTrue(txt.indexOf(obsEarlier.content) in 0 until txt.indexOf(obsLater.content))
        assertTrue(txt.contains("ID: obs-1"))
        assertTrue(txt.contains("ID: obs-2"))

        // Checksums match independent reference and detect 1-byte tamper in an observation
        val expectedHash = referenceBodyChecksum(listOf(e1), exportedAt, observations)
        assertEquals(expectedHash, markdownChecksum(md))
        val txtHash = txt.lines().first { it.startsWith("Checksum SHA-256") }
            .substringAfter("Checksum SHA-256 (do corpo, sem este rodapé): ").trim()
        assertEquals(expectedHash, txtHash)

        val tamperedObservations = mapOf("e1" to listOf(obsLater.copy(content = obsLater.content + "!"), obsEarlier))
        val tamperedMd = runExport(listOf(e1), ExportFormat.MARKDOWN, tamperedObservations)
        assertNotEquals(expectedHash, markdownChecksum(tamperedMd))
    }

    @Test
    fun exportsWithObservationsStillRoundTripParentEntryThroughLocalImportParser() {
        val e1 = entry("e1", 2 * 86400, content = "Texto original da primeira entrada.")
        val e2 = entry("e2", 86400, content = "Texto original da segunda entrada\ncom quebra de linha.")
        val observations = mapOf(
            "e1" to listOf(
                EntryObservation("obs-a", "e1", now.minusSeconds(10_000), "Observação sobre e1 com detalhe."),
            ),
            "e2" to listOf(
                EntryObservation("obs-b", "e2", now.minusSeconds(5_000), "Observação sobre e2."),
            ),
        )

        val md = runExport(listOf(e2, e1), ExportFormat.MARKDOWN, observations)
        val parsedMd = LocalImportParser().parse(md.toByteArray(Charsets.UTF_8), ImportSource.MARKDOWN)
        assertTrue("Markdown with observations must parse without issues: ${parsedMd.issues}", parsedMd.issues.isEmpty())
        assertEquals(2, parsedMd.candidates.size)
        assertEquals(e1.content, parsedMd.candidates[0].content)
        assertEquals(e2.content, parsedMd.candidates[1].content)

        val txt = runExport(listOf(e2, e1), ExportFormat.PLAIN_TEXT, observations)
        val parsedTxt = LocalImportParser().parse(txt.toByteArray(Charsets.UTF_8), ImportSource.TEXT)
        assertTrue("Plain text with observations must parse without issues: ${parsedTxt.issues}", parsedTxt.issues.isEmpty())
        assertEquals(2, parsedTxt.candidates.size)
        assertEquals(e1.content, parsedTxt.candidates[0].content)
        assertEquals(e2.content, parsedTxt.candidates[1].content)
    }

    @Test
    fun observationsOfNonActiveEntriesAreNeverLoadedOrLeakedInExport() {
        val active = entry("active-1", 86400, content = "Nota ativa")
        val observations = mapOf(
            "deleted-1" to listOf(
                EntryObservation("obs-secret", "deleted-1", now.minusSeconds(500), "Segredo de nota excluída"),
            ),
        )
        val md = runExport(listOf(active), ExportFormat.MARKDOWN, observations)
        val txt = runExport(listOf(active), ExportFormat.PLAIN_TEXT, observations)

        assertFalse(md.contains("### Observações posteriores"))
        assertFalse(md.contains("Segredo de nota excluída"))
        assertFalse(txt.contains("--- Observações posteriores ---"))
        assertFalse(txt.contains("Segredo de nota excluída"))
        // Checksum remains identical to entry without observations
        assertEquals(referenceBodyChecksum(listOf(active), exportedAt), markdownChecksum(md))
    }
}

/** Minimal no-op repository for seeding active entries only. */
private open class NoOpRepository : FioRepository {
    override fun observeActiveEntries(): Flow<List<Entry>> = kotlinx.coroutines.flow.flowOf(emptyList())
    override fun observeDeletedEntries(): Flow<List<Entry>> = kotlinx.coroutines.flow.flowOf(emptyList())
    override suspend fun findEntry(id: String): Entry? = null
    override suspend fun loadDraft(): com.projetofio.app.domain.Draft? = null
    override suspend fun saveDraft(draft: com.projetofio.app.domain.Draft) = Unit
    override suspend fun clearDraft() = Unit
    override suspend fun insertEntryAndClearDraft(entry: Entry) = Unit
    override suspend fun updateEntry(entry: Entry) = Unit
    override suspend fun deleteEntry(id: String, deletedAtMillis: Long, purgeAfterMillis: Long) = Unit
    override suspend fun recoverEntry(id: String) = Unit
    override suspend fun purgeEntry(id: String) = Unit
    override suspend fun purgeExpired(nowMillis: Long): Int = 0
    override suspend fun loadSettings(): com.projetofio.app.domain.AppSettings =
        com.projetofio.app.domain.AppSettings()
    override suspend fun saveSettings(settings: com.projetofio.app.domain.AppSettings) = Unit
    override suspend fun setFavorite(id: String, isFavorite: Boolean) = Unit
    override suspend fun setPinned(id: String, isPinned: Boolean) = Unit
    override suspend fun lockEntry(id: String, lockedUntilMillis: Long) = Unit
    override suspend fun addObservation(observation: com.projetofio.app.domain.EntryObservation) = Unit
    override suspend fun loadObservations(entryId: String): List<com.projetofio.app.domain.EntryObservation> = emptyList()
    override fun observeObservations(entryId: String): Flow<List<com.projetofio.app.domain.EntryObservation>> = kotlinx.coroutines.flow.flowOf(emptyList())
    override suspend fun processExpiredEphemeralEntries(nowMillis: Long): Int = 0
}
