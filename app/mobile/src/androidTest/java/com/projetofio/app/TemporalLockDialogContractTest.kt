package com.projetofio.app

import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.projetofio.app.ui.TemporalLockDialog
import com.projetofio.app.ui.theme.FioTheme
import com.projetofio.app.ui.theme.FioVisualTheme
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TemporalLockDialogContractTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val fixedZone = ZoneId.of("UTC")
    private val fixedToday = LocalDate.of(2026, 6, 1)

    @Test
    fun temporalLockDialogDisplaysPresetsAndSelectsDuration() {
        var selectedInstant: Instant? = null

        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.SERENO) {
                TemporalLockDialog(
                    onDismiss = {},
                    onSelect = { selectedInstant = it },
                    zoneId = fixedZone,
                    today = fixedToday,
                )
            }
        }

        // Dialog container and title
        composeRule.onNodeWithTag("fio-temporal-lock-dialog").assertIsDisplayed()
        composeRule.onNodeWithText("Lacrar no tempo").assertIsDisplayed()

        // Preset chips have >= 48dp height
        composeRule.onNodeWithTag("fio-lock-chip-7")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)

        composeRule.onNodeWithTag("fio-lock-chip-30")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)

        composeRule.onNodeWithTag("fio-lock-chip-90")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        composeRule.onNodeWithTag("fio-lock-chip-365")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)

        // Summary text updates for 90 days ahead: 2026-06-01 + 90 days = 2026-08-30
        composeRule.onNodeWithTag("fio-lock-summary-text").assertIsDisplayed()

        // Confirm button has >= 48dp height
        composeRule.onNodeWithTag("fio-lock-confirm-button")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .assertIsEnabled()
            .performClick()

        assertNotNull(selectedInstant)
        val expected = LocalDate.of(2026, 8, 30).atStartOfDay(fixedZone).toInstant()
        assertEquals(expected, selectedInstant)
    }

    @Test
    fun temporalLockDialogDismissButtonRespectsCallback() {
        var dismissed = false

        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.SERENO) {
                TemporalLockDialog(
                    onDismiss = { dismissed = true },
                    onSelect = {},
                    zoneId = fixedZone,
                    today = fixedToday,
                )
            }
        }

        composeRule.onNodeWithTag("fio-lock-cancel-button")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        assertTrue(dismissed)
    }

    @Test
    fun temporalLockDialogRemoveLockOptionWhenCurrentExists() {
        var selectionCalled = false
        var chosenInstant: Instant? = Instant.MAX

        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.SERENO) {
                TemporalLockDialog(
                    current = Instant.parse("2026-07-01T00:00:00Z"),
                    onDismiss = {},
                    onSelect = {
                        selectionCalled = true
                        chosenInstant = it
                    },
                    zoneId = fixedZone,
                    today = fixedToday,
                )
            }
        }

        // "Remover lacre" button appears when a lock already exists
        composeRule.onNodeWithTag("fio-lock-remove-button")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        assertTrue(selectionCalled)
        assertNull(chosenInstant)
    }

    @Test
    fun temporalLockDialogCustomDateButtonOpensDatePicker() {
        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.SERENO) {
                TemporalLockDialog(
                    onDismiss = {},
                    onSelect = {},
                    zoneId = fixedZone,
                    today = fixedToday,
                )
            }
        }

        // Click custom date button
        composeRule.onNodeWithTag("fio-lock-custom-date-button")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        // Date picker opens
        composeRule.onNodeWithTag("fio-lock-picker-cancel")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        // Date picker dismisses, returning to lock dialog
        composeRule.onNodeWithTag("fio-temporal-lock-dialog").assertIsDisplayed()
    }

    @Test
    fun temporalLockDialogCrossConstraintDisablesConfirmWhenAfterExpiration() {
        // Expiration is 15 days ahead (2026-06-16)
        val expirationInstant = LocalDate.of(2026, 6, 16).atStartOfDay(fixedZone).toInstant()
        var selectedInstant: Instant? = null

        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.SERENO) {
                TemporalLockDialog(
                    expiresAt = expirationInstant,
                    onDismiss = {},
                    onSelect = { selectedInstant = it },
                    zoneId = fixedZone,
                    today = fixedToday,
                )
            }
        }

        // Default is 30 days (2026-07-01), which is after 2026-06-16 expiration
        // Cross-constraint warning must appear and confirm button must be disabled
        composeRule.onNodeWithText("O lacre deve terminar antes da expiração da nota efêmera.").assertIsDisplayed()
        composeRule.onNodeWithTag("fio-lock-confirm-button").assertIsNotEnabled()

        // Switch to 7 days preset (2026-06-08), which is safely before expiration
        composeRule.onNodeWithTag("fio-lock-chip-7").performClick()

        // Error message disappears and confirm button becomes enabled
        composeRule.onNodeWithText("O lacre deve terminar antes da expiração da nota efêmera.").assertDoesNotExist()
        composeRule.onNodeWithTag("fio-lock-confirm-button")
            .assertIsEnabled()
            .performClick()

        val expected = LocalDate.of(2026, 6, 8).atStartOfDay(fixedZone).toInstant()
        assertEquals(expected, selectedInstant)
    }
}
