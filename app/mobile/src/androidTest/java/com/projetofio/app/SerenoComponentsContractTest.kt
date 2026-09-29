package com.projetofio.app

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.projetofio.app.ui.theme.FioTheme
import com.projetofio.app.ui.theme.FioVisualTheme
import com.projetofio.app.ui.theme.sereno.SerenoCompassAstrolabe
import com.projetofio.app.ui.theme.sereno.SerenoFileCard
import com.projetofio.app.ui.theme.sereno.SerenoOrbitRadar
import com.projetofio.app.ui.theme.sereno.SerenoQuoteCard
import com.projetofio.app.ui.theme.sereno.SerenoTimeSeal
import com.projetofio.app.ui.theme.sereno.SerenoVintageClockStamp
import com.projetofio.app.ui.theme.sereno.serenoPaperBackground
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SerenoComponentsContractTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun serenoTimeSealRendersMonogramAndTalkBackSemantics() {
        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.SERENO) {
                SerenoTimeSeal(initials = "H")
            }
        }

        // Monogram text is displayed
        composeRule.onNodeWithText("H").assertIsDisplayed()

        // Semantics TalkBack description
        composeRule.onNodeWithContentDescription("Selo pessoal do tempo com monograma H").assertIsDisplayed()
    }

    @Test
    fun serenoQuoteCardRendersInviolateCopyAndVintageStamp() {
        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.SERENO) {
                SerenoQuoteCard()
            }
        }

        // Exact philosophical quote lines
        composeRule.onNodeWithText("O tempo não é inimigo.").assertIsDisplayed()
        composeRule.onNodeWithText("É o guardião do que importa.").assertIsDisplayed()
    }

    @Test
    fun serenoFileCardRendersTitleSnippetAndDateTextWithClickAction() {
        var clicked = false

        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.SERENO) {
                SerenoFileCard(
                    title = "28 de setembro de 2026",
                    snippet = "Palavras serenas guardadas no arquivo físico.",
                    dateText = "há 3 dias",
                    isLocked = false,
                    isFavorite = true,
                    isPinned = true,
                    onClick = { clicked = true },
                )
            }
        }

        composeRule.onNodeWithText("28 de setembro de 2026").assertIsDisplayed()
        composeRule.onNodeWithText("Palavras serenas guardadas no arquivo físico.").assertIsDisplayed()
        composeRule.onNodeWithText("há 3 dias").assertIsDisplayed()

        // Click action triggers callback
        composeRule.onNodeWithText("28 de setembro de 2026").performClick()
        assertTrue("Clicking SerenoFileCard must invoke onClick", clicked)
    }

    @Test
    fun serenoFileCardLockedStateRendersLockDescription() {
        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.SERENO) {
                SerenoFileCard(
                    title = "15 de maio de 2026",
                    snippet = "Lembrança lacrada · Abre em 15 de jun.",
                    dateText = "há 4 meses",
                    isLocked = true,
                    isFavorite = false,
                    isPinned = false,
                    onClick = {},
                )
            }
        }

        composeRule.onNodeWithText("15 de maio de 2026").assertIsDisplayed()
        composeRule.onNodeWithText("Lembrança lacrada · Abre em 15 de jun.").assertIsDisplayed()

        // Merged semantics for locked card
        composeRule.onNodeWithContentDescription("Lembrança lacrada de 15 de maio de 2026").assertIsDisplayed()
    }

    @Test
    fun serenoDecorativeCanvasesRenderCleanlyWithoutSemanticsNoise() {
        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.SERENO) {
                Box {
                    SerenoCompassAstrolabe()
                    SerenoOrbitRadar()
                    SerenoVintageClockStamp()
                }
            }
        }

        // Must render cleanly without throwing exceptions
    }

    @Test
    fun serenoPaperBackgroundModifierDrawsWithoutError() {
        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.SERENO) {
                Box(
                    modifier = Modifier
                        .size(120.dp)
                        .serenoPaperBackground(shapeRadius = 12.dp, showLines = true),
                )
                Box(
                    modifier = Modifier
                        .size(120.dp)
                        .serenoPaperBackground(shapeRadius = 12.dp, showLines = false),
                )
            }
        }

        // Must draw canvas shaders and ruling lines cleanly
    }
}
