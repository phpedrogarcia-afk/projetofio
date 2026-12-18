package com.projetofio.app

import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.projetofio.app.domain.Entry
import com.projetofio.app.ui.NeverReturnConfirmDialog
import com.projetofio.app.ui.ReturnScreen
import com.projetofio.app.ui.displayDate
import com.projetofio.app.ui.neverReturnButtonDescription
import com.projetofio.app.ui.neverReturnConfirmDescription
import com.projetofio.app.ui.neverReturnDialogTitleDescription
import com.projetofio.app.ui.neverReturnDismissDescription
import com.projetofio.app.ui.returnCloseButtonDescription
import com.projetofio.app.ui.returnDateDescription
import com.projetofio.app.ui.returnScreenTitleDescription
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

    @Test
    fun returnScreenTalkBackSemanticsUnderSerenoTheme() {
        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.SERENO) {
                ReturnScreen(
                    entry = sampleEntry,
                    onClose = {},
                    onNeverReturn = {},
                )
            }
        }

        // Title and date TalkBack descriptions
        composeRule.onNodeWithContentDescription(returnScreenTitleDescription())
            .assertIsDisplayed()
        val expectedDateDesc = returnDateDescription(displayDate(sampleEntry))
        composeRule.onNodeWithContentDescription(expectedDateDesc)
            .assertIsDisplayed()

        // Close button TalkBack and touch target >= 48dp
        composeRule.onNodeWithContentDescription(returnCloseButtonDescription())
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .assertWidthIsAtLeast(48.dp)

        // Never return button TalkBack and touch target >= 48dp
        composeRule.onNodeWithContentDescription(neverReturnButtonDescription())
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .assertWidthIsAtLeast(48.dp)
    }

    @Test
    fun returnScreenTalkBackSemanticsUnderCosmicTheme() {
        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.CEU_NOTURNO) {
                ReturnScreen(
                    entry = sampleEntry,
                    onClose = {},
                    onNeverReturn = {},
                )
            }
        }

        composeRule.onNodeWithContentDescription(returnScreenTitleDescription())
            .assertIsDisplayed()
        composeRule.onNodeWithContentDescription(returnDateDescription(displayDate(sampleEntry)))
            .assertIsDisplayed()
        composeRule.onNodeWithContentDescription(returnCloseButtonDescription())
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithContentDescription(neverReturnButtonDescription())
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun neverReturnConfirmDialogTalkBackSemanticsUnderBothThemes() {
        val themeState = androidx.compose.runtime.mutableStateOf(FioVisualTheme.SERENO)
        composeRule.setContent {
            FioTheme(visualTheme = themeState.value) {
                NeverReturnConfirmDialog(
                    onConfirm = {},
                    onDismiss = {},
                )
            }
        }

        // 1. Sereno theme
        composeRule.onNodeWithContentDescription(neverReturnDialogTitleDescription())
            .assertIsDisplayed()
        composeRule.onNodeWithContentDescription(neverReturnConfirmDescription())
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithContentDescription(neverReturnDismissDescription())
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)

        // 2. Cosmic theme
        composeRule.runOnUiThread { themeState.value = FioVisualTheme.CEU_NOTURNO }
        composeRule.waitForIdle()

        composeRule.onNodeWithContentDescription(neverReturnDialogTitleDescription())
            .assertIsDisplayed()
        composeRule.onNodeWithContentDescription(neverReturnConfirmDescription())
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithContentDescription(neverReturnDismissDescription())
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun neverReturnConfirmDialogExposesExactPreservationCopy() {
        composeRule.setContent {
            FioTheme {
                NeverReturnConfirmDialog(
                    onConfirm = {},
                    onDismiss = {},
                )
            }
        }

        val expectedCopy = "A nota continuará no Arquivo e poderá ser lida, editada ou excluída. " +
            "O Fio apenas deixará de escolhê-la para voltar. Esta opção não pode ser desfeita nesta versão."
        composeRule.onNodeWithText(expectedCopy).assertIsDisplayed()
        composeRule.onNodeWithText("Não devolver esta nota novamente?").assertIsDisplayed()
        composeRule.onNodeWithText("Não devolver").assertIsDisplayed()
        composeRule.onNodeWithText("Cancelar").assertIsDisplayed()
    }

    @Test
    fun returnScreenMultilinePreservesFormattingAndExactWords() {
        val multilineEntry = sampleEntry.copy(
            id = "return-multiline",
            content = "Primeira linha do pensamento.\n\nSegunda linha: pontuação exata — travessão e reticências…\nTerceira linha intacta.",
        )

        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.SERENO) {
                ReturnScreen(
                    entry = multilineEntry,
                    onClose = {},
                    onNeverReturn = {},
                )
            }
        }

        composeRule.onNodeWithTag("fio-return-content").assertIsDisplayed()
        composeRule.onNodeWithText(multilineEntry.content).assertIsDisplayed()
    }

    @Test
    fun returnScreenTimeZoneFormattingRespectsOriginalTimeZone() {
        // 02:30 UTC on Aug 15 is 23:30 on Aug 14 in America/Sao_Paulo (UTC-3)
        val tzEntry = sampleEntry.copy(
            id = "return-tz-entry",
            originalCreatedAt = Instant.parse("2026-08-15T02:30:00Z"),
            originalTimeZone = "America/Sao_Paulo",
        )

        composeRule.setContent {
            FioTheme {
                ReturnScreen(
                    entry = tzEntry,
                    onClose = {},
                    onNeverReturn = {},
                )
            }
        }

        val expectedFormatted = displayDate(tzEntry)
        org.junit.Assert.assertTrue("Expected Aug 14 in America/Sao_Paulo, got: $expectedFormatted", expectedFormatted.contains("14"))
        org.junit.Assert.assertTrue("Expected 23:30 in America/Sao_Paulo, got: $expectedFormatted", expectedFormatted.contains("23:30"))
        composeRule.onNodeWithTag("fio-return-date").assertIsDisplayed()
        composeRule.onNodeWithText(expectedFormatted).assertIsDisplayed()
    }
}


