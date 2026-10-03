package com.projetofio.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.projetofio.app.ui.theme.FioRadius
import com.projetofio.app.ui.theme.FioSpace
import com.projetofio.app.ui.theme.fioScreenContainerColor

@Composable
fun PrivacyCover() {
    Surface(
        modifier = Modifier
            .fillMaxSize()
            .testTag(privacyCoverTestTag())
            .semantics(mergeDescendants = true) {
                contentDescription = privacyCoverContentDescription()
            },
        color = fioScreenContainerColor(),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text("Fio", style = MaterialTheme.typography.displayLarge, color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
fun LockedScreen(
    authenticationAvailable: Boolean,
    onUnlock: () -> Unit,
    onDisableUnavailableLock: () -> Unit,
) {
    var confirmDisable by remember { mutableStateOf(false) }
    if (confirmDisable) {
        AlertDialog(
            onDismissRequest = { confirmDisable = false },
            modifier = Modifier.testTag(lockedDisableDialogTestTag()),
            title = {
                Text(
                    lockedDisableDialogTitle(),
                    modifier = Modifier.semantics { heading() },
                )
            },
            text = { Text(lockedDisableDialogMessage()) },
            confirmButton = {
                TextButton(
                    onClick = { confirmDisable = false; onDisableUnavailableLock() },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag(lockedDisableConfirmTestTag())
                        .semantics { contentDescription = disableLockConfirmDescription() },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) { Text(lockedDisableConfirmText()) }
            },
            dismissButton = {
                TextButton(
                    onClick = { confirmDisable = false },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag(lockedDisableDismissTestTag())
                        .semantics { contentDescription = disableLockDismissDescription() },
                ) { Text(lockedDisableDismissText()) }
            },
        )
    }
    Surface(
        modifier = Modifier
            .fillMaxSize()
            .testTag(lockedScreenTestTag()),
        color = fioScreenContainerColor(),
    ) {
        Column(
            modifier = Modifier.padding(FioSpace.s6),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("Fio", style = MaterialTheme.typography.displayLarge, color = MaterialTheme.colorScheme.primary)
            Text(
                lockedScreenSubtitle(authenticationAvailable),
                modifier = Modifier
                    .padding(top = FioSpace.s4)
                    .semantics {
                        contentDescription = lockedScreenSubtitle(authenticationAvailable)
                    },
            )
            if (authenticationAvailable) {
                Button(
                    onClick = onUnlock,
                    modifier = Modifier
                        .padding(top = FioSpace.s4)
                        .heightIn(min = 48.dp)
                        .testTag(lockedUnlockButtonTestTag())
                        .semantics { contentDescription = lockedUnlockButtonDescription() },
                    shape = RoundedCornerShape(FioRadius.lg),
                ) { Text(lockedUnlockButtonText()) }
            } else {
                OutlinedButton(
                    onClick = { confirmDisable = true },
                    modifier = Modifier
                        .padding(top = FioSpace.s4)
                        .heightIn(min = 48.dp)
                        .testTag(lockedReviewButtonTestTag())
                        .semantics { contentDescription = lockedReviewButtonDescription() },
                    shape = RoundedCornerShape(FioRadius.lg),
                ) { Text(lockedReviewButtonText()) }
            }
        }
    }
}

@Composable
fun SafeOpenFailure() {
    Surface(
        modifier = Modifier
            .fillMaxSize()
            .testTag(safeOpenFailureTestTag()),
        color = fioScreenContainerColor(),
    ) {
        Column(
            modifier = Modifier
                .padding(FioSpace.s6)
                .semantics(mergeDescendants = true) {
                    contentDescription = "Fio. ${safeOpenFailureMessage()}"
                },
            verticalArrangement = Arrangement.Center,
        ) {
            Text("Fio", style = MaterialTheme.typography.displayLarge, color = MaterialTheme.colorScheme.primary)
            Text(
                safeOpenFailureMessage(),
                modifier = Modifier.padding(top = FioSpace.s4),
            )
        }
    }
}

internal fun privacyCoverContentDescription(): String =
    "Fio. Tela de proteção de privacidade."

internal fun lockedScreenSubtitle(authenticationAvailable: Boolean): String =
    if (authenticationAvailable) {
        "Protegido pelo bloqueio do seu aparelho."
    } else {
        "A autenticação do aparelho não está disponível."
    }

internal fun safeOpenFailureMessage(): String =
    "Os dados locais não puderam ser abertos com segurança. Nada foi apagado. Feche o Fio e tente novamente."

internal fun lockedDisableDialogTitle(): String =
    "Desativar o bloqueio do Fio?"

internal fun lockedDisableDialogMessage(): String =
    "A autenticação do Android não está disponível. O conteúdo continuará cifrado no armazenamento, mas o Fio abrirá sem esta barreira adicional."

internal fun lockedDisableConfirmText(): String =
    "Desativar e continuar"

internal fun lockedDisableDismissText(): String =
    "Manter bloqueado"

internal fun lockedUnlockButtonText(): String =
    "Abrir"

internal fun lockedUnlockButtonDescription(): String =
    "Desbloquear o Fio com a autenticação do aparelho"

internal fun lockedReviewButtonText(): String =
    "Rever bloqueio"

internal fun lockedReviewButtonDescription(): String =
    "Rever bloqueio do Fio"

internal fun privacyCoverTestTag(): String = "fio-privacy-cover"

internal fun lockedScreenTestTag(): String = "fio-locked-screen"

internal fun lockedUnlockButtonTestTag(): String = "fio-locked-unlock-button"

internal fun lockedReviewButtonTestTag(): String = "fio-locked-review-button"

internal fun lockedDisableDialogTestTag(): String = "fio-locked-disable-dialog"

internal fun lockedDisableConfirmTestTag(): String = "fio-locked-disable-confirm"

internal fun lockedDisableDismissTestTag(): String = "fio-locked-disable-dismiss"

internal fun safeOpenFailureTestTag(): String = "fio-safe-open-failure"



