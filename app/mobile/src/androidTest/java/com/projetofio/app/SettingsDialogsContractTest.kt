package com.projetofio.app

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.projetofio.app.application.ImportPreview
import com.projetofio.app.application.ImportPreviewItem
import com.projetofio.app.domain.AppLockMode
import com.projetofio.app.domain.AppSettings
import com.projetofio.app.domain.Entry
import com.projetofio.app.domain.ImportBatch
import com.projetofio.app.domain.ImportBatchStatus
import com.projetofio.app.domain.ImportCandidate
import com.projetofio.app.domain.ImportIssue
import com.projetofio.app.domain.ImportIssueCode
import com.projetofio.app.domain.ImportSource
import com.projetofio.app.domain.NotificationPermissionObserved
import com.projetofio.app.domain.ReturnConsentState
import com.projetofio.app.ui.DeletedSettingsPage
import com.projetofio.app.ui.ExportSettingsPage
import com.projetofio.app.ui.FioUiState
import com.projetofio.app.ui.ImportSettingsPage
import com.projetofio.app.ui.displayImportDate
import com.projetofio.app.ui.importIssueLabel
import com.projetofio.app.ui.importPreviewItemDescription
import com.projetofio.app.ui.PermanentDeleteDialog
import com.projetofio.app.ui.PrivacySettingsPage
import com.projetofio.app.ui.ReturnsConsentDialog
import com.projetofio.app.ui.ReturnsSettingsPage
import com.projetofio.app.ui.RollbackImportDialog
import com.projetofio.app.ui.SettingsOverview
import com.projetofio.app.ui.SettingsPage
import com.projetofio.app.ui.SettingsScreenContent
import com.projetofio.app.ui.permanentDeleteConfirmDescription
import com.projetofio.app.ui.permanentDeleteDismissDescription
import com.projetofio.app.ui.returnsConsentConfirmDescription
import com.projetofio.app.ui.returnsConsentDismissDescription
import com.projetofio.app.ui.rollbackBatchConfirmDescription
import com.projetofio.app.ui.rollbackBatchDismissDescription
import com.projetofio.app.ui.theme.FioTheme
import com.projetofio.app.ui.theme.FioVisualTheme
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SettingsDialogsContractTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun returnsConsentDialogRespectsContract() {
        var confirmed = false
        var dismissed = false

        composeRule.setContent {
            FioTheme(darkTheme = false) {
                ReturnsConsentDialog(
                    onConfirm = { confirmed = true },
                    onDismiss = { dismissed = true },
                )
            }
        }

        composeRule.onNodeWithTag("fio-confirm-returns-dialog").assertIsDisplayed()

        composeRule.onNodeWithTag("fio-confirm-returns-confirm")
            .assertHeightIsAtLeast(48.dp)
            .assertWidthIsAtLeast(48.dp)
            .assertIsEnabled()
            .performClick()

        assertTrue("Confirm callback should have been called", confirmed)

        composeRule.onNodeWithTag("fio-confirm-returns-dismiss")
            .assertHeightIsAtLeast(48.dp)
            .assertWidthIsAtLeast(48.dp)
            .assertIsEnabled()
            .performClick()

        assertTrue("Dismiss callback should have been called", dismissed)
    }

    @Test
    fun permanentDeleteDialogRespectsContract() {
        var confirmed = false
        var dismissed = false

        composeRule.setContent {
            FioTheme(darkTheme = false) {
                PermanentDeleteDialog(
                    onConfirm = { confirmed = true },
                    onDismiss = { dismissed = true },
                )
            }
        }

        composeRule.onNodeWithTag("fio-permanent-delete-dialog").assertIsDisplayed()

        composeRule.onNodeWithTag("fio-permanent-delete-confirm")
            .assertHeightIsAtLeast(48.dp)
            .assertWidthIsAtLeast(48.dp)
            .assertIsEnabled()
            .performClick()

        assertTrue("Confirm callback should have been called", confirmed)

        composeRule.onNodeWithTag("fio-permanent-delete-dismiss")
            .assertHeightIsAtLeast(48.dp)
            .assertWidthIsAtLeast(48.dp)
            .assertIsEnabled()
            .performClick()

        assertTrue("Dismiss callback should have been called", dismissed)
    }

    @Test
    fun rollbackImportDialogRespectsContractWhenIdle() {
        var confirmed = false
        var dismissed = false

        composeRule.setContent {
            FioTheme(darkTheme = false) {
                RollbackImportDialog(
                    isImporting = false,
                    onConfirm = { confirmed = true },
                    onDismiss = { dismissed = true },
                )
            }
        }

        composeRule.onNodeWithTag("fio-rollback-dialog").assertIsDisplayed()

        composeRule.onNodeWithTag("fio-rollback-confirm")
            .assertHeightIsAtLeast(48.dp)
            .assertWidthIsAtLeast(48.dp)
            .assertIsEnabled()
            .performClick()

        assertTrue("Confirm callback should have been called", confirmed)

        composeRule.onNodeWithTag("fio-rollback-dismiss")
            .assertHeightIsAtLeast(48.dp)
            .assertWidthIsAtLeast(48.dp)
            .assertIsEnabled()
            .performClick()

        assertTrue("Dismiss callback should have been called", dismissed)
    }

    @Test
    fun rollbackImportDialogDisablesActionsWhileImporting() {
        var confirmed = false
        var dismissed = false

        composeRule.setContent {
            FioTheme(darkTheme = false) {
                RollbackImportDialog(
                    isImporting = true,
                    onConfirm = { confirmed = true },
                    onDismiss = { dismissed = true },
                )
            }
        }

        composeRule.onNodeWithTag("fio-rollback-dialog").assertIsDisplayed()

        composeRule.onNodeWithTag("fio-rollback-confirm")
            .assertHeightIsAtLeast(48.dp)
            .assertIsNotEnabled()

        composeRule.onNodeWithTag("fio-rollback-dismiss")
            .assertHeightIsAtLeast(48.dp)
            .assertIsNotEnabled()

        assertFalse("Confirm callback should not be triggered when disabled", confirmed)
        assertFalse("Dismiss callback should not be triggered when disabled", dismissed)
    }

    @Test
    fun returnsSettingsPageRespectsContractWhenNotConfigured() {
        var askEnabledCalled = false
        var backCalled = false

        composeRule.setContent {
            FioTheme(darkTheme = false) {
                ReturnsSettingsPage(
                    state = FioUiState(
                        settings = AppSettings(returnConsentState = ReturnConsentState.NOT_CONFIGURED),
                    ),
                    padding = PaddingValues(0.dp),
                    onAskEnable = { askEnabledCalled = true },
                    onPause = {},
                    onResume = {},
                    onQuietHours = { _, _ -> },
                    onOpenPendingReturn = {},
                    onBack = { backCalled = true },
                )
            }
        }

        composeRule.onNodeWithTag("fio-returns-enable-button")
            .assertHeightIsAtLeast(48.dp)
            .assertIsEnabled()
            .performClick()

        assertTrue(askEnabledCalled)

        composeRule.onNodeWithTag("fio-settings-back-button")
            .assertHeightIsAtLeast(48.dp)
            .assertWidthIsAtLeast(48.dp)
            .performClick()

        assertTrue(backCalled)
    }

    @Test
    fun returnsSettingsPageRespectsContractWhenEnabledAndPaused() {
        var pauseCalled = false
        var resumeCalled = false

        composeRule.setContent {
            FioTheme(darkTheme = false) {
                ReturnsSettingsPage(
                    state = FioUiState(
                        settings = AppSettings(returnConsentState = ReturnConsentState.ENABLED),
                    ),
                    padding = PaddingValues(0.dp),
                    onAskEnable = {},
                    onPause = { pauseCalled = true },
                    onResume = {},
                    onQuietHours = { _, _ -> },
                    onOpenPendingReturn = {},
                    onBack = {},
                )
            }
        }

        composeRule.onNodeWithTag("fio-returns-pause-button")
            .assertHeightIsAtLeast(48.dp)
            .assertIsEnabled()
            .performClick()

        assertTrue(pauseCalled)

        composeRule.setContent {
            FioTheme(darkTheme = false) {
                ReturnsSettingsPage(
                    state = FioUiState(
                        settings = AppSettings(returnConsentState = ReturnConsentState.PAUSED),
                    ),
                    padding = PaddingValues(0.dp),
                    onAskEnable = {},
                    onPause = {},
                    onResume = { resumeCalled = true },
                    onQuietHours = { _, _ -> },
                    onOpenPendingReturn = {},
                    onBack = {},
                )
            }
        }

        composeRule.onNodeWithTag("fio-returns-resume-button")
            .assertHeightIsAtLeast(48.dp)
            .assertIsEnabled()
            .performClick()

        assertTrue(resumeCalled)
    }

    @Test
    fun importSettingsPageRespectsContractWhenEmpty() {
        var selectCalled = false
        var backCalled = false

        composeRule.setContent {
            FioTheme(darkTheme = false) {
                ImportSettingsPage(
                    state = FioUiState(importing = false),
                    padding = PaddingValues(0.dp),
                    onSelectImport = { selectCalled = true },
                    onCommitImport = {},
                    onCancelImportPreview = {},
                    onRollback = {},
                    onBack = { backCalled = true },
                )
            }
        }

        composeRule.onNodeWithTag("fio-import-select-file-button")
            .assertHeightIsAtLeast(48.dp)
            .assertIsEnabled()
            .performClick()

        assertTrue(selectCalled)

        composeRule.onNodeWithTag("fio-settings-back-button")
            .assertHeightIsAtLeast(48.dp)
            .assertWidthIsAtLeast(48.dp)
            .performClick()

        assertTrue(backCalled)
    }

    @Test
    fun importSettingsPageRespectsContractWithPreviewAndBatches() {
        var commitCalled = false
        var cancelCalled = false
        var rolledBackBatch: ImportBatch? = null

        val sampleCandidate = ImportCandidate(
            sourceIndex = 0,
            originalCreatedAt = Instant.parse("2026-09-28T12:00:00Z"),
            originalTimeZone = "UTC",
            content = "Nota de teste para importação",
            fingerprint = "sample-fingerprint",
        )
        val preview = ImportPreview(
            id = "preview-123",
            source = ImportSource.TEXT,
            sourceFileName = "diario.txt",
            startedAt = Instant.parse("2026-09-28T12:01:00Z"),
            items = listOf(ImportPreviewItem(sampleCandidate, duplicate = false)),
            issues = emptyList(),
            parserVersion = "v1",
        )
        val committedBatch = ImportBatch(
            id = "batch-456",
            source = ImportSource.TEXT,
            startedAt = Instant.parse("2026-09-28T11:00:00Z"),
            committedAt = Instant.parse("2026-09-28T11:05:00Z"),
            status = ImportBatchStatus.COMMITTED,
            sourceFileName = "notas_antigas.txt",
            parsedCount = 1,
            importedCount = 1,
            duplicateCount = 0,
            failedCount = 0,
            parserVersion = "v1",
        )

        composeRule.setContent {
            FioTheme(darkTheme = false) {
                ImportSettingsPage(
                    state = FioUiState(
                        importPreview = preview,
                        importBatches = listOf(committedBatch),
                        importing = false,
                    ),
                    padding = PaddingValues(0.dp),
                    onSelectImport = {},
                    onCommitImport = { commitCalled = true },
                    onCancelImportPreview = { cancelCalled = true },
                    onRollback = { rolledBackBatch = it },
                    onBack = {},
                )
            }
        }

        composeRule.onNodeWithTag("fio-import-commit-button")
            .assertHeightIsAtLeast(48.dp)
            .assertIsEnabled()
            .performClick()

        assertTrue(commitCalled)

        composeRule.onNodeWithTag("fio-import-cancel-button")
            .assertHeightIsAtLeast(48.dp)
            .assertIsEnabled()
            .performClick()

        assertTrue(cancelCalled)

        composeRule.onNodeWithTag("fio-import-batch-batch-456").assertIsDisplayed()
        composeRule.onNodeWithTag("fio-import-rollback-batch-456")
            .assertHeightIsAtLeast(48.dp)
            .assertIsEnabled()
            .performClick()

        assertEquals("batch-456", rolledBackBatch?.id)
    }

    @Test
    fun privacySettingsPageRespectsContractWhenAuthenticationAvailableAndUnavailable() {
        var chosenMode: AppLockMode? = null
        var backCalled = false

        // 1. Available
        composeRule.setContent {
            FioTheme(darkTheme = false) {
                PrivacySettingsPage(
                    state = FioUiState(settings = AppSettings(appLockMode = AppLockMode.OFF)),
                    padding = PaddingValues(0.dp),
                    authenticationAvailable = true,
                    authorizeFresh = { it() },
                    onChoose = { chosenMode = it },
                    onBack = { backCalled = true },
                )
            }
        }

        composeRule.onNodeWithTag("fio-settings-back-button")
            .assertHeightIsAtLeast(48.dp)
            .assertWidthIsAtLeast(48.dp)
            .performClick()

        assertTrue(backCalled)

        composeRule.onNodeWithTag("fio-app-lock-IMMEDIATE")
            .assertHeightIsAtLeast(48.dp)
            .assertIsEnabled()
            .performClick()

        assertEquals(AppLockMode.IMMEDIATE, chosenMode)

        // 2. Unavailable
        composeRule.setContent {
            FioTheme(darkTheme = false) {
                PrivacySettingsPage(
                    state = FioUiState(settings = AppSettings(appLockMode = AppLockMode.OFF)),
                    padding = PaddingValues(0.dp),
                    authenticationAvailable = false,
                    authorizeFresh = { it() },
                    onChoose = {},
                    onBack = {},
                )
            }
        }

        composeRule.onNodeWithText("Para ativar esta proteção, primeiro configure um bloqueio de tela no Android.").assertIsDisplayed()
        composeRule.onNodeWithTag("fio-app-lock-IMMEDIATE").assertIsNotEnabled()
    }

    @Test
    fun exportSettingsPageRespectsContract() {
        var exportTextCalled = false
        var exportMarkdownCalled = false
        var backCalled = false

        composeRule.setContent {
            FioTheme(darkTheme = false) {
                ExportSettingsPage(
                    padding = PaddingValues(0.dp),
                    exportMessage = "Exportação salva com sucesso",
                    onExportMarkdown = { exportMarkdownCalled = true },
                    onExportText = { exportTextCalled = true },
                    onBack = { backCalled = true },
                )
            }
        }

        composeRule.onNodeWithTag("fio-settings-back-button")
            .assertHeightIsAtLeast(48.dp)
            .assertWidthIsAtLeast(48.dp)
            .performClick()

        assertTrue(backCalled)

        composeRule.onNodeWithTag("fio-export-txt")
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        assertTrue(exportTextCalled)

        composeRule.onNodeWithTag("fio-export-md")
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        assertTrue(exportMarkdownCalled)

        composeRule.onNodeWithText("Exportação salva com sucesso").assertIsDisplayed()
    }

    @Test
    fun deletedSettingsPageRespectsContract() {
        var recoveredId: String? = null
        var purgedEntry: Entry? = null
        var backCalled = false

        val sampleEntry = Entry(
            id = "del-123",
            createdAt = Instant.parse("2026-09-28T10:00:00Z"),
            originalCreatedAt = Instant.parse("2026-09-28T10:00:00Z"),
            originalTimeZone = "UTC",
            updatedAt = Instant.parse("2026-09-28T10:00:00Z"),
            content = "Nota de teste para lixeira",
            deletedAt = Instant.parse("2026-09-28T11:00:00Z"),
        )

        composeRule.setContent {
            FioTheme(darkTheme = false) {
                DeletedSettingsPage(
                    entries = listOf(sampleEntry),
                    padding = PaddingValues(0.dp),
                    onRecover = { recoveredId = it },
                    onPurge = { purgedEntry = it },
                    onBack = { backCalled = true },
                )
            }
        }

        composeRule.onNodeWithTag("fio-settings-back-button")
            .assertHeightIsAtLeast(48.dp)
            .assertWidthIsAtLeast(48.dp)
            .performClick()

        assertTrue(backCalled)

        composeRule.onNodeWithText("Nota de teste para lixeira", substring = true).assertIsDisplayed()

        composeRule.onNodeWithText("Recuperar")
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        assertEquals("del-123", recoveredId)

        composeRule.onNodeWithText("Excluir para sempre")
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        assertEquals("del-123", purgedEntry?.id)
    }

    @Test
    fun settingsOverviewRespectsContract() {
        var openedPage: SettingsPage? = null
        var selectedTheme: FioVisualTheme? = null
        var backCalled = false

        composeRule.setContent {
            FioTheme(darkTheme = false) {
                SettingsOverview(
                    state = FioUiState(
                        m2EngineeringEnabled = true,
                        m3EngineeringEnabled = true,
                    ),
                    padding = PaddingValues(0.dp),
                    onBack = { backCalled = true },
                    onOpen = { openedPage = it },
                    visualTheme = FioVisualTheme.SERENO,
                    onVisualThemeSelected = { selectedTheme = it },
                )
            }
        }

        composeRule.onNodeWithTag("fio-settings-back-button")
            .assertHeightIsAtLeast(48.dp)
            .assertWidthIsAtLeast(48.dp)
            .performClick()

        assertTrue(backCalled)

        // Theme selection
        composeRule.onNodeWithTag("fio-theme-ceu-noturno")
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        assertEquals(FioVisualTheme.CEU_NOTURNO, selectedTheme)

        // Navigation rows
        composeRule.onNodeWithTag("fio-settings-nav-returns")
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        assertEquals(SettingsPage.RETURNS, openedPage)

        composeRule.onNodeWithTag("fio-settings-nav-privacy")
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        assertEquals(SettingsPage.PRIVACY, openedPage)

        composeRule.onNodeWithTag("fio-settings-nav-import")
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        assertEquals(SettingsPage.IMPORT, openedPage)

        composeRule.onNodeWithTag("fio-settings-nav-export")
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        assertEquals(SettingsPage.EXPORT, openedPage)

        composeRule.onNodeWithTag("fio-settings-nav-deleted")
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        assertEquals(SettingsPage.DELETED, openedPage)
    }

    @Test
    fun settingsScreenContentNavigationBetweenOverviewAndSubPages() {
        var backCalled = false

        composeRule.setContent {
            FioTheme(darkTheme = false) {
                SettingsScreenContent(
                    state = FioUiState(),
                    padding = PaddingValues(0.dp),
                    authenticationAvailable = true,
                    exportMessage = null,
                    authorizeFresh = { it() },
                    onExportMarkdown = {},
                    onExportText = {},
                    onBack = { backCalled = true },
                    onEnableReturns = {},
                    initialPage = SettingsPage.OVERVIEW,
                    enableBackHandler = false,
                )
            }
        }

        // Navigate to Privacy sub-page
        composeRule.onNodeWithTag("fio-settings-nav-privacy").performClick()
        composeRule.onNodeWithTag("fio-app-lock-off").assertIsDisplayed()

        // Back button returns to Overview
        composeRule.onNodeWithTag("fio-settings-back-button").performClick()
        composeRule.onNodeWithTag("fio-settings-nav-returns").assertIsDisplayed()

        // Navigate to Export sub-page
        composeRule.onNodeWithTag("fio-settings-nav-export").performClick()
        composeRule.onNodeWithTag("fio-export-md").assertIsDisplayed()

        // Back button returns to Overview
        composeRule.onNodeWithTag("fio-settings-back-button").performClick()
        composeRule.onNodeWithTag("fio-settings-nav-deleted").assertIsDisplayed()
    }

    @Test
    fun settingsScreenContentReturnsConsentDialogFlow() {
        var enabledReturns = false

        composeRule.setContent {
            FioTheme(darkTheme = false) {
                SettingsScreenContent(
                    state = FioUiState(
                        settings = com.projetofio.app.domain.AppSettings(returnConsentState = ReturnConsentState.NOT_CONFIGURED),
                    ),
                    padding = PaddingValues(0.dp),
                    authenticationAvailable = true,
                    exportMessage = null,
                    authorizeFresh = { it() },
                    onExportMarkdown = {},
                    onExportText = {},
                    onBack = {},
                    onEnableReturns = { enabledReturns = true },
                    initialPage = SettingsPage.RETURNS,
                    enableBackHandler = false,
                )
            }
        }

        // Click enable returns button to trigger dialog
        composeRule.onNodeWithTag("fio-returns-enable-button").performClick()
        composeRule.onNodeWithTag("fio-confirm-returns-dialog").assertIsDisplayed()

        // Dismiss dialog
        composeRule.onNodeWithTag("fio-confirm-returns-dismiss").performClick()
        composeRule.onNodeWithTag("fio-confirm-returns-dialog").assertDoesNotExist()
        assertFalse(enabledReturns)

        // Trigger again and confirm
        composeRule.onNodeWithTag("fio-returns-enable-button").performClick()
        composeRule.onNodeWithTag("fio-confirm-returns-confirm").performClick()
        assertTrue(enabledReturns)
    }

    @Test
    fun settingsScreenContentPermanentDeleteDialogFlow() {
        val deletedEntry = Entry(
            id = "del-full-flow",
            createdAt = Instant.parse("2026-06-01T10:00:00Z"),
            originalCreatedAt = Instant.parse("2026-06-01T10:00:00Z"),
            originalTimeZone = "UTC",
            updatedAt = Instant.parse("2026-06-01T10:00:00Z"),
            content = "Nota para exclusão definitiva",
            deletedAt = Instant.parse("2026-06-01T10:00:00Z"),
        )
        var purgedId: String? = null

        composeRule.setContent {
            FioTheme(darkTheme = false) {
                SettingsScreenContent(
                    state = FioUiState(deletedEntries = listOf(deletedEntry)),
                    padding = PaddingValues(0.dp),
                    authenticationAvailable = true,
                    exportMessage = null,
                    authorizeFresh = { it() },
                    onExportMarkdown = {},
                    onExportText = {},
                    onBack = {},
                    onEnableReturns = {},
                    onPermanentDelete = { purgedId = it },
                    initialPage = SettingsPage.DELETED,
                    enableBackHandler = false,
                )
            }
        }

        // Click Purge button to trigger dialog
        composeRule.onNodeWithText("Excluir para sempre").performClick()
        composeRule.onNodeWithTag("fio-permanent-delete-dialog").assertIsDisplayed()

        // Confirm permanent deletion
        composeRule.onNodeWithTag("fio-permanent-delete-confirm").performClick()
        assertEquals("del-full-flow", purgedId)
    }

    @Test
    fun deletedSettingsPageEmptyStateDisplaysZeroEntriesCopy() {
        var backCalled = false

        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.SERENO) {
                DeletedSettingsPage(
                    entries = emptyList(),
                    padding = PaddingValues(0.dp),
                    onRecover = {},
                    onPurge = {},
                    onBack = { backCalled = true },
                )
            }
        }

        composeRule.onNodeWithText("Excluídos recentemente").assertIsDisplayed()
        composeRule.onNodeWithText("Nenhuma nota excluída.").assertIsDisplayed()
        composeRule.onNodeWithTag("fio-settings-back-button")
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        assertTrue(backCalled)
    }

    @Test
    fun exportSettingsPageSerenoThemeRendersBothExportFormats() {
        var exportTextCalled = false
        var exportMarkdownCalled = false

        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.SERENO) {
                ExportSettingsPage(
                    padding = PaddingValues(0.dp),
                    exportMessage = null,
                    onExportMarkdown = { exportMarkdownCalled = true },
                    onExportText = { exportTextCalled = true },
                    onBack = {},
                )
            }
        }

        composeRule.onNodeWithTag("fio-export-txt")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        assertTrue(exportTextCalled)

        composeRule.onNodeWithTag("fio-export-md")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        assertTrue(exportMarkdownCalled)
    }

    @Test
    fun exportSettingsPageCosmicThemeRendersBothExportFormats() {
        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.CEU_NOTURNO) {
                ExportSettingsPage(
                    padding = PaddingValues(0.dp),
                    exportMessage = null,
                    onExportMarkdown = {},
                    onExportText = {},
                    onBack = {},
                )
            }
        }

        composeRule.onNodeWithTag("fio-export-txt").assertIsDisplayed().assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithTag("fio-export-md").assertIsDisplayed().assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun returnsConsentDialogCosmicThemeTalkBackSemantics() {
        var confirmed = false
        var dismissed = false

        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.CEU_NOTURNO) {
                ReturnsConsentDialog(
                    onConfirm = { confirmed = true },
                    onDismiss = { dismissed = true },
                )
            }
        }

        composeRule.onNodeWithTag("fio-confirm-returns-dialog").assertIsDisplayed()

        // Confirm button exposes TalkBack description and >= 48dp touch target
        composeRule.onNodeWithContentDescription(returnsConsentConfirmDescription())
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .assertWidthIsAtLeast(48.dp)
            .assertIsEnabled()
            .performClick()
        assertTrue(confirmed)

        // Dismiss button exposes TalkBack description and >= 48dp touch target
        composeRule.onNodeWithContentDescription(returnsConsentDismissDescription())
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .assertWidthIsAtLeast(48.dp)
            .assertIsEnabled()
            .performClick()
        assertTrue(dismissed)
    }

    @Test
    fun permanentDeleteDialogCosmicThemeTalkBackSemantics() {
        var confirmed = false
        var dismissed = false

        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.CEU_NOTURNO) {
                PermanentDeleteDialog(
                    onConfirm = { confirmed = true },
                    onDismiss = { dismissed = true },
                )
            }
        }

        composeRule.onNodeWithTag("fio-permanent-delete-dialog").assertIsDisplayed()

        // Confirm button exposes TalkBack description and >= 48dp touch target
        composeRule.onNodeWithContentDescription(permanentDeleteConfirmDescription())
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .assertWidthIsAtLeast(48.dp)
            .assertIsEnabled()
            .performClick()
        assertTrue(confirmed)

        // Dismiss button exposes TalkBack description and >= 48dp touch target
        composeRule.onNodeWithContentDescription(permanentDeleteDismissDescription())
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .assertWidthIsAtLeast(48.dp)
            .assertIsEnabled()
            .performClick()
        assertTrue(dismissed)
    }

    @Test
    fun rollbackImportDialogCosmicThemeTalkBackSemantics() {
        var confirmed = false
        var dismissed = false

        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.CEU_NOTURNO) {
                RollbackImportDialog(
                    isImporting = false,
                    onConfirm = { confirmed = true },
                    onDismiss = { dismissed = true },
                )
            }
        }

        composeRule.onNodeWithTag("fio-rollback-dialog").assertIsDisplayed()

        // Confirm button exposes TalkBack description and >= 48dp touch target
        composeRule.onNodeWithContentDescription(rollbackBatchConfirmDescription(isImporting = false))
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .assertWidthIsAtLeast(48.dp)
            .assertIsEnabled()
            .performClick()
        assertTrue(confirmed)

        // Dismiss button exposes TalkBack description and >= 48dp touch target
        composeRule.onNodeWithContentDescription(rollbackBatchDismissDescription())
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .assertWidthIsAtLeast(48.dp)
            .assertIsEnabled()
            .performClick()
        assertTrue(dismissed)
    }

    @Test
    fun settingsScreenContentRollbackImportDialogFlow() {
        var rolledBackBatchId: String? = null
        val committedBatch = ImportBatch(
            id = "batch-flow-test",
            source = ImportSource.TEXT,
            startedAt = Instant.parse("2026-09-28T11:00:00Z"),
            committedAt = Instant.parse("2026-09-28T11:05:00Z"),
            status = ImportBatchStatus.COMMITTED,
            sourceFileName = "diario.txt",
            parsedCount = 3,
            importedCount = 3,
            duplicateCount = 0,
            failedCount = 0,
            parserVersion = "v1",
        )

        composeRule.setContent {
            FioTheme(darkTheme = false) {
                SettingsScreenContent(
                    state = FioUiState(
                        importBatches = listOf(committedBatch),
                        importing = false,
                    ),
                    padding = PaddingValues(0.dp),
                    authenticationAvailable = true,
                    exportMessage = null,
                    authorizeFresh = { it() },
                    onExportMarkdown = {},
                    onExportText = {},
                    onBack = {},
                    onEnableReturns = {},
                    onRollbackImport = { rolledBackBatchId = it },
                    initialPage = SettingsPage.IMPORT,
                    enableBackHandler = false,
                )
            }
        }

        // Trigger rollback dialog
        composeRule.onNodeWithTag("fio-import-rollback-batch-flow-test").performClick()
        composeRule.onNodeWithTag("fio-rollback-dialog").assertIsDisplayed()

        // Dismiss dialog
        composeRule.onNodeWithTag("fio-rollback-dismiss").performClick()
        composeRule.onNodeWithTag("fio-rollback-dialog").assertDoesNotExist()
        assertEquals(null, rolledBackBatchId)

        // Trigger again and confirm
        composeRule.onNodeWithTag("fio-import-rollback-batch-flow-test").performClick()
        composeRule.onNodeWithTag("fio-rollback-dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("fio-rollback-confirm").performClick()
        assertEquals("batch-flow-test", rolledBackBatchId)
    }

    @Test
    fun importSettingsPageDuplicateItemDisplaysBadgeAndMergedDescription() {
        val dupCandidate = ImportCandidate(
            sourceIndex = 0,
            originalCreatedAt = Instant.parse("2026-09-28T10:00:00Z"),
            originalTimeZone = "UTC",
            content = "Nota repetida que já foi importada anteriormente",
            fingerprint = "dup-fp",
        )
        val preview = ImportPreview(
            id = "preview-dup",
            source = ImportSource.TEXT,
            sourceFileName = "duplicadas.txt",
            startedAt = Instant.parse("2026-09-28T10:01:00Z"),
            items = listOf(ImportPreviewItem(dupCandidate, duplicate = true)),
            issues = emptyList(),
            parserVersion = "v1",
        )

        composeRule.setContent {
            FioTheme(darkTheme = false) {
                ImportSettingsPage(
                    state = FioUiState(importPreview = preview, importing = false),
                    padding = PaddingValues(0.dp),
                    onSelectImport = {},
                    onCommitImport = {},
                    onCancelImportPreview = {},
                    onRollback = {},
                    onBack = {},
                )
            }
        }

        composeRule.onNodeWithText("Repetida — não será importada.").assertIsDisplayed()
        val expectedA11y = importPreviewItemDescription(
            dateStr = displayImportDate(dupCandidate.originalCreatedAt, dupCandidate.originalTimeZone),
            snippet = dupCandidate.content.take(80),
            isDuplicate = true,
        )
        composeRule.onNodeWithContentDescription(expectedA11y).assertIsDisplayed()
    }

    @Test
    fun importSettingsPageDisplaysIssuesWithLocalizedLabels() {
        val previewWithIssue = ImportPreview(
            id = "preview-issues",
            source = ImportSource.TEXT,
            sourceFileName = "com_problema.txt",
            startedAt = Instant.parse("2026-09-28T10:01:00Z"),
            items = emptyList(),
            issues = listOf(
                ImportIssue(code = ImportIssueCode.MISSING_DATE, sourceIndex = 1),
                ImportIssue(code = ImportIssueCode.ACTIVE_CONTENT, sourceIndex = 2),
            ),
            parserVersion = "v1",
        )

        composeRule.setContent {
            FioTheme(darkTheme = false) {
                ImportSettingsPage(
                    state = FioUiState(importPreview = previewWithIssue, importing = false),
                    padding = PaddingValues(0.dp),
                    onSelectImport = {},
                    onCommitImport = {},
                    onCancelImportPreview = {},
                    onRollback = {},
                    onBack = {},
                )
            }
        }

        composeRule.onNodeWithText(importIssueLabel(ImportIssueCode.MISSING_DATE)).assertIsDisplayed()
        composeRule.onNodeWithText(importIssueLabel(ImportIssueCode.ACTIVE_CONTENT)).assertIsDisplayed()
    }

    @Test
    fun returnsSettingsPageQuietHoursPresetsInvokeCallbackWithExactMinutes() {
        var startMinute: Int? = null
        var endMinute: Int? = null

        composeRule.setContent {
            FioTheme(darkTheme = false) {
                ReturnsSettingsPage(
                    state = FioUiState(
                        settings = AppSettings(
                            returnConsentState = ReturnConsentState.ENABLED,
                            quietHoursStartMinute = 1260,
                            quietHoursEndMinute = 480,
                        ),
                    ),
                    padding = PaddingValues(0.dp),
                    onAskEnable = {},
                    onPause = {},
                    onResume = {},
                    onQuietHours = { start, end ->
                        startMinute = start
                        endMinute = end
                    },
                    onOpenPendingReturn = {},
                    onBack = {},
                )
            }
        }

        // Test 21h às 8h button
        composeRule.onNodeWithTag("fio-quiet-hours-21-8")
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        assertEquals(21 * 60, startMinute)
        assertEquals(8 * 60, endMinute)

        // Test 22h às 9h button
        composeRule.onNodeWithTag("fio-quiet-hours-22-9")
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        assertEquals(22 * 60, startMinute)
        assertEquals(9 * 60, endMinute)
    }

    @Test
    fun returnsSettingsPageDisplaysEthicalWarningWhenNotificationsDenied() {
        composeRule.setContent {
            FioTheme(darkTheme = false) {
                ReturnsSettingsPage(
                    state = FioUiState(
                        settings = AppSettings(
                            returnConsentState = ReturnConsentState.ENABLED,
                            notificationPermissionObserved = NotificationPermissionObserved.DENIED,
                        ),
                    ),
                    padding = PaddingValues(0.dp),
                    onAskEnable = {},
                    onPause = {},
                    onResume = {},
                    onQuietHours = { _, _ -> },
                    onOpenPendingReturn = {},
                    onBack = {},
                )
            }
        }

        composeRule.onNodeWithText(
            "As notificações do Fio estão desligadas no Android. Suas notas continuam guardadas e você pode usar o app normalmente.",
        ).assertIsDisplayed()
    }
}
