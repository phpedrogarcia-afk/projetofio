package com.projetofio.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.projetofio.app.domain.Entry
import com.projetofio.app.ui.theme.FioDisplayDate
import com.projetofio.app.ui.theme.FioRadius
import com.projetofio.app.ui.theme.FioSpace
import com.projetofio.app.ui.theme.fioScreenContainerColor

@Composable
internal fun ReturnScreen(
    entry: Entry,
    onClose: () -> Unit,
    onNeverReturn: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var confirmNeverReturn by remember(entry.id) { mutableStateOf(false) }
    BackHandler(onBack = onClose)
    val scrollState = rememberScrollState()

    Surface(
        modifier = modifier.fillMaxSize().testTag("fio-return-screen"),
        color = fioScreenContainerColor(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = FioSpace.s6, vertical = FioSpace.s8),
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(scrollState),
                verticalArrangement = Arrangement.spacedBy(FioSpace.s4),
            ) {
                Text(
                    "Uma palavra sua voltou",
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier
                        .testTag("fio-return-title")
                        .semantics {
                            heading()
                            contentDescription = returnScreenTitleDescription()
                        },
                )
                Text(
                    displayDate(entry),
                    style = FioDisplayDate,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .testTag("fio-return-date")
                        .semantics {
                            contentDescription = returnDateDescription(displayDate(entry))
                        },
                )
                SelectionContainer {
                    Text(
                        entry.content,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.testTag("fio-return-content"),
                    )
                }
            }

            Spacer(Modifier.height(FioSpace.s4))

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(FioSpace.s2),
            ) {
                Button(
                    onClick = onClose,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("fio-return-close-button")
                        .semantics {
                            contentDescription = returnCloseButtonDescription()
                        },
                    shape = RoundedCornerShape(FioRadius.lg),
                ) { Text("Fechar") }

                TextButton(
                    onClick = { confirmNeverReturn = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("fio-return-never-button")
                        .semantics {
                            contentDescription = neverReturnButtonDescription()
                        },
                ) { Text("Não devolver esta nota novamente") }
            }
        }
    }

    if (confirmNeverReturn) {
        NeverReturnConfirmDialog(
            onConfirm = {
                confirmNeverReturn = false
                onNeverReturn()
            },
            onDismiss = { confirmNeverReturn = false },
        )
    }
}

@Composable
internal fun NeverReturnConfirmDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        modifier = Modifier.testTag("fio-return-never-dialog"),
        onDismissRequest = onDismiss,
        title = {
            Text(
                "Não devolver esta nota novamente?",
                modifier = Modifier.semantics {
                    heading()
                    contentDescription = neverReturnDialogTitleDescription()
                },
            )
        },
        text = {
            Text(
                "A nota continuará no Arquivo e poderá ser lida, editada ou excluída. " +
                    "O Fio apenas deixará de escolhê-la para voltar. Esta opção não pode ser desfeita nesta versão.",
            )
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("fio-return-never-confirm")
                    .semantics {
                        contentDescription = neverReturnConfirmDescription()
                    },
            ) { Text("Não devolver") }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("fio-return-never-cancel")
                    .semantics {
                        contentDescription = neverReturnDismissDescription()
                    },
            ) { Text("Cancelar") }
        },
    )
}
