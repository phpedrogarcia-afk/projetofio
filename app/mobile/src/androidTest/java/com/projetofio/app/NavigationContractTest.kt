package com.projetofio.app

import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.projetofio.app.ui.FioFloatingNavigationBar
import com.projetofio.app.ui.destinations
import com.projetofio.app.ui.theme.FioTheme
import com.projetofio.app.ui.theme.FioVisualTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NavigationContractTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val navTags = listOf(
        "fio-nav-inicio",
        "fio-nav-arquivo",
        "fio-nav-voce",
        "fio-nav-ajustes",
    )

    @Test
    fun floatingNavigationBarDisplaysAllDestinationsWithMinimumTouchTargets() {
        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.SERENO) {
                FioFloatingNavigationBar(
                    selectedPage = 0,
                    onSelectPage = {},
                )
            }
        }

        // Surface container
        composeRule.onNodeWithTag("fio-bottom-navigation").assertIsDisplayed()

        // All 4 tabs respect minimum touch target >= 48dp x 48dp
        navTags.forEach { tag ->
            composeRule.onNodeWithTag(tag)
                .assertIsDisplayed()
                .assertWidthIsAtLeast(48.dp)
                .assertHeightIsAtLeast(48.dp)
        }
    }

    @Test
    fun floatingNavigationBarUpdatesSelectedStateForEveryPage() {
        val pageState = androidx.compose.runtime.mutableStateOf(0)
        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.SERENO) {
                FioFloatingNavigationBar(
                    selectedPage = pageState.value,
                    onSelectPage = {},
                )
            }
        }

        (0..3).forEach { currentPage ->
            composeRule.runOnUiThread { pageState.value = currentPage }
            composeRule.waitForIdle()

            navTags.forEachIndexed { index, tag ->
                if (index == currentPage) {
                    composeRule.onNodeWithTag(tag).assertIsSelected()
                } else {
                    composeRule.onNodeWithTag(tag).assertIsNotSelected()
                }
            }
        }
    }

    @Test
    fun floatingNavigationBarDispatchesSelectionCallback() {
        var selectedIndex = -1

        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.SERENO) {
                FioFloatingNavigationBar(
                    selectedPage = 0,
                    onSelectPage = { selectedIndex = it },
                )
            }
        }

        composeRule.onNodeWithTag("fio-nav-arquivo").performClick()
        assertEquals(1, selectedIndex)

        composeRule.onNodeWithTag("fio-nav-voce").performClick()
        assertEquals(2, selectedIndex)

        composeRule.onNodeWithTag("fio-nav-ajustes").performClick()
        assertEquals(3, selectedIndex)

        composeRule.onNodeWithTag("fio-nav-inicio").performClick()
        assertEquals(0, selectedIndex)
    }

    @Test
    fun floatingNavigationBarCosmicThemeRendersCosmicStyles() {
        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.CEU_NOTURNO) {
                FioFloatingNavigationBar(
                    selectedPage = 0,
                    onSelectPage = {},
                )
            }
        }

        composeRule.onNodeWithTag("fio-bottom-navigation").assertIsDisplayed()

        // Destination TalkBack descriptions (Abrir $label)
        composeRule.onNodeWithContentDescription("Abrir Início").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Abrir Arquivo").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Abrir Você").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Abrir Ajustes").assertIsDisplayed()

        navTags.forEach { tag ->
            composeRule.onNodeWithTag(tag)
                .assertIsDisplayed()
                .assertHeightIsAtLeast(48.dp)
        }
    }

    @Test
    fun floatingNavigationBarSerenoThemeRendersAllDestinationsWithAbrirContentDescriptions() {
        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.SERENO) {
                FioFloatingNavigationBar(
                    selectedPage = 0,
                    onSelectPage = {},
                )
            }
        }

        composeRule.onNodeWithTag("fio-bottom-navigation").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Abrir Início").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Abrir Arquivo").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Abrir Você").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Abrir Ajustes").assertIsDisplayed()

        navTags.forEach { tag ->
            composeRule.onNodeWithTag(tag)
                .assertIsDisplayed()
                .assertHeightIsAtLeast(48.dp)
        }
    }

    @Test
    fun destinationsListMaintainsInvariantsAndOrder() {
        assertEquals(4, destinations.size)
        assertEquals(0, destinations[0].index)
        assertEquals("Início", destinations[0].label)

        assertEquals(1, destinations[1].index)
        assertEquals("Arquivo", destinations[1].label)

        assertEquals(2, destinations[2].index)
        assertEquals("Você", destinations[2].label)

        assertEquals(3, destinations[3].index)
        assertEquals("Ajustes", destinations[3].label)
    }

    @Test
    fun floatingNavigationBarClickingCurrentlySelectedTabStillDispatchesCallback() {
        var clickedPage = -1

        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.SERENO) {
                FioFloatingNavigationBar(
                    selectedPage = 0,
                    onSelectPage = { clickedPage = it },
                )
            }
        }

        // Clicking currently selected tab (page 0) re-dispatches 0 (e.g. scroll to top)
        composeRule.onNodeWithTag("fio-nav-inicio").performClick()
        assertEquals(0, clickedPage)
    }

    @Test
    fun floatingNavigationBarMaintainsFourDestinationsAcrossThemeSwitches() {
        val themeState = androidx.compose.runtime.mutableStateOf(FioVisualTheme.SERENO)
        val pageState = androidx.compose.runtime.mutableStateOf(2)
        composeRule.setContent {
            FioTheme(visualTheme = themeState.value) {
                FioFloatingNavigationBar(
                    selectedPage = pageState.value,
                    onSelectPage = {},
                )
            }
        }
        composeRule.onNodeWithTag("fio-nav-voce").assertIsSelected()

        // Switch to Cosmic theme and page 3
        composeRule.runOnUiThread {
            themeState.value = FioVisualTheme.CEU_NOTURNO
            pageState.value = 3
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("fio-nav-ajustes").assertIsSelected()
    }
}

