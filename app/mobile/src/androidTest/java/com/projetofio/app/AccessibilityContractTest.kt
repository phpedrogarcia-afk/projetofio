package com.projetofio.app

import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AccessibilityContractTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun primaryNavigationAndSaveRespectMinimumTouchTarget() {
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Fio").fetchSemanticsNodes().isNotEmpty()
        }

        listOf("Abrir Início", "Abrir Arquivo", "Abrir Você", "Abrir Ajustes").forEach { description ->
            composeRule
                .onNodeWithContentDescription(description)
                .assertWidthIsAtLeast(48.dp)
                .assertHeightIsAtLeast(48.dp)
        }
        composeRule
            .onNodeWithContentDescription("Guardar lembrança")
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun primaryDestinationsAreAlwaysOneTapAway() {
        composeRule.onNodeWithContentDescription("Tela Início").assertIsDisplayed()

        composeRule.onNodeWithContentDescription("Abrir Arquivo").performClick()
        composeRule.onNodeWithContentDescription("Tela Arquivo").assertIsDisplayed()

        composeRule.onNodeWithContentDescription("Abrir Você").performClick()
        composeRule.onNodeWithContentDescription("Tela Você").assertIsDisplayed()

        composeRule.onNodeWithContentDescription("Abrir Ajustes").performClick()
        composeRule.onNodeWithContentDescription("Tela Ajustes").assertIsDisplayed()

        composeRule.onNodeWithContentDescription("Abrir Início").performClick()
        composeRule.onNodeWithContentDescription("Tela Início").assertIsDisplayed()
    }

    @Test
    fun secondaryHomeControlsRespectMinimumTouchTarget() {
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Fio").fetchSemanticsNodes().isNotEmpty()
        }

        // Return policy selector
        composeRule
            .onNodeWithTag("fio-return-policy")
            .assertHeightIsAtLeast(48.dp)

        // Lock pill chip and Ephemeral pill chip
        composeRule
            .onNodeWithTag("fio-lock-trigger")
            .assertHeightIsAtLeast(48.dp)
        composeRule
            .onNodeWithTag("fio-ephemeral-trigger")
            .assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun archiveViewModeToggleRespectsMinimumTouchTarget() {
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Fio").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithContentDescription("Abrir Arquivo").performClick()
        composeRule.onNodeWithContentDescription("Tela Arquivo").assertIsDisplayed()

        composeRule
            .onNodeWithText("Lista")
            .assertHeightIsAtLeast(48.dp)
        composeRule
            .onNodeWithText("Universo")
            .assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun settingsThemeOptionsAndNavigationRespectMinimumTouchTarget() {
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Fio").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithContentDescription("Abrir Ajustes").performClick()
        composeRule.onNodeWithContentDescription("Tela Ajustes").assertIsDisplayed()

        // Theme options
        composeRule
            .onNodeWithText("Sereno")
            .assertHeightIsAtLeast(48.dp)
        composeRule
            .onNodeWithText("Céu Noturno")
            .assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun archiveFiltersRespectMinimumTouchTarget() {
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Fio").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithContentDescription("Abrir Arquivo").performClick()
        composeRule.onNodeWithContentDescription("Tela Arquivo").assertIsDisplayed()

        listOf("Todas", "📌 Fixadas", "★ Favoritas", "Retornadas").forEach { label ->
            composeRule
                .onNodeWithText(label)
                .assertHeightIsAtLeast(48.dp)
        }
    }

    @Test
    fun timeSheetOptionsRespectMinimumTouchTarget() {
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Fio").fetchSemanticsNodes().isNotEmpty()
        }

        // Open TimeSheet
        composeRule.onNodeWithTag("fio-return-policy").performClick()
        composeRule.onNodeWithTag("fio-time-sheet").assertIsDisplayed()

        listOf(
            "fio-time-option-someday",
            "fio-time-option-7d",
            "fio-time-option-30d",
            "fio-time-option-90d",
            "fio-time-option-365d",
            "fio-time-option-custom-date",
            "fio-time-option-never",
        ).forEach { tag ->
            composeRule
                .onNodeWithTag(tag)
                .assertHeightIsAtLeast(48.dp)
        }
    }
}

