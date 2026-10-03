package com.projetofio.app.application

import com.projetofio.app.domain.Entry
import com.projetofio.app.domain.FioRepository
import com.projetofio.app.domain.IdGenerator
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
 * Invariants I-01, I-08, I-14, I-18 & ADR-046:
 * Vault Export and Backup Boundary Contract.
 *
 * Verifies MIME types, file extensions, chronological oldest-first ordering,
 * exclusion of soft-deleted/trash entries, verbatim preservation of hostile Unicode/markdown,
 * and SHA-256 durability checksum tamper sensitivity.
 */
class VaultExportBoundaryContractTest {

    private val exportedAtIso = "2026-10-03T12:00:00Z"
    private val now = Instant.parse(exportedAtIso)
    private val clock = Clock.fixed(now, ZoneOffset.UTC)
    private val ids = IdGenerator { "fixed-id" }

    @Test
    fun exportFormatMimeTypeAndExtensionContract() {
        assertEquals("text/markdown", ExportFormat.MARKDOWN.mimeType)
        assertEquals("md", ExportFormat.MARKDOWN.extension)

        assertEquals("text/plain", ExportFormat.PLAIN_TEXT.mimeType)
        assertEquals("txt", ExportFormat.PLAIN_TEXT.extension)

        val datePrefix = "fio-export-2026-10-03"
        val mdFileName = "$datePrefix.${ExportFormat.MARKDOWN.extension}"
        val txtFileName = "$datePrefix.${ExportFormat.PLAIN_TEXT.extension}"

        assertEquals("fio-export-2026-10-03.md", mdFileName)
        assertEquals("fio-export-2026-10-03.txt", txtFileName)
    }

    @Test
    fun deletedAndTrashEntriesNeverLeakIntoExportContract() = runBlocking {
        val active1 = createEntry(
            id = "active-1",
            content = "Palavras vivas da primeira nota",
            createdAt = now.minusSeconds(7200),
        )
        val active2 = createEntry(
            id = "active-2",
            content = "Segunda nota perene ativa",
            createdAt = now.minusSeconds(3600),
        )
        val trashEntry1 = createEntry(
            id = "trash-1",
            content = "Segredo confessional na lixeira",
            createdAt = now.minusSeconds(86400 * 10),
            deletedAt = now.minusSeconds(86400 * 2),
            purgeAfter = now.plusSeconds(86400 * 28),
        )
        val trashEntry2 = createEntry(
            id = "trash-2",
            content = "Nota efêmera expirada e descartada",
            createdAt = now.minusSeconds(86400 * 5),
            deletedAt = now.minusSeconds(86400 * 1),
            purgeAfter = now.plusSeconds(86400 * 29),
        )

        // Repository provides only active entries to observeActiveEntries
        // and deleted entries to observeDeletedEntries
        val repo = FakeVaultRepository(
            activeEntries = listOf(active2, active1), // newest first as in Room
            deletedEntries = listOf(trashEntry1, trashEntry2),
        )
        val service = FioService(repo, clock, ids)

        val markdownOutput = service.export(ExportFormat.MARKDOWN)
        val textOutput = service.export(ExportFormat.PLAIN_TEXT)

        // Active content must be present
        assertTrue(markdownOutput.contains("Palavras vivas da primeira nota"))
        assertTrue(markdownOutput.contains("Segunda nota perene ativa"))
        assertTrue(textOutput.contains("Palavras vivas da primeira nota"))
        assertTrue(textOutput.contains("Segunda nota perene ativa"))

        // Soft-deleted/trash content MUST NEVER leak into export (I-14, I-18)
        assertFalse("Trash content must not leak into markdown export", markdownOutput.contains("Segredo confessional na lixeira"))
        assertFalse("Trash content must not leak into markdown export", markdownOutput.contains("Nota efêmera expirada e descartada"))
        assertFalse("Trash ID must not appear in markdown export", markdownOutput.contains("trash-1"))
        assertFalse("Trash ID must not appear in markdown export", markdownOutput.contains("trash-2"))

        assertFalse("Trash content must not leak into text export", textOutput.contains("Segredo confessional na lixeira"))
        assertFalse("Trash content must not leak into text export", textOutput.contains("Nota efêmera expirada e descartada"))
        assertFalse("Trash ID must not appear in text export", textOutput.contains("trash-1"))
        assertFalse("Trash ID must not appear in text export", textOutput.contains("trash-2"))
    }

