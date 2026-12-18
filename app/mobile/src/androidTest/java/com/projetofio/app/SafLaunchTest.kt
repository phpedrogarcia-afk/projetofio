package com.projetofio.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.projetofio.app.application.ExportFormat
import com.projetofio.app.ui.exportButtonDescription
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SafLaunchTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun textExportPickerLaunchesWithoutCrashing() {
        composeRule.onNodeWithContentDescription("Abrir Ajustes").performClick()
        composeRule.onNodeWithText("Exportar uma cópia").performClick()
        composeRule.onNodeWithText("Exportar uma cópia").assertIsDisplayed()
        val appPackageName = composeRule.activity.packageName
        composeRule.onNodeWithText("Texto (.txt)").performClick()

        val uiAutomation = InstrumentationRegistry.getInstrumentation().uiAutomation
        composeRule.waitUntil(timeoutMillis = 15_000) {
            uiAutomation.rootInActiveWindow?.packageName?.toString()?.let { it != appPackageName } == true
        }
    }

    @Test
    fun markdownExportPickerLaunchesWithoutCrashing() {
        composeRule.onNodeWithContentDescription("Abrir Ajustes").performClick()
        composeRule.onNodeWithText("Exportar uma cópia").performClick()
        composeRule.onNodeWithText("Exportar uma cópia").assertIsDisplayed()
        val appPackageName = composeRule.activity.packageName
        composeRule.onNodeWithText("Markdown (.md)").performClick()

        val uiAutomation = InstrumentationRegistry.getInstrumentation().uiAutomation
        composeRule.waitUntil(timeoutMillis = 15_000) {
            uiAutomation.rootInActiveWindow?.packageName?.toString()?.let { it != appPackageName } == true
        }
    }

    @Test
    fun importFilePickerLaunchesWithoutCrashing() {
        org.junit.Assume.assumeTrue(
            "Local Import UI is gated to validation builds (ADR-039)",
            BuildConfig.LOCAL_IMPORT_ENGINEERING_ENABLED,
        )
        composeRule.onNodeWithContentDescription("Abrir Ajustes").performClick()
        composeRule.onNodeWithText("Importar notas").performClick()
        composeRule.onNodeWithText("Importar notas").assertIsDisplayed()
        val appPackageName = composeRule.activity.packageName
        composeRule.onNodeWithText("Escolher arquivo").performClick()

        val uiAutomation = InstrumentationRegistry.getInstrumentation().uiAutomation
        composeRule.waitUntil(timeoutMillis = 15_000) {
            uiAutomation.rootInActiveWindow?.packageName?.toString()?.let { it != appPackageName } == true
        }
    }

    @Test
    fun exportPageNavigationAndEthicalNoticeContracts() {
        composeRule.onNodeWithContentDescription("Abrir Ajustes").performClick()
        composeRule.onNodeWithText("Exportar uma cópia").performClick()
        composeRule.onNodeWithContentDescription("Tela Exportar uma cópia").assertIsDisplayed()
        composeRule.onNodeWithText(
            "A cópia ficará no local que você escolher e não terá a proteção do Fio. O conteúdo não é enviado para nós.",
        ).assertIsDisplayed()
        composeRule.onNodeWithTag("fio-export-txt").assertIsDisplayed()
        composeRule.onNodeWithTag("fio-export-md").assertIsDisplayed()

        composeRule.onNodeWithTag("fio-settings-back-button").performClick()
        composeRule.onNodeWithText("Exportar uma cópia").assertIsDisplayed()
    }

    @Test
    fun importPageNavigationAndIntegrityNoticeContracts() {
        org.junit.Assume.assumeTrue(
            "Local Import UI is gated to validation builds (ADR-039)",
            BuildConfig.LOCAL_IMPORT_ENGINEERING_ENABLED,
        )
        composeRule.onNodeWithContentDescription("Abrir Ajustes").performClick()
        composeRule.onNodeWithText("Importar notas").performClick()
        composeRule.onNodeWithContentDescription("Tela Importar notas").assertIsDisplayed()
        composeRule.onNodeWithText(
            "Traga notas de um arquivo TXT ou Markdown. O Fio mostra uma prévia antes de guardar qualquer coisa.",
        ).assertIsDisplayed()
        composeRule.onNodeWithTag("fio-import-select-file-button").assertIsDisplayed()

        composeRule.onNodeWithTag("fio-settings-back-button").performClick()
        composeRule.onNodeWithText("Importar notas").assertIsDisplayed()
    }

    @Test
    fun exportFormatButtonsExposeExplicitA11yDescriptions() {
        composeRule.onNodeWithContentDescription("Abrir Ajustes").performClick()
        composeRule.onNodeWithText("Exportar uma cópia").performClick()

        val expectedTxt = exportButtonDescription(ExportFormat.PLAIN_TEXT)
        val expectedMd = exportButtonDescription(ExportFormat.MARKDOWN)

        composeRule.onNodeWithContentDescription(expectedTxt).assertIsDisplayed()
        composeRule.onNodeWithContentDescription(expectedMd).assertIsDisplayed()

        composeRule.onNodeWithTag("fio-settings-back-button").performClick()
    }
}
