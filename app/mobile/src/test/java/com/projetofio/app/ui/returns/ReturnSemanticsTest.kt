package com.projetofio.app.ui.returns

import com.projetofio.app.domain.ReturnConsentState
import com.projetofio.app.ui.formatQuietHoursSentence
import com.projetofio.app.ui.neverReturnButtonDescription
import com.projetofio.app.ui.neverReturnConfirmDescription
import com.projetofio.app.ui.neverReturnDialogTitleDescription
import com.projetofio.app.ui.neverReturnDismissDescription
import com.projetofio.app.ui.openPendingReturnButtonDescription
import com.projetofio.app.ui.returnCloseButtonDescription
import com.projetofio.app.ui.returnConsentSummary
import com.projetofio.app.ui.returnDateDescription
import com.projetofio.app.ui.returnScreenTitleDescription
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
}
