package com.projetofio.app.ui

import com.projetofio.app.application.ExportFormat
import com.projetofio.app.application.ExportOutcome
import com.projetofio.app.domain.AppLockMode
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

    @Test
    fun deletedRowDescriptionFormatsCorrectlyWithAndWithoutCountdown() {
        val withCountdown = deletedRowDescription("28/09/2026", "Exclusão definitiva em 5 dias", "Um pensamento sobre o tempo...")
        val withoutCountdown = deletedRowDescription("28/09/2026", "", "Um pensamento sobre o tempo...")

        assertEquals("Nota excluída de 28/09/2026. Exclusão definitiva em 5 dias. Conteúdo: Um pensamento sobre o tempo...", withCountdown)
        assertEquals("Nota excluída de 28/09/2026. Conteúdo: Um pensamento sobre o tempo...", withoutCountdown)
    }

    @Test
    fun returnsConsentDescriptionsAreAccurateAndExplicit() {
        val confirm = returnsConsentConfirmDescription()
        val dismiss = returnsConsentDismissDescription()

        assertEquals("Ativar notificações de lembranças que voltam", confirm)
        assertEquals("Agora não, manter lembranças desativadas", dismiss)
    }

    @Test
    fun permanentDeleteDescriptionsStateIrreversibleExclusion() {
        val confirm = permanentDeleteConfirmDescription()
        val dismiss = permanentDeleteDismissDescription()

        assertEquals("Confirmar exclusão permanente da nota", confirm)
        assertEquals("Cancelar exclusão permanente", dismiss)
    }

    @Test
    fun rollbackBatchDescriptionsReflectProgressState() {
        val inProgress = rollbackBatchConfirmDescription(isImporting = true)
        val ready = rollbackBatchConfirmDescription(isImporting = false)
        val dismiss = rollbackBatchDismissDescription()

        assertEquals("Desfazendo importação do lote...", inProgress)
        assertEquals("Desfazer esta importação e mover entradas não editadas para excluídos recentemente", ready)
        assertEquals("Cancelar e manter entradas importadas", dismiss)
    }

    @Test
    fun appLockChoiceContentDescriptionReflectsSelectedState() {
        val selected = appLockChoiceContentDescription("Pedir sempre que abrir", isSelected = true)
        val notSelected = appLockChoiceContentDescription("Pedir sempre que abrir", isSelected = false)

        assertEquals("Pedir sempre que abrir. Selecionado atualmente.", selected)
        assertEquals("Pedir sempre que abrir. Não selecionado.", notSelected)
    }

    @Test
    fun deletedRowDescriptionTruncatesLongSnippetToEightyCharacters() {
        val longContent = "A".repeat(120)
        val desc = deletedRowDescription("28/09/2026", "Exclusão em 2 dias", longContent)

        // Must truncate snippet to exactly 80 chars
        val expectedSnippet = "A".repeat(80)
        assertEquals("Nota excluída de 28/09/2026. Exclusão em 2 dias. Conteúdo: $expectedSnippet", desc)
        assertFalse(desc.contains("A".repeat(81)))

        // Short snippet (<80 chars) must remain intact
        val shortContent = "Lembrança curta"
        val shortDesc = deletedRowDescription("28/09/2026", "", shortContent)
        assertEquals("Nota excluída de 28/09/2026. Conteúdo: Lembrança curta", shortDesc)
    }

    @Test
    fun displayImportDateFormatsAccuratelyAcrossStandardTimeZones() {
        val instant = Instant.parse("2026-09-28T15:30:00Z")

        val spFormatted = displayImportDate(instant, "America/Sao_Paulo")
        val tokyoFormatted = displayImportDate(instant, "Asia/Tokyo")
        val utcFormatted = displayImportDate(instant, "UTC")
        val blankZoneFormatted = displayImportDate(instant, "   ")

        // SP (-3) hour is 12
        assertTrue("SP date must reflect local day and hour", spFormatted.contains("12:30"))
        // Tokyo (+9) next day hour is 00
        assertTrue("Tokyo date must reflect next local day and hour", tokyoFormatted.contains("00:30"))
        // UTC hour is 15
        assertTrue("UTC date must reflect 15:30", utcFormatted.contains("15:30"))
        // Blank zone falls back to UTC safely
        assertEquals(utcFormatted, blankZoneFormatted)
    }

    @Test
    fun importBatchCardDescriptionSingularPluralAndNullFileName() {
        val singleEntry = importBatchCardDescription(importedCount = 1, fileName = "diario.md")
        val zeroEntriesNull = importBatchCardDescription(importedCount = 0, fileName = null)
        val multipleEntries = importBatchCardDescription(importedCount = 42, fileName = "backup_2026.txt")

        assertEquals("Lote com 1 notas importadas de diario.md", singleEntry)
        assertEquals("Lote com 0 notas importadas de arquivo sem nome registrado", zeroEntriesNull)
        assertEquals("Lote com 42 notas importadas de backup_2026.txt", multipleEntries)
    }

    @Test
    fun appLockChoiceContentDescriptionConsistencyAcrossAllModes() {
        val labels = listOf("Não pedir desbloqueio", "Pedir sempre que abrir", "Pedir após 5 minutos")
        for (label in labels) {
            val selected = appLockChoiceContentDescription(label, isSelected = true)
            val unselected = appLockChoiceContentDescription(label, isSelected = false)

            assertEquals("$label. Selecionado atualmente.", selected)
            assertEquals("$label. Não selecionado.", unselected)
        }
    }

    @Test
    fun importIssueLabelCoversExhaustiveIssueCodesWithFactualClarity() {
        assertEquals("O arquivo ultrapassa 5 MiB.", importIssueLabel(ImportIssueCode.FILE_TOO_LARGE))
        assertEquals("O arquivo não é UTF-8 válido.", importIssueLabel(ImportIssueCode.MALFORMED_UTF8))
        assertEquals("Conteúdo HTML ou executável não é aceito.", importIssueLabel(ImportIssueCode.ACTIVE_CONTENT))
        assertEquals("O arquivo contém controles não suportados.", importIssueLabel(ImportIssueCode.CONTROL_CONTENT))
        assertEquals("A leitura ultrapassou o limite de segurança.", importIssueLabel(ImportIssueCode.TIME_LIMIT))
        assertEquals("Arquivos compactados não são aceitos.", importIssueLabel(ImportIssueCode.UNSUPPORTED_CONTAINER))
    }

    @Test
    fun appLockSummaryAndChoiceLabelContract() {
        // Summaries
        assertEquals("O Fio não pede desbloqueio ao abrir.", appLockSummary(AppLockMode.OFF))
        assertEquals("O Fio pede desbloqueio sempre que é aberto.", appLockSummary(AppLockMode.IMMEDIATE))
        assertEquals("O Fio pede após 1 minuto fora do app.", appLockSummary(AppLockMode.ONE_MINUTE))
        assertEquals("O Fio pede após 5 minutos fora do app.", appLockSummary(AppLockMode.FIVE_MINUTES))

        // Choice labels
        assertEquals("Não pedir desbloqueio", appLockChoiceLabel(AppLockMode.OFF))
        assertEquals("Pedir sempre que abrir", appLockChoiceLabel(AppLockMode.IMMEDIATE))
        assertEquals("Pedir após 1 minuto fora", appLockChoiceLabel(AppLockMode.ONE_MINUTE))
        assertEquals("Pedir após 5 minutos fora", appLockChoiceLabel(AppLockMode.FIVE_MINUTES))
    }

    @Test
    fun deletedEntriesSummarySingularPluralZeroContract() {
        assertEquals("Nenhuma nota esperando exclusão definitiva.", deletedEntriesSummary(0))
        assertEquals("1 nota pode ser recuperada por até 30 dias.", deletedEntriesSummary(1))
        assertEquals("2 notas podem ser recuperadas por até 30 dias.", deletedEntriesSummary(2))
        assertEquals("15 notas podem ser recuperadas por até 30 dias.", deletedEntriesSummary(15))
        assertEquals("100 notas podem ser recuperadas por até 30 dias.", deletedEntriesSummary(100))
    }

    @Test
    fun settingsPrivacyFooterNoticeEngineeringFlagsContract() {
        val fullyEnabled = settingsPrivacyFooterNotice(m2Enabled = true, m3Enabled = true)
        assertEquals("Suas notas ficam neste aparelho. Não há conta, sincronização ou análise das suas palavras.", fullyEnabled)
        assertFalse(fullyEnabled.contains("alguns recursos ainda não estão disponíveis"))

        val m2Disabled = settingsPrivacyFooterNotice(m2Enabled = false, m3Enabled = true)
        assertTrue(m2Disabled.contains("Nesta instalação, alguns recursos ainda não estão disponíveis."))

        val m3Disabled = settingsPrivacyFooterNotice(m2Enabled = true, m3Enabled = false)
        assertTrue(m3Disabled.contains("Nesta instalação, alguns recursos ainda não estão disponíveis."))

        val bothDisabled = settingsPrivacyFooterNotice(m2Enabled = false, m3Enabled = false)
        assertTrue(bothDisabled.contains("Nesta instalação, alguns recursos ainda não estão disponíveis."))
    }

    @Test
    fun privacySettingsPageCopyAndNoAuthNoticeContract() {
        assertEquals("Proteção ao abrir", privacySettingsTitle())
        assertEquals(
            "Escolha quando o Fio deve pedir a impressão digital, o rosto ou o código configurado no seu Android.",
            privacySettingsSubtitle(),
        )
        assertEquals(
            "O conteúdo também fica oculto na tela de aplicativos recentes. Isso não substitui o bloqueio do próprio aparelho.",
            privacySettingsExplanation(),
        )
        assertEquals(
            "Para ativar esta proteção, primeiro configure um bloqueio de tela no Android.",
            privacySettingsNoAuthNotice(),
        )
    }

    @Test
    fun exportSettingsPageCopyAndFormatOptionsContract() {
        assertEquals("Exportar uma cópia", exportSettingsPageTitle())
        assertEquals(
            "Crie um único arquivo com todas as suas notas, em ordem de data. Você poderá abrir esse arquivo sem o Fio.",
            exportSettingsPageExplanation(),
        )
        assertEquals(
            "A cópia ficará no local que você escolher e não terá a proteção do Fio. O conteúdo não é enviado para nós.",
            exportSettingsPageSecurityWarning(),
        )
        assertEquals(
            "Se estiver em dúvida, escolha Texto (.txt).",
            exportSettingsPageRecommendation(),
        )

        // Plain Text format
        assertEquals("Texto (.txt)", exportFormatOptionTitle(ExportFormat.PLAIN_TEXT))
        assertEquals("Mais simples. Abre em praticamente qualquer lugar.", exportFormatOptionSubtitle(ExportFormat.PLAIN_TEXT))

        // Markdown format
        assertEquals("Markdown (.md)", exportFormatOptionTitle(ExportFormat.MARKDOWN))
        assertEquals("Preserva melhor a estrutura para aplicativos compatíveis.", exportFormatOptionSubtitle(ExportFormat.MARKDOWN))
    }

    @Test
    fun importAndExportSettingsTestTagsContract() {
        assertEquals("fio-export-txt", exportTxtButtonTestTag())
        assertEquals("fio-export-md", exportMdButtonTestTag())
        assertEquals("fio-import-select-file-button", importSelectFileButtonTestTag())
        assertEquals("fio-import-commit-button", importCommitButtonTestTag())
        assertEquals("fio-import-cancel-button", importCancelButtonTestTag())
        assertEquals("fio-import-batch-batch-alpha", importBatchCardTestTag("batch-alpha"))
        assertEquals("fio-import-rollback-batch-alpha", importRollbackButtonTestTag("batch-alpha"))
    }

    @Test
    fun importSettingsPageCopyAndExplanationsContract() {
        assertEquals("Importar notas", importSettingsPageTitle())
        assertEquals(
            "O arquivo precisa ter datas explícitas. Notas repetidas são identificadas e não são importadas novamente.",
            importSettingsPageExplanation(),
        )
        assertEquals("Escolher arquivo", importSelectFileButtonText(isImporting = false))
        assertEquals("Preparando prévia…", importSelectFileButtonText(isImporting = true))
        assertEquals("Escolher arquivo TXT ou Markdown para importar", importSelectFileButtonDescription(isImporting = false))
        assertEquals("Preparando prévia da importação…", importSelectFileButtonDescription(isImporting = true))
    }

    @Test
    fun importPreviewSummaryAndButtonLabelsContract() {
        assertEquals(
            "Prévia: 10 novas, 2 repetidas, 1 com problema.",
            importPreviewSummaryText(importableCount = 10, duplicateCount = 2, issueCount = 1),
        )
        assertEquals(
            "Prévia: 0 novas, 0 repetidas, 0 com problema.",
            importPreviewSummaryText(importableCount = 0, duplicateCount = 0, issueCount = 0),
        )
        assertEquals("Importar 10", importCommitButtonText(10))
        assertEquals("Importar 1", importCommitButtonText(1))
        assertEquals("Confirmar importação de 10 novas notas", importCommitButtonDescription(10))
        assertEquals("Cancelar prévia da importação", importCancelButtonDescription())
    }

    @Test
    fun importBatchCardAndRollbackButtonSemanticsContract() {
        assertEquals("15 notas importadas", importBatchCountSummary(15))
        assertEquals("0 notas importadas", importBatchCountSummary(0))
        assertEquals("Desfazer esta importação", importRollbackButtonText(isImporting = false))
        assertEquals("Desfazendo…", importRollbackButtonText(isImporting = true))
        assertEquals("Desfazer importação de 15 notas", importRollbackButtonDescription(15))
    }

    @Test
    fun exportCoordinatorOutcomeAndFormatExtensionsContract() {
        val outcomes = ExportOutcome.values().toList()
        assertEquals(listOf(ExportOutcome.SUCCESS, ExportOutcome.CANCELLED, ExportOutcome.FAILED), outcomes)

        assertEquals("txt", ExportFormat.PLAIN_TEXT.extension)
        assertEquals("text/plain", ExportFormat.PLAIN_TEXT.mimeType)
        assertEquals("md", ExportFormat.MARKDOWN.extension)
        assertEquals("text/markdown", ExportFormat.MARKDOWN.mimeType)
    }
}
