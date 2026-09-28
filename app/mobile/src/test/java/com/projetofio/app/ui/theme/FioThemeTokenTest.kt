package com.projetofio.app.ui.theme

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Test

class FioThemeTokenTest {
    @Test
    fun sereneLightTokensRemainFrozenAtPv02Values() {
        assertEquals(Color(0xFFF6F1E7), LightBackground)
        assertEquals(Color(0xFFFBF8F1), LightSurface)
        assertEquals(Color(0xFFFFFCF5), LightElevatedSurface)
        assertEquals(Color(0xFF596C5A), LightPrimary)
        assertEquals(Color(0xFFDFE7DA), LightPrimaryContainer)
        assertEquals(Color(0xFF242823), LightOnBackground)
        assertEquals(Color(0xFFD2CCBE), LightOutline)
    }

    @Test
    fun sereneDarkTokensRemainFrozenAtPv02Values() {
        assertEquals(Color(0xFF1C211D), DarkBackground)
        assertEquals(Color(0xFF242A25), DarkSurface)
        assertEquals(Color(0xFF2A302B), DarkElevatedSurface)
        assertEquals(Color(0xFFB2C0A9), DarkPrimary)
        assertEquals(Color(0xFF39463A), DarkPrimaryContainer)
        assertEquals(Color(0xFFECEDE6), DarkOnBackground)
        assertEquals(Color(0xFF4B554C), DarkOutline)
    }

    @Test
    fun cosmicTokensMatchCanonicalSpec() {
        assertEquals(Color(0xFF071D20), CosmicBackground)
        assertEquals(Color(0xFF041417), CosmicBackgroundDeep)
        assertEquals(Color(0xFFD5B773), CosmicPrimary)
        assertEquals(Color(0xD91C3838), CosmicPrimaryContainer)
        assertEquals(Color(0xFFE8D49B), CosmicSecondary)
        assertEquals(Color(0xFFF0E6D2), CosmicOnBackground)
        assertEquals(Color(0xFFB9AE99), CosmicOnSurfaceVariant)
    }

    @Test
    fun serenoCanonicalTokensMatchSpec() {
        assertEquals(Color(0xFF2A3A2C), SerenoOliveDark)
        assertEquals(Color(0xFF16120E), SerenoEspressoDeep)
        assertEquals(Color(0xFFE7D8BA), SerenoPaperCream)
        assertEquals(Color(0xFFC98B43), SerenoAmberDim)
        assertEquals(Color(0xFFC9A86A), SerenoOxidizedGold)
        assertEquals(Color(0xFF8FA87B), SerenoMutedSage)
        assertEquals(Color(0xFF6E4427), SerenoTobaccoBrown)
        assertEquals(Color(0xFF606B6B), SerenoSmokeGrey)
    }

    @Test
    fun sereneLightContrastPairsExceedWcagAaThreshold() {
        val bgRatio = ColorContrast.contrastRatio(LightOnBackground, LightBackground)
        val surfaceRatio = ColorContrast.contrastRatio(LightOnSurface, LightSurface)
        val primaryRatio = ColorContrast.contrastRatio(LightOnPrimary, LightPrimary)
        val containerRatio = ColorContrast.contrastRatio(LightOnPrimaryContainer, LightPrimaryContainer)

        org.junit.Assert.assertTrue("LightOnBackground contrast ratio $bgRatio must be >= 4.5", bgRatio >= 4.5)
        org.junit.Assert.assertTrue("LightOnSurface contrast ratio $surfaceRatio must be >= 4.5", surfaceRatio >= 4.5)
        org.junit.Assert.assertTrue("LightOnPrimary contrast ratio $primaryRatio must be >= 4.5", primaryRatio >= 4.5)
        org.junit.Assert.assertTrue("LightOnPrimaryContainer contrast ratio $containerRatio must be >= 4.5", containerRatio >= 4.5)
    }

