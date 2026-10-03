package com.projetofio.app.ui

import com.projetofio.app.domain.ReturnConsentState
import java.util.Locale

/**
 * Pure functions defining accessible copy, TalkBack descriptions, and state summaries
 * for the Returns flow (ReturnScreen, Consent, and Quiet Hours).
 *
 * Guarantees compliance with Invariants I-21, I-23, I-24, I-27, and I-28.
 */

fun returnScreenTitleDescription(): String = "Uma palavra sua voltou"

fun returnDateDescription(formattedDate: String): String = "Escrita originalmente em $formattedDate"

fun returnCloseButtonDescription(): String = "Fechar lembrança e voltar à tela inicial"

fun neverReturnButtonDescription(): String = "Não devolver esta nota novamente"

fun neverReturnDialogTitleDescription(): String = "Não devolver esta nota novamente?"

fun neverReturnConfirmDescription(): String = "Confirmar que esta nota não deve voltar novamente"

fun neverReturnDismissDescription(): String = "Cancelar e permitir que a nota possa voltar no futuro"

fun openPendingReturnButtonDescription(): String = "Abrir lembrança disponível"

fun returnConsentSummary(state: ReturnConsentState): String = when (state) {
    ReturnConsentState.NOT_CONFIGURED -> "Desativadas — nenhuma notificação será enviada."
    ReturnConsentState.ENABLED -> "Ativas — uma lembrança antiga pode voltar de vez em quando."
    ReturnConsentState.PAUSED -> "Pausadas — nenhuma nova lembrança será avisada."
}

fun formatQuietHoursSentence(startMinute: Int, endMinute: Int): String {
    fun fmt(m: Int): String = "${(m / 60) % 24}h${(m % 60).let { if (it == 0) "00" else String.format(Locale.ROOT, "%02d", it) }}"
    return "sem avisos das ${fmt(startMinute)} às ${fmt(endMinute)}"
}

fun returnUnavailableErrorMessage(): String = "Esta devolução não está mais disponível."

fun saveEntryErrorMessage(): String = "Não foi possível guardar agora. O texto continua no editor; tente novamente antes de fechar o Fio."

fun localDataFailureErrorMessage(): String = "Os dados locais não puderam ser abertos com segurança. Nada foi apagado."
