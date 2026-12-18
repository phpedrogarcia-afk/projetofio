package com.projetofio.app

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.projetofio.app.ui.theme.FioTheme
import com.projetofio.app.ui.theme.FioVisualTheme
import com.projetofio.app.ui.theme.cosmic.CosmicOrnament
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CosmicComponentsContractTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun cosmicOrnamentOmitsDrawingWhenThemeIsNotCosmic() {
        // Under Sereno theme, CosmicOrnament must short-circuit without error
        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.SERENO) {
                Box(modifier = Modifier.size(100.dp)) {
                    CosmicOrnament(ornament = CosmicOrnament.COMPASS)
                    CosmicOrnament(ornament = CosmicOrnament.ASTROLABE)
                    CosmicOrnament(ornament = CosmicOrnament.OBSERVATORY)
                }
            }
        }
    }

    @Test
    fun allCosmicOrnamentsRenderCleanlyUnderCeuNoturnoTheme() {
        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.CEU_NOTURNO) {
                Box(modifier = Modifier.size(120.dp)) {
                    CosmicOrnament.values().forEach { ornament ->
                        CosmicOrnament(
                            ornament = ornament,
                            opacity = 0.85f,
                        )
                    }
                }
            }
        }
        composeRule.waitForIdle()
    }

    @Test
    fun cosmicOrnamentsEnumContainsExactlyNineOrnaments() {
        val expected = listOf(
            CosmicOrnament.COMPASS,
            CosmicOrnament.ASTROLABE,
            CosmicOrnament.OBSERVATORY,
            CosmicOrnament.ORBIT,
            CosmicOrnament.MANDALA,
            CosmicOrnament.STAR,
            CosmicOrnament.CONSTELLATION_NODE,
            CosmicOrnament.PYRAMID,
            CosmicOrnament.ASTROLABE_RING,
        )
        assertEquals(9, CosmicOrnament.values().size)
        assertEquals(expected, CosmicOrnament.values().toList())
    }

    @Test
    fun cosmicOrnamentWithCustomOpacityRendersGracefully() {
        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.CEU_NOTURNO) {
                Box(modifier = Modifier.size(150.dp)) {
                    CosmicOrnament(ornament = CosmicOrnament.MANDALA, opacity = 0.3f)
                    CosmicOrnament(ornament = CosmicOrnament.STAR, opacity = 1.0f)
                    CosmicOrnament(ornament = CosmicOrnament.PYRAMID, opacity = 0.5f)
                    CosmicOrnament(ornament = CosmicOrnament.ASTROLABE_RING, opacity = 0.9f)
                }
            }
        }
    }
}