    @Test
    fun sereneDarkContrastPairsExceedWcagAaThreshold() {
        val bgRatio = ColorContrast.contrastRatio(DarkOnBackground, DarkBackground)
        val surfaceRatio = ColorContrast.contrastRatio(DarkOnSurface, DarkSurface)
        val primaryRatio = ColorContrast.contrastRatio(DarkOnPrimary, DarkPrimary)
        val containerRatio = ColorContrast.contrastRatio(DarkOnPrimaryContainer, DarkPrimaryContainer)

        org.junit.Assert.assertTrue("DarkOnBackground contrast ratio $bgRatio must be >= 4.5", bgRatio >= 4.5)
        org.junit.Assert.assertTrue("DarkOnSurface contrast ratio $surfaceRatio must be >= 4.5", surfaceRatio >= 4.5)
        org.junit.Assert.assertTrue("DarkOnPrimary contrast ratio $primaryRatio must be >= 4.5", primaryRatio >= 4.5)
        org.junit.Assert.assertTrue("DarkOnPrimaryContainer contrast ratio $containerRatio must be >= 4.5", containerRatio >= 4.5)
    }

    @Test
    fun cosmicContrastPairsExceedWcagAaThreshold() {
        val bgRatio = ColorContrast.contrastRatio(CosmicOnBackground, CosmicBackground)
        val primaryRatio = ColorContrast.contrastRatio(CosmicOnPrimary, CosmicPrimary)
        val secondaryUiRatio = ColorContrast.contrastRatio(CosmicOnSurfaceVariant, CosmicBackground)

        org.junit.Assert.assertTrue("CosmicOnBackground contrast ratio $bgRatio must be >= 4.5", bgRatio >= 4.5)
        org.junit.Assert.assertTrue("CosmicOnPrimary contrast ratio $primaryRatio must be >= 4.5", primaryRatio >= 4.5)
        org.junit.Assert.assertTrue("CosmicOnSurfaceVariant contrast ratio $secondaryUiRatio must be >= 3.0", secondaryUiRatio >= 3.0)
    }

    @Test
    fun serenoCanonicalContrastPairsExceedWcagAaThreshold() {
        val oliveRatio = ColorContrast.contrastRatio(SerenoPaperCream, SerenoOliveDark)
        val deepOliveRatio = ColorContrast.contrastRatio(SerenoPaperCream, SerenoOliveDarkDeep)
        val espressoRatio = ColorContrast.contrastRatio(SerenoPaperCream, SerenoEspressoDeep)
        val amberRatio = ColorContrast.contrastRatio(SerenoEspressoDeep, SerenoAmberDim)
        val goldRatio = ColorContrast.contrastRatio(SerenoEspressoDeep, SerenoOxidizedGold)

        org.junit.Assert.assertTrue("SerenoPaperCream on Olive contrast ratio $oliveRatio must be >= 4.5", oliveRatio >= 4.5)
        org.junit.Assert.assertTrue("SerenoPaperCream on Deep Olive contrast ratio $deepOliveRatio must be >= 4.5", deepOliveRatio >= 4.5)
        org.junit.Assert.assertTrue("SerenoPaperCream on Espresso contrast ratio $espressoRatio must be >= 4.5", espressoRatio >= 4.5)
        org.junit.Assert.assertTrue("SerenoEspressoDeep on Amber contrast ratio $amberRatio must be >= 4.5", amberRatio >= 4.5)
        org.junit.Assert.assertTrue("SerenoEspressoDeep on Gold contrast ratio $goldRatio must be >= 4.5", goldRatio >= 4.5)
    }

    @Test
    fun colorContrastCalculationsFollowMathematicalStandards() {
        val black = Color(0xFF000000)
        val white = Color(0xFFFFFFFF)

        val blackWhiteRatio = ColorContrast.contrastRatio(black, white)
        val whiteBlackRatio = ColorContrast.contrastRatio(white, black)
        val selfRatio = ColorContrast.contrastRatio(SerenoOliveDark, SerenoOliveDark)

        assertEquals(21.0, blackWhiteRatio, 0.05)
        assertEquals(blackWhiteRatio, whiteBlackRatio, 0.001)
        assertEquals(1.0, selfRatio, 0.001)
    }
}
