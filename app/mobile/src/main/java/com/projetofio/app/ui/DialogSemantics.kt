package com.projetofio.app.ui

/**
 * Pure functions defining accessible copy and TalkBack descriptions for
 * dialogs across Fio (Onboarding, Temporal Lock, Ephemeral, Entry Edit, Archive Delete).
 *
 * Guarantees consistent accessibility labels and testability without tight coupling
 * to Compose rendering.
 */

fun onboardingDialogTitle(isNewProfile: Boolean): String =
    if (isNewProfile) "Fio" else "Seu Espaço"

fun onboardingDialogSubtitle(isNewProfile: Boolean): String =
    if (isNewProfile) "Antes de guardar suas memórias, conte um pouco sobre você." else "Atualize suas informações locais."

fun onboardingSubmitButtonText(isNewProfile: Boolean): String =
    if (isNewProfile) "Entrar no Fio" else "Salvar alterações"

fun onboardingDismissButtonText(isNewProfile: Boolean): String =
    if (isNewProfile) "Agora não" else "Cancelar"

fun onboardingFieldDescription(fieldName: String): String =
    "Campo de texto para $fieldName"

fun onboardingValidationErrorMessage(): String =
    "Preencha todos os campos para continuar."

fun onboardingSubmitButtonDescription(isNewProfile: Boolean): String =
    if (isNewProfile) "Entrar no Fio e salvar perfil local" else "Salvar alterações do perfil"

fun onboardingDismissButtonDescription(isNewProfile: Boolean): String =
    if (isNewProfile) "Dispensar introdução e continuar" else "Cancelar alterações"

fun editEntryFieldDescription(): String = "Campo para editar texto da entrada"

fun editEntrySaveDescription(): String = "Guardar alterações na entrada"

fun editEntryCancelDescription(): String = "Cancelar edição"

fun archiveDeleteConfirmDescription(): String = "Confirmar mover para Excluídos recentemente"

fun archiveDeleteDismissDescription(): String = "Cancelar e manter nota no Arquivo"

fun temporalLockPresetDescription(label: String): String = "Lacrar por $label"

fun temporalLockConfirmDescription(formattedDate: String): String =
    "Confirmar lacre temporal para $formattedDate"

fun temporalLockRemoveDescription(): String = "Remover lacre temporal existente"

fun temporalLockCancelDescription(): String = "Cancelar lacre temporal"

fun temporalLockCustomDateDescription(formattedDate: String?): String =
    if (formattedDate != null) "Data personalizada escolhida: $formattedDate" else "Abrir calendário para escolher outra data"

fun temporalLockDatePickerConfirmDescription(hasDate: Boolean): String =
    if (hasDate) "Confirmar data escolhida no calendário" else "Selecione uma data no calendário para confirmar"

fun temporalLockDatePickerCancelDescription(): String = "Fechar calendário sem alterar a data"

fun ephemeralPresetDescription(label: String): String = "Validade de $label"

fun ephemeralConfirmDescription(formattedDate: String): String =
    "Confirmar validade efêmera até $formattedDate"

fun ephemeralRemoveDescription(): String = "Remover validade efêmera e tornar nota permanente"

fun ephemeralCancelDescription(): String = "Cancelar validade efêmera"

fun returnsConsentConfirmDescription(): String = "Ativar notificações de lembranças que voltam"

fun returnsConsentDismissDescription(): String = "Agora não, manter lembranças desativadas"

fun permanentDeleteConfirmDescription(): String = "Confirmar exclusão permanente da nota"

fun permanentDeleteDismissDescription(): String = "Cancelar exclusão permanente"

fun rollbackBatchConfirmDescription(isImporting: Boolean): String =
    if (isImporting) "Desfazendo importação do lote..." else "Desfazer esta importação e mover entradas não editadas para excluídos recentemente"

fun rollbackBatchDismissDescription(): String = "Cancelar e manter entradas importadas"

fun archiveFilterChipDescription(filterLabel: String, isSelected: Boolean): String =
    "Filtro $filterLabel. ${if (isSelected) "Selecionado." else "Não selecionado."}"

fun disableLockConfirmDescription(): String = "Desativar bloqueio adicional e continuar"

fun disableLockDismissDescription(): String = "Manter o Fio bloqueado"

fun archiveDeleteDialogTitle(): String = "Mover para Excluídos recentemente?"

fun archiveDeleteDialogExplanation(): String = "Você poderá recuperar esta entrada por 30 dias."

fun permanentDeleteDialogTitle(): String = "Excluir permanentemente?"

fun permanentDeleteDialogExplanation(): String =
    "Esta ação não pode ser desfeita. A nota deixará de aparecer no Fio e não poderá ser recuperada pelo aplicativo. " +
        "O armazenamento do celular ainda pode manter vestígios temporários."

fun rollbackImportDialogTitle(): String = "Desfazer esta importação?"

fun rollbackImportDialogExplanation(): String =
    "Entradas importadas e não editadas irão para Excluídos recentemente. Entradas editadas depois da importação serão preservadas."

fun returnsConsentDialogTitle(): String = "Ativar lembranças que voltam?"

