package com.projetofio.app

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.projetofio.app.application.ImportPreview
import com.projetofio.app.application.ImportPreviewItem
import com.projetofio.app.domain.AppSettings
import com.projetofio.app.domain.ImportBatch
import com.projetofio.app.domain.ImportBatchStatus
import com.projetofio.app.domain.ImportCandidate
import com.projetofio.app.domain.ImportSource
import com.projetofio.app.domain.ReturnConsentState
import com.projetofio.app.ui.FioUiState
import com.projetofio.app.ui.ImportSettingsPage
import com.projetofio.app.ui.PermanentDeleteDialog
import com.projetofio.app.ui.ReturnsConsentDialog
import com.projetofio.app.ui.ReturnsSettingsPage
import com.projetofio.app.ui.RollbackImportDialog
import com.projetofio.app.ui.theme.FioTheme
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
}
