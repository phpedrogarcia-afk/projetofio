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
        modifier = modifier.fillMaxSize().testTag(returnScreenTestTag()),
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
                    returnScreenTitleText(),
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier
                        .testTag(returnTitleTestTag())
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
                        .testTag(returnDateTestTag())
                        .semantics {
                            contentDescription = returnDateDescription(displayDate(entry))
                        },
                )
                SelectionContainer {
                    Text(
                        entry.content,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.testTag(returnContentTestTag()),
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
                        .testTag(returnCloseButtonTestTag())
                        .semantics {
                            contentDescription = returnCloseButtonDescription()
                        },
                    shape = RoundedCornerShape(FioRadius.lg),
                ) { Text(returnCloseButtonText()) }

                TextButton(
                    onClick = { confirmNeverReturn = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag(returnNeverButtonTestTag())
                        .semantics {
                            contentDescription = neverReturnButtonDescription()
                        },
                ) { Text(neverReturnButtonText()) }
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
        modifier = Modifier.testTag(returnNeverDialogTestTag()),
        onDismissRequest = onDismiss,
        title = {
            Text(
                neverReturnDialogTitleText(),
                modifier = Modifier.semantics {
                    heading()
                    contentDescription = neverReturnDialogTitleDescription()
                },
            )
        },
        text = {
            Text(neverReturnDialogExplanation())
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag(returnNeverConfirmTestTag())
                    .semantics {
                        contentDescription = neverReturnConfirmDescription()
                    },
            ) { Text(neverReturnConfirmText()) }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag(returnNeverCancelTestTag())
                    .semantics {
                        contentDescription = neverReturnDismissDescription()
                    },
            ) { Text(neverReturnDismissText()) }
        },
    )
}