fun returnsConsentDialogExplanation(): String =
    "O Fio poderá, de vez em quando, mostrar uma notificação discreta quando uma entrada antiga estiver disponível. " +
        "A notificação nunca mostra o texto da entrada. Você poderá pausar quando quiser."

fun editEntryDialogTitle(): String = "Editar entrada"

fun editEntrySaveButtonText(): String = "Guardar alterações"

fun editEntryCancelButtonText(): String = "Cancelar"

fun archiveDeleteConfirmText(): String = "Mover"

fun archiveDeleteDismissText(): String = "Cancelar"

fun ephemeralDialogTitle(): String = "Nota efêmera"

fun ephemeralDialogExplanation(): String =
    "Notas efêmeras são pensamentos com prazo. Após expirarem, são movidas com segurança para os Excluídos recentemente (onde ficam por 30 dias para recuperação)."

fun ephemeralDialogPresetSectionLabel(): String = "Tempo de permanência:"

fun ephemeralConfirmButtonText(): String = "Confirmar validade"

fun ephemeralRemoveButtonText(): String = "Tornar permanente"

fun ephemeralCancelButtonText(): String = "Cancelar"

fun ephemeralLockConflictErrorMessage(): String =
    "A validade da nota deve ser posterior ao término do lacre temporal."

fun neverReturnDialogExplanation(): String =
    "A nota continuará no Arquivo e poderá ser lida, editada ou excluída. " +
        "O Fio apenas deixará de escolhê-la para voltar. Esta opção não pode ser desfeita nesta versão."

fun neverReturnConfirmText(): String = "Não devolver"

fun neverReturnDismissText(): String = "Cancelar"

fun onboardingDialogTestTag(): String = "fio-onboarding-dialog"

fun onboardingFirstNameTestTag(): String = "fio-onboarding-firstname"

fun onboardingLastNameTestTag(): String = "fio-onboarding-lastname"

fun onboardingEmailTestTag(): String = "fio-onboarding-email"

fun onboardingErrorTestTag(): String = "fio-onboarding-error"

fun onboardingSubmitButtonTestTag(): String = "fio-onboarding-submit-button"

fun onboardingDismissButtonTestTag(): String = "fio-onboarding-dismiss-button"

fun onboardingFirstNameLabel(): String = "Nome"

fun onboardingLastNameLabel(): String = "Sobrenome"

fun onboardingEmailLabel(): String = "Email"

fun firstSaveConfirmationCopy(): String = "Guardado. O tempo cuida do resto."

fun standardSaveConfirmationCopy(): String = "Guardado."

fun temporalLockDialogTitle(): String = "Lacrar no tempo"

fun temporalLockDialogExplanation(): String =
    "Ao lacrar, você não poderá abrir esta nota nem ler seu conteúdo até a data definida."

fun temporalLockPresetSectionLabel(): String = "Duração do lacre:"

fun temporalLockConfirmButtonText(): String = "Confirmar lacre"

fun temporalLockRemoveButtonText(): String = "Remover lacre"

fun temporalLockCancelButtonText(): String = "Cancelar"

fun temporalLockExpirationConflictErrorMessage(): String =
    "O lacre deve terminar antes da expiração da nota efêmera."

fun temporalLockFutureDateErrorMessage(): String =
    "O lacre exige uma data futura."

fun temporalLockPickerHeadlineTitle(): String = "Escolher data do lacre"

fun temporalLockPickerEmptyPlaceholder(): String = "Escolha um dia"

fun temporalLockSummaryLabel(formattedDate: String): String = "Abre em: $formattedDate"

fun ephemeralSummaryLabel(formattedDate: String): String = "Expira em: $formattedDate"

fun temporalLockDialogTestTag(): String = "fio-temporal-lock-dialog"

fun temporalLockPickerConfirmTestTag(): String = "fio-lock-picker-confirm"

fun temporalLockPickerCancelTestTag(): String = "fio-lock-picker-cancel"

fun temporalLockDatePickerHeadlineTestTag(): String = "fio-lock-date-picker-headline"

fun temporalLockChipTestTag(days: Long): String = "fio-lock-chip-$days"

fun temporalLockCustomDateButtonTestTag(): String = "fio-lock-custom-date-button"

fun temporalLockSummaryTextTestTag(): String = "fio-lock-summary-text"

fun temporalLockConfirmButtonTestTag(): String = "fio-lock-confirm-button"

fun temporalLockRemoveButtonTestTag(): String = "fio-lock-remove-button"

fun temporalLockCancelButtonTestTag(): String = "fio-lock-cancel-button"

fun ephemeralDialogTestTag(): String = "fio-ephemeral-dialog"

fun ephemeralChipTestTag(days: Long): String = "fio-ephemeral-chip-$days"

fun ephemeralSummaryTextTestTag(): String = "fio-ephemeral-summary-text"

fun ephemeralErrorNoticeTestTag(): String = "fio-ephemeral-error-notice"

fun ephemeralConfirmButtonTestTag(): String = "fio-ephemeral-confirm-button"

fun ephemeralRemoveButtonTestTag(): String = "fio-ephemeral-remove-button"

fun ephemeralCancelButtonTestTag(): String = "fio-ephemeral-cancel-button"



