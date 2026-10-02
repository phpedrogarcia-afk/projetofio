package com.projetofio.app.ui

import com.projetofio.app.domain.ReturnConsentState
import com.projetofio.app.ui.profile.UserProfile
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FirstCapsuleOnboardingTest {

    @Test
    fun firstSaveWhenConsentNotConfiguredShowsExtendedConfirmation() {
        // ADR-044: The very first save of the installation's life confirms with
        // "Guardado. O tempo cuida do resto."
        // Works whether Room has 0 entries (pre-emission) or 1 entry (post-insert emission)
        val copyPreInsert = resolveSaveConfirmationCopy(
            returnConsentState = ReturnConsentState.NOT_CONFIGURED,
            entryCount = 0,
            savedNotice = true,
        )
        assertEquals("Guardado. O tempo cuida do resto.", copyPreInsert)

        val copyPostInsert = resolveSaveConfirmationCopy(
            returnConsentState = ReturnConsentState.NOT_CONFIGURED,
            entryCount = 1,
            savedNotice = true,
        )
        assertEquals("Guardado. O tempo cuida do resto.", copyPostInsert)
    }

    @Test
    fun secondOrSubsequentSaveShowsRestrainedConfirmation() {
        // ADR-044 / ADR-014: Subsequent saves confirm only with "Guardado."
        val copySecond = resolveSaveConfirmationCopy(
            returnConsentState = ReturnConsentState.NOT_CONFIGURED,
            entryCount = 2,
            savedNotice = true,
        )
        assertEquals("Guardado.", copySecond)

        val copySubsequent = resolveSaveConfirmationCopy(
            returnConsentState = ReturnConsentState.NOT_CONFIGURED,
            entryCount = 15,
            savedNotice = true,
        )
        assertEquals("Guardado.", copySubsequent)
    }

    @Test
    fun savingWithReturnsEnabledShowsRestrainedConfirmation() {
        // Once Returns are configured / enabled or paused, saves always show restrained "Guardado."
        val copyEnabled = resolveSaveConfirmationCopy(
            returnConsentState = ReturnConsentState.ENABLED,
            entryCount = 1,
            savedNotice = true,
        )
        assertEquals("Guardado.", copyEnabled)

        val copyPaused = resolveSaveConfirmationCopy(
            returnConsentState = ReturnConsentState.PAUSED,
            entryCount = 1,
            savedNotice = true,
        )
        assertEquals("Guardado.", copyPaused)
    }

    @Test
    fun whenSavedNoticeIsFalseDefaultsToRestrainedConfirmation() {
        val copyNoNotice = resolveSaveConfirmationCopy(
            returnConsentState = ReturnConsentState.NOT_CONFIGURED,
            entryCount = 0,
            savedNotice = false,
        )
        assertEquals("Guardado.", copyNoNotice)
    }

    @Test
    fun userProfileFullNameAndInitialsFormatCorrectly() {
        // Standard first and last name
        val profileFull = UserProfile(firstName = "Ana", lastName = "Silva", email = "ana@exemplo.com")
        assertEquals("Ana Silva", profileFull.fullName)
        assertEquals("AS", profileFull.initials)

        // First name only (blank last name)
        val profileFirstOnly = UserProfile(firstName = "Pedro", lastName = "   ", email = "pedro@exemplo.com")
        assertEquals("Pedro", profileFirstOnly.fullName)
        assertEquals("P", profileFirstOnly.initials)

        // Lowercase names are capitalized in initials
        val profileLower = UserProfile(firstName = "maria", lastName = "clara", email = "maria@exemplo.com")
        assertEquals("maria clara", profileLower.fullName)
        assertEquals("MC", profileLower.initials)

        // Empty / blank names fallback gracefully to "F"
        val profileEmpty = UserProfile(firstName = " ", lastName = "", email = "")
        assertEquals("F", profileEmpty.initials)
    }

    @Test
    fun onboardingDialogButtonDescriptionsDistinguishCreationFromEditing() {
        // New profile onboarding
        assertEquals("Entrar no Fio e salvar perfil local", onboardingSubmitButtonDescription(isNewProfile = true))
        assertEquals("Dispensar introdução e continuar", onboardingDismissButtonDescription(isNewProfile = true))

        // Existing profile editing
        assertEquals("Salvar alterações do perfil", onboardingSubmitButtonDescription(isNewProfile = false))
        assertEquals("Cancelar alterações", onboardingDismissButtonDescription(isNewProfile = false))
    }

    @Test
    fun resolveSaveConfirmationCopyRejectsNegativeEntryCountGracefully() {
        // Corrupted or negative count is treated safely as <= 1
        val copyNegative = resolveSaveConfirmationCopy(
            returnConsentState = ReturnConsentState.NOT_CONFIGURED,
            entryCount = -1,
            savedNotice = true,
        )
        assertEquals("Guardado. O tempo cuida do resto.", copyNegative)

        // When savedNotice is false, never triggers extended notice even if count is 1
        val copyNoNoticeWithOne = resolveSaveConfirmationCopy(
            returnConsentState = ReturnConsentState.NOT_CONFIGURED,
            entryCount = 1,
            savedNotice = false,
        )
        assertEquals("Guardado.", copyNoNoticeWithOne)
    }

    @Test
    fun firstCapsuleLifecyclePreservesCreationInstant() {
        val fixedInstant = Instant.parse("2026-05-10T08:30:00Z")
        val profile = UserProfile(
            firstName = "Clarice",
            lastName = "Lispector",
            email = "clarice@exemplo.com",
            createdAt = fixedInstant,
        )

        assertEquals(fixedInstant, profile.createdAt)

        // Copy with updated last name preserves original createdAt
        val updated = profile.copy(lastName = "Ghiraldelli")
        assertEquals(fixedInstant, updated.createdAt)
        assertEquals("Clarice Ghiraldelli", updated.fullName)
    }
}
