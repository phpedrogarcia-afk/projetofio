package com.projetofio.app

import android.view.WindowManager
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.projetofio.app.ui.LockedScreen
import com.projetofio.app.ui.PrivacyCover
import com.projetofio.app.ui.SafeOpenFailure
import com.projetofio.app.ui.theme.FioTheme
import com.projetofio.app.ui.theme.FioVisualTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PrivacySurfacesTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun privacyCoverDisplaysBrandingAndRespectsAccessibilityContract() {
        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.SERENO) {
                PrivacyCover()
            }
        }

        composeRule.onNodeWithTag("fio-privacy-cover").assertIsDisplayed()
        composeRule.onNodeWithText("Fio").assertIsDisplayed()
    }

    @Test
    fun lockedScreenWithAuthenticationAvailableRespectsContractAndUnlockAction() {
        var unlockCalled = false

        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.SERENO) {
                LockedScreen(
                    authenticationAvailable = true,
                    onUnlock = { unlockCalled = true },
                    onDisableUnavailableLock = {},
                )
            }
        }

        composeRule.onNodeWithTag("fio-locked-screen").assertIsDisplayed()
        composeRule.onNodeWithText("Fio").assertIsDisplayed()
        composeRule.onNodeWithText("Protegido pelo bloqueio do seu aparelho.").assertIsDisplayed()

        // "Abrir" button has >= 48dp height and invokes callback
        composeRule.onNodeWithTag("fio-locked-unlock-button")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .assertIsEnabled()
            .performClick()

        assertTrue("Unlocking must invoke onUnlock callback", unlockCalled)
    }

    @Test
    fun unavailableAuthenticationOffersExplicitPrivateFallback() {
        var disableCalled = false

        composeRule.setContent {
            FioTheme(darkTheme = false) {
                LockedScreen(
                    authenticationAvailable = false,
                    onUnlock = {},
                    onDisableUnavailableLock = { disableCalled = true },
                )
            }
        }

        composeRule.onNodeWithTag("fio-locked-screen").assertIsDisplayed()
        composeRule.onNodeWithText("A autenticação do aparelho não está disponível.").assertIsDisplayed()

        // Review button has >= 48dp height
        composeRule.onNodeWithTag("fio-locked-review-button")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        // Dialog appears
        composeRule.onNodeWithTag("fio-locked-disable-dialog").assertIsDisplayed()
        composeRule.onNodeWithText("Desativar o bloqueio do Fio?").assertIsDisplayed()

        // Cancel dismissal without invoking callback
        composeRule.onNodeWithTag("fio-locked-disable-dismiss")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        assertFalse("Dismissing dialog must not disable lock", disableCalled)
        composeRule.onNodeWithTag("fio-locked-disable-dialog").assertDoesNotExist()

        // Reopen dialog and confirm disable
        composeRule.onNodeWithTag("fio-locked-review-button").performClick()
        composeRule.onNodeWithTag("fio-locked-disable-confirm")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        assertTrue("Confirming disable must trigger onDisableUnavailableLock", disableCalled)
    }

    @Test
    fun safeOpenFailureNeverPretendsArchiveIsEmpty() {
        composeRule.setContent {
            FioTheme(darkTheme = false) { SafeOpenFailure() }
        }

        composeRule.onNodeWithTag("fio-safe-open-failure").assertIsDisplayed()
        composeRule.onNodeWithText("Fio").assertIsDisplayed()
        composeRule
            .onNodeWithText("Os dados locais não puderam ser abertos com segurança. Nada foi apagado. Feche o Fio e tente novamente.")
            .assertIsDisplayed()
    }

    @Test
    fun privacySurfacesSupportCosmicTheme() {
        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.CEU_NOTURNO) {
                PrivacyCover()
            }
        }

        composeRule.onNodeWithTag("fio-privacy-cover").assertIsDisplayed()
        composeRule.onNodeWithText("Fio").assertIsDisplayed()
    }

    @Test
    fun privacyCoverHasExplicitTalkBackAccessibilityDescription() {
        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.SERENO) {
                PrivacyCover()
            }
        }

        composeRule.onNodeWithContentDescription("Fio. Tela de proteção de privacidade.").assertIsDisplayed()
    }

    @Test
    fun safeOpenFailureSupportsCosmicTheme() {
        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.CEU_NOTURNO) {
                SafeOpenFailure()
            }
        }

        composeRule.onNodeWithTag("fio-safe-open-failure").assertIsDisplayed()
        composeRule.onNodeWithText("Fio").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Fio. Os dados locais não puderam ser abertos com segurança. Nada foi apagado. Feche o Fio e tente novamente.").assertIsDisplayed()
    }

    @Test
    fun lockedScreenCosmicThemeRendersWithProperControls() {
        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.CEU_NOTURNO) {
                LockedScreen(
                    authenticationAvailable = true,
                    onUnlock = {},
                    onDisableUnavailableLock = {},
                )
            }
        }

        composeRule.onNodeWithTag("fio-locked-screen").assertIsDisplayed()
        composeRule.onNodeWithTag("fio-locked-unlock-button")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .assertIsEnabled()
    }

    @Test
    fun unavailableAuthenticationCosmicThemeOffersExplicitPrivateFallback() {
        var disableCalled = false

        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.CEU_NOTURNO) {
                LockedScreen(
                    authenticationAvailable = false,
                    onUnlock = {},
                    onDisableUnavailableLock = { disableCalled = true },
                )
            }
        }

        composeRule.onNodeWithTag("fio-locked-screen").assertIsDisplayed()
        composeRule.onNodeWithText("A autenticação do aparelho não está disponível.").assertIsDisplayed()

        // Review button has >= 48dp height
        composeRule.onNodeWithTag("fio-locked-review-button")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        // Dialog appears
        composeRule.onNodeWithTag("fio-locked-disable-dialog").assertIsDisplayed()
        composeRule.onNodeWithText("Desativar o bloqueio do Fio?").assertIsDisplayed()

        // Cancel dismissal without invoking callback
        composeRule.onNodeWithTag("fio-locked-disable-dismiss")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        assertFalse("Dismissing dialog must not disable lock", disableCalled)
        composeRule.onNodeWithTag("fio-locked-disable-dialog").assertDoesNotExist()

        // Reopen dialog and confirm disable
        composeRule.onNodeWithTag("fio-locked-review-button").performClick()
        composeRule.onNodeWithTag("fio-locked-disable-confirm")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        assertTrue("Confirming disable must trigger onDisableUnavailableLock", disableCalled)
    }
}

@RunWith(AndroidJUnit4::class)
class ActivityPrivacyFlagTest {
    @get:Rule
    val activityRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun contentWindowMatchesBuildCapturePolicy() {
        val flags = activityRule.activity.window.attributes.flags
        val hasSecureFlag = flags and WindowManager.LayoutParams.FLAG_SECURE != 0
        assertEquals(!BuildConfig.SCREEN_CAPTURE_ALLOWED, hasSecureFlag)
    }
}
