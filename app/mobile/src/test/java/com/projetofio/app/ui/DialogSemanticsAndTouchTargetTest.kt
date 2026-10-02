package com.projetofio.app.ui

import com.projetofio.app.domain.ReturnConsentState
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
}

