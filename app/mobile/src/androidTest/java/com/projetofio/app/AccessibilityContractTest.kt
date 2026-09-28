package com.projetofio.app

import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AccessibilityContractTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private val createdContents = mutableSetOf<String>()

    @After
    fun removeSyntheticEntries() = runBlocking {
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

    @Test
    fun floatingNavigationBarExposesSemanticTagsAndSelectedState() {
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Fio").fetchSemanticsNodes().isNotEmpty()
        }

        // Navigation container
        composeRule.onNodeWithTag("fio-bottom-navigation").assertIsDisplayed()

        // Initial state: Início selected, others unselected
        composeRule.onNodeWithTag("fio-nav-inicio").assertIsSelected()
        composeRule.onNodeWithTag("fio-nav-arquivo").assertIsNotSelected()
        composeRule.onNodeWithTag("fio-nav-voce").assertIsNotSelected()
        composeRule.onNodeWithTag("fio-nav-ajustes").assertIsNotSelected()

        // Navigate to Arquivo
        composeRule.onNodeWithTag("fio-nav-arquivo").performClick()
        composeRule.onNodeWithTag("fio-nav-arquivo").assertIsSelected()
        composeRule.onNodeWithTag("fio-nav-inicio").assertIsNotSelected()
        composeRule.onNodeWithContentDescription("Tela Arquivo").assertIsDisplayed()

        // Navigate to Você
        composeRule.onNodeWithTag("fio-nav-voce").performClick()
        composeRule.onNodeWithTag("fio-nav-voce").assertIsSelected()
        composeRule.onNodeWithTag("fio-nav-arquivo").assertIsNotSelected()
        composeRule.onNodeWithContentDescription("Tela Você").assertIsDisplayed()

        // Navigate to Ajustes
        composeRule.onNodeWithTag("fio-nav-ajustes").performClick()
        composeRule.onNodeWithTag("fio-nav-ajustes").assertIsSelected()
        composeRule.onNodeWithTag("fio-nav-voce").assertIsNotSelected()
        composeRule.onNodeWithContentDescription("Tela Ajustes").assertIsDisplayed()

        // Return to Início
        composeRule.onNodeWithTag("fio-nav-inicio").performClick()
        composeRule.onNodeWithTag("fio-nav-inicio").assertIsSelected()
        composeRule.onNodeWithTag("fio-nav-ajustes").assertIsNotSelected()
        composeRule.onNodeWithContentDescription("Tela Início").assertIsDisplayed()
    }

    @Test
    fun archiveFilterTagsAndSearchFieldRespectContract() {
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Fio").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("fio-nav-arquivo").performClick()
        composeRule.onNodeWithContentDescription("Tela Arquivo").assertIsDisplayed()

        // Filter chips via testTag
        listOf(
            "fio-archive-filter-all",
            "fio-archive-filter-pinned",
            "fio-archive-filter-favorites",
            "fio-archive-filter-returned",
        ).forEach { tag ->
            composeRule
                .onNodeWithTag(tag)
                .assertHeightIsAtLeast(48.dp)
        }

        // View mode toggles via testTag
        composeRule.onNodeWithTag("fio-archive-toggle-list").assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithTag("fio-archive-toggle-universe").assertHeightIsAtLeast(48.dp)

        // Search field via testTag
        composeRule.onNodeWithTag("fio-archive-search-field").assertIsDisplayed()

        // Input search query and verify clear button touch targets
        composeRule.onNodeWithTag("fio-archive-search-field").performTextInput("termo-busca")
        composeRule.onNodeWithTag("fio-archive-search-clear")
            .assertHeightIsAtLeast(48.dp)
            .assertWidthIsAtLeast(48.dp)
            .performClick()
    }

    @Test
    fun settingsNavigationAndThemeControlsRespectAccessibilityContract() {
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Fio").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("fio-nav-ajustes").performClick()
        composeRule.onNodeWithContentDescription("Tela Ajustes").assertIsDisplayed()

        // Theme selector touch targets
        composeRule.onNodeWithTag("fio-theme-sereno").assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithTag("fio-theme-ceu-noturno").assertHeightIsAtLeast(48.dp)

        // Navigation rows touch targets
        composeRule.onNodeWithTag("fio-settings-nav-privacy").assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithTag("fio-settings-nav-export").assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithTag("fio-settings-nav-deleted").assertHeightIsAtLeast(48.dp)

        // Navigate into Export page
        composeRule.onNodeWithTag("fio-settings-nav-export").performClick()
        composeRule.onNodeWithTag("fio-settings-back-button")
            .assertHeightIsAtLeast(48.dp)
            .assertWidthIsAtLeast(48.dp)
        composeRule.onNodeWithTag("fio-export-txt").assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithTag("fio-export-md").assertHeightIsAtLeast(48.dp)

        // Return to Settings overview
        composeRule.onNodeWithTag("fio-settings-back-button").performClick()
        composeRule.onNodeWithContentDescription("Tela Ajustes").assertIsDisplayed()

        // Navigate into Privacy page
        composeRule.onNodeWithTag("fio-settings-nav-privacy").performClick()
        composeRule.onNodeWithTag("fio-settings-back-button")
            .assertHeightIsAtLeast(48.dp)
            .assertWidthIsAtLeast(48.dp)
        composeRule.onNodeWithTag("fio-app-lock-off").assertHeightIsAtLeast(48.dp)

        // Return to Settings overview
        composeRule.onNodeWithTag("fio-settings-back-button").performClick()
        composeRule.onNodeWithContentDescription("Tela Ajustes").assertIsDisplayed()
    }

    @Test
    fun homeScreenLockAndEphemeralTriggersAndDialogsRespectContract() {
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Fio").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("fio-nav-inicio").performClick()
        composeRule.onNodeWithContentDescription("Tela Início").assertIsDisplayed()

        // Triggers touch targets
        composeRule.onNodeWithTag("fio-lock-trigger").assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithTag("fio-ephemeral-trigger").assertHeightIsAtLeast(48.dp)

        // Open Temporal Lock dialog
        composeRule.onNodeWithTag("fio-lock-trigger").performClick()
        composeRule.onNodeWithTag("fio-temporal-lock-dialog").assertIsDisplayed()

        // Lock preset chips touch targets
        listOf("fio-lock-chip-7", "fio-lock-chip-30", "fio-lock-chip-90", "fio-lock-chip-365").forEach { tag ->
            composeRule.onNodeWithTag(tag).assertHeightIsAtLeast(48.dp)
        }
        composeRule.onNodeWithTag("fio-lock-custom-date-button").assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithTag("fio-lock-confirm-button").assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithTag("fio-lock-cancel-button").assertHeightIsAtLeast(48.dp)

        // Dismiss Lock dialog
        composeRule.onNodeWithTag("fio-lock-cancel-button").performClick()

        // Open Ephemeral dialog
        composeRule.onNodeWithTag("fio-ephemeral-trigger").performClick()
        composeRule.onNodeWithTag("fio-ephemeral-dialog").assertIsDisplayed()

        // Ephemeral preset chips touch targets
        listOf("fio-ephemeral-chip-2", "fio-ephemeral-chip-7", "fio-ephemeral-chip-30").forEach { tag ->
            composeRule.onNodeWithTag(tag).assertHeightIsAtLeast(48.dp)
        }
        composeRule.onNodeWithTag("fio-ephemeral-confirm-button").assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithTag("fio-ephemeral-cancel-button").assertHeightIsAtLeast(48.dp)

        // Dismiss Ephemeral dialog
        composeRule.onNodeWithTag("fio-ephemeral-cancel-button").performClick()
    }

    @Test
    fun noteDetailScreenActionsAndObservationsRespectContract() {
        val testNote = "Nota de teste para contrato de acessibilidade ${System.nanoTime()}"
        createdContents += testNote

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Fio").fetchSemanticsNodes().isNotEmpty()
        }

        // Enter note on HomeScreen and save
        composeRule.onNodeWithTag("fio-home-input").performTextInput(testNote)
        composeRule.onNodeWithTag("fio-home-save-button").performClick()

        // Open Archive
        composeRule.onNodeWithTag("fio-nav-arquivo").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithContentDescription(testNote, substring = true).fetchSemanticsNodes().isNotEmpty()
        }

        // Open NoteDetailScreen
        composeRule.onNodeWithContentDescription(testNote, substring = true)
            .performScrollTo()
            .performClick()

        composeRule.onNodeWithTag("fio-note-screen").assertIsDisplayed()

        // Verify touch targets of top bar controls
        composeRule.onNodeWithTag("fio-note-back-button")
            .assertHeightIsAtLeast(48.dp)
            .assertWidthIsAtLeast(48.dp)
        composeRule.onNodeWithTag("fio-note-favorite-button")
            .assertHeightIsAtLeast(48.dp)
            .assertWidthIsAtLeast(48.dp)
        composeRule.onNodeWithTag("fio-note-pin-button")
            .assertHeightIsAtLeast(48.dp)
            .assertWidthIsAtLeast(48.dp)
        composeRule.onNodeWithTag("fio-note-copy-button").assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithTag("fio-note-edit-button").assertHeightIsAtLeast(48.dp)

        // Verify observation field and save touch target
        composeRule.onNodeWithTag("fio-note-observation-field").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("fio-note-observation-field").performTextInput("Observação de acessibilidade")
        composeRule.onNodeWithTag("fio-note-observation-save-button")
            .performScrollTo()
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        // Verify footer action touch targets
        composeRule.onNodeWithTag("fio-note-lock-button")
            .performScrollTo()
            .assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithTag("fio-note-delete-button")
            .performScrollTo()
            .assertHeightIsAtLeast(48.dp)

        // Verify Edit dialog
        composeRule.onNodeWithTag("fio-note-edit-button").performClick()
        composeRule.onNodeWithTag("fio-edit-entry-dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("fio-edit-entry-cancel").assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithTag("fio-edit-entry-save").assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithTag("fio-edit-entry-cancel").performClick()

        // Return to Archive
        composeRule.onNodeWithTag("fio-note-back-button").performClick()
        composeRule.onNodeWithContentDescription("Tela Arquivo").assertIsDisplayed()
    }

    @Test
    fun homeScreenTimeSheetAndDatePickerRespectContract() {
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Fio").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("fio-nav-inicio").performClick()
        composeRule.onNodeWithContentDescription("Tela Início").assertIsDisplayed()

        // Time policy trigger touch target
        composeRule.onNodeWithTag("fio-return-policy")
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        // Sheet displayed
        composeRule.onNodeWithTag("fio-time-sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("fio-time-sheet-title").assertIsDisplayed()

        // Options touch targets and initial selection
        composeRule.onNodeWithTag("fio-time-option-someday")
            .assertHeightIsAtLeast(48.dp)
            .assertIsSelected()
        composeRule.onNodeWithTag("fio-time-option-7d")
            .assertHeightIsAtLeast(48.dp)
            .assertIsNotSelected()
        composeRule.onNodeWithTag("fio-time-option-30d")
            .assertHeightIsAtLeast(48.dp)
            .assertIsNotSelected()
        composeRule.onNodeWithTag("fio-time-option-90d")
            .assertHeightIsAtLeast(48.dp)
            .assertIsNotSelected()
        composeRule.onNodeWithTag("fio-time-option-365d")
            .assertHeightIsAtLeast(48.dp)
            .assertIsNotSelected()
        composeRule.onNodeWithTag("fio-time-option-custom-date")
            .assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithTag("fio-time-option-never")
            .assertHeightIsAtLeast(48.dp)
            .assertIsNotSelected()

        // Open DatePicker dialog from custom date option
        composeRule.onNodeWithTag("fio-time-option-custom-date").performClick()
        composeRule.onNodeWithTag("fio-date-picker-dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("fio-date-picker-headline").assertIsDisplayed()
        composeRule.onNodeWithTag("fio-date-picker-confirm").assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithTag("fio-date-picker-cancel")
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        // Reopen time sheet and choose Never
        composeRule.onNodeWithTag("fio-return-policy").performClick()
        composeRule.onNodeWithTag("fio-time-option-never").performClick()

        // Reopen time sheet and verify Never is selected, restore Someday
        composeRule.onNodeWithTag("fio-return-policy").performClick()
        composeRule.onNodeWithTag("fio-time-option-never").assertIsSelected()
        composeRule.onNodeWithTag("fio-time-option-someday").performClick()
    }

    @Test
    fun profileScreenAndOnboardingDialogRespectContract() {
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Fio").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("fio-nav-voce").performClick()
        composeRule.onNodeWithContentDescription("Tela Você").assertIsDisplayed()

        // Verify elements on ProfileScreen
        composeRule.onNodeWithTag("fio-profile-title").assertIsDisplayed()
        composeRule.onNodeWithTag("fio-profile-avatar").assertIsDisplayed()
        composeRule.onNodeWithTag("fio-profile-metric-total").assertIsDisplayed()

        // Verify edit button touch target and click
        composeRule.onNodeWithTag("fio-profile-edit-button")
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        // Verify Onboarding dialog elements and touch targets
        composeRule.onNodeWithTag("fio-onboarding-dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("fio-onboarding-firstname").assertIsDisplayed()
        composeRule.onNodeWithTag("fio-onboarding-lastname").assertIsDisplayed()
        composeRule.onNodeWithTag("fio-onboarding-email").assertIsDisplayed()
        composeRule.onNodeWithTag("fio-onboarding-submit-button").assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithTag("fio-onboarding-dismiss-button")
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        // Return to ProfileScreen
        composeRule.onNodeWithTag("fio-profile-title").assertIsDisplayed()
    }

    @Test
    fun settingsDeletedEntriesRecoveryAndPermanentDeletionRespectContract() {
        val deletedNote = "Nota para teste de lixeira ${System.nanoTime()}"
        createdContents += deletedNote

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Fio").fetchSemanticsNodes().isNotEmpty()
        }

        // Create note on HomeScreen
        composeRule.onNodeWithTag("fio-home-input").performTextInput(deletedNote)
        composeRule.onNodeWithTag("fio-home-save-button").performClick()

        // Open Archive
        composeRule.onNodeWithTag("fio-nav-arquivo").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithContentDescription(deletedNote, substring = true).fetchSemanticsNodes().isNotEmpty()
        }

        // Open note in NoteScreen
        composeRule.onNodeWithContentDescription(deletedNote, substring = true)
            .performScrollTo()
            .performClick()

        // Click delete button inside NoteScreen
        composeRule.onNodeWithTag("fio-note-delete-button")
            .performScrollTo()
            .performClick()

        // Archive delete confirmation dialog
        composeRule.onNodeWithTag("fio-archive-delete-dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("fio-archive-delete-confirm")
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        // Navigate to Settings
        composeRule.onNodeWithTag("fio-nav-ajustes").performClick()
        composeRule.onNodeWithTag("fio-settings-nav-deleted").performClick()

        // Inside Excluídos recentemente
        composeRule.onNodeWithTag("fio-settings-back-button")
            .assertHeightIsAtLeast(48.dp)
            .assertWidthIsAtLeast(48.dp)
        composeRule.onNodeWithText(deletedNote, substring = true).assertIsDisplayed()

        // Recovery and Purge touch targets
        composeRule.onNodeWithText("Excluir para sempre").assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithText("Recuperar").assertHeightIsAtLeast(48.dp)

        // Open permanent delete dialog and cancel
        composeRule.onNodeWithText("Excluir para sempre").performClick()
        composeRule.onNodeWithTag("fio-permanent-delete-dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("fio-permanent-delete-confirm").assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithTag("fio-permanent-delete-dismiss")
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        // Recover note back to Archive
        composeRule.onNodeWithText("Recuperar").performClick()

        // Return to Settings overview
        composeRule.onNodeWithTag("fio-settings-back-button").performClick()
        composeRule.onNodeWithContentDescription("Tela Ajustes").assertIsDisplayed()

        // Verify note is back in Archive
        composeRule.onNodeWithTag("fio-nav-arquivo").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithContentDescription(deletedNote, substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithContentDescription(deletedNote, substring = true)
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun homeScreenDraftPersistenceAndRestorationRespectContract() {
        val application = ApplicationProvider.getApplicationContext<FioApplication>()
        val service = application.graph.service
        val draftText = "Pensamento rascunhado para persistência"
        createdContents.add(draftText)

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("fio-home-input").fetchSemanticsNodes().isNotEmpty()
        }

        // Type draft
        composeRule.onNodeWithTag("fio-home-input").performTextInput(draftText)

        // Wait until service has persisted the draft asynchronously
        composeRule.waitUntil(timeoutMillis = 5_000) {
            runBlocking { service.loadDraft()?.content == draftText }
        }

        // Navigate to Archive
        composeRule.onNodeWithTag("fio-nav-arquivo").performClick()
        composeRule.onNodeWithContentDescription("Tela Arquivo").assertIsDisplayed()

        // Navigate back to Home
        composeRule.onNodeWithTag("fio-nav-inicio").performClick()
        composeRule.onNodeWithTag("fio-home-input").assertIsDisplayed()

        // Verify draft content is preserved and visible in input
        composeRule.onNodeWithText(draftText).assertIsDisplayed()

        // Save entry
        composeRule.onNodeWithTag("fio-home-save-button")
            .assertHeightIsAtLeast(48.dp)
            .assertWidthIsAtLeast(48.dp)
            .performClick()

        // Verify draft in service is cleared after save
        composeRule.waitUntil(timeoutMillis = 5_000) {
            runBlocking { service.loadDraft() == null }
        }
    }
}

