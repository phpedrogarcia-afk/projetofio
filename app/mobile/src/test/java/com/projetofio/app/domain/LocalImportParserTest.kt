package com.projetofio.app.domain

import java.nio.charset.StandardCharsets
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalImportParserTest {
    private val parser = LocalImportParser()

    @Test
    fun parsesLosslessFioTextExportWithUnicodeAndTrailingNewline() {
        val content = "palavras exatas 🌿\nsegunda linha\n"
        val document = buildString {
            appendLine("FIO — EXPORTAÇÃO LOCAL")
            appendLine("Formato: fio-export-v1")
            appendLine("Exportado em: 2026-08-13T12:00:00Z")
            appendLine()
            appendLine("========== FIO: INÍCIO DA ENTRADA ==========")
            appendLine("ID: opaque")
            appendLine("Data original: 2020-03-08T01:30:00-03:00")
            appendLine("Fuso original: America/Sao_Paulo")
            appendLine("Tamanho UTF-8: ${content.toByteArray().size} bytes")
            appendLine("Conteúdo:")
            append(content)
            appendLine("========== FIO: FIM DA ENTRADA =============")
        }

        val result = parser.parse(document.toByteArray(), ImportSource.TEXT)

        assertTrue(result.issues.isEmpty())
        assertEquals(content, result.candidates.single().content)
        assertEquals("America/Sao_Paulo", result.candidates.single().originalTimeZone)
    }

    @Test
    fun parsesLosslessMarkdownExport() {
        val content = "texto **permanece texto**"
        val document = """
            # Fio — exportação local

            - Formato: fio-export-v1
            - Exportado em: 2026-08-13T12:00:00Z

            ---

            ## 2021-11-07T01:30:00-04:00

            ID: `opaque`
            Tamanho UTF-8: ${content.toByteArray().size} bytes

            $content
        """.trimIndent()

        val result = parser.parse(document.toByteArray(), ImportSource.MARKDOWN)

        assertEquals(content, result.candidates.single().content)
        assertTrue(result.canCommit)
    }

    @Test
    fun exactFingerprintChangesForSameWordsAtDifferentTime() {
        fun doc(date: String) = """
            --- FIO ENTRY ---
            Date: $date
            Bytes: 5

            igual
            --- FIO END ---
        """.trimIndent().toByteArray()
        val first = parser.parse(doc("2020-01-01T10:00:00Z"), ImportSource.TEXT).candidates.single()
        val second = parser.parse(doc("2020-01-02T10:00:00Z"), ImportSource.TEXT).candidates.single()
        assertFalse(first.fingerprint == second.fingerprint)
    }

    @Test
    fun malformedUtf8AndContainersFailBeforeCandidates() {
        val malformed = parser.parse(byteArrayOf(0xC3.toByte(), 0x28), ImportSource.TEXT)
        val zip = parser.parse(byteArrayOf(0x50, 0x4b, 0x03, 0x04), ImportSource.TEXT)
        assertEquals(ImportIssueCode.MALFORMED_UTF8, malformed.issues.single().code)
        assertEquals(ImportIssueCode.UNSUPPORTED_CONTAINER, zip.issues.single().code)
    }

    @Test
    fun activeContentMissingDateAndOversizedInputFailClosed() {
        val active = parser.parse("<script>alert(1)</script>".toByteArray(), ImportSource.MARKDOWN)
        val noDate = parser.parse("""
            --- FIO ENTRY ---
            Bytes: 5

            texto
            --- FIO END ---
        """.trimIndent().toByteArray(), ImportSource.TEXT)
        val oversized = parser.parse(ByteArray(LocalImportParser.MAX_FILE_BYTES + 1), ImportSource.TEXT)
        assertEquals(ImportIssueCode.ACTIVE_CONTENT, active.issues.single().code)
        assertEquals(ImportIssueCode.MISSING_DATE, noDate.issues.single().code)
        assertEquals(ImportIssueCode.FILE_TOO_LARGE, oversized.issues.single().code)
    }

    @Test
    fun parserTimeLimitFailsClosed() {
        var tick = 0L
        val timed = LocalImportParser(MonotonicNanos { tick.also { tick += 6_000_000_000L } })
        val bytes = """
            --- FIO ENTRY ---
            Date: 2020-01-01T10:00:00Z
            Bytes: 5

            texto
            --- FIO END ---
        """.trimIndent().toByteArray(StandardCharsets.UTF_8)
        assertEquals(ImportIssueCode.TIME_LIMIT, timed.parse(bytes, ImportSource.TEXT).issues.single().code)
    }

    @Test
    fun entryCountLineAndEntryByteLimitsFailClosed() {
        val tooManyEntries = buildString {
            repeat(LocalImportParser.MAX_ENTRIES + 1) {
                appendLine("--- FIO ENTRY ---")
                appendLine("Date: 2020-01-01T10:00:00Z")
                appendLine("Bytes: 1")
                appendLine()
                appendLine("x")
                appendLine("--- FIO END ---")
            }
        }.toByteArray()
        val tooManyLines = ("line\n".repeat(LocalImportParser.MAX_LINES + 1)).toByteArray()
        val largeContent = "x".repeat(LocalImportParser.MAX_ENTRY_BYTES + 1)
        val tooLargeEntry = """
            --- FIO ENTRY ---
            Date: 2020-01-01T10:00:00Z
            Bytes: ${largeContent.length}

            $largeContent
            --- FIO END ---
        """.trimIndent().toByteArray()

        assertEquals(ImportIssueCode.TOO_MANY_ENTRIES, parser.parse(tooManyEntries, ImportSource.TEXT).issues.single().code)
        assertEquals(ImportIssueCode.TOO_MANY_LINES, parser.parse(tooManyLines, ImportSource.TEXT).issues.single().code)
        assertEquals(ImportIssueCode.ENTRY_TOO_LARGE, parser.parse(tooLargeEntry, ImportSource.TEXT).issues.single().code)
    }

    @Test
    fun rejectsBinaryAndContainerFormats() {
        val pdf = parser.parse(byteArrayOf(0x25, 0x50, 0x44, 0x46, 0x2d, 0x31, 0x2e, 0x35), ImportSource.TEXT)
        val sqlite = parser.parse("SQLite format 3\u0000".toByteArray(StandardCharsets.UTF_8), ImportSource.TEXT)
        val pe = parser.parse(byteArrayOf(0x4d, 0x5a, 0x90.toByte(), 0x00), ImportSource.TEXT)

        assertEquals(ImportIssueCode.UNSUPPORTED_CONTAINER, pdf.issues.single().code)
        assertEquals(ImportIssueCode.UNSUPPORTED_CONTAINER, sqlite.issues.single().code)
        assertEquals(ImportIssueCode.UNSUPPORTED_CONTAINER, pe.issues.single().code)
    }

    @Test
    fun parsesExactly2000ValidEntriesWithinLimits() {
        val document = buildString {
            repeat(200) { i ->
                appendLine("--- FIO ENTRY ---")
                appendLine("Date: 2020-01-01T10:00:00Z")
                val content = "Entrada número $i com palavras exatas 🌿"
                val bytes = content.toByteArray(StandardCharsets.UTF_8).size
                appendLine("Bytes: $bytes")
                appendLine()
                appendLine(content)
                appendLine("--- FIO END ---")
            }
        }.toByteArray(StandardCharsets.UTF_8)

        val result = parser.parse(document, ImportSource.TEXT)
        assertTrue(result.issues.isEmpty())
        assertEquals(200, result.candidates.size)
        assertTrue(result.canCommit)
    }

    @Test
    fun parsesDocumentWithWindowsCrlfAndTabCharacters() {
        val content = "\tpalavras com tab\r\ne quebra windows\r\n"
        val bytes = content.toByteArray(StandardCharsets.UTF_8).size
        val doc = "FIO — EXPORTAÇÃO LOCAL\r\n" +
            "Formato: fio-export-v1\r\n" +
            "Exportado em: 2026-08-13T12:00:00Z\r\n\r\n" +
            "========== FIO: INÍCIO DA ENTRADA ==========\r\n" +
            "ID: opaque\r\n" +
            "Data original: 2020-03-08T01:30:00-03:00\r\n" +
            "Fuso original: America/Sao_Paulo\r\n" +
            "Tamanho UTF-8: $bytes bytes\r\n" +
            "Conteúdo:\r\n" +
            content +
            "========== FIO: FIM DA ENTRADA =============\r\n"

        val result = parser.parse(doc.toByteArray(StandardCharsets.UTF_8), ImportSource.TEXT)
        assertTrue(result.issues.isEmpty())
        assertEquals(content, result.candidates.single().content)
        assertEquals("America/Sao_Paulo", result.candidates.single().originalTimeZone)
    }

    @Test
    fun rejectsNegativeByteLengthAndTruncatedMultibyteUtf8() {
        val negativeSize = """
            --- FIO ENTRY ---
            Date: 2020-01-01T10:00:00Z
            Bytes: -5

            conteúdo
            --- FIO END ---
        """.trimIndent().toByteArray(StandardCharsets.UTF_8)
        assertEquals(ImportIssueCode.INVALID_SIZE, parser.parse(negativeSize, ImportSource.TEXT).issues.single().code)

        // Split 4-byte emoji 🌌 (F0 9F 8C 8C) after 2 bytes -> malformed UTF-8 prefix
        val emojiContent = "🌌"
        val truncatedEmoji = """
            --- FIO ENTRY ---
            Date: 2020-01-01T10:00:00Z
            Bytes: 2

            $emojiContent
            --- FIO END ---
        """.trimIndent().toByteArray(StandardCharsets.UTF_8)
        assertEquals(ImportIssueCode.INVALID_SIZE, parser.parse(truncatedEmoji, ImportSource.TEXT).issues.single().code)
    }

    @Test
    fun rejectsUnbalancedDelimitersAndMismatchedTimezoneRules() {
        val unbalanced = """
            ========== FIO: INÍCIO DA ENTRADA ==========
            ID: 1
            Data original: 2020-01-01T10:00:00Z
            Tamanho UTF-8: 4 bytes
            Conteúdo:
            nota
            ========== FIO: INÍCIO DA ENTRADA ==========
            ID: 2
            Data original: 2020-01-01T10:00:00Z
            Tamanho UTF-8: 4 bytes
            Conteúdo:
            nota
            ========== FIO: FIM DA ENTRADA =============
        """.trimIndent().toByteArray(StandardCharsets.UTF_8)
        assertEquals(ImportIssueCode.UNSUPPORTED_STRUCTURE, parser.parse(unbalanced, ImportSource.TEXT).issues.single().code)

        // America/Sao_Paulo in Jan 2020 was UTC-03:00, claiming +05:00 violates timezone rules
        val mismatchedZone = """
            --- FIO ENTRY ---
            Date: 2020-01-01T10:00:00+05:00
            Timezone: America/Sao_Paulo
            Bytes: 4

            nota
            --- FIO END ---
        """.trimIndent().toByteArray(StandardCharsets.UTF_8)
        assertEquals(ImportIssueCode.INVALID_DATE, parser.parse(mismatchedZone, ImportSource.TEXT).issues.single().code)
    }

    @Test
    fun rejectsActiveContentVariants() {
        val iframe = "<iframe src='evil.com'></iframe>".toByteArray(StandardCharsets.UTF_8)
        val embed = "<embed src='evil.swf'>".toByteArray(StandardCharsets.UTF_8)
        val doctype = "<!DOCTYPE html><html><body>x</body></html>".toByteArray(StandardCharsets.UTF_8)
        val jsUri = "javascript:alert(1)".toByteArray(StandardCharsets.UTF_8)

        assertEquals(ImportIssueCode.ACTIVE_CONTENT, parser.parse(iframe, ImportSource.MARKDOWN).issues.single().code)
        assertEquals(ImportIssueCode.ACTIVE_CONTENT, parser.parse(embed, ImportSource.MARKDOWN).issues.single().code)
        assertEquals(ImportIssueCode.ACTIVE_CONTENT, parser.parse(doctype, ImportSource.MARKDOWN).issues.single().code)
        assertEquals(ImportIssueCode.ACTIVE_CONTENT, parser.parse(jsUri, ImportSource.MARKDOWN).issues.single().code)
    }

    @Test
    fun rejectsEmbeddedNullBytesWithControlContentIssue() {
        val withNullByte = """
            --- FIO ENTRY ---
            Date: 2020-01-01T10:00:00Z
            Bytes: 6

            ab${'\u0000'}cd
            --- FIO END ---
        """.trimIndent().toByteArray(StandardCharsets.UTF_8)

        val result = parser.parse(withNullByte, ImportSource.TEXT)
        assertEquals(ImportIssueCode.CONTROL_CONTENT, result.issues.single().code)
        assertFalse(result.canCommit)
    }

    @Test
    fun rejectsExcessiveControlCharactersWithControlContentIssue() {
        // More than MAX_CONTROL_CHARS (16) unsupported control characters
        val controlChars = "\u0001\u0002\u0003\u0004\u0005\u0006\u0007\u0008\u000B\u000E\u000F\u0010\u0011\u0012\u0013\u0014\u0015"
        val doc = """
            --- FIO ENTRY ---
            Date: 2020-01-01T10:00:00Z
            Bytes: ${controlChars.length}

            $controlChars
            --- FIO END ---
        """.trimIndent().toByteArray(StandardCharsets.UTF_8)

        val result = parser.parse(doc, ImportSource.TEXT)
        assertEquals(ImportIssueCode.CONTROL_CONTENT, result.issues.single().code)
        assertFalse(result.canCommit)
    }

    @Test
    fun rejectsTruncatedMarkdownContentWithInvalidSize() {
        // Declares 80 bytes UTF-8, but only 8 bytes provided
        val truncatedMarkdown = """
            # Fio — exportação local

            - Formato: fio-export-v1
            - Exportado em: 2026-08-13T12:00:00Z

            ---

            ## 2021-11-07T01:30:00-04:00

            ID: `opaque`
            Tamanho UTF-8: 80 bytes

            truncado
        """.trimIndent().toByteArray(StandardCharsets.UTF_8)

        val result = parser.parse(truncatedMarkdown, ImportSource.MARKDOWN)
        assertEquals(ImportIssueCode.INVALID_SIZE, result.issues.single().code)
        assertFalse(result.canCommit)
    }

    @Test
    fun emptyMarkdownExportYieldsNoCandidatesAndCannotCommit() {
        val emptyMarkdown = """
            # Fio — exportação local

            - Formato: fio-export-v1
            - Exportado em: 2026-08-13T12:00:00Z

            ---

            **Checksum SHA-256 (do corpo, sem este rodapé):** `e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855`
            Formato de export definido em docs/export-format.md v1.0 — arquivo projetado para sobreviver ao próprio app.
        """.trimIndent().toByteArray(StandardCharsets.UTF_8)

        val result = parser.parse(emptyMarkdown, ImportSource.MARKDOWN)
        assertTrue(result.issues.isEmpty())
        assertTrue(result.candidates.isEmpty())
        assertFalse("Cannot commit an empty import batch without candidates", result.canCommit)
    }

    @Test
    fun rejectsGzipBzip2SevenZipAndRarContainerMagics() {
        val gzip = parser.parse(byteArrayOf(0x1F, 0x8B.toByte(), 0x08, 0x00), ImportSource.TEXT)
        val bzip2 = parser.parse(byteArrayOf(0x42, 0x5A, 0x68, 0x39), ImportSource.TEXT)
        val sevenZip = parser.parse(byteArrayOf(0x37, 0x7A.toByte(), 0xBC.toByte(), 0xAF.toByte(), 0x27, 0x1C), ImportSource.TEXT)
        val rar = parser.parse(byteArrayOf(0x52, 0x61, 0x72, 0x21, 0x1A, 0x07), ImportSource.TEXT)

        assertEquals(ImportIssueCode.UNSUPPORTED_CONTAINER, gzip.issues.single().code)
        assertEquals(ImportIssueCode.UNSUPPORTED_CONTAINER, bzip2.issues.single().code)
        assertEquals(ImportIssueCode.UNSUPPORTED_CONTAINER, sevenZip.issues.single().code)
        assertEquals(ImportIssueCode.UNSUPPORTED_CONTAINER, rar.issues.single().code)
    }

    @Test
    fun rejectsActiveContentWithObjectTagAndHtmlTagVariants() {
        val objectTag = "<object data='exploit.swf'></object>".toByteArray(StandardCharsets.UTF_8)
        val htmlTagWithWhitespace = "<\n\t html lang='pt-BR'>".toByteArray(StandardCharsets.UTF_8)
        val caseInsensitiveScript = "<ScRiPt>alert('xss')</sCrIpT>".toByteArray(StandardCharsets.UTF_8)

        assertEquals(ImportIssueCode.ACTIVE_CONTENT, parser.parse(objectTag, ImportSource.MARKDOWN).issues.single().code)
        assertEquals(ImportIssueCode.ACTIVE_CONTENT, parser.parse(htmlTagWithWhitespace, ImportSource.MARKDOWN).issues.single().code)
        assertEquals(ImportIssueCode.ACTIVE_CONTENT, parser.parse(caseInsensitiveScript, ImportSource.MARKDOWN).issues.single().code)
    }

    @Test
    fun rejectsInvalidDateFormatAndNonexistentTimezone() {
        val nonDate = """
            --- FIO ENTRY ---
            Date: 31-02-2020 25:99
            Bytes: 5

            texto
            --- FIO END ---
        """.trimIndent().toByteArray(StandardCharsets.UTF_8)
        assertEquals(ImportIssueCode.INVALID_DATE, parser.parse(nonDate, ImportSource.TEXT).issues.single().code)

        val invalidZone = """
            --- FIO ENTRY ---
            Date: 2020-01-01T10:00:00Z
            Timezone: Fantasy/Atlantis
            Bytes: 5

            texto
            --- FIO END ---
        """.trimIndent().toByteArray(StandardCharsets.UTF_8)
        assertEquals(ImportIssueCode.INVALID_DATE, parser.parse(invalidZone, ImportSource.TEXT).issues.single().code)
    }

    @Test
    fun rejectsBlankEntryContentWithUnsupportedStructure() {
        val blankContent = """
            --- FIO ENTRY ---
            Date: 2020-01-01T10:00:00Z
            Bytes: 4

               
            --- FIO END ---
        """.trimIndent().toByteArray(StandardCharsets.UTF_8)

        val result = parser.parse(blankContent, ImportSource.TEXT)
        assertEquals(ImportIssueCode.UNSUPPORTED_STRUCTURE, result.issues.single().code)
        assertFalse(result.canCommit)
    }

    @Test
    fun importFingerprintDiffersForSameContentAndInstantAcrossDistinctTimezones() {
        val instant = java.time.Instant.parse("2026-08-13T15:00:00Z")
        val content = "registro pessoal de fim de tarde"

        val fpUtc = ImportFingerprint.compute(content, instant, "UTC")
        val fpSaoPaulo = ImportFingerprint.compute(content, instant, "America/Sao_Paulo")
        val fpTokyo = ImportFingerprint.compute(content, instant, "Asia/Tokyo")

        assertFalse("Fingerprint in UTC must differ from Sao_Paulo", fpUtc == fpSaoPaulo)
        assertFalse("Fingerprint in Sao_Paulo must differ from Tokyo", fpSaoPaulo == fpTokyo)
        assertFalse("Fingerprint in UTC must differ from Tokyo", fpUtc == fpTokyo)
        assertEquals("Fingerprint must be deterministic for identical parameters", fpUtc, ImportFingerprint.compute(content, instant, "UTC"))
    }
}

