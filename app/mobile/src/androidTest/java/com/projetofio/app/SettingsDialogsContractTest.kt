package com.projetofio.app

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
import com.projetofio.app.ui.PermanentDeleteDialog
import com.projetofio.app.ui.ReturnsConsentDialog
import com.projetofio.app.ui.RollbackImportDialog
import com.projetofio.app.ui.theme.FioTheme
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
}
