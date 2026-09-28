package com.projetofio.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TemporalLockAndCopyTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private val createdContents = mutableSetOf<String>()

    @After
    fun cleanup() = runBlocking {
        val application = ApplicationProvider.getApplicationContext<FioApplication>()
        val service = application.graph.service
        service.observeActiveEntries().first()
            .filter { it.content in createdContents }
            .forEach { entry ->
                service.moveToRecentlyDeleted(entry.id)
                service.permanentlyDelete(entry.id)
            }
        service.observeDeletedEntries().first()
            .filter { it.content in createdContents }
            .forEach { service.permanentlyDelete(it.id) }
        service.autosaveDraft(" ")
    }

    @Test
    fun copyActionInDetailShowsSnackbarFeedback() {
        val text = "Nota para teste de copia ${System.nanoTime()}"
        createdContents += text

        composeRule.onNode(hasSetTextAction()).performTextInput(text)
        composeRule.onNodeWithContentDescription("Guardar lembrança").performClick()
        composeRule.onNodeWithContentDescription("Abrir Arquivo").performClick()

        composeRule.onNodeWithContentDescription(text, substring = true).performClick()
        composeRule.onNodeWithText("Copiar").assertIsDisplayed().performClick()

        composeRule.onNodeWithText("Texto copiado").assertIsDisplayed()
    }

    @Test
    fun temporalLockDialogAllowsChoosingCustomDate() {
        composeRule.onNodeWithText("🔒 Lacrar...").performClick()
        composeRule.onNodeWithText("Lacrar no tempo").assertIsDisplayed()
        composeRule.onNodeWithText("Escolher outra data...").assertIsDisplayed().performClick()

        composeRule.onNodeWithTag("fio-lock-date-picker-headline").assertIsDisplayed()
        composeRule.onAllNodesWithText("Cancelar").onLast().performClick()
        composeRule.onNodeWithText("Cancelar").performClick()
    }

    @Test
    fun saveNoteWithTemporalLockHidesContentInArchiveAndDetail() {
        val secretText = "Segredo confidencial lacrado desde o início ${System.nanoTime()}"
        createdContents += secretText

        // 1. Configurar lacre temporal na tela inicial
        composeRule.onNodeWithTag("fio-lock-trigger").performClick()
        composeRule.onNodeWithTag("fio-lock-chip-30").performClick()
        composeRule.onNodeWithTag("fio-lock-confirm-button").performClick()

        // 2. Escrever e salvar a nota confidencial
        composeRule.onNode(hasSetTextAction()).performTextInput(secretText)
        composeRule.onNodeWithContentDescription("Guardar lembrança").performClick()

        // 3. Abrir o Arquivo
        composeRule.onNodeWithContentDescription("Abrir Arquivo").performClick()

        // 4. Confirmar que o texto secreto NÃO vaza no Arquivo (Invariante I-12)
        composeRule.onNodeWithText(secretText).assertDoesNotExist()

        // 5. Localizar o card de lembrança lacrada no Arquivo
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule
                .onAllNodesWithContentDescription("Lembrança lacrada", substring = true)
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        composeRule
            .onNodeWithContentDescription("Lembrança lacrada", substring = true)
            .performClick()

        // 6. Verificar que a tela de leitura oculta o texto e desabilita copiar/editar
        composeRule.onNodeWithTag("fio-note-lock-card").assertIsDisplayed()
        composeRule.onNodeWithText("Lembrança lacrada").assertIsDisplayed()
        composeRule.onNodeWithText(secretText).assertDoesNotExist()
        composeRule.onNodeWithTag("fio-note-copy-button").assertDoesNotExist()
        composeRule.onNodeWithTag("fio-note-edit-button").assertDoesNotExist()
    }

    @Test
    fun lockExistingNoteFromDetailScreenHidesContentAndDisablesActions() {
        val noteText = "Nota comum que será bloqueada ${System.nanoTime()}"
        createdContents += noteText

        // 1. Salvar nota comum sem lacre inicial
        composeRule.onNode(hasSetTextAction()).performTextInput(noteText)
        composeRule.onNodeWithContentDescription("Guardar lembrança").performClick()

        // 2. Abrir o Arquivo e acessar a nota
        composeRule.onNodeWithContentDescription("Abrir Arquivo").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule
                .onAllNodesWithContentDescription(noteText, substring = true)
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        composeRule
            .onNodeWithContentDescription(noteText, substring = true)
            .performClick()

        // 3. Confirmar que o conteúdo e os botões de ação estão normais antes do lacre
        composeRule.onNodeWithText(noteText).assertIsDisplayed()
        composeRule.onNodeWithTag("fio-note-copy-button").assertIsDisplayed()
        composeRule.onNodeWithTag("fio-note-edit-button").assertIsDisplayed()

        // 4. Acionar o lacre temporal a partir da tela de leitura
        composeRule.onNodeWithTag("fio-note-lock-button")
            .performScrollTo()
            .performClick()

        // 5. Selecionar duração no diálogo e confirmar
        composeRule.onNodeWithTag("fio-lock-chip-30").performClick()
        composeRule.onNodeWithTag("fio-lock-confirm-button").performClick()

        // 6. Validar que o conteúdo confidencial é imediatamente ocultado e ações bloqueadas
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule
                .onAllNodesWithTag("fio-note-lock-card")
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        composeRule.onNodeWithTag("fio-note-lock-card").assertIsDisplayed()
        composeRule.onNodeWithText("Lembrança lacrada").assertIsDisplayed()
        composeRule.onNodeWithText(noteText).assertDoesNotExist()
        composeRule.onNodeWithTag("fio-note-copy-button").assertDoesNotExist()
        composeRule.onNodeWithTag("fio-note-edit-button").assertDoesNotExist()
    }
}

