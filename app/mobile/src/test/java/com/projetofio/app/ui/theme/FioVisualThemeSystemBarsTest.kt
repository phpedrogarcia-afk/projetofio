package com.projetofio.app.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FioVisualThemeSystemBarsTest {

    @Test
    fun resolveFioThemeProfileForSereno() {
        val profile = resolveFioThemeProfile(FioVisualTheme.SERENO)
        assertEquals(FioVisualTheme.SERENO, profile.visualTheme)
        assertTrue(profile.isSereno)
        assertFalse(profile.isCosmic)
        assertEquals(0.94f, profile.glassAlpha, 0.001f)
        assertEquals(0.18f, profile.ornamentAlpha, 0.001f)
    }

    @Test
    fun resolveFioThemeProfileForCeuNoturno() {
        val profile = resolveFioThemeProfile(FioVisualTheme.CEU_NOTURNO)
        assertEquals(FioVisualTheme.CEU_NOTURNO, profile.visualTheme)
        assertFalse(profile.isSereno)
        assertTrue(profile.isCosmic)
        assertEquals(0.88f, profile.glassAlpha, 0.001f)
        assertEquals(0.24f, profile.ornamentAlpha, 0.001f)
    }

    @Test
    fun resolveSystemBarsConfigurationCeuNoturnoAlwaysUsesLightIcons() {
        val dayConfig = resolveSystemBarsConfiguration(FioVisualTheme.CEU_NOTURNO, isNightMode = false)
        val nightConfig = resolveSystemBarsConfiguration(FioVisualTheme.CEU_NOTURNO, isNightMode = true)

        assertEquals(CosmicBackground, dayConfig.backgroundColor)
        assertTrue(dayConfig.useLightIcons)

        assertEquals(CosmicBackground, nightConfig.backgroundColor)
        assertTrue(nightConfig.useLightIcons)
    }

    @Test
    fun resolveSystemBarsConfigurationSerenoAdaptsToNightMode() {
        val dayConfig = resolveSystemBarsConfiguration(FioVisualTheme.SERENO, isNightMode = false)
        val nightConfig = resolveSystemBarsConfiguration(FioVisualTheme.SERENO, isNightMode = true)

        assertEquals(LightBackground, dayConfig.backgroundColor)
        assertFalse(dayConfig.useLightIcons)

        assertEquals(DarkBackground, nightConfig.backgroundColor)
        assertTrue(nightConfig.useLightIcons)
    }

    @Test
    fun systemBarsIconColorContrastsMeetWcagAaRequirements() {
        val ceuConfig = resolveSystemBarsConfiguration(FioVisualTheme.CEU_NOTURNO, isNightMode = false)
        // Cosmic system bars use light icons (Color.White)
        val ceuIconColor = if (ceuConfig.useLightIcons) Color.White else Color.Black
        assertTrue(ColorContrast.meetsWcagAaNormalText(ceuIconColor, ceuConfig.backgroundColor))

        val serenoDayConfig = resolveSystemBarsConfiguration(FioVisualTheme.SERENO, isNightMode = false)
        // Sereno day system bars use dark icons (Color.Black)
        val serenoDayIconColor = if (serenoDayConfig.useLightIcons) Color.White else Color.Black
        assertTrue(ColorContrast.meetsWcagAaNormalText(serenoDayIconColor, serenoDayConfig.backgroundColor))

        val serenoNightConfig = resolveSystemBarsConfiguration(FioVisualTheme.SERENO, isNightMode = true)
        // Sereno night system bars use light icons (Color.White)
        val serenoNightIconColor = if (serenoNightConfig.useLightIcons) Color.White else Color.Black
        assertTrue(ColorContrast.meetsWcagAaNormalText(serenoNightIconColor, serenoNightConfig.backgroundColor))
    }

    @Test
    fun fioSpaceTokensFollowStrictTouchTargetAndProgressionInvariants() {
        // FioSpace.s7 must meet or exceed minimum touch target 48.dp
        assertTrue(FioSpace.s7 >= 48.dp)

        // Spacing scale monotonicity for fundamental steps
        assertTrue(FioSpace.s1 < FioSpace.s2)
        assertTrue(FioSpace.s2 < FioSpace.s3)
        assertTrue(FioSpace.s3 < FioSpace.s4)
        assertTrue(FioSpace.s4 < FioSpace.s5)
        assertTrue(FioSpace.s5 < FioSpace.s6)
        assertTrue(FioSpace.s6 < FioSpace.s7)

        // All tokens strictly positive
        assertTrue(FioSpace.s1.value > 0f)
        assertTrue(FioSpace.s8.value > 0f)
    }

    @Test
    fun fioRadiusTokensFollowStrictHierarchy() {
        // MD (chips/inputs) < LG (buttons/sheets) < FULL (pills/badges)
        assertTrue(FioRadius.md < FioRadius.lg)
        assertTrue(FioRadius.lg < FioRadius.full)
        assertEquals(999.dp, FioRadius.full)
        assertEquals(20.dp, FioRadius.lg)
        assertEquals(12.dp, FioRadius.md)
    }

    @Test
    fun systemBarsConfigContractAndThemeMutualExclusion() {
        val configA = SystemBarsConfig(backgroundColor = CosmicBackground, useLightIcons = true)
        val configB = SystemBarsConfig(backgroundColor = CosmicBackground, useLightIcons = true)
        val configC = SystemBarsConfig(backgroundColor = LightBackground, useLightIcons = false)

        assertEquals(configA, configB)
        assertEquals(configA.hashCode(), configB.hashCode())
        assertNotEquals(configA, configC)

        // Every theme enum value maps to mutually exclusive flags
        for (theme in FioVisualTheme.values()) {
            val profile = resolveFioThemeProfile(theme)
            assertTrue(profile.isSereno != profile.isCosmic)
            assertTrue(profile.glassAlpha in 0.5f..1.0f)
            assertTrue(profile.ornamentAlpha in 0.05f..0.5f)
        }
    }
}
