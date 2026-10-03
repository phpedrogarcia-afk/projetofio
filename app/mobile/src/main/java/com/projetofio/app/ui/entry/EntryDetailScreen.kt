package com.projetofio.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.projetofio.app.domain.Entry
import com.projetofio.app.domain.EntryObservation
import com.projetofio.app.ui.theme.FioSpace
import com.projetofio.app.ui.theme.fioScreenContainerColor
import com.projetofio.app.ui.theme.FioThemeContext
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.ZoneId
import java.util.Locale
import kotlinx.coroutines.launch

@Composable
internal fun NoteScreen(
    entry: Entry,
    onBack: () -> Unit,
    onReedit: (String) -> Unit = {},
    contentPadding: PaddingValues = PaddingValues(),
    onEdit: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
    onToggleFavorite: (() -> Unit)? = null,
    onTogglePinned: (() -> Unit)? = null,
    onLock: ((java.time.Instant) -> Unit)? = null,
    observations: List<com.projetofio.app.domain.EntryObservation> = emptyList(),
    onAddObservation: ((String) -> Unit)? = null,
) {
    BackHandler(onBack = onBack)
    val cosmic = FioThemeContext.current.isCosmic
    val clipboardManager = androidx.compose.ui.platform.LocalClipboardManager.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    var showLockDialog by remember { mutableStateOf(false) }
    var observationText by remember { mutableStateOf("") }

    Box(modifier = Modifier.fillMaxSize()) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPadding)
                .testTag(noteScreenTestTag()),
            color = if (cosmic) MaterialTheme.colorScheme.background.copy(alpha = .84f) else fioScreenContainerColor(),
        ) {
            Column(
                modifier = Modifier
                    .padding(horizontal = FioSpace.s5, vertical = FioSpace.s4)
                    .verticalScroll(rememberScrollState()),
            ) {
                // Navigation & Action Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "←",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .clickable(
                                role = Role.Button,
                                onClick = onBack,
                            )
                            .heightIn(min = 48.dp)
                            .widthIn(min = 48.dp)
                            .padding(12.dp)
                            .testTag(noteBackButtonTestTag())
                            .semantics { contentDescription = noteBackButtonDescription() },
                    )
                    Spacer(Modifier.weight(1f))

                    if (onToggleFavorite != null) {
                        Text(
                            text = if (entry.isFavorite) "★" else "☆",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (entry.isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .clickable(
                                    role = Role.Button,
                                    onClick = onToggleFavorite,
                                )
                                .heightIn(min = 48.dp)
                                .widthIn(min = 48.dp)
                                .padding(12.dp)
                                .testTag(noteFavoriteButtonTestTag())
                                .semantics {
                                    contentDescription = noteFavoriteButtonDescription(entry.isFavorite)
                                },
                        )
                    }

                    if (onTogglePinned != null) {
                        Text(
                            text = "📌",
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (entry.isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier
                                .clickable(
                                    role = Role.Button,
                                    onClick = onTogglePinned,
                                )
                                .heightIn(min = 48.dp)
                                .widthIn(min = 48.dp)
                                .padding(12.dp)
                                .testTag(notePinButtonTestTag())
                                .semantics {
                                    contentDescription = notePinnedButtonDescription(entry.isPinned)
                                },
                        )
                    }

                    if (!entry.isLocked()) {
                        TextButton(
                            onClick = {
                                clipboardManager.setText(androidx.compose.ui.text.AnnotatedString(entry.content))
                                coroutineScope.launch {
                                    snackbarHostState.showSnackbar(
                                        message = noteCopiedSnackbarMessage(),
                                        duration = SnackbarDuration.Short,
                                    )
                                }
                            },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag(noteCopyButtonTestTag())
                                .semantics {
                                    contentDescription = noteCopyButtonDescription()
                                },
                        ) {
                            Text(noteCopyButtonText(), style = MaterialTheme.typography.labelLarge)
                        }

                        if (onEdit != null) {
                            TextButton(
                                onClick = onEdit,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag(noteEditButtonTestTag())
                                    .semantics {
                                        contentDescription = noteEditButtonDescription()
                                    },
                            ) {
                                Text(noteEditButtonText(), style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }

                Spacer(Modifier.height(FioSpace.s4))

                // Locked state representation vs Open reading
                if (entry.isLocked()) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = FioSpace.s5)
                            .testTag(noteLockCardTestTag()),
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Column(
                            modifier = Modifier.padding(FioSpace.s5),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = "🔒",
                                style = MaterialTheme.typography.headlineMedium,
                                modifier = Modifier.padding(bottom = FioSpace.s3),
                            )
                            Text(
                                text = noteLockedCardTitle(),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.semantics { heading() },
                            )
                            Text(
                                text = noteLockedCardOpensAtLabel(formatInstant(entry.lockedUntil, entry.originalTimeZone)),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = FioSpace.s1, bottom = FioSpace.s3),
                            )
                            Text(
                                text = noteLockedCardExplanation(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            )
                        }
                    }
                } else {
                    SelectionContainer {
                        Column {
                            Text(
                                text = noteDate(entry),
                                style = if (cosmic) MaterialTheme.typography.titleMedium else MaterialTheme.typography.labelLarge,
                                color = if (cosmic) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.testTag(noteDateTestTag()),
                            )
                            Text(
                                text = noteRelativeDate(entry),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier
                                    .padding(top = FioSpace.s1)
                                    .testTag(noteRelativeDateTestTag()),
                            )
                            Spacer(Modifier.height(FioSpace.s6))
                            val paragraphs = entry.content.split("\n\n", limit = 2)
                            if (cosmic && paragraphs.isNotEmpty()) {
                                Text(
                                    text = paragraphs[0],
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        color = MaterialTheme.colorScheme.onBackground,
                                    ),
                                    modifier = Modifier.testTag(noteContentTestTag()),
                                )
                                if (paragraphs.size > 1) {
                                    Spacer(Modifier.height(FioSpace.s4))
                                    Text(
                                        text = paragraphs[1],
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.90f),
                                    )
                                }
                            } else {
                                Text(
                                    text = entry.content,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    modifier = Modifier.testTag(noteContentTestTag()),
                                )
                            }
                        }
                    }

                    // Observations Layer (Separate from original autobiographical text)
                    Spacer(Modifier.height(FioSpace.s6))
                    Text(
                        text = observationsHeaderTitle(),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .testTag(noteObservationsTitleTestTag())
                            .semantics { heading() },
                    )
                    Text(
                        text = observationsHeaderSubtitle(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = FioSpace.s3),
                    )

                    if (observations.isEmpty()) {
                        Text(
                            text = observationsEmptyStateText(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        )
                    } else {
                        sortObservationsChronologically(observations).forEach { obs ->
                            val dateFormatted = formatInstant(obs.createdAt, entry.originalTimeZone)
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = FioSpace.s2)
                                    .testTag("fio-note-observation-${obs.id}")
                                    .semantics(mergeDescendants = true) {
                                        contentDescription = observationTimelineItemDescription(dateFormatted, obs.content)
                                    },
                                shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                border = androidx.compose.foundation.BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                            ) {
                                Column(modifier = Modifier.padding(FioSpace.s3)) {
                                    Text(
                                        text = observationDateLabel(dateFormatted),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.tertiary,
                                    )
                                    Spacer(Modifier.height(FioSpace.s1))
                                    Text(
                                        text = obs.content,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }

                    // Add observation field
                    if (onAddObservation != null) {
                        Spacer(Modifier.height(FioSpace.s3))
                        OutlinedTextField(
                            value = observationText,
                            onValueChange = { observationText = it },
                            placeholder = { Text(observationFieldPlaceholder(), style = MaterialTheme.typography.bodySmall) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag(noteObservationFieldTestTag())
                                .semantics {
                                    contentDescription = noteObservationFieldDescription()
                                },
                            minLines = 2,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = FioSpace.s2),
                            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.End,
                        ) {
                            TextButton(
                                onClick = {
                                    if (observationText.isNotBlank()) {
                                        onAddObservation(observationText.trim())
                                        observationText = ""
                                    }
                                },
                                enabled = observationText.isNotBlank(),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag(noteObservationSaveButtonTestTag())
                                    .semantics {
                                        contentDescription = noteObservationSaveDescription()
                                    },
                            ) {
                                Text(noteObservationSaveButtonText())
                            }
                        }
                    }

                    // Lock Option inside note
                    if (onLock != null && entry.lockedUntil == null) {
                        Spacer(Modifier.height(FioSpace.s5))
                        TextButton(
                            onClick = { showLockDialog = true },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag(noteLockButtonTestTag())
                                .semantics {
                                    contentDescription = noteLockTriggerButtonDescription()
                                },
                        ) {
                            Text(noteLockTriggerButtonText(), color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }

                Spacer(Modifier.height(FioSpace.s6))
                if (onDelete != null) {
                    Spacer(Modifier.height(FioSpace.s4))
                    TextButton(
                        onClick = onDelete,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag(noteDeleteButtonTestTag())
                            .semantics {
                                contentDescription = noteDeleteButtonDescription()
                            },
                    ) {
                        Text(noteDeleteButtonText(), color = MaterialTheme.colorScheme.error)
                    }
                }
                Spacer(Modifier.height(FioSpace.s5))
            }
        }

        androidx.compose.material3.SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(contentPadding)
                .padding(bottom = FioSpace.s4),
        )
    }

    if (showLockDialog && onLock != null) {
        LockEntryDialog(
            expiresAt = entry.expiresAt,
            onDismiss = { showLockDialog = false },
            onConfirm = { instant ->
                showLockDialog = false
                onLock(instant)
            },
        )
    }
}

