package com.projetofio.app.ui.returns

import com.projetofio.app.domain.AgeBucket
import com.projetofio.app.domain.AppSettings
import com.projetofio.app.domain.ReturnAttempt
import com.projetofio.app.domain.ReturnCancelReason
import com.projetofio.app.domain.ReturnConsentState
import com.projetofio.app.domain.ReturnState
import com.projetofio.app.domain.SilenceReason
import com.projetofio.app.domain.TimeReturnDecision
import com.projetofio.app.ui.formatQuietHoursSentence
import com.projetofio.app.ui.neverReturnDialogTitleText
import com.projetofio.app.ui.returnCloseButtonTestTag
import com.projetofio.app.ui.returnContentTestTag
import com.projetofio.app.ui.returnDateTestTag
import com.projetofio.app.ui.returnNeverButtonTestTag
import com.projetofio.app.ui.returnNeverCancelTestTag
import com.projetofio.app.ui.returnNeverConfirmTestTag
import com.projetofio.app.ui.returnNeverDialogTestTag
import com.projetofio.app.ui.returnPolicyButtonDescription
import com.projetofio.app.ui.returnPolicyButtonTestTag
import com.projetofio.app.ui.returnScreenTestTag
import com.projetofio.app.ui.returnTitleTestTag
import com.projetofio.app.ui.localDataFailureErrorMessage
import com.projetofio.app.ui.neverReturnButtonDescription
import com.projetofio.app.ui.neverReturnButtonText
import com.projetofio.app.ui.neverReturnConfirmDescription
import com.projetofio.app.ui.neverReturnDialogTitleDescription
import com.projetofio.app.ui.neverReturnDismissDescription
import com.projetofio.app.ui.openPendingReturnButtonDescription
import com.projetofio.app.ui.quietHoursCurrentStatus
import com.projetofio.app.ui.quietHoursOption21to8Description
import com.projetofio.app.ui.quietHoursOption21to8Text
import com.projetofio.app.ui.quietHoursOption22to9Description
import com.projetofio.app.ui.quietHoursOption22to9Text
import com.projetofio.app.ui.quietHoursSectionTitle
import com.projetofio.app.ui.returnCloseButtonDescription
import com.projetofio.app.ui.returnCloseButtonText
import com.projetofio.app.ui.returnConsentSummary
import com.projetofio.app.ui.returnDateDescription
import com.projetofio.app.ui.returnScreenTitleDescription
import com.projetofio.app.ui.returnScreenTitleText
import com.projetofio.app.ui.returnUnavailableErrorMessage
import com.projetofio.app.ui.returnsEnableButtonDescription
import com.projetofio.app.ui.returnsEnableButtonText
import com.projetofio.app.ui.returnsNotificationPermissionDeniedNotice
import com.projetofio.app.ui.returnsOpenPendingButtonText
import com.projetofio.app.ui.returnsPauseButtonDescription
import com.projetofio.app.ui.returnsPauseButtonText
import com.projetofio.app.ui.returnsResumeButtonDescription
import com.projetofio.app.ui.returnsResumeButtonText
import com.projetofio.app.ui.returnsSettingsCurrentStatus
import com.projetofio.app.ui.returnsSettingsPageExplanation
import com.projetofio.app.ui.returnsSettingsPageTitle
import com.projetofio.app.ui.saveEntryErrorMessage
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReturnSemanticsTest {

    @Test
    fun returnScreenTitleMatchesRetrieverInvariant() {
        // Invariant I-27: Retriever-not-interpreter; exact copy
        val title = returnScreenTitleDescription()
        assertEquals("Uma palavra sua voltou", title)
    }

    @Test
    fun returnDateDescriptionFormatsWithPrefix() {
        val formattedDate = "28 de setembro de 2026, 05:30"
        val description = returnDateDescription(formattedDate)
        assertEquals("Escrita originalmente em 28 de setembro de 2026, 05:30", description)
    }

    @Test
    fun returnCloseButtonDescriptionIsClearAndNavigable() {
        assertEquals("Fechar lembrança e voltar à tela inicial", returnCloseButtonDescription())
    }

    @Test
    fun neverReturnDescriptionsExplicitlyStatePermanence() {
        // Invariant I-24: "Nunca mais" é permanente e cancela o attempt
        assertEquals("Não devolver esta nota novamente", neverReturnButtonDescription())
        assertEquals("Não devolver esta nota novamente?", neverReturnDialogTitleDescription())
        assertEquals("Confirmar que esta nota não deve voltar novamente", neverReturnConfirmDescription())
        assertEquals("Cancelar e permitir que a nota possa voltar no futuro", neverReturnDismissDescription())
    }

    @Test
    fun returnConsentSummariesAreAccurateAndUnambiguous() {
        // Invariant I-21: Devolução só com consentimento global explícito ENABLED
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
    fun quietHoursSentenceFormattingHandlesVariousRanges() {
        // Invariant I-23: Uma notificação, canal low, corpo genérico, sem lembrete
        val standardNight = formatQuietHoursSentence(21 * 60, 8 * 60)
        assertEquals("sem avisos das 21h00 às 8h00", standardNight)

        val lateNight = formatQuietHoursSentence(22 * 60, 9 * 60)
        assertEquals("sem avisos das 22h00 às 9h00", lateNight)

        val midnightToDawn = formatQuietHoursSentence(0, 6 * 60)
        assertEquals("sem avisos das 0h00 às 6h00", midnightToDawn)

        val partialHour = formatQuietHoursSentence(13 * 60 + 30, 14 * 60 + 15)
        assertEquals("sem avisos das 13h30 às 14h15", partialHour)
    }

    @Test
    fun openPendingReturnButtonDescriptionIsAccessible() {
        assertEquals("Abrir lembrança disponível", openPendingReturnButtonDescription())
    }

    @Test
    fun quietHoursSentenceFormattingPadsSingleDigitMinutes() {
        // Ensures minute padding with leading zero when < 10
        val morningRange = formatQuietHoursSentence(8 * 60 + 5, 9 * 60 + 9)
        assertEquals("sem avisos das 8h05 às 9h09", morningRange)

        val midnightWrap = formatQuietHoursSentence(23 * 60 + 59, 1)
        assertEquals("sem avisos das 23h59 às 0h01", midnightWrap)

        val zeroMinutes = formatQuietHoursSentence(0, 5)
        assertEquals("sem avisos das 0h00 às 0h05", zeroMinutes)
    }

    @Test
    fun appSettingsInvariantEnforcesPausedTimestampAndQuietHoursConstraints() {
        val now = Instant.parse("2026-10-02T12:00:00Z")

        // PAUSED consent state requires non-null returnsPausedAt
        org.junit.Assert.assertThrows(IllegalArgumentException::class.java) {
            AppSettings(returnConsentState = ReturnConsentState.PAUSED, returnsPausedAt = null)
        }

        // PAUSED with valid timestamp succeeds
        val validPaused = AppSettings(returnConsentState = ReturnConsentState.PAUSED, returnsPausedAt = now)
        assertEquals(ReturnConsentState.PAUSED, validPaused.returnConsentState)
        assertEquals(now, validPaused.returnsPausedAt)

        // Quiet hours start must not equal end
        org.junit.Assert.assertThrows(IllegalArgumentException::class.java) {
            AppSettings(quietHoursStartMinute = 480, quietHoursEndMinute = 480)
        }

        // Quiet hours minutes must be in range 0 until 1440
        org.junit.Assert.assertThrows(IllegalArgumentException::class.java) {
            AppSettings(quietHoursStartMinute = -1)
        }
        org.junit.Assert.assertThrows(IllegalArgumentException::class.java) {
            AppSettings(quietHoursEndMinute = 1440)
        }

        // Analytics cannot be enabled in M1
        org.junit.Assert.assertThrows(IllegalArgumentException::class.java) {
            AppSettings(analyticsEnabled = true)
        }
    }

    @Test
    fun returnAttemptContractEnforcesCancellationSymmetryAndWindowOrder() {
        val now = Instant.parse("2026-10-02T12:00:00Z")
        val later = now.plusSeconds(3600)

        // Valid ReturnAttempt
        val valid = ReturnAttempt(
            id = "att-1",
            entryId = "entry-1",
            state = ReturnState.SCHEDULED,
            createdAt = now,
            windowStart = now,
            windowEnd = later,
            ageBucket = AgeBucket.DAYS_7_29,
        )
        assertEquals("att-1", valid.id)

        // windowStart >= windowEnd is invalid
        org.junit.Assert.assertThrows(IllegalArgumentException::class.java) {
            valid.copy(windowStart = later, windowEnd = now)
        }
        org.junit.Assert.assertThrows(IllegalArgumentException::class.java) {
            valid.copy(windowStart = now, windowEnd = now)
        }

        // cancelledAt and cancelReason must be both null or both non-null
        org.junit.Assert.assertThrows(IllegalArgumentException::class.java) {
            valid.copy(cancelledAt = now, cancelReason = null)
        }
        org.junit.Assert.assertThrows(IllegalArgumentException::class.java) {
            valid.copy(cancelledAt = null, cancelReason = ReturnCancelReason.PAUSED)
        }

        val cancelled = valid.copy(cancelledAt = now, cancelReason = ReturnCancelReason.PAUSED)
        assertEquals(ReturnCancelReason.PAUSED, cancelled.cancelReason)

        // Blank id or entryId is rejected
        org.junit.Assert.assertThrows(IllegalArgumentException::class.java) {
            valid.copy(id = "   ")
        }
        org.junit.Assert.assertThrows(IllegalArgumentException::class.java) {
            valid.copy(entryId = "")
        }
    }

    @Test
    fun returnSemanticsDescriptionsAreResilientToEmptyOrWhitespaceInputs() {
        // Empty or whitespace date descriptions retain prefix cleanly
        assertEquals("Escrita originalmente em ", returnDateDescription(""))
        assertEquals("Escrita originalmente em    ", returnDateDescription("   "))

        // Standard return button labels remain non-empty and accessible
        assertTrue(neverReturnButtonDescription().isNotBlank())
        assertTrue(neverReturnConfirmDescription().isNotBlank())
        assertTrue(neverReturnDismissDescription().isNotBlank())
        assertTrue(returnCloseButtonDescription().isNotBlank())
        assertTrue(openPendingReturnButtonDescription().isNotBlank())
    }

    @Test
    fun returnsScreenButtonsAndTitleContract() {
        // Invariant I-27: Retriever copy and actions
        assertEquals("Uma palavra sua voltou", returnScreenTitleText())
        assertEquals("Fechar", returnCloseButtonText())
        assertEquals("Não devolver esta nota novamente", neverReturnButtonText())
        assertEquals("Esta devolução não está mais disponível.", returnUnavailableErrorMessage())
    }

    @Test
    fun returnsSettingsPageCopyAndConsentStatusContract() {
        // Invariant I-21: Consent explicit status copy
        assertEquals("Lembranças que voltam", returnsSettingsPageTitle())
        assertTrue(returnsSettingsPageExplanation().contains("Algo seu voltou."))
        assertTrue(returnsSettingsPageExplanation().contains("A notificação nunca mostra suas palavras."))

        assertEquals(
            "Estado atual: Desativadas — nenhuma notificação será enviada.",
            returnsSettingsCurrentStatus(ReturnConsentState.NOT_CONFIGURED),
        )
        assertEquals(
            "Estado atual: Ativas — uma lembrança antiga pode voltar de vez em quando.",
            returnsSettingsCurrentStatus(ReturnConsentState.ENABLED),
        )
        assertEquals(
            "Estado atual: Pausadas — nenhuma nova lembrança será avisada.",
            returnsSettingsCurrentStatus(ReturnConsentState.PAUSED),
        )
    }

    @Test
    fun returnsActionButtonsTextAndSemanticsContract() {
        assertEquals("Ativar", returnsEnableButtonText())
        assertEquals("Ativar lembranças que voltam", returnsEnableButtonDescription())

        assertEquals("Pausar lembranças", returnsPauseButtonText())
        assertEquals("Pausar lembranças que voltam", returnsPauseButtonDescription())

        assertEquals("Retomar lembranças", returnsResumeButtonText())
        assertEquals("Retomar lembranças que voltam", returnsResumeButtonDescription())

        assertEquals("Abrir lembrança disponível", returnsOpenPendingButtonText())
    }

    @Test
    fun quietHoursSectionAndOptionsContract() {
        // Invariant I-23: Quiet hours options and formatting
        assertEquals("Horário sem notificações", quietHoursSectionTitle())

        assertEquals("Atual: sem avisos das 21h00 às 8h00", quietHoursCurrentStatus(21 * 60, 8 * 60))
        assertEquals("Atual: sem avisos das 22h00 às 9h00", quietHoursCurrentStatus(22 * 60, 9 * 60))

        assertEquals("Não avisar das 21h às 8h", quietHoursOption21to8Text())
        assertEquals("Definir horário sem notificações das 21h às 8h", quietHoursOption21to8Description())

        assertEquals("Não avisar das 22h às 9h", quietHoursOption22to9Text())
        assertEquals("Definir horário sem notificações das 22h às 9h", quietHoursOption22to9Description())
    }

    @Test
    fun returnsNotificationPermissionDeniedNoticeAndDataFailureContract() {
        // System and privacy error notices
        val notice = returnsNotificationPermissionDeniedNotice()
        assertTrue(notice.contains("notificações do Fio estão desligadas"))
        assertTrue(notice.contains("Suas notas continuam guardadas"))

        val saveError = saveEntryErrorMessage()
        assertTrue(saveError.contains("Não foi possível guardar agora"))
        assertTrue(saveError.contains("O texto continua no editor"))

        val localDataError = localDataFailureErrorMessage()
        assertTrue(localDataError.contains("Os dados locais não puderam ser abertos com segurança"))
        assertTrue(localDataError.contains("Nada foi apagado"))
    }

    @Test
    fun returnScreenAndNeverDialogTestTagsContract() {
        assertEquals("fio-return-screen", returnScreenTestTag())
        assertEquals("fio-return-title", returnTitleTestTag())
        assertEquals("fio-return-date", returnDateTestTag())
        assertEquals("fio-return-content", returnContentTestTag())
        assertEquals("fio-return-close-button", returnCloseButtonTestTag())
        assertEquals("fio-return-never-button", returnNeverButtonTestTag())
        assertEquals("fio-return-never-dialog", returnNeverDialogTestTag())
        assertEquals("fio-return-never-confirm", returnNeverConfirmTestTag())
        assertEquals("fio-return-never-cancel", returnNeverCancelTestTag())
        assertEquals("fio-return-policy", returnPolicyButtonTestTag())
    }

    @Test
    fun neverReturnDialogCopyAndSemanticsContract() {
        assertEquals("Não devolver esta nota novamente?", neverReturnDialogTitleText())
        assertEquals("Não devolver esta nota novamente?", neverReturnDialogTitleDescription())
        assertEquals("Não devolver esta nota novamente", neverReturnButtonText())
        assertEquals("Não devolver esta nota novamente", neverReturnButtonDescription())
        assertEquals("Confirmar que esta nota não deve voltar novamente", neverReturnConfirmDescription())
        assertEquals("Cancelar e permitir que a nota possa voltar no futuro", neverReturnDismissDescription())
    }

    @Test
    fun returnPolicyButtonDescriptionAndTagContract() {
        assertEquals("fio-return-policy", returnPolicyButtonTestTag())
        assertEquals("Quando pode voltar: Algum dia. Toque para alterar.", returnPolicyButtonDescription("Algum dia"))
        assertEquals("Quando pode voltar: A partir de 1 semana. Toque para alterar.", returnPolicyButtonDescription("A partir de 1 semana"))
        assertEquals("Quando pode voltar: Nunca. Toque para alterar.", returnPolicyButtonDescription("Nunca"))
    }

    @Test
    fun timeReturnEngineBootstrapAgeAndBucketBoundaryContract() {
        val buckets = AgeBucket.values().toList()
        assertEquals(
            listOf(
                AgeBucket.DAYS_7_29,
                AgeBucket.DAYS_30_89,
                AgeBucket.DAYS_90_179,
                AgeBucket.DAYS_180_364,
                AgeBucket.DAYS_365_729,
                AgeBucket.DAYS_730_PLUS,
            ),
            buckets,
        )

        val reasons = SilenceReason.values().toList()
        assertEquals(
            listOf(
                SilenceReason.CONSENT_DISABLED,
                SilenceReason.PENDING_RETURN,
                SilenceReason.FREQUENCY_CAP,
                SilenceReason.BOOTSTRAP_WAIT,
                SilenceReason.NO_ELIGIBLE_ENTRY,
            ),
            reasons,
        )
    }

    @Test
    fun timeReturnDecisionSelectedAndSilentContract() {
        val now = Instant.parse("2026-10-03T10:00:00Z")
        val windowEnd = now.plusSeconds(86400)
        val selected = TimeReturnDecision.Selected(
            entryId = "entry-alpha",
            ageBucket = AgeBucket.DAYS_30_89,
            deliveryAt = now,
            windowEnd = windowEnd,
        )

        assertEquals("entry-alpha", selected.entryId)
        assertEquals(AgeBucket.DAYS_30_89, selected.ageBucket)
        assertEquals(now, selected.deliveryAt)
        assertEquals(windowEnd, selected.windowEnd)
        assertEquals(86400L, selected.windowEnd.epochSecond - selected.deliveryAt.epochSecond)

        val silent = TimeReturnDecision.Silent(SilenceReason.NO_ELIGIBLE_ENTRY)
        assertEquals(SilenceReason.NO_ELIGIBLE_ENTRY, silent.reason)
    }
}
