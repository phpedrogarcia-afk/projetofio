package com.projetofio.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.lifecycle.Lifecycle
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ScaffoldLaunchTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun quietWritePromptIsVisible() {
        // MainActivity starts behind the neutral privacy cover while encrypted
        // settings are opened. That coroutine is outside Compose's idling resource.
        composeRule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        val prompt = "O que está passando pela sua cabeça hoje?"
        composeRule.waitUntil(timeoutMillis = 10_000) {
            runCatching {
                composeRule.onNodeWithText(prompt).assertIsDisplayed()
            }.isSuccess
        }
        composeRule.onNodeWithText(prompt).assertIsDisplayed()
    }

    @Test
    fun transientPauseDoesNotLeavePrivacyCoverStuck() {
        val prompt = "O que está passando pela sua cabeça hoje?"
        composeRule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        composeRule.waitUntil(timeoutMillis = 10_000) {
            runCatching {
                composeRule.onNodeWithText(prompt).assertIsDisplayed()
            }.isSuccess
        }

        // STARTED invokes onPause without onStop, matching a transient Android
        // permission surface. Returning to RESUMED must uncover Fio again.
        composeRule.activityRule.scenario.moveToState(Lifecycle.State.STARTED)
        composeRule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)

        composeRule.waitUntil(timeoutMillis = 10_000) {
            runCatching {
                composeRule.onNodeWithText(prompt).assertIsDisplayed()
            }.isSuccess
        }
        composeRule.onNodeWithText(prompt).assertIsDisplayed()
    }

    @Test
    fun stoppedActivityResolvesAccessGateAgainBeforeShowingContent() {
        val prompt = "O que está passando pela sua cabeça hoje?"
        composeRule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        composeRule.waitUntil(timeoutMillis = 10_000) {
            runCatching {
                composeRule.onNodeWithText(prompt).assertIsDisplayed()
            }.isSuccess
        }

        composeRule.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        composeRule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)

        composeRule.waitUntil(timeoutMillis = 10_000) {
            runCatching {
                composeRule.onNodeWithText(prompt).assertIsDisplayed()
            }.isSuccess
        }
        composeRule.onNodeWithText(prompt).assertIsDisplayed()
    }

    @Test
    fun activityRecreationSurvivesWithoutCrashingAndRestoresPrompt() {
        val prompt = "O que está passando pela sua cabeça hoje?"
        composeRule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        composeRule.waitUntil(timeoutMillis = 10_000) {
            runCatching {
                composeRule.onNodeWithText(prompt).assertIsDisplayed()
            }.isSuccess
        }

        // Recreate activity (simulating configuration change / screen rotation / dark mode switch)
        composeRule.activityRule.scenario.recreate()
        composeRule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)

        composeRule.waitUntil(timeoutMillis = 10_000) {
            runCatching {
                composeRule.onNodeWithText(prompt).assertIsDisplayed()
            }.isSuccess
        }
        composeRule.onNodeWithText(prompt).assertIsDisplayed()
    }

    @Test
    fun bottomNavigationAllFourDestinationsAccessibleFromInitialScaffold() {
        composeRule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        composeRule.waitUntil(timeoutMillis = 10_000) {
            runCatching {
                composeRule.onNodeWithContentDescription("Abrir Início").assertIsDisplayed()
            }.isSuccess
        }

        composeRule.onNodeWithContentDescription("Abrir Início").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Abrir Arquivo").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Abrir Você").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Abrir Ajustes").assertIsDisplayed()
    }

    @Test
    fun initialScaffoldDisplaysBrandTitleAndSaveButtonStartsDisabled() {
        composeRule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        composeRule.waitUntil(timeoutMillis = 10_000) {
            runCatching {
                composeRule.onNodeWithContentDescription("Tela Início").assertIsDisplayed()
            }.isSuccess
        }

        composeRule.onNodeWithContentDescription("Tela Início").assertIsDisplayed()
        // Save button must start strictly disabled when draft is blank (Invariant I-01)
        composeRule.onNodeWithTag("fio-home-save-button").assertIsNotEnabled()
    }
}
