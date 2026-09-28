package com.projetofio.app.ui

import com.projetofio.app.application.ExportFormat
import com.projetofio.app.domain.ImportIssueCode
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ImportExportSettingsSemanticsTest {

    @Test
    fun exportButtonDescriptionReturnsExpectedCopyForPlainTextAndMarkdown() {
        val txtDesc = exportButtonDescription(ExportFormat.PLAIN_TEXT)
        val mdDesc = exportButtonDescription(ExportFormat.MARKDOWN)

        assertTrue(txtDesc.contains("Texto simples .txt"))
        assertTrue(txtDesc.contains("Mais simples, abre em qualquer lugar."))

        assertTrue(mdDesc.contains("Markdown .md"))
        assertTrue(mdDesc.contains("Preserva estrutura para aplicativos compatíveis."))
    }

    @Test
    fun importPreviewItemDescriptionHandlesUniqueAndDuplicateCandidates() {
        val uniqueDesc = importPreviewItemDescription("28/09/2026 12:00", "Pensamento da tarde...", isDuplicate = false)
        val duplicateDesc = importPreviewItemDescription("28/09/2026 12:00", "Pensamento da tarde...", isDuplicate = true)

        assertEquals("Nota de 28/09/2026 12:00: Pensamento da tarde...", uniqueDesc)
        assertEquals("Nota de 28/09/2026 12:00: Pensamento da tarde.... Nota repetida, não será importada.", duplicateDesc)
    }

    @Test
    fun importBatchCardDescriptionHandlesKnownAndNullFileNames() {
        val withName = importBatchCardDescription(importedCount = 5, fileName = "diario.txt")
        val withoutName = importBatchCardDescription(importedCount = 2, fileName = null)

        assertEquals("Lote com 5 notas importadas de diario.txt", withName)
        assertEquals("Lote com 2 notas importadas de arquivo sem nome registrado", withoutName)
    }

    @Test
    fun displayImportDateFallsBackSafelyOnInvalidZone() {
        val instant = Instant.parse("2026-09-28T15:30:00Z")
        val validDate = displayImportDate(instant, "America/Sao_Paulo")
        val invalidZoneDate = displayImportDate(instant, "Invalid/TimeZone_DoesNotExist")

        assertTrue(validDate.isNotEmpty())
        assertTrue(invalidZoneDate.isNotEmpty())
    }

    @Test
    fun importIssueLabelTranslatesAllIssueCodesFactually() {
        for (code in ImportIssueCode.values()) {
            val label = importIssueLabel(code)
            assertTrue("Issue code $code must have non-blank explanation", label.isNotBlank())
            assertFalse(label.contains("Exception") || label.contains("null"))
        }
    }
}
