package com.projetofio.app.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
}