    @Test
    fun chronologicalOldestFirstOrderingContract() = runBlocking {
        val entryOldest = createEntry(
            id = "entry-A-oldest",
            content = "Primeira memória registrada",
            createdAt = now.minusSeconds(86400 * 3),
        )
        val entryMiddle = createEntry(
            id = "entry-B-middle",
            content = "Segunda memória registrada",
            createdAt = now.minusSeconds(86400 * 2),
        )
        val entryNewest = createEntry(
            id = "entry-C-newest",
            content = "Terceira memória registrada",
            createdAt = now.minusSeconds(86400 * 1),
        )

        // Room repository returns entries newest first [C, B, A]
        val repo = FakeVaultRepository(
            activeEntries = listOf(entryNewest, entryMiddle, entryOldest),
        )
        val service = FioService(repo, clock, ids)

        val markdown = service.export(ExportFormat.MARKDOWN)
        val text = service.export(ExportFormat.PLAIN_TEXT)

        // In Markdown, verify oldest appears before middle, and middle before newest
        val posMdA = markdown.indexOf("ID: `entry-A-oldest`")
        val posMdB = markdown.indexOf("ID: `entry-B-middle`")
        val posMdC = markdown.indexOf("ID: `entry-C-newest`")

        assertTrue("Oldest entry must appear in markdown", posMdA >= 0)
        assertTrue("Middle entry must appear in markdown", posMdB >= 0)
        assertTrue("Newest entry must appear in markdown", posMdC >= 0)
        assertTrue("Markdown entries must follow oldest-first order", posMdA < posMdB && posMdB < posMdC)

        // In Text, verify oldest appears before middle, and middle before newest
        val posTxtA = text.indexOf("ID: entry-A-oldest")
        val posTxtB = text.indexOf("ID: entry-B-middle")
        val posTxtC = text.indexOf("ID: entry-C-newest")

        assertTrue("Oldest entry must appear in text", posTxtA >= 0)
        assertTrue("Middle entry must appear in text", posTxtB >= 0)
        assertTrue("Newest entry must appear in text", posTxtC >= 0)
        assertTrue("Text entries must follow oldest-first order", posTxtA < posTxtB && posTxtB < posTxtC)
    }

    @Test
    fun exactWordsAndHostileUnicodePreservationContract() = runBlocking {
        val hostileContent = buildString {
            appendLine("```kotlin")
            appendLine("val code = \"escaped \\n string\"")
            appendLine("```")
            appendLine("HTML: <script>alert('xss')</script> & <b>bold</b>")
            appendLine("Emojis: 🧵 🪡 ☕ 🔒 📜")
            appendLine("Aspas: «francesas» e “inglesas”")
            appendLine("Tabulação e espaços: \t  zero-width: \u200B")
            append("Última linha sem nova linha")
        }

        val entry = createEntry(
            id = "entry-hostile",
            content = hostileContent,
            createdAt = now.minusSeconds(100),
            zone = "America/Sao_Paulo",
        )

        val repo = FakeVaultRepository(activeEntries = listOf(entry))
        val service = FioService(repo, clock, ids)

        val markdown = service.export(ExportFormat.MARKDOWN)
        val text = service.export(ExportFormat.PLAIN_TEXT)

        // Invariant I-01: Exact words preserved verbatim
        assertTrue("Markdown must contain exact hostile content verbatim", markdown.contains(hostileContent))
        assertTrue("Text must contain exact hostile content verbatim", text.contains(hostileContent))

        val utf8ByteCount = hostileContent.toByteArray(Charsets.UTF_8).size
        assertTrue("Markdown must document correct UTF-8 byte size", markdown.contains("Tamanho UTF-8: $utf8ByteCount bytes"))
        assertTrue("Text must document correct UTF-8 byte size", text.contains("Tamanho UTF-8: $utf8ByteCount bytes"))
    }