@Composable
internal fun LockEntryDialog(
    expiresAt: java.time.Instant? = null,
    onDismiss: () -> Unit,
    onConfirm: (java.time.Instant) -> Unit,
) {
    TemporalLockDialog(
        current = null,
        expiresAt = expiresAt,
        onDismiss = onDismiss,
        onSelect = { instant ->
            if (instant != null) onConfirm(instant)
        },
    )
}

internal fun formatInstant(instant: java.time.Instant?, zoneName: String?): String {
    if (instant == null) return ""
    val zone = runCatching { ZoneId.of(zoneName ?: "UTC") }.getOrDefault(ZoneId.of("UTC"))
    val formatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(Locale.forLanguageTag("pt-BR"))
    return formatter.format(instant.atZone(zone).toLocalDate())
}

internal fun observationTimelineItemDescription(dateStr: String, content: String): String =
    "Observação registrada em $dateStr: $content"

internal fun sortObservationsChronologically(observations: List<EntryObservation>): List<EntryObservation> =
    observations.sortedBy { it.createdAt }

fun noteFavoriteButtonDescription(isFavorite: Boolean): String =
    if (isFavorite) "Desfavoritar" else "Favoritar"

fun notePinnedButtonDescription(isPinned: Boolean): String =
    if (isPinned) "Desafixar" else "Fixar no topo"

