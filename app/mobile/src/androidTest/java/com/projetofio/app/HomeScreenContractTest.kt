package com.projetofio.app

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.projetofio.app.domain.ReturnPolicy
import com.projetofio.app.ui.FioUiState
import com.projetofio.app.ui.HomeDatePickerDialog
import com.projetofio.app.ui.HomeEphemeralDialog
import com.projetofio.app.ui.HomeScreenContent
import com.projetofio.app.ui.HomeTimeSheetContent
import com.projetofio.app.ui.ephemeralCancelDescription
import com.projetofio.app.ui.ephemeralConfirmDescription
import com.projetofio.app.ui.ephemeralPresetDescription
import com.projetofio.app.ui.ephemeralRemoveDescription
import com.projetofio.app.ui.theme.FioTheme
import com.projetofio.app.ui.theme.FioVisualTheme
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HomeScreenContractTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val fixedZone = ZoneId.of("UTC")
    private val fixedToday = LocalDate.of(2026, 6, 1)

    @Test
    fun homeScreenContentDisplaysWritingAreaAndSaveButtonRespectsMinimumTouchTarget() {
        var draft = ""

        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.SERENO) {
                HomeScreenContent(
                    state = FioUiState(draftText = draft),
                    padding = PaddingValues(0.dp),
                    onDraftChanged = { draft = it },
                    onSaveEntry = { _, _, _ -> },
                )
            }
        }

        // Writing input is displayed
        composeRule.onNodeWithTag("fio-home-input").assertIsDisplayed()

        // Placeholders in Sereno theme
        composeRule.onNodeWithText("O que está passando pela sua cabeça hoje?").assertIsDisplayed()

        // Secondary triggers respect touch target of at least 48dp
        composeRule.onNodeWithTag("fio-return-policy")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)

        composeRule.onNodeWithTag("fio-lock-trigger")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)

        composeRule.onNodeWithTag("fio-ephemeral-trigger")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)

        // Save button is disabled when draft is blank and respects minimum touch target >= 52dp
        composeRule.onNodeWithTag("fio-home-save-button")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(52.dp)
            .assertIsNotEnabled()
    }

    @Test
    fun homeScreenContentSaveButtonEnablesWithDraftAndTriggersCallback() {
        var savedPolicy: ReturnPolicy? = null
        var savedLockedUntil: Instant? = Instant.MAX
        var savedExpiresAt: Instant? = Instant.MAX

        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.SERENO) {
                HomeScreenContent(
                    state = FioUiState(draftText = "Uma memória preciosa"),
                    padding = PaddingValues(0.dp),
                    onDraftChanged = {},
                    onSaveEntry = { policy, lockedUntil, expiresAt ->
                        savedPolicy = policy
                        savedLockedUntil = lockedUntil
                        savedExpiresAt = expiresAt
                    },
                )
            }
        }

        // Save button is enabled when draft is non-empty
        composeRule.onNodeWithTag("fio-home-save-button")
            .assertIsDisplayed()
            .assertIsEnabled()
            .performClick()

        assertEquals(ReturnPolicy.Someday, savedPolicy)
        assertNull(savedLockedUntil)
        assertNull(savedExpiresAt)
    }

    @Test
    fun homeScreenContentCosmicThemeRendersBranding() {
        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.CEU_NOTURNO) {
                HomeScreenContent(
                    state = FioUiState(draftText = ""),
                    padding = PaddingValues(0.dp),
                    onDraftChanged = {},
                    onSaveEntry = { _, _, _ -> },
                )
            }
        }

        composeRule.onNodeWithText("Fio").assertIsDisplayed()
        composeRule.onNodeWithText("SEUS PENSAMENTOS. GUARDADOS NO TEMPO.").assertIsDisplayed()
    }

    @Test
    fun homeScreenContentSavedNoticeDisplaysFeedback() {
        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.SERENO) {
                HomeScreenContent(
                    state = FioUiState(savedNotice = true),
                    padding = PaddingValues(0.dp),
                    onDraftChanged = {},
                    onSaveEntry = { _, _, _ -> },
                )
            }
        }

        // With 0/1 entries, ADR-044 shows the extended First Capsule copy ("Guardado. O tempo cuida do resto.")
        composeRule.onNodeWithText("Guardado.", substring = true).assertIsDisplayed()
    }

    @Test
    fun homeTimeSheetContentDisplaysAllPresetsAndSelectsOption() {
        var selectedPolicy: ReturnPolicy? = null

        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.SERENO) {
                HomeTimeSheetContent(
                    policy = ReturnPolicy.Someday,
                    onSelectPolicy = { selectedPolicy = it },
                    onOpenDatePicker = {},
                )
            }
        }

        composeRule.onNodeWithTag("fio-time-sheet-title").assertIsDisplayed()

        // All options respect minimum touch target >= 48dp
        listOf(
            "fio-time-option-someday",
            "fio-time-option-7d",
            "fio-time-option-30d",
            "fio-time-option-90d",
            "fio-time-option-365d",
            "fio-time-option-custom-date",
            "fio-time-option-never",
        ).forEach { tag ->
            composeRule.onNodeWithTag(tag)
                .assertIsDisplayed()
                .assertHeightIsAtLeast(48.dp)
        }

        // Select 90 days
        composeRule.onNodeWithTag("fio-time-option-90d").performClick()
        assertEquals(ReturnPolicy.InPeriod(90), selectedPolicy)
    }

    @Test
    fun homeTimeSheetContentCustomDateOptionTriggersDatePickerCallback() {
        var datePickerTriggered = false

        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.SERENO) {
                HomeTimeSheetContent(
                    policy = ReturnPolicy.Someday,
                    onSelectPolicy = {},
                    onOpenDatePicker = { datePickerTriggered = true },
                )
            }
        }

        composeRule.onNodeWithTag("fio-time-option-custom-date").performClick()
        assertTrue(datePickerTriggered)
    }

    @Test
    fun homeDatePickerDialogRespectsConfirmAndCancelActions() {
        var dismissed = false

        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.SERENO) {
                HomeDatePickerDialog(
                    initialDate = LocalDate.of(2026, 7, 15),
                    onDismiss = { dismissed = true },
                    onConfirm = {},
                )
            }
        }

        composeRule.onNodeWithTag("fio-date-picker-dialog").assertIsDisplayed()

        composeRule.onNodeWithTag("fio-date-picker-confirm")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)

        composeRule.onNodeWithTag("fio-date-picker-cancel")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        assertTrue(dismissed)
    }

    @Test
    fun homeEphemeralDialogDisplaysPresetsAndSelectsDuration() {
        var selectedInstant: Instant? = null

        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.SERENO) {
                HomeEphemeralDialog(
                    current = null,
                    lockedUntil = null,
                    onDismiss = {},
                    onSelect = { selectedInstant = it },
                    zoneId = fixedZone,
                    today = fixedToday,
                )
            }
        }

        composeRule.onNodeWithTag("fio-ephemeral-dialog").assertIsDisplayed()
        composeRule.onNodeWithText("Nota efêmera").assertIsDisplayed()

        // Preset chips respect minimum touch target >= 48dp
        composeRule.onNodeWithTag("fio-ephemeral-chip-2")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)

        composeRule.onNodeWithTag("fio-ephemeral-chip-7")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)

        composeRule.onNodeWithTag("fio-ephemeral-chip-30")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        // Summary text displays expiration date: 2026-06-01 + 30 days = 2026-07-01
        composeRule.onNodeWithTag("fio-ephemeral-summary-text").assertIsDisplayed()

        // Confirm button
        composeRule.onNodeWithTag("fio-ephemeral-confirm-button")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .assertIsEnabled()
            .performClick()

        assertNotNull(selectedInstant)
        val expected = LocalDate.of(2026, 7, 1).atStartOfDay(fixedZone).toInstant()
        assertEquals(expected, selectedInstant)
    }

    @Test
    fun homeEphemeralDialogCrossConstraintDisablesConfirmWhenBeforeLock() {
        // Locked until 15 days ahead (2026-06-16)
        val lockInstant = LocalDate.of(2026, 6, 16).atStartOfDay(fixedZone).toInstant()
        var selectedInstant: Instant? = null

        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.SERENO) {
                HomeEphemeralDialog(
                    current = null,
                    lockedUntil = lockInstant,
                    onDismiss = {},
                    onSelect = { selectedInstant = it },
                    zoneId = fixedZone,
                    today = fixedToday,
                )
            }
        }

        // Default is 7 days (2026-06-08), which is BEFORE lock end (2026-06-16)
        // Cross-constraint error notice must appear and confirm button must be disabled (Invariants I-17 and I-26)
        composeRule.onNodeWithTag("fio-ephemeral-error-notice").assertIsDisplayed()
        composeRule.onNodeWithTag("fio-ephemeral-confirm-button").assertIsNotEnabled()

        // Switch to 30 days preset (2026-07-01), which is safely after lock expiration
        composeRule.onNodeWithTag("fio-ephemeral-chip-30").performClick()

        // Error notice disappears and confirm button becomes enabled
        composeRule.onNodeWithTag("fio-ephemeral-error-notice").assertDoesNotExist()
        composeRule.onNodeWithTag("fio-ephemeral-confirm-button")
            .assertIsEnabled()
            .performClick()

        val expected = LocalDate.of(2026, 7, 1).atStartOfDay(fixedZone).toInstant()
        assertEquals(expected, selectedInstant)
    }

    @Test
    fun homeEphemeralDialogRemoveOptionWhenCurrentExists() {
        var selectionCalled = false
        var chosenInstant: Instant? = Instant.MAX

        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.SERENO) {
                HomeEphemeralDialog(
                    current = Instant.parse("2026-07-01T00:00:00Z"),
                    lockedUntil = null,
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

        // "Tornar permanente" button appears when note is currently ephemeral
        composeRule.onNodeWithTag("fio-ephemeral-remove-button")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        assertTrue(selectionCalled)
        assertNull(chosenInstant)
    }

    @Test
    fun homeDatePickerDialogConfirmSelectsInitialDate() {
        var chosenDate: LocalDate? = null
        var dismissed = false

        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.SERENO) {
                HomeDatePickerDialog(
                    initialDate = fixedToday,
                    onDismiss = { dismissed = true },
                    onConfirm = { chosenDate = it },
                )
            }
        }

        composeRule.onNodeWithTag("fio-date-picker-dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("fio-date-picker-headline").assertIsDisplayed()
        composeRule.onNodeWithTag("fio-date-picker-confirm")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        assertEquals(fixedToday, chosenDate)
        assertFalse(dismissed)
    }

    @Test
    fun homeTimeSheetContentCosmicThemeRendersWithAstrolabeOrnament() {
        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.CEU_NOTURNO) {
                HomeTimeSheetContent(
                    policy = ReturnPolicy.Someday,
                    onSelectPolicy = {},
                    onOpenDatePicker = {},
                )
            }
        }

        composeRule.onNodeWithTag("fio-time-sheet-title").assertIsDisplayed()
        composeRule.onNodeWithText("Quando isso pode voltar?").assertIsDisplayed()
        composeRule.onNodeWithTag("fio-time-option-someday")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun homeEphemeralDialogCosmicThemeRendersWithCosmicColorsAndPresetChips() {
        var selectedInstant: Instant? = null

        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.CEU_NOTURNO) {
                HomeEphemeralDialog(
                    current = null,
                    lockedUntil = null,
                    onDismiss = {},
                    onSelect = { selectedInstant = it },
                    zoneId = fixedZone,
                    today = fixedToday,
                )
            }
        }

        composeRule.onNodeWithTag("fio-ephemeral-dialog").assertIsDisplayed()
        composeRule.onNodeWithText("Nota efêmera").assertIsDisplayed()

        // Preset chips respect minimum touch target >= 48dp and expose TalkBack descriptions
        composeRule.onNodeWithContentDescription(ephemeralPresetDescription("2 dias"))
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        composeRule.onNodeWithContentDescription(ephemeralPresetDescription("1 semana"))
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)

        composeRule.onNodeWithContentDescription(ephemeralPresetDescription("1 mês"))
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)

        // Summary text displays expiration date: 2026-06-01 + 2 days = 2026-06-03
        composeRule.onNodeWithTag("fio-ephemeral-summary-text").assertIsDisplayed()
        composeRule.onNodeWithText("Expira em: 3 de junho de 2026").assertIsDisplayed()

        // Confirm button has TalkBack description and >= 48dp height
        val expectedFormattedDate = "3 de junho de 2026"
        composeRule.onNodeWithContentDescription(ephemeralConfirmDescription(expectedFormattedDate))
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .assertIsEnabled()
            .performClick()

        assertNotNull(selectedInstant)
        val expected = LocalDate.of(2026, 6, 3).atStartOfDay(fixedZone).toInstant()
        assertEquals(expected, selectedInstant)
    }

    @Test
    fun homeEphemeralDialogRemoveOptionCosmicTheme() {
        var selectionCalled = false
        var chosenInstant: Instant? = Instant.MAX

        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.CEU_NOTURNO) {
                HomeEphemeralDialog(
                    current = Instant.parse("2026-07-01T00:00:00Z"),
                    lockedUntil = null,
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

        // "Tornar permanente" button has TalkBack description and height >= 48dp
        composeRule.onNodeWithContentDescription(ephemeralRemoveDescription())
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        assertTrue(selectionCalled)
        assertNull(chosenInstant)
    }

    @Test
    fun homeScreenContentTextEntryTriggersOnDraftChangedCallback() {
        var draftReceived = ""

        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.SERENO) {
                HomeScreenContent(
                    state = FioUiState(draftText = ""),
                    padding = PaddingValues(0.dp),
                    onDraftChanged = { draftReceived = it },
                    onSaveEntry = { _, _, _ -> },
                )
            }
        }

        composeRule.onNodeWithTag("fio-home-input")
            .assertIsDisplayed()
            .performTextInput("Pensamento do dia")

        assertEquals("Pensamento do dia", draftReceived)
    }

    @Test
    fun homeScreenContentSavingStateDisablesSaveButtonAndDisplaysProgressText() {
        var saveCalled = false

        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.SERENO) {
                HomeScreenContent(
                    state = FioUiState(draftText = "Nota pronta", saving = true),
                    padding = PaddingValues(0.dp),
                    onDraftChanged = {},
                    onSaveEntry = { _, _, _ -> saveCalled = true },
                )
            }
        }

        composeRule.onNodeWithTag("fio-home-save-button")
            .assertIsDisplayed()
            .assertIsNotEnabled()

        composeRule.onNodeWithText("Guardando…").assertIsDisplayed()
        assertFalse(saveCalled)
    }

    @Test
    fun homeScreenContentRecoverableErrorPillDisplaysErrorText() {
        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.SERENO) {
                HomeScreenContent(
                    state = FioUiState(
                        draftText = "Nota em rascunho",
                        recoverableError = "Falha temporária ao salvar",
                    ),
                    padding = PaddingValues(0.dp),
                    onDraftChanged = {},
                    onSaveEntry = { _, _, _ -> },
                )
            }
        }

        composeRule.onNodeWithText("Falha temporária ao salvar").assertIsDisplayed()
    }

    @Test
    fun homeScreenContentLockTriggerFlowSelectsDurationAndUpdatesPill() {
        var savedLockedUntil: Instant? = null

        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.SERENO) {
                HomeScreenContent(
                    state = FioUiState(draftText = "Nota confidencial"),
                    padding = PaddingValues(0.dp),
                    onDraftChanged = {},
                    onSaveEntry = { _, lockedUntil, _ -> savedLockedUntil = lockedUntil },
                )
            }
        }

        composeRule.onNodeWithText("🔒 Lacrar...").assertIsDisplayed()

        // 1. Open lock dialog and cancel
        composeRule.onNodeWithTag("fio-lock-trigger").performClick()
        composeRule.onNodeWithTag("fio-temporal-lock-dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("fio-lock-cancel-button").performClick()
        composeRule.onNodeWithTag("fio-temporal-lock-dialog").assertDoesNotExist()

        // 2. Open again and confirm 30 days lock
        composeRule.onNodeWithTag("fio-lock-trigger").performClick()
        composeRule.onNodeWithTag("fio-temporal-lock-dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("fio-lock-chip-30").performClick()
        composeRule.onNodeWithTag("fio-lock-confirm-button").performClick()
        composeRule.onNodeWithTag("fio-temporal-lock-dialog").assertDoesNotExist()

        // 3. Pill is updated
        composeRule.onNodeWithText("🔒 Lacrada no tempo").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Nota lacrada no tempo. Toque para alterar ou remover.").assertIsDisplayed()

        // 4. Save entry passes non-null lockedUntil
        composeRule.onNodeWithTag("fio-home-save-button").performClick()
        assertNotNull(savedLockedUntil)
    }

    @Test
    fun homeScreenContentEphemeralTriggerFlowSelectsDurationAndUpdatesPill() {
        var savedExpiresAt: Instant? = null

        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.SERENO) {
                HomeScreenContent(
                    state = FioUiState(draftText = "Nota passageira"),
                    padding = PaddingValues(0.dp),
                    onDraftChanged = {},
                    onSaveEntry = { _, _, expiresAt -> savedExpiresAt = expiresAt },
                )
            }
        }

        composeRule.onNodeWithText("⏳ Validade...").assertIsDisplayed()

        // 1. Open ephemeral dialog
        composeRule.onNodeWithTag("fio-ephemeral-trigger").performClick()
        composeRule.onNodeWithTag("fio-ephemeral-dialog").assertIsDisplayed()

        // 2. Select 7 days preset and confirm
        composeRule.onNodeWithTag("fio-ephemeral-chip-7").performClick()
        composeRule.onNodeWithTag("fio-ephemeral-confirm-button").performClick()
        composeRule.onNodeWithTag("fio-ephemeral-dialog").assertDoesNotExist()

        // 3. Pill is updated
        composeRule.onNodeWithText("⏳ Nota efêmera").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Nota efêmera ativa. Toque para alterar ou tornar permanente.").assertIsDisplayed()

        // 4. Save entry passes non-null expiresAt
        composeRule.onNodeWithTag("fio-home-save-button").performClick()
        assertNotNull(savedExpiresAt)
    }
}
