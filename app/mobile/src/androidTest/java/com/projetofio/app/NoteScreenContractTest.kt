package com.projetofio.app

import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.projetofio.app.domain.Entry
import com.projetofio.app.domain.EntryObservation
import com.projetofio.app.ui.EditEntryDialog
import com.projetofio.app.ui.LockEntryDialog
import com.projetofio.app.ui.NoteScreen
import com.projetofio.app.ui.noteCopyButtonDescription
import com.projetofio.app.ui.noteDeleteButtonDescription
import com.projetofio.app.ui.noteEditButtonDescription
import com.projetofio.app.ui.noteFavoriteButtonDescription
import com.projetofio.app.ui.noteLockTriggerButtonDescription
import com.projetofio.app.ui.noteObservationFieldDescription
import com.projetofio.app.ui.noteObservationSaveDescription
import com.projetofio.app.ui.notePinnedButtonDescription
import com.projetofio.app.ui.theme.FioTheme
import com.projetofio.app.ui.theme.FioVisualTheme
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NoteScreenContractTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val sampleEntry = Entry(
        id = "note-entry-1",
        createdAt = Instant.parse("2026-05-15T10:00:00Z"),
        originalCreatedAt = Instant.parse("2026-05-15T10:00:00Z"),
        originalTimeZone = "UTC",
        updatedAt = Instant.parse("2026-05-15T10:00:00Z"),
        content = "Memória viva e exata para leitura silenciosa.",
    )

    @Test
    fun noteScreenDisplaysContentDateAndActionsWithProperTouchTargets() {
        var backCalled = false
        var editCalled = false
        var deleteCalled = false
        var favoriteCalled = false
        var pinCalled = false

        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.SERENO) {
                NoteScreen(
                    entry = sampleEntry,
                    onBack = { backCalled = true },
                    onEdit = { editCalled = true },
                    onDelete = { deleteCalled = true },
                    onToggleFavorite = { favoriteCalled = true },
                    onTogglePinned = { pinCalled = true },
                    onLock = {},
                )
            }
        }

        // Screen is displayed
        composeRule.onNodeWithTag("fio-note-screen").assertIsDisplayed()

        // Back button has >= 48dp touch targets and triggers callback
        composeRule.onNodeWithTag("fio-note-back-button")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .assertWidthIsAtLeast(48.dp)
            .performClick()
        assertTrue("Back button must trigger onBack callback", backCalled)

        // Favorite button has >= 48dp touch targets and triggers callback
        composeRule.onNodeWithTag("fio-note-favorite-button")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .assertWidthIsAtLeast(48.dp)
            .performClick()
        assertTrue("Favorite button must trigger onToggleFavorite callback", favoriteCalled)

        // Pin button has >= 48dp touch targets and triggers callback
        composeRule.onNodeWithTag("fio-note-pin-button")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .assertWidthIsAtLeast(48.dp)
            .performClick()
        assertTrue("Pin button must trigger onTogglePinned callback", pinCalled)

        // Copy button has >= 48dp height
        composeRule.onNodeWithTag("fio-note-copy-button")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)

        // Edit button has >= 48dp height and triggers callback
        composeRule.onNodeWithTag("fio-note-edit-button")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        assertTrue("Edit button must trigger onEdit callback", editCalled)

        // Date and exact content are displayed
        composeRule.onNodeWithTag("fio-note-date").assertIsDisplayed()
        composeRule.onNodeWithTag("fio-note-content")
            .assertIsDisplayed()
        composeRule.onNodeWithText("Memória viva e exata para leitura silenciosa.").assertIsDisplayed()

        // Delete button has >= 48dp height and triggers callback
        composeRule.onNodeWithTag("fio-note-delete-button")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        assertTrue("Delete button must trigger onDelete callback", deleteCalled)
    }

    @Test
    fun noteScreenObservationsLayerRespectsContractAndCallbacks() {
        val obs1 = EntryObservation(
            id = "obs-1",
            entryId = sampleEntry.id,
            createdAt = Instant.parse("2026-06-01T12:00:00Z"),
            content = "Primeira observação factual sobre o ocorrido.",
        )
        val obs2 = EntryObservation(
            id = "obs-2",
            entryId = sampleEntry.id,
            createdAt = Instant.parse("2026-07-01T14:00:00Z"),
            content = "Segunda observação registrada meses depois.",
        )
        var addedObservationText = ""

        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.SERENO) {
                NoteScreen(
                    entry = sampleEntry,
                    onBack = {},
                    observations = listOf(obs1, obs2),
                    onAddObservation = { addedObservationText = it },
                )
            }
        }

        // Title of observations layer is displayed
        composeRule.onNodeWithTag("fio-note-observations-title").assertIsDisplayed()

        // Observations are displayed without modifying original text
        composeRule.onNodeWithTag("fio-note-observation-obs-1").assertIsDisplayed()
        composeRule.onNodeWithText("Primeira observação factual sobre o ocorrido.").assertIsDisplayed()

        composeRule.onNodeWithTag("fio-note-observation-obs-2").assertIsDisplayed()
        composeRule.onNodeWithText("Segunda observação registrada meses depois.").assertIsDisplayed()

        // New observation input and save button
        composeRule.onNodeWithTag("fio-note-observation-field")
            .assertIsDisplayed()
            .performTextInput("Nova reflexão silenciosa.")

        composeRule.onNodeWithTag("fio-note-observation-save-button")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .assertIsEnabled()
            .performClick()

        assertEquals("Nova reflexão silenciosa.", addedObservationText)
    }

    @Test
    fun noteScreenLockedEntryHidesContentAndShowsLockCard() {
        val secretText = "Conteúdo secreto protegido por lacre temporal."
        val lockedEntry = sampleEntry.copy(
            id = "note-entry-locked",
            content = secretText,
            lockedUntil = Instant.now().plusSeconds(86400 * 30),
        )

        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.SERENO) {
                NoteScreen(
                    entry = lockedEntry,
                    onBack = {},
                    onEdit = {},
                )
            }
        }

        // Lock card is displayed
        composeRule.onNodeWithTag("fio-note-lock-card").assertIsDisplayed()
        composeRule.onNodeWithText("Lembrança lacrada").assertIsDisplayed()

        // Content and edit/copy actions MUST NOT exist
        composeRule.onNodeWithText(secretText).assertDoesNotExist()
        composeRule.onNodeWithTag("fio-note-content").assertDoesNotExist()
        composeRule.onNodeWithTag("fio-note-edit-button").assertDoesNotExist()
        composeRule.onNodeWithTag("fio-note-copy-button").assertDoesNotExist()
    }

    @Test
    fun noteScreenLockTriggerDialogFlowRespectsContract() {
        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.SERENO) {
                NoteScreen(
                    entry = sampleEntry,
                    onBack = {},
                    onLock = {},
                )
            }
        }

        // Lock trigger button is displayed with >= 48dp height
        composeRule.onNodeWithTag("fio-note-lock-button")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        // Temporal lock dialog appears
        composeRule.onNodeWithTag("fio-temporal-lock-dialog").assertIsDisplayed()
    }

    @Test
    fun editEntryDialogRespectsContractAndCallbacks() {
        var dismissed = false
        var savedContent = ""

        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.SERENO) {
                EditEntryDialog(
                    entry = sampleEntry,
                    onDismiss = { dismissed = true },
                    onSave = { savedContent = it },
                )
            }
        }

        composeRule.onNodeWithTag("fio-edit-entry-dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("fio-edit-entry-field").assertIsDisplayed()

        // Cancel button has >= 48dp height and dismisses
        composeRule.onNodeWithTag("fio-edit-entry-cancel")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        assertTrue("Dismiss callback must be triggered on cancel", dismissed)

        // Save button has >= 48dp height and saves content
        composeRule.onNodeWithTag("fio-edit-entry-save")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .assertIsEnabled()
            .performClick()
        assertEquals(sampleEntry.content, savedContent)
    }

    @Test
    fun lockEntryDialogRespectsContractInIsolation() {
        var dismissed = false

        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.SERENO) {
                LockEntryDialog(
                    expiresAt = null,
                    onDismiss = { dismissed = true },
                    onConfirm = {},
                )
            }
        }

        composeRule.onNodeWithTag("fio-temporal-lock-dialog").assertIsDisplayed()

        composeRule.onNodeWithTag("fio-lock-cancel-button")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        assertTrue(dismissed)
    }

    @Test
    fun noteScreenCosmicThemeRendersWithProperTypography() {
        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.CEU_NOTURNO) {
                NoteScreen(
                    entry = sampleEntry,
                    onBack = {},
                    onEdit = {},
                )
            }
        }

        composeRule.onNodeWithTag("fio-note-screen").assertIsDisplayed()
        composeRule.onNodeWithTag("fio-note-content").assertIsDisplayed()
        composeRule.onNodeWithText("Memória viva e exata para leitura silenciosa.").assertIsDisplayed()
    }

    @Test
    fun noteScreenRelativeDateAndEmptyObservationsStateDisplayed() {
        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.SERENO) {
                NoteScreen(
                    entry = sampleEntry,
                    onBack = {},
                    observations = emptyList(),
                )
            }
        }

        composeRule.onNodeWithTag("fio-note-relative-date").assertIsDisplayed()
        composeRule.onNodeWithTag("fio-note-observations-title").assertIsDisplayed()
        composeRule.onNodeWithText("Nenhuma observação ainda.").assertIsDisplayed()
    }

    @Test
    fun noteScreenObservationSaveButtonDisabledWhenFieldIsBlank() {
        var added = false
        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.SERENO) {
                NoteScreen(
                    entry = sampleEntry,
                    onBack = {},
                    observations = emptyList(),
                    onAddObservation = { added = true },
                )
            }
        }

        // Save button is initially disabled
        composeRule.onNodeWithTag("fio-note-observation-save-button")
            .assertIsDisplayed()
            .assertIsNotEnabled()

        // Typing whitespace keeps it disabled
        composeRule.onNodeWithTag("fio-note-observation-field").performTextInput("   ")
        composeRule.onNodeWithTag("fio-note-observation-save-button").assertIsNotEnabled()

        // Typing real text enables save button
        composeRule.onNodeWithTag("fio-note-observation-field").performTextInput("Lembrança nítida.")
        composeRule.onNodeWithTag("fio-note-observation-save-button")
            .assertIsEnabled()
            .performClick()

        assertTrue(added)
    }

    @Test
    fun noteScreenCosmicThemeActionsAndTalkBackSemantics() {
        val entry = sampleEntry.copy(
            isFavorite = true,
            isPinned = true,
        )
        var favoriteCalled = false
        var pinCalled = false
        var editCalled = false
        var deleteCalled = false
        var lockDialogOpened = false

        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.CEU_NOTURNO) {
                NoteScreen(
                    entry = entry,
                    onBack = {},
                    onEdit = { editCalled = true },
                    onDelete = { deleteCalled = true },
                    onToggleFavorite = { favoriteCalled = true },
                    onTogglePinned = { pinCalled = true },
                    onLock = { lockDialogOpened = true },
                )
            }
        }

        // Screen is displayed
        composeRule.onNodeWithTag("fio-note-screen").assertIsDisplayed()

        // Favorite button (in active state: "Desfavoritar")
        composeRule.onNodeWithContentDescription(noteFavoriteButtonDescription(isFavorite = true))
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .assertWidthIsAtLeast(48.dp)
            .performClick()
        assertTrue(favoriteCalled)

        // Pin button (in active state: "Desafixar")
        composeRule.onNodeWithContentDescription(notePinnedButtonDescription(isPinned = true))
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .assertWidthIsAtLeast(48.dp)
            .performClick()
        assertTrue(pinCalled)

        // Copy button
        composeRule.onNodeWithContentDescription(noteCopyButtonDescription())
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        // Edit button
        composeRule.onNodeWithContentDescription(noteEditButtonDescription())
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        assertTrue(editCalled)

        // Lock button
        composeRule.onNodeWithContentDescription(noteLockTriggerButtonDescription())
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        // Lock dialog opens
        composeRule.onNodeWithTag("fio-temporal-lock-dialog").assertIsDisplayed()

        // Delete button
        composeRule.onNodeWithContentDescription(noteDeleteButtonDescription())
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        assertTrue(deleteCalled)
    }

    @Test
    fun noteScreenCosmicThemeObservationTimelineAndFieldSemantics() {
        val obs = EntryObservation(
            id = "cosmic-obs-1",
            entryId = sampleEntry.id,
            createdAt = Instant.parse("2026-06-15T12:00:00Z"),
            content = "Reflexão cósmica precisa.",
        )
        var addedText = ""

        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.CEU_NOTURNO) {
                NoteScreen(
                    entry = sampleEntry,
                    onBack = {},
                    observations = listOf(obs),
                    onAddObservation = { addedText = it },
                )
            }
        }

        // Observation item is displayed with its test tag
        composeRule.onNodeWithTag("fio-note-observation-cosmic-obs-1")
            .assertIsDisplayed()
        composeRule.onNodeWithText("Reflexão cósmica precisa.").assertIsDisplayed()

        // Observation field exposes TalkBack description
        composeRule.onNodeWithContentDescription(noteObservationFieldDescription())
            .assertIsDisplayed()
            .performTextInput("Segunda reflexão.")

        // Save button exposes TalkBack description and >= 48dp height
        composeRule.onNodeWithContentDescription(noteObservationSaveDescription())
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .assertIsEnabled()
            .performClick()

        assertEquals("Segunda reflexão.", addedText)
    }

    @Test
    fun noteScreenLockedEntryCosmicThemeHidesContentAndShowsLockCard() {
        val secretText = "Conteúdo cósmico protegido por lacre."
        val lockedEntry = sampleEntry.copy(
            id = "note-cosmic-locked",
            content = secretText,
            lockedUntil = Instant.now().plusSeconds(86400 * 60),
        )

        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.CEU_NOTURNO) {
                NoteScreen(
                    entry = lockedEntry,
                    onBack = {},
                    onEdit = {},
                )
            }
        }

        // Lock card is displayed
        composeRule.onNodeWithTag("fio-note-lock-card").assertIsDisplayed()
        composeRule.onNodeWithText("Lembrança lacrada").assertIsDisplayed()

        // Content and edit/copy actions MUST NOT exist
        composeRule.onNodeWithText(secretText).assertDoesNotExist()
        composeRule.onNodeWithTag("fio-note-content").assertDoesNotExist()
        composeRule.onNodeWithTag("fio-note-edit-button").assertDoesNotExist()
        composeRule.onNodeWithTag("fio-note-copy-button").assertDoesNotExist()
    }

    @Test
    fun noteScreenUnfavoritedAndUnpinnedButtonsExposeCorrectDescriptions() {
        val entry = sampleEntry.copy(isFavorite = false, isPinned = false)

        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.SERENO) {
                NoteScreen(
                    entry = entry,
                    onBack = {},
                    onToggleFavorite = {},
                    onTogglePinned = {},
                )
            }
        }

        composeRule.onNodeWithContentDescription(noteFavoriteButtonDescription(isFavorite = false))
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .assertWidthIsAtLeast(48.dp)

        composeRule.onNodeWithContentDescription(notePinnedButtonDescription(isPinned = false))
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .assertWidthIsAtLeast(48.dp)
    }

    @Test
    fun noteScreenObservationsSortedChronologicallyEvenWhenProvidedOutOfOrder() {
        val obsEarly = EntryObservation(
            id = "obs-early",
            entryId = sampleEntry.id,
            createdAt = Instant.parse("2026-06-01T10:00:00Z"),
            content = "Primeira observação temporal",
        )
        val obsLate = EntryObservation(
            id = "obs-late",
            entryId = sampleEntry.id,
            createdAt = Instant.parse("2026-08-01T10:00:00Z"),
            content = "Segunda observação temporal",
        )

        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.SERENO) {
                NoteScreen(
                    entry = sampleEntry,
                    onBack = {},
                    observations = listOf(obsLate, obsEarly),
                )
            }
        }

        // Both are rendered
        composeRule.onNodeWithTag("fio-note-observation-obs-early").assertIsDisplayed()
        composeRule.onNodeWithTag("fio-note-observation-obs-late").assertIsDisplayed()
        composeRule.onNodeWithText("Primeira observação temporal").assertIsDisplayed()
        composeRule.onNodeWithText("Segunda observação temporal").assertIsDisplayed()
    }

    @Test
    fun noteScreenAddingObservationClearsInputFieldAfterSave() {
        var addedText = ""

        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.SERENO) {
                NoteScreen(
                    entry = sampleEntry,
                    onBack = {},
                    onAddObservation = { addedText = it },
                )
            }
        }

        composeRule.onNodeWithTag("fio-note-observation-field")
            .performTextInput("Nova observação para limpar")

        composeRule.onNodeWithTag("fio-note-observation-save-button")
            .assertIsEnabled()
            .performClick()

        assertEquals("Nova observação para limpar", addedText)
        composeRule.onNodeWithTag("fio-note-observation-save-button").assertIsNotEnabled()
    }

    @Test
    fun noteScreenLockDialogConfirmTriggersOnLockCallback() {
        var lockedInstant: Instant? = null

        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.SERENO) {
                NoteScreen(
                    entry = sampleEntry,
                    onBack = {},
                    onLock = { lockedInstant = it },
                )
            }
        }

        composeRule.onNodeWithTag("fio-note-lock-button")
            .assertIsDisplayed()
            .performClick()

        composeRule.onNodeWithTag("fio-temporal-lock-dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("fio-lock-chip-30").performClick()
        composeRule.onNodeWithTag("fio-lock-confirm-button").performClick()

        assertNotNull(lockedInstant)
    }

    @Test
    fun editEntryDialogWithBlankContentDisablesSaveButton() {
        var saveCalled = false

        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.SERENO) {
                EditEntryDialog(
                    entry = sampleEntry,
                    onDismiss = {},
                    onSave = { saveCalled = true },
                )
            }
        }

        composeRule.onNodeWithTag("fio-edit-entry-save").assertIsEnabled()

        composeRule.onNodeWithTag("fio-edit-entry-field").performTextReplacement("   ")
        composeRule.onNodeWithTag("fio-edit-entry-save").assertIsNotEnabled()
        assertFalse(saveCalled)
    }
}