fun noteCopyButtonDescription(): String = "Copiar texto da entrada"

fun noteEditButtonDescription(): String = "Editar esta entrada"

fun noteLockTriggerButtonDescription(): String = "Lacrar esta lembrança no tempo"

fun noteDeleteButtonDescription(): String = "Excluir esta entrada"

fun noteObservationFieldDescription(): String = "Campo para adicionar uma nova observação à memória"

fun noteObservationSaveDescription(): String = "Guardar observação adicionada"

fun observationsHeaderTitle(): String = "Observações posteriores"

fun observationsHeaderSubtitle(): String = "Pensamentos adicionados depois, sem reescrever o texto original."

fun observationsEmptyStateText(): String = "Nenhuma observação ainda."

fun observationDateLabel(dateFormatted: String): String = "Observado em $dateFormatted"

fun observationFieldPlaceholder(): String = "Adicionar uma nova observação..."

fun noteBackButtonDescription(): String = "Voltar"

fun noteCopiedSnackbarMessage(): String = "Texto copiado"

fun noteCopyButtonText(): String = "Copiar"

fun noteEditButtonText(): String = "Editar"

fun noteLockedCardTitle(): String = "Lembrança lacrada"

fun noteLockedCardOpensAtLabel(formattedDate: String): String = "Abre em $formattedDate"