    @Test
    fun checksumTamperDetectionAndDurabilityContract() = runBlocking {
        val entry1 = createEntry(
            id = "e1",
            content = "Primeira frase",
            createdAt = now.minusSeconds(1000),
            zone = "UTC",
        )
        val entry2 = createEntry(
            id = "e2",
            content = "Segunda frase",
            createdAt = now.minusSeconds(500),
            zone = "America/Sao_Paulo",
        )

        val repo = FakeVaultRepository(activeEntries = listOf(entry2, entry1))
        val service = FioService(repo, clock, ids)

        val markdown = service.export(ExportFormat.MARKDOWN)
        val text = service.export(ExportFormat.PLAIN_TEXT)

        // Compute reference SHA-256 over oldest-first order: [entry1, entry2]
        val expectedChecksum = computeReferenceChecksum(listOf(entry1, entry2), exportedAtIso)

        assertTrue(
            "Markdown export must contain reference SHA-256 checksum",
            markdown.contains("`$expectedChecksum`"),
        )
        assertTrue(
            "Text export must contain reference SHA-256 checksum",
            text.contains(expectedChecksum),
        )

        // Tampering with single character in content alters the checksum
        val tamperedEntry1 = entry1.copy(content = "Primeira frase!")
        val tamperedChecksum1 = computeReferenceChecksum(listOf(tamperedEntry1, entry2), exportedAtIso)
        assertNotEquals(expectedChecksum, tamperedChecksum1)

        // Changing timezone alters the checksum (as displayed instant changes)
        val tamperedEntry2Zone = entry2.copy(originalTimeZone = "Europe/London")
        val tamperedChecksum2 = computeReferenceChecksum(listOf(entry1, tamperedEntry2Zone), exportedAtIso)
        assertNotEquals(expectedChecksum, tamperedChecksum2)

        // Empty repository produces a deterministic SHA-256 over just exportedAt
        val emptyRepo = FakeVaultRepository(activeEntries = emptyList())
        val emptyService = FioService(emptyRepo, clock, ids)
        val emptyMarkdown = emptyService.export(ExportFormat.MARKDOWN)
        val emptyExpectedChecksum = computeReferenceChecksum(emptyList(), exportedAtIso)

        assertTrue(
            "Empty export must contain deterministic SHA-256 of empty body",
            emptyMarkdown.contains("`$emptyExpectedChecksum`"),
        )
    }

    private fun computeReferenceChecksum(entries: List<Entry>, exportedAt: String): String {
        val body = buildString {
            for (entry in entries) {
                val zone = runCatching { ZoneId.of(entry.originalTimeZone ?: "UTC") }.getOrDefault(ZoneId.of("UTC"))
                append(DateTimeFormatter.ISO_OFFSET_DATE_TIME.format(entry.originalCreatedAt.atZone(zone)))
                append(entry.content)
            }
            append(exportedAt)
        }
        return MessageDigest.getInstance("SHA-256")
            .digest(body.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
    }

    private fun createEntry(
        id: String,
        content: String,
        createdAt: Instant,
        deletedAt: Instant? = null,
        purgeAfter: Instant? = null,
        zone: String = "UTC",
    ) = Entry(
        id = id,
        createdAt = createdAt,
        originalCreatedAt = createdAt,
        originalTimeZone = zone,
        updatedAt = createdAt,
        content = content,
        returnMode = ReturnMode.ELIGIBLE,
        deletedAt = deletedAt,
        purgeAfter = purgeAfter,
    )

    private class FakeVaultRepository(
        private val activeEntries: List<Entry> = emptyList(),
        private val deletedEntries: List<Entry> = emptyList(),
    ) : FioRepository {
        override fun observeActiveEntries(): Flow<List<Entry>> = MutableStateFlow(activeEntries)
        override fun observeDeletedEntries(): Flow<List<Entry>> = MutableStateFlow(deletedEntries)
        override suspend fun findEntry(id: String): Entry? = (activeEntries + deletedEntries).find { it.id == id }
        override suspend fun loadDraft(): com.projetofio.app.domain.Draft? = null
        override suspend fun saveDraft(draft: com.projetofio.app.domain.Draft) = Unit
        override suspend fun clearDraft() = Unit
        override suspend fun insertEntryAndClearDraft(entry: Entry) = Unit
        override suspend fun updateEntry(entry: Entry) = Unit
        override suspend fun deleteEntry(id: String, deletedAtMillis: Long, purgeAfterMillis: Long) = Unit
        override suspend fun recoverEntry(id: String) = Unit
        override suspend fun purgeEntry(id: String) = Unit
        override suspend fun purgeExpired(nowMillis: Long): Int = 0
        override suspend fun loadSettings(): com.projetofio.app.domain.AppSettings = com.projetofio.app.domain.AppSettings()
        override suspend fun saveSettings(settings: com.projetofio.app.domain.AppSettings) = Unit
        override suspend fun setFavorite(id: String, isFavorite: Boolean) = Unit
        override suspend fun setPinned(id: String, isPinned: Boolean) = Unit
        override suspend fun lockEntry(id: String, lockedUntilMillis: Long) = Unit
        override suspend fun addObservation(observation: com.projetofio.app.domain.EntryObservation) = Unit
        override suspend fun loadObservations(entryId: String): List<com.projetofio.app.domain.EntryObservation> = emptyList()
        override fun observeObservations(entryId: String): Flow<List<com.projetofio.app.domain.EntryObservation>> = MutableStateFlow(emptyList())
        override suspend fun processExpiredEphemeralEntries(nowMillis: Long): Int = 0
    }
}
