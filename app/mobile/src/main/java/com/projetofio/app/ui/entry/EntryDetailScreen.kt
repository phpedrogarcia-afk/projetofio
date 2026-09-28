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
            modifier = Modifier.fillMaxSize().padding(contentPadding),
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
                            .clickable(onClick = onBack)
                            .heightIn(min = 48.dp)
                            .widthIn(min = 48.dp)
                            .padding(12.dp)
                            .semantics { contentDescription = "Voltar" },
                    )
                    Spacer(Modifier.weight(1f))

                    if (onToggleFavorite != null) {
                        Text(
                            text = if (entry.isFavorite) "★" else "☆",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (entry.isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .clickable(onClick = onToggleFavorite)
                                .heightIn(min = 48.dp)
                                .widthIn(min = 48.dp)
                                .padding(12.dp)
                                .semantics { contentDescription = if (entry.isFavorite) "Desfavoritar" else "Favoritar" },
                        )
                    }

                    if (onTogglePinned != null) {
                        Text(
                            text = "📌",
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (entry.isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier
                                .clickable(onClick = onTogglePinned)
                                .heightIn(min = 48.dp)
                                .widthIn(min = 48.dp)
                                .padding(12.dp)
                                .semantics { contentDescription = if (entry.isPinned) "Desafixar" else "Fixar no topo" },
                        )
                    }

                    if (!entry.isLocked()) {
                        TextButton(
                            onClick = {
                                clipboardManager.setText(androidx.compose.ui.text.AnnotatedString(entry.content))
                                coroutineScope.launch {
                                    snackbarHostState.showSnackbar(
                                        message = "Texto copiado",
                                        duration = SnackbarDuration.Short,
                                    )
                                }
                            },
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Text("Copiar", style = MaterialTheme.typography.labelLarge)
                        }

                        if (onEdit != null) {
                            TextButton(onClick = onEdit, modifier = Modifier.heightIn(min = 48.dp)) {
                                Text("Editar", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }


            Spacer(Modifier.height(FioSpace.s4))

            // Locked state representation vs Open reading
            if (entry.isLocked()) {
                Surface(
                    modifier = Modifier.fillMaxWidth().padding(vertical = FioSpace.s5),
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
                            text = "Lembrança lacrada",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = "Abre em ${formatInstant(entry.lockedUntil, entry.originalTimeZone)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = FioSpace.s1, bottom = FioSpace.s3),
                        )
                        Text(
                            text = "Esta nota foi lacrada voluntariamente no tempo. O conteúdo permanece totalmente protegido e inacessível até a data de desbloqueio.",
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
                        )
                        Text(
                            text = noteRelativeDate(entry),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.padding(top = FioSpace.s1),
                        )
                        Spacer(Modifier.height(FioSpace.s6))
                        val paragraphs = entry.content.split("\n\n", limit = 2)
                        if (cosmic && paragraphs.isNotEmpty()) {
                            Text(
                                text = paragraphs[0],
                                style = MaterialTheme.typography.titleMedium.copy(
                                    color = MaterialTheme.colorScheme.onBackground,
                                ),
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
                            )
                        }
                    }
                }

                // Observations Layer (Separate from original autobiographical text)
                Spacer(Modifier.height(FioSpace.s6))
                Text(
                    text = "Observações posteriores",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    text = "Pensamentos adicionados depois, sem reescrever o texto original.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = FioSpace.s3),
                )

                if (observations.isEmpty()) {
                    Text(
                        text = "Nenhuma observação ainda.",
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
                                .semantics(mergeDescendants = true) {
                                    contentDescription = observationTimelineItemDescription(dateFormatted, obs.content)
                                },
                            shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                            border = androidx.compose.foundation.BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                        ) {
                            Column(modifier = Modifier.padding(FioSpace.s3)) {
                                Text(
                                    text = "Observado em $dateFormatted",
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
                        placeholder = { Text("Adicionar uma nova observação...", style = MaterialTheme.typography.bodySmall) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .semantics {
                                contentDescription = "Campo para adicionar uma nova observação à memória"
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
                                .semantics {
                                    contentDescription = "Guardar observação adicionada"
                                },
                        ) {
                            Text("Guardar observação")
                        }
                    }
                }

                // Lock Option inside note
                if (onLock != null && entry.lockedUntil == null) {
                    Spacer(Modifier.height(FioSpace.s5))
                    TextButton(
                        onClick = { showLockDialog = true },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text("🔒 Lacrar esta lembrança no tempo...", color = MaterialTheme.colorScheme.primary)
                    }
                }
            }

            Spacer(Modifier.height(FioSpace.s6))
            if (onDelete != null) {
                Spacer(Modifier.height(FioSpace.s4))
                TextButton(
                    onClick = onDelete,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text("Excluir", color = MaterialTheme.colorScheme.error)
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
private fun LockEntryDialog(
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



private fun noteDate(entry: Entry): String {
    val zone = runCatching { ZoneId.of(entry.originalTimeZone ?: "UTC") }.getOrDefault(ZoneId.of("UTC"))
    val formatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG)
        .withLocale(Locale.forLanguageTag("pt-BR"))
    return formatter.format(entry.originalCreatedAt.atZone(zone).toLocalDate())
}

private fun noteRelativeDate(entry: Entry): String {
    val zone = runCatching { ZoneId.of(entry.originalTimeZone ?: "UTC") }.getOrDefault(ZoneId.of("UTC"))
    val days = java.time.temporal.ChronoUnit.DAYS.between(
        entry.originalCreatedAt.atZone(zone).toLocalDate(),
        java.time.LocalDate.now(zone),
    )
    return when {
        days <= 0 -> "hoje"
        days == 1L -> "ontem"
        days < 30 -> "há $days dias"
        days < 365 -> "há ${(days / 30).coerceAtLeast(1)} " + if (days / 30 == 1L) "mês" else "meses"
        else -> "há ${(days / 365).coerceAtLeast(1)} " + if (days / 365 == 1L) "ano" else "anos"
    }
}

@Composable
internal fun EditEntryDialog(entry: Entry, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var text by remember(entry.id) { mutableStateOf(entry.content) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                "Editar entrada",
                modifier = Modifier.semantics { heading() },
            )
        },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                modifier = Modifier
                    .fillMaxWidth()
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
                    .semantics { contentDescription = editEntrySaveDescription() },
            ) {
                Text("Guardar alterações")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .semantics { contentDescription = editEntryCancelDescription() },
            ) { Text("Cancelar") }
        },
    )
}

// ===========================================================================
// SETTINGS — a short map first, one understandable subject at a time.
// ===========================================================================
