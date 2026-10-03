package com.projetofio.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.projetofio.app.ui.theme.FioSpace
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TemporalLockDialog(
    current: Instant? = null,
    expiresAt: Instant? = null,
    onDismiss: () -> Unit,
    onSelect: (Instant?) -> Unit,
    zoneId: ZoneId = ZoneId.systemDefault(),
    today: LocalDate = LocalDate.now(zoneId),
) {
    var selectedDaysAhead by remember { mutableStateOf<Long?>(30L) }
    var customDate by remember { mutableStateOf<LocalDate?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }

    val chosenDate = customDate ?: calculatePresetLockDate(today, selectedDaysAhead ?: 30L)
    val formatter = DateTimeFormatter.ofPattern("d 'de' MMMM 'de' yyyy", Locale.forLanguageTag("pt-BR"))
    val chosenInstant = calculateLockInstant(chosenDate, zoneId)
    val isBeforeExpiration = validateTemporalLockAgainstExpiration(chosenInstant, expiresAt)
    val isFuture = isLockDateValid(chosenDate, today, expiresAt, zoneId)

    if (showDatePicker) {
        val initialDate = customDate ?: calculatePresetLockDate(today, 30L)
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = datePickerMillis(initialDate),
        )
        val selectedPickerDate = datePickerState.selectedDateMillis?.let(::datePickerDate)
        val selectedPickerInstant = selectedPickerDate?.let { calculateLockInstant(it, zoneId) }
        val isPickerBeforeExpiration = expiresAt == null || (selectedPickerInstant != null && validateTemporalLockAgainstExpiration(selectedPickerInstant, expiresAt))
        val isPickerDateFuture = selectedPickerDate != null && isLockDateValid(selectedPickerDate, today, expiresAt, zoneId)

        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        selectedPickerDate?.let { date ->
                            if (date.isAfter(today)) {
                                customDate = date
                                selectedDaysAhead = null
                            }
                        }
                        showDatePicker = false
                    },
                    enabled = isPickerDateFuture,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag(temporalLockPickerConfirmTestTag())
                        .semantics {
                            contentDescription = temporalLockDatePickerConfirmDescription(selectedPickerDate != null)
                        },
                ) {
                    Text("Escolher")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDatePicker = false },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag(temporalLockPickerCancelTestTag())
                        .semantics {
                            contentDescription = temporalLockDatePickerCancelDescription()
                        },
                ) {
                    Text("Cancelar")
                }
            },
        ) {
            Column {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .padding(horizontal = FioSpace.s5, vertical = FioSpace.s4),
                ) {
                    Text(
                        temporalLockPickerHeadlineTitle(),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        selectedPickerDate?.format(formatter) ?: temporalLockPickerEmptyPlaceholder(),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .padding(top = FioSpace.s1)
                            .testTag(temporalLockDatePickerHeadlineTestTag()),
                    )
                    if (selectedPickerDate != null && selectedPickerDate?.isAfter(today) == false) {
                        Text(
                            temporalLockFutureDateErrorMessage(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(top = FioSpace.s1),
                        )
                    } else if (selectedPickerDate != null && !isPickerBeforeExpiration) {
                        Text(
                            temporalLockExpirationConflictErrorMessage(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(top = FioSpace.s1),
                        )
                    }
                }
                DatePicker(
                    state = datePickerState,
                    showModeToggle = false,
                    title = null,
                    headline = null,
                )
            }
        }
    }

    AlertDialog(
        modifier = Modifier.testTag(temporalLockDialogTestTag()),
        onDismissRequest = onDismiss,
        title = {
            Text(
                temporalLockDialogTitle(),
                modifier = Modifier.semantics { heading() },
            )
        },
        text = {
            Column {
                Text(
                    text = temporalLockDialogExplanation(),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(Modifier.height(FioSpace.s4))
                Text(
                    text = temporalLockPresetSectionLabel(),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.height(FioSpace.s2))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    listOf(
                        Triple(7L, "1 sem", temporalLockPresetDescription("1 semana")),
                        Triple(30L, "1 mês", temporalLockPresetDescription("1 mês")),
                        Triple(90L, "3 meses", temporalLockPresetDescription("3 meses")),
                        Triple(365L, "1 ano", temporalLockPresetDescription("1 ano")),
                    ).forEach { (days, label, description) ->
                        FilterChip(
                            selected = selectedDaysAhead == days,
                            onClick = {
                                selectedDaysAhead = days
                                customDate = null
                            },
                            label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag(temporalLockChipTestTag(days))
                                .semantics {
                                    contentDescription = description
                                },
                        )
                    }
                }
                Spacer(Modifier.height(FioSpace.s2))
                OutlinedButton(
                    onClick = { showDatePicker = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag(temporalLockCustomDateButtonTestTag())
                        .semantics {
                            contentDescription = temporalLockCustomDateDescription(customDate?.format(formatter))
                        },
                ) {
                    Text(
                        if (customDate != null) "Data escolhida: ${customDate!!.format(formatter)}" else "Escolher outra data...",
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
                Spacer(Modifier.height(FioSpace.s3))
                Text(
                    text = temporalLockSummaryLabel(chosenDate.format(formatter)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier
                        .testTag(temporalLockSummaryTextTestTag())
                        .semantics {
                            contentDescription = "Lacre abrirá em: ${chosenDate.format(formatter)}"
                        },
                )
                if (expiresAt != null && !isBeforeExpiration) {
                    Spacer(Modifier.height(FioSpace.s2))
                    Text(
                        text = temporalLockExpirationConflictErrorMessage(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val instant = calculateLockInstant(chosenDate, zoneId)
                    onSelect(instant)
                },
                enabled = isFuture,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag(temporalLockConfirmButtonTestTag())
                    .semantics {
                        contentDescription = temporalLockConfirmDescription(chosenDate.format(formatter))
                    },
            ) {
                Text(temporalLockConfirmButtonText())
            }
        },
        dismissButton = {
            Row {
                if (current != null) {
                    TextButton(
                        onClick = { onSelect(null) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag(temporalLockRemoveButtonTestTag())
                            .semantics { contentDescription = temporalLockRemoveDescription() },
                    ) { Text(temporalLockRemoveButtonText()) }
                }
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag(temporalLockCancelButtonTestTag())
                        .semantics { contentDescription = temporalLockCancelDescription() },
                ) { Text(temporalLockCancelButtonText()) }
            }
        },
    )
}

/**
 * Validates cross-constraint: a temporal lock must unlock BEFORE the ephemeral expiration of the note.
 * Prevents paradoxical memories that cannot be opened before their destruction.
 */
internal fun validateTemporalLockAgainstExpiration(lockInstant: Instant, expiresAt: Instant?): Boolean =
    expiresAt == null || lockInstant.isBefore(expiresAt)

internal fun calculateLockInstant(date: LocalDate, zoneId: ZoneId): Instant =
    date.atStartOfDay(zoneId).toInstant()

internal fun formatLockDate(date: LocalDate, locale: Locale = Locale.forLanguageTag("pt-BR")): String =
    DateTimeFormatter.ofPattern("d 'de' MMMM 'de' yyyy", locale).format(date)

internal fun isLockDateValid(
    chosenDate: LocalDate,
    today: LocalDate,
    expiresAt: Instant?,
    zoneId: ZoneId,
): Boolean {
    if (!chosenDate.isAfter(today)) return false
    val instant = calculateLockInstant(chosenDate, zoneId)
    return validateTemporalLockAgainstExpiration(instant, expiresAt)
}

internal fun calculatePresetLockDate(today: LocalDate, daysAhead: Long): LocalDate =
    today.plusDays(daysAhead)
