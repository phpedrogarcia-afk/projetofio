package com.projetofio.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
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
}
