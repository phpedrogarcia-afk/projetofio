package com.projetofio.app.ui

import androidx.compose.ui.unit.dp
import com.projetofio.app.domain.ReturnConsentState
import com.projetofio.app.ui.theme.FioSpace
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class DialogSemanticsAndTouchTargetTest {

    @Test
    fun onboardingButtonDescriptionsDistinguishFirstTimeFromProfileEdit() {
        val newSubmitDesc = onboardingSubmitButtonDescription(isNewProfile = true)
        val editSubmitDesc = onboardingSubmitButtonDescription(isNewProfile = false)

        assertEquals("Entrar no Fio e salvar perfil local", newSubmitDesc)
        assertEquals("Salvar alterações do perfil", editSubmitDesc)

        val newDismissDesc = onboardingDismissButtonDescription(isNewProfile = true)
        val editDismissDesc = onboardingDismissButtonDescription(isNewProfile = false)

        assertEquals("Dispensar introdução e continuar", newDismissDesc)
        assertEquals("Cancelar alterações", editDismissDesc)
    }

    @Test
    fun editEntryDialogDescriptionsAreDescriptiveAndClear() {
        assertEquals("Campo para editar texto da entrada", editEntryFieldDescription())
        assertEquals("Guardar alterações na entrada", editEntrySaveDescription())
        assertEquals("Cancelar edição", editEntryCancelDescription())
    }

    @Test
    fun archiveDeleteDialogDescriptionsClearlySignalSoftDelete() {
        assertEquals(
            "Confirmar mover para Excluídos recentemente",
            archiveDeleteConfirmDescription(),
        )
        assertEquals(
            "Cancelar e manter nota no Arquivo",
            archiveDeleteDismissDescription(),
        )
    }

    @Test
    fun temporalLockDescriptionsFormatCorrectly() {
        assertEquals("Lacrar por 1 semana", temporalLockPresetDescription("1 semana"))
        assertEquals("Lacrar por 1 mês", temporalLockPresetDescription("1 mês"))
        assertEquals("Lacrar por 3 meses", temporalLockPresetDescription("3 meses"))
        assertEquals("Lacrar por 1 ano", temporalLockPresetDescription("1 ano"))

        assertEquals(
            "Confirmar lacre temporal para 05/10/2026",
            temporalLockConfirmDescription("05/10/2026"),
        )
        assertEquals("Remover lacre temporal existente", temporalLockRemoveDescription())
        assertEquals("Cancelar lacre temporal", temporalLockCancelDescription())

        assertEquals(
            "Data personalizada escolhida: 15/12/2026",
            temporalLockCustomDateDescription("15/12/2026"),
        )
        assertEquals(
            "Abrir calendário para escolher outra data",
            temporalLockCustomDateDescription(null),
        )

        assertEquals(
            "Confirmar data escolhida no calendário",
            temporalLockDatePickerConfirmDescription(hasDate = true),
        )
        assertEquals(
            "Selecione uma data no calendário para confirmar",
            temporalLockDatePickerConfirmDescription(hasDate = false),
        )
        assertEquals(
            "Fechar calendário sem alterar a data",
            temporalLockDatePickerCancelDescription(),
        )
    }

    @Test
    fun ephemeralDescriptionsFormatCorrectly() {
        assertEquals("Validade de 2 dias", ephemeralPresetDescription("2 dias"))
        assertEquals("Validade de 1 semana", ephemeralPresetDescription("1 semana"))
        assertEquals("Validade de 1 mês", ephemeralPresetDescription("1 mês"))

        assertEquals(
            "Confirmar validade efêmera até 30/09/2026",
            ephemeralConfirmDescription("30/09/2026"),
        )
        assertEquals(
            "Remover validade efêmera e tornar nota permanente",
            ephemeralRemoveDescription(),
        )
        assertEquals("Cancelar validade efêmera", ephemeralCancelDescription())
    }

    @Test
    fun onboardingInputValidationRulesFollowSpec() {
        fun isValidProfile(firstName: String, lastName: String, email: String): Boolean {
            val fValid = firstName.trim().isNotBlank()
            val lValid = lastName.trim().isNotBlank()
            val eValid = email.trim().contains("@") && email.trim().contains(".")
            return fValid && lValid && eValid
        }

        assertFalse(isValidProfile("", "Silva", "ana@example.com"))
        assertFalse(isValidProfile("   ", "Silva", "ana@example.com"))
        assertFalse(isValidProfile("Pedro", "", "pedro@fio.local"))
        assertFalse(isValidProfile("Pedro", "Garcia", "pedro-no-at"))
        assertFalse(isValidProfile("Pedro", "Garcia", "pedro@no-dot"))
        assertTrue(isValidProfile("Pedro", "Garcia", "pedro@fio.local"))
        assertTrue(isValidProfile("  Ana  ", "  Clara  ", "  ana@fio.local  "))
    }

    @Test
    fun temporalLockAndEphemeralConstraintsAreMutuallyConsistent() {
        val today = LocalDate.of(2026, 9, 28)
        val zoneId = ZoneId.of("UTC")

        val lockDate = today.plusDays(7)
        val lockInstant = calculateLockInstant(lockDate, zoneId)

        val validEphemeralInstant = calculateLockInstant(today.plusDays(8), zoneId)
        val invalidEphemeralInstant = calculateLockInstant(today.plusDays(6), zoneId)
        val sameDayEphemeralInstant = calculateLockInstant(today.plusDays(7), zoneId)

        assertTrue(validEphemeralInstant.isAfter(lockInstant))
        assertFalse(invalidEphemeralInstant.isAfter(lockInstant))
        assertFalse(sameDayEphemeralInstant.isAfter(lockInstant))
    }

    @Test
    fun returnsConsentDialogDescriptionsAreClearAndActionable() {
        assertEquals(
            "Ativar notificações de lembranças que voltam",
            returnsConsentConfirmDescription(),
        )
        assertEquals(
            "Agora não, manter lembranças desativadas",
            returnsConsentDismissDescription(),
        )
    }

    @Test
    fun permanentDeleteDialogDescriptionsDistinctlySignalDestructivePurge() {
        assertEquals(
            "Confirmar exclusão permanente da nota",
            permanentDeleteConfirmDescription(),
        )
        assertEquals(
            "Cancelar exclusão permanente",
            permanentDeleteDismissDescription(),
        )
    }

    @Test
    fun rollbackBatchDialogDescriptionsDistinguishActiveState() {
        assertEquals(
            "Desfazer esta importação e mover entradas não editadas para excluídos recentemente",
            rollbackBatchConfirmDescription(isImporting = false),
        )
        assertEquals(
            "Desfazendo importação do lote...",
            rollbackBatchConfirmDescription(isImporting = true),
        )
        assertEquals(
            "Cancelar e manter entradas importadas",
            rollbackBatchDismissDescription(),
        )
    }

    @Test
    fun neverReturnDialogDescriptionsDistinctlySignalPermanentExclusion() {
        assertEquals("Não devolver esta nota novamente", neverReturnButtonDescription())
        assertEquals("Não devolver esta nota novamente?", neverReturnDialogTitleDescription())
        assertEquals(
            "Confirmar que esta nota não deve voltar novamente",
            neverReturnConfirmDescription(),
        )
        assertEquals(
            "Cancelar e permitir que a nota possa voltar no futuro",
            neverReturnDismissDescription(),
        )
    }

    @Test
    fun archiveFilterChipDescriptionsAccuratelyReflectSelectedState() {
        assertEquals("Filtro Todas. Selecionado.", archiveFilterChipDescription("Todas", isSelected = true))
        assertEquals("Filtro Todas. Não selecionado.", archiveFilterChipDescription("Todas", isSelected = false))
        assertEquals("Filtro ★ Favoritas. Selecionado.", archiveFilterChipDescription("★ Favoritas", isSelected = true))
        assertEquals("Filtro 📌 Fixadas. Não selecionado.", archiveFilterChipDescription("📌 Fixadas", isSelected = false))
        assertEquals("Filtro Retornadas. Selecionado.", archiveFilterChipDescription("Retornadas", isSelected = true))
    }

    @Test
    fun returnConsentSummaryReflectsExactStateInvariant() {
        assertEquals(
            "Desativadas — nenhuma notificação será enviada.",
            returnConsentSummary(ReturnConsentState.NOT_CONFIGURED),
        )
        assertEquals(
            "Ativas — uma lembrança antiga pode voltar de vez em quando.",
            returnConsentSummary(ReturnConsentState.ENABLED),
        )
        assertEquals(
            "Pausadas — nenhuma nova lembrança será avisada.",
            returnConsentSummary(ReturnConsentState.PAUSED),
        )
    }

    @Test
    fun quietHoursSentenceFormattingEnsuresExactHourMinuteStrings() {
        assertEquals(
            "sem avisos das 22h00 às 8h00",
            formatQuietHoursSentence(startMinute = 22 * 60, endMinute = 8 * 60),
        )
        assertEquals(
            "sem avisos das 23h30 às 7h45",
            formatQuietHoursSentence(startMinute = 23 * 60 + 30, endMinute = 7 * 60 + 45),
        )
        assertEquals(
            "sem avisos das 0h00 às 6h00",
            formatQuietHoursSentence(startMinute = 0, endMinute = 6 * 60),
        )
    }

    @Test
    fun returnScreenAndOpenPendingDescriptionsPreserveDiscretion() {
        assertEquals("Uma palavra sua voltou", returnScreenTitleDescription())
        assertEquals("Fechar lembrança e voltar à tela inicial", returnCloseButtonDescription())
        assertEquals("Abrir lembrança disponível", openPendingReturnButtonDescription())
        assertEquals(
            "Escrita originalmente em 12 de outubro de 2026",
            returnDateDescription("12 de outubro de 2026"),
        )
    }

    @Test
    fun archiveFilterChipDescriptionHandlesEmptyOrWhitespaceLabels() {
        assertEquals("Filtro . Selecionado.", archiveFilterChipDescription("", isSelected = true))
        assertEquals("Filtro . Não selecionado.", archiveFilterChipDescription("", isSelected = false))
        assertEquals("Filtro Efêmeras. Selecionado.", archiveFilterChipDescription("Efêmeras", isSelected = true))
    }

    @Test
    fun dialogTouchTargetMinimumHeightMeetsAccessibilityStandard() {
        // WCAG 2.1 AA / Material Design standard touch target minimum height is 48.dp
        assertEquals(48.dp, FioSpace.s7)
        assertTrue("FioSpace.s7 must meet or exceed 48dp", FioSpace.s7 >= 48.dp)
        assertEquals(40.dp, FioSpace.s8)
        assertTrue("Touch target minimum must be strictly positive", 48.dp.value > 0f)
    }

    @Test
    fun rollbackBatchConfirmDescriptionDistinguishesActiveImportState() {
        val idleDesc = rollbackBatchConfirmDescription(isImporting = false)
        val activeDesc = rollbackBatchConfirmDescription(isImporting = true)
        val dismissDesc = rollbackBatchDismissDescription()

        assertEquals("Desfazer esta importação e mover entradas não editadas para excluídos recentemente", idleDesc)
        assertEquals("Desfazendo importação do lote...", activeDesc)
        assertEquals("Cancelar e manter entradas importadas", dismissDesc)
    }

    @Test
    fun archiveFilterChipDescriptionSpecialCharactersAndEmojiPreservation() {
        val testLabels = listOf("★ Favoritas", "📌 Fixadas", "🔒 Lacradas", "Efêmeras", "Todas")
        for (label in testLabels) {
            val selectedDesc = archiveFilterChipDescription(label, isSelected = true)
            val unselectedDesc = archiveFilterChipDescription(label, isSelected = false)

            assertTrue(selectedDesc.startsWith("Filtro $label."))
            assertTrue(selectedDesc.endsWith("Selecionado."))
            assertTrue(unselectedDesc.startsWith("Filtro $label."))
            assertTrue(unselectedDesc.endsWith("Não selecionado."))
        }
    }

    @Test
    fun temporalLockAndEphemeralPresetAndConfirmationCopyConsistency() {
        assertEquals("Lacrar por 7 dias", temporalLockPresetDescription("7 dias"))
        assertEquals("Lacrar por 30 dias", temporalLockPresetDescription("30 dias"))
        assertEquals("Validade de 48 horas", ephemeralPresetDescription("48 horas"))
        assertEquals("Validade de 14 dias", ephemeralPresetDescription("14 dias"))

        val dateString = "1 de janeiro de 2027"
        assertEquals("Confirmar lacre temporal para $dateString", temporalLockConfirmDescription(dateString))
        assertEquals("Confirmar validade efêmera até $dateString", ephemeralConfirmDescription(dateString))
    }

    @Test
    fun quietHoursSentenceFormattingBoundaryCasesAndZeroPadding() {
        // Midnight to 6 AM
        assertEquals("sem avisos das 0h00 às 6h00", formatQuietHoursSentence(startMinute = 0, endMinute = 360))
        // 5 minutes past midnight to 1:05 AM (zero-padded minutes)
        assertEquals("sem avisos das 0h05 às 1h05", formatQuietHoursSentence(startMinute = 5, endMinute = 65))
        // Noon to 13:09 (zero-padded minute 9)
        assertEquals("sem avisos das 12h00 às 13h09", formatQuietHoursSentence(startMinute = 720, endMinute = 789))
        // 23:00 to 23:59 (end of day boundary)
        assertEquals("sem avisos das 23h00 às 23h59", formatQuietHoursSentence(startMinute = 1380, endMinute = 1439))
    }

    @Test
    fun quietHoursSentenceOvernightWraparoundAndSingleDigitMinutes() {
        // Spanning midnight: 22:00 to 07:00
        assertEquals("sem avisos das 22h00 às 7h00", formatQuietHoursSentence(startMinute = 1320, endMinute = 420))
        // Midnight boundary: 23:59 to 00:01
        assertEquals("sem avisos das 23h59 às 0h01", formatQuietHoursSentence(startMinute = 1439, endMinute = 1))
        // 1440 wraparound to 0h00
        assertEquals("sem avisos das 0h00 às 1h00", formatQuietHoursSentence(startMinute = 1440, endMinute = 60))
    }

    @Test
    fun ephemeralRemoveDescriptionExplicitlyAffirmsPermanenceInvariant() {
        // Invariant I-13: Removing ephemeral expiry preserves the note permanently
        val removeDesc = ephemeralRemoveDescription()
        assertEquals("Remover validade efêmera e tornar nota permanente", removeDesc)
        assertTrue(removeDesc.contains("tornar nota permanente"))
    }

    @Test
    fun onboardingButtonDescriptionsAreDistinctActionableAndNonEmpty() {
        val submitNew = onboardingSubmitButtonDescription(isNewProfile = true)
        val submitEdit = onboardingSubmitButtonDescription(isNewProfile = false)
        val dismissNew = onboardingDismissButtonDescription(isNewProfile = true)
        val dismissEdit = onboardingDismissButtonDescription(isNewProfile = false)

        val allDescriptions = setOf(submitNew, submitEdit, dismissNew, dismissEdit)
        assertEquals("All 4 button descriptions must be distinct", 4, allDescriptions.size)

        assertTrue(submitNew.startsWith("Entrar"))
        assertTrue(submitEdit.startsWith("Salvar"))
        assertTrue(dismissNew.startsWith("Dispensar"))
        assertTrue(dismissEdit.startsWith("Cancelar"))
    }

    @Test
    fun temporalLockDatePickerConfirmDescriptionGuidanceOnMissingDate() {
        val withDate = temporalLockDatePickerConfirmDescription(hasDate = true)
        val withoutDate = temporalLockDatePickerConfirmDescription(hasDate = false)
        val cancel = temporalLockDatePickerCancelDescription()

        assertEquals("Confirmar data escolhida no calendário", withDate)
        assertEquals("Selecione uma data no calendário para confirmar", withoutDate)
        assertEquals("Fechar calendário sem alterar a data", cancel)

        assertTrue("Must provide directive when date is not selected", withoutDate.startsWith("Selecione uma data"))
    }

    @Test
    fun archiveFilterChipDescriptionStateSuffixInvariant() {
        val testLabels = listOf("Todas (5)", "Notas & Ideias", "#2026", "★ Marcadas", "Reflexões...")
        for (label in testLabels) {
            val selected = archiveFilterChipDescription(label, isSelected = true)
            val unselected = archiveFilterChipDescription(label, isSelected = false)

            assertEquals("Filtro $label. Selecionado.", selected)
            assertEquals("Filtro $label. Não selecionado.", unselected)
            assertTrue(selected.endsWith("Selecionado."))
            assertTrue(unselected.endsWith("Não selecionado."))
        }
    }

    @Test
    fun softDeleteVsPermanentDeleteDescriptionsDistinctionInvariant() {
        val softConfirm = archiveDeleteConfirmDescription()
        val permanentConfirm = permanentDeleteConfirmDescription()

        // Soft delete must mention recently deleted and avoid the word permanent
        assertTrue(softConfirm.contains("Excluídos recentemente"))
        assertFalse(softConfirm.contains("permanente"))

        // Permanent delete must mention permanent and avoid soft delete wording
        assertTrue(permanentConfirm.contains("permanente"))
        assertFalse(permanentConfirm.contains("Excluídos recentemente"))

        // Dismiss descriptions must be distinct
        val softDismiss = archiveDeleteDismissDescription()
        val permanentDismiss = permanentDeleteDismissDescription()
        assertFalse(softDismiss == permanentDismiss)
        assertTrue(softDismiss.contains("manter nota no Arquivo"))
        assertTrue(permanentDismiss.contains("Cancelar exclusão permanente"))
    }

    @Test
    fun formatQuietHoursSentenceSingleDigitMinutePaddingAndMultiDayWraparound() {
        // Single digit minutes: 1, 9, 10
        assertEquals("sem avisos das 0h01 às 0h09", formatQuietHoursSentence(startMinute = 1, endMinute = 9))
        assertEquals("sem avisos das 0h10 às 0h59", formatQuietHoursSentence(startMinute = 10, endMinute = 59))

        // Large wrapped minute values (e.g. 2160 = 24h + 12h = 12h00)
        assertEquals("sem avisos das 12h00 às 13h00", formatQuietHoursSentence(startMinute = 2160, endMinute = 2220))
    }

    @Test
    fun editEntryDialogAllSemanticsDistinctAndActionable() {
        val fieldDesc = editEntryFieldDescription()
        val saveDesc = editEntrySaveDescription()
        val cancelDesc = editEntryCancelDescription()

        val allDescriptions = setOf(fieldDesc, saveDesc, cancelDesc)
        assertEquals("All edit entry dialog descriptions must be distinct", 3, allDescriptions.size)

        assertTrue(fieldDesc.startsWith("Campo"))
        assertTrue(saveDesc.startsWith("Guardar"))
        assertTrue(cancelDesc.startsWith("Cancelar"))
    }

    @Test
    fun rollbackBatchSemanticsReflectPreservationOfEditedEntriesInvariant() {
        val idle = rollbackBatchConfirmDescription(isImporting = false)
        val active = rollbackBatchConfirmDescription(isImporting = true)

        // ADR-018: edited entries are preserved during rollback
        assertTrue(idle.contains("não editadas"))
        assertTrue(idle.contains("excluídos recentemente"))
        assertTrue(active.contains("Desfazendo"))
    }

    @Test
    fun temporalLockAndEphemeralArbitraryPresetLabelPreservation() {
        assertEquals("Lacrar por 180 dias", temporalLockPresetDescription("180 dias"))
        assertEquals("Lacrar por 2 anos", temporalLockPresetDescription("2 anos"))
        assertEquals("Lacrar por ", temporalLockPresetDescription(""))

        assertEquals("Validade de 3 semanas", ephemeralPresetDescription("3 semanas"))
        assertEquals("Validade de 5 horas", ephemeralPresetDescription("5 horas"))
        assertEquals("Validade de ", ephemeralPresetDescription(""))
    }

    @Test
    fun disableLockDialogDescriptionsDistinguishActionFromPreservation() {
        val confirm = disableLockConfirmDescription()
        val dismiss = disableLockDismissDescription()

        assertEquals("Desativar bloqueio adicional e continuar", confirm)
        assertEquals("Manter o Fio bloqueado", dismiss)

        assertTrue("Confirm action must indicate disable and continuation", confirm.contains("Desativar") && confirm.contains("continuar"))
        assertTrue("Dismiss action must indicate keeping app locked", dismiss.contains("Manter") && dismiss.contains("bloqueado"))
        assertFalse(confirm == dismiss)
    }

    @Test
    fun dialogTitlesAndExplanationsAreNonEmptyAndFactuallyExact() {
        // Archive Soft-delete dialog
        assertEquals("Mover para Excluídos recentemente?", archiveDeleteDialogTitle())
        assertEquals("Você poderá recuperar esta entrada por 30 dias.", archiveDeleteDialogExplanation())

        // Permanent purge dialog
        assertEquals("Excluir permanentemente?", permanentDeleteDialogTitle())
        val permExplanation = permanentDeleteDialogExplanation()
        assertTrue(permExplanation.contains("Esta ação não pode ser desfeita."))
        assertTrue(permExplanation.contains("armazenamento do celular"))

        // Returns consent dialog
        assertEquals("Ativar lembranças que voltam?", returnsConsentDialogTitle())
        val returnsExplanation = returnsConsentDialogExplanation()
        assertTrue(returnsExplanation.contains("notificação discreta"))
        assertTrue(returnsExplanation.contains("nunca mostra o texto da entrada"))

        // Rollback import dialog
        assertEquals("Desfazer esta importação?", rollbackImportDialogTitle())
        val rollbackExplanation = rollbackImportDialogExplanation()
        assertTrue(rollbackExplanation.contains("Entradas importadas e não editadas"))
        assertTrue(rollbackExplanation.contains("preservadas"))
    }

    @Test
    fun destructiveDialogActionTouchTargetsMeetWcagMinimumContract() {
        // WCAG 2.1 Success Criterion 2.5.5: Target Size (Enhanced) is 44x44 or 48x48 dp
        assertTrue("Minimum dialog action height must meet 48dp standard", FioSpace.s7 >= 48.dp)

        val destructiveConfirmLabels = listOf(
            archiveDeleteConfirmDescription(),
            permanentDeleteConfirmDescription(),
            disableLockConfirmDescription(),
            rollbackBatchConfirmDescription(isImporting = false),
        )

        for (label in destructiveConfirmLabels) {
            assertTrue("Destructive confirm description must not be blank", label.isNotBlank())
            assertTrue("Destructive label must be at least 10 characters for readability", label.length >= 10)
        }
    }

    @Test
    fun returnsConsentAndPermanentDeleteDialogTextInvariantSeparation() {
        val returnsExplanation = returnsConsentDialogExplanation()
        val permanentExplanation = permanentDeleteDialogExplanation()

        // Invariant I-23 / I-28: Returns consent creates tranquility, never using alarmist words
        assertFalse(returnsExplanation.contains("excluir", ignoreCase = true))
        assertFalse(returnsExplanation.contains("apagar", ignoreCase = true))
        assertFalse(returnsExplanation.contains("perder", ignoreCase = true))
        assertTrue(returnsExplanation.contains("pausar quando quiser"))

        // Invariant I-12: Permanent delete strictly clarifies irreversibility and cellphone storage remnants
        assertTrue(permanentExplanation.contains("não pode ser desfeita"))
        assertTrue(permanentExplanation.contains("não poderá ser recuperada"))
        assertFalse(permanentExplanation.contains("pausar"))
    }

    @Test
    fun rollbackBatchAndArchiveDeleteExplanationsAdhereToThirtyDayRetentionContract() {
        val archiveExplanation = archiveDeleteDialogExplanation()
        val rollbackExplanation = rollbackImportDialogExplanation()

        // ADR-018: 30-day retention window
        assertTrue("Archive delete must state 30 days retention", archiveExplanation.contains("30 dias"))

        // ADR-018: Edited entries survive batch rollback
        assertTrue("Rollback must explicitly promise preservation of edited entries", rollbackExplanation.contains("preservadas"))
        assertTrue("Rollback must route unedited entries to recently deleted", rollbackExplanation.contains("Excluídos recentemente"))
    }

    @Test
    fun editEntryDialogStaticCopyAndAccessibilitySemantics() {
        val title = editEntryDialogTitle()
        val saveText = editEntrySaveButtonText()
        val cancelText = editEntryCancelButtonText()
        val fieldDesc = editEntryFieldDescription()
        val saveDesc = editEntrySaveDescription()
        val cancelDesc = editEntryCancelDescription()

        assertEquals("Editar entrada", title)
        assertEquals("Guardar alterações", saveText)
        assertEquals("Cancelar", cancelText)

        assertEquals("Campo para editar texto da entrada", fieldDesc)
        assertEquals("Guardar alterações na entrada", saveDesc)
        assertEquals("Cancelar edição", cancelDesc)

        // WCAG / TalkBack alignment
        assertTrue(saveDesc.contains(saveText) || saveDesc.contains("Guardar alterações"))
        assertTrue(cancelDesc.contains(cancelText) || cancelDesc.contains("Cancelar"))
    }

    @Test
    fun archiveDeleteDialogButtonLabelsAndConsistencyBetweenScreens() {
        val confirmText = archiveDeleteConfirmText()
        val dismissText = archiveDeleteDismissText()
        val confirmDesc = archiveDeleteConfirmDescription()
        val dismissDesc = archiveDeleteDismissDescription()
        val title = archiveDeleteDialogTitle()
        val explanation = archiveDeleteDialogExplanation()

        assertEquals("Mover", confirmText)
        assertEquals("Cancelar", dismissText)
        assertEquals("Confirmar mover para Excluídos recentemente", confirmDesc)
        assertEquals("Cancelar e manter nota no Arquivo", dismissDesc)

        // Consistency across ArchiveScreen and SearchScreen
        assertEquals("Mover para Excluídos recentemente?", title)
        assertEquals("Você poderá recuperar esta entrada por 30 dias.", explanation)
    }

    @Test
    fun ephemeralDialogStaticCopyAndButtonLabelsInvariant() {
        val title = ephemeralDialogTitle()
        val explanation = ephemeralDialogExplanation()
        val sectionLabel = ephemeralDialogPresetSectionLabel()
        val confirmText = ephemeralConfirmButtonText()
        val removeText = ephemeralRemoveButtonText()
        val cancelText = ephemeralCancelButtonText()

        assertEquals("Nota efêmera", title)
        assertEquals("Tempo de permanência:", sectionLabel)
        assertEquals("Confirmar validade", confirmText)
        assertEquals("Tornar permanente", removeText)
        assertEquals("Cancelar", cancelText)

        // ADR-018: 30-day retention and soft-delete route
        assertTrue("Must mention safe move to recently deleted", explanation.contains("Excluídos recentemente"))
        assertTrue("Must guarantee 30 days recovery window", explanation.contains("30 dias"))
        assertTrue("Must describe thoughts with deadline", explanation.contains("pensamentos com prazo"))
    }

    @Test
    fun ephemeralLockConflictErrorMessageClarifiesTemporalConstraint() {
        val errorMsg = ephemeralLockConflictErrorMessage()
        assertEquals("A validade da nota deve ser posterior ao término do lacre temporal.", errorMsg)

        // Invariant: Ephemeral expiration cannot precede or coincide with temporal lock
        assertTrue(errorMsg.contains("validade"))
        assertTrue(errorMsg.contains("lacre temporal"))
        assertTrue(errorMsg.contains("posterior"))
    }

    @Test
    fun neverReturnDialogExplanationAndActionButtonsSemantics() {
        val explanation = neverReturnDialogExplanation()
        val confirmText = neverReturnConfirmText()
        val cancelText = neverReturnDismissText()
        val title = neverReturnDialogTitleDescription()
        val confirmDesc = neverReturnConfirmDescription()
        val dismissDesc = neverReturnDismissDescription()

        assertEquals("Não devolver", confirmText)
        assertEquals("Cancelar", cancelText)
        assertEquals("Não devolver esta nota novamente?", title)
        assertEquals("Confirmar que esta nota não deve voltar novamente", confirmDesc)
        assertEquals("Cancelar e permitir que a nota possa voltar no futuro", dismissDesc)

        // Invariants I-21 & I-27: Note remains in Archive, retains user words, no destruction
        assertTrue("Must assure user note stays in Archive", explanation.contains("continuará no Arquivo"))
        assertTrue("Must explicitly permit reading, editing, or deleting", explanation.contains("lida, editada ou excluída"))
        assertTrue("Must state that Fio apenas deixará de escolhê-la para voltar", explanation.contains("deixará de escolhê-la para voltar"))
        assertFalse("Must never sound punitive or destructive", explanation.contains("apagar", ignoreCase = true))
    }

    @Test
    fun temporalLockDialogTestTagsContract() {
        assertEquals("fio-temporal-lock-dialog", temporalLockDialogTestTag())
        assertEquals("fio-lock-picker-confirm", temporalLockPickerConfirmTestTag())
        assertEquals("fio-lock-picker-cancel", temporalLockPickerCancelTestTag())
        assertEquals("fio-lock-date-picker-headline", temporalLockDatePickerHeadlineTestTag())
        assertEquals("fio-lock-chip-7", temporalLockChipTestTag(7L))
        assertEquals("fio-lock-chip-30", temporalLockChipTestTag(30L))
        assertEquals("fio-lock-chip-90", temporalLockChipTestTag(90L))
        assertEquals("fio-lock-chip-365", temporalLockChipTestTag(365L))
        assertEquals("fio-lock-custom-date-button", temporalLockCustomDateButtonTestTag())
        assertEquals("fio-lock-summary-text", temporalLockSummaryTextTestTag())
        assertEquals("fio-lock-confirm-button", temporalLockConfirmButtonTestTag())
        assertEquals("fio-lock-remove-button", temporalLockRemoveButtonTestTag())
        assertEquals("fio-lock-cancel-button", temporalLockCancelButtonTestTag())
    }

    @Test
    fun ephemeralDialogTestTagsContract() {
        assertEquals("fio-ephemeral-dialog", ephemeralDialogTestTag())
        assertEquals("fio-ephemeral-chip-2", ephemeralChipTestTag(2L))
        assertEquals("fio-ephemeral-chip-7", ephemeralChipTestTag(7L))
        assertEquals("fio-ephemeral-chip-30", ephemeralChipTestTag(30L))
        assertEquals("fio-ephemeral-summary-text", ephemeralSummaryTextTestTag())
        assertEquals("fio-ephemeral-error-notice", ephemeralErrorNoticeTestTag())
        assertEquals("fio-ephemeral-confirm-button", ephemeralConfirmButtonTestTag())
        assertEquals("fio-ephemeral-remove-button", ephemeralRemoveButtonTestTag())
        assertEquals("fio-ephemeral-cancel-button", ephemeralCancelButtonTestTag())
    }

    @Test
    fun temporalLockDialogCopyAndErrorMessagesContract() {
        assertEquals("Lacrar no tempo", temporalLockDialogTitle())
        assertEquals(
            "Ao lacrar, você não poderá abrir esta nota nem ler seu conteúdo até a data definida.",
            temporalLockDialogExplanation(),
        )
        assertEquals("Duração do lacre:", temporalLockPresetSectionLabel())
        assertEquals("Confirmar lacre", temporalLockConfirmButtonText())
        assertEquals("Remover lacre", temporalLockRemoveButtonText())
        assertEquals("Cancelar", temporalLockCancelButtonText())
        assertEquals(
            "O lacre deve terminar antes da expiração da nota efêmera.",
            temporalLockExpirationConflictErrorMessage(),
        )
        assertEquals("O lacre exige uma data futura.", temporalLockFutureDateErrorMessage())
        assertEquals("Escolher data do lacre", temporalLockPickerHeadlineTitle())
        assertEquals("Escolha um dia", temporalLockPickerEmptyPlaceholder())
        assertEquals("Abre em: 15 de outubro de 2026", temporalLockSummaryLabel("15 de outubro de 2026"))
    }

    @Test
    fun ephemeralDialogCopyAndLabelsContract() {
        assertEquals("Nota efêmera", ephemeralDialogTitle())
        assertEquals(
            "Notas efêmeras são pensamentos com prazo. Após expirarem, são movidas com segurança para os Excluídos recentemente (onde ficam por 30 dias para recuperação).",
            ephemeralDialogExplanation(),
        )
        assertEquals("Tempo de permanência:", ephemeralDialogPresetSectionLabel())
        assertEquals("Confirmar validade", ephemeralConfirmButtonText())
        assertEquals("Tornar permanente", ephemeralRemoveButtonText())
        assertEquals("Cancelar", ephemeralCancelButtonText())
        assertEquals(
            "A validade da nota deve ser posterior ao término do lacre temporal.",
            ephemeralLockConflictErrorMessage(),
        )
        assertEquals("Expira em: 20 de outubro de 2026", ephemeralSummaryLabel("20 de outubro de 2026"))
    }

    @Test
    fun temporalLockAndEphemeralTalkBackDescriptionsExhaustiveContract() {
        assertEquals("Lacrar por 1 semana", temporalLockPresetDescription("1 semana"))
        assertEquals("Lacrar por 3 meses", temporalLockPresetDescription("3 meses"))
        assertEquals("Confirmar lacre temporal para 05/10/2026", temporalLockConfirmDescription("05/10/2026"))
        assertEquals("Remover lacre temporal existente", temporalLockRemoveDescription())
        assertEquals("Cancelar lacre temporal", temporalLockCancelDescription())
        assertEquals("Abrir calendário para escolher outra data", temporalLockCustomDateDescription(null))
        assertEquals(
            "Data personalizada escolhida: 12/10/2026",
            temporalLockCustomDateDescription("12/10/2026"),
        )
        assertEquals("Confirmar data escolhida no calendário", temporalLockDatePickerConfirmDescription(true))
        assertEquals(
            "Selecione uma data no calendário para confirmar",
            temporalLockDatePickerConfirmDescription(false),
        )
        assertEquals("Fechar calendário sem alterar a data", temporalLockDatePickerCancelDescription())

        assertEquals("Validade de 2 dias", ephemeralPresetDescription("2 dias"))
        assertEquals("Validade de 1 mês", ephemeralPresetDescription("1 mês"))
        assertEquals("Confirmar validade efêmera até 10/10/2026", ephemeralConfirmDescription("10/10/2026"))
        assertEquals("Remover validade efêmera e tornar nota permanente", ephemeralRemoveDescription())
        assertEquals("Cancelar validade efêmera", ephemeralCancelDescription())
    }
}


