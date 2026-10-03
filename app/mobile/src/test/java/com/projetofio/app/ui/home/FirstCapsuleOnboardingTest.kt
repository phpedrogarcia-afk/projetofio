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

    @Test
    fun userProfileInitialsWithDiacriticsAndComplexNames() {
        val erica = UserProfile(firstName = "Érica", lastName = "Álvares", email = "erica@exemplo.com")
        assertEquals("ÉÁ", erica.initials)

        val angela = UserProfile(firstName = "Ângela", lastName = "Óbidos", email = "angela@exemplo.com")
        assertEquals("ÂÓ", angela.initials)

        val icaro = UserProfile(firstName = "Ícaro", lastName = "Úrsula", email = "icaro@exemplo.com")
        assertEquals("ÍÚ", icaro.initials)

        val cedilha = UserProfile(firstName = "çalo", lastName = "ñunes", email = "galo@exemplo.com")
        assertEquals("ÇÑ", cedilha.initials)

        val trimmed = UserProfile(firstName = "  Érico  ", lastName = "   ", email = "erico@exemplo.com")
        assertEquals("É", trimmed.initials)
    }

    @Test
    fun resolveSaveConfirmationCopyBoundaryAtZeroOneTwo() {
        // Pre-insert state: entryCount = 0
        assertEquals(
            "Guardado. O tempo cuida do resto.",
            resolveSaveConfirmationCopy(ReturnConsentState.NOT_CONFIGURED, 0, savedNotice = true),
        )

        // Post-insert state: entryCount = 1
        assertEquals(
            "Guardado. O tempo cuida do resto.",
            resolveSaveConfirmationCopy(ReturnConsentState.NOT_CONFIGURED, 1, savedNotice = true),
        )

        // Second entry onward: entryCount = 2 transitions permanently to concise copy
        assertEquals(
            "Guardado.",
            resolveSaveConfirmationCopy(ReturnConsentState.NOT_CONFIGURED, 2, savedNotice = true),
        )
    }

    @Test
    fun resolveSaveConfirmationCopyStrictnessAcrossAllConsentStates() {
        // When consent is already ENABLED prior to any save, poetic notice is suppressed
        assertEquals(
            "Guardado.",
            resolveSaveConfirmationCopy(ReturnConsentState.ENABLED, 0, savedNotice = true),
        )
        assertEquals(
            "Guardado.",
            resolveSaveConfirmationCopy(ReturnConsentState.ENABLED, 1, savedNotice = true),
        )

        // When consent is PAUSED, poetic notice is also suppressed
        assertEquals(
            "Guardado.",
            resolveSaveConfirmationCopy(ReturnConsentState.PAUSED, 0, savedNotice = true),
        )
        assertEquals(
            "Guardado.",
            resolveSaveConfirmationCopy(ReturnConsentState.PAUSED, 1, savedNotice = true),
        )
    }

    @Test
    fun userProfileInitialsOnlyLastNameGiven() {
        val profileOnlyLast = UserProfile(firstName = "   ", lastName = "Machado", email = "machado@exemplo.com")
        assertEquals("M", profileOnlyLast.initials)

        val profileEmptyFirst = UserProfile(firstName = "", lastName = "Guimarães", email = "guimaraes@exemplo.com")
        assertEquals("G", profileEmptyFirst.initials)
    }

    @Test
    fun userProfileInitialsSingleCharacterNamesAndNumbers() {
        val singleLetter = UserProfile(firstName = "A", lastName = "B", email = "ab@exemplo.com")
        assertEquals("AB", singleLetter.initials)

        val singleFirstOnly = UserProfile(firstName = "Z", lastName = "", email = "z@exemplo.com")
        assertEquals("Z", singleFirstOnly.initials)

        val numericAlias = UserProfile(firstName = "7", lastName = "9", email = "79@exemplo.com")
        assertEquals("79", numericAlias.initials)
    }

    @Test
    fun onboardingDialogTitleAndSubtitleSemanticsDistinguishNewFromEdit() {
        // New profile onboarding
        assertEquals("Fio", onboardingDialogTitle(isNewProfile = true))
        assertEquals(
            "Antes de guardar suas memórias, conte um pouco sobre você.",
            onboardingDialogSubtitle(isNewProfile = true),
        )

        // Existing profile editing
        assertEquals("Seu Espaço", onboardingDialogTitle(isNewProfile = false))
        assertEquals(
            "Atualize suas informações locais.",
            onboardingDialogSubtitle(isNewProfile = false),
        )
    }

    @Test
    fun onboardingButtonTextAndValidationSemantics() {
        // Submit button text
        assertEquals("Entrar no Fio", onboardingSubmitButtonText(isNewProfile = true))
        assertEquals("Salvar alterações", onboardingSubmitButtonText(isNewProfile = false))

        // Dismiss button text
        assertEquals("Agora não", onboardingDismissButtonText(isNewProfile = true))
        assertEquals("Cancelar", onboardingDismissButtonText(isNewProfile = false))

        // Form validation error copy
        assertEquals(
            "Preencha todos os campos para continuar.",
            onboardingValidationErrorMessage(),
        )
    }

    @Test
    fun onboardingFieldAccessibilityDescriptionsFormatConsistently() {
        assertEquals("Campo de texto para Nome", onboardingFieldDescription("Nome"))
        assertEquals("Campo de texto para Sobrenome", onboardingFieldDescription("Sobrenome"))
        assertEquals("Campo de texto para Email", onboardingFieldDescription("Email"))
        assertEquals("Campo de texto para Biografia", onboardingFieldDescription("Biografia"))
    }

    @Test
    fun userProfileSanitizationTrimsWhitespaceAndPreservesExactDiacritics() {
        val raw = UserProfile(
            firstName = "  João  ",
            lastName = "  D'Ávila  ",
            email = "  joao.davila@exemplo.com  ",
        )
        // Sanitization contract: trimming preserves all unicode accents, apostrophes and casing
        val sanitized = raw.copy(
            firstName = raw.firstName.trim(),
            lastName = raw.lastName.trim(),
            email = raw.email.trim(),
        )
        assertEquals("João", sanitized.firstName)
        assertEquals("D'Ávila", sanitized.lastName)
        assertEquals("joao.davila@exemplo.com", sanitized.email)
        assertEquals("João D'Ávila", sanitized.fullName)
        assertEquals("JD", sanitized.initials)
    }

    @Test
    fun firstCapsuleSaveConfirmationStrictTransitionsAcrossBoundaryCounts() {
        // Extreme values & large counts
        assertEquals(
            "Guardado.",
            resolveSaveConfirmationCopy(ReturnConsentState.NOT_CONFIGURED, 100, savedNotice = true),
        )
        assertEquals(
            "Guardado.",
            resolveSaveConfirmationCopy(ReturnConsentState.NOT_CONFIGURED, Int.MAX_VALUE, savedNotice = true),
        )

        // When savedNotice is false, even count = 0 or 1 never triggers extended copy
        assertEquals(
            "Guardado.",
            resolveSaveConfirmationCopy(ReturnConsentState.NOT_CONFIGURED, 0, savedNotice = false),
        )
        assertEquals(
            "Guardado.",
            resolveSaveConfirmationCopy(ReturnConsentState.NOT_CONFIGURED, 1, savedNotice = false),
        )

        // Negative counts fail safely as first save if savedNotice is true
        assertEquals(
            "Guardado. O tempo cuida do resto.",
            resolveSaveConfirmationCopy(ReturnConsentState.NOT_CONFIGURED, -999, savedNotice = true),
        )
    }

    @Test
    fun firstSaveAndStandardSaveConfirmationCopyContract() {
        // Invariants ADR-044 & ADR-014: Poetic first capsule vs restrained standard confirmation
        assertEquals("Guardado. O tempo cuida do resto.", firstSaveConfirmationCopy())
        assertEquals("Guardado.", standardSaveConfirmationCopy())

        assertTrue(firstSaveConfirmationCopy().startsWith("Guardado."))
        assertTrue(firstSaveConfirmationCopy().contains("O tempo cuida do resto."))
        assertEquals(9, standardSaveConfirmationCopy().length)
    }

    @Test
    fun onboardingDialogTestTagsContract() {
        assertEquals("fio-onboarding-dialog", onboardingDialogTestTag())
        assertEquals("fio-onboarding-firstname", onboardingFirstNameTestTag())
        assertEquals("fio-onboarding-lastname", onboardingLastNameTestTag())
        assertEquals("fio-onboarding-email", onboardingEmailTestTag())
        assertEquals("fio-onboarding-error", onboardingErrorTestTag())
        assertEquals("fio-onboarding-submit-button", onboardingSubmitButtonTestTag())
        assertEquals("fio-onboarding-dismiss-button", onboardingDismissButtonTestTag())
    }

    @Test
    fun onboardingFieldLabelsAndDescriptionsContract() {
        assertEquals("Nome", onboardingFirstNameLabel())
        assertEquals("Sobrenome", onboardingLastNameLabel())
        assertEquals("Email", onboardingEmailLabel())

        assertEquals("Campo de texto para Nome", onboardingFieldDescription(onboardingFirstNameLabel()))
        assertEquals("Campo de texto para Sobrenome", onboardingFieldDescription(onboardingLastNameLabel()))
        assertEquals("Campo de texto para Email", onboardingFieldDescription(onboardingEmailLabel()))
    }

    @Test
    fun firstCapsuleOnboardingConsentStateSuppressionContract() {
        // Invariant ADR-044: First capsule copy only occurs when consent is unconfigured and count <= 1
        for (state in ReturnConsentState.entries) {
            for (count in listOf(0, 1, 2, 5, 50)) {
                val copy = resolveSaveConfirmationCopy(state, count, savedNotice = true)
                if (state == ReturnConsentState.NOT_CONFIGURED && count <= 1) {
                    assertEquals(firstSaveConfirmationCopy(), copy)
                } else {
                    assertEquals(standardSaveConfirmationCopy(), copy)
                }
            }
        }

        // When savedNotice is false, standard copy is always returned
        for (state in ReturnConsentState.entries) {
            val copy = resolveSaveConfirmationCopy(state, 0, savedNotice = false)
            assertEquals(standardSaveConfirmationCopy(), copy)
        }
    }

    @Test
    fun userProfileSanitizationAndImmutabilityContract() {
        val profile = UserProfile(
            firstName = "  Ágatha  ",
            lastName = "  Søren  ",
            email = "  agatha@fio.local  ",
        )
        val sanitized = profile.copy(
            firstName = profile.firstName.trim(),
            lastName = profile.lastName.trim(),
            email = profile.email.trim(),
        )

        assertEquals("Ágatha", sanitized.firstName)
        assertEquals("Søren", sanitized.lastName)
        assertEquals("agatha@fio.local", sanitized.email)
        assertEquals("Ágatha Søren", sanitized.fullName)
        assertEquals("ÁS", sanitized.initials)

        // Original object was untouched
        assertEquals("  Ágatha  ", profile.firstName)
    }
}