fun noteLockedCardExplanation(): String =
    "Esta nota foi lacrada voluntariamente no tempo. O conteúdo permanece totalmente protegido e inacessível até a data de desbloqueio."

fun noteObservationSaveButtonText(): String = "Guardar observação"

fun noteLockTriggerButtonText(): String = "🔒 Lacrar esta lembrança no tempo..."

fun noteDeleteButtonText(): String = "Excluir"

fun noteScreenTestTag(): String = "fio-note-screen"
fun noteBackButtonTestTag(): String = "fio-note-back-button"
fun noteFavoriteButtonTestTag(): String = "fio-note-favorite-button"
fun notePinButtonTestTag(): String = "fio-note-pin-button"
fun noteCopyButtonTestTag(): String = "fio-note-copy-button"
fun noteEditButtonTestTag(): String = "fio-note-edit-button"
fun noteLockCardTestTag(): String = "fio-note-lock-card"
fun noteDateTestTag(): String = "fio-note-date"
fun noteRelativeDateTestTag(): String = "fio-note-relative-date"
fun noteContentTestTag(): String = "fio-note-content"
fun noteObservationsTitleTestTag(): String = "fio-note-observations-title"
fun noteObservationFieldTestTag(): String = "fio-note-observation-field"
fun noteObservationSaveButtonTestTag(): String = "fio-note-observation-save-button"
fun noteLockButtonTestTag(): String = "fio-note-lock-button"
fun noteDeleteButtonTestTag(): String = "fio-note-delete-button"
fun editEntryDialogTestTag(): String = "fio-edit-entry-dialog"
fun editEntryFieldTestTag(): String = "fio-edit-entry-field"
fun editEntrySaveTestTag(): String = "fio-edit-entry-save"
fun editEntryCancelTestTag(): String = "fio-edit-entry-cancel"


internal fun formatNoteDate(createdAt: java.time.Instant, zoneName: String?): String {
    val zone = runCatching { ZoneId.of(zoneName ?: "UTC") }.getOrDefault(ZoneId.of("UTC"))
    val formatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG)
        .withLocale(Locale.forLanguageTag("pt-BR"))
    return formatter.format(createdAt.atZone(zone).toLocalDate())
}

internal fun calculateRelativeDate(
    createdAt: java.time.Instant,
    zoneName: String?,
    now: java.time.Instant = java.time.Instant.now(),
): String {
    val zone = runCatching { ZoneId.of(zoneName ?: "UTC") }.getOrDefault(ZoneId.of("UTC"))
    val createdDate = createdAt.atZone(zone).toLocalDate()
    val nowDate = now.atZone(zone).toLocalDate()
    val days = java.time.temporal.ChronoUnit.DAYS.between(createdDate, nowDate)
    return when {
        days <= 0 -> "hoje"
        days == 1L -> "ontem"
        days < 30 -> "há $days dias"
        days < 365 -> {
            val months = (days / 30).coerceAtLeast(1)
            if (months == 1L) "há 1 mês" else "há $months meses"
        }
        else -> {
            val years = (days / 365).coerceAtLeast(1)
            if (years == 1L) "há 1 ano" else "há $years anos"
        }
    }
}

private fun noteDate(entry: Entry): String =
    formatNoteDate(entry.originalCreatedAt, entry.originalTimeZone)

private fun noteRelativeDate(entry: Entry): String =
    calculateRelativeDate(entry.originalCreatedAt, entry.originalTimeZone)

@Composable
internal fun EditEntryDialog(entry: Entry, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var text by remember(entry.id) { mutableStateOf(entry.content) }
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag(editEntryDialogTestTag()),
        title = {
            Text(
                editEntryDialogTitle(),
                modifier = Modifier.semantics { heading() },
            )
        },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(editEntryFieldTestTag())
                    .semantics { contentDescription = editEntryFieldDescription() },
                minLines = 6,
            )
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(text) },
                enabled = text.isNotBlank(),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag(editEntrySaveTestTag())
                    .semantics { contentDescription = editEntrySaveDescription() },
            ) {
                Text(editEntrySaveButtonText())
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag(editEntryCancelTestTag())
                    .semantics { contentDescription = editEntryCancelDescription() },
            ) { Text(editEntryCancelButtonText()) }
        },
    )
}
