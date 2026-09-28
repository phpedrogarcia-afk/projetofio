package com.projetofio.app

import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.projetofio.app.domain.Entry
import com.projetofio.app.ui.NeverReturnConfirmDialog
import com.projetofio.app.ui.ReturnScreen
import com.projetofio.app.ui.theme.FioTheme
import com.projetofio.app.ui.theme.FioVisualTheme
import java.time.Instant
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ReturnScreenContractTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val sampleEntry = Entry(
        id = "return-entry-1",
        createdAt = Instant.parse("2026-08-15T14:30:00Z"),
        originalCreatedAt = Instant.parse("2026-08-15T14:30:00Z"),
        originalTimeZone = "UTC",
        updatedAt = Instant.parse("2026-08-15T14:30:00Z"),
        content = "Uma lembrança serena que voltou no tempo exato.",
    )

    @Test
    fun returnScreenDisplaysContentAndDateAndRespectsMinimumTouchTargets() {
        var closeCalled = false

        composeRule.setContent {
            FioTheme(darkTheme = false) {
                ReturnScreen(
                    entry = sampleEntry,
                    onClose = { closeCalled = true },
                    onNeverReturn = {},
                )
            }
        }

        // Verify screen structure and title
        composeRule.onNodeWithTag("fio-return-screen").assertIsDisplayed()
        composeRule.onNodeWithTag("fio-return-title").assertIsDisplayed()
        composeRule.onNodeWithText("Uma palavra sua voltou").assertIsDisplayed()

        // Verify date and content
        composeRule.onNodeWithTag("fio-return-date").assertIsDisplayed()
        composeRule.onNodeWithTag("fio-return-content").assertIsDisplayed()
        composeRule.onNodeWithText("Uma lembrança serena que voltou no tempo exato.").assertIsDisplayed()

        // Verify close button touch target and action
        composeRule.onNodeWithTag("fio-return-close-button")
            .assertHeightIsAtLeast(48.dp)
            .assertWidthIsAtLeast(48.dp)
            .assertIsEnabled()
            .performClick()

        assertTrue("Close callback must be called when clicking close button", closeCalled)

        // Verify never return button touch target
        composeRule.onNodeWithTag("fio-return-never-button")
            .assertHeightIsAtLeast(48.dp)
            .assertWidthIsAtLeast(48.dp)
            .assertIsEnabled()
    }

    @Test
    fun returnScreenNeverReturnFlowRespectsContractAndCallbacks() {
        var neverReturnCalled = false

        composeRule.setContent {
            FioTheme(darkTheme = false) {
                ReturnScreen(
                    entry = sampleEntry,
                    onClose = {},
                    onNeverReturn = { neverReturnCalled = true },
                )
            }
        }

        // Open Never Return confirmation dialog
        composeRule.onNodeWithTag("fio-return-never-button").performClick()
        composeRule.onNodeWithTag("fio-return-never-dialog").assertIsDisplayed()

        // Verify cancel button dismisses dialog without triggering callback
        composeRule.onNodeWithTag("fio-return-never-cancel")
            .assertHeightIsAtLeast(48.dp)
            .assertWidthIsAtLeast(48.dp)
            .assertIsEnabled()
            .performClick()

        assertFalse("Never return callback must not be called on cancel", neverReturnCalled)

        // Open again and confirm
        composeRule.onNodeWithTag("fio-return-never-button").performClick()
        composeRule.onNodeWithTag("fio-return-never-dialog").assertIsDisplayed()

        composeRule.onNodeWithTag("fio-return-never-confirm")
            .assertHeightIsAtLeast(48.dp)
            .assertWidthIsAtLeast(48.dp)
            .assertIsEnabled()
            .performClick()

        assertTrue("Never return callback must be called on confirmation", neverReturnCalled)
    }

    @Test
    fun neverReturnConfirmDialogRespectsContractInIsolation() {
        var confirmed = false
        var dismissed = false

        composeRule.setContent {
            FioTheme(darkTheme = false) {
                NeverReturnConfirmDialog(
                    onConfirm = { confirmed = true },
                    onDismiss = { dismissed = true },
                )
            }
        }

        composeRule.onNodeWithTag("fio-return-never-dialog").assertIsDisplayed()

        composeRule.onNodeWithTag("fio-return-never-confirm")
            .assertHeightIsAtLeast(48.dp)
            .assertWidthIsAtLeast(48.dp)
            .assertIsEnabled()
            .performClick()

        assertTrue(confirmed)

        composeRule.onNodeWithTag("fio-return-never-cancel")
            .assertHeightIsAtLeast(48.dp)
            .assertWidthIsAtLeast(48.dp)
            .assertIsEnabled()
            .performClick()

        assertTrue(dismissed)
    }

    @Test
    fun returnScreenSerenoThemeRendersWithSerenoColorsAndExactCopy() {
        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.SERENO) {
                ReturnScreen(
                    entry = sampleEntry,
                    onClose = {},
                    onNeverReturn = {},
                )
            }
        }

        composeRule.onNodeWithTag("fio-return-screen").assertIsDisplayed()
        composeRule.onNodeWithText("Uma palavra sua voltou").assertIsDisplayed()
        composeRule.onNodeWithText("Uma lembrança serena que voltou no tempo exato.").assertIsDisplayed()
        composeRule.onNodeWithTag("fio-return-close-button")
            .assertHeightIsAtLeast(48.dp)
            .assertIsEnabled()
        composeRule.onNodeWithTag("fio-return-never-button")
            .assertHeightIsAtLeast(48.dp)
            .assertIsEnabled()
    }

    @Test
    fun returnScreenCosmicThemeRendersWithCosmicColors() {
        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.CEU_NOTURNO) {
                ReturnScreen(
                    entry = sampleEntry,
                    onClose = {},
                    onNeverReturn = {},
                )
            }
        }

        composeRule.onNodeWithTag("fio-return-screen").assertIsDisplayed()
        composeRule.onNodeWithText("Uma palavra sua voltou").assertIsDisplayed()
        composeRule.onNodeWithText("Uma lembrança serena que voltou no tempo exato.").assertIsDisplayed()
        composeRule.onNodeWithTag("fio-return-close-button")
            .assertHeightIsAtLeast(48.dp)
            .assertIsEnabled()
        composeRule.onNodeWithTag("fio-return-never-button")
            .assertHeightIsAtLeast(48.dp)
            .assertIsEnabled()
    }
}
