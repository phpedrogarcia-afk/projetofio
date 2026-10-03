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

fun returnScreenTitleText(): String = "Uma palavra sua voltou"

fun returnCloseButtonText(): String = "Fechar"

fun neverReturnButtonText(): String = "Não devolver esta nota novamente"

fun returnsSettingsPageTitle(): String = "Lembranças que voltam"

fun returnsSettingsPageExplanation(): String =
    "Quando uma nota antiga estiver disponível, o Fio pode mostrar uma notificação discreta: “Algo seu voltou.” A notificação nunca mostra suas palavras."

fun returnsSettingsCurrentStatus(state: ReturnConsentState): String =
    "Estado atual: ${returnConsentSummary(state)}"

fun returnsEnableButtonText(): String = "Ativar"

fun returnsEnableButtonDescription(): String = "Ativar lembranças que voltam"

fun returnsPauseButtonText(): String = "Pausar lembranças"

fun returnsPauseButtonDescription(): String = "Pausar lembranças que voltam"

fun returnsResumeButtonText(): String = "Retomar lembranças"

fun returnsResumeButtonDescription(): String = "Retomar lembranças que voltam"

fun quietHoursSectionTitle(): String = "Horário sem notificações"

fun quietHoursCurrentStatus(startMinute: Int, endMinute: Int): String =
    "Atual: ${formatQuietHoursSentence(startMinute, endMinute)}"

fun quietHoursOption21to8Text(): String = "Não avisar das 21h às 8h"

fun quietHoursOption21to8Description(): String = "Definir horário sem notificações das 21h às 8h"

fun quietHoursOption22to9Text(): String = "Não avisar das 22h às 9h"

fun quietHoursOption22to9Description(): String = "Definir horário sem notificações das 22h às 9h"

fun returnsNotificationPermissionDeniedNotice(): String =
    "As notificações do Fio estão desligadas no Android. Suas notas continuam guardadas e você pode usar o app normalmente."

fun returnsOpenPendingButtonText(): String = "Abrir lembrança disponível"

fun returnScreenTestTag(): String = "fio-return-screen"

fun returnTitleTestTag(): String = "fio-return-title"

fun returnDateTestTag(): String = "fio-return-date"

fun returnContentTestTag(): String = "fio-return-content"

fun returnCloseButtonTestTag(): String = "fio-return-close-button"

fun returnNeverButtonTestTag(): String = "fio-return-never-button"

fun returnNeverDialogTestTag(): String = "fio-return-never-dialog"

fun returnNeverConfirmTestTag(): String = "fio-return-never-confirm"

fun returnNeverCancelTestTag(): String = "fio-return-never-cancel"

fun returnPolicyButtonTestTag(): String = "fio-return-policy"

fun returnPolicyButtonDescription(policyLabel: String): String =
    "Quando pode voltar: $policyLabel. Toque para alterar."

fun neverReturnDialogTitleText(): String = "Não devolver esta nota novamente?"

