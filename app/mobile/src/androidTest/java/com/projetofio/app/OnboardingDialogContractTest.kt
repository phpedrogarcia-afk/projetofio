package com.projetofio.app

import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.projetofio.app.ui.onboardingDismissButtonDescription
import com.projetofio.app.ui.onboardingSubmitButtonDescription
import com.projetofio.app.ui.profile.OnboardingDialog
import com.projetofio.app.ui.profile.UserProfile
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
class OnboardingDialogContractTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun initialOnboardingDialogDisplaysProperBrandingAndValidatesSubmission() {
        var dismissed = false
        var savedProfile: UserProfile? = null

        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.SERENO) {
                OnboardingDialog(
                    initialProfile = null,
                    onDismiss = { dismissed = true },
                    onSaveProfile = { savedProfile = it },
                )
            }
        }

        // Dialog container and branding
        composeRule.onNodeWithTag("fio-onboarding-dialog").assertIsDisplayed()
        composeRule.onNodeWithText("Fio").assertIsDisplayed()
        composeRule.onNodeWithText("Antes de guardar suas memórias, conte um pouco sobre você.").assertIsDisplayed()

        // Dismiss button is non-blocking with >= 48dp touch target
        composeRule.onNodeWithTag("fio-onboarding-dismiss-button")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithText("Agora não").assertIsDisplayed()

        // Submit button initially disabled because inputs are blank
        composeRule.onNodeWithTag("fio-onboarding-submit-button")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .assertIsNotEnabled()
        composeRule.onNodeWithText("Entrar no Fio").assertIsDisplayed()

        // Input first name
        composeRule.onNodeWithTag("fio-onboarding-firstname")
            .assertIsDisplayed()
            .performTextInput("Helena")

        // Input last name
        composeRule.onNodeWithTag("fio-onboarding-lastname")
            .assertIsDisplayed()
            .performTextInput("Morley")

        // Input email
        composeRule.onNodeWithTag("fio-onboarding-email")
            .assertIsDisplayed()
            .performTextInput("helena@exemplo.com")

        // Submit button becomes enabled
        composeRule.onNodeWithTag("fio-onboarding-submit-button")
            .assertIsEnabled()
            .performClick()

        assertNotNull(savedProfile)
        assertEquals("Helena", savedProfile?.firstName)
        assertEquals("Morley", savedProfile?.lastName)
        assertEquals("helena@exemplo.com", savedProfile?.email)
    }

    @Test
    fun initialOnboardingDialogDismissButtonRespectsCallback() {
        var dismissed = false

        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.SERENO) {
                OnboardingDialog(
                    initialProfile = null,
                    onDismiss = { dismissed = true },
                    onSaveProfile = {},
                )
            }
        }

        composeRule.onNodeWithTag("fio-onboarding-dismiss-button")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        assertTrue(dismissed)
    }

    @Test
    fun editProfileOnboardingDialogPreFillsValuesAndRespectsUpdateFlow() {
        val existingProfile = UserProfile(
            firstName = "Clarice",
            lastName = "Lispector",
            email = "clarice@exemplo.com",
            createdAt = Instant.parse("2026-01-01T00:00:00Z"),
        )
        var updatedProfile: UserProfile? = null

        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.SERENO) {
                OnboardingDialog(
                    initialProfile = existingProfile,
                    onDismiss = {},
                    onSaveProfile = { updatedProfile = it },
                )
            }
        }

        composeRule.onNodeWithText("Seu Espaço").assertIsDisplayed()
        composeRule.onNodeWithText("Atualize suas informações locais.").assertIsDisplayed()
        composeRule.onNodeWithText("Salvar alterações").assertIsDisplayed()
        composeRule.onNodeWithText("Cancelar").assertIsDisplayed()

        // Submit button is enabled with prefilled values
        composeRule.onNodeWithTag("fio-onboarding-submit-button")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .assertIsEnabled()
            .performClick()

        assertNotNull(updatedProfile)
        assertEquals("Clarice", updatedProfile?.firstName)
        assertEquals("Lispector", updatedProfile?.lastName)
        assertEquals("clarice@exemplo.com", updatedProfile?.email)
        assertEquals(existingProfile.createdAt, updatedProfile?.createdAt)
    }

    @Test
    fun onboardingDialogCosmicThemeRendersWithProperTypography() {
        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.CEU_NOTURNO) {
                OnboardingDialog(
                    initialProfile = null,
                    onDismiss = {},
                    onSaveProfile = {},
                )
            }
        }

        composeRule.onNodeWithTag("fio-onboarding-dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("fio-onboarding-submit-button")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithTag("fio-onboarding-dismiss-button")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun onboardingDialogWhitespaceOnlyKeepsSubmitDisabled() {
        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.SERENO) {
                OnboardingDialog(
                    initialProfile = null,
                    onDismiss = {},
                    onSaveProfile = {},
                )
            }
        }

        // Entering whitespace in fields must not enable submission
        composeRule.onNodeWithTag("fio-onboarding-firstname").performTextInput("   ")
        composeRule.onNodeWithTag("fio-onboarding-lastname").performTextInput("   ")
        composeRule.onNodeWithTag("fio-onboarding-email").performTextInput("   ")

        composeRule.onNodeWithTag("fio-onboarding-submit-button")
            .assertIsDisplayed()
            .assertIsNotEnabled()
    }

    @Test
    fun onboardingDialogTrimsWhitespaceOnSuccessfulSubmission() {
        var submittedProfile: UserProfile? = null

        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.SERENO) {
                OnboardingDialog(
                    initialProfile = null,
                    onDismiss = {},
                    onSaveProfile = { submittedProfile = it },
                )
            }
        }

        composeRule.onNodeWithTag("fio-onboarding-firstname").performTextInput("  Guimarães  ")
        composeRule.onNodeWithTag("fio-onboarding-lastname").performTextInput("  Rosa  ")
        composeRule.onNodeWithTag("fio-onboarding-email").performTextInput("  rosa@sertao.br  ")

        composeRule.onNodeWithTag("fio-onboarding-submit-button")
            .assertIsEnabled()
            .performClick()

        assertNotNull(submittedProfile)
        assertEquals("Guimarães", submittedProfile?.firstName)
        assertEquals("Rosa", submittedProfile?.lastName)
        assertEquals("rosa@sertao.br", submittedProfile?.email)
    }

    @Test
    fun onboardingDialogTalkBackSemanticsForNewAndExistingProfiles() {
        // 1. New user mode
        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.SERENO) {
                OnboardingDialog(
                    initialProfile = null,
                    onDismiss = {},
                    onSaveProfile = {},
                )
            }
        }

        // Field TalkBack descriptions
        composeRule.onNodeWithContentDescription("Campo de texto para Nome")
            .assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Campo de texto para Sobrenome")
            .assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Campo de texto para Email")
            .assertIsDisplayed()

        // Button TalkBack descriptions for new profile
        val newSubmitDesc = onboardingSubmitButtonDescription(isNewProfile = true)
        val newDismissDesc = onboardingDismissButtonDescription(isNewProfile = true)
        composeRule.onNodeWithContentDescription(newSubmitDesc)
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithContentDescription(newDismissDesc)
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun editProfileDialogTalkBackSemanticsForButtons() {
        val existing = UserProfile(
            firstName = "Cecília",
            lastName = "Meireles",
            email = "cecilia@poesia.br",
            createdAt = Instant.parse("2026-02-01T00:00:00Z"),
        )

        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.CEU_NOTURNO) {
                OnboardingDialog(
                    initialProfile = existing,
                    onDismiss = {},
                    onSaveProfile = {},
                )
            }
        }

        // Button TalkBack descriptions for editing profile
        val editSubmitDesc = onboardingSubmitButtonDescription(isNewProfile = false)
        val editDismissDesc = onboardingDismissButtonDescription(isNewProfile = false)
        composeRule.onNodeWithContentDescription(editSubmitDesc)
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithContentDescription(editDismissDesc)
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun onboardingDialogCosmicThemeFullSubmissionAndDismissFlows() {
        var dismissed = false
        var savedProfile: UserProfile? = null

        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.CEU_NOTURNO) {
                OnboardingDialog(
                    initialProfile = null,
                    onDismiss = { dismissed = true },
                    onSaveProfile = { savedProfile = it },
                )
            }
        }

        // Initially disabled under Cosmic
        composeRule.onNodeWithTag("fio-onboarding-submit-button")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .assertIsNotEnabled()

        // Dismiss under Cosmic works with >= 48dp
        composeRule.onNodeWithTag("fio-onboarding-dismiss-button")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        assertTrue(dismissed)

        // Fill inputs under Cosmic
        composeRule.onNodeWithTag("fio-onboarding-firstname").performTextInput("Machado")
        composeRule.onNodeWithTag("fio-onboarding-lastname").performTextInput("de Assis")
        composeRule.onNodeWithTag("fio-onboarding-email").performTextInput("machado@academia.org.br")

        // Submit becomes enabled and saves under Cosmic
        composeRule.onNodeWithTag("fio-onboarding-submit-button")
            .assertIsEnabled()
            .performClick()

        assertNotNull(savedProfile)
        assertEquals("Machado", savedProfile?.firstName)
        assertEquals("de Assis", savedProfile?.lastName)
        assertEquals("machado@academia.org.br", savedProfile?.email)
    }

    @Test
    fun onboardingDialogDisablesSubmitWhenAnySingleFieldIsBlank() {
        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.SERENO) {
                OnboardingDialog(
                    initialProfile = null,
                    onDismiss = {},
                    onSaveProfile = {},
                )
            }
        }

        composeRule.onNodeWithTag("fio-onboarding-firstname").performTextInput("Carolina")
        composeRule.onNodeWithTag("fio-onboarding-lastname").performTextInput("Maria de Jesus")
        composeRule.onNodeWithTag("fio-onboarding-submit-button").assertIsNotEnabled()

        // Adding email enables submission
        composeRule.onNodeWithTag("fio-onboarding-email").performTextInput("carolina@exemplo.com")
        composeRule.onNodeWithTag("fio-onboarding-submit-button").assertIsEnabled()

        // Clearing lastname disables submission again
        composeRule.onNodeWithTag("fio-onboarding-lastname").performTextReplacement("")
        composeRule.onNodeWithTag("fio-onboarding-submit-button").assertIsNotEnabled()
    }

    @Test
    fun editProfileDialogClearingAnyFieldDisablesSubmitButton() {
        val existing = UserProfile(
            firstName = "Raquel",
            lastName = "de Queiroz",
            email = "raquel@literatura.br",
        )

        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.SERENO) {
                OnboardingDialog(
                    initialProfile = existing,
                    onDismiss = {},
                    onSaveProfile = {},
                )
            }
        }

        // Initially enabled with complete existing profile
        composeRule.onNodeWithTag("fio-onboarding-submit-button").assertIsEnabled()

        // Clearing firstName disables submit button
        composeRule.onNodeWithTag("fio-onboarding-firstname").performTextReplacement("")
        composeRule.onNodeWithTag("fio-onboarding-submit-button").assertIsNotEnabled()

        // Restoring firstName re-enables submit button
        composeRule.onNodeWithTag("fio-onboarding-firstname").performTextInput("Raquel")
        composeRule.onNodeWithTag("fio-onboarding-submit-button").assertIsEnabled()

        // Clearing email disables submit button
        composeRule.onNodeWithTag("fio-onboarding-email").performTextReplacement("")
        composeRule.onNodeWithTag("fio-onboarding-submit-button").assertIsNotEnabled()
    }

    @Test
    fun editProfileDialogCancelButtonTriggersOnDismissWithoutSaving() {
        val existing = UserProfile(
            firstName = "Lygia",
            lastName = "Fagundes Telles",
            email = "lygia@circo.br",
        )
        var dismissed = false
        var saved = false

        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.SERENO) {
                OnboardingDialog(
                    initialProfile = existing,
                    onDismiss = { dismissed = true },
                    onSaveProfile = { saved = true },
                )
            }
        }

        composeRule.onNodeWithTag("fio-onboarding-dismiss-button")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        assertTrue("Dismiss callback must be called on Cancel", dismissed)
        assertFalse("Save callback must not be called on Cancel", saved)
    }

    @Test
    fun editProfileDialogPreservesOriginalCreationTimestamp() {
        val creationTime = Instant.parse("2026-03-15T09:00:00Z")
        val existing = UserProfile(
            firstName = "Hilda",
            lastName = "Hilst",
            email = "hilda@casa.br",
            createdAt = creationTime,
        )
        var savedProfile: UserProfile? = null

        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.CEU_NOTURNO) {
                OnboardingDialog(
                    initialProfile = existing,
                    onDismiss = {},
                    onSaveProfile = { savedProfile = it },
                )
            }
        }

        // Edit last name
        composeRule.onNodeWithTag("fio-onboarding-lastname").performTextReplacement("Hilst de Almeida")
        composeRule.onNodeWithTag("fio-onboarding-submit-button").performClick()

        assertNotNull(savedProfile)
        assertEquals("Hilda", savedProfile?.firstName)
        assertEquals("Hilst de Almeida", savedProfile?.lastName)
        assertEquals(creationTime, savedProfile?.createdAt)
    }
}


